package com.ambient.weatherlauncher.ui.drawer

import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import com.ambient.weatherlauncher.data.model.AppUsageStat
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.DrawerAppItem
import com.ambient.weatherlauncher.data.model.DrawerAppearanceConfig
import com.ambient.weatherlauncher.data.model.DrawerBuiltInWidgetType
import com.ambient.weatherlauncher.data.model.DrawerCommandWidgetItem
import com.ambient.weatherlauncher.data.model.DrawerFolderItem
import com.ambient.weatherlauncher.data.model.DrawerIconStyle
import com.ambient.weatherlauncher.data.model.DrawerPageConfig
import com.ambient.weatherlauncher.data.model.DrawerWeatherWidgetItem
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.StudioAppFlightSpec
import com.ambient.weatherlauncher.data.model.StudioFlightTargetKind
import com.ambient.weatherlauncher.data.model.StudioLayoutTransitionEvent
import com.ambient.weatherlauncher.data.model.StudioTransitionTrigger
import com.ambient.weatherlauncher.data.model.WidgetFrameStyle
import com.ambient.weatherlauncher.data.model.snapWithAlignmentGuides
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.liquidGlassSurface
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import com.ambient.weatherlauncher.ui.theme.tactilePressScale
import com.ambient.weatherlauncher.ui.widgets.AdaptiveCardEditOverlay
import com.ambient.weatherlauncher.ui.widgets.BoundAppWidgetHostContent
import com.ambient.weatherlauncher.ui.widgets.BuiltInWeatherWidgetContent
import com.ambient.weatherlauncher.ui.widgets.CardBoundsConfig
import com.ambient.weatherlauncher.ui.widgets.FreeformInteractiveCard
import com.ambient.weatherlauncher.ui.widgets.WidgetHostManager
import com.ambient.weatherlauncher.ui.widgets.WidgetTintPalette
import com.ambient.weatherlauncher.ui.widgets.adaptiveCardHeightDp
import com.ambient.weatherlauncher.ui.widgets.frameBackgroundColor
import com.ambient.weatherlauncher.ui.widgets.frameBorderBrush
import com.ambient.weatherlauncher.ui.widgets.widgetTapOrLongPress
import com.ambient.weatherlauncher.ui.widgets.resolveTintPalette
import com.ambient.weatherlauncher.viewmodel.DashboardUiState
import com.ambient.weatherlauncher.viewmodel.DeviceTelemetryReader
import com.ambient.weatherlauncher.viewmodel.rememberLifecycleDeviceTelemetry
import com.ambient.weatherlauncher.viewmodel.DeviceTelemetrySnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

@Immutable
data class DrawerDragToHomeCallbacks(
    val onLongPressStart: (app: LaunchableApp, pointerId: PointerId, localOffset: Offset, coords: LayoutCoordinates?) -> Unit,
    val onLongPressDrag: (localOffset: Offset, coords: LayoutCoordinates?) -> Unit = { _, _ -> },
    val onLongPressRelease: (totalMovedPx: Float) -> Unit = {}
)

val LocalDrawerDragToHomeCallbacks = compositionLocalOf<DrawerDragToHomeCallbacks?> { null }

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.drawerAppGesture(
    key: Any,
    app: LaunchableApp,
    isEditMode: Boolean,
    onTap: () -> Unit,
    onFallbackLongClick: () -> Unit,
    onPressChange: (Boolean) -> Unit = {}
): Modifier {
    val dragCallbacks = LocalDrawerDragToHomeCallbacks.current
    val haptic = LocalHapticFeedback.current
    val latestApp by rememberUpdatedState(app)
    val latestOnTap by rememberUpdatedState(onTap)
    val latestFallbackLongClick by rememberUpdatedState(onFallbackLongClick)
    val latestOnPressChange by rememberUpdatedState(onPressChange)
    val latestDragCallbacks by rememberUpdatedState(dragCallbacks)
    var tileCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val fallbackMode = isEditMode || dragCallbacks == null
    val fallbackInteractionSource = remember { MutableInteractionSource() }
    val fallbackPressed by fallbackInteractionSource.collectIsPressedAsState()
    LaunchedEffect(fallbackMode, fallbackPressed) {
        if (fallbackMode) {
            latestOnPressChange(fallbackPressed)
        }
    }
    DisposableEffect(Unit) {
        onDispose { latestOnPressChange(false) }
    }

    return this
        .onGloballyPositioned { tileCoords = it }
        .then(
            if (fallbackMode) {
                Modifier.combinedClickable(
                    interactionSource = fallbackInteractionSource,
                    indication = null,
                    onClick = onTap,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onFallbackLongClick()
                    }
                )
            } else {
                Modifier.pointerInput(key, isEditMode) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        latestOnPressChange(true)
                        try {
                            var releasedEarly = false
                            var movedBeforeLongPress = false
                            val timerResult = withTimeoutOrNull(300L) {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        releasedEarly = !change.isConsumed
                                        break
                                    }
                                    if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > slop) {
                                        movedBeforeLongPress = true
                                        break
                                    }
                                }
                                true
                            }
                            if (movedBeforeLongPress || releasedEarly) {
                                latestOnPressChange(false)
                            }
                            if (releasedEarly && !movedBeforeLongPress) {
                                latestOnTap()
                                return@awaitEachGesture
                            }
                            if (timerResult == null && !movedBeforeLongPress) {
                                latestOnPressChange(false)
                                val callbacks = latestDragCallbacks
                                if (callbacks == null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    latestFallbackLongClick()
                                    return@awaitEachGesture
                                }
                                // Hand off continuous pointer tracking directly to the root AppDrawerModal
                                // PointerEventPass.Initial tracker so fading/scaling the drawer or scrolling
                                // lists can NEVER cancel or interrupt the drag!
                                callbacks.onLongPressStart(latestApp, down.id, downPos, tileCoords)
                            }
                        } finally {
                            latestOnPressChange(false)
                        }
                    }
                }
            }
        )
}

sealed interface DrawerStyleDialogTarget {
    data class CommandWidget(val pageId: String, val itemId: String) : DrawerStyleDialogTarget
    data class WeatherWidget(val pageId: String, val itemId: String) : DrawerStyleDialogTarget
    data class AndroidWidget(val pageId: String, val appWidgetId: Int) : DrawerStyleDialogTarget
}

private val AppIconBitmapCache = object : LruCache<String, ImageBitmap>(420) {}

suspend fun prewarmAppIconCache(apps: List<LaunchableApp>) {
    if (apps.isEmpty()) return
    withContext(Dispatchers.Default) {
        apps.forEach { app ->
            val key = app.stableKey
            if (AppIconBitmapCache.get(key) == null) {
                app.icon?.let { drawable ->
                    runCatching {
                        drawable.toBitmap(width = 128, height = 128).asImageBitmap()
                    }.getOrNull()?.let { bmp ->
                        AppIconBitmapCache.put(key, bmp)
                    }
                }
            }
        }
    }
}

@Composable
fun rememberAppIconBitmap(app: LaunchableApp?): ImageBitmap? {
    val key = app?.stableKey
    val cachedInitial = remember(key) {
        key?.let { AppIconBitmapCache.get(it) }
    }
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = cachedInitial,
        key1 = key
    ) {
        if (key == null) {
            value = null
            return@produceState
        }
        val hit = AppIconBitmapCache.get(key)
        if (hit != null) {
            value = hit
            return@produceState
        }
        val drawable = app.icon ?: return@produceState
        val decoded = withContext(Dispatchers.Default) {
            runCatching {
                drawable.toBitmap(width = 128, height = 128).asImageBitmap()
            }.getOrNull()
        }
        if (decoded != null) {
            AppIconBitmapCache.put(key, decoded)
            value = decoded
        }
    }
    return iconBitmap
}

