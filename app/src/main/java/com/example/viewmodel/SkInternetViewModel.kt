package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDataUsage
import com.example.data.AppFilter
import com.example.data.AppUsageRepository
import com.example.data.DEFAULT_VPN_SERVERS
import com.example.data.DataPlanSettings
import com.example.data.LiveNetworkSnapshot
import com.example.data.NotificationSettings
import com.example.data.PreferencesRepository
import com.example.data.SpeedTestResult
import com.example.data.SpeedTestState
import com.example.data.SpeedTestRepository
import com.example.data.SpeedUnit
import com.example.data.StoredPrefs
import com.example.data.ThemeMode
import com.example.data.UsagePeriod
import com.example.data.VpnConnectionState
import com.example.data.VpnMode
import com.example.data.VpnServer
import com.example.service.DataMonitorService
import com.example.service.SkVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class MainUiState(
    val prefs: StoredPrefs = StoredPrefs(),
    val liveNetwork: LiveNetworkSnapshot = LiveNetworkSnapshot(),
    val periodMobileBytes: Long = 0L,
    val periodWifiBytes: Long = 0L,
    val selectedPeriod: UsagePeriod = UsagePeriod.TODAY,
    val appFilter: AppFilter = AppFilter.ALL,
    val searchQuery: String = "",
    val apps: List<AppDataUsage> = emptyList(),
    val isLoadingApps: Boolean = true,
    val hasUsageAccess: Boolean = false,
    val vpnServers: List<VpnServer> = DEFAULT_VPN_SERVERS,
    val vpnState: VpnConnectionState = VpnConnectionState.DISCONNECTED,
    val vpnSessionSeconds: Long = 0L,
    val vpnActiveLabel: String = "Local Firewall",
    val isTestingPing: Boolean = false,
    val speedTest: SpeedTestState = SpeedTestState(),
    val statusMessage: String? = null
)

class SkInternetViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context get() = getApplication<Application>().applicationContext
    private val prefsRepo = PreferencesRepository(context)
    private val usageRepo = AppUsageRepository(context)
    private val speedRepo = SpeedTestRepository()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var speedTestJob: Job? = null
    private var previousAppBytes = mapOf<String, Long>()
    private var lastTrafficPollTime = System.currentTimeMillis()
    private var lastTrafficCounters = usageRepo.readDeviceTrafficBytes()

    init {
        observePreferences()
        observeVpnService()
        startLiveTelemetryLoop()
        refreshApps()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepo.prefsFlow.collect { stored ->
                _uiState.update { current ->
                    val updatedApps = current.apps.map { app ->
                        app.copy(isBackgroundBlocked = stored.blockedPackages.contains(app.packageName))
                    }
                    current.copy(prefs = stored, apps = updatedApps)
                }
            }
        }
    }

    private fun observeVpnService() {
        viewModelScope.launch {
            SkVpnService.state.collect { st ->
                _uiState.update { it.copy(vpnState = st) }
            }
        }
        viewModelScope.launch {
            SkVpnService.activeProfileLabel.collect { lbl ->
                _uiState.update { it.copy(vpnActiveLabel = lbl) }
            }
        }
    }

    private fun startLiveTelemetryLoop() {
        viewModelScope.launch(Dispatchers.IO) {
            var tick = 0
            while (isActive) {
                val now = System.currentTimeMillis()
                val dtSec = ((now - lastTrafficPollTime).coerceAtLeast(500L)) / 1000.0
                lastTrafficPollTime = now

                val counters = usageRepo.readDeviceTrafficBytes()
                val rxDelta = ((counters.mobileRx + counters.wifiRx) - (lastTrafficCounters.mobileRx + lastTrafficCounters.wifiRx)).coerceAtLeast(0L)
                val txDelta = ((counters.mobileTx + counters.wifiTx) - (lastTrafficCounters.mobileTx + lastTrafficCounters.wifiTx)).coerceAtLeast(0L)
                lastTrafficCounters = counters

                val (isConnected, isWifi, transportLabel) = usageRepo.readActiveNetworkInfo()
                val snapshot = LiveNetworkSnapshot(
                    mobileRxBytes = counters.mobileRx,
                    mobileTxBytes = counters.mobileTx,
                    wifiRxBytes = counters.wifiRx,
                    wifiTxBytes = counters.wifiTx,
                    downloadSpeedBps = (rxDelta / dtSec).toLong(),
                    uploadSpeedBps = (txDelta / dtSec).toLong(),
                    activeTransport = transportLabel,
                    isConnected = isConnected,
                    isWifi = isWifi,
                    isMobile = isConnected && !isWifi,
                    networkName = transportLabel
                )

                val vpnStart = SkVpnService.connectedAtMs.value
                val sessionSec = if (vpnStart != null && SkVpnService.state.value == VpnConnectionState.CONNECTED) {
                    ((now - vpnStart) / 1000L).coerceAtLeast(0L)
                } else 0L

                val hasAccess = usageRepo.hasUsageAccess()
                _uiState.update {
                    it.copy(
                        liveNetwork = snapshot,
                        vpnSessionSeconds = sessionSec,
                        hasUsageAccess = hasAccess
                    )
                }

                // Refresh period totals & per-app usage every 5 seconds
                if (tick % 5 == 0) {
                    val state = _uiState.value
                    val (periodMobile, periodWifi) = usageRepo.queryPeriodTotals(
                        state.selectedPeriod,
                        state.prefs.dataPlan.cycleStartDay
                    )
                    _uiState.update {
                        it.copy(periodMobileBytes = periodMobile, periodWifiBytes = periodWifi)
                    }
                    if (tick > 0 && tick % 10 == 0) {
                        refreshAppsInternal(showSpinner = false)
                    }
                }
                tick++
                delay(1000L)
            }
        }
    }

    fun refreshUsagePermissionAndApps() {
        val granted = usageRepo.hasUsageAccess()
        _uiState.update { it.copy(hasUsageAccess = granted) }
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            refreshAppsInternal(showSpinner = _uiState.value.apps.isEmpty())
        }
    }

    private suspend fun refreshAppsInternal(showSpinner: Boolean) {
        if (showSpinner) {
            _uiState.update { it.copy(isLoadingApps = true) }
        }
        val state = _uiState.value
        val loaded = usageRepo.loadAppsWithUsage(
            period = state.selectedPeriod,
            cycleStartDay = state.prefs.dataPlan.cycleStartDay,
            blockedPackages = state.prefs.blockedPackages,
            previousBytesMap = previousAppBytes
        )
        previousAppBytes = loaded.associate { it.packageName to it.totalBytes }
        val (periodMobile, periodWifi) = usageRepo.queryPeriodTotals(
            state.selectedPeriod,
            state.prefs.dataPlan.cycleStartDay
        )
        _uiState.update {
            it.copy(
                apps = loaded,
                periodMobileBytes = periodMobile,
                periodWifiBytes = periodWifi,
                hasUsageAccess = usageRepo.hasUsageAccess(),
                isLoadingApps = false
            )
        }
    }

    fun getAppIcon(packageName: String): Drawable? = usageRepo.getAppIcon(packageName)

    fun setPeriod(period: UsagePeriod) {
        _uiState.update { it.copy(selectedPeriod = period) }
        refreshApps()
    }

    fun setAppFilter(filter: AppFilter) {
        _uiState.update { it.copy(appFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    // ---- Notifications ----
    fun updateNotificationSettings(settings: NotificationSettings, hasNotifPermission: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationSettings(settings)
            if (settings.enabled && hasNotifPermission) {
                DataMonitorService.start(context)
            } else if (!settings.enabled) {
                DataMonitorService.stop(context)
            }
        }
    }

    fun syncMonitorService(hasNotifPermission: Boolean) {
        val enabled = _uiState.value.prefs.notification.enabled
        if (enabled && hasNotifPermission) {
            runCatching { DataMonitorService.start(context) }
        }
    }

    // ---- Firewall ----
    fun toggleBlockApp(packageName: String) {
        viewModelScope.launch {
            val currentBlocked = _uiState.value.prefs.blockedPackages.toMutableSet()
            if (currentBlocked.contains(packageName)) currentBlocked.remove(packageName)
            else currentBlocked.add(packageName)
            val allBlocked = _uiState.value.apps.isNotEmpty() &&
                _uiState.value.apps.all { currentBlocked.contains(it.packageName) }
            prefsRepo.setBlockedPackages(currentBlocked, allBlocked)
            if (SkVpnService.state.value == VpnConnectionState.CONNECTED) {
                val server = currentSelectedServer()
                SkVpnService.startOrUpdate(
                    context = context,
                    blockedPackages = currentBlocked,
                    profileLabel = server.country,
                    dns = _uiState.value.prefs.customDns
                )
            }
        }
    }

    fun setBlockAllBackground(blockAll: Boolean) {
        viewModelScope.launch {
            val targetSet = if (blockAll) {
                _uiState.value.apps.map { it.packageName }.toSet()
            } else {
                emptySet()
            }
            prefsRepo.setBlockedPackages(targetSet, blockAll)
            if (SkVpnService.state.value == VpnConnectionState.CONNECTED) {
                val server = currentSelectedServer()
                SkVpnService.startOrUpdate(
                    context = context,
                    blockedPackages = targetSet,
                    profileLabel = server.country,
                    dns = _uiState.value.prefs.customDns
                )
            }
            _uiState.update {
                it.copy(
                    statusMessage = if (blockAll) {
                        "Blocked background data for ${targetSet.size} apps"
                    } else {
                        "Allowed background data for all apps"
                    }
                )
            }
        }
    }

    // ---- VPN ----
    fun currentSelectedServer(): VpnServer {
        val id = _uiState.value.prefs.selectedServerId
        return _uiState.value.vpnServers.firstOrNull { it.id == id } ?: _uiState.value.vpnServers.first()
    }

    fun selectVpnServer(serverId: String) {
        viewModelScope.launch {
            prefsRepo.setSelectedServer(serverId)
            val server = _uiState.value.vpnServers.firstOrNull { it.id == serverId }
            if (server != null && SkVpnService.state.value == VpnConnectionState.CONNECTED) {
                SkVpnService.startOrUpdate(
                    context = context,
                    blockedPackages = _uiState.value.prefs.blockedPackages,
                    profileLabel = server.country,
                    dns = _uiState.value.prefs.customDns
                )
            }
        }
    }

    fun setVpnMode(mode: VpnMode) {
        viewModelScope.launch { prefsRepo.setVpnMode(mode) }
    }

    fun saveCustomEndpoint(host: String, port: String) {
        viewModelScope.launch {
            prefsRepo.setCustomEndpoint(host, port)
            _uiState.update { it.copy(statusMessage = "Endpoint settings saved") }
        }
    }

    fun setCustomDns(dns: String) {
        viewModelScope.launch {
            prefsRepo.setCustomDns(dns)
            if (SkVpnService.state.value == VpnConnectionState.CONNECTED) {
                val server = currentSelectedServer()
                SkVpnService.startOrUpdate(
                    context = context,
                    blockedPackages = _uiState.value.prefs.blockedPackages,
                    profileLabel = server.country,
                    dns = dns
                )
            }
        }
    }

    fun setKillSwitch(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setKillSwitch(enabled) }
    }

    fun prepareVpnIntent(): Intent? = VpnService.prepare(context)

    fun startVpnTunnel() {
        val prefs = _uiState.value.prefs
        val server = currentSelectedServer()
        if (prefs.vpnMode == VpnMode.CUSTOM_ENDPOINT && prefs.customEndpointHost.isBlank()) {
            _uiState.update {
                it.copy(statusMessage = "Enter a valid server host or switch to On-Device Firewall mode")
            }
            return
        }
        SkVpnService.startOrUpdate(
            context = context,
            blockedPackages = prefs.blockedPackages,
            profileLabel = if (prefs.vpnMode == VpnMode.LOCAL_FIREWALL) "Local Firewall" else server.country,
            dns = prefs.customDns
        )
    }

    fun stopVpnTunnel() {
        SkVpnService.stop(context)
    }

    fun testServerPings() {
        if (_uiState.value.isTestingPing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingPing = true) }
            val updated = _uiState.value.vpnServers.map { server ->
                val ping = speedRepo.measurePingMs(server.defaultPingHost)
                server.copy(measuredPingMs = ping)
            }
            _uiState.update { it.copy(vpnServers = updated, isTestingPing = false) }
        }
    }

    // ---- Speed Test ----
    fun startSpeedTest() {
        if (_uiState.value.speedTest.isRunning) return
        speedTestJob?.cancel()
        speedTestJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    speedTest = SpeedTestState(
                        isRunning = true,
                        phase = "Starting…",
                        progress = 0.05f
                    )
                )
            }
            val result = speedRepo.runDownloadSpeedTest { phase, currentMbps, progress ->
                _uiState.update {
                    it.copy(
                        speedTest = it.speedTest.copy(
                            isRunning = progress < 1f,
                            phase = phase,
                            currentMbps = currentMbps,
                            progress = progress
                        )
                    )
                }
            }
            result.onSuccess { (ping, dlMbps) ->
                val netLabel = if (_uiState.value.liveNetwork.isWifi) "Wi-Fi" else "Mobile"
                val entry = SpeedTestResult(
                    id = System.currentTimeMillis(),
                    timestampMs = System.currentTimeMillis(),
                    pingMs = ping,
                    downloadMbps = dlMbps,
                    uploadMbps = null,
                    networkType = netLabel
                )
                prefsRepo.addSpeedTestResult(entry)
                _uiState.update {
                    it.copy(
                        speedTest = SpeedTestState(
                            isRunning = false,
                            phase = "Complete",
                            currentMbps = dlMbps,
                            pingMs = ping,
                            downloadMbps = dlMbps,
                            progress = 1f
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        speedTest = SpeedTestState(
                            isRunning = false,
                            phase = "",
                            errorMessage = err.message ?: "Speed test failed"
                        )
                    )
                }
            }
        }
    }

    fun cancelSpeedTest() {
        speedTestJob?.cancel()
        _uiState.update { it.copy(speedTest = SpeedTestState()) }
    }

    fun clearSpeedHistory() {
        viewModelScope.launch { prefsRepo.clearSpeedHistory() }
    }

    // ---- Data Plan ----
    fun updateDataPlan(plan: DataPlanSettings) {
        viewModelScope.launch {
            prefsRepo.setDataPlan(plan)
            _uiState.update { it.copy(statusMessage = "Data plan updated") }
        }
    }

    fun resetSessionCounters() {
        viewModelScope.launch {
            val counters = usageRepo.readDeviceTrafficBytes()
            prefsRepo.setBaselines(
                mobileBytes = counters.mobileRx + counters.mobileTx,
                wifiBytes = counters.wifiRx + counters.wifiTx
            )
            _uiState.update { it.copy(statusMessage = "Session counters reset to 0 MB") }
        }
    }

    // ---- Settings & Profile ----
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setSpeedUnit(unit: SpeedUnit) {
        viewModelScope.launch { prefsRepo.setSpeedUnit(unit) }
    }

    fun updateProfile(name: String, email: String) {
        viewModelScope.launch {
            prefsRepo.setProfile(name, email)
            _uiState.update { it.copy(statusMessage = "Profile saved") }
        }
    }

    fun saveProfilePhoto(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val targetFile = File(context.filesDir, "sk_profile_photo.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                prefsRepo.setProfilePhotoPath(targetFile.absolutePath + "?t=" + System.currentTimeMillis())
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(statusMessage = "Profile photo updated") }
                }
            }.onFailure {
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(statusMessage = "Could not load selected photo") }
                }
            }
        }
    }

    fun removeProfilePhoto() {
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(context.filesDir, "sk_profile_photo.jpg")
            if (file.exists()) file.delete()
            prefsRepo.setProfilePhotoPath(null)
        }
    }

    // ---- System Settings Intents ----
    fun openUsageAccessSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    fun openSystemDataSaverSettings() {
        runCatching {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                Intent(Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            } else {
                Intent(Settings.ACTION_DATA_USAGE_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_WIRELESS_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                )
            }
        }
    }

    fun openAppNotificationSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    fun openBatterySettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }
}
