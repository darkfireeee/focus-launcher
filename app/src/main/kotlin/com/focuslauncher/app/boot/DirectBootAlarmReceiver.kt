package com.focuslauncher.app.boot

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.focuslauncher.core.data.store.AlarmScheduleShadowStore

/**
 * Direct Boot Receiver isolated in android:process=":alarm".
 * Reads ONLY Device-Encrypted (DE) AlarmScheduleShadowStore — NEVER opens Room/SQLCipher.
 */
class DirectBootAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return
        val shadowStore = AlarmScheduleShadowStore(context)
        val upcoming = shadowStore.readUpcomingSnapshots()
        Log.i(TAG, "Direct Boot (:alarm) loaded ${upcoming.size} DE alarm snapshots.")
        // Phase 2 hooks exact AlarmManager.setAlarmClock() re-registration here from DE snapshots.
    }

    private companion object {
        const val TAG = "DirectBootAlarmReceiver"
    }
}
