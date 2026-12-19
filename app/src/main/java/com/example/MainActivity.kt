package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.SkInternetApp
import com.example.ui.theme.SkInternetTheme
import com.example.viewmodel.SkInternetViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SkInternetViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            var hasNotificationPermission by remember {
                mutableStateOf(checkNotificationPermission())
            }

            val notificationPermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                hasNotificationPermission = granted
                viewModel.syncMonitorService(granted)
            }

            val vpnPrepareLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    viewModel.startVpnTunnel()
                }
            }

            val photoPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri ->
                if (uri != null) {
                    viewModel.saveProfilePhoto(uri)
                }
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.syncMonitorService(hasNotificationPermission)
                }
            }

            SkInternetTheme(themeMode = state.prefs.themeMode) {
                SkInternetApp(
                    state = state,
                    hasNotificationPermission = hasNotificationPermission,
                    getAppIcon = { pkg -> viewModel.getAppIcon(pkg) },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onRequestVpnConnect = {
                        val intent = viewModel.prepareVpnIntent()
                        if (intent != null) {
                            vpnPrepareLauncher.launch(intent)
                        } else {
                            viewModel.startVpnTunnel()
                        }
                    },
                    onDisconnectVpn = { viewModel.stopVpnTunnel() },
                    onPickProfilePhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemoveProfilePhoto = { viewModel.removeProfilePhoto() },
                    onSaveProfile = { name, email -> viewModel.updateProfile(name, email) },
                    onPeriodChange = { viewModel.setPeriod(it) },
                    onFilterChange = { viewModel.setAppFilter(it) },
                    onSearchChange = { viewModel.setSearchQuery(it) },
                    onToggleBlockApp = { viewModel.toggleBlockApp(it) },
                    onBlockAll = { viewModel.setBlockAllBackground(it) },
                    onUpdateNotification = { viewModel.updateNotificationSettings(it, hasNotificationPermission) },
                    onSelectServer = { viewModel.selectVpnServer(it) },
                    onVpnModeChange = { viewModel.setVpnMode(it) },
                    onSaveEndpoint = { h, p -> viewModel.saveCustomEndpoint(h, p) },
                    onTestPings = { viewModel.testServerPings() },
                    onStartSpeedTest = { viewModel.startSpeedTest() },
                    onCancelSpeedTest = { viewModel.cancelSpeedTest() },
                    onClearSpeedHistory = { viewModel.clearSpeedHistory() },
                    onSavePlan = { viewModel.updateDataPlan(it) },
                    onResetSession = { viewModel.resetSessionCounters() },
                    onThemeChange = { viewModel.setThemeMode(it) },
                    onSpeedUnitChange = { viewModel.setSpeedUnit(it) },
                    onCustomDnsChange = { viewModel.setCustomDns(it) },
                    onKillSwitchChange = { viewModel.setKillSwitch(it) },
                    onOpenUsageAccess = { viewModel.openUsageAccessSettings() },
                    onOpenDataSaver = { viewModel.openSystemDataSaverSettings() },
                    onOpenNotificationSettings = { viewModel.openAppNotificationSettings() },
                    onOpenBatterySettings = { viewModel.openBatterySettings() },
                    onRefreshUsage = { viewModel.refreshUsagePermissionAndApps() },
                    onClearMessage = { viewModel.clearStatusMessage() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshUsagePermissionAndApps()
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
