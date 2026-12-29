package com.focuslauncher.core.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val targetDateIso: String? = null,
    val streakDays: Int = 0,
    val lastStreakDateIso: String? = null,
    val travelGraceUntilMs: Long? = null,
    val progressPercent: Int = 0,
    val isArchived: Boolean = false,
    val createdAtMs: Long
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("goalId")]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    val goalId: String? = null,
    val title: String,
    val notes: String = "",
    val launchPkgName: String? = null,
    val proofLevel: String = "L1_NOTE_CHECKLIST",
    val effortCreditsReward: Int = 15,
    val isCompleted: Boolean = false,
    val completedAtMs: Long? = null,
    val createdAtMs: Long
)

@Entity(
    tableName = "time_blocks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("taskId"), Index("goalId"), Index("startEpochMs")]
)
data class TimeBlockEntity(
    @PrimaryKey val id: String,
    val taskId: String? = null,
    val goalId: String? = null,
    val title: String,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val timezonePolicy: String = "FLOATING_LOCAL",
    val zoneId: String = "UTC",
    val localDateIso: String,
    val localStartMinutes: Int,
    val localDurationMinutes: Int,
    val extCalendarId: Long? = null,
    val extEventId: Long? = null,
    val isAnchorTask: Boolean = false,
    val status: String = "SCHEDULED"
)

@Entity(
    tableName = "alarm_configs",
    foreignKeys = [
        ForeignKey(
            entity = TimeBlockEntity::class,
            parentColumns = ["id"],
            childColumns = ["timeBlockId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("timeBlockId")]
)
data class AlarmConfigEntity(
    @PrimaryKey val id: String,
    val timeBlockId: String,
    val fsmState: String = "SCHEDULED",
    val snoozeCount: Int = 0,
    val maxSnoozes: Int = 2,
    val ringTimeoutSec: Int = 180,
    val missionType: String = "NONE",
    val t5ReRingCount: Int = 0,
    val lastTransitionAtMs: Long
)

@Entity(
    tableName = "focus_session_logs",
    indices = [Index("timeBlockId"), Index("goalId"), Index("startedAtMs")]
)
data class FocusSessionLogEntity(
    @PrimaryKey val id: String,
    val timeBlockId: String? = null,
    val goalId: String? = null,
    val startedAtMs: Long,
    val endedAtMs: Long? = null,
    val plannedMinutes: Int,
    val actualActiveMinutes: Int = 0,
    val screenOffSec: Int = 0,
    val userInteractionCount: Int = 0,
    val distractionBlocksCount: Int = 0,
    val outcome: String = "IN_PROGRESS"
)

@Entity(tableName = "blocker_profiles")
data class BlockerProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val priorityRank: Int,
    val enabledModesCsv: String,
    val isAllowlistMode: Boolean = false,
    val mindfulPauseSec: Int = 10,
    val activeFromMinutes: Int? = null,
    val activeToMinutes: Int? = null,
    val isEnabled: Boolean = true
)

@Entity(
    tableName = "daily_quota_usage",
    indices = [Index(value = ["dateIso", "packageName", "userSerialNumber"], unique = true)]
)
data class DailyQuotaUsageEntity(
    @PrimaryKey val compositeId: String,
    val dateIso: String,
    val packageName: String,
    val userSerialNumber: Long = 0L,
    val usedSeconds: Int = 0,
    val launchCount: Int = 0,
    val unlockCount: Int = 0,
    val earnedCreditsMinutes: Int = 0,
    val updatedAtMs: Long
)

/**
 * F16 — Per-app launcher visibility & distraction tagging (supports Dual Apps / Work Profile via userSerialNumber).
 */
@Entity(
    tableName = "app_tag_mappings",
    indices = [
        Index(value = ["packageName", "userSerialNumber"], unique = true),
        Index("visibility"),
        Index("isDistraction")
    ]
)
data class AppTagMappingEntity(
    @PrimaryKey val compositeKey: String,
    val packageName: String,
    val userSerialNumber: Long = 0L,
    val cachedLabel: String,
    val category: String = "OTHER",
    val visibility: String = "HIDDEN_FROM_LAUNCHER",
    val isDistraction: Boolean = false,
    val isEssential: Boolean = false,
    val pinnedOrder: Int = Int.MAX_VALUE,
    val updatedAtMs: Long
)

@Entity(tableName = "respite_schedules")
data class RespiteScheduleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val quietHoursStartMin: Int = 22 * 60,
    val quietHoursEndMin: Int = 7 * 60,
    val daysMask: Int = 0b1111111,
    val unplannedPassesRemaining: Int = 2,
    val lastResetYearMonth: String
)

@Entity(
    tableName = "proof_artifacts",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("goalId"), Index("taskId"), Index("capturedAtMs")]
)
data class ProofArtifactEntity(
    @PrimaryKey val id: String,
    val goalId: String? = null,
    val taskId: String? = null,
    val level: String,
    val mediaRelativePath: String? = null,
    val redactedOcrText: String = "",
    val notePayload: String = "",
    val contentSha256: String,
    val perceptualDHash: String? = null,
    val bootCount: Int = 0,
    val monotonicElapsedMs: Long = 0L,
    val prevChainHash: String,
    val chainHash: String,
    val signatureB64: String? = null,
    val corroborationScore: Int = 0,
    val isMediaPurged: Boolean = false,
    val capturedAtMs: Long
)

