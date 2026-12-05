package com.odrewatch.app.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.odrewatch.app.ble.HexUtils.toHexString
import com.odrewatch.app.model.BleHexLogEntry
import com.odrewatch.app.model.BleLogDirection
import com.odrewatch.app.model.ConnectionStatus
import com.odrewatch.app.model.DeviceSettingsState
import com.odrewatch.app.model.ForwardedNotification
import com.odrewatch.app.model.HealthTelemetry
import com.odrewatch.app.model.NotificationRule
import com.odrewatch.app.model.ScannedWatchDevice
import com.odrewatch.app.model.WatchAlarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

@SuppressLint("MissingPermission")
class BleManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val bluetoothManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? get() = bluetoothManager.adapter
    private val gattQueue = GattOperationQueue()
    private val logIdGen = AtomicLong(1L)
    private val notifIdGen = AtomicLong(1L)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    private var activeGatt: BluetoothGatt? = null
    private var scanTimeoutJob: Job? = null
    private var reconnectJob: Job? = null
    private var userInitiatedDisconnect = false
    private var lastConnectedAddress: String? = null

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _connectedDevice = MutableStateFlow<ScannedWatchDevice?>(null)
    val connectedDevice: StateFlow<ScannedWatchDevice?> = _connectedDevice.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<ScannedWatchDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<ScannedWatchDevice>> = _discoveredDevices.asStateFlow()

    private val _negotiatedMtu = MutableStateFlow(23)
    val negotiatedMtu: StateFlow<Int> = _negotiatedMtu.asStateFlow()

    private val _healthTelemetry = MutableStateFlow(
        HealthTelemetry(
            steps = 4820,
            stepsGoal = 8000,
            heartRateBpm = 74,
            sleepMinutes = 435,
            sleepQuality = "Baik",
            caloriesKcal = 214,
            distanceKm = 3.47f,
            batteryPercent = 86,
            isCharging = false
        )
    )
    val healthTelemetry: StateFlow<HealthTelemetry> = _healthTelemetry.asStateFlow()

    private val _hexLogs = MutableStateFlow<List<BleHexLogEntry>>(emptyList())
    val hexLogs: StateFlow<List<BleHexLogEntry>> = _hexLogs.asStateFlow()

    private val _deviceSettings = MutableStateFlow(DeviceSettingsState())
    val deviceSettings: StateFlow<DeviceSettingsState> = _deviceSettings.asStateFlow()

    private val _notificationRules = MutableStateFlow(
        listOf(
            NotificationRule("com.whatsapp", "WhatsApp", 0x01, true),
            NotificationRule("CALL", "Panggilan Masuk", 0x02, true),
            NotificationRule("com.google.android.apps.messaging", "SMS / Messages", 0x03, true),
            NotificationRule("com.instagram.android", "Instagram", 0x04, true),
            NotificationRule("org.telegram.messenger", "Telegram", 0x05, true),
            NotificationRule("com.google.android.gm", "Gmail", 0x06, false)
        )
    )
    val notificationRules: StateFlow<List<NotificationRule>> = _notificationRules.asStateFlow()

    private val _forwardedNotifications = MutableStateFlow<List<ForwardedNotification>>(emptyList())
    val forwardedNotifications: StateFlow<List<ForwardedNotification>> = _forwardedNotifications.asStateFlow()

    val watchFaceTransferManager = WatchFaceTransferManager { packet, summary ->
        writeCharacteristic(
            serviceUuid = BleConstants.SERVICE_JIELI_OTA,
            charUuid = BleConstants.CHAR_JIELI_OTA_WRITE_TX,
            payload = packet,
            writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE,
            summary = summary
        )
    }

    init {
        appendLog(
            BleLogDirection.SYS,
            "INIT",
            byteArrayOf(),
            "ODRE WATCH BLE Engine siap (Target: ${BleConstants.TARGET_DEVICE_NAME})"
        )
    }

    fun hasBlePermissions(): Boolean {
        val required = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        return required.all {
            ContextCompat.checkSelfPermission(appContext, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    fun startAutoScan(autoConnectMatch: Boolean = true) {
        if (!hasBlePermissions()) {
            appendLog(BleLogDirection.ERR, "PERM", byteArrayOf(), "Izin Bluetooth/Lokasi belum diberikan")
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            appendLog(BleLogDirection.ERR, "BLE", byteArrayOf(), "Bluetooth tidak aktif")
            return
        }

        stopScan()
        userInitiatedDisconnect = false
        _discoveredDevices.value = emptyList()
        _connectionStatus.value = ConnectionStatus.SCANNING
        appendLog(BleLogDirection.SYS, "SCAN", byteArrayOf(), "Memindai ${BleConstants.TARGET_DEVICE_NAME}...")

        val scanner = adapter.bluetoothLeScanner ?: run {
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            appendLog(BleLogDirection.ERR, "SCAN", byteArrayOf(), "BluetoothLeScanner tidak tersedia")
            return
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        // Filter primarily by target device name; also keep broad fallback in callback
        val filters = listOf(
            ScanFilter.Builder().setDeviceName(BleConstants.TARGET_DEVICE_NAME).build()
        )

        try {
            scanner.startScan(filters, settings, createScanCallback(autoConnectMatch))
        } catch (e: SecurityException) {
            appendLog(BleLogDirection.ERR, "SCAN", byteArrayOf(), "SecurityException: ${e.message}")
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
            return
        }

        scanTimeoutJob?.cancel()
        scanTimeoutJob = scope.launch {
            delay(14_000L)
            if (_connectionStatus.value == ConnectionStatus.SCANNING) {
                stopScan()
                appendLog(BleLogDirection.SYS, "SCAN", byteArrayOf(), "Pemindaian selesai (${_discoveredDevices.value.size} perangkat ditemukan)")
            }
        }
    }

    private var activeScanCallback: ScanCallback? = null

    private fun createScanCallback(autoConnectMatch: Boolean): ScanCallback {
        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device ?: return
                val name = result.scanRecord?.deviceName ?: device.name ?: "Unknown BLE"
                val address = device.address ?: return
                val isTarget = name.equals(BleConstants.TARGET_DEVICE_NAME, ignoreCase = true) ||
                    address.equals(_deviceSettings.value.targetMacAddress, ignoreCase = true)

                if (!isTarget) return

                val entry = ScannedWatchDevice(name = name, address = address, rssi = result.rssi)
                _discoveredDevices.update { current ->
                    (current.filterNot { it.address == address } + entry).sortedByDescending { it.rssi }
                }

                if (autoConnectMatch && _connectionStatus.value == ConnectionStatus.SCANNING) {
                    appendLog(BleLogDirection.SYS, "SCAN", byteArrayOf(), "Target ditemukan: $name ($address), RSSI=${result.rssi}")
                    stopScan()
                    connectToAddress(address)
                }
            }

            override fun onScanFailed(errorCode: Int) {
                appendLog(BleLogDirection.ERR, "SCAN", byteArrayOf(), "Scan gagal (error=$errorCode)")
                _connectionStatus.value = ConnectionStatus.DISCONNECTED
            }
        }
        activeScanCallback = cb
        return cb
    }

    fun stopScan() {
        scanTimeoutJob?.cancel()
        scanTimeoutJob = null
        val cb = activeScanCallback ?: return
        activeScanCallback = null
        try {
            if (hasBlePermissions()) {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(cb)
            }
        } catch (_: Exception) {
        }
        if (_connectionStatus.value == ConnectionStatus.SCANNING) {
            _connectionStatus.value = ConnectionStatus.DISCONNECTED
        }
    }

    fun connectToAddress(address: String) {
        if (!hasBlePermissions()) {
            appendLog(BleLogDirection.ERR, "CONN", byteArrayOf(), "Izin BLUETOOTH_CONNECT belum aktif")
            return
        }
        val adapter = bluetoothAdapter ?: return
        val device: BluetoothDevice = try {
            adapter.getRemoteDevice(address)
        } catch (e: IllegalArgumentException) {
            appendLog(BleLogDirection.ERR, "CONN", byteArrayOf(), "MAC Address tidak valid: $address")
            return
        }

        stopScan()
        reconnectJob?.cancel()
        userInitiatedDisconnect = false
        lastConnectedAddress = address
        _connectionStatus.value = ConnectionStatus.CONNECTING
        _connectedDevice.value = ScannedWatchDevice(
            name = device.name ?: BleConstants.TARGET_DEVICE_NAME,
            address = address,
            rssi = -60
        )
        appendLog(BleLogDirection.SYS, "CONN", byteArrayOf(), "Menghubungkan ke $address...")

        activeGatt?.close()
        activeGatt = device.connectGatt(appContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    fun disconnect() {
        userInitiatedDisconnect = true
        reconnectJob?.cancel()
        stopScan()
        gattQueue.reset()
        activeGatt?.disconnect()
        activeGatt?.close()
        activeGatt = null
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
        appendLog(BleLogDirection.SYS, "CONN", byteArrayOf(), "Koneksi diputuskan oleh pengguna")
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                _connectionStatus.value = ConnectionStatus.DISCOVERING_SERVICES
                appendLog(BleLogDirection.SYS, "GATT", byteArrayOf(), "Terhubung! Meminta MTU ${BleConstants.REQUESTED_MTU} bytes...")
                val mtuRequested = try {
                    gatt.requestMtu(BleConstants.REQUESTED_MTU)
                } catch (_: SecurityException) {
                    false
                }
                if (!mtuRequested) {
                    gatt.discoverServices()
                }
            } else {
                gattQueue.reset()
                gatt.close()
                if (activeGatt === gatt) {
                    activeGatt = null
                }
                _connectionStatus.value = ConnectionStatus.DISCONNECTED
                appendLog(BleLogDirection.ERR, "GATT", byteArrayOf(), "Terputus (status=$status, newState=$newState)")
                if (!userInitiatedDisconnect && _deviceSettings.value.autoReconnect) {
                    scheduleAutoReconnect()
                }
            }
        }

        override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
            _negotiatedMtu.value = mtu
            appendLog(BleLogDirection.SYS, "MTU", byteArrayOf(), "MTU aktif: $mtu bytes (status=$status). Menemukan GATT Services...")
            gatt.discoverServices()
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                appendLog(BleLogDirection.ERR, "GATT", byteArrayOf(), "Service discovery gagal (status=$status)")
                return
            }
            _connectionStatus.value = ConnectionStatus.CONFIGURING_NOTIFICATIONS
            appendLog(BleLogDirection.SYS, "GATT", byteArrayOf(), "Ditemukan ${gatt.services.size} GATT service. Mengaktifkan CCCD 0x2902 berurutan...")

            scope.launch {
                enableAllNotificationsSequentially(gatt)
                _connectionStatus.value = ConnectionStatus.READY
                appendLog(BleLogDirection.SYS, "READY", byteArrayOf(), "ITEL ISW-12 siap digunakan!")
                // Auto-sync time and request initial battery + telemetry
                syncTime()
                delay(150)
                requestBattery()
                delay(150)
                requestHealthTelemetry()
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            gattQueue.onOperationCompleted(status == BluetoothGatt.GATT_SUCCESS)
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            gattQueue.onOperationCompleted(status == BluetoothGatt.GATT_SUCCESS)
        }

        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                handleIncomingData(characteristic.uuid, value)
            }
            gattQueue.onOperationCompleted(status == BluetoothGatt.GATT_SUCCESS)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && status == BluetoothGatt.GATT_SUCCESS) {
                @Suppress("DEPRECATION")
                handleIncomingData(characteristic.uuid, characteristic.value ?: byteArrayOf())
            }
            gattQueue.onOperationCompleted(status == BluetoothGatt.GATT_SUCCESS)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleIncomingData(characteristic.uuid, value)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                @Suppress("DEPRECATION")
                handleIncomingData(characteristic.uuid, characteristic.value ?: byteArrayOf())
            }
        }
    }

    private suspend fun enableAllNotificationsSequentially(gatt: BluetoothGatt) {
        val targets = BleConstants.MANDATORY_NOTIFY_CHARACTERISTICS + BleConstants.OPTIONAL_NOTIFY_CHARACTERISTICS
        for ((serviceUuid, charUuid) in targets) {
            val service = gatt.getService(serviceUuid)
            val char = service?.getCharacteristic(charUuid)
            if (char == null) {
                val isMandatory = BleConstants.MANDATORY_NOTIFY_CHARACTERISTICS.any { it.second == charUuid }
                if (isMandatory) {
                    appendLog(BleLogDirection.ERR, BleConstants.shortLabel(charUuid), byteArrayOf(), "Characteristic tidak ditemukan di jam")
                }
                continue
            }

            gatt.setCharacteristicNotification(char, true)
            val cccd = char.getDescriptor(BleConstants.CCCD_UUID)
            if (cccd != null) {
                val ok = gattQueue.writeDescriptor(
                    gatt = gatt,
                    descriptor = cccd,
                    value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                )
                appendLog(
                    if (ok) BleLogDirection.SYS else BleLogDirection.ERR,
                    BleConstants.shortLabel(charUuid),
                    BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE,
                    if (ok) "CCCD 0x2902 aktif" else "Gagal mengaktifkan CCCD 0x2902"
                )
            }
        }
    }

    private fun handleIncomingData(charUuid: UUID, data: ByteArray) {
        val event = BleProtocolParser.parse(charUuid, data)
        appendLog(
            BleLogDirection.RX,
            BleConstants.shortLabel(charUuid),
            data,
            event.summary
        )

        when (event) {
            is ParsedBleEvent.HealthUpdate -> {
                _healthTelemetry.update { current ->
                    current.copy(
                        steps = event.steps ?: current.steps,
                        heartRateBpm = event.heartRateBpm ?: current.heartRateBpm,
                        sleepMinutes = event.sleepMinutes ?: current.sleepMinutes,
                        caloriesKcal = event.caloriesKcal ?: current.caloriesKcal,
                        distanceKm = event.distanceKm ?: current.distanceKm,
                        lastSyncEpochMs = System.currentTimeMillis()
                    )
                }
            }
            is ParsedBleEvent.BatteryUpdate -> {
                _healthTelemetry.update {
                    it.copy(
                        batteryPercent = event.percent,
                        isCharging = event.isCharging,
                        lastSyncEpochMs = System.currentTimeMillis()
                    )
                }
            }
            is ParsedBleEvent.OtaAck -> {
                watchFaceTransferManager.onOtaAckReceived(event)
            }
            else -> Unit
        }
    }

    private fun scheduleAutoReconnect() {
        val address = lastConnectedAddress ?: _deviceSettings.value.targetMacAddress
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            var attempt = 1
            while (!userInitiatedDisconnect && _connectionStatus.value == ConnectionStatus.DISCONNECTED && attempt <= 5) {
                val delayMs = (attempt * 2500L).coerceAtMost(12_000L)
                appendLog(BleLogDirection.SYS, "RECONN", byteArrayOf(), "Auto-reconnect #$attempt dalam ${delayMs / 1000}s...")
                delay(delayMs)
                if (!userInitiatedDisconnect && _connectionStatus.value == ConnectionStatus.DISCONNECTED) {
                    connectToAddress(address)
                    break
                }
                attempt++
            }
        }
    }

    suspend fun writeCharacteristic(
        serviceUuid: UUID,
        charUuid: UUID,
        payload: ByteArray,
        writeType: Int = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE,
        summary: String = ""
    ): Boolean {
        val gatt = activeGatt
        val label = BleConstants.shortLabel(charUuid)
        if (gatt == null) {
            appendLog(BleLogDirection.ERR, label, payload, "Tidak terhubung (${summary.ifBlank { "TX batal" }})")
            return false
        }
        val char = gatt.getService(serviceUuid)?.getCharacteristic(charUuid)
        if (char == null) {
            appendLog(BleLogDirection.ERR, label, payload, "Characteristic tidak ditemukan")
            return false
        }
        val ok = gattQueue.writeCharacteristic(gatt, char, payload, writeType)
        appendLog(
            if (ok) BleLogDirection.TX else BleLogDirection.ERR,
            label,
            payload,
            summary.ifBlank { if (ok) "Terkirim" else "Gagal menulis GATT" }
        )
        return ok
    }

    // --- High-level Watch Commands ---

    fun syncTime() {
        scope.launch {
            val packet = BleCommandBuilder.buildSyncTimePacket(Calendar.getInstance())
            writeCharacteristic(
                BleConstants.SERVICE_MAIN_CONTROL,
                BleConstants.CHAR_MAIN_WRITE_TX,
                packet,
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE,
                "Sync Time otomatis"
            )
            // Also mirror to System Sync service if available
            writeCharacteristic(
                BleConstants.SERVICE_SYSTEM_SYNC,
                BleConstants.CHAR_SYNC_WRITE,
                packet,
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
                "Sync Time (f0030003)"
            )
        }
    }

    fun findWatch() {
        scope.launch {
            val packet = BleCommandBuilder.buildFindWatchPacket(5)
            writeCharacteristic(
                BleConstants.SERVICE_MAIN_CONTROL,
                BleConstants.CHAR_MAIN_WRITE_TX,
                packet,
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE,
                "Find Watch (Getar 5 detik)"
            )
        }
    }

    fun requestBattery() {
        scope.launch {
            writeCharacteristic(
                BleConstants.SERVICE_MAIN_CONTROL,
                BleConstants.CHAR_MAIN_WRITE_TX,
                BleCommandBuilder.buildRequestBatteryPacket(),
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE,
                "Request Battery"
            )
        }
    }

    fun requestHealthTelemetry() {
        scope.launch {
            writeCharacteristic(
                BleConstants.SERVICE_HEALTH_TELEMETRY,
                BleConstants.CHAR_HEALTH_WRITE_TX,
                BleCommandBuilder.buildRequestHealthTelemetryPacket(),
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE,
                "Request Health Telemetry"
            )
        }
    }

    fun sendNotificationToWatch(packageName: String, appLabel: String, title: String, body: String) {
        val rule = _notificationRules.value.firstOrNull { it.packageName == packageName }
        if (rule != null && !rule.enabled) return

        val appCode = rule?.appCode ?: 0x09.toByte()
        scope.launch {
            val packets = BleCommandBuilder.buildNotificationPackets(
                appCode = appCode,
                title = title,
                body = body,
                mtu = _negotiatedMtu.value
            )
            var allSent = true
            for ((idx, pkt) in packets.withIndex()) {
                val ok = writeCharacteristic(
                    BleConstants.SERVICE_MAIN_CONTROL,
                    BleConstants.CHAR_MAIN_WRITE_TX,
                    pkt,
                    BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE,
                    "Notifikasi $appLabel [${idx + 1}/${packets.size}]: $title"
                )
                if (!ok) allSent = false
                delay(30)
            }
            _forwardedNotifications.update { current ->
                val item = ForwardedNotification(
                    id = notifIdGen.getAndIncrement(),
                    appName = appLabel,
                    title = title,
                    body = body,
                    timestamp = timeFormatter.format(Date()),
                    delivered = allSent
                )
                (listOf(item) + current).take(50)
            }
        }
    }

    fun sendCustomHex(serviceUuid: UUID, charUuid: UUID, hexInput: String) {
        val bytes = HexUtils.parseHexString(hexInput)
        if (bytes == null) {
            appendLog(BleLogDirection.ERR, BleConstants.shortLabel(charUuid), byteArrayOf(), "Format hex tidak valid: $hexInput")
            return
        }
        scope.launch {
            val writeType = if (charUuid == BleConstants.CHAR_MAIN_WRITE_TX ||
                charUuid == BleConstants.CHAR_JIELI_OTA_WRITE_TX
            ) {
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            } else {
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            }
            writeCharacteristic(serviceUuid, charUuid, bytes, writeType, "Custom Hex Console")
        }
    }

    // --- Settings Mutations & Dispatch ---

    fun toggleAlarm(alarmId: Int) {
        var updatedAlarm: WatchAlarm? = null
        _deviceSettings.update { state ->
            val newList = state.alarms.map {
                if (it.id == alarmId) {
                    it.copy(enabled = !it.enabled).also { al -> updatedAlarm = al }
                } else it
            }
            state.copy(alarms = newList)
        }
        updatedAlarm?.let { alarm ->
            scope.launch {
                writeCharacteristic(
                    BleConstants.SERVICE_SYSTEM_SYNC,
                    BleConstants.CHAR_SYNC_WRITE,
                    BleCommandBuilder.buildAlarmPacket(alarm),
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
                    "Update Alarm #${alarm.id} (%02d:%02d, active=${alarm.enabled})".format(alarm.hour, alarm.minute)
                )
            }
        }
    }

    fun addOrUpdateAlarm(hour: Int, minute: Int, label: String) {
        val nextId = (_deviceSettings.value.alarms.maxOfOrNull { it.id } ?: 0) + 1
        val newAlarm = WatchAlarm(id = nextId, hour = hour, minute = minute, enabled = true, label = label)
        _deviceSettings.update { it.copy(alarms = (it.alarms + newAlarm).take(6)) }
        scope.launch {
            writeCharacteristic(
                BleConstants.SERVICE_SYSTEM_SYNC,
                BleConstants.CHAR_SYNC_WRITE,
                BleCommandBuilder.buildAlarmPacket(newAlarm),
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
                "Tambah Alarm #${newAlarm.id} (%02d:%02d)".format(hour, minute)
            )
        }
    }

    fun updateSedentaryReminder(enabled: Boolean, intervalMinutes: Int) {
        _deviceSettings.update {
            it.copy(sedentaryEnabled = enabled, sedentaryIntervalMinutes = intervalMinutes)
        }
        val state = _deviceSettings.value
        scope.launch {
            writeCharacteristic(
                BleConstants.SERVICE_SYSTEM_SYNC,
                BleConstants.CHAR_SYNC_WRITE,
                BleCommandBuilder.buildSedentaryPacket(
                    enabled,
                    intervalMinutes,
                    state.sedentaryStartHour,
                    state.sedentaryEndHour
                ),
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
                "Sedentary Reminder: ${if (enabled) "ON ($intervalMinutes m)" else "OFF"}"
            )
        }
    }

    fun updateRaiseToWake(enabled: Boolean, sensitivity: Int = _deviceSettings.value.raiseToWakeSensitivity) {
        _deviceSettings.update {
            it.copy(raiseToWakeEnabled = enabled, raiseToWakeSensitivity = sensitivity)
        }
        scope.launch {
            writeCharacteristic(
                BleConstants.SERVICE_SYSTEM_SYNC,
                BleConstants.CHAR_SYNC_WRITE,
                BleCommandBuilder.buildRaiseToWakePacket(enabled, sensitivity),
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
                "Raise-to-Wake: ${if (enabled) "ON (Lv.$sensitivity)" else "OFF"}"
            )
        }
    }

    fun updateAutoReconnect(enabled: Boolean) {
        _deviceSettings.update { it.copy(autoReconnect = enabled) }
    }

    fun updateTargetMacAddress(mac: String) {
        _deviceSettings.update { it.copy(targetMacAddress = mac.trim().uppercase()) }
    }

    fun toggleNotificationRule(packageName: String) {
        _notificationRules.update { list ->
            list.map { if (it.packageName == packageName) it.copy(enabled = !it.enabled) else it }
        }
    }

    fun clearLogs() {
        _hexLogs.value = emptyList()
    }

    private fun appendLog(
        direction: BleLogDirection,
        characteristic: String,
        payload: ByteArray,
        summary: String
    ) {
        val entry = BleHexLogEntry(
            id = logIdGen.getAndIncrement(),
            timestamp = timeFormatter.format(Date()),
            direction = direction,
            characteristic = characteristic,
            hexPayload = payload.toHexString(),
            decodedSummary = summary
        )
        _hexLogs.update { current -> (listOf(entry) + current).take(250) }
    }
}
