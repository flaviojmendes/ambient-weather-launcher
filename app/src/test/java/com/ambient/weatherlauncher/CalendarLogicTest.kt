package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.CalendarEventItem
import com.ambient.weatherlauncher.data.model.CalendarLogic
import com.ambient.weatherlauncher.data.model.CalendarTimelineBlock
import com.ambient.weatherlauncher.data.model.CalendarVisualStyle
import com.ambient.weatherlauncher.data.model.WeatherWidgetDefaults
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

class CalendarLogicTest {

    @Test
    fun allDayEventUsesUtcDateWithoutTimezoneDrift() {
        val nyZone = ZoneId.of("America/New_York")
        val targetDate = LocalDate.of(2026, 11, 20)
        val startUtc = targetDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val endUtc = targetDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val allDayEvent = CalendarEventItem(
            id = 1L,
            calendarId = 10L,
            calendarDisplayName = "Holidays",
            title = "Conference Day",
            startMillis = startUtc,
            endMillis = endUtc,
            allDay = true
        )

        assertTrue(allDayEvent.spansDate(LocalDate.of(2026, 11, 20), nyZone))
        assertFalse(allDayEvent.spansDate(LocalDate.of(2026, 11, 19), nyZone))
        assertFalse(allDayEvent.spansDate(LocalDate.of(2026, 11, 21), nyZone))

        val eveningNyMs = LocalDateTime.of(2026, 11, 20, 22, 0).atZone(nyZone).toInstant().toEpochMilli()
        assertFalse(allDayEvent.isPast(eveningNyMs, nyZone))
        assertTrue(allDayEvent.isHappeningNow(eveningNyMs, nyZone))
    }

    @Test
    fun buildNextEventFocusPrioritizesOngoingAndComputesCountdown() {
        val zone = ZoneId.of("Europe/Dublin")
        val baseDate = LocalDate.of(2026, 11, 20)
        val nowMs = LocalDateTime.of(2026, 11, 20, 10, 15).atZone(zone).toInstant().toEpochMilli()

        val pastEv = timedEvent(1L, baseDate, 8, 0, 9, 0, zone, "Morning Sync")
        val ongoingEv = timedEvent(2L, baseDate, 10, 0, 11, 0, zone, "Design Review")
        val nextEv = timedEvent(3L, baseDate, 12, 0, 13, 0, zone, "Lunch")

        val ongoingFocus = CalendarLogic.buildNextEventFocus(listOf(pastEv, ongoingEv, nextEv), nowMs, zone)
        assertNotNull(ongoingFocus.primaryEvent)
        assertEquals("Design Review", ongoingFocus.primaryEvent?.title)
        assertTrue(ongoingFocus.isOngoing)
        assertEquals(45, ongoingFocus.minutesUntilOrRemaining)
        assertTrue(ongoingFocus.progressFraction in 0.24f..0.26f)
        assertEquals(listOf("Lunch"), ongoingFocus.upcomingQueue.map { it.title })

        val morningMs = LocalDateTime.of(2026, 11, 20, 9, 40).atZone(zone).toInstant().toEpochMilli()
        val upcomingFocus = CalendarLogic.buildNextEventFocus(listOf(pastEv, ongoingEv, nextEv), morningMs, zone)
        assertFalse(upcomingFocus.isOngoing)
        assertEquals("Design Review", upcomingFocus.primaryEvent?.title)
        assertEquals(20, upcomingFocus.minutesUntilOrRemaining)

        val nightMs = LocalDateTime.of(2026, 11, 20, 22, 0).atZone(zone).toInstant().toEpochMilli()
        val emptyFocus = CalendarLogic.buildNextEventFocus(listOf(pastEv, ongoingEv, nextEv), nightMs, zone)
        assertNull(emptyFocus.primaryEvent)
    }

    @Test
    fun buildTodayTimelineDetectsFreeGapsAndAllDayStrip() {
        val zone = ZoneId.of("Europe/Dublin")
        val today = LocalDate.of(2026, 11, 20)
        val nowMs = LocalDateTime.of(2026, 11, 20, 10, 30).atZone(zone).toInstant().toEpochMilli()

        val allDay = CalendarEventItem(
            id = 100L,
            calendarId = 1L,
            calendarDisplayName = "Personal",
            title = "Release Freeze",
            startMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            endMillis = today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            allDay = true
        )
        val e1 = timedEvent(101L, today, 9, 0, 10, 0, zone, "Standup")
        // 15m gap -> ignored (< 30m)
        val e2 = timedEvent(102L, today, 10, 15, 11, 0, zone, "Deep Work")
        // 90m gap -> included
        val e3 = timedEvent(103L, today, 12, 30, 13, 30, zone, "Lunch")

        val timeline = CalendarLogic.buildTodayTimeline(listOf(e3, allDay, e1, e2), today, nowMs, zone)
        assertEquals(5, timeline.size)
        assertTrue(timeline[0] is CalendarTimelineBlock.AllDayStrip)
        val block1 = timeline[1] as CalendarTimelineBlock.EventEntry
        assertTrue(block1.isPast)
        val block2 = timeline[2] as CalendarTimelineBlock.EventEntry
        assertTrue(block2.isOngoing)
        val gap = timeline[3] as CalendarTimelineBlock.FreeGap
        assertEquals(90, gap.durationMinutes)
        val block3 = timeline[4] as CalendarTimelineBlock.EventEntry
        assertFalse(block3.isOngoing)
        assertFalse(block3.isPast)
    }

