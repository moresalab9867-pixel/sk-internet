package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.skDataStore: DataStore<Preferences> by preferencesDataStore(name = "sk_internet_prefs")

data class StoredPrefs(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val speedUnit: SpeedUnit = SpeedUnit.BYTES_PER_SEC,
    val notification: NotificationSettings = NotificationSettings(),
    val dataPlan: DataPlanSettings = DataPlanSettings(),
    val profile: UserProfile = UserProfile(),
    val blockedPackages: Set<String> = emptySet(),
    val blockAllBackground: Boolean = false,
    val selectedServerId: String = "local",
    val vpnMode: VpnMode = VpnMode.LOCAL_FIREWALL,
    val customEndpointHost: String = "",
    val customEndpointPort: String = "51820",
    val customDns: String = "1.1.1.1",
    val killSwitchEnabled: Boolean = false,
    val baselineMobileBytes: Long = 0L,
    val baselineWifiBytes: Long = 0L,
    val speedTestHistory: List<SpeedTestResult> = emptyList()
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val NOTIF_ENABLED = booleanPreferencesKey("notif_enabled")
        val NOTIF_NUMBERS_ONLY = booleanPreferencesKey("notif_numbers_only")
        val NOTIF_SHOW_SPEED = booleanPreferencesKey("notif_show_speed")
        val PLAN_NAME = stringPreferencesKey("plan_name")
        val MOBILE_LIMIT_MB = longPreferencesKey("mobile_limit_mb")
        val WIFI_LIMIT_MB = longPreferencesKey("wifi_limit_mb")
        val CYCLE_START_DAY = intPreferencesKey("cycle_start_day")
        val WARNING_THRESHOLD = intPreferencesKey("warning_threshold")
        val CARRIER_OFFSET_MB = longPreferencesKey("carrier_offset_mb")
        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_EMAIL = stringPreferencesKey("profile_email")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
        val BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
        val BLOCK_ALL_BG = booleanPreferencesKey("block_all_bg")
        val SELECTED_SERVER_ID = stringPreferencesKey("selected_server_id")
        val VPN_MODE = stringPreferencesKey("vpn_mode")
        val CUSTOM_HOST = stringPreferencesKey("custom_host")
        val CUSTOM_PORT = stringPreferencesKey("custom_port")
        val CUSTOM_DNS = stringPreferencesKey("custom_dns")
        val KILL_SWITCH = booleanPreferencesKey("kill_switch")
        val BASELINE_MOBILE = longPreferencesKey("baseline_mobile")
        val BASELINE_WIFI = longPreferencesKey("baseline_wifi")
        val SPEED_HISTORY_JSON = stringPreferencesKey("speed_history_json")
    }

    val prefsFlow: Flow<StoredPrefs> = context.skDataStore.data.map { p ->
        StoredPrefs(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: ThemeMode.DARK.name) }
                .getOrDefault(ThemeMode.DARK),
            speedUnit = runCatching { SpeedUnit.valueOf(p[Keys.SPEED_UNIT] ?: SpeedUnit.BYTES_PER_SEC.name) }
                .getOrDefault(SpeedUnit.BYTES_PER_SEC),
            notification = NotificationSettings(
                enabled = p[Keys.NOTIF_ENABLED] ?: true,
                numbersOnly = p[Keys.NOTIF_NUMBERS_ONLY] ?: true,
                showSpeed = p[Keys.NOTIF_SHOW_SPEED] ?: false
            ),
            dataPlan = DataPlanSettings(
                planName = p[Keys.PLAN_NAME] ?: "Monthly Mobile Plan",
                mobileLimitMb = p[Keys.MOBILE_LIMIT_MB] ?: 10_240L,
                wifiLimitMb = p[Keys.WIFI_LIMIT_MB] ?: 0L,
                cycleStartDay = p[Keys.CYCLE_START_DAY] ?: 1,
                warningThresholdPercent = p[Keys.WARNING_THRESHOLD] ?: 80,
                carrierOffsetMb = p[Keys.CARRIER_OFFSET_MB] ?: 0L
            ),
            profile = UserProfile(
                name = p[Keys.PROFILE_NAME] ?: "SK User",
                email = p[Keys.PROFILE_EMAIL] ?: "",
                photoPath = p[Keys.PROFILE_PHOTO_PATH]
            ),
            blockedPackages = p[Keys.BLOCKED_PACKAGES] ?: emptySet(),
            blockAllBackground = p[Keys.BLOCK_ALL_BG] ?: false,
            selectedServerId = p[Keys.SELECTED_SERVER_ID] ?: "local",
            vpnMode = runCatching { VpnMode.valueOf(p[Keys.VPN_MODE] ?: VpnMode.LOCAL_FIREWALL.name) }
                .getOrDefault(VpnMode.LOCAL_FIREWALL),
            customEndpointHost = p[Keys.CUSTOM_HOST] ?: "",
            customEndpointPort = p[Keys.CUSTOM_PORT] ?: "51820",
            customDns = p[Keys.CUSTOM_DNS] ?: "1.1.1.1",
            killSwitchEnabled = p[Keys.KILL_SWITCH] ?: false,
            baselineMobileBytes = p[Keys.BASELINE_MOBILE] ?: 0L,
            baselineWifiBytes = p[Keys.BASELINE_WIFI] ?: 0L,
            speedTestHistory = decodeSpeedHistory(p[Keys.SPEED_HISTORY_JSON])
        )
    }

    suspend fun getSnapshot(): StoredPrefs = prefsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.skDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSpeedUnit(unit: SpeedUnit) {
        context.skDataStore.edit { it[Keys.SPEED_UNIT] = unit.name }
    }

    suspend fun setNotificationSettings(settings: NotificationSettings) {
        context.skDataStore.edit {
            it[Keys.NOTIF_ENABLED] = settings.enabled
            it[Keys.NOTIF_NUMBERS_ONLY] = settings.numbersOnly
            it[Keys.NOTIF_SHOW_SPEED] = settings.showSpeed
        }
    }

    suspend fun setDataPlan(plan: DataPlanSettings) {
        context.skDataStore.edit {
            it[Keys.PLAN_NAME] = plan.planName
            it[Keys.MOBILE_LIMIT_MB] = plan.mobileLimitMb
            it[Keys.WIFI_LIMIT_MB] = plan.wifiLimitMb
            it[Keys.CYCLE_START_DAY] = plan.cycleStartDay
            it[Keys.WARNING_THRESHOLD] = plan.warningThresholdPercent
            it[Keys.CARRIER_OFFSET_MB] = plan.carrierOffsetMb
        }
    }

    suspend fun setProfile(name: String, email: String) {
        context.skDataStore.edit {
            it[Keys.PROFILE_NAME] = name.trim().ifEmpty { "SK User" }
            it[Keys.PROFILE_EMAIL] = email.trim()
        }
    }

    suspend fun setProfilePhotoPath(path: String?) {
        context.skDataStore.edit {
            if (path == null) it.remove(Keys.PROFILE_PHOTO_PATH)
            else it[Keys.PROFILE_PHOTO_PATH] = path
        }
    }

    suspend fun setBlockedPackages(packages: Set<String>, blockAll: Boolean) {
        context.skDataStore.edit {
            it[Keys.BLOCKED_PACKAGES] = packages
            it[Keys.BLOCK_ALL_BG] = blockAll
        }
    }

    suspend fun setSelectedServer(serverId: String) {
        context.skDataStore.edit { it[Keys.SELECTED_SERVER_ID] = serverId }
    }

    suspend fun setVpnMode(mode: VpnMode) {
        context.skDataStore.edit { it[Keys.VPN_MODE] = mode.name }
    }

    suspend fun setCustomEndpoint(host: String, port: String) {
        context.skDataStore.edit {
            it[Keys.CUSTOM_HOST] = host.trim()
            it[Keys.CUSTOM_PORT] = port.trim().ifEmpty { "51820" }
        }
    }

    suspend fun setCustomDns(dns: String) {
        context.skDataStore.edit { it[Keys.CUSTOM_DNS] = dns.trim().ifEmpty { "1.1.1.1" } }
    }

    suspend fun setKillSwitch(enabled: Boolean) {
        context.skDataStore.edit { it[Keys.KILL_SWITCH] = enabled }
    }

    suspend fun setBaselines(mobileBytes: Long, wifiBytes: Long) {
        context.skDataStore.edit {
            it[Keys.BASELINE_MOBILE] = mobileBytes
            it[Keys.BASELINE_WIFI] = wifiBytes
        }
    }

    suspend fun addSpeedTestResult(result: SpeedTestResult) {
        context.skDataStore.edit { prefs ->
            val current = decodeSpeedHistory(prefs[Keys.SPEED_HISTORY_JSON]).toMutableList()
            current.add(0, result)
            val trimmed = current.take(15)
            prefs[Keys.SPEED_HISTORY_JSON] = encodeSpeedHistory(trimmed)
        }
    }

    suspend fun clearSpeedHistory() {
        context.skDataStore.edit { it.remove(Keys.SPEED_HISTORY_JSON) }
    }

    private fun encodeSpeedHistory(items: List<SpeedTestResult>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("ts", item.timestampMs)
                    put("ping", item.pingMs)
                    put("dl", item.downloadMbps)
                    put("ul", item.uploadMbps ?: -1.0)
                    put("net", item.networkType)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeSpeedHistory(json: String?): List<SpeedTestResult> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val ul = o.optDouble("ul", -1.0)
                    add(
                        SpeedTestResult(
                            id = o.optLong("id", i.toLong()),
                            timestampMs = o.optLong("ts", 0L),
                            pingMs = o.optInt("ping", 0),
                            downloadMbps = o.optDouble("dl", 0.0),
                            uploadMbps = if (ul >= 0.0) ul else null,
                            networkType = o.optString("net", "Wi-Fi")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
