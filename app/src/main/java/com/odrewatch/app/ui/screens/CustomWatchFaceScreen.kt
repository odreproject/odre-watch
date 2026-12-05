package com.odrewatch.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odrewatch.app.model.CustomClockStyle
import com.odrewatch.app.model.CustomWatchFaceConfig
import com.odrewatch.app.ui.theme.BorderSubtle
import com.odrewatch.app.ui.theme.CardDark
import com.odrewatch.app.ui.theme.CyanPrimary
import com.odrewatch.app.ui.theme.ObsidianBg
import com.odrewatch.app.ui.theme.TextPrimary
import com.odrewatch.app.ui.theme.TextSecondary
import com.odrewatch.app.watchface.CustomWatchFacePreviewFrame
import com.odrewatch.app.watchface.WatchFaceBinaryExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CustomWatchFaceScreen(
    config: CustomWatchFaceConfig,
    onUpdateConfig: (CustomWatchFaceConfig) -> Unit,
    onInstallCustomWatchFace: (CustomWatchFaceConfig) -> Unit
) {
    val context = LocalContext.current
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var frameSize by remember { mutableStateOf(IntSize(200, 234)) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onUpdateConfig(config.copy(backgroundUri = uri.toString()))
        }
    }

    LaunchedEffect(config.backgroundUri) {
        val uriStr = config.backgroundUri
        previewBitmap = if (uriStr != null) {
            withContext(Dispatchers.IO) {
                WatchFaceBinaryExporter.loadScaledBitmap(context, Uri.parse(uriStr))?.asImageBitmap()
            }
        } else {
            null
        }
    }

    val accentSwatches = remember {
        listOf(0xFF38BDF8, 0xFF10B981, 0xFFFB7185, 0xFFF59E0B, 0xFFA78BFA, 0xFFFFFFFF)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Custom Watch Face Creator", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "Pilih foto galeri dan seret jam (drag X-Y) langsung pada layar smartwatch.",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }

        // Interactive Drag X-Y Smartwatch Frame
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 216.dp, height = 252.dp)
                        .onSizeChanged { frameSize = it }
                        .pointerInput(config) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val w = frameSize.width.coerceAtLeast(1).toFloat()
                                val h = frameSize.height.coerceAtLeast(1).toFloat()
                                val nextX = (config.offsetXFraction + dragAmount.x / w).coerceIn(0.20f, 0.80f)
                                val nextY = (config.offsetYFraction + dragAmount.y / h).coerceIn(0.20f, 0.80f)
                                onUpdateConfig(config.copy(offsetXFraction = nextX, offsetYFraction = nextY))
                            }
                        }
                ) {
                    CustomWatchFacePreviewFrame(
                        config = config,
                        backgroundBitmap = previewBitmap,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Posisi X: ${(config.offsetXFraction * 100).toInt()}% • Y: ${(config.offsetYFraction * 100).toInt()}% (Seret untuk memindah)",
                    color = CyanPrimary,
                    fontSize = 11.sp
                )
            }
        }

        // Background Gallery Picker
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { galleryPicker.launch("image/*") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CardDark, contentColor = CyanPrimary)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pilih Foto Galeri", fontWeight = FontWeight.SemiBold)
                }
                if (config.backgroundUri != null) {
                    OutlinedButton(
                        onClick = { onUpdateConfig(config.copy(backgroundUri = null)) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text("Reset BG", color = TextSecondary)
                    }
                }
            }
        }

        // Style Selector
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Gaya Jam", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CustomClockStyle.entries) { style ->
                            val selected = config.clockStyle == style
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateConfig(config.copy(clockStyle = style)) },
                                label = { Text(style.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanPrimary.copy(alpha = 0.2f),
                                    selectedLabelColor = CyanPrimary,
                                    containerColor = ObsidianBg,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Warna Aksen", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        accentSwatches.forEach { argb ->
                            val selected = config.accentColorArgb == argb
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else BorderSubtle,
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateConfig(config.copy(accentColorArgb = argb)) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tampilkan Tanggal", color = TextPrimary, fontSize = 14.sp)
                        Switch(
                            checked = config.showDate,
                            onCheckedChange = { onUpdateConfig(config.copy(showDate = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tampilkan Detik (Digital)", color = TextPrimary, fontSize = 14.sp)
                        Switch(
                            checked = config.showSeconds,
                            onCheckedChange = { onUpdateConfig(config.copy(showSeconds = it)) }
                        )
                    }
                }
            }
        }

        // Send Button
        item {
            Button(
                onClick = { onInstallCustomWatchFace(config) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = ObsidianBg)
            ) {
                Icon(Icons.Rounded.Send, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ekspor & Kirim ke ITEL ISW-12 (0xAE01)", fontWeight = FontWeight.Bold)
            }
        }
    }
}
