package com.odrewatch.app.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.odrewatch.app.OdreWatchApp

/**
 * Listens for WhatsApp, Incoming Call, and user-selected app notifications
 * and forwards them to ITEL ISW-12 via f0020003.
 */
class OdreNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (sbn.packageName == packageName) return

        val extras = sbn.notification?.extras ?: return
        val category = sbn.notification?.category
        val isCall = category == Notification.CATEGORY_CALL ||
            sbn.packageName.contains("dialer", ignoreCase = true) ||
            sbn.packageName.contains("telecom", ignoreCase = true) ||
            sbn.packageName.contains("incallui", ignoreCase = true)

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && body.isBlank()) return

        val bleManager = (application as? OdreWatchApp)?.bleManager ?: return
        val effectivePkg = if (isCall) "CALL" else sbn.packageName
        val appLabel = when {
            isCall -> "Panggilan Masuk"
            effectivePkg == "com.whatsapp" -> "WhatsApp"
            effectivePkg == "com.instagram.android" -> "Instagram"
            effectivePkg == "org.telegram.messenger" -> "Telegram"
            effectivePkg == "com.google.android.gm" -> "Gmail"
            effectivePkg == "com.google.android.apps.messaging" -> "Messages"
            else -> effectivePkg.substringAfterLast('.')
        }

        bleManager.sendNotificationToWatch(
            packageName = effectivePkg,
            appLabel = appLabel,
            title = title.ifBlank { appLabel },
            body = body.ifBlank { "Notifikasi baru" }
        )
    }

    companion object {
        fun isEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val component = ComponentName(context, OdreNotificationListenerService::class.java)
            return enabledListeners.contains(component.flattenToString())
        }
    }
}
