package com.odrewatch.app.ble

import com.odrewatch.app.ble.HexUtils.toHexString
import java.util.UUID

sealed interface ParsedBleEvent {
    val summary: String

    data class HealthUpdate(
        val steps: Int? = null,
        val heartRateBpm: Int? = null,
        val sleepMinutes: Int? = null,
        val caloriesKcal: Int? = null,
        val distanceKm: Float? = null,
        override val summary: String
    ) : ParsedBleEvent

    data class BatteryUpdate(
        val percent: Int,
        val isCharging: Boolean,
        override val summary: String
    ) : ParsedBleEvent

    data class ControlAck(
        val commandId: Int,
        val success: Boolean,
        override val summary: String
    ) : ParsedBleEvent

    data class FindPhoneEvent(
        override val summary: String
    ) : ParsedBleEvent

    data class OtaAck(
        val statusByte: Int,
        val sequence: Int?,
        val accepted: Boolean,
        override val summary: String
    ) : ParsedBleEvent

    data class RawUnknown(
        override val summary: String
    ) : ParsedBleEvent
}

/**
 * Modular hex packet parser for incoming notifications on f0080002, f0020002,
 * 0xAE02 (Jieli OTA/WatchFace), f0030002, and 0xAE3C.
 */
object BleProtocolParser {

    fun parse(characteristicUuid: UUID, data: ByteArray): ParsedBleEvent {
        if (data.isEmpty()) {
            return ParsedBleEvent.RawUnknown("Empty payload")
        }
        return when (characteristicUuid) {
            BleConstants.CHAR_HEALTH_NOTIFY_RX -> parseHealthPacket(data)
            BleConstants.CHAR_MAIN_NOTIFY_RX -> parseMainControlPacket(data)
            BleConstants.CHAR_JIELI_OTA_NOTIFY_RX -> parseJieliOtaAck(data)
            BleConstants.CHAR_SYNC_NOTIFY_WRITE -> parseSystemSyncPacket(data)
            BleConstants.CHAR_JIELI_SYS_NOTIFY_RX -> parseJieliSystemPacket(data)
            else -> ParsedBleEvent.RawUnknown("Unhandled ${BleConstants.shortLabel(characteristicUuid)}: ${data.toHexString()}")
        }
    }

    private fun parseHealthPacket(data: ByteArray): ParsedBleEvent {
        // Supports framed AA 55 [type] [len] ... or compact vendor telemetry frames
        if (data.size >= 6 && data[0] == 0xAA.toByte() && data[1] == 0x55.toByte()) {
            val subType = data[2].toInt() and 0xFF
            return when (subType) {
                0x20 -> {
                    val steps = if (data.size >= 8) HexUtils.u32Le(data, 4) else null
                    val calories = if (data.size >= 10) HexUtils.u16Le(data, 8) else null
                    val hr = if (data.size >= 11) (data[10].toInt() and 0xFF) else null
                    val sleep = if (data.size >= 13) HexUtils.u16Le(data, 11) else null
                    val dist = steps?.let { (it * 0.00072f) }
                    ParsedBleEvent.HealthUpdate(
                        steps = steps,
                        heartRateBpm = hr?.takeIf { it in 35..230 },
                        sleepMinutes = sleep,
                        caloriesKcal = calories,
                        distanceKm = dist,
                        summary = "Health Snapshot -> Steps=${steps ?: "-"}, HR=${hr ?: "-"}, Sleep=${sleep ?: "-"}m, Cal=${calories ?: "-"}"
                    )
                }
                0x21 -> {
                    val hr = data[4].toInt() and 0xFF
                    ParsedBleEvent.HealthUpdate(
                        heartRateBpm = hr.takeIf { it in 35..230 },
                        summary = "Heart Rate Live -> $hr bpm"
                    )
                }
                0x22 -> {
                    val sleepMin = HexUtils.u16Le(data, 4)
                    ParsedBleEvent.HealthUpdate(
                        sleepMinutes = sleepMin,
                        summary = "Sleep Telemetry -> ${sleepMin / 60}h ${sleepMin % 60}m"
                    )
                }
                else -> ParsedBleEvent.RawUnknown("Health frame 0x${subType.toString(16)}: ${data.toHexString()}")
            }
        }

        // Compact vendor health packet fallback (e.g. [0x01, stepsLE32, hr, ...])
        if (data.size >= 5) {
            val tag = data[0].toInt() and 0xFF
            if (tag == 0x01 && data.size >= 7) {
                val steps = HexUtils.u16Le(data, 1)
                val hr = data[3].toInt() and 0xFF
                val cal = HexUtils.u16Le(data, 4)
                return ParsedBleEvent.HealthUpdate(
                    steps = steps,
                    heartRateBpm = hr.takeIf { it in 35..230 },
                    caloriesKcal = cal,
                    distanceKm = steps * 0.00072f,
                    summary = "Telemetry -> Steps=$steps, HR=$hr bpm, Cal=$cal kcal"
                )
            }
        }
        return ParsedBleEvent.RawUnknown("Health raw (${data.size}B): ${data.toHexString()}")
    }

