package com.odrewatch.app.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odrewatch.app.model.ForwardedNotification
import com.odrewatch.app.model.NotificationRule
import com.odrewatch.app.service.OdreNotificationListenerService
import com.odrewatch.app.ui.theme.AmberEnergy
import com.odrewatch.app.ui.theme.BorderSubtle
import com.odrewatch.app.ui.theme.CardDark
import com.odrewatch.app.ui.theme.CyanPrimary
import com.odrewatch.app.ui.theme.EmeraldPulse
import com.odrewatch.app.ui.theme.ObsidianBg
import com.odrewatch.app.ui.theme.TextPrimary
import com.odrewatch.app.ui.theme.TextSecondary

@Composable
fun NotificationCenterScreen(
    rules: List<NotificationRule>,
    history: List<ForwardedNotification>,
    onToggleRule: (String) -> Unit,
    onSendTestNotification: () -> Unit
) {
    val context = LocalContext.current
    var listenerActive by remember { mutableStateOf(OdreNotificationListenerService.isEnabled(context)) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Notification Center", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "Teruskan WhatsApp, Panggilan Masuk, dan aplikasi pilihan ke f0020003.",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (listenerActive) EmeraldPulse.copy(alpha = 0.1f) else AmberEnergy.copy(alpha = 0.12f)
                ),
                border = BorderStroke(
                    1.dp,
                    if (listenerActive) EmeraldPulse.copy(alpha = 0.45f) else AmberEnergy.copy(alpha = 0.45f)
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (listenerActive) EmeraldPulse else AmberEnergy
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (listenerActive) "Notification Listener Aktif" else "Akses Notification Listener Belum Aktif",
                            color = if (listenerActive) EmeraldPulse else AmberEnergy,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (listenerActive) {
                            "ODRE WATCH siap menangkap notifikasi secara real-time."
                        } else {
                            "Aktifkan 'ODRE WATCH Notification Bridge' di pengaturan Android agar WhatsApp & Panggilan diteruskan ke jam."
                        },
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = ObsidianBg)
                        ) {
                            Text("Buka Pengaturan Akses", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { listenerActive = OdreNotificationListenerService.isEnabled(context) },
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text("Cek Ulang", color = TextPrimary)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Filter Aplikasi & Panggilan", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    rules.forEach { rule ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(rule.displayName, color = TextPrimary, fontWeight = FontWeight.Medium)
                                Text(
                                    "Kode App: 0x${rule.appCode.toInt().and(0xFF).toString(16).padStart(2, '0').uppercase()}",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { onToggleRule(rule.packageName) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onSendTestNotification,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = ObsidianBg)
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kirim Tes Notifikasi WhatsApp ke f0020003", fontWeight = FontWeight.Bold)
            }
        }

        item {
            Text("Riwayat Notifikasi Terkirim", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        if (history.isEmpty()) {
            item {
                Text("Belum ada notifikasi yang diteruskan.", color = TextSecondary, fontSize = 13.sp)
            }
        } else {
            items(history, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.appName} • ${item.title}", color = CyanPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(item.timestamp, color = TextSecondary, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.body, color = TextPrimary, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
