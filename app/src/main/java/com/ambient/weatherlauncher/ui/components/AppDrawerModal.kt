package com.ambient.weatherlauncher.ui.components

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewSidebar
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ambient.weatherlauncher.data.model.AppCategory
import com.ambient.weatherlauncher.data.model.AppSortOrder
import com.ambient.weatherlauncher.data.model.AppUsageStat
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.ContextualPredictionStrip
import com.ambient.weatherlauncher.data.model.predictContextualApps
import com.ambient.weatherlauncher.data.model.readCurrentPredictionContext
import com.ambient.weatherlauncher.data.model.DrawerAppItem
import com.ambient.weatherlauncher.data.model.DrawerBuiltInWidgetType
import com.ambient.weatherlauncher.data.model.DrawerCatalogLayout
import com.ambient.weatherlauncher.data.model.DrawerCommandWidgetItem
import com.ambient.weatherlauncher.data.model.DrawerFolderItem
import com.ambient.weatherlauncher.data.model.DrawerDragDropZone
import com.ambient.weatherlauncher.data.model.DrawerIconStyle
import com.ambient.weatherlauncher.data.model.DrawerPageConfig
import com.ambient.weatherlauncher.data.model.DrawerViewMode
import com.ambient.weatherlauncher.data.model.DrawerWeatherWidgetItem
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceConfig
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.HomeShortcutPoint
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.NiagaraDrawerRow
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetThemeStyleSpec
import com.ambient.weatherlauncher.data.model.buildNiagaraDrawerRows
import com.ambient.weatherlauncher.data.model.computeAdditionalNotchTopPaddingDp
import com.ambient.weatherlauncher.data.model.computeAlphabetWaveOffsetDp
import com.ambient.weatherlauncher.data.model.computeDrawerDragHomeDropCoords
import com.ambient.weatherlauncher.data.model.computeWorkspaceDepthState
import com.ambient.weatherlauncher.data.model.evaluateQuickMathExpression
import com.ambient.weatherlauncher.data.model.resolveDrawerDragDropZone
import com.ambient.weatherlauncher.data.model.resolveDrawerEdgePageFlipDirection
import com.ambient.weatherlauncher.ui.drawer.ActiveDrawerWidgetStyleOverlay
import com.ambient.weatherlauncher.ui.drawer.AppBitmapIcon
import com.ambient.weatherlauncher.ui.drawer.AppDossierInspectorDialog
import com.ambient.weatherlauncher.ui.drawer.DrawerAddAppDialog
import com.ambient.weatherlauncher.ui.drawer.DrawerAppearanceDialog
import com.ambient.weatherlauncher.ui.drawer.DrawerDragToHomeCallbacks
import com.ambient.weatherlauncher.ui.drawer.DrawerFolderDialog
import com.ambient.weatherlauncher.ui.drawer.DrawerSpatialCanvas
import com.ambient.weatherlauncher.ui.drawer.DrawerStyleDialogTarget
import com.ambient.weatherlauncher.ui.drawer.DrawerWidgetStudioDialog
import com.ambient.weatherlauncher.ui.drawer.LocalDrawerDragToHomeCallbacks
import com.ambient.weatherlauncher.ui.drawer.StudioAiOrganizerDialog
import com.ambient.weatherlauncher.ui.drawer.StudioOrganizerActions
import com.ambient.weatherlauncher.ui.drawer.StylizedAppTile
import com.ambient.weatherlauncher.ui.drawer.drawerAppGesture
import com.ambient.weatherlauncher.ui.drawer.rememberAppIconBitmap
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.EcosystemThemeStudioDialog
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.liquidGlassSurface
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import com.ambient.weatherlauncher.ui.theme.visualSpec
import com.ambient.weatherlauncher.ui.widgets.DeviceTelemetryExpandedDialog
import com.ambient.weatherlauncher.ui.widgets.GmailInboxExpandedDialog
import com.ambient.weatherlauncher.ui.widgets.GmailWidgetActions
import com.ambient.weatherlauncher.ui.widgets.CalendarExpandedDialog
import com.ambient.weatherlauncher.ui.widgets.CalendarWidgetActions
import com.ambient.weatherlauncher.ui.widgets.StatusBarExpandedDialog
import com.ambient.weatherlauncher.ui.widgets.WeatherWidgetExpandedDialog
import com.ambient.weatherlauncher.ui.widgets.WidgetHostManager
import com.ambient.weatherlauncher.viewmodel.DashboardUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class InspectedAppTarget(
    val app: LaunchableApp,
    val placement: DrawerAppItem?
)

private data class DrawerExpandedGmailRequest(
    val initialMessageId: String? = null,
    val openConnectModal: Boolean = false
)

private data class DrawerExpandedCalendarRequest(
    val initialSelectedEpochDay: Long? = null,
    val initialSelectedEventId: Long? = null
)

