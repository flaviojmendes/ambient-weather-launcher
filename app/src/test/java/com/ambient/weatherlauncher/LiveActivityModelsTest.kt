package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.CalendarEventItem
import com.ambient.weatherlauncher.data.model.DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB
import com.ambient.weatherlauncher.data.model.DashboardNotification
import com.ambient.weatherlauncher.data.model.LiveActivityKind
import com.ambient.weatherlauncher.data.model.LiveMediaSessionState
import com.ambient.weatherlauncher.data.model.NotificationAppCategory
import com.ambient.weatherlauncher.data.model.extractLiveActivities
import com.ambient.weatherlauncher.data.model.extractVibrantColorArgb
import com.ambient.weatherlauncher.data.model.formatMediaTimeMs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveActivityModelsTest {

    private val now = 1_730_000_000_000L

    private fun notif(
        key: String,
        pkg: String,
        appName: String,
        title: String,
        text: String,
        category: NotificationAppCategory = NotificationAppCategory.OTHER
    ) = DashboardNotification(
        key = key,
        packageName = pkg,
        appName = appName,
        category = category,
        title = title,
        text = text,
        postTimeMillis = now - 5_000L,
        contentIntent = null,
        isClearable = false,
        priorityRank = 5
    )

    private fun meeting(
        id: Long,
        title: String,
        startOffsetMin: Long,
        endOffsetMin: Long,
        allDay: Boolean = false,
        location: String = ""
    ) = CalendarEventItem(
        id = id,
        calendarId = 1L,
        calendarDisplayName = "Work",
        calendarColor = 0xFF38BDF8L,
        title = title,
        startMillis = now + startOffsetMin * 60_000L,
        endMillis = now + endOffsetMin * 60_000L,
        allDay = allDay,
        location = location
    )

    @Test
    fun extractLiveActivities_detectsPlayingAndPausedMediaSessions() {
        val playing = LiveMediaSessionState(
            packageName = "com.spotify.music",
            appLabel = "Spotify",
            title = "Midnight City",
            artist = "M83",
            isPlaying = true,
            durationMs = 240_000L,
            positionMs = 120_000L,
            accentColorArgb = 0xFFE11D48.toInt(),
            hasArtwork = true
        )

        val result = extractLiveActivities(
            notifications = emptyList(),
            calendarEvents = emptyList(),
            mediaSession = playing,
            nowMillis = now,
            pt = false
        )

        assertEquals(1, result.size)
        val item = result.first()
        assertEquals(LiveActivityKind.MEDIA_PLAYING, item.kind)
        assertEquals("Midnight City", item.title)
        assertEquals("M83", item.subtitle)
        assertEquals("2:00", item.badgeText)
        assertEquals(0.5f, item.progress!!, 0.01f)
        assertEquals(0xFFE11D48.toInt(), item.accentColorArgb)

        val pausedPt = playing.copy(isPlaying = false, durationMs = 0L, positionMs = 0L)
        val pausedResult = extractLiveActivities(
            notifications = emptyList(),
            calendarEvents = emptyList(),
            mediaSession = pausedPt,
            nowMillis = now,
            pt = true
        )
        assertEquals("Pausado", pausedResult.first().badgeText)
        assertTrue(result.first().priority > pausedResult.first().priority)
    }

    @Test
    fun extractLiveActivities_detectsTimersInEnglishAndPortuguese() {
        val enTimer = notif(
            key = "k_timer_en",
            pkg = "com.google.android.deskclock",
            appName = "Clock",
            title = "Pasta Timer",
            text = "04:18 remaining"
        )
        val ptTimer = notif(
            key = "k_timer_pt",
            pkg = "com.sec.android.app.clockpackage",
            appName = "Relógio",
            title = "Temporizador",
            text = "12:05 restante"
        )
        val staticAlarm = notif(
            key = "k_alarm",
            pkg = "com.google.android.deskclock",
            appName = "Clock",
            title = "Upcoming alarm",
            text = "07:00"
        )

        val items = extractLiveActivities(
            notifications = listOf(enTimer, ptTimer, staticAlarm),
            calendarEvents = emptyList(),
            mediaSession = null,
            nowMillis = now,
            pt = false
        )

        assertEquals(2, items.size)
        assertTrue(items.all { it.kind == LiveActivityKind.TIMER })
        assertEquals("04:18", items.first { it.notificationKey == "k_timer_en" }.badgeText)
        assertEquals("12:05", items.first { it.notificationKey == "k_timer_pt" }.badgeText)
    }

    @Test
    fun extractLiveActivities_detectsUberDeliverooIFoodAndDoorDashDeliveriesAndRides() {
        val uber = notif(
            key = "k_uber",
            pkg = "com.ubercab",
            appName = "Uber",
            title = "Your ride is arriving",
            text = "Carlos is 4 min away · Toyota Corolla"
        )
        val deliveroo = notif(
            key = "k_deliveroo",
            pkg = "com.deliveroo.orderapp",
            appName = "Deliveroo",
            title = "Order on the way",
            text = "Arriving in 11 min"
        )
        val ifood = notif(
            key = "k_ifood",
            pkg = "br.com.brainweb.ifood",
            appName = "iFood",
            title = "Pedido saiu para entrega",
            text = "Entregador a caminho · 8 min"
        )
        val bolt = notif(
            key = "k_bolt",
            pkg = "ee.mtakso.client",
            appName = "Bolt",
            title = "Driver approaching",
            text = "2 min"
        )
        val promo = notif(
            key = "k_promo",
            pkg = "com.ubercab",
            appName = "Uber",
            title = "Save 30% this weekend",
            text = "Unlock exclusive member deals"
        )

        val items = extractLiveActivities(
            notifications = listOf(uber, deliveroo, ifood, bolt, promo),
            calendarEvents = emptyList(),
            mediaSession = null,
            nowMillis = now,
            pt = false
        )

        assertEquals(4, items.size)
        assertTrue(items.all { it.kind == LiveActivityKind.DELIVERY_RIDE })
        assertEquals("4 min", items.first { it.notificationKey == "k_uber" }.badgeText)
        assertEquals("11 min", items.first { it.notificationKey == "k_deliveroo" }.badgeText)
        assertEquals("8 min", items.first { it.notificationKey == "k_ifood" }.badgeText)
        assertEquals("2 min", items.first { it.notificationKey == "k_bolt" }.badgeText)
        assertNotNull(items.first { it.notificationKey == "k_deliveroo" }.progress)
    }

    @Test
    fun extractLiveActivities_detectsMapsAndWazeNavigationButIgnoresReviewPrompts() {
        val maps = notif(
            key = "k_maps",
            pkg = "com.google.android.apps.maps",
            appName = "Maps",
            title = "Turn right onto Av. Paulista",
            text = "14 min · 5.2 km · ETA 18:45"
        )
        val waze = notif(
            key = "k_waze",
            pkg = "com.waze",
            appName = "Waze",
            title = "Navigating to Airport",
            text = "25 min"
        )
        val reviewPrompt = notif(
            key = "k_maps_review",
            pkg = "com.google.android.apps.maps",
            appName = "Maps",
            title = "Rate Cafe Central",
            text = "Share your review with others"
        )

        val items = extractLiveActivities(
            notifications = listOf(maps, waze, reviewPrompt),
            calendarEvents = emptyList(),
            mediaSession = null,
            nowMillis = now,
            pt = false
        )

        assertEquals(2, items.size)
        assertTrue(items.all { it.kind == LiveActivityKind.NAVIGATION })
        assertEquals("14 min", items.first { it.notificationKey == "k_maps" }.badgeText)
        assertEquals("25 min", items.first { it.notificationKey == "k_waze" }.badgeText)
    }

    @Test
    fun extractLiveActivities_detectsOngoingCallAndIgnoresMissedCall() {
        val activeCall = notif(
            key = "k_call",
            pkg = "com.google.android.dialer",
            appName = "Phone",
            title = "Alex Rivera",
            text = "Ongoing call · 06:42"
        )
        val missedCall = notif(
            key = "k_missed",
            pkg = "com.google.android.dialer",
            appName = "Phone",
            title = "Missed call",
            text = "Alex Rivera"
        )

        val items = extractLiveActivities(
            notifications = listOf(activeCall, missedCall),
            calendarEvents = emptyList(),
            mediaSession = null,
            nowMillis = now,
            pt = false
        )

        assertEquals(1, items.size)
        assertEquals(LiveActivityKind.ONGOING_CALL, items.first().kind)
        assertEquals("06:42", items.first().badgeText)
    }

    @Test
    fun extractLiveActivities_detectsOngoingAndStartingSoonMeetingsOnly() {
        val ongoingMeeting = meeting(
            id = 10L,
            title = "Design Review",
            startOffsetMin = -15,
            endOffsetMin = 45,
            location = "Meet"
        )
        val startingSoon = meeting(
            id = 11L,
            title = "1:1 Sync",
            startOffsetMin = 10,
            endOffsetMin = 40
        )
        val tooFar = meeting(
            id = 12L,
            title = "Evening Dinner",
            startOffsetMin = 30,
            endOffsetMin = 90
        )
        val allDay = meeting(
            id = 13L,
            title = "Holiday",
            startOffsetMin = -60,
            endOffsetMin = 1440,
            allDay = true
        )
        val past = meeting(
            id = 14L,
            title = "Morning Standup",
            startOffsetMin = -90,
            endOffsetMin = -60
        )

        val itemsEn = extractLiveActivities(
            notifications = emptyList(),
            calendarEvents = listOf(ongoingMeeting, startingSoon, tooFar, allDay, past),
            mediaSession = null,
            nowMillis = now,
            pt = false
        )

        assertEquals(2, itemsEn.size)
        assertEquals(10L, itemsEn[0].calendarEventId)
        assertEquals("45m left", itemsEn[0].badgeText)
        assertEquals(0.25f, itemsEn[0].progress!!, 0.02f)
        assertEquals("Meet", itemsEn[0].subtitle)

        assertEquals(11L, itemsEn[1].calendarEventId)
        assertEquals("In 10m", itemsEn[1].badgeText)
        assertNull(itemsEn[1].progress)

        val itemsPt = extractLiveActivities(
            notifications = emptyList(),
            calendarEvents = listOf(ongoingMeeting, startingSoon),
            mediaSession = null,
            nowMillis = now,
            pt = true
        )
        assertEquals("45m rest.", itemsPt[0].badgeText)
        assertEquals("Em 10m", itemsPt[1].badgeText)
    }

    @Test
    fun extractLiveActivities_sortsByPriorityOrder() {
        val call = notif("c", "com.android.dialer", "Phone", "Mom", "Ongoing call 01:20")
        val timer = notif("t", "com.google.android.deskclock", "Clock", "Timer", "03:00 remaining")
        val nav = notif("n", "com.google.android.apps.maps", "Maps", "Head north", "9 min · 3.1 km")
        val ride = notif("r", "com.ubercab", "Uber", "UberX arriving", "3 min away")
        val media = LiveMediaSessionState(
            packageName = "com.spotify.music",
            appLabel = "Spotify",
            title = "Blinding Lights",
            artist = "The Weeknd",
            isPlaying = true,
            durationMs = 200_000L,
            positionMs = 40_000L,
            accentColorArgb = 0xFFEF4444.toInt()
        )
        val ongoing = meeting(1L, "Sprint Demo", -10, 20)
        val soon = meeting(2L, "Retro", 8, 38)

        val sorted = extractLiveActivities(
            notifications = listOf(ride, nav, timer, call),
            calendarEvents = listOf(soon, ongoing),
            mediaSession = media,
            nowMillis = now,
            pt = false
        )

        assertEquals(
            listOf(
                LiveActivityKind.ONGOING_CALL,
                LiveActivityKind.TIMER,
                LiveActivityKind.NAVIGATION,
                LiveActivityKind.DELIVERY_RIDE,
                LiveActivityKind.MEDIA_PLAYING,
                LiveActivityKind.ONGOING_MEETING,
                LiveActivityKind.ONGOING_MEETING
            ),
            sorted.map { it.kind }
        )
        assertEquals(1L, sorted[5].calendarEventId)
        assertEquals(2L, sorted[6].calendarEventId)
    }

    @Test
    fun extractVibrantColorArgb_extractsDominantVibrantAccentAndHandlesFallbacks() {
        assertEquals(DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB, extractVibrantColorArgb(IntArray(0)))

        // Pure grayscale / black / white returns fallback
        val grayscale = IntArray(64) { i ->
            val v = (i * 4).coerceAtMost(255)
            (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        assertEquals(DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB, extractVibrantColorArgb(grayscale))

        // 85% pure black background + 15% vibrant crimson album art -> must pick red-dominant vibrant accent!
        val darkWithCrimson = IntArray(100) { i ->
            if (i < 85) 0xFF0A0A0A.toInt() else 0xFFE11D48.toInt()
        }
        val crimsonResult = extractVibrantColorArgb(darkWithCrimson)
        val r = (crimsonResult ushr 16) and 0xFF
        val g = (crimsonResult ushr 8) and 0xFF
        val b = crimsonResult and 0xFF
        assertEquals(0xFF, (crimsonResult ushr 24) and 0xFF)
        assertTrue("Expected red channel ($r) to dominate green ($g) and blue ($b)", r > g + 60 && r > b + 40)

        // Vibrant emerald pixels -> green dominates
        val emerald = IntArray(32) { 0xFF10B981.toInt() }
        val emeraldResult = extractVibrantColorArgb(emerald)
        val er = (emeraldResult ushr 16) and 0xFF
        val eg = (emeraldResult ushr 8) and 0xFF
        val eb = emeraldResult and 0xFF
        assertTrue("Expected green channel ($eg) to dominate red ($er)", eg > er + 50 && eg > eb)

        // Transparent vibrant pixels are ignored -> returns fallback
        val transparent = IntArray(20) { 0x20FF0000 }
        assertEquals(DEFAULT_LIVE_ACTIVITY_ACCENT_ARGB, extractVibrantColorArgb(transparent))
    }

    @Test
    fun formatMediaTimeMs_formatsMinutesAndHoursCleanly() {
        assertEquals("0:00", formatMediaTimeMs(0L))
        assertEquals("0:09", formatMediaTimeMs(9_000L))
        assertEquals("3:45", formatMediaTimeMs(225_000L))
        assertEquals("1:02:05", formatMediaTimeMs(3_725_000L))
        assertEquals("0:00", formatMediaTimeMs(-5_000L))
    }
}
