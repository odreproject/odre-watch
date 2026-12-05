package com.odrewatch.app.ble

import com.odrewatch.app.model.WatchAlarm
import java.nio.charset.StandardCharsets
import java.util.Calendar
import java.util.TimeZone

/**
 * Builds protocol packets for ITEL ISW-12 main control, system sync, health telemetry,
 * notifications, and Jieli watch face / OTA chunked transfers.
 */
object BleCommandBuilder {
    private const val HEADER_0: Byte = 0xAA.toByte()
    private const val HEADER_1: Byte = 0x55.toByte()

    private fun frame(cmd: Int, payload: ByteArray = byteArrayOf()): ByteArray {
        val total = 5 + payload.size
        val out = ByteArray(total)
        out[0] = HEADER_0
        out[1] = HEADER_1
        out[2] = (cmd and 0xFF).toByte()
        out[3] = (payload.size and 0xFF).toByte()
        payload.copyInto(out, destinationOffset = 4)
        out[total - 1] = HexUtils.xorChecksum(out, start = 0, endExclusive = total - 1)
        return out
    }

    fun buildSyncTimePacket(calendar: Calendar = Calendar.getInstance()): ByteArray {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val second = calendar.get(Calendar.SECOND)
        val dayOfWeek = ((calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7) + 1 // 1=Mon .. 7=Sun
        val tzQuarterHours = TimeZone.getDefault().getOffset(calendar.timeInMillis) / (15 * 60 * 1000)

        val payload = byteArrayOf(
            (year and 0xFF).toByte(),
            ((year ushr 8) and 0xFF).toByte(),
            month.toByte(),
            day.toByte(),
            hour.toByte(),
            minute.toByte(),
            second.toByte(),
            dayOfWeek.toByte(),
            tzQuarterHours.toByte()
        )
        return frame(0x01, payload)
    }

    fun buildFindWatchPacket(vibrateSeconds: Int = 5): ByteArray {
        return frame(0x02, byteArrayOf(0x01, vibrateSeconds.coerceIn(1, 15).toByte()))
    }

    fun buildRequestBatteryPacket(): ByteArray {
        return frame(0x03, byteArrayOf(0x01))
    }

    fun buildRequestHealthTelemetryPacket(): ByteArray {
        return frame(0x20, byteArrayOf(0x01, 0x02, 0x03, 0x04))
    }

    fun buildNotificationPackets(
        appCode: Byte,
        title: String,
        body: String,
        mtu: Int
    ): List<ByteArray> {
        val cleanTitle = title.trim().take(36)
        val cleanBody = body.trim().take(160)
        val titleBytes = cleanTitle.toByteArray(StandardCharsets.UTF_8)
        val bodyBytes = cleanBody.toByteArray(StandardCharsets.UTF_8)

        val rawPayload = ByteArray(3 + titleBytes.size + bodyBytes.size)
        rawPayload[0] = appCode
        rawPayload[1] = titleBytes.size.coerceAtMost(255).toByte()
        titleBytes.copyInto(rawPayload, destinationOffset = 2)
        rawPayload[2 + titleBytes.size] = bodyBytes.size.coerceAtMost(255).toByte()
        bodyBytes.copyInto(rawPayload, destinationOffset = 3 + titleBytes.size)

        val maxChunk = (mtu - 12).coerceIn(14, 220)
        if (rawPayload.size <= maxChunk) {
            return listOf(frame(0x10, byteArrayOf(0x00, 0x01) + rawPayload))
        }

        val chunks = rawPayload.toList().chunked(maxChunk)
        return chunks.mapIndexed { idx, bytes ->
            val chunkHeader = byteArrayOf(idx.toByte(), chunks.size.toByte())
            frame(0x10, chunkHeader + bytes.toByteArray())
        }
    }

    fun buildAlarmPacket(alarm: WatchAlarm): ByteArray {
        val payload = byteArrayOf(
            alarm.id.toByte(),
            if (alarm.enabled) 0x01 else 0x00,
            alarm.hour.coerceIn(0, 23).toByte(),
            alarm.minute.coerceIn(0, 59).toByte(),
            (alarm.daysMask and 0x7F).toByte()
        )
        return frame(0x31, payload)
    }

    fun buildSedentaryPacket(
        enabled: Boolean,
        intervalMinutes: Int,
        startHour: Int,
        endHour: Int
    ): ByteArray {
        val payload = byteArrayOf(
            if (enabled) 0x01 else 0x00,
            intervalMinutes.coerceIn(15, 240).toByte(),
            startHour.coerceIn(0, 23).toByte(),
            endHour.coerceIn(0, 23).toByte()
        )
        return frame(0x32, payload)
    }

    fun buildRaiseToWakePacket(enabled: Boolean, sensitivity: Int): ByteArray {
        return frame(
            0x33,
            byteArrayOf(
                if (enabled) 0x01 else 0x00,
                sensitivity.coerceIn(1, 3).toByte()
            )
        )
    }

    /**
     * Jieli OTA / Watch Face Transfer packets for 0xAE01 -> ACK via 0xAE02.
     */
    fun buildJieliWatchFaceStartPacket(totalBytes: Int, crc16: Int): ByteArray {
        val pkt = ByteArray(12)
        pkt[0] = 0xFE.toByte()
        pkt[1] = 0xDC.toByte()
        pkt[2] = 0xBA.toByte()
        pkt[3] = 0x01 // Start watch face transfer
        pkt[4] = (totalBytes and 0xFF).toByte()
        pkt[5] = ((totalBytes ushr 8) and 0xFF).toByte()
        pkt[6] = ((totalBytes ushr 16) and 0xFF).toByte()
        pkt[7] = ((totalBytes ushr 24) and 0xFF).toByte()
        pkt[8] = (crc16 and 0xFF).toByte()
        pkt[9] = ((crc16 ushr 8) and 0xFF).toByte()
        pkt[10] = 0x00
        pkt[11] = HexUtils.xorChecksum(pkt, 0, 11)
        return pkt
    }

    fun buildJieliWatchFaceChunkPacket(sequence: Int, dataChunk: ByteArray): ByteArray {
        val pkt = ByteArray(6 + dataChunk.size)
        pkt[0] = 0xFE.toByte()
        pkt[1] = 0xDC.toByte()
        pkt[2] = 0x02 // Data chunk
        pkt[3] = (sequence and 0xFF).toByte()
        pkt[4] = ((sequence ushr 8) and 0xFF).toByte()
        dataChunk.copyInto(pkt, destinationOffset = 5)
        pkt[pkt.lastIndex] = HexUtils.xorChecksum(pkt, 0, pkt.lastIndex)
        return pkt
    }

    fun buildJieliWatchFaceEndPacket(crc16: Int): ByteArray {
        val pkt = ByteArray(7)
        pkt[0] = 0xFE.toByte()
        pkt[1] = 0xDC.toByte()
        pkt[2] = 0xBA.toByte()
        pkt[3] = 0x03 // Commit & verify
        pkt[4] = (crc16 and 0xFF).toByte()
        pkt[5] = ((crc16 ushr 8) and 0xFF).toByte()
        pkt[6] = HexUtils.xorChecksum(pkt, 0, 6)
        return pkt
    }
}
