package com.example.data

import androidx.compose.runtime.Immutable

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class SpeedUnit(val label: String) {
    BYTES_PER_SEC("KB/s · MB/s"),
    BITS_PER_SEC("Mbps")
}

enum class UsagePeriod(val label: String) {
    TODAY("Today"),
    WEEK("7 Days"),
    MONTH("30 Days")
}

enum class AppFilter(val label: String) {
    ALL("All"),
    MOBILE("Mobile"),
    WIFI("Wi-Fi"),
    BLOCKED("Blocked")
}

enum class VpnMode(val label: String) {
    LOCAL_FIREWALL("On-Device Firewall"),
    CUSTOM_ENDPOINT("Custom Endpoint")
}

enum class VpnConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

@Immutable
data class AppDataUsage(
    val packageName: String,
    val appName: String,
    val uid: Int,
    val mobileBytes: Long,
    val wifiBytes: Long,
    val isBackgroundBlocked: Boolean = false,
    val isSystemApp: Boolean = false,
    val activeDeltaBytes: Long = 0L
) {
    val totalBytes: Long get() = mobileBytes + wifiBytes
}

@Immutable
data class VpnServer(
    val id: String,
    val country: String,
    val city: String,
    val flagEmoji: String,
    val code: String,
    val region: String,
    val defaultPingHost: String,
    val measuredPingMs: Int? = null
)

@Immutable
data class SpeedTestResult(
    val id: Long,
    val timestampMs: Long,
    val pingMs: Int,
    val downloadMbps: Double,
    val uploadMbps: Double?,
    val networkType: String
)

@Immutable
data class LiveNetworkSnapshot(
    val mobileRxBytes: Long = 0L,
    val mobileTxBytes: Long = 0L,
    val wifiRxBytes: Long = 0L,
    val wifiTxBytes: Long = 0L,
    val downloadSpeedBps: Long = 0L,
    val uploadSpeedBps: Long = 0L,
    val activeTransport: String = "Offline",
    val isConnected: Boolean = false,
    val isWifi: Boolean = false,
    val isMobile: Boolean = false,
    val networkName: String = ""
) {
    val mobileTotalBytes: Long get() = mobileRxBytes + mobileTxBytes
    val wifiTotalBytes: Long get() = wifiRxBytes + wifiTxBytes
    val totalSpeedBps: Long get() = downloadSpeedBps + uploadSpeedBps
}

@Immutable
data class DataPlanSettings(
    val planName: String = "Monthly Mobile Plan",
    val mobileLimitMb: Long = 10_240L, // 10 GB default target
    val wifiLimitMb: Long = 0L, // 0 = Unlimited
    val cycleStartDay: Int = 1,
    val warningThresholdPercent: Int = 80,
    val carrierOffsetMb: Long = 0L
)

@Immutable
data class NotificationSettings(
    val enabled: Boolean = true,
    val numbersOnly: Boolean = true,
    val showSpeed: Boolean = false
)

@Immutable
data class UserProfile(
    val name: String = "SK User",
    val email: String = "",
    val photoPath: String? = null
)

@Immutable
data class SpeedTestState(
    val isRunning: Boolean = false,
    val phase: String = "",
    val currentMbps: Double = 0.0,
    val pingMs: Int? = null,
    val downloadMbps: Double? = null,
    val progress: Float = 0f,
    val errorMessage: String? = null
)

val DEFAULT_VPN_SERVERS = listOf(
    VpnServer("local", "Local Device", "Firewall Tunnel", "🛡️", "LOC", "On-Device", "1.1.1.1"),
    VpnServer("de", "Germany", "Frankfurt", "🇩🇪", "DE", "Europe", "1.1.1.1"),
    VpnServer("gb", "United Kingdom", "London", "🇬🇧", "GB", "Europe", "8.8.8.8"),
    VpnServer("us", "United States", "New York", "🇺🇸", "US", "Americas", "8.8.4.4"),
    VpnServer("nl", "Netherlands", "Amsterdam", "🇳🇱", "NL", "Europe", "1.0.0.1"),
    VpnServer("ch", "Switzerland", "Zurich", "🇨🇭", "CH", "Europe", "9.9.9.9"),
    VpnServer("fr", "France", "Paris", "🇫🇷", "FR", "Europe", "1.1.1.1"),
    VpnServer("ae", "United Arab Emirates", "Dubai", "🇦🇪", "AE", "Middle East", "8.8.8.8"),
    VpnServer("tr", "Turkey", "Istanbul", "🇹🇷", "TR", "Europe / Asia", "1.1.1.1"),
    VpnServer("sg", "Singapore", "Singapore", "🇸🇬", "SG", "Asia-Pacific", "1.1.1.1"),
    VpnServer("jp", "Japan", "Tokyo", "🇯🇵", "JP", "Asia-Pacific", "8.8.8.8"),
    VpnServer("in", "India", "Mumbai", "🇮🇳", "IN", "Asia-Pacific", "8.8.8.8"),
    VpnServer("ca", "Canada", "Toronto", "🇨🇦", "CA", "Americas", "1.1.1.1"),
    VpnServer("au", "Australia", "Sydney", "🇦🇺", "AU", "Asia-Pacific", "1.1.1.1")
)