    @Test
    fun buildMonthGridRespectsLocaleWeekStartAndCapsDotColors() {
        val zone = ZoneId.of("Europe/Dublin")
        val month = YearMonth.of(2026, 11) // Nov 1 2026 is Sunday
        val today = LocalDate.of(2026, 11, 20)

        val multiCalEvents = listOf(
            timedEvent(1L, today, 9, 0, 10, 0, zone, "Work", calColor = 0xFF112233L),
            timedEvent(2L, today, 11, 0, 12, 0, zone, "Work 2", calColor = 0xFF112233L),
            timedEvent(3L, today, 13, 0, 14, 0, zone, "Health", calColor = 0xFF445566L),
            timedEvent(4L, today, 15, 0, 16, 0, zone, "Family", calColor = 0xFF778899L),
            timedEvent(5L, today, 17, 0, 18, 0, zone, "Social", calColor = 0xFFAABBCCL)
        )

        val ukCells = CalendarLogic.buildMonthGridCells(
            month = month,
            selectedDate = today,
            today = today,
            events = multiCalEvents,
            locale = Locale.UK,
            zoneId = zone
        )
        assertEquals(42, ukCells.size)
        // Week starts Monday in UK -> Oct 26 is first cell before Sun Nov 1
        assertEquals(DayOfWeek.MONDAY, ukCells.first().date.dayOfWeek)
        assertEquals(LocalDate.of(2026, 10, 26), ukCells.first().date)

        val usCells = CalendarLogic.buildMonthGridCells(
            month = month,
            selectedDate = today,
            today = today,
            events = multiCalEvents,
            locale = Locale.US,
            zoneId = zone
        )
        // Week starts Sunday in US -> Nov 1 is cell 0
        assertEquals(DayOfWeek.SUNDAY, usCells.first().date.dayOfWeek)
        assertEquals(LocalDate.of(2026, 11, 1), usCells.first().date)

        val todayCell = ukCells.first { it.date == today }
        assertTrue(todayCell.isToday)
        assertTrue(todayCell.isSelected)
        assertEquals(5, todayCell.eventCount)
        assertEquals(3, todayCell.dotColors.size)
    }

    @Test
    fun calendarWidgetKindAndVariationsMergeCleanly() {
        val merged = WeatherWidgetDefaults.normalizeAndMerge(
            listOf(
                WeatherWidgetKind.CALENDAR.toDefaultConfig().copy(
                    enabled = true,
                    calendarVisualStyle = CalendarVisualStyle.WEEK_STRIP_WEATHER
                )
            )
        )
        val cal = merged.first { it.kind == WeatherWidgetKind.CALENDAR }
        assertTrue(cal.enabled)
        assertEquals(CalendarVisualStyle.WEEK_STRIP_WEATHER, cal.calendarVisualStyle)
        assertEquals(5, CalendarVisualStyle.entries.size)
    }

    @Test
    fun multiDaySpanFormatsDateSpanAndYieldsNextUpToShortMeeting() {
        val zone = ZoneId.of("Europe/Dublin")
        val nowMs = LocalDateTime.of(2026, 11, 20, 10, 30).atZone(zone).toInstant().toEpochMilli()

        val multiDaySpan = CalendarEventItem(
            id = 50L,
            calendarId = 1L,
            calendarDisplayName = "School",
            title = "Term Registration",
            startMillis = LocalDateTime.of(2026, 11, 12, 13, 10).atZone(zone).toInstant().toEpochMilli(),
            endMillis = LocalDateTime.of(2027, 2, 12, 13, 10).atZone(zone).toInstant().toEpochMilli(),
            allDay = false
        )
        val meeting = timedEvent(51L, LocalDate.of(2026, 11, 21), 10, 0, 11, 0, zone, "HoopSkool")

        val rangeText = CalendarLogic.formatEventTimeRange(multiDaySpan, use24HourClock = true, pt = false, zoneId = zone, locale = Locale.UK)
        assertFalse(rangeText.contains("13:10 – 13:10"))
        assertTrue(rangeText.contains("12 Nov") && rangeText.contains("12 Feb"))

        val focus = CalendarLogic.buildNextEventFocus(listOf(multiDaySpan, meeting), nowMs, zone)
        assertEquals("HoopSkool", focus.primaryEvent?.title)
    }

    private fun timedEvent(
        id: Long,
        date: LocalDate,
        startHour: Int,
        startMin: Int,
        endHour: Int,
        endMin: Int,
        zone: ZoneId,
        title: String,
        calColor: Long = 0xFF38BDF8L
    ): CalendarEventItem {
        val start = date.atTime(startHour, startMin).atZone(zone).toInstant().toEpochMilli()
        val end = date.atTime(endHour, endMin).atZone(zone).toInstant().toEpochMilli()
        return CalendarEventItem(
            id = id,
            calendarId = id,
            calendarDisplayName = "Cal $id",
            calendarColor = calColor,
            title = title,
            startMillis = start,
            endMillis = end,
            allDay = false
        )
    }
}
