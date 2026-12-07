package com.ambient.weatherlauncher.ui.components

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ambient.weatherlauncher.data.model.AiGenerationStatus
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.DashboardNotification
import com.ambient.weatherlauncher.data.model.DrawerFolderItem
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceConfig
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.HomeAppFolder
import com.ambient.weatherlauncher.data.model.HomeDockConfig
import com.ambient.weatherlauncher.data.model.HomeLayoutMode
import com.ambient.weatherlauncher.data.model.HomeScreenIcon
import com.ambient.weatherlauncher.data.model.HomeScreenTemplate
import com.ambient.weatherlauncher.data.model.HomeShortcutPoint
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.LawnchairMotionPhysics
import com.ambient.weatherlauncher.data.model.RecentDownloadItem
import com.ambient.weatherlauncher.data.model.SpotlightIntentLauncher
import com.ambient.weatherlauncher.data.model.TIME_SCRUB_NOW_THRESHOLD_HOURS
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetThemeStyleSpec
import com.ambient.weatherlauncher.data.model.computeNormalizedWorkspaceParallax
import com.ambient.weatherlauncher.data.model.computeWorkspaceDepthState
import com.ambient.weatherlauncher.data.model.interpolateWeatherAtOffsetHours
import com.ambient.weatherlauncher.data.model.isFallbackAmbientNight
import com.ambient.weatherlauncher.data.model.resolveDrawerSettleTarget
import com.ambient.weatherlauncher.data.repository.ClipboardHistoryMonitor
import com.ambient.weatherlauncher.service.LauncherGestureAccessibilityService
import com.ambient.weatherlauncher.ui.canvas.WeatherAtmosphereCanvas
import com.ambient.weatherlauncher.ui.drawer.DrawerAddAppDialog
import com.ambient.weatherlauncher.ui.drawer.DrawerFolderDialog
import com.ambient.weatherlauncher.ui.drawer.StudioOrganizerActions
import com.ambient.weatherlauncher.ui.drawer.prewarmAppIconCache
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.LocalDeviceTiltState
import com.ambient.weatherlauncher.ui.theme.LocalEcosystemTheme
import com.ambient.weatherlauncher.ui.theme.LocalLauncherEffectsActive
import com.ambient.weatherlauncher.ui.theme.atmosphericBackdropBlur
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.flagshipSheetSurface
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.rememberDeviceTiltStateHolder
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import com.ambient.weatherlauncher.ui.theme.visualSpec
import com.ambient.weatherlauncher.ui.widgets.ActiveWidgetStyleOverlay
import com.ambient.weatherlauncher.ui.widgets.CalendarExpandedDialog
import com.ambient.weatherlauncher.ui.widgets.CalendarWidgetActions
import com.ambient.weatherlauncher.ui.widgets.DeviceTelemetryExpandedDialog
import com.ambient.weatherlauncher.ui.widgets.FreeformWidgetsLayer
import com.ambient.weatherlauncher.ui.widgets.MobileFreeformWidgetsLayer
import com.ambient.weatherlauncher.ui.widgets.MobileHorizontalPagedWidgetsLayer
import com.ambient.weatherlauncher.ui.widgets.PinnedTopAndroidStatusBar
import com.ambient.weatherlauncher.ui.widgets.StatusBarExpandedDialog
import com.ambient.weatherlauncher.ui.widgets.rememberStatusBarNotchGeometry
import com.ambient.weatherlauncher.ui.widgets.shouldUseFreeformDashboard
import com.ambient.weatherlauncher.ui.widgets.lawnchairDesktopVerticalGestures
import com.ambient.weatherlauncher.ui.widgets.GmailInboxExpandedDialog
import com.ambient.weatherlauncher.ui.widgets.GmailWidgetActions
import com.ambient.weatherlauncher.ui.widgets.WeatherWidgetExpandedDialog
import com.ambient.weatherlauncher.ui.widgets.resolveWeatherWidgetTapApp
import com.ambient.weatherlauncher.ui.widgets.WidgetCatalogDialog
import com.ambient.weatherlauncher.ui.widgets.WidgetHostManager
import com.ambient.weatherlauncher.ui.widgets.WidgetStyleTarget
import com.ambient.weatherlauncher.viewmodel.DashboardUiState
import com.ambient.weatherlauncher.viewmodel.WeatherSyncStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

private val PIXEL_SHIFT_OFFSETS = listOf(
    0 to 0,
    2 to -1,
    3 to 2,
    -1 to 3,
    -3 to 1,
    -2 to -2,
    1 to -3
)

internal fun computeClockTickDelayMillis(nowMillis: Long, needsSeconds: Boolean): Long {
    val safeNow = nowMillis.coerceAtLeast(0L)
    return if (needsSeconds) {
        (1_000L - (safeNow % 1_000L)).coerceIn(100L, 1_000L)
    } else {
        (60_000L - (safeNow % 60_000L)).coerceIn(250L, 60_000L)
    }
}

private data class ExpandedGmailRequest(
    val initialMessageId: String? = null,
    val openConnectModal: Boolean = false
)

