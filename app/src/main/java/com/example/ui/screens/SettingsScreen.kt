package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NotificationSettings
import com.example.data.SpeedUnit
import com.example.data.ThemeMode
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SkCard
import com.example.ui.theme.LocalSkColors
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    hasNotificationPermission: Boolean,
    onBack: () -> Unit,
    onPickProfilePhoto: () -> Unit,
    onRemoveProfilePhoto: () -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onUpdateNotification: (NotificationSettings) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onSpeedUnitChange: (SpeedUnit) -> Unit,
    onCustomDnsChange: (String) -> Unit,
    onKillSwitchChange: (Boolean) -> Unit,
    onResetSession: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenDataSaver: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    BackHandler(onBack = onBack)

    val skColors = LocalSkColors.current
    var showProfileDialog by remember { mutableStateOf(false) }
    var showDnsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile Card with User Photo Picker
            item {
                SettingsGroupLabel("Profile")
                SkCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProfileAvatar(
                                photoPath = state.prefs.profile.photoPath,
                                displayName = state.prefs.profile.name,
                                size = 68.dp,
                                onClick = onPickProfilePhoto,
                                modifier = Modifier.testTag("settings_profile_avatar")
                            )
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.prefs.profile.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                if (state.prefs.profile.email.isNotBlank()) {
                                    Text(
                                        text = state.prefs.profile.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        text = "Tap Change Photo to add your picture",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { showProfileDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit profile")
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onPickProfilePhoto,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("change_photo_btn")
                            ) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Change Photo")
                            }
                            if (!state.prefs.profile.photoPath.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = onRemoveProfilePhoto,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove photo", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Notifications Section
            item {
                SettingsGroupLabel("Notifications")
                SkCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsSwitchRow(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "Live Data Notification",
                            subtitle = "Keep Mobile & Wi-Fi MB counter active in status bar",
                            checked = state.prefs.notification.enabled,
                            onCheckedChange = { enabled ->
                                onUpdateNotification(state.prefs.notification.copy(enabled = enabled))
                            }
                        )
                        HorizontalDivider(color = skColors.cardBorder)
                        SettingsSwitchRow(
                            icon = Icons.Outlined.DataUsage,
                            title = "Numbers Only Mode",
                            subtitle = "Show only M/W MB counts with no extra text",
                            checked = state.prefs.notification.numbersOnly,
                            onCheckedChange = { numbersOnly ->
                                onUpdateNotification(state.prefs.notification.copy(numbersOnly = numbersOnly))
                            }
                        )
                        HorizontalDivider(color = skColors.cardBorder)
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Speed,
                            title = "Show Live Speed",
                            subtitle = "Add download & upload speed line below MB counts",
                            checked = state.prefs.notification.showSpeed,
                            onCheckedChange = { showSpeed ->
                                onUpdateNotification(state.prefs.notification.copy(showSpeed = showSpeed))
                            }
                        )
                        HorizontalDivider(color = skColors.cardBorder)
                        SettingsActionRow(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "System Notification Settings",
                            subtitle = if (hasNotificationPermission) "Permission granted" else "Tap to enable",
                            onClick = onOpenNotificationSettings
                        )
                    }
                }
            }

            // Display & Units
            item {
                SettingsGroupLabel("Display & Units")
                SkCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text("Appearance", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = state.prefs.themeMode == mode,
                                    onClick = { onThemeChange(mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        HorizontalDivider(color = skColors.cardBorder)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text("Speed Unit", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpeedUnit.entries.forEach { unit ->
                                FilterChip(
                                    selected = state.prefs.speedUnit == unit,
                                    onClick = { onSpeedUnitChange(unit) },
                                    label = { Text(unit.label) }
                                )
                            }
                        }

                        HorizontalDivider(color = skColors.cardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Text("Language", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = "English",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // VPN & DNS Settings
            item {
                SettingsGroupLabel("VPN & Network")
                SkCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.Dns,
                            title = "Custom DNS Server",
                            subtitle = state.prefs.customDns,
                            onClick = { showDnsDialog = true }
                        )
                        HorizontalDivider(color = skColors.cardBorder)
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Security,
                            title = "Firewall Strict Mode",
                            subtitle = "Keep blocked apps isolated while tunnel is active",
                            checked = state.prefs.killSwitchEnabled,
                            onCheckedChange = onKillSwitchChange
                        )
                    }
                }
            }

            // System Controls & Permissions
            item {
                SettingsGroupLabel("Permissions & System Controls")
                SkCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.DataUsage,
                            title = "Usage Access Permission",
                            subtitle = if (state.hasUsageAccess) "Granted" else "Required for per-app data",
                            badgeText = if (state.hasUsageAccess) "ON" else "OFF",
                            badgeColor = if (state.hasUsageAccess) skColors.wifi else skColors.mobile,
                            onClick = onOpenUsageAccess
                        )
                        HorizontalDivider(color = skColors.cardBorder)
                        SettingsActionRow(
                            icon = Icons.Outlined.DataSaverOn,
                            title = "Android System Data Saver",
                            subtitle = "Manage system-wide background data",
                            onClick = onOpenDataSaver
                        )
                        HorizontalDivider(color = skColors.cardBorder)
                        SettingsActionRow(
                            icon = Icons.Outlined.BatterySaver,
                            title = "Battery Optimization",
                            subtitle = "Prevent Android from pausing live monitor",
                            onClick = onOpenBatterySettings
                        )
                        HorizontalDivider(color = skColors.cardBorder)
                        SettingsActionRow(
                            icon = Icons.Outlined.Refresh,
                            title = "Reset Session Counters",
                            subtitle = "Set notification baseline counters back to 0 MB",
                            onClick = onResetSession
                        )
                    }
                }
            }

            // Official & Privacy
            item {
                SettingsGroupLabel("Official & Legal")
                SkCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SettingsActionRow(
                            icon = Icons.Outlined.Policy,
                            title = "Privacy Policy",
                            subtitle = "All usage data stays locally on your device",
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider(color = skColors.cardBorder)
                        SettingsActionRow(
                            icon = Icons.Outlined.Info,
                            title = "About SK Internet",
                            subtitle = "Version 1.0.0 · Official Release",
                            onClick = { showAboutDialog = true }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf(state.prefs.profile.name) }
        var email by remember { mutableStateOf(state.prefs.profile.email) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveProfile(name, email)
                    showProfileDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDnsDialog) {
        var dns by remember { mutableStateOf(state.prefs.customDns) }
        AlertDialog(
            onDismissRequest = { showDnsDialog = false },
            title = { Text("Custom DNS Server") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("1.1.1.1", "8.8.8.8", "9.9.9.9").forEach { preset ->
                            FilterChip(
                                selected = dns == preset,
                                onClick = { dns = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = dns,
                        onValueChange = { dns = it },
                        label = { Text("DNS IPv4 Address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCustomDnsChange(dns)
                    showDnsDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showDnsDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "SK Internet reads traffic statistics, app icons, and firewall rules locally on your Android device. " +
                        "Your profile photo is copied into private app storage and never uploaded. " +
                        "On-Device Firewall mode filters selected apps locally via Android VpnService without forwarding traffic to any external server. " +
                        "Speed tests connect directly to Cloudflare's public speed endpoint only when you tap Start Speed Test."
                )
            },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) { Text("OK") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("SK Internet") },
            text = {
                Text(
                    "Version 1.0.0\n\n" +
                        "Live mobile data & Wi-Fi monitor with numeric-only status bar counters, per-app traffic icons, " +
                        "on-device background data firewall, VPN manager, data plan budget tracker, and speed test."
                )
            },
            confirmButton = {
                Button(onClick = { showAboutDialog = false }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun SettingsGroupLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgeColor: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (badgeText != null && badgeColor != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgeColor.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(6.dp))
        }
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
