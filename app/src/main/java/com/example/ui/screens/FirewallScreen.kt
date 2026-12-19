package com.example.ui.screens

import android.graphics.drawable.Drawable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DataSaverOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FormatUtils
import com.example.data.VpnConnectionState
import com.example.ui.components.AppIconImage
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SkCard
import com.example.ui.theme.LocalSkColors
import com.example.viewmodel.MainUiState

private enum class FirewallFilter(val label: String) {
    ALL("All"),
    BLOCKED("Blocked"),
    ALLOWED("Allowed")
}

@Composable
fun FirewallScreen(
    state: MainUiState,
    getAppIcon: (String) -> Drawable?,
    onToggleBlockApp: (String) -> Unit,
    onBlockAll: (Boolean) -> Unit,
    onToggleFirewallTunnel: () -> Unit,
    onOpenSystemDataSaver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skColors = LocalSkColors.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(FirewallFilter.ALL) }

    val blockedCount = state.prefs.blockedPackages.size
    val isTunnelActive = state.vpnState == VpnConnectionState.CONNECTED

    val filtered = remember(state.apps, query, filter) {
        val q = query.trim().lowercase()
        state.apps.filter { app ->
            val matchesQuery = q.isEmpty() || app.appName.lowercase().contains(q)
            val matchesFilter = when (filter) {
                FirewallFilter.ALL -> true
                FirewallFilter.BLOCKED -> app.isBackgroundBlocked
                FirewallFilter.ALLOWED -> !app.isBackgroundBlocked
            }
            matchesQuery && matchesFilter
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Master Firewall Status Card
        item {
            SkCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (isTunnelActive) skColors.wifiContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceContainer,
                borderColor = if (isTunnelActive) skColors.wifi.copy(alpha = 0.45f) else skColors.cardBorder
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isTunnelActive) skColors.wifi.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = if (isTunnelActive) skColors.wifi else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Background Data Firewall",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isTunnelActive) {
                                    "Active · $blockedCount apps blocked"
                                } else {
                                    "Paused · $blockedCount rules saved"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isTunnelActive) skColors.wifi else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Controls background internet access locally on your device using Android VpnService. Blocked apps cannot transmit data while active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onToggleFirewallTunnel,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTunnelActive) skColors.blocked else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("firewall_toggle_tunnel_btn")
                    ) {
                        Text(
                            text = if (isTunnelActive) "Stop Firewall Tunnel" else "Activate Firewall Tunnel",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onBlockAll(true) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("block_all_apps_btn")
                        ) {
                            Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Block All", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onBlockAll(false) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("allow_all_apps_btn")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Allow All", maxLines = 1)
                        }
                    }
                }
            }
        }

        // System Data Saver Shortcut
        item {
            SkCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DataSaverOn,
                        contentDescription = null,
                        tint = skColors.mobile,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Android System Data Saver",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Manage OS-level background mobile data restrictions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenSystemDataSaver,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("system_data_saver_btn")
                    ) {
                        Text("Open")
                    }
                }
            }
        }

        // Search & Filter Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter apps…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear")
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
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FirewallFilter.entries.forEach { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = {
                                val count = when (f) {
                                    FirewallFilter.ALL -> state.apps.size
                                    FirewallFilter.BLOCKED -> blockedCount
                                    FirewallFilter.ALLOWED -> (state.apps.size - blockedCount).coerceAtLeast(0)
                                }
                                Text("${f.label} ($count)")
                            }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.Apps,
                    title = "No apps in this filter",
                    subtitle = "Switch filters or clear the search query."
                )
            }
        } else {
            items(filtered, key = { "fw_${it.packageName}" }) { app ->
                SkCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (app.isBackgroundBlocked) skColors.blocked.copy(alpha = 0.45f) else skColors.cardBorder
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(drawable = getAppIcon(app.packageName), appName = app.appName, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${FormatUtils.formatBytes(app.totalBytes)} · ${if (app.isBackgroundBlocked) "Blocked" else "Allowed"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (app.isBackgroundBlocked) skColors.blocked else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = !app.isBackgroundBlocked,
                            onCheckedChange = { onToggleBlockApp(app.packageName) },
                            modifier = Modifier.testTag("fw_switch_${app.packageName}"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                                checkedTrackColor = skColors.wifi,
                                uncheckedThumbColor = skColors.blocked,
                                uncheckedTrackColor = skColors.blockedContainer
                            )
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
