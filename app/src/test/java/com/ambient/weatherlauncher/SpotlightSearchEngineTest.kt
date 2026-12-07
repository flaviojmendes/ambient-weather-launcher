package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.AppCategory
import com.ambient.weatherlauncher.data.model.CalendarEventItem
import com.ambient.weatherlauncher.data.model.DownloadFileKind
import com.ambient.weatherlauncher.data.model.GmailMessageItem
import com.ambient.weatherlauncher.data.model.GmailSyncSource
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.RecentDownloadItem
import com.ambient.weatherlauncher.data.model.SpotlightActionPayload
import com.ambient.weatherlauncher.data.model.SpotlightResult
import com.ambient.weatherlauncher.data.model.evaluateSpotlightQuery
import com.ambient.weatherlauncher.data.repository.ClipboardHistoryMonitor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class SpotlightSearchEngineTest {

    private val testZone = ZoneId.of("America/Sao_Paulo")
    // Friday, Nov 20, 2026 at 10:00 AM
    private val nowMillis = LocalDateTime.of(2026, 11, 20, 10, 0)
        .atZone(testZone)
        .toInstant()
        .toEpochMilli()

    private val sampleApps = listOf(
        LaunchableApp(
            packageName = "com.whatsapp",
            activityName = ".Main",
            label = "WhatsApp",
            icon = null,
            category = AppCategory.COMMUNICATION
        ),
        LaunchableApp(
            packageName = "com.google.android.apps.maps",
            activityName = ".MapsActivity",
            label = "Google Maps",
            icon = null,
            category = AppCategory.INTERNET
        ),
        LaunchableApp(
            packageName = "com.spotify.music",
            activityName = ".MainActivity",
            label = "Spotify",
            icon = null,
            category = AppCategory.MEDIA
        ),
        LaunchableApp(
            packageName = "com.android.settings",
            activityName = ".Settings",
            label = "Configurações",
            icon = null,
            category = AppCategory.SYSTEM
        )
    )

    private val sampleEvents = listOf(
        CalendarEventItem(
            id = 101L,
            calendarId = 1L,
            calendarDisplayName = "Work",
            title = "Design Sprint Review",
            startMillis = nowMillis + 2 * 3_600_000L,
            endMillis = nowMillis + 3 * 3_600_000L,
            location = "Room 4B"
        ),
        CalendarEventItem(
            id = 102L,
            calendarId = 1L,
            calendarDisplayName = "Work",
            title = "Design Sprint Review",
            startMillis = nowMillis - 5 * 3_600_000L,
            endMillis = nowMillis - 4 * 3_600_000L,
            location = "Room 2A"
        ),
        CalendarEventItem(
            id = 103L,
            calendarId = 2L,
            calendarDisplayName = "Personal",
            title = "Reunião com Dentista",
            startMillis = nowMillis + 26 * 3_600_000L,
            endMillis = nowMillis + 27 * 3_600_000L
        )
    )

    private val sampleEmails = listOf(
        GmailMessageItem(
            id = "m1",
            accountEmail = "user@gmail.com",
            senderName = "Alice Mercer",
            senderEmail = "alice@acme.io",
            subject = "Invoice PDF for Q4",
            snippet = "Attached is the Q4 summary invoice.",
            timestampMillis = nowMillis - 30 * 60_000L,
            isUnread = true,
            isStarred = true,
            source = GmailSyncSource.GMAIL_API_OAUTH
        ),
        GmailMessageItem(
            id = "m2",
            accountEmail = "user@gmail.com",
            senderName = "Old Newsletter",
            senderEmail = "news@example.com",
            subject = "Invoice PDF archived",
            snippet = "Archived message should not appear",
            timestampMillis = nowMillis - 90 * 60_000L,
            isUnread = false,
            isArchivedLocally = true,
            source = GmailSyncSource.GMAIL_API_OAUTH
        )
    )

    private val sampleDownloads = listOf(
        RecentDownloadItem(
            id = "d1",
            displayName = "Q4_Invoice_Report.pdf",
            filePath = "/storage/emulated/0/Download/Q4_Invoice_Report.pdf",
            mimeType = "application/pdf",
            sizeBytes = 1_450_000L,
            lastModifiedMillis = nowMillis - 10 * 60_000L,
            kind = DownloadFileKind.PDF
        ),
        RecentDownloadItem(
            id = "d2",
            displayName = "vacation_photo.png",
            filePath = "/storage/emulated/0/Download/vacation_photo.png",
            mimeType = "image/png",
            sizeBytes = 3_200_000L,
            lastModifiedMillis = nowMillis - 60 * 60_000L,
            kind = DownloadFileKind.IMAGE
        )
    )

    // ---- Empty Query ----

    @Test
    fun emptyOrBlankQueryReturnsEmptyList() {
        assertTrue(
            evaluateSpotlightQuery(
                query = "   ",
                apps = sampleApps,
                calendarEvents = sampleEvents,
                gmailMessages = sampleEmails,
                downloads = sampleDownloads,
                nowMillis = nowMillis,
                zoneId = testZone
            ).isEmpty()
        )
    }

    // ---- Timer Parsing (EN + PT-BR) ----

    @Test
    fun parsesTimerQueriesInEnglishAndPortuguese() {
        val en15m = evaluateQuickAction("timer 15m", pt = false)
        assertNotNull(en15m)
        val p1 = en15m!!.payload as SpotlightActionPayload.SetTimer
        assertEquals(900, p1.durationSeconds)
        assertTrue(en15m.title.contains("15m"))

        val en90s = evaluateQuickAction("timer 90s pasta", pt = false)
        assertNotNull(en90s)
        val p2 = en90s!!.payload as SpotlightActionPayload.SetTimer
        assertEquals(90, p2.durationSeconds)
        assertEquals("Pasta", p2.label)

        val ptCompound = evaluateQuickAction("temporizador 1h 30m", pt = true)
        assertNotNull(ptCompound)
        val p3 = ptCompound!!.payload as SpotlightActionPayload.SetTimer
        assertEquals(5400, p3.durationSeconds)
        assertTrue(ptCompound.title.contains("Iniciar timer"))

        val bareMinutes = evaluateQuickAction("timer 10", pt = false)
        assertNotNull(bareMinutes)
        assertEquals(600, (bareMinutes!!.payload as SpotlightActionPayload.SetTimer).durationSeconds)
    }

    // ---- Alarm Parsing (EN + PT-BR) ----

    @Test
    fun parsesAlarmQueriesInEnglishAndPortuguese() {
        val enAlarm = evaluateQuickAction("alarm 7:30", pt = false)
        assertNotNull(enAlarm)
        val a1 = enAlarm!!.payload as SpotlightActionPayload.SetAlarm
        assertEquals(7, a1.hour)
        assertEquals(30, a1.minute)

        val enPm = evaluateQuickAction("alarm 6:45pm workout", pt = false)
        assertNotNull(enPm)
        val a2 = enPm!!.payload as SpotlightActionPayload.SetAlarm
        assertEquals(18, a2.hour)
        assertEquals(45, a2.minute)
        assertEquals("Workout", a2.label)

        val ptAlarm = evaluateQuickAction("alarme 06:45", pt = true)
        assertNotNull(ptAlarm)
        val a3 = ptAlarm!!.payload as SpotlightActionPayload.SetAlarm
        assertEquals(6, a3.hour)
        assertEquals(45, a3.minute)
        assertTrue(ptAlarm.title.contains("06:45"))

        val ptH = evaluateQuickAction("alarme 7h15", pt = true)
        assertNotNull(ptH)
        val a4 = ptH!!.payload as SpotlightActionPayload.SetAlarm
        assertEquals(7, a4.hour)
        assertEquals(15, a4.minute)

        // Invalid hour rejected
        assertEquals(null, evaluateQuickAction("alarm 25:99", pt = false))
    }

    // ---- Natural Language Calendar Event Parsing (EN + PT-BR) ----

    @Test
    fun parsesCalendarEventsInEnglishAndPortuguese() {
        val coffee = evaluateQuickAction("coffee tomorrow 10am", pt = false)
        assertNotNull(coffee)
        val ev1 = coffee!!.payload as SpotlightActionPayload.CreateCalendarEvent
        assertEquals("Coffee", ev1.title)
        val ev1Zdt = Instant.ofEpochMilli(ev1.startMillis).atZone(testZone)
        assertEquals(LocalDate.of(2026, 11, 21), ev1Zdt.toLocalDate())
        assertEquals(10, ev1Zdt.hour)
        assertEquals(0, ev1Zdt.minute)

        val reuniao = evaluateQuickAction("reuniao amanha 14h", pt = true)
        assertNotNull(reuniao)
        val ev2 = reuniao!!.payload as SpotlightActionPayload.CreateCalendarEvent
        assertEquals("Reuniao", ev2.title)
        val ev2Zdt = Instant.ofEpochMilli(ev2.startMillis).atZone(testZone)
        assertEquals(LocalDate.of(2026, 11, 21), ev2Zdt.toLocalDate())
        assertEquals(14, ev2Zdt.hour)
        assertEquals(0, ev2Zdt.minute)
        assertTrue(reuniao.title.contains("Criar evento"))

        // Past time today (08:00 when now is 10:00) rolls over to tomorrow
        val standup = evaluateQuickAction("standup 8:30", pt = false)
        assertNotNull(standup)
        val ev3 = standup!!.payload as SpotlightActionPayload.CreateCalendarEvent
        val ev3Zdt = Instant.ofEpochMilli(ev3.startMillis).atZone(testZone)
        assertEquals(LocalDate.of(2026, 11, 21), ev3Zdt.toLocalDate())
        assertEquals(8, ev3Zdt.hour)
        assertEquals(30, ev3Zdt.minute)

        // Future time today (16:30 when now is 10:00) stays on today
        val dentist = evaluateQuickAction("dentist 16:30", pt = false)
        assertNotNull(dentist)
        val ev4 = dentist!!.payload as SpotlightActionPayload.CreateCalendarEvent
        val ev4Zdt = Instant.ofEpochMilli(ev4.startMillis).atZone(testZone)
        assertEquals(LocalDate.of(2026, 11, 20), ev4Zdt.toLocalDate())
        assertEquals(16, ev4Zdt.hour)
        assertEquals(30, ev4Zdt.minute)
    }

    // ---- Unit & Currency Conversions ----

    @Test
    fun evaluatesUnitAndCurrencyConversions() {
        val kmToMi = evaluateQuickAction("250km in mi", pt = false)
        assertNotNull(kmToMi)
        val kmCopy = (kmToMi!!.payload as SpotlightActionPayload.CopyValue).copyText
        assertTrue("Expected ~155.34 mi, got $kmCopy", kmCopy.startsWith("155.34") && kmCopy.endsWith("mi"))

        val fToC = evaluateQuickAction("72f in c", pt = false)
        assertNotNull(fToC)
        val fCopy = (fToC!!.payload as SpotlightActionPayload.CopyValue).copyText
        assertTrue("Expected ~22.22 °C, got $fCopy", fCopy.startsWith("22.22") && fCopy.endsWith("°C"))

        val kgToLb = evaluateQuickAction("10 kg to lb", pt = false)
        assertNotNull(kgToLb)
        val kgCopy = (kgToLb!!.payload as SpotlightActionPayload.CopyValue).copyText
        assertTrue("Expected ~22.05 lb, got $kgCopy", kgCopy.startsWith("22.05") && kgCopy.endsWith("lb"))

        val eurToBrl = evaluateQuickAction("100 eur in brl", pt = true)
        assertNotNull(eurToBrl)
        val brlCopy = (eurToBrl!!.payload as SpotlightActionPayload.CopyValue).copyText
        assertTrue("Expected BRL result, got $brlCopy", brlCopy.endsWith("BRL"))
        val numericBrl = brlCopy.substringBefore(" ").toDouble()
        assertTrue("Expected 100 EUR > 500 BRL, got $numericBrl", numericBrl in 550.0..700.0)

        val cmToIn = evaluateQuickAction("100 cm em in", pt = true)
        assertNotNull(cmToIn)
        assertTrue((cmToIn!!.payload as SpotlightActionPayload.CopyValue).copyText.startsWith("39.37"))

        // Incompatible dimensions must not produce a conversion
        assertEquals(null, evaluateQuickAction("10 kg in km", pt = false))
    }

    // ---- Math Expressions ----

    @Test
    fun evaluatesArithmeticAndPercentageExpressions() {
        val basic = evaluateQuickAction("(120 + 30) / 5", pt = false)
        assertNotNull(basic)
        assertEquals("30", (basic!!.payload as SpotlightActionPayload.CopyValue).copyText)

        val power = evaluateQuickAction("2^10", pt = false)
        assertNotNull(power)
        assertEquals("1024", (power!!.payload as SpotlightActionPayload.CopyValue).copyText)

        val sqrtExpr = evaluateQuickAction("sqrt(144) + 8", pt = false)
        assertNotNull(sqrtExpr)
        assertEquals("20", (sqrtExpr!!.payload as SpotlightActionPayload.CopyValue).copyText)

        val pctOf = evaluateQuickAction("15% of 240", pt = false)
        assertNotNull(pctOf)
        assertEquals("36", (pctOf!!.payload as SpotlightActionPayload.CopyValue).copyText)

        val pctPt = evaluateQuickAction("10% de 500", pt = true)
        assertNotNull(pctPt)
        assertEquals("50", (pctPt!!.payload as SpotlightActionPayload.CopyValue).copyText)

        val plusPct = evaluateQuickAction("200 + 15%", pt = false)
        assertNotNull(plusPct)
        assertEquals("230", (plusPct!!.payload as SpotlightActionPayload.CopyValue).copyText)

        // Plain numbers and division by zero do not crash or trigger spurious math
        assertEquals(null, evaluateQuickAction("2026", pt = false))
        assertEquals(null, evaluateQuickAction("10 / 0", pt = false))
    }

    // ---- Cross-Source Ranking ----

    @Test
    fun ranksCrossSourceResultsAndAppendsWebSearch() {
        // Exact app name match ranks first
        val spotifyResults = evaluateSpotlightQuery(
            query = "spotify",
            apps = sampleApps,
            calendarEvents = sampleEvents,
            gmailMessages = sampleEmails,
            downloads = sampleDownloads,
            nowMillis = nowMillis,
            zoneId = testZone
        )
        assertTrue(spotifyResults.first() is SpotlightResult.AppResult)
        assertEquals("Spotify", (spotifyResults.first() as SpotlightResult.AppResult).app.label)
        assertTrue(spotifyResults.last() is SpotlightResult.WebSearchAction)

        // Accent-insensitive PT-BR matching ("configuracoes" -> "Configurações")
        val ptAppResults = evaluateSpotlightQuery(
            query = "configuracoes",
            apps = sampleApps,
            calendarEvents = sampleEvents,
            gmailMessages = sampleEmails,
            downloads = sampleDownloads,
            nowMillis = nowMillis,
            pt = true,
            zoneId = testZone
        )
        assertTrue(ptAppResults.first() is SpotlightResult.AppResult)
        assertEquals("Configurações", (ptAppResults.first() as SpotlightResult.AppResult).app.label)

        // Multi-source match ("invoice") hits both Gmail (excluding archived) and Downloads
        val invoiceResults = evaluateSpotlightQuery(
            query = "invoice",
            apps = sampleApps,
            calendarEvents = sampleEvents,
            gmailMessages = sampleEmails,
            downloads = sampleDownloads,
            nowMillis = nowMillis,
            zoneId = testZone
        )
        val mailHits = invoiceResults.filterIsInstance<SpotlightResult.GmailResult>()
        val downloadHits = invoiceResults.filterIsInstance<SpotlightResult.DownloadResult>()
        assertEquals(1, mailHits.size)
        assertEquals("m1", mailHits.first().message.id)
        assertEquals(1, downloadHits.size)
        assertEquals("d1", downloadHits.first().item.id)

        // Upcoming calendar event outranks past event with identical title
        val sprintResults = evaluateSpotlightQuery(
            query = "Design Sprint",
            apps = sampleApps,
            calendarEvents = sampleEvents,
            gmailMessages = sampleEmails,
            downloads = sampleDownloads,
            nowMillis = nowMillis,
            zoneId = testZone
        ).filterIsInstance<SpotlightResult.CalendarResult>()
        assertEquals(2, sprintResults.size)
        assertEquals(101L, sprintResults.first().event.id)
        assertTrue(sprintResults[0].score > sprintResults[1].score)
    }

    // ---- Clipboard History Monitor ----

    @Test
    fun clipboardHistoryMonitorCapsAtFiveDeduplicatesAndDetectsUrls() {
        val monitor = ClipboardHistoryMonitor(maxSnippets = 5)
        assertFalse(monitor.recordSnippet("   ", 100L))
        assertTrue(monitor.recordSnippet("https://weather.example.com/radar", 100L))
        assertTrue(monitor.recordSnippet("Meeting notes", 200L))
        assertTrue(monitor.recordSnippet("www.github.com/ambient", 300L))
        assertTrue(monitor.recordSnippet("Flight ABC123", 400L))
        assertTrue(monitor.recordSnippet("Fourth item", 500L))
        assertTrue(monitor.recordSnippet("Fifth item", 600L))

        val list = monitor.snippets.value
        assertEquals(5, list.size)
        assertEquals("Fifth item", list.first().text)
        assertFalse(list.any { it.text == "https://weather.example.com/radar" })
        assertTrue(list.first { it.text == "www.github.com/ambient" }.isUrl)
        assertFalse(list.first { it.text == "Meeting notes" }.isUrl)

        // Recording existing snippet promotes it to top without duplicating
        monitor.recordSnippet("Meeting notes", 700L)
        assertEquals(5, monitor.snippets.value.size)
        assertEquals("Meeting notes", monitor.snippets.value.first().text)

        monitor.removeSnippet(monitor.snippets.value.first().id)
        assertEquals(4, monitor.snippets.value.size)

        monitor.clearHistory()
        assertTrue(monitor.snippets.value.isEmpty())
    }

    private fun evaluateQuickAction(query: String, pt: Boolean): SpotlightResult.QuickAction? {
        return evaluateSpotlightQuery(
            query = query,
            apps = emptyList(),
            calendarEvents = emptyList(),
            gmailMessages = emptyList(),
            downloads = emptyList(),
            nowMillis = nowMillis,
            pt = pt,
            zoneId = testZone
        ).filterIsInstance<SpotlightResult.QuickAction>().firstOrNull()
    }
}
