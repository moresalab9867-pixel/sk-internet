package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FormatUtils
import com.example.data.VpnConnectionState
import com.example.data.VpnMode
import com.example.ui.components.SkCard
import com.example.ui.theme.LocalSkColors
import com.example.viewmodel.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VpnScreen(
    state: MainUiState,
    onToggleConnect: () -> Unit,
    onSelectServer: (String) -> Unit,
    onModeChange: (VpnMode) -> Unit,
    onSaveEndpoint: (String, String) -> Unit,
    onTestPings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skColors = LocalSkColors.current
    var showCountrySheet by remember { mutableStateOf(false) }
    var hostInput by remember(state.prefs.customEndpointHost) { mutableStateOf(state.prefs.customEndpointHost) }
    var portInput by remember(state.prefs.customEndpointPort) { mutableStateOf(state.prefs.customEndpointPort) }

    val selectedServer = remember(state.prefs.selectedServerId, state.vpnServers) {
        state.vpnServers.firstOrNull { it.id == state.prefs.selectedServerId } ?: state.vpnServers.first()
    }
    val isConnected = state.vpnState == VpnConnectionState.CONNECTED
    val isConnecting = state.vpnState == VpnConnectionState.CONNECTING

    val pulse = rememberInfiniteTransition(label = "vpn_halo")
    val haloScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isConnected || isConnecting) 1.18f else 1.02f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "halo_scale"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Banner + Big Power Button
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    1.dp,
                    if (isConnected) skColors.wifi.copy(alpha = 0.5f) else skColors.cardBorder
                )
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sk_vpn_hero),
                        contentDescription = "SK VPN network globe",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xBB0B111E),
                                        Color(0xEE0B111E)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when (state.vpnState) {
                                VpnConnectionState.CONNECTED -> "CONNECTED"
                                VpnConnectionState.CONNECTING -> "CONNECTING…"
                                VpnConnectionState.DISCONNECTED -> "DISCONNECTED"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = when (state.vpnState) {
                                VpnConnectionState.CONNECTED -> skColors.wifi
                                VpnConnectionState.CONNECTING -> skColors.mobile
                                VpnConnectionState.DISCONNECTED -> Color(0xFFCBD5E1)
                            },
                            letterSpacing = 1.6.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isConnected) {
                                FormatUtils.formatDuration(state.vpnSessionSeconds)
                            } else {
                                selectedServer.country
                            },
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(22.dp))

                        // Animated Connect Power Button
                        Box(
                            modifier = Modifier.size(134.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(126.dp)
                                    .scale(haloScale)
                                    .clip(CircleShape)
                                    .background(
                                        (if (isConnected) skColors.wifi else MaterialTheme.colorScheme.primary)
                                            .copy(alpha = if (isConnected) 0.25f else 0.14f)
                                    )
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (isConnected) skColors.wifi else MaterialTheme.colorScheme.primary,
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onToggleConnect)
                                    .testTag("vpn_connect_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isConnecting) {
                                        CircularProgressIndicator(
                                            color = Color(0xFF0B111E),
                                            strokeWidth = 3.dp,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.PowerSettingsNew,
                                            contentDescription = if (isConnected) "Disconnect VPN" else "Connect VPN",
                                            tint = Color(0xFF0B111E),
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = if (isConnected) "Tap to Disconnect" else "Tap to Connect",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        }

        // Mode Switcher: On-Device Firewall vs Custom Endpoint
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VpnMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.prefs.vpnMode == mode,
                        onClick = { onModeChange(mode) },
                        label = { Text(mode.label, maxLines = 1) },
                        modifier = Modifier.weight(1f).testTag("vpn_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        // Transparent Info Notice
        item {
            SkCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (state.prefs.vpnMode == VpnMode.LOCAL_FIREWALL) {
                            "On-Device Firewall uses Android's real VpnService to block background traffic for ${state.prefs.blockedPackages.size} selected apps. No data is routed through any external server."
                        } else {
                            "Select a country profile and enter your own WireGuard / gateway endpoint. Remote routing requires a configured server host."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Selected Country Card
        item {
            SkCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showCountrySheet = true }
                    .testTag("vpn_country_selector")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = selectedServer.flagEmoji, fontSize = 28.sp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedServer.country,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedServer.city} · ${selectedServer.region}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selectedServer.measuredPingMs != null) {
                        Text(
                            text = "${selectedServer.measuredPingMs} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = skColors.wifi,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = "Choose country",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Custom Endpoint Configuration (only shown in CUSTOM_ENDPOINT mode)
        if (state.prefs.vpnMode == VpnMode.CUSTOM_ENDPOINT) {
            item {
                SkCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Dns,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Gateway Endpoint (${selectedServer.code})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedTextField(
                            value = hostInput,
                            onValueChange = { hostInput = it },
                            label = { Text("Server Host / IP") },
                            placeholder = { Text("vpn.example.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = portInput,
                            onValueChange = { portInput = it.filter(Char::isDigit).take(5) },
                            label = { Text("Port") },
                            placeholder = { Text("51820") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onSaveEndpoint(hostInput, portInput) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Endpoint")
                        }
                    }
                }
            }
        }

        // Tunnel Details
        item {
            SkCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Active DNS", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(state.prefs.customDns, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Blocked Apps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${state.prefs.blockedPackages.size}", style = MaterialTheme.typography.titleSmall, color = skColors.mobile)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Transport", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (state.liveNetwork.isWifi) "Wi-Fi" else if (state.liveNetwork.isMobile) "Mobile" else "Offline",
                            style = MaterialTheme.typography.titleSmall,
                            color = skColors.wifi
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showCountrySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCountrySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Select Country",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    OutlinedButton(
                        onClick = onTestPings,
                        enabled = !state.isTestingPing,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.isTestingPing) "Testing…" else "Test Ping")
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    items(state.vpnServers, key = { it.id }) { server ->
                        val isSelected = server.id == state.prefs.selectedServerId
                        SkCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectServer(server.id)
                                    showCountrySheet = false
                                },
                            borderColor = if (isSelected) MaterialTheme.colorScheme.primary else skColors.cardBorder
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = server.flagEmoji, fontSize = 24.sp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = server.country,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${server.city} · ${server.region}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (server.measuredPingMs != null) {
                                    Text(
                                        text = "${server.measuredPingMs} ms",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = skColors.wifi
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
