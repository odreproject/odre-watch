package com.odrewatch.app.ble

import java.util.UUID

/**
 * Verified BLE GATT UUIDs and device constants for Itel ISW-12.
 */
object BleConstants {
    const val TARGET_DEVICE_NAME = "ITEL ISW-12"
    const val EXAMPLE_MAC_ADDRESS = "0C:D2:99:76:8D:EF"
    const val REQUESTED_MTU = 512

    // Standard Client Characteristic Configuration Descriptor (0x2902)
    val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    // 1. Main Control & Notification Service
    val SERVICE_MAIN_CONTROL: UUID = UUID.fromString("f0020001-0451-4000-b000-000000000000")
    val CHAR_MAIN_NOTIFY_RX: UUID = UUID.fromString("f0020002-0451-4000-b000-000000000000")
    val CHAR_MAIN_WRITE_TX: UUID = UUID.fromString("f0020003-0451-4000-b000-000000000000")

    // 2. System Sync Service
    val SERVICE_SYSTEM_SYNC: UUID = UUID.fromString("f0030001-0451-4000-b000-000000000000")
    val CHAR_SYNC_NOTIFY_WRITE: UUID = UUID.fromString("f0030002-0451-4000-b000-000000000000")
    val CHAR_SYNC_WRITE: UUID = UUID.fromString("f0030003-0451-4000-b000-000000000000")

    // 3. Health & Telemetry Service
    val SERVICE_HEALTH_TELEMETRY: UUID = UUID.fromString("f0080001-0451-4000-b000-000000000000")
    val CHAR_HEALTH_NOTIFY_RX: UUID = UUID.fromString("f0080002-0451-4000-b000-000000000000")
    val CHAR_HEALTH_WRITE_TX: UUID = UUID.fromString("f0080003-0451-4000-b000-000000000000")

    // 4. Jieli OTA / Watch Face Transfer Service
    val SERVICE_JIELI_OTA: UUID = UUID.fromString("0000ae00-0000-1000-8000-00805f9b34fb")
    val CHAR_JIELI_OTA_WRITE_TX: UUID = UUID.fromString("0000ae01-0000-1000-8000-00805f9b34fb")
    val CHAR_JIELI_OTA_NOTIFY_RX: UUID = UUID.fromString("0000ae02-0000-1000-8000-00805f9b34fb")

    // 5. Jieli System Control Service
    val SERVICE_JIELI_SYSTEM: UUID = UUID.fromString("0000ae3a-0000-1000-8000-00805f9b34fb")
    val CHAR_JIELI_SYS_WRITE_TX: UUID = UUID.fromString("0000ae3b-0000-1000-8000-00805f9b34fb")
    val CHAR_JIELI_SYS_NOTIFY_RX: UUID = UUID.fromString("0000ae3c-0000-1000-8000-00805f9b34fb")

    val MANDATORY_NOTIFY_CHARACTERISTICS: List<Pair<UUID, UUID>> = listOf(
        SERVICE_MAIN_CONTROL to CHAR_MAIN_NOTIFY_RX,
        SERVICE_HEALTH_TELEMETRY to CHAR_HEALTH_NOTIFY_RX,
        SERVICE_JIELI_OTA to CHAR_JIELI_OTA_NOTIFY_RX
    )

    val OPTIONAL_NOTIFY_CHARACTERISTICS: List<Pair<UUID, UUID>> = listOf(
        SERVICE_SYSTEM_SYNC to CHAR_SYNC_NOTIFY_WRITE,
        SERVICE_JIELI_SYSTEM to CHAR_JIELI_SYS_NOTIFY_RX
    )

    val WRITABLE_CONSOLE_TARGETS: List<Pair<String, Pair<UUID, UUID>>> = listOf(
        "f0020003 (Main Control TX)" to (SERVICE_MAIN_CONTROL to CHAR_MAIN_WRITE_TX),
        "f0030002 (System Sync RX/TX)" to (SERVICE_SYSTEM_SYNC to CHAR_SYNC_NOTIFY_WRITE),
        "f0030003 (System Sync TX)" to (SERVICE_SYSTEM_SYNC to CHAR_SYNC_WRITE),
        "f0080003 (Health Telemetry TX)" to (SERVICE_HEALTH_TELEMETRY to CHAR_HEALTH_WRITE_TX),
        "0xAE01 (Jieli OTA/WatchFace TX)" to (SERVICE_JIELI_OTA to CHAR_JIELI_OTA_WRITE_TX),
        "0xAE3B (Jieli System Ctrl TX)" to (SERVICE_JIELI_SYSTEM to CHAR_JIELI_SYS_WRITE_TX)
    )

    fun shortLabel(uuid: UUID): String {
        return when (uuid) {
            CHAR_MAIN_NOTIFY_RX -> "f0020002"
            CHAR_MAIN_WRITE_TX -> "f0020003"
            CHAR_SYNC_NOTIFY_WRITE -> "f0030002"
            CHAR_SYNC_WRITE -> "f0030003"
            CHAR_HEALTH_NOTIFY_RX -> "f0080002"
            CHAR_HEALTH_WRITE_TX -> "f0080003"
            CHAR_JIELI_OTA_WRITE_TX -> "0xAE01"
            CHAR_JIELI_OTA_NOTIFY_RX -> "0xAE02"
            CHAR_JIELI_SYS_WRITE_TX -> "0xAE3B"
            CHAR_JIELI_SYS_NOTIFY_RX -> "0xAE3C"
            else -> uuid.toString().take(8)
        }
    }
}
