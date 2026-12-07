package com.ambient.weatherlauncher.data.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale
import kotlinx.serialization.Serializable

@Serializable
enum class CalendarVisualStyle(val labelPtBr: String, val labelEn: String) {
    NEXT_UP_FOCUS("Próximo · Foco", "Next Up"),
    AGENDA_LIST("Lista de Agenda", "Agenda Feed"),
    TODAY_TIMELINE("Linha do Tempo", "Day Timeline"),
    MONTH_GRID("Mês + Eventos", "Month Grid"),
    WEEK_STRIP_WEATHER("Semana + Clima", "Week + Weather");

    fun label(locale: Locale = Locale.getDefault()): String {
        val lang = locale.language.lowercase(Locale.ROOT)
        return if (lang == "pt") labelPtBr else labelEn
    }
}

data class CalendarEventItem(
    val id: Long,
    val calendarId: Long,
    val calendarDisplayName: String,
    val accountName: String = "",
    val calendarColor: Long = 0xFF38BDF8L,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean = false,
    val location: String = "",
    val description: String = "",
    val organizer: String = "",
    val isBusy: Boolean = true
) {
    val isMultiDaySpan: Boolean
        get() = !allDay && (endMillis - startMillis) >= 24L * 3_600_000L

    fun spansDate(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        return if (allDay) {
            val startDate = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate()
            val endInstantDate = Instant.ofEpochMilli((endMillis - 1L).coerceAtLeast(startMillis))
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
            !date.isBefore(startDate) && !date.isAfter(endInstantDate)
        } else {
            val dayStart = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val dayEnd = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            endMillis > dayStart && startMillis < dayEnd
        }
    }

    fun isHappeningNow(nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (allDay) {
            val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
            return spansDate(today, zoneId)
        }
        return nowMillis in startMillis until endMillis
    }

    fun isPast(nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        return if (allDay) {
            val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
            val endInclusive = Instant.ofEpochMilli((endMillis - 1L).coerceAtLeast(startMillis))
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
            endInclusive.isBefore(today)
        } else {
            endMillis <= nowMillis
        }
    }
}

data class CalendarAccountSummary(
    val calendarId: Long,
    val displayName: String,
    val accountName: String,
    val color: Long,
    val visible: Boolean = true
)

data class CalendarUiState(
    val hasPermission: Boolean = false,
    val isLoading: Boolean = false,
    val events: List<CalendarEventItem> = emptyList(),
    val calendars: List<CalendarAccountSummary> = emptyList(),
    val hiddenCalendarIds: Set<Long> = emptySet(),
    val lastSyncedMillis: Long? = null,
    val errorMessage: String? = null
) {
    val visibleEvents: List<CalendarEventItem>
        get() = if (hiddenCalendarIds.isEmpty()) {
            events
        } else {
            events.filterNot { it.calendarId in hiddenCalendarIds }
        }
}

data class CalendarMonthCell(
    val date: LocalDate,
    val inCurrentMonth: Boolean,
    val isToday: Boolean,
    val isSelected: Boolean,
    val eventCount: Int,
    val dotColors: List<Long>
)

sealed interface CalendarTimelineBlock {
    data class AllDayStrip(val events: List<CalendarEventItem>) : CalendarTimelineBlock
    data class EventEntry(
        val event: CalendarEventItem,
        val isOngoing: Boolean,
        val isPast: Boolean,
        val progressFraction: Float
    ) : CalendarTimelineBlock

    data class FreeGap(
        val startMillis: Long,
        val endMillis: Long,
        val durationMinutes: Int
    ) : CalendarTimelineBlock
}

data class NextEventFocusSnapshot(
    val primaryEvent: CalendarEventItem?,
    val isOngoing: Boolean,
    val progressFraction: Float,
    val minutesUntilOrRemaining: Int,
    val upcomingQueue: List<CalendarEventItem>
)

object CalendarLogic {

    fun orderedWeekDays(locale: Locale = Locale.getDefault()): List<DayOfWeek> {
        val first = WeekFields.of(locale).firstDayOfWeek
        return List(7) { offset -> first.plus(offset.toLong()) }
    }

