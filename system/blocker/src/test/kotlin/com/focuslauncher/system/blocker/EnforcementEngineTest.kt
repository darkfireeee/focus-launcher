package com.focuslauncher.system.blocker

import com.focuslauncher.core.control.LaunchDecision
import com.focuslauncher.core.domain.model.FocusPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnforcementEngineTest {

    @Test
    fun deepFocusBlocksDistractionsButExemptsDialerAndLowBattery() {
        val blocked = EnforcementEngine.evaluateLaunch(
            EnforcementPolicyInput(
                packageName = "com.instagram.android",
                ownPackageName = "com.focuslauncher.app",
                activePriority = FocusPriority.P1_DEEP_FOCUS,
                isDistractionApp = true,
                isHiddenFromLauncher = true
            )
        )
        assertTrue(blocked is LaunchDecision.Blocked)

        val dialer = EnforcementEngine.evaluateLaunch(
            EnforcementPolicyInput(
                packageName = "com.google.android.dialer",
                ownPackageName = "com.focuslauncher.app",
                activePriority = FocusPriority.P1_DEEP_FOCUS,
                isDistractionApp = true,
                isHiddenFromLauncher = true
            )
        )
        assertEquals(LaunchDecision.Allow, dialer)

        val lowBattery = EnforcementEngine.evaluateLaunch(
            EnforcementPolicyInput(
                packageName = "com.instagram.android",
                ownPackageName = "com.focuslauncher.app",
                activePriority = FocusPriority.P1_DEEP_FOCUS,
                isDistractionApp = true,
                isHiddenFromLauncher = true,
                batteryPercent = 8
            )
        )
        assertEquals(LaunchDecision.Allow, lowBattery)
    }

    @Test
    fun mode1MindfulPauseMode2QuotaMode4ShortsAndMode5EffortCreditsWork() {
        val pause = EnforcementEngine.evaluateLaunch(
            EnforcementPolicyInput(
                packageName = "com.reddit.frontpage",
                ownPackageName = "com.focuslauncher.app",
                activePriority = FocusPriority.P3_EVENING_SLEEP,
                isDistractionApp = true,
                isHiddenFromLauncher = false,
                mindfulPauseSeconds = 10
            )
        )
        assertTrue(pause is LaunchDecision.MindfulPause && pause.delaySeconds >= 15)

        val quotaHit = EnforcementEngine.evaluateLaunch(
            EnforcementPolicyInput(
                packageName = "com.reddit.frontpage",
                ownPackageName = "com.focuslauncher.app",
                activePriority = FocusPriority.P4_FREE_TIME,
                isDistractionApp = true,
                isHiddenFromLauncher = false,
                dailyUsedSeconds = 1800,
                dailyQuotaSeconds = 1800
            )
        )
        assertTrue(quotaHit is LaunchDecision.Blocked)

        val creditsLocked = EnforcementEngine.evaluateLaunch(
            EnforcementPolicyInput(
                packageName = "com.reddit.frontpage",
                ownPackageName = "com.focuslauncher.app",
                activePriority = FocusPriority.P4_FREE_TIME,
                isDistractionApp = true,
                isHiddenFromLauncher = false,
                requireEffortCreditsToUnlock = true,
                earnedEffortCreditsMinutes = 0
            )
        )
        assertTrue(creditsLocked is LaunchDecision.Blocked)

        assertTrue(EnforcementEngine.isShortFormVideoNode("com.google.android.youtube", "com.google.android.youtube:id/reel_watch_fragment_root"))
        assertFalse(EnforcementEngine.isShortFormVideoNode("com.google.android.youtube", "com.google.android.youtube:id/watch_title"))
    }

    @Test
    fun vpnPreEstablishInvariantRejectsEmptyBlockedListAndExemptsOwnPkg() {
        val resolvedEmpty = EnforcementEngine.resolveVpnBlackholePackages(
            candidateBlockedPackages = setOf("com.focuslauncher.app", "com.android.dialer", "com.not.installed"),
            installedPackages = setOf("com.focuslauncher.app", "com.android.dialer"),
            ownPackageName = "com.focuslauncher.app"
        )
        assertTrue(resolvedEmpty.isEmpty())
        assertFalse(EnforcementEngine.shouldEstablishVpn(resolvedEmpty))

        val resolvedValid = EnforcementEngine.resolveVpnBlackholePackages(
            candidateBlockedPackages = setOf("com.instagram.android", "com.focuslauncher.app"),
            installedPackages = setOf("com.instagram.android", "com.focuslauncher.app"),
            ownPackageName = "com.focuslauncher.app"
        )
        assertEquals(setOf("com.instagram.android"), resolvedValid)
        assertTrue(EnforcementEngine.shouldEstablishVpn(resolvedValid))
    }
}
