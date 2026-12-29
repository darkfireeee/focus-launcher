package com.focuslauncher.system.blocker

import com.focuslauncher.core.control.LaunchDecision
import com.focuslauncher.core.domain.model.FocusPriority

data class EnforcementPolicyInput(
    val packageName: String,
    val ownPackageName: String,
    val activePriority: FocusPriority,
    val isDistractionApp: Boolean,
    val isHiddenFromLauncher: Boolean,
    val mindfulPauseSeconds: Int = 10,
    val dailyUsedSeconds: Int = 0,
    val dailyQuotaSeconds: Int = 1800,
    val earnedEffortCreditsMinutes: Int = 0,
    val requireEffortCreditsToUnlock: Boolean = false,
    val batteryPercent: Int = 100,
    val emergencyValveActiveUntilMs: Long = 0L,
    val temporaryUtilityAllowlist: Set<String> = emptySet(),
    val nowEpochMs: Long = System.currentTimeMillis()
)

/**
 * Pure Kotlin enforcement engine implementing all 5 graduated blocking modes +
 * safety invariants (emergency dialers, low-battery < 10% safe access, 60s valve,
 * VPN anti-empty-list invariant, and Shorts/Reels surgery matchers).
 */
object EnforcementEngine {

    private val alwaysExemptPackages = setOf(
        "com.android.dialer",
        "com.google.android.dialer",
        "com.samsung.android.dialer",
        "com.android.server.telecom",
        "com.android.emergency",
        "com.android.phone",
        "com.android.systemui"
    )

    private val shortsViewIdHints = mapOf(
        "com.google.android.youtube" to listOf("reel_watch_fragment_root", "shorts_player", "reel_recycler"),
        "com.instagram.android" to listOf("clips_viewer_view_pager", "clips_tab", "explore_grid"),
        "com.facebook.katana" to listOf("reels_viewer", "fb_shorts"),
        "com.snapchat.android" to listOf("spotlight_view")
    )

    fun evaluateLaunch(input: EnforcementPolicyInput): LaunchDecision {
        // Safety invariants: never block own launcher, emergency dialers, or low-battery safe mode
        if (input.packageName == input.ownPackageName) return LaunchDecision.Allow
        if (input.packageName in alwaysExemptPackages) return LaunchDecision.Allow
        if (input.batteryPercent in 1..9) return LaunchDecision.Allow
        if (input.nowEpochMs < input.emergencyValveActiveUntilMs) return LaunchDecision.Allow
        if (input.packageName in input.temporaryUtilityAllowlist) return LaunchDecision.Allow

        val isRestricted = input.isDistractionApp || input.isHiddenFromLauncher
        if (!isRestricted) return LaunchDecision.Allow

        // Mode 3: Strict Deep Focus / P0 Alarm-Proof Block
        if (input.activePriority == FocusPriority.P0_ALARM_PROOF ||
            input.activePriority == FocusPriority.P1_DEEP_FOCUS
        ) {
            return LaunchDecision.Blocked(
                reason = "Bloqué pendant la session Deep Focus active.",
                canEmergencyBypass = true
            )
        }

        // Mode 5: Effort Credit Conditional Unlock
        if (input.requireEffortCreditsToUnlock && input.earnedEffortCreditsMinutes <= 0) {
            return LaunchDecision.Blocked(
                reason = "Terminez une tâche ou validez une preuve pour débloquer des Crédits d'Effort.",
                canEmergencyBypass = true
            )
        }

        // Mode 2: Daily Quota Exceeded
        if (input.dailyQuotaSeconds > 0 && input.dailyUsedSeconds >= input.dailyQuotaSeconds) {
            return LaunchDecision.Blocked(
                reason = "Quota quotidien atteint (${input.dailyQuotaSeconds / 60} min).",
                canEmergencyBypass = true
            )
        }

        // Mode 1: Graduated Mindful Pause (P2 Light Work / P3 Evening)
        if (input.activePriority == FocusPriority.P2_LIGHT_WORK ||
            input.activePriority == FocusPriority.P3_EVENING_SLEEP
        ) {
            val pauseSec = if (input.activePriority == FocusPriority.P3_EVENING_SLEEP) {
                maxOf(15, input.mindfulPauseSeconds)
            } else {
                input.mindfulPauseSeconds.coerceIn(5, 15)
            }
            return LaunchDecision.MindfulPause(
                delaySeconds = pauseSec,
                goalReminder = "Cette app est marquée comme distraction. Revenir à votre objectif ?"
            )
        }

        return LaunchDecision.Allow
    }

    /**
     * Mode 4 — Shorts / Reels / Spotlight node surgery detector.
     */
    fun isShortFormVideoNode(packageName: String, viewIdResourceName: String?): Boolean {
        if (viewIdResourceName.isNullOrBlank()) return false
        val hints = shortsViewIdHints[packageName] ?: return false
        return hints.any { hint -> viewIdResourceName.contains(hint, ignoreCase = true) }
    }

    /**
     * Mandatory pre-establish() FocusVpnService invariant:
     * NEVER establish a per-app allowlist blackhole VPN with an empty set of blocked apps,
     * because an empty VpnService allowlist routes ALL device traffic into the blackhole!
     */
    fun resolveVpnBlackholePackages(
        candidateBlockedPackages: Set<String>,
        installedPackages: Set<String>,
        ownPackageName: String
    ): Set<String> {
        return candidateBlockedPackages
            .asSequence()
            .filter { it.isNotBlank() }
            .filter { it != ownPackageName }
            .filter { it !in alwaysExemptPackages }
            .filter { it in installedPackages }
            .toSet()
    }

    fun shouldEstablishVpn(resolvedBlockedPackages: Set<String>): Boolean =
        resolvedBlockedPackages.isNotEmpty()

    fun validateEmergencyValveReason(reason: String): Boolean =
        reason.trim().length >= 20
}
