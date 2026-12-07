package com.ambient.weatherlauncher.data.repository

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.ambient.weatherlauncher.data.model.CalendarAccountSummary
import com.ambient.weatherlauncher.data.model.CalendarEventItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

data class CalendarSyncPayload(
    val calendars: List<CalendarAccountSummary>,
    val events: List<CalendarEventItem>
)

class CalendarRepository(private val context: Context) {

    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun loadCalendarData(nowMillis: Long = System.currentTimeMillis()): Result<CalendarSyncPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!hasCalendarPermission()) {
                    return@runCatching CalendarSyncPayload(
                        calendars = emptyList(),
                        events = emptyList()
                    )
                }

                val zone = ZoneId.systemDefault()
                val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
                val windowStart = today.minusDays(65).atStartOfDay(zone).toInstant().toEpochMilli()
                val windowEnd = today.plusDays(120).atStartOfDay(zone).toInstant().toEpochMilli()

                val calendars = queryCalendars()
                val calMap = calendars.associateBy { it.calendarId }
                val events = queryInstances(
                    windowStartMillis = windowStart,
                    windowEndMillis = windowEnd,
                    calendarsById = calMap
                )

                CalendarSyncPayload(
                    calendars = calendars,
                    events = events
                )
            }
        }

    private fun queryCalendars(): List<CalendarAccountSummary> {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.VISIBLE
        )
        val result = ArrayList<CalendarAccountSummary>()
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            null,
            null,
            "${CalendarContract.Calendars.CALENDAR_DISPLAY_NAME} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(CalendarContract.Calendars._ID)
            val nameIdx = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
            val accIdx = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_NAME)
            val colorIdx = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_COLOR)
            val visIdx = cursor.getColumnIndex(CalendarContract.Calendars.VISIBLE)

            while (cursor.moveToNext()) {
                val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                val acc = if (accIdx >= 0) cursor.getString(accIdx).orEmpty() else ""
                val rawColor = if (colorIdx >= 0) cursor.getInt(colorIdx) else 0
                val visible = if (visIdx >= 0) cursor.getInt(visIdx) == 1 else true
                val normalizedColor = normalizeCalendarColor(rawColor)

                result.add(
                    CalendarAccountSummary(
                        calendarId = id,
                        displayName = name.ifBlank { acc.ifBlank { "Calendar" } },
                        accountName = acc,
                        color = normalizedColor,
                        visible = visible
                    )
                )
            }
        }
        return result
    }

    private fun queryInstances(
        windowStartMillis: Long,
        windowEndMillis: Long,
        calendarsById: Map<Long, CalendarAccountSummary>
    ): List<CalendarEventItem> {
        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, windowStartMillis)
        ContentUris.appendId(uriBuilder, windowEndMillis)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.ORGANIZER,
            CalendarContract.Instances.AVAILABILITY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.VISIBLE
        )

        val result = ArrayList<CalendarEventItem>()
        context.contentResolver.query(
            uriBuilder.build(),
            projection,
            null,
            null,
            "${CalendarContract.Instances.BEGIN} ASC, ${CalendarContract.Instances.ALL_DAY} DESC"
        )?.use { cursor ->
            val eventIdIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
            val calIdIdx = cursor.getColumnIndex(CalendarContract.Instances.CALENDAR_ID)
            val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
            val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
            val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
            val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
            val locIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
            val descIdx = cursor.getColumnIndex(CalendarContract.Instances.DESCRIPTION)
            val orgIdx = cursor.getColumnIndex(CalendarContract.Instances.ORGANIZER)
            val availIdx = cursor.getColumnIndex(CalendarContract.Instances.AVAILABILITY)
            val dispColorIdx = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)
            val visIdx = cursor.getColumnIndex(CalendarContract.Instances.VISIBLE)

            val maxEvents = 600
            while (cursor.moveToNext() && result.size < maxEvents) {
                val visible = if (visIdx >= 0) cursor.getInt(visIdx) == 1 else true
                if (!visible) continue

                val eventId = if (eventIdIdx >= 0) cursor.getLong(eventIdIdx) else continue
                val calId = if (calIdIdx >= 0) cursor.getLong(calIdIdx) else 0L
                val cal = calendarsById[calId]
                val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else continue
                val rawEnd = if (endIdx >= 0) cursor.getLong(endIdx) else begin + 3_600_000L
                val end = rawEnd.coerceAtLeast(begin)
                val allDay = if (allDayIdx >= 0) cursor.getInt(allDayIdx) == 1 else false
                val title = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty().trim() else ""
                val loc = if (locIdx >= 0) cursor.getString(locIdx).orEmpty().trim() else ""
                val desc = if (descIdx >= 0) cursor.getString(descIdx).orEmpty().trim() else ""
                val org = if (orgIdx >= 0) cursor.getString(orgIdx).orEmpty().trim() else ""
                val avail = if (availIdx >= 0) cursor.getInt(availIdx) else CalendarContract.Events.AVAILABILITY_BUSY
                val dispColor = if (dispColorIdx >= 0) cursor.getInt(dispColorIdx) else 0
                val resolvedColor = if (dispColor != 0) {
                    normalizeCalendarColor(dispColor)
                } else {
                    cal?.color ?: 0xFF38BDF8L
                }

                result.add(
                    CalendarEventItem(
                        id = eventId,
                        calendarId = calId,
                        calendarDisplayName = cal?.displayName ?: "Calendar",
                        accountName = cal?.accountName ?: "",
                        calendarColor = resolvedColor,
                        title = title.ifBlank { "(Untitled event)" },
                        startMillis = begin,
                        endMillis = end,
                        allDay = allDay,
                        location = loc,
                        description = desc,
                        organizer = org,
                        isBusy = avail != CalendarContract.Events.AVAILABILITY_FREE
                    )
                )
            }
        }
        return result
    }

    private fun normalizeCalendarColor(rawArgb: Int): Long {
        if (rawArgb == 0) return 0xFF38BDF8L
        val rgb = rawArgb.toLong() and 0x00FFFFFFL
        return 0xFF000000L or rgb
    }
}