@Composable
fun DrawerSpatialCanvas(
    page: DrawerPageConfig,
    appearance: DrawerAppearanceConfig,
    appsByKey: Map<String, LaunchableApp>,
    allApps: List<LaunchableApp>,
    usageStats: Map<String, AppUsageStat>,
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    widgetHostManager: WidgetHostManager,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit,
    onInspectApp: (LaunchableApp, DrawerAppItem?) -> Unit,
    onOpenFolder: (DrawerFolderItem) -> Unit,
    onUpdateAppPlacement: (DrawerAppItem) -> Unit,
    onRemoveAppPlacement: (String) -> Unit,
    onUpdateFolder: (DrawerFolderItem) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onUpdateCommandWidget: (DrawerCommandWidgetItem) -> Unit,
    onRemoveCommandWidget: (String) -> Unit,
    onUpdateWeatherWidget: (DrawerWeatherWidgetItem) -> Unit,
    onRemoveWeatherWidget: (String) -> Unit,
    onUpdateAndroidWidget: (BoundWidgetConfig) -> Unit,
    onRemoveAndroidWidget: (Int) -> Unit,
    onOpenWidgetStyle: (DrawerStyleDialogTarget) -> Unit,
    onExpandWeatherWidget: (com.ambient.weatherlauncher.data.model.WeatherWidgetConfig) -> Unit = {},
    onExpandDeviceTelemetry: () -> Unit = {},
    gmailActions: com.ambient.weatherlauncher.ui.widgets.GmailWidgetActions = com.ambient.weatherlauncher.ui.widgets.GmailWidgetActions(),
    calendarActions: com.ambient.weatherlauncher.ui.widgets.CalendarWidgetActions = com.ambient.weatherlauncher.ui.widgets.CalendarWidgetActions(),
    modifier: Modifier = Modifier
) {
    val locale = currentComposeLocale()
    var activeGuideX by remember(page.id) { mutableStateOf<Float?>(null) }
    var activeGuideY by remember(page.id) { mutableStateOf<Float?>(null) }

    val allAnchorPoints = remember(page) {
        buildList {
            page.apps.forEach { add(it.xFraction to it.yFraction) }
            page.folders.forEach { add(it.xFraction to it.yFraction) }
            page.commandWidgets.forEach { add(it.xFraction to it.yFraction) }
            page.weatherWidgets.forEach { add(it.config.xFraction to it.config.yFraction) }
            page.androidWidgets.forEach { add(it.xFraction to it.yFraction) }
        }
    }

    var canvasRootCoords by remember(page.id) { mutableStateOf<LayoutCoordinates?>(null) }
    val liveNodeCenters = remember(page.id) { mutableMapOf<String, Offset>() }
    val stableIdleCenters = remember(page.id) { mutableMapOf<String, Offset>() }
    val flightProgress = remember(page.id) { Animatable(0f) }
    var lastHandledTransitionId by remember(page.id) {
        mutableLongStateOf(uiState.studioOrganizer.lastTransition?.id ?: 0L)
    }
    var activeTransitionEvent by remember(page.id) { mutableStateOf<StudioLayoutTransitionEvent?>(null) }
    var resolvedFlights by remember(page.id) { mutableStateOf<List<ResolvedStudioFlight>>(emptyList()) }
    var isFlyingNow by remember(page.id) { mutableStateOf(false) }
    var settledBannerVisible by remember(page.id) { mutableStateOf(false) }

    val incomingTransition = uiState.studioOrganizer.lastTransition?.takeIf { it.pageId == page.id }

    val reportNodeCenter: (String, LayoutCoordinates) -> Unit = { nodeKey, coords ->
        val root = canvasRootCoords
        if (coords.isAttached && root != null && root.isAttached) {
            val topLeft = root.localPositionOf(coords, Offset.Zero)
            val center = Offset(topLeft.x + coords.size.width / 2f, topLeft.y + coords.size.height / 2f)
            liveNodeCenters[nodeKey] = center
            val pendingId = incomingTransition?.id ?: 0L
            if (!isFlyingNow && pendingId == lastHandledTransitionId) {
                stableIdleCenters[nodeKey] = center
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { canvasRootCoords = it }
    ) {
        val density = LocalDensity.current
        val viewportWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val viewportHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        LaunchedEffect(incomingTransition?.id, viewportWidthPx, viewportHeightPx) {
            val event = incomingTransition ?: return@LaunchedEffect
            if (event.id == lastHandledTransitionId) return@LaunchedEffect
            lastHandledTransitionId = event.id
            activeTransitionEvent = event
            settledBannerVisible = false
            isFlyingNow = true

            // Allow one layout pass so liveNodeCenters holds the post-relayout target positions
            withFrameNanos { }
            withFrameNanos { }

            resolvedFlights = buildResolvedFlights(
                specs = event.flights,
                startCenters = stableIdleCenters,
                endCenters = liveNodeCenters,
                viewportWidthPx = viewportWidthPx,
                viewportHeightPx = viewportHeightPx
            )

            flightProgress.snapTo(0f)
            flightProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 920, easing = FastOutSlowInEasing)
            )

            isFlyingNow = false
            stableIdleCenters.clear()
            stableIdleCenters.putAll(liveNodeCenters)
            settledBannerVisible = true
            delay(1500L)
            settledBannerVisible = false
            activeTransitionEvent = null
            resolvedFlights = emptyList()
        }

        if (maxWidth < 720.dp) {
            CompactPortraitStudioFeed(
                page = page,
                appearance = appearance,
                appsByKey = appsByKey,
                allApps = allApps,
                usageStats = usageStats,
                uiState = uiState,
                nowMillis = nowMillis,
                isNightPeriod = isNightPeriod,
                widgetHostManager = widgetHostManager,
                isEditMode = isEditMode,
                isTransitionSettling = isFlyingNow,
                transitionProgress = flightProgress.value,
                onReportNodeCenter = reportNodeCenter,
                onEnterEditMode = onEnterEditMode,
                onLaunchApp = onLaunchApp,
                onInspectApp = onInspectApp,
                onOpenFolder = onOpenFolder,
                onRemoveAppPlacement = onRemoveAppPlacement,
                onRemoveFolder = onRemoveFolder,
                onRemoveCommandWidget = onRemoveCommandWidget,
                onRemoveWeatherWidget = onRemoveWeatherWidget,
                onRemoveAndroidWidget = onRemoveAndroidWidget,
                onOpenWidgetStyle = onOpenWidgetStyle,
                onExpandWeatherWidget = onExpandWeatherWidget,
                onExpandDeviceTelemetry = onExpandDeviceTelemetry,
                gmailActions = gmailActions,
                calendarActions = calendarActions
            )
        } else {
        val viewportScale = (maxWidth.value / 1260f).coerceIn(0.74f, 1.0f)
        val minCanvasHeightDp = (720f * viewportScale).coerceIn(480f, 560f)
        val needsVerticalScroll = maxHeight.value < minCanvasHeightDp
        val canvasHeightDp = maxHeight.value.coerceAtLeast(minCanvasHeightDp)
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { canvasHeightDp.dp.toPx() }
        val maxScreenWidthDp = maxWidth.value.roundToInt()
        val maxScreenHeightDp = canvasHeightDp.roundToInt()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (needsVerticalScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
        ) {
            Box(
                modifier = if (needsVerticalScroll) {
                    Modifier
                        .fillMaxWidth()
                        .height(canvasHeightDp.dp)
                } else {
                    Modifier.fillMaxSize()
                }
            ) {
                // Edit Mode background alignment grid & active snap laser guides
        if (isEditMode || activeGuideX != null || activeGuideY != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (isEditMode && appearance.snapToGrid) {
                    val cols = 10
                    val rows = 6
                    for (c in 1 until cols) {
                        val x = w * (c / cols.toFloat())
                        drawLine(
                            color = Color.White.copy(alpha = 0.055f),
                            start = Offset(x, 0f),
                            end = Offset(x, h),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    for (r in 1 until rows) {
                        val y = h * (r / rows.toFloat())
                        drawLine(
                            color = Color.White.copy(alpha = 0.055f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                }
                activeGuideX?.let { gx ->
                    val px = gx * w
                    drawLine(
                        color = AmbientColors.AccentSky.copy(alpha = 0.85f),
                        start = Offset(px, 0f),
                        end = Offset(px, h),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }
                activeGuideY?.let { gy ->
                    val py = gy * h
                    drawLine(
                        color = AmbientColors.AccentSky.copy(alpha = 0.85f),
                        start = Offset(0f, py),
                        end = Offset(w, py),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                }
            }
        }

        // 1. Command & Telemetry Built-in Drawer Widgets
        page.commandWidgets.forEach { cmd ->
            key("drawer_cmd_${page.id}_${cmd.id}") {
                val scaledW = (cmd.widthDp * viewportScale).roundToInt()
                val scaledH = (cmd.heightDp * viewportScale).roundToInt()
                val cardBounds = CardBoundsConfig(
                    minWidthDp = (cmd.type.minWidthDp * viewportScale).roundToInt(),
                    maxWidthDp = (cmd.type.maxWidthDp * viewportScale).roundToInt(),
                    minHeightDp = (cmd.type.minHeightDp * viewportScale).roundToInt(),
                    maxHeightDp = (cmd.type.maxHeightDp * viewportScale).roundToInt(),
                    widthDp = scaledW,
                    heightDp = scaledH,
                    xFraction = cmd.xFraction,
                    yFraction = cmd.yFraction,
                    frameStyle = cmd.frameStyle,
                    backgroundOpacity = cmd.backgroundOpacity,
                    cornerRadiusDp = cmd.cornerRadiusDp
                )
                val scaledCmd = remember(cmd, viewportScale) {
                    cmd.copy(contentScale = (cmd.contentScale * viewportScale).coerceIn(0.60f, 1.35f))
                }
                FreeformInteractiveCard(
                    stableKey = "drawer_cmd_${page.id}_${cmd.id}",
                    displayTitle = cmd.type.title(locale),
                    bounds = cardBounds,
                    isEditMode = isEditMode,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    maxScreenWidthDp = maxScreenWidthDp,
                    maxScreenHeightDp = maxScreenHeightDp,
                    onEnterEditMode = onEnterEditMode,
                    onSaveGeometry = { xFrac, yFrac, wDp, hDp ->
                        val unscaledW = if (wDp == scaledW) cmd.widthDp else (wDp / viewportScale).roundToInt()
                        val unscaledH = if (hDp == scaledH) cmd.heightDp else (hDp / viewportScale).roundToInt()
                        onUpdateCommandWidget(
                            cmd.copy(
                                xFraction = xFrac,
                                yFraction = yFrac,
                                widthDp = unscaledW,
                                heightDp = unscaledH
                            )
                        )
                    },
                    onOpenStyleDialog = {
                        onOpenWidgetStyle(DrawerStyleDialogTarget.CommandWidget(page.id, cmd.id))
                    },
                    onRemove = { onRemoveCommandWidget(cmd.id) },
                    onCardClick = if (cmd.type == DrawerBuiltInWidgetType.DEVICE_TELEMETRY) {
                        { onExpandDeviceTelemetry() }
                    } else {
                        null
                    }
                ) { _ ->
                    when (cmd.type) {
                        DrawerBuiltInWidgetType.DEVICE_TELEMETRY -> DeviceTelemetryWidgetContent(
                            item = scaledCmd
                        )

                        DrawerBuiltInWidgetType.RECENT_FREQUENT -> RecentFrequentAppsWidgetContent(
                            item = scaledCmd,
                            apps = allApps,
                            usageStats = usageStats,
                            onLaunchApp = onLaunchApp,
                            onInspectApp = { app -> onInspectApp(app, null) }
                        )
                    }
                }
            }
        }

        // 2. Embedded Weather Telemetry Widgets inside this Drawer Page
        page.weatherWidgets.forEach { wItem ->
            key("drawer_weather_${page.id}_${wItem.id}") {
                val cfg = wItem.config
                val kind = cfg.kind
                val scaledW = (cfg.widthDp * viewportScale).roundToInt()
                val scaledH = (cfg.heightDp * viewportScale).roundToInt()
                val cardBounds = CardBoundsConfig(
                    minWidthDp = (kind.minWidthDp * viewportScale).roundToInt(),
                    maxWidthDp = (kind.maxWidthDp * viewportScale).roundToInt(),
                    minHeightDp = (kind.minHeightDp * viewportScale).roundToInt(),
                    maxHeightDp = (kind.maxHeightDp * viewportScale).roundToInt(),
                    widthDp = scaledW,
                    heightDp = scaledH,
                    xFraction = cfg.xFraction,
                    yFraction = cfg.yFraction,
                    frameStyle = cfg.frameStyle,
                    backgroundOpacity = cfg.backgroundOpacity,
                    cornerRadiusDp = cfg.cornerRadiusDp
                )
                val scaledCfg = remember(cfg, viewportScale) {
                    cfg.copy(contentScale = (cfg.contentScale * viewportScale).coerceIn(0.60f, 1.35f))
                }
                FreeformInteractiveCard(
                    stableKey = "drawer_weather_${page.id}_${wItem.id}",
                    displayTitle = kind.title(locale),
                    bounds = cardBounds,
                    isEditMode = isEditMode,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    maxScreenWidthDp = maxScreenWidthDp,
                    maxScreenHeightDp = maxScreenHeightDp,
                    onEnterEditMode = onEnterEditMode,
                    onSaveGeometry = { xFrac, yFrac, wDp, hDp ->
                        val unscaledW = if (wDp == scaledW) cfg.widthDp else (wDp / viewportScale).roundToInt()
                        val unscaledH = if (hDp == scaledH) cfg.heightDp else (hDp / viewportScale).roundToInt()
                        onUpdateWeatherWidget(
                            wItem.copy(
                                config = cfg.copy(
                                    xFraction = xFrac,
                                    yFraction = yFrac,
                                    widthDp = unscaledW,
                                    heightDp = unscaledH
                                )
                            )
                        )
                    },
                    onOpenStyleDialog = {
                        onOpenWidgetStyle(DrawerStyleDialogTarget.WeatherWidget(page.id, wItem.id))
                    },
                    onRemove = { onRemoveWeatherWidget(wItem.id) },
                    onCardClick = { onExpandWeatherWidget(cfg) }
                ) { _ ->
                    BuiltInWeatherWidgetContent(
                        config = scaledCfg,
                        uiState = uiState,
                        nowMillis = nowMillis,
                        isNightPeriod = isNightPeriod,
                        gmailActions = gmailActions,
                        calendarActions = calendarActions
                    )
                }
            }
        }

        // 3. Embedded Third-Party Android AppWidgets inside this Drawer Page
        page.androidWidgets.forEach { widgetConfig ->
            key("drawer_appwidget_${page.id}_${widgetConfig.appWidgetId}") {
                val widgetInfo = remember(widgetConfig.appWidgetId) {
                    widgetHostManager.getAppWidgetInfo(widgetConfig.appWidgetId)
                }
                val displayTitle = remember(widgetConfig.label, widgetInfo) {
                    widgetConfig.label.ifBlank {
                        widgetInfo?.let { widgetHostManager.resolveWidgetLabel(it) } ?: "Widget"
                    }
                }
                val cardBounds = CardBoundsConfig(
                    minWidthDp = BoundWidgetConfig.MIN_WIDTH_DP,
                    maxWidthDp = BoundWidgetConfig.MAX_WIDTH_DP,
                    minHeightDp = BoundWidgetConfig.MIN_HEIGHT_DP,
                    maxHeightDp = BoundWidgetConfig.MAX_HEIGHT_DP,
                    widthDp = widgetConfig.widthDp,
                    heightDp = widgetConfig.heightDp,
                    xFraction = widgetConfig.xFraction,
                    yFraction = widgetConfig.yFraction,
                    frameStyle = widgetConfig.frameStyle,
                    backgroundOpacity = widgetConfig.backgroundOpacity,
                    cornerRadiusDp = widgetConfig.cornerRadiusDp
                )
                FreeformInteractiveCard(
                    stableKey = "drawer_appwidget_${page.id}_${widgetConfig.appWidgetId}",
                    displayTitle = displayTitle,
                    bounds = cardBounds,
                    isEditMode = isEditMode,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    maxScreenWidthDp = maxScreenWidthDp,
                    maxScreenHeightDp = maxScreenHeightDp,
                    onEnterEditMode = onEnterEditMode,
                    onSaveGeometry = { xFrac, yFrac, wDp, hDp ->
                        onUpdateAndroidWidget(
                            widgetConfig.copy(
                                xFraction = xFrac,
                                yFraction = yFrac,
                                widthDp = wDp,
                                heightDp = hDp
                            )
                        )
                    },
                    onOpenStyleDialog = {
                        onOpenWidgetStyle(DrawerStyleDialogTarget.AndroidWidget(page.id, widgetConfig.appWidgetId))
                    },
                    onRemove = { onRemoveAndroidWidget(widgetConfig.appWidgetId) }
                ) { isResizingNow ->
                    BoundAppWidgetHostContent(
                        widgetConfig = widgetConfig,
                        widgetHostManager = widgetHostManager,
                        isResizingNow = isResizingNow,
                        onRemove = { onRemoveAndroidWidget(widgetConfig.appWidgetId) }
                    )
                }
            }
        }

        // 4. Draggable App Folders
        page.folders.forEach { folder ->
            key("drawer_folder_${page.id}_${folder.id}") {
                val folderApps = remember(folder.appKeys, appsByKey) {
                    folder.appKeys.mapNotNull { appsByKey[it] }
                }
                DraggableSpatialNode(
                    stableKey = "folder_${folder.id}",
                    reportNodeKey = "folder:${folder.id}",
                    onReportNodeCenter = reportNodeCenter,
                    xFraction = folder.xFraction,
                    yFraction = folder.yFraction,
                    nodeWidthDp = (132 * viewportScale).roundToInt(),
                    nodeHeightDp = (122 * viewportScale).roundToInt(),
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    isEditMode = isEditMode,
                    siblingPoints = allAnchorPoints.filter { it != (folder.xFraction to folder.yFraction) },
                    snapToGrid = appearance.snapToGrid,
                    showGuides = appearance.showAlignmentGuides,
                    onActiveGuideChange = { gx, gy ->
                        activeGuideX = gx
                        activeGuideY = gy
                    },
                    onCommitPosition = { nx, ny ->
                        onUpdateFolder(folder.copy(xFraction = nx, yFraction = ny))
                    }
                ) {
                    val isFolderLanding = isFlyingNow &&
                        resolvedFlights.any { it.spec.targetNodeKey == "folder:${folder.id}" } &&
                        flightProgress.value > 0.72f
                    val folderPulseScale = if (isFolderLanding) {
                        1f + 0.08f * kotlin.math.sin(((flightProgress.value - 0.72f) / 0.28f) * Math.PI).toFloat()
                    } else 1f
                    Box(modifier = Modifier.graphicsLayer { scaleX = folderPulseScale; scaleY = folderPulseScale }) {
                        StylizedFolderTile(
                            folder = folder,
                            apps = folderApps,
                            scale = viewportScale,
                            isEditMode = isEditMode,
                            onClick = { onOpenFolder(folder) },
                            onRemove = { onRemoveFolder(folder.id) }
                        )
                    }
                }
            }
        }

        // 5. Draggable Customized App Tiles
        page.apps.forEach { placement ->
            val app = appsByKey[placement.stableAppKey] ?: return@forEach
            key("drawer_app_${page.id}_${placement.id}") {
                val effectiveStyle = placement.styleOverride ?: appearance.iconStyle
                val scale = (appearance.globalIconScale * placement.iconScale * viewportScale).coerceIn(0.55f, 1.45f)
                val nodeW = when (effectiveStyle) {
                    DrawerIconStyle.FROSTED_PILL, DrawerIconStyle.TELEMETRY_CARD -> (172 * scale).roundToInt()
                    else -> (114 * scale).roundToInt()
                }
                val nodeH = when (effectiveStyle) {
                    DrawerIconStyle.FROSTED_PILL -> (64 * scale).roundToInt()
                    DrawerIconStyle.TELEMETRY_CARD -> (86 * scale).roundToInt()
                    else -> (116 * scale).roundToInt()
                }

                DraggableSpatialNode(
                    stableKey = "app_${placement.id}",
                    reportNodeKey = "app:${placement.stableAppKey}",
                    onReportNodeCenter = reportNodeCenter,
                    xFraction = placement.xFraction,
                    yFraction = placement.yFraction,
                    nodeWidthDp = nodeW,
                    nodeHeightDp = nodeH,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    isEditMode = isEditMode,
                    siblingPoints = allAnchorPoints.filter { it != (placement.xFraction to placement.yFraction) },
                    snapToGrid = appearance.snapToGrid,
                    showGuides = appearance.showAlignmentGuides,
                    onActiveGuideChange = { gx, gy ->
                        activeGuideX = gx
                        activeGuideY = gy
                    },
                    onCommitPosition = { nx, ny ->
                        onUpdateAppPlacement(placement.copy(xFraction = nx, yFraction = ny))
                    }
                ) {
                    StylizedAppTile(
                        app = app,
                        placement = placement,
                        effectiveStyle = effectiveStyle,
                        usageStat = usageStats[app.stableKey],
                        showTelemetryBadges = appearance.showTelemetryBadges,
                        scale = scale,
                        isEditMode = isEditMode,
                        onClick = {
                            if (isEditMode) {
                                onInspectApp(app, placement)
                            } else {
                                onLaunchApp(app)
                            }
                        },
                        onLongClick = { onInspectApp(app, placement) },
                        onInspect = { onInspectApp(app, placement) },
                        onRemove = { onRemoveAppPlacement(placement.id) }
                    )
                }
            }
        }
            }
        }
        }

        StudioTransitionEffectsOverlay(
            event = activeTransitionEvent,
            resolvedFlights = resolvedFlights,
            progress = flightProgress.value,
            isFlyingNow = isFlyingNow,
            settledBannerVisible = settledBannerVisible,
            appsByKey = appsByKey,
            ptBr = isPortuguese(locale),
            viewportWidthPx = viewportWidthPx,
            viewportHeightPx = viewportHeightPx
        )
    }
}

@Composable
private fun CompactPortraitStudioFeed(
    page: DrawerPageConfig,
    appearance: DrawerAppearanceConfig,
    appsByKey: Map<String, LaunchableApp>,
    allApps: List<LaunchableApp>,
    usageStats: Map<String, AppUsageStat>,
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    widgetHostManager: WidgetHostManager,
    isEditMode: Boolean,
    isTransitionSettling: Boolean = false,
    transitionProgress: Float = 0f,
    onReportNodeCenter: (String, LayoutCoordinates) -> Unit = { _, _ -> },
    onEnterEditMode: () -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit,
    onInspectApp: (LaunchableApp, DrawerAppItem?) -> Unit,
    onOpenFolder: (DrawerFolderItem) -> Unit,
    onRemoveAppPlacement: (String) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onRemoveCommandWidget: (String) -> Unit,
    onRemoveWeatherWidget: (String) -> Unit,
    onRemoveAndroidWidget: (Int) -> Unit,
    onOpenWidgetStyle: (DrawerStyleDialogTarget) -> Unit,
    onExpandWeatherWidget: (com.ambient.weatherlauncher.data.model.WeatherWidgetConfig) -> Unit,
    onExpandDeviceTelemetry: () -> Unit,
    gmailActions: com.ambient.weatherlauncher.ui.widgets.GmailWidgetActions,
    calendarActions: com.ambient.weatherlauncher.ui.widgets.CalendarWidgetActions
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val useWideAppTiles = page.apps.count {
        val style = it.styleOverride ?: appearance.iconStyle
        style == DrawerIconStyle.FROSTED_PILL || style == DrawerIconStyle.TELEMETRY_CARD
    } > page.apps.size / 2
    val appColumns = if (useWideAppTiles) 2 else 4
    val appHeightDp = if (useWideAppTiles) 74.dp else 98.dp
    val hasFolders = page.folders.isNotEmpty()
    val hasApps = page.apps.isNotEmpty()
    val hasWidgets = page.commandWidgets.isNotEmpty() || page.weatherWidgets.isNotEmpty() || page.androidWidgets.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!hasFolders && !hasApps && !hasWidgets) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (pt) {
                        "Página vazia. Use + acima para adicionar apps, pastas ou widgets."
                    } else {
                        "Empty Studio page. Tap + above to add apps, folders, or widgets."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmbientColors.TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (hasFolders) {
            StudioSectionLabel(
                title = if (pt) "PASTAS" else "FOLDERS",
                count = page.folders.size
            )
            page.folders.chunked(2).forEach { rowFolders ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowFolders.forEach { folder ->
                        val folderApps = remember(folder.appKeys, appsByKey) {
                            folder.appKeys.mapNotNull { appsByKey[it] }
                        }
                        val folderPulse = if (isTransitionSettling && transitionProgress > 0.72f) {
                            1f + 0.06f * kotlin.math.sin(((transitionProgress - 0.72f) / 0.28f) * Math.PI).toFloat()
                        } else 1f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .onGloballyPositioned { coords ->
                                    onReportNodeCenter("folder:${folder.id}", coords)
                                }
                                .graphicsLayer {
                                    scaleX = folderPulse
                                    scaleY = folderPulse
                                }
                        ) {
                            CompactPortraitFolderRow(
                                folder = folder,
                                apps = folderApps,
                                isEditMode = isEditMode,
                                onClick = { onOpenFolder(folder) },
                                onRemove = { onRemoveFolder(folder.id) }
                            )
                        }
                    }
                    repeat(2 - rowFolders.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (hasApps) {
            if (hasFolders || hasWidgets) {
                StudioSectionLabel(
                    title = if (pt) "APLICATIVOS" else "APPS",
                    count = page.apps.size
                )
            }
            page.apps.chunked(appColumns).forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowApps.forEach { placement ->
                        val app = appsByKey[placement.stableAppKey]
                        if (app != null) {
                            val effectiveStyle = placement.styleOverride ?: appearance.iconStyle
                            val scale = (appearance.globalIconScale * placement.iconScale).coerceIn(0.75f, 1.25f)
                            val settlePulse = if (isTransitionSettling) {
                                0.90f + 0.10f * transitionProgress
                            } else 1f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(appHeightDp)
                                    .onGloballyPositioned { coords ->
                                        onReportNodeCenter("app:${app.stableKey}", coords)
                                    }
                                    .graphicsLayer {
                                        scaleX = settlePulse
                                        scaleY = settlePulse
                                        alpha = if (isTransitionSettling && transitionProgress < 0.7f) 0.45f else 1f
                                    }
                            ) {
                                StylizedAppTile(
                                    app = app,
                                    placement = placement,
                                    effectiveStyle = effectiveStyle,
                                    usageStat = usageStats[app.stableKey],
                                    showTelemetryBadges = appearance.showTelemetryBadges,
                                    scale = scale,
                                    isEditMode = isEditMode,
                                    onClick = {
                                        if (isEditMode) {
                                            onInspectApp(app, placement)
                                        } else {
                                            onLaunchApp(app)
                                        }
                                    },
                                    onLongClick = { onInspectApp(app, placement) },
                                    onInspect = { onInspectApp(app, placement) },
                                    onRemove = { onRemoveAppPlacement(placement.id) }
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                    repeat(appColumns - rowApps.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (hasWidgets) {
            if (hasFolders || hasApps) {
                StudioSectionLabel(
                    title = "WIDGETS",
                    count = page.commandWidgets.size + page.weatherWidgets.size + page.androidWidgets.size
                )
            }
        }

        page.commandWidgets.forEach { cmd ->
            key("portrait_cmd_${page.id}_${cmd.id}") {
                CompactStudioWidgetCard(
                    stableKey = "portrait_cmd_${cmd.id}",
                    title = cmd.type.title(locale),
                    frameStyle = cmd.frameStyle,
                    backgroundOpacity = cmd.backgroundOpacity,
                    cornerRadiusDp = cmd.cornerRadiusDp,
                    heightDp = if (cmd.type == DrawerBuiltInWidgetType.DEVICE_TELEMETRY) 176 else 198,
                    isEditMode = isEditMode,
                    onEnterEditMode = onEnterEditMode,
                    onTap = if (cmd.type == DrawerBuiltInWidgetType.DEVICE_TELEMETRY) {
                        { onExpandDeviceTelemetry() }
                    } else {
                        null
                    },
                    onStyle = { onOpenWidgetStyle(DrawerStyleDialogTarget.CommandWidget(page.id, cmd.id)) },
                    onRemove = { onRemoveCommandWidget(cmd.id) }
                ) {
                    when (cmd.type) {
                        DrawerBuiltInWidgetType.DEVICE_TELEMETRY -> DeviceTelemetryWidgetContent(item = cmd)
                        DrawerBuiltInWidgetType.RECENT_FREQUENT -> RecentFrequentAppsWidgetContent(
                            item = cmd,
                            apps = allApps,
                            usageStats = usageStats,
                            onLaunchApp = onLaunchApp,
                            onInspectApp = { app -> onInspectApp(app, null) }
                        )
                    }
                }
            }
        }

        page.weatherWidgets.forEach { wItem ->
            key("portrait_weather_${page.id}_${wItem.id}") {
                val cfg = wItem.config
                CompactStudioWidgetCard(
                    stableKey = "portrait_weather_${wItem.id}",
                    title = cfg.kind.title(locale),
                    frameStyle = cfg.frameStyle,
                    backgroundOpacity = cfg.backgroundOpacity,
                    cornerRadiusDp = cfg.cornerRadiusDp,
                    heightDp = adaptiveCardHeightDp(cfg.kind, singleColumn = true),
                    isEditMode = isEditMode,
                    onEnterEditMode = onEnterEditMode,
                    onTap = { onExpandWeatherWidget(cfg) },
                    onStyle = { onOpenWidgetStyle(DrawerStyleDialogTarget.WeatherWidget(page.id, wItem.id)) },
                    onRemove = { onRemoveWeatherWidget(wItem.id) }
                ) {
                    BuiltInWeatherWidgetContent(
                        config = cfg,
                        uiState = uiState,
                        nowMillis = nowMillis,
                        isNightPeriod = isNightPeriod,
                        gmailActions = gmailActions,
                        calendarActions = calendarActions
                    )
                }
            }
        }

        page.androidWidgets.forEach { widgetConfig ->
            key("portrait_appwidget_${page.id}_${widgetConfig.appWidgetId}") {
                val widgetInfo = remember(widgetConfig.appWidgetId) {
                    widgetHostManager.getAppWidgetInfo(widgetConfig.appWidgetId)
                }
                val title = remember(widgetConfig.label, widgetInfo) {
                    widgetConfig.label.ifBlank {
                        widgetInfo?.let { widgetHostManager.resolveWidgetLabel(it) } ?: "Widget"
                    }
                }
                CompactStudioWidgetCard(
                    stableKey = "portrait_appwidget_${widgetConfig.appWidgetId}",
                    title = title,
                    frameStyle = widgetConfig.frameStyle,
                    backgroundOpacity = widgetConfig.backgroundOpacity,
                    cornerRadiusDp = widgetConfig.cornerRadiusDp,
                    heightDp = widgetConfig.heightDp.coerceIn(145, 270),
                    isEditMode = isEditMode,
                    onEnterEditMode = onEnterEditMode,
                    onTap = null,
                    onStyle = { onOpenWidgetStyle(DrawerStyleDialogTarget.AndroidWidget(page.id, widgetConfig.appWidgetId)) },
                    onRemove = { onRemoveAndroidWidget(widgetConfig.appWidgetId) }
                ) {
                    BoundAppWidgetHostContent(
                        widgetConfig = widgetConfig,
                        widgetHostManager = widgetHostManager,
                        isResizingNow = false,
                        onRemove = { onRemoveAndroidWidget(widgetConfig.appWidgetId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStudioWidgetCard(
    stableKey: String,
    title: String,
    frameStyle: WidgetFrameStyle,
    backgroundOpacity: Float,
    cornerRadiusDp: Int,
    heightDp: Int,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onTap: (() -> Unit)?,
    onStyle: () -> Unit,
    onRemove: () -> Unit,
    content: @Composable () -> Unit
) {
    val cornerShape = RoundedCornerShape(cornerRadiusDp.dp)
    val cardBackground = frameBackgroundColor(frameStyle, backgroundOpacity)
    val cardBorderBrush = frameBorderBrush(frameStyle, isEditMode)
    val cardBorderWidth = when {
        isEditMode -> 1.6.dp
        frameStyle == WidgetFrameStyle.NEON_HUD -> 1.8.dp
        frameStyle == WidgetFrameStyle.BORDERLESS -> 0.dp
        else -> 1.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(cornerShape)
            .background(cardBackground)
            .then(
                if (cardBorderBrush != null && cardBorderWidth > 0.dp) {
                    Modifier.border(cardBorderWidth, cardBorderBrush, cornerShape)
                } else {
                    Modifier
                }
            )
            .widgetTapOrLongPress(
                key = stableKey,
                isEditMode = isEditMode,
                onEnterEditMode = onEnterEditMode,
                onTap = onTap
            )
    ) {
        content()
        if (isEditMode) {
            AdaptiveCardEditOverlay(
                title = title,
                onStyle = onStyle,
                onRemove = onRemove
            )
        }
    }
}

@Composable
private fun StudioSectionLabel(
    title: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            ),
            color = AmbientColors.AccentSky.copy(alpha = 0.88f)
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = AmbientColors.TextMuted
        )
    }
}

@Composable
private fun CompactPortraitFolderRow(
    folder: DrawerFolderItem,
    apps: List<LaunchableApp>,
    isEditMode: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val pt = isPortuguese(currentComposeLocale())
    val accent = Color(folder.accentHex)
    val preview = apps.take(4)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .tactileClickable(
                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                showRipple = false,
                onClick = onClick
            )
            .liquidGlassSurface(
                shape = RoundedCornerShape(18.dp),
                tintColor = accent,
                surfaceAlpha = 0.12f,
                borderWidth = if (isEditMode) 1.1.dp else 0.65.dp,
                highlightIntensity = 0.42f,
                accentRim = accent.copy(alpha = 0.55f)
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.24f))
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (preview.isEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        preview.getOrNull(0)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, 16) }
                        preview.getOrNull(1)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, 16) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        preview.getOrNull(2)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, 16) }
                        preview.getOrNull(3)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, 16) }
                    }
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = folder.name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (pt) "${apps.size} apps" else "${apps.size} apps",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                color = AmbientColors.TextMuted,
                maxLines = 1
            )
        }

        if (isEditMode) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .tactileClickable(
                        pressedScale = 0.90f,
                        hapticOnTap = true,
                        showRipple = false,
                        onClick = onRemove
                    )
                    .clip(CircleShape)
                    .background(AmbientColors.AccentDanger.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun DraggableSpatialNode(
    stableKey: String,
    reportNodeKey: String? = null,
    onReportNodeCenter: (String, LayoutCoordinates) -> Unit = { _, _ -> },
    xFraction: Float,
    yFraction: Float,
    nodeWidthDp: Int,
    nodeHeightDp: Int,
    containerWidthPx: Float,
    containerHeightPx: Float,
    isEditMode: Boolean,
    siblingPoints: List<Pair<Float, Float>>,
    snapToGrid: Boolean,
    showGuides: Boolean,
    onActiveGuideChange: (Float?, Float?) -> Unit,
    onCommitPosition: (Float, Float) -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val widthPx = with(density) { nodeWidthDp.dp.toPx() }
    val heightPx = with(density) { nodeHeightDp.dp.toPx() }
    val maxX = (containerWidthPx - widthPx).coerceAtLeast(1f)
    val maxY = (containerHeightPx - heightPx).coerceAtLeast(1f)

    var isDragging by remember(stableKey) { mutableStateOf(false) }
    var posX by remember(stableKey) { mutableFloatStateOf(xFraction.coerceIn(0f, 1f) * maxX) }
    var posY by remember(stableKey) { mutableFloatStateOf(yFraction.coerceIn(0f, 1f) * maxY) }
    var lastCommittedFracs by remember(stableKey) { mutableStateOf(xFraction to yFraction) }

    val currentSiblings by rememberUpdatedState(siblingPoints)
    val currentSnapGrid by rememberUpdatedState(snapToGrid)
    val currentGuides by rememberUpdatedState(showGuides)
    val currentOnCommit by rememberUpdatedState(onCommitPosition)

    LaunchedEffect(xFraction, yFraction, maxX, maxY, isDragging) {
        if (!isDragging) {
            val targetX = xFraction.coerceIn(0f, 1f) * maxX
            val targetY = yFraction.coerceIn(0f, 1f) * maxY
            val fracsChanged = kotlin.math.abs(lastCommittedFracs.first - xFraction) > 0.004f ||
                kotlin.math.abs(lastCommittedFracs.second - yFraction) > 0.004f
            lastCommittedFracs = xFraction to yFraction
            val needsFlight = fracsChanged &&
                (kotlin.math.abs(posX - targetX) > 3f || kotlin.math.abs(posY - targetY) > 3f)

            if (needsFlight) {
                val animX = Animatable(posX)
                val animY = Animatable(posY)
                coroutineScope {
                    launch {
                        animX.animateTo(
                            targetValue = targetX,
                            animationSpec = spring(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessLow
                            )
                        ) { posX = value }
                    }
                    launch {
                        animY.animateTo(
                            targetValue = targetY,
                            animationSpec = spring(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessLow
                            )
                        ) { posY = value }
                    }
                }
            } else {
                posX = targetX
                posY = targetY
            }
        }
    }

    val dragLiftScale by animateFloatAsState(
        targetValue = if (isDragging) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 560f),
        label = "spatialDragLift"
    )

    Box(
        modifier = Modifier
            .zIndex(if (isDragging) 14f else 2f)
            .offset { IntOffset(posX.coerceIn(0f, maxX).roundToInt(), posY.coerceIn(0f, maxY).roundToInt()) }
            .width(nodeWidthDp.dp)
            .height(nodeHeightDp.dp)
            .graphicsLayer {
                scaleX = dragLiftScale
                scaleY = dragLiftScale
                alpha = if (isDragging) 0.94f else 1f
            }
            .onGloballyPositioned { coords ->
                reportNodeKey?.let { onReportNodeCenter(it, coords) }
            }
            .then(
                if (isEditMode) {
                    Modifier.pointerInput(stableKey, maxX, maxY) {
                        var grabX = 0f
                        var grabY = 0f
                        detectDragGestures(
                            onDragStart = { start ->
                                grabX = start.x
                                grabY = start.y
                                isDragging = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDragEnd = {
                                isDragging = false
                                val snapped = snapWithAlignmentGuides(
                                    rawX = (posX / maxX).coerceIn(0f, 1f),
                                    rawY = (posY / maxY).coerceIn(0f, 1f),
                                    siblingPoints = currentSiblings,
                                    enableGridSnap = currentSnapGrid,
                                    enableGuides = currentGuides
                                )
                                posX = snapped.xFraction * maxX
                                posY = snapped.yFraction * maxY
                                onActiveGuideChange(null, null)
                                currentOnCommit(snapped.xFraction, snapped.yFraction)
                            },
                            onDragCancel = {
                                isDragging = false
                                onActiveGuideChange(null, null)
                                posX = xFraction.coerceIn(0f, 1f) * maxX
                                posY = yFraction.coerceIn(0f, 1f) * maxY
                            }
                        ) { change, _ ->
                            change.consume()
                            val rawNextX = (posX + (change.position.x - grabX)).coerceIn(0f, maxX)
                            val rawNextY = (posY + (change.position.y - grabY)).coerceIn(0f, maxY)
                            val snapped = snapWithAlignmentGuides(
                                rawX = rawNextX / maxX,
                                rawY = rawNextY / maxY,
                                siblingPoints = currentSiblings,
                                enableGridSnap = false,
                                enableGuides = currentGuides
                            )
                            posX = rawNextX
                            posY = rawNextY
                            onActiveGuideChange(snapped.guideXFraction, snapped.guideYFraction)
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StylizedAppTile(
    app: LaunchableApp,
    placement: DrawerAppItem?,
    effectiveStyle: DrawerIconStyle,
    usageStat: AppUsageStat?,
    showTelemetryBadges: Boolean,
    scale: Float,
    isEditMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onInspect: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null
) {
    val bitmap = rememberAppIconBitmap(app)
    val title = placement?.customLabel?.takeIf { it.isNotBlank() } ?: app.label
    val launches = usageStat?.launchCount ?: 0
    val themeSpec = AmbientColors.currentSpec
    val iconShape = if (themeSpec.iconCornerRadiusDp >= 900) {
        CircleShape
    } else {
        RoundedCornerShape(themeSpec.iconCornerRadiusDp.coerceIn(6, 20).dp)
    }

    var isPressed by remember(app.stableKey) { mutableStateOf(false) }
    val isWideStyle = effectiveStyle == DrawerIconStyle.FROSTED_PILL ||
        effectiveStyle == DrawerIconStyle.TELEMETRY_CARD
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) {
            if (isWideStyle) FlagshipMotion.CHIP_PRESS_SCALE else FlagshipMotion.ICON_PRESS_SCALE
        } else 1f,
        animationSpec = FlagshipMotion.pressSpring(),
        label = "appTilePressScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
    ) {
        when (effectiveStyle) {
            DrawerIconStyle.FROSTED_PILL, DrawerIconStyle.TELEMETRY_CARD -> {
                val isDetailed = effectiveStyle == DrawerIconStyle.TELEMETRY_CARD
                val pillCorner = RoundedCornerShape(themeSpec.cardCornerRadiusDp.coerceIn(8, 22).dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(pillCorner)
                        .background(
                            Brush.verticalGradient(
                                colors = if (isDetailed) {
                                    listOf(themeSpec.frameTopColor.copy(alpha = 0.80f), themeSpec.frameBottomColor.copy(alpha = 0.74f))
                                } else {
                                    listOf(themeSpec.frameTopColor.copy(alpha = 0.70f), themeSpec.frameBottomColor.copy(alpha = 0.58f))
                                }
                            )
                        )
                        .border(
                            width = if (isEditMode) 1.15.dp else themeSpec.borderStrokeDp.dp.coerceAtMost(0.75.dp),
                            brush = if (isEditMode) {
                                Brush.linearGradient(listOf(AmbientColors.AccentSky.copy(alpha = 0.85f), AmbientColors.AccentSky.copy(alpha = 0.45f)))
                            } else {
                                themeSpec.specularBorderBrush
                            },
                            shape = pillCorner
                        )
                        .drawerAppGesture(
                            key = "tile_${app.stableKey}",
                            app = app,
                            isEditMode = isEditMode,
                            onTap = onClick,
                            onFallbackLongClick = onLongClick,
                            onPressChange = { isPressed = it }
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size((44f * scale).coerceIn(32f, 56f).dp)
                            .clip(iconShape)
                            .background(Color.White.copy(alpha = 0.06f)),
                        contentAlignment = Alignment.Center
                    ) {
                        AppBitmapIcon(
                            bitmap = bitmap,
                            contentDescription = title,
                            sizeDp = (36f * scale).coerceIn(26f, 48f).roundToInt()
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (12.5f * scale).coerceIn(10f, 16f).sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = AmbientColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isDetailed) {
                            val sizeMb = app.apkSizeBytes / (1024.0 * 1024.0)
                            Text(
                                text = "${app.category.label()} • ${"%.0f".format(sizeMb)} MB",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = (9.5f * scale).sp),
                                color = AmbientColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (launches > 0) {
                                Text(
                                    text = "${launches}×",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = (9.5f * scale).sp),
                                    color = AmbientColors.AccentSky
                                )
                            }
                        } else {
                            Text(
                                text = app.category.label(),
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = (9.5f * scale).sp),
                                color = AmbientColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            else -> {
                val isCleanOpenStyle =
                    effectiveStyle == DrawerIconStyle.PURE_MINIMAL ||
                        effectiveStyle == DrawerIconStyle.ORBITAL_CIRCLE
                val isOrbital = effectiveStyle == DrawerIconStyle.ORBITAL_CIRCLE || themeSpec.iconCornerRadiusDp >= 900
                val outerShape = RoundedCornerShape(themeSpec.cardCornerRadiusDp.coerceIn(8, 22).dp)
                val bgBrush = when {
                    isCleanOpenStyle -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    effectiveStyle == DrawerIconStyle.NEON_WIRE -> Brush.verticalGradient(
                        listOf(themeSpec.frameTopColor.copy(alpha = 0.72f), themeSpec.frameBottomColor.copy(alpha = 0.68f))
                    )
                    else -> Brush.verticalGradient(
                        listOf(themeSpec.frameTopColor.copy(alpha = 0.62f), themeSpec.frameBottomColor.copy(alpha = 0.48f))
                    )
                }
                val borderBrush = when {
                    isEditMode -> Brush.linearGradient(listOf(AmbientColors.AccentSky.copy(alpha = 0.85f), AmbientColors.AccentSky.copy(alpha = 0.42f)))
                    effectiveStyle == DrawerIconStyle.NEON_WIRE -> Brush.linearGradient(
                        listOf(AmbientColors.AccentSky.copy(alpha = 0.70f), AmbientColors.AccentWarm.copy(alpha = 0.55f))
                    )
                    isCleanOpenStyle -> null
                    else -> themeSpec.specularBorderBrush
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(outerShape)
                        .background(bgBrush)
                        .then(
                            if (borderBrush != null) {
                                Modifier.border(if (isEditMode) 1.15.dp else themeSpec.borderStrokeDp.dp.coerceAtMost(0.75.dp), borderBrush, outerShape)
                            } else {
                                Modifier
                            }
                        )
                        .drawerAppGesture(
                            key = "tile_${app.stableKey}",
                            app = app,
                            isEditMode = isEditMode,
                            onTap = onClick,
                            onFallbackLongClick = onLongClick,
                            onPressChange = { isPressed = it }
                        )
                        .padding(
                            horizontal = if (isCleanOpenStyle) 3.dp else 7.dp,
                            vertical = if (isCleanOpenStyle) 4.dp else 8.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCleanOpenStyle) 6.dp else 5.dp)
                ) {
                    val pedestalSize = if (isCleanOpenStyle) {
                        (56f * scale).coerceIn(36f, 70f).dp
                    } else {
                        (50f * scale).coerceIn(30f, 66f).dp
                    }
                    val iconPedestalShape = if (isOrbital) {
                        CircleShape
                    } else {
                        RoundedCornerShape(themeSpec.iconCornerRadiusDp.coerceIn(6, 20).dp)
                    }
                    Box(
                        modifier = Modifier.size(pedestalSize),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .liquidGlassSurface(
                                    shape = iconPedestalShape,
                                    tintColor = themeSpec.surfaceSlate,
                                    surfaceAlpha = if (isCleanOpenStyle) 0.11f else 0.14f,
                                    borderWidth = if (isOrbital) 0.75.dp else 0.55.dp,
                                    highlightIntensity = if (isCleanOpenStyle) 0.42f else 0.50f,
                                    accentRim = if (isOrbital) AmbientColors.AccentSky.copy(alpha = 0.55f) else themeSpec.specularRimTop
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AppBitmapIcon(
                                bitmap = bitmap,
                                contentDescription = title,
                                sizeDp = (42f * scale).coerceIn(26f, 56f).roundToInt()
                            )
                        }
                        if (showTelemetryBadges && launches > 0 && !isEditMode && !isCleanOpenStyle) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(AmbientColors.AccentSky.copy(alpha = 0.90f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "${launches}×",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = AmbientColors.DeepNightNavy
                                )
                            }
                        }
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = (11.5f * scale).coerceIn(10f, 14f).sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 13.5.sp
                        ),
                        color = AmbientColors.TextPrimary.copy(alpha = 0.94f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (isEditMode) {
            if (onInspect != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(3.dp)
                        .size(22.dp)
                        .tactileClickable(
                            pressedScale = 0.90f,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onInspect
                        )
                        .clip(CircleShape)
                        .background(Color(0xE608152C))
                        .border(0.75.dp, AmbientColors.AccentSky.copy(alpha = 0.75f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            if (onRemove != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(22.dp)
                        .tactileClickable(
                            pressedScale = 0.90f,
                            hapticOnTap = true,
                            showRipple = false,
                            onClick = onRemove
                        )
                        .clip(CircleShape)
                        .background(AmbientColors.AccentDanger.copy(alpha = 0.90f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StylizedFolderTile(
    folder: DrawerFolderItem,
    apps: List<LaunchableApp>,
    scale: Float = 1f,
    isEditMode: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val accent = Color(folder.accentHex)
    val folderCorner = RoundedCornerShape((22f * scale).coerceIn(14f, 22f).dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .tactileClickable(
                pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                showRipple = false,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .liquidGlassSurface(
                    shape = folderCorner,
                    tintColor = accent,
                    surfaceAlpha = 0.14f,
                    borderWidth = if (isEditMode) 1.15.dp else 0.7.dp,
                    highlightIntensity = 0.45f,
                    accentRim = accent.copy(alpha = 0.55f)
                )
                .padding(horizontal = (8f * scale).dp, vertical = (8f * scale).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            val preview = apps.take(4)
            val miniIconSize = (22f * scale).coerceIn(13f, 22f).roundToInt()
            Box(
                modifier = Modifier
                    .size((60f * scale).coerceIn(36f, 60f).dp)
                    .clip(RoundedCornerShape((16f * scale).coerceIn(10f, 16f).dp))
                    .background(Color.Black.copy(alpha = 0.24f))
                    .padding((5f * scale).dp),
                contentAlignment = Alignment.Center
            ) {
                if (preview.isEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.85f),
                        modifier = Modifier.size((26f * scale).dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy((3f * scale).dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy((3f * scale).dp)) {
                            preview.getOrNull(0)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, miniIconSize) }
                            preview.getOrNull(1)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, miniIconSize) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy((3f * scale).dp)) {
                            preview.getOrNull(2)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, miniIconSize) }
                            preview.getOrNull(3)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, miniIconSize) }
                        }
                    }
                }
            }

            Text(
                text = folder.name,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = (11.5f * scale).coerceIn(8.5f, 12f).sp,
                    fontWeight = FontWeight.Medium
                ),
                color = AmbientColors.TextPrimary.copy(alpha = 0.94f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        if (isEditMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(3.dp)
                    .size(22.dp)
                    .tactileClickable(
                        pressedScale = 0.90f,
                        hapticOnTap = true,
                        showRipple = false,
                        onClick = onClick
                    )
                    .clip(CircleShape)
                    .background(Color(0xE608152C))
                    .border(0.75.dp, accent.copy(alpha = 0.75f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(22.dp)
                    .tactileClickable(
                        pressedScale = 0.90f,
                        hapticOnTap = true,
                        showRipple = false,
                        onClick = onRemove
                    )
                    .clip(CircleShape)
                    .background(AmbientColors.AccentDanger.copy(alpha = 0.90f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
fun AppBitmapIcon(
    bitmap: ImageBitmap?,
    contentDescription: String,
    sizeDp: Int
) {
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = Modifier.size(sizeDp.dp)
        )
    } else {
        Icon(
            imageVector = Icons.Rounded.Apps,
            contentDescription = contentDescription,
            tint = AmbientColors.AccentSky,
            modifier = Modifier.size(sizeDp.dp)
        )
    }
}

@Composable
fun DeviceTelemetryWidgetContent(item: DrawerCommandWidgetItem) {
    val context = LocalContext.current
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val palette: WidgetTintPalette = remember(item.contentTint, AmbientColors.activeTheme) { resolveTintPalette(item.contentTint) }
    val scale = item.contentScale.coerceIn(0.75f, 1.35f)

    val snapshot = rememberLifecycleDeviceTelemetry(context = context, intervalMs = 10_000L)

    val ramFrac = if (snapshot.ramTotalMb > 0L) {
        (snapshot.ramUsedMb.toFloat() / snapshot.ramTotalMb.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val storageUsedGb = (snapshot.storageTotalGb - snapshot.storageFreeGb).coerceAtLeast(0.0)
    val storageFrac = if (snapshot.storageTotalGb > 0.0) {
        (storageUsedGb / snapshot.storageTotalGb).toFloat().coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = DrawerBuiltInWidgetType.DEVICE_TELEMETRY.title(locale).uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = (10.5f * scale).sp),
                    color = palette.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.12f))
                    .border(0.5.dp, palette.accent.copy(alpha = 0.28f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${snapshot.networkLabel} • ${snapshot.downBandwidthMbps} Mbps",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = (9.5f * scale).sp),
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeviceTelemetryPill(
                icon = if (snapshot.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                label = if (pt) "Bateria" else "Battery",
                badge = "${"%.1f".format(snapshot.batteryTempCelsius)}°C",
                value = "${snapshot.batteryPercent}%",
                progress = snapshot.batteryPercent / 100f,
                barColor = if (snapshot.isCharging) palette.good else palette.accent,
                palette = palette,
                scale = scale,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            DeviceTelemetryPill(
                icon = Icons.Rounded.Memory,
                label = "RAM",
                badge = "${(ramFrac * 100).roundToInt()}%",
                value = "${"%.1f".format(snapshot.ramUsedMb / 1024.0)} / ${"%.0f".format(snapshot.ramTotalMb / 1024.0)} GB",
                progress = ramFrac,
                barColor = palette.warm,
                palette = palette,
                scale = scale,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeviceTelemetryPill(
                icon = Icons.Rounded.Storage,
                label = if (pt) "Armaz." else "Storage",
                badge = "${(storageFrac * 100).roundToInt()}%",
                value = "${"%.0f".format(snapshot.storageFreeGb)} GB ${if (pt) "livres" else "free"}",
                progress = storageFrac,
                barColor = palette.accent,
                palette = palette,
                scale = scale,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            DeviceTelemetryPill(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                label = if (pt) "Volume Mídia" else "Media Vol",
                badge = if (snapshot.mediaVolumePercent == 0) (if (pt) "Mudo" else "Muted") else (if (pt) "Ativo" else "Active"),
                value = "${snapshot.mediaVolumePercent}%",
                progress = snapshot.mediaVolumePercent / 100f,
                barColor = palette.secondary,
                palette = palette,
                scale = scale,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun DeviceTelemetryPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    badge: String,
    value: String,
    progress: Float,
    barColor: Color,
    palette: WidgetTintPalette,
    scale: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.6.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = barColor, modifier = Modifier.size(13.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = (10f * scale).sp),
                    color = palette.muted,
                    maxLines = 1
                )
            }
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = (9f * scale).sp),
                color = barColor
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = (12.5f * scale).sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                    .height(4.5.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
fun RecentFrequentAppsWidgetContent(
    item: DrawerCommandWidgetItem,
    apps: List<LaunchableApp>,
    usageStats: Map<String, AppUsageStat>,
    onLaunchApp: (LaunchableApp) -> Unit,
    onInspectApp: (LaunchableApp) -> Unit
) {
    val locale = currentComposeLocale()
    val palette = remember(item.contentTint, AmbientColors.activeTheme) { resolveTintPalette(item.contentTint) }
    val scale = item.contentScale.coerceIn(0.75f, 1.35f)
    val ranked = remember(apps, usageStats) {
        apps.sortedWith(
            compareByDescending<LaunchableApp> { usageStats[it.stableKey]?.launchCount ?: 0 }
                .thenByDescending { usageStats[it.stableKey]?.lastLaunchedMillis ?: 0L }
                .thenBy { it.label }
        ).take(8)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = palette.warm,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = DrawerBuiltInWidgetType.RECENT_FREQUENT.title(locale).uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = (10.5f * scale).sp),
                    color = palette.secondary
                )
            }
            Text(
                text = "${ranked.size}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = (9.5f * scale).sp),
                color = palette.muted
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val firstRow = ranked.take(4)
            val secondRow = ranked.drop(4).take(4)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                firstRow.forEach { app ->
                    RecentAppMiniChip(
                        app = app,
                        launches = usageStats[app.stableKey]?.launchCount ?: 0,
                        palette = palette,
                        scale = scale,
                        onLaunch = { onLaunchApp(app) },
                        onInspect = { onInspectApp(app) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
            if (secondRow.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    secondRow.forEach { app ->
                        RecentAppMiniChip(
                            app = app,
                            launches = usageStats[app.stableKey]?.launchCount ?: 0,
                            palette = palette,
                            scale = scale,
                            onLaunch = { onLaunchApp(app) },
                            onInspect = { onInspectApp(app) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentAppMiniChip(
    app: LaunchableApp,
    launches: Int,
    palette: WidgetTintPalette,
    scale: Float,
    onLaunch: () -> Unit,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val bitmap = rememberAppIconBitmap(app)
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .tactilePressScale(
                interactionSource = interactionSource,
                pressedScale = FlagshipMotion.ICON_PRESS_SCALE
            )
            .clip(RoundedCornerShape(13.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(13.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onLaunch,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onInspect()
                }
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size((36f * scale).coerceIn(26f, 46f).dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center
        ) {
            AppBitmapIcon(
                bitmap = bitmap,
                contentDescription = app.label,
                sizeDp = (28f * scale).coerceIn(20f, 38f).roundToInt()
            )
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = (9.5f * scale).sp,
                fontWeight = FontWeight.Medium
            ),
            color = palette.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private data class ResolvedStudioFlight(
    val spec: StudioAppFlightSpec,
    val startPx: Offset,
    val controlPx: Offset,
    val endPx: Offset
)

private fun buildResolvedFlights(
    specs: List<StudioAppFlightSpec>,
    startCenters: Map<String, Offset>,
    endCenters: Map<String, Offset>,
    viewportWidthPx: Float,
    viewportHeightPx: Float
): List<ResolvedStudioFlight> {
    return specs.mapIndexed { idx, spec ->
        val start = startCenters[spec.sourceNodeKey] ?: Offset(
            x = (spec.fromXFrac * viewportWidthPx).coerceIn(32f, viewportWidthPx - 32f),
            y = (spec.fromYFrac * viewportHeightPx).coerceIn(32f, viewportHeightPx - 32f)
        )
        val end = endCenters[spec.targetNodeKey] ?: Offset(
            x = (spec.toXFrac * viewportWidthPx).coerceIn(32f, viewportWidthPx - 32f),
            y = (spec.toYFrac * viewportHeightPx).coerceIn(32f, viewportHeightPx - 32f)
        )
        val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
        val dx = end.x - start.x
        val dy = end.y - start.y
        val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val arcLift = (dist * 0.24f).coerceIn(36f, 150f) * if (idx % 2 == 0) -1f else 1f
        val perpX = -dy / dist
        val perpY = dx / dist
        val control = Offset(
            x = (mid.x + perpX * arcLift * 0.55f).coerceIn(20f, viewportWidthPx - 20f),
            y = (mid.y + perpY * arcLift * 0.55f - 44f).coerceIn(16f, viewportHeightPx - 16f)
        )
        ResolvedStudioFlight(
            spec = spec,
            startPx = start,
            controlPx = control,
            endPx = end
        )
    }
}

private fun quadraticPoint(t: Float, p0: Offset, ctrl: Offset, p1: Offset): Offset {
    val u = 1f - t
    return Offset(
        x = u * u * p0.x + 2f * u * t * ctrl.x + t * t * p1.x,
        y = u * u * p0.y + 2f * u * t * ctrl.y + t * t * p1.y
    )
}

@Composable
private fun StudioTransitionEffectsOverlay(
    event: StudioLayoutTransitionEvent?,
    resolvedFlights: List<ResolvedStudioFlight>,
    progress: Float,
    isFlyingNow: Boolean,
    settledBannerVisible: Boolean,
    appsByKey: Map<String, LaunchableApp>,
    ptBr: Boolean,
    viewportWidthPx: Float,
    viewportHeightPx: Float
) {
    val density = LocalDensity.current
    val badgeRadiusPx = with(density) { 21.dp.toPx() }

    Box(
        modifier = Modifier
            .zIndex(80f)
            .fillMaxSize()
    ) {
        if (isFlyingNow && resolvedFlights.isNotEmpty()) {
            // 1. Luminous trajectory paths + comet dots + landing shockwaves
            val isCompactViewport = viewportWidthPx < with(density) { 600.dp.toPx() }
            Canvas(modifier = Modifier.fillMaxSize()) {
                resolvedFlights.forEach { flight ->
                    val startDelay = (flight.spec.delayMs / 920f).coerceIn(0f, 0.30f)
                    val span = (1f - startDelay).coerceAtLeast(0.55f)
                    val rawLocalT = ((progress - startDelay) / span).coerceIn(0f, 1f)
                    val t = FastOutSlowInEasing.transform(rawLocalT)
                    val accent = Color(flight.spec.accentHex)

                    if (t > 0.005f && t < 0.995f) {
                        val path = Path().apply {
                            moveTo(flight.startPx.x, flight.startPx.y)
                            quadraticTo(
                                flight.controlPx.x,
                                flight.controlPx.y,
                                flight.endPx.x,
                                flight.endPx.y
                            )
                        }
                        // Subtle trajectory guide arc
                        drawPath(
                            path = path,
                            color = accent.copy(alpha = 0.28f * (1f - t * 0.35f)),
                            style = Stroke(
                                width = 1.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), phase = -t * 48f)
                            )
                        )
                    }

                    // Gentle landing ripple when icon arrives at target destination
                    if (t > 0.72f) {
                        val rippleT = ((t - 0.72f) / 0.28f).coerceIn(0f, 1f)
                        drawCircle(
                            color = accent.copy(alpha = (1f - rippleT) * 0.42f),
                            radius = badgeRadiusPx * (0.85f + rippleT * 1.15f),
                            center = flight.endPx,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                }
            }

            // 2. Real flying App Icon badges riding along the quadratic arcs
            // Shown for apps entering folders, catalog promotions, and compact portrait relayouts.
            resolvedFlights.forEach { flight ->
                val showFloatingBadge = isCompactViewport ||
                    flight.spec.targetKind == StudioFlightTargetKind.FOLDER_ABSORB ||
                    flight.spec.sourceNodeKey == "dock" ||
                    flight.spec.sourceNodeKey != flight.spec.targetNodeKey
                if (!showFloatingBadge) return@forEach

                val app = appsByKey[flight.spec.stableAppKey] ?: return@forEach
                val startDelay = (flight.spec.delayMs / 920f).coerceIn(0f, 0.30f)
                val span = (1f - startDelay).coerceAtLeast(0.55f)
                val rawLocalT = ((progress - startDelay) / span).coerceIn(0f, 1f)
                if (rawLocalT <= 0.005f || rawLocalT >= 0.995f) return@forEach
                val t = FastOutSlowInEasing.transform(rawLocalT)
                val pos = quadraticPoint(t, flight.startPx, flight.controlPx, flight.endPx)

                val iconScale = if (flight.spec.targetKind == StudioFlightTargetKind.FOLDER_ABSORB) {
                    (1.08f - t * 0.62f).coerceIn(0.42f, 1.1f)
                } else {
                    if (t < 0.8f) 0.92f + t * 0.16f else 1.05f - ((t - 0.8f) / 0.2f) * 0.05f
                }
                val iconAlpha = if (t > 0.85f) (1f - ((t - 0.85f) / 0.15f) * 0.7f) else 1f

                FlyingStudioIconBadge(
                    app = app,
                    accentColor = Color(flight.spec.accentHex),
                    centerPx = pos,
                    halfSizePx = badgeRadiusPx,
                    scale = iconScale,
                    alpha = iconAlpha,
                    maxW = viewportWidthPx,
                    maxH = viewportHeightPx
                )
            }
        }

        // 3. Top Choreography Status HUD Banner
        val showHud = event != null && (isFlyingNow || settledBannerVisible)
        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(tween(50)) + slideInVertically(tween(140)) { -it / 3 },
            exit = fadeOut(tween(240)) + slideOutVertically(tween(220)) { -it / 3 },
            modifier = Modifier
                .zIndex(90f)
                .align(Alignment.TopCenter)
                .padding(top = 8.dp, start = 16.dp, end = 16.dp)
        ) {
            val currentEvent = event ?: return@AnimatedVisibility
            val settled = !isFlyingNow && settledBannerVisible
            val hudAccent = when {
                settled -> Color(0xFF4ADE80)
                currentEvent.trigger == StudioTransitionTrigger.AI_ORGANIZE -> Color(0xFFA78BFA)
                else -> AmbientColors.AccentSky
            }
            val hudText = if (settled) {
                if (ptBr) currentEvent.donePtBr else currentEvent.doneEn
            } else {
                if (ptBr) currentEvent.headlinePtBr else currentEvent.headlineEn
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(AmbientColors.DialogSurfaceElevated.copy(alpha = 0.94f))
                    .border(0.75.dp, hudAccent.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (settled) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = hudAccent,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = hudAccent
                    )
                }
                Text(
                    text = hudText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AmbientColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FlyingStudioIconBadge(
    app: LaunchableApp,
    accentColor: Color,
    centerPx: Offset,
    halfSizePx: Float,
    scale: Float,
    alpha: Float,
    maxW: Float,
    maxH: Float
) {
    val bitmap = rememberAppIconBitmap(app)
    val xPx = (centerPx.x - halfSizePx).coerceIn(0f, (maxW - halfSizePx * 2f).coerceAtLeast(0f))
    val yPx = (centerPx.y - halfSizePx).coerceIn(0f, (maxH - halfSizePx * 2f).coerceAtLeast(0f))

    Box(
        modifier = Modifier
            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
            .size(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .clip(RoundedCornerShape(13.dp))
            .background(AmbientColors.DialogSurfaceElevated.copy(alpha = 0.92f))
            .border(0.75.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        AppBitmapIcon(
            bitmap = bitmap,
            contentDescription = app.label,
            sizeDp = 30
        )
    }
}
