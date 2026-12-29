package com.focuslauncher.core.data.repository

import com.focuslauncher.core.data.db.dao.AiAnalysisReportDao
import com.focuslauncher.core.data.db.dao.AppTagMappingDao
import com.focuslauncher.core.data.db.dao.GoalTaskDao
import com.focuslauncher.core.data.db.dao.ProofNoteDao
import com.focuslauncher.core.data.db.entity.AiAnalysisReportEntity
import com.focuslauncher.core.data.db.entity.GoalEntity
import com.focuslauncher.core.data.db.entity.NoteEntity
import com.focuslauncher.core.data.db.entity.TaskEntity
import com.focuslauncher.core.data.db.entity.TimeBlockEntity
import com.focuslauncher.core.domain.model.AiAnalysisResult
import com.focuslauncher.core.domain.model.AiAnalysisType
import com.focuslauncher.core.domain.model.FocusPriority
import com.focuslauncher.core.domain.model.GoalSummary
import com.focuslauncher.core.domain.model.NowNextSchedule
import com.focuslauncher.core.domain.model.ProofLevel
import com.focuslauncher.core.domain.model.ProgressSnapshot
import com.focuslauncher.core.domain.model.TaskSummary
import com.focuslauncher.core.domain.model.VerificationVerdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

class FocusDashboardRepository(
    private val goalTaskDao: GoalTaskDao,
    private val proofNoteDao: ProofNoteDao,
    private val appTagMappingDao: AppTagMappingDao,
    private val aiReportDao: AiAnalysisReportDao
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun observeActiveGoals(): Flow<List<GoalSummary>> =
        goalTaskDao.observeActiveGoals().map { list -> list.map { it.toDomain() } }

    fun observeAllTasks(): Flow<List<TaskSummary>> =
        goalTaskDao.observeAllTasks().map { list -> list.map { it.toDomain() } }

    fun observeNowNext(activePriority: Flow<FocusPriority>): Flow<NowNextSchedule> {
        val nowMs = System.currentTimeMillis()
        return combine(
            goalTaskDao.observeUpcomingBlocks(nowMs),
            goalTaskDao.observeActiveGoals(),
            activePriority
        ) { blocks, goals, priority ->
            val goalTitles = goals.associate { it.id to it.title }
            val currentTime = System.currentTimeMillis()
            val currentBlock = blocks.firstOrNull { it.startEpochMs <= currentTime && it.endEpochMs >= currentTime }
            val nextBlock = blocks.firstOrNull { it.startEpochMs > currentTime }
            val zone = ZoneId.systemDefault()

            NowNextSchedule(
                currentBlockTitle = currentBlock?.title,
                currentGoalTitle = currentBlock?.goalId?.let { goalTitles[it] } ?: goals.firstOrNull()?.title,
                currentEndTimeLabel = currentBlock?.let {
                    Instant.ofEpochMilli(it.endEpochMs).atZone(zone).format(timeFormatter)
                },
                nextBlockTitle = nextBlock?.title,
                nextStartTimeLabel = nextBlock?.let {
                    Instant.ofEpochMilli(it.startEpochMs).atZone(zone).format(timeFormatter)
                },
                activeFocusPriority = priority
            )
        }
    }

    suspend fun createQuickGoalAndTask(
        goalTitle: String,
        taskTitle: String,
        durationMinutes: Int = 45
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val goalId = UUID.randomUUID().toString()
        val taskId = UUID.randomUUID().toString()
        val blockId = UUID.randomUUID().toString()
        val zone = ZoneId.systemDefault()
        val localNow = Instant.ofEpochMilli(now).atZone(zone)

        goalTaskDao.upsertGoal(
            GoalEntity(
                id = goalId,
                title = goalTitle.trim(),
                description = "Objectif actif suivi par Focus Launcher",
                targetDateIso = LocalDate.now(zone).plusDays(14).toString(),
                streakDays = 1,
                progressPercent = 10,
                createdAtMs = now
            )
        )
        goalTaskDao.upsertTask(
            TaskEntity(
                id = taskId,
                goalId = goalId,
                title = taskTitle.trim(),
                proofLevel = ProofLevel.L1_NOTE_CHECKLIST.name,
                createdAtMs = now
            )
        )
        goalTaskDao.upsertTimeBlock(
            TimeBlockEntity(
                id = blockId,
                taskId = taskId,
                goalId = goalId,
                title = taskTitle.trim(),
                startEpochMs = now,
                endEpochMs = now + durationMinutes * 60_000L,
                timezonePolicy = "FLOATING_LOCAL",
                zoneId = zone.id,
                localDateIso = localNow.toLocalDate().toString(),
                localStartMinutes = localNow.hour * 60 + localNow.minute,
                localDurationMinutes = durationMinutes,
                isAnchorTask = true
            )
        )
    }

    suspend fun saveQuickNote(title: String, body: String, isProofNote: Boolean = false) =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            proofNoteDao.upsertNote(
                NoteEntity(
                    id = UUID.randomUUID().toString(),
                    title = title.trim(),
                    markdownBody = body.trim(),
                    isProofNote = isProofNote,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
        }

    /**
     * Aggregates local progress metrics for F17 AI analysis (strictly local until user approves export).
     */
    suspend fun buildProgressSnapshot(periodDays: Int = 7): ProgressSnapshot = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val since = now - periodDays * 86_400_000L
        val goals = goalTaskDao.getActiveGoalsOnce().map { it.toDomain() }
        val tasks = goalTaskDao.getAllTasksOnce()
        val logs = goalTaskDao.getSessionLogsSince(since)
        val proofs = proofNoteDao.getProofsSince(since)
        val notes = proofNoteDao.getRecentNotes(limit = 5)
        val apps = appTagMappingDao.getAllOnce()

        val completedTasks = tasks.count { it.isCompleted }
        val missedTasks = logs.count { it.outcome == "MISSED" }
        val totalFocusMin = logs.sumOf { it.actualActiveMinutes }
        val blocksTriggered = logs.sumOf { it.distractionBlocksCount }
        val hiddenDistractions = apps.count { it.visibility == "HIDDEN_FROM_LAUNCHER" }

        val denom = (completedTasks + missedTasks).coerceAtLeast(1)
        val focusScore = ((completedTasks * 100) / denom).coerceIn(0, 100)

        ProgressSnapshot(
            generatedAtEpochMs = now,
            periodDays = periodDays,
            focusScorePercent = if (tasks.isEmpty() && logs.isEmpty()) 0 else focusScore,
            totalFocusMinutes = totalFocusMin,
            completedTasks = completedTasks,
            missedTasks = missedTasks,
            verifiedProofs = proofs.size,
            distractionBlocksTriggered = blocksTriggered,
            hiddenDistractionAppsCount = hiddenDistractions,
            activeGoals = goals,
            recentNoteExcerpts = notes.map { "${it.title}: ${it.markdownBody.take(160)}" }
        )
    }

    fun observeAiReports(): Flow<List<AiAnalysisResult>> =
        aiReportDao.observeRecent().map { list -> list.map { it.toDomain() } }

    suspend fun saveAiReport(report: AiAnalysisResult) = withContext(Dispatchers.IO) {
        aiReportDao.upsert(
            AiAnalysisReportEntity(
                id = report.id,
                analysisType = report.analysisType.name,
                providerLabel = report.providerLabel,
                verdict = report.verdict.name,
                confidenceScore = report.confidenceScore,
                summary = report.summary,
                strengthsJson = json.encodeToString(report.strengths),
                risksJson = json.encodeToString(report.risks),
                nextActionsJson = json.encodeToString(report.nextActions),
                sanitizedPayloadPreview = report.sanitizedPayloadPreview,
                createdAtMs = report.createdAtEpochMs
            )
        )
    }

    private fun GoalEntity.toDomain() = GoalSummary(
        id = id,
        title = title,
        description = description,
        targetDateIso = targetDateIso,
        streakDays = streakDays,
        progressPercent = progressPercent,
        isArchived = isArchived
    )

    private fun TaskEntity.toDomain() = TaskSummary(
        id = id,
        goalId = goalId,
        title = title,
        launchPkgName = launchPkgName,
        proofLevel = runCatching { ProofLevel.valueOf(proofLevel) }.getOrDefault(ProofLevel.L1_NOTE_CHECKLIST),
        isCompleted = isCompleted,
        scheduledStartEpochMs = null,
        scheduledEndEpochMs = null
    )

    private fun AiAnalysisReportEntity.toDomain() = AiAnalysisResult(
        id = id,
        createdAtEpochMs = createdAtMs,
        analysisType = runCatching { AiAnalysisType.valueOf(analysisType) }.getOrDefault(AiAnalysisType.PROGRESS_REVIEW),
        providerLabel = providerLabel,
        verdict = runCatching { VerificationVerdict.valueOf(verdict) }.getOrDefault(VerificationVerdict.INCONCLUSIVE),
        confidenceScore = confidenceScore,
        summary = summary,
        strengths = runCatching { json.decodeFromString<List<String>>(strengthsJson) }.getOrDefault(emptyList()),
        risks = runCatching { json.decodeFromString<List<String>>(risksJson) }.getOrDefault(emptyList()),
        nextActions = runCatching { json.decodeFromString<List<String>>(nextActionsJson) }.getOrDefault(emptyList()),
        sanitizedPayloadPreview = sanitizedPayloadPreview
    )
}
