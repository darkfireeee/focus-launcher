package com.focuslauncher.system.blocker

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.UserManager

/**
 * DeviceAdminReceiver supporting Tier 1 anti-uninstall friction and Tier 3 Device Owner escalation
 * (provisioned via adb shell dpm set-device-owner com.focuslauncher.app/com.focuslauncher.system.blocker.StrictModeAdminReceiver).
 */
class StrictModeAdminReceiver : DeviceAdminReceiver()

/**
 * Tier 3 Device Owner policy controller:
 * - MVP Always-On VPN uses lockdownEnabled = false + DISALLOW_CONFIG_VPN (never bricks allowed work apps)
 * - HARD-BAN: NEVER applies DISALLOW_DEBUGGING_FEATURES or DISALLOW_FACTORY_RESET
 */
class DeviceOwnerPolicyController(private val context: Context) {
    private val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent = ComponentName(context, StrictModeAdminReceiver::class.java)

    fun isDeviceAdminActive(): Boolean = dpm.isAdminActive(adminComponent)

    fun isDeviceOwner(): Boolean = dpm.isDeviceOwnerApp(context.packageName)

    fun applyTier3FocusLock(blockedPackages: Set<String>): Boolean {
        if (!isDeviceOwner()) return false
        return runCatching {
            if (blockedPackages.isNotEmpty()) {
                dpm.setPackagesSuspended(adminComponent, blockedPackages.toTypedArray(), true)
            }
            dpm.setUninstallBlocked(adminComponent, context.packageName, true)
            // MVP Always-On VPN strictly uses lockdownEnabled = false to prevent blackholing work apps
            dpm.setAlwaysOnVpnPackage(adminComponent, context.packageName, false)
            dpm.addUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_VPN)
            dpm.addUserRestriction(adminComponent, UserManager.DISALLOW_SAFE_BOOT)
            dpm.addUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_DATE_TIME)
            dpm.setAutoTimeEnabled(adminComponent, true)
            dpm.setAutoTimeZoneEnabled(adminComponent, true)
            true
        }.getOrDefault(false)
    }

    fun releaseTier3FocusLock(blockedPackages: Set<String>): Boolean {
        if (!isDeviceOwner()) return false
        return runCatching {
            if (blockedPackages.isNotEmpty()) {
                dpm.setPackagesSuspended(adminComponent, blockedPackages.toTypedArray(), false)
            }
            dpm.clearUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_VPN)
            dpm.clearUserRestriction(adminComponent, UserManager.DISALLOW_SAFE_BOOT)
            dpm.clearUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_DATE_TIME)
            true
        }.getOrDefault(false)
    }
}