    fun eventsForDate(
        events: List<CalendarEventItem>,
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<CalendarEventItem> {
        return events
            .filter { it.spansDate(date, zoneId) }
            .sortedWith(
                compareByDescending<CalendarEventItem> { it.allDay }
                    .thenBy { it.startMillis }
                    .thenBy { it.endMillis }
                    .thenBy { it.title }
            )
    }

    fun groupUpcomingAgendaByDate(
        events: List<CalendarEventItem>,
        nowMillis: Long,
        horizonDays: Int = 21,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<Pair<LocalDate, List<CalendarEventItem>>> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val result = ArrayList<Pair<LocalDate, List<CalendarEventItem>>>()
        for (offset in 0 until horizonDays.coerceAtLeast(1)) {
            val date = today.plusDays(offset.toLong())
            val dayEvents = eventsForDate(events, date, zoneId).let { list ->
                if (offset == 0) {
                    list.filter { it.allDay || it.endMillis > nowMillis }
                } else {
                    list
                }
            }
            if (dayEvents.isNotEmpty()) {
                result.add(date to dayEvents)
            }
        }
        return result
    }

    fun buildNextEventFocus(
        events: List<CalendarEventItem>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): NextEventFocusSnapshot {
        val relevant = events
            .filter { !it.isPast(nowMillis, zoneId) }
            .sortedWith(
                compareBy<CalendarEventItem> { it.allDay }
                    .thenBy { it.startMillis }
                    .thenBy { it.endMillis }
            )
        if (relevant.isEmpty()) {
            return NextEventFocusSnapshot(
                primaryEvent = null,
                isOngoing = false,
                progressFraction = 0f,
                minutesUntilOrRemaining = 0,
                upcomingQueue = emptyList()
            )
        }
        val activeShortTimed = relevant.firstOrNull {
            !it.allDay && !it.isMultiDaySpan && it.isHappeningNow(nowMillis, zoneId)
        }
        val nextShortTimed = relevant.firstOrNull {
            !it.allDay && !it.isMultiDaySpan && it.startMillis >= nowMillis
        }
        val activeAnyTimed = relevant.firstOrNull { !it.allDay && it.isHappeningNow(nowMillis, zoneId) }
        val nextAnyTimed = relevant.firstOrNull { !it.allDay && it.startMillis >= nowMillis }
        val primary = activeShortTimed ?: nextShortTimed ?: activeAnyTimed ?: nextAnyTimed ?: relevant.first()
        val remaining = relevant.filterNot { it.id == primary.id && it.startMillis == primary.startMillis }

        val isOngoing = primary.isHappeningNow(nowMillis, zoneId)
        val (progress, deltaMin) = if (primary.allDay) {
            val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
            val startDate = Instant.ofEpochMilli(primary.startMillis).atZone(ZoneOffset.UTC).toLocalDate()
            val mins = if (startDate.isAfter(today)) {
                ChronoUnit.DAYS.between(today, startDate).toInt() * 1440
            } else {
                0
            }
            (if (isOngoing) 0.5f else 0f) to mins
        } else if (isOngoing) {
            val duration = (primary.endMillis - primary.startMillis).coerceAtLeast(60_000L).toFloat()
            val elapsed = (nowMillis - primary.startMillis).coerceIn(0L, duration.toLong()).toFloat()
            val leftMin = ((primary.endMillis - nowMillis) / 60_000L).toInt().coerceAtLeast(1)
            (elapsed / duration).coerceIn(0f, 1f) to leftMin
        } else {
            val untilMin = ((primary.startMillis - nowMillis) / 60_000L).toInt().coerceAtLeast(0)
            0f to untilMin
        }

        return NextEventFocusSnapshot(
            primaryEvent = primary,
            isOngoing = isOngoing,
            progressFraction = progress,
            minutesUntilOrRemaining = deltaMin,
            upcomingQueue = remaining.take(4)
        )
    }

    fun buildTodayTimeline(
        events: List<CalendarEventItem>,
        date: LocalDate,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<CalendarTimelineBlock> {
        val dayEvents = eventsForDate(events, date, zoneId)
        if (dayEvents.isEmpty()) return emptyList()

        val allDayOrSpan = dayEvents.filter { it.allDay || it.isMultiDaySpan }
        val timed = dayEvents.filter { !it.allDay && !it.isMultiDaySpan }
        val blocks = ArrayList<CalendarTimelineBlock>()
        if (allDayOrSpan.isNotEmpty()) {
            blocks.add(CalendarTimelineBlock.AllDayStrip(allDayOrSpan))
        }

        var prevEndMillis: Long? = null
        timed.forEach { ev ->
            if (prevEndMillis != null && ev.startMillis - prevEndMillis!! >= 30 * 60_000L) {
                val gapMin = ((ev.startMillis - prevEndMillis!!) / 60_000L).toInt()
                blocks.add(
                    CalendarTimelineBlock.FreeGap(
                        startMillis = prevEndMillis!!,
                        endMillis = ev.startMillis,
                        durationMinutes = gapMin
                    )
                )
            }
            val ongoing = nowMillis in ev.startMillis until ev.endMillis
            val past = ev.endMillis <= nowMillis
            val progress = if (ongoing) {
                val dur = (ev.endMillis - ev.startMillis).coerceAtLeast(60_000L).toFloat()
                ((nowMillis - ev.startMillis) / dur).coerceIn(0f, 1f)
            } else if (past) {
                1f
            } else {
                0f
            }
            blocks.add(
                CalendarTimelineBlock.EventEntry(
                    event = ev,
                    isOngoing = ongoing,
                    isPast = past,
                    progressFraction = progress
                )
            )
            prevEndMillis = maxOf(prevEndMillis ?: ev.endMillis, ev.endMillis)
        }
        return blocks
    }

    fun buildMonthGridCells(
        month: YearMonth,
        selectedDate: LocalDate,
        today: LocalDate,
        events: List<CalendarEventItem>,
        locale: Locale = Locale.getDefault(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<CalendarMonthCell> {
        val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
        val firstOfMonth = month.atDay(1)
        val leadingEmpty = ((firstOfMonth.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
        val gridStart = firstOfMonth.minusDays(leadingEmpty.toLong())

        return List(42) { idx ->
            val date = gridStart.plusDays(idx.toLong())
            val dayEvents = eventsForDate(events, date, zoneId)
            CalendarMonthCell(
                date = date,
                inCurrentMonth = date.month == month.month && date.year == month.year,
                isToday = date == today,
                isSelected = date == selectedDate,
                eventCount = dayEvents.size,
                dotColors = dayEvents.map { it.calendarColor }.distinct().take(3)
            )
        }
    }

    fun formatDurationMinutes(minutes: Int, pt: Boolean): String {
        val safe = minutes.coerceAtLeast(0)
        val days = safe / 1440
        val hrs = (safe % 1440) / 60
        val mins = safe % 60
        return when {
            days > 0 -> if (pt) "${days}d" else "${days}d"
            hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
            hrs > 0 -> "${hrs}h"
            else -> if (pt && mins == 0) "Agora" else "${mins}m"
        }
    }

    fun formatEventTimeRange(
        event: CalendarEventItem,
        use24HourClock: Boolean,
        pt: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        if (event.allDay) {
            return if (pt) "Dia todo" else "All day"
        }
        val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
        val startZdt = Instant.ofEpochMilli(event.startMillis).atZone(zoneId)
        val endZdt = Instant.ofEpochMilli(event.endMillis).atZone(zoneId)
        if (startZdt.toLocalDate() != endZdt.toLocalDate()) {
            val dateFmt = DateTimeFormatter.ofPattern("d MMM", locale)
            return if (event.isMultiDaySpan) {
                "${startZdt.format(dateFmt)} – ${endZdt.format(dateFmt)}"
            } else {
                val timeFmt = DateTimeFormatter.ofPattern(pattern, locale)
                "${startZdt.format(dateFmt)} ${startZdt.format(timeFmt)} – ${endZdt.format(dateFmt)} ${endZdt.format(timeFmt)}"
            }
        }
        val fmt = DateTimeFormatter.ofPattern(pattern, locale)
        val start = startZdt.format(fmt)
        if (event.endMillis <= event.startMillis) {
            return start
        }
        val end = endZdt.format(fmt)
        return "$start – $end"
    }

    fun formatEventStartShort(
        event: CalendarEventItem,
        use24HourClock: Boolean,
        pt: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        if (event.allDay) return if (pt) "Dia todo" else "All day"
        val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
        val fmt = DateTimeFormatter.ofPattern(pattern, locale)
        return Instant.ofEpochMilli(event.startMillis).atZone(zoneId).format(fmt)
    }

    fun formatRelativeDayLabel(
        date: LocalDate,
        today: LocalDate,
        pt: Boolean,
        locale: Locale = Locale.getDefault()
    ): String {
        return when (date) {
            today -> if (pt) "Hoje" else "Today"
            today.plusDays(1) -> if (pt) "Amanhã" else "Tomorrow"
            today.minusDays(1) -> if (pt) "Ontem" else "Yesterday"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
        }
    }
}
