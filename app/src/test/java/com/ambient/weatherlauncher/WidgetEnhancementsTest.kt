package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.CalendarEventItem
import com.ambient.weatherlauncher.data.model.DrawerDragDropZone
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.HomeLayoutRectDp
import com.ambient.weatherlauncher.data.model.HomeWorkspaceConfig
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetGlobalStyleMapper
import com.ambient.weatherlauncher.data.model.computeDrawerDragHomeDropCoords
import com.ambient.weatherlauncher.data.model.resolveDrawerDragDropZone
import com.ambient.weatherlauncher.data.model.resolveDrawerEdgePageFlipDirection
import com.ambient.weatherlauncher.data.repository.stripRemovedWeatherWidgetKindsFromJson
import com.ambient.weatherlauncher.ui.components.shouldAutoHideDockForSystemTaskbar
import com.ambient.weatherlauncher.ui.widgets.computePixelPreviewCardWidthDp
import com.ambient.weatherlauncher.ui.widgets.computeWidgetPreviewTargetSizeDp
import com.ambient.weatherlauncher.ui.widgets.formatCalendarEventDuration
import com.ambient.weatherlauncher.ui.widgets.hasWidgetLandingOverlap
import com.ambient.weatherlauncher.ui.widgets.isWeatherAppCandidate
import com.ambient.weatherlauncher.ui.widgets.resolveWeatherWidgetTapApp
import com.ambient.weatherlauncher.ui.widgets.sortAppsWithWeatherFirst
import com.ambient.weatherlauncher.ui.widgets.supportsConfigurableTapApp
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetEnhancementsTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun createBoundWidgetForTheme_inheritsActiveThemeSpecAndClampsBounds() {
        val cyber = WidgetGlobalStyleMapper.createBoundWidgetForTheme(
            appWidgetId = 42,
            label = "Spotify",
            theme = EcosystemTheme.CYBER_HUD,
            widthDp = 310,
            heightDp = 180
        )
        val expectedSpec = EcosystemTheme.CYBER_HUD.dataPreset.widgetSpec.normalized()

        assertEquals(42, cyber.appWidgetId)
        assertEquals("Spotify", cyber.label)
        assertEquals(310, cyber.widthDp)
        assertEquals(180, cyber.heightDp)
        assertEquals(expectedSpec.frameStyle, cyber.frameStyle)
        assertEquals(expectedSpec.contentTint, cyber.contentTint)
        assertEquals(expectedSpec.stripInternalBackground, cyber.stripInternalBackground)
        assertEquals(expectedSpec.cornerRadiusDp, cyber.cornerRadiusDp)
        assertEquals(expectedSpec.backgroundOpacity, cyber.backgroundOpacity, 0.001f)

        val minimalist = WidgetGlobalStyleMapper.createBoundWidgetForTheme(
            appWidgetId = 43,
            label = "Clock",
            theme = EcosystemTheme.MINIMALIST,
            widthDp = 12,
            heightDp = 9999
        )
        assertEquals(EcosystemTheme.MINIMALIST.dataPreset.widgetSpec.frameStyle, minimalist.frameStyle)
        assertTrue(minimalist.stripInternalBackground)
        assertEquals(com.ambient.weatherlauncher.data.model.BoundWidgetConfig.MIN_WIDTH_DP, minimalist.widthDp)
        assertEquals(com.ambient.weatherlauncher.data.model.BoundWidgetConfig.MAX_HEIGHT_DP, minimalist.heightDp)
    }

    @Test
    fun weatherWidgetTapApp_serializationAndResolutionWorkCleanly() {
        val weatherApp = LaunchableApp(
            label = "Breezy Weather",
            packageName = "org.breezyweather",
            activityName = "org.breezyweather.MainActivity",
            icon = null
        )
        val notesApp = LaunchableApp(
            label = "Google Keep",
            packageName = "com.google.android.keep",
            activityName = "com.google.android.keep.MainActivity",
            icon = null
        )

        val cfg = WeatherWidgetConfig(
            kind = WeatherWidgetKind.CURRENT_WEATHER,
            tapAppKey = weatherApp.stableKey
        )
        val encoded = json.encodeToString(cfg)
        val decoded = json.decodeFromString<WeatherWidgetConfig>(encoded)

        assertEquals(weatherApp.stableKey, decoded.tapAppKey)
        assertEquals(weatherApp, resolveWeatherWidgetTapApp(decoded, listOf(notesApp, weatherApp)))
        assertNull(resolveWeatherWidgetTapApp(cfg.copy(tapAppKey = null), listOf(weatherApp)))
        assertNull(resolveWeatherWidgetTapApp(cfg.copy(tapAppKey = "missing.pkg/Main"), listOf(weatherApp)))
    }

    @Test
    fun weatherAppCandidatesAndSorting_prioritizeWeatherApps() {
        val apps = listOf(
            LaunchableApp(packageName = "com.google.android.calendar", activityName = "Main", label = "Calendar", icon = null),
            LaunchableApp(packageName = "org.breezyweather", activityName = "Main", label = "Breezy Weather", icon = null),
            LaunchableApp(packageName = "br.com.climatempo", activityName = "Main", label = "Clima Tempo", icon = null),
            LaunchableApp(packageName = "com.spotify.music", activityName = "Main", label = "Spotify", icon = null)
        )

        assertTrue(isWeatherAppCandidate(apps[1]))
        assertTrue(isWeatherAppCandidate(apps[2]))
        assertFalse(isWeatherAppCandidate(apps[3]))

        val (suggested, others) = sortAppsWithWeatherFirst(apps, query = "")
        assertEquals(listOf("Breezy Weather", "Clima Tempo"), suggested.map { it.label })
        assertEquals(listOf("Calendar", "Spotify"), others.map { it.label })

        val (filteredWeather, filteredOther) = sortAppsWithWeatherFirst(apps, query = "spot")
        assertTrue(filteredWeather.isEmpty())
        assertEquals(listOf("Spotify"), filteredOther.map { it.label })

        assertTrue(supportsConfigurableTapApp(WeatherWidgetKind.CURRENT_WEATHER))
        assertTrue(supportsConfigurableTapApp(WeatherWidgetKind.HOURLY_FORECAST))
        assertTrue(supportsConfigurableTapApp(WeatherWidgetKind.CLOCK_DATE))
        assertFalse(supportsConfigurableTapApp(WeatherWidgetKind.CALENDAR))
        assertFalse(supportsConfigurableTapApp(WeatherWidgetKind.GMAIL_INBOX))
        assertFalse(supportsConfigurableTapApp(WeatherWidgetKind.ANDROID_STATUS_BAR))
    }

    @Test
    fun formatCalendarEventDuration_handlesAllDayMinutesHoursAndMultiDay() {
        val base = 1_700_000_000_000L
        fun event(durationMinutes: Long, allDay: Boolean = false) = CalendarEventItem(
            id = 1L,
            calendarId = 1L,
            calendarDisplayName = "Work",
            calendarColor = 0xFF38BDF8L,
            title = "Sync",
            startMillis = base,
            endMillis = base + durationMinutes * 60_000L,
            allDay = allDay
        )

        assertEquals("All day", formatCalendarEventDuration(event(0L, allDay = true), pt = false))
        assertEquals("Dia inteiro", formatCalendarEventDuration(event(0L, allDay = true), pt = true))
        assertEquals("45 min", formatCalendarEventDuration(event(45L), pt = false))
        assertEquals("1h", formatCalendarEventDuration(event(60L), pt = false))
        assertEquals("1h 30m", formatCalendarEventDuration(event(90L), pt = false))
        assertEquals("2d", formatCalendarEventDuration(event(48L * 60L), pt = false))
    }

    @Test
    fun pixelWidgetPreviewSizing_scalesProportionallyWithSpan() {
        val (wideW, wideH) = computeWidgetPreviewTargetSizeDp(spanWidth = 4, spanHeight = 1)
        val (squareW, squareH) = computeWidgetPreviewTargetSizeDp(spanWidth = 2, spanHeight = 2)

        assertTrue("Wide 4x1 preview should be wider than tall", wideW > wideH)
        assertTrue("Wide 4x1 card width should exceed 2x2 card width",
            computePixelPreviewCardWidthDp(4, 1) > computePixelPreviewCardWidthDp(2, 2))
        assertNotNull(squareW to squareH)
        assertTrue(squareW in 124f..320f)
        assertTrue(squareH in 76f..240f)
    }

    @Test
    fun shouldAutoHideDockForSystemTaskbar_hidesOnlyWhenTabletTaskbarIsVisible() {
        assertTrue(
            shouldAutoHideDockForSystemTaskbar(
                isTabletOrDesktopCanvas = true,
                visibleNavBarBottomDp = 64f,
                isEditMode = false
            )
        )
        assertFalse(
            shouldAutoHideDockForSystemTaskbar(
                isTabletOrDesktopCanvas = true,
                visibleNavBarBottomDp = 0f,
                isEditMode = false
            )
        )
        assertFalse(
            shouldAutoHideDockForSystemTaskbar(
                isTabletOrDesktopCanvas = true,
                visibleNavBarBottomDp = 16f,
                isEditMode = false
            )
        )
        assertFalse(
            shouldAutoHideDockForSystemTaskbar(
                isTabletOrDesktopCanvas = true,
                visibleNavBarBottomDp = 64f,
                isEditMode = true
            )
        )
        assertFalse(
            shouldAutoHideDockForSystemTaskbar(
                isTabletOrDesktopCanvas = false,
                visibleNavBarBottomDp = 64f,
                isEditMode = false
            )
        )
    }

    @Test
    fun drawerDragToHome_dropZonesEdgeFlipAndCoordinateMappingWorkAccurately() {
        assertEquals(
            DrawerDragDropZone.CANCEL,
            resolveDrawerDragDropZone(
                pointerYPx = 60f,
                rootHeightPx = 1000f,
                topCancelBottomPx = 90f,
                dockZoneTopPx = 880f,
                showHomeDock = true
            )
        )
        assertEquals(
            DrawerDragDropZone.DOCK,
            resolveDrawerDragDropZone(
                pointerYPx = 920f,
                rootHeightPx = 1000f,
                topCancelBottomPx = 90f,
                dockZoneTopPx = 880f,
                showHomeDock = true
            )
        )
        assertEquals(
            DrawerDragDropZone.HOME_CANVAS,
            resolveDrawerDragDropZone(
                pointerYPx = 920f,
                rootHeightPx = 1000f,
                topCancelBottomPx = 90f,
                dockZoneTopPx = 880f,
                showHomeDock = false
            )
        )
        assertEquals(
            DrawerDragDropZone.HOME_CANVAS,
            resolveDrawerDragDropZone(
                pointerYPx = 450f,
                rootHeightPx = 1000f,
                topCancelBottomPx = 90f,
                dockZoneTopPx = 880f,
                showHomeDock = true
            )
        )

        assertEquals(-1, resolveDrawerEdgePageFlipDirection(pointerXPx = 20f, rootWidthPx = 1080f, edgeThresholdPx = 84f))
        assertEquals(1, resolveDrawerEdgePageFlipDirection(pointerXPx = 1050f, rootWidthPx = 1080f, edgeThresholdPx = 84f))
        assertEquals(0, resolveDrawerEdgePageFlipDirection(pointerXPx = 540f, rootWidthPx = 1080f, edgeThresholdPx = 84f))

        val drop = computeDrawerDragHomeDropCoords(
            pointerXPx = 540f,
            pointerYPx = 900f,
            rootWidthPx = 1080f,
            rootHeightPx = 1920f,
            density = 2f,
            homeTopInsetDp = 24f,
            homeScrollOffsetDp = 100f,
            homeHorizontalPageIndex = 2
        )
        assertEquals(2, drop.pageIndex)
        assertTrue(drop.xFraction in 0.40f..0.60f)
        assertTrue(drop.yFraction in 0.40f..0.55f)
        // Paged mode ignores vertical scroll offset: 900/2 - 24 - 40 = 386dp
        assertEquals(386f, drop.mobileYDp, 0.5f)
    }

    @Test
    fun hasWidgetLandingOverlap_detectsRealOverlapAndIgnoresSelfOrTouchingEdges() {
        val dragged = HomeLayoutRectDp(key = "w1", leftDp = 100f, topDp = 100f, widthDp = 200f, heightDp = 120f)
        val selfCopy = HomeLayoutRectDp(key = "w1", leftDp = 100f, topDp = 100f, widthDp = 200f, heightDp = 120f)
        val touchingRight = HomeLayoutRectDp(key = "w2", leftDp = 300f, topDp = 100f, widthDp = 120f, heightDp = 120f)
        val overlapping = HomeLayoutRectDp(key = "w3", leftDp = 250f, topDp = 160f, widthDp = 120f, heightDp = 120f)

        assertFalse(hasWidgetLandingOverlap(dragged, listOf(selfCopy, touchingRight)))
        assertTrue(hasWidgetLandingOverlap(dragged, listOf(selfCopy, touchingRight, overlapping)))
    }

    @Test
    fun stripRemovedWeatherWidgetKindsFromJson_dropsRemovedKindsWithoutBreakingWorkspaceDecode() {
        val legacyWorkspaceJson = """
            {
              "activeScreenId": "screen_home",
              "screens": [
                {
                  "id": "screen_home",
                  "name": "Home",
                  "icon": "HOME",
                  "weatherWidgets": [
                    {"kind": "CLOCK_DATE", "enabled": true, "widthDp": 320, "heightDp": 150},
                    {"kind": "HEALTH_TODAY_SUMMARY", "enabled": true, "widthDp": 335, "heightDp": 242},
                    {"kind": "HEALTH_SLEEP_TRENDS", "enabled": true, "widthDp": 340, "heightDp": 210},
                    {"kind": "CURRENT_WEATHER", "enabled": true, "widthDp": 360, "heightDp": 180}
                  ]
                }
              ]
            }
        """.trimIndent()

        val sanitized = stripRemovedWeatherWidgetKindsFromJson(legacyWorkspaceJson)
        val decoded = Json { ignoreUnknownKeys = true }.decodeFromString<HomeWorkspaceConfig>(sanitized)
        val kinds = decoded.screens.first().weatherWidgets.map { it.kind }
        assertEquals(listOf(WeatherWidgetKind.CLOCK_DATE, WeatherWidgetKind.CURRENT_WEATHER), kinds)
    }
}
