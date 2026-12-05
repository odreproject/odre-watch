package com.odrewatch.app.model

enum class ConnectionStatus {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    DISCOVERING_SERVICES,
    CONFIGURING_NOTIFICATIONS,
    READY
}

data class ScannedWatchDevice(
    val name: String,
    val address: String,
    val rssi: Int
)

data class HealthTelemetry(
    val steps: Int = 0,
    val stepsGoal: Int = 8000,
    val heartRateBpm: Int = 0,
    val sleepMinutes: Int = 0,
    val sleepQuality: String = "--",
    val caloriesKcal: Int = 0,
    val distanceKm: Float = 0f,
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val lastSyncEpochMs: Long = 0L
)

enum class BleLogDirection {
    TX, RX, SYS, ERR
}

data class BleHexLogEntry(
    val id: Long,
    val timestamp: String,
    val direction: BleLogDirection,
    val characteristic: String,
    val hexPayload: String,
    val decodedSummary: String
)

enum class WatchFaceCategory(val label: String) {
    ALL("Semua"),
    GALAXY_STYLE("Galaxy Style"),
    DIGITAL("Digital"),
    ANALOG("Analog"),
    MINIMALIS("Minimalis"),
    FUTURISTIK("Futuristik"),
    SPORTY("Sporty")
}

enum class WatchFaceStyleType {
    GALAXY_ULTRA_ORBIT,
    GALAXY_CHRONOS_PRO,
    NEON_MATRIX_CYBER,
    OBSIDIAN_MINIMAL,
    AERO_CHRONO_SPORT,
    PULSE_DIGITAL_GRID,
    CLASSIC_BAUHAUS_DIAL,
    QUANTUM_RADAR,
    HORIZON_DUAL_TIME,
    TRAIL_PRO_TELEMETRY
}

data class WatchFacePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: WatchFaceCategory,
    val primaryHex: Long,
    val secondaryHex: Long,
    val backgroundHex: Long,
    val styleType: WatchFaceStyleType
)

enum class CustomClockStyle(val label: String) {
    DIGITAL_BOLD("Digital Bold"),
    DIGITAL_NEON("Digital Neon"),
    ANALOG_CLASSIC("Analog Classic"),
    ANALOG_MINIMAL("Analog Minimal")
}

data class CustomWatchFaceConfig(
    val backgroundUri: String? = null,
    val clockStyle: CustomClockStyle = CustomClockStyle.DIGITAL_BOLD,
    val offsetXFraction: Float = 0.5f,
    val offsetYFraction: Float = 0.5f,
    val accentColorArgb: Long = 0xFF38BDF8,
    val showDate: Boolean = true,
    val showSeconds: Boolean = true
)

sealed interface WatchFaceTransferState {
    data object Idle : WatchFaceTransferState
    data class Preparing(val faceName: String) : WatchFaceTransferState
    data class Transferring(
        val faceName: String,
        val progress: Float,
        val bytesSent: Int,
        val totalBytes: Int
    ) : WatchFaceTransferState

    data class Verifying(val faceName: String) : WatchFaceTransferState
    data class Completed(val faceName: String) : WatchFaceTransferState
    data class Failed(val faceName: String, val reason: String) : WatchFaceTransferState
}

data class WatchAlarm(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val label: String,
    val daysMask: Int = 0b01111111
)

data class DeviceSettingsState(
    val alarms: List<WatchAlarm> = listOf(
        WatchAlarm(1, 6, 30, true, "Bangun Pagi", 0b00111110),
        WatchAlarm(2, 12, 0, false, "Istirahat Siang", 0b01111111),
        WatchAlarm(3, 22, 0, false, "Waktu Tidur", 0b01111111)
    ),
    val sedentaryEnabled: Boolean = true,
    val sedentaryIntervalMinutes: Int = 60,
    val sedentaryStartHour: Int = 8,
    val sedentaryEndHour: Int = 21,
    val raiseToWakeEnabled: Boolean = true,
    val raiseToWakeSensitivity: Int = 2,
    val autoReconnect: Boolean = true,
    val targetMacAddress: String = "0C:D2:99:76:8D:EF"
)

data class NotificationRule(
    val packageName: String,
    val displayName: String,
    val appCode: Byte,
    val enabled: Boolean
)

data class ForwardedNotification(
    val id: Long,
    val appName: String,
    val title: String,
    val body: String,
    val timestamp: String,
    val delivered: Boolean
)
