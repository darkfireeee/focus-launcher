package com.focuslauncher.core.control

import com.focuslauncher.core.domain.model.AppIdentity
import com.focuslauncher.core.domain.model.EnforcementTier
import com.focuslauncher.core.domain.model.FocusPriority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * IPC seam (:core:control-contract) decoupling the Launcher UI from the OS enforcement layer
 * (Tier 1 Standard / Tier 2 Shizuku / Tier 3 Device Owner) and enabling an optional 2-APK
 * AIDL split for Google Play distribution without refactoring feature modules.
 */
interface FocusControlPlane {
    val activeTier: StateFlow<EnforcementTier>
    val activePriority: StateFlow<FocusPriority>

    suspend fun evaluateAppLaunch(app: AppIdentity): LaunchDecision
    suspend fun setFocusPriority(priority: FocusPriority)
    suspend fun triggerEmergencySafeAccess(reason: String)
}

sealed interface LaunchDecision {
    data object Allow : LaunchDecision
    data class MindfulPause(val delaySeconds: Int, val goalReminder: String) : LaunchDecision
    data class Blocked(val reason: String, val canEmergencyBypass: Boolean) : LaunchDecision
}

/**
 * Phase 1 local in-process implementation used before Accessibility/VPN/DPM services
 * are activated in Phases 2, 3, and 5.
 */
class InProcessFocusControlPlane : FocusControlPlane {
    private val _activeTier = MutableStateFlow(EnforcementTier.TIER_1_STANDARD)
    override val activeTier: StateFlow<EnforcementTier> = _activeTier.asStateFlow()

    private val _activePriority = MutableStateFlow(FocusPriority.P4_FREE_TIME)
    override val activePriority: StateFlow<FocusPriority> = _activePriority.asStateFlow()

    override suspend fun evaluateAppLaunch(app: AppIdentity): LaunchDecision {
        return LaunchDecision.Allow
    }

    override suspend fun setFocusPriority(priority: FocusPriority) {
        _activePriority.value = priority
    }

    override suspend fun triggerEmergencySafeAccess(reason: String) {
        _activePriority.value = FocusPriority.P4_FREE_TIME
    }
}
