package com.focuslauncher.feature.agenda

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.focuslauncher.core.data.db.dao.BlockerControlDao
import com.focuslauncher.core.data.db.dao.GoalTaskDao
import com.focuslauncher.core.data.db.entity.AlarmConfigEntity
import com.focuslauncher.core.data.db.entity.GoalEntity
import com.focuslauncher.core.data.db.entity.TaskEntity
import com.focuslauncher.core.data.db.entity.TimeBlockEntity
import com.focuslauncher.core.domain.model.ProofLevel
import com.focuslauncher.core.domain.model.TimezonePolicy
import com.focuslauncher.system.alarm.AlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

data class AgendaUiState(
    val selectedDateIso: String = LocalDate.now().toString(),
    val goals: List<GoalEntity> = emptyList(),
    val todayBlocks: List<TimeBlockEntity> = emptyList(),
    val totalPlannedDeepWorkMinutes: Int = 0,
    val capacityGuardrailWarning: Boolean = false,
    val canScheduleExactAlarms: Boolean = true,
    val statusBanner: String? = null
)

class AgendaViewModel(
    context: Context,
    private val goalTaskDao: GoalTaskDao,
    private val blockerControlDao: BlockerControlDao,
    private val alarmScheduler: AlarmScheduler
) : ViewModel() {

    private val ttsAnnouncer = FocusTtsAnnouncer(context)
    private val calendarSync = CalendarSyncManager(context, blockerControlDao)
    private val todayIso = LocalDate.now().toString()
    private val statusBanner = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AgendaUiState> = combine(
        goalTaskDao.observeActiveGoals(),
        goalTaskDao.observeBlocksForDate(todayIso),
        statusBanner
    ) { goals, blocks, banner ->
        val totalMin = blocks.sumOf { it.localDurationMinutes }
        AgendaUiState(
            selectedDateIso = todayIso,
            goals = goals,
            todayBlocks = blocks,
            totalPlannedDeepWorkMinutes = totalMin,
            capacityGuardrailWarning = totalMin > 360, // > 6h Deep Work guardrail
            canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms(),
            statusBanner = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AgendaUiState(canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms())
    )

    fun createPlannedBlockWithAlarm(
        goalTitle: String,
        taskTitle: String,
        startHour: Int,
        startMinute: Int,
        durationMinutes: Int,
        timezonePolicy: TimezonePolicy,
        enableHardAlarm: Boolean,
        launchPkgName: String? = null
    ) {
        if (taskTitle.isBlank()) return
        viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startZdt = LocalDateTime.of(today, LocalTime.of(startHour.coerceIn(0, 23), startMinute.coerceIn(0, 59))).atZone(zone)
            val startMs = startZdt.toInstant().toEpochMilli()
            val endMs = startMs + durationMinutes.coerceIn(5, 240) * 60_000L

            val existingGoal = uiState.value.goals.firstOrNull {
                it.title.equals(goalTitle.trim(), ignoreCase = true)
            }
            val goalId = existingGoal?.id ?: UUID.randomUUID().toString().also { newGoalId ->
                if (goalTitle.isNotBlank()) {
                    goalTaskDao.upsertGoal(
                        GoalEntity(
                            id = newGoalId,
                            title = goalTitle.trim(),
                            targetDateIso = today.plusDays(14).toString(),
                            streakDays = 1,
                            createdAtMs = nowMs
                        )
                    )
                }
            }

            val taskId = UUID.randomUUID().toString()
            goalTaskDao.upsertTask(
                TaskEntity(
                    id = taskId,
                    goalId = goalId.takeIf { goalTitle.isNotBlank() },
                    title = taskTitle.trim(),
                    launchPkgName = launchPkgName?.trim()?.takeIf { it.isNotEmpty() },
                    proofLevel = ProofLevel.L2_PHOTO_OR_SCREENSHOT.name,
                    createdAtMs = nowMs
                )
            )

            val blockId = UUID.randomUUID().toString()
            val block = TimeBlockEntity(
                id = blockId,
                taskId = taskId,
                goalId = goalId.takeIf { goalTitle.isNotBlank() },
                title = taskTitle.trim(),
                startEpochMs = startMs,
                endEpochMs = endMs,
                timezonePolicy = timezonePolicy.name,
                zoneId = zone.id,
                localDateIso = today.toString(),
                localStartMinutes = startHour * 60 + startMinute,
                localDurationMinutes = durationMinutes,
                isAnchorTask = true
            )
            goalTaskDao.upsertTimeBlock(block)
            calendarSync.enqueueUpsert(block)
            calendarSync.pushBlockToDeviceCalendar(block)

            if (enableHardAlarm) {
                goalTaskDao.upsertAlarmConfig(
                    AlarmConfigEntity(
                        id = UUID.randomUUID().toString(),
                        timeBlockId = blockId,
                        fsmState = "SCHEDULED",
                        lastTransitionAtMs = nowMs
                    )
                )
                val scheduled = alarmScheduler.scheduleTaskAlarm(
                    blockId = blockId,
                    title = taskTitle.trim(),
                    goalTitle = goalTitle.ifBlank { "Objectif du jour" },
                    triggerAtEpochMs = startMs,
                    blockEndEpochMs = endMs,
                    launchPkgName = launchPkgName
                )
                statusBanner.value = if (scheduled) {
                    "Créneau planifié + vraie alarme armée pour %02d:%02d.".format(startHour, startMinute)
                } else {
                    "Créneau enregistré (l'heure choisie est déjà passée ou la permission Alarme Exacte manque)."
                }
            } else {
                statusBanner.value = "Créneau planifié à %02d:%02d.".format(startHour, startMinute)
            }
        }
    }

    fun triggerTestHardAlarmIn5Seconds() {
        val triggerMs = System.currentTimeMillis() + 5_000L
        val ok = alarmScheduler.scheduleTaskAlarm(
            blockId = "test-${System.currentTimeMillis()}",
            title = "Session Focus (Test Alarme)",
            goalTitle = uiState.value.goals.firstOrNull()?.title ?: "Tester la vraie alarme",
            triggerAtEpochMs = triggerMs,
            blockEndEpochMs = triggerMs + 30 * 60_000L
        )
        statusBanner.value = if (ok) {
            "Vraie alarme programmée dans 5 secondes (flux USAGE_ALARM + plein écran)."
        } else {
            "Autorisez les Alarmes Exactes dans le Centre Système pour déclencher l'alarme."
        }
    }

    fun announceMorningBriefing() {
        val blocks = uiState.value.todayBlocks
        val msg = if (blocks.isEmpty()) {
            "Bonjour. Aucun créneau Focus n'est encore planifié aujourd'hui. Ajoutez au moins une tâche ancre."
        } else {
            val first = blocks.first()
            val h = first.localStartMinutes / 60
            val m = first.localStartMinutes % 60
            "Bonjour. Vous avez ${blocks.size} créneaux Focus planifiés aujourd'hui pour un total de ${uiState.value.totalPlannedDeepWorkMinutes} minutes. " +
                "Premier rendez-vous à $h heures ${if (m > 0) "$m" else ""} : ${first.title}."
        }
        val spoken = ttsAnnouncer.announceIfAllowed(msg, forceOverrideQuietHours = true)
        statusBanner.value = if (spoken) "Briefing vocal annoncé via TextToSpeech." else "Annonce silencieuse (mode silencieux)."
    }

    fun markBlockCompleted(block: TimeBlockEntity) {
        viewModelScope.launch {
            goalTaskDao.updateBlockStatus(block.id, "COMPLETED")
            block.taskId?.let { goalTaskDao.setTaskCompleted(it, true, System.currentTimeMillis()) }
            alarmScheduler.cancelTaskAlarm(block.id)
            statusBanner.value = "Créneau « ${block.title} » marqué accompli !"
        }
    }

    fun deleteBlock(block: TimeBlockEntity) {
        viewModelScope.launch {
            alarmScheduler.cancelTaskAlarm(block.id)
            calendarSync.enqueueDelete(block)
            goalTaskDao.deleteTimeBlock(block.id)
            statusBanner.value = "Créneau supprimé (synchronisation calendrier mise en file)."
        }
    }

    override fun onCleared() {
        ttsAnnouncer.shutdown()
        super.onCleared()
    }

    class Factory(
        private val context: Context,
        private val goalTaskDao: GoalTaskDao,
        private val blockerControlDao: BlockerControlDao,
        private val alarmScheduler: AlarmScheduler
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AgendaViewModel(context, goalTaskDao, blockerControlDao, alarmScheduler) as T
        }
    }
}
