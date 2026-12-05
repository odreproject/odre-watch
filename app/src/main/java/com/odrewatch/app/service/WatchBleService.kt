package com.odrewatch.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.odrewatch.app.MainActivity
import com.odrewatch.app.OdreWatchApp
import com.odrewatch.app.R
import com.odrewatch.app.model.ConnectionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Foreground Service keeping the BLE GATT connection and auto-reconnect alive
 * for ITEL ISW-12 even when the app UI is in the background.
 */
class WatchBleService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(ConnectionStatus.DISCONNECTED, 0))

        val bleManager = (application as OdreWatchApp).bleManager
        serviceScope.launch {
            combine(bleManager.connectionStatus, bleManager.healthTelemetry) { status, health ->
                status to health.batteryPercent
            }.collect { (status, battery) ->
                val manager = getSystemService(NotificationManager::class.java)
                manager?.notify(NOTIFICATION_ID, buildNotification(status, battery))
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val bleManager = (application as OdreWatchApp).bleManager
        when (intent?.action) {
            ACTION_START_SCAN -> bleManager.startAutoScan(autoConnectMatch = true)
            ACTION_DISCONNECT -> bleManager.disconnect()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.ble_service_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.ble_service_channel_desc)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(status: ConnectionStatus, batteryPercent: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingOpen = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = when (status) {
            ConnectionStatus.READY -> "Terhubung ke ITEL ISW-12 • Baterai $batteryPercent%"
            ConnectionStatus.SCANNING -> "Memindai ITEL ISW-12..."
            ConnectionStatus.CONNECTING,
            ConnectionStatus.DISCOVERING_SERVICES,
            ConnectionStatus.CONFIGURING_NOTIFICATIONS -> "Menyiapkan koneksi GATT..."
            ConnectionStatus.DISCONNECTED -> "Siap menghubungkan ITEL ISW-12"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("ODRE WATCH")
            .setContentText(statusText)
            .setContentIntent(pendingOpen)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "odre_watch_ble_channel"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_START_SCAN = "com.odrewatch.app.ACTION_START_SCAN"
        const val ACTION_DISCONNECT = "com.odrewatch.app.ACTION_DISCONNECT"

        fun ensureStarted(context: Context, action: String? = null) {
            val intent = Intent(context, WatchBleService::class.java).apply {
                this.action = action
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
