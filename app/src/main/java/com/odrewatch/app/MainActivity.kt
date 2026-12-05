package com.odrewatch.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.odrewatch.app.ui.components.WatchFaceTransferBanner
import com.odrewatch.app.ui.screens.CustomWatchFaceScreen
import com.odrewatch.app.ui.screens.DashboardScreen
import com.odrewatch.app.ui.screens.NotificationCenterScreen
import com.odrewatch.app.ui.screens.SettingsAndConsoleScreen
import com.odrewatch.app.ui.screens.WatchFaceStoreScreen
import com.odrewatch.app.ui.theme.CardDark
import com.odrewatch.app.ui.theme.CyanPrimary
import com.odrewatch.app.ui.theme.ObsidianBg
import com.odrewatch.app.ui.theme.OdreWatchTheme
import com.odrewatch.app.ui.theme.TextSecondary

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OdreWatchTheme {
                OdreWatchRoot()
            }
        }
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Beranda", Icons.Rounded.Dashboard),
    STORE("Watch Face", Icons.Rounded.Watch),
    CREATOR("Creator", Icons.Rounded.Brush),
    NOTIFICATIONS("Notifikasi", Icons.Rounded.Notifications),
    CONSOLE("Settings", Icons.Rounded.Terminal)
}

@Composable
private fun OdreWatchRoot(viewModel: WatchViewModel = viewModel()) {
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val connectedDevice by viewModel.connectedDevice.collectAsStateWithLifecycle()
    val discoveredDevices by viewModel.discoveredDevices.collectAsStateWithLifecycle()
    val negotiatedMtu by viewModel.negotiatedMtu.collectAsStateWithLifecycle()
    val telemetry by viewModel.healthTelemetry.collectAsStateWithLifecycle()
    val hexLogs by viewModel.hexLogs.collectAsStateWithLifecycle()
    val settings by viewModel.deviceSettings.collectAsStateWithLifecycle()
    val notifRules by viewModel.notificationRules.collectAsStateWithLifecycle()
    val forwardedNotifs by viewModel.forwardedNotifications.collectAsStateWithLifecycle()
    val transferState by viewModel.transferState.collectAsStateWithLifecycle()
    val customConfig by viewModel.customWatchFace.collectAsStateWithLifecycle()

    var hasBlePermissions by remember { mutableStateOf(viewModel.hasBlePermissions()) }
    var currentTabIndex by remember { mutableIntStateOf(0) }

    val requiredPermissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasBlePermissions = viewModel.hasBlePermissions()
    }

    LaunchedEffect(Unit) {
        if (!hasBlePermissions) {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    Scaffold(
        containerColor = ObsidianBg,
        bottomBar = {
            NavigationBar(containerColor = CardDark) {
                MainTab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = currentTabIndex == index,
                        onClick = { currentTabIndex = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyanPrimary,
                            selectedTextColor = CyanPrimary,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = CyanPrimary.copy(alpha = 0.14f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            WatchFaceTransferBanner(
                state = transferState,
                onDismiss = viewModel::dismissTransferBanner
            )

            when (MainTab.entries[currentTabIndex]) {
                MainTab.DASHBOARD -> DashboardScreen(
                    connectionStatus = connectionStatus,
                    connectedDevice = connectedDevice,
                    discoveredDevices = discoveredDevices,
                    negotiatedMtu = negotiatedMtu,
                    telemetry = telemetry,
                    hasBlePermissions = hasBlePermissions,
                    targetMacAddress = settings.targetMacAddress,
                    onRequestPermissions = { permissionLauncher.launch(requiredPermissions) },
                    onScanAndConnect = viewModel::scanAndConnect,
                    onConnectMac = viewModel::connectDirectMac,
                    onDisconnect = viewModel::disconnect,
                    onSyncTime = viewModel::syncTime,
                    onFindWatch = viewModel::findWatch,
                    onRefreshHealth = viewModel::refreshHealth
                )

                MainTab.STORE -> WatchFaceStoreScreen(
                    telemetry = telemetry,
                    onInstallPreset = viewModel::installPresetWatchFace
                )

                MainTab.CREATOR -> CustomWatchFaceScreen(
                    config = customConfig,
                    onUpdateConfig = viewModel::updateCustomWatchFace,
                    onInstallCustomWatchFace = viewModel::installCustomWatchFace
                )

                MainTab.NOTIFICATIONS -> NotificationCenterScreen(
                    rules = notifRules,
                    history = forwardedNotifs,
                    onToggleRule = viewModel::toggleNotificationRule,
                    onSendTestNotification = viewModel::sendTestNotification
                )

                MainTab.CONSOLE -> SettingsAndConsoleScreen(
                    settings = settings,
                    hexLogs = hexLogs,
                    onToggleAlarm = viewModel::toggleAlarm,
                    onAddAlarm = viewModel::addAlarm,
                    onUpdateSedentary = viewModel::updateSedentary,
                    onUpdateRaiseToWake = viewModel::updateRaiseToWake,
                    onUpdateAutoReconnect = viewModel::updateAutoReconnect,
                    onUpdateTargetMac = viewModel::updateTargetMac,
                    onSendCustomHex = viewModel::sendCustomHex,
                    onClearLogs = viewModel::clearLogs
                )
            }
        }
    }
}
