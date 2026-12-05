package com.odrewatch.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.odrewatch.app.model.CustomWatchFaceConfig
import com.odrewatch.app.model.WatchFacePreset
import com.odrewatch.app.service.WatchBleService
import com.odrewatch.app.watchface.WatchFaceBinaryExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class WatchViewModel(application: Application) : AndroidViewModel(application) {
    private val bleManager = (application as OdreWatchApp).bleManager

    val connectionStatus = bleManager.connectionStatus
    val connectedDevice = bleManager.connectedDevice
    val discoveredDevices = bleManager.discoveredDevices
    val negotiatedMtu = bleManager.negotiatedMtu
    val healthTelemetry = bleManager.healthTelemetry
    val hexLogs = bleManager.hexLogs
    val deviceSettings = bleManager.deviceSettings
    val notificationRules = bleManager.notificationRules
    val forwardedNotifications = bleManager.forwardedNotifications
    val transferState = bleManager.watchFaceTransferManager.transferState

    private val _customWatchFace = MutableStateFlow(CustomWatchFaceConfig())
    val customWatchFace: StateFlow<CustomWatchFaceConfig> = _customWatchFace.asStateFlow()

    fun hasBlePermissions(): Boolean = bleManager.hasBlePermissions()

    fun scanAndConnect() {
        WatchBleService.ensureStarted(getApplication(), WatchBleService.ACTION_START_SCAN)
    }

    fun connectDirectMac(mac: String) {
        WatchBleService.ensureStarted(getApplication())
        bleManager.connectToAddress(mac)
    }

    fun disconnect() {
        bleManager.disconnect()
    }

    fun syncTime() = bleManager.syncTime()

    fun findWatch() = bleManager.findWatch()

    fun refreshHealth() {
        bleManager.requestBattery()
        bleManager.requestHealthTelemetry()
    }

    fun updateCustomWatchFace(config: CustomWatchFaceConfig) {
        _customWatchFace.value = config
    }

    fun installPresetWatchFace(preset: WatchFacePreset) {
        viewModelScope.launch(Dispatchers.IO) {
            val binary = WatchFaceBinaryExporter.exportPresetToBinary(preset, healthTelemetry.value)
            bleManager.watchFaceTransferManager.transferWatchFaceBinary(
                faceName = preset.name,
                binaryPayload = binary,
                negotiatedMtu = negotiatedMtu.value
            )
        }
    }

    fun installCustomWatchFace(config: CustomWatchFaceConfig) {
        viewModelScope.launch(Dispatchers.IO) {
            val binary = WatchFaceBinaryExporter.exportCustomToBinary(getApplication(), config)
            bleManager.watchFaceTransferManager.transferWatchFaceBinary(
                faceName = "Custom Face",
                binaryPayload = binary,
                negotiatedMtu = negotiatedMtu.value
            )
        }
    }

    fun dismissTransferBanner() {
        bleManager.watchFaceTransferManager.resetState()
    }

    fun toggleNotificationRule(packageName: String) = bleManager.toggleNotificationRule(packageName)

    fun sendTestNotification() {
        bleManager.sendNotificationToWatch(
            packageName = "com.whatsapp",
            appLabel = "WhatsApp",
            title = "ODRE Test",
            body = "Notifikasi WhatsApp berhasil diteruskan ke ITEL ISW-12!"
        )
    }

    fun toggleAlarm(id: Int) = bleManager.toggleAlarm(id)

    fun addAlarm(hour: Int, minute: Int, label: String) = bleManager.addOrUpdateAlarm(hour, minute, label)

    fun updateSedentary(enabled: Boolean, intervalMinutes: Int) =
        bleManager.updateSedentaryReminder(enabled, intervalMinutes)

    fun updateRaiseToWake(enabled: Boolean, sensitivity: Int) =
        bleManager.updateRaiseToWake(enabled, sensitivity)

    fun updateAutoReconnect(enabled: Boolean) = bleManager.updateAutoReconnect(enabled)

    fun updateTargetMac(mac: String) = bleManager.updateTargetMacAddress(mac)

    fun sendCustomHex(serviceUuid: UUID, charUuid: UUID, hexInput: String) =
        bleManager.sendCustomHex(serviceUuid, charUuid, hexInput)

    fun clearLogs() = bleManager.clearLogs()
}
