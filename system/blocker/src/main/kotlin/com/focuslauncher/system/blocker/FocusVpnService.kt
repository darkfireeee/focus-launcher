package com.focuslauncher.system.blocker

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
import android.util.Log
import androidx.core.app.NotificationCompat
import java.io.FileInputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Local zero-root Per-App Network Firewall (:vpn process):
 * - Routes ONLY blocked distraction apps via addAllowedApplication() into a local IPv4/IPv6 TUN blackhole
 * - Zero overhead on authorized work/system apps
 * - Enforces mandatory pre-establish() invariant: NEVER establish VPN when resolvedBlockedPackages is empty
 * - Marks TUN interface setMetered(false) so blocked apps don't misattribute cellular metering
 */
class FocusVpnService : VpnService() {

    private var tunInterface: ParcelFileDescriptor? = null
    private var drainThread: Thread? = null
    private val running = AtomicBoolean(false)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_VPN) {
            stopVpnCleanly()
            return START_NOT_STICKY
        }

        val candidates = intent?.getStringArrayListExtra(EXTRA_BLOCKED_PKGS)?.toSet()
            ?: BlockerRuntimeBridge(this).getBlockedPackages()

        val installed = packageManager.getInstalledApplications(0).map { it.packageName }.toSet()
        val resolved = EnforcementEngine.resolveVpnBlackholePackages(
            candidateBlockedPackages = candidates,
            installedPackages = installed,
            ownPackageName = packageName
        )

        // MANDATORY anti-empty-list invariant: abort cleanly if nothing to block!
        if (!EnforcementEngine.shouldEstablishVpn(resolved)) {
            Log.i(TAG, "Aborting VPN establish: resolvedBlockedPackages is empty.")
            stopVpnCleanly()
            return START_NOT_STICKY
        }

        ensureVpnChannel()
        val notif = buildVpnNotification(resolved.size)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notif)
        }

        establishBlackholeTunnel(resolved)
        return START_STICKY
    }

    private fun establishBlackholeTunnel(blockedPackages: Set<String>) {
        closeTunnelOnly()

        val builder = Builder()
            .setSession("Focus Launcher Pare-Feu Local")
            .setMtu(1500)
            .addAddress("10.254.0.2", 32)
            .addRoute("0.0.0.0", 0)
            .addAddress("fd00:f0c5::2", 128)
            .addRoute("::", 0)
            .setMetered(false)

        var addedCount = 0
        for (pkg in blockedPackages) {
            runCatching {
                builder.addAllowedApplication(pkg)
                addedCount++
            }
        }

        if (addedCount == 0) {
            stopVpnCleanly()
            return
        }

        val pfd = runCatching { builder.establish() }.getOrNull()
        if (pfd == null) {
            Log.w(TAG, "VpnService.Builder.establish() returned null (VPN permission not granted).")
            stopVpnCleanly()
            return
        }

        tunInterface = pfd
        running.set(true)
        isRunning = true

        // Pure local blackhole packet drain loop (drops packets silently with zero remote egress)
        drainThread = Thread({
            val buffer = ByteArray(32_767)
            runCatching {
                FileInputStream(pfd.fileDescriptor).use { input ->
                    while (running.get() && !Thread.currentThread().isInterrupted) {
                        val read = input.read(buffer)
                        if (read < 0) break
                    }
                }
            }
        }, "FocusVpnBlackholeDrain").apply { start() }
    }

    private fun ensureVpnChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pare-feu Réseau Focus",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Coupe localement le réseau uniquement pour vos applications de distraction."
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildVpnNotification(blockedCount: Int): Notification {
        val stopIntent = Intent(this, FocusVpnService::class.java).apply { action = ACTION_STOP_VPN }
        val stopPi = PendingIntent.getService(
            this,
            9101,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("Pare-feu Focus actif ($blockedCount apps coupées)")
            .setContentText("Réseau coupé localement pour les distractions — aucun serveur externe.")
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Désactiver", stopPi)
            .build()
    }

    private fun closeTunnelOnly() {
        running.set(false)
        isRunning = false
        drainThread?.interrupt()
        drainThread = null
        runCatching { tunInterface?.close() }
        tunInterface = null
    }

    private fun stopVpnCleanly() {
        closeTunnelOnly()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        stopVpnCleanly()
        super.onRevoke()
    }

    override fun onDestroy() {
        closeTunnelOnly()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "FocusVpnService"
        const val ACTION_START_VPN = "com.focuslauncher.action.START_VPN"
        const val ACTION_STOP_VPN = "com.focuslauncher.action.STOP_VPN"
        const val EXTRA_BLOCKED_PKGS = "extra_blocked_pkgs"
        const val CHANNEL_ID = "focus_vpn_firewall_channel"
        const val NOTIFICATION_ID = 4201

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