private data class ExpandedCalendarRequest(
    val initialSelectedEpochDay: Long? = null,
    val initialSelectedEventId: Long? = null
)

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    widgetHostManager: WidgetHostManager,
    gmailActions: GmailWidgetActions = GmailWidgetActions(),
    calendarActions: CalendarWidgetActions = CalendarWidgetActions(),
    studioActions: StudioOrganizerActions = StudioOrganizerActions(),
    showAppDrawer: Boolean,
    showSettingsDialog: Boolean,
    showWidgetCatalog: Boolean,
    homePressedSignal: Int = 0,
    onOpenAppDrawer: () -> Unit,
    onCloseAppDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onOpenWidgetCatalog: () -> Unit,
    onCloseWidgetCatalog: () -> Unit,
    onSaveSettings: (LauncherSettings) -> Unit,
    onRefreshWeather: () -> Unit,
    onSelectAiVisualStyle: (com.ambient.weatherlauncher.data.model.AiVisualStyle) -> Unit = { style ->
        onSaveSettings(uiState.settings.copy(aiVisualStyle = style))
    },
    onRegenerateAiBackdrop: () -> Unit,
    onSaveAndRegenerateAiBackdrop: (LauncherSettings) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onExpandSystemNotifications: () -> Boolean = { false },
    onLockScreen: () -> Boolean = LauncherGestureAccessibilityService::performLockScreen,
    onOpenAccessibilitySettings: () -> Unit = {},
    onOpenDefaultHomeSettings: () -> Unit,
    onSetLiveLockWallpaper: () -> Unit = {},
    onSyncLockScreenNow: (LauncherSettings) -> Unit = {},
    onClickNotification: (DashboardNotification) -> Unit,
    onDismissNotification: (String) -> Unit,
    onPickAndroidWidget: () -> Unit,
    onToggleWidgetEditMode: () -> Unit,
    onSetWidgetEditMode: (Boolean) -> Unit,
    onUpdateWeatherWidget: (WeatherWidgetConfig) -> Unit,
    onToggleWeatherWidget: (WeatherWidgetKind, Boolean) -> Unit,
    onApplyWeatherWidgetPreset: (Set<WeatherWidgetKind>) -> Unit,
    onResetWeatherWidgetsLayout: () -> Unit,
    onApplyGlobalWidgetStyle: (WidgetThemeStyleSpec, Boolean) -> Unit = { _, _ -> },
    onResetAllWidgetStyles: (Boolean) -> Unit = {},
    onRestoreWidgetStylesSnapshot: (
        List<WeatherWidgetConfig>,
        List<BoundWidgetConfig>,
        DrawerWorkspaceConfig?
    ) -> Unit = { _, _, _ -> },
    onSelectEcosystemTheme: (EcosystemTheme) -> Unit = {},
    onPlaceAppOnHomeFromDrawer: (LaunchableApp, Float, Float, HomeShortcutPoint?, Boolean, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onPinAppToDock: (LaunchableApp) -> Unit = {},
    onUpdateWidget: (BoundWidgetConfig) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onToggleHomeShortcut: (LaunchableApp) -> Unit = {},
    onSetShowHomeDock: (Boolean) -> Unit = {},
    onToggleDockFavorite: (LaunchableApp) -> Unit = {},
    onRemoveHomeShortcut: (String) -> Unit = {},
    onUpdateHomeShortcutPosition: (String, Float, Float) -> Unit = { _, _, _ -> },
    onUpdateHomeShortcutMobilePosition: (String, Boolean, Float, Float) -> Unit = { _, _, _, _ -> },
    onUpdateHomeShortcutPagedPosition: (String, Boolean, Float, Float, Int) -> Unit = { _, _, _, _, _ -> },
    onSaveHomeFolder: (HomeAppFolder) -> Unit = {},
    onRemoveHomeFolder: (String) -> Unit = {},
    onUpdateHomeFolderPosition: (String, Float, Float) -> Unit = { _, _, _ -> },
    onUpdateHomeFolderMobilePosition: (String, Boolean, Float, Float) -> Unit = { _, _, _, _ -> },
    onUpdateHomeFolderPagedPosition: (String, Boolean, Float, Float, Int) -> Unit = { _, _, _, _, _ -> },
    onMergeShortcutsIntoHomeFolder: (
        draggedShortcutId: String,
        targetShortcutId: String,
        defaultName: String,
        xFraction: Float,
        yFraction: Float,
        mobilePoint: HomeShortcutPoint?,
        isLandscape: Boolean,
        isPagedMode: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onMoveShortcutIntoHomeFolder: (draggedShortcutId: String, targetFolderId: String) -> Unit = { _, _ -> },
    onLaunchApp: (LaunchableApp) -> Unit,
    onOpenAppInfo: (LaunchableApp) -> Unit = {},
    onUninstallApp: (LaunchableApp) -> Unit = {},
    onReloadApps: () -> Unit,
    onUpdateDrawerWorkspace: ((DrawerWorkspaceConfig) -> DrawerWorkspaceConfig) -> Unit = {},
    onDeleteDrawerPage: (String) -> Unit = {},
    onRemoveDrawerAndroidWidget: (String, Int) -> Unit = { _, _ -> },
    onPickAndroidWidgetForDrawerPage: (String) -> Unit = {},
    onResetDrawerWorkspace: () -> Unit = {},
    onSelectHomeScreen: (String) -> Unit = {},
    onSetHomeLayoutMode: (HomeLayoutMode) -> Unit = {},
    onAddHomeScreen: (String, HomeScreenIcon, HomeScreenTemplate) -> Unit = { _, _, _ -> },
    onUpdateHomeScreenMeta: (String, String, HomeScreenIcon) -> Unit = { _, _, _ -> },
    onReorderHomeScreen: (String, Int) -> Unit = { _, _ -> },
    onDeleteHomeScreen: (String) -> Unit = {},
    onUpdateDockConfig: ((HomeDockConfig) -> HomeDockConfig) -> Unit = {},
    onRefreshRecentDownloads: () -> Unit = {},
    onOpenRecentDownload: (RecentDownloadItem) -> Unit = {},
    onOpenSystemDownloads: () -> Unit = {},
    onRequestDownloadsAccess: () -> Unit = {}
) {
    AmbientColors.activeTheme = uiState.settings.ecosystemTheme
    val view = LocalView.current
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    var mobileHomeScrollOffsetDp by remember { mutableFloatStateOf(0f) }

    val powerManager = remember(context) {
        context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }
    var isLifecycleResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var isPowerSaveMode by remember(powerManager) {
        mutableStateOf(runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false))
    }
    DisposableEffect(lifecycleOwner, powerManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isLifecycleResumed = true
                    isPowerSaveMode = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isLifecycleResumed = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    DisposableEffect(context, powerManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                isPowerSaveMode = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        val registered = runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            true
        }.getOrDefault(false)
        onDispose {
            if (registered) {
                runCatching { context.unregisterReceiver(receiver) }
            }
        }
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var tapWakeCounter by remember { mutableIntStateOf(0) }
    var isTapWakeActive by remember { mutableStateOf(false) }

    val nowEpochSec = nowMillis / 1000L
    val isNightPeriod = remember(uiState.weather, nowEpochSec / 30L) {
        uiState.weather?.isFallbackAmbientNight(nowEpochSec) ?: run {
            val hour = Instant.ofEpochSecond(nowEpochSec).atZone(ZoneId.systemDefault()).hour
            hour < 6 || hour >= 18
        }
    }
    val shouldDimNight = uiState.settings.autoNightDimming && isNightPeriod

    LaunchedEffect(tapWakeCounter, shouldDimNight) {
        if (tapWakeCounter > 0 && shouldDimNight) {
            isTapWakeActive = true
            delay(15_000L)
            isTapWakeActive = false
        } else if (!shouldDimNight) {
            isTapWakeActive = false
        }
    }

    val targetBrightness = if (shouldDimNight && !isTapWakeActive) {
        0.06f
    } else {
        WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }

    LaunchedEffect(activity, targetBrightness) {
        val window = activity?.window ?: return@LaunchedEffect
        val lp = window.attributes
        if (lp.screenBrightness != targetBrightness) {
            lp.screenBrightness = targetBrightness
            window.attributes = lp
        }
    }

    DisposableEffect(activity) {
        onDispose {
            val window = activity?.window ?: return@onDispose
            val lp = window.attributes
            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = lp
        }
    }

    // Anti-burn-in OLED pixel shift (-3.dp to +3.dp every 5 minutes)
    var pixelShiftIndex by remember { mutableIntStateOf(0) }
    var showAccessibilityPrompt by remember { mutableStateOf(false) }
    var showAiStyleStudio by remember { mutableStateOf(false) }
    var showHomeShortcutPicker by remember { mutableStateOf(false) }
    var activeHomeFolderDialog by remember { mutableStateOf<Pair<Boolean, HomeAppFolder?>?>(null) }
    var showHomeDockPicker by remember { mutableStateOf(false) }
    var showDockSettingsDialog by remember { mutableStateOf(false) }
    var showDownloadsStackModal by remember { mutableStateOf(false) }
    var showHomeScreensManager by remember { mutableStateOf(false) }
    var showTimeScrubOverlay by remember { mutableStateOf(false) }
    var timeScrubOffsetHours by remember { mutableFloatStateOf(0f) }
    var showSpotlight by remember { mutableStateOf(false) }
    var showWorkspaceOverview by remember { mutableStateOf(false) }
    val clipboardMonitor = remember { ClipboardHistoryMonitor.shared }
    val clipboardSnippets by clipboardMonitor.snippets.collectAsState()
    LaunchedEffect(showSpotlight) {
        if (showSpotlight) {
            clipboardMonitor.refreshFromClipboard(context)
        }
    }
    var isActivelyDraggingHomeItem by remember { mutableStateOf(false) }
    var previousEditMode by remember { mutableStateOf(uiState.isWidgetEditMode) }
    LaunchedEffect(uiState.isWidgetEditMode) {
        if (!uiState.isWidgetEditMode) {
            isActivelyDraggingHomeItem = false
        }
        if (uiState.isWidgetEditMode != previousEditMode) {
            previousEditMode = uiState.isWidgetEditMode
            view.performHapticFeedback(
                if (uiState.isWidgetEditMode) HapticFeedbackConstants.LONG_PRESS
                else HapticFeedbackConstants.CLOCK_TICK
            )
        }
    }
    var mobileHorizontalPageByScreen by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var mobileHorizontalPageCountByScreen by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var addHorizontalPageRequestCount by remember { mutableIntStateOf(0) }
    val activeHomeScreenId = uiState.homeWorkspace.activeScreen.id
    val activeHorizontalPageIndex = mobileHorizontalPageByScreen[activeHomeScreenId] ?: 0
    val activeHorizontalPageCount = (mobileHorizontalPageCountByScreen[activeHomeScreenId] ?: 1).coerceAtLeast(1)
    var expandedWeatherWidget by remember { mutableStateOf<WeatherWidgetConfig?>(null) }
    var expandedMiniTelemetryKind by remember { mutableStateOf<WeatherWidgetKind?>(null) }
    var showStatusBarExpanded by remember { mutableStateOf(false) }
    var expandedGmailModal by remember { mutableStateOf<ExpandedGmailRequest?>(null) }
    var expandedCalendarModal by remember { mutableStateOf<ExpandedCalendarRequest?>(null) }
    var activeStyleTarget by remember { mutableStateOf<WidgetStyleTarget?>(null) }

    val isHomeCoveredByOverlay = showAppDrawer ||
        showSpotlight ||
        showSettingsDialog ||
        showWidgetCatalog ||
        showWorkspaceOverview ||
        expandedWeatherWidget != null ||
        expandedGmailModal != null ||
        expandedCalendarModal != null ||
        showStatusBarExpanded ||
        expandedMiniTelemetryKind != null
    val homeEffectsActive = isLifecycleResumed && !isHomeCoveredByOverlay && !isPowerSaveMode
    val deviceTiltState = rememberDeviceTiltStateHolder(enabled = homeEffectsActive)

    val needsSecondPrecisionClock = expandedWeatherWidget != null ||
        uiState.weatherWidgets.any {
            it.kind == WeatherWidgetKind.ANDROID_STATUS_BAR &&
                (it.enabled || showStatusBarExpanded) &&
                it.statusBarConfig.showSeconds
        }
    LaunchedEffect(lifecycleOwner, needsSecondPrecisionClock) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val now = System.currentTimeMillis()
                nowMillis = now
                delay(computeClockTickDelayMillis(now, needsSecondPrecisionClock))
            }
        }
    }

    val homeGmailActions = remember(gmailActions) {
        gmailActions.copy(
            onOpenEmailExpanded = { msg ->
                expandedGmailModal = ExpandedGmailRequest(
                    initialMessageId = msg?.id,
                    openConnectModal = false
                )
            },
            onOpenConnectAccount = {
                expandedGmailModal = ExpandedGmailRequest(
                    initialMessageId = null,
                    openConnectModal = true
                )
            }
        )
    }

    val homeCalendarActions = remember(calendarActions) {
        calendarActions.copy(
            onOpenExpanded = { epochDay, eventId ->
                expandedCalendarModal = ExpandedCalendarRequest(
                    initialSelectedEpochDay = epochDay,
                    initialSelectedEventId = eventId
                )
            }
        )
    }

    LaunchedEffect(homePressedSignal) {
        if (homePressedSignal > 0) {
            onSetWidgetEditMode(false)
            showAccessibilityPrompt = false
            showAiStyleStudio = false
            showHomeShortcutPicker = false
            showHomeDockPicker = false
            showDockSettingsDialog = false
            showDownloadsStackModal = false
            showHomeScreensManager = false
            showTimeScrubOverlay = false
            timeScrubOffsetHours = 0f
            showSpotlight = false
            showWorkspaceOverview = false
            activeHomeFolderDialog = null
            expandedWeatherWidget = null
            showStatusBarExpanded = false
            expandedMiniTelemetryKind = null
            expandedGmailModal = null
            expandedCalendarModal = null
            activeStyleTarget = null
        }
    }

    BackHandler(
        enabled = activeStyleTarget != null ||
            showSpotlight ||
            showWorkspaceOverview ||
            showTimeScrubOverlay ||
            showHomeScreensManager ||
            showDockSettingsDialog ||
            showDownloadsStackModal ||
            showHomeDockPicker ||
            activeHomeFolderDialog != null ||
            showStatusBarExpanded ||
            expandedMiniTelemetryKind != null ||
            expandedCalendarModal != null ||
            expandedGmailModal != null ||
            expandedWeatherWidget != null ||
            showHomeShortcutPicker ||
            showAccessibilityPrompt ||
            showAiStyleStudio ||
            uiState.isWidgetEditMode
    ) {
        when {
            activeStyleTarget != null -> activeStyleTarget = null
            showSpotlight -> showSpotlight = false
            showWorkspaceOverview -> showWorkspaceOverview = false
            showTimeScrubOverlay -> {
                showTimeScrubOverlay = false
                timeScrubOffsetHours = 0f
            }
            showHomeScreensManager -> showHomeScreensManager = false
            showDockSettingsDialog -> showDockSettingsDialog = false
            showDownloadsStackModal -> showDownloadsStackModal = false
            showHomeDockPicker -> showHomeDockPicker = false
            activeHomeFolderDialog != null -> activeHomeFolderDialog = null
            showStatusBarExpanded -> showStatusBarExpanded = false
            expandedMiniTelemetryKind != null -> expandedMiniTelemetryKind = null
            expandedCalendarModal != null -> expandedCalendarModal = null
            expandedGmailModal != null -> expandedGmailModal = null
            expandedWeatherWidget != null -> expandedWeatherWidget = null
            showHomeShortcutPicker -> showHomeShortcutPicker = false
            showAiStyleStudio -> showAiStyleStudio = false
            showAccessibilityPrompt -> showAccessibilityPrompt = false
            uiState.isWidgetEditMode -> onSetWidgetEditMode(false)
        }
    }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(5L * 60L * 1000L)
                pixelShiftIndex = (pixelShiftIndex + 1) % PIXEL_SHIFT_OFFSETS.size
            }
        }
    }
    val (rawShiftX, rawShiftY) = PIXEL_SHIFT_OFFSETS[pixelShiftIndex]
    val animatedShiftX by animateDpAsState(
        targetValue = rawShiftX.dp,
        animationSpec = tween(durationMillis = 2500),
        label = "oledPixelShiftX"
    )
    val animatedShiftY by animateDpAsState(
        targetValue = rawShiftY.dp,
        animationSpec = tween(durationMillis = 2500),
        label = "oledPixelShiftY"
    )

    CompositionLocalProvider(
        LocalEcosystemTheme provides uiState.settings.ecosystemTheme.visualSpec(),
        LocalDeviceTiltState provides deviceTiltState,
        LocalLauncherEffectsActive provides homeEffectsActive
    ) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.any { it.pressed && !it.previousPressed }) {
                            tapWakeCounter++
                        }
                    }
                }
            }
    ) {
        val strings = rememberAppStrings()
        val triggerSystemNotifications = {
            if (!onExpandSystemNotifications()) {
                showAccessibilityPrompt = true
            }
        }
        val triggerDoubleTapLock = {
            if (!onLockScreen()) {
                showAccessibilityPrompt = true
            }
        }
        val openWorkspaceOverview = {
            if (!uiState.isWidgetEditMode && !showAppDrawer && !showSpotlight) {
                showWorkspaceOverview = true
            }
        }
        val toggleTimeScrub = {
            if (uiState.weather != null) {
                if (showTimeScrubOverlay) {
                    showTimeScrubOverlay = false
                    timeScrubOffsetHours = 0f
                } else {
                    showTimeScrubOverlay = true
                }
            }
        }
        val useFreeformCanvas = shouldUseFreeformDashboard(maxWidth.value, maxHeight.value)
        val isCompactWidth = maxWidth < 680.dp
        val isShortHeight = maxHeight < 520.dp
        val density = LocalDensity.current
        val drawerTravelHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(320f) }
        val drawerScope = rememberCoroutineScope()
        val drawerProgressAnim = remember { Animatable(if (showAppDrawer) 1f else 0f) }
        var isInteractiveDrawerDragging by remember { mutableStateOf(false) }
        var interactiveDrawerProgress by remember { mutableFloatStateOf(if (showAppDrawer) 1f else 0f) }
        var isDraggingAppOutFromDrawer by remember { mutableStateOf(false) }
        var screenPagerParallax by remember { mutableFloatStateOf(0.5f) }
        var innerPagedParallax by remember(uiState.homeWorkspace.activeScreenId, uiState.settings.homeLayoutMode) {
            mutableFloatStateOf(0.5f)
        }
        val activePagedCountHint = (mobileHorizontalPageCountByScreen[uiState.homeWorkspace.activeScreen.id] ?: 1)
            .coerceAtLeast(1)
        val effectiveWallpaperParallaxX = if (
            uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED &&
            activePagedCountHint > 1
        ) {
            innerPagedParallax
        } else {
            screenPagerParallax
        }

        LaunchedEffect(uiState.launchableApps) {
            prewarmAppIconCache(uiState.launchableApps)
        }

        LaunchedEffect(homePressedSignal) {
            if (homePressedSignal > 0) {
                isInteractiveDrawerDragging = false
                isDraggingAppOutFromDrawer = false
            }
        }
        LaunchedEffect(showAppDrawer) {
            if (!isInteractiveDrawerDragging) {
                val target = if (showAppDrawer) 1f else 0f
                interactiveDrawerProgress = target
                if (kotlin.math.abs(drawerProgressAnim.value - target) > 0.002f) {
                    drawerProgressAnim.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = LawnchairMotionPhysics.DRAWER_SPRING_DAMPING_RATIO,
                            stiffness = LawnchairMotionPhysics.DRAWER_SPRING_STIFFNESS
                        )
                    )
                } else {
                    drawerProgressAnim.snapTo(target)
                }
            }
        }

        val startDrawerInteractiveDrag: () -> Unit = {
            if (!isInteractiveDrawerDragging) {
                interactiveDrawerProgress = drawerProgressAnim.value
                isInteractiveDrawerDragging = true
            }
        }
        val dragDrawerByDeltaPx: (Float) -> Unit = { deltaYPx ->
            if (!isInteractiveDrawerDragging) {
                interactiveDrawerProgress = drawerProgressAnim.value
                isInteractiveDrawerDragging = true
            }
            interactiveDrawerProgress = (interactiveDrawerProgress - deltaYPx / drawerTravelHeightPx).coerceIn(0f, 1f)
        }
        val finishDrawerInteractiveDrag: (Float) -> Unit = { velocityYDpsPerSec ->
            val currentProgress = if (isInteractiveDrawerDragging) {
                interactiveDrawerProgress
            } else {
                drawerProgressAnim.value
            }
            val shouldOpen = resolveDrawerSettleTarget(
                currentProgress = currentProgress,
                velocityYDpsPerSec = velocityYDpsPerSec,
                isCurrentlyOpen = showAppDrawer
            )
            val velocityYPxPerSec = with(density) { velocityYDpsPerSec.dp.toPx() }
            val initialProgressVelocity = (-velocityYPxPerSec / drawerTravelHeightPx).coerceIn(-6f, 6f)
            isInteractiveDrawerDragging = false
            val target = if (shouldOpen) 1f else 0f
            interactiveDrawerProgress = target
            if (shouldOpen != showAppDrawer) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            if (shouldOpen && !showAppDrawer) {
                onOpenAppDrawer()
            } else if (!shouldOpen && showAppDrawer) {
                onCloseAppDrawer()
            }
            drawerScope.launch {
                drawerProgressAnim.snapTo(currentProgress)
                drawerProgressAnim.animateTo(
                    targetValue = target,
                    initialVelocity = initialProgressVelocity,
                    animationSpec = spring(
                        dampingRatio = LawnchairMotionPhysics.DRAWER_SPRING_DAMPING_RATIO,
                        stiffness = LawnchairMotionPhysics.DRAWER_SPRING_STIFFNESS
                    )
                )
            }
        }

        val currentDrawerProgress = if (isInteractiveDrawerDragging) {
            interactiveDrawerProgress
        } else {
            drawerProgressAnim.value
        }
        val springLoadedProgress by animateFloatAsState(
            targetValue = if (isActivelyDraggingHomeItem || isDraggingAppOutFromDrawer) 1f else 0f,
            animationSpec = FlagshipMotion.sheetSpring(),
            label = "workspaceSpringLoadedProgress"
        )
        val dragOutToHomeProgress by animateFloatAsState(
            targetValue = if (isDraggingAppOutFromDrawer) 1f else 0f,
            animationSpec = FlagshipMotion.sheetSpring(),
            label = "workspaceDragOutToHomeProgress"
        )
        val depthState = computeWorkspaceDepthState(
            drawerProgress = currentDrawerProgress,
            springLoadedProgress = springLoadedProgress,
            dragOutToHomeProgress = dragOutToHomeProgress
        )
        val drawerBackdropBlurDp = depthState.wallpaperBlurDp.dp

        val canRunDesktopCanvasGestures = !uiState.isWidgetEditMode &&
            !showAppDrawer &&
            !showSettingsDialog &&
            !showWidgetCatalog &&
            !showAccessibilityPrompt &&
            !showAiStyleStudio &&
            !showHomeScreensManager &&
            !showDockSettingsDialog &&
            !showDownloadsStackModal &&
            !showSpotlight &&
            !showTimeScrubOverlay &&
            !showWorkspaceOverview &&
            activeHomeFolderDialog == null &&
            expandedWeatherWidget == null &&
            expandedGmailModal == null &&
            activeStyleTarget == null

        val isTimeScrubbingSky = showTimeScrubOverlay &&
            uiState.weather != null &&
            timeScrubOffsetHours > TIME_SCRUB_NOW_THRESHOLD_HOURS
        val activeSkyWeather = remember(
            uiState.weather,
            isTimeScrubbingSky,
            timeScrubOffsetHours,
            nowMillis / 10_000L
        ) {
            val base = uiState.weather
            if (base != null && isTimeScrubbingSky) {
                interpolateWeatherAtOffsetHours(base, timeScrubOffsetHours, nowMillis)
            } else {
                base
            }
        }
        val overrideSkyEpochSec = if (isTimeScrubbingSky) {
            activeSkyWeather?.observationTimestampSec
        } else {
            null
        }

        // Full-bleed hybrid AI scenic backdrop + adaptive-fps dynamic sky & particle canvas (Lawnchair parallax/zoom + gyro tilt + Time-Scrub)
        WeatherAtmosphereCanvas(
            weather = activeSkyWeather,
            aiBackdropPath = uiState.aiBackdrop?.filePath,
            enableAiBackdrop = uiState.settings.enableAiBackdrop && !isTimeScrubbingSky,
            parallaxOffsetX = effectiveWallpaperParallaxX,
            zoomProgress = depthState.wallpaperZoom,
            tiltState = deviceTiltState,
            isActive = homeEffectsActive,
            overrideNowEpochSec = overrideSkyEpochSec,
            modifier = Modifier
                .fillMaxSize()
                .atmosphericBackdropBlur(drawerBackdropBlurDp)
                .lawnchairDesktopVerticalGestures(
                    gestureKey = "weatherCanvasBackground",
                    enabled = canRunDesktopCanvasGestures,
                    enablePullDownNotifications = true,
                    pullDownThresholdDp = 68f,
                    onSwipeDownNotifications = triggerSystemNotifications,
                    onSwipeUpDrawer = onOpenAppDrawer,
                    onDrawerDragStart = startDrawerInteractiveDrag,
                    onDrawerDragDelta = dragDrawerByDeltaPx,
                    onDrawerDragEnd = finishDrawerInteractiveDrag
                )
        )

        val openWeatherExpanded: (WeatherWidgetConfig) -> Unit = { cfg ->
            when {
                cfg.kind == WeatherWidgetKind.GMAIL_INBOX -> expandedGmailModal = ExpandedGmailRequest()
                cfg.kind == WeatherWidgetKind.ANDROID_STATUS_BAR -> showStatusBarExpanded = true
                cfg.kind == WeatherWidgetKind.CALENDAR -> expandedCalendarModal = ExpandedCalendarRequest()
                cfg.kind.isMiniSystemWidget -> expandedMiniTelemetryKind = cfg.kind
                else -> {
                    val configuredApp = resolveWeatherWidgetTapApp(cfg, uiState.launchableApps)
                    if (configuredApp != null) {
                        onLaunchApp(configuredApp)
                    } else {
                        expandedWeatherWidget = cfg
                    }
                }
            }
        }
        val onDisableBuiltInWidget: (WeatherWidgetKind) -> Unit = { kind ->
            if (activeStyleTarget == WidgetStyleTarget.BuiltInWeatherWidget(kind)) {
                activeStyleTarget = null
            }
            onToggleWeatherWidget(kind, false)
        }
        val onRemoveAppWidgetSafely: (Int) -> Unit = { appWidgetId ->
            if (activeStyleTarget == WidgetStyleTarget.AndroidAppWidget(appWidgetId)) {
                activeStyleTarget = null
            }
            onRemoveWidget(appWidgetId)
        }
        val openStyleStudio = {
            if (uiState.hasEffectiveOpenAiKey) {
                showAiStyleStudio = true
            } else {
                onOpenSettings()
            }
        }

        val pinnedStatusBarCfg = remember(uiState.weatherWidgets) {
            uiState.weatherWidgets.firstOrNull { it.kind == WeatherWidgetKind.ANDROID_STATUS_BAR && it.enabled }
        }
        val statusBarNotchGeometry = if (pinnedStatusBarCfg != null) {
            rememberStatusBarNotchGeometry(screenWidthDp = maxWidth.value)
        } else {
            null
        }
        val pinnedStatusBarOffsetDp = statusBarNotchGeometry?.totalConsumedTopDp ?: 0f

        val screens = uiState.homeWorkspace.screens
        val activeScreenIdx = screens.indexOfFirst {
            it.id == uiState.homeWorkspace.activeScreenId
        }.coerceAtLeast(0)
        val pagerState = rememberPagerState(
            initialPage = activeScreenIdx,
            pageCount = { screens.size }
        )
        LaunchedEffect(activeScreenIdx, screens.size) {
            if (activeScreenIdx in screens.indices &&
                pagerState.currentPage != activeScreenIdx &&
                pagerState.targetPage != activeScreenIdx
            ) {
                pagerState.animateScrollToPage(activeScreenIdx)
            }
        }
        val latestScreens by rememberUpdatedState(screens)
        val latestActiveScreenId by rememberUpdatedState(uiState.homeWorkspace.activeScreenId)
        val latestOnSelectHomeScreen by rememberUpdatedState(onSelectHomeScreen)
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }
                .distinctUntilChanged()
                .collect { pageIdx ->
                    val target = latestScreens.getOrNull(pageIdx)
                    if (target != null && target.id != latestActiveScreenId) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        latestOnSelectHomeScreen(target.id)
                    }
                }
        }
        LaunchedEffect(pagerState, screens.size) {
            snapshotFlow {
                computeNormalizedWorkspaceParallax(
                    currentPage = pagerState.currentPage,
                    pageOffsetFraction = pagerState.currentPageOffsetFraction,
                    pageCount = latestScreens.size,
                    enableParallax = true
                )
            }.collect { progress ->
                screenPagerParallax = progress
            }
        }

        // Only respect actually-visible bottom navigation bars & bottom cutouts.
        // Do NOT include WindowInsets.tappableElement here: Samsung One UI's TaskbarWindow
        // keeps tappableElement visible=true (96px/64dp) even when the taskbar is hidden on Home
        // and in DeX, which pushed the dock ~76dp above the bottom edge.
        val dockBottomSystemInsets = WindowInsets.navigationBars
            .only(WindowInsetsSides.Bottom)
            .union(WindowInsets.displayCutout.only(WindowInsetsSides.Bottom))
        val visibleNavBarBottomDp = with(density) {
            WindowInsets.navigationBars.getBottom(density).toDp().value
        }
        val hideDockForSystemTaskbar = shouldAutoHideDockForSystemTaskbar(
            isTabletOrDesktopCanvas = useFreeformCanvas,
            visibleNavBarBottomDp = visibleNavBarBottomDp,
            isEditMode = uiState.isWidgetEditMode
        )
        val tabletDockVisibilityAlpha by animateFloatAsState(
            targetValue = if (hideDockForSystemTaskbar) 0f else 1f,
            animationSpec = FlagshipMotion.sheetSpring(),
            label = "tabletDockTaskbarAutoHideAlpha"
        )
        val tabletDockVisibilityOffsetY by animateDpAsState(
            targetValue = if (hideDockForSystemTaskbar) 24.dp else 0.dp,
            animationSpec = FlagshipMotion.sheetSpring(),
            label = "tabletDockTaskbarAutoHideOffset"
        )
        val showQuickPill = !uiState.isWidgetEditMode && !showTimeScrubOverlay
        val showScreenPill = screens.size > 1 ||
            uiState.isWidgetEditMode ||
            (uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED && activeHorizontalPageCount > 1)
        val quickPillAllowance = if (showQuickPill) 34 else 0
        val showDockOnTablet = uiState.settings.showHomeDock && !hideDockForSystemTaskbar
        val targetDockTrayClearanceDp = if (showDockOnTablet) {
            (uiState.settings.dockConfig.iconSizeDp + 42 + quickPillAllowance + (if (showScreenPill) 30 else 0)).dp
        } else if (hideDockForSystemTaskbar) {
            (18 + quickPillAllowance + (if (showScreenPill) 28 else 0)).dp
        } else {
            (52 + quickPillAllowance + (if (showScreenPill) 28 else 0)).dp
        }
        val dockTrayClearanceDp by animateDpAsState(
            targetValue = targetDockTrayClearanceDp,
            animationSpec = FlagshipMotion.sheetSpring(),
            label = "dockTrayClearance"
        )
        val systemTopBarInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        val tabletPagedTopPadding by animateDpAsState(
            targetValue = if (uiState.isWidgetEditMode) 60.dp else 8.dp,
            animationSpec = FlagshipMotion.sheetSpring(),
            label = "tabletPagedTopPadding"
        )
        val tabletFreeformTopPadding by animateDpAsState(
            targetValue = if (uiState.isWidgetEditMode) 66.dp else 12.dp,
            animationSpec = FlagshipMotion.sheetSpring(),
            label = "tabletFreeformTopPadding"
        )

        if (useFreeformCanvas) {
            // Tablet / Desktop Landscape: Full Lawnchair parity — supports both Horizontal Paged and Freeform modes with identical physics
            val tabletWorkspaceCutoutModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val tilt = deviceTiltState.value
                    val fgX = if (uiState.isWidgetEditMode) 0f else tilt.tiltX * 8.dp.toPx()
                    val fgY = if (uiState.isWidgetEditMode) 0f else tilt.tiltY * 6.dp.toPx()
                    scaleX = depthState.workspaceScale
                    scaleY = depthState.workspaceScale
                    alpha = depthState.workspaceAlpha
                    translationX = fgX
                    translationY = fgY
                }
                .then(
                    if (pinnedStatusBarCfg != null) {
                        Modifier
                            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                            .padding(top = pinnedStatusBarOffsetDp.dp)
                    } else {
                        Modifier.windowInsetsPadding(systemTopBarInsets)
                    }
                )
                .offset { IntOffset(animatedShiftX.roundToPx(), animatedShiftY.roundToPx()) }

            if (uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED) {
                val activeScreenPage = uiState.homeWorkspace.activeScreen
                MobileHorizontalPagedWidgetsLayer(
                    uiState = uiState,
                    nowMillis = nowMillis,
                    isNightPeriod = isNightPeriod,
                    widgetHostManager = widgetHostManager,
                    isEditMode = uiState.isWidgetEditMode,
                    screenPage = activeScreenPage,
                    currentPageIndex = activeHorizontalPageIndex,
                    onPageChanged = { newPage, newCount ->
                        mobileHorizontalPageByScreen = mobileHorizontalPageByScreen + (activeScreenPage.id to newPage)
                        mobileHorizontalPageCountByScreen = mobileHorizontalPageCountByScreen + (activeScreenPage.id to newCount)
                    },
                    addPageTrigger = addHorizontalPageRequestCount,
                    onEnterEditMode = { onSetWidgetEditMode(true) },
                    onExitEditMode = { onSetWidgetEditMode(false) },
                    onExpandWeatherWidget = openWeatherExpanded,
                    gmailActions = homeGmailActions,
                    calendarActions = homeCalendarActions,
                    onOpenStyleTarget = { target -> activeStyleTarget = target },
                    onUpdateWeatherWidget = onUpdateWeatherWidget,
                    onUpdateWidget = onUpdateWidget,
                    onDisableWeatherWidget = onDisableBuiltInWidget,
                    onRemoveWidget = onRemoveAppWidgetSafely,
                    onLaunchApp = onLaunchApp,
                    onToggleDockFavorite = onToggleDockFavorite,
                    onOpenAppInfo = onOpenAppInfo,
                    onUninstallApp = onUninstallApp,
                    onRemoveHomeShortcut = onRemoveHomeShortcut,
                    onUpdateHomeShortcutPagedPosition = onUpdateHomeShortcutPagedPosition,
                    onOpenHomeFolder = { folder -> activeHomeFolderDialog = false to folder },
                    onRemoveHomeFolder = onRemoveHomeFolder,
                    onUpdateHomeFolderPagedPosition = onUpdateHomeFolderPagedPosition,
                    onMergeShortcutsIntoHomeFolder = { draggedId, targetId, xf, yf, pt, isLand ->
                        onMergeShortcutsIntoHomeFolder(
                            draggedId,
                            targetId,
                            strings.defaultHomeFolderName,
                            xf,
                            yf,
                            pt,
                            isLand,
                            true
                        )
                    },
                    onMoveShortcutIntoHomeFolder = onMoveShortcutIntoHomeFolder,
                    onSwipeDownNotifications = triggerSystemNotifications,
                    onSwipeUpDrawer = onOpenAppDrawer,
                    onDrawerDragStart = startDrawerInteractiveDrag,
                    onDrawerDragDelta = dragDrawerByDeltaPx,
                    onDrawerDragEnd = finishDrawerInteractiveDrag,
                    onPageScrollProgressChanged = { innerPagedParallax = it },
                    enableWallpaperParallax = true,
                    onActiveDragStateChange = { isActivelyDraggingHomeItem = it },
                    onDoubleTapEmptyBackground = triggerDoubleTapLock,
                    onPinchInOverview = openWorkspaceOverview,
                    modifier = tabletWorkspaceCutoutModifier.padding(
                        start = 6.dp,
                        top = tabletPagedTopPadding,
                        end = 6.dp,
                        bottom = dockTrayClearanceDp
                    )
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = !uiState.isWidgetEditMode && !isActivelyDraggingHomeItem && screens.size > 1,
                    key = { idx -> screens.getOrNull(idx)?.id ?: "screen_$idx" },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val tilt = deviceTiltState.value
                            val fgX = if (uiState.isWidgetEditMode) 0f else tilt.tiltX * 8.dp.toPx()
                            val fgY = if (uiState.isWidgetEditMode) 0f else tilt.tiltY * 6.dp.toPx()
                            scaleX = depthState.workspaceScale
                            scaleY = depthState.workspaceScale
                            alpha = depthState.workspaceAlpha
                            translationX = fgX
                            translationY = fgY
                        }
                ) { pageIndex ->
                    val screenPage = screens.getOrNull(pageIndex) ?: return@HorizontalPager
                    FreeformWidgetsLayer(
                        uiState = uiState,
                        nowMillis = nowMillis,
                        isNightPeriod = isNightPeriod,
                        widgetHostManager = widgetHostManager,
                        isEditMode = uiState.isWidgetEditMode,
                        screenPage = screenPage,
                        onEnterEditMode = { onSetWidgetEditMode(true) },
                        onExitEditMode = { onSetWidgetEditMode(false) },
                        onExpandWeatherWidget = openWeatherExpanded,
                        gmailActions = homeGmailActions,
                        calendarActions = homeCalendarActions,
                        onOpenStyleTarget = { target -> activeStyleTarget = target },
                        onUpdateWeatherWidget = onUpdateWeatherWidget,
                        onDisableWeatherWidget = onDisableBuiltInWidget,
                        onUpdateWidget = onUpdateWidget,
                        onRemoveWidget = onRemoveAppWidgetSafely,
                        onLaunchApp = onLaunchApp,
                        onToggleDockFavorite = onToggleDockFavorite,
                        onOpenAppInfo = onOpenAppInfo,
                        onUninstallApp = onUninstallApp,
                        onRemoveHomeShortcut = onRemoveHomeShortcut,
                        onUpdateHomeShortcutPosition = onUpdateHomeShortcutPosition,
                        onOpenHomeFolder = { folder -> activeHomeFolderDialog = false to folder },
                        onRemoveHomeFolder = onRemoveHomeFolder,
                        onUpdateHomeFolderPosition = onUpdateHomeFolderPosition,
                        onMergeShortcutsIntoHomeFolder = { draggedId, targetId, xf, yf, pt, isLand ->
                            onMergeShortcutsIntoHomeFolder(
                                draggedId,
                                targetId,
                                strings.defaultHomeFolderName,
                                xf,
                                yf,
                                pt,
                                isLand,
                                false
                            )
                        },
                        onMoveShortcutIntoHomeFolder = onMoveShortcutIntoHomeFolder,
                        onSwipeDownNotifications = triggerSystemNotifications,
                        onSwipeUpDrawer = onOpenAppDrawer,
                        onDrawerDragStart = startDrawerInteractiveDrag,
                        onDrawerDragDelta = dragDrawerByDeltaPx,
                        onDrawerDragEnd = finishDrawerInteractiveDrag,
                        onActiveDragStateChange = { isActivelyDraggingHomeItem = it },
                        onDoubleTapEmptyBackground = triggerDoubleTapLock,
                        onPinchInOverview = openWorkspaceOverview,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (pinnedStatusBarCfg != null) {
                                    Modifier
                                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                                        .padding(top = pinnedStatusBarOffsetDp.dp)
                                } else {
                                    Modifier.windowInsetsPadding(systemTopBarInsets)
                                }
                            )
                            .offset { IntOffset(animatedShiftX.roundToPx(), animatedShiftY.roundToPx()) }
                            .padding(
                                start = 16.dp,
                                top = tabletFreeformTopPadding,
                                end = 16.dp,
                                bottom = dockTrayClearanceDp
                            )
                    )
                }
            }

            if (!showTimeScrubOverlay) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(25f)
                        .graphicsLayer {
                            scaleX = depthState.dockScale
                            scaleY = depthState.dockScale
                            alpha = depthState.dockAlpha
                        }
                        .lawnchairDesktopVerticalGestures(
                            gestureKey = "tabletDockSwipeUp",
                            enabled = !uiState.isWidgetEditMode && !isActivelyDraggingHomeItem,
                            enablePullDownNotifications = false,
                            onSwipeUpDrawer = onOpenAppDrawer,
                            onDrawerDragStart = startDrawerInteractiveDrag,
                            onDrawerDragDelta = dragDrawerByDeltaPx,
                            onDrawerDragEnd = finishDrawerInteractiveDrag
                        )
                        .windowInsetsPadding(dockBottomSystemInsets)
                        .padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                if (showQuickPill) {
                    HomeQuickActionsPill(
                        hasWeather = uiState.weather != null,
                        isTimeScrubActive = showTimeScrubOverlay,
                        onOpenSpotlight = { showSpotlight = true },
                        onToggleTimeScrub = toggleTimeScrub,
                        onOpenOverview = openWorkspaceOverview
                    )
                }
                if (showScreenPill) {
                    HomeScreenSwitcherPill(
                        workspace = uiState.homeWorkspace,
                        isEditMode = uiState.isWidgetEditMode,
                        onOpenManager = { showHomeScreensManager = true },
                        homeLayoutMode = uiState.settings.homeLayoutMode,
                        horizontalPageIndex = activeHorizontalPageIndex,
                        horizontalPageCount = activeHorizontalPageCount,
                        onAddHorizontalPage = if (uiState.isWidgetEditMode && uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED) {
                            { addHorizontalPageRequestCount++ }
                        } else {
                            null
                        }
                    )
                }
                if (tabletDockVisibilityAlpha > 0.01f) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha = tabletDockVisibilityAlpha
                            translationY = tabletDockVisibilityOffsetY.toPx()
                        }
                    ) {
                        if (uiState.settings.showHomeDock) {
                            MacOsHomeDock(
                                dockConfig = uiState.settings.dockConfig,
                                favoriteKeys = uiState.drawerWorkspace.pinnedFavorites,
                                apps = uiState.launchableApps,
                                usageStats = uiState.appUsageStats,
                                recentDownloads = uiState.recentDownloads,
                                isCompactWidth = false,
                                onLaunchApp = onLaunchApp,
                                onToggleDockFavorite = onToggleDockFavorite,
                                onOpenAppInfo = onOpenAppInfo,
                                onUninstallApp = onUninstallApp,
                                onUpdateDockConfig = onUpdateDockConfig,
                                onOpenDockSettings = { showDockSettingsDialog = true },
                                onOpenDownloadsStack = {
                                    onRefreshRecentDownloads()
                                    showDownloadsStackModal = true
                                },
                                onOpenAppDrawer = onOpenAppDrawer,
                                onDrawerDragStart = if (!uiState.isWidgetEditMode && !isActivelyDraggingHomeItem) startDrawerInteractiveDrag else null,
                                onDrawerDragDelta = if (!uiState.isWidgetEditMode && !isActivelyDraggingHomeItem) dragDrawerByDeltaPx else null,
                                onDrawerDragEnd = if (!uiState.isWidgetEditMode && !isActivelyDraggingHomeItem) finishDrawerInteractiveDrag else null
                            )
                        } else {
                            val pillShape = RoundedCornerShape(999.dp)
                            Row(
                                modifier = Modifier
                                    .tactileClickable(
                                        pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                        hapticOnTap = true,
                                        showRipple = false,
                                        onClick = onOpenAppDrawer
                                    )
                                    .clip(pillShape)
                                    .background(AmbientColors.GlassPanelBg.copy(alpha = 0.56f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.16f), pillShape)
                                    .padding(horizontal = 16.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = null,
                                    tint = AmbientColors.TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Apps",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmbientColors.TextPrimary.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }
                }
            }
            }

            AnimatedVisibility(
                visible = uiState.isWidgetEditMode && !isActivelyDraggingHomeItem,
                enter = fadeIn(FlagshipMotion.sheetSpring()) +
                    slideInVertically(FlagshipMotion.sheetSpring()) { -it / 3 } +
                    scaleIn(initialScale = 0.97f, animationSpec = FlagshipMotion.sheetSpring()),
                exit = fadeOut(tween(150)) +
                    slideOutVertically(tween(150)) { -it / 3 } +
                    scaleOut(targetScale = 0.97f, animationSpec = tween(150)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .then(
                        if (pinnedStatusBarCfg != null) {
                            Modifier
                                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                                .padding(top = pinnedStatusBarOffsetDp.dp)
                        } else {
                            Modifier.windowInsetsPadding(systemTopBarInsets)
                        }
                    )
                    .offset { IntOffset(animatedShiftX.roundToPx(), animatedShiftY.roundToPx()) }
                    .padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                TopLauncherUtilityBar(
                    uiState = uiState,
                    isCompactWidth = false,
                    isShortHeight = false,
                    onOpenSettings = onOpenSettings,
                    onOpenAppDrawer = onOpenAppDrawer,
                    onOpenWidgetCatalog = onOpenWidgetCatalog,
                    onOpenShortcutPicker = { showHomeShortcutPicker = true },
                    onOpenCreateFolder = { activeHomeFolderDialog = true to null },
                    onToggleHomeDock = {
                        val next = !uiState.settings.showHomeDock
                        onSetShowHomeDock(next)
                    },
                    onOpenDockSettings = { showDockSettingsDialog = true },
                    onOpenHomeScreens = { showHomeScreensManager = true },
                    onOpenSpotlight = { showSpotlight = true },
                    onToggleTimeScrub = toggleTimeScrub,
                    isTimeScrubActive = showTimeScrubOverlay,
                    onOpenWorkspaceOverview = { showWorkspaceOverview = true },
                    showHomeLayoutToggle = true,
                    onSetHomeLayoutMode = onSetHomeLayoutMode,
                    onOpenGlobalStyle = { activeStyleTarget = WidgetStyleTarget.AllWidgets },
                    onToggleWidgetEditMode = onToggleWidgetEditMode,
                    onSetDefaultHome = onOpenDefaultHomeSettings,
                    onRegenerateAiBackdrop = openStyleStudio,
                    onRefreshWeather = onRefreshWeather,
                    onRequestLocationPermission = onRequestLocationPermission,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (pinnedStatusBarCfg != null) {
                PinnedTopAndroidStatusBar(
                    config = pinnedStatusBarCfg,
                    uiState = uiState,
                    nowMillis = nowMillis,
                    isNightPeriod = isNightPeriod,
                    isEditMode = uiState.isWidgetEditMode,
                    onOpenConfigHub = { showStatusBarExpanded = true },
                    onEnterEditMode = { onSetWidgetEditMode(true) },
                    onOpenStyle = {
                        activeStyleTarget = WidgetStyleTarget.BuiltInWeatherWidget(WeatherWidgetKind.ANDROID_STATUS_BAR)
                    },
                    onRemove = { onDisableBuiltInWidget(WeatherWidgetKind.ANDROID_STATUS_BAR) },
                    calendarEvents = uiState.calendarState.visibleEvents,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(animatedShiftX.roundToPx(), animatedShiftY.roundToPx()) }
                )
            }
        } else {
            // Mobile Phone (Portrait & Landscape) and Portrait Tablet: Clean Status / Cutout + Resizable Feed (Config & Controls only in Edit Mode)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (pinnedStatusBarCfg != null) {
                            Modifier
                        } else {
                            Modifier.windowInsetsPadding(systemTopBarInsets)
                        }
                    )
                    .offset { IntOffset(animatedShiftX.roundToPx(), animatedShiftY.roundToPx()) }
            ) {
                if (pinnedStatusBarCfg != null) {
                    PinnedTopAndroidStatusBar(
                        config = pinnedStatusBarCfg,
                        uiState = uiState,
                        nowMillis = nowMillis,
                        isNightPeriod = isNightPeriod,
                        isEditMode = uiState.isWidgetEditMode,
                        onOpenConfigHub = { showStatusBarExpanded = true },
                        onEnterEditMode = { onSetWidgetEditMode(true) },
                        onOpenStyle = {
                            activeStyleTarget = WidgetStyleTarget.BuiltInWeatherWidget(WeatherWidgetKind.ANDROID_STATUS_BAR)
                        },
                        onRemove = { onDisableBuiltInWidget(WeatherWidgetKind.ANDROID_STATUS_BAR) },
                        calendarEvents = uiState.calendarState.visibleEvents
                    )
                }

                Spacer(modifier = Modifier.height(if (pinnedStatusBarCfg != null) 4.dp else 6.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val tilt = deviceTiltState.value
                            val fgX = if (uiState.isWidgetEditMode) 0f else tilt.tiltX * 6.dp.toPx()
                            val fgY = if (uiState.isWidgetEditMode) 0f else tilt.tiltY * 4.dp.toPx()
                            scaleX = depthState.workspaceScale
                            scaleY = depthState.workspaceScale
                            alpha = depthState.workspaceAlpha
                            translationX = fgX
                            translationY = fgY
                        }
                        .then(
                            if (pinnedStatusBarCfg != null) {
                                Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                            } else Modifier
                        )
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.isWidgetEditMode && !isActivelyDraggingHomeItem,
                        enter = fadeIn(FlagshipMotion.sheetSpring()) +
                            slideInVertically(FlagshipMotion.sheetSpring()) { -it / 3 } +
                            scaleIn(initialScale = 0.97f, animationSpec = FlagshipMotion.sheetSpring()),
                        exit = fadeOut(tween(150)) +
                            slideOutVertically(tween(150)) { -it / 3 } +
                            scaleOut(targetScale = 0.97f, animationSpec = tween(150)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .zIndex(30f)
                            .padding(
                                horizontal = if (isCompactWidth) 10.dp else 14.dp,
                                vertical = if (isShortHeight) 4.dp else 6.dp
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .flagshipSheetSurface(RoundedCornerShape(18.dp), borderWidth = 0.5.dp)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            TopLauncherUtilityBar(
                                uiState = uiState,
                                isCompactWidth = isCompactWidth,
                                isShortHeight = isShortHeight,
                                onOpenSettings = onOpenSettings,
                                onOpenAppDrawer = onOpenAppDrawer,
                                onOpenWidgetCatalog = onOpenWidgetCatalog,
                                onOpenShortcutPicker = { showHomeShortcutPicker = true },
                                onOpenCreateFolder = { activeHomeFolderDialog = true to null },
                                onToggleHomeDock = {
                                    val next = !uiState.settings.showHomeDock
                                    onSetShowHomeDock(next)
                                },
                                onOpenDockSettings = { showDockSettingsDialog = true },
                                onOpenHomeScreens = { showHomeScreensManager = true },
                                onOpenSpotlight = { showSpotlight = true },
                                onToggleTimeScrub = toggleTimeScrub,
                                isTimeScrubActive = showTimeScrubOverlay,
                                onOpenWorkspaceOverview = { showWorkspaceOverview = true },
                                showHomeLayoutToggle = true,
                                onSetHomeLayoutMode = onSetHomeLayoutMode,
                                onOpenGlobalStyle = { activeStyleTarget = WidgetStyleTarget.AllWidgets },
                                onToggleWidgetEditMode = onToggleWidgetEditMode,
                                onSetDefaultHome = onOpenDefaultHomeSettings,
                                onRegenerateAiBackdrop = openStyleStudio,
                                onRefreshWeather = onRefreshWeather,
                                onRequestLocationPermission = onRequestLocationPermission,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED) {
                        val activeScreenPage = uiState.homeWorkspace.activeScreen
                        MobileHorizontalPagedWidgetsLayer(
                            uiState = uiState,
                            nowMillis = nowMillis,
                            isNightPeriod = isNightPeriod,
                            widgetHostManager = widgetHostManager,
                            isEditMode = uiState.isWidgetEditMode,
                            screenPage = activeScreenPage,
                            currentPageIndex = activeHorizontalPageIndex,
                            onPageChanged = { newPage, newCount ->
                                mobileHorizontalPageByScreen = mobileHorizontalPageByScreen + (activeScreenPage.id to newPage)
                                mobileHorizontalPageCountByScreen = mobileHorizontalPageCountByScreen + (activeScreenPage.id to newCount)
                            },
                            addPageTrigger = addHorizontalPageRequestCount,
                            onEnterEditMode = { onSetWidgetEditMode(true) },
                            onExitEditMode = { onSetWidgetEditMode(false) },
                            onExpandWeatherWidget = openWeatherExpanded,
                            gmailActions = homeGmailActions,
                            calendarActions = homeCalendarActions,
                            onOpenStyleTarget = { target -> activeStyleTarget = target },
                            onUpdateWeatherWidget = onUpdateWeatherWidget,
                            onUpdateWidget = onUpdateWidget,
                            onDisableWeatherWidget = onDisableBuiltInWidget,
                            onRemoveWidget = onRemoveAppWidgetSafely,
                            onLaunchApp = onLaunchApp,
                            onToggleDockFavorite = onToggleDockFavorite,
                            onOpenAppInfo = onOpenAppInfo,
                            onUninstallApp = onUninstallApp,
                            onRemoveHomeShortcut = onRemoveHomeShortcut,
                            onUpdateHomeShortcutPagedPosition = onUpdateHomeShortcutPagedPosition,
                            onOpenHomeFolder = { folder -> activeHomeFolderDialog = false to folder },
                            onRemoveHomeFolder = onRemoveHomeFolder,
                            onUpdateHomeFolderPagedPosition = onUpdateHomeFolderPagedPosition,
                            onMergeShortcutsIntoHomeFolder = { draggedId, targetId, xf, yf, pt, isLand ->
                                onMergeShortcutsIntoHomeFolder(
                                    draggedId,
                                    targetId,
                                    strings.defaultHomeFolderName,
                                    xf,
                                    yf,
                                    pt,
                                    isLand,
                                    true
                                )
                            },
                            onMoveShortcutIntoHomeFolder = onMoveShortcutIntoHomeFolder,
                            onSwipeDownNotifications = triggerSystemNotifications,
                            onSwipeUpDrawer = onOpenAppDrawer,
                            onDrawerDragStart = startDrawerInteractiveDrag,
                            onDrawerDragDelta = dragDrawerByDeltaPx,
                            onDrawerDragEnd = finishDrawerInteractiveDrag,
                            onPageScrollProgressChanged = { innerPagedParallax = it },
                            enableWallpaperParallax = true,
                            onActiveDragStateChange = { isActivelyDraggingHomeItem = it },
                            onDoubleTapEmptyBackground = triggerDoubleTapLock,
                            onPinchInOverview = openWorkspaceOverview,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = dockTrayClearanceDp)
                        )
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 1,
                            userScrollEnabled = !uiState.isWidgetEditMode && screens.size > 1,
                            key = { idx -> screens.getOrNull(idx)?.id ?: "screen_$idx" },
                            modifier = Modifier.fillMaxSize()
                        ) { pageIndex ->
                            val screenPage = screens.getOrNull(pageIndex) ?: return@HorizontalPager
                            MobileFreeformWidgetsLayer(
                                uiState = uiState,
                                nowMillis = nowMillis,
                                isNightPeriod = isNightPeriod,
                                widgetHostManager = widgetHostManager,
                                isEditMode = uiState.isWidgetEditMode,
                                screenPage = screenPage,
                                onEnterEditMode = { onSetWidgetEditMode(true) },
                                onExpandWeatherWidget = openWeatherExpanded,
                                gmailActions = homeGmailActions,
                                calendarActions = homeCalendarActions,
                                onOpenStyleTarget = { target -> activeStyleTarget = target },
                                onUpdateWeatherWidget = onUpdateWeatherWidget,
                                onUpdateWidget = onUpdateWidget,
                                onDisableWeatherWidget = onDisableBuiltInWidget,
                                onRemoveWidget = onRemoveAppWidgetSafely,
                                onLaunchApp = onLaunchApp,
                                onToggleDockFavorite = onToggleDockFavorite,
                                onOpenAppInfo = onOpenAppInfo,
                                onUninstallApp = onUninstallApp,
                                onRemoveHomeShortcut = onRemoveHomeShortcut,
                                onUpdateHomeShortcutMobilePosition = onUpdateHomeShortcutMobilePosition,
                                onOpenHomeFolder = { folder -> activeHomeFolderDialog = false to folder },
                                onRemoveHomeFolder = onRemoveHomeFolder,
                                onUpdateHomeFolderMobilePosition = onUpdateHomeFolderMobilePosition,
                                onMergeShortcutsIntoHomeFolder = { draggedId, targetId, xf, yf, pt, isLand ->
                                    onMergeShortcutsIntoHomeFolder(
                                        draggedId,
                                        targetId,
                                        strings.defaultHomeFolderName,
                                        xf,
                                        yf,
                                        pt,
                                        isLand,
                                        false
                                    )
                                },
                                onMoveShortcutIntoHomeFolder = onMoveShortcutIntoHomeFolder,
                                onSwipeDownNotifications = triggerSystemNotifications,
                                onSwipeUpDrawer = onOpenAppDrawer,
                                onDrawerDragStart = startDrawerInteractiveDrag,
                                onDrawerDragDelta = dragDrawerByDeltaPx,
                                onDrawerDragEnd = finishDrawerInteractiveDrag,
                                onScrollOffsetDpChanged = { mobileHomeScrollOffsetDp = it },
                                onActiveDragStateChange = { isActivelyDraggingHomeItem = it },
                                onDoubleTapEmptyBackground = triggerDoubleTapLock,
                                onPinchInOverview = openWorkspaceOverview,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = dockTrayClearanceDp)
                            )
                        }
                    }

                    if (!showTimeScrubOverlay) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .zIndex(25f)
                            .graphicsLayer {
                                scaleX = depthState.dockScale
                                scaleY = depthState.dockScale
                                alpha = depthState.dockAlpha
                            }
                            .lawnchairDesktopVerticalGestures(
                                gestureKey = "mobileDockSwipeUp",
                                enabled = !uiState.isWidgetEditMode && !isActivelyDraggingHomeItem,
                                enablePullDownNotifications = false,
                                onSwipeUpDrawer = onOpenAppDrawer,
                                onDrawerDragStart = startDrawerInteractiveDrag,
                                onDrawerDragDelta = dragDrawerByDeltaPx,
                                onDrawerDragEnd = finishDrawerInteractiveDrag
                            )
                            .windowInsetsPadding(dockBottomSystemInsets)
                            .padding(
                                start = 14.dp,
                                end = 14.dp,
                                bottom = if (isShortHeight) 8.dp else 14.dp
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showQuickPill) {
                            HomeQuickActionsPill(
                                hasWeather = uiState.weather != null,
                                isTimeScrubActive = showTimeScrubOverlay,
                                onOpenSpotlight = { showSpotlight = true },
                                onToggleTimeScrub = toggleTimeScrub,
                                onOpenOverview = openWorkspaceOverview
                            )
                        }
                        if (showScreenPill) {
                            HomeScreenSwitcherPill(
                                workspace = uiState.homeWorkspace,
                                isEditMode = uiState.isWidgetEditMode,
                                onOpenManager = { showHomeScreensManager = true },
                                homeLayoutMode = uiState.settings.homeLayoutMode,
                                horizontalPageIndex = activeHorizontalPageIndex,
                                horizontalPageCount = activeHorizontalPageCount,
                                onAddHorizontalPage = if (uiState.isWidgetEditMode && uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED) {
                                    { addHorizontalPageRequestCount++ }
                                } else {
                                    null
                                }
                            )
                        }
                        if (uiState.settings.showHomeDock) {
                            MacOsHomeDock(
                                dockConfig = uiState.settings.dockConfig,
                                favoriteKeys = uiState.drawerWorkspace.pinnedFavorites,
                                apps = uiState.launchableApps,
                                usageStats = uiState.appUsageStats,
                                recentDownloads = uiState.recentDownloads,
                                isCompactWidth = true,
                                onLaunchApp = onLaunchApp,
                                onToggleDockFavorite = onToggleDockFavorite,
                                onOpenAppInfo = onOpenAppInfo,
                                onUninstallApp = onUninstallApp,
                                onUpdateDockConfig = onUpdateDockConfig,
                                onOpenDockSettings = { showDockSettingsDialog = true },
                                onOpenDownloadsStack = {
                                    onRefreshRecentDownloads()
                                    showDownloadsStackModal = true
                                },
                                onOpenAppDrawer = onOpenAppDrawer,
                                onDrawerDragStart = if (!uiState.isWidgetEditMode && !isActivelyDraggingHomeItem) startDrawerInteractiveDrag else null,
                                onDrawerDragDelta = if (!uiState.isWidgetEditMode && !isActivelyDraggingHomeItem) dragDrawerByDeltaPx else null,
                                onDrawerDragEnd = if (!uiState.isWidgetEditMode && !isActivelyDraggingHomeItem) finishDrawerInteractiveDrag else null
                            )
                        } else {
                            val pillShape = RoundedCornerShape(999.dp)
                            // Thumb-friendly bottom App Drawer pill (tap or swipe up to open)
                            Row(
                                modifier = Modifier
                                    .tactileClickable(
                                        pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                        hapticOnTap = true,
                                        showRipple = false,
                                        onClick = onOpenAppDrawer
                                    )
                                    .clip(pillShape)
                                    .background(AmbientColors.GlassPanelBg.copy(alpha = 0.56f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.16f), pillShape)
                                    .lawnchairDesktopVerticalGestures(
                                        gestureKey = "mobileBottomAppsPill",
                                        enabled = !uiState.isWidgetEditMode && !isActivelyDraggingHomeItem,
                                        enablePullDownNotifications = false,
                                        onSwipeUpDrawer = onOpenAppDrawer,
                                        onDrawerDragStart = startDrawerInteractiveDrag,
                                        onDrawerDragDelta = dragDrawerByDeltaPx,
                                        onDrawerDragEnd = finishDrawerInteractiveDrag
                                    )
                                    .padding(horizontal = 16.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = null,
                                    tint = AmbientColors.TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Apps",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmbientColors.TextPrimary.copy(alpha = 0.92f)
                                )
                            }
                        }
                    }
                    }
                }
            }
        }

        ActiveWidgetStyleOverlay(
            styleTarget = activeStyleTarget,
            uiState = uiState,
            widgetHostManager = widgetHostManager,
            onUpdateWeatherWidget = onUpdateWeatherWidget,
            onUpdateWidget = onUpdateWidget,
            onApplyGlobalWidgetStyle = onApplyGlobalWidgetStyle,
            onResetAllWidgetStyles = onResetAllWidgetStyles,
            onRestoreWidgetStylesSnapshot = onRestoreWidgetStylesSnapshot,
            onSelectEcosystemTheme = onSelectEcosystemTheme,
            onDismiss = { activeStyleTarget = null }
        )

        if (showWidgetCatalog) {
            WidgetCatalogDialog(
                weatherWidgets = uiState.weatherWidgets,
                showHomeDock = uiState.settings.showHomeDock,
                onToggleHomeDock = { enabled ->
                    onSetShowHomeDock(enabled)
                    if (enabled && uiState.drawerWorkspace.pinnedFavorites.isEmpty()) {
                        onCloseWidgetCatalog()
                        showHomeDockPicker = true
                    }
                },
                onToggleWeatherWidget = onToggleWeatherWidget,
                onSelectCalendarVisualStyle = { style ->
                    val currentCal = uiState.weatherWidgets.firstOrNull { it.kind == WeatherWidgetKind.CALENDAR }
                        ?: WeatherWidgetKind.CALENDAR.toDefaultConfig()
                    onUpdateWeatherWidget(currentCal.copy(enabled = true, calendarVisualStyle = style))
                },
                onApplyPreset = onApplyWeatherWidgetPreset,
                onResetLayout = onResetWeatherWidgetsLayout,
                onOpenGlobalStyle = {
                    onCloseWidgetCatalog()
                    activeStyleTarget = WidgetStyleTarget.AllWidgets
                },
                onPickAndroidWidget = onPickAndroidWidget,
                onPickHomeShortcuts = { showHomeShortcutPicker = true },
                onDismiss = onCloseWidgetCatalog
            )
        }

        if (showHomeShortcutPicker) {
            val homeShortcutKeys = remember(uiState.homeShortcuts) {
                uiState.homeShortcuts.map { it.stableAppKey }.toSet()
            }
            DrawerAddAppDialog(
                pageName = "Home",
                apps = uiState.launchableApps,
                placedAppKeys = homeShortcutKeys,
                titleOverride = strings.homeShortcutsTitle,
                onPlaceApp = onToggleHomeShortcut,
                onDismiss = { showHomeShortcutPicker = false }
            )
        }

        if (showHomeDockPicker) {
            val dockKeys = remember(uiState.drawerWorkspace.pinnedFavorites) {
                uiState.drawerWorkspace.pinnedFavorites.toSet()
            }
            DrawerAddAppDialog(
                pageName = strings.homeDockChip,
                apps = uiState.launchableApps,
                placedAppKeys = dockKeys,
                titleOverride = strings.homeDockPickerTitle,
                onPlaceApp = onToggleDockFavorite,
                onDismiss = { showHomeDockPicker = false }
            )
        }

        activeHomeFolderDialog?.let { (_, existingFolder) ->
            val appsByKey = remember(uiState.launchableApps) {
                uiState.launchableApps.associateBy { it.stableKey }
            }
            DrawerFolderDialog(
                existingFolder = existingFolder?.let {
                    DrawerFolderItem(
                        id = it.id,
                        name = it.name,
                        xFraction = it.xFraction,
                        yFraction = it.yFraction,
                        appKeys = it.appKeys,
                        accentHex = it.accentHex
                    )
                },
                apps = uiState.launchableApps,
                appsByKey = appsByKey,
                onLaunchApp = onLaunchApp,
                onInspectApp = onOpenAppInfo,
                onUninstallApp = onUninstallApp,
                onSaveFolder = { folderName, appKeys, accentHex ->
                    val saved = existingFolder?.copy(
                        name = folderName,
                        appKeys = appKeys,
                        accentHex = accentHex
                    ) ?: HomeAppFolder(
                        id = "home_folder_${System.currentTimeMillis()}",
                        name = folderName,
                        appKeys = appKeys,
                        accentHex = accentHex
                    )
                    onSaveHomeFolder(saved)
                },
                onDeleteFolder = existingFolder?.let { folder ->
                    { onRemoveHomeFolder(folder.id) }
                },
                onDismiss = { activeHomeFolderDialog = null }
            )
        }

        if (showAccessibilityPrompt) {
            SystemNotificationGesturePromptDialog(
                onOpenAccessibilitySettings = {
                    showAccessibilityPrompt = false
                    onOpenAccessibilitySettings()
                },
                onDismiss = { showAccessibilityPrompt = false }
            )
        }

        if (showAiStyleStudio) {
            QuickAiStyleStudioModal(
                currentSettings = uiState.settings,
                isGenerating = uiState.aiStatus is AiGenerationStatus.Generating,
                aiDailyUsageCount = uiState.aiDailyUsageCount,
                aiDailyAutoLimit = uiState.aiDailyAutoLimit,
                onSelectStyle = { style ->
                    onSelectAiVisualStyle(style)
                    showAiStyleStudio = false
                },
                onRegenerateNow = {
                    showAiStyleStudio = false
                    onRegenerateAiBackdrop()
                },
                onDismiss = { showAiStyleStudio = false }
            )
        }

        if (uiState.launchableApps.isNotEmpty() || showAppDrawer || currentDrawerProgress > 0.005f || isInteractiveDrawerDragging) {
            AppDrawerModal(
                uiState = uiState,
                nowMillis = nowMillis,
                isNightPeriod = isNightPeriod,
                widgetHostManager = widgetHostManager,
                gmailActions = gmailActions,
                calendarActions = calendarActions,
                studioActions = studioActions,
                onLaunchApp = onLaunchApp,
                onOpenAppInfo = onOpenAppInfo,
                onUninstallApp = onUninstallApp,
                onRefreshApps = onReloadApps,
                onUpdateWorkspace = onUpdateDrawerWorkspace,
                onDeleteDrawerPage = onDeleteDrawerPage,
                onRemoveDrawerAndroidWidget = onRemoveDrawerAndroidWidget,
                onPickAndroidWidgetForPage = onPickAndroidWidgetForDrawerPage,
                onResetWorkspace = onResetDrawerWorkspace,
                onToggleHomeShortcut = onToggleHomeShortcut,
                onApplyGlobalWidgetStyle = onApplyGlobalWidgetStyle,
                homeScrollOffsetDp = if (uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED) {
                    0f
                } else {
                    mobileHomeScrollOffsetDp
                },
                homeTopInsetDp = pinnedStatusBarOffsetDp + (if (pinnedStatusBarCfg != null) 4f else 6f),
                homeHorizontalPageIndex = if (uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED) {
                    activeHorizontalPageIndex
                } else {
                    null
                },
                onDropAppToHome = onPlaceAppOnHomeFromDrawer,
                onDropAppToDock = onPinAppToDock,
                onEdgeFlipHomePage = { delta ->
                    if (uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED) {
                        val nextPage = (activeHorizontalPageIndex + delta).coerceAtLeast(0)
                        if (delta > 0 && nextPage >= activeHorizontalPageCount) {
                            addHorizontalPageRequestCount++
                            mobileHorizontalPageByScreen = mobileHorizontalPageByScreen + (activeHomeScreenId to nextPage)
                        } else if (nextPage != activeHorizontalPageIndex) {
                            mobileHorizontalPageByScreen = mobileHorizontalPageByScreen + (activeHomeScreenId to nextPage)
                        }
                    } else if (screens.size > 1) {
                        val targetIdx = (activeScreenIdx + delta).coerceIn(0, screens.lastIndex)
                        screens.getOrNull(targetIdx)?.let { targetScreen ->
                            if (targetScreen.id != activeHomeScreenId) {
                                onSelectHomeScreen(targetScreen.id)
                            }
                        }
                    }
                },
                onSelectEcosystemTheme = onSelectEcosystemTheme,
                externalOpenProgress = currentDrawerProgress,
                onInteractiveDismissDelta = dragDrawerByDeltaPx,
                onInteractiveDismissEnd = finishDrawerInteractiveDrag,
                onDragOutToHomeChanged = { isDraggingAppOutFromDrawer = it },
                onDismiss = {
                    isInteractiveDrawerDragging = false
                    isDraggingAppOutFromDrawer = false
                    interactiveDrawerProgress = 0f
                    onCloseAppDrawer()
                }
            )
        }

        if (showHomeScreensManager) {
            HomeScreensManagerDialog(
                workspace = uiState.homeWorkspace,
                homeLayoutMode = uiState.settings.homeLayoutMode,
                onSelectHomeLayoutMode = onSetHomeLayoutMode,
                onSelectScreen = onSelectHomeScreen,
                onCreateScreen = onAddHomeScreen,
                onUpdateScreenMeta = onUpdateHomeScreenMeta,
                onReorderScreen = onReorderHomeScreen,
                onDeleteScreen = onDeleteHomeScreen,
                onDismiss = { showHomeScreensManager = false }
            )
        }

        if (showDockSettingsDialog) {
            MacOsDockSettingsDialog(
                showHomeDock = uiState.settings.showHomeDock,
                dockConfig = uiState.settings.dockConfig,
                hasDownloadsAccess = uiState.recentDownloads.hasAccess,
                onToggleShowHomeDock = onSetShowHomeDock,
                onUpdateDockConfig = onUpdateDockConfig,
                onManagePinnedApps = { showHomeDockPicker = true },
                onRequestDownloadsAccess = onRequestDownloadsAccess,
                onDismiss = { showDockSettingsDialog = false }
            )
        }

        if (showDownloadsStackModal) {
            RecentDownloadsStackModal(
                recentDownloads = uiState.recentDownloads,
                dockConfig = uiState.settings.dockConfig,
                nowMillis = nowMillis,
                onOpenDownload = { item -> onOpenRecentDownload(item) },
                onRefresh = onRefreshRecentDownloads,
                onOpenSystemDownloads = { onOpenSystemDownloads() },
                onRequestDownloadsAccess = onRequestDownloadsAccess,
                onOpenDockSettings = { showDockSettingsDialog = true },
                onDismiss = { showDownloadsStackModal = false }
            )
        }

        expandedWeatherWidget?.let { expandedCfg ->
            WeatherWidgetExpandedDialog(
                initialConfig = expandedCfg,
                allWidgetConfigs = uiState.weatherWidgets,
                uiState = uiState,
                nowMillis = nowMillis,
                isNightPeriod = isNightPeriod,
                onRequestStyle = { kind ->
                    activeStyleTarget = WidgetStyleTarget.BuiltInWeatherWidget(kind)
                },
                onUpdateWeatherWidget = onUpdateWeatherWidget,
                onDismiss = { expandedWeatherWidget = null }
            )
        }

        expandedMiniTelemetryKind?.let { miniKind ->
            val liveMiniCfg = uiState.weatherWidgets.firstOrNull { it.kind == miniKind }
                ?: miniKind.toDefaultConfig()
            DeviceTelemetryExpandedDialog(
                focusedMiniConfig = liveMiniCfg,
                weather = uiState.weather,
                isNightPeriod = isNightPeriod,
                onSelectMiniVisualStyle = { visual ->
                    onUpdateWeatherWidget(liveMiniCfg.copy(miniVisualStyle = visual))
                },
                onRequestFrameStyle = {
                    activeStyleTarget = WidgetStyleTarget.BuiltInWeatherWidget(miniKind)
                },
                onDismiss = { expandedMiniTelemetryKind = null }
            )
        }

        if (showStatusBarExpanded) {
            val liveStatusCfg = uiState.weatherWidgets.firstOrNull { it.kind == WeatherWidgetKind.ANDROID_STATUS_BAR }
                ?: WeatherWidgetKind.ANDROID_STATUS_BAR.toDefaultConfig()
            StatusBarExpandedDialog(
                widgetConfig = liveStatusCfg,
                uiState = uiState,
                nowMillis = nowMillis,
                isNightPeriod = isNightPeriod,
                isEditingLauncher = uiState.isWidgetEditMode,
                onEnterLauncherEditMode = { onSetWidgetEditMode(true) },
                onUpdateStatusBarConfig = { sbCfg ->
                    onUpdateWeatherWidget(liveStatusCfg.copy(statusBarConfig = sbCfg))
                },
                onOpenNotificationSettings = onOpenNotificationSettings,
                onDismissNotification = onDismissNotification,
                onRequestFrameStyle = {
                    activeStyleTarget = WidgetStyleTarget.BuiltInWeatherWidget(WeatherWidgetKind.ANDROID_STATUS_BAR)
                },
                calendarEvents = uiState.calendarState.visibleEvents,
                onDismiss = { showStatusBarExpanded = false }
            )
        }

        expandedGmailModal?.let { gmailReq ->
            GmailInboxExpandedDialog(
                gmailState = uiState.gmailState,
                use24HourClock = uiState.settings.use24HourClock,
                nowMillis = nowMillis,
                initialSelectedMessageId = gmailReq.initialMessageId,
                openConnectSheetInitially = gmailReq.openConnectModal,
                actions = homeGmailActions,
                onRequestStyle = { kind ->
                    activeStyleTarget = WidgetStyleTarget.BuiltInWeatherWidget(kind)
                },
                onDismiss = { expandedGmailModal = null }
            )
        }

        expandedCalendarModal?.let { calReq ->
            val liveCalCfg = uiState.weatherWidgets.firstOrNull { it.kind == WeatherWidgetKind.CALENDAR }
                ?: WeatherWidgetKind.CALENDAR.toDefaultConfig()
            CalendarExpandedDialog(
                widgetConfig = liveCalCfg,
                calendarState = uiState.calendarState,
                weather = uiState.weather,
                use24HourClock = uiState.settings.use24HourClock,
                nowMillis = nowMillis,
                isNightPeriod = isNightPeriod,
                initialSelectedEpochDay = calReq.initialSelectedEpochDay,
                initialSelectedEventId = calReq.initialSelectedEventId,
                actions = homeCalendarActions,
                onSelectVisualStyle = { style ->
                    onUpdateWeatherWidget(liveCalCfg.copy(calendarVisualStyle = style))
                },
                onRequestFrameStyle = {
                    activeStyleTarget = WidgetStyleTarget.BuiltInWeatherWidget(WeatherWidgetKind.CALENDAR)
                },
                onDismiss = { expandedCalendarModal = null }
            )
        }

        AnimatedVisibility(
            visible = showTimeScrubOverlay && uiState.weather != null,
            enter = fadeIn(tween(180)) + slideInVertically(FlagshipMotion.sheetSpring()) { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(45f)
                .windowInsetsPadding(dockBottomSystemInsets)
                .padding(horizontal = if (isCompactWidth) 12.dp else 24.dp, vertical = 12.dp)
        ) {
            uiState.weather?.let { currentWeather ->
                TimeScrubSkyOverlay(
                    weather = currentWeather,
                    calendarEvents = uiState.calendarState.visibleEvents,
                    nowMillis = nowMillis,
                    offsetHours = timeScrubOffsetHours,
                    use24HourClock = uiState.settings.use24HourClock,
                    onOffsetHoursChange = { timeScrubOffsetHours = it },
                    onResetToNow = { timeScrubOffsetHours = 0f },
                    onClose = {
                        showTimeScrubOverlay = false
                        timeScrubOffsetHours = 0f
                    },
                    modifier = Modifier.widthIn(max = 560.dp)
                )
            }
        }

        if (showWorkspaceOverview) {
            WorkspaceOverviewModal(
                workspace = uiState.homeWorkspace,
                homeLayoutMode = uiState.settings.homeLayoutMode,
                activeHorizontalPageIndex = activeHorizontalPageIndex,
                horizontalPageCount = activeHorizontalPageCount,
                onSelectScreen = { screenId ->
                    onSelectHomeScreen(screenId)
                    showWorkspaceOverview = false
                },
                onSelectHorizontalPage = { pageIdx ->
                    mobileHorizontalPageByScreen = mobileHorizontalPageByScreen + (activeHomeScreenId to pageIdx)
                    showWorkspaceOverview = false
                },
                onAddScreenOrPage = {
                    if (uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED) {
                        addHorizontalPageRequestCount++
                        mobileHorizontalPageByScreen = mobileHorizontalPageByScreen + (activeHomeScreenId to activeHorizontalPageCount)
                        showWorkspaceOverview = false
                    } else {
                        showWorkspaceOverview = false
                        showHomeScreensManager = true
                    }
                },
                onDeleteScreen = onDeleteHomeScreen,
                onOpenEditMode = {
                    showWorkspaceOverview = false
                    onSetWidgetEditMode(true)
                },
                onOpenSpotlight = {
                    showWorkspaceOverview = false
                    showSpotlight = true
                },
                onDismiss = { showWorkspaceOverview = false }
            )
        }

        if (showSpotlight) {
            SpotlightSearchSheet(
                uiState = uiState,
                nowMillis = nowMillis,
                clipboardSnippets = clipboardSnippets,
                onRefreshClipboard = { clipboardMonitor.refreshFromClipboard(context) },
                onCopySnippet = { text -> clipboardMonitor.copyToClipboard(context, text) },
                onLaunchApp = { app ->
                    showSpotlight = false
                    onLaunchApp(app)
                },
                onOpenCalendarEvent = { eventId ->
                    showSpotlight = false
                    homeCalendarActions.onOpenEvent(eventId)
                },
                onInsertCalendarEvent = { title, startMillis ->
                    showSpotlight = false
                    SpotlightIntentLauncher.launchCalendarInsert(context, title, startMillis)
                },
                onOpenGmailMessage = { message ->
                    showSpotlight = false
                    homeGmailActions.onOpenEmailExpanded(message)
                },
                onOpenDownload = { item ->
                    showSpotlight = false
                    onOpenRecentDownload(item)
                },
                onDismiss = { showSpotlight = false }
            )
        }

        if (showSettingsDialog) {
            SettingsDialog(
                currentSettings = uiState.settings,
                hasLocationPermission = uiState.hasLocationPermission,
                isNotificationAccessEnabled = uiState.isNotificationAccessEnabled,
                isDefaultHomeLauncher = uiState.isDefaultHomeLauncher,
                isLiveWallpaperActiveOnLockScreen = uiState.isLiveWallpaperActiveOnLockScreen,
                aiDailyUsageCount = uiState.aiDailyUsageCount,
                aiDailyAutoLimit = uiState.aiDailyAutoLimit,
                onSaveSettings = onSaveSettings,
                onRequestLocationPermission = onRequestLocationPermission,
                onOpenNotificationListenerSettings = onOpenNotificationSettings,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onOpenDefaultHomeSettings = onOpenDefaultHomeSettings,
                onSetLiveLockWallpaper = onSetLiveLockWallpaper,
                onSyncLockScreenNow = onSyncLockScreenNow,
                onRefreshWeatherNow = onRefreshWeather,
                onSaveAndRegenerateAiBackdrop = onSaveAndRegenerateAiBackdrop,
                onDismiss = onCloseSettings
            )
        }
    }
    }
}

