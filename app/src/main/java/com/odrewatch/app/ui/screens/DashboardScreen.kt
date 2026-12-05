package com.odrewatch.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odrewatch.app.ble.BleConstants
import com.odrewatch.app.model.ConnectionStatus
import com.odrewatch.app.model.HealthTelemetry
import com.odrewatch.app.model.ScannedWatchDevice
import com.odrewatch.app.ui.components.ConnectionStatusPill
import com.odrewatch.app.ui.components.StatMetricCard
import com.odrewatch.app.ui.theme.AmberEnergy
import com.odrewatch.app.ui.theme.BorderSubtle
import com.odrewatch.app.ui.theme.CardDark
import com.odrewatch.app.ui.theme.CardElevated
import com.odrewatch.app.ui.theme.CoralHeart
import com.odrewatch.app.ui.theme.CyanPrimary
import com.odrewatch.app.ui.theme.EmeraldPulse
import com.odrewatch.app.ui.theme.ObsidianBg
import com.odrewatch.app.ui.theme.TextPrimary
import com.odrewatch.app.ui.theme.TextSecondary
import com.odrewatch.app.ui.theme.VioletSleep

@Composable
fun DashboardScreen(
    connectionStatus: ConnectionStatus,
    connectedDevice: ScannedWatchDevice?,
    discoveredDevices: List<ScannedWatchDevice>,
    negotiatedMtu: Int,
    telemetry: HealthTelemetry,
    hasBlePermissions: Boolean,
    targetMacAddress: String,
    onRequestPermissions: () -> Unit,
    onScanAndConnect: () -> Unit,
    onConnectMac: (String) -> Unit,
    onDisconnect: () -> Unit,
    onSyncTime: () -> Unit,
    onFindWatch: () -> Unit,
    onRefreshHealth: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ODRE WATCH",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Pendamping Pintar ITEL ISW-12",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
                ConnectionStatusPill(status = connectionStatus)
            }
        }

        if (!hasBlePermissions) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AmberEnergy.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, AmberEnergy.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Izin Bluetooth & Lokasi Diperlukan", color = AmberEnergy, fontWeight = FontWeight.Bold)
                            Text(
                                "Aktifkan BLUETOOTH_SCAN, BLUETOOTH_CONNECT, Lokasi, dan Notifikasi untuk terhubung ke ITEL ISW-12.",
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberEnergy, contentColor = ObsidianBg)
                        ) {
                            Text("Izinkan", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Device Hero Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(CyanPrimary.copy(alpha = 0.12f), Color.Transparent)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(CardElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Watch,
                                    contentDescription = "ITEL ISW-12",
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = connectedDevice?.name ?: BleConstants.TARGET_DEVICE_NAME,
                                    color = TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "MAC: ${connectedDevice?.address ?: targetMacAddress} • MTU: $negotiatedMtu B",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.BatteryChargingFull,
                                        contentDescription = "Battery",
                                        tint = EmeraldPulse,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "${telemetry.batteryPercent}%",
                                        color = EmeraldPulse,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                                Text("Baterai Jam", color = TextSecondary, fontSize = 11.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (connectionStatus == ConnectionStatus.DISCONNECTED) {
                                Button(
                                    onClick = onScanAndConnect,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CyanPrimary,
                                        contentColor = ObsidianBg
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Auto-Scan & Connect", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onConnectMac(targetMacAddress) },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderSubtle)
                                ) {
                                    Text("Direct MAC", color = TextPrimary)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onDisconnect,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, CoralHeart.copy(alpha = 0.6f))
                                ) {
                                    Text("Putuskan Koneksi", color = CoralHeart, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (discoveredDevices.isNotEmpty() && connectionStatus != ConnectionStatus.READY) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Perangkat Ditemukan", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        discoveredDevices.forEach { dev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onConnectMac(dev.address) }
                                    .padding(vertical = 8.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(dev.name, color = TextPrimary, fontWeight = FontWeight.Medium)
                                    Text(dev.address, color = TextSecondary, fontSize = 12.sp)
                                }
                                Text("${dev.rssi} dBm", color = CyanPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Text("Kontrol Cepat", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    label = "Sync Time",
                    icon = Icons.Rounded.AccessTime,
                    accent = CyanPrimary,
                    onClick = onSyncTime,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    label = "Find Watch",
                    icon = Icons.Rounded.Vibration,
                    accent = AmberEnergy,
                    onClick = onFindWatch,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    label = "Sync Health",
                    icon = Icons.Rounded.Refresh,
                    accent = EmeraldPulse,
                    onClick = onRefreshHealth,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Health Summary 2x2 Grid
        item {
            Text("Ringkasan Kesehatan", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatMetricCard(
                        title = "Langkah",
                        value = "${telemetry.steps}",
                        subtitle = "Target ${telemetry.stepsGoal} (${String.format("%.2f", telemetry.distanceKm)} km)",
                        icon = Icons.Rounded.DirectionsWalk,
                        accent = EmeraldPulse,
                        progress = telemetry.steps.toFloat() / telemetry.stepsGoal.coerceAtLeast(1),
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "Detak Jantung",
                        value = "${telemetry.heartRateBpm} bpm",
                        subtitle = "Sensor f0080002",
                        icon = Icons.Rounded.Favorite,
                        accent = CoralHeart,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val sleepH = telemetry.sleepMinutes / 60
                    val sleepM = telemetry.sleepMinutes % 60
                    StatMetricCard(
                        title = "Tidur",
                        value = "${sleepH}j ${sleepM}m",
                        subtitle = "Kualitas: ${telemetry.sleepQuality}",
                        icon = Icons.Rounded.Bedtime,
                        accent = VioletSleep,
                        modifier = Modifier.weight(1f)
                    )
                    StatMetricCard(
                        title = "Kalori",
                        value = "${telemetry.caloriesKcal} kcal",
                        subtitle = "Aktivitas harian",
                        icon = Icons.Rounded.LocalFireDepartment,
                        accent = AmberEnergy,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = CyanPrimary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "CCCD 0x2902 aktif berurutan pada f0020002, f0080002, dan 0xAE02 melalui GATT Queue.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = label, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
