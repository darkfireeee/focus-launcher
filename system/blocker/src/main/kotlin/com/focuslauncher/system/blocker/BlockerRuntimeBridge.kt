package com.focuslauncher.system.blocker

import android.content.Context
import android.content.Intent
import com.focuslauncher.core.domain.model.FocusPriority

/**
 * Shared runtime policy bridge read by FocusAccessibilityService, FocusVpnService (:vpn),
 * and FocusNotificationListener without cross-process Room contention.
 */
class BlockerRuntimeBridge(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun updateBlockedPackages(packages: Set<String>) {
        prefs.edit().putStringSet(KEY_BLOCKED_PKGS, packages).apply()
    }

    fun getBlockedPackages(): Set<String> =
        prefs.getStringSet(KEY_BLOCKED_PKGS, emptySet())?.toSet() ?: emptySet()

    fun setActivePriority(priority: FocusPriority) {
        prefs.edit().putString(KEY_PRIORITY, priority.name).apply()
    }

    fun getActivePriority(): FocusPriority =
        prefs.getString(KEY_PRIORITY, null)?.let { runCatching { FocusPriority.valueOf(it) }.getOrNull() }
            ?: FocusPriority.P4_FREE_TIME

    fun setShortsSurgeryEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHORTS_SURGERY, enabled).apply()
    }

    fun isShortsSurgeryEnabled(): Boolean = prefs.getBoolean(KEY_SHORTS_SURGERY, true)

    fun setNotificationBatchingEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIF_BATCHING, enabled).apply()
    }

    fun isNotificationBatchingEnabled(): Boolean = prefs.getBoolean(KEY_NOTIF_BATCHING, true)

    fun setVpnFirewallRequested(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VPN_ENABLED, enabled).apply()
    }

    fun isVpnFirewallRequested(): Boolean = prefs.getBoolean(KEY_VPN_ENABLED, false)

    fun activateEmergencyValve(durationMinutes: Int = 5) {
        val until = System.currentTimeMillis() + durationMinutes * 60_000L
        prefs.edit().putLong(KEY_EMERGENCY_UNTIL, until).apply()
    }

    fun getEmergencyValveUntilMs(): Long = prefs.getLong(KEY_EMERGENCY_UNTIL, 0L)

    fun startOrStopVpnService(enable: Boolean, blockedPackages: Set<String>) {
        setVpnFirewallRequested(enable)
        updateBlockedPackages(blockedPackages)
        val intent = Intent(appContext, FocusVpnService::class.java).apply {
            action = if (enable && blockedPackages.isNotEmpty()) {
                FocusVpnService.ACTION_START_VPN
            } else {
                FocusVpnService.ACTION_STOP_VPN
            }
            putStringArrayListExtra(FocusVpnService.EXTRA_BLOCKED_PKGS, ArrayList(blockedPackages))
        }
        runCatching {
            if (enable && blockedPackages.isNotEmpty()) {
                appContext.startForegroundService(intent)
            } else {
                appContext.startService(intent)
            }
        }
    }

    private companion object {
        const val PREFS_NAME = "focus_blocker_runtime_bridge"
        const val KEY_BLOCKED_PKGS = "blocked_packages"
        const val KEY_PRIORITY = "active_priority"
        const val KEY_SHORTS_SURGERY = "shorts_surgery"
        const val KEY_NOTIF_BATCHING = "notif_batching"
        const val KEY_VPN_ENABLED = "vpn_enabled"
        const val KEY_EMERGENCY_UNTIL = "emergency_until_ms"
    }
}
