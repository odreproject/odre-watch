package com.odrewatch.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.odrewatch.app.ble.BleConstants
import com.odrewatch.app.model.BleHexLogEntry
import com.odrewatch.app.model.BleLogDirection
import com.odrewatch.app.model.DeviceSettingsState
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
import java.util.UUID

@Composable
fun SettingsAndConsoleScreen(
    settings: DeviceSettingsState,
    hexLogs: List<BleHexLogEntry>,
    onToggleAlarm: (Int) -> Unit,
    onAddAlarm: (Int, Int, String) -> Unit,
    onUpdateSedentary: (Boolean, Int) -> Unit,
    onUpdateRaiseToWake: (Boolean, Int) -> Unit,
    onUpdateAutoReconnect: (Boolean) -> Unit,
    onUpdateTargetMac: (String) -> Unit,
    onSendCustomHex: (UUID, UUID, String) -> Unit,
    onClearLogs: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CardDark,
            contentColor = CyanPrimary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Device Settings", fontWeight = FontWeight.SemiBold) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("BLE Debug Console", fontWeight = FontWeight.SemiBold) }
            )
        }

        if (selectedTab == 0) {
            DeviceSettingsTab(
                settings = settings,
                onToggleAlarm = onToggleAlarm,
                onAddAlarm = onAddAlarm,
                onUpdateSedentary = onUpdateSedentary,
                onUpdateRaiseToWake = onUpdateRaiseToWake,
                onUpdateAutoReconnect = onUpdateAutoReconnect,
                onUpdateTargetMac = onUpdateTargetMac
            )
        } else {
            BleDebugConsoleTab(
                hexLogs = hexLogs,
                onSendCustomHex = onSendCustomHex,
                onClearLogs = onClearLogs
            )
        }
    }
}

