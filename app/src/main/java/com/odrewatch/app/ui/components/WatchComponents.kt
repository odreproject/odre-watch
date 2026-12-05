package com.odrewatch.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odrewatch.app.model.ConnectionStatus
import com.odrewatch.app.model.WatchFaceTransferState
import com.odrewatch.app.ui.theme.AmberEnergy
import com.odrewatch.app.ui.theme.BorderSubtle
import com.odrewatch.app.ui.theme.CardDark
import com.odrewatch.app.ui.theme.CardElevated
import com.odrewatch.app.ui.theme.CoralHeart
import com.odrewatch.app.ui.theme.CyanPrimary
import com.odrewatch.app.ui.theme.EmeraldPulse
import com.odrewatch.app.ui.theme.TextPrimary
import com.odrewatch.app.ui.theme.TextSecondary

@Composable
fun ConnectionStatusPill(status: ConnectionStatus) {
    val (label, color) = when (status) {
        ConnectionStatus.READY -> "Terhubung" to EmeraldPulse
        ConnectionStatus.SCANNING -> "Memindai..." to CyanPrimary
        ConnectionStatus.CONNECTING -> "Menghubungkan..." to AmberEnergy
        ConnectionStatus.DISCOVERING_SERVICES -> "Sinkronisasi GATT..." to CyanPrimary
        ConnectionStatus.CONFIGURING_NOTIFICATIONS -> "Aktifkan Notify..." to CyanPrimary
        ConnectionStatus.DISCONNECTED -> "Terputus" to CoralHeart
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = color,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun StatMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    progress: Float? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 12.sp
            )
            if (progress != null) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = accent,
                    trackColor = CardElevated
                )
            }
        }
    }
}

@Composable
fun WatchFaceTransferBanner(
    state: WatchFaceTransferState,
    onDismiss: () -> Unit
) {
    if (state is WatchFaceTransferState.Idle) return

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardElevated),
        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            when (state) {
                is WatchFaceTransferState.Preparing -> {
                    Text("Menyiapkan '${state.faceName}'...", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = CyanPrimary)
                }
                is WatchFaceTransferState.Transferring -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Mengirim '${state.faceName}' via 0xAE01",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "${(state.progress * 100).toInt()}%",
                            color = CyanPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = CyanPrimary,
                        trackColor = CardDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${state.bytesSent} / ${state.totalBytes} bytes",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
                is WatchFaceTransferState.Verifying -> {
                    Text("Memverifikasi CRC watch face '${state.faceName}'...", color = AmberEnergy, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = AmberEnergy)
                }
                is WatchFaceTransferState.Completed -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Watch face '${state.faceName}' terpasang!", color = EmeraldPulse, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = onDismiss) { Text("Tutup") }
                    }
                }
                is WatchFaceTransferState.Failed -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Transfer gagal: ${state.faceName}", color = CoralHeart, fontWeight = FontWeight.SemiBold)
                            Text(state.reason, color = TextSecondary, fontSize = 12.sp)
                        }
                        TextButton(onClick = onDismiss) { Text("Tutup") }
                    }
                }
                WatchFaceTransferState.Idle -> Unit
            }
        }
    }
}
