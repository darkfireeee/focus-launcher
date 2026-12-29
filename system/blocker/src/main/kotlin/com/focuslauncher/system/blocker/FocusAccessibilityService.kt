package com.focuslauncher.system.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.focuslauncher.core.control.LaunchDecision
import com.focuslauncher.core.domain.model.FocusPriority

/**
 * Tier 1 OS Launch Blocker & Mode 4 Shorts/Reels Surgery Service.
 * - Enforces FocusPriority blocking and Mode 4 Shorts/Reels auto-back
 * - Guards against com.android.vpndialogs & OEM security center bypass during P1 Deep Focus
 * - Exposes collapseNotificationShade() for clean L2 app screenshot proofs
 */
class FocusAccessibilityService : AccessibilityService() {

    private lateinit var bridge: BlockerRuntimeBridge

    override fun onServiceConnected() {
        super.onServiceConnected()
        bridge = BlockerRuntimeBridge(this)
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val priority = bridge.getActivePriority()
        val blockedPkgs = bridge.getBlockedPackages()
        val now = System.currentTimeMillis()
        val battery = readBatteryPercent()

        // Anti-tamper guard during active P1 Deep Focus (blocks VPN disconnect dialog & OEM stoppers)
        if (priority == FocusPriority.P1_DEEP_FOCUS &&
            now >= bridge.getEmergencyValveUntilMs() &&
            battery >= 10 &&
            pkg in antiTamperPackages
        ) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            return
        }

        // Launch enforcement (Modes 1-3 & 5)
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val decision = EnforcementEngine.evaluateLaunch(
                EnforcementPolicyInput(
                    packageName = pkg,
                    ownPackageName = packageName,
                    activePriority = priority,
                    isDistractionApp = pkg in blockedPkgs,
                    isHiddenFromLauncher = pkg in blockedPkgs,
                    batteryPercent = battery,
                    emergencyValveActiveUntilMs = bridge.getEmergencyValveUntilMs(),
                    nowEpochMs = now
                )
            )
            if (decision is LaunchDecision.Blocked) {
                performGlobalAction(GLOBAL_ACTION_HOME)
                return
            }
        }

        // Mode 4: Shorts / Reels / Spotlight Surgery
        if (bridge.isShortsSurgeryEnabled() &&
            (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
                event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)
        ) {
            val root = rootInActiveWindow ?: return
            if (containsShortFormNode(pkg, root, maxDepth = 4)) {
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }
    }

    override fun onInterrupt() {
        // No-op; system manages lifecycle
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    fun collapseNotificationShade(): Boolean =
        performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)

    private fun containsShortFormNode(pkg: String, node: AccessibilityNodeInfo?, maxDepth: Int): Boolean {
        if (node == null || maxDepth < 0) return false
        if (EnforcementEngine.isShortFormVideoNode(pkg, node.viewIdResourceName)) return true
        val count = node.childCount.coerceAtMost(8)
        for (i in 0 until count) {
            if (containsShortFormNode(pkg, node.getChild(i), maxDepth - 1)) return true
        }
        return false
    }

    private fun readBatteryPercent(): Int {
        val bm = getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        return bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 1..100 } ?: 100
    }

    companion object {
        @Volatile
        var instance: FocusAccessibilityService? = null
            private set

        private val antiTamperPackages = setOf(
            "com.android.vpndialogs",
            "com.miui.securitycenter",
            "com.samsung.android.lool",
            "com.coloros.safecenter"
        )
    }
}
