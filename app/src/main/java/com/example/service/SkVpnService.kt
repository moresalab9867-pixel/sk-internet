package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.VpnConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * On-device Android VpnService for SK Internet's Background Data Firewall.
 * Creates a real TUN interface routing only apps explicitly blocked into the local drop sink
 * while allowing all other apps direct network access via addDisallowedApplication.
 */
class SkVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpnTunnel()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START, ACTION_UPDATE_RULES -> {
                val blocked = intent.getStringArrayListExtra(EXTRA_BLOCKED_PACKAGES)?.toSet() ?: emptySet()
                val label = intent.getStringExtra(EXTRA_PROFILE_LABEL) ?: "Local Firewall"
                val dns = intent.getStringExtra(EXTRA_DNS) ?: "1.1.1.1"
                startVpnTunnel(blocked, label, dns)
            }
        }
        return START_STICKY
    }

    private fun startVpnTunnel(blockedPackages: Set<String>, profileLabel: String, dns: String) {
        _state.value = VpnConnectionState.CONNECTING
        val notification = buildNotification(profileLabel, blockedPackages.size)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        runCatching {
            vpnInterface?.close()
            vpnInterface = null

            val builder = Builder()
                .setSession("SK Internet · $profileLabel")
                .addAddress("10.8.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addDnsServer(dns.ifBlank { "1.1.1.1" })
                .setMtu(1500)

            // Only route blocked packages into the local sink; allow SK Internet itself to bypass
            if (blockedPackages.isNotEmpty()) {
                blockedPackages.forEach { pkg ->
                    if (pkg != packageName) {
                        runCatching { builder.addAllowedApplication(pkg) }
                    }
                }
            } else {
                // Keep SK Internet unblocked while tunnel stays active as an on-device session
                runCatching { builder.addDisallowedApplication(packageName) }
            }

            vpnInterface = builder.establish()
            if (vpnInterface != null) {
                _connectedAtMs.value = System.currentTimeMillis()
                _activeProfileLabel.value = profileLabel
                _blockedCount.value = blockedPackages.size
                _state.value = VpnConnectionState.CONNECTED
            } else {
                _state.value = VpnConnectionState.DISCONNECTED
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }.onFailure {
            _state.value = VpnConnectionState.DISCONNECTED
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun stopVpnTunnel() {
        runCatching { vpnInterface?.close() }
        vpnInterface = null
        _state.value = VpnConnectionState.DISCONNECTED
        _connectedAtMs.value = null
        _blockedCount.value = 0
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun buildNotification(label: String, blockedCount: Int): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, SkVpnService::class.java).apply { action = ACTION_STOP }
        val stopPi = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_sk)
            .setContentTitle("SK VPN · $label")
            .setContentText(if (blockedCount > 0) "$blockedCount apps blocked" else "Firewall ready")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(pi)
            .addAction(0, "Disconnect", stopPi)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_vpn_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_vpn_channel_desc)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    override fun onRevoke() {
        stopVpnTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpnTunnel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "sk_vpn_firewall"
        const val NOTIFICATION_ID = 1002
        const val ACTION_START = "com.example.vpn.START"
        const val ACTION_STOP = "com.example.vpn.STOP"
        const val ACTION_UPDATE_RULES = "com.example.vpn.UPDATE_RULES"
        const val EXTRA_BLOCKED_PACKAGES = "extra_blocked_packages"
        const val EXTRA_PROFILE_LABEL = "extra_profile_label"
        const val EXTRA_DNS = "extra_dns"

        private val _state = MutableStateFlow(VpnConnectionState.DISCONNECTED)
        val state: StateFlow<VpnConnectionState> = _state.asStateFlow()

        private val _connectedAtMs = MutableStateFlow<Long?>(null)
        val connectedAtMs: StateFlow<Long?> = _connectedAtMs.asStateFlow()

        private val _activeProfileLabel = MutableStateFlow("Local Firewall")
        val activeProfileLabel: StateFlow<String> = _activeProfileLabel.asStateFlow()

        private val _blockedCount = MutableStateFlow(0)
        val blockedCount: StateFlow<Int> = _blockedCount.asStateFlow()

        fun startOrUpdate(
            context: Context,
            blockedPackages: Set<String>,
            profileLabel: String,
            dns: String
        ) {
            val intent = Intent(context, SkVpnService::class.java).apply {
                action = if (_state.value == VpnConnectionState.CONNECTED) ACTION_UPDATE_RULES else ACTION_START
                putStringArrayListExtra(EXTRA_BLOCKED_PACKAGES, ArrayList(blockedPackages))
                putExtra(EXTRA_PROFILE_LABEL, profileLabel)
                putExtra(EXTRA_DNS, dns)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SkVpnService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }
    }
}
