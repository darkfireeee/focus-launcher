package com.focuslauncher.app.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.focuslauncher.system.alarm.AlarmScheduler

/**
 * Direct Boot Receiver isolated in android:process=":alarm".
 * Reads ONLY Device-Encrypted (DE) AlarmScheduleShadowStore and re-registers exact alarms.
 */
class DirectBootAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return
        val restored = AlarmScheduler(context).rescheduleFromDirectBootShadow()
        Log.i(TAG, "Direct Boot (:alarm) rescheduled $restored DE alarm(s) before unlock.")
    }

    private companion object {
        const val TAG = "DirectBootAlarmReceiver"
    }
}
