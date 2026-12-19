package com.example.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CellTower
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppDataUsage
import com.example.data.AppFilter
import com.example.data.FormatUtils
import com.example.data.UsagePeriod
import com.example.ui.components.ActionBannerCard
import com.example.ui.components.AppIconImage
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.SectionHeader
import com.example.ui.components.SkCard
import com.example.ui.theme.LocalSkColors
import com.example.viewmodel.MainUiState

@Composable
fun DashboardScreen(
    state: MainUiState,
    getAppIcon: (String) -> Drawable?,
    onPeriodChange: (UsagePeriod) -> Unit,
    onFilterChange: (AppFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleBlockApp: (String) -> Unit,
    onToggleNotification: (Boolean) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onRefresh: () -> Unit,
    onOpenPlan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skColors = LocalSkColors.current

    val displayedMobileBytes = if (state.hasUsageAccess && state.periodMobileBytes > 0L) {
        state.periodMobileBytes
    } else {
        (state.liveNetwork.mobileTotalBytes - state.prefs.baselineMobileBytes).coerceAtLeast(0L)
    }

    val displayedWifiBytes = if (state.hasUsageAccess && state.periodWifiBytes > 0L) {
        state.periodWifiBytes
    } else {
        (state.liveNetwork.wifiTotalBytes - state.prefs.baselineWifiBytes).coerceAtLeast(0L)
    }

    val filteredApps = remember(state.apps, state.appFilter, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        state.apps.filter { app ->
            val matchesQuery = q.isEmpty() || app.appName.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            val matchesFilter = when (state.appFilter) {
                AppFilter.ALL -> true
                AppFilter.MOBILE -> app.mobileBytes > 0L
                AppFilter.WIFI -> app.wifiBytes > 0L
                AppFilter.BLOCKED -> app.isBackgroundBlocked
            }
            matchesQuery && matchesFilter
        }
    }

    val liveStripApps = remember(state.apps) {
        state.apps.sortedWith(
            compareByDescending<AppDataUsage> { it.activeDeltaBytes }
                .thenByDescending { it.totalBytes }
        ).take(14)
    }

    val notifPreview = remember(
        state.liveNetwork.mobileTotalBytes,
        state.liveNetwork.wifiTotalBytes,
        state.prefs.baselineMobileBytes,
        state.prefs.baselineWifiBytes,
        state.prefs.notification
    ) {
        FormatUtils.formatNotificationText(
            mobileBytes = (state.liveNetwork.mobileTotalBytes - state.prefs.baselineMobileBytes).coerceAtLeast(0L),
            wifiBytes = (state.liveNetwork.wifiTotalBytes - state.prefs.baselineWifiBytes).coerceAtLeast(0L),
            downloadBps = state.liveNetwork.downloadSpeedBps,
            uploadBps = state.liveNetwork.uploadSpeedBps,
            numbersOnly = state.prefs.notification.numbersOnly,
            showSpeed = state.prefs.notification.showSpeed,
            speedUnit = state.prefs.speedUnit
        ).first
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live Network Speed Banner
        item {
            LiveSpeedHeroCard(
                transport = state.liveNetwork.activeTransport,
                isConnected = state.liveNetwork.isConnected,
                downloadSpeed = FormatUtils.formatSpeed(state.liveNetwork.downloadSpeedBps, state.prefs.speedUnit),
                uploadSpeed = FormatUtils.formatSpeed(state.liveNetwork.uploadSpeedBps, state.prefs.speedUnit),
                onRefresh = onRefresh
            )
        }

        // Mobile & Wi-Fi Summary Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TelemetryMetricCard(
                    title = "Mobile Data",
                    value = FormatUtils.formatBytes(displayedMobileBytes),
                    icon = Icons.Outlined.CellTower,
                    accent = skColors.mobile,
                    subtitle = state.selectedPeriod.label,
                    onClick = onOpenPlan,
                    modifier = Modifier.weight(1f).testTag("mobile_summary_card")
                )
                TelemetryMetricCard(
                    title = "Wi-Fi",
                    value = FormatUtils.formatBytes(displayedWifiBytes),
                    icon = Icons.Outlined.Wifi,
                    accent = skColors.wifi,
                    subtitle = state.selectedPeriod.label,
                    onClick = { onFilterChange(AppFilter.WIFI) },
                    modifier = Modifier.weight(1f).testTag("wifi_summary_card")
                )
            }
        }

        // Status Bar Numeric-Only Notification Toggle Card
        item {
            SkCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Status Bar Counter",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = notifPreview,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(
                        checked = state.prefs.notification.enabled,
                        onCheckedChange = onToggleNotification,
                        modifier = Modifier.testTag("notif_quick_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }

        // Usage Access permission banner (when needed)
        if (!state.hasUsageAccess) {
            item {
                ActionBannerCard(
                    icon = Icons.Outlined.DataUsage,
                    title = "Enable Per-App Data Access",
                    description = "Grant Usage Access to display exact live Mobile & Wi-Fi MB consumed by every app on your phone.",
                    buttonLabel = "Grant Access",
                    accentColor = skColors.mobile,
                    onActionClick = onGrantUsageAccess,
                    modifier = Modifier.testTag("usage_access_banner")
                )
            }
        }

        // Live Scrolling Active Apps Icons Strip
        if (liveStripApps.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Active Apps",
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PulsingLiveDot(color = skColors.wifi, size = 7.dp)
                                Text(
                                    text = "LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = skColors.wifi,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.testTag("live_apps_strip")
                    ) {
                        items(liveStripApps, key = { "live_${it.packageName}" }) { app ->
                            LiveAppIconBubble(
                                app = app,
                                icon = getAppIcon(app.packageName),
                                isActiveNow = app.activeDeltaBytes > 0L || app.totalBytes > 0L,
                                onClick = { onToggleBlockApp(app.packageName) }
                            )
                        }
                    }
                }
            }
        }

        // Period Selector & Search Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "App Data Usage",
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UsagePeriod.entries.forEach { period ->
                                val selected = state.selectedPeriod == period
                                FilterChip(
                                    selected = selected,
                                    onClick = { onPeriodChange(period) },
                                    label = {
                                        Text(
                                            text = period.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("period_${period.name.lowercase()}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }
                    }
                )

                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search apps…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = skColors.cardBorder,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppFilter.entries) { filter ->
                        val selected = state.appFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onFilterChange(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Loading / Empty / App Usage List
        if (state.isLoadingApps && filteredApps.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        } else if (filteredApps.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.Apps,
                    title = "No matching apps found",
                    subtitle = "Try clearing your search or granting Usage Access above."
                )
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                AppUsageRow(
                    app = app,
                    icon = getAppIcon(app.packageName),
                    onToggleBlock = { onToggleBlockApp(app.packageName) }
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun LiveSpeedHeroCard(
    transport: String,
    isConnected: Boolean,
    downloadSpeed: String,
    uploadSpeed: String,
    onRefresh: () -> Unit
) {
    val skColors = LocalSkColors.current
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            MaterialTheme.colorScheme.surfaceContainerHigh
        )
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .background(gradient)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PulsingLiveDot(
                        color = if (isConnected) skColors.wifi else skColors.blocked,
                        size = 9.dp
                    )
                    Text(
                        text = transport,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_usage_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh usage",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SpeedStatPill(
                    icon = Icons.Outlined.ArrowDownward,
                    label = "Download",
                    value = downloadSpeed,
                    accent = MaterialTheme.colorScheme.primary
                )
                SpeedStatPill(
                    icon = Icons.Outlined.ArrowUpward,
                    label = "Upload",
                    value = uploadSpeed,
                    accent = skColors.wifi
                )
            }
        }
    }
}

@Composable
private fun SpeedStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun TelemetryMetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SkCard(
        modifier = modifier.clickable(onClick = onClick),
        borderColor = accent.copy(alpha = 0.3f)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}

@Composable
private fun LiveAppIconBubble(
    app: AppDataUsage,
    icon: Drawable?,
    isActiveNow: Boolean,
    onClick: () -> Unit
) {
    val skColors = LocalSkColors.current
    val badgeColor = when {
        app.isBackgroundBlocked -> skColors.blocked
        app.activeDeltaBytes > 0L -> skColors.wifi
        else -> MaterialTheme.colorScheme.primary
    }
    Column(
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            AppIconImage(
                drawable = icon,
                appName = app.appName,
                size = 46.dp,
                modifier = Modifier
                    .border(
                        width = if (app.isBackgroundBlocked || app.activeDeltaBytes > 0L) 2.dp else 1.dp,
                        color = if (app.isBackgroundBlocked) skColors.blocked else badgeColor.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(2.dp)
            )
            if (isActiveNow || app.isBackgroundBlocked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .padding(1.5.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = FormatUtils.formatCompactMb(app.totalBytes),
            style = MaterialTheme.typography.labelSmall,
            color = if (app.isBackgroundBlocked) skColors.blocked else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
        Text(
            text = app.appName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AppUsageRow(
    app: AppDataUsage,
    icon: Drawable?,
    onToggleBlock: () -> Unit
) {
    val skColors = LocalSkColors.current
    val total = app.totalBytes.coerceAtLeast(1L)
    val mobileFraction = (app.mobileBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    SkCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (app.isBackgroundBlocked) skColors.blocked.copy(alpha = 0.45f) else skColors.cardBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconImage(drawable = icon, appName = app.appName, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = FormatUtils.formatBytes(app.totalBytes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "M: ${FormatUtils.formatCompactMb(app.mobileBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = skColors.mobile
                    )
                    Text(
                        text = "W: ${FormatUtils.formatCompactMb(app.wifiBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = skColors.wifi
                    )
                    if (app.isBackgroundBlocked) {
                        Text(
                            text = "BLOCKED",
                            style = MaterialTheme.typography.labelSmall,
                            color = skColors.blocked,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (app.totalBytes > 0L) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(skColors.wifi.copy(alpha = 0.7f))
                    ) {
                        if (mobileFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(mobileFraction.coerceAtLeast(0.01f))
                                    .height(4.dp)
                                    .background(skColors.mobile)
                            )
                        }
                        if (mobileFraction < 1f) {
                            Box(
                                modifier = Modifier
                                    .weight((1f - mobileFraction).coerceAtLeast(0.01f))
                                    .height(4.dp)
                                    .background(skColors.wifi)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            IconButton(
                onClick = onToggleBlock,
                modifier = Modifier.testTag("block_btn_${app.packageName}")
            ) {
                Icon(
                    imageVector = if (app.isBackgroundBlocked) Icons.Outlined.Block else Icons.Outlined.Shield,
                    contentDescription = if (app.isBackgroundBlocked) "Unblock ${app.appName}" else "Block ${app.appName}",
                    tint = if (app.isBackgroundBlocked) skColors.blocked else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
