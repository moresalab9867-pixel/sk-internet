package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppUsageRepository
import com.example.data.FormatUtils
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground service showing live Mobile Data & Wi-Fi MB usage in the notification bar.
 * When "Numbers Only" is enabled (default), displays strictly counters with zero extra text.
 */
class DataMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var usageRepo: AppUsageRepository

    override fun onCreate() {
        super.onCreate()
        prefsRepo = PreferencesRepository(this)
        usageRepo = AppUsageRepository(this)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMonitoring()
            stopSelf()
            return START_NOT_STICKY
        }

        val initialNotification = buildNotification("M 0KB  |  W 0KB", "")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        startMonitoringLoop()
        return START_STICKY
    }

    private fun startMonitoringLoop() {
        monitorJob?.cancel()
        monitorJob = scope.launch {
            var prev = usageRepo.readDeviceTrafficBytes()
            var lastTime = System.currentTimeMillis()
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            while (isActive) {
                delay(1000L)
                val prefs = prefsRepo.getSnapshot()
                if (!prefs.notification.enabled) {
                    stopSelf()
                    break
                }
                val now = System.currentTimeMillis()
                val dtSec = ((now - lastTime).coerceAtLeast(500L)) / 1000.0
                lastTime = now

                val current = usageRepo.readDeviceTrafficBytes()
                val totalRxDelta = ((current.mobileRx + current.wifiRx) - (prev.mobileRx + prev.wifiRx)).coerceAtLeast(0L)
                val totalTxDelta = ((current.mobileTx + current.wifiTx) - (prev.mobileTx + prev.wifiTx)).coerceAtLeast(0L)
                prev = current

                val dlBps = (totalRxDelta / dtSec).toLong()
                val ulBps = (totalTxDelta / dtSec).toLong()

                val mobileShown = (current.mobileRx + current.mobileTx - prefs.baselineMobileBytes).coerceAtLeast(0L)
                val wifiShown = (current.wifiRx + current.wifiTx - prefs.baselineWifiBytes).coerceAtLeast(0L)

                val (title, body) = FormatUtils.formatNotificationText(
                    mobileBytes = mobileShown,
                    wifiBytes = wifiShown,
                    downloadBps = dlBps,
                    uploadBps = ulBps,
                    numbersOnly = prefs.notification.numbersOnly,
                    showSpeed = prefs.notification.showSpeed,
                    speedUnit = prefs.speedUnit
                )

                nm.notify(NOTIFICATION_ID, buildNotification(title, body))
            }
        }
    }

    private fun stopMonitoring() {
        monitorJob?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_sk)
            .setContentTitle(title)
            .apply {
                if (body.isNotBlank()) setContentText(body)
            }
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pi)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "sk_live_data_monitor"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.example.action.STOP_MONITOR"

        fun start(context: Context) {
            val intent = Intent(context, DataMonitorService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DataMonitorService::class.java))
        }
    }
}
