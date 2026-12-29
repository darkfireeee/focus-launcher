package com.focuslauncher.system.blocker

import android.content.Context
import android.os.BatteryManager
import com.focuslauncher.core.control.FocusControlPlane
import com.focuslauncher.core.control.LaunchDecision
import com.focuslauncher.core.data.db.dao.AppTagMappingDao
import com.focuslauncher.core.domain.model.AppIdentity
import com.focuslauncher.core.domain.model.EnforcementTier
import com.focuslauncher.core.domain.model.FocusPriority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Production ControlPlane bridging Home/Agenda UI to BlockerRuntimeBridge,
 * FocusAccessibilityService, FocusVpnService, and Tier 3 DeviceOwnerPolicyController.
 */
class SystemFocusControlPlane(
    private val context: Context,
    private val appTagMappingDao: AppTagMappingDao,
    private val bridge: BlockerRuntimeBridge = BlockerRuntimeBridge(context),
    private val deviceOwnerController: DeviceOwnerPolicyController = DeviceOwnerPolicyController(context)
) : FocusControlPlane {

    private val _activeTier = MutableStateFlow(resolveCurrentTier())
    override val activeTier: StateFlow<EnforcementTier> = _activeTier.asStateFlow()

    private val _activePriority = MutableStateFlow(bridge.getActivePriority())
    override val activePriority: StateFlow<FocusPriority> = _activePriority.asStateFlow()

    override suspend fun evaluateAppLaunch(app: AppIdentity): LaunchDecision {
        val blockedPkgs = refreshBlockedPackages()
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val battery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 1..100 } ?: 100
        return EnforcementEngine.evaluateLaunch(
            EnforcementPolicyInput(
                packageName = app.packageName,
                ownPackageName = context.packageName,
                activePriority = _activePriority.value,
                isDistractionApp = app.packageName in blockedPkgs,
                isHiddenFromLauncher = app.packageName in blockedPkgs,
                batteryPercent = battery,
                emergencyValveActiveUntilMs = bridge.getEmergencyValveUntilMs()
            )
        )
    }

    override suspend fun setFocusPriority(priority: FocusPriority) {
        _activePriority.value = priority
        _activeTier.value = resolveCurrentTier()
        bridge.setActivePriority(priority)
        val blocked = refreshBlockedPackages()

        if (priority == FocusPriority.P1_DEEP_FOCUS || priority == FocusPriority.P0_ALARM_PROOF) {
            if (bridge.isVpnFirewallRequested() && blocked.isNotEmpty()) {
                bridge.startOrStopVpnService(enable = true, blockedPackages = blocked)
            }
            if (deviceOwnerController.isDeviceOwner()) {
                deviceOwnerController.applyTier3FocusLock(blocked)
            }
        } else if (priority == FocusPriority.P4_FREE_TIME) {
            if (FocusVpnService.isRunning) {
                bridge.startOrStopVpnService(enable = false, blockedPackages = emptySet())
            }
            if (deviceOwnerController.isDeviceOwner()) {
                deviceOwnerController.releaseTier3FocusLock(blocked)
            }
        }
    }

    override suspend fun triggerEmergencySafeAccess(reason: String) {
        bridge.activateEmergencyValve(durationMinutes = 5)
        setFocusPriority(FocusPriority.P4_FREE_TIME)
    }

    suspend fun refreshBlockedPackages(): Set<String> {
        val blocked = appTagMappingDao.getDistractionOrHiddenAppsOnce()
            .map { it.packageName }
            .toSet()
        bridge.updateBlockedPackages(blocked)
        return blocked
    }

    private fun resolveCurrentTier(): EnforcementTier = when {
        deviceOwnerController.isDeviceOwner() -> EnforcementTier.TIER_3_DEVICE_OWNER
        else -> EnforcementTier.TIER_1_STANDARD
    }
}
