package com.focuslauncher.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focuslauncher.core.data.db.entity.AiAnalysisReportEntity
import com.focuslauncher.core.data.db.entity.AlarmConfigEntity
import com.focuslauncher.core.data.db.entity.AppTagMappingEntity
import com.focuslauncher.core.data.db.entity.BatchedNotificationLogEntity
import com.focuslauncher.core.data.db.entity.BlockerProfileEntity
import com.focuslauncher.core.data.db.entity.CalendarSyncOutboxEntity
import com.focuslauncher.core.data.db.entity.DailyQuotaUsageEntity
import com.focuslauncher.core.data.db.entity.EntityLinkEntity
import com.focuslauncher.core.data.db.entity.FocusSessionLogEntity
import com.focuslauncher.core.data.db.entity.GoalEntity
import com.focuslauncher.core.data.db.entity.NoteEntity
import com.focuslauncher.core.data.db.entity.ProofArtifactEntity
import com.focuslauncher.core.data.db.entity.TaskEntity
import com.focuslauncher.core.data.db.entity.TimeBlockEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppTagMappingDao {
    @Query("SELECT * FROM app_tag_mappings ORDER BY pinnedOrder ASC, cachedLabel COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<AppTagMappingEntity>>

    @Query("SELECT * FROM app_tag_mappings WHERE visibility != 'HIDDEN_FROM_LAUNCHER' ORDER BY pinnedOrder ASC, cachedLabel COLLATE NOCASE ASC")
    fun observeVisibleInLauncher(): Flow<List<AppTagMappingEntity>>

    @Query("SELECT * FROM app_tag_mappings WHERE visibility = 'PINNED_HOME' ORDER BY pinnedOrder ASC, cachedLabel COLLATE NOCASE ASC")
    fun observePinnedHome(): Flow<List<AppTagMappingEntity>>

    @Query("SELECT COUNT(*) FROM app_tag_mappings WHERE visibility = 'HIDDEN_FROM_LAUNCHER'")
    fun observeHiddenCount(): Flow<Int>

    @Query("SELECT * FROM app_tag_mappings WHERE isDistraction = 1 OR visibility = 'HIDDEN_FROM_LAUNCHER'")
    suspend fun getDistractionOrHiddenAppsOnce(): List<AppTagMappingEntity>

    @Query("SELECT * FROM app_tag_mappings")
    suspend fun getAllOnce(): List<AppTagMappingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<AppTagMappingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AppTagMappingEntity)

    @Query(
        "UPDATE app_tag_mappings SET visibility = :visibility, isDistraction = :isDistraction, " +
            "pinnedOrder = :pinnedOrder, updatedAtMs = :updatedAtMs WHERE compositeKey = :compositeKey"
    )
    suspend fun updateVisibility(
        compositeKey: String,
        visibility: String,
        isDistraction: Boolean,
        pinnedOrder: Int,
        updatedAtMs: Long
    )
}

@Dao
interface GoalTaskDao {
    @Query("SELECT * FROM goals WHERE isArchived = 0 ORDER BY createdAtMs DESC")
    fun observeActiveGoals(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE isArchived = 0 ORDER BY createdAtMs DESC")
    suspend fun getActiveGoalsOnce(): List<GoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: GoalEntity)

    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, createdAtMs DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Query("UPDATE tasks SET isCompleted = :completed, completedAtMs = :completedAtMs WHERE id = :taskId")
    suspend fun setTaskCompleted(taskId: String, completed: Boolean, completedAtMs: Long?)

    @Query("SELECT * FROM time_blocks WHERE endEpochMs >= :nowEpochMs ORDER BY startEpochMs ASC LIMIT 20")
    fun observeUpcomingBlocks(nowEpochMs: Long): Flow<List<TimeBlockEntity>>

    @Query("SELECT * FROM time_blocks WHERE localDateIso = :dateIso ORDER BY localStartMinutes ASC")
    fun observeBlocksForDate(dateIso: String): Flow<List<TimeBlockEntity>>

    @Query("SELECT * FROM time_blocks WHERE endEpochMs >= :nowEpochMs ORDER BY startEpochMs ASC")
    suspend fun getUpcomingBlocksOnce(nowEpochMs: Long): List<TimeBlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimeBlock(block: TimeBlockEntity)

    @Query("UPDATE time_blocks SET status = :status WHERE id = :blockId")
    suspend fun updateBlockStatus(blockId: String, status: String)

