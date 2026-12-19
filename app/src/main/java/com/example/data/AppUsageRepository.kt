package com.example.data

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.Build
import android.os.Process
import android.telephony.TelephonyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppUsageRepository(private val context: Context) {

    private val iconCache = mutableMapOf<String, Drawable?>()

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getAppIcon(packageName: String): Drawable? {
        if (iconCache.containsKey(packageName)) return iconCache[packageName]
        val icon = runCatching {
            context.packageManager.getApplicationIcon(packageName)
        }.getOrNull()
        iconCache[packageName] = icon
        return icon
    }

    fun readActiveNetworkInfo(): Triple<Boolean, Boolean, String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return Triple(false, false, "Offline")
        val network = cm.activeNetwork ?: return Triple(false, false, "Offline")
        val caps = cm.getNetworkCapabilities(network) ?: return Triple(false, false, "Offline")
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Triple(true, true, "Wi-Fi")
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
                val carrier = runCatching { tm?.networkOperatorName }.getOrNull().orEmpty()
                Triple(true, false, if (carrier.isNotBlank()) "Mobile · $carrier" else "Mobile Data")
            }
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Triple(true, true, "Ethernet")
            else -> Triple(true, false, "Connected")
        }
    }

    fun readDeviceTrafficBytes(): TrafficCounters {
        val totalRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        val totalTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        val mobileRx = TrafficStats.getMobileRxBytes().coerceAtLeast(0L)
        val mobileTx = TrafficStats.getMobileTxBytes().coerceAtLeast(0L)

        // Subtract mobile bytes from total to approximate Wi-Fi bytes reliably across devices
        val wifiRx = (totalRx - mobileRx).coerceAtLeast(0L)
        val wifiTx = (totalTx - mobileTx).coerceAtLeast(0L)
        return TrafficCounters(
            mobileRx = mobileRx,
            mobileTx = mobileTx,
            wifiRx = wifiRx,
            wifiTx = wifiTx
        )
    }

    suspend fun queryPeriodTotals(period: UsagePeriod, cycleStartDay: Int): Pair<Long, Long> =
        withContext(Dispatchers.IO) {
            if (!hasUsageAccess()) {
                val live = readDeviceTrafficBytes()
                return@withContext (live.mobileRx + live.mobileTx) to (live.wifiRx + live.wifiTx)
            }
            val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
                ?: return@withContext 0L to 0L
            val start = FormatUtils.startOfPeriodMs(period, cycleStartDay)
            val end = System.currentTimeMillis()
            val mobile = querySummaryForDevice(nsm, ConnectivityManager.TYPE_MOBILE, start, end)
            val wifi = querySummaryForDevice(nsm, ConnectivityManager.TYPE_WIFI, start, end)
            mobile to wifi
        }

    @Suppress("DEPRECATION")
    private fun querySummaryForDevice(
        nsm: NetworkStatsManager,
        networkType: Int,
        start: Long,
        end: Long
    ): Long {
        return runCatching {
            val bucket = nsm.querySummaryForDevice(networkType, null, start, end)
            (bucket.rxBytes + bucket.txBytes).coerceAtLeast(0L)
        }.getOrDefault(0L)
    }

    suspend fun loadAppsWithUsage(
        period: UsagePeriod,
        cycleStartDay: Int,
        blockedPackages: Set<String>,
        previousBytesMap: Map<String, Long> = emptyMap()
    ): List<AppDataUsage> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launchIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolvedInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launchIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launchIntent, 0)
        }

        // Deduplicate by package name
        val uniqueApps = resolvedInfos
            .mapNotNull { it.activityInfo?.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }

        val usageByUidMobile = mutableMapOf<Int, Long>()
        val usageByUidWifi = mutableMapOf<Int, Long>()

        if (hasUsageAccess()) {
            val nsm = context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager
            if (nsm != null) {
                val start = FormatUtils.startOfPeriodMs(period, cycleStartDay)
                val end = System.currentTimeMillis()
                @Suppress("DEPRECATION")
                collectPerUid(nsm, ConnectivityManager.TYPE_MOBILE, start, end, usageByUidMobile)
                @Suppress("DEPRECATION")
                collectPerUid(nsm, ConnectivityManager.TYPE_WIFI, start, end, usageByUidWifi)
            }
        } else {
            // Fallback to live TrafficStats per UID when Usage Access isn't granted yet
            uniqueApps.forEach { app ->
                val rx = TrafficStats.getUidRxBytes(app.uid)
                val tx = TrafficStats.getUidTxBytes(app.uid)
                val sum = if (rx >= 0 && tx >= 0) rx + tx else 0L
                if (sum > 0L) {
                    val (_, isWifi, _) = readActiveNetworkInfo()
                    if (isWifi) usageByUidWifi[app.uid] = sum else usageByUidMobile[app.uid] = sum
                }
            }
        }

        uniqueApps.map { info ->
            val pkg = info.packageName
            val label = runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(pkg)
            val m = usageByUidMobile[info.uid] ?: 0L
            val w = usageByUidWifi[info.uid] ?: 0L
            val total = m + w
            val prev = previousBytesMap[pkg]
            val delta = if (prev != null && total > prev) total - prev else 0L
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            AppDataUsage(
                packageName = pkg,
                appName = label,
                uid = info.uid,
                mobileBytes = m,
                wifiBytes = w,
                isBackgroundBlocked = blockedPackages.contains(pkg),
                isSystemApp = isSystem,
                activeDeltaBytes = delta
            )
        }.sortedWith(compareByDescending<AppDataUsage> { it.totalBytes }.thenBy { it.appName.lowercase() })
    }

    private fun collectPerUid(
        nsm: NetworkStatsManager,
        networkType: Int,
        start: Long,
        end: Long,
        target: MutableMap<Int, Long>
    ) {
        runCatching {
            val stats = nsm.querySummary(networkType, null, start, end)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                val uid = bucket.uid
                if (uid > 0) {
                    val bytes = (bucket.rxBytes + bucket.txBytes).coerceAtLeast(0L)
                    target[uid] = (target[uid] ?: 0L) + bytes
                }
            }
            stats.close()
        }
    }
}

data class TrafficCounters(
    val mobileRx: Long,
    val mobileTx: Long,
    val wifiRx: Long,
    val wifiTx: Long
)
