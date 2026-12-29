package com.focuslauncher.core.data.store

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class DirectBootAlarmSnapshot(
    val blockId: String,
    val title: String,
    val triggerAtEpochMs: Long,
    val launchPkgName: String? = null
)

/**
 * Device-Encrypted (DE) storage mirror readable inside Direct Boot processes (:alarm)
 * BEFORE the user unlocks Credential-Encrypted (CE) storage. Never touches Room.
 */
class AlarmScheduleShadowStore(context: Context) {
    private val deContext: Context = context.applicationContext.createDeviceProtectedStorageContext()
    private val prefs by lazy {
        deContext.getSharedPreferences(DE_PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val json = Json { ignoreUnknownKeys = true }

    fun saveUpcomingSnapshots(snapshots: List<DirectBootAlarmSnapshot>) {
        prefs.edit()
            .putString(KEY_SNAPSHOTS, json.encodeToString(snapshots))
            .putLong(KEY_LAST_SYNC_MS, System.currentTimeMillis())
            .apply()
    }

    fun readUpcomingSnapshots(): List<DirectBootAlarmSnapshot> {
        val raw = prefs.getString(KEY_SNAPSHOTS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<DirectBootAlarmSnapshot>>(raw) }
            .getOrDefault(emptyList())
    }

    private companion object {
        const val DE_PREFS_NAME = "focus_alarm_schedule_shadow_de"
        const val KEY_SNAPSHOTS = "upcoming_alarm_snapshots"
        const val KEY_LAST_SYNC_MS = "last_sync_ms"
    }
}
