package com.example.ui

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NotificationSettings
import com.example.data.VpnConnectionState
import com.example.ui.components.ProfileAvatar
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FirewallScreen
import com.example.ui.screens.PlanSpeedTab
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SpeedPlanScreen
import com.example.ui.screens.VpnScreen
import com.example.viewmodel.MainUiState

enum class SkTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    MONITOR("Monitor", Icons.Filled.DataUsage, Icons.Outlined.DataUsage),
    FIREWALL("Firewall", Icons.Filled.Shield, Icons.Outlined.Shield),
    VPN("VPN", Icons.Filled.VpnKey, Icons.Outlined.VpnKey),
    PLAN_SPEED("Plan & Speed", Icons.Filled.Speed, Icons.Outlined.Speed)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkInternetApp(
    state: MainUiState,
    hasNotificationPermission: Boolean,
    getAppIcon: (String) -> Drawable?,
    onRequestNotificationPermission: () -> Unit,
    onRequestVpnConnect: () -> Unit,
    onDisconnectVpn: () -> Unit,
    onPickProfilePhoto: () -> Unit,
    onRemoveProfilePhoto: () -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onPeriodChange: (com.example.data.UsagePeriod) -> Unit,
    onFilterChange: (com.example.data.AppFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleBlockApp: (String) -> Unit,
    onBlockAll: (Boolean) -> Unit,
    onUpdateNotification: (NotificationSettings) -> Unit,
    onSelectServer: (String) -> Unit,
    onVpnModeChange: (com.example.data.VpnMode) -> Unit,
    onSaveEndpoint: (String, String) -> Unit,
    onTestPings: () -> Unit,
    onStartSpeedTest: () -> Unit,
    onCancelSpeedTest: () -> Unit,
    onClearSpeedHistory: () -> Unit,
    onSavePlan: (com.example.data.DataPlanSettings) -> Unit,
    onResetSession: () -> Unit,
    onThemeChange: (com.example.data.ThemeMode) -> Unit,
    onSpeedUnitChange: (com.example.data.SpeedUnit) -> Unit,
    onCustomDnsChange: (String) -> Unit,
    onKillSwitchChange: (Boolean) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenDataSaver: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRefreshUsage: () -> Unit,
    onClearMessage: () -> Unit
) {
    var activeTab by remember { mutableStateOf(SkTab.MONITOR) }
    var speedPlanInitialTab by remember { mutableStateOf(PlanSpeedTab.SPEED) }
    var showSettings by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearMessage()
        }
    }

    if (showSettings) {
        SettingsScreen(
            state = state,
            hasNotificationPermission = hasNotificationPermission,
            onBack = { showSettings = false },
            onPickProfilePhoto = onPickProfilePhoto,
            onRemoveProfilePhoto = onRemoveProfilePhoto,
            onSaveProfile = onSaveProfile,
            onUpdateNotification = { updated ->
                if (updated.enabled && !hasNotificationPermission) {
                    onRequestNotificationPermission()
                }
                onUpdateNotification(updated)
            },
            onThemeChange = onThemeChange,
            onSpeedUnitChange = onSpeedUnitChange,
            onCustomDnsChange = onCustomDnsChange,
            onKillSwitchChange = onKillSwitchChange,
            onResetSession = onResetSession,
            onOpenUsageAccess = onOpenUsageAccess,
            onOpenDataSaver = onOpenDataSaver,
            onOpenNotificationSettings = onOpenNotificationSettings,
            onOpenBatterySettings = onOpenBatterySettings
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_sk_internet_fg),
                                contentDescription = "SK Internet logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                            )
                            Text(
                                text = "SK Internet",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    },
                    actions = {
                        // User profile photo shortcut
                        Box(
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("top_bar_avatar")
                        ) {
                            ProfileAvatar(
                                photoPath = state.prefs.profile.photoPath,
                                displayName = state.prefs.profile.name,
                                size = 34.dp,
                                onClick = { showSettings = true }
                            )
                        }
                        Spacer(Modifier.width(2.dp))
                        // Three-dots overflow menu with complete official settings
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("overflow_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "More options"
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Settings") },
                                    leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showSettings = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Data Plan & Limits") },
                                    leadingIcon = { Icon(Icons.Outlined.DataUsage, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        speedPlanInitialTab = PlanSpeedTab.PLAN
                                        activeTab = SkTab.PLAN_SPEED
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Speed Test") },
                                    leadingIcon = { Icon(Icons.Outlined.Speed, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        speedPlanInitialTab = PlanSpeedTab.SPEED
                                        activeTab = SkTab.PLAN_SPEED
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Usage Access") },
                                    leadingIcon = { Icon(Icons.Outlined.DataUsage, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenUsageAccess()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("System Data Saver") },
                                    leadingIcon = { Icon(Icons.Outlined.DataSaverOn, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenDataSaver()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Notification Settings") },
                                    leadingIcon = { Icon(Icons.Outlined.NotificationsActive, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenNotificationSettings()
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("About SK Internet") },
                                    leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showAboutDialog = true
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        SkTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        SkTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        SkTab.MONITOR -> DashboardScreen(
                            state = state,
                            getAppIcon = getAppIcon,
                            onPeriodChange = onPeriodChange,
                            onFilterChange = onFilterChange,
                            onSearchChange = onSearchChange,
                            onToggleBlockApp = onToggleBlockApp,
                            onToggleNotification = { enabled ->
                                if (enabled && !hasNotificationPermission) {
                                    onRequestNotificationPermission()
                                }
                                onUpdateNotification(state.prefs.notification.copy(enabled = enabled))
                            },
                            onGrantUsageAccess = onOpenUsageAccess,
                            onRefresh = onRefreshUsage,
                            onOpenPlan = {
                                speedPlanInitialTab = PlanSpeedTab.PLAN
                                activeTab = SkTab.PLAN_SPEED
                            }
                        )
                        SkTab.FIREWALL -> FirewallScreen(
                            state = state,
                            getAppIcon = getAppIcon,
                            onToggleBlockApp = onToggleBlockApp,
                            onBlockAll = onBlockAll,
                            onToggleFirewallTunnel = {
                                if (state.vpnState == VpnConnectionState.CONNECTED) {
                                    onDisconnectVpn()
                                } else {
                                    onRequestVpnConnect()
                                }
                            },
                            onOpenSystemDataSaver = onOpenDataSaver
                        )
                        SkTab.VPN -> VpnScreen(
                            state = state,
                            onToggleConnect = {
                                if (state.vpnState == VpnConnectionState.CONNECTED) {
                                    onDisconnectVpn()
                                } else {
                                    onRequestVpnConnect()
                                }
                            },
                            onSelectServer = onSelectServer,
                            onModeChange = onVpnModeChange,
                            onSaveEndpoint = onSaveEndpoint,
                            onTestPings = onTestPings
                        )
                        SkTab.PLAN_SPEED -> SpeedPlanScreen(
                            state = state,
                            initialTab = speedPlanInitialTab,
                            onStartSpeedTest = onStartSpeedTest,
                            onCancelSpeedTest = onCancelSpeedTest,
                            onClearSpeedHistory = onClearSpeedHistory,
                            onSavePlan = onSavePlan,
                            onResetSession = onResetSession
                        )
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("SK Internet") },
            text = {
                Text(
                    "Version 1.0.0\n\nLive Mobile & Wi-Fi data usage monitor, numeric-only notification bar counter, " +
                        "background data firewall, VPN tunnel manager, data plan budget tracker, and speed test."
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) { Text("OK") }
            }
        )
    }
}
