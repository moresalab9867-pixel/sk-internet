package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

object FormatUtils {

    fun formatBytes(bytes: Long): String {
        val safe = max(0L, bytes)
        return when {
            safe >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f GB", safe / (1024.0 * 1024.0 * 1024.0))
            safe >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", safe / (1024.0 * 1024.0))
            safe >= 1024L -> String.format(Locale.US, "%.0f KB", safe / 1024.0)
            else -> "$safe B"
        }
    }

    fun formatCompactMb(bytes: Long): String {
        val safe = max(0L, bytes)
        val mb = safe / (1024.0 * 1024.0)
        return when {
            mb >= 1024.0 -> String.format(Locale.US, "%.2fGB", mb / 1024.0)
            mb >= 100.0 -> String.format(Locale.US, "%.0fMB", mb)
            mb >= 1.0 -> String.format(Locale.US, "%.1fMB", mb)
            else -> String.format(Locale.US, "%.0fKB", safe / 1024.0)
        }
    }

    /**
     * Strict numeric-only counter format for the notification bar when "Numbers Only" is enabled.
     * Example: "M 124.5MB · W 312.8MB"
     * No sentences or marketing words.
     */
    fun formatNotificationText(
        mobileBytes: Long,
        wifiBytes: Long,
        downloadBps: Long,
        uploadBps: Long,
        numbersOnly: Boolean,
        showSpeed: Boolean,
        speedUnit: SpeedUnit
    ): Pair<String, String> {
        val mStr = formatCompactMb(mobileBytes)
        val wStr = formatCompactMb(wifiBytes)
        val title = if (numbersOnly) {
            "M $mStr  |  W $wStr"
        } else {
            "Mobile: $mStr · Wi-Fi: $wStr"
        }
        val body = if (showSpeed) {
            val down = formatSpeed(downloadBps, speedUnit)
            val up = formatSpeed(uploadBps, speedUnit)
            "↓ $down  ↑ $up"
        } else {
            ""
        }
        return title to body
    }

    fun formatSpeed(bytesPerSec: Long, unit: SpeedUnit): String {
        val safe = max(0L, bytesPerSec)
        return if (unit == SpeedUnit.BITS_PER_SEC) {
            val bps = safe * 8.0
            when {
                bps >= 1_000_000.0 -> String.format(Locale.US, "%.2f Mbps", bps / 1_000_000.0)
                bps >= 1_000.0 -> String.format(Locale.US, "%.0f Kbps", bps / 1_000.0)
                else -> "${bps.toInt()} bps"
            }
        } else {
            when {
                safe >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB/s", safe / (1024.0 * 1024.0))
                safe >= 1024L -> String.format(Locale.US, "%.1f KB/s", safe / 1024.0)
                else -> "$safe B/s"
            }
        }
    }

    fun formatDuration(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun formatTimestamp(ms: Long): String {
        val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.US)
        return sdf.format(Date(ms))
    }

    fun daysLeftInBillingCycle(cycleStartDay: Int): Int {
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val maxDayThisMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val targetDay = cycleStartDay.coerceIn(1, maxDayThisMonth)
        return if (today < targetDay) {
            targetDay - today
        } else {
            val daysRemainingThisMonth = maxDayThisMonth - today
            daysRemainingThisMonth + cycleStartDay.coerceIn(1, 28)
        }.coerceAtLeast(1)
    }

    fun startOfPeriodMs(period: UsagePeriod, cycleStartDay: Int = 1): Long {
        val cal = Calendar.getInstance()
        when (period) {
            UsagePeriod.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
            UsagePeriod.WEEK -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
            UsagePeriod.MONTH -> {
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val targetDay = cycleStartDay.coerceIn(1, maxDay)
                if (cal.get(Calendar.DAY_OF_MONTH) < targetDay) {
                    cal.add(Calendar.MONTH, -1)
                    val prevMax = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    cal.set(Calendar.DAY_OF_MONTH, targetDay.coerceAtMost(prevMax))
                } else {
                    cal.set(Calendar.DAY_OF_MONTH, targetDay)
                }
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
        }
        return cal.timeInMillis
    }
}
