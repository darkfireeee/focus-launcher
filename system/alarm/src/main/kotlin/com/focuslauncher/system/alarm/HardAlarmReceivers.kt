package com.focuslauncher.system.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/**
 * Fires in :alarm process when AlarmManager.setAlarmClock() triggers.
 */
class HardAlarmTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AlarmScheduler.ACTION_TRIGGER_HARD_ALARM) return
        val serviceIntent = Intent(context, HardAlarmRingingService::class.java).apply {
            putExtras(intent)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}

/**
 * Re-registers DE alarms on time/timezone changes so FLOATING_LOCAL routines stay accurate while traveling.
 */
class TimeChangeAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_TIME_CHANGED || action == Intent.ACTION_TIMEZONE_CHANGED) {
            AlarmScheduler(context).rescheduleFromDirectBootShadow()
        }
    }
}
