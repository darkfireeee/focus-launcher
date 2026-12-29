package com.focuslauncher.system.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.focuslauncher.core.data.store.AlarmScheduleShadowStore
import com.focuslauncher.core.data.store.DirectBootAlarmSnapshot

/**
 * Exact task alarm scheduler using AlarmManager.setAlarmClock() (Doze/App-Standby resilient)
 * mirrored to Device-Encrypted storage for Direct Boot (:alarm) survival across reboots.
 */
class AlarmScheduler(
    private val context: Context,
    private val shadowStore: AlarmScheduleShadowStore = AlarmScheduleShadowStore(context)
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleTaskAlarm(
        blockId: String,
        title: String,
        goalTitle: String,
        triggerAtEpochMs: Long,
        blockEndEpochMs: Long,
        launchPkgName: String? = null
    ): Boolean {
        if (triggerAtEpochMs <= System.currentTimeMillis() + 1_000L) return false

        val triggerIntent = Intent(context, HardAlarmTriggerReceiver::class.java).apply {
            action = ACTION_TRIGGER_HARD_ALARM
            putExtra(EXTRA_BLOCK_ID, blockId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_GOAL_TITLE, goalTitle)
            putExtra(EXTRA_END_EPOCH_MS, blockEndEpochMs)
            putExtra(EXTRA_LAUNCH_PKG, launchPkgName)
        }
        val reqCode = blockId.hashCode()
        val triggerPi = PendingIntent.getBroadcast(
            context,
            reqCode,
            triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, HardAlarmActivity::class.java).apply {
            putExtra(EXTRA_BLOCK_ID, blockId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_GOAL_TITLE, goalTitle)
            putExtra(EXTRA_END_EPOCH_MS, blockEndEpochMs)
            putExtra(EXTRA_LAUNCH_PKG, launchPkgName)
        }
        val showPi = PendingIntent.getActivity(
            context,
            reqCode + 1,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return runCatching {
            val info = AlarmManager.AlarmClockInfo(triggerAtEpochMs, showPi)
            alarmManager.setAlarmClock(info, triggerPi)
            upsertShadowSnapshot(
                DirectBootAlarmSnapshot(
                    blockId = blockId,
                    title = title,
                    triggerAtEpochMs = triggerAtEpochMs,
                    launchPkgName = launchPkgName
                )
            )
            true
        }.getOrDefault(false)
    }

    fun cancelTaskAlarm(blockId: String) {
        val triggerIntent = Intent(context, HardAlarmTriggerReceiver::class.java).apply {
            action = ACTION_TRIGGER_HARD_ALARM
        }
        val triggerPi = PendingIntent.getBroadcast(
            context,
            blockId.hashCode(),
            triggerIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (triggerPi != null) {
            alarmManager.cancel(triggerPi)
            triggerPi.cancel()
        }
        val remaining = shadowStore.readUpcomingSnapshots().filterNot { it.blockId == blockId }
        shadowStore.saveUpcomingSnapshots(remaining)
    }

    fun rescheduleFromDirectBootShadow(): Int {
        val now = System.currentTimeMillis()
        val valid = shadowStore.readUpcomingSnapshots().filter { it.triggerAtEpochMs > now + 5_000L }
        var scheduled = 0
        valid.forEach { snap ->
            val ok = scheduleTaskAlarm(
                blockId = snap.blockId,
                title = snap.title,
                goalTitle = "Focus Launcher",
                triggerAtEpochMs = snap.triggerAtEpochMs,
                blockEndEpochMs = snap.triggerAtEpochMs + 45 * 60_000L,
                launchPkgName = snap.launchPkgName
            )
            if (ok) scheduled++
        }
        return scheduled
    }

    private fun upsertShadowSnapshot(snapshot: DirectBootAlarmSnapshot) {
        val now = System.currentTimeMillis()
        val current = shadowStore.readUpcomingSnapshots()
            .filter { it.blockId != snapshot.blockId && it.triggerAtEpochMs > now }
        shadowStore.saveUpcomingSnapshots((current + snapshot).sortedBy { it.triggerAtEpochMs }.take(25))
    }

    companion object {
        const val ACTION_TRIGGER_HARD_ALARM = "com.focuslauncher.action.TRIGGER_HARD_ALARM"
        const val ACTION_STOP_HARD_ALARM = "com.focuslauncher.action.STOP_HARD_ALARM"
        const val EXTRA_BLOCK_ID = "extra_block_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_GOAL_TITLE = "extra_goal_title"
        const val EXTRA_END_EPOCH_MS = "extra_end_epoch_ms"
        const val EXTRA_LAUNCH_PKG = "extra_launch_pkg"
    }
}
