package com.focuslauncher.core.data.db

import com.focuslauncher.core.data.db.dao.AiAnalysisReportDao
import com.focuslauncher.core.data.db.dao.AppTagMappingDao
import com.focuslauncher.core.data.db.dao.GoalTaskDao
import com.focuslauncher.core.data.db.dao.ProofNoteDao
import com.focuslauncher.core.data.db.entity.AiAnalysisReportEntity
import com.focuslauncher.core.data.db.entity.AppTagMappingEntity
import com.focuslauncher.core.data.db.entity.EntityLinkEntity
import com.focuslauncher.core.data.db.entity.FocusSessionLogEntity
import com.focuslauncher.core.data.db.entity.GoalEntity
import com.focuslauncher.core.data.db.entity.NoteEntity
import com.focuslauncher.core.data.db.entity.ProofArtifactEntity
import com.focuslauncher.core.data.db.entity.TaskEntity
import com.focuslauncher.core.data.db.entity.TimeBlockEntity
import com.focuslauncher.core.data.repository.FocusDashboardRepository
import com.focuslauncher.core.domain.model.AiAnalysisResult
import com.focuslauncher.core.domain.model.AiAnalysisType
import com.focuslauncher.core.domain.model.VerificationVerdict
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FocusDatabaseTest {

    @Test
    fun exportedRoomSchemaHasAll17TablesDoubleFts4AndNonCascadingOutbox() {
        val schemaFile = File("schemas/com.focuslauncher.core.data.db.FocusDatabase/1.json")
        assertTrue("Room schema 1.json must be exported by KSP", schemaFile.exists())

        val root = Json.parseToJsonElement(schemaFile.readText()).jsonObject
        val entities = root["database"]!!.jsonObject["entities"]!!.jsonArray
        val byName = entities.associateBy { it.jsonObject["tableName"]!!.jsonPrimitive.content }

        assertEquals(17, byName.size)
        listOf(
            "goals", "tasks", "time_blocks", "alarm_configs", "focus_session_logs",
            "blocker_profiles", "daily_quota_usage", "app_tag_mappings", "respite_schedules",
            "proof_artifacts", "proof_artifacts_fts", "notes", "notes_fts", "entity_links",
            "batched_notification_logs", "calendar_sync_outbox", "ai_analysis_reports"
        ).forEach { expected ->
            assertTrue("Missing table $expected", byName.containsKey(expected))
        }

        // Verify double @Fts4 virtual tables
        assertEquals("FTS4", byName["notes_fts"]!!.jsonObject["ftsVersion"]!!.jsonPrimitive.content)
        assertEquals("FTS4", byName["proof_artifacts_fts"]!!.jsonObject["ftsVersion"]!!.jsonPrimitive.content)

        // Verify calendar_sync_outbox is intentionally non-cascading (0 foreign keys)
        val outboxFks = byName["calendar_sync_outbox"]!!.jsonObject["foreignKeys"]?.jsonArray.orEmpty()
        assertEquals(0, outboxFks.size)
    }

    @Test
    fun dashboardRepositoryBuildsProgressSnapshotAndPersistsAiReports() = runTest {
        val now = System.currentTimeMillis()
        val appDao = FakeAppTagMappingDao(
            listOf(
                AppTagMappingEntity("com.work.docs#0", "com.work.docs", 0L, "Docs", "WORK", "PINNED_HOME", false, true, 0, now),
                AppTagMappingEntity("com.social.reels#0", "com.social.reels", 0L, "Reels", "SOCIAL_DISTRACTION", "HIDDEN_FROM_LAUNCHER", true, false, Int.MAX_VALUE, now)
            )
        )
        val goalDao = FakeGoalTaskDao(
            goals = mutableListOf(GoalEntity("g1", "Livrer Focus Launcher", createdAtMs = now)),
            tasks = mutableListOf(
                TaskEntity("t1", "g1", "Coder Room", isCompleted = true, createdAtMs = now),
                TaskEntity("t2", "g1", "Coder IA", isCompleted = true, createdAtMs = now)
            ),
            logs = mutableListOf(
                FocusSessionLogEntity("s1", null, "g1", now - 3600_000L, now, 45, 45, 0, 20, 3, "COMPLETED"),
                FocusSessionLogEntity("s2", null, "g1", now - 7200_000L, now - 5400_000L, 30, 0, 0, 0, 1, "MISSED")
            )
        )
        val proofDao = FakeProofNoteDao(
            proofs = mutableListOf(
                ProofArtifactEntity("p1", "g1", "t1", "L2_PHOTO_OR_SCREENSHOT", contentSha256 = "sha", prevChainHash = "GEN", chainHash = "ch1", capturedAtMs = now)
            ),
            notes = mutableListOf(
                NoteEntity("n1", "Bilan", "Phase 1 validée", createdAtMs = now, updatedAtMs = now)
            )
        )
        val aiDao = FakeAiReportDao()
        val repo = FocusDashboardRepository(goalDao, proofDao, appDao, aiDao)

        val snap = repo.buildProgressSnapshot(periodDays = 7)
        assertEquals(66, snap.focusScorePercent) // 2 completed / (2 + 1 missed)
        assertEquals(45, snap.totalFocusMinutes)
        assertEquals(1, snap.verifiedProofs)
        assertEquals(4, snap.distractionBlocksTriggered)
        assertEquals(1, snap.hiddenDistractionAppsCount)
        assertEquals(1, snap.recentNoteExcerpts.size)

        val report = AiAnalysisResult(
            id = "rep1",
            createdAtEpochMs = now,
            analysisType = AiAnalysisType.PROGRESS_REVIEW,
            providerLabel = "Analyseur Local",
            verdict = VerificationVerdict.VERIFIED,
            confidenceScore = 88,
            summary = "Bonne dynamique.",
            strengths = listOf("1 distraction masquée"),
            risks = emptyList(),
            nextActions = listOf("Poursuivre"),
            sanitizedPayloadPreview = "{}"
        )
        repo.saveAiReport(report)
        val saved = repo.observeAiReports().first()
        assertEquals(1, saved.size)
        assertEquals("rep1", saved.first().id)
    }

    private class FakeAppTagMappingDao(initial: List<AppTagMappingEntity>) : AppTagMappingDao {
        private val flow = MutableStateFlow(initial)
        override fun observeAll(): Flow<List<AppTagMappingEntity>> = flow
        override fun observeVisibleInLauncher(): Flow<List<AppTagMappingEntity>> =
            flow.map { list -> list.filter { it.visibility != "HIDDEN_FROM_LAUNCHER" } }
        override fun observePinnedHome(): Flow<List<AppTagMappingEntity>> =
            flow.map { list -> list.filter { it.visibility == "PINNED_HOME" } }
        override fun observeHiddenCount(): Flow<Int> =
            flow.map { list -> list.count { it.visibility == "HIDDEN_FROM_LAUNCHER" } }
        override suspend fun getDistractionOrHiddenAppsOnce(): List<AppTagMappingEntity> =
            flow.value.filter { it.isDistraction || it.visibility == "HIDDEN_FROM_LAUNCHER" }
        override suspend fun getAllOnce(): List<AppTagMappingEntity> = flow.value
        override suspend fun upsertAll(items: List<AppTagMappingEntity>) { flow.value = items }
        override suspend fun upsert(item: AppTagMappingEntity) {
            flow.value = flow.value.filterNot { it.compositeKey == item.compositeKey } + item
        }
        override suspend fun updateVisibility(
            compositeKey: String,
            visibility: String,
            isDistraction: Boolean,
            pinnedOrder: Int,
            updatedAtMs: Long
        ) {
            flow.value = flow.value.map {
                if (it.compositeKey == compositeKey) {
                    it.copy(visibility = visibility, isDistraction = isDistraction, pinnedOrder = pinnedOrder, updatedAtMs = updatedAtMs)
                } else it
            }
        }
    }

    private class FakeGoalTaskDao(
        val goals: MutableList<GoalEntity>,
        val tasks: MutableList<TaskEntity>,
        val logs: MutableList<FocusSessionLogEntity>
    ) : GoalTaskDao {
        private val blocks = mutableListOf<TimeBlockEntity>()
        private val alarms = mutableListOf<com.focuslauncher.core.data.db.entity.AlarmConfigEntity>()
        override fun observeActiveGoals(): Flow<List<GoalEntity>> = MutableStateFlow(goals)
        override suspend fun getActiveGoalsOnce(): List<GoalEntity> = goals
        override suspend fun upsertGoal(goal: GoalEntity) { goals += goal }
        override fun observeAllTasks(): Flow<List<TaskEntity>> = MutableStateFlow(tasks)
        override suspend fun getAllTasksOnce(): List<TaskEntity> = tasks
        override suspend fun upsertTask(task: TaskEntity) { tasks += task }
        override suspend fun setTaskCompleted(taskId: String, completed: Boolean, completedAtMs: Long?) {}
        override fun observeUpcomingBlocks(nowEpochMs: Long): Flow<List<TimeBlockEntity>> = MutableStateFlow(blocks)
        override fun observeBlocksForDate(dateIso: String): Flow<List<TimeBlockEntity>> = MutableStateFlow(blocks)
        override suspend fun getUpcomingBlocksOnce(nowEpochMs: Long): List<TimeBlockEntity> = blocks
        override suspend fun upsertTimeBlock(block: TimeBlockEntity) { blocks += block }
        override suspend fun updateBlockStatus(blockId: String, status: String) {}
        override suspend fun deleteTimeBlock(blockId: String) { blocks.removeAll { it.id == blockId } }
        override suspend fun upsertAlarmConfig(config: com.focuslauncher.core.data.db.entity.AlarmConfigEntity) { alarms += config }
        override suspend fun getAlarmConfigForBlock(timeBlockId: String) = alarms.firstOrNull { it.timeBlockId == timeBlockId }
        override suspend fun getSessionLogsSince(sinceEpochMs: Long): List<FocusSessionLogEntity> =
            logs.filter { it.startedAtMs >= sinceEpochMs }
        override suspend fun upsertSessionLog(log: FocusSessionLogEntity) { logs += log }
    }

    private class FakeProofNoteDao(
        val proofs: MutableList<ProofArtifactEntity>,
        val notes: MutableList<NoteEntity>
    ) : ProofNoteDao {
        private val links = mutableListOf<EntityLinkEntity>()
        override suspend fun upsertProof(proof: ProofArtifactEntity) { proofs += proof }
        override fun observeProofs(): Flow<List<ProofArtifactEntity>> = MutableStateFlow(proofs)
        override suspend fun getLatestProofOnce(): ProofArtifactEntity? = proofs.lastOrNull()
        override suspend fun getProofsSince(sinceEpochMs: Long): List<ProofArtifactEntity> =
            proofs.filter { it.capturedAtMs >= sinceEpochMs }
        override suspend fun searchProofsFts(ftsQuery: String): List<ProofArtifactEntity> = proofs
        override suspend fun upsertNote(note: NoteEntity) { notes += note }
        override fun observeNotes(): Flow<List<NoteEntity>> = MutableStateFlow(notes)
        override suspend fun getRecentNotes(limit: Int): List<NoteEntity> = notes.take(limit)
        override suspend fun searchNotesFts(ftsQuery: String): List<NoteEntity> = notes
        override suspend fun upsertEntityLink(link: EntityLinkEntity) { links += link }
        override suspend fun getOutgoingLinks(type: String, id: String): List<EntityLinkEntity> = links
        override fun observeAllLinks(): Flow<List<EntityLinkEntity>> = MutableStateFlow(links)
    }

    private class FakeAiReportDao : AiAnalysisReportDao {
        private val flow = MutableStateFlow<List<AiAnalysisReportEntity>>(emptyList())
        override suspend fun upsert(report: AiAnalysisReportEntity) { flow.value = listOf(report) + flow.value }
        override fun observeRecent(limit: Int): Flow<List<AiAnalysisReportEntity>> = flow
        override suspend fun clearAll() { flow.value = emptyList() }
    }
}