@Composable
fun AppDrawerModal(
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    widgetHostManager: WidgetHostManager,
    gmailActions: GmailWidgetActions = GmailWidgetActions(),
    calendarActions: CalendarWidgetActions = CalendarWidgetActions(),
    studioActions: StudioOrganizerActions = StudioOrganizerActions(),
    onLaunchApp: (LaunchableApp) -> Unit,
    onOpenAppInfo: (LaunchableApp) -> Unit,
    onUninstallApp: (LaunchableApp) -> Unit = {},
    onRefreshApps: () -> Unit,
    onUpdateWorkspace: ((DrawerWorkspaceConfig) -> DrawerWorkspaceConfig) -> Unit,
    onDeleteDrawerPage: (String) -> Unit,
    onRemoveDrawerAndroidWidget: (pageId: String, appWidgetId: Int) -> Unit,
    onPickAndroidWidgetForPage: (String) -> Unit,
    onResetWorkspace: () -> Unit,
    onToggleHomeShortcut: (LaunchableApp) -> Unit = {},
    onApplyGlobalWidgetStyle: (WidgetThemeStyleSpec, Boolean) -> Unit = { _, _ -> },
    homeScrollOffsetDp: Float = 0f,
    homeTopInsetDp: Float = 0f,
    homeHorizontalPageIndex: Int? = null,
    onDropAppToHome: (LaunchableApp, Float, Float, HomeShortcutPoint?, Boolean, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onDropAppToDock: (LaunchableApp) -> Unit = {},
    onEdgeFlipHomePage: (Int) -> Unit = {},
    onSelectEcosystemTheme: (EcosystemTheme) -> Unit = {},
    externalOpenProgress: Float = 1f,
    onInteractiveDismissDelta: ((Float) -> Unit)? = null,
    onInteractiveDismissEnd: ((Float) -> Unit)? = null,
    onDragOutToHomeChanged: ((Boolean) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val themeSpec = AmbientColors.currentSpec

    val apps = uiState.launchableApps
    val workspace = uiState.drawerWorkspace
    val appearance = workspace.appearance
    val usageStats = uiState.appUsageStats
    val appsByKey = remember(apps) { apps.associateBy { it.stableKey } }
    val activePage = remember(workspace) {
        workspace.pages.firstOrNull { it.id == workspace.activePageId }
            ?: workspace.pages.first()
    }

    var searchQuery by remember { mutableStateOf("") }
    var isDrawerEditMode by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var sortOrder by remember { mutableStateOf(AppSortOrder.A_Z) }
    var showFilterBar by remember { mutableStateOf(false) }
    var showQuickMenu by remember { mutableStateOf(false) }

    var showThemeStudio by remember { mutableStateOf(false) }
    var showAppearanceDialog by remember { mutableStateOf(false) }
    var showAiOrganizerDialog by remember { mutableStateOf(false) }
    var showWidgetStudio by remember { mutableStateOf(false) }
    var showAddAppDialog by remember { mutableStateOf(false) }
    var editingFolderDialog by remember { mutableStateOf<Pair<Boolean, DrawerFolderItem?>?>(null) }
    var inspectedTarget by remember { mutableStateOf<InspectedAppTarget?>(null) }
    var widgetStyleTarget by remember { mutableStateOf<DrawerStyleDialogTarget?>(null) }
    var drawerRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var draggingApp by remember { mutableStateOf<LaunchableApp?>(null) }
    var activeDragPointerId by remember { mutableStateOf<PointerId?>(null) }
    var dragStartRoot by remember { mutableStateOf(Offset.Zero) }
    var dragPointerRoot by remember { mutableStateOf(Offset.Zero) }
    var dragAccumPx by remember { mutableFloatStateOf(0f) }
    var expandedDrawerWeather by remember { mutableStateOf<WeatherWidgetConfig?>(null) }
    var expandedDrawerGmail by remember { mutableStateOf<DrawerExpandedGmailRequest?>(null) }
    var expandedDeviceTelemetry by remember { mutableStateOf(false) }
    var expandedDrawerMiniKind by remember { mutableStateOf<WeatherWidgetKind?>(null) }
    var expandedDrawerStatusBarId by remember { mutableStateOf<String?>(null) }
    var expandedDrawerCalendar by remember { mutableStateOf<DrawerExpandedCalendarRequest?>(null) }
    // 0 = idle, 1 = tidying in flight, 2 = settled checkmark
    var autoTidyVisualPhase by remember { mutableStateOf(0) }
    var lastAutoTidyClickId by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lastAutoTidyClickId) {
        if (lastAutoTidyClickId == 0L) return@LaunchedEffect
        autoTidyVisualPhase = 1
        delay(920L)
        autoTidyVisualPhase = 2
        delay(1450L)
        autoTidyVisualPhase = 0
    }

    val drawerGmailActions = remember(gmailActions) {
        gmailActions.copy(
            onOpenEmailExpanded = { msg ->
                expandedDrawerGmail = DrawerExpandedGmailRequest(
                    initialMessageId = msg?.id,
                    openConnectModal = false
                )
            },
            onOpenConnectAccount = {
                expandedDrawerGmail = DrawerExpandedGmailRequest(
                    initialMessageId = null,
                    openConnectModal = true
                )
            }
        )
    }

    val drawerCalendarActions = remember(calendarActions) {
        calendarActions.copy(
            onOpenExpanded = { epochDay, eventId ->
                expandedDrawerCalendar = DrawerExpandedCalendarRequest(
                    initialSelectedEpochDay = epochDay,
                    initialSelectedEventId = eventId
                )
            }
        )
    }

    val quickMathResult = remember(searchQuery) { evaluateQuickMathExpression(searchQuery) }

    val sortedFilteredApps = remember(apps, searchQuery, selectedCategory, sortOrder, usageStats, locale) {
        val q = searchQuery.trim()
        val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
        val filtered = apps.asSequence()
            .filter { selectedCategory == null || it.category == selectedCategory }
            .filter {
                q.isBlank() ||
                    it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true) ||
                    it.category.label(locale).contains(q, ignoreCase = true)
            }
            .toList()

        when (sortOrder) {
            AppSortOrder.A_Z -> filtered.sortedWith { a, b -> collator.compare(a.label, b.label) }
            AppSortOrder.MOST_USED -> filtered.sortedWith(
                compareByDescending<LaunchableApp> { usageStats[it.stableKey]?.launchCount ?: 0 }
                    .thenBy { it.label }
            )
            AppSortOrder.RECENTLY_LAUNCHED -> filtered.sortedWith(
                compareByDescending<LaunchableApp> { usageStats[it.stableKey]?.lastLaunchedMillis ?: 0L }
                    .thenBy { it.label }
            )
            AppSortOrder.RECENTLY_UPDATED -> filtered.sortedByDescending { it.lastUpdateMillis }
            AppSortOrder.APP_SIZE -> filtered.sortedByDescending { it.apkSizeBytes }
        }
    }

    val effectiveViewMode = if (searchQuery.isNotBlank()) DrawerViewMode.SMART_CATALOG else appearance.viewMode
    val isCanvasVisible = effectiveViewMode == DrawerViewMode.SPATIAL_CANVAS || effectiveViewMode == DrawerViewMode.SPLIT_STUDIO

    val toggleAppOnCurrentPage: (LaunchableApp) -> Unit = { app ->
        onUpdateWorkspace { ws ->
            ws.copy(
                pages = ws.pages.map { p ->
                    if (p.id == activePage.id) {
                        val existing = p.apps.firstOrNull { it.stableAppKey == app.stableKey }
                        if (existing != null) {
                            p.copy(apps = p.apps.filterNot { it.id == existing.id })
                        } else {
                            val n = p.apps.size
                            val cols = floatArrayOf(0.325f, 0.434f, 0.543f, 0.651f)
                            val col = n % cols.size
                            val row = (n / cols.size) % 3
                            val added = DrawerAppItem(
                                id = "app_${System.currentTimeMillis()}_${app.packageName.hashCode()}",
                                packageName = app.packageName,
                                activityName = app.activityName,
                                xFraction = cols[col],
                                yFraction = (0.04f + row * 0.27f).coerceIn(0f, 1f)
                            )
                            p.copy(apps = p.apps + added)
                        }
                    } else p
                }
            )
        }
    }

    val toggleFavoriteApp: (LaunchableApp) -> Unit = { app ->
        onUpdateWorkspace { ws ->
            val favs = ws.pinnedFavorites
            val nextFavs = if (favs.contains(app.stableKey)) {
                favs.filterNot { it == app.stableKey }
            } else {
                favs + app.stableKey
            }
            ws.copy(pinnedFavorites = nextFavs)
        }
    }

    val clampedExternalProgress = externalOpenProgress.coerceIn(0f, 1f)
    val isDrawerVisibleOnScreen = clampedExternalProgress > 0.005f

    LaunchedEffect(isDrawerVisibleOnScreen) {
        if (!isDrawerVisibleOnScreen) {
            searchQuery = ""
            focusManager.clearFocus()
            draggingApp = null
            activeDragPointerId = null
            dragAccumPx = 0f
            showQuickMenu = false
            inspectedTarget = null
        }
    }

    BackHandler(
        enabled = isDrawerVisibleOnScreen && (
            showThemeStudio ||
                widgetStyleTarget != null ||
                expandedDrawerCalendar != null ||
                expandedDrawerStatusBarId != null ||
                expandedDrawerMiniKind != null ||
                expandedDrawerGmail != null ||
                expandedDrawerWeather != null ||
                expandedDeviceTelemetry ||
                inspectedTarget != null ||
                editingFolderDialog != null ||
                showAddAppDialog ||
                showWidgetStudio ||
                showAiOrganizerDialog ||
                showAppearanceDialog ||
                showQuickMenu ||
                showFilterBar ||
                searchQuery.isNotEmpty() ||
                isDrawerEditMode
            )
    ) {
        when {
            showThemeStudio -> showThemeStudio = false
            widgetStyleTarget != null -> widgetStyleTarget = null
            expandedDrawerCalendar != null -> expandedDrawerCalendar = null
            expandedDrawerStatusBarId != null -> expandedDrawerStatusBarId = null
            expandedDrawerMiniKind != null -> expandedDrawerMiniKind = null
            expandedDrawerGmail != null -> expandedDrawerGmail = null
            expandedDrawerWeather != null -> expandedDrawerWeather = null
            expandedDeviceTelemetry -> expandedDeviceTelemetry = false
            inspectedTarget != null -> inspectedTarget = null
            editingFolderDialog != null -> editingFolderDialog = null
            showAddAppDialog -> showAddAppDialog = false
            showWidgetStudio -> showWidgetStudio = false
            showAiOrganizerDialog -> showAiOrganizerDialog = false
            showAppearanceDialog -> showAppearanceDialog = false
            showQuickMenu -> showQuickMenu = false
            showFilterBar -> {
                showFilterBar = false
                selectedCategory = null
                sortOrder = AppSortOrder.A_Z
            }
            searchQuery.isNotEmpty() -> {
                searchQuery = ""
                focusManager.clearFocus()
            }
            isDrawerEditMode -> isDrawerEditMode = false
        }
    }

    val density = LocalDensity.current
    var dragDismissPx by remember { mutableFloatStateOf(0f) }
    var isDraggingHandle by remember { mutableStateOf(false) }
    val animatedDragOffsetPx by animateFloatAsState(
        targetValue = dragDismissPx,
        animationSpec = if (dragDismissPx == 0f) FlagshipMotion.sheetSpring() else snap(),
        label = "drawerDragOffset"
    )
    val dismissThresholdPx = with(density) { 88.dp.toPx() }
    val dragOutThresholdPx = with(density) { 14.dp.toPx() }
    val hasDraggedOutToHome = draggingApp != null && dragAccumPx > dragOutThresholdPx
    val latestOnDragOutToHomeChanged by rememberUpdatedState(onDragOutToHomeChanged)
    LaunchedEffect(hasDraggedOutToHome) {
        latestOnDragOutToHomeChanged?.invoke(hasDraggedOutToHome)
    }
    DisposableEffect(Unit) {
        onDispose { latestOnDragOutToHomeChanged?.invoke(false) }
    }
    val drawerDepthState = computeWorkspaceDepthState(
        drawerProgress = clampedExternalProgress,
        dragOutToHomeProgress = if (hasDraggedOutToHome) 1f else 0f
    )
    val latestOnInteractiveDismissDelta by rememberUpdatedState(onInteractiveDismissDelta)
    val latestOnInteractiveDismissEnd by rememberUpdatedState(onInteractiveDismissEnd)
    val drawerVisibilityAlpha by animateFloatAsState(
        targetValue = if (hasDraggedOutToHome) 0f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "drawerDragFade"
    )
    val drawerScale by animateFloatAsState(
        targetValue = if (hasDraggedOutToHome) 0.94f else 1f,
        animationSpec = FlagshipMotion.sheetSpring(),
        label = "drawerDragScale"
    )
    val backdropAlpha by animateFloatAsState(
        targetValue = if (hasDraggedOutToHome) 0f else (appearance.backdropDimOpacity * 0.36f).coerceIn(0.14f, 0.46f),
        animationSpec = tween(durationMillis = 150),
        label = "drawerBackdropAlpha"
    )

    var latestFinishDrawerDragRef by remember { mutableStateOf<(Offset) -> Unit>({}) }

    BoxWithConstraints(
        modifier = Modifier
            .zIndex(90f)
            .fillMaxSize()
            .onGloballyPositioned { drawerRootCoords = it }
            .then(
                if (isDrawerVisibleOnScreen) {
                    Modifier
                        .pointerInput(Unit) {
                            // Root-level Initial-pass pointer ownership: mounted only while the drawer is
                            // actually visible (never blocking Home when pre-warmed off-screen!), and stays
                            // structurally unchanged throughout drag-out so the pointer stream never cancels.
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val pointerId = activeDragPointerId
                                    if (draggingApp != null && pointerId != null) {
                                        val change = event.changes.firstOrNull { it.id == pointerId }
                                        if (change != null) {
                                            if (!change.pressed) {
                                                change.consume()
                                                val releasePos = change.position
                                                dragPointerRoot = releasePos
                                                latestFinishDrawerDragRef(releasePos)
                                            } else {
                                                val prev = dragPointerRoot
                                                val next = change.position
                                                val step = hypot(next.x - prev.x, next.y - prev.y)
                                                val fromStart = hypot(next.x - dragStartRoot.x, next.y - dragStartRoot.y)
                                                dragAccumPx = maxOf(dragAccumPx + step, fromStart)
                                                dragPointerRoot = next
                                                change.consume()
                                            }
                                        } else if (event.changes.none { it.pressed }) {
                                            latestFinishDrawerDragRef(dragPointerRoot)
                                        }
                                    }
                                }
                            }
                        }
                        .background(
                            themeSpec.drawerBottomColor.copy(
                                alpha = backdropAlpha * drawerDepthState.drawerScrimAlpha
                            )
                        )
                        // Keep ClickableNode permanently attached while drawer is visible (toggle enabled only)
                        // so Compose never mutates the modifier chain mid-drag.
                        .clickable(
                            enabled = clampedExternalProgress > 0.35f && draggingApp == null,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val isCompactWidth = maxWidth < 760.dp
        val isStackedSplit = maxWidth < 680.dp
        val isShortDrawer = maxHeight < 520.dp
        val isLandscapeDrawer = maxWidth > maxHeight
        val showDockPageSummary = maxWidth >= 600.dp

        val rootWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val rootHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val dockZoneTopPx = rootHeightPx - with(density) { 96.dp.toPx() }
        val topCancelBottomPx = with(density) { 88.dp.toPx() }
        val edgeFlipThresholdPx = with(density) { 42.dp.toPx() }

        val latestHomeScrollDp by rememberUpdatedState(homeScrollOffsetDp)
        val latestHomeTopInsetDp by rememberUpdatedState(homeTopInsetDp)
        val latestHomeHorizontalPageIndex by rememberUpdatedState(homeHorizontalPageIndex)
        val latestShowHomeDock by rememberUpdatedState(uiState.settings.showHomeDock)
        val latestIsLandscape by rememberUpdatedState(isLandscapeDrawer)
        val latestOnDropAppToHome by rememberUpdatedState(onDropAppToHome)
        val latestOnDropAppToDock by rememberUpdatedState(onDropAppToDock)
        val latestOnEdgeFlipHomePage by rememberUpdatedState(onEdgeFlipHomePage)
        val latestOnDismiss by rememberUpdatedState(onDismiss)
        val latestActivePageApps by rememberUpdatedState(activePage.apps)

        val currentDropZone = if (hasDraggedOutToHome) {
            resolveDrawerDragDropZone(
                pointerYPx = dragPointerRoot.y,
                rootHeightPx = rootHeightPx,
                topCancelBottomPx = topCancelBottomPx,
                dockZoneTopPx = dockZoneTopPx,
                showHomeDock = uiState.settings.showHomeDock
            )
        } else {
            DrawerDragDropZone.HOME_CANVAS
        }

        val edgeFlipDir = if (hasDraggedOutToHome && currentDropZone == DrawerDragDropZone.HOME_CANVAS) {
            resolveDrawerEdgePageFlipDirection(
                pointerXPx = dragPointerRoot.x,
                rootWidthPx = rootWidthPx,
                edgeThresholdPx = edgeFlipThresholdPx
            )
        } else {
            0
        }

        LaunchedEffect(hasDraggedOutToHome, edgeFlipDir) {
            if (!hasDraggedOutToHome || edgeFlipDir == 0) return@LaunchedEffect
            delay(450L)
            while (true) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                latestOnEdgeFlipHomePage(edgeFlipDir)
                delay(720L)
            }
        }

        val finishDrawerDrag: (Offset) -> Unit = { releasePos ->
            val releasedApp = draggingApp
            val totalDistance = maxOf(
                dragAccumPx,
                hypot(releasePos.x - dragStartRoot.x, releasePos.y - dragStartRoot.y)
            )
            val movedEnough = releasedApp != null && totalDistance > dragOutThresholdPx
            draggingApp = null
            activeDragPointerId = null
            dragAccumPx = 0f

            if (releasedApp != null && movedEnough) {
                val dropZone = resolveDrawerDragDropZone(
                    pointerYPx = releasePos.y,
                    rootHeightPx = rootHeightPx,
                    topCancelBottomPx = topCancelBottomPx,
                    dockZoneTopPx = dockZoneTopPx,
                    showHomeDock = latestShowHomeDock
                )
                when (dropZone) {
                    DrawerDragDropZone.CANCEL -> {
                        // Cancelled cleanly back inside the drawer
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    DrawerDragDropZone.DOCK -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnDropAppToDock(releasedApp)
                        latestOnDismiss()
                    }
                    DrawerDragDropZone.HOME_CANVAS -> {
                        val isPagedTarget = latestHomeHorizontalPageIndex != null
                        val dropCoords = computeDrawerDragHomeDropCoords(
                            pointerXPx = releasePos.x,
                            pointerYPx = releasePos.y,
                            rootWidthPx = rootWidthPx,
                            rootHeightPx = rootHeightPx,
                            density = density.density,
                            homeTopInsetDp = latestHomeTopInsetDp,
                            homeScrollOffsetDp = latestHomeScrollDp,
                            homeHorizontalPageIndex = latestHomeHorizontalPageIndex
                        )
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnDropAppToHome(
                            releasedApp,
                            dropCoords.xFraction,
                            dropCoords.yFraction,
                            HomeShortcutPoint(
                                xFraction = dropCoords.xFraction,
                                yDp = dropCoords.mobileYDp,
                                pageIndex = dropCoords.pageIndex
                            ),
                            latestIsLandscape,
                            isPagedTarget
                        )
                        latestOnDismiss()
                    }
                }
            } else if (releasedApp != null) {
                inspectedTarget = InspectedAppTarget(
                    app = releasedApp,
                    placement = latestActivePageApps.firstOrNull {
                        it.stableAppKey == releasedApp.stableKey
                    }
                )
            }
        }
        latestFinishDrawerDragRef = finishDrawerDrag

        val dragCallbacks = remember(density, rootWidthPx, rootHeightPx, dragOutThresholdPx) {
            DrawerDragToHomeCallbacks(
                onLongPressStart = { app, pointerId, localOffset, coords ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val rootOrigin = drawerRootCoords?.positionInRoot() ?: Offset.Zero
                    val pointerInRoot = coords?.takeIf { it.isAttached }?.localToRoot(localOffset)
                        ?: ((coords?.positionInRoot() ?: rootOrigin) + localOffset)
                    val startRoot = pointerInRoot - rootOrigin
                    dragStartRoot = startRoot
                    dragPointerRoot = startRoot
                    activeDragPointerId = pointerId
                    draggingApp = app
                    dragAccumPx = 0f
                }
            )
        }

        val isNiagaraListActive = !isCanvasVisible && appearance.catalogLayout == DrawerCatalogLayout.NIAGARA_LIST
        val sheetRadius = (themeSpec.cardCornerRadiusDp + (1f - clampedExternalProgress) * 12f)
            .coerceIn(themeSpec.cardCornerRadiusDp.toFloat(), 32f).dp
        val drawerShape = if (isCompactWidth) {
            RoundedCornerShape(topStart = sheetRadius, topEnd = sheetRadius)
        } else {
            RoundedCornerShape(sheetRadius)
        }

        val sheetRimBrush = remember(AmbientColors.activeTheme) {
            Brush.verticalGradient(
                0f to themeSpec.glassBorder.copy(alpha = 0.72f),
                0.18f to AmbientColors.AccentSky.copy(alpha = 0.24f),
                0.55f to themeSpec.glassBorder.copy(alpha = 0.35f),
                1f to themeSpec.glassBorder.copy(alpha = 0.18f)
            )
        }

        val densityVal = density.density.coerceAtLeast(1f)
        val view = LocalView.current
        val drawerSystemInsets = WindowInsets.statusBars
            .union(WindowInsets.displayCutout)
            .union(WindowInsets.navigationBars)
        val topSystemInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        val composeTopInsetDp = with(density) { topSystemInsets.getTop(density).toDp().value }
        val composeCutoutTopDp = with(density) { WindowInsets.displayCutout.getTop(density).toDp().value }
        val rootCutoutBottomDp = remember(view, composeTopInsetDp, composeCutoutTopDp, isLandscapeDrawer) {
            val cutout = ViewCompat.getRootWindowInsets(view)?.displayCutout
            val rectBottom = cutout?.boundingRects
                ?.filter { rect -> rect.bottom > 0 && rect.right > rect.left && rect.top <= ((composeCutoutTopDp.coerceAtLeast(24f)) * densityVal).toInt() }
                ?.maxOfOrNull { it.bottom / densityVal }
                ?: 0f
            maxOf(composeCutoutTopDp, rectBottom)
        }
        val extraNotchTopPadding = computeAdditionalNotchTopPaddingDp(
            composeUnionTopInsetDp = composeTopInsetDp,
            cutoutBoundingBottomDp = rootCutoutBottomDp,
            breathingGapDp = 6f
        ).dp

        CompositionLocalProvider(LocalDrawerDragToHomeCallbacks provides dragCallbacks) {
        Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(drawerSystemInsets)
                .then(
                    if (isCompactWidth) {
                        Modifier.padding(top = extraNotchTopPadding)
                    } else if (isNiagaraListActive) {
                        Modifier.padding(
                            start = 24.dp,
                            top = maxOf(extraNotchTopPadding, 10.dp),
                            end = 18.dp,
                            bottom = 10.dp
                        )
                    } else {
                        Modifier.padding(
                            start = 16.dp,
                            top = maxOf(extraNotchTopPadding, 14.dp),
                            end = 16.dp,
                            bottom = 14.dp
                        )
                    }
                )
                .imePadding()
                .graphicsLayer {
                    val openShiftY = if (isDrawerVisibleOnScreen) {
                        drawerDepthState.drawerTranslationFraction * rootHeightPx
                    } else {
                        rootHeightPx + with(density) { 96.dp.toPx() }
                    }
                    translationY = openShiftY + animatedDragOffsetPx
                    scaleX = drawerScale
                    scaleY = drawerScale
                    alpha = if (isDrawerVisibleOnScreen) {
                        ((1f - (animatedDragOffsetPx / (dismissThresholdPx * 3.5f))).coerceIn(0.55f, 1f)) *
                            drawerVisibilityAlpha *
                            drawerDepthState.drawerContentAlpha
                    } else {
                        0f
                    }
                }
                .clip(drawerShape)
                .background(
                    if (isNiagaraListActive) {
                        val topAlpha = if (isCompactWidth) 0.14f else 0.20f
                        val bottomAlpha = if (isCompactWidth) 0.24f else 0.34f
                        Brush.verticalGradient(
                            0f to themeSpec.drawerTopColor.copy(alpha = topAlpha),
                            0.35f to themeSpec.drawerBottomColor.copy(alpha = (topAlpha + bottomAlpha) * 0.5f),
                            1f to themeSpec.drawerBottomColor.copy(alpha = bottomAlpha)
                        )
                    } else {
                        Brush.verticalGradient(
                            0f to themeSpec.drawerTopColor.copy(
                                alpha = (appearance.backdropDimOpacity * 0.56f).coerceIn(0.32f, 0.72f)
                            ),
                            0.28f to themeSpec.drawerBottomColor.copy(
                                alpha = (appearance.backdropDimOpacity * 0.64f).coerceIn(0.38f, 0.80f)
                            ),
                            1f to themeSpec.drawerBottomColor.copy(
                                alpha = (appearance.backdropDimOpacity * 0.72f).coerceIn(0.45f, 0.88f)
                            )
                        )
                    }
                )
                .then(
                    if (isNiagaraListActive && isCompactWidth) {
                        Modifier
                    } else if (isNiagaraListActive) {
                        Modifier.border(0.6.dp, sheetRimBrush, drawerShape)
                    } else {
                        Modifier.border(themeSpec.borderStrokeDp.dp, sheetRimBrush, drawerShape)
                    }
                )
                .then(
                    if (isDrawerVisibleOnScreen) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(
                    horizontal = if (isCompactWidth) 12.dp else 18.dp,
                    vertical = if (isShortDrawer) 6.dp else 8.dp
                )
        ) {
            // Minimal swipe-down drag handle pill (synced with interactive Lawnchair drawer progress)
            val handleWidth by animateDpAsState(
                targetValue = if (isDraggingHandle) 44.dp else 36.dp,
                animationSpec = FlagshipMotion.pressSpring(),
                label = "drawerHandleWidth"
            )
            val handleAlpha by animateFloatAsState(
                targetValue = if (isDraggingHandle) 0.50f else 0.26f,
                animationSpec = tween(durationMillis = 120),
                label = "drawerHandleAlpha"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(dismissThresholdPx) {
                        var lastNanos = 0L
                        var smoothedVelDp = 0f
                        detectVerticalDragGestures(
                            onDragStart = {
                                isDraggingHandle = true
                                lastNanos = System.nanoTime()
                                smoothedVelDp = 0f
                            },
                            onDragEnd = {
                                isDraggingHandle = false
                                val endCb = latestOnInteractiveDismissEnd
                                if (endCb != null) {
                                    endCb(smoothedVelDp)
                                } else if (dragDismissPx >= dismissThresholdPx) {
                                    onDismiss()
                                }
                                dragDismissPx = 0f
                            },
                            onDragCancel = {
                                isDraggingHandle = false
                                latestOnInteractiveDismissEnd?.invoke(0f)
                                dragDismissPx = 0f
                            }
                        ) { change, dragAmount ->
                            val deltaCb = latestOnInteractiveDismissDelta
                            if (deltaCb != null) {
                                change.consume()
                                val now = System.nanoTime()
                                if (lastNanos != 0L) {
                                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceAtLeast(0.004f)
                                    val inst = with(density) { (dragAmount / dt).toDp().value }
                                    smoothedVelDp = if (smoothedVelDp == 0f) inst else smoothedVelDp * 0.45f + inst * 0.55f
                                }
                                lastNanos = now
                                deltaCb(dragAmount)
                            } else if (dragAmount > 0f || dragDismissPx > 0f) {
                                change.consume()
                                dragDismissPx = (dragDismissPx + dragAmount).coerceAtLeast(0f)
                            }
                        }
                    }
                    .padding(top = 4.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(handleWidth)
                        .height(3.5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = handleAlpha))
                )
            }

            // Shared Tune Quick-Options Menu Button (keeps top chrome ultra-minimal)
            val tuneMenuButton: @Composable () -> Unit = {
                val filterActive = showFilterBar || selectedCategory != null || sortOrder != AppSortOrder.A_Z
                Box {
                    GlassHeaderIconButton(
                        icon = Icons.Rounded.Tune,
                        tint = if (!isCanvasVisible && filterActive) AmbientColors.AccentSky else AmbientColors.TextPrimary.copy(alpha = 0.90f),
                        accentRim = if (!isCanvasVisible && filterActive) AmbientColors.AccentSky else null,
                        contentDescription = if (pt) "Opções da gaveta" else "Drawer options",
                        onClick = { showQuickMenu = true }
                    )
                    DropdownMenu(
                        expanded = showQuickMenu,
                        onDismissRequest = { showQuickMenu = false },
                        containerColor = AmbientColors.DialogSurface
                    ) {
                        if (!isCanvasVisible) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.FilterList,
                                        contentDescription = null,
                                        tint = if (filterActive) AmbientColors.AccentSky else AmbientColors.TextSecondary
                                    )
                                },
                                text = {
                                    Text(
                                        text = if (showFilterBar) {
                                            if (pt) "Ocultar filtros e ordenação" else "Hide filters & sort"
                                        } else {
                                            if (pt) "Filtrar e ordenar apps" else "Filter & sort apps"
                                        },
                                        color = AmbientColors.TextPrimary
                                    )
                                },
                                onClick = {
                                    showQuickMenu = false
                                    if (showFilterBar) {
                                        showFilterBar = false
                                        selectedCategory = null
                                        sortOrder = AppSortOrder.A_Z
                                    } else {
                                        showFilterBar = true
                                    }
                                }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = null,
                                    tint = AmbientColors.AccentSky
                                )
                            },
                            text = {
                                Text(
                                    text = if (pt) "Tema do Launcher" else "Launcher Theme",
                                    color = AmbientColors.TextPrimary
                                )
                            },
                            onClick = {
                                showQuickMenu = false
                                showThemeStudio = true
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = AmbientColors.AccentWarm
                                )
                            },
                            text = {
                                Text(
                                    text = if (pt) "Layout da gaveta" else "Drawer layout",
                                    color = AmbientColors.TextPrimary
                                )
                            },
                            onClick = {
                                showQuickMenu = false
                                showAppearanceDialog = true
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = AmbientColors.TextSecondary
                                )
                            },
                            text = {
                                Text(
                                    text = if (pt) "Atualizar lista de apps" else "Refresh apps",
                                    color = AmbientColors.TextPrimary
                                )
                            },
                            onClick = {
                                showQuickMenu = false
                                onRefreshApps()
                            }
                        )
                    }
                }
            }

            if (isCompactWidth) {
                // Single-Row Minimal Liquid Glass Phone Header (~44dp total)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassSpotlightSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        quickMathResult = quickMathResult,
                        pt = pt,
                        compact = true,
                        clearContentDesc = strings.clearSearchContentDesc,
                        onClear = {
                            searchQuery = ""
                            focusManager.clearFocus()
                        },
                        onLaunchTopHit = {
                            sortedFilteredApps.firstOrNull()?.let { topApp ->
                                onLaunchApp(topApp)
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    DrawerModeTogglePill(
                        currentMode = effectiveViewMode,
                        compactPhoneOnly = isStackedSplit,
                        fillFullWidth = false,
                        iconOnly = true,
                        modifier = Modifier.fillMaxHeight(),
                        onSelectMode = { mode ->
                            if (searchQuery.isNotEmpty() && mode != DrawerViewMode.SMART_CATALOG) {
                                searchQuery = ""
                                focusManager.clearFocus()
                            }
                            onUpdateWorkspace { ws ->
                                ws.copy(appearance = ws.appearance.copy(viewMode = mode))
                            }
                        }
                    )

                    val isNiagara = appearance.catalogLayout == DrawerCatalogLayout.NIAGARA_LIST
                    if (!isCanvasVisible) {
                        GlassHeaderIconButton(
                            icon = if (isNiagara) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                            tint = AmbientColors.TextPrimary.copy(alpha = 0.88f),
                            contentDescription = if (pt) {
                                if (isNiagara) "Grade de apps" else "Lista Niagara"
                            } else {
                                if (isNiagara) "Switch to grid" else "Switch to list"
                            },
                            onClick = {
                                val nextLayout = if (isNiagara) DrawerCatalogLayout.GRID else DrawerCatalogLayout.NIAGARA_LIST
                                onUpdateWorkspace { ws ->
                                    ws.copy(appearance = ws.appearance.copy(catalogLayout = nextLayout))
                                }
                            }
                        )
                    }

                    tuneMenuButton()
                }
            } else {
                // Minimal Single-Row Liquid Glass Tablet / Wide Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DrawerModeTogglePill(
                        currentMode = effectiveViewMode,
                        compactPhoneOnly = false,
                        fillFullWidth = false,
                        iconOnly = false,
                        modifier = Modifier.fillMaxHeight(),
                        onSelectMode = { mode ->
                            if (searchQuery.isNotEmpty() && mode != DrawerViewMode.SMART_CATALOG) {
                                searchQuery = ""
                                focusManager.clearFocus()
                            }
                            onUpdateWorkspace { ws ->
                                ws.copy(appearance = ws.appearance.copy(viewMode = mode))
                            }
                        }
                    )

                    GlassSpotlightSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        quickMathResult = quickMathResult,
                        pt = pt,
                        compact = false,
                        clearContentDesc = strings.clearSearchContentDesc,
                        onClear = {
                            searchQuery = ""
                            focusManager.clearFocus()
                        },
                        onLaunchTopHit = {
                            sortedFilteredApps.firstOrNull()?.let { topApp ->
                                onLaunchApp(topApp)
                                onDismiss()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    if (!isCanvasVisible) {
                        val isNiagara = appearance.catalogLayout == DrawerCatalogLayout.NIAGARA_LIST
                        GlassHeaderIconButton(
                            icon = if (isNiagara) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                            tint = AmbientColors.TextPrimary.copy(alpha = 0.88f),
                            contentDescription = if (pt) {
                                if (isNiagara) "Grade de apps" else "Lista Niagara"
                            } else {
                                if (isNiagara) "Switch to grid" else "Switch to list"
                            },
                            onClick = {
                                val nextLayout = if (isNiagara) DrawerCatalogLayout.GRID else DrawerCatalogLayout.NIAGARA_LIST
                                onUpdateWorkspace { ws ->
                                    ws.copy(appearance = ws.appearance.copy(catalogLayout = nextLayout))
                                }
                            }
                        )
                    }

                    tuneMenuButton()

                    GlassHeaderIconButton(
                        icon = Icons.Rounded.Close,
                        tint = AmbientColors.TextPrimary.copy(alpha = 0.88f),
                        contentDescription = strings.closeAppDrawerContentDesc,
                        onClick = onDismiss
                    )
                }
            }

            // ── Tier 2: Ultra-Slim Contextual Bar (Studio pages/actions, or All Apps Filters ONLY when opened/active) ──
            if (isCanvasVisible) {
                Spacer(modifier = Modifier.height(8.dp))
                var showAddMenu by remember { mutableStateOf(false) }
                var showOrganizeMenu by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Left: Scrollable Liquid Glass Page Switcher Pills
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        workspace.pages.forEach { page ->
                            val isActive = page.id == activePage.id
                            Row(
                                modifier = Modifier
                                    .tactileClickable(
                                        pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                        hapticOnTap = true,
                                        showRipple = false
                                    ) {
                                        onUpdateWorkspace { ws -> ws.copy(activePageId = page.id) }
                                    }
                                    .liquidGlassSurface(
                                        shape = CircleShape,
                                        tintColor = if (isActive) AmbientColors.AccentSky else Color.White,
                                        surfaceAlpha = if (isActive) 0.18f else 0.06f,
                                        borderWidth = 0.65.dp,
                                        highlightIntensity = if (isActive) 0.32f else 0.18f,
                                        accentRim = if (isActive) AmbientColors.AccentSky.copy(alpha = 0.65f) else null
                                    )
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = page.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isActive) AmbientColors.TextPrimary else AmbientColors.TextSecondary,
                                    maxLines = 1
                                )
                                if (isDrawerEditMode && workspace.pages.size > 1) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = AmbientColors.AccentDanger,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { onDeleteDrawerPage(page.id) }
                                    )
                                }
                            }
                        }
                    }

                    // Right: Pinned Studio Controls (Organize, + Add Menu, Edit/Done) — ALWAYS reachable!
                    Box {
                        SubHeaderPillButton(
                            icon = when (autoTidyVisualPhase) {
                                2 -> Icons.Rounded.Check
                                else -> Icons.Rounded.AutoAwesome
                            },
                            label = when (autoTidyVisualPhase) {
                                1 -> if (pt) "Alinhando…" else "Tidying…"
                                2 -> if (pt) "Alinhado!" else "Tidied!"
                                else -> if (isCompactWidth) (if (pt) "IA" else "AI") else (if (pt) "Organizar" else "Organize")
                            },
                            tint = when (autoTidyVisualPhase) {
                                1 -> AmbientColors.AccentSky
                                2 -> Color(0xFF4ADE80)
                                else -> Color(0xFFA78BFA)
                            },
                            isBusy = autoTidyVisualPhase == 1,
                            emphasized = autoTidyVisualPhase != 0 || uiState.studioOrganizer.pendingPlan != null,
                            onClick = { showOrganizeMenu = true }
                        )
                        DropdownMenu(
                            expanded = showOrganizeMenu,
                            onDismissRequest = { showOrganizeMenu = false },
                            containerColor = AmbientColors.DialogSurface
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFFA78BFA))
                                },
                                text = { Text(if (pt) "Organizar com IA (Gemini)" else "AI Organize (Gemini)", color = AmbientColors.TextPrimary) },
                                onClick = {
                                    showOrganizeMenu = false
                                    showAiOrganizerDialog = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.DashboardCustomize, contentDescription = null, tint = Color(0xFF4ADE80))
                                },
                                text = { Text(if (pt) "Alinhar Página (Bento)" else "Auto-Tidy Page", color = AmbientColors.TextPrimary) },
                                onClick = {
                                    showOrganizeMenu = false
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    lastAutoTidyClickId = System.nanoTime()
                                    studioActions.onTidyPage(activePage.id)
                                }
                            )
                        }
                    }

                    Box {
                        SubHeaderPillButton(
                            icon = Icons.Rounded.Add,
                            label = if (isCompactWidth) "" else (if (pt) "Adicionar" else "Add"),
                            tint = AmbientColors.AccentSky,
                            onClick = { showAddMenu = true }
                        )
                        DropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false },
                            containerColor = AmbientColors.DialogSurface
                        ) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = AmbientColors.AccentSky)
                                },
                                text = { Text(if (pt) "Adicionar Apps" else "Add Apps", color = AmbientColors.TextPrimary) },
                                onClick = {
                                    showAddMenu = false
                                    showAddAppDialog = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = AmbientColors.AccentSky)
                                },
                                text = { Text(if (pt) "Nova Pasta" else "New Folder", color = AmbientColors.TextPrimary) },
                                onClick = {
                                    showAddMenu = false
                                    editingFolderDialog = true to null
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = AmbientColors.AccentWarm)
                                },
                                text = { Text(if (pt) "Adicionar Widget" else "Add Widget", color = AmbientColors.TextPrimary) },
                                onClick = {
                                    showAddMenu = false
                                    showWidgetStudio = true
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = AmbientColors.TextSecondary)
                                },
                                text = { Text(if (pt) "Nova Página Studio" else "New Studio Page", color = AmbientColors.TextPrimary) },
                                onClick = {
                                    showAddMenu = false
                                    onUpdateWorkspace { ws ->
                                        val newId = "page_${System.currentTimeMillis()}"
                                        val num = ws.pages.size + 1
                                        val newPage = DrawerPageConfig(
                                            id = newId,
                                            name = if (pt) "Página $num" else "Studio $num"
                                        )
                                        ws.copy(pages = ws.pages + newPage, activePageId = newId)
                                    }
                                    isDrawerEditMode = true
                                }
                            )
                        }
                    }

                    SubHeaderPillButton(
                        icon = if (isDrawerEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                        label = if (isDrawerEditMode) strings.doneButton else (if (isCompactWidth) "" else (if (pt) "Editar" else "Edit")),
                        tint = if (isDrawerEditMode) AmbientColors.AccentWarm else AmbientColors.TextSecondary,
                        emphasized = isDrawerEditMode,
                        onClick = { isDrawerEditMode = !isDrawerEditMode }
                    )
                }
            } else if (showFilterBar || selectedCategory != null || sortOrder != AppSortOrder.A_Z) {
                // On-Demand Category + Sort Strip (hidden by default for maximum minimalism!)
                Spacer(modifier = Modifier.height(8.dp))
                var showSortMenu by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlassFilterPill(
                            label = if (pt) "Todos (${apps.size})" else "All (${apps.size})",
                            selected = selectedCategory == null,
                            accent = AmbientColors.AccentSky,
                            onClick = { selectedCategory = null }
                        )
                        AppCategory.entries.forEach { cat ->
                            val count = apps.count { it.category == cat }
                            if (count > 0) {
                                GlassFilterPill(
                                    label = cat.label(locale),
                                    selected = selectedCategory == cat,
                                    accent = AmbientColors.AccentSky,
                                    onClick = {
                                        selectedCategory = if (selectedCategory == cat) null else cat
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        SubHeaderPillButton(
                            icon = Icons.AutoMirrored.Rounded.Sort,
                            label = sortOrder.label(locale),
                            tint = if (sortOrder == AppSortOrder.A_Z) AmbientColors.AccentSky else AmbientColors.AccentWarm,
                            emphasized = sortOrder != AppSortOrder.A_Z,
                            onClick = { showSortMenu = true }
                        )
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            containerColor = AmbientColors.DialogSurface
                        ) {
                            AppSortOrder.entries.forEach { option ->
                                val selected = sortOrder == option
                                DropdownMenuItem(
                                    leadingIcon = {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = AmbientColors.AccentSky)
                                        }
                                    },
                                    text = {
                                        Text(
                                            text = option.label(locale),
                                            color = if (selected) AmbientColors.AccentSky else AmbientColors.TextPrimary,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        sortOrder = option
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }

                    SubHeaderPillButton(
                        icon = Icons.Rounded.Close,
                        label = "",
                        tint = AmbientColors.TextSecondary,
                        onClick = {
                            showFilterBar = false
                            selectedCategory = null
                            sortOrder = AppSortOrder.A_Z
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ── Main Workspace Body (Spatial Canvas, Split Studio, or All Apps Catalog) ──
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val renderDrawerSpatialCanvas: @Composable () -> Unit = {
                    DrawerSpatialCanvas(
                        page = activePage,
                        appearance = appearance,
                        appsByKey = appsByKey,
                        allApps = apps,
                        usageStats = usageStats,
                        uiState = uiState,
                        nowMillis = nowMillis,
                        isNightPeriod = isNightPeriod,
                        widgetHostManager = widgetHostManager,
                        isEditMode = isDrawerEditMode,
                        onEnterEditMode = { isDrawerEditMode = true },
                        onLaunchApp = { app ->
                            onLaunchApp(app)
                            onDismiss()
                        },
                        onInspectApp = { app, placement ->
                            inspectedTarget = InspectedAppTarget(app, placement)
                        },
                        onOpenFolder = { folder ->
                            editingFolderDialog = false to folder
                        },
                        onUpdateAppPlacement = { updatedItem ->
                            onUpdateWorkspace { ws ->
                                ws.copy(
                                    pages = ws.pages.map { p ->
                                        if (p.id == activePage.id) {
                                            p.copy(apps = p.apps.map { if (it.id == updatedItem.id) updatedItem else it })
                                        } else p
                                    }
                                )
                            }
                        },
                        onRemoveAppPlacement = { itemId ->
                            onUpdateWorkspace { ws ->
                                ws.copy(
                                    pages = ws.pages.map { p ->
                                        if (p.id == activePage.id) p.copy(apps = p.apps.filterNot { it.id == itemId }) else p
                                    }
                                )
                            }
                        },
                        onUpdateFolder = { updatedFolder ->
                            onUpdateWorkspace { ws ->
                                ws.copy(
                                    pages = ws.pages.map { p ->
                                        if (p.id == activePage.id) {
                                            p.copy(folders = p.folders.map { if (it.id == updatedFolder.id) updatedFolder else it })
                                        } else p
                                    }
                                )
                            }
                        },
                        onRemoveFolder = { folderId ->
                            onUpdateWorkspace { ws ->
                                ws.copy(
                                    pages = ws.pages.map { p ->
                                        if (p.id == activePage.id) p.copy(folders = p.folders.filterNot { it.id == folderId }) else p
                                    }
                                )
                            }
                        },
                        onUpdateCommandWidget = { updatedCmd ->
                            onUpdateWorkspace { ws ->
                                ws.copy(
                                    pages = ws.pages.map { p ->
                                        if (p.id == activePage.id) {
                                            p.copy(commandWidgets = p.commandWidgets.map { if (it.id == updatedCmd.id) updatedCmd else it })
                                        } else p
                                    }
                                )
                            }
                        },
                        onRemoveCommandWidget = { cmdId ->
                            onUpdateWorkspace { ws ->
                                ws.copy(
                                    pages = ws.pages.map { p ->
                                        if (p.id == activePage.id) p.copy(commandWidgets = p.commandWidgets.filterNot { it.id == cmdId }) else p
                                    }
                                )
                            }
                        },
                        onUpdateWeatherWidget = { updatedWeather ->
                            onUpdateWorkspace { ws ->
                                ws.copy(
                                    pages = ws.pages.map { p ->
                                        if (p.id == activePage.id) {
                                            p.copy(weatherWidgets = p.weatherWidgets.map { if (it.id == updatedWeather.id) updatedWeather else it })
                                        } else p
                                    }
                                )
                            }
                        },
                        onRemoveWeatherWidget = { wId ->
                            onUpdateWorkspace { ws ->
                                ws.copy(
                                    pages = ws.pages.map { p ->
                                        if (p.id == activePage.id) p.copy(weatherWidgets = p.weatherWidgets.filterNot { it.id == wId }) else p
                                    }
                                )
                            }
                        },
                        onUpdateAndroidWidget = { updatedBound ->
                            onUpdateWorkspace { ws ->
                                ws.copy(
                                    pages = ws.pages.map { p ->
                                        if (p.id == activePage.id) {
                                            p.copy(androidWidgets = p.androidWidgets.map {
                                                if (it.appWidgetId == updatedBound.appWidgetId) updatedBound else it
                                            })
                                        } else p
                                    }
                                )
                            }
                        },
                        onRemoveAndroidWidget = { widgetId ->
                            onRemoveDrawerAndroidWidget(activePage.id, widgetId)
                        },
                        onOpenWidgetStyle = { target -> widgetStyleTarget = target },
                        onExpandWeatherWidget = { cfg ->
                            when {
                                cfg.kind == WeatherWidgetKind.GMAIL_INBOX -> expandedDrawerGmail = DrawerExpandedGmailRequest()
                                cfg.kind == WeatherWidgetKind.ANDROID_STATUS_BAR -> {
                                    expandedDrawerStatusBarId = activePage.weatherWidgets
                                        .firstOrNull { it.config.kind == WeatherWidgetKind.ANDROID_STATUS_BAR }
                                        ?.id ?: "default"
                                }
                                cfg.kind == WeatherWidgetKind.CALENDAR -> expandedDrawerCalendar = DrawerExpandedCalendarRequest()
                                cfg.kind.isMiniSystemWidget -> expandedDrawerMiniKind = cfg.kind
                                else -> expandedDrawerWeather = cfg
                            }
                        },
                        onExpandDeviceTelemetry = { expandedDeviceTelemetry = true },
                        gmailActions = drawerGmailActions,
                        calendarActions = drawerCalendarActions
                    )
                }

                when {
                    uiState.isLoadingApps && apps.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AmbientColors.AccentSky)
                        }
                    }

                    effectiveViewMode == DrawerViewMode.SPATIAL_CANVAS -> {
                        renderDrawerSpatialCanvas()
                    }

                    effectiveViewMode == DrawerViewMode.SPLIT_STUDIO -> {
                        if (isStackedSplit) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.54f)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color(0x44030814))
                                        .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(20.dp))
                                        .padding(6.dp)
                                ) {
                                    renderDrawerSpatialCanvas()
                                }
                                SplitStudioCatalogDock(
                                    apps = sortedFilteredApps,
                                    allAppsCount = apps.size,
                                    activePage = activePage,
                                    pinnedFavorites = workspace.pinnedFavorites.toSet(),
                                    selectedCategory = selectedCategory,
                                    onSelectCategory = { selectedCategory = it },
                                    onLaunchApp = { app ->
                                        onLaunchApp(app)
                                        onDismiss()
                                    },
                                    onToggleOnPage = toggleAppOnCurrentPage,
                                    onToggleFavorite = toggleFavoriteApp,
                                    onInspectApp = { app ->
                                        inspectedTarget = InspectedAppTarget(
                                            app = app,
                                            placement = activePage.apps.firstOrNull { it.stableAppKey == app.stableKey }
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(0.46f)
                                        .fillMaxWidth()
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.67f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(Color(0x44030814))
                                        .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(22.dp))
                                        .padding(6.dp)
                                ) {
                                    renderDrawerSpatialCanvas()
                                }
                                SplitStudioCatalogDock(
                                    apps = sortedFilteredApps,
                                    allAppsCount = apps.size,
                                    activePage = activePage,
                                    pinnedFavorites = workspace.pinnedFavorites.toSet(),
                                    selectedCategory = selectedCategory,
                                    onSelectCategory = { selectedCategory = it },
                                    onLaunchApp = { app ->
                                        onLaunchApp(app)
                                        onDismiss()
                                    },
                                    onToggleOnPage = toggleAppOnCurrentPage,
                                    onToggleFavorite = toggleFavoriteApp,
                                    onInspectApp = { app ->
                                        inspectedTarget = InspectedAppTarget(
                                            app = app,
                                            placement = activePage.apps.firstOrNull { it.stableAppKey == app.stableKey }
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(0.33f)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }

                    sortedFilteredApps.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (quickMathResult != null) {
                                SpotlightMathHeroCard(
                                    expression = searchQuery,
                                    result = quickMathResult,
                                    pt = pt
                                )
                            } else {
                                Text(
                                    text = strings.noAppsFound,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmbientColors.TextMuted
                                )
                            }
                        }
                    }

                    else -> {
                        val gridState = rememberLazyGridState()
                        val listState = rememberLazyListState()
                        val coroutineScope = rememberCoroutineScope()
                        LaunchedEffect(gridState.isScrollInProgress, listState.isScrollInProgress) {
                            if (gridState.isScrollInProgress || listState.isScrollInProgress) {
                                focusManager.clearFocus()
                            }
                        }
                        val showQuickAccessShelf = searchQuery.isBlank() &&
                            selectedCategory == null &&
                            appearance.showFavoritesDock
                        val quickAccessApps = remember(
                            workspace.pinnedFavorites,
                            apps,
                            appsByKey,
                            usageStats,
                            isCompactWidth
                        ) {
                            val maxCount = if (isCompactWidth) 4 else 8
                            val pinned = workspace.pinnedFavorites.mapNotNull { appsByKey[it] }
                            val pinnedKeys = workspace.pinnedFavorites.toSet()
                            val recent = apps.asSequence()
                                .filter { !pinnedKeys.contains(it.stableKey) && (usageStats[it.stableKey]?.lastLaunchedMillis ?: 0L) > 0L }
                                .sortedByDescending { usageStats[it.stableKey]?.lastLaunchedMillis ?: 0L }
                                .toList()
                            (pinned + recent).take(maxCount)
                        }
                        val hasHeaderItem = showQuickAccessShelf && quickAccessApps.isNotEmpty()
                        val headerOffset = if (hasHeaderItem) 1 else 0
                        val activeCatalogLayout = appearance.catalogLayout
                        val latestActiveCatalogLayout by rememberUpdatedState(activeCatalogLayout)
                        val niagaraRowsAndMap = remember(
                            sortedFilteredApps,
                            workspace.pinnedFavorites,
                            searchQuery,
                            selectedCategory,
                            sortOrder,
                            appearance.showFavoritesDock
                        ) {
                            buildNiagaraDrawerRows(
                                apps = sortedFilteredApps,
                                pinnedKeys = workspace.pinnedFavorites.toSet(),
                                includeFavoritesSection = searchQuery.isBlank() &&
                                    selectedCategory == null &&
                                    sortOrder == AppSortOrder.A_Z &&
                                    appearance.showFavoritesDock,
                                includeLetterHeaders = sortOrder == AppSortOrder.A_Z
                            )
                        }
                        val niagaraRows = niagaraRowsAndMap.first
                        val niagaraSectionIndexMap = niagaraRowsAndMap.second

                        val drawerContext = LocalContext.current
                        val predictionMinuteBucket = nowMillis / 60_000L
                        val predictionContext = remember(drawerContext, isDrawerVisibleOnScreen, predictionMinuteBucket) {
                            if (isDrawerVisibleOnScreen) {
                                readCurrentPredictionContext(drawerContext, nowMillis)
                            } else {
                                null
                            }
                        }
                        val predictedSuggestions = remember(
                            apps,
                            usageStats,
                            predictionContext,
                            workspace.pinnedFavorites,
                            isCompactWidth
                        ) {
                            val ctx = predictionContext ?: return@remember emptyList()
                            predictContextualApps(
                                apps = apps,
                                usageStats = usageStats,
                                context = ctx,
                                pinnedFavorites = workspace.pinnedFavorites.toSet(),
                                maxCount = if (isCompactWidth) 5 else 6
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationY = (1f - clampedExternalProgress) * with(density) { 26.dp.toPx() }
                                },
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Contextual Predictive App Strip (#7 Smart Drawer) when browsing catalog with empty query
                            if (searchQuery.isBlank() && selectedCategory == null && predictedSuggestions.isNotEmpty()) {
                                ContextualPredictionStrip(
                                    suggestions = predictedSuggestions,
                                    onLaunchApp = { app ->
                                        onLaunchApp(app)
                                        onDismiss()
                                    },
                                    onLongPressApp = { app ->
                                        inspectedTarget = InspectedAppTarget(
                                            app = app,
                                            placement = activePage.apps.firstOrNull { it.stableAppKey == app.stableKey }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Spotlight Search Hero Card (Top Hit & Math Result)
                            if (searchQuery.isNotBlank()) {
                                if (isCompactWidth) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (quickMathResult != null) {
                                            SpotlightMathHeroCard(
                                                expression = searchQuery,
                                                result = quickMathResult,
                                                pt = pt,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        sortedFilteredApps.firstOrNull()?.let { topApp ->
                                            SpotlightTopHitBanner(
                                                app = topApp,
                                                isPlacedOnPage = activePage.apps.any { it.stableAppKey == topApp.stableKey },
                                                isPinned = workspace.pinnedFavorites.contains(topApp.stableKey),
                                                pageName = activePage.name,
                                                compact = true,
                                                pt = pt,
                                                onLaunch = {
                                                    onLaunchApp(topApp)
                                                    onDismiss()
                                                },
                                                onToggleOnPage = { toggleAppOnCurrentPage(topApp) },
                                                onToggleFavorite = { toggleFavoriteApp(topApp) },
                                                onInspect = {
                                                    inspectedTarget = InspectedAppTarget(
                                                        app = topApp,
                                                        placement = activePage.apps.firstOrNull { it.stableAppKey == topApp.stableKey }
                                                    )
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (quickMathResult != null) {
                                            SpotlightMathHeroCard(
                                                expression = searchQuery,
                                                result = quickMathResult,
                                                pt = pt,
                                                modifier = Modifier.weight(0.38f)
                                            )
                                        }
                                        sortedFilteredApps.firstOrNull()?.let { topApp ->
                                            SpotlightTopHitBanner(
                                                app = topApp,
                                                isPlacedOnPage = activePage.apps.any { it.stableAppKey == topApp.stableKey },
                                                isPinned = workspace.pinnedFavorites.contains(topApp.stableKey),
                                                pageName = activePage.name,
                                                compact = false,
                                                pt = pt,
                                                onLaunch = {
                                                    onLaunchApp(topApp)
                                                    onDismiss()
                                                },
                                                onToggleOnPage = { toggleAppOnCurrentPage(topApp) },
                                                onToggleFavorite = { toggleFavoriteApp(topApp) },
                                                onInspect = {
                                                    inspectedTarget = InspectedAppTarget(
                                                        app = topApp,
                                                        placement = activePage.apps.firstOrNull { it.stableAppKey == topApp.stableKey }
                                                    )
                                                },
                                                modifier = Modifier.weight(0.62f)
                                            )
                                        }
                                    }
                                }
                            }

                            val drawerCatalogDismissConnection = remember(gridState, listState) {
                                var isPullingDrawerDown = false
                                var lastMoveNanos = 0L
                                var smoothedVelDp = 0f

                                fun recordVel(dyPx: Float) {
                                    val now = System.nanoTime()
                                    if (lastMoveNanos != 0L) {
                                        val dt = ((now - lastMoveNanos) / 1_000_000_000f).coerceAtLeast(0.004f)
                                        val inst = with(density) { (dyPx / dt).toDp().value }
                                        smoothedVelDp = if (smoothedVelDp == 0f) inst else smoothedVelDp * 0.45f + inst * 0.55f
                                    }
                                    lastMoveNanos = now
                                }

                                fun isAtTopOfScrollable(): Boolean = when (latestActiveCatalogLayout) {
                                    DrawerCatalogLayout.NIAGARA_LIST ->
                                        listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                                    DrawerCatalogLayout.GRID ->
                                        gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                                }

                                object : NestedScrollConnection {
                                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                        val deltaCb = latestOnInteractiveDismissDelta
                                        if (isPullingDrawerDown && source == NestedScrollSource.UserInput && deltaCb != null && draggingApp == null) {
                                            recordVel(available.y)
                                            deltaCb(available.y)
                                            return Offset(0f, available.y)
                                        }
                                        return Offset.Zero
                                    }

                                    override fun onPostScroll(
                                        consumed: Offset,
                                        available: Offset,
                                        source: NestedScrollSource
                                    ): Offset {
                                        val deltaCb = latestOnInteractiveDismissDelta
                                        if (source == NestedScrollSource.UserInput &&
                                            draggingApp == null &&
                                            deltaCb != null &&
                                            isAtTopOfScrollable() &&
                                            consumed.y == 0f &&
                                            available.y > 0f
                                        ) {
                                            if (!isPullingDrawerDown) {
                                                isPullingDrawerDown = true
                                                lastMoveNanos = System.nanoTime()
                                                smoothedVelDp = 0f
                                            } else {
                                                recordVel(available.y)
                                            }
                                            deltaCb(available.y)
                                            return Offset(0f, available.y)
                                        }
                                        return Offset.Zero
                                    }

                                    override suspend fun onPreFling(available: Velocity): Velocity {
                                        if (isPullingDrawerDown) {
                                            isPullingDrawerDown = false
                                            val velDp = if (available.y != 0f) {
                                                with(density) { available.y.toDp().value }
                                            } else {
                                                smoothedVelDp
                                            }
                                            lastMoveNanos = 0L
                                            smoothedVelDp = 0f
                                            latestOnInteractiveDismissEnd?.invoke(velDp)
                                            return available
                                        }
                                        return Velocity.Zero
                                    }

                                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                                        if (isPullingDrawerDown) {
                                            isPullingDrawerDown = false
                                            val velDp = if (available.y != 0f) {
                                                with(density) { available.y.toDp().value }
                                            } else {
                                                smoothedVelDp
                                            }
                                            lastMoveNanos = 0L
                                            smoothedVelDp = 0f
                                            latestOnInteractiveDismissEnd?.invoke(velDp)
                                            return available
                                        }
                                        return Velocity.Zero
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .nestedScroll(drawerCatalogDismissConnection)
                            ) {
                                AnimatedContent(
                                    targetState = activeCatalogLayout,
                                    transitionSpec = {
                                        (fadeIn(tween(180)) + scaleIn(
                                            initialScale = 0.96f,
                                            animationSpec = spring(dampingRatio = 0.86f, stiffness = 500f)
                                        )) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.96f))
                                    },
                                    label = "catalogLayoutSwitch",
                                    modifier = Modifier.fillMaxSize()
                                ) { targetLayout ->
                                    if (targetLayout == DrawerCatalogLayout.NIAGARA_LIST) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            val showWaveRail = sortOrder == AppSortOrder.A_Z && sortedFilteredApps.size > 10
                                            LazyColumn(
                                                state = listState,
                                                userScrollEnabled = draggingApp == null,
                                                contentPadding = PaddingValues(
                                                    start = if (isCompactWidth) 10.dp else 18.dp,
                                                    top = 6.dp,
                                                    end = if (showWaveRail) 52.dp else 12.dp,
                                                    bottom = 32.dp
                                                ),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                items(
                                                    items = niagaraRows,
                                                    key = { it.key },
                                                    contentType = { row ->
                                                        if (row is NiagaraDrawerRow.Header) "header" else "app"
                                                    }
                                                ) { row ->
                                                    when (row) {
                                                        is NiagaraDrawerRow.Header -> {
                                                            Text(
                                                                text = row.title,
                                                                style = MaterialTheme.typography.titleSmall.copy(
                                                                    fontSize = if (row.isFavoriteSection) 15.sp else 14.sp,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    shadow = Shadow(
                                                                        color = Color(0x99000000),
                                                                        offset = Offset(0f, 1.5f),
                                                                        blurRadius = 4f
                                                                    )
                                                                ),
                                                                color = if (row.isFavoriteSection) {
                                                                    AmbientColors.AccentWarm
                                                                } else {
                                                                    Color.White.copy(alpha = 0.86f)
                                                                },
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(start = 10.dp, top = 12.dp, bottom = 4.dp)
                                                                    .animateItem(
                                                                        fadeInSpec = tween(160),
                                                                        placementSpec = spring(
                                                                            dampingRatio = 0.85f,
                                                                            stiffness = 440f
                                                                        ),
                                                                        fadeOutSpec = tween(120)
                                                                    )
                                                            )
                                                        }

                                                        is NiagaraDrawerRow.AppItem -> {
                                                            NiagaraAppRowItem(
                                                                row = row,
                                                                iconScale = appearance.globalIconScale,
                                                                onLaunch = {
                                                                    onLaunchApp(row.app)
                                                                    onDismiss()
                                                                },
                                                                onInspect = {
                                                                    inspectedTarget = InspectedAppTarget(
                                                                        app = row.app,
                                                                        placement = activePage.apps.firstOrNull {
                                                                            it.stableAppKey == row.app.stableKey
                                                                        }
                                                                    )
                                                                },
                                                                modifier = Modifier.animateItem(
                                                                    fadeInSpec = tween(180),
                                                                    placementSpec = spring(
                                                                        dampingRatio = 0.85f,
                                                                        stiffness = 440f
                                                                    ),
                                                                    fadeOutSpec = tween(140)
                                                                )
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            if (showWaveRail) {
                                                NiagaraWaveAlphabetRail(
                                                    sectionIndexMap = niagaraSectionIndexMap,
                                                    onSelectSectionIndex = { targetIndex ->
                                                        coroutineScope.launch {
                                                            listState.scrollToItem(targetIndex)
                                                        }
                                                    },
                                                    modifier = Modifier.align(Alignment.CenterEnd)
                                                )
                                            }
                                        }
                                    } else {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            LazyVerticalGrid(
                                                state = gridState,
                                                userScrollEnabled = draggingApp == null,
                                                columns = GridCells.Adaptive(
                                                    minSize = when (appearance.iconStyle) {
                                                        DrawerIconStyle.FROSTED_PILL,
                                                        DrawerIconStyle.TELEMETRY_CARD -> if (isCompactWidth) 158.dp else 188.dp
                                                        else -> if (isCompactWidth) 82.dp else 108.dp
                                                    }
                                                ),
                                                contentPadding = PaddingValues(
                                                    start = 2.dp,
                                                    top = 2.dp,
                                                    end = if (sortOrder == AppSortOrder.A_Z && sortedFilteredApps.size > 16) 28.dp else 2.dp,
                                                    bottom = 12.dp
                                                ),
                                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                if (hasHeaderItem) {
                                                    item(span = { GridItemSpan(maxLineSpan) }, key = "quick_access_shelf") {
                                                        QuickAccessFavoritesShelf(
                                                            apps = quickAccessApps,
                                                            pinnedKeys = workspace.pinnedFavorites.toSet(),
                                                            usageStats = usageStats,
                                                            iconStyle = appearance.iconStyle,
                                                            iconScale = appearance.globalIconScale,
                                                            isCompactWidth = isCompactWidth,
                                                            pt = pt,
                                                            onLaunchApp = { app ->
                                                                onLaunchApp(app)
                                                                onDismiss()
                                                            },
                                                            onInspectApp = { app ->
                                                                inspectedTarget = InspectedAppTarget(
                                                                    app = app,
                                                                    placement = activePage.apps.firstOrNull { it.stableAppKey == app.stableKey }
                                                                )
                                                            }
                                                        )
                                                    }
                                                }

                                                items(
                                                    items = sortedFilteredApps,
                                                    key = { it.stableKey }
                                                ) { app ->
                                                    val itemHeight = when (appearance.iconStyle) {
                                                        DrawerIconStyle.FROSTED_PILL -> 64.dp
                                                        DrawerIconStyle.TELEMETRY_CARD -> 84.dp
                                                        else -> 102.dp
                                                    }
                                                    Box(modifier = Modifier.height(itemHeight)) {
                                                        StylizedAppTile(
                                                            app = app,
                                                            placement = null,
                                                            effectiveStyle = appearance.iconStyle,
                                                            usageStat = usageStats[app.stableKey],
                                                            showTelemetryBadges = appearance.showTelemetryBadges,
                                                            scale = appearance.globalIconScale,
                                                            isEditMode = false,
                                                            onClick = {
                                                                onLaunchApp(app)
                                                                onDismiss()
                                                            },
                                                            onLongClick = {
                                                                inspectedTarget = InspectedAppTarget(
                                                                    app = app,
                                                                    placement = activePage.apps.firstOrNull { it.stableAppKey == app.stableKey }
                                                                )
                                                            }
                                                        )
                                                    }
                                                }
                                            }

                                            // Interactive Vertical A–Z Fast-Scrubber Index Rail with Floating Loupe
                                            if (sortOrder == AppSortOrder.A_Z && sortedFilteredApps.size > 16) {
                                                AlphabetFastScrubber(
                                                    apps = sortedFilteredApps,
                                                    onSelectIndex = { targetIndex ->
                                                        coroutineScope.launch {
                                                            gridState.scrollToItem(targetIndex + headerOffset)
                                                        }
                                                    },
                                                    modifier = Modifier.align(Alignment.CenterEnd)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Compact Quick-Launch Icon Dock only in Studio / Split modes (All Apps puts Favorites inline above the grid)
            if (isCanvasVisible && appearance.showFavoritesDock) {
                Spacer(modifier = Modifier.height(8.dp))
                FavoritesDockStrip(
                    favoriteKeys = workspace.pinnedFavorites,
                    apps = apps,
                    appsByKey = appsByKey,
                    usageStats = usageStats,
                    activePageName = activePage.name,
                    showPageSummary = showDockPageSummary,
                    onLaunchApp = { app ->
                        onLaunchApp(app)
                        onDismiss()
                    },
                    onInspectApp = { app ->
                        inspectedTarget = InspectedAppTarget(
                            app = app,
                            placement = activePage.apps.firstOrNull { it.stableAppKey == app.stableKey }
                        )
                    },
                    onOpenAddApp = { showAddAppDialog = true }
                )
            }
        }

        // ── Floating Drag-to-Home Ghost, Live Landing Halo, Edge-Flip Cues & Cancel/Dock Pill ──
        draggingApp?.let { activeDragApp ->
            val dragBitmap = rememberAppIconBitmap(activeDragApp)
            val isOverDockZone = currentDropZone == DrawerDragDropZone.DOCK
            val isOverCancelZone = currentDropZone == DrawerDragDropZone.CANCEL
            LaunchedEffect(hasDraggedOutToHome, currentDropZone) {
                if (hasDraggedOutToHome) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
            val dragGhostScale by animateFloatAsState(
                targetValue = when {
                    isOverCancelZone -> 0.88f
                    isOverDockZone -> 1.06f
                    hasDraggedOutToHome -> 1.15f
                    else -> 1.05f
                },
                animationSpec = FlagshipMotion.pressSpring(),
                label = "dragGhostScale"
            )
            val dragGhostAlpha by animateFloatAsState(
                targetValue = if (isOverCancelZone) 0.62f else 0.98f,
                animationSpec = tween(durationMillis = 120),
                label = "dragGhostAlpha"
            )
            if (hasDraggedOutToHome) {
                // Top contextual status + Cancel drop target pill
                Row(
                    modifier = Modifier
                        .zIndex(118f)
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(topSystemInsets)
                        .padding(top = extraNotchTopPadding + 10.dp)
                        .clip(CircleShape)
                        .background(
                            if (isOverCancelZone) AmbientColors.AccentDanger.copy(alpha = 0.28f)
                            else AmbientColors.DialogSurfaceElevated.copy(alpha = 0.94f)
                        )
                        .border(
                            width = if (isOverCancelZone || isOverDockZone) 1.1.dp else 0.75.dp,
                            color = when {
                                isOverCancelZone -> AmbientColors.AccentDanger.copy(alpha = 0.80f)
                                isOverDockZone -> AmbientColors.AccentWarm.copy(alpha = 0.75f)
                                else -> Color.White.copy(alpha = 0.18f)
                            },
                            shape = CircleShape
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isOverCancelZone -> Icons.Rounded.Close
                            isOverDockZone -> Icons.Rounded.PushPin
                            else -> Icons.Rounded.Apps
                        },
                        contentDescription = null,
                        tint = when {
                            isOverCancelZone -> AmbientColors.AccentDanger
                            isOverDockZone -> AmbientColors.AccentWarm
                            else -> AmbientColors.AccentSky
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            isOverCancelZone -> if (pt) "Solte para cancelar" else "Release to cancel"
                            isOverDockZone -> if (pt) "Solte para fixar no Dock" else "Drop to pin to Dock"
                            else -> if (pt) "Arraste e solte na Home • Topo cancela" else "Drag & drop on Home • Top to cancel"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = AmbientColors.TextPrimary
                    )
                }

                // Subtle edge-flip glow strips when holding near left or right Home page edge
                if (edgeFlipDir != 0) {
                    Box(
                        modifier = Modifier
                            .zIndex(117f)
                            .align(if (edgeFlipDir < 0) Alignment.CenterStart else Alignment.CenterEnd)
                            .padding(horizontal = 8.dp)
                            .size(width = 34.dp, height = 84.dp)
                            .clip(CircleShape)
                            .background(AmbientColors.AccentSky.copy(alpha = 0.24f))
                            .border(1.dp, AmbientColors.AccentSky.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (edgeFlipDir < 0) {
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft
                            } else {
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight
                            },
                            contentDescription = null,
                            tint = AmbientColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Live landing-spot halo on Home canvas directly beneath the lifted icon
                if (currentDropZone == DrawerDragDropZone.HOME_CANVAS) {
                    val haloX = (dragPointerRoot.x - with(density) { 34.dp.toPx() }).roundToInt()
                    val haloY = (dragPointerRoot.y - with(density) { 34.dp.toPx() }).roundToInt()
                    Box(
                        modifier = Modifier
                            .zIndex(116f)
                            .offset { IntOffset(haloX, haloY) }
                            .size(68.dp)
                            .clip(RoundedCornerShape((themeSpec.iconCornerRadiusDp + 4).dp))
                            .background(AmbientColors.AccentSky.copy(alpha = 0.14f))
                            .border(
                                width = 1.25.dp,
                                color = AmbientColors.AccentSky.copy(alpha = 0.58f),
                                shape = RoundedCornerShape((themeSpec.iconCornerRadiusDp + 4).dp)
                            )
                    )
                }
            }

            // Lift the icon slightly above the fingertip when dragged out so the user clearly sees where it will land
            val liftYPx = with(density) { (if (hasDraggedOutToHome) 54.dp else 44.dp).toPx() }
            val iconOffsetX = (dragPointerRoot.x - with(density) { 36.dp.toPx() }).roundToInt()
            val iconOffsetY = (dragPointerRoot.y - liftYPx).roundToInt()
            Column(
                modifier = Modifier
                    .zIndex(120f)
                    .offset { IntOffset(iconOffsetX, iconOffsetY) }
                    .graphicsLayer {
                        scaleX = dragGhostScale
                        scaleY = dragGhostScale
                        alpha = dragGhostAlpha
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(themeSpec.iconCornerRadiusDp.dp))
                        .background(themeSpec.glassCardBg.copy(alpha = 0.92f))
                        .border(
                            width = if (hasDraggedOutToHome) 1.25.dp else 0.75.dp,
                            color = when {
                                isOverCancelZone -> AmbientColors.AccentDanger.copy(alpha = 0.75f)
                                isOverDockZone -> AmbientColors.AccentWarm.copy(alpha = 0.80f)
                                hasDraggedOutToHome -> AmbientColors.AccentSky.copy(alpha = 0.70f)
                                else -> Color.White.copy(alpha = 0.24f)
                            },
                            shape = RoundedCornerShape(themeSpec.iconCornerRadiusDp.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AppBitmapIcon(dragBitmap, activeDragApp.label, 46)
                }
                Text(
                    text = activeDragApp.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        shadow = Shadow(
                            color = Color(0xB3000000),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    ),
                    color = AmbientColors.TextPrimary,
                    maxLines = 1
                )
            }
        }
        }
        }

        // ── Sub-Modals inside the Command Drawer ──
        if (showThemeStudio) {
            EcosystemThemeStudioDialog(
                currentTheme = uiState.settings.ecosystemTheme,
                onSelectTheme = onSelectEcosystemTheme,
                onDismiss = { showThemeStudio = false }
            )
        }

        if (showAppearanceDialog) {
            DrawerAppearanceDialog(
                appearance = appearance,
                currentTheme = uiState.settings.ecosystemTheme,
                onOpenThemeStudio = { showThemeStudio = true },
                onUpdateAppearance = { updated ->
                    onUpdateWorkspace { ws -> ws.copy(appearance = updated) }
                },
                onRefreshApps = onRefreshApps,
                onResetWorkspace = onResetWorkspace,
                onDismiss = { showAppearanceDialog = false }
            )
        }

        if (showAiOrganizerDialog) {
            StudioAiOrganizerDialog(
                pageId = activePage.id,
                pageName = activePage.name,
                totalInstalledApps = apps.size,
                appsByKey = appsByKey,
                state = uiState.studioOrganizer,
                actions = studioActions,
                onDismiss = { showAiOrganizerDialog = false }
            )
        }

        if (showWidgetStudio) {
            val activePreset = uiState.settings.ecosystemTheme.dataPreset
            DrawerWidgetStudioDialog(
                pageName = activePage.name,
                onAddCommandWidget = { type ->
                    onUpdateWorkspace { ws ->
                        ws.copy(
                            pages = ws.pages.map { p ->
                                if (p.id == activePage.id) {
                                    val idx = p.commandWidgets.size
                                    val newItem = DrawerCommandWidgetItem(
                                        id = "cmd_${type.name}_${System.currentTimeMillis()}",
                                        type = type,
                                        xFraction = (0.02f + (idx % 3) * 0.25f).coerceIn(0f, 1f),
                                        yFraction = (0.12f + (idx % 3) * 0.20f).coerceIn(0f, 1f),
                                        frameStyle = activePreset.widgetSpec.frameStyle,
                                        contentTint = activePreset.widgetSpec.contentTint,
                                        backgroundOpacity = activePreset.widgetSpec.backgroundOpacity,
                                        cornerRadiusDp = activePreset.widgetSpec.cornerRadiusDp
                                    )
                                    p.copy(commandWidgets = p.commandWidgets + newItem)
                                } else p
                            }
                        )
                    }
                    isDrawerEditMode = true
                },
                onAddWeatherWidget = { kind ->
                    onUpdateWorkspace { ws ->
                        ws.copy(
                            pages = ws.pages.map { p ->
                                if (p.id == activePage.id) {
                                    val idx = p.weatherWidgets.size
                                    val baseCfg = kind.toDefaultConfig()
                                    val newItem = DrawerWeatherWidgetItem(
                                        id = "dw_${kind.name}_${System.currentTimeMillis()}",
                                        config = baseCfg.copy(
                                            enabled = true,
                                            xFraction = (0.35f + (idx % 3) * 0.15f).coerceIn(0f, 1f),
                                            yFraction = (0.12f + (idx % 3) * 0.22f).coerceIn(0f, 1f),
                                            frameStyle = activePreset.widgetSpec.frameStyle,
                                            contentTint = activePreset.widgetSpec.contentTint,
                                            backgroundOpacity = activePreset.widgetSpec.backgroundOpacity,
                                            cornerRadiusDp = activePreset.widgetSpec.cornerRadiusDp,
                                            miniVisualStyle = activePreset.miniVisualStyle,
                                            statusBarConfig = baseCfg.statusBarConfig.copy(
                                                visualMode = activePreset.statusBarVisualMode
                                            )
                                        )
                                    )
                                    p.copy(weatherWidgets = p.weatherWidgets + newItem)
                                } else p
                            }
                        )
                    }
                    isDrawerEditMode = true
                },
                onPickAndroidWidget = { onPickAndroidWidgetForPage(activePage.id) },
                onDismiss = { showWidgetStudio = false }
            )
        }

        if (showAddAppDialog) {
            val placedKeys = remember(activePage) { activePage.apps.map { it.stableAppKey }.toSet() }
            DrawerAddAppDialog(
                pageName = activePage.name,
                apps = apps,
                placedAppKeys = placedKeys,
                onPlaceApp = toggleAppOnCurrentPage,
                onDismiss = { showAddAppDialog = false }
            )
        }

        editingFolderDialog?.let { (_, existingFolder) ->
            DrawerFolderDialog(
                existingFolder = existingFolder,
                apps = apps,
                appsByKey = appsByKey,
                onLaunchApp = { app ->
                    onLaunchApp(app)
                    onDismiss()
                },
                onInspectApp = { app ->
                    inspectedTarget = InspectedAppTarget(
                        app = app,
                        placement = activePage.apps.firstOrNull { it.stableAppKey == app.stableKey }
                    )
                },
                onUninstallApp = { app ->
                    onDismiss()
                    onUninstallApp(app)
                },
                onSaveFolder = { folderName, appKeys, accentHex ->
                    onUpdateWorkspace { ws ->
                        ws.copy(
                            pages = ws.pages.map { p ->
                                if (p.id == activePage.id) {
                                    if (existingFolder == null) {
                                        val n = p.folders.size
                                        val created = DrawerFolderItem(
                                            id = "folder_${System.currentTimeMillis()}",
                                            name = folderName,
                                            xFraction = (0.345f + (n % 3) * 0.14f).coerceIn(0f, 1f),
                                            yFraction = (0.60f + (n / 3) * 0.18f).coerceIn(0f, 1f),
                                            appKeys = appKeys,
                                            accentHex = accentHex
                                        )
                                        p.copy(folders = p.folders + created)
                                    } else {
                                        p.copy(
                                            folders = p.folders.map {
                                                if (it.id == existingFolder.id) {
                                                    it.copy(name = folderName, appKeys = appKeys, accentHex = accentHex)
                                                } else it
                                            }
                                        )
                                    }
                                } else p
                            }
                        )
                    }
                },
                onDeleteFolder = existingFolder?.let { doomed ->
                    {
                        onUpdateWorkspace { ws ->
                            ws.copy(
                                pages = ws.pages.map { p ->
                                    if (p.id == activePage.id) p.copy(folders = p.folders.filterNot { it.id == doomed.id }) else p
                                }
                            )
                        }
                    }
                },
                onDismiss = { editingFolderDialog = null }
            )
        }

        inspectedTarget?.let { target ->
            val currentPlacement = activePage.apps.firstOrNull { it.stableAppKey == target.app.stableKey }
                ?: target.placement
            AppDossierInspectorDialog(
                app = target.app,
                placement = currentPlacement,
                usageStat = usageStats[target.app.stableKey],
                isPinnedFavorite = workspace.pinnedFavorites.contains(target.app.stableKey),
                isPlacedOnCurrentPage = activePage.apps.any { it.stableAppKey == target.app.stableKey },
                isOnHomeScreen = uiState.homeShortcuts.any { it.stableAppKey == target.app.stableKey },
                currentPageName = activePage.name,
                nowMillis = nowMillis,
                onLaunchApp = {
                    onLaunchApp(target.app)
                    onDismiss()
                },
                onToggleFavorite = { toggleFavoriteApp(target.app) },
                onToggleOnCurrentPage = { toggleAppOnCurrentPage(target.app) },
                onToggleOnHomeScreen = { onToggleHomeShortcut(target.app) },
                onUpdatePlacement = { updatedItem ->
                    onUpdateWorkspace { ws ->
                        ws.copy(
                            pages = ws.pages.map { p ->
                                if (p.id == activePage.id) {
                                    p.copy(apps = p.apps.map { if (it.id == updatedItem.id) updatedItem else it })
                                } else p
                            }
                        )
                    }
                },
                onOpenSystemInfo = { onOpenAppInfo(target.app) },
                onUninstallApp = {
                    inspectedTarget = null
                    onDismiss()
                    onUninstallApp(target.app)
                },
                onDismiss = { inspectedTarget = null }
            )
        }

        ActiveDrawerWidgetStyleOverlay(
            target = widgetStyleTarget,
            pages = workspace.pages,
            widgetHostManager = widgetHostManager,
            currentTheme = uiState.settings.ecosystemTheme,
            onSelectEcosystemTheme = onSelectEcosystemTheme,
            onUpdateCommandWidget = { pageId, updatedCmd ->
                onUpdateWorkspace { ws ->
                    ws.copy(
                        pages = ws.pages.map { p ->
                            if (p.id == pageId) {
                                p.copy(commandWidgets = p.commandWidgets.map { if (it.id == updatedCmd.id) updatedCmd else it })
                            } else p
                        }
                    )
                }
            },
            onUpdateWeatherWidget = { pageId, updatedWeather ->
                onUpdateWorkspace { ws ->
                    ws.copy(
                        pages = ws.pages.map { p ->
                            if (p.id == pageId) {
                                p.copy(weatherWidgets = p.weatherWidgets.map { if (it.id == updatedWeather.id) updatedWeather else it })
                            } else p
                        }
                    )
                }
            },
            onUpdateAndroidWidget = { pageId, updatedBound ->
                onUpdateWorkspace { ws ->
                    ws.copy(
                        pages = ws.pages.map { p ->
                            if (p.id == pageId) {
                                p.copy(androidWidgets = p.androidWidgets.map {
                                    if (it.appWidgetId == updatedBound.appWidgetId) updatedBound else it
                                })
                            } else p
                        }
                    )
                }
            },
            onApplyGlobalWidgetStyle = onApplyGlobalWidgetStyle,
            onDismiss = { widgetStyleTarget = null }
        )

        expandedDrawerWeather?.let { expandedCfg ->
            WeatherWidgetExpandedDialog(
                initialConfig = expandedCfg,
                allWidgetConfigs = activePage.weatherWidgets.map { it.config },
                uiState = uiState,
                nowMillis = nowMillis,
                isNightPeriod = isNightPeriod,
                onRequestStyle = { kind ->
                    activePage.weatherWidgets.firstOrNull { it.config.kind == kind }?.let { item ->
                        widgetStyleTarget = DrawerStyleDialogTarget.WeatherWidget(activePage.id, item.id)
                    }
                },
                onDismiss = { expandedDrawerWeather = null }
            )
        }

        expandedDrawerGmail?.let { gmailReq ->
            GmailInboxExpandedDialog(
                gmailState = uiState.gmailState,
                use24HourClock = uiState.settings.use24HourClock,
                nowMillis = nowMillis,
                initialSelectedMessageId = gmailReq.initialMessageId,
                openConnectSheetInitially = gmailReq.openConnectModal,
                actions = drawerGmailActions,
                onRequestStyle = { kind ->
                    activePage.weatherWidgets.firstOrNull { it.config.kind == kind }?.let { item ->
                        widgetStyleTarget = DrawerStyleDialogTarget.WeatherWidget(activePage.id, item.id)
                    }
                },
                onDismiss = { expandedDrawerGmail = null }
            )
        }

        if (expandedDeviceTelemetry || expandedDrawerMiniKind != null) {
            val matchedItem = expandedDrawerMiniKind?.let { kind ->
                activePage.weatherWidgets.firstOrNull { it.config.kind == kind }
            }
            DeviceTelemetryExpandedDialog(
                focusedMiniConfig = matchedItem?.config ?: expandedDrawerMiniKind?.toDefaultConfig(),
                weather = uiState.weather,
                isNightPeriod = isNightPeriod,
                onSelectMiniVisualStyle = matchedItem?.let { item ->
                    { visual ->
                        onUpdateWorkspace { ws ->
                            ws.copy(
                                pages = ws.pages.map { p ->
                                    if (p.id == activePage.id) {
                                        p.copy(
                                            weatherWidgets = p.weatherWidgets.map {
                                                if (it.id == item.id) {
                                                    it.copy(config = it.config.copy(miniVisualStyle = visual))
                                                } else {
                                                    it
                                                }
                                            }
                                        )
                                    } else p
                                }
                            )
                        }
                    }
                },
                onRequestFrameStyle = matchedItem?.let { item ->
                    { widgetStyleTarget = DrawerStyleDialogTarget.WeatherWidget(activePage.id, item.id) }
                },
                onDismiss = {
                    expandedDeviceTelemetry = false
                    expandedDrawerMiniKind = null
                }
            )
        }

        expandedDrawerStatusBarId?.let { statusItemId ->
            val matchedItem = activePage.weatherWidgets.firstOrNull {
                it.id == statusItemId || it.config.kind == WeatherWidgetKind.ANDROID_STATUS_BAR
            }
            val liveCfg = matchedItem?.config ?: WeatherWidgetKind.ANDROID_STATUS_BAR.toDefaultConfig()
            StatusBarExpandedDialog(
                widgetConfig = liveCfg,
                uiState = uiState,
                nowMillis = nowMillis,
                isNightPeriod = isNightPeriod,
                onUpdateStatusBarConfig = { sbCfg ->
                    if (matchedItem != null) {
                        onUpdateWorkspace { ws ->
                            ws.copy(
                                pages = ws.pages.map { p ->
                                    if (p.id == activePage.id) {
                                        p.copy(
                                            weatherWidgets = p.weatherWidgets.map {
                                                if (it.id == matchedItem.id) {
                                                    it.copy(config = it.config.copy(statusBarConfig = sbCfg))
                                                } else it
                                            }
                                        )
                                    } else p
                                }
                            )
                        }
                    }
                },
                onOpenNotificationSettings = gmailActions.onOpenNotificationSettings,
                onDismissNotification = { key ->
                    com.ambient.weatherlauncher.service.DashboardNotificationListener.dismissNotification(key)
                },
                onRequestFrameStyle = {
                    matchedItem?.let { item ->
                        widgetStyleTarget = DrawerStyleDialogTarget.WeatherWidget(activePage.id, item.id)
                    }
                },
                onDismiss = { expandedDrawerStatusBarId = null }
            )
        }

        expandedDrawerCalendar?.let { calReq ->
            val matchedItem = activePage.weatherWidgets.firstOrNull {
                it.config.kind == WeatherWidgetKind.CALENDAR
            }
            val liveCfg = matchedItem?.config ?: WeatherWidgetKind.CALENDAR.toDefaultConfig()
            CalendarExpandedDialog(
                widgetConfig = liveCfg,
                calendarState = uiState.calendarState,
                weather = uiState.weather,
                use24HourClock = uiState.settings.use24HourClock,
                nowMillis = nowMillis,
                isNightPeriod = isNightPeriod,
                initialSelectedEpochDay = calReq.initialSelectedEpochDay,
                initialSelectedEventId = calReq.initialSelectedEventId,
                actions = drawerCalendarActions,
                onSelectVisualStyle = matchedItem?.let { item ->
                    { calStyle ->
                        onUpdateWorkspace { ws ->
                            ws.copy(
                                pages = ws.pages.map { p ->
                                    if (p.id == activePage.id) {
                                        p.copy(
                                            weatherWidgets = p.weatherWidgets.map {
                                                if (it.id == item.id) {
                                                    it.copy(config = it.config.copy(calendarVisualStyle = calStyle))
                                                } else it
                                            }
                                        )
                                    } else p
                                }
                            )
                        }
                    }
                },
                onRequestFrameStyle = matchedItem?.let { item ->
                    { widgetStyleTarget = DrawerStyleDialogTarget.WeatherWidget(activePage.id, item.id) }
                },
                onDismiss = { expandedDrawerCalendar = null }
            )
        }
    }
}

@Composable
private fun GlassSpotlightSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    quickMathResult: String?,
    pt: Boolean,
    compact: Boolean,
    clearContentDesc: String,
    onClear: () -> Unit,
    onLaunchTopHit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val surfaceAlpha by animateFloatAsState(
        targetValue = if (isFocused) 0.14f else 0.085f,
        animationSpec = tween(durationMillis = 150),
        label = "searchBarSurfaceAlpha"
    )
    val highlightIntensity by animateFloatAsState(
        targetValue = if (isFocused) 0.36f else 0.22f,
        animationSpec = tween(durationMillis = 150),
        label = "searchBarHighlight"
    )

    Row(
        modifier = modifier
            .liquidGlassSurface(
                shape = CircleShape,
                tintColor = if (isFocused) AmbientColors.AccentSky else Color.White,
                surfaceAlpha = surfaceAlpha,
                borderWidth = if (isFocused) 0.9.dp else 0.7.dp,
                highlightIntensity = highlightIntensity,
                accentRim = if (isFocused) AmbientColors.AccentSky.copy(alpha = 0.65f) else null
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (quickMathResult != null) Icons.Rounded.Calculate else Icons.Rounded.Search,
            contentDescription = null,
            tint = when {
                quickMathResult != null -> AmbientColors.AccentWarm
                isFocused -> AmbientColors.AccentSky
                else -> AmbientColors.TextSecondary.copy(alpha = 0.80f)
            },
            modifier = Modifier.size(18.dp)
        )

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = if (compact) {
                        if (pt) "Buscar" else "Search"
                    } else if (pt) {
                        "Buscar apps ou calcular…"
                    } else {
                        "Search apps or calculate…"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    color = AmbientColors.TextSecondary.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = AmbientColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(AmbientColors.AccentSky),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onLaunchTopHit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }

        if (quickMathResult != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(AmbientColors.AccentWarm.copy(alpha = 0.16f))
                    .border(0.6.dp, AmbientColors.AccentWarm.copy(alpha = 0.42f), CircleShape)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "= $quickMathResult",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AmbientColors.AccentWarm
                )
            }
        }

        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .tactileClickable(
                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                        showRipple = false,
                        onClick = onClear
                    )
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = clearContentDesc,
                    tint = AmbientColors.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun DrawerModeTogglePill(
    currentMode: DrawerViewMode,
    compactPhoneOnly: Boolean,
    fillFullWidth: Boolean,
    iconOnly: Boolean = false,
    modifier: Modifier = Modifier,
    onSelectMode: (DrawerViewMode) -> Unit
) {
    val locale = currentComposeLocale()
    val visibleModes = remember(compactPhoneOnly) {
        if (compactPhoneOnly) {
            listOf(DrawerViewMode.SMART_CATALOG, DrawerViewMode.SPATIAL_CANVAS)
        } else {
            DrawerViewMode.entries
        }
    }

    Row(
        modifier = modifier
            .liquidGlassSurface(
                shape = CircleShape,
                tintColor = Color.White,
                surfaceAlpha = 0.08f,
                borderWidth = 0.7.dp,
                highlightIntensity = 0.22f
            )
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        visibleModes.forEach { mode ->
            val selected = currentMode == mode ||
                (compactPhoneOnly && currentMode == DrawerViewMode.SPLIT_STUDIO && mode == DrawerViewMode.SPATIAL_CANVAS)
            val icon = when (mode) {
                DrawerViewMode.SMART_CATALOG -> Icons.Rounded.GridView
                DrawerViewMode.SPATIAL_CANVAS -> Icons.Rounded.DashboardCustomize
                DrawerViewMode.SPLIT_STUDIO -> Icons.AutoMirrored.Rounded.ViewSidebar
            }
            Row(
                modifier = Modifier
                    .then(if (fillFullWidth) Modifier.weight(1f) else Modifier)
                    .fillMaxHeight()
                    .tactileClickable(
                        pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                        hapticOnTap = !selected,
                        showRipple = false
                    ) { onSelectMode(mode) }
                    .then(
                        if (selected) {
                            Modifier.liquidGlassSurface(
                                shape = CircleShape,
                                tintColor = AmbientColors.AccentSky,
                                surfaceAlpha = 0.22f,
                                borderWidth = 0.65.dp,
                                highlightIntensity = 0.30f,
                                accentRim = AmbientColors.AccentSky.copy(alpha = 0.60f)
                            )
                        } else {
                            Modifier.clip(CircleShape)
                        }
                    )
                    .padding(horizontal = if (iconOnly) 11.dp else if (fillFullWidth) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (iconOnly) 0.dp else 6.dp, Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = mode.label(locale),
                    tint = if (selected) AmbientColors.TextPrimary else AmbientColors.TextSecondary.copy(alpha = 0.70f),
                    modifier = Modifier.size(if (iconOnly) 17.dp else 15.dp)
                )
                if (!iconOnly) {
                    Text(
                        text = mode.label(locale),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (selected) AmbientColors.TextPrimary else AmbientColors.TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassHeaderIconButton(
    icon: ImageVector,
    tint: Color,
    contentDescription: String?,
    accentRim: Color? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .tactileClickable(
                pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .liquidGlassSurface(
                shape = CircleShape,
                tintColor = accentRim ?: Color.White,
                surfaceAlpha = if (accentRim != null) 0.16f else 0.085f,
                borderWidth = 0.7.dp,
                highlightIntensity = 0.24f,
                accentRim = accentRim?.copy(alpha = 0.65f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SubHeaderPillButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    isBusy: Boolean = false,
    emphasized: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .tactileClickable(
                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .liquidGlassSurface(
                shape = CircleShape,
                tintColor = tint,
                surfaceAlpha = if (emphasized) 0.18f else 0.09f,
                borderWidth = 0.65.dp,
                highlightIntensity = if (emphasized) 0.30f else 0.20f,
                accentRim = if (emphasized) tint.copy(alpha = 0.60f) else null
            )
            .padding(horizontal = if (label.isEmpty()) 9.dp else 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (label.isEmpty()) 0.dp else 5.dp)
    ) {
        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = tint
            )
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
        }
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = AmbientColors.TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GlassFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .tactileClickable(
                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .liquidGlassSurface(
                shape = CircleShape,
                tintColor = if (selected) accent else Color.White,
                surfaceAlpha = if (selected) 0.18f else 0.06f,
                borderWidth = 0.65.dp,
                highlightIntensity = if (selected) 0.30f else 0.18f,
                accentRim = if (selected) accent.copy(alpha = 0.60f) else null
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) AmbientColors.TextPrimary else AmbientColors.TextSecondary
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SplitStudioCatalogDock(
    apps: List<LaunchableApp>,
    allAppsCount: Int,
    activePage: DrawerPageConfig,
    pinnedFavorites: Set<String>,
    selectedCategory: AppCategory?,
    onSelectCategory: (AppCategory?) -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit,
    onToggleOnPage: (LaunchableApp) -> Unit,
    onToggleFavorite: (LaunchableApp) -> Unit,
    onInspectApp: (LaunchableApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val placedKeys = remember(activePage) { activePage.apps.map { it.stableAppKey }.toSet() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0x99060F20))
            .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(22.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = if (pt) "Catálogo Rápido" else "Quick-Place Catalog",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AmbientColors.TextPrimary
                )
                Text(
                    text = if (pt) {
                        "Toque em + para fixar em \"${activePage.name}\""
                    } else {
                        "Tap + to place directly onto \"${activePage.name}\""
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                    color = AmbientColors.TextMuted
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(AmbientColors.AccentSky.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${apps.size}/$allAppsCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmbientColors.AccentSky
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlassFilterPill(
                label = if (pt) "Todos" else "All",
                selected = selectedCategory == null,
                accent = AmbientColors.AccentSky,
                onClick = { onSelectCategory(null) }
            )
            AppCategory.entries.forEach { cat ->
                GlassFilterPill(
                    label = cat.label(locale),
                    selected = selectedCategory == cat,
                    accent = AmbientColors.AccentSky,
                    onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) }
                )
            }
        }

        HorizontalDivider(color = AmbientColors.GlassBorder)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(apps, key = { it.stableKey }) { app ->
                val isPlaced = placedKeys.contains(app.stableKey)
                val isPinned = pinnedFavorites.contains(app.stableKey)
                val bitmap = rememberAppIconBitmap(app)
                var isRowPressed by remember(app.stableKey) { mutableStateOf(false) }
                val rowScale by animateFloatAsState(
                    targetValue = if (isRowPressed) FlagshipMotion.SURFACE_PRESS_SCALE else 1f,
                    animationSpec = FlagshipMotion.pressSpring(),
                    label = "splitRowPressScale"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = rowScale
                            scaleY = rowScale
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isPlaced) AmbientColors.AccentSky.copy(alpha = 0.12f)
                            else Color.White.copy(alpha = 0.04f)
                        )
                        .border(
                            width = if (isPlaced) 0.8.dp else 0.6.dp,
                            color = if (isPlaced) AmbientColors.AccentSky.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .drawerAppGesture(
                            key = "split_${app.stableKey}",
                            app = app,
                            isEditMode = false,
                            onTap = { onLaunchApp(app) },
                            onFallbackLongClick = { onInspectApp(app) },
                            onPressChange = { isRowPressed = it }
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White.copy(alpha = 0.06f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AppBitmapIcon(bitmap, app.label, 28)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = AmbientColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = app.category.label(locale),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = AmbientColors.TextMuted,
                            maxLines = 1
                        )
                    }

                    // Pin to Favorites Dock button
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .tactileClickable(
                                pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                                hapticOnTap = true,
                                showRipple = false
                            ) { onToggleFavorite(app) }
                            .clip(CircleShape)
                            .background(
                                if (isPinned) AmbientColors.AccentWarm.copy(alpha = 0.18f)
                                else Color.White.copy(alpha = 0.06f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (isPinned) AmbientColors.AccentWarm else AmbientColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    // Place / Remove on Active Canvas Page button
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .tactileClickable(
                                pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                                hapticOnTap = true,
                                showRipple = false
                            ) { onToggleOnPage(app) }
                            .clip(CircleShape)
                            .background(
                                if (isPlaced) AmbientColors.AccentSky
                                else Color.White.copy(alpha = 0.08f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaced) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (isPlaced) AmbientColors.DeepNightNavy else AmbientColors.AccentSky,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightMathHeroCard(
    expression: String,
    result: String,
    pt: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        AmbientColors.AccentWarm.copy(alpha = 0.14f),
                        AmbientColors.DialogSurface.copy(alpha = 0.82f)
                    )
                )
            )
            .border(0.7.dp, AmbientColors.AccentWarm.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Calculate,
            contentDescription = null,
            tint = AmbientColors.AccentWarm,
            modifier = Modifier.size(24.dp)
        )
        Column {
            Text(
                text = if (pt) "Calculadora" else "Calculator",
                style = MaterialTheme.typography.labelSmall,
                color = AmbientColors.AccentWarm.copy(alpha = 0.88f)
            )
            Text(
                text = "$expression = $result",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = AmbientColors.TextPrimary
            )
        }
    }
}

@Composable
private fun QuickAccessFavoritesShelf(
    apps: List<LaunchableApp>,
    pinnedKeys: Set<String>,
    usageStats: Map<String, AppUsageStat>,
    iconStyle: DrawerIconStyle,
    iconScale: Float,
    isCompactWidth: Boolean,
    pt: Boolean,
    onLaunchApp: (LaunchableApp) -> Unit,
    onInspectApp: (LaunchableApp) -> Unit
) {
    val shelfStyle = if (iconStyle == DrawerIconStyle.FROSTED_PILL || iconStyle == DrawerIconStyle.TELEMETRY_CARD) {
        DrawerIconStyle.PURE_MINIMAL
    } else {
        iconStyle
    }
    val columns = if (isCompactWidth) 4 else 8
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val rowApps = apps.take(columns)
            rowApps.forEach { app ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(92.dp)
                ) {
                    StylizedAppTile(
                        app = app,
                        placement = null,
                        effectiveStyle = shelfStyle,
                        usageStat = usageStats[app.stableKey],
                        showTelemetryBadges = false,
                        scale = iconScale,
                        isEditMode = false,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onInspectApp(app) }
                    )
                }
            }
            repeat((columns - rowApps.size).coerceAtLeast(0)) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 8.dp),
            thickness = 0.5.dp,
            color = Color.White.copy(alpha = 0.09f)
        )
    }
}

@Composable
private fun SpotlightTopHitBanner(
    app: LaunchableApp,
    isPlacedOnPage: Boolean,
    isPinned: Boolean,
    pageName: String,
    compact: Boolean,
    pt: Boolean,
    onLaunch: () -> Unit,
    onToggleOnPage: () -> Unit,
    onToggleFavorite: () -> Unit,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val locale = currentComposeLocale()
    val bitmap = rememberAppIconBitmap(app)
    var isPressed by remember(app.stableKey) { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) FlagshipMotion.SURFACE_PRESS_SCALE else 1f,
        animationSpec = FlagshipMotion.pressSpring(),
        label = "topHitPressScale"
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        AmbientColors.AccentSky.copy(alpha = 0.13f),
                        AmbientColors.DialogSurface.copy(alpha = 0.78f)
                    )
                )
            )
            .border(0.7.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .drawerAppGesture(
                key = "tophit_${app.stableKey}",
                app = app,
                isEditMode = false,
                onTap = onLaunch,
                onFallbackLongClick = onInspect,
                onPressChange = { isPressed = it }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            AppBitmapIcon(bitmap, app.label, 34)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.category.label(locale),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = AmbientColors.TextMuted,
                maxLines = 1
            )
        }

        if (!compact) {
            SubHeaderPillButton(
                icon = if (isPlacedOnPage) Icons.Rounded.Check else Icons.Rounded.Add,
                label = pageName,
                tint = if (isPlacedOnPage) Color(0xFF4ADE80) else AmbientColors.AccentSky,
                onClick = onToggleOnPage
            )
        }
        SubHeaderPillButton(
            icon = Icons.Rounded.PushPin,
            label = if (compact) "" else if (isPinned) (if (pt) "Fixado" else "Pinned") else (if (pt) "Fixar" else "Pin"),
            tint = if (isPinned) AmbientColors.AccentWarm else AmbientColors.TextSecondary,
            emphasized = isPinned,
            onClick = onToggleFavorite
        )
        SubHeaderPillButton(
            icon = Icons.AutoMirrored.Rounded.Launch,
            label = if (pt) "Abrir" else "Open",
            tint = AmbientColors.AccentSky,
            emphasized = true,
            onClick = onLaunch
        )
    }
}

@Composable
private fun NiagaraAppRowItem(
    row: NiagaraDrawerRow.AppItem,
    iconScale: Float,
    onLaunch: () -> Unit,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val app = row.app
    val bitmap = rememberAppIconBitmap(app)
    val themeSpec = AmbientColors.currentSpec
    var isPressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) FlagshipMotion.CHIP_PRESS_SCALE else 1f,
        animationSpec = FlagshipMotion.pressSpring(),
        label = "niagaraRowPressScale"
    )
    val iconSizeDp = (38f * iconScale.coerceIn(0.75f, 1.35f)).roundToInt().coerceIn(28, 52)
    val iconCornerDp = ((themeSpec.iconCornerRadiusDp / 46f) * iconSizeDp).roundToInt()
        .coerceIn(8, iconSizeDp / 2)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(16.dp))
            .drawerAppGesture(
                key = row.key,
                app = app,
                isEditMode = false,
                onTap = onLaunch,
                onFallbackLongClick = onInspect,
                onPressChange = { isPressed = it }
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSizeDp.dp)
                .clip(RoundedCornerShape(iconCornerDp.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            AppBitmapIcon(
                bitmap = bitmap,
                contentDescription = app.label,
                sizeDp = (iconSizeDp * 0.92f).roundToInt()
            )
        }

        Text(
            text = app.label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                shadow = Shadow(
                    color = Color(0x66000000),
                    offset = Offset(0f, 1f),
                    blurRadius = 3f
                )
            ),
            color = Color.White.copy(alpha = 0.96f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NiagaraWaveAlphabetRail(
    sectionIndexMap: Map<String, Int>,
    onSelectSectionIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val slots = remember(sectionIndexMap.containsKey("★")) {
        buildList {
            if (sectionIndexMap.containsKey("★")) add("★")
            ('A'..'Z').forEach { add(it.toString()) }
            add("#")
        }
    }
    var railHeightPx by remember { mutableStateOf(1) }
    var isTouching by remember { mutableStateOf(false) }
    var touchSlotFloat by remember { mutableFloatStateOf(0f) }
    var activeLetter by remember { mutableStateOf<String?>(null) }

    val handleY: (Float) -> Unit = { posY ->
        val safeFrac = (posY / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
        touchSlotFloat = safeFrac * (slots.size - 1).coerceAtLeast(1)
        val idx = (safeFrac * slots.size).toInt().coerceIn(0, slots.lastIndex)
        val candidate = slots[idx]
        if (activeLetter != candidate) {
            activeLetter = candidate
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        val exactTarget = sectionIndexMap[candidate] ?: run {
            var nearestIdx: Int? = null
            var bestDist = Int.MAX_VALUE
            slots.forEachIndexed { i, label ->
                val target = sectionIndexMap[label]
                if (target != null) {
                    val d = kotlin.math.abs(i - idx)
                    if (d < bestDist) {
                        bestDist = d
                        nearestIdx = target
                    }
                }
            }
            nearestIdx
        }
        exactTarget?.let(onSelectSectionIndex)
    }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(96.dp)
    ) {
        val showBubble = isTouching && activeLetter != null
        val bubbleCenterPx = (
            (touchSlotFloat / (slots.size - 1).coerceAtLeast(1)) * railHeightPx -
                with(density) { 27.dp.toPx() }
            ).roundToInt().coerceIn(0, (railHeightPx - with(density) { 54.dp.toPx() }.roundToInt()).coerceAtLeast(0))

        AnimatedVisibility(
            visible = showBubble,
            enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.7f, stiffness = 620f)),
            exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.75f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 56.dp)
                .offset { IntOffset(0, bubbleCenterPx) }
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .liquidGlassSurface(
                        shape = CircleShape,
                        tintColor = AmbientColors.AccentSky,
                        surfaceAlpha = 0.34f,
                        borderWidth = 1.25.dp,
                        highlightIntensity = 0.55f,
                        accentRim = AmbientColors.AccentSky
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = activeLetter.orEmpty(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(58.dp)
                .padding(vertical = 8.dp, horizontal = 4.dp)
                .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(slots, sectionIndexMap) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isTouching = true
                            handleY(offset.y)
                        },
                        onDragEnd = {
                            isTouching = false
                            activeLetter = null
                        },
                        onDragCancel = {
                            isTouching = false
                            activeLetter = null
                        }
                    ) { change, _ ->
                        change.consume()
                        isTouching = true
                        handleY(change.position.y)
                    }
                },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            slots.forEachIndexed { idx, letter ->
                val hasApps = sectionIndexMap.containsKey(letter)
                val isSelected = isTouching && activeLetter == letter
                val targetWaveOffsetDp = computeAlphabetWaveOffsetDp(
                    slotIndex = idx,
                    touchSlotFloat = touchSlotFloat,
                    isTouching = isTouching,
                    maxAmplitudeDp = 28f,
                    radiusSlots = 3.2f
                )
                val waveOffsetDp by animateFloatAsState(
                    targetValue = targetWaveOffsetDp,
                    animationSpec = spring(
                        dampingRatio = 0.74f,
                        stiffness = 620f
                    ),
                    label = "niagaraWaveX"
                )
                val letterScale by animateFloatAsState(
                    targetValue = when {
                        isSelected -> 1.48f
                        isTouching && targetWaveOffsetDp < -6f -> 1.18f
                        else -> 1f
                    },
                    animationSpec = spring(
                        dampingRatio = 0.76f,
                        stiffness = 620f
                    ),
                    label = "niagaraWaveScale"
                )
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isSelected || hasApps) FontWeight.Bold else FontWeight.Medium,
                        shadow = Shadow(
                            color = Color(0x99000000),
                            offset = Offset(0f, 1f),
                            blurRadius = 3f
                        )
                    ),
                    color = when {
                        isSelected -> AmbientColors.AccentSky
                        hasApps -> Color.White.copy(alpha = 0.92f)
                        else -> Color.White.copy(alpha = 0.34f)
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .width(22.dp)
                        .graphicsLayer {
                            translationX = waveOffsetDp.dp.toPx()
                            scaleX = letterScale
                            scaleY = letterScale
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = hasApps
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            sectionIndexMap[letter]?.let(onSelectSectionIndex)
                        }
                )
            }
        }
    }
}

@Composable
private fun AlphabetFastScrubber(
    apps: List<LaunchableApp>,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val letters = remember { ('A'..'Z').map { it.toString() } + "#" }
    val letterIndexMap = remember(apps) {
        val map = mutableMapOf<String, Int>()
        apps.forEachIndexed { idx, app ->
            val firstChar = app.label.trim().firstOrNull()?.uppercaseChar()
            val key = if (firstChar != null && firstChar in 'A'..'Z') firstChar.toString() else "#"
            map.putIfAbsent(key, idx)
        }
        map
    }
    var railHeightPx by remember { mutableStateOf(1) }
    var activeScrubLetter by remember { mutableStateOf<String?>(null) }
    var activeScrubFrac by remember { mutableFloatStateOf(0.5f) }

    val handleFraction: (Float) -> Unit = { frac ->
        val safeFrac = frac.coerceIn(0f, 0.999f)
        activeScrubFrac = safeFrac
        val slot = (safeFrac * letters.size).toInt().coerceIn(0, letters.lastIndex)
        val letter = letters[slot]
        if (activeScrubLetter != letter) {
            activeScrubLetter = letter
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        letterIndexMap[letter]?.let(onSelectIndex)
    }

    Box(modifier = modifier.fillMaxHeight()) {
        val loupeSizePx = with(density) { 52.dp.toPx() }
        val bubbleOffsetPx = ((activeScrubFrac * railHeightPx) - (loupeSizePx / 2f))
            .roundToInt()
            .coerceIn(0, (railHeightPx - loupeSizePx.roundToInt()).coerceAtLeast(0))

        AnimatedVisibility(
            visible = activeScrubLetter != null,
            enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.74f, animationSpec = FlagshipMotion.pressSpring()),
            exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.78f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 36.dp)
                .offset { IntOffset(0, bubbleOffsetPx) }
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .liquidGlassSurface(
                        shape = CircleShape,
                        tintColor = AmbientColors.AccentSky,
                        surfaceAlpha = 0.30f,
                        borderWidth = 0.9.dp,
                        highlightIntensity = 0.45f,
                        accentRim = AmbientColors.AccentSky.copy(alpha = 0.70f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = activeScrubLetter.orEmpty(),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(24.dp)
                .padding(vertical = 4.dp)
                .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(letterIndexMap) {
                    detectVerticalDragGestures(
                        onDragStart = { offset -> handleFraction(offset.y / railHeightPx) },
                        onDragEnd = { activeScrubLetter = null },
                        onDragCancel = { activeScrubLetter = null }
                    ) { change, _ ->
                        change.consume()
                        handleFraction(change.position.y / railHeightPx)
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            letters.forEach { letter ->
                val hasApps = letterIndexMap.containsKey(letter)
                val isHighlighted = activeScrubLetter == letter
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.5.sp,
                        fontWeight = if (isHighlighted || hasApps) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = when {
                        isHighlighted -> AmbientColors.AccentSky
                        hasApps -> Color.White.copy(alpha = 0.72f)
                        else -> Color.White.copy(alpha = 0.22f)
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = hasApps
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            letterIndexMap[letter]?.let(onSelectIndex)
                        }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritesDockStrip(
    favoriteKeys: List<String>,
    apps: List<LaunchableApp>,
    appsByKey: Map<String, LaunchableApp>,
    usageStats: Map<String, AppUsageStat>,
    activePageName: String,
    showPageSummary: Boolean,
    onLaunchApp: (LaunchableApp) -> Unit,
    onInspectApp: (LaunchableApp) -> Unit,
    onOpenAddApp: () -> Unit
) {
    val pinnedApps = remember(favoriteKeys, appsByKey) {
        favoriteKeys.mapNotNull { appsByKey[it] }
    }
    val pinnedKeySet = remember(favoriteKeys) { favoriteKeys.toSet() }
    val recentUnpinnedApps = remember(apps, usageStats, pinnedKeySet) {
        apps.asSequence()
            .filter { !pinnedKeySet.contains(it.stableKey) && (usageStats[it.stableKey]?.lastLaunchedMillis ?: 0L) > 0L }
            .sortedByDescending { usageStats[it.stableKey]?.lastLaunchedMillis ?: 0L }
            .take(3)
            .toList()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .liquidGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tintColor = Color.White,
                surfaceAlpha = 0.085f,
                borderWidth = 0.7.dp,
                highlightIntensity = 0.24f
            )
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clipToBounds()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            pinnedApps.forEach { app ->
                DockAppCapsule(
                    app = app,
                    accentBorder = Color.White.copy(alpha = 0.12f),
                    showLabel = showPageSummary,
                    onClick = { onLaunchApp(app) },
                    onLongClick = { onInspectApp(app) }
                )
            }

            if (pinnedApps.isNotEmpty() && recentUnpinnedApps.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = AmbientColors.AccentWarm.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp)
                )
            }

            recentUnpinnedApps.forEach { app ->
                DockAppCapsule(
                    app = app,
                    accentBorder = AmbientColors.AccentWarm.copy(alpha = 0.28f),
                    showLabel = showPageSummary,
                    onClick = { onLaunchApp(app) },
                    onLongClick = { onInspectApp(app) }
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showPageSummary) {
                Text(
                    text = activePageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmbientColors.TextMuted
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .tactileClickable(
                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                        hapticOnTap = true,
                        showRipple = false,
                        onClick = onOpenAddApp
                    )
                    .clip(RoundedCornerShape(10.dp))
                    .background(AmbientColors.AccentSky.copy(alpha = 0.14f))
                    .border(0.65.dp, AmbientColors.AccentSky.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = AmbientColors.AccentSky,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DockAppCapsule(
    app: LaunchableApp,
    accentBorder: Color,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bitmap = rememberAppIconBitmap(app)
    val themeSpec = AmbientColors.currentSpec
    val shape = RoundedCornerShape(themeSpec.iconCornerRadiusDp.coerceAtMost(14).dp)
    var isPressed by remember(app.stableKey) { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) FlagshipMotion.ICON_PRESS_SCALE else 1f,
        animationSpec = FlagshipMotion.pressSpring(),
        label = "dockCapsulePressScale"
    )
    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(themeSpec.glassCardBg.copy(alpha = 0.46f))
            .border(0.6.dp, accentBorder, shape)
            .drawerAppGesture(
                key = "dock_${app.stableKey}",
                app = app,
                isEditMode = false,
                onTap = onClick,
                onFallbackLongClick = onLongClick,
                onPressChange = { isPressed = it }
            )
            .padding(horizontal = if (showLabel) 9.dp else 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        AppBitmapIcon(bitmap, app.label, 26)
        if (showLabel) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = AmbientColors.TextPrimary,
                maxLines = 1
            )
        }
    }
}