    @Query("DELETE FROM time_blocks WHERE id = :blockId")
    suspend fun deleteTimeBlock(blockId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarmConfig(config: AlarmConfigEntity)

    @Query("SELECT * FROM alarm_configs WHERE timeBlockId = :timeBlockId LIMIT 1")
    suspend fun getAlarmConfigForBlock(timeBlockId: String): AlarmConfigEntity?

    @Query("SELECT * FROM focus_session_logs WHERE startedAtMs >= :sinceEpochMs ORDER BY startedAtMs DESC")
    suspend fun getSessionLogsSince(sinceEpochMs: Long): List<FocusSessionLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSessionLog(log: FocusSessionLogEntity)
}

@Dao
interface ProofNoteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProof(proof: ProofArtifactEntity)

    @Query("SELECT * FROM proof_artifacts ORDER BY capturedAtMs DESC")
    fun observeProofs(): Flow<List<ProofArtifactEntity>>

    @Query("SELECT * FROM proof_artifacts ORDER BY capturedAtMs DESC LIMIT 1")
    suspend fun getLatestProofOnce(): ProofArtifactEntity?

    @Query("SELECT * FROM proof_artifacts WHERE capturedAtMs >= :sinceEpochMs ORDER BY capturedAtMs DESC")
    suspend fun getProofsSince(sinceEpochMs: Long): List<ProofArtifactEntity>

    @Query(
        "SELECT proof_artifacts.* FROM proof_artifacts " +
            "JOIN proof_artifacts_fts ON proof_artifacts.rowid = proof_artifacts_fts.rowid " +
            "WHERE proof_artifacts_fts MATCH :ftsQuery ORDER BY proof_artifacts.capturedAtMs DESC"
    )
    suspend fun searchProofsFts(ftsQuery: String): List<ProofArtifactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("SELECT * FROM notes ORDER BY updatedAtMs DESC")
    fun observeNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY updatedAtMs DESC LIMIT :limit")
    suspend fun getRecentNotes(limit: Int): List<NoteEntity>

    @Query(
        "SELECT notes.* FROM notes " +
            "JOIN notes_fts ON notes.rowid = notes_fts.rowid " +
            "WHERE notes_fts MATCH :ftsQuery ORDER BY notes.updatedAtMs DESC"
    )
    suspend fun searchNotesFts(ftsQuery: String): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntityLink(link: EntityLinkEntity)

    @Query("SELECT * FROM entity_links WHERE sourceType = :type AND sourceId = :id")
    suspend fun getOutgoingLinks(type: String, id: String): List<EntityLinkEntity>

    @Query("SELECT * FROM entity_links ORDER BY createdAtMs DESC LIMIT 100")
    fun observeAllLinks(): Flow<List<EntityLinkEntity>>
}

@Dao
interface BlockerControlDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: BlockerProfileEntity)

    @Query("SELECT * FROM blocker_profiles WHERE isEnabled = 1 ORDER BY priorityRank ASC")
    fun observeEnabledProfiles(): Flow<List<BlockerProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyQuota(usage: DailyQuotaUsageEntity)

    @Query("SELECT * FROM daily_quota_usage WHERE dateIso = :dateIso AND packageName = :pkg AND userSerialNumber = :userSerial LIMIT 1")
    suspend fun getDailyQuota(dateIso: String, pkg: String, userSerial: Long = 0L): DailyQuotaUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatchedNotification(item: BatchedNotificationLogEntity)

    @Query("SELECT * FROM batched_notification_logs WHERE isDelivered = 0 ORDER BY postedAtMs DESC LIMIT 100")
    fun observePendingNotifications(): Flow<List<BatchedNotificationLogEntity>>

    @Query("UPDATE batched_notification_logs SET isDelivered = 1 WHERE isDelivered = 0")
    suspend fun markAllNotificationsDelivered()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueCalendarOutbox(entry: CalendarSyncOutboxEntity)

    @Query("SELECT * FROM calendar_sync_outbox ORDER BY createdAtMs ASC")
    suspend fun getPendingCalendarOutbox(): List<CalendarSyncOutboxEntity>

    @Query("DELETE FROM calendar_sync_outbox WHERE id = :id")
    suspend fun deleteCalendarOutbox(id: String)
}

@Dao
interface AiAnalysisReportDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(report: AiAnalysisReportEntity)

    @Query("SELECT * FROM ai_analysis_reports ORDER BY createdAtMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 20): Flow<List<AiAnalysisReportEntity>>

    @Query("DELETE FROM ai_analysis_reports")
    suspend fun clearAll()
}
