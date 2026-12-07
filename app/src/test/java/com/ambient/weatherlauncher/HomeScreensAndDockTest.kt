package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.AppUsageStat
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.DownloadFileKind
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.HomeAppFolder
import com.ambient.weatherlauncher.data.model.HomeAppShortcut
import com.ambient.weatherlauncher.data.model.HomeDockConfig
import com.ambient.weatherlauncher.data.model.HomeLayoutMode
import com.ambient.weatherlauncher.data.model.HomeLayoutRectDp
import com.ambient.weatherlauncher.data.model.HomeScreenIcon
import com.ambient.weatherlauncher.data.model.HomeScreenTemplate
import com.ambient.weatherlauncher.data.model.HomeShortcutPoint
import com.ambient.weatherlauncher.data.model.HomeWorkspaceConfig
import com.ambient.weatherlauncher.data.model.HomeWorkspaceDefaults
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.MobileWidgetLayout
import com.ambient.weatherlauncher.data.model.PagedEdgeFlipDirection
import com.ambient.weatherlauncher.data.model.TopDragDropZone
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.classifyDownloadKind
import com.ambient.weatherlauncher.data.model.computeHomePagedGridSpec
import com.ambient.weatherlauncher.data.model.detectPagedEdgeFlipDirection
import com.ambient.weatherlauncher.data.model.detectTopDragDropZone
import com.ambient.weatherlauncher.data.model.findNearestFreePagedGridCell
import com.ambient.weatherlauncher.data.model.formatFileSizeCompact
import com.ambient.weatherlauncher.data.model.isVisibleDownloadFile
import com.ambient.weatherlauncher.data.model.selectRecentDockApps
import com.ambient.weatherlauncher.ui.widgets.resolveMobileHorizontalPagesPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class HomeScreensAndDockTest {

    @Test
    fun migrateLegacyPreservesAllHomeItemsInDefaultScreen() {
        val weather = listOf(WeatherWidgetKind.CLOCK_DATE.toDefaultConfig())
        val bound = listOf(BoundWidgetConfig(appWidgetId = 77, label = "Music"))
        val shortcuts = listOf(HomeAppShortcut(id = "sc1", packageName = "com.ex", activityName = "Main"))
        val folders = listOf(HomeAppFolder(id = "f1", name = "Work", appKeys = listOf("com.ex/Main")))

        val migrated = HomeWorkspaceDefaults.migrateLegacy(
            weatherWidgets = weather,
            boundWidgets = bound,
            homeShortcuts = shortcuts,
            homeFolders = folders,
            locale = Locale.US
        )

        assertEquals(1, migrated.screens.size)
        val screen = migrated.activeScreen
        assertEquals(HomeWorkspaceConfig.DEFAULT_HOME_SCREEN_ID, screen.id)
        assertEquals(77, screen.boundWidgets.single().appWidgetId)
        assertEquals("sc1", screen.homeShortcuts.single().id)
        assertEquals("f1", screen.homeFolders.single().id)
        assertTrue(screen.weatherWidgets.size >= weather.size)
    }

    @Test
    fun createScreenFromTemplateConfiguresContextWidgetsAndStripsBoundWidgetsOnDuplicate() {
        val outside = HomeWorkspaceDefaults.createScreenFromTemplate(
            id = "screen_outside",
            name = "Outside",
            icon = HomeScreenIcon.OUTSIDE,
            template = HomeScreenTemplate.OUTSIDE,
            activeTheme = EcosystemTheme.CYBER_HUD,
            locale = Locale.US
        )
        val enabledKinds = outside.weatherWidgets.filter { it.enabled }.map { it.kind }.toSet()
        assertTrue(WeatherWidgetKind.RAIN_PER_MINUTE in enabledKinds)
        assertTrue(WeatherWidgetKind.MINI_BATTERY in enabledKinds)
        assertTrue(WeatherWidgetKind.MINI_NETWORK_SIGNAL in enabledKinds)
        assertEquals(
            EcosystemTheme.CYBER_HUD.dataPreset.widgetSpec.frameStyle,
            outside.weatherWidgets.first().frameStyle
        )

        val sourceWithBound = outside.copy(
            boundWidgets = listOf(BoundWidgetConfig(appWidgetId = 55, label = "SysWidget")),
            homeShortcuts = listOf(HomeAppShortcut(id = "orig_sc", packageName = "com.a", activityName = "Main")),
            homeFolders = listOf(HomeAppFolder(id = "orig_fld", name = "Docs", appKeys = listOf("com.a/Main")))
        )
        val duplicated = HomeWorkspaceDefaults.createScreenFromTemplate(
            id = "screen_dup",
            name = "Outside 2",
            icon = HomeScreenIcon.TRAVEL,
            template = HomeScreenTemplate.DUPLICATE_CURRENT,
            activeTheme = EcosystemTheme.CYBER_HUD,
            sourceScreen = sourceWithBound,
            locale = Locale.US
        )

        assertTrue("boundWidgets must never be duplicated across screens", duplicated.boundWidgets.isEmpty())
        assertEquals(1, duplicated.homeShortcuts.size)
        assertTrue(duplicated.homeShortcuts.single().id != "orig_sc")
        assertTrue(duplicated.homeFolders.single().id != "orig_fld")
    }

    @Test
    fun applyEcosystemThemeUpdatesEveryScreenInWorkspace() {
        val home = HomeWorkspaceDefaults.defaultHomeScreen(Locale.US)
        val work = HomeWorkspaceDefaults.createScreenFromTemplate(
            id = "screen_work",
            name = "Work",
            icon = HomeScreenIcon.WORK,
            template = HomeScreenTemplate.WORK,
            activeTheme = EcosystemTheme.IOS_LIQUID_GLASS
        )
        val workspace = HomeWorkspaceConfig(activeScreenId = work.id, screens = listOf(home, work))

        val themed = HomeWorkspaceDefaults.applyEcosystemTheme(workspace, EcosystemTheme.SWISS_MODERNIST)
        val expectedFrame = EcosystemTheme.SWISS_MODERNIST.dataPreset.widgetSpec.frameStyle
        themed.screens.forEach { screen ->
            assertTrue(screen.weatherWidgets.all { it.frameStyle == expectedFrame })
        }
    }

    @Test
    fun homeDockConfigNormalizedClampsBounds() {
        val clamped = HomeDockConfig(
            iconSizeDp = 120,
            showRecentApps = true,
            recentAppsCount = 0,
            showRecentDownloads = false,
            recentDownloadsCount = 99
        ).normalized()

        assertEquals(HomeDockConfig.MAX_ICON_SIZE_DP, clamped.iconSizeDp)
        assertEquals(HomeDockConfig.MIN_RECENT_APPS, clamped.recentAppsCount)
        assertEquals(HomeDockConfig.MAX_RECENT_DOWNLOADS, clamped.recentDownloadsCount)
    }

    @Test
    fun selectRecentDockAppsFiltersPinnedAndOrdersMostRecent() {
        val appA = LaunchableApp("com.a", "Main", "Alpha", null)
        val appB = LaunchableApp("com.b", "Main", "Beta", null)
        val appC = LaunchableApp("com.c", "Main", "Gamma", null)
        val appD = LaunchableApp("com.d", "Main", "Delta", null)
        val usage = mapOf(
            appA.stableKey to AppUsageStat(launchCount = 5, lastLaunchedMillis = 1_000L),
            appB.stableKey to AppUsageStat(launchCount = 1, lastLaunchedMillis = 3_000L),
            appC.stableKey to AppUsageStat(launchCount = 2, lastLaunchedMillis = 2_000L)
        )

        val recent = selectRecentDockApps(
            apps = listOf(appA, appB, appC, appD),
            pinnedKeys = setOf(appB.stableKey),
            usageStats = usage,
            maxCount = 2
        )

        assertEquals(listOf(appC.stableKey, appA.stableKey), recent.map { it.stableKey })
    }

    @Test
    fun downloadFilteringClassificationFormattingAndUninstallFlags() {
        assertFalse(isVisibleDownloadFile(".pending-123.pdf", isDirectory = false))
        assertFalse(isVisibleDownloadFile("movie.crdownload", isDirectory = false))
        assertFalse(isVisibleDownloadFile("folder", isDirectory = true))
        assertTrue(isVisibleDownloadFile("ticket.pdf", isDirectory = false))

        assertEquals(DownloadFileKind.PDF, classifyDownloadKind("invoice.pdf", ""))
        assertEquals(DownloadFileKind.IMAGE, classifyDownloadKind("photo.jpg", "image/jpeg"))
        assertEquals(DownloadFileKind.APK, classifyDownloadKind("app.apk", ""))
        assertEquals(DownloadFileKind.ARCHIVE, classifyDownloadKind("bundle.zip", ""))
        assertEquals("512 B", formatFileSizeCompact(512))
        assertEquals("2.0 MB", formatFileSizeCompact(2L * 1024L * 1024L))

        val userApp = LaunchableApp("com.user", "Main", "User", null, isSystemApp = false, isUpdatedSystemApp = false)
        val sysStub = LaunchableApp("com.sys", "Main", "Sys", null, isSystemApp = true, isUpdatedSystemApp = false)
        val sysUpdated = LaunchableApp("com.sysup", "Main", "SysUp", null, isSystemApp = true, isUpdatedSystemApp = true)
        assertTrue(userApp.canUninstall)
        assertFalse(sysStub.canUninstall)
        assertTrue(sysUpdated.canUninstall)
    }

    @Test
    fun homeLayoutModeDefaultsAndBilingualLabels() {
        val defaultSettings = LauncherSettings()
        assertEquals(HomeLayoutMode.VERTICAL_SCROLL, defaultSettings.homeLayoutMode)
        assertEquals("Vertical Scroll", HomeLayoutMode.VERTICAL_SCROLL.label(Locale.US))
        assertEquals("Horizontal Pages", HomeLayoutMode.HORIZONTAL_PAGED.label(Locale.US))
        assertEquals("Rolagem Vertical", HomeLayoutMode.VERTICAL_SCROLL.label(Locale("pt", "BR")))
        assertEquals("Páginas Horizontais", HomeLayoutMode.HORIZONTAL_PAGED.label(Locale("pt", "BR")))
    }

    @Test
    fun pagedCoordinatesNormalizeNegativePageIndexToZero() {
        val normWidget = MobileWidgetLayout(xFraction = 1.5f, yDp = -12f, pageIndex = -3).normalized()
        assertEquals(1f, normWidget.xFraction, 0.001f)
        assertEquals(0f, normWidget.yDp, 0.001f)
        assertEquals(0, normWidget.pageIndex)

        val validWidget = MobileWidgetLayout(xFraction = 0.5f, yDp = 42f, pageIndex = 2).normalized()
        assertEquals(2, validWidget.pageIndex)

        val normPoint = HomeShortcutPoint(xFraction = -0.2f, yDp = -8f, pageIndex = -1).normalized()
        assertEquals(0f, normPoint.xFraction, 0.001f)
        assertEquals(0f, normPoint.yDp, 0.001f)
        assertEquals(0, normPoint.pageIndex)

        val validPoint = HomeShortcutPoint(xFraction = 0.4f, yDp = 120f, pageIndex = 3).normalized()
        assertEquals(3, validPoint.pageIndex)
    }

    @Test
    fun resolveMobileHorizontalPagesPlanAutoPaginatesAndHonorsExplicitPagedPositions() {
        val viewportH = 420f
        val widgets = listOf(
            WeatherWidgetKind.CLOCK_DATE.toDefaultConfig().copy(enabled = true),
            WeatherWidgetKind.CURRENT_WEATHER.toDefaultConfig().copy(enabled = true),
            WeatherWidgetKind.HOURLY_FORECAST.toDefaultConfig().copy(enabled = true),
            WeatherWidgetKind.DAILY_FORECAST.toDefaultConfig().copy(enabled = true),
            WeatherWidgetKind.GMAIL_INBOX.toDefaultConfig().copy(enabled = true),
            WeatherWidgetKind.CALENDAR.toDefaultConfig().copy(enabled = true)
        )
        val shortcuts = (1..12).map { i ->
            HomeAppShortcut(id = "sc_$i", packageName = "com.app.$i", activityName = "Main")
        }

        val autoPlan = resolveMobileHorizontalPagesPlan(
            weatherWidgets = widgets,
            boundWidgets = emptyList(),
            homeShortcuts = shortcuts,
            canvasWidthDp = 360f,
            viewportHeightDp = viewportH,
            isLandscape = false
        )

        assertTrue("Expected auto-pagination across >= 2 pages, got ${autoPlan.pageCount}", autoPlan.pageCount >= 2)
        assertFalse(autoPlan.hasExplicitPagedPositions)
        autoPlan.pages.forEach { slice ->
            slice.weatherItems.forEach { item ->
                assertTrue(item.layout.yDp >= 4f)
                assertTrue(item.layout.yDp <= viewportH)
            }
            slice.shortcutItems.forEach { item ->
                assertTrue(item.point.yDp >= 4f)
                assertTrue(item.point.yDp <= viewportH)
            }
        }

        val explicitWeather = WeatherWidgetKind.CLOCK_DATE.toDefaultConfig().copy(
            mobilePortrait = MobileWidgetLayout(xFraction = 0f, yDp = 40f, widthDp = 320, heightDp = 150, pageIndex = 0),
            pagedPortrait = MobileWidgetLayout(xFraction = 0.25f, yDp = 90f, widthDp = 300, heightDp = 140, pageIndex = 2)
        )
        val explicitShortcut = HomeAppShortcut(
            id = "sc_explicit",
            packageName = "com.app.exp",
            activityName = "Main",
            mobilePortrait = HomeShortcutPoint(xFraction = 0f, yDp = 20f, pageIndex = 0),
            pagedPortrait = HomeShortcutPoint(xFraction = 0.5f, yDp = 160f, pageIndex = 1)
        )
        val explicitPlan = resolveMobileHorizontalPagesPlan(
            weatherWidgets = listOf(explicitWeather),
            boundWidgets = emptyList(),
            homeShortcuts = listOf(explicitShortcut),
            canvasWidthDp = 360f,
            viewportHeightDp = viewportH,
            isLandscape = false,
            minPageCount = 4
        )

        assertTrue(explicitPlan.hasExplicitPagedPositions)
        assertEquals(4, explicitPlan.pageCount)
        assertEquals(2, explicitPlan.itemPageByKey["w_${WeatherWidgetKind.CLOCK_DATE.name}"])
        assertEquals(1, explicitPlan.itemPageByKey["s_sc_explicit"])
        assertEquals(90f, explicitPlan.pages[2].weatherItems.single().layout.yDp, 0.001f)
        assertEquals(160f, explicitPlan.pages[1].shortcutItems.single().point.yDp, 0.001f)
        assertTrue(explicitPlan.pages[3].weatherItems.isEmpty())
    }

    @Test
    fun pagedGridSpecNearestCellAndCollisionFreePlacement() {
        val portraitSpec = computeHomePagedGridSpec(
            canvasWidthDp = 360f,
            viewportHeightDp = 640f,
            isLandscape = false
        )
        assertEquals(4, portraitSpec.columns)
        assertTrue(portraitSpec.rows in 4..8)

        val cellPt = portraitSpec.cellToPoint(col = 2, row = 1, pageIndex = 1)
        assertEquals(1, cellPt.pageIndex)
        assertEquals(2f / 3f, cellPt.xFraction, 0.01f)

        val cellRect = portraitSpec.cellRectDp(col = 2, row = 1, canvasWidthDp = 360f)
        val roundTripped = portraitSpec.nearestCell(cellRect.centerXDp, cellRect.centerYDp, canvasWidthDp = 360f)
        assertEquals(2 to 1, roundTripped)

        // Occupying cell (1, 1) pushes desired drop (1, 1) to an adjacent free cell
        val blocker = portraitSpec.cellRectDp(col = 1, row = 1, canvasWidthDp = 360f)
        val fallback = findNearestFreePagedGridCell(
            desiredCol = 1,
            desiredRow = 1,
            spec = portraitSpec,
            canvasWidthDp = 360f,
            occupiedRects = listOf(blocker)
        )
        assertTrue(fallback != (1 to 1))
        val distSq = (fallback.first - 1) * (fallback.first - 1) + (fallback.second - 1) * (fallback.second - 1)
        assertEquals(1, distSq)
    }

    @Test
    fun pagedEdgeFlipAndTopDropZoneSafetyGuards() {
        assertEquals(
            PagedEdgeFlipDirection.NONE,
            detectPagedEdgeFlipDirection(
                pointerXDp = 10f,
                pointerYDp = 120f,
                canvasWidthDp = 380f,
                currentPage = 0,
                pageCount = 2,
                currentPageHasOtherItems = true
            )
        )
        assertEquals(
            PagedEdgeFlipDirection.PREVIOUS,
            detectPagedEdgeFlipDirection(
                pointerXDp = 12f,
                pointerYDp = 120f,
                canvasWidthDp = 380f,
                currentPage = 1,
                pageCount = 2,
                currentPageHasOtherItems = true
            )
        )
        assertEquals(
            PagedEdgeFlipDirection.NEXT,
            detectPagedEdgeFlipDirection(
                pointerXDp = 368f,
                pointerYDp = 120f,
                canvasWidthDp = 380f,
                currentPage = 0,
                pageCount = 2,
                currentPageHasOtherItems = true
            )
        )
        assertEquals(
            PagedEdgeFlipDirection.CREATE_NEXT,
            detectPagedEdgeFlipDirection(
                pointerXDp = 368f,
                pointerYDp = 120f,
                canvasWidthDp = 380f,
                currentPage = 1,
                pageCount = 2,
                currentPageHasOtherItems = true
            )
        )
        assertEquals(
            PagedEdgeFlipDirection.NONE,
            detectPagedEdgeFlipDirection(
                pointerXDp = 368f,
                pointerYDp = 120f,
                canvasWidthDp = 380f,
                currentPage = 1,
                pageCount = 2,
                currentPageHasOtherItems = false
            )
        )
        assertEquals(
            PagedEdgeFlipDirection.NONE,
            detectPagedEdgeFlipDirection(
                pointerXDp = 368f,
                pointerYDp = 24f,
                canvasWidthDp = 380f,
                currentPage = 0,
                pageCount = 2,
                currentPageHasOtherItems = true
            )
        )

        // Top-row horizontal shuffle safety: started in top band without significant drag distance or upward pull
        assertEquals(
            TopDragDropZone.NONE,
            detectTopDragDropZone(
                pointerXDp = 190f,
                pointerYDp = 42f,
                startPointerYDp = 40f,
                totalDragDistanceDp = 30f,
                canvasWidthDp = 380f,
                canUninstall = true
            )
        )
        assertEquals(
            TopDragDropZone.REMOVE,
            detectTopDragDropZone(
                pointerXDp = 150f,
                pointerYDp = 24f,
                startPointerYDp = 300f,
                totalDragDistanceDp = 276f,
                canvasWidthDp = 380f,
                canUninstall = true
            )
        )
        assertEquals(
            TopDragDropZone.UNINSTALL,
            detectTopDragDropZone(
                pointerXDp = 230f,
                pointerYDp = 24f,
                startPointerYDp = 300f,
                totalDragDistanceDp = 276f,
                canvasWidthDp = 380f,
                canUninstall = true
            )
        )
        assertEquals(
            TopDragDropZone.REMOVE,
            detectTopDragDropZone(
                pointerXDp = 230f,
                pointerYDp = 24f,
                startPointerYDp = 300f,
                totalDragDistanceDp = 276f,
                canvasWidthDp = 380f,
                canUninstall = false
            )
        )
    }
}
