package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DataPlanSettings
import com.example.data.FormatUtils
import com.example.ui.components.CircularPlanGauge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SectionHeader
import com.example.ui.components.SkCard
import com.example.ui.components.SpeedGauge
import com.example.ui.theme.LocalSkColors
import com.example.viewmodel.MainUiState
import java.util.Locale

enum class PlanSpeedTab(val label: String) {
    SPEED("Speed Test"),
    PLAN("Data Plan")
}

@Composable
fun SpeedPlanScreen(
    state: MainUiState,
    initialTab: PlanSpeedTab = PlanSpeedTab.SPEED,
    onStartSpeedTest: () -> Unit,
    onCancelSpeedTest: () -> Unit,
    onClearSpeedHistory: () -> Unit,
    onSavePlan: (DataPlanSettings) -> Unit,
    onResetSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val skColors = LocalSkColors.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showEditPlanDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Segmented tab chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlanSpeedTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.weight(1f).testTag("subtab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        if (activeTab == PlanSpeedTab.SPEED) {
            // Live Speedometer Card
            item {
                SkCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SpeedGauge(
                            speedMbps = state.speedTest.currentMbps,
                            maxMbps = maxOf(50.0, (state.speedTest.currentMbps * 1.25)),
                            phaseLabel = state.speedTest.errorMessage ?: state.speedTest.phase.ifBlank {
                                if (state.liveNetwork.isConnected) "Connected · ${state.liveNetwork.activeTransport}" else "Offline"
                            },
                            modifier = Modifier.fillMaxWidth(0.78f)
                        )

                        if (state.speedTest.isRunning) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { state.speedTest.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatBlock(
                                icon = Icons.Outlined.NetworkCheck,
                                label = "Ping",
                                value = state.speedTest.pingMs?.let { "$it ms" } ?: "—",
                                accent = skColors.mobile
                            )
                            StatBlock(
                                icon = Icons.Outlined.ArrowDownward,
                                label = "Download",
                                value = state.speedTest.downloadMbps?.let {
                                    String.format(Locale.US, "%.1f Mbps", it)
                                } ?: "—",
                                accent = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = {
                                if (state.speedTest.isRunning) onCancelSpeedTest() else onStartSpeedTest()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.speedTest.isRunning) skColors.blocked else MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("start_speed_test_btn")
                        ) {
                            Text(
                                text = if (state.speedTest.isRunning) "Cancel Test" else "Start Speed Test",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Live real-time rate strip
            item {
                SkCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Live Device Throughput",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "↓ ${FormatUtils.formatSpeed(state.liveNetwork.downloadSpeedBps, state.prefs.speedUnit)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // History Section
            item {
                SectionHeader(
                    title = "Recent Speed Tests",
                    trailing = {
                        if (state.prefs.speedTestHistory.isNotEmpty()) {
                            IconButton(onClick = onClearSpeedHistory) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Clear speed test history",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
            }

            if (state.prefs.speedTestHistory.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Speed,
                        title = "No speed tests yet",
                        subtitle = "Run a live test above to measure ping and download Mbps."
                    )
                }
            } else {
                items(state.prefs.speedTestHistory, key = { it.id }) { item ->
                    SkCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = item.networkType,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = FormatUtils.formatTimestamp(item.timestampMs),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(
                                    text = "${item.pingMs} ms",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = skColors.mobile
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f Mbps", item.downloadMbps),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // DATA PLAN TAB
            val plan = state.prefs.dataPlan
            val mobileUsedBytes = if (state.hasUsageAccess && state.periodMobileBytes > 0L) {
                state.periodMobileBytes
            } else {
                (state.liveNetwork.mobileTotalBytes - state.prefs.baselineMobileBytes).coerceAtLeast(0L)
            }
            val totalUsedBytes = mobileUsedBytes + (plan.carrierOffsetMb * 1024L * 1024L)
            val limitBytes = (plan.mobileLimitMb.coerceAtLeast(1L)) * 1024L * 1024L
            val remainingBytes = (limitBytes - totalUsedBytes).coerceAtLeast(0L)
            val progress = (totalUsedBytes.toFloat() / limitBytes.toFloat()).coerceIn(0f, 1f)
            val isWarning = (progress * 100f) >= plan.warningThresholdPercent
            val daysLeft = FormatUtils.daysLeftInBillingCycle(plan.cycleStartDay)
            val dailyBudgetBytes = remainingBytes / daysLeft.coerceAtLeast(1)

            item {
                SkCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = plan.planName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Limit: ${FormatUtils.formatBytes(limitBytes)} · Alert at ${plan.warningThresholdPercent}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        CircularPlanGauge(
                            progress = progress,
                            usedText = FormatUtils.formatBytes(totalUsedBytes),
                            remainingText = FormatUtils.formatBytes(remainingBytes),
                            isWarning = isWarning,
                            modifier = Modifier.size(196.dp)
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatBlock(
                                icon = Icons.Outlined.CalendarMonth,
                                label = "Days Left",
                                value = "$daysLeft d",
                                accent = skColors.wifi
                            )
                            StatBlock(
                                icon = Icons.Outlined.Speed,
                                label = "Daily Budget",
                                value = FormatUtils.formatBytes(dailyBudgetBytes),
                                accent = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showEditPlanDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("edit_data_plan_btn")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Plan")
                            }
                            OutlinedButton(
                                onClick = onResetSession,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reset Session")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showEditPlanDialog) {
        EditDataPlanDialog(
            current = state.prefs.dataPlan,
            onDismiss = { showEditPlanDialog = false },
            onSave = { updated ->
                onSavePlan(updated)
                showEditPlanDialog = false
            }
        )
    }
}

@Composable
private fun StatBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EditDataPlanDialog(
    current: DataPlanSettings,
    onDismiss: () -> Unit,
    onSave: (DataPlanSettings) -> Unit
) {
    var name by remember { mutableStateOf(current.planName) }
    var limitGb by remember { mutableStateOf(String.format(Locale.US, "%.1f", current.mobileLimitMb / 1024.0)) }
    var cycleDay by remember { mutableStateOf(current.cycleStartDay.toString()) }
    var threshold by remember { mutableStateOf(current.warningThresholdPercent.toString()) }
    var offsetMb by remember { mutableStateOf(current.carrierOffsetMb.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Data Plan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Plan Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = limitGb,
                    onValueChange = { limitGb = it },
                    label = { Text("Mobile Data Limit (GB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cycleDay,
                    onValueChange = { cycleDay = it.filter(Char::isDigit).take(2) },
                    label = { Text("Billing Reset Day (1–31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = threshold,
                    onValueChange = { threshold = it.filter(Char::isDigit).take(3) },
                    label = { Text("Warning Threshold (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = offsetMb,
                    onValueChange = { offsetMb = it.filter(Char::isDigit) },
                    label = { Text("Already Used Offset (MB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mb = ((limitGb.toDoubleOrNull() ?: 10.0) * 1024.0).toLong().coerceAtLeast(100L)
                    onSave(
                        DataPlanSettings(
                            planName = name.trim().ifEmpty { "Monthly Mobile Plan" },
                            mobileLimitMb = mb,
                            wifiLimitMb = current.wifiLimitMb,
                            cycleStartDay = (cycleDay.toIntOrNull() ?: 1).coerceIn(1, 31),
                            warningThresholdPercent = (threshold.toIntOrNull() ?: 80).coerceIn(10, 100),
                            carrierOffsetMb = offsetMb.toLongOrNull() ?: 0L
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
