package com.focuslauncher.core.domain.model

import kotlinx.serialization.Serializable

/**
 * Contextual UI & Focus priority hierarchy (P0 -> P4).
 */
@Serializable
enum class FocusPriority(val rank: Int) {
    P0_ALARM_PROOF(0),
    P1_DEEP_FOCUS(1),
    P2_LIGHT_WORK(2),
    P3_EVENING_SLEEP(3),
    P4_FREE_TIME(4)
}

/**
 * Morphable native UI presets of the 6-layer UI engine.
 * Phase 1 MVP ships PIXEL_M3E and PAPER_EINK; Phase 3 & 4 add FOCUS_NIAGARA and SMART_LAUNCHER_6_PRO.
 */
@Serializable
enum class UiPresetId {
    PIXEL_M3E,
    PAPER_EINK,
    FOCUS_NIAGARA,
    SMART_LAUNCHER_6_PRO
}

/**
 * F16 — User-controlled launcher visibility for each installed app.
 * Keeping distracting apps HIDDEN_FROM_LAUNCHER lowers visual cue temptation.
 */
@Serializable
enum class AppVisibility {
    PINNED_HOME,
    VISIBLE_DRAWER,
    HIDDEN_FROM_LAUNCHER
}

@Serializable
enum class AppCategory {
    WORK,
    LEARNING,
    COMMUNICATION,
    UTILITY,
    HEALTH,
    FINANCE,
    MEDIA,
    SOCIAL_DISTRACTION,
    GAMES,
    OTHER
}

@Serializable
enum class BlockerMode {
    MINDFUL_PAUSE,
    DAILY_QUOTA,
    SCHEDULE_BLOCK,
    SHORTS_SURGERY,
    EFFORT_CREDIT_UNLOCK
}

@Serializable
enum class EnforcementTier {
    TIER_1_STANDARD,
    TIER_2_SHIZUKU,
    TIER_3_DEVICE_OWNER
}

@Serializable
enum class TimezonePolicy {
    FLOATING_LOCAL,
    FIXED_INSTANT
}

@Serializable
enum class ProofLevel {
    L1_NOTE_CHECKLIST,
    L2_PHOTO_OR_SCREENSHOT,
    L3_CORROBORATED_OCR
}

/**
 * Deadlock-free 10-state Hard-Alarm finite state machine.
 */
@Serializable
enum class HardAlarmState {
    SCHEDULED,
    PRE_WARNING,
    RINGING_FULLSCREEN,
    SNOOZE_PENALTY,
    SNOOZED,
    MISSION_GATE,
    TASK_ACTIVE_LOCKED,
    PROOF_PENDING,
    MISSED,
    DEFERRED_LOGGED
}

@Serializable
data class AppIdentity(
    val packageName: String,
    val userSerialNumber: Long = 0L
) {
    val compositeKey: String get() = "$packageName#$userSerialNumber"
}

@Serializable
data class LauncherAppItem(
    val packageName: String,
    val userSerialNumber: Long = 0L,
    val label: String,
    val category: AppCategory = AppCategory.OTHER,
    val visibility: AppVisibility = AppVisibility.HIDDEN_FROM_LAUNCHER,
    val isDistraction: Boolean = false,
    val isEssential: Boolean = false,
    val isSystemApp: Boolean = false,
    val pinnedOrder: Int = Int.MAX_VALUE
) {
    val identity: AppIdentity get() = AppIdentity(packageName, userSerialNumber)
}

@Serializable
data class GoalSummary(
    val id: String,
    val title: String,
    val description: String,
    val targetDateIso: String?,
    val streakDays: Int,
    val progressPercent: Int,
    val isArchived: Boolean = false
)

@Serializable
data class TaskSummary(
    val id: String,
    val goalId: String?,
    val title: String,
    val launchPkgName: String?,
    val proofLevel: ProofLevel,
    val isCompleted: Boolean,
    val scheduledStartEpochMs: Long?,
    val scheduledEndEpochMs: Long?
)

@Serializable
data class NowNextSchedule(
    val currentBlockTitle: String?,
    val currentGoalTitle: String?,
    val currentEndTimeLabel: String?,
    val nextBlockTitle: String?,
    val nextStartTimeLabel: String?,
    val activeFocusPriority: FocusPriority = FocusPriority.P4_FREE_TIME
)