@Composable
private fun DeviceSettingsTab(
    settings: DeviceSettingsState,
    onToggleAlarm: (Int) -> Unit,
    onAddAlarm: (Int, Int, String) -> Unit,
    onUpdateSedentary: (Boolean, Int) -> Unit,
    onUpdateRaiseToWake: (Boolean, Int) -> Unit,
    onUpdateAutoReconnect: (Boolean) -> Unit,
    onUpdateTargetMac: (String) -> Unit
) {
    var showAddAlarm by remember { mutableStateOf(false) }
    var macInput by remember(settings.targetMacAddress) { mutableStateOf(settings.targetMacAddress) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Alarms Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Alarm Jam", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        IconButton(onClick = { showAddAlarm = true }) {
                            Icon(Icons.Rounded.AddAlarm, contentDescription = "Tambah Alarm", tint = CyanPrimary)
                        }
                    }
                    settings.alarms.forEach { alarm ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    String.format("%02d:%02d", alarm.hour, alarm.minute),
                                    color = TextPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(alarm.label, color = TextSecondary, fontSize = 12.sp)
                            }
                            Switch(
                                checked = alarm.enabled,
                                onCheckedChange = { onToggleAlarm(alarm.id) }
                            )
                        }
                    }
                }
            }
        }

        // Sedentary Reminder Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Sedentary Reminder", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Pengingat bergerak setiap ${settings.sedentaryIntervalMinutes} menit", color = TextSecondary, fontSize = 12.sp)
                        }
                        Switch(
                            checked = settings.sedentaryEnabled,
                            onCheckedChange = { onUpdateSedentary(it, settings.sedentaryIntervalMinutes) }
                        )
                    }
                    Slider(
                        value = settings.sedentaryIntervalMinutes.toFloat(),
                        onValueChange = { onUpdateSedentary(settings.sedentaryEnabled, it.toInt()) },
                        valueRange = 30f..120f,
                        steps = 5,
                        colors = SliderDefaults.colors(thumbColor = CyanPrimary, activeTrackColor = CyanPrimary)
                    )
                }
            }
        }

        // Raise-to-Wake Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Raise-to-Wake", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Nyalakan layar saat pergelangan diangkat", color = TextSecondary, fontSize = 12.sp)
                        }
                        Switch(
                            checked = settings.raiseToWakeEnabled,
                            onCheckedChange = { onUpdateRaiseToWake(it, settings.raiseToWakeSensitivity) }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "Rendah", 2 to "Normal", 3 to "Tinggi").forEach { (lv, name) ->
                            val selected = settings.raiseToWakeSensitivity == lv
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateRaiseToWake(settings.raiseToWakeEnabled, lv) },
                                label = { Text(name, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanPrimary.copy(alpha = 0.2f),
                                    selectedLabelColor = CyanPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Connection Config Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auto-Reconnect BLE", color = TextPrimary, fontWeight = FontWeight.Bold)
                        Switch(checked = settings.autoReconnect, onCheckedChange = onUpdateAutoReconnect)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = macInput,
                        onValueChange = { macInput = it },
                        label = { Text("Target MAC Address (ITEL ISW-12)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanPrimary,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onUpdateTargetMac(macInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = CardElevated, contentColor = CyanPrimary)
                    ) {
                        Text("Simpan MAC Target")
                    }
                }
            }
        }
    }

    if (showAddAlarm) {
        var hourText by remember { mutableStateOf("07") }
        var minText by remember { mutableStateOf("00") }
        var labelText by remember { mutableStateOf("Alarm Baru") }
        AlertDialog(
            onDismissRequest = { showAddAlarm = false },
            containerColor = CardDark,
            title = { Text("Tambah Alarm", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hourText,
                            onValueChange = { hourText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Jam (0-23)") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minText,
                            onValueChange = { minText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Menit (0-59)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("Label") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val h = (hourText.toIntOrNull() ?: 7).coerceIn(0, 23)
                        val m = (minText.toIntOrNull() ?: 0).coerceIn(0, 59)
                        onAddAlarm(h, m, labelText.ifBlank { "Alarm" })
                        showAddAlarm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = ObsidianBg)
                ) {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAlarm = false }) { Text("Batal", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun BleDebugConsoleTab(
    hexLogs: List<BleHexLogEntry>,
    onSendCustomHex: (UUID, UUID, String) -> Unit,
    onClearLogs: () -> Unit
) {
    var selectedTargetIndex by remember { mutableIntStateOf(0) }
    var targetMenuExpanded by remember { mutableStateOf(false) }
    var hexInput by remember { mutableStateOf("AA 55 03 01 01 FD") }

    val targets = BleConstants.WRITABLE_CONSOLE_TARGETS
    val currentTarget = targets[selectedTargetIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Box {
            OutlinedButton(
                onClick = { targetMenuExpanded = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Text("Target TX: ${currentTarget.first}", color = CyanPrimary, fontSize = 13.sp)
            }
            DropdownMenu(
                expanded = targetMenuExpanded,
                onDismissRequest = { targetMenuExpanded = false },
                modifier = Modifier.background(CardElevated)
            ) {
                targets.forEachIndexed { idx, (label, _) ->
                    DropdownMenuItem(
                        text = { Text(label, color = TextPrimary, fontSize = 13.sp) },
                        onClick = {
                            selectedTargetIndex = idx
                            targetMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = hexInput,
                onValueChange = { hexInput = it },
                placeholder = { Text("Contoh: AA 55 02 02 01 05 07", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CyanPrimary,
                    unfocusedBorderColor = BorderSubtle,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val (serviceUuid, charUuid) = currentTarget.second
                    onSendCustomHex(serviceUuid, charUuid, hexInput)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary, contentColor = ObsidianBg)
            ) {
                Icon(Icons.Rounded.Send, contentDescription = "Kirim Hex")
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val quickPresets = listOf(
                "Ping Battery" to "AA 55 03 01 01 FD",
                "Find Watch" to "AA 55 02 02 01 05 07",
                "Health Req" to "AA 55 20 04 01 02 03 04 DB",
                "Clear" to "__CLEAR__"
            )
            items(quickPresets) { (title, cmd) ->
                FilterChip(
                    selected = false,
                    onClick = {
                        if (cmd == "__CLEAR__") {
                            onClearLogs()
                        } else {
                            hexInput = cmd
                        }
                    },
                    leadingIcon = if (cmd == "__CLEAR__") {
                        { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) }
                    } else null,
                    label = { Text(title, fontSize = 11.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Card(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = CardDark),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(hexLogs, key = { it.id }) { log ->
                    val dirColor = when (log.direction) {
                        BleLogDirection.TX -> CyanPrimary
                        BleLogDirection.RX -> EmeraldPulse
                        BleLogDirection.SYS -> AmberEnergy
                        BleLogDirection.ERR -> CoralHeart
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ObsidianBg.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "[${log.direction}] ${log.characteristic}",
                                color = dirColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                log.timestamp,
                                color = TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                        if (log.hexPayload.isNotEmpty()) {
                            Text(
                                text = log.hexPayload,
                                color = TextPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = log.decodedSummary,
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}
