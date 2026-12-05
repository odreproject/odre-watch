package com.odrewatch.app.ble

import com.odrewatch.app.model.WatchFaceTransferState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Chunked binary watch face transfer protocol over Jieli 0xAE01 (WRITE_TYPE_NO_RESPONSE)
 * synchronized with ACK notifications from 0xAE02.
 */
class WatchFaceTransferManager(
    private val sendPacket: suspend (ByteArray, String) -> Boolean
) {
    private val _transferState = MutableStateFlow<WatchFaceTransferState>(WatchFaceTransferState.Idle)
    val transferState: StateFlow<WatchFaceTransferState> = _transferState.asStateFlow()

    @Volatile
    private var pendingAck: CompletableDeferred<ParsedBleEvent.OtaAck>? = null

    fun onOtaAckReceived(ack: ParsedBleEvent.OtaAck) {
        pendingAck?.complete(ack)
    }

    fun resetState() {
        _transferState.value = WatchFaceTransferState.Idle
    }

    suspend fun transferWatchFaceBinary(
        faceName: String,
        binaryPayload: ByteArray,
        negotiatedMtu: Int
    ): Boolean {
        if (binaryPayload.isEmpty()) {
            _transferState.value = WatchFaceTransferState.Failed(faceName, "Payload watch face kosong")
            return false
        }

        _transferState.value = WatchFaceTransferState.Preparing(faceName)
        val totalBytes = binaryPayload.size
        val crc16 = HexUtils.crc16Ccitt(binaryPayload)

        // 1. Send Start Header to 0xAE01 and wait briefly for initial ACK on 0xAE02
        val startAckDeferred = CompletableDeferred<ParsedBleEvent.OtaAck>()
        pendingAck = startAckDeferred
        val startSent = sendPacket(
            BleCommandBuilder.buildJieliWatchFaceStartPacket(totalBytes, crc16),
            "Start WatchFace '$faceName' ($totalBytes B, CRC=0x${crc16.toString(16).uppercase()})"
        )
        if (!startSent) {
            pendingAck = null
            _transferState.value = WatchFaceTransferState.Failed(faceName, "Gagal menulis header ke 0xAE01")
            return false
        }

        val startAck = withTimeoutOrNull(1800L) { startAckDeferred.await() }
        pendingAck = null
        if (startAck != null && !startAck.accepted) {
            _transferState.value = WatchFaceTransferState.Failed(
                faceName,
                "Jam menolak transfer (status=0x${startAck.statusByte.toString(16)})"
            )
            return false
        }

        // 2. Chunk payload based on negotiated MTU (leaving 9 bytes for ATT + Jieli frame header)
        val chunkPayloadSize = (negotiatedMtu - 12).coerceIn(20, 460)
        var offset = 0
        var seq = 0

        while (offset < totalBytes) {
            val end = (offset + chunkPayloadSize).coerceAtMost(totalBytes)
            val slice = binaryPayload.copyOfRange(offset, end)
            val chunkPacket = BleCommandBuilder.buildJieliWatchFaceChunkPacket(seq, slice)

            var sent = false
            var attempt = 0
            while (!sent && attempt < 3) {
                attempt++
                val ackWaiter = CompletableDeferred<ParsedBleEvent.OtaAck>()
                pendingAck = ackWaiter
                val ok = sendPacket(
                    chunkPacket,
                    if (seq == 0 || end == totalBytes || seq % 20 == 0) {
                        "WF Chunk #$seq ($end/$totalBytes B)"
                    } else {
                        "WF Chunk #$seq"
                    }
                )
                if (!ok) {
                    delay(35)
                    continue
                }

                // Wait up to 80ms for per-chunk ACK on 0xAE02 if device sends window/chunk ACKs;
                // WRITE_TYPE_NO_RESPONSE allows fast streaming if watch ACKs only at block boundaries.
                val ack = withTimeoutOrNull(45L) { ackWaiter.await() }
                pendingAck = null
                if (ack != null && !ack.accepted) {
                    delay(40)
                    continue
                }
                sent = true
            }

            if (!sent) {
                pendingAck = null
                _transferState.value = WatchFaceTransferState.Failed(
                    faceName,
                    "Gagal mengirim chunk #$seq ke 0xAE01"
                )
                return false
            }

            offset = end
            seq++
            _transferState.value = WatchFaceTransferState.Transferring(
                faceName = faceName,
                progress = offset.toFloat() / totalBytes.toFloat(),
                bytesSent = offset,
                totalBytes = totalBytes
            )
        }

        // 3. Send Commit/End packet and wait for verification ACK on 0xAE02
        _transferState.value = WatchFaceTransferState.Verifying(faceName)
        val endAckDeferred = CompletableDeferred<ParsedBleEvent.OtaAck>()
        pendingAck = endAckDeferred
        val endSent = sendPacket(
            BleCommandBuilder.buildJieliWatchFaceEndPacket(crc16),
            "Commit WatchFace '$faceName' CRC=0x${crc16.toString(16).uppercase()}"
        )
        if (!endSent) {
            pendingAck = null
            _transferState.value = WatchFaceTransferState.Failed(faceName, "Gagal mengirim packet selesai ke 0xAE01")
            return false
        }

        val endAck = withTimeoutOrNull(2000L) { endAckDeferred.await() }
        pendingAck = null
        if (endAck != null && !endAck.accepted) {
            _transferState.value = WatchFaceTransferState.Failed(faceName, "Verifikasi CRC ditolak jam")
            return false
        }

        _transferState.value = WatchFaceTransferState.Completed(faceName)
        return true
    }
}
