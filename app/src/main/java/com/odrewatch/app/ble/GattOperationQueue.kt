package com.odrewatch.app.ble

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Serializes all Android BLE GATT operations (CCCD writes, characteristic writes, reads)
 * so concurrent operations never collide with GATT_BUSY / dropped requests.
 */
class GattOperationQueue {
    private val mutex = Mutex()
    @Volatile
    private var activeCompletion: CompletableDeferred<Boolean>? = null

    suspend fun writeDescriptor(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        value: ByteArray,
        timeoutMs: Long = 4000L
    ): Boolean = executeSerialized(timeoutMs) {
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, value) == BluetoothGatt.GATT_SUCCESS
        } else {
            descriptor.value = value
            gatt.writeDescriptor(descriptor)
        }
    }

    suspend fun writeCharacteristic(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        payload: ByteArray,
        writeType: Int,
        timeoutMs: Long = 4000L
    ): Boolean = executeSerialized(timeoutMs) {
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, payload, writeType) == BluetoothGatt.GATT_SUCCESS
        } else {
            characteristic.writeType = writeType
            characteristic.value = payload
            gatt.writeCharacteristic(characteristic)
        }
    }

    suspend fun readCharacteristic(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
        timeoutMs: Long = 4000L
    ): Boolean = executeSerialized(timeoutMs) {
        @Suppress("DEPRECATION")
        gatt.readCharacteristic(characteristic)
    }

    fun onOperationCompleted(success: Boolean) {
        activeCompletion?.complete(success)
    }

    fun reset() {
        activeCompletion?.complete(false)
        activeCompletion = null
    }

    private suspend fun executeSerialized(
        timeoutMs: Long,
        initiate: () -> Boolean
    ): Boolean = mutex.withLock {
        val deferred = CompletableDeferred<Boolean>()
        activeCompletion = deferred
        val started = try {
            initiate()
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalStateException) {
            false
        }
        if (!started) {
            activeCompletion = null
            return@withLock false
        }
        val result = withTimeoutOrNull(timeoutMs) { deferred.await() } ?: false
        if (activeCompletion === deferred) {
            activeCompletion = null
        }
        result
    }
}
