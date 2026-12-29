package com.focuslauncher.feature.agenda

import android.Manifest
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.focuslauncher.core.data.db.dao.BlockerControlDao
import com.focuslauncher.core.data.db.entity.CalendarSyncOutboxEntity
import com.focuslauncher.core.data.db.entity.TimeBlockEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Bidirectional CalendarContract & DAVx5 synchronization helper backed by non-cascading CalendarSyncOutbox.
 */
class CalendarSyncManager(
    private val context: Context,
    private val controlDao: BlockerControlDao
) {
    fun hasCalendarPermission(): Boolean {
        val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        val write = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED
        return read && write
    }

    suspend fun enqueueUpsert(block: TimeBlockEntity) = withContext(Dispatchers.IO) {
        controlDao.enqueueCalendarOutbox(
            CalendarSyncOutboxEntity(
                id = UUID.randomUUID().toString(),
                timeBlockId = block.id,
                operation = "UPSERT",
                extCalendarId = block.extCalendarId,
                extEventId = block.extEventId,
                payloadJson = """{"title":"${block.title.replace("\"", "'")}","start":${block.startEpochMs},"end":${block.endEpochMs},"tz":"${block.zoneId}"}""",
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun enqueueDelete(block: TimeBlockEntity) = withContext(Dispatchers.IO) {
        controlDao.enqueueCalendarOutbox(
            CalendarSyncOutboxEntity(
                id = UUID.randomUUID().toString(),
                timeBlockId = block.id,
                operation = "DELETE",
                extCalendarId = block.extCalendarId,
                extEventId = block.extEventId,
                payloadJson = """{"blockId":"${block.id}"}""",
                createdAtMs = System.currentTimeMillis()
            )
        )
    }

    /**
     * Pushes a TimeBlock directly into the primary writable Android calendar (Google Calendar / DAVx5)
     * when calendar permissions are granted.
     */
    suspend fun pushBlockToDeviceCalendar(block: TimeBlockEntity): Long? = withContext(Dispatchers.IO) {
        if (!hasCalendarPermission()) return@withContext null
        val calendarId = findPrimaryWritableCalendarId() ?: return@withContext null
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, "[Focus] ${block.title}")
            put(CalendarContract.Events.DESCRIPTION, "Créneau planifié via Focus Launcher (${block.timezonePolicy})")
            put(CalendarContract.Events.DTSTART, block.startEpochMs)
            put(CalendarContract.Events.DTEND, block.endEpochMs)
            put(CalendarContract.Events.EVENT_TIMEZONE, block.zoneId)
        }
        val uri = runCatching {
            context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
        }.getOrNull()
        runCatching {
            ContentResolver.requestSync(null, CalendarContract.AUTHORITY, Bundle.EMPTY)
        }
        uri?.lastPathSegment?.toLongOrNull()
    }

    private fun findPrimaryWritableCalendarId(): Long? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        )
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1 AND ${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR}"
        return runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
        }.getOrNull()
    }
}