    private fun parseMainControlPacket(data: ByteArray): ParsedBleEvent {
        if (data.size >= 5 && data[0] == 0xAA.toByte() && data[1] == 0x55.toByte()) {
            val cmd = data[2].toInt() and 0xFF
            return when (cmd) {
                0x03 -> {
                    val pct = (data[4].toInt() and 0xFF).coerceIn(0, 100)
                    val charging = data.size >= 6 && (data[5].toInt() and 0xFF) == 1
                    ParsedBleEvent.BatteryUpdate(
                        percent = pct,
                        isCharging = charging,
                        summary = "Battery -> $pct%${if (charging) " (Charging)" else ""}"
                    )
                }
                0x09 -> ParsedBleEvent.FindPhoneEvent("Watch triggered Find Phone")
                else -> {
                    val ok = data.size < 5 || (data[4].toInt() and 0xFF) == 0x00 || (data[4].toInt() and 0xFF) == 0x01
                    ParsedBleEvent.ControlAck(
                        commandId = cmd,
                        success = ok,
                        summary = "Control ACK cmd=0x${cmd.toString(16).uppercase()} ok=$ok"
                    )
                }
            }
        }

        // Single-byte battery or status notification fallback
        if (data.size in 1..2) {
            val val0 = data[0].toInt() and 0xFF
            if (val0 in 1..100) {
                return ParsedBleEvent.BatteryUpdate(
                    percent = val0,
                    isCharging = data.size == 2 && (data[1].toInt() and 0xFF) == 1,
                    summary = "Battery status -> $val0%"
                )
            }
        }
        return ParsedBleEvent.RawUnknown("Control RX (${data.size}B): ${data.toHexString()}")
    }

    private fun parseJieliOtaAck(data: ByteArray): ParsedBleEvent {
        // Jieli FE DC BA / FE DC response or single-byte ACK (0x00 / 0x01)
        if (data.size >= 4 && data[0] == 0xFE.toByte() && data[1] == 0xDC.toByte()) {
            val status = data[2].toInt() and 0xFF
            val seq = if (data.size >= 5) HexUtils.u16Le(data, 3) else null
            val ok = status == 0x00 || status == 0x01 || status == 0x02
            return ParsedBleEvent.OtaAck(
                statusByte = status,
                sequence = seq,
                accepted = ok,
                summary = "Jieli OTA ACK status=0x${status.toString(16).uppercase()} seq=${seq ?: "-"}"
            )
        }
        val first = data[0].toInt() and 0xFF
        val accepted = first == 0x00 || first == 0x01 || first == 0xAA
        return ParsedBleEvent.OtaAck(
            statusByte = first,
            sequence = null,
            accepted = accepted,
            summary = "OTA RX (0xAE02): ${data.toHexString()}"
        )
    }

    private fun parseSystemSyncPacket(data: ByteArray): ParsedBleEvent {
        return ParsedBleEvent.RawUnknown("System Sync RX (f0030002): ${data.toHexString()}")
    }

    private fun parseJieliSystemPacket(data: ByteArray): ParsedBleEvent {
        return ParsedBleEvent.RawUnknown("Jieli Sys RX (0xAE3C): ${data.toHexString()}")
    }
}