@Fts4(contentEntity = ProofArtifactEntity::class)
@Entity(tableName = "proof_artifacts_fts")
data class ProofArtifactFtsEntity(
    val redactedOcrText: String,
    val notePayload: String
)

@Entity(
    tableName = "notes",
    indices = [Index("updatedAtMs")]
)
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val markdownBody: String,
    val isProofNote: Boolean = false,
    val obsidianRelativePath: String? = null,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

@Fts4(contentEntity = NoteEntity::class)
@Entity(tableName = "notes_fts")
data class NoteFtsEntity(
    val title: String,
    val markdownBody: String
)

@Entity(
    tableName = "entity_links",
    indices = [
        Index(value = ["sourceType", "sourceId"]),
        Index(value = ["targetType", "targetId"])
    ]
)
data class EntityLinkEntity(
    @PrimaryKey val id: String,
    val sourceType: String,
    val sourceId: String,
    val targetType: String,
    val targetId: String,
    val relation: String,
    val createdAtMs: Long
)

@Entity(
    tableName = "batched_notification_logs",
    indices = [Index("postedAtMs"), Index("isDelivered")]
)
data class BatchedNotificationLogEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val title: String,
    val bodyPreview: String,
    val postedAtMs: Long,
    val batchSlot: String,
    val isDelivered: Boolean = false
)

/**
 * Intentionally non-cascading so DELETE calendar sync entries survive local TimeBlock deletion.
 */
@Entity(
    tableName = "calendar_sync_outbox",
    indices = [Index("createdAtMs"), Index("timeBlockId")]
)
data class CalendarSyncOutboxEntity(
    @PrimaryKey val id: String,
    val timeBlockId: String,
    val operation: String,
    val extCalendarId: Long? = null,
    val extEventId: Long? = null,
    val payloadJson: String,
    val retryCount: Int = 0,
    val createdAtMs: Long
)

/**
 * F17 — Persisted AI / Companion Verification analysis reports (progress reviews & proof checks).
 */
@Entity(
    tableName = "ai_analysis_reports",
    indices = [Index("createdAtMs"), Index("analysisType")]
)
data class AiAnalysisReportEntity(
    @PrimaryKey val id: String,
    val analysisType: String,
    val providerLabel: String,
    val verdict: String,
    val confidenceScore: Int,
    val summary: String,
    val strengthsJson: String,
    val risksJson: String,
    val nextActionsJson: String,
    @ColumnInfo(name = "sanitized_payload_preview")
    val sanitizedPayloadPreview: String,
    val createdAtMs: Long
)
