package com.odrewatch.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odrewatch.app.model.HealthTelemetry
import com.odrewatch.app.model.WatchFaceCategory
import com.odrewatch.app.model.WatchFacePreset
import com.odrewatch.app.ui.theme.BorderSubtle
import com.odrewatch.app.ui.theme.CardDark
import com.odrewatch.app.ui.theme.CardElevated
import com.odrewatch.app.ui.theme.CyanPrimary
import com.odrewatch.app.ui.theme.ObsidianBg
import com.odrewatch.app.ui.theme.TextPrimary
import com.odrewatch.app.ui.theme.TextSecondary
import com.odrewatch.app.watchface.WatchFaceCatalog
import com.odrewatch.app.watchface.WatchFacePreviewFrame

@Composable
fun WatchFaceStoreScreen(
    telemetry: HealthTelemetry,
    onInstallPreset: (WatchFacePreset) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(WatchFaceCategory.ALL) }
    var inspectingPreset by remember { mutableStateOf<WatchFacePreset?>(null) }

    val filtered = remember(searchQuery, selectedCategory) {
        WatchFaceCatalog.presets.filter { preset ->
            val matchCat = selectedCategory == WatchFaceCategory.ALL || preset.category == selectedCategory
            val q = searchQuery.trim()
            val matchText = q.isEmpty() ||
                preset.name.contains(q, ignoreCase = true) ||
                preset.subtitle.contains(q, ignoreCase = true) ||
                preset.category.label.contains(q, ignoreCase = true)
            matchCat && matchText
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(top = 16.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("Watch Face Store", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "${WatchFaceCatalog.presets.size} preset Galaxy & modern dirender vektor langsung",
                color = TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari watch face (Galaxy, Neon, Analog...)", color = TextSecondary, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = CyanPrimary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanPrimary,
                    unfocusedBorderColor = BorderSubtle,
                    focusedContainerColor = CardDark,
                    unfocusedContainerColor = CardDark,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(WatchFaceCategory.entries) { category ->
                val active = selectedCategory == category
                FilterChip(
                    selected = active,
                    onClick = { selectedCategory = category },
                    label = { Text(category.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanPrimary.copy(alpha = 0.2f),
                        selectedLabelColor = CyanPrimary,
                        containerColor = CardDark,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = BorderSubtle,
                        selectedBorderColor = CyanPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { preset ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { inspectingPreset = preset },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        WatchFacePreviewFrame(
                            preset = preset,
                            telemetry = telemetry,
                            animateTime = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.86f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = preset.name,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = preset.category.label,
                            color = CyanPrimary,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onInstallPreset(preset) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CardElevated,
                                contentColor = CyanPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Install", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    inspectingPreset?.let { preset ->
        AlertDialog(
            onDismissRequest = { inspectingPreset = null },
            containerColor = CardDark,
            title = {
                Text(preset.name, color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WatchFacePreviewFrame(
                        preset = preset,
                        telemetry = telemetry,
                        animateTime = true,
                        modifier = Modifier
                            .size(width = 190.dp, height = 220.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(preset.subtitle, color = TextSecondary, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Kategori: ${preset.category.label} • Ekspor RGB565 via 0xAE01",
                        color = CyanPrimary,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onInstallPreset(preset)
                        inspectingPreset = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = ObsidianBg)
                ) {
                    Text("Install ke Jam", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectingPreset = null }) {
                    Text("Tutup", color = TextSecondary)
                }
            }
        )
    }
}