internal fun shouldAutoHideDockForSystemTaskbar(
    isTabletOrDesktopCanvas: Boolean,
    visibleNavBarBottomDp: Float,
    isEditMode: Boolean
): Boolean = isTabletOrDesktopCanvas && !isEditMode && visibleNavBarBottomDp >= 44f

@Composable
private fun HomeQuickActionsPill(
    hasWeather: Boolean,
    isTimeScrubActive: Boolean,
    onOpenSpotlight: () -> Unit,
    onToggleTimeScrub: () -> Unit,
    onOpenOverview: () -> Unit
) {
    val pt = isPortuguese(currentComposeLocale())
    val pillShape = RoundedCornerShape(999.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .tactileClickable(
                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                    hapticOnTap = true,
                    showRipple = false,
                    onClick = onOpenSpotlight
                )
                .clip(pillShape)
                .background(AmbientColors.GlassPanelBg.copy(alpha = 0.56f))
                .border(0.5.dp, Color.White.copy(alpha = 0.16f), pillShape)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = if (pt) "Buscar no Spotlight" else "Spotlight Search",
                tint = AmbientColors.AccentSky,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (pt) "Buscar" else "Search",
                style = MaterialTheme.typography.labelMedium,
                color = AmbientColors.TextPrimary.copy(alpha = 0.90f),
                maxLines = 1
            )
        }
        if (hasWeather) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .tactileClickable(
                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                        hapticOnTap = true,
                        showRipple = false,
                        onClick = onToggleTimeScrub
                    )
                    .clip(CircleShape)
                    .background(
                        if (isTimeScrubActive) AmbientColors.AccentWarm.copy(alpha = 0.24f)
                        else AmbientColors.GlassPanelBg.copy(alpha = 0.56f)
                    )
                    .border(
                        0.5.dp,
                        if (isTimeScrubActive) AmbientColors.AccentWarm.copy(alpha = 0.55f)
                        else Color.White.copy(alpha = 0.16f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = if (pt) "Linha do tempo 48h" else "48h Time-Scrub Sky",
                    tint = if (isTimeScrubActive) AmbientColors.AccentWarm else AmbientColors.AccentSky,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .tactileClickable(
                    pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                    hapticOnTap = true,
                    showRipple = false,
                    onClick = onOpenOverview
                )
                .clip(CircleShape)
                .background(AmbientColors.GlassPanelBg.copy(alpha = 0.56f))
                .border(0.5.dp, Color.White.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.GridView,
                contentDescription = if (pt) "Visão geral de páginas" else "Workspace Overview",
                tint = AmbientColors.TextPrimary.copy(alpha = 0.88f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun TopLauncherUtilityBar(
    uiState: DashboardUiState,
    isCompactWidth: Boolean,
    isShortHeight: Boolean,
    onOpenSettings: () -> Unit,
    onOpenAppDrawer: () -> Unit,
    onOpenWidgetCatalog: () -> Unit,
    onOpenShortcutPicker: () -> Unit,
    onOpenCreateFolder: () -> Unit = {},
    onToggleHomeDock: () -> Unit = {},
    onOpenDockSettings: () -> Unit = {},
    onOpenHomeScreens: () -> Unit = {},
    onOpenSpotlight: () -> Unit = {},
    onToggleTimeScrub: () -> Unit = {},
    isTimeScrubActive: Boolean = false,
    onOpenWorkspaceOverview: () -> Unit = {},
    showHomeLayoutToggle: Boolean = false,
    onSetHomeLayoutMode: (HomeLayoutMode) -> Unit = {},
    onOpenGlobalStyle: () -> Unit,
    onToggleWidgetEditMode: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onRegenerateAiBackdrop: () -> Unit,
    onRefreshWeather: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = rememberAppStrings()
    val weather = uiState.weather
    val useMinimalMobileBar = isCompactWidth || isShortHeight
    val hasAnyEditableHomeItem = uiState.boundWidgets.isNotEmpty() ||
        uiState.weatherWidgets.any { it.enabled } ||
        uiState.homeShortcuts.isNotEmpty() ||
        uiState.homeFolders.isNotEmpty()
    val buttonSize = if (useMinimalMobileBar) 32.dp else 40.dp
    val iconSize = if (useMinimalMobileBar) 16.dp else 20.dp
    var showQuickActionsMenu by remember { mutableStateOf(false) }
    var dismissedNoticeMessage by remember { mutableStateOf<String?>(null) }

    @Composable
    fun actionChips() {
        TopBarPillChip(
            label = strings.addWidgetChip,
            textColor = AmbientColors.AccentSky,
            onClick = onOpenWidgetCatalog
        )

        TopBarPillChip(
            label = strings.addAppShortcutChip,
            textColor = AmbientColors.AccentWarm,
            onClick = onOpenShortcutPicker
        )

        TopBarPillChip(
            icon = Icons.Rounded.CreateNewFolder,
            label = strings.addFolderChip,
            iconTint = AmbientColors.AccentSky,
            textColor = AmbientColors.TextPrimary,
            onClick = onOpenCreateFolder
        )

        TopBarPillChip(
            icon = Icons.Rounded.Layers,
            label = strings.homeScreensChip,
            iconTint = AmbientColors.AccentSky,
            textColor = AmbientColors.TextPrimary,
            onClick = onOpenHomeScreens
        )
        val pt = isPortuguese(currentComposeLocale())
        TopBarPillChip(
            icon = Icons.Rounded.Search,
            label = if (pt) "Spotlight" else "Spotlight",
            iconTint = AmbientColors.AccentSky,
            textColor = AmbientColors.TextPrimary,
            onClick = onOpenSpotlight
        )
        if (weather != null) {
            TopBarPillChip(
                icon = Icons.Rounded.Schedule,
                label = if (pt) "Céu 48h" else "48h Sky",
                iconTint = if (isTimeScrubActive) AmbientColors.AccentWarm else AmbientColors.AccentSky,
                textColor = AmbientColors.TextPrimary,
                active = isTimeScrubActive,
                onClick = onToggleTimeScrub
            )
        }
        TopBarPillChip(
            icon = Icons.Rounded.GridView,
            label = if (pt) "Visão Geral" else "Overview",
            iconTint = AmbientColors.AccentSky,
            textColor = AmbientColors.TextPrimary,
            onClick = onOpenWorkspaceOverview
        )
        if (showHomeLayoutToggle) {
            val isPagedLayout = uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED
            TopBarPillChip(
                icon = if (isPagedLayout) Icons.Rounded.ViewCarousel else Icons.Rounded.ViewStream,
                label = if (isPortuguese(currentComposeLocale())) {
                    if (isPagedLayout) "Páginas" else "Vertical"
                } else {
                    if (isPagedLayout) "Paged" else "Vertical"
                },
                iconTint = AmbientColors.AccentSky,
                textColor = AmbientColors.TextPrimary,
                active = isPagedLayout,
                onClick = {
                    onSetHomeLayoutMode(
                        if (isPagedLayout) HomeLayoutMode.VERTICAL_SCROLL else HomeLayoutMode.HORIZONTAL_PAGED
                    )
                }
            )
        }

        TopBarPillChip(
            icon = Icons.Rounded.ViewCarousel,
            label = strings.homeDockChip,
            iconTint = if (uiState.settings.showHomeDock) AmbientColors.AccentSky else AmbientColors.TextSecondary,
            textColor = AmbientColors.TextPrimary,
            active = uiState.settings.showHomeDock,
            onClick = onOpenDockSettings
        )

        if (hasAnyEditableHomeItem) {
            TopBarPillChip(
                icon = Icons.Rounded.Palette,
                label = strings.styleAllWidgetsChip,
                iconTint = AmbientColors.AccentWarm,
                textColor = AmbientColors.TextPrimary,
                onClick = onOpenGlobalStyle
            )
            TopBarPillChip(
                icon = Icons.Rounded.Edit,
                label = if (uiState.isWidgetEditMode) strings.finishEditingChip else strings.editWidgetsChip,
                iconTint = if (uiState.isWidgetEditMode) AmbientColors.AccentWarm else AmbientColors.TextSecondary,
                textColor = AmbientColors.TextPrimary,
                active = uiState.isWidgetEditMode,
                onClick = onToggleWidgetEditMode
            )
        }

        if (!uiState.isDefaultHomeLauncher) {
            TopBarPillChip(
                icon = Icons.Rounded.Home,
                label = strings.setHomeChip,
                iconTint = AmbientColors.AccentWarm,
                textColor = AmbientColors.AccentWarm,
                warmBorder = true,
                onClick = onSetDefaultHome
            )
        }
    }

    @Composable
    fun locationChip(maxWidthDp: Int) {
        val chipShape = RoundedCornerShape(999.dp)
        Row(
            modifier = Modifier
                .widthIn(max = maxWidthDp.dp)
                .tactileClickable(
                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                    hapticOnTap = true,
                    showRipple = false,
                    onClick = onRefreshWeather
                )
                .clip(chipShape)
                .background(Color.Black.copy(alpha = 0.24f))
                .border(0.5.dp, Color.White.copy(alpha = 0.16f), chipShape)
                .padding(
                    horizontal = if (useMinimalMobileBar) 10.dp else 14.dp,
                    vertical = if (useMinimalMobileBar) 5.5.dp else 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = AmbientColors.AccentSky,
                modifier = Modifier.size(if (useMinimalMobileBar) 13.dp else 15.dp)
            )
            Text(
                text = weather?.let {
                    if (it.countryCode.isNotBlank()) "${it.cityName}, ${it.countryCode}" else it.cityName
                } ?: strings.locationPending,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = if (useMinimalMobileBar) 12.sp else 13.5.sp
                ),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (uiState.syncStatus is WeatherSyncStatus.Syncing) {
                CircularProgressIndicator(
                    color = AmbientColors.AccentSky,
                    strokeWidth = 1.75.dp,
                    modifier = Modifier.size(if (useMinimalMobileBar) 12.dp else 14.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = strings.refreshWeatherContentDesc,
                    tint = AmbientColors.TextMuted.copy(alpha = 0.80f),
                    modifier = Modifier.size(if (useMinimalMobileBar) 13.dp else 14.dp)
                )
            }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (useMinimalMobileBar) 4.dp else 8.dp)
    ) {
        if (useMinimalMobileBar) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                locationChip(maxWidthDp = if (isCompactWidth) 168 else 240)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (uiState.settings.enableAiBackdrop) {
                        val isGeneratingAi = uiState.aiStatus is AiGenerationStatus.Generating
                        val hasAiNotice = uiState.aiStatus is AiGenerationStatus.Error ||
                            uiState.aiStatus is AiGenerationStatus.DailyAutoLimitReached
                        Box {
                            Box(
                                modifier = Modifier
                                    .size(buttonSize)
                                    .tactileClickable(
                                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                                        hapticOnTap = true,
                                        showRipple = false,
                                        onClick = {
                                            if (uiState.hasEffectiveOpenAiKey) {
                                                onRegenerateAiBackdrop()
                                            } else {
                                                onOpenSettings()
                                            }
                                        }
                                    )
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.24f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isGeneratingAi) {
                                    CircularProgressIndicator(
                                        color = AmbientColors.AccentWarm,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = strings.aiSceneChip,
                                        tint = AmbientColors.AccentWarm,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }
                            }
                            if (hasAiNotice && !isGeneratingAi) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 3.dp, end = 3.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AmbientColors.AccentWarm)
                                        .border(1.dp, Color.Black.copy(alpha = 0.65f), CircleShape)
                                )
                            }
                        }
                    }

                    if (uiState.isWidgetEditMode) {
                        TopBarPillChip(
                            icon = Icons.Rounded.Check,
                            label = strings.finishEditingChip,
                            iconTint = AmbientColors.AccentWarm,
                            textColor = AmbientColors.TextPrimary,
                            active = true,
                            onClick = onToggleWidgetEditMode
                        )
                    } else {
                        Box {
                            TopBarCircleIconButton(
                                icon = Icons.Rounded.Add,
                                contentDescription = strings.moreActionsContentDesc,
                                tint = AmbientColors.AccentSky,
                                buttonSize = buttonSize,
                                iconSize = iconSize,
                                onClick = { showQuickActionsMenu = true }
                            )
                            DropdownMenu(
                                expanded = showQuickActionsMenu,
                                onDismissRequest = { showQuickActionsMenu = false },
                                containerColor = AmbientColors.DialogSurface
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = AmbientColors.AccentSky)
                                    },
                                    text = { Text(strings.addWidgetChip, color = AmbientColors.TextPrimary) },
                                    onClick = {
                                        showQuickActionsMenu = false
                                        onOpenWidgetCatalog()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = AmbientColors.AccentWarm)
                                    },
                                    text = { Text(strings.addAppShortcutAction, color = AmbientColors.TextPrimary) },
                                    onClick = {
                                        showQuickActionsMenu = false
                                        onOpenShortcutPicker()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = AmbientColors.AccentSky)
                                    },
                                    text = { Text(strings.addFolderAction, color = AmbientColors.TextPrimary) },
                                    onClick = {
                                        showQuickActionsMenu = false
                                        onOpenCreateFolder()
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = AmbientColors.AccentSky)
                                    },
                                    text = { Text(strings.homeScreensChip, color = AmbientColors.TextPrimary) },
                                    onClick = {
                                        showQuickActionsMenu = false
                                        onOpenHomeScreens()
                                    }
                                )
                                if (showHomeLayoutToggle) {
                                    val isPagedLayout = uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isPagedLayout) Icons.Rounded.ViewStream else Icons.Rounded.ViewCarousel,
                                                contentDescription = null,
                                                tint = AmbientColors.AccentSky
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = if (isPortuguese(currentComposeLocale())) {
                                                    if (isPagedLayout) "Usar Home Vertical" else "Usar Home Paginada"
                                                } else {
                                                    if (isPagedLayout) "Switch to Vertical Home" else "Switch to Paged Home"
                                                },
                                                color = AmbientColors.TextPrimary
                                            )
                                        },
                                        onClick = {
                                            showQuickActionsMenu = false
                                            onSetHomeLayoutMode(
                                                if (isPagedLayout) HomeLayoutMode.VERTICAL_SCROLL else HomeLayoutMode.HORIZONTAL_PAGED
                                            )
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.ViewCarousel,
                                            contentDescription = null,
                                            tint = if (uiState.settings.showHomeDock) AmbientColors.AccentWarm else AmbientColors.AccentSky
                                        )
                                    },
                                    text = {
                                        Text(
                                            strings.dockSettingsAction,
                                            color = AmbientColors.TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showQuickActionsMenu = false
                                        onOpenDockSettings()
                                    }
                                )
                                if (hasAnyEditableHomeItem) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = AmbientColors.AccentWarm)
                                        },
                                        text = { Text(strings.styleAllWidgetsAction, color = AmbientColors.TextPrimary) },
                                        onClick = {
                                            showQuickActionsMenu = false
                                            onOpenGlobalStyle()
                                        }
                                    )
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = AmbientColors.TextSecondary)
                                        },
                                        text = { Text(strings.editWidgetsAction, color = AmbientColors.TextPrimary) },
                                        onClick = {
                                            showQuickActionsMenu = false
                                            onToggleWidgetEditMode()
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = AmbientColors.TextSecondary)
                                    },
                                    text = { Text(strings.appsTitle, color = AmbientColors.TextPrimary) },
                                    onClick = {
                                        showQuickActionsMenu = false
                                        onOpenAppDrawer()
                                    }
                                )
                                if (!uiState.isDefaultHomeLauncher) {
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Home, contentDescription = null, tint = AmbientColors.AccentWarm)
                                        },
                                        text = { Text(strings.setHomeChip, color = AmbientColors.AccentWarm) },
                                        onClick = {
                                            showQuickActionsMenu = false
                                            onSetDefaultHome()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    TopBarCircleIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = strings.settingsContentDesc,
                        tint = AmbientColors.TextPrimary.copy(alpha = 0.86f),
                        buttonSize = buttonSize,
                        iconSize = iconSize,
                        onClick = onOpenSettings
                    )
                }
            }

            if (uiState.isWidgetEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TopBarPillChip(
                        label = strings.addWidgetChip,
                        textColor = AmbientColors.AccentSky,
                        onClick = onOpenWidgetCatalog
                    )
                    TopBarPillChip(
                        label = strings.addAppShortcutAction,
                        textColor = AmbientColors.AccentWarm,
                        onClick = onOpenShortcutPicker
                    )
                    TopBarPillChip(
                        icon = Icons.Rounded.CreateNewFolder,
                        label = strings.addFolderChip,
                        iconTint = AmbientColors.AccentSky,
                        textColor = AmbientColors.TextPrimary,
                        onClick = onOpenCreateFolder
                    )
                    TopBarPillChip(
                        icon = Icons.Rounded.Layers,
                        label = strings.homeScreensChip,
                        iconTint = AmbientColors.AccentSky,
                        textColor = AmbientColors.TextPrimary,
                        onClick = onOpenHomeScreens
                    )
                    val ptMobile = isPortuguese(currentComposeLocale())
                    TopBarPillChip(
                        icon = Icons.Rounded.Search,
                        label = "Spotlight",
                        iconTint = AmbientColors.AccentSky,
                        textColor = AmbientColors.TextPrimary,
                        onClick = onOpenSpotlight
                    )
                    if (weather != null) {
                        TopBarPillChip(
                            icon = Icons.Rounded.Schedule,
                            label = if (ptMobile) "Céu 48h" else "48h Sky",
                            iconTint = if (isTimeScrubActive) AmbientColors.AccentWarm else AmbientColors.AccentSky,
                            textColor = AmbientColors.TextPrimary,
                            active = isTimeScrubActive,
                            onClick = onToggleTimeScrub
                        )
                    }
                    TopBarPillChip(
                        icon = Icons.Rounded.GridView,
                        label = if (ptMobile) "Visão Geral" else "Overview",
                        iconTint = AmbientColors.AccentSky,
                        textColor = AmbientColors.TextPrimary,
                        onClick = onOpenWorkspaceOverview
                    )
                    if (showHomeLayoutToggle) {
                        val isPagedLayout = uiState.settings.homeLayoutMode == HomeLayoutMode.HORIZONTAL_PAGED
                        TopBarPillChip(
                            icon = if (isPagedLayout) Icons.Rounded.ViewCarousel else Icons.Rounded.ViewStream,
                            label = if (isPortuguese(currentComposeLocale())) {
                                if (isPagedLayout) "Páginas" else "Vertical"
                            } else {
                                if (isPagedLayout) "Paged" else "Vertical"
                            },
                            iconTint = AmbientColors.AccentSky,
                            textColor = AmbientColors.TextPrimary,
                            active = isPagedLayout,
                            onClick = {
                                onSetHomeLayoutMode(
                                    if (isPagedLayout) HomeLayoutMode.VERTICAL_SCROLL else HomeLayoutMode.HORIZONTAL_PAGED
                                )
                            }
                        )
                    }
                    TopBarPillChip(
                        icon = Icons.Rounded.ViewCarousel,
                        label = strings.homeDockChip,
                        iconTint = if (uiState.settings.showHomeDock) AmbientColors.AccentSky else AmbientColors.TextSecondary,
                        textColor = AmbientColors.TextPrimary,
                        active = uiState.settings.showHomeDock,
                        onClick = onOpenDockSettings
                    )
                    if (hasAnyEditableHomeItem) {
                        TopBarPillChip(
                            icon = Icons.Rounded.Palette,
                            label = strings.styleAllWidgetsChip,
                            iconTint = AmbientColors.AccentWarm,
                            textColor = AmbientColors.TextPrimary,
                            onClick = onOpenGlobalStyle
                        )
                    }
                    if (!uiState.isDefaultHomeLauncher) {
                        TopBarPillChip(
                            icon = Icons.Rounded.Home,
                            label = strings.setHomeChip,
                            iconTint = AmbientColors.AccentWarm,
                            textColor = AmbientColors.AccentWarm,
                            warmBorder = true,
                            onClick = onSetDefaultHome
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TopBarCircleIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = strings.settingsContentDesc,
                        tint = AmbientColors.TextPrimary.copy(alpha = 0.86f),
                        buttonSize = buttonSize,
                        iconSize = iconSize,
                        onClick = onOpenSettings
                    )
                    TopBarCircleIconButton(
                        icon = Icons.Rounded.Apps,
                        contentDescription = strings.appsContentDesc,
                        tint = AmbientColors.TextPrimary.copy(alpha = 0.86f),
                        buttonSize = buttonSize,
                        iconSize = iconSize,
                        onClick = onOpenAppDrawer
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        actionChips()
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.settings.enableAiBackdrop) {
                        val isGeneratingAi = uiState.aiStatus is AiGenerationStatus.Generating
                        val aiChipShape = RoundedCornerShape(999.dp)
                        Row(
                            modifier = Modifier
                                .tactileClickable(
                                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                    hapticOnTap = true,
                                    showRipple = false,
                                    onClick = {
                                        if (uiState.hasEffectiveOpenAiKey) {
                                            onRegenerateAiBackdrop()
                                        } else {
                                            onOpenSettings()
                                        }
                                    }
                                )
                                .clip(aiChipShape)
                                .background(Color.Black.copy(alpha = 0.26f))
                                .border(0.5.dp, Color.White.copy(alpha = 0.16f), aiChipShape)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isGeneratingAi) {
                                CircularProgressIndicator(
                                    color = AmbientColors.AccentWarm,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = strings.generatingAiScene,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmbientColors.AccentWarm,
                                    maxLines = 1
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = strings.aiSceneChip,
                                    tint = AmbientColors.AccentWarm,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = strings.aiSceneChip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmbientColors.TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    locationChip(maxWidthDp = 260)
                }
            }
        }

        // Actionable transient status card/banners (only visible when needed)
        if (weather == null && uiState.syncStatus != WeatherSyncStatus.Syncing) {
            WeatherPlaceholderStatus(
                syncStatus = uiState.syncStatus,
                onOpenSettings = onOpenSettings,
                onRequestLocationPermission = onRequestLocationPermission
            )
        } else if (weather != null &&
            uiState.syncStatus !is WeatherSyncStatus.Synced &&
            uiState.syncStatus !is WeatherSyncStatus.Idle &&
            uiState.syncStatus !is WeatherSyncStatus.Syncing
        ) {
            SyncWarningBanner(
                syncStatus = uiState.syncStatus,
                onOpenSettings = onOpenSettings,
                onRequestLocationPermission = onRequestLocationPermission
            )
        }

        if (uiState.settings.enableAiBackdrop) {
            val statusNotice: Pair<String, () -> Unit>? = when (val status = uiState.aiStatus) {
                is AiGenerationStatus.Error -> status.message to onOpenSettings
                is AiGenerationStatus.DailyAutoLimitReached -> {
                    strings.aiDailyLimitBannerFmt(status.usedCount, status.limit) to onRegenerateAiBackdrop
                }
                else -> null
            }
            if (statusNotice != null && statusNotice.first != dismissedNoticeMessage) {
                val (message, onTap) = statusNotice
                Row(
                    modifier = Modifier
                        .tactileClickable(
                            pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onTap
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.34f))
                        .border(0.5.dp, AmbientColors.AccentWarm.copy(alpha = 0.36f), RoundedCornerShape(10.dp))
                        .padding(start = 10.dp, end = 6.dp, top = 4.5.dp, bottom = 4.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = AmbientColors.AccentWarm,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closeContentDesc,
                        tint = AmbientColors.TextMuted,
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .clickable { dismissedNoticeMessage = message }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBarCircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    tint: Color,
    buttonSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val themeSpec = AmbientColors.currentSpec
    val circleShape = if (themeSpec.iconCornerRadiusDp <= 6) RoundedCornerShape(themeSpec.iconCornerRadiusDp.dp) else CircleShape
    Box(
        modifier = Modifier
            .size(buttonSize)
            .tactileClickable(
                pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(circleShape)
            .background(AmbientColors.GlassPanelBg.copy(alpha = 0.62f))
            .border(0.5.dp, Color.White.copy(alpha = 0.16f), circleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun TopBarPillChip(
    label: String,
    textColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    iconTint: Color = textColor,
    active: Boolean = false,
    warmBorder: Boolean = false,
    onClick: () -> Unit
) {
    val chipShape = RoundedCornerShape(999.dp)
    val background = when {
        active -> AmbientColors.AccentWarm.copy(alpha = 0.22f)
        warmBorder -> AmbientColors.AccentWarm.copy(alpha = 0.16f)
        else -> AmbientColors.GlassPanelBg.copy(alpha = 0.62f)
    }
    val borderColor = when {
        warmBorder || active -> AmbientColors.AccentWarm.copy(alpha = 0.44f)
        else -> Color.White.copy(alpha = 0.15f)
    }
    Row(
        modifier = Modifier
            .tactileClickable(
                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(chipShape)
            .background(background)
            .border(width = 0.5.dp, color = borderColor, shape = chipShape)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun WeatherPlaceholderStatus(
    syncStatus: WeatherSyncStatus,
    onOpenSettings: () -> Unit,
    onRequestLocationPermission: () -> Unit
) {
    val strings = rememberAppStrings()
    Column(
        modifier = Modifier
            .widthIn(max = 520.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.36f))
            .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (syncStatus) {
            WeatherSyncStatus.MissingApiKey -> {
                Text(
                    text = strings.configureOpenWeatherTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = AmbientColors.TextPrimary
                )
                Text(
                    text = strings.configureOpenWeatherSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.TextSecondary
                )
                Button(
                    onClick = onOpenSettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmbientColors.AccentSky.copy(alpha = 0.24f),
                        contentColor = AmbientColors.TextPrimary
                    )
                ) {
                    Text(strings.openSettingsButton)
                }
            }

            WeatherSyncStatus.LocationPermissionRequired -> {
                Text(
                    text = strings.locationPermissionRequiredTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = AmbientColors.TextPrimary
                )
                Text(
                    text = strings.locationPermissionRequiredSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AmbientColors.TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRequestLocationPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmbientColors.AccentSky.copy(alpha = 0.24f),
                            contentColor = AmbientColors.TextPrimary
                        )
                    ) {
                        Text(strings.allowGpsButton)
                    }
                    TextButton(onClick = onOpenSettings) {
                        Text(strings.setCityButton, color = AmbientColors.TextPrimary)
                    }
                }
            }

            is WeatherSyncStatus.Error -> {
                Text(
                    text = syncStatus.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmbientColors.AccentWarm
                )
                TextButton(onClick = onOpenSettings) {
                    Text(strings.checkSettingsButton, color = AmbientColors.AccentSky)
                }
            }

            else -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = AmbientColors.AccentSky,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.syncingWeatherMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmbientColors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncWarningBanner(
    syncStatus: WeatherSyncStatus,
    onOpenSettings: () -> Unit,
    onRequestLocationPermission: () -> Unit
) {
    val strings = rememberAppStrings()
    val message = when (syncStatus) {
        WeatherSyncStatus.MissingApiKey -> strings.missingApiKeyBanner
        WeatherSyncStatus.LocationPermissionRequired -> strings.locationPendingBanner
        is WeatherSyncStatus.Error -> syncStatus.message
        else -> return
    }

    Row(
        modifier = Modifier
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = {
                    if (syncStatus == WeatherSyncStatus.LocationPermissionRequired) {
                        onRequestLocationPermission()
                    } else {
                        onOpenSettings()
                    }
                }
            )
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .border(0.5.dp, AmbientColors.AccentWarm.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = AmbientColors.AccentWarm
        )
    }
}

@Composable
private fun SystemNotificationGesturePromptDialog(
    onOpenAccessibilitySettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val panelShape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA6040812))
            .displayCutoutPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .flagshipSheetSurface(panelShape, borderWidth = 0.75.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = AmbientColors.AccentSky,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (pt) "Gestos de Acessibilidade" else "Accessibility Gestures",
                    style = MaterialTheme.typography.titleMedium,
                    color = AmbientColors.TextPrimary
                )
            }

            Text(
                text = if (pt) {
                    "Para abrir as notificações ao deslizar para baixo ou bloquear a tela com toque duplo na tela inicial, ative \"Ambient Weather Swipe Gestures\" nas configurações de Acessibilidade."
                } else {
                    "To pull down notifications on swipe-down or lock the screen with a double-tap on Home, enable \"Ambient Weather Swipe Gestures\" in Accessibility settings."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = AmbientColors.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(strings.cancelButton, color = AmbientColors.TextSecondary)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = onOpenAccessibilitySettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmbientColors.AccentSky,
                        contentColor = AmbientColors.DeepNightNavy
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (pt) "Abrir Acessibilidade" else "Open Accessibility")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickAiStyleStudioModal(
    currentSettings: LauncherSettings,
    isGenerating: Boolean,
    aiDailyUsageCount: Int,
    aiDailyAutoLimit: Int,
    onSelectStyle: (com.ambient.weatherlauncher.data.model.AiVisualStyle) -> Unit,
    onRegenerateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val panelShape = RoundedCornerShape(28.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .displayCutoutPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .heightIn(max = 640.dp)
                .flagshipSheetSurface(panelShape, borderWidth = 0.75.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = AmbientColors.AccentWarm,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = if (pt) "Estúdio de Estilos IA" else "AI Scene Art Styles",
                            style = MaterialTheme.typography.titleLarge,
                            color = AmbientColors.TextPrimary
                        )
                        Text(
                            text = if (pt) {
                                "Cenas salvas por 15 dias por local e clima"
                            } else {
                                "Scenes are cached for 15 days per place & weather"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AmbientColors.TextMuted
                        )
                        Text(
                            text = strings.aiDailyUsageSummaryFmt(aiDailyUsageCount, aiDailyAutoLimit),
                            style = MaterialTheme.typography.labelSmall,
                            color = AmbientColors.AccentSky
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closeSettingsContentDesc,
                        tint = AmbientColors.TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                AiVisualStyleSelectorGrid(
                    selectedStyle = currentSettings.aiVisualStyle,
                    onSelectStyle = onSelectStyle,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onRegenerateNow,
                    enabled = !isGenerating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmbientColors.AccentWarm.copy(alpha = 0.24f),
                        contentColor = AmbientColors.AccentWarm
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.generateNewAiSceneButton, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                TextButton(onClick = onDismiss) {
                    Text(strings.doneButton, color = AmbientColors.AccentSky)
                }
            }
        }
    }
}
