package com.ambient.weatherlauncher.ui.widgets

import android.content.res.Configuration
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.ambient.weatherlauncher.data.model.AlignmentGuideLineDp
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.CalendarVisualStyle
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceConfig
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.GlobalWidgetThemePreset
import com.ambient.weatherlauncher.data.model.HomeAppFolder
import com.ambient.weatherlauncher.data.model.HomeAppShortcut
import com.ambient.weatherlauncher.data.model.HomeLayoutRectDp
import com.ambient.weatherlauncher.data.model.HomeMergeCandidateDp
import com.ambient.weatherlauncher.data.model.HomeScreenPage
import com.ambient.weatherlauncher.data.model.HomeShortcutPoint
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.MiniWidgetVisualStyle
import com.ambient.weatherlauncher.data.model.MobileWidgetLayout
import com.ambient.weatherlauncher.data.model.StatusBarVisualMode
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetContentTint
import com.ambient.weatherlauncher.data.model.WidgetFrameStyle
import com.ambient.weatherlauncher.data.model.WidgetGlobalStyleMapper
import com.ambient.weatherlauncher.data.model.WidgetThemeStyleSpec
import com.ambient.weatherlauncher.data.model.computeEdgeAutoScrollVelocityDp
import com.ambient.weatherlauncher.data.model.findHomeFolderMergeTarget
import com.ambient.weatherlauncher.data.model.snapWidgetMoveDp
import com.ambient.weatherlauncher.data.model.snapWidgetResizeDp
import com.ambient.weatherlauncher.data.model.updateOverscrollPullDownState
import com.ambient.weatherlauncher.data.model.updateOverscrollPullUpState
import com.ambient.weatherlauncher.ui.drawer.AppBitmapIcon
import com.ambient.weatherlauncher.ui.drawer.rememberAppIconBitmap
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.EcosystemThemeStudioDialog
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.LocalLauncherEffectsActive
import com.ambient.weatherlauncher.ui.theme.computeRainIntensity
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.flagshipSheetSurface
import com.ambient.weatherlauncher.ui.theme.isRainWeatherCondition
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import com.ambient.weatherlauncher.ui.theme.weatherGlassRaindrops
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import com.ambient.weatherlauncher.data.model.HomeLayoutMode
import com.ambient.weatherlauncher.data.model.HomePagedGridSpec
import com.ambient.weatherlauncher.data.model.LawnchairMotionPhysics
import com.ambient.weatherlauncher.data.model.PagedEdgeFlipDirection
import com.ambient.weatherlauncher.data.model.TopDragDropZone
import com.ambient.weatherlauncher.data.model.computeHomePagedGridSpec
import com.ambient.weatherlauncher.data.model.computeNormalizedWorkspaceParallax
import com.ambient.weatherlauncher.data.model.computeWorkspaceDepthState
import com.ambient.weatherlauncher.data.model.detectPagedEdgeFlipDirection
import com.ambient.weatherlauncher.data.model.detectTopDragDropZone
import com.ambient.weatherlauncher.data.model.findNearestFreePagedGridCell
import com.ambient.weatherlauncher.data.model.mapScreenToSpringLoadedWorkspaceCoord
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.viewmodel.DashboardUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt

sealed interface WidgetStyleTarget {
    data class AndroidAppWidget(val id: Int) : WidgetStyleTarget
    data class BuiltInWeatherWidget(val kind: WeatherWidgetKind) : WidgetStyleTarget
    data object AllWidgets : WidgetStyleTarget
}

data class CardBoundsConfig(
    val minWidthDp: Int,
    val maxWidthDp: Int,
    val minHeightDp: Int,
    val maxHeightDp: Int,
    val widthDp: Int,
    val heightDp: Int,
    val xFraction: Float,
    val yFraction: Float,
    val frameStyle: WidgetFrameStyle,
    val backgroundOpacity: Float,
    val cornerRadiusDp: Int
)

data class ActiveWidgetLandingPreview(
    val leftDp: Float,
    val topDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val cornerRadiusDp: Int = 22,
    val isSnapped: Boolean = false,
    val hasOverlap: Boolean = false
)

data class ActiveHomeSnapState(
    val guides: List<AlignmentGuideLineDp> = emptyList(),
    val matchedWidthDp: Int? = null,
    val matchedHeightDp: Int? = null,
    val activeCardKey: String? = null,
    val landingPreview: ActiveWidgetLandingPreview? = null
)

/**
 * Pure helper: detects whether a candidate widget landing rectangle overlaps any sibling item
 * beyond [toleranceDp] so the real-time landing preview can warn before drop.
 */
internal fun hasWidgetLandingOverlap(
    candidate: HomeLayoutRectDp,
    siblings: List<HomeLayoutRectDp>,
    toleranceDp: Float = 2f
): Boolean {
    val cLeft = candidate.leftDp + toleranceDp
    val cTop = candidate.topDp + toleranceDp
    val cRight = candidate.rightDp - toleranceDp
    val cBottom = candidate.bottomDp - toleranceDp
    if (cRight <= cLeft || cBottom <= cTop) return false
    return siblings.any { other ->
        other.key != candidate.key &&
            cLeft < other.rightDp - toleranceDp &&
            cRight > other.leftDp + toleranceDp &&
            cTop < other.bottomDp - toleranceDp &&
            cBottom > other.topDp + toleranceDp
    }
}

class MobileCanvasDragAutoScroller(
    val scrollState: ScrollState,
    val density: Density,
    val getViewportHeightDp: () -> Float
) {
    var activeItemKey by mutableStateOf<String?>(null)
    var topGlowIntensity by mutableFloatStateOf(0f)
    var bottomGlowIntensity by mutableFloatStateOf(0f)
    var smoothedVelocityDpPerSec by mutableFloatStateOf(0f)

    private var pointerViewportYDp by mutableFloatStateOf(0f)
    private var startPointerViewportYDp by mutableFloatStateOf(0f)
    private var minPointerViewportYDp by mutableFloatStateOf(0f)
    private var maxPointerViewportYDp by mutableFloatStateOf(0f)
    private var cardTopViewportYDp by mutableFloatStateOf(0f)
    private var cardBottomViewportYDp by mutableFloatStateOf(0f)
    private var lastMoveDeltaYDp by mutableFloatStateOf(0f)
    private var onScrolledDelta: ((deltaPx: Float, speedDpPerSec: Float) -> Unit)? = null

    val suppressMagneticYSnap: Boolean
        get() = abs(smoothedVelocityDpPerSec) >= 40f

    fun startDrag(
        itemKey: String,
        cardTopPx: Float,
        cardHeightPx: Float,
        pointerLocalY: Float,
        onScrolled: (deltaPx: Float, speedDpPerSec: Float) -> Unit
    ) {
        activeItemKey = itemKey
        onScrolledDelta = onScrolled
        smoothedVelocityDpPerSec = 0f
        topGlowIntensity = 0f
        bottomGlowIntensity = 0f
        val scrollY = scrollState.value.toFloat()
        val initialPointerVpDp = with(density) { (cardTopPx + pointerLocalY - scrollY).toDp().value }
        startPointerViewportYDp = initialPointerVpDp
        minPointerViewportYDp = initialPointerVpDp
        maxPointerViewportYDp = initialPointerVpDp
        lastMoveDeltaYDp = 0f
        updateTelemetry(cardTopPx, cardHeightPx, pointerLocalY, moveDeltaYPx = 0f)
    }

    fun updateTelemetry(
        cardTopPx: Float,
        cardHeightPx: Float,
        pointerLocalY: Float,
        moveDeltaYPx: Float
    ) {
        val scrollY = scrollState.value.toFloat()
        with(density) {
            cardTopViewportYDp = (cardTopPx - scrollY).toDp().value
            cardBottomViewportYDp = (cardTopPx + cardHeightPx - scrollY).toDp().value
            val pVp = (cardTopPx + pointerLocalY - scrollY).toDp().value
            pointerViewportYDp = pVp
            minPointerViewportYDp = minOf(minPointerViewportYDp, pVp)
            maxPointerViewportYDp = maxOf(maxPointerViewportYDp, pVp)
            val deltaDp = moveDeltaYPx.toDp().value
            if (abs(deltaDp) > 0.1f) {
                lastMoveDeltaYDp = deltaDp
            }
        }
    }

    fun endDrag(itemKey: String) {
        if (activeItemKey == itemKey) {
            activeItemKey = null
            onScrolledDelta = null
            smoothedVelocityDpPerSec = 0f
            topGlowIntensity = 0f
            bottomGlowIntensity = 0f
        }
    }

    internal suspend fun runAutoScrollLoop() {
        var lastNanos = withFrameNanos { it }
        while (activeItemKey != null) {
            val nowNanos = withFrameNanos { it }
            val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = nowNanos

            val target = computeEdgeAutoScrollVelocityDp(
                pointerViewportYDp = pointerViewportYDp,
                cardTopViewportYDp = cardTopViewportYDp,
                cardBottomViewportYDp = cardBottomViewportYDp,
                viewportHeightDp = getViewportHeightDp(),
                startPointerViewportYDp = startPointerViewportYDp,
                minPointerViewportYDp = minPointerViewportYDp,
                maxPointerViewportYDp = maxPointerViewportYDp,
                lastMoveDeltaYDp = lastMoveDeltaYDp
            )

            val canScrollUp = scrollState.value > 0
            val canScrollDown = scrollState.value < scrollState.maxValue
            val clampedTargetVel = when {
                target.velocityDpPerSec < 0f && !canScrollUp -> 0f
                target.velocityDpPerSec > 0f && !canScrollDown -> 0f
                else -> target.velocityDpPerSec
            }

            val blend = (1f - exp(-13f * dtSec)).coerceIn(0.05f, 1f)
            smoothedVelocityDpPerSec += (clampedTargetVel - smoothedVelocityDpPerSec) * blend
            topGlowIntensity += ((if (canScrollUp) target.topEdgeIntensity else 0f) - topGlowIntensity) * blend
            bottomGlowIntensity += ((if (canScrollDown) target.bottomEdgeIntensity else 0f) - bottomGlowIntensity) * blend

            if (abs(smoothedVelocityDpPerSec) > 2f && dtSec > 0f) {
                val desiredPx = with(density) { (smoothedVelocityDpPerSec * dtSec).dp.toPx() }
                val consumedPx = scrollState.scrollBy(desiredPx)
                if (abs(consumedPx) > 0.05f) {
                    onScrolledDelta?.invoke(consumedPx, abs(smoothedVelocityDpPerSec))
                }
            }
        }
    }
}

@Composable
private fun EdgeAutoScrollGlowOverlay(
    scroller: MobileCanvasDragAutoScroller,
    viewportHeightDp: Float,
    modifier: Modifier = Modifier
) {
    if (scroller.activeItemKey == null &&
        scroller.topGlowIntensity <= 0.01f &&
        scroller.bottomGlowIntensity <= 0.01f
    ) {
        return
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(viewportHeightDp.dp)
    ) {
        if (scroller.topGlowIntensity > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                AmbientColors.AccentSky.copy(alpha = (scroller.topGlowIntensity * 0.16f).coerceIn(0f, 0.20f)),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        if (scroller.bottomGlowIntensity > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                AmbientColors.AccentSky.copy(alpha = (scroller.bottomGlowIntensity * 0.18f).coerceIn(0f, 0.22f))
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun WidgetLandingPreviewBox(
    preview: ActiveWidgetLandingPreview,
    modifier: Modifier = Modifier
) {
    val animatedLeft by animateFloatAsState(
        targetValue = preview.leftDp,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = 760f
        ),
        label = "widgetLandingLeft"
    )
    val animatedTop by animateFloatAsState(
        targetValue = preview.topDp,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = 760f
        ),
        label = "widgetLandingTop"
    )
    val animatedWidth by animateFloatAsState(
        targetValue = preview.widthDp,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = 760f
        ),
        label = "widgetLandingWidth"
    )
    val animatedHeight by animateFloatAsState(
        targetValue = preview.heightDp,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = 760f
        ),
        label = "widgetLandingHeight"
    )

    val accentColor = when {
        preview.hasOverlap -> AmbientColors.AccentWarm
        preview.isSnapped -> AmbientColors.AccentSky
        else -> AmbientColors.AccentSky
    }
    val fillAlpha = when {
        preview.hasOverlap -> 0.16f
        preview.isSnapped -> 0.18f
        else -> 0.12f
    }
    val borderAlpha = when {
        preview.hasOverlap -> 0.88f
        preview.isSnapped -> 0.90f
        else -> 0.68f
    }
    val radius = preview.cornerRadiusDp.coerceIn(6, 36).dp
    val shape = RoundedCornerShape(radius)

    Box(
        modifier = modifier
            .offset(x = animatedLeft.dp, y = animatedTop.dp)
            .size(width = animatedWidth.dp, height = animatedHeight.dp)
            .clip(shape)
            .background(accentColor.copy(alpha = fillAlpha))
            .border(
                width = if (preview.isSnapped || preview.hasOverlap) 1.75.dp else 1.25.dp,
                color = accentColor.copy(alpha = borderAlpha),
                shape = shape
            )
    ) {
        // Precision inner dashed frame + corner target ticks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = 6.dp.toPx()
            val tickLen = 14.dp.toPx().coerceAtMost(minOf(size.width, size.height) * 0.25f)
            val tickStroke = 2.dp.toPx()
            val tickColor = accentColor.copy(alpha = 0.92f)

            // Top-left corner bracket
            drawLine(tickColor, Offset(inset, inset), Offset(inset + tickLen, inset), tickStroke)
            drawLine(tickColor, Offset(inset, inset), Offset(inset, inset + tickLen), tickStroke)
            // Top-right corner bracket
            drawLine(tickColor, Offset(size.width - inset, inset), Offset(size.width - inset - tickLen, inset), tickStroke)
            drawLine(tickColor, Offset(size.width - inset, inset), Offset(size.width - inset, inset + tickLen), tickStroke)
            // Bottom-left corner bracket
            drawLine(tickColor, Offset(inset, size.height - inset), Offset(inset + tickLen, size.height - inset), tickStroke)
            drawLine(tickColor, Offset(inset, size.height - inset), Offset(inset, size.height - inset - tickLen), tickStroke)
            // Bottom-right corner bracket
            drawLine(tickColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - tickLen, size.height - inset), tickStroke)
            drawLine(tickColor, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - tickLen), tickStroke)
        }

        // Compact live dimension/alignment badge inside the landing footprint
        if (animatedWidth >= 100f && animatedHeight >= 52f) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(AmbientColors.DialogSurfaceElevated.copy(alpha = 0.86f))
                    .border(0.75.dp, accentColor.copy(alpha = 0.65f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.5.dp)
            ) {
                Text(
                    text = "${preview.widthDp.roundToInt()} × ${preview.heightDp.roundToInt()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = accentColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HomeAlignmentGuidesOverlay(
    snapState: ActiveHomeSnapState,
    modifier: Modifier = Modifier
) {
    if (snapState.guides.isEmpty() && snapState.landingPreview == null) return
    Box(modifier = modifier) {
        snapState.landingPreview?.let { preview ->
            WidgetLandingPreviewBox(preview = preview)
        }
        if (snapState.guides.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                for (guide in snapState.guides) {
                    val lineColor = if (guide.isEmphasized) {
                        AmbientColors.AccentWarm.copy(alpha = 0.72f)
                    } else {
                        AmbientColors.AccentSky.copy(alpha = 0.64f)
                    }
                    val strokePx = (if (guide.isEmphasized) 1.4.dp else 1.dp).toPx()
                    if (guide.isVertical) {
                        val xPx = guide.coordDp.dp.toPx().coerceIn(0f, size.width)
                        drawLine(
                            color = lineColor,
                            start = Offset(xPx, 0f),
                            end = Offset(xPx, size.height),
                            strokeWidth = strokePx,
                            pathEffect = dash
                        )
                    } else {
                        val yPx = guide.coordDp.dp.toPx().coerceIn(0f, size.height)
                        drawLine(
                            color = lineColor,
                            start = Offset(0f, yPx),
                            end = Offset(size.width, yPx),
                            strokeWidth = strokePx,
                            pathEffect = dash
                        )
                    }
                }
            }
        }
    }
}

fun shouldUseFreeformDashboard(widthDp: Float, heightDp: Float): Boolean =
    widthDp >= 840f && heightDp >= 520f

fun adaptiveColumnCount(widthDp: Float): Int =
    if (widthDp >= 600f) 2 else 1

fun adaptiveCardHeightDp(kind: WeatherWidgetKind, singleColumn: Boolean): Int = when (kind) {
    WeatherWidgetKind.CLOCK_DATE -> if (singleColumn) 128 else 138
    WeatherWidgetKind.CURRENT_WEATHER -> if (singleColumn) 156 else 164
    WeatherWidgetKind.HOURLY_FORECAST -> 182
    WeatherWidgetKind.RAIN_PER_MINUTE -> 212
    WeatherWidgetKind.SNOW_FROST -> 196
    WeatherWidgetKind.WIND_COMPASS -> 200
    WeatherWidgetKind.AIR_QUALITY_POLLEN -> 232
    WeatherWidgetKind.ATMOSPHERE_PRESSURE -> 212
    WeatherWidgetKind.SUN_MOON_UV -> 222
    WeatherWidgetKind.DAILY_FORECAST -> 268
    WeatherWidgetKind.STORM_INSTABILITY -> 192
    WeatherWidgetKind.GMAIL_INBOX -> if (singleColumn) 280 else 256
    WeatherWidgetKind.MINI_BATTERY,
    WeatherWidgetKind.MINI_NETWORK_SIGNAL,
    WeatherWidgetKind.MINI_STORAGE,
    WeatherWidgetKind.MINI_MEMORY_RAM,
    WeatherWidgetKind.MINI_MEDIA_AUDIO,
    WeatherWidgetKind.MINI_ALTITUDE_FREEZE,
    WeatherWidgetKind.MINI_BARO_PRESSURE,
    WeatherWidgetKind.MINI_COMPASS_WIND,
    WeatherWidgetKind.MINI_LUX_SOLAR,
    WeatherWidgetKind.MINI_THERMAL_COMFORT,
    WeatherWidgetKind.MINI_AIR_DENSITY,
    WeatherWidgetKind.MINI_INCLINOMETER,
    WeatherWidgetKind.MINI_MAGNETOMETER,
    WeatherWidgetKind.MINI_MOTION_GFORCE -> 96
    WeatherWidgetKind.ANDROID_STATUS_BAR -> 68
    WeatherWidgetKind.CALENDAR -> 240
}

internal data class ResolvedMobileWeatherItem(
    val config: WeatherWidgetConfig,
    val layout: MobileWidgetLayout
)

internal data class ResolvedMobileBoundItem(
    val config: BoundWidgetConfig,
    val layout: MobileWidgetLayout
)

internal data class ResolvedMobileShortcutItem(
    val shortcut: HomeAppShortcut,
    val point: HomeShortcutPoint
)

internal data class ResolvedMobileFolderItem(
    val folder: HomeAppFolder,
    val point: HomeShortcutPoint
)

internal data class MobileFreeformPlan(
    val weatherItems: List<ResolvedMobileWeatherItem>,
    val boundItems: List<ResolvedMobileBoundItem>,
    val shortcutItems: List<ResolvedMobileShortcutItem>,
    val folderItems: List<ResolvedMobileFolderItem> = emptyList(),
    val canvasHeightDp: Float
)

internal fun mobileWeatherMinWidthDp(kind: WeatherWidgetKind): Int = when {
    kind.isMiniSystemWidget -> 76
    kind == WeatherWidgetKind.ANDROID_STATUS_BAR -> 130
    else -> (kind.minWidthDp * 0.72f).roundToInt().coerceIn(96, 155)
}

internal fun mobileWeatherMinHeightDp(kind: WeatherWidgetKind): Int = when {
    kind.isMiniSystemWidget -> 52
    kind == WeatherWidgetKind.ANDROID_STATUS_BAR -> 46
    else -> (kind.minHeightDp * 0.65f).roundToInt().coerceIn(58, 120)
}

private fun MobileWidgetLayout.clampedForMobile(
    minW: Int,
    maxW: Int,
    minH: Int,
    maxH: Int
): MobileWidgetLayout {
    val clampedW = widthDp.coerceIn(minW, maxW.coerceAtLeast(minW))
    val clampedH = heightDp.coerceIn(minH, maxH.coerceAtLeast(minH))
    return MobileWidgetLayout(
        xFraction = xFraction.coerceIn(0f, 1f),
        yDp = yDp.coerceAtLeast(0f),
        widthDp = clampedW,
        heightDp = clampedH,
        pageIndex = pageIndex.coerceAtLeast(0)
    )
}

internal fun resolveMobileFreeformPlan(
    weatherWidgets: List<WeatherWidgetConfig>,
    boundWidgets: List<BoundWidgetConfig>,
    homeShortcuts: List<HomeAppShortcut>,
    homeFolders: List<HomeAppFolder> = emptyList(),
    canvasWidthDp: Float,
    viewportHeightDp: Float,
    isLandscape: Boolean,
    isEditMode: Boolean = false
): MobileFreeformPlan {
    val safeCanvasW = canvasWidthDp.coerceAtLeast(240f)
    val maxWidgetW = safeCanvasW.roundToInt().coerceAtLeast(BoundWidgetConfig.MIN_MOBILE_WIDTH_DP)
    val colGapDp = 10f
    val rowGapDp = 10f
    val defaultCols = when {
        safeCanvasW >= 900f -> 3
        isLandscape || safeCanvasW >= 560f -> 2
        else -> 1
    }
    val defaultColW = if (defaultCols == 1) {
        maxWidgetW
    } else {
        ((safeCanvasW - colGapDp * (defaultCols - 1)) / defaultCols.toFloat())
            .roundToInt()
            .coerceAtLeast(140)
    }

    val order = WeatherWidgetKind.entries
    val enabledWeather = weatherWidgets
        .filter { it.enabled && it.kind != WeatherWidgetKind.ANDROID_STATUS_BAR }
        .sortedBy { order.indexOf(it.kind) }

    val savedWeather = mutableMapOf<WeatherWidgetKind, MobileWidgetLayout>()
    val savedBound = mutableMapOf<Int, MobileWidgetLayout>()
    val savedShortcuts = mutableMapOf<String, HomeShortcutPoint>()
    val savedFolders = mutableMapOf<String, HomeShortcutPoint>()

    enabledWeather.forEach { cfg ->
        val raw = if (isLandscape) cfg.mobileLandscape else cfg.mobilePortrait
        if (raw != null) {
            val minW = mobileWeatherMinWidthDp(cfg.kind).coerceAtMost(maxWidgetW)
            val minH = mobileWeatherMinHeightDp(cfg.kind)
            savedWeather[cfg.kind] = raw.clampedForMobile(
                minW = minW,
                maxW = maxOf(BoundWidgetConfig.MAX_MOBILE_WIDTH_DP, cfg.kind.maxWidthDp).coerceAtMost(maxWidgetW),
                minH = minH,
                maxH = maxOf(BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP, cfg.kind.maxHeightDp)
            )
        }
    }
    boundWidgets.forEach { cfg ->
        val raw = if (isLandscape) cfg.mobileLandscape else cfg.mobilePortrait
        if (raw != null) {
            val minW = BoundWidgetConfig.MIN_MOBILE_WIDTH_DP.coerceAtMost(maxWidgetW)
            savedBound[cfg.appWidgetId] = raw.clampedForMobile(
                minW = minW,
                maxW = BoundWidgetConfig.MAX_MOBILE_WIDTH_DP.coerceAtMost(maxWidgetW),
                minH = BoundWidgetConfig.MIN_MOBILE_HEIGHT_DP,
                maxH = BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP
            )
        }
    }
    homeShortcuts.forEach { sc ->
        val raw = if (isLandscape) sc.mobileLandscape else sc.mobilePortrait
        if (raw != null) {
            savedShortcuts[sc.id] = HomeShortcutPoint(
                xFraction = raw.xFraction.coerceIn(0f, 1f),
                yDp = raw.yDp.coerceAtLeast(0f)
            )
        }
    }
    homeFolders.forEach { folder ->
        val raw = if (isLandscape) folder.mobileLandscape else folder.mobilePortrait
        if (raw != null) {
            savedFolders[folder.id] = HomeShortcutPoint(
                xFraction = raw.xFraction.coerceIn(0f, 1f),
                yDp = raw.yDp.coerceAtLeast(0f)
            )
        }
    }

    val savedWidgetBottom = maxOf(
        savedWeather.values.maxOfOrNull { it.yDp + it.heightDp } ?: 0f,
        savedBound.values.maxOfOrNull { it.yDp + it.heightDp } ?: 0f
    )
    val hasAnySavedWidget = savedWeather.isNotEmpty() || savedBound.isNotEmpty()
    val startY = if (hasAnySavedWidget && savedWidgetBottom > 0f) savedWidgetBottom + rowGapDp else 0f
    val colCursorY = FloatArray(defaultCols) { startY }

    fun placeNextLayout(minW: Int, maxW: Int, minH: Int, maxH: Int, defaultH: Int): MobileWidgetLayout {
        val targetCol = colCursorY.indices.minByOrNull { colCursorY[it] } ?: 0
        val yDp = colCursorY[targetCol]
        val wDp = defaultColW.coerceIn(minW, maxW.coerceAtLeast(minW))
        val hDp = defaultH.coerceIn(minH, maxH.coerceAtLeast(minH))
        val xFrac = if (defaultCols <= 1 || targetCol == 0) 0f else 1f
        colCursorY[targetCol] = yDp + hDp + rowGapDp
        return MobileWidgetLayout(xFraction = xFrac, yDp = yDp, widthDp = wDp, heightDp = hDp)
    }

    var miniSlotCol = 0
    var miniRowYDp = startY
    fun resolveWeatherItem(cfg: WeatherWidgetConfig): ResolvedMobileWeatherItem {
        savedWeather[cfg.kind]?.let { return ResolvedMobileWeatherItem(cfg, it) }
        val minW = mobileWeatherMinWidthDp(cfg.kind).coerceAtMost(maxWidgetW)
        val minH = mobileWeatherMinHeightDp(cfg.kind)
        val maxW = maxOf(BoundWidgetConfig.MAX_MOBILE_WIDTH_DP, cfg.kind.maxWidthDp).coerceAtMost(maxWidgetW)
        val maxH = maxOf(BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP, cfg.kind.maxHeightDp)
        if (cfg.kind.isMiniSystemWidget && defaultCols == 1 && safeCanvasW >= minW * 2 + colGapDp) {
            if (miniSlotCol == 0) {
                miniRowYDp = colCursorY.maxOrNull() ?: startY
            }
            val pairW = ((safeCanvasW - colGapDp) / 2f).roundToInt().coerceIn(minW, maxW.coerceAtLeast(minW))
            val pairH = adaptiveCardHeightDp(cfg.kind, singleColumn = true).coerceIn(minH, maxH.coerceAtLeast(minH))
            val xFrac = if (miniSlotCol == 0) 0f else 1f
            val layout = MobileWidgetLayout(xFraction = xFrac, yDp = miniRowYDp, widthDp = pairW, heightDp = pairH)
            colCursorY.fill(maxOf(colCursorY.maxOrNull() ?: 0f, miniRowYDp + pairH + rowGapDp))
            miniSlotCol = 1 - miniSlotCol
            return ResolvedMobileWeatherItem(cfg, layout)
        }
        miniSlotCol = 0
        return ResolvedMobileWeatherItem(
            cfg,
            placeNextLayout(minW, maxW, minH, maxH, adaptiveCardHeightDp(cfg.kind, defaultCols == 1))
        )
    }

    fun layoutUnpositionedIconRowPoints(rowStartYDp: Float, count: Int): List<HomeShortcutPoint> {
        if (count <= 0) return emptyList()
        val tileW = 78f
        val tileH = 80f
        val minGap = 6f
        val perRow = (((safeCanvasW + minGap) / (tileW + minGap)).toInt()).coerceAtLeast(1)
        return List(count) { idx ->
            val col = idx % perRow
            val row = idx / perRow
            val xFrac = if (perRow <= 1) 0f else (col.toFloat() / (perRow - 1)).coerceIn(0f, 1f)
            HomeShortcutPoint(
                xFraction = xFrac,
                yDp = rowStartYDp + row * (tileH + 8f)
            )
        }
    }

    val isHeroKind: (WeatherWidgetKind) -> Boolean = {
        it == WeatherWidgetKind.CLOCK_DATE || it == WeatherWidgetKind.CURRENT_WEATHER
    }
    val heroWeather = enabledWeather.filter { isHeroKind(it.kind) }
    val bodyWeather = enabledWeather.filterNot { isHeroKind(it.kind) }

    val resolvedWeatherByKind = LinkedHashMap<WeatherWidgetKind, ResolvedMobileWeatherItem>()
    heroWeather.forEach { cfg ->
        resolvedWeatherByKind[cfg.kind] = resolveWeatherItem(cfg)
    }

    val unpositionedFolders = homeFolders.filter { !savedFolders.containsKey(it.id) }
    val unpositionedShortcuts = homeShortcuts.filter { !savedShortcuts.containsKey(it.id) }
    val unpositionedTotalCount = unpositionedFolders.size + unpositionedShortcuts.size
    val autoFolderPoints = mutableMapOf<String, HomeShortcutPoint>()
    val autoShortcutPoints = mutableMapOf<String, HomeShortcutPoint>()

    if (!hasAnySavedWidget && unpositionedTotalCount > 0) {
        val rowStart = maxOf(
            colCursorY.maxOrNull() ?: 0f,
            (savedFolders.values.maxOfOrNull { it.yDp + 80f } ?: 0f).let { if (it > 0f) it + rowGapDp else 0f },
            (savedShortcuts.values.maxOfOrNull { it.yDp + 80f } ?: 0f).let { if (it > 0f) it + rowGapDp else 0f }
        )
        val pts = layoutUnpositionedIconRowPoints(rowStart, unpositionedTotalCount)
        unpositionedFolders.forEachIndexed { i, folder -> autoFolderPoints[folder.id] = pts[i] }
        unpositionedShortcuts.forEachIndexed { i, sc -> autoShortcutPoints[sc.id] = pts[unpositionedFolders.size + i] }
        val maxEndY = (pts.maxOfOrNull { it.yDp + 80f } ?: rowStart) + 10f
        colCursorY.fill(maxOf(colCursorY.maxOrNull() ?: 0f, maxEndY))
    }

    bodyWeather.forEach { cfg ->
        resolvedWeatherByKind[cfg.kind] = resolveWeatherItem(cfg)
    }

    val resolvedBound = boundWidgets.map { cfg ->
        val existing = savedBound[cfg.appWidgetId]
        val layout = existing ?: run {
            val minW = BoundWidgetConfig.MIN_MOBILE_WIDTH_DP.coerceAtMost(maxWidgetW)
            placeNextLayout(
                minW = minW,
                maxW = BoundWidgetConfig.MAX_MOBILE_WIDTH_DP.coerceAtMost(maxWidgetW),
                minH = BoundWidgetConfig.MIN_MOBILE_HEIGHT_DP,
                maxH = BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP,
                defaultH = cfg.heightDp
            )
        }
        ResolvedMobileBoundItem(cfg, layout)
    }

    val weatherItems = enabledWeather.mapNotNull { resolvedWeatherByKind[it.kind] }

    if (hasAnySavedWidget && unpositionedTotalCount > 0) {
        val currentBottom = maxOf(
            weatherItems.maxOfOrNull { it.layout.yDp + it.layout.heightDp } ?: 0f,
            resolvedBound.maxOfOrNull { it.layout.yDp + it.layout.heightDp } ?: 0f,
            savedFolders.values.maxOfOrNull { it.yDp + 80f } ?: 0f,
            savedShortcuts.values.maxOfOrNull { it.yDp + 80f } ?: 0f
        )
        val rowStart = if (currentBottom > 0f) currentBottom + rowGapDp else 0f
        val pts = layoutUnpositionedIconRowPoints(rowStart, unpositionedTotalCount)
        unpositionedFolders.forEachIndexed { i, folder -> autoFolderPoints[folder.id] = pts[i] }
        unpositionedShortcuts.forEachIndexed { i, sc -> autoShortcutPoints[sc.id] = pts[unpositionedFolders.size + i] }
    }

    val folderItems = homeFolders.mapNotNull { folder ->
        val pt = savedFolders[folder.id] ?: autoFolderPoints[folder.id]
        pt?.let { ResolvedMobileFolderItem(folder, it) }
    }
    val shortcutItems = homeShortcuts.mapNotNull { sc ->
        val pt = savedShortcuts[sc.id] ?: autoShortcutPoints[sc.id]
        pt?.let { ResolvedMobileShortcutItem(sc, it) }
    }

    val maxWidgetBottom = maxOf(
        weatherItems.maxOfOrNull { it.layout.yDp + it.layout.heightDp } ?: 0f,
        resolvedBound.maxOfOrNull { it.layout.yDp + it.layout.heightDp } ?: 0f
    )
    val maxIconBottom = maxOf(
        folderItems.maxOfOrNull { it.point.yDp + 80f } ?: 0f,
        shortcutItems.maxOfOrNull { it.point.yDp + 80f } ?: 0f
    )
    val maxBottom = maxOf(maxWidgetBottom, maxIconBottom)
    val maxWidgetTop = maxOf(
        weatherItems.maxOfOrNull { it.layout.yDp } ?: 0f,
        resolvedBound.maxOfOrNull { it.layout.yDp } ?: 0f
    )
    val canvasHeightDp = if (isEditMode) {
        maxOf(viewportHeightDp, maxBottom + 360f, maxWidgetTop + BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP)
    } else {
        maxOf(viewportHeightDp, maxBottom + 88f)
    }

    return MobileFreeformPlan(
        weatherItems = weatherItems,
        boundItems = resolvedBound,
        shortcutItems = shortcutItems,
        folderItems = folderItems,
        canvasHeightDp = canvasHeightDp
    )
}

internal data class MobileHorizontalPageSlice(
    val pageIndex: Int,
    val weatherItems: List<ResolvedMobileWeatherItem>,
    val boundItems: List<ResolvedMobileBoundItem>,
    val shortcutItems: List<ResolvedMobileShortcutItem>,
    val folderItems: List<ResolvedMobileFolderItem>
)

internal data class MobileHorizontalPagesPlan(
    val pages: List<MobileHorizontalPageSlice>,
    val pageCount: Int,
    val pageViewportHeightDp: Float,
    val itemPageByKey: Map<String, Int>,
    val hasExplicitPagedPositions: Boolean
)

internal fun resolveMobileHorizontalPagesPlan(
    weatherWidgets: List<WeatherWidgetConfig>,
    boundWidgets: List<BoundWidgetConfig>,
    homeShortcuts: List<HomeAppShortcut>,
    homeFolders: List<HomeAppFolder> = emptyList(),
    canvasWidthDp: Float,
    viewportHeightDp: Float,
    isLandscape: Boolean,
    minPageCount: Int = 1
): MobileHorizontalPagesPlan {
    val safeCanvasW = canvasWidthDp.coerceAtLeast(240f)
    val safePageH = viewportHeightDp.coerceAtLeast(280f)
    val usablePageH = (safePageH - 8f).coerceAtLeast(220f)
    val maxWidgetW = safeCanvasW.roundToInt().coerceAtLeast(BoundWidgetConfig.MIN_MOBILE_WIDTH_DP)
    val colGapDp = 10f
    val rowGapDp = 10f
    val defaultCols = when {
        safeCanvasW >= 900f -> 3
        isLandscape || safeCanvasW >= 560f -> 2
        else -> 1
    }
    val defaultColW = if (defaultCols == 1) {
        maxWidgetW
    } else {
        ((safeCanvasW - colGapDp * (defaultCols - 1)) / defaultCols.toFloat())
            .roundToInt()
            .coerceAtLeast(140)
    }

    val order = WeatherWidgetKind.entries
    val enabledWeather = weatherWidgets
        .filter { it.enabled && it.kind != WeatherWidgetKind.ANDROID_STATUS_BAR }
        .sortedBy { order.indexOf(it.kind) }

    val savedWeather = mutableMapOf<WeatherWidgetKind, MobileWidgetLayout>()
    val savedBound = mutableMapOf<Int, MobileWidgetLayout>()
    val savedFolders = mutableMapOf<String, HomeShortcutPoint>()
    val savedShortcuts = mutableMapOf<String, HomeShortcutPoint>()

    enabledWeather.forEach { cfg ->
        val raw = if (isLandscape) cfg.pagedLandscape else cfg.pagedPortrait
        if (raw != null) {
            val minW = mobileWeatherMinWidthDp(cfg.kind).coerceAtMost(maxWidgetW)
            val minH = mobileWeatherMinHeightDp(cfg.kind)
            val clamped = raw.clampedForMobile(
                minW = minW,
                maxW = maxOf(BoundWidgetConfig.MAX_MOBILE_WIDTH_DP, cfg.kind.maxWidthDp).coerceAtMost(maxWidgetW),
                minH = minH,
                maxH = maxOf(BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP, cfg.kind.maxHeightDp)
            )
            val maxTop = (safePageH - clamped.heightDp).coerceAtLeast(4f)
            savedWeather[cfg.kind] = clamped.copy(
                yDp = clamped.yDp.coerceIn(4f, maxTop),
                pageIndex = clamped.pageIndex.coerceAtLeast(0)
            )
        }
    }

    boundWidgets.forEach { cfg ->
        val raw = if (isLandscape) cfg.pagedLandscape else cfg.pagedPortrait
        if (raw != null) {
            val minW = BoundWidgetConfig.MIN_MOBILE_WIDTH_DP.coerceAtMost(maxWidgetW)
            val clamped = raw.clampedForMobile(
                minW = minW,
                maxW = BoundWidgetConfig.MAX_MOBILE_WIDTH_DP.coerceAtMost(maxWidgetW),
                minH = BoundWidgetConfig.MIN_MOBILE_HEIGHT_DP,
                maxH = BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP
            )
            val maxTop = (safePageH - clamped.heightDp).coerceAtLeast(4f)
            savedBound[cfg.appWidgetId] = clamped.copy(
                yDp = clamped.yDp.coerceIn(4f, maxTop),
                pageIndex = clamped.pageIndex.coerceAtLeast(0)
            )
        }
    }

    homeFolders.forEach { folder ->
        val raw = if (isLandscape) folder.pagedLandscape else folder.pagedPortrait
        if (raw != null) {
            val norm = raw.normalized()
            val maxTop = (safePageH - 80f).coerceAtLeast(4f)
            savedFolders[folder.id] = norm.copy(yDp = norm.yDp.coerceIn(4f, maxTop))
        }
    }

    homeShortcuts.forEach { shortcut ->
        val raw = if (isLandscape) shortcut.pagedLandscape else shortcut.pagedPortrait
        if (raw != null) {
            val norm = raw.normalized()
            val maxTop = (safePageH - 80f).coerceAtLeast(4f)
            savedShortcuts[shortcut.id] = norm.copy(yDp = norm.yDp.coerceIn(4f, maxTop))
        }
    }

    val hasExplicitPagedPositions = savedWeather.isNotEmpty() ||
        savedBound.isNotEmpty() ||
        savedFolders.isNotEmpty() ||
        savedShortcuts.isNotEmpty()

    val savedBottomByPage = mutableMapOf<Int, Float>()
    fun recordSavedBottom(pageIdx: Int, bottomDp: Float) {
        val current = savedBottomByPage[pageIdx] ?: 0f
        if (bottomDp > current) {
            savedBottomByPage[pageIdx] = bottomDp
        }
    }
    savedWeather.values.forEach { recordSavedBottom(it.pageIndex, it.yDp + it.heightDp) }
    savedBound.values.forEach { recordSavedBottom(it.pageIndex, it.yDp + it.heightDp) }
    savedFolders.values.forEach { recordSavedBottom(it.pageIndex, it.yDp + 80f) }
    savedShortcuts.values.forEach { recordSavedBottom(it.pageIndex, it.yDp + 80f) }

    fun pageStartY(pageIdx: Int): Float =
        maxOf(6f, savedBottomByPage[pageIdx]?.let { it + rowGapDp } ?: 6f)

    var curPage = 0
    var colCursorY = FloatArray(defaultCols) { pageStartY(0) }
    var miniSlotCol = 0
    var miniRowYDp = pageStartY(0)

    fun advanceToNextPage() {
        curPage++
        val start = pageStartY(curPage)
        colCursorY = FloatArray(defaultCols) { start }
        miniSlotCol = 0
        miniRowYDp = start
    }

    fun placeNextLayout(
        minW: Int,
        maxW: Int,
        minH: Int,
        maxH: Int,
        defaultH: Int
    ): MobileWidgetLayout {
        miniSlotCol = 0
        val w = defaultColW.coerceIn(minW, maxW.coerceAtLeast(minW))
        val h = defaultH.coerceIn(minH, maxH.coerceAtLeast(minH))
        var targetCol = colCursorY.indices.minByOrNull { colCursorY[it] } ?: 0
        if (colCursorY[targetCol] + h > usablePageH && colCursorY[targetCol] > 12f) {
            advanceToNextPage()
            targetCol = 0
        }
        val maxTop = (safePageH - h).coerceAtLeast(4f)
        val topY = colCursorY[targetCol].coerceIn(4f, maxTop)
        val xFrac = if (defaultCols == 1) 0f else targetCol.toFloat() / (defaultCols - 1).coerceAtLeast(1)
        colCursorY[targetCol] = topY + h + rowGapDp
        return MobileWidgetLayout(
            xFraction = xFrac,
            yDp = topY,
            widthDp = w,
            heightDp = h,
            pageIndex = curPage
        )
    }

    fun resolveWeatherItem(cfg: WeatherWidgetConfig): ResolvedMobileWeatherItem {
        savedWeather[cfg.kind]?.let { return ResolvedMobileWeatherItem(cfg, it) }
        val minW = mobileWeatherMinWidthDp(cfg.kind).coerceAtMost(maxWidgetW)
        val minH = mobileWeatherMinHeightDp(cfg.kind)
        val maxW = maxOf(BoundWidgetConfig.MAX_MOBILE_WIDTH_DP, cfg.kind.maxWidthDp).coerceAtMost(maxWidgetW)
        val maxH = maxOf(BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP, cfg.kind.maxHeightDp)
        if (cfg.kind.isMiniSystemWidget && defaultCols == 1 && safeCanvasW >= minW * 2 + colGapDp) {
            val pairH = adaptiveCardHeightDp(cfg.kind, singleColumn = true).coerceIn(minH, maxH.coerceAtLeast(minH))
            if (miniSlotCol == 0) {
                val candidateStart = colCursorY.maxOrNull() ?: pageStartY(curPage)
                if (candidateStart + pairH > usablePageH && candidateStart > 12f) {
                    advanceToNextPage()
                }
                miniRowYDp = colCursorY.maxOrNull() ?: pageStartY(curPage)
            }
            val pairW = ((safeCanvasW - colGapDp) / 2f).roundToInt().coerceIn(minW, maxW.coerceAtLeast(minW))
            val xFrac = if (miniSlotCol == 0) 0f else 1f
            val maxTop = (safePageH - pairH).coerceAtLeast(4f)
            val placedY = miniRowYDp.coerceIn(4f, maxTop)
            val layout = MobileWidgetLayout(
                xFraction = xFrac,
                yDp = placedY,
                widthDp = pairW,
                heightDp = pairH,
                pageIndex = curPage
            )
            if (miniSlotCol == 0) {
                miniSlotCol = 1
                colCursorY[0] = placedY + pairH + rowGapDp
            } else {
                miniSlotCol = 0
                colCursorY[0] = maxOf(colCursorY[0], placedY + pairH + rowGapDp)
            }
            return ResolvedMobileWeatherItem(cfg, layout)
        }
        val layout = placeNextLayout(
            minW = minW,
            maxW = maxW,
            minH = minH,
            maxH = maxH,
            defaultH = adaptiveCardHeightDp(cfg.kind, singleColumn = defaultCols == 1)
        )
        return ResolvedMobileWeatherItem(cfg, layout)
    }

    val isHeroKind: (WeatherWidgetKind) -> Boolean = {
        it == WeatherWidgetKind.CLOCK_DATE || it == WeatherWidgetKind.CURRENT_WEATHER
    }
    val heroWeather = enabledWeather.filter { isHeroKind(it.kind) }
    val secondaryWeather = enabledWeather.filterNot { isHeroKind(it.kind) }
    val resolvedWeatherByKind = mutableMapOf<WeatherWidgetKind, ResolvedMobileWeatherItem>()

    heroWeather.forEach { cfg ->
        resolvedWeatherByKind[cfg.kind] = resolveWeatherItem(cfg)
    }

    val unpositionedFolders = homeFolders.filter { !savedFolders.containsKey(it.id) }
    val unpositionedShortcuts = homeShortcuts.filter { !savedShortcuts.containsKey(it.id) }
    val autoFolderPoints = mutableMapOf<String, HomeShortcutPoint>()
    val autoShortcutPoints = mutableMapOf<String, HomeShortcutPoint>()
    val unpositionedIcons: List<Pair<Boolean, String>> = buildList {
        unpositionedFolders.forEach { add(true to it.id) }
        unpositionedShortcuts.forEach { add(false to it.id) }
    }
    if (unpositionedIcons.isNotEmpty()) {
        miniSlotCol = 0
        val gridSpec = computeHomePagedGridSpec(safeCanvasW, safePageH, isLandscape)
        var rowYDp = maxOf(colCursorY.maxOrNull() ?: gridSpec.topMarginDp, pageStartY(curPage))
        var startRow = (((rowYDp - gridSpec.topMarginDp) / gridSpec.rowStepDp).roundToInt()).coerceAtLeast(0)
        if (startRow >= gridSpec.rows) {
            advanceToNextPage()
            rowYDp = pageStartY(curPage)
            startRow = (((rowYDp - gridSpec.topMarginDp) / gridSpec.rowStepDp).roundToInt()).coerceAtLeast(0)
        }
        var row = startRow
        var col = 0
        var maxRowBottomOnPage = gridSpec.topMarginDp
        unpositionedIcons.forEach { (isFolder, id) ->
            if (col >= gridSpec.columns) {
                col = 0
                row++
            }
            if (row >= gridSpec.rows) {
                advanceToNextPage()
                val nextStartY = pageStartY(curPage)
                row = (((nextStartY - gridSpec.topMarginDp) / gridSpec.rowStepDp).roundToInt()).coerceIn(0, (gridSpec.rows - 1).coerceAtLeast(0))
                col = 0
                maxRowBottomOnPage = gridSpec.topMarginDp
            }
            val snappedPt = gridSpec.cellToPoint(col, row, curPage)
            val maxTop = (safePageH - gridSpec.tileHeightDp).coerceAtLeast(4f)
            val point = snappedPt.copy(yDp = snappedPt.yDp.coerceIn(4f, maxTop))
            if (isFolder) {
                autoFolderPoints[id] = point
            } else {
                autoShortcutPoints[id] = point
            }
            maxRowBottomOnPage = maxOf(maxRowBottomOnPage, point.yDp + gridSpec.tileHeightDp + rowGapDp)
            col++
        }
        for (i in colCursorY.indices) {
            colCursorY[i] = maxOf(colCursorY[i], maxRowBottomOnPage)
        }
    }

    secondaryWeather.forEach { cfg ->
        resolvedWeatherByKind[cfg.kind] = resolveWeatherItem(cfg)
    }

    val resolvedWeather = enabledWeather.mapNotNull { resolvedWeatherByKind[it.kind] }

    val resolvedBound = boundWidgets.map { cfg ->
        val existing = savedBound[cfg.appWidgetId]
        val layout = existing ?: run {
            val minW = BoundWidgetConfig.MIN_MOBILE_WIDTH_DP.coerceAtMost(maxWidgetW)
            placeNextLayout(
                minW = minW,
                maxW = BoundWidgetConfig.MAX_MOBILE_WIDTH_DP.coerceAtMost(maxWidgetW),
                minH = BoundWidgetConfig.MIN_MOBILE_HEIGHT_DP,
                maxH = BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP,
                defaultH = cfg.heightDp
            )
        }
        ResolvedMobileBoundItem(cfg, layout)
    }

    val resolvedFolders = homeFolders.map { folder ->
        val pt = savedFolders[folder.id]
            ?: autoFolderPoints[folder.id]
            ?: HomeShortcutPoint(xFraction = folder.xFraction, yDp = 6f, pageIndex = 0)
        ResolvedMobileFolderItem(folder, pt)
    }

    val resolvedShortcuts = homeShortcuts.map { shortcut ->
        val pt = savedShortcuts[shortcut.id]
            ?: autoShortcutPoints[shortcut.id]
            ?: HomeShortcutPoint(xFraction = shortcut.xFraction, yDp = 6f, pageIndex = 0)
        ResolvedMobileShortcutItem(shortcut, pt)
    }

    val itemPageByKey = buildMap {
        resolvedWeather.forEach { put("w_${it.config.kind.name}", it.layout.pageIndex) }
        resolvedBound.forEach { put("b_${it.config.appWidgetId}", it.layout.pageIndex) }
        resolvedFolders.forEach { put("f_${it.folder.id}", it.point.pageIndex) }
        resolvedShortcuts.forEach { put("s_${it.shortcut.id}", it.point.pageIndex) }
    }

    val maxAssignedPage = maxOf(
        resolvedWeather.maxOfOrNull { it.layout.pageIndex } ?: 0,
        resolvedBound.maxOfOrNull { it.layout.pageIndex } ?: 0,
        resolvedFolders.maxOfOrNull { it.point.pageIndex } ?: 0,
        resolvedShortcuts.maxOfOrNull { it.point.pageIndex } ?: 0
    )
    val totalPages = maxOf(minPageCount.coerceAtLeast(1), maxAssignedPage + 1, 1)

    val weatherByPage = resolvedWeather.groupBy { it.layout.pageIndex }
    val boundByPage = resolvedBound.groupBy { it.layout.pageIndex }
    val folderByPage = resolvedFolders.groupBy { it.point.pageIndex }
    val shortcutByPage = resolvedShortcuts.groupBy { it.point.pageIndex }

    val pages = (0 until totalPages).map { p ->
        MobileHorizontalPageSlice(
            pageIndex = p,
            weatherItems = weatherByPage[p].orEmpty(),
            boundItems = boundByPage[p].orEmpty(),
            shortcutItems = shortcutByPage[p].orEmpty(),
            folderItems = folderByPage[p].orEmpty()
        )
    }

    return MobileHorizontalPagesPlan(
        pages = pages,
        pageCount = totalPages,
        pageViewportHeightDp = safePageH,
        itemPageByKey = itemPageByKey,
        hasExplicitPagedPositions = hasExplicitPagedPositions
    )
}

@Composable
fun MobileFreeformWidgetsLayer(
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    widgetHostManager: WidgetHostManager,
    isEditMode: Boolean,
    screenPage: HomeScreenPage = uiState.homeWorkspace.activeScreen,
    onEnterEditMode: () -> Unit,
    onExpandWeatherWidget: (WeatherWidgetConfig) -> Unit,
    gmailActions: GmailWidgetActions,
    calendarActions: CalendarWidgetActions = CalendarWidgetActions(),
    onOpenStyleTarget: (WidgetStyleTarget) -> Unit,
    onUpdateWeatherWidget: (WeatherWidgetConfig) -> Unit = {},
    onUpdateWidget: (BoundWidgetConfig) -> Unit = {},
    onDisableWeatherWidget: (WeatherWidgetKind) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit = {},
    onToggleDockFavorite: (LaunchableApp) -> Unit = {},
    onOpenAppInfo: (LaunchableApp) -> Unit = {},
    onUninstallApp: (LaunchableApp) -> Unit = {},
    onRemoveHomeShortcut: (String) -> Unit = {},
    onUpdateHomeShortcutMobilePosition: (String, Boolean, Float, Float) -> Unit = { _, _, _, _ -> },
    onOpenHomeFolder: (HomeAppFolder) -> Unit = {},
    onRemoveHomeFolder: (String) -> Unit = {},
    onUpdateHomeFolderMobilePosition: (String, Boolean, Float, Float) -> Unit = { _, _, _, _ -> },
    onMergeShortcutsIntoHomeFolder: (
        draggedShortcutId: String,
        targetShortcutId: String,
        xFraction: Float,
        yFraction: Float,
        mobilePoint: HomeShortcutPoint?,
        isLandscape: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> },
    onMoveShortcutIntoHomeFolder: (draggedShortcutId: String, targetFolderId: String) -> Unit = { _, _ -> },
    onSwipeDownNotifications: () -> Unit = {},
    onSwipeUpDrawer: () -> Unit = {},
    onDrawerDragStart: (() -> Unit)? = null,
    onDrawerDragDelta: ((Float) -> Unit)? = null,
    onDrawerDragEnd: ((Float) -> Unit)? = null,
    onScrollOffsetDpChanged: (Float) -> Unit = {},
    onActiveDragStateChange: (Boolean) -> Unit = {},
    onDoubleTapEmptyBackground: () -> Unit = {},
    onPinchInOverview: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val latestOnActiveDragStateChange by rememberUpdatedState(onActiveDragStateChange)
    val latestOnDoubleTapEmptyBackground by rememberUpdatedState(onDoubleTapEmptyBackground)
    val latestOnPinchInOverview by rememberUpdatedState(onPinchInOverview)
    val isWeatherRaining = remember(uiState.weather?.weatherId) {
        uiState.weather?.let { isRainWeatherCondition(it.weatherId) } == true
    }
    val weatherRainIntensity = remember(uiState.weather?.weatherId, uiState.weather?.rain1hMm) {
        uiState.weather?.let { computeRainIntensity(it.weatherId, it.rain1hMm ?: 0.0) } ?: 0f
    }
    DisposableEffect(Unit) {
        onDispose { latestOnActiveDragStateChange(false) }
    }
    val locale = currentComposeLocale()
    val strings = rememberAppStrings()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val scrollState = rememberScrollState()
    LaunchedEffect(scrollState.value) {
        onScrollOffsetDpChanged(with(density) { scrollState.value.toDp().value })
    }
    val appsByKey = remember(uiState.launchableApps) {
        uiState.launchableApps.associateBy { it.stableKey }
    }
    val installedShortcuts = remember(screenPage.homeShortcuts, appsByKey) {
        screenPage.homeShortcuts.filter { appsByKey.containsKey(it.stableAppKey) }
    }
    var pullDownAccumulatedPx by remember { mutableFloatStateOf(0f) }
    var pullUpAccumulatedPx by remember { mutableFloatStateOf(0f) }
    val pullThresholdPx = with(density) { 64.dp.toPx() }
    val latestOnSwipeDownNotifications by rememberUpdatedState(onSwipeDownNotifications)
    val latestOnSwipeUpDrawer by rememberUpdatedState(onSwipeUpDrawer)
    val latestOnDrawerDragStart by rememberUpdatedState(onDrawerDragStart)
    val latestOnDrawerDragDelta by rememberUpdatedState(onDrawerDragDelta)
    val latestOnDrawerDragEnd by rememberUpdatedState(onDrawerDragEnd)

    val overscrollGestureConnection = remember(scrollState, isEditMode, pullThresholdPx) {
        var interactiveDrawerActive = false
        var lastMoveNanos = 0L
        var smoothedVelDpPerSec = 0f

        fun recordVelocity(deltaYPx: Float) {
            val now = System.nanoTime()
            if (lastMoveNanos != 0L) {
                val dt = ((now - lastMoveNanos) / 1_000_000_000f).coerceAtLeast(0.004f)
                val inst = with(density) { (deltaYPx / dt).toDp().value }
                smoothedVelDpPerSec = if (smoothedVelDpPerSec == 0f) inst else smoothedVelDpPerSec * 0.45f + inst * 0.55f
            }
            lastMoveNanos = now
        }

        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (interactiveDrawerActive && source == NestedScrollSource.UserInput) {
                    recordVelocity(available.y)
                    latestOnDrawerDragDelta?.invoke(available.y)
                    return Offset(0f, available.y)
                }
                if (pullDownAccumulatedPx > 0f && available.y < 0f) {
                    val consumedBack = maxOf(-pullDownAccumulatedPx, available.y)
                    pullDownAccumulatedPx = (pullDownAccumulatedPx + consumedBack).coerceAtLeast(0f)
                    return Offset(0f, consumedBack)
                }
                if (pullUpAccumulatedPx > 0f && available.y > 0f) {
                    val consumedBack = minOf(pullUpAccumulatedPx, available.y)
                    pullUpAccumulatedPx = (pullUpAccumulatedPx - consumedBack).coerceAtLeast(0f)
                    return Offset(0f, consumedBack)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && consumed.y == 0f) {
                    if (available.y > 0f) {
                        pullUpAccumulatedPx = 0f
                        val (nextPull, triggered) = updateOverscrollPullDownState(
                            currentAccumulatedPx = pullDownAccumulatedPx,
                            unconsumedDeltaYPx = available.y,
                            scrollValuePx = scrollState.value,
                            isEditMode = isEditMode,
                            triggerThresholdPx = pullThresholdPx
                        )
                        pullDownAccumulatedPx = nextPull
                        if (triggered) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnSwipeDownNotifications()
                        }
                        return Offset(0f, available.y)
                    } else if (available.y < 0f) {
                        pullDownAccumulatedPx = 0f
                        val dragDeltaCb = latestOnDrawerDragDelta
                        if (!isEditMode && dragDeltaCb != null) {
                            if (!interactiveDrawerActive) {
                                interactiveDrawerActive = true
                                lastMoveNanos = System.nanoTime()
                                smoothedVelDpPerSec = 0f
                                latestOnDrawerDragStart?.invoke()
                            } else {
                                recordVelocity(available.y)
                            }
                            dragDeltaCb(available.y)
                            return Offset(0f, available.y)
                        } else {
                            val (nextPullUp, triggered) = updateOverscrollPullUpState(
                                currentAccumulatedPx = pullUpAccumulatedPx,
                                unconsumedDeltaYPx = available.y,
                                scrollValuePx = scrollState.value,
                                maxScrollValuePx = scrollState.maxValue,
                                isEditMode = isEditMode,
                                triggerThresholdPx = pullThresholdPx
                            )
                            pullUpAccumulatedPx = nextPullUp
                            if (triggered) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnSwipeUpDrawer()
                            }
                            return Offset(0f, available.y)
                        }
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (interactiveDrawerActive) {
                    interactiveDrawerActive = false
                    val velDp = if (available.y != 0f) {
                        with(density) { available.y.toDp().value }
                    } else {
                        smoothedVelDpPerSec
                    }
                    lastMoveNanos = 0L
                    smoothedVelDpPerSec = 0f
                    latestOnDrawerDragEnd?.invoke(velDp)
                    pullDownAccumulatedPx = 0f
                    pullUpAccumulatedPx = 0f
                    return available
                }
                // Also support a crisp upward flick right at the bottom of the feed
                val atBottom = scrollState.maxValue <= 0 || scrollState.value >= (scrollState.maxValue - 2).coerceAtLeast(0)
                if (!isEditMode && atBottom && pullUpAccumulatedPx > pullThresholdPx * 0.28f && available.y < -850f) {
                    pullUpAccumulatedPx = 0f
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    latestOnSwipeUpDrawer()
                }
                pullDownAccumulatedPx = 0f
                pullUpAccumulatedPx = 0f
                return Velocity.Zero
            }
        }
    }

    val isScrollable = scrollState.maxValue > 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(overscrollGestureConnection)
            .pointerInput(isScrollable, isEditMode, pullThresholdPx) {
                if (!isScrollable && !isEditMode) {
                    var dragUpAccum = 0f
                    var triggeredUp = false
                    var triggeredDown = false
                    var pullingDrawerUp = false
                    var prevNanos = 0L
                    var smoothedVelDp = 0f
                    detectVerticalDragGestures(
                        onDragStart = {
                            pullDownAccumulatedPx = 0f
                            dragUpAccum = 0f
                            triggeredUp = false
                            triggeredDown = false
                            pullingDrawerUp = false
                            prevNanos = 0L
                            smoothedVelDp = 0f
                        },
                        onDragEnd = {
                            if (pullingDrawerUp) {
                                pullingDrawerUp = false
                                latestOnDrawerDragEnd?.invoke(smoothedVelDp)
                            }
                            pullDownAccumulatedPx = 0f
                        },
                        onDragCancel = {
                            if (pullingDrawerUp) {
                                pullingDrawerUp = false
                                latestOnDrawerDragEnd?.invoke(0f)
                            }
                            pullDownAccumulatedPx = 0f
                        }
                    ) { _, dragAmount ->
                        val dragDeltaCb = latestOnDrawerDragDelta
                        if (pullingDrawerUp && dragDeltaCb != null) {
                            val now = System.nanoTime()
                            if (prevNanos != 0L) {
                                val dt = ((now - prevNanos) / 1_000_000_000f).coerceAtLeast(0.004f)
                                val inst = with(density) { (dragAmount / dt).toDp().value }
                                smoothedVelDp = if (smoothedVelDp == 0f) inst else smoothedVelDp * 0.45f + inst * 0.55f
                            }
                            prevNanos = now
                            dragDeltaCb(dragAmount)
                        } else if (dragAmount > 0f || pullDownAccumulatedPx > 0f) {
                            val (nextPull, triggered) = updateOverscrollPullDownState(
                                currentAccumulatedPx = pullDownAccumulatedPx,
                                unconsumedDeltaYPx = dragAmount,
                                scrollValuePx = 0,
                                isEditMode = false,
                                triggerThresholdPx = pullThresholdPx
                            )
                            pullDownAccumulatedPx = nextPull
                            if (triggered && !triggeredDown) {
                                triggeredDown = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnSwipeDownNotifications()
                            }
                        } else if (dragDeltaCb != null && dragAmount < 0f) {
                            pullingDrawerUp = true
                            prevNanos = System.nanoTime()
                            smoothedVelDp = 0f
                            latestOnDrawerDragStart?.invoke()
                            dragDeltaCb(dragAmount)
                        } else {
                            dragUpAccum += dragAmount
                            if (!triggeredUp && dragUpAccum < -pullThresholdPx) {
                                triggeredUp = true
                                latestOnSwipeUpDrawer()
                            }
                        }
                    }
                }
            }
    ) {
        val currentOnEnterEdit by rememberUpdatedState(onEnterEditMode)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .homePinchInGesture(
                    gestureKey = screenPage.id,
                    enabled = !isEditMode,
                    onPinchIn = { latestOnPinchInOverview() }
                )
                .pointerInput(isEditMode) {
                    if (!isEditMode) {
                        detectTapGestures(
                            onDoubleTap = {
                                latestOnDoubleTapEmptyBackground()
                            },
                            onLongPress = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnEnterEdit()
                            }
                        )
                    }
                }
                .verticalScroll(scrollState, enabled = isScrollable)
                .padding(horizontal = 10.dp)
        ) {
            val canvasWidthDp = maxWidth.value.coerceAtLeast(240f)
            val viewportHeightDp = minHeight.value.coerceAtLeast(280f)
            val plan = remember(
                screenPage.weatherWidgets,
                screenPage.boundWidgets,
                installedShortcuts,
                screenPage.homeFolders,
                canvasWidthDp,
                viewportHeightDp,
                isLandscape,
                isEditMode
            ) {
                resolveMobileFreeformPlan(
                    weatherWidgets = screenPage.weatherWidgets,
                    boundWidgets = screenPage.boundWidgets,
                    homeShortcuts = installedShortcuts,
                    homeFolders = screenPage.homeFolders,
                    canvasWidthDp = canvasWidthDp,
                    viewportHeightDp = viewportHeightDp,
                    isLandscape = isLandscape,
                    isEditMode = isEditMode
                )
            }

            val containerWidthPx = with(density) { canvasWidthDp.dp.toPx() }
            val containerHeightPx = with(density) { plan.canvasHeightDp.dp.toPx() }
            val maxScreenWidthDp = canvasWidthDp.roundToInt()
            val maxScreenHeightDp = plan.canvasHeightDp.roundToInt()
            var activeSnapState by remember(isLandscape, isEditMode) {
                mutableStateOf(ActiveHomeSnapState())
            }
            var hoveredMergeTargetId by remember(isLandscape, isEditMode) {
                mutableStateOf<String?>(null)
            }
            LaunchedEffect(isEditMode) {
                if (!isEditMode) {
                    activeSnapState = ActiveHomeSnapState()
                    hoveredMergeTargetId = null
                }
            }
            val latestViewportHeightDp by rememberUpdatedState(viewportHeightDp)
            val autoScroller = remember(scrollState, density) {
                MobileCanvasDragAutoScroller(
                    scrollState = scrollState,
                    density = density,
                    getViewportHeightDp = { latestViewportHeightDp }
                )
            }
            LaunchedEffect(autoScroller.activeItemKey) {
                if (autoScroller.activeItemKey != null) {
                    autoScroller.runAutoScrollLoop()
                }
            }
            val allItemRects = remember(plan, canvasWidthDp, screenPage.id) {
                buildList {
                    plan.weatherItems.forEach { item ->
                        val w = item.layout.widthDp.toFloat()
                        val left = item.layout.xFraction * (canvasWidthDp - w).coerceAtLeast(0f)
                        add(
                            HomeLayoutRectDp(
                                key = "mobile_weather_${screenPage.id}_${isLandscape}_${item.config.kind.name}",
                                leftDp = left,
                                topDp = item.layout.yDp,
                                widthDp = w,
                                heightDp = item.layout.heightDp.toFloat()
                            )
                        )
                    }
                    plan.boundItems.forEach { item ->
                        val w = item.layout.widthDp.toFloat()
                        val left = item.layout.xFraction * (canvasWidthDp - w).coerceAtLeast(0f)
                        add(
                            HomeLayoutRectDp(
                                key = "mobile_appwidget_${screenPage.id}_${isLandscape}_${item.config.appWidgetId}",
                                leftDp = left,
                                topDp = item.layout.yDp,
                                widthDp = w,
                                heightDp = item.layout.heightDp.toFloat()
                            )
                        )
                    }
                    plan.shortcutItems.forEach { item ->
                        val left = item.point.xFraction * (canvasWidthDp - 78f).coerceAtLeast(0f)
                        add(
                            HomeLayoutRectDp(
                                key = "mobile_shortcut_${screenPage.id}_${isLandscape}_${item.shortcut.id}",
                                leftDp = left,
                                topDp = item.point.yDp,
                                widthDp = 78f,
                                heightDp = 80f
                            )
                        )
                    }
                    plan.folderItems.forEach { item ->
                        val left = item.point.xFraction * (canvasWidthDp - 78f).coerceAtLeast(0f)
                        add(
                            HomeLayoutRectDp(
                                key = "mobile_folder_${screenPage.id}_${isLandscape}_${item.folder.id}",
                                leftDp = left,
                                topDp = item.point.yDp,
                                widthDp = 78f,
                                heightDp = 80f
                            )
                        )
                    }
                }
            }
            val allMergeCandidates = remember(plan, canvasWidthDp) {
                buildList {
                    plan.folderItems.forEach { item ->
                        val left = item.point.xFraction * (canvasWidthDp - 78f).coerceAtLeast(0f)
                        add(
                            HomeMergeCandidateDp(
                                targetId = item.folder.id,
                                isFolder = true,
                                centerXDp = left + 39f,
                                centerYDp = item.point.yDp + 40f
                            )
                        )
                    }
                    plan.shortcutItems.forEach { item ->
                        val left = item.point.xFraction * (canvasWidthDp - 78f).coerceAtLeast(0f)
                        add(
                            HomeMergeCandidateDp(
                                targetId = item.shortcut.id,
                                isFolder = false,
                                centerXDp = left + 39f,
                                centerYDp = item.point.yDp + 40f
                            )
                        )
                    }
                }
            }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(plan.canvasHeightDp.dp)
        ) {
            HomeAlignmentGuidesOverlay(
                snapState = activeSnapState,
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(25f)
            )

            EdgeAutoScrollGlowOverlay(
                scroller = autoScroller,
                viewportHeightDp = viewportHeightDp,
                modifier = Modifier
                    .offset { IntOffset(0, scrollState.value) }
                    .zIndex(26f)
            )

            plan.weatherItems.forEach { item ->
                val cfg = item.config
                val kind = cfg.kind
                val layout = item.layout
                val itemKey = "mobile_weather_${screenPage.id}_${isLandscape}_${kind.name}"
                key(itemKey) {
                    val minW = mobileWeatherMinWidthDp(kind).coerceAtMost(maxScreenWidthDp)
                    val maxW = maxOf(BoundWidgetConfig.MAX_MOBILE_WIDTH_DP, kind.maxWidthDp)
                    val minH = mobileWeatherMinHeightDp(kind)
                    val maxH = maxOf(BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP, kind.maxHeightDp)
                    val travelYDp = (plan.canvasHeightDp - layout.heightDp).coerceAtLeast(1f)
                    val yFrac = (layout.yDp / travelYDp).coerceIn(0f, 1f)
                    val siblingRects = remember(allItemRects, itemKey) {
                        allItemRects.filterNot { it.key == itemKey }
                    }
                    val sizeMatchHighlight = isEditMode &&
                        activeSnapState.activeCardKey != itemKey &&
                        ((activeSnapState.matchedWidthDp != null && layout.widthDp == activeSnapState.matchedWidthDp) ||
                            (activeSnapState.matchedHeightDp != null && layout.heightDp == activeSnapState.matchedHeightDp))
                    val bounds = CardBoundsConfig(
                        minWidthDp = minW,
                        maxWidthDp = maxW,
                        minHeightDp = minH,
                        maxHeightDp = maxH,
                        widthDp = layout.widthDp,
                        heightDp = layout.heightDp,
                        xFraction = layout.xFraction,
                        yFraction = yFrac,
                        frameStyle = cfg.frameStyle,
                        backgroundOpacity = cfg.backgroundOpacity,
                        cornerRadiusDp = cfg.cornerRadiusDp
                    )
                    FreeformInteractiveCard(
                        stableKey = itemKey,
                        displayTitle = kind.title(locale),
                        bounds = bounds,
                        isEditMode = isEditMode,
                        isRaining = isWeatherRaining,
                        rainIntensity = weatherRainIntensity,
                        containerWidthPx = containerWidthPx,
                        containerHeightPx = containerHeightPx,
                        maxScreenWidthDp = maxScreenWidthDp,
                        maxScreenHeightDp = maxOf(maxScreenHeightDp, maxH),
                        enableQuickTopDragPill = false,
                        siblingRects = siblingRects,
                        isMatchedSizeHighlight = sizeMatchHighlight,
                        autoScrollController = autoScroller,
                        onSnapStateChange = { activeSnapState = it },
                        onDragStateChange = latestOnActiveDragStateChange,
                        onEnterEditMode = onEnterEditMode,
                        onCardClick = { onExpandWeatherWidget(cfg) },
                        onSaveGeometry = { xFrac, savedYFrac, wDp, hDp ->
                            val newTravelYDp = (plan.canvasHeightDp - hDp).coerceAtLeast(1f)
                            val updatedLayout = MobileWidgetLayout(
                                xFraction = xFrac,
                                yDp = (savedYFrac * newTravelYDp).coerceAtLeast(0f),
                                widthDp = wDp,
                                heightDp = hDp
                            )
                            onUpdateWeatherWidget(
                                if (isLandscape) {
                                    cfg.copy(mobileLandscape = updatedLayout)
                                } else {
                                    cfg.copy(mobilePortrait = updatedLayout)
                                }
                            )
                        },
                        onOpenStyleDialog = {
                            onOpenStyleTarget(WidgetStyleTarget.BuiltInWeatherWidget(kind))
                        },
                        onRemove = { onDisableWeatherWidget(kind) }
                    ) { _ ->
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

            plan.boundItems.forEach { item ->
                val bound = item.config
                val layout = item.layout
                val itemKey = "mobile_appwidget_${screenPage.id}_${isLandscape}_${bound.appWidgetId}"
                key(itemKey) {
                    val widgetInfo = remember(bound.appWidgetId) {
                        widgetHostManager.getAppWidgetInfo(bound.appWidgetId)
                    }
                    val displayTitle = remember(bound.label, widgetInfo) {
                        bound.label.ifBlank {
                            widgetInfo?.let { widgetHostManager.resolveWidgetLabel(it) } ?: "Widget"
                        }
                    }
                    val minW = BoundWidgetConfig.MIN_MOBILE_WIDTH_DP.coerceAtMost(maxScreenWidthDp)
                    val travelYDp = (plan.canvasHeightDp - layout.heightDp).coerceAtLeast(1f)
                    val yFrac = (layout.yDp / travelYDp).coerceIn(0f, 1f)
                    val siblingRects = remember(allItemRects, itemKey) {
                        allItemRects.filterNot { it.key == itemKey }
                    }
                    val sizeMatchHighlight = isEditMode &&
                        activeSnapState.activeCardKey != itemKey &&
                        ((activeSnapState.matchedWidthDp != null && layout.widthDp == activeSnapState.matchedWidthDp) ||
                            (activeSnapState.matchedHeightDp != null && layout.heightDp == activeSnapState.matchedHeightDp))
                    val bounds = CardBoundsConfig(
                        minWidthDp = minW,
                        maxWidthDp = BoundWidgetConfig.MAX_MOBILE_WIDTH_DP,
                        minHeightDp = BoundWidgetConfig.MIN_MOBILE_HEIGHT_DP,
                        maxHeightDp = BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP,
                        widthDp = layout.widthDp,
                        heightDp = layout.heightDp,
                        xFraction = layout.xFraction,
                        yFraction = yFrac,
                        frameStyle = bound.frameStyle,
                        backgroundOpacity = bound.backgroundOpacity,
                        cornerRadiusDp = bound.cornerRadiusDp
                    )
                    FreeformInteractiveCard(
                        stableKey = itemKey,
                        displayTitle = displayTitle,
                        bounds = bounds,
                        isEditMode = isEditMode,
                        isRaining = isWeatherRaining,
                        rainIntensity = weatherRainIntensity,
                        containerWidthPx = containerWidthPx,
                        containerHeightPx = containerHeightPx,
                        maxScreenWidthDp = maxScreenWidthDp,
                        maxScreenHeightDp = maxOf(maxScreenHeightDp, BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP),
                        enableQuickTopDragPill = false,
                        siblingRects = siblingRects,
                        isMatchedSizeHighlight = sizeMatchHighlight,
                        autoScrollController = autoScroller,
                        onSnapStateChange = { activeSnapState = it },
                        onDragStateChange = latestOnActiveDragStateChange,
                        onEnterEditMode = onEnterEditMode,
                        onSaveGeometry = { xFrac, savedYFrac, wDp, hDp ->
                            val newTravelYDp = (plan.canvasHeightDp - hDp).coerceAtLeast(1f)
                            val updatedLayout = MobileWidgetLayout(
                                xFraction = xFrac,
                                yDp = (savedYFrac * newTravelYDp).coerceAtLeast(0f),
                                widthDp = wDp,
                                heightDp = hDp
                            )
                            onUpdateWidget(
                                if (isLandscape) {
                                    bound.copy(mobileLandscape = updatedLayout)
                                } else {
                                    bound.copy(mobilePortrait = updatedLayout)
                                }
                            )
                        },
                        onOpenStyleDialog = {
                            onOpenStyleTarget(WidgetStyleTarget.AndroidAppWidget(bound.appWidgetId))
                        },
                        onRemove = { onRemoveWidget(bound.appWidgetId) }
                    ) { isResizingNow ->
                        BoundAppWidgetHostContent(
                            widgetConfig = bound.copy(widthDp = layout.widthDp, heightDp = layout.heightDp),
                            widgetHostManager = widgetHostManager,
                            isResizingNow = isResizingNow,
                            onRemove = { onRemoveWidget(bound.appWidgetId) }
                        )
                    }
                }
            }

            plan.folderItems.forEach { item ->
                val folder = item.folder
                val itemKey = "mobile_folder_${screenPage.id}_${isLandscape}_${folder.id}"
                key(itemKey) {
                    val travelYDp = (plan.canvasHeightDp - 80f).coerceAtLeast(1f)
                    val siblingRects = remember(allItemRects, itemKey) {
                        allItemRects.filterNot { it.key == itemKey }
                    }
                    FreeformHomeFolderTile(
                        folder = folder,
                        appsByKey = appsByKey,
                        containerWidthPx = containerWidthPx,
                        containerHeightPx = containerHeightPx,
                        isEditMode = isEditMode,
                        isMergeHighlight = hoveredMergeTargetId == folder.id,
                        onEnterEditMode = onEnterEditMode,
                        onOpenFolder = { onOpenHomeFolder(folder) },
                        onRemove = { onRemoveHomeFolder(folder.id) },
                        onSavePosition = { xFrac, savedYFrac ->
                            val savedYDp = (savedYFrac * travelYDp).coerceAtLeast(0f)
                            onUpdateHomeFolderMobilePosition(folder.id, isLandscape, xFrac, savedYDp)
                        },
                        initialXFraction = item.point.xFraction,
                        initialYFraction = (item.point.yDp / travelYDp).coerceIn(0f, 1f),
                        siblingRects = siblingRects,
                        autoScrollController = autoScroller,
                        onSnapStateChange = { activeSnapState = it },
                        onDragStateChange = latestOnActiveDragStateChange
                    )
                }
            }

            plan.shortcutItems.forEach { item ->
                val shortcut = item.shortcut
                val app = appsByKey[shortcut.stableAppKey]
                if (app != null) {
                    val itemKey = "mobile_shortcut_${screenPage.id}_${isLandscape}_${shortcut.id}"
                    key(itemKey) {
                        val travelYDp = (plan.canvasHeightDp - 80f).coerceAtLeast(1f)
                        val siblingRects = remember(allItemRects, itemKey) {
                            allItemRects.filterNot { it.key == itemKey }
                        }
                        val mergeCandidates = remember(allMergeCandidates, shortcut.id) {
                            allMergeCandidates.filterNot { !it.isFolder && it.targetId == shortcut.id }
                        }
                        FreeformHomeShortcutTile(
                            shortcut = shortcut,
                            app = app,
                            containerWidthPx = containerWidthPx,
                            containerHeightPx = containerHeightPx,
                            isEditMode = isEditMode,
                            isMergeHighlight = hoveredMergeTargetId == shortcut.id,
                            isPinnedToDock = uiState.drawerWorkspace.pinnedFavorites.contains(app.stableKey),
                            mergeCandidates = mergeCandidates,
                            onMergeHoverChange = { hoveredMergeTargetId = it },
                            onDropMergeTarget = { target ->
                                hoveredMergeTargetId = null
                                if (target.isFolder) {
                                    onMoveShortcutIntoHomeFolder(shortcut.id, target.targetId)
                                } else {
                                    val targetItem = plan.shortcutItems.firstOrNull { it.shortcut.id == target.targetId }
                                    if (targetItem != null) {
                                        onMergeShortcutsIntoHomeFolder(
                                            shortcut.id,
                                            target.targetId,
                                            targetItem.shortcut.xFraction,
                                            targetItem.shortcut.yFraction,
                                            targetItem.point,
                                            isLandscape
                                        )
                                    }
                                }
                            },
                            onEnterEditMode = onEnterEditMode,
                            onLaunch = { onLaunchApp(app) },
                            onTogglePinToDock = { onToggleDockFavorite(app) },
                            onOpenAppInfo = { onOpenAppInfo(app) },
                            onUninstallApp = { onUninstallApp(app) },
                            onRemove = { onRemoveHomeShortcut(shortcut.stableAppKey) },
                            onSavePosition = { xFrac, savedYFrac ->
                                val savedYDp = (savedYFrac * travelYDp).coerceAtLeast(0f)
                                onUpdateHomeShortcutMobilePosition(shortcut.id, isLandscape, xFrac, savedYDp)
                            },
                            initialXFraction = item.point.xFraction,
                            initialYFraction = (item.point.yDp / travelYDp).coerceIn(0f, 1f),
                            siblingRects = siblingRects,
                            onSnapStateChange = { activeSnapState = it },
                            autoScrollController = autoScroller,
                            onDragStateChange = latestOnActiveDragStateChange
                        )
                    }
                }
            }
        }
        }

        if (pullDownAccumulatedPx > 6f) {
            val ratio = (pullDownAccumulatedPx / pullThresholdPx).coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .graphicsLayer { alpha = ratio }
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xD80A162C))
                    .border(1.dp, AmbientColors.AccentSky.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = AmbientColors.AccentSky,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = strings.pullDownNotificationsHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmbientColors.TextPrimary
                )
            }
        }
    }
}

private sealed interface PagedDragTarget {
    val itemKey: String
    val canUninstall: Boolean

    data class Shortcut(
        val shortcut: HomeAppShortcut,
        val app: LaunchableApp,
        override val itemKey: String
    ) : PagedDragTarget {
        override val canUninstall: Boolean get() = app.canUninstall
    }

    data class Folder(
        val folder: HomeAppFolder,
        override val itemKey: String
    ) : PagedDragTarget {
        override val canUninstall: Boolean get() = false
    }

    data class Weather(
        val config: WeatherWidgetConfig,
        override val itemKey: String
    ) : PagedDragTarget {
        override val canUninstall: Boolean get() = false
    }

    data class Bound(
        val config: BoundWidgetConfig,
        override val itemKey: String
    ) : PagedDragTarget {
        override val canUninstall: Boolean get() = false
    }
}

private data class PagedDragSession(
    val target: PagedDragTarget,
    val sourcePageIndex: Int,
    val grabOffsetXDp: Float,
    val grabOffsetYDp: Float,
    val startPointerYDp: Float,
    val pointerXDp: Float,
    val pointerYDp: Float,
    val totalDragDistanceDp: Float,
    val itemWidthDp: Float,
    val itemHeightDp: Float,
    val previewCell: Pair<Int, Int>? = null,
    val previewWidgetLeftDp: Float? = null,
    val previewWidgetTopDp: Float? = null,
    val hoveredMergeTargetId: String? = null,
    val hoveredMergeIsFolder: Boolean = false,
    val hoveredDropZone: TopDragDropZone = TopDragDropZone.NONE
)

private data class PagedHitResult(
    val target: PagedDragTarget,
    val leftDp: Float,
    val topDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val inEditControlZone: Boolean
)

@Composable
fun MobileHorizontalPagedWidgetsLayer(
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    widgetHostManager: WidgetHostManager,
    isEditMode: Boolean,
    screenPage: HomeScreenPage = uiState.homeWorkspace.activeScreen,
    currentPageIndex: Int = 0,
    onPageChanged: (Int, Int) -> Unit = { _, _ -> },
    addPageTrigger: Int = 0,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit = {},
    onExpandWeatherWidget: (WeatherWidgetConfig) -> Unit,
    gmailActions: GmailWidgetActions,
    calendarActions: CalendarWidgetActions = CalendarWidgetActions(),
    onOpenStyleTarget: (WidgetStyleTarget) -> Unit,
    onUpdateWeatherWidget: (WeatherWidgetConfig) -> Unit = {},
    onUpdateWidget: (BoundWidgetConfig) -> Unit = {},
    onDisableWeatherWidget: (WeatherWidgetKind) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit = {},
    onToggleDockFavorite: (LaunchableApp) -> Unit = {},
    onOpenAppInfo: (LaunchableApp) -> Unit = {},
    onUninstallApp: (LaunchableApp) -> Unit = {},
    onRemoveHomeShortcut: (String) -> Unit = {},
    onUpdateHomeShortcutPagedPosition: (String, Boolean, Float, Float, Int) -> Unit = { _, _, _, _, _ -> },
    onOpenHomeFolder: (HomeAppFolder) -> Unit = {},
    onRemoveHomeFolder: (String) -> Unit = {},
    onUpdateHomeFolderPagedPosition: (String, Boolean, Float, Float, Int) -> Unit = { _, _, _, _, _ -> },
    onMergeShortcutsIntoHomeFolder: (
        draggedShortcutId: String,
        targetShortcutId: String,
        xFraction: Float,
        yFraction: Float,
        mobilePoint: HomeShortcutPoint?,
        isLandscape: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> },
    onMoveShortcutIntoHomeFolder: (draggedShortcutId: String, targetFolderId: String) -> Unit = { _, _ -> },
    onSwipeDownNotifications: () -> Unit = {},
    onSwipeUpDrawer: () -> Unit = {},
    onDrawerDragStart: (() -> Unit)? = null,
    onDrawerDragDelta: ((Float) -> Unit)? = null,
    onDrawerDragEnd: ((Float) -> Unit)? = null,
    onPageScrollProgressChanged: (Float) -> Unit = {},
    enableWallpaperParallax: Boolean = true,
    onActiveDragStateChange: (Boolean) -> Unit = {},
    onDoubleTapEmptyBackground: () -> Unit = {},
    onPinchInOverview: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val latestOnDoubleTapEmptyBackground by rememberUpdatedState(onDoubleTapEmptyBackground)
    val latestOnPinchInOverview by rememberUpdatedState(onPinchInOverview)
    val isWeatherRaining = remember(uiState.weather?.weatherId) {
        uiState.weather?.let { isRainWeatherCondition(it.weatherId) } == true
    }
    val weatherRainIntensity = remember(uiState.weather?.weatherId, uiState.weather?.rain1hMm) {
        uiState.weather?.let { computeRainIntensity(it.weatherId, it.rain1hMm ?: 0.0) } ?: 0f
    }
    val appsByKey = remember(uiState.launchableApps) {
        uiState.launchableApps.associateBy { it.stableKey }
    }
    val installedShortcuts = remember(screenPage.homeShortcuts, appsByKey) {
        screenPage.homeShortcuts.filter { appsByKey.containsKey(it.stableAppKey) }
    }

    var pullDownAccumulatedPx by remember { mutableFloatStateOf(0f) }
    val pullThresholdPx = with(density) { 64.dp.toPx() }
    val latestOnSwipeDownNotifications by rememberUpdatedState(onSwipeDownNotifications)
    val latestOnSwipeUpDrawer by rememberUpdatedState(onSwipeUpDrawer)
    val latestOnDrawerDragStart by rememberUpdatedState(onDrawerDragStart)
    val latestOnDrawerDragDelta by rememberUpdatedState(onDrawerDragDelta)
    val latestOnDrawerDragEnd by rememberUpdatedState(onDrawerDragEnd)
    val latestOnPageScrollProgressChanged by rememberUpdatedState(onPageScrollProgressChanged)
    val latestEnableParallax by rememberUpdatedState(enableWallpaperParallax)
    val currentOnEnterEdit by rememberUpdatedState(onEnterEditMode)
    val currentOnExitEdit by rememberUpdatedState(onExitEditMode)
    val latestOnPageChanged by rememberUpdatedState(onPageChanged)
    val latestOnActiveDragStateChange by rememberUpdatedState(onActiveDragStateChange)
    val latestIsEditMode by rememberUpdatedState(isEditMode)
    val latestAppsByKey by rememberUpdatedState(appsByKey)
    val latestOnLaunchApp by rememberUpdatedState(onLaunchApp)
    val latestOnOpenHomeFolder by rememberUpdatedState(onOpenHomeFolder)
    val latestOnUpdateWeatherWidget by rememberUpdatedState(onUpdateWeatherWidget)
    val latestOnUpdateWidget by rememberUpdatedState(onUpdateWidget)
    val latestOnDisableWeatherWidget by rememberUpdatedState(onDisableWeatherWidget)
    val latestOnRemoveWidget by rememberUpdatedState(onRemoveWidget)
    val latestOnRemoveHomeShortcut by rememberUpdatedState(onRemoveHomeShortcut)
    val latestOnUpdateShortcutPaged by rememberUpdatedState(onUpdateHomeShortcutPagedPosition)
    val latestOnRemoveHomeFolder by rememberUpdatedState(onRemoveHomeFolder)
    val latestOnUpdateFolderPaged by rememberUpdatedState(onUpdateHomeFolderPagedPosition)
    val latestOnMergeShortcutsIntoHomeFolder by rememberUpdatedState(onMergeShortcutsIntoHomeFolder)
    val latestOnMoveShortcutIntoHomeFolder by rememberUpdatedState(onMoveShortcutIntoHomeFolder)
    val latestOnUninstallApp by rememberUpdatedState(onUninstallApp)

    var extraMinPageCount by remember(screenPage.id) { mutableIntStateOf(1) }
    var pendingScrollToPage by remember(screenPage.id) { mutableStateOf<Int?>(null) }
    var lastHandledAddTrigger by remember(screenPage.id) { mutableIntStateOf(addPageTrigger) }

    var dragSession by remember(screenPage.id, isLandscape) { mutableStateOf<PagedDragSession?>(null) }
    var quickMenuShortcut by remember(screenPage.id, isLandscape) {
        mutableStateOf<Triple<HomeAppShortcut, LaunchableApp, Offset>?>(null)
    }

    LaunchedEffect(dragSession != null) {
        latestOnActiveDragStateChange(dragSession != null)
    }
    DisposableEffect(screenPage.id) {
        onDispose { latestOnActiveDragStateChange(false) }
    }

    BoxWithConstraints(
        modifier = modifier
            .homePinchInGesture(
                gestureKey = screenPage.id,
                enabled = !isEditMode && dragSession == null && quickMenuShortcut == null,
                onPinchIn = { latestOnPinchInOverview() }
            )
            .pointerInput(screenPage.id, pullThresholdPx) {
                var dragUpAccum = 0f
                var triggeredUp = false
                var triggeredDown = false
                var pullingDrawerUp = false
                var prevNanos = 0L
                var smoothedVelDp = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        pullDownAccumulatedPx = 0f
                        dragUpAccum = 0f
                        triggeredUp = false
                        triggeredDown = false
                        pullingDrawerUp = false
                        prevNanos = 0L
                        smoothedVelDp = 0f
                    },
                    onDragEnd = {
                        if (pullingDrawerUp) {
                            pullingDrawerUp = false
                            latestOnDrawerDragEnd?.invoke(smoothedVelDp)
                        }
                        pullDownAccumulatedPx = 0f
                    },
                    onDragCancel = {
                        if (pullingDrawerUp) {
                            pullingDrawerUp = false
                            latestOnDrawerDragEnd?.invoke(0f)
                        }
                        pullDownAccumulatedPx = 0f
                    }
                ) { _, dragAmount ->
                    if (!latestIsEditMode && dragSession == null && quickMenuShortcut == null) {
                        val dragDeltaCb = latestOnDrawerDragDelta
                        if (pullingDrawerUp && dragDeltaCb != null) {
                            val now = System.nanoTime()
                            if (prevNanos != 0L) {
                                val dt = ((now - prevNanos) / 1_000_000_000f).coerceAtLeast(0.004f)
                                val inst = with(density) { (dragAmount / dt).toDp().value }
                                smoothedVelDp = if (smoothedVelDp == 0f) inst else smoothedVelDp * 0.45f + inst * 0.55f
                            }
                            prevNanos = now
                            dragDeltaCb(dragAmount)
                        } else if (dragAmount > 0f || pullDownAccumulatedPx > 0f) {
                            val (nextPull, triggered) = updateOverscrollPullDownState(
                                currentAccumulatedPx = pullDownAccumulatedPx,
                                unconsumedDeltaYPx = dragAmount,
                                scrollValuePx = 0,
                                isEditMode = false,
                                triggerThresholdPx = pullThresholdPx
                            )
                            pullDownAccumulatedPx = nextPull
                            if (triggered && !triggeredDown) {
                                triggeredDown = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnSwipeDownNotifications()
                            }
                        } else if (dragDeltaCb != null && dragAmount < 0f) {
                            pullingDrawerUp = true
                            prevNanos = System.nanoTime()
                            smoothedVelDp = 0f
                            latestOnDrawerDragStart?.invoke()
                            dragDeltaCb(dragAmount)
                        } else {
                            dragUpAccum += dragAmount
                            if (!triggeredUp && dragUpAccum < -pullThresholdPx) {
                                triggeredUp = true
                                latestOnSwipeUpDrawer()
                            }
                        }
                    }
                }
            }
    ) {
        val canvasWidthDp = (maxWidth.value - 20f).coerceAtLeast(240f)
        val viewportHeightDp = maxHeight.value.coerceAtLeast(280f)
        val gridSpec = remember(canvasWidthDp, viewportHeightDp, isLandscape) {
            computeHomePagedGridSpec(canvasWidthDp, viewportHeightDp, isLandscape)
        }
        val plan = remember(
            screenPage.weatherWidgets,
            screenPage.boundWidgets,
            installedShortcuts,
            screenPage.homeFolders,
            canvasWidthDp,
            viewportHeightDp,
            isLandscape,
            extraMinPageCount
        ) {
            resolveMobileHorizontalPagesPlan(
                weatherWidgets = screenPage.weatherWidgets,
                boundWidgets = screenPage.boundWidgets,
                homeShortcuts = installedShortcuts,
                homeFolders = screenPage.homeFolders,
                canvasWidthDp = canvasWidthDp,
                viewportHeightDp = viewportHeightDp,
                isLandscape = isLandscape,
                minPageCount = extraMinPageCount
            )
        }

        val initialPage = currentPageIndex.coerceIn(0, (plan.pageCount - 1).coerceAtLeast(0))
        val pagerState = rememberPagerState(
            initialPage = initialPage,
            pageCount = { plan.pageCount }
        )

        LaunchedEffect(addPageTrigger) {
            if (addPageTrigger > lastHandledAddTrigger) {
                lastHandledAddTrigger = addPageTrigger
                val target = plan.pageCount
                extraMinPageCount = maxOf(extraMinPageCount, target + 1)
                pendingScrollToPage = target
            }
        }

        LaunchedEffect(pendingScrollToPage, plan.pageCount) {
            val target = pendingScrollToPage
            if (target != null && target in 0 until plan.pageCount) {
                pagerState.animateScrollToPage(target)
                pendingScrollToPage = null
            }
        }

        LaunchedEffect(screenPage.id) {
            val clamped = currentPageIndex.coerceIn(0, (plan.pageCount - 1).coerceAtLeast(0))
            if (pagerState.currentPage != clamped) {
                pagerState.scrollToPage(clamped)
            }
        }

        LaunchedEffect(currentPageIndex, plan.pageCount) {
            val clamped = currentPageIndex.coerceIn(0, (plan.pageCount - 1).coerceAtLeast(0))
            if (pendingScrollToPage == null &&
                !pagerState.isScrollInProgress &&
                pagerState.currentPage != clamped &&
                pagerState.targetPage != clamped
            ) {
                pagerState.animateScrollToPage(clamped)
            }
        }

        LaunchedEffect(pagerState, plan.pageCount, screenPage.id) {
            snapshotFlow { pagerState.currentPage }.collect { page ->
                val clamped = page.coerceIn(0, (plan.pageCount - 1).coerceAtLeast(0))
                latestOnPageChanged(clamped, plan.pageCount)
            }
        }

        LaunchedEffect(pagerState, plan.pageCount, screenPage.id, enableWallpaperParallax) {
            snapshotFlow {
                computeNormalizedWorkspaceParallax(
                    currentPage = pagerState.currentPage,
                    pageOffsetFraction = pagerState.currentPageOffsetFraction,
                    pageCount = plan.pageCount,
                    enableParallax = latestEnableParallax
                )
            }.collect { progress ->
                latestOnPageScrollProgressChanged(progress)
            }
        }

        val springLoadedProgress by animateFloatAsState(
            targetValue = if (dragSession != null) 1f else 0f,
            animationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = 520f
            ),
            label = "pagedSpringLoadedProgress"
        )
        val springDepthState = computeWorkspaceDepthState(
            drawerProgress = 0f,
            springLoadedProgress = springLoadedProgress
        )
        val latestSpringPageScale by rememberUpdatedState(springDepthState.springLoadedPageScale)

        val containerWidthPx = with(density) { canvasWidthDp.dp.toPx() }
        val containerHeightPx = with(density) { plan.pageViewportHeightDp.dp.toPx() }
        val maxScreenWidthDp = canvasWidthDp.roundToInt()
        val maxScreenHeightDp = plan.pageViewportHeightDp.roundToInt()

        var activeSnapState by remember(screenPage.id, isLandscape, isEditMode) {
            mutableStateOf(ActiveHomeSnapState())
        }
        LaunchedEffect(isEditMode) {
            if (!isEditMode) {
                activeSnapState = ActiveHomeSnapState()
            }
        }

        val latestPlan by rememberUpdatedState(plan)
        val latestGridSpec by rememberUpdatedState(gridSpec)
        val latestCanvasWidthDp by rememberUpdatedState(canvasWidthDp)
        val latestViewportHeightDp by rememberUpdatedState(plan.pageViewportHeightDp)
        val latestPagerState by rememberUpdatedState(pagerState)

        fun buildOtherRectsOnPage(pageIdx: Int, excludeKey: String): List<HomeLayoutRectDp> {
            val s = latestPlan.pages.getOrNull(pageIdx) ?: return emptyList()
            val wDp = latestCanvasWidthDp
            return buildList {
                s.weatherItems.forEach { item ->
                    val k = "paged_weather_${screenPage.id}_${isLandscape}_${item.config.kind.name}"
                    if (k != excludeKey) {
                        val w = item.layout.widthDp.toFloat()
                        val left = item.layout.xFraction * (wDp - w).coerceAtLeast(0f)
                        add(HomeLayoutRectDp(k, left, item.layout.yDp, w, item.layout.heightDp.toFloat()))
                    }
                }
                s.boundItems.forEach { item ->
                    val k = "paged_appwidget_${screenPage.id}_${isLandscape}_${item.config.appWidgetId}"
                    if (k != excludeKey) {
                        val w = item.layout.widthDp.toFloat()
                        val left = item.layout.xFraction * (wDp - w).coerceAtLeast(0f)
                        add(HomeLayoutRectDp(k, left, item.layout.yDp, w, item.layout.heightDp.toFloat()))
                    }
                }
                s.folderItems.forEach { item ->
                    val k = "paged_folder_${screenPage.id}_${isLandscape}_${item.folder.id}"
                    if (k != excludeKey) {
                        val left = item.point.xFraction * (wDp - 78f).coerceAtLeast(0f)
                        add(HomeLayoutRectDp(k, left, item.point.yDp, 78f, 80f))
                    }
                }
                s.shortcutItems.forEach { item ->
                    val k = "paged_shortcut_${screenPage.id}_${isLandscape}_${item.shortcut.id}"
                    if (k != excludeKey) {
                        val left = item.point.xFraction * (wDp - 78f).coerceAtLeast(0f)
                        add(HomeLayoutRectDp(k, left, item.point.yDp, 78f, 80f))
                    }
                }
            }
        }

        fun updateDragSessionForPage(
            session: PagedDragSession,
            activePage: Int
        ): PagedDragSession {
            val wDp = latestCanvasWidthDp
            val hDp = latestViewportHeightDp
            val rootCanvasW = wDp + 20f
            val prevZone = session.hoveredDropZone
            val dropZone = detectTopDragDropZone(
                pointerXDp = session.pointerXDp,
                pointerYDp = session.pointerYDp,
                startPointerYDp = session.startPointerYDp,
                totalDragDistanceDp = session.totalDragDistanceDp,
                canvasWidthDp = rootCanvasW,
                canUninstall = session.target.canUninstall
            )
            if (dropZone != TopDragDropZone.NONE && dropZone != prevZone) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (dropZone != TopDragDropZone.NONE) {
                activeSnapState = ActiveHomeSnapState()
                return session.copy(
                    hoveredDropZone = dropZone,
                    previewCell = null,
                    hoveredMergeTargetId = null,
                    hoveredMergeIsFolder = false
                )
            }

            val pageSlice = latestPlan.pages.getOrNull(activePage)
            val otherRects = buildOtherRectsOnPage(activePage, session.target.itemKey)
            val pageScale = latestSpringPageScale
            val pageCenterXDp = wDp * 0.5f
            val pageCenterYDp = hDp * 0.5f

            return when (val target = session.target) {
                is PagedDragTarget.Shortcut, is PagedDragTarget.Folder -> {
                    activeSnapState = ActiveHomeSnapState()
                    val screenRawLeftDp = session.pointerXDp - 10f - session.grabOffsetXDp
                    val screenLiftedTopDp = session.pointerYDp - session.grabOffsetYDp - 14f
                    val centerXDp = mapScreenToSpringLoadedWorkspaceCoord(
                        screenCoordDp = screenRawLeftDp + 39f,
                        viewportCenterDp = pageCenterXDp,
                        workspaceScale = pageScale
                    )
                    val centerYDp = mapScreenToSpringLoadedWorkspaceCoord(
                        screenCoordDp = screenLiftedTopDp + 40f,
                        viewportCenterDp = pageCenterYDp,
                        workspaceScale = pageScale
                    )

                    val mergeCandidate = if (target is PagedDragTarget.Shortcut && pageSlice != null) {
                        val candidates = buildList {
                            pageSlice.folderItems.forEach { fItem ->
                                val left = fItem.point.xFraction * (wDp - 78f).coerceAtLeast(0f)
                                add(
                                    HomeMergeCandidateDp(
                                        targetId = fItem.folder.id,
                                        isFolder = true,
                                        centerXDp = left + 39f,
                                        centerYDp = fItem.point.yDp + 40f
                                    )
                                )
                            }
                            pageSlice.shortcutItems.forEach { sItem ->
                                if (sItem.shortcut.id != target.shortcut.id) {
                                    val left = sItem.point.xFraction * (wDp - 78f).coerceAtLeast(0f)
                                    add(
                                        HomeMergeCandidateDp(
                                            targetId = sItem.shortcut.id,
                                            isFolder = false,
                                            centerXDp = left + 39f,
                                            centerYDp = sItem.point.yDp + 40f
                                        )
                                    )
                                }
                            }
                        }
                        findHomeFolderMergeTarget(centerXDp, centerYDp, candidates, mergeRadiusDp = 28f)
                    } else {
                        null
                    }

                    if (mergeCandidate != null) {
                        if (session.hoveredMergeTargetId != mergeCandidate.targetId) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        session.copy(
                            hoveredDropZone = TopDragDropZone.NONE,
                            hoveredMergeTargetId = mergeCandidate.targetId,
                            hoveredMergeIsFolder = mergeCandidate.isFolder,
                            previewCell = null
                        )
                    } else {
                        val spec = latestGridSpec
                        val desired = spec.nearestCell(centerXDp, centerYDp, wDp)
                        val freeCell = findNearestFreePagedGridCell(
                            desiredCol = desired.first,
                            desiredRow = desired.second,
                            spec = spec,
                            canvasWidthDp = wDp,
                            occupiedRects = otherRects
                        )
                        if (session.previewCell != null && session.previewCell != freeCell) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        session.copy(
                            hoveredDropZone = TopDragDropZone.NONE,
                            hoveredMergeTargetId = null,
                            hoveredMergeIsFolder = false,
                            previewCell = freeCell
                        )
                    }
                }

                is PagedDragTarget.Weather, is PagedDragTarget.Bound -> {
                    val maxLeft = (wDp - session.itemWidthDp).coerceAtLeast(0f)
                    val maxTop = (hDp - session.itemHeightDp).coerceAtLeast(4f)
                    val screenRawLeft = session.pointerXDp - 10f - session.grabOffsetXDp
                    val screenRawTop = session.pointerYDp - session.grabOffsetYDp
                    val mappedCenterX = mapScreenToSpringLoadedWorkspaceCoord(
                        screenCoordDp = screenRawLeft + session.itemWidthDp * 0.5f,
                        viewportCenterDp = pageCenterXDp,
                        workspaceScale = pageScale
                    )
                    val mappedCenterY = mapScreenToSpringLoadedWorkspaceCoord(
                        screenCoordDp = screenRawTop + session.itemHeightDp * 0.5f,
                        viewportCenterDp = pageCenterYDp,
                        workspaceScale = pageScale
                    )
                    val rawLeft = (mappedCenterX - session.itemWidthDp * 0.5f).coerceIn(0f, maxLeft)
                    val rawTop = (mappedCenterY - session.itemHeightDp * 0.5f).coerceIn(4f, maxTop)
                    val snapped = snapWidgetMoveDp(
                        rawLeftDp = rawLeft,
                        rawTopDp = rawTop,
                        widthDp = session.itemWidthDp,
                        heightDp = session.itemHeightDp,
                        containerWidthDp = wDp,
                        containerHeightDp = hDp,
                        siblings = otherRects,
                        gapDp = 10f,
                        includeVerticalCenter = false,
                        enableYSnap = true
                    )
                    activeSnapState = ActiveHomeSnapState(
                        guides = snapped.guides,
                        activeCardKey = target.itemKey
                    )
                    session.copy(
                        hoveredDropZone = TopDragDropZone.NONE,
                        previewWidgetLeftDp = snapped.leftDp.coerceIn(0f, maxLeft),
                        previewWidgetTopDp = snapped.topDp.coerceIn(4f, maxTop)
                    )
                }
            }
        }

        fun hitTestCurrentPage(downDpX: Float, downDpY: Float): PagedHitResult? {
            val activePage = latestPagerState.currentPage
            val slice = latestPlan.pages.getOrNull(activePage) ?: return null
            val wDp = latestCanvasWidthDp
            val localX = downDpX - 10f
            val localY = downDpY
            val editingNow = latestIsEditMode

            slice.shortcutItems.asReversed().forEach { item ->
                val app = latestAppsByKey[item.shortcut.stableAppKey]
                if (app != null) {
                    val left = item.point.xFraction * (wDp - 78f).coerceAtLeast(0f)
                    val top = item.point.yDp
                    if (localX in left..(left + 78f) && localY in top..(top + 80f)) {
                        val inRemove = editingNow && localX >= left + 50f && localY <= top + 28f
                        return PagedHitResult(
                            target = PagedDragTarget.Shortcut(
                                shortcut = item.shortcut,
                                app = app,
                                itemKey = "paged_shortcut_${screenPage.id}_${isLandscape}_${item.shortcut.id}"
                            ),
                            leftDp = left,
                            topDp = top,
                            widthDp = 78f,
                            heightDp = 80f,
                            inEditControlZone = inRemove
                        )
                    }
                }
            }

            slice.folderItems.asReversed().forEach { item ->
                val left = item.point.xFraction * (wDp - 78f).coerceAtLeast(0f)
                val top = item.point.yDp
                if (localX in left..(left + 78f) && localY in top..(top + 80f)) {
                    val inTopBadge = editingNow && localY <= top + 28f &&
                        (localX <= left + 28f || localX >= left + 50f)
                    return PagedHitResult(
                        target = PagedDragTarget.Folder(
                            folder = item.folder,
                            itemKey = "paged_folder_${screenPage.id}_${isLandscape}_${item.folder.id}"
                        ),
                        leftDp = left,
                        topDp = top,
                        widthDp = 78f,
                        heightDp = 80f,
                        inEditControlZone = inTopBadge
                    )
                }
            }

            slice.boundItems.asReversed().forEach { item ->
                val w = item.layout.widthDp.toFloat()
                val h = item.layout.heightDp.toFloat()
                val left = item.layout.xFraction * (wDp - w).coerceAtLeast(0f)
                val top = item.layout.yDp
                if (localX in left..(left + w) && localY in top..(top + h)) {
                    val inRightResize = editingNow && localX >= left + w - 28f
                    val inBottomResize = editingNow && localY >= top + h - 28f
                    val inTopRightActions = editingNow && localY <= top + 38f && localX >= left + w - 108f
                    return PagedHitResult(
                        target = PagedDragTarget.Bound(
                            config = item.config,
                            itemKey = "paged_appwidget_${screenPage.id}_${isLandscape}_${item.config.appWidgetId}"
                        ),
                        leftDp = left,
                        topDp = top,
                        widthDp = w,
                        heightDp = h,
                        inEditControlZone = inRightResize || inBottomResize || inTopRightActions
                    )
                }
            }

            slice.weatherItems.asReversed().forEach { item ->
                val w = item.layout.widthDp.toFloat()
                val h = item.layout.heightDp.toFloat()
                val left = item.layout.xFraction * (wDp - w).coerceAtLeast(0f)
                val top = item.layout.yDp
                if (localX in left..(left + w) && localY in top..(top + h)) {
                    val inRightResize = editingNow && localX >= left + w - 28f
                    val inBottomResize = editingNow && localY >= top + h - 28f
                    val inTopRightActions = editingNow && localY <= top + 38f && localX >= left + w - 108f
                    return PagedHitResult(
                        target = PagedDragTarget.Weather(
                            config = item.config,
                            itemKey = "paged_weather_${screenPage.id}_${isLandscape}_${item.config.kind.name}"
                        ),
                        leftDp = left,
                        topDp = top,
                        widthDp = w,
                        heightDp = h,
                        inEditControlZone = inRightResize || inBottomResize || inTopRightActions
                    )
                }
            }

            return null
        }

        val currentPageOtherItemsCount = remember(dragSession?.target?.itemKey, pagerState.currentPage, plan) {
            val s = plan.pages.getOrNull(pagerState.currentPage)
            val draggedKey = dragSession?.target?.itemKey
            if (s == null) false
            else {
                val allKeys = buildList {
                    s.weatherItems.forEach { add("paged_weather_${screenPage.id}_${isLandscape}_${it.config.kind.name}") }
                    s.boundItems.forEach { add("paged_appwidget_${screenPage.id}_${isLandscape}_${it.config.appWidgetId}") }
                    s.folderItems.forEach { add("paged_folder_${screenPage.id}_${isLandscape}_${it.folder.id}") }
                    s.shortcutItems.forEach { add("paged_shortcut_${screenPage.id}_${isLandscape}_${it.shortcut.id}") }
                }
                allKeys.any { it != draggedKey }
            }
        }

        val activeEdgeFlip = dragSession?.let { s ->
            detectPagedEdgeFlipDirection(
                pointerXDp = s.pointerXDp,
                pointerYDp = s.pointerYDp,
                canvasWidthDp = canvasWidthDp + 20f,
                currentPage = pagerState.currentPage,
                pageCount = plan.pageCount,
                currentPageHasOtherItems = currentPageOtherItemsCount
            )
        } ?: PagedEdgeFlipDirection.NONE

        LaunchedEffect(activeEdgeFlip, pagerState.currentPage, dragSession != null) {
            if (dragSession != null && activeEdgeFlip != PagedEdgeFlipDirection.NONE) {
                delay(LawnchairMotionPhysics.EDGE_FLIP_SPRING_LOADED_DELAY_MS)
                val currentSession = dragSession ?: return@LaunchedEffect
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                when (activeEdgeFlip) {
                    PagedEdgeFlipDirection.PREVIOUS -> {
                        val target = (pagerState.currentPage - 1).coerceAtLeast(0)
                        pagerState.animateScrollToPage(target)
                        dragSession = updateDragSessionForPage(currentSession, target)
                    }
                    PagedEdgeFlipDirection.NEXT -> {
                        val target = (pagerState.currentPage + 1).coerceAtMost((plan.pageCount - 1).coerceAtLeast(0))
                        pagerState.animateScrollToPage(target)
                        dragSession = updateDragSessionForPage(currentSession, target)
                    }
                    PagedEdgeFlipDirection.CREATE_NEXT -> {
                        val target = plan.pageCount
                        extraMinPageCount = maxOf(extraMinPageCount, target + 1)
                        pendingScrollToPage = target
                    }
                    PagedEdgeFlipDirection.NONE -> Unit
                }
            }
        }

        LaunchedEffect(pagerState.currentPage, plan) {
            val s = dragSession
            if (s != null) {
                dragSession = updateDragSessionForPage(s, pagerState.currentPage)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(screenPage.id, isLandscape) {
                    val slop = viewConfiguration.touchSlop
                    val dragOutThresholdDp = 10f
                    val doubleTapSlopPx = with(density) { 48.dp.toPx() }
                    var lastEmptyTapUptimeMs = 0L
                    var lastEmptyTapPos = Offset.Zero
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val downDpX = with(density) { down.position.x.toDp().value }
                        val downDpY = with(density) { down.position.y.toDp().value }
                        val hit = hitTestCurrentPage(downDpX, downDpY)

                        if (hit == null) {
                            if (quickMenuShortcut != null) {
                                quickMenuShortcut = null
                            }
                            if (latestIsEditMode) {
                                lastEmptyTapUptimeMs = 0L
                                val startPos = down.position
                                var moved = false
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        if (!moved && !change.isConsumed) {
                                            currentOnExitEdit()
                                        }
                                        break
                                    }
                                    if (hypot(change.position.x - startPos.x, change.position.y - startPos.y) > slop) {
                                        moved = true
                                        break
                                    }
                                }
                            } else {
                                var moved = false
                                var releasedCleanly = false
                                var releasePos = down.position
                                var releaseUptimeMs = 0L
                                val timer = withTimeoutOrNull(450L) {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) {
                                            releasedCleanly = !change.isConsumed
                                            releasePos = change.position
                                            releaseUptimeMs = change.uptimeMillis
                                            break
                                        }
                                        if (hypot(change.position.x - down.position.x, change.position.y - down.position.y) > slop) {
                                            moved = true
                                            break
                                        }
                                    }
                                    true
                                }
                                if (timer == null && !moved && !releasedCleanly) {
                                    lastEmptyTapUptimeMs = 0L
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    currentOnEnterEdit()
                                } else if (releasedCleanly && !moved) {
                                    val dt = releaseUptimeMs - lastEmptyTapUptimeMs
                                    val dist = hypot(releasePos.x - lastEmptyTapPos.x, releasePos.y - lastEmptyTapPos.y)
                                    if (lastEmptyTapUptimeMs > 0L &&
                                        dt in 40L..viewConfiguration.doubleTapTimeoutMillis &&
                                        dist <= doubleTapSlopPx
                                    ) {
                                        lastEmptyTapUptimeMs = 0L
                                        latestOnDoubleTapEmptyBackground()
                                    } else {
                                        lastEmptyTapUptimeMs = releaseUptimeMs
                                        lastEmptyTapPos = releasePos
                                    }
                                } else {
                                    lastEmptyTapUptimeMs = 0L
                                }
                            }
                            return@awaitEachGesture
                        }

                        if (hit.inEditControlZone) {
                            return@awaitEachGesture
                        }

                        var enteredViaHold = false
                        var startDragNow = false
                        var grabXDp = downDpX - (10f + hit.leftDp)
                        var grabYDp = downDpY - hit.topDp
                        var currentDpX = downDpX
                        var currentDpY = downDpY

                        if (!latestIsEditMode) {
                            val holdMillis = if (hit.target is PagedDragTarget.Shortcut || hit.target is PagedDragTarget.Folder) 320L else 360L
                            var movedTooFar = false
                            var releasedCleanTap = false
                            val timer = withTimeoutOrNull(holdMillis) {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    currentDpX = with(density) { change.position.x.toDp().value }
                                    currentDpY = with(density) { change.position.y.toDp().value }
                                    if (!change.pressed) {
                                        val finalEvent = awaitPointerEvent(PointerEventPass.Final)
                                        val finalChange = finalEvent.changes.firstOrNull { it.id == down.id }
                                        releasedCleanTap = finalChange == null || !finalChange.isConsumed
                                        break
                                    }
                                    if (hypot(change.position.x - down.position.x, change.position.y - down.position.y) > slop) {
                                        movedTooFar = true
                                        break
                                    }
                                }
                                true
                            }
                            if (timer == null && !movedTooFar) {
                                enteredViaHold = true
                                startDragNow = true
                                quickMenuShortcut = null
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                currentOnEnterEdit()
                                grabXDp = currentDpX - (10f + hit.leftDp)
                                grabYDp = currentDpY - hit.topDp
                            } else if (releasedCleanTap && !movedTooFar) {
                                when (val t = hit.target) {
                                    is PagedDragTarget.Shortcut -> latestOnLaunchApp(t.app)
                                    is PagedDragTarget.Folder -> latestOnOpenHomeFolder(t.folder)
                                    else -> Unit
                                }
                            }
                        } else {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                currentDpX = with(density) { change.position.x.toDp().value }
                                currentDpY = with(density) { change.position.y.toDp().value }
                                if (!change.pressed) {
                                    val finalEvent = awaitPointerEvent(PointerEventPass.Final)
                                    val finalChange = finalEvent.changes.firstOrNull { it.id == down.id }
                                    if (finalChange == null || !finalChange.isConsumed) {
                                        if (hit.target is PagedDragTarget.Folder) {
                                            latestOnOpenHomeFolder(hit.target.folder)
                                        }
                                    }
                                    break
                                }
                                if (hypot(change.position.x - down.position.x, change.position.y - down.position.y) > slop) {
                                    startDragNow = true
                                    change.consume()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    break
                                }
                            }
                        }

                        if (!startDragNow) return@awaitEachGesture

                        var session = updateDragSessionForPage(
                            PagedDragSession(
                                target = hit.target,
                                sourcePageIndex = latestPagerState.currentPage,
                                grabOffsetXDp = grabXDp,
                                grabOffsetYDp = grabYDp,
                                startPointerYDp = currentDpY,
                                pointerXDp = currentDpX,
                                pointerYDp = currentDpY,
                                totalDragDistanceDp = 0f,
                                itemWidthDp = hit.widthDp,
                                itemHeightDp = hit.heightDp
                            ),
                            latestPagerState.currentPage
                        )
                        dragSession = session

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                change?.consume()
                                break
                            }
                            change.consume()
                            val nextX = with(density) { change.position.x.toDp().value }
                            val nextY = with(density) { change.position.y.toDp().value }
                            val stepDist = hypot((nextX - session.pointerXDp).toDouble(), (nextY - session.pointerYDp).toDouble()).toFloat()
                            session = updateDragSessionForPage(
                                session.copy(
                                    pointerXDp = nextX,
                                    pointerYDp = nextY,
                                    totalDragDistanceDp = session.totalDragDistanceDp + stepDist
                                ),
                                latestPagerState.currentPage
                            )
                            dragSession = session
                        }

                        val finalSession = dragSession ?: session
                        val dropPage = latestPagerState.currentPage
                        dragSession = null
                        activeSnapState = ActiveHomeSnapState()

                        val heldAppWithoutDrag = enteredViaHold &&
                            finalSession.target is PagedDragTarget.Shortcut &&
                            finalSession.totalDragDistanceDp < dragOutThresholdDp &&
                            dropPage == finalSession.sourcePageIndex

                        if (heldAppWithoutDrag) {
                            val t = finalSession.target as PagedDragTarget.Shortcut
                            quickMenuShortcut = Triple(t.shortcut, t.app, Offset(hit.leftDp + 10f, hit.topDp))
                            return@awaitEachGesture
                        }

                        when (finalSession.hoveredDropZone) {
                            TopDragDropZone.REMOVE -> {
                                when (val t = finalSession.target) {
                                    is PagedDragTarget.Shortcut -> latestOnRemoveHomeShortcut(t.shortcut.stableAppKey)
                                    is PagedDragTarget.Folder -> latestOnRemoveHomeFolder(t.folder.id)
                                    is PagedDragTarget.Weather -> latestOnDisableWeatherWidget(t.config.kind)
                                    is PagedDragTarget.Bound -> latestOnRemoveWidget(t.config.appWidgetId)
                                }
                                return@awaitEachGesture
                            }
                            TopDragDropZone.UNINSTALL -> {
                                if (finalSession.target is PagedDragTarget.Shortcut) {
                                    latestOnUninstallApp(finalSession.target.app)
                                }
                                return@awaitEachGesture
                            }
                            TopDragDropZone.NONE -> Unit
                        }

                        val targetPageSlice = latestPlan.pages.getOrNull(dropPage)
                        val mergeId = finalSession.hoveredMergeTargetId
                        if (finalSession.target is PagedDragTarget.Shortcut && mergeId != null) {
                            if (finalSession.hoveredMergeIsFolder) {
                                latestOnMoveShortcutIntoHomeFolder(finalSession.target.shortcut.id, mergeId)
                            } else {
                                val targetItem = targetPageSlice?.shortcutItems?.firstOrNull { it.shortcut.id == mergeId }
                                if (targetItem != null) {
                                    latestOnMergeShortcutsIntoHomeFolder(
                                        finalSession.target.shortcut.id,
                                        mergeId,
                                        targetItem.shortcut.xFraction,
                                        targetItem.shortcut.yFraction,
                                        targetItem.point.copy(pageIndex = dropPage),
                                        isLandscape
                                    )
                                }
                            }
                            return@awaitEachGesture
                        }

                        val wDp = latestCanvasWidthDp
                        val hDp = latestViewportHeightDp
                        val spec = latestGridSpec

                        when (val t = finalSession.target) {
                            is PagedDragTarget.Shortcut -> {
                                val cell = finalSession.previewCell ?: run {
                                    val mappedCenterX = mapScreenToSpringLoadedWorkspaceCoord(
                                        screenCoordDp = (finalSession.pointerXDp - 10f - finalSession.grabOffsetXDp) + 39f,
                                        viewportCenterDp = wDp * 0.5f,
                                        workspaceScale = latestSpringPageScale
                                    )
                                    val mappedCenterY = mapScreenToSpringLoadedWorkspaceCoord(
                                        screenCoordDp = (finalSession.pointerYDp - finalSession.grabOffsetYDp - 14f) + 40f,
                                        viewportCenterDp = hDp * 0.5f,
                                        workspaceScale = latestSpringPageScale
                                    )
                                    spec.nearestCell(mappedCenterX, mappedCenterY, wDp)
                                }
                                val snappedPt = spec.cellToPoint(cell.first, cell.second, dropPage)
                                latestOnUpdateShortcutPaged(
                                    t.shortcut.id,
                                    isLandscape,
                                    snappedPt.xFraction,
                                    snappedPt.yDp,
                                    dropPage
                                )
                            }
                            is PagedDragTarget.Folder -> {
                                val cell = finalSession.previewCell ?: run {
                                    val mappedCenterX = mapScreenToSpringLoadedWorkspaceCoord(
                                        screenCoordDp = (finalSession.pointerXDp - 10f - finalSession.grabOffsetXDp) + 39f,
                                        viewportCenterDp = wDp * 0.5f,
                                        workspaceScale = latestSpringPageScale
                                    )
                                    val mappedCenterY = mapScreenToSpringLoadedWorkspaceCoord(
                                        screenCoordDp = (finalSession.pointerYDp - finalSession.grabOffsetYDp - 14f) + 40f,
                                        viewportCenterDp = hDp * 0.5f,
                                        workspaceScale = latestSpringPageScale
                                    )
                                    spec.nearestCell(mappedCenterX, mappedCenterY, wDp)
                                }
                                val snappedPt = spec.cellToPoint(cell.first, cell.second, dropPage)
                                latestOnUpdateFolderPaged(
                                    t.folder.id,
                                    isLandscape,
                                    snappedPt.xFraction,
                                    snappedPt.yDp,
                                    dropPage
                                )
                            }
                            is PagedDragTarget.Weather -> {
                                val maxLeft = (wDp - finalSession.itemWidthDp).coerceAtLeast(1f)
                                val maxTop = (hDp - finalSession.itemHeightDp).coerceAtLeast(4f)
                                val leftDp = (finalSession.previewWidgetLeftDp
                                    ?: (finalSession.pointerXDp - 10f - finalSession.grabOffsetXDp)).coerceIn(0f, maxLeft)
                                val topDp = (finalSession.previewWidgetTopDp
                                    ?: (finalSession.pointerYDp - finalSession.grabOffsetYDp)).coerceIn(4f, maxTop)
                                val updatedLayout = MobileWidgetLayout(
                                    xFraction = (leftDp / maxLeft).coerceIn(0f, 1f),
                                    yDp = topDp,
                                    widthDp = finalSession.itemWidthDp.roundToInt(),
                                    heightDp = finalSession.itemHeightDp.roundToInt(),
                                    pageIndex = dropPage
                                )
                                latestOnUpdateWeatherWidget(
                                    if (isLandscape) t.config.copy(pagedLandscape = updatedLayout)
                                    else t.config.copy(pagedPortrait = updatedLayout)
                                )
                            }
                            is PagedDragTarget.Bound -> {
                                val maxLeft = (wDp - finalSession.itemWidthDp).coerceAtLeast(1f)
                                val maxTop = (hDp - finalSession.itemHeightDp).coerceAtLeast(4f)
                                val leftDp = (finalSession.previewWidgetLeftDp
                                    ?: (finalSession.pointerXDp - 10f - finalSession.grabOffsetXDp)).coerceIn(0f, maxLeft)
                                val topDp = (finalSession.previewWidgetTopDp
                                    ?: (finalSession.pointerYDp - finalSession.grabOffsetYDp)).coerceIn(4f, maxTop)
                                val updatedLayout = MobileWidgetLayout(
                                    xFraction = (leftDp / maxLeft).coerceIn(0f, 1f),
                                    yDp = topDp,
                                    widthDp = finalSession.itemWidthDp.roundToInt(),
                                    heightDp = finalSession.itemHeightDp.roundToInt(),
                                    pageIndex = dropPage
                                )
                                latestOnUpdateWidget(
                                    if (isLandscape) t.config.copy(pagedLandscape = updatedLayout)
                                    else t.config.copy(pagedPortrait = updatedLayout)
                                )
                            }
                        }
                    }
                }
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                userScrollEnabled = plan.pageCount > 1 && dragSession == null && quickMenuShortcut == null,
                key = { idx -> "${screenPage.id}_p$idx" },
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val slice = plan.pages.getOrNull(pageIndex) ?: return@HorizontalPager
                val pageItemRects = remember(slice, canvasWidthDp, screenPage.id, isLandscape) {
                    buildList {
                        slice.weatherItems.forEach { item ->
                            val w = item.layout.widthDp.toFloat()
                            val left = item.layout.xFraction * (canvasWidthDp - w).coerceAtLeast(0f)
                            add(
                                HomeLayoutRectDp(
                                    key = "paged_weather_${screenPage.id}_${isLandscape}_${item.config.kind.name}",
                                    leftDp = left,
                                    topDp = item.layout.yDp,
                                    widthDp = w,
                                    heightDp = item.layout.heightDp.toFloat()
                                )
                            )
                        }
                        slice.boundItems.forEach { item ->
                            val w = item.layout.widthDp.toFloat()
                            val left = item.layout.xFraction * (canvasWidthDp - w).coerceAtLeast(0f)
                            add(
                                HomeLayoutRectDp(
                                    key = "paged_appwidget_${screenPage.id}_${isLandscape}_${item.config.appWidgetId}",
                                    leftDp = left,
                                    topDp = item.layout.yDp,
                                    widthDp = w,
                                    heightDp = item.layout.heightDp.toFloat()
                                )
                            )
                        }
                        slice.folderItems.forEach { item ->
                            val left = item.point.xFraction * (canvasWidthDp - 78f).coerceAtLeast(0f)
                            add(
                                HomeLayoutRectDp(
                                    key = "paged_folder_${screenPage.id}_${isLandscape}_${item.folder.id}",
                                    leftDp = left,
                                    topDp = item.point.yDp,
                                    widthDp = 78f,
                                    heightDp = 80f
                                )
                            )
                        }
                        slice.shortcutItems.forEach { item ->
                            val left = item.point.xFraction * (canvasWidthDp - 78f).coerceAtLeast(0f)
                            add(
                                HomeLayoutRectDp(
                                    key = "paged_shortcut_${screenPage.id}_${isLandscape}_${item.shortcut.id}",
                                    leftDp = left,
                                    topDp = item.point.yDp,
                                    widthDp = 78f,
                                    heightDp = 80f
                                )
                            )
                        }
                    }
                }

                val springPageShape = RoundedCornerShape(24.dp)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp)
                        .graphicsLayer {
                            scaleX = springDepthState.springLoadedPageScale
                            scaleY = springDepthState.springLoadedPageScale
                            val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
                                .coerceIn(-1f, 1f)
                            val swipeFraction = kotlin.math.abs(pageOffset)
                            alpha = (1f - swipeFraction * 0.14f).coerceIn(0.86f, 1f)
                        }
                        .then(
                            if (springLoadedProgress > 0.01f) {
                                Modifier
                                    .clip(springPageShape)
                                    .background(Color.White.copy(alpha = springDepthState.springLoadedCardFillAlpha))
                                    .border(
                                        width = if (pageIndex == pagerState.currentPage) 1.35.dp else 0.9.dp,
                                        color = if (pageIndex == pagerState.currentPage) {
                                            AmbientColors.AccentSky.copy(alpha = springDepthState.springLoadedCardBorderAlpha)
                                        } else {
                                            Color.White.copy(alpha = springDepthState.springLoadedCardBorderAlpha * 0.45f)
                                        },
                                        shape = springPageShape
                                    )
                            } else {
                                Modifier
                            }
                        )
                ) {
                    val activePreviewCell = dragSession?.let { s ->
                        if (pageIndex == pagerState.currentPage &&
                            s.hoveredDropZone == TopDragDropZone.NONE &&
                            s.hoveredMergeTargetId == null
                        ) {
                            s.previewCell
                        } else null
                    }
                    if (activePreviewCell != null) {
                        val slotRect = gridSpec.cellRectDp(activePreviewCell.first, activePreviewCell.second, canvasWidthDp)
                        val animatedSlotLeft by animateFloatAsState(
                            targetValue = slotRect.leftDp,
                            animationSpec = spring(
                                dampingRatio = 0.88f,
                                stiffness = 620f
                            ),
                            label = "pagedSlotLeft"
                        )
                        val animatedSlotTop by animateFloatAsState(
                            targetValue = slotRect.topDp,
                            animationSpec = spring(
                                dampingRatio = 0.88f,
                                stiffness = 620f
                            ),
                            label = "pagedSlotTop"
                        )
                        Box(
                            modifier = Modifier
                                .zIndex(1f)
                                .offset(x = animatedSlotLeft.dp, y = animatedSlotTop.dp)
                                .size(width = slotRect.widthDp.dp, height = slotRect.heightDp.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(AmbientColors.AccentSky.copy(alpha = 0.16f))
                                .border(1.5.dp, AmbientColors.AccentSky.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                        )
                    }

                    val activeWidgetLandingPreview = dragSession?.let { s ->
                        val leftDp = s.previewWidgetLeftDp
                        val topDp = s.previewWidgetTopDp
                        if (pageIndex == pagerState.currentPage &&
                            s.hoveredDropZone == TopDragDropZone.NONE &&
                            leftDp != null &&
                            topDp != null &&
                            (s.target is PagedDragTarget.Weather || s.target is PagedDragTarget.Bound)
                        ) {
                            val cornerDp = when (val t = s.target) {
                                is PagedDragTarget.Weather -> t.config.cornerRadiusDp
                                is PagedDragTarget.Bound -> t.config.cornerRadiusDp
                                else -> 22
                            }
                            val candidateRect = HomeLayoutRectDp(
                                key = s.target.itemKey,
                                leftDp = leftDp,
                                topDp = topDp,
                                widthDp = s.itemWidthDp,
                                heightDp = s.itemHeightDp
                            )
                            ActiveWidgetLandingPreview(
                                leftDp = leftDp,
                                topDp = topDp,
                                widthDp = s.itemWidthDp,
                                heightDp = s.itemHeightDp,
                                cornerRadiusDp = cornerDp,
                                isSnapped = activeSnapState.guides.isNotEmpty(),
                                hasOverlap = hasWidgetLandingOverlap(candidateRect, pageItemRects)
                            )
                        } else {
                            null
                        }
                    }
                    if (activeWidgetLandingPreview != null) {
                        WidgetLandingPreviewBox(
                            preview = activeWidgetLandingPreview,
                            modifier = Modifier.zIndex(2f)
                        )
                    }

                    if (pageIndex == pagerState.currentPage) {
                        HomeAlignmentGuidesOverlay(
                            snapState = activeSnapState,
                            modifier = Modifier
                                .matchParentSize()
                                .zIndex(25f)
                        )
                    }

                    slice.weatherItems.forEach { item ->
                        val cfg = item.config
                        val kind = cfg.kind
                        val layout = item.layout
                        val itemKey = "paged_weather_${screenPage.id}_${isLandscape}_${kind.name}"
                        key(itemKey) {
                            val minW = mobileWeatherMinWidthDp(kind).coerceAtMost(maxScreenWidthDp)
                            val maxW = maxOf(BoundWidgetConfig.MAX_MOBILE_WIDTH_DP, kind.maxWidthDp)
                            val minH = mobileWeatherMinHeightDp(kind)
                            val maxH = maxOf(BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP, kind.maxHeightDp)
                            val travelYDp = (plan.pageViewportHeightDp - layout.heightDp).coerceAtLeast(1f)
                            val yFrac = (layout.yDp / travelYDp).coerceIn(0f, 1f)
                            val siblingRects = remember(pageItemRects, itemKey) {
                                pageItemRects.filterNot { it.key == itemKey }
                            }
                            val sizeMatchHighlight = isEditMode &&
                                activeSnapState.activeCardKey != itemKey &&
                                ((activeSnapState.matchedWidthDp != null && layout.widthDp == activeSnapState.matchedWidthDp) ||
                                    (activeSnapState.matchedHeightDp != null && layout.heightDp == activeSnapState.matchedHeightDp))
                            val bounds = CardBoundsConfig(
                                minWidthDp = minW,
                                maxWidthDp = maxW,
                                minHeightDp = minH,
                                maxHeightDp = maxH,
                                widthDp = layout.widthDp,
                                heightDp = layout.heightDp,
                                xFraction = layout.xFraction,
                                yFraction = yFrac,
                                frameStyle = cfg.frameStyle,
                                backgroundOpacity = cfg.backgroundOpacity,
                                cornerRadiusDp = cfg.cornerRadiusDp
                            )
                            FreeformInteractiveCard(
                                stableKey = itemKey,
                                displayTitle = kind.title(locale),
                                bounds = bounds,
                                isEditMode = isEditMode,
                                isRaining = isWeatherRaining,
                                rainIntensity = weatherRainIntensity,
                                containerWidthPx = containerWidthPx,
                                containerHeightPx = containerHeightPx,
                                maxScreenWidthDp = maxScreenWidthDp,
                                maxScreenHeightDp = maxOf(maxScreenHeightDp, maxH),
                                enableQuickTopDragPill = false,
                                siblingRects = siblingRects,
                                isMatchedSizeHighlight = sizeMatchHighlight,
                                autoScrollController = null,
                                onSnapStateChange = { activeSnapState = it },
                                onEnterEditMode = onEnterEditMode,
                                onCardClick = { onExpandWeatherWidget(cfg) },
                                canMoveToPrevPage = pageIndex > 0,
                                onMoveToPageDelta = { delta ->
                                    val targetPage = (pageIndex + delta).coerceAtLeast(0)
                                    val clampedY = layout.yDp.coerceIn(4f, (plan.pageViewportHeightDp - layout.heightDp).coerceAtLeast(4f))
                                    val updatedLayout = layout.copy(yDp = clampedY, pageIndex = targetPage)
                                    onUpdateWeatherWidget(
                                        if (isLandscape) cfg.copy(pagedLandscape = updatedLayout)
                                        else cfg.copy(pagedPortrait = updatedLayout)
                                    )
                                    extraMinPageCount = maxOf(extraMinPageCount, targetPage + 1)
                                    pendingScrollToPage = targetPage
                                },
                                externalDragManaged = true,
                                isExternallyDragged = dragSession?.target?.itemKey == itemKey,
                                onSaveGeometry = { xFrac, savedYFrac, wDp, hDp ->
                                    val newTravelYDp = (plan.pageViewportHeightDp - hDp).coerceAtLeast(1f)
                                    val updatedLayout = MobileWidgetLayout(
                                        xFraction = xFrac,
                                        yDp = (savedYFrac * newTravelYDp).coerceIn(4f, newTravelYDp),
                                        widthDp = wDp,
                                        heightDp = hDp,
                                        pageIndex = pageIndex
                                    )
                                    onUpdateWeatherWidget(
                                        if (isLandscape) cfg.copy(pagedLandscape = updatedLayout)
                                        else cfg.copy(pagedPortrait = updatedLayout)
                                    )
                                },
                                onOpenStyleDialog = {
                                    onOpenStyleTarget(WidgetStyleTarget.BuiltInWeatherWidget(kind))
                                },
                                onRemove = { onDisableWeatherWidget(kind) }
                            ) { _ ->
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

                    slice.boundItems.forEach { item ->
                        val bound = item.config
                        val layout = item.layout
                        val itemKey = "paged_appwidget_${screenPage.id}_${isLandscape}_${bound.appWidgetId}"
                        key(itemKey) {
                            val widgetInfo = remember(bound.appWidgetId) {
                                widgetHostManager.getAppWidgetInfo(bound.appWidgetId)
                            }
                            val displayTitle = remember(bound.label, widgetInfo) {
                                bound.label.ifBlank {
                                    widgetInfo?.let { widgetHostManager.resolveWidgetLabel(it) } ?: "Widget"
                                }
                            }
                            val minW = BoundWidgetConfig.MIN_MOBILE_WIDTH_DP.coerceAtMost(maxScreenWidthDp)
                            val travelYDp = (plan.pageViewportHeightDp - layout.heightDp).coerceAtLeast(1f)
                            val yFrac = (layout.yDp / travelYDp).coerceIn(0f, 1f)
                            val siblingRects = remember(pageItemRects, itemKey) {
                                pageItemRects.filterNot { it.key == itemKey }
                            }
                            val sizeMatchHighlight = isEditMode &&
                                activeSnapState.activeCardKey != itemKey &&
                                ((activeSnapState.matchedWidthDp != null && layout.widthDp == activeSnapState.matchedWidthDp) ||
                                    (activeSnapState.matchedHeightDp != null && layout.heightDp == activeSnapState.matchedHeightDp))
                            val bounds = CardBoundsConfig(
                                minWidthDp = minW,
                                maxWidthDp = BoundWidgetConfig.MAX_MOBILE_WIDTH_DP,
                                minHeightDp = BoundWidgetConfig.MIN_MOBILE_HEIGHT_DP,
                                maxHeightDp = BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP,
                                widthDp = layout.widthDp,
                                heightDp = layout.heightDp,
                                xFraction = layout.xFraction,
                                yFraction = yFrac,
                                frameStyle = bound.frameStyle,
                                backgroundOpacity = bound.backgroundOpacity,
                                cornerRadiusDp = bound.cornerRadiusDp
                            )
                            FreeformInteractiveCard(
                                stableKey = itemKey,
                                displayTitle = displayTitle,
                                bounds = bounds,
                                isEditMode = isEditMode,
                                isRaining = isWeatherRaining,
                                rainIntensity = weatherRainIntensity,
                                containerWidthPx = containerWidthPx,
                                containerHeightPx = containerHeightPx,
                                maxScreenWidthDp = maxScreenWidthDp,
                                maxScreenHeightDp = maxOf(maxScreenHeightDp, BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP),
                                enableQuickTopDragPill = false,
                                siblingRects = siblingRects,
                                isMatchedSizeHighlight = sizeMatchHighlight,
                                autoScrollController = null,
                                onSnapStateChange = { activeSnapState = it },
                                onEnterEditMode = onEnterEditMode,
                                canMoveToPrevPage = pageIndex > 0,
                                onMoveToPageDelta = { delta ->
                                    val targetPage = (pageIndex + delta).coerceAtLeast(0)
                                    val clampedY = layout.yDp.coerceIn(4f, (plan.pageViewportHeightDp - layout.heightDp).coerceAtLeast(4f))
                                    val updatedLayout = layout.copy(yDp = clampedY, pageIndex = targetPage)
                                    onUpdateWidget(
                                        if (isLandscape) bound.copy(pagedLandscape = updatedLayout)
                                        else bound.copy(pagedPortrait = updatedLayout)
                                    )
                                    extraMinPageCount = maxOf(extraMinPageCount, targetPage + 1)
                                    pendingScrollToPage = targetPage
                                },
                                externalDragManaged = true,
                                isExternallyDragged = dragSession?.target?.itemKey == itemKey,
                                onSaveGeometry = { xFrac, savedYFrac, wDp, hDp ->
                                    val newTravelYDp = (plan.pageViewportHeightDp - hDp).coerceAtLeast(1f)
                                    val updatedLayout = MobileWidgetLayout(
                                        xFraction = xFrac,
                                        yDp = (savedYFrac * newTravelYDp).coerceIn(4f, newTravelYDp),
                                        widthDp = wDp,
                                        heightDp = hDp,
                                        pageIndex = pageIndex
                                    )
                                    onUpdateWidget(
                                        if (isLandscape) bound.copy(pagedLandscape = updatedLayout)
                                        else bound.copy(pagedPortrait = updatedLayout)
                                    )
                                },
                                onOpenStyleDialog = {
                                    onOpenStyleTarget(WidgetStyleTarget.AndroidAppWidget(bound.appWidgetId))
                                },
                                onRemove = { onRemoveWidget(bound.appWidgetId) }
                            ) { isResizingNow ->
                                BoundAppWidgetHostContent(
                                    widgetConfig = bound.copy(widthDp = layout.widthDp, heightDp = layout.heightDp),
                                    widgetHostManager = widgetHostManager,
                                    isResizingNow = isResizingNow,
                                    onRemove = { onRemoveWidget(bound.appWidgetId) }
                                )
                            }
                        }
                    }

                    slice.folderItems.forEach { item ->
                        val folder = item.folder
                        val itemKey = "paged_folder_${screenPage.id}_${isLandscape}_${folder.id}"
                        key(itemKey) {
                            val travelYDp = (plan.pageViewportHeightDp - 80f).coerceAtLeast(1f)
                            val siblingRects = remember(pageItemRects, itemKey) {
                                pageItemRects.filterNot { it.key == itemKey }
                            }
                            FreeformHomeFolderTile(
                                folder = folder,
                                appsByKey = appsByKey,
                                containerWidthPx = containerWidthPx,
                                containerHeightPx = containerHeightPx,
                                isEditMode = isEditMode,
                                isMergeHighlight = dragSession?.hoveredMergeTargetId == folder.id,
                                onEnterEditMode = onEnterEditMode,
                                onOpenFolder = { onOpenHomeFolder(folder) },
                                onRemove = { onRemoveHomeFolder(folder.id) },
                                onMoveToPageDelta = null,
                                externalDragManaged = true,
                                isExternallyDragged = dragSession?.target?.itemKey == itemKey,
                                onSavePosition = { xFrac, savedYFrac ->
                                    val savedYDp = (savedYFrac * travelYDp).coerceIn(4f, travelYDp)
                                    onUpdateHomeFolderPagedPosition(folder.id, isLandscape, xFrac, savedYDp, pageIndex)
                                },
                                initialXFraction = item.point.xFraction,
                                initialYFraction = (item.point.yDp / travelYDp).coerceIn(0f, 1f),
                                siblingRects = siblingRects,
                                autoScrollController = null,
                                onSnapStateChange = { activeSnapState = it }
                            )
                        }
                    }

                    slice.shortcutItems.forEach { item ->
                        val shortcut = item.shortcut
                        val app = appsByKey[shortcut.stableAppKey]
                        if (app != null) {
                            val itemKey = "paged_shortcut_${screenPage.id}_${isLandscape}_${shortcut.id}"
                            key(itemKey) {
                                val travelYDp = (plan.pageViewportHeightDp - 80f).coerceAtLeast(1f)
                                val siblingRects = remember(pageItemRects, itemKey) {
                                    pageItemRects.filterNot { it.key == itemKey }
                                }
                                FreeformHomeShortcutTile(
                                    shortcut = shortcut,
                                    app = app,
                                    containerWidthPx = containerWidthPx,
                                    containerHeightPx = containerHeightPx,
                                    isEditMode = isEditMode,
                                    isMergeHighlight = dragSession?.hoveredMergeTargetId == shortcut.id,
                                    isPinnedToDock = uiState.drawerWorkspace.pinnedFavorites.contains(app.stableKey),
                                    onEnterEditMode = onEnterEditMode,
                                    onLaunch = { onLaunchApp(app) },
                                    onTogglePinToDock = { onToggleDockFavorite(app) },
                                    onOpenAppInfo = { onOpenAppInfo(app) },
                                    onUninstallApp = { onUninstallApp(app) },
                                    onRemove = { onRemoveHomeShortcut(shortcut.stableAppKey) },
                                    onMoveToPageDelta = null,
                                    externalDragManaged = true,
                                    isExternallyDragged = dragSession?.target?.itemKey == itemKey,
                                    isExternallyLifted = quickMenuShortcut?.first?.id == shortcut.id,
                                    onSavePosition = { xFrac, savedYFrac ->
                                        val savedYDp = (savedYFrac * travelYDp).coerceIn(4f, travelYDp)
                                        onUpdateHomeShortcutPagedPosition(shortcut.id, isLandscape, xFrac, savedYDp, pageIndex)
                                    },
                                    initialXFraction = item.point.xFraction,
                                    initialYFraction = (item.point.yDp / travelYDp).coerceIn(0f, 1f),
                                    siblingRects = siblingRects,
                                    onSnapStateChange = { activeSnapState = it },
                                    autoScrollController = null
                                )
                            }
                        }
                    }
                }
            }

            if (dragSession != null && activeEdgeFlip != PagedEdgeFlipDirection.NONE) {
                val isLeftEdge = activeEdgeFlip == PagedEdgeFlipDirection.PREVIOUS
                Box(
                    modifier = Modifier
                        .align(if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd)
                        .width(34.dp)
                        .fillMaxHeight()
                        .padding(vertical = 76.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isLeftEdge) {
                                    listOf(AmbientColors.AccentSky.copy(alpha = 0.34f), Color.Transparent)
                                } else {
                                    listOf(Color.Transparent, AmbientColors.AccentSky.copy(alpha = 0.34f))
                                }
                            )
                        )
                        .zIndex(35f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (activeEdgeFlip) {
                            PagedEdgeFlipDirection.PREVIOUS -> Icons.Rounded.ChevronLeft
                            PagedEdgeFlipDirection.NEXT -> Icons.Rounded.ChevronRight
                            PagedEdgeFlipDirection.CREATE_NEXT -> Icons.Rounded.Add
                            PagedEdgeFlipDirection.NONE -> Icons.Rounded.ChevronRight
                        },
                        contentDescription = null,
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            dragSession?.let { s ->
                val isIconTarget = s.target is PagedDragTarget.Shortcut || s.target is PagedDragTarget.Folder
                var iconPickupEntered by remember(s.target.itemKey) { mutableStateOf(false) }
                LaunchedEffect(s.target.itemKey) {
                    iconPickupEntered = true
                }
                val targetPickupScale = if (!iconPickupEntered) 1.0f else if (isIconTarget) 1.15f else 1.03f
                val animatedPickupScale by animateFloatAsState(
                    targetValue = targetPickupScale,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = 680f
                    ),
                    label = "pagedPickupScale"
                )
                val liftOffsetDp = if (isIconTarget) 14f else 0f
                val floatingLeftDp = s.pointerXDp - s.grabOffsetXDp
                val floatingTopDp = s.pointerYDp - s.grabOffsetYDp - liftOffsetDp
                Box(
                    modifier = Modifier
                        .zIndex(38f)
                        .offset {
                            IntOffset(
                                x = with(density) { floatingLeftDp.dp.roundToPx() },
                                y = with(density) { floatingTopDp.dp.roundToPx() }
                            )
                        }
                        .width(s.itemWidthDp.dp)
                        .height(s.itemHeightDp.dp)
                        .graphicsLayer {
                            scaleX = animatedPickupScale
                            scaleY = animatedPickupScale
                            alpha = if (s.hoveredDropZone != TopDragDropZone.NONE) 0.72f else 0.96f
                        }
                ) {
                    when (val t = s.target) {
                        is PagedDragTarget.Shortcut -> {
                            HomeShortcutTile(
                                app = t.app,
                                isEditMode = false,
                                isMergeHighlight = false,
                                onLaunch = {},
                                onRemove = {},
                                enableSelfClick = false
                            )
                        }
                        is PagedDragTarget.Folder -> {
                            HomeFolderTile(
                                folder = t.folder,
                                appsByKey = appsByKey,
                                isEditMode = false,
                                isMergeHighlight = false,
                                onOpen = {},
                                onRemove = {},
                                enableSelfClick = false
                            )
                        }
                        is PagedDragTarget.Weather -> {
                            val shape = RoundedCornerShape(t.config.cornerRadiusDp.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(shape)
                                    .background(frameBackgroundBrush(t.config.frameStyle, t.config.backgroundOpacity))
                                    .border(2.dp, AmbientColors.AccentSky.copy(alpha = 0.85f), shape)
                            ) {
                                BuiltInWeatherWidgetContent(
                                    config = t.config,
                                    uiState = uiState,
                                    nowMillis = nowMillis,
                                    isNightPeriod = isNightPeriod,
                                    gmailActions = gmailActions,
                                    calendarActions = calendarActions
                                )
                            }
                        }
                        is PagedDragTarget.Bound -> {
                            val shape = RoundedCornerShape(t.config.cornerRadiusDp.dp)
                            val widgetTitle = remember(t.config.label, t.config.appWidgetId) {
                                t.config.label.ifBlank {
                                    widgetHostManager.getAppWidgetInfo(t.config.appWidgetId)?.let {
                                        widgetHostManager.resolveWidgetLabel(it)
                                    } ?: "Widget"
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(shape)
                                    .background(Color(0xD80A162C))
                                    .border(2.dp, AmbientColors.AccentSky, shape),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragIndicator,
                                        contentDescription = null,
                                        tint = AmbientColors.AccentSky,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = widgetTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AmbientColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .zIndex(40f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val removeSelected = s.hoveredDropZone == TopDragDropZone.REMOVE
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (removeSelected) AmbientColors.AccentDanger.copy(alpha = 0.88f)
                                else Color(0xDE071022)
                            )
                            .border(
                                width = if (removeSelected) 1.6.dp else 1.dp,
                                color = if (removeSelected) Color.White else AmbientColors.GlassBorder,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (pt) "Remover" else "Remove",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }

                    if (s.target.canUninstall) {
                        val uninstallSelected = s.hoveredDropZone == TopDragDropZone.UNINSTALL
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (uninstallSelected) AmbientColors.AccentDanger
                                    else Color(0xDE071022)
                                )
                                .border(
                                    width = if (uninstallSelected) 1.6.dp else 1.dp,
                                    color = if (uninstallSelected) Color.White else AmbientColors.AccentDanger.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                tint = if (uninstallSelected) Color.White else AmbientColors.AccentDanger,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.uninstallAppAction,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uninstallSelected) Color.White else AmbientColors.AccentDanger
                            )
                        }
                    }
                }
            }

            quickMenuShortcut?.let { (shortcut, app, anchorDp) ->
                val isPinned = uiState.drawerWorkspace.pinnedFavorites.contains(app.stableKey)
                Box(
                    modifier = Modifier
                        .zIndex(42f)
                        .offset(
                            x = anchorDp.x.coerceIn(8f, (canvasWidthDp - 140f).coerceAtLeast(8f)).dp,
                            y = anchorDp.y.coerceIn(8f, (plan.pageViewportHeightDp - 120f).coerceAtLeast(8f)).dp
                        )
                        .size(1.dp)
                ) {
                    DropdownMenu(
                        expanded = true,
                        onDismissRequest = { quickMenuShortcut = null },
                        containerColor = AmbientColors.DialogSurface
                    ) {
                        if (app.canUninstall) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteForever,
                                        contentDescription = null,
                                        tint = AmbientColors.AccentDanger
                                    )
                                },
                                text = {
                                    Text(
                                        text = strings.uninstallAppAction,
                                        color = AmbientColors.AccentDanger,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                    )
                                },
                                onClick = {
                                    quickMenuShortcut = null
                                    onUninstallApp(app)
                                }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = AmbientColors.TextSecondary
                                )
                            },
                            text = {
                                Text(strings.removeFromHomeShortcutAction, color = AmbientColors.TextPrimary)
                            },
                            onClick = {
                                quickMenuShortcut = null
                                onRemoveHomeShortcut(shortcut.stableAppKey)
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    tint = if (isPinned) AmbientColors.AccentWarm else AmbientColors.AccentSky
                                )
                            },
                            text = {
                                Text(
                                    text = if (isPinned) strings.unpinFromDockAction else strings.pinToDockAction,
                                    color = AmbientColors.TextPrimary
                                )
                            },
                            onClick = {
                                quickMenuShortcut = null
                                onToggleDockFavorite(app)
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = AmbientColors.AccentSky
                                )
                            },
                            text = {
                                Text(strings.editLayoutAction, color = AmbientColors.TextPrimary)
                            },
                            onClick = {
                                quickMenuShortcut = null
                                onEnterEditMode()
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = AmbientColors.TextSecondary
                                )
                            },
                            text = {
                                Text(
                                    text = if (pt) "Info do App" else "App Info",
                                    color = AmbientColors.TextPrimary
                                )
                            },
                            onClick = {
                                quickMenuShortcut = null
                                onOpenAppInfo(app)
                            }
                        )
                    }
                }
            }
        }

        if (pullDownAccumulatedPx > 6f) {
            val ratio = (pullDownAccumulatedPx / pullThresholdPx).coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .graphicsLayer { alpha = ratio }
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xD80A162C))
                    .border(1.dp, AmbientColors.AccentSky.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = AmbientColors.AccentSky,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = strings.pullDownNotificationsHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmbientColors.TextPrimary
                )
            }
        }
    }
}

/**
 * Shared Lawnchair-style vertical home gesture detector:
 * - Upward swipe streams 1:1 finger tracking into the interactive App Drawer controller
 *   with smoothed dp/s release velocity for crisp spring fling snap.
 * - Downward swipe (when [enablePullDownNotifications] is true) drives pull-down
 *   notification reveal progress and triggers system notifications past threshold.
 */
@Composable
internal fun Modifier.lawnchairDesktopVerticalGestures(
    gestureKey: Any?,
    enabled: Boolean,
    enablePullDownNotifications: Boolean = true,
    pullDownThresholdDp: Float = 64f,
    onPullDownProgressPx: (Float) -> Unit = {},
    onSwipeDownNotifications: () -> Unit = {},
    onSwipeUpDrawer: () -> Unit = {},
    onDrawerDragStart: (() -> Unit)? = null,
    onDrawerDragDelta: ((Float) -> Unit)? = null,
    onDrawerDragEnd: ((Float) -> Unit)? = null
): Modifier {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val pullThresholdPx = with(density) { pullDownThresholdDp.dp.toPx() }
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnPullDownProgressPx by rememberUpdatedState(onPullDownProgressPx)
    val latestOnSwipeDownNotifications by rememberUpdatedState(onSwipeDownNotifications)
    val latestOnSwipeUpDrawer by rememberUpdatedState(onSwipeUpDrawer)
    val latestOnDrawerDragStart by rememberUpdatedState(onDrawerDragStart)
    val latestOnDrawerDragDelta by rememberUpdatedState(onDrawerDragDelta)
    val latestOnDrawerDragEnd by rememberUpdatedState(onDrawerDragEnd)

    return this.pointerInput(gestureKey, pullThresholdPx, enablePullDownNotifications) {
        var pullDownAccumPx = 0f
        var dragUpAccum = 0f
        var triggeredUp = false
        var triggeredDown = false
        var pullingDrawerUp = false
        var prevNanos = 0L
        var smoothedVelDp = 0f
        detectVerticalDragGestures(
            onDragStart = {
                pullDownAccumPx = 0f
                latestOnPullDownProgressPx(0f)
                dragUpAccum = 0f
                triggeredUp = false
                triggeredDown = false
                pullingDrawerUp = false
                prevNanos = 0L
                smoothedVelDp = 0f
            },
            onDragEnd = {
                if (pullingDrawerUp) {
                    pullingDrawerUp = false
                    latestOnDrawerDragEnd?.invoke(smoothedVelDp)
                }
                pullDownAccumPx = 0f
                latestOnPullDownProgressPx(0f)
            },
            onDragCancel = {
                if (pullingDrawerUp) {
                    pullingDrawerUp = false
                    latestOnDrawerDragEnd?.invoke(0f)
                }
                pullDownAccumPx = 0f
                latestOnPullDownProgressPx(0f)
            }
        ) { _, dragAmount ->
            if (!latestEnabled) return@detectVerticalDragGestures
            val dragDeltaCb = latestOnDrawerDragDelta
            if (pullingDrawerUp && dragDeltaCb != null) {
                val now = System.nanoTime()
                if (prevNanos != 0L) {
                    val dt = ((now - prevNanos) / 1_000_000_000f).coerceAtLeast(0.004f)
                    val inst = with(density) { (dragAmount / dt).toDp().value }
                    smoothedVelDp = if (smoothedVelDp == 0f) inst else smoothedVelDp * 0.45f + inst * 0.55f
                }
                prevNanos = now
                dragDeltaCb(dragAmount)
            } else if (enablePullDownNotifications && (dragAmount > 0f || pullDownAccumPx > 0f)) {
                val (nextPull, triggered) = updateOverscrollPullDownState(
                    currentAccumulatedPx = pullDownAccumPx,
                    unconsumedDeltaYPx = dragAmount,
                    scrollValuePx = 0,
                    isEditMode = false,
                    triggerThresholdPx = pullThresholdPx
                )
                pullDownAccumPx = nextPull
                latestOnPullDownProgressPx(nextPull)
                if (triggered && !triggeredDown) {
                    triggeredDown = true
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    latestOnSwipeDownNotifications()
                }
            } else if (dragDeltaCb != null && dragAmount < 0f) {
                pullingDrawerUp = true
                prevNanos = System.nanoTime()
                smoothedVelDp = 0f
                latestOnDrawerDragStart?.invoke()
                dragDeltaCb(dragAmount)
            } else if (dragAmount < 0f) {
                dragUpAccum += dragAmount
                if (!triggeredUp && dragUpAccum < -pullThresholdPx) {
                    triggeredUp = true
                    latestOnSwipeUpDrawer()
                }
            }
        }
    }
}

/**
 * Non-intrusive 2-finger pinch-in detector for opening Workspace Overview from Home.
 * Strictly ignores 1-finger events (never consumes single-pointer drags, taps, or swipes).
 */
@Composable
internal fun Modifier.homePinchInGesture(
    gestureKey: Any?,
    enabled: Boolean,
    pinchScaleThreshold: Float = 0.78f,
    onPinchIn: () -> Unit
): Modifier {
    val haptic = LocalHapticFeedback.current
    val latestEnabled by rememberUpdatedState(enabled)
    val latestOnPinchIn by rememberUpdatedState(onPinchIn)
    return this.pointerInput(gestureKey, pinchScaleThreshold) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
            var initialSpan = -1f
            var triggered = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) break
                if (latestEnabled && !triggered && pressed.size >= 2) {
                    val p0 = pressed[0].position
                    val p1 = pressed[1].position
                    val span = hypot(p0.x - p1.x, p0.y - p1.y)
                    if (initialSpan < 0f) {
                        if (span > 48f) {
                            initialSpan = span
                        }
                    } else if (initialSpan > 48f && span / initialSpan <= pinchScaleThreshold) {
                        triggered = true
                        pressed.forEach { it.consume() }
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnPinchIn()
                    }
                } else if (pressed.size < 2) {
                    initialSpan = -1f
                }
            }
        }
    }
}

@Composable
fun FreeformWidgetsLayer(
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    widgetHostManager: WidgetHostManager,
    isEditMode: Boolean,
    screenPage: HomeScreenPage = uiState.homeWorkspace.activeScreen,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit = {},
    onExpandWeatherWidget: (WeatherWidgetConfig) -> Unit = {},
    gmailActions: GmailWidgetActions = GmailWidgetActions(),
    calendarActions: CalendarWidgetActions = CalendarWidgetActions(),
    onOpenStyleTarget: (WidgetStyleTarget) -> Unit,
    onUpdateWeatherWidget: (WeatherWidgetConfig) -> Unit,
    onDisableWeatherWidget: (WeatherWidgetKind) -> Unit,
    onUpdateWidget: (BoundWidgetConfig) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onLaunchApp: (LaunchableApp) -> Unit = {},
    onToggleDockFavorite: (LaunchableApp) -> Unit = {},
    onOpenAppInfo: (LaunchableApp) -> Unit = {},
    onUninstallApp: (LaunchableApp) -> Unit = {},
    onRemoveHomeShortcut: (String) -> Unit = {},
    onUpdateHomeShortcutPosition: (String, Float, Float) -> Unit = { _, _, _ -> },
    onOpenHomeFolder: (HomeAppFolder) -> Unit = {},
    onRemoveHomeFolder: (String) -> Unit = {},
    onUpdateHomeFolderPosition: (String, Float, Float) -> Unit = { _, _, _ -> },
    onMergeShortcutsIntoHomeFolder: (
        draggedShortcutId: String,
        targetShortcutId: String,
        xFraction: Float,
        yFraction: Float,
        mobilePoint: HomeShortcutPoint?,
        isLandscape: Boolean
    ) -> Unit = { _, _, _, _, _, _ -> },
    onMoveShortcutIntoHomeFolder: (draggedShortcutId: String, targetFolderId: String) -> Unit = { _, _ -> },
    onSwipeDownNotifications: () -> Unit = {},
    onSwipeUpDrawer: () -> Unit = {},
    onDrawerDragStart: (() -> Unit)? = null,
    onDrawerDragDelta: ((Float) -> Unit)? = null,
    onDrawerDragEnd: ((Float) -> Unit)? = null,
    onActiveDragStateChange: (Boolean) -> Unit = {},
    onDoubleTapEmptyBackground: () -> Unit = {},
    onPinchInOverview: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val locale = currentComposeLocale()
    val strings = rememberAppStrings()
    val appsByKey = remember(uiState.launchableApps) {
        uiState.launchableApps.associateBy { it.stableKey }
    }
    val latestOnDoubleTapEmptyBackground by rememberUpdatedState(onDoubleTapEmptyBackground)
    val latestOnPinchInOverview by rememberUpdatedState(onPinchInOverview)
    val isWeatherRaining = remember(uiState.weather?.weatherId) {
        uiState.weather?.let { isRainWeatherCondition(it.weatherId) } == true
    }
    val weatherRainIntensity = remember(uiState.weather?.weatherId, uiState.weather?.rain1hMm) {
        uiState.weather?.let { computeRainIntensity(it.weatherId, it.rain1hMm ?: 0.0) } ?: 0f
    }

    val canvasHaptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestIsEditMode by rememberUpdatedState(isEditMode)
    val currentCanvasEnterEdit by rememberUpdatedState(onEnterEditMode)
    val currentCanvasExitEdit by rememberUpdatedState(onExitEditMode)
    val latestOnActiveDragStateChange by rememberUpdatedState(onActiveDragStateChange)
    var draggingItemKeys by remember(screenPage.id) { mutableStateOf<Set<String>>(emptySet()) }
    var pullDownAccumulatedPx by remember { mutableFloatStateOf(0f) }
    val pullThresholdPx = with(density) { 64.dp.toPx() }
    val isDraggingAnyItem = draggingItemKeys.isNotEmpty()
    val latestIsDraggingAnyItem by rememberUpdatedState(isDraggingAnyItem)

    LaunchedEffect(isDraggingAnyItem) {
        latestOnActiveDragStateChange(isDraggingAnyItem)
    }
    DisposableEffect(screenPage.id) {
        onDispose { latestOnActiveDragStateChange(false) }
    }

    val springLoadedProgress by animateFloatAsState(
        targetValue = if (isDraggingAnyItem) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = 520f
        ),
        label = "freeformSpringLoadedProgress"
    )
    val springDepth = computeWorkspaceDepthState(
        drawerProgress = 0f,
        springLoadedProgress = springLoadedProgress
    )
    val springPageShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .homePinchInGesture(
                gestureKey = screenPage.id,
                enabled = !isEditMode && !isDraggingAnyItem,
                onPinchIn = { latestOnPinchInOverview() }
            )
            .lawnchairDesktopVerticalGestures(
                gestureKey = screenPage.id,
                enabled = !isEditMode && !isDraggingAnyItem,
                enablePullDownNotifications = true,
                pullDownThresholdDp = 64f,
                onPullDownProgressPx = { pullDownAccumulatedPx = it },
                onSwipeDownNotifications = onSwipeDownNotifications,
                onSwipeUpDrawer = onSwipeUpDrawer,
                onDrawerDragStart = onDrawerDragStart,
                onDrawerDragDelta = onDrawerDragDelta,
                onDrawerDragEnd = onDrawerDragEnd
            )
            .pointerInput(screenPage.id) {
                detectTapGestures(
                    onTap = {
                        if (latestIsEditMode) {
                            currentCanvasExitEdit()
                        }
                    },
                    onDoubleTap = {
                        if (!latestIsEditMode && !latestIsDraggingAnyItem) {
                            latestOnDoubleTapEmptyBackground()
                        }
                    },
                    onLongPress = {
                        if (!latestIsEditMode) {
                            canvasHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentCanvasEnterEdit()
                        }
                    }
                )
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = springDepth.springLoadedPageScale
                    scaleY = springDepth.springLoadedPageScale
                }
                .then(
                    if (springLoadedProgress > 0.01f) {
                        Modifier
                            .clip(springPageShape)
                            .background(Color.White.copy(alpha = springDepth.springLoadedCardFillAlpha))
                            .border(
                                width = 1.35.dp,
                                color = AmbientColors.AccentSky.copy(alpha = springDepth.springLoadedCardBorderAlpha),
                                shape = springPageShape
                            )
                    } else {
                        Modifier
                    }
                )
        ) {
            val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val maxScreenWidthDp = maxWidth.value.roundToInt()
        val maxScreenHeightDp = maxHeight.value.roundToInt()
        val canvasWidthDp = maxWidth.value
        val canvasHeightDp = maxHeight.value
        var activeSnapState by remember(isEditMode) {
            mutableStateOf(ActiveHomeSnapState())
        }
        var hoveredMergeTargetId by remember(isEditMode) {
            mutableStateOf<String?>(null)
        }
        LaunchedEffect(isEditMode) {
            if (!isEditMode) {
                activeSnapState = ActiveHomeSnapState()
                hoveredMergeTargetId = null
            }
        }
        val allDesktopRects = remember(
            screenPage.id,
            screenPage.weatherWidgets,
            screenPage.boundWidgets,
            screenPage.homeShortcuts,
            screenPage.homeFolders,
            appsByKey,
            canvasWidthDp,
            canvasHeightDp
        ) {
            buildList {
                screenPage.weatherWidgets
                    .filter { it.enabled && it.kind != WeatherWidgetKind.ANDROID_STATUS_BAR }
                    .forEach { wc ->
                    val w = wc.widthDp.toFloat().coerceIn(wc.kind.minWidthDp.toFloat(), canvasWidthDp.coerceAtLeast(80f))
                    val h = wc.heightDp.toFloat().coerceIn(wc.kind.minHeightDp.toFloat(), canvasHeightDp.coerceAtLeast(72f))
                    add(
                        HomeLayoutRectDp(
                            key = "weather_${screenPage.id}_${wc.kind.name}",
                            leftDp = wc.xFraction.coerceIn(0f, 1f) * (canvasWidthDp - w).coerceAtLeast(0f),
                            topDp = wc.yFraction.coerceIn(0f, 1f) * (canvasHeightDp - h).coerceAtLeast(0f),
                            widthDp = w,
                            heightDp = h
                        )
                    )
                }
                screenPage.boundWidgets.forEach { bw ->
                    val w = bw.widthDp.toFloat().coerceIn(BoundWidgetConfig.MIN_WIDTH_DP.toFloat(), canvasWidthDp.coerceAtLeast(80f))
                    val h = bw.heightDp.toFloat().coerceIn(BoundWidgetConfig.MIN_HEIGHT_DP.toFloat(), canvasHeightDp.coerceAtLeast(72f))
                    add(
                        HomeLayoutRectDp(
                            key = "appwidget_${screenPage.id}_${bw.appWidgetId}",
                            leftDp = bw.xFraction.coerceIn(0f, 1f) * (canvasWidthDp - w).coerceAtLeast(0f),
                            topDp = bw.yFraction.coerceIn(0f, 1f) * (canvasHeightDp - h).coerceAtLeast(0f),
                            widthDp = w,
                            heightDp = h
                        )
                    )
                }
                screenPage.homeShortcuts.forEach { sc ->
                    if (appsByKey.containsKey(sc.stableAppKey)) {
                        add(
                            HomeLayoutRectDp(
                                key = "freeform_shortcut_${screenPage.id}_${sc.id}",
                                leftDp = sc.xFraction.coerceIn(0f, 1f) * (canvasWidthDp - 78f).coerceAtLeast(0f),
                                topDp = sc.yFraction.coerceIn(0f, 1f) * (canvasHeightDp - 80f).coerceAtLeast(0f),
                                widthDp = 78f,
                                heightDp = 80f
                            )
                        )
                    }
                }
                screenPage.homeFolders.forEach { folder ->
                    add(
                        HomeLayoutRectDp(
                            key = "freeform_folder_${screenPage.id}_${folder.id}",
                            leftDp = folder.xFraction.coerceIn(0f, 1f) * (canvasWidthDp - 78f).coerceAtLeast(0f),
                            topDp = folder.yFraction.coerceIn(0f, 1f) * (canvasHeightDp - 80f).coerceAtLeast(0f),
                            widthDp = 78f,
                            heightDp = 80f
                        )
                    )
                }
            }
        }
        val desktopMergeCandidates = remember(
            screenPage.homeShortcuts,
            screenPage.homeFolders,
            appsByKey,
            canvasWidthDp,
            canvasHeightDp
        ) {
            buildList {
                screenPage.homeFolders.forEach { folder ->
                    val left = folder.xFraction.coerceIn(0f, 1f) * (canvasWidthDp - 78f).coerceAtLeast(0f)
                    val top = folder.yFraction.coerceIn(0f, 1f) * (canvasHeightDp - 80f).coerceAtLeast(0f)
                    add(
                        HomeMergeCandidateDp(
                            targetId = folder.id,
                            isFolder = true,
                            centerXDp = left + 39f,
                            centerYDp = top + 40f
                        )
                    )
                }
                screenPage.homeShortcuts.forEach { sc ->
                    if (appsByKey.containsKey(sc.stableAppKey)) {
                        val left = sc.xFraction.coerceIn(0f, 1f) * (canvasWidthDp - 78f).coerceAtLeast(0f)
                        val top = sc.yFraction.coerceIn(0f, 1f) * (canvasHeightDp - 80f).coerceAtLeast(0f)
                        add(
                            HomeMergeCandidateDp(
                                targetId = sc.id,
                                isFolder = false,
                                centerXDp = left + 39f,
                                centerYDp = top + 40f
                            )
                        )
                    }
                }
            }
        }

        HomeAlignmentGuidesOverlay(
            snapState = activeSnapState,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(25f)
        )

        // Render optional built-in weather widgets first (repositionable, resizable, styleable)
        screenPage.weatherWidgets
            .filter { it.enabled && it.kind != WeatherWidgetKind.ANDROID_STATUS_BAR }
            .forEach { weatherConfig ->
                val itemKey = "weather_${screenPage.id}_${weatherConfig.kind.name}"
                key(itemKey) {
                    val kind = weatherConfig.kind
                    val siblingRects = remember(allDesktopRects, itemKey) {
                        allDesktopRects.filterNot { it.key == itemKey }
                    }
                    val sizeMatchHighlight = isEditMode &&
                        activeSnapState.activeCardKey != itemKey &&
                        ((activeSnapState.matchedWidthDp != null && weatherConfig.widthDp == activeSnapState.matchedWidthDp) ||
                            (activeSnapState.matchedHeightDp != null && weatherConfig.heightDp == activeSnapState.matchedHeightDp))
                    val cardBounds = CardBoundsConfig(
                        minWidthDp = kind.minWidthDp,
                        maxWidthDp = kind.maxWidthDp,
                        minHeightDp = kind.minHeightDp,
                        maxHeightDp = kind.maxHeightDp,
                        widthDp = weatherConfig.widthDp,
                        heightDp = weatherConfig.heightDp,
                        xFraction = weatherConfig.xFraction,
                        yFraction = weatherConfig.yFraction,
                        frameStyle = weatherConfig.frameStyle,
                        backgroundOpacity = weatherConfig.backgroundOpacity,
                        cornerRadiusDp = weatherConfig.cornerRadiusDp
                    )
                    FreeformInteractiveCard(
                        stableKey = itemKey,
                        displayTitle = kind.title(locale),
                        bounds = cardBounds,
                        isEditMode = isEditMode,
                        isRaining = isWeatherRaining,
                        rainIntensity = weatherRainIntensity,
                        containerWidthPx = containerWidthPx,
                        containerHeightPx = containerHeightPx,
                        maxScreenWidthDp = maxScreenWidthDp,
                        maxScreenHeightDp = maxScreenHeightDp,
                        siblingRects = siblingRects,
                        isMatchedSizeHighlight = sizeMatchHighlight,
                        includeVerticalCenterSnap = true,
                        onSnapStateChange = { activeSnapState = it },
                        onEnterEditMode = onEnterEditMode,
                        onCardClick = { onExpandWeatherWidget(weatherConfig) },
                        onDragStateChange = { active ->
                            draggingItemKeys = if (active) draggingItemKeys + itemKey else draggingItemKeys - itemKey
                        },
                        onSaveGeometry = { xFrac, yFrac, wDp, hDp ->
                            onUpdateWeatherWidget(
                                weatherConfig.copy(
                                    xFraction = xFrac,
                                    yFraction = yFrac,
                                    widthDp = wDp,
                                    heightDp = hDp
                                )
                            )
                        },
                        onOpenStyleDialog = {
                            onOpenStyleTarget(WidgetStyleTarget.BuiltInWeatherWidget(kind))
                        },
                        onRemove = {
                            onDisableWeatherWidget(kind)
                        }
                    ) { _ ->
                        BuiltInWeatherWidgetContent(
                            config = weatherConfig,
                            uiState = uiState,
                            nowMillis = nowMillis,
                            isNightPeriod = isNightPeriod,
                            gmailActions = gmailActions,
                            calendarActions = calendarActions
                        )
                    }
                }
            }

        // Render third-party Android AppWidgets
        screenPage.boundWidgets.forEach { widgetConfig ->
            val itemKey = "appwidget_${screenPage.id}_${widgetConfig.appWidgetId}"
            key(itemKey) {
                val context = LocalContext.current
                val strings = rememberAppStrings()
                val widgetInfo = remember(widgetConfig.appWidgetId) {
                    widgetHostManager.getAppWidgetInfo(widgetConfig.appWidgetId)
                }
                val displayTitle = remember(widgetConfig.label, widgetInfo) {
                    widgetConfig.label.ifBlank {
                        widgetInfo?.let { widgetHostManager.resolveWidgetLabel(it) } ?: "Widget"
                    }
                }
                val siblingRects = remember(allDesktopRects, itemKey) {
                    allDesktopRects.filterNot { it.key == itemKey }
                }
                val sizeMatchHighlight = isEditMode &&
                    activeSnapState.activeCardKey != itemKey &&
                    ((activeSnapState.matchedWidthDp != null && widgetConfig.widthDp == activeSnapState.matchedWidthDp) ||
                        (activeSnapState.matchedHeightDp != null && widgetConfig.heightDp == activeSnapState.matchedHeightDp))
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
                    stableKey = itemKey,
                    displayTitle = displayTitle,
                    bounds = cardBounds,
                    isEditMode = isEditMode,
                    isRaining = isWeatherRaining,
                    rainIntensity = weatherRainIntensity,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    maxScreenWidthDp = maxScreenWidthDp,
                    maxScreenHeightDp = maxScreenHeightDp,
                    siblingRects = siblingRects,
                    isMatchedSizeHighlight = sizeMatchHighlight,
                    includeVerticalCenterSnap = true,
                    onSnapStateChange = { activeSnapState = it },
                    onEnterEditMode = onEnterEditMode,
                    onDragStateChange = { active ->
                        draggingItemKeys = if (active) draggingItemKeys + itemKey else draggingItemKeys - itemKey
                    },
                    onSaveGeometry = { xFrac, yFrac, wDp, hDp ->
                        onUpdateWidget(
                            widgetConfig.copy(
                                xFraction = xFrac,
                                yFraction = yFrac,
                                widthDp = wDp,
                                heightDp = hDp
                            )
                        )
                    },
                    onOpenStyleDialog = {
                        onOpenStyleTarget(WidgetStyleTarget.AndroidAppWidget(widgetConfig.appWidgetId))
                    },
                    onRemove = {
                        onRemoveWidget(widgetConfig.appWidgetId)
                    }
                ) { isResizingNow ->
                    BoundAppWidgetHostContent(
                        widgetConfig = widgetConfig,
                        widgetHostManager = widgetHostManager,
                        isResizingNow = isResizingNow,
                        onRemove = { onRemoveWidget(widgetConfig.appWidgetId) }
                    )
                }
            }
        }

        // Render Pinned Home Folders
        screenPage.homeFolders.forEach { folder ->
            val itemKey = "freeform_folder_${screenPage.id}_${folder.id}"
            key(itemKey) {
                val siblingRects = remember(allDesktopRects, itemKey) {
                    allDesktopRects.filterNot { it.key == itemKey }
                }
                FreeformHomeFolderTile(
                    folder = folder,
                    appsByKey = appsByKey,
                    containerWidthPx = containerWidthPx,
                    containerHeightPx = containerHeightPx,
                    isEditMode = isEditMode,
                    isMergeHighlight = hoveredMergeTargetId == folder.id,
                    onEnterEditMode = onEnterEditMode,
                    onOpenFolder = { onOpenHomeFolder(folder) },
                    onRemove = { onRemoveHomeFolder(folder.id) },
                    onSavePosition = { xFrac, yFrac ->
                        onUpdateHomeFolderPosition(folder.id, xFrac, yFrac)
                    },
                    siblingRects = siblingRects,
                    includeVerticalCenterSnap = true,
                    onSnapStateChange = { activeSnapState = it },
                    onDragStateChange = { active ->
                        draggingItemKeys = if (active) draggingItemKeys + itemKey else draggingItemKeys - itemKey
                    }
                )
            }
        }

        // Render Pinned Home App Shortcuts
        screenPage.homeShortcuts.forEach { shortcut ->
            val app = appsByKey[shortcut.stableAppKey]
            if (app != null) {
                val itemKey = "freeform_shortcut_${screenPage.id}_${shortcut.id}"
                key(itemKey) {
                    val siblingRects = remember(allDesktopRects, itemKey) {
                        allDesktopRects.filterNot { it.key == itemKey }
                    }
                    val mergeCandidates = remember(desktopMergeCandidates, shortcut.id) {
                        desktopMergeCandidates.filterNot { !it.isFolder && it.targetId == shortcut.id }
                    }
                    FreeformHomeShortcutTile(
                        shortcut = shortcut,
                        app = app,
                        containerWidthPx = containerWidthPx,
                        containerHeightPx = containerHeightPx,
                        isEditMode = isEditMode,
                        isMergeHighlight = hoveredMergeTargetId == shortcut.id,
                        isPinnedToDock = uiState.drawerWorkspace.pinnedFavorites.contains(app.stableKey),
                        mergeCandidates = mergeCandidates,
                        onMergeHoverChange = { hoveredMergeTargetId = it },
                        onDropMergeTarget = { target ->
                            hoveredMergeTargetId = null
                            if (target.isFolder) {
                                onMoveShortcutIntoHomeFolder(shortcut.id, target.targetId)
                            } else {
                                val targetShortcut = screenPage.homeShortcuts.firstOrNull { it.id == target.targetId }
                                if (targetShortcut != null) {
                                    onMergeShortcutsIntoHomeFolder(
                                        shortcut.id,
                                        target.targetId,
                                        targetShortcut.xFraction,
                                        targetShortcut.yFraction,
                                        null,
                                        false
                                    )
                                }
                            }
                        },
                        onEnterEditMode = onEnterEditMode,
                        onLaunch = { onLaunchApp(app) },
                        onTogglePinToDock = { onToggleDockFavorite(app) },
                        onOpenAppInfo = { onOpenAppInfo(app) },
                        onUninstallApp = { onUninstallApp(app) },
                        onRemove = { onRemoveHomeShortcut(shortcut.stableAppKey) },
                        onSavePosition = { xFrac, yFrac ->
                            onUpdateHomeShortcutPosition(shortcut.id, xFrac, yFrac)
                        },
                        siblingRects = siblingRects,
                        includeVerticalCenterSnap = true,
                        onSnapStateChange = { activeSnapState = it },
                        onDragStateChange = { active ->
                            draggingItemKeys = if (active) draggingItemKeys + itemKey else draggingItemKeys - itemKey
                        }
                    )
                }
            }
        }
        }

        if (pullDownAccumulatedPx > 6f) {
            val ratio = (pullDownAccumulatedPx / pullThresholdPx).coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .graphicsLayer { alpha = ratio }
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xD80A162C))
                    .border(1.dp, AmbientColors.AccentSky.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = AmbientColors.AccentSky,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = strings.pullDownNotificationsHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmbientColors.TextPrimary
                )
            }
        }
    }
}

@Composable
fun BoundAppWidgetHostContent(
    widgetConfig: BoundWidgetConfig,
    widgetHostManager: WidgetHostManager,
    isResizingNow: Boolean,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val strings = rememberAppStrings()
    val activeTheme = AmbientColors.activeTheme
    val activeThemeSpec = AmbientColors.currentSpec
    val widgetInfo = remember(widgetConfig.appWidgetId) {
        widgetHostManager.getAppWidgetInfo(widgetConfig.appWidgetId)
    }

    if (widgetInfo == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = strings.unavailableWidget,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmbientColors.TextMuted
                )
                TextButton(onClick = onRemove) {
                    Text(strings.removeButton, color = AmbientColors.AccentDanger)
                }
            }
        }
    } else {
        val innerCorner = RoundedCornerShape((widgetConfig.cornerRadiusDp - 3).coerceAtLeast(0).dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerCorner)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    val container = FrameLayout(viewContext)
                    val hostView = widgetHostManager.getOrCreateHostView(context, widgetConfig.appWidgetId)
                    if (hostView != null) {
                        (hostView.parent as? ViewGroup)?.removeView(hostView)
                        container.addView(
                            hostView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                        widgetHostManager.updateWidgetSize(hostView, widgetConfig.widthDp, widgetConfig.heightDp)
                        widgetHostManager.applyWidgetStyle(hostView, widgetConfig, activeThemeSpec)
                    }
                    container
                },
                update = { container ->
                    // Touch activeTheme so Compose triggers update when user switches EcosystemTheme
                    @Suppress("UNUSED_VARIABLE")
                    val themeTrigger = activeTheme
                    val hostView = widgetHostManager.getOrCreateHostView(context, widgetConfig.appWidgetId)
                    if (hostView != null) {
                        if (hostView.parent !== container) {
                            (hostView.parent as? ViewGroup)?.removeView(hostView)
                            container.removeAllViews()
                            container.addView(
                                hostView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                        if (!isResizingNow) {
                            widgetHostManager.updateWidgetSize(hostView, widgetConfig.widthDp, widgetConfig.heightDp)
                        }
                        widgetHostManager.applyWidgetStyle(hostView, widgetConfig, activeThemeSpec)
                    }
                }
            )
            // Subtle non-blocking theme harmonizer sheen so third-party widgets sit cohesively inside the theme frame
            if (widgetConfig.frameStyle != WidgetFrameStyle.BORDERLESS && activeThemeSpec.usesLiquidGlassSpecular) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    activeThemeSpec.specularRimTop.copy(alpha = 0.06f),
                                    Color.Transparent,
                                    activeThemeSpec.frameBottomColor.copy(alpha = 0.08f)
                                )
                            )
                        )
                )
            }
        }
    }
}

@Composable
fun ActiveWidgetStyleOverlay(
    styleTarget: WidgetStyleTarget?,
    uiState: DashboardUiState,
    widgetHostManager: WidgetHostManager,
    onUpdateWeatherWidget: (WeatherWidgetConfig) -> Unit,
    onUpdateWidget: (BoundWidgetConfig) -> Unit,
    onSelectEcosystemTheme: (EcosystemTheme) -> Unit = {},
    onApplyGlobalWidgetStyle: (WidgetThemeStyleSpec, Boolean) -> Unit = { _, _ -> },
    onResetAllWidgetStyles: (Boolean) -> Unit = {},
    onRestoreWidgetStylesSnapshot: (
        List<WeatherWidgetConfig>,
        List<BoundWidgetConfig>,
        DrawerWorkspaceConfig?
    ) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val activeTheme = uiState.settings.ecosystemTheme
    val themeWidgetSpec = activeTheme.dataPreset.widgetSpec.normalized()

    when (styleTarget) {
        null -> Unit
        WidgetStyleTarget.AllWidgets -> {
            EcosystemThemeStudioDialog(
                currentTheme = activeTheme,
                onSelectTheme = onSelectEcosystemTheme,
                onDismiss = onDismiss
            )
        }
        is WidgetStyleTarget.AndroidAppWidget -> {
            val current = uiState.boundWidgets.firstOrNull { it.appWidgetId == styleTarget.id }
            if (current == null) {
                EcosystemThemeStudioDialog(
                    currentTheme = activeTheme,
                    onSelectTheme = onSelectEcosystemTheme,
                    onDismiss = onDismiss
                )
            } else {
                WidgetConfigStyleSheet(
                    title = current.label.ifBlank { "Widget" },
                    activeTheme = activeTheme,
                    frameStyle = current.frameStyle,
                    contentTint = current.contentTint,
                    backgroundOpacity = current.backgroundOpacity,
                    cornerRadiusDp = current.cornerRadiusDp,
                    contentScale = current.contentScale,
                    stripInternalBackground = current.stripInternalBackground,
                    onChangeFrameStyle = { onUpdateWidget(current.copy(frameStyle = it)) },
                    onChangeContentTint = { onUpdateWidget(current.copy(contentTint = it)) },
                    onChangeOpacity = { onUpdateWidget(current.copy(backgroundOpacity = it.coerceIn(0f, 1f))) },
                    onChangeCornerRadius = { onUpdateWidget(current.copy(cornerRadiusDp = it.coerceIn(0, 44))) },
                    onChangeContentScale = { onUpdateWidget(current.copy(contentScale = it.coerceIn(0.75f, 1.35f))) },
                    onToggleStripBackground = { strip -> onUpdateWidget(current.copy(stripInternalBackground = strip)) },
                    onMatchCurrentTheme = {
                        onUpdateWidget(
                            current.copy(
                                frameStyle = themeWidgetSpec.frameStyle,
                                contentTint = themeWidgetSpec.contentTint,
                                stripInternalBackground = themeWidgetSpec.stripInternalBackground,
                                backgroundOpacity = themeWidgetSpec.backgroundOpacity,
                                cornerRadiusDp = themeWidgetSpec.cornerRadiusDp,
                                contentScale = themeWidgetSpec.contentScale
                            )
                        )
                    },
                    onSelectEcosystemTheme = onSelectEcosystemTheme,
                    onDismiss = onDismiss
                )
            }
        }
        is WidgetStyleTarget.BuiltInWeatherWidget -> {
            val current = uiState.weatherWidgets.firstOrNull { it.kind == styleTarget.kind }
                ?: styleTarget.kind.toDefaultConfig()
            WidgetConfigStyleSheet(
                title = current.kind.title(locale),
                activeTheme = activeTheme,
                frameStyle = current.frameStyle,
                contentTint = current.contentTint,
                backgroundOpacity = current.backgroundOpacity,
                cornerRadiusDp = current.cornerRadiusDp,
                contentScale = current.contentScale,
                calendarVisualStyle = if (current.kind == WeatherWidgetKind.CALENDAR) current.calendarVisualStyle else null,
                tapActionConfig = current,
                installedApps = uiState.launchableApps,
                onChangeFrameStyle = { onUpdateWeatherWidget(current.copy(frameStyle = it)) },
                onChangeContentTint = { onUpdateWeatherWidget(current.copy(contentTint = it)) },
                onChangeOpacity = { onUpdateWeatherWidget(current.copy(backgroundOpacity = it.coerceIn(0f, 1f))) },
                onChangeCornerRadius = { onUpdateWeatherWidget(current.copy(cornerRadiusDp = it.coerceIn(0, 44))) },
                onChangeContentScale = { onUpdateWeatherWidget(current.copy(contentScale = it.coerceIn(0.75f, 1.35f))) },
                onChangeCalendarVisualStyle = if (current.kind == WeatherWidgetKind.CALENDAR) {
                    { style -> onUpdateWeatherWidget(current.copy(calendarVisualStyle = style)) }
                } else {
                    null
                },
                onChangeTapAppKey = { appKey ->
                    onUpdateWeatherWidget(current.copy(tapAppKey = appKey))
                },
                onMatchCurrentTheme = {
                    onUpdateWeatherWidget(
                        current.copy(
                            frameStyle = themeWidgetSpec.frameStyle,
                            contentTint = themeWidgetSpec.contentTint,
                            backgroundOpacity = themeWidgetSpec.backgroundOpacity,
                            cornerRadiusDp = themeWidgetSpec.cornerRadiusDp,
                            contentScale = themeWidgetSpec.contentScale
                        )
                    )
                },
                onSelectEcosystemTheme = onSelectEcosystemTheme,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
fun FreeformInteractiveCard(
    stableKey: String,
    displayTitle: String,
    bounds: CardBoundsConfig,
    isEditMode: Boolean,
    isRaining: Boolean = false,
    rainIntensity: Float = 0f,
    containerWidthPx: Float,
    containerHeightPx: Float,
    maxScreenWidthDp: Int,
    maxScreenHeightDp: Int,
    onEnterEditMode: () -> Unit,
    onSaveGeometry: (xFrac: Float, yFrac: Float, widthDp: Int, heightDp: Int) -> Unit,
    onOpenStyleDialog: () -> Unit,
    onRemove: () -> Unit,
    enableQuickTopDragPill: Boolean = true,
    siblingRects: List<HomeLayoutRectDp> = emptyList(),
    isMatchedSizeHighlight: Boolean = false,
    snapGapDp: Float = 10f,
    includeVerticalCenterSnap: Boolean = false,
    autoScrollController: MobileCanvasDragAutoScroller? = null,
    onSnapStateChange: (ActiveHomeSnapState) -> Unit = {},
    onCardClick: (() -> Unit)? = null,
    canMoveToPrevPage: Boolean = false,
    onMoveToPageDelta: ((Int) -> Unit)? = null,
    externalDragManaged: Boolean = false,
    isExternallyDragged: Boolean = false,
    onDragStateChange: (Boolean) -> Unit = {},
    content: @Composable BoxScope.(isResizingNow: Boolean) -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val strings = rememberAppStrings()
    val currentBounds by rememberUpdatedState(bounds)
    val currentIsEditMode by rememberUpdatedState(isEditMode)
    val currentOnEnterEditMode by rememberUpdatedState(onEnterEditMode)
    val currentSaveGeometry by rememberUpdatedState(onSaveGeometry)
    val currentOnCardClick by rememberUpdatedState(onCardClick)
    val currentSiblings by rememberUpdatedState(siblingRects)
    val currentOnSnapChange by rememberUpdatedState(onSnapStateChange)
    val currentAutoScroller by rememberUpdatedState(autoScrollController)
    val currentOnDragStateChange by rememberUpdatedState(onDragStateChange)
    DisposableEffect(stableKey) {
        onDispose { currentOnDragStateChange(false) }
    }

    val minW = bounds.minWidthDp.coerceAtMost(maxScreenWidthDp.coerceAtLeast(64))
    val minH = bounds.minHeightDp.coerceAtMost(maxScreenHeightDp.coerceAtLeast(48))
    val maxAllowedWidthDp = minOf(
        bounds.maxWidthDp,
        maxScreenWidthDp.coerceAtLeast(minW)
    ).toFloat()
    val maxAllowedHeightDp = minOf(
        bounds.maxHeightDp,
        maxScreenHeightDp.coerceAtLeast(minH)
    ).toFloat()
    val containerWidthDp = with(density) { containerWidthPx.toDp().value }.coerceAtLeast(minW.toFloat())
    val containerHeightDp = with(density) { containerHeightPx.toDp().value }.coerceAtLeast(minH.toFloat())

    var isDragging by remember(stableKey) { mutableStateOf(false) }
    var isResizing by remember(stableKey) { mutableStateOf(false) }
    var isCardPressed by remember(stableKey) { mutableStateOf(false) }
    var activeSizeMatchLabel by remember(stableKey) { mutableStateOf<String?>(null) }
    var lastGuideSig by remember(stableKey) { mutableStateOf<Set<Pair<Boolean, Int>>>(emptySet()) }
    var dragStartPosY by remember(stableKey) { mutableFloatStateOf(0f) }
    var currentGrabLocalY by remember(stableKey) { mutableFloatStateOf(0f) }

    var liveWidthDp by remember(stableKey) {
        mutableFloatStateOf(bounds.widthDp.toFloat().coerceIn(minW.toFloat(), maxAllowedWidthDp))
    }
    var liveHeightDp by remember(stableKey) {
        mutableFloatStateOf(bounds.heightDp.toFloat().coerceIn(minH.toFloat(), maxAllowedHeightDp))
    }

    val liveWidthPx = with(density) { liveWidthDp.dp.toPx() }
    val liveHeightPx = with(density) { liveHeightDp.dp.toPx() }
    val maxTravelX = (containerWidthPx - liveWidthPx).coerceAtLeast(1f)
    val maxTravelY = (containerHeightPx - liveHeightPx).coerceAtLeast(1f)

    var posX by remember(stableKey) {
        mutableFloatStateOf(bounds.xFraction.coerceIn(0f, 1f) * maxTravelX)
    }
    var posY by remember(stableKey) {
        mutableFloatStateOf(bounds.yFraction.coerceIn(0f, 1f) * maxTravelY)
    }

    LaunchedEffect(
        bounds.xFraction,
        bounds.yFraction,
        bounds.widthDp,
        bounds.heightDp,
        maxTravelX,
        maxTravelY,
        isDragging,
        isResizing
    ) {
        if (!isDragging && !isResizing) {
            liveWidthDp = bounds.widthDp.toFloat().coerceIn(minW.toFloat(), maxAllowedWidthDp)
            liveHeightDp = bounds.heightDp.toFloat().coerceIn(minH.toFloat(), maxAllowedHeightDp)
            val targetMaxX = (containerWidthPx - with(density) { liveWidthDp.dp.toPx() }).coerceAtLeast(1f)
            val targetMaxY = (containerHeightPx - with(density) { liveHeightDp.dp.toPx() }).coerceAtLeast(1f)
            posX = bounds.xFraction.coerceIn(0f, 1f) * targetMaxX
            posY = bounds.yFraction.coerceIn(0f, 1f) * targetMaxY
        }
    }

    val clampedWidthDp = liveWidthDp.roundToInt().coerceIn(minW, maxAllowedWidthDp.roundToInt())
    val clampedHeightDp = liveHeightDp.roundToInt().coerceIn(minH, maxAllowedHeightDp.roundToInt())
    val clampedPosX = posX.coerceIn(0f, maxTravelX)
    val clampedPosY = posY.coerceIn(0f, maxTravelY)

    val activeScale by animateFloatAsState(
        targetValue = when {
            isDragging || isResizing -> 1.022f
            isCardPressed && !isEditMode -> FlagshipMotion.SURFACE_PRESS_SCALE
            else -> 1f
        },
        animationSpec = if (isCardPressed) {
            FlagshipMotion.pressSpring()
        } else {
            spring(
                dampingRatio = 0.82f,
                stiffness = 620f
            )
        },
        label = "widgetDragScale"
    )

    val isMatchEmphasized = activeSizeMatchLabel != null || isMatchedSizeHighlight
    val cornerShape = RoundedCornerShape(bounds.cornerRadiusDp.dp)
    val cardBackgroundBrush = frameBackgroundBrush(bounds.frameStyle, bounds.backgroundOpacity)
    val hasCardElevation = bounds.frameStyle != WidgetFrameStyle.BORDERLESS
    val cardBorderBrush = if (isMatchEmphasized) {
        SolidColor(AmbientColors.AccentWarm.copy(alpha = 0.85f))
    } else {
        frameBorderBrush(bounds.frameStyle, isEditMode || isDragging || isResizing)
    }
    val cardBorderWidth = when {
        isDragging || isResizing || isMatchEmphasized -> 1.4.dp
        isEditMode -> 1.15.dp
        bounds.frameStyle == WidgetFrameStyle.NEON_HUD -> 1.0.dp
        bounds.frameStyle == WidgetFrameStyle.BORDERLESS -> 0.dp
        else -> AmbientColors.currentSpec.borderStrokeDp.dp
    }

    val applyDragMove: (dx: Float, dy: Float, enableYSnap: Boolean) -> Unit = { dx, dy, enableYSnap ->
        val rawLeftDp = with(density) { (posX + dx).coerceIn(0f, maxTravelX).toDp().value }
        val rawTopDp = with(density) { (posY + dy).coerceIn(0f, maxTravelY).toDp().value }
        val snapped = snapWidgetMoveDp(
            rawLeftDp = rawLeftDp,
            rawTopDp = rawTopDp,
            widthDp = liveWidthDp,
            heightDp = liveHeightDp,
            containerWidthDp = containerWidthDp,
            containerHeightDp = containerHeightDp,
            siblings = currentSiblings,
            gapDp = snapGapDp,
            includeVerticalCenter = includeVerticalCenterSnap,
            enableYSnap = enableYSnap
        )
        posX = with(density) { snapped.leftDp.dp.toPx() }.coerceIn(0f, maxTravelX)
        posY = with(density) { snapped.topDp.dp.toPx() }.coerceIn(0f, maxTravelY)
        val guideSig = snapped.guides.map { it.isVertical to it.coordDp.roundToInt() }.toSet()
        if (guideSig.isNotEmpty() && guideSig != lastGuideSig) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        lastGuideSig = guideSig
        val landingRect = HomeLayoutRectDp(
            key = stableKey,
            leftDp = snapped.leftDp,
            topDp = snapped.topDp,
            widthDp = liveWidthDp,
            heightDp = liveHeightDp
        )
        currentOnSnapChange(
            ActiveHomeSnapState(
                guides = snapped.guides,
                activeCardKey = stableKey,
                landingPreview = ActiveWidgetLandingPreview(
                    leftDp = snapped.leftDp,
                    topDp = snapped.topDp,
                    widthDp = liveWidthDp,
                    heightDp = liveHeightDp,
                    cornerRadiusDp = currentBounds.cornerRadiusDp,
                    isSnapped = snapped.guides.isNotEmpty(),
                    hasOverlap = hasWidgetLandingOverlap(landingRect, currentSiblings)
                )
            )
        )
    }

    val applyResizeDelta: (deltaDpX: Float, deltaDpY: Float, resizeX: Boolean, resizeY: Boolean) -> Unit =
        { deltaDpX, deltaDpY, resizeX, resizeY ->
            val fixedLeftDp = with(density) { posX.coerceIn(0f, maxTravelX).toDp().value }
            val fixedTopDp = with(density) { posY.coerceIn(0f, maxTravelY).toDp().value }
            val snapped = snapWidgetResizeDp(
                fixedLeftDp = fixedLeftDp,
                fixedTopDp = fixedTopDp,
                rawWidthDp = liveWidthDp + deltaDpX,
                rawHeightDp = liveHeightDp + deltaDpY,
                minW = minW.toFloat(),
                maxW = maxAllowedWidthDp,
                minH = minH.toFloat(),
                maxH = maxAllowedHeightDp,
                containerWidthDp = containerWidthDp,
                siblings = currentSiblings,
                resizeX = resizeX,
                resizeY = resizeY,
                gapDp = snapGapDp
            )
            liveWidthDp = snapped.widthDp
            liveHeightDp = snapped.heightDp
            activeSizeMatchLabel = buildString {
                if (snapped.matchedWidthDp != null) append("=W")
                if (snapped.matchedHeightDp != null) {
                    if (isNotEmpty()) append(" ")
                    append("=H")
                }
            }.takeIf { it.isNotEmpty() }
            val guideSig = snapped.guides.map { it.isVertical to it.coordDp.roundToInt() }.toSet()
            if (guideSig.isNotEmpty() && guideSig != lastGuideSig) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            lastGuideSig = guideSig
            val resizeRect = HomeLayoutRectDp(
                key = stableKey,
                leftDp = fixedLeftDp,
                topDp = fixedTopDp,
                widthDp = snapped.widthDp,
                heightDp = snapped.heightDp
            )
            currentOnSnapChange(
                ActiveHomeSnapState(
                    guides = snapped.guides,
                    matchedWidthDp = snapped.matchedWidthDp,
                    matchedHeightDp = snapped.matchedHeightDp,
                    activeCardKey = stableKey,
                    landingPreview = ActiveWidgetLandingPreview(
                        leftDp = fixedLeftDp,
                        topDp = fixedTopDp,
                        widthDp = snapped.widthDp,
                        heightDp = snapped.heightDp,
                        cornerRadiusDp = currentBounds.cornerRadiusDp,
                        isSnapped = snapped.guides.isNotEmpty(),
                        hasOverlap = hasWidgetLandingOverlap(resizeRect, currentSiblings)
                    )
                )
            )
        }

    val commitMove: (cancelled: Boolean) -> Unit = { cancelled ->
        isDragging = false
        lastGuideSig = emptySet()
        currentAutoScroller?.endDrag(stableKey)
        currentOnSnapChange(ActiveHomeSnapState())
        val b = currentBounds
        if (cancelled) {
            posX = b.xFraction.coerceIn(0f, 1f) * maxTravelX
            posY = b.yFraction.coerceIn(0f, 1f) * maxTravelY
        } else {
            val savedW = liveWidthDp.roundToInt().coerceIn(minW, maxAllowedWidthDp.roundToInt())
            val savedH = liveHeightDp.roundToInt().coerceIn(minH, maxAllowedHeightDp.roundToInt())
            currentSaveGeometry(
                (posX.coerceIn(0f, maxTravelX) / maxTravelX).coerceIn(0f, 1f),
                (posY.coerceIn(0f, maxTravelY) / maxTravelY).coerceIn(0f, 1f),
                savedW,
                savedH
            )
        }
    }

    val handleDragStart: (startLocalY: Float) -> Unit = { startLocalY ->
        isDragging = true
        lastGuideSig = emptySet()
        dragStartPosY = posY
        currentGrabLocalY = startLocalY
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        currentAutoScroller?.startDrag(
            itemKey = stableKey,
            cardTopPx = posY,
            cardHeightPx = liveHeightPx,
            pointerLocalY = startLocalY,
            onScrolled = { consumedPx, speedDpPerSec ->
                applyDragMove(0f, consumedPx, speedDpPerSec < 40f)
                currentAutoScroller?.updateTelemetry(
                    cardTopPx = posY,
                    cardHeightPx = liveHeightPx,
                    pointerLocalY = currentGrabLocalY,
                    moveDeltaYPx = 0f
                )
            }
        )
    }

    val handleDragDelta: (dx: Float, dy: Float, grabLocalY: Float) -> Unit = { dx, dy, grabLocalY ->
        currentGrabLocalY = grabLocalY
        val scroller = currentAutoScroller
        applyDragMove(dx, dy, scroller == null || !scroller.suppressMagneticYSnap)
        scroller?.updateTelemetry(
            cardTopPx = posY,
            cardHeightPx = liveHeightPx,
            pointerLocalY = grabLocalY,
            moveDeltaYPx = dy
        )
    }

    val commitResizeGeometry: (finalW: Int, finalH: Int) -> Unit = { finalW, finalH ->
        isResizing = false
        activeSizeMatchLabel = null
        lastGuideSig = emptySet()
        currentOnSnapChange(ActiveHomeSnapState())
        val newMaxX = (containerWidthPx - with(density) { finalW.dp.toPx() }).coerceAtLeast(1f)
        val newMaxY = (containerHeightPx - with(density) { finalH.dp.toPx() }).coerceAtLeast(1f)
        val adjustedXFrac = (posX.coerceIn(0f, newMaxX) / newMaxX).coerceIn(0f, 1f)
        val adjustedYFrac = (posY.coerceIn(0f, newMaxY) / newMaxY).coerceIn(0f, 1f)
        currentSaveGeometry(adjustedXFrac, adjustedYFrac, finalW, finalH)
    }

    val cancelResizeGeometry: () -> Unit = {
        isResizing = false
        activeSizeMatchLabel = null
        lastGuideSig = emptySet()
        currentOnSnapChange(ActiveHomeSnapState())
        val b = currentBounds
        liveWidthDp = b.widthDp.toFloat().coerceIn(minW.toFloat(), maxAllowedWidthDp)
        liveHeightDp = b.heightDp.toFloat().coerceIn(minH.toFloat(), maxAllowedHeightDp)
    }
    val currentHandleDragStart by rememberUpdatedState(handleDragStart)
    val currentHandleDragDelta by rememberUpdatedState(handleDragDelta)
    val currentCommitMove by rememberUpdatedState(commitMove)
    val currentApplyResize by rememberUpdatedState(applyResizeDelta)
    val currentCommitResize by rememberUpdatedState(commitResizeGeometry)
    val currentCancelResize by rememberUpdatedState(cancelResizeGeometry)

    Box(
        modifier = Modifier
            .zIndex(if (isDragging || isResizing) 10f else if (isEditMode) 1f else 0f)
            .offset { IntOffset(clampedPosX.roundToInt(), clampedPosY.roundToInt()) }
            .width(clampedWidthDp.dp)
            .height(clampedHeightDp.dp)
            .graphicsLayer {
                scaleX = activeScale
                scaleY = activeScale
                alpha = if (isExternallyDragged) 0.22f else 1f
            }
            .then(
                if (externalDragManaged) {
                    Modifier.pointerInput(stableKey) {
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            if (currentIsEditMode) return@awaitEachGesture
                            val downPos = down.position
                            var movedTooFar = false
                            if (currentOnCardClick != null) isCardPressed = true
                            try {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        isCardPressed = false
                                        val finalEvent = awaitPointerEvent(PointerEventPass.Final)
                                        val finalChange = finalEvent.changes.firstOrNull { it.id == down.id }
                                        if (!movedTooFar && (finalChange == null || !finalChange.isConsumed)) {
                                            currentOnCardClick?.invoke()
                                        }
                                        break
                                    }
                                    if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > slop) {
                                        movedTooFar = true
                                        isCardPressed = false
                                        break
                                    }
                                }
                            } finally {
                                isCardPressed = false
                            }
                        }
                    }
                } else {
                    Modifier.pointerInput(stableKey) {
                        val slop = viewConfiguration.touchSlop
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            if (currentIsEditMode) return@awaitEachGesture
                            val downPos = down.position
                            var movedTooFar = false
                            var releasedCleanTap = false
                            var lastPos = downPos
                            if (currentOnCardClick != null) isCardPressed = true
                            try {
                                val timerResult = withTimeoutOrNull(360L) {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        lastPos = change.position
                                        if (!change.pressed) {
                                            isCardPressed = false
                                            val finalEvent = awaitPointerEvent(PointerEventPass.Final)
                                            val finalChange = finalEvent.changes.firstOrNull { it.id == down.id }
                                            releasedCleanTap = finalChange == null || !finalChange.isConsumed
                                            break
                                        }
                                        if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > slop) {
                                            movedTooFar = true
                                            isCardPressed = false
                                            break
                                        }
                                    }
                                    true
                                }
                                if (timerResult == null && !movedTooFar) {
                                    isCardPressed = false
                                    currentOnEnterEditMode()
                                    currentOnDragStateChange(true)
                                    val grabX = lastPos.x
                                    val grabY = lastPos.y
                                    currentHandleDragStart(grabY)
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            change?.consume()
                                            break
                                        }
                                        change.consume()
                                        currentHandleDragDelta(
                                            change.position.x - grabX,
                                            change.position.y - grabY,
                                            grabY
                                        )
                                    }
                                    currentCommitMove(false)
                                    currentOnDragStateChange(false)
                                } else if (releasedCleanTap && !movedTooFar) {
                                    currentOnCardClick?.invoke()
                                }
                            } finally {
                                isCardPressed = false
                            }
                        }
                    }
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (hasCardElevation) {
                        Modifier.shadow(
                            elevation = if (isDragging || isResizing) 12.dp else 4.dp,
                            shape = cornerShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.28f),
                            spotColor = Color.Black.copy(alpha = 0.36f)
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(cornerShape)
                .background(cardBackgroundBrush)
                .then(
                    if (cardBorderBrush != null && cardBorderWidth > 0.dp) {
                        Modifier.border(cardBorderWidth, cardBorderBrush, cornerShape)
                    } else {
                        Modifier
                    }
                )
                .weatherGlassRaindrops(
                    isRaining = isRaining && bounds.frameStyle != WidgetFrameStyle.BORDERLESS,
                    rainIntensity = rainIntensity,
                    cornerRadiusDp = bounds.cornerRadiusDp.toFloat(),
                    isAnimating = LocalLauncherEffectsActive.current
                )
        ) {
            content(isResizing)

            if (isEditMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (isDragging || isExternallyDragged) 0.06f else 0.12f))
                        .then(
                            if (externalDragManaged) {
                                Modifier
                            } else {
                                Modifier.widgetDragToMove(
                                    dragKey = stableKey,
                                    maxTravelX = maxTravelX,
                                    maxTravelY = maxTravelY,
                                    onStart = { startLocalY ->
                                        currentOnDragStateChange(true)
                                        currentHandleDragStart(startLocalY)
                                    },
                                    onMove = { dx, dy, grabLocalY -> currentHandleDragDelta(dx, dy, grabLocalY) },
                                    onFinish = { cancelled ->
                                        currentCommitMove(cancelled)
                                        currentOnDragStateChange(false)
                                    }
                                )
                            }
                        )
                )
            }
        }

        // Framed non-edit widgets get a whisper-subtle top pill to drag directly or enter edit mode
        if (!externalDragManaged && !isEditMode && enableQuickTopDragPill && bounds.frameStyle != WidgetFrameStyle.BORDERLESS) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 3.dp)
                    .width(56.dp)
                    .height(16.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onEnterEditMode
                    )
                    .widgetDragToMove(
                        dragKey = stableKey,
                        maxTravelX = maxTravelX,
                        maxTravelY = maxTravelY,
                        onStart = { startLocalY ->
                            currentOnDragStateChange(true)
                            currentHandleDragStart(startLocalY)
                        },
                        onMove = { dx, dy, grabLocalY -> currentHandleDragDelta(dx, dy, grabLocalY) },
                        onFinish = { cancelled ->
                            currentCommitMove(cancelled)
                            currentOnDragStateChange(false)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (isDragging) 0.72f else 0.16f))
                )
            }
        }

        if (isEditMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .height(30.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AmbientColors.DialogSurface.copy(alpha = 0.88f))
                    .border(0.75.dp, AmbientColors.GlassBorderStrong, RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (externalDragManaged) {
                                Modifier
                            } else {
                                Modifier.widgetDragToMove(
                                    dragKey = stableKey,
                                    maxTravelX = maxTravelX,
                                    maxTravelY = maxTravelY,
                                    onStart = { startLocalY ->
                                        currentOnDragStateChange(true)
                                        currentHandleDragStart(startLocalY)
                                    },
                                    onMove = { dx, dy, grabLocalY -> currentHandleDragDelta(dx, dy, grabLocalY) },
                                    onFinish = { cancelled ->
                                        currentCommitMove(cancelled)
                                        currentOnDragStateChange(false)
                                    }
                                )
                            }
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = strings.dragContentDesc,
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (clampedWidthDp >= 145) "$displayTitle • ${clampedWidthDp}×${clampedHeightDp}" else "${clampedWidthDp}×${clampedHeightDp}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmbientColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    activeSizeMatchLabel?.let { badge ->
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = AmbientColors.DeepNightNavy,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AmbientColors.AccentWarm)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onMoveToPageDelta != null) {
                        if (canMoveToPrevPage) {
                            IconButton(
                                onClick = { onMoveToPageDelta(-1) },
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(AmbientColors.AccentSky.copy(alpha = 0.22f))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = if (isPortuguese(currentComposeLocale())) "Página anterior" else "Previous page",
                                    tint = AmbientColors.AccentSky,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onMoveToPageDelta(1) },
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(AmbientColors.AccentSky.copy(alpha = 0.22f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = if (isPortuguese(currentComposeLocale())) "Próxima página" else "Next page",
                                tint = AmbientColors.AccentSky,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(AmbientColors.AccentDanger.copy(alpha = 0.24f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.removeWidgetContentDesc,
                            tint = AmbientColors.AccentDanger,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            // Right-Edge Horizontal Resize Pill
            if (clampedHeightDp >= 78) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(24.dp)
                        .height(if (clampedHeightDp >= 130) 44.dp else 28.dp)
                        .pointerInput(stableKey, maxAllowedWidthDp, maxAllowedHeightDp) {
                            var grabResizeX = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { startOffset ->
                                    grabResizeX = startOffset.x
                                    isResizing = true
                                    lastGuideSig = emptySet()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragEnd = {
                                    val finalW = liveWidthDp.roundToInt().coerceIn(minW, maxAllowedWidthDp.roundToInt())
                                    val finalH = liveHeightDp.roundToInt().coerceIn(minH, maxAllowedHeightDp.roundToInt())
                                    currentCommitResize(finalW, finalH)
                                },
                                onDragCancel = { currentCancelResize() }
                            ) { change, _ ->
                                change.consume()
                                val deltaDpX = with(density) { (change.position.x - grabResizeX).toDp().value }
                                currentApplyResize(deltaDpX, 0f, true, false)
                            }
                        },
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .padding(end = 3.dp)
                            .width(5.dp)
                            .height(if (clampedHeightDp >= 130) 26.dp else 16.dp)
                            .clip(CircleShape)
                            .background(AmbientColors.DialogSurface.copy(alpha = 0.88f))
                            .border(0.75.dp, AmbientColors.AccentSky.copy(alpha = 0.72f), CircleShape)
                    )
                }
            }

            // Bottom-Edge Vertical Resize Pill
            if (clampedWidthDp >= 104) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .width(if (clampedWidthDp >= 150) 48.dp else 30.dp)
                        .height(24.dp)
                        .pointerInput(stableKey, maxAllowedWidthDp, maxAllowedHeightDp) {
                            var grabResizeY = 0f
                            detectVerticalDragGestures(
                                onDragStart = { startOffset ->
                                    grabResizeY = startOffset.y
                                    isResizing = true
                                    lastGuideSig = emptySet()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragEnd = {
                                    val finalW = liveWidthDp.roundToInt().coerceIn(minW, maxAllowedWidthDp.roundToInt())
                                    val finalH = liveHeightDp.roundToInt().coerceIn(minH, maxAllowedHeightDp.roundToInt())
                                    currentCommitResize(finalW, finalH)
                                },
                                onDragCancel = { currentCancelResize() }
                            ) { change, _ ->
                                change.consume()
                                val deltaDpY = with(density) { (change.position.y - grabResizeY).toDp().value }
                                currentApplyResize(0f, deltaDpY, false, true)
                            }
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 3.dp)
                            .width(if (clampedWidthDp >= 150) 30.dp else 18.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(AmbientColors.DialogSurface.copy(alpha = 0.88f))
                            .border(0.75.dp, AmbientColors.AccentSky.copy(alpha = 0.72f), CircleShape)
                    )
                }
            }

            // Bottom-Right 2D Resize Handle
            val compactResizeHandle = clampedWidthDp < 120 || clampedHeightDp < 84
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(if (compactResizeHandle) 3.dp else 6.dp)
                    .size(if (compactResizeHandle) 24.dp else 32.dp)
                    .clip(CircleShape)
                    .background(AmbientColors.DialogSurface.copy(alpha = 0.90f))
                    .border(0.75.dp, AmbientColors.AccentSky.copy(alpha = 0.72f), CircleShape)
                    .pointerInput(stableKey, maxAllowedWidthDp, maxAllowedHeightDp) {
                        var grabResizeX = 0f
                        var grabResizeY = 0f
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                grabResizeX = startOffset.x
                                grabResizeY = startOffset.y
                                isResizing = true
                                lastGuideSig = emptySet()
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDragEnd = {
                                val finalW = liveWidthDp.roundToInt().coerceIn(minW, maxAllowedWidthDp.roundToInt())
                                val finalH = liveHeightDp.roundToInt().coerceIn(minH, maxAllowedHeightDp.roundToInt())
                                currentCommitResize(finalW, finalH)
                            },
                            onDragCancel = { currentCancelResize() }
                        ) { change, _ ->
                            change.consume()
                            val deltaDpX = with(density) { (change.position.x - grabResizeX).toDp().value }
                            val deltaDpY = with(density) { (change.position.y - grabResizeY).toDp().value }
                            currentApplyResize(deltaDpX, deltaDpY, true, true)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInFull,
                    contentDescription = strings.resizeWidgetContentDesc,
                    tint = AmbientColors.AccentSky,
                    modifier = Modifier.size(if (compactResizeHandle) 12.dp else 16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetStyleDialog(
    title: String,
    frameStyle: WidgetFrameStyle,
    contentTint: WidgetContentTint,
    backgroundOpacity: Float,
    cornerRadiusDp: Int,
    contentScale: Float,
    stripInternalBackground: Boolean,
    showStripBackgroundToggle: Boolean,
    miniVisualStyle: MiniWidgetVisualStyle? = null,
    onSelectMiniVisualStyle: ((MiniWidgetVisualStyle) -> Unit)? = null,
    statusBarVisualMode: StatusBarVisualMode? = null,
    onSelectStatusBarVisualMode: ((StatusBarVisualMode) -> Unit)? = null,
    calendarVisualStyle: CalendarVisualStyle? = null,
    onSelectCalendarVisualStyle: ((CalendarVisualStyle) -> Unit)? = null,
    isGlobalMode: Boolean = false,
    includeStudioWidgets: Boolean = true,
    onToggleIncludeStudioWidgets: ((Boolean) -> Unit)? = null,
    onSelectPreset: ((GlobalWidgetThemePreset) -> Unit)? = null,
    canRevert: Boolean = false,
    onRevert: (() -> Unit)? = null,
    onApplyToAll: (() -> Unit)? = null,
    onUpdateStyle: (
        frameStyle: WidgetFrameStyle,
        contentTint: WidgetContentTint,
        stripInternalBackground: Boolean,
        backgroundOpacity: Float,
        cornerRadiusDp: Int,
        contentScale: Float
    ) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    val currentSpec = remember(
        frameStyle,
        contentTint,
        stripInternalBackground,
        backgroundOpacity,
        cornerRadiusDp,
        contentScale
    ) {
        WidgetThemeStyleSpec(
            frameStyle = frameStyle,
            contentTint = contentTint,
            stripInternalBackground = stripInternalBackground,
            backgroundOpacity = backgroundOpacity,
            cornerRadiusDp = cornerRadiusDp,
            contentScale = contentScale
        )
    }

    Box(
        modifier = Modifier
            .zIndex(100f)
            .fillMaxSize()
            .background(Color(0xA8040814))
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
                .widthIn(max = 620.dp)
                .heightIn(max = 640.dp)
                .fillMaxWidth()
                .flagshipSheetSurface(RoundedCornerShape(28.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 22.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = AmbientColors.AccentWarm
                    )
                    Text(
                        text = if (isGlobalMode) strings.allWidgetsStyleTitle else strings.widgetStyleTitleFmt(title),
                        style = MaterialTheme.typography.titleMedium,
                        color = AmbientColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closeContentDesc,
                        tint = AmbientColors.TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (miniVisualStyle != null && onSelectMiniVisualStyle != null) {
                    Text(
                        text = if (isPortuguese(locale)) "Estilo Visual do Mini Widget" else "Mini Widget Visualization",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmbientColors.AccentWarm
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniWidgetVisualStyle.entries.forEach { option ->
                            FilterChip(
                                selected = miniVisualStyle == option,
                                onClick = { onSelectMiniVisualStyle(option) },
                                label = { Text(option.label(locale)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmbientColors.AccentWarm.copy(alpha = 0.28f),
                                    selectedLabelColor = AmbientColors.TextPrimary,
                                    labelColor = AmbientColors.TextSecondary
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = AmbientColors.GlassBorder)
                }

                if (statusBarVisualMode != null && onSelectStatusBarVisualMode != null) {
                    Text(
                        text = if (isPortuguese(locale)) "Estilo da Barra de Status" else "Status Bar Layout Preset",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmbientColors.AccentSky
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBarVisualMode.entries.forEach { mode ->
                            FilterChip(
                                selected = statusBarVisualMode == mode,
                                onClick = { onSelectStatusBarVisualMode(mode) },
                                label = { Text(mode.label(locale)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmbientColors.AccentSky.copy(alpha = 0.28f),
                                    selectedLabelColor = AmbientColors.TextPrimary,
                                    labelColor = AmbientColors.TextSecondary
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = AmbientColors.GlassBorder)
                }

                if (calendarVisualStyle != null && onSelectCalendarVisualStyle != null) {
                    Text(
                        text = if (isPortuguese(locale)) "Variação do Calendário" else "Calendar Layout Variation",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmbientColors.AccentSky
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalendarVisualStyle.entries.forEach { variation ->
                            FilterChip(
                                selected = calendarVisualStyle == variation,
                                onClick = { onSelectCalendarVisualStyle(variation) },
                                label = { Text(variation.label(locale)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmbientColors.AccentSky.copy(alpha = 0.28f),
                                    selectedLabelColor = AmbientColors.TextPrimary,
                                    labelColor = AmbientColors.TextSecondary
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = AmbientColors.GlassBorder)
                }

                if (isGlobalMode && onSelectPreset != null) {
                    Text(
                        text = strings.themePresetsLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = AmbientColors.AccentWarm
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlobalWidgetThemePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = WidgetGlobalStyleMapper.matchesPreset(currentSpec, preset),
                                onClick = { onSelectPreset(preset) },
                                label = { Text(preset.label(locale)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmbientColors.AccentWarm.copy(alpha = 0.28f),
                                    selectedLabelColor = AmbientColors.TextPrimary,
                                    labelColor = AmbientColors.TextSecondary
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = AmbientColors.GlassBorder)
                }

                Text(
                    text = strings.outerFrameLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = AmbientColors.AccentSky
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetFrameStyle.entries.forEach { style ->
                        FilterChip(
                            selected = frameStyle == style,
                            onClick = {
                                onUpdateStyle(
                                    style,
                                    contentTint,
                                    stripInternalBackground,
                                    backgroundOpacity,
                                    cornerRadiusDp,
                                    contentScale
                                )
                            },
                            label = { Text(style.label(locale)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmbientColors.AccentSky.copy(alpha = 0.25f),
                                selectedLabelColor = AmbientColors.TextPrimary,
                                labelColor = AmbientColors.TextSecondary
                            )
                        )
                    }
                }

                HorizontalDivider(color = AmbientColors.GlassBorder)

                Text(
                    text = strings.innerContentColorsLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = AmbientColors.AccentSky
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WidgetContentTint.entries.forEach { tint ->
                        FilterChip(
                            selected = contentTint == tint,
                            onClick = {
                                onUpdateStyle(
                                    frameStyle,
                                    tint,
                                    stripInternalBackground,
                                    backgroundOpacity,
                                    cornerRadiusDp,
                                    contentScale
                                )
                            },
                            label = { Text(tint.label(locale)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmbientColors.AccentWarm.copy(alpha = 0.28f),
                                selectedLabelColor = AmbientColors.TextPrimary,
                                labelColor = AmbientColors.TextSecondary
                            )
                        )
                    }
                }

                if (showStripBackgroundToggle) {
                    StyleSwitchRow(
                        title = strings.stripWidgetBgTitle,
                        subtitle = strings.stripWidgetBgSubtitle,
                        checked = stripInternalBackground,
                        onCheckedChange = { checked ->
                            onUpdateStyle(
                                frameStyle,
                                contentTint,
                                checked,
                                backgroundOpacity,
                                cornerRadiusDp,
                                contentScale
                            )
                        }
                    )
                }

                if (isGlobalMode && onToggleIncludeStudioWidgets != null) {
                    StyleSwitchRow(
                        title = strings.includeStudioWidgetsTitle,
                        subtitle = strings.includeStudioWidgetsSubtitle,
                        checked = includeStudioWidgets,
                        onCheckedChange = onToggleIncludeStudioWidgets
                    )
                }

                HorizontalDivider(color = AmbientColors.GlassBorder)

                StyleSliderRow(
                    label = strings.frameOpacityFmt((backgroundOpacity * 100).roundToInt()),
                    value = backgroundOpacity,
                    valueRange = 0f..1f,
                    onValueChange = {
                        onUpdateStyle(
                            frameStyle,
                            contentTint,
                            stripInternalBackground,
                            it,
                            cornerRadiusDp,
                            contentScale
                        )
                    }
                )

                StyleSliderRow(
                    label = strings.cornerRoundingFmt(cornerRadiusDp),
                    value = cornerRadiusDp.toFloat(),
                    valueRange = 0f..40f,
                    onValueChange = {
                        onUpdateStyle(
                            frameStyle,
                            contentTint,
                            stripInternalBackground,
                            backgroundOpacity,
                            it.roundToInt(),
                            contentScale
                        )
                    }
                )

                StyleSliderRow(
                    label = strings.contentScaleFmt((contentScale * 100).roundToInt()),
                    value = contentScale,
                    valueRange = 0.75f..1.35f,
                    onValueChange = {
                        onUpdateStyle(
                            frameStyle,
                            contentTint,
                            stripInternalBackground,
                            backgroundOpacity,
                            cornerRadiusDp,
                            it
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = AmbientColors.GlassBorder)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    TextButton(
                        onClick = onResetDefault,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(strings.resetDefaultButton, color = AmbientColors.TextSecondary)
                    }
                    if (onRevert != null && canRevert) {
                        TextButton(
                            onClick = onRevert,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(strings.revertChangesButton, color = AmbientColors.AccentWarm)
                        }
                    }
                    if (onApplyToAll != null) {
                        TextButton(
                            onClick = onApplyToAll,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(strings.applyToAllWidgetsButton, color = AmbientColors.AccentSky)
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmbientColors.AccentSky,
                        contentColor = AmbientColors.DeepNightNavy
                    ),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Text(strings.doneButton, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun StyleSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = AmbientColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = AmbientColors.TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AmbientColors.DeepNightNavy,
                checkedTrackColor = AmbientColors.AccentSky
            )
        )
    }
}

@Composable
private fun StyleSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = AmbientColors.TextSecondary
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = AmbientColors.AccentSky,
                activeTrackColor = AmbientColors.AccentSky,
                inactiveTrackColor = AmbientColors.GlassBorder
            )
        )
    }
}

@Composable
internal fun BoxScope.AdaptiveCardEditOverlay(
    title: String,
    onStyle: () -> Unit,
    onRemove: () -> Unit
) {
    val strings = rememberAppStrings()
    Row(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AmbientColors.DialogSurface.copy(alpha = 0.88f))
            .border(0.75.dp, AmbientColors.GlassBorderStrong, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = AmbientColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 6.dp)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            EditCircleActionButton(
                icon = Icons.Rounded.DeleteOutline,
                contentDescription = strings.removeWidgetContentDesc,
                tint = AmbientColors.AccentDanger,
                background = AmbientColors.AccentDanger.copy(alpha = 0.24f),
                onClick = onRemove
            )
        }
    }
}

@Composable
private fun EditCircleActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    tint: Color,
    background: Color,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(background)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
private fun HomeShortcutTile(
    app: LaunchableApp,
    isEditMode: Boolean,
    isMergeHighlight: Boolean = false,
    onLaunch: () -> Unit,
    onRemove: () -> Unit,
    canMoveToPrevPage: Boolean = false,
    onMoveToPageDelta: ((Int) -> Unit)? = null,
    enableSelfClick: Boolean = true,
    modifier: Modifier = Modifier
) {
    val strings = rememberAppStrings()
    val bitmap = rememberAppIconBitmap(app)
    val themeSpec = AmbientColors.currentSpec
    val pedestalShape = if (themeSpec.iconCornerRadiusDp >= 900) {
        CircleShape
    } else {
        RoundedCornerShape((themeSpec.iconCornerRadiusDp * 0.85f).coerceIn(6f, 18f).dp)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (enableSelfClick && !isEditMode) {
                    Modifier.tactileClickable(
                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                        showRipple = false,
                        onClick = onLaunch
                    )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(pedestalShape)
                    .background(
                        if (isMergeHighlight) AmbientColors.AccentSky.copy(alpha = 0.24f)
                        else themeSpec.glassCardBg
                    )
                    .border(
                        width = if (isMergeHighlight) 1.5.dp else themeSpec.borderStrokeDp.dp.coerceAtMost(0.85.dp),
                        brush = if (isMergeHighlight) SolidColor(AmbientColors.AccentSky.copy(alpha = 0.85f)) else SolidColor(themeSpec.glassBorder),
                        shape = pedestalShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                AppBitmapIcon(bitmap, app.label, 38)
            }
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        if (isEditMode) {
            if (onMoveToPageDelta != null) {
                if (canMoveToPrevPage) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 2.dp, bottom = 18.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xEE08152C))
                            .border(1.dp, AmbientColors.AccentSky, CircleShape)
                            .clickable { onMoveToPageDelta(-1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = if (isPortuguese(currentComposeLocale())) "Página anterior" else "Previous page",
                            tint = AmbientColors.AccentSky,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 2.dp, bottom = 18.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xEE08152C))
                        .border(1.dp, AmbientColors.AccentSky, CircleShape)
                        .clickable { onMoveToPageDelta(1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = if (isPortuguese(currentComposeLocale())) "Próxima página" else "Next page",
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 4.dp)
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(AmbientColors.AccentDanger)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.removeButton,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeFolderTile(
    folder: HomeAppFolder,
    appsByKey: Map<String, LaunchableApp>,
    isEditMode: Boolean,
    isMergeHighlight: Boolean = false,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    canMoveToPrevPage: Boolean = false,
    onMoveToPageDelta: ((Int) -> Unit)? = null,
    enableSelfClick: Boolean = true,
    modifier: Modifier = Modifier
) {
    val strings = rememberAppStrings()
    val accent = Color(folder.accentHex)
    val themeSpec = AmbientColors.currentSpec
    val folderShape = if (themeSpec.iconCornerRadiusDp >= 900) {
        CircleShape
    } else {
        RoundedCornerShape((themeSpec.iconCornerRadiusDp * 0.85f).coerceIn(6f, 18f).dp)
    }
    val previewApps = remember(folder.appKeys, appsByKey) {
        folder.appKeys.mapNotNull { appsByKey[it] }.take(4)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (enableSelfClick) {
                    Modifier.tactileClickable(
                        pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                        showRipple = false,
                        onClick = onOpen
                    )
                } else {
                    Modifier
                }
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(folderShape)
                    .background(
                        accent.copy(alpha = if (isMergeHighlight) 0.28f else 0.14f)
                    )
                    .border(
                        width = if (isMergeHighlight) 1.5.dp else 0.75.dp,
                        color = if (isMergeHighlight) AmbientColors.AccentSky.copy(alpha = 0.85f) else accent.copy(alpha = 0.34f),
                        shape = folderShape
                    )
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                if (previewApps.isEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = folder.name,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            previewApps.getOrNull(0)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, 16) }
                            previewApps.getOrNull(1)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, 16) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            previewApps.getOrNull(2)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, 16) }
                            previewApps.getOrNull(3)?.let { AppBitmapIcon(rememberAppIconBitmap(it), it.label, 16) }
                        }
                    }
                }
            }
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        if (isEditMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 4.dp)
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(Color(0xEE08152C))
                    .border(1.dp, accent, CircleShape)
                    .clickable(onClick = onOpen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(11.dp)
                )
            }
            if (onMoveToPageDelta != null) {
                if (canMoveToPrevPage) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 2.dp, bottom = 18.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(0xEE08152C))
                            .border(1.dp, AmbientColors.AccentSky, CircleShape)
                            .clickable { onMoveToPageDelta(-1) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = if (isPortuguese(currentComposeLocale())) "Página anterior" else "Previous page",
                            tint = AmbientColors.AccentSky,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 2.dp, bottom = 18.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xEE08152C))
                        .border(1.dp, AmbientColors.AccentSky, CircleShape)
                        .clickable { onMoveToPageDelta(1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = if (isPortuguese(currentComposeLocale())) "Próxima página" else "Next page",
                        tint = AmbientColors.AccentSky,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 4.dp)
                    .size(19.dp)
                    .clip(CircleShape)
                    .background(AmbientColors.AccentDanger)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.removeButton,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun FreeformHomeShortcutTile(
    shortcut: HomeAppShortcut,
    app: LaunchableApp,
    containerWidthPx: Float,
    containerHeightPx: Float,
    isEditMode: Boolean,
    isMergeHighlight: Boolean = false,
    isPinnedToDock: Boolean = false,
    mergeCandidates: List<HomeMergeCandidateDp> = emptyList(),
    onMergeHoverChange: (String?) -> Unit = {},
    onDropMergeTarget: (HomeMergeCandidateDp) -> Unit = {},
    onEnterEditMode: () -> Unit,
    onLaunch: () -> Unit,
    onTogglePinToDock: () -> Unit = {},
    onOpenAppInfo: () -> Unit = {},
    onUninstallApp: () -> Unit = {},
    onRemove: () -> Unit,
    canMoveToPrevPage: Boolean = false,
    onMoveToPageDelta: ((Int) -> Unit)? = null,
    onSavePosition: (Float, Float) -> Unit,
    initialXFraction: Float = shortcut.xFraction,
    initialYFraction: Float = shortcut.yFraction,
    siblingRects: List<HomeLayoutRectDp> = emptyList(),
    snapGapDp: Float = 10f,
    includeVerticalCenterSnap: Boolean = false,
    autoScrollController: MobileCanvasDragAutoScroller? = null,
    onSnapStateChange: (ActiveHomeSnapState) -> Unit = {},
    externalDragManaged: Boolean = false,
    isExternallyDragged: Boolean = false,
    isExternallyLifted: Boolean = false,
    onDragStateChange: (Boolean) -> Unit = {}
) {
    val strings = rememberAppStrings()
    val pt = isPortuguese(currentComposeLocale())
    var showShortcutMenu by remember(shortcut.id) { mutableStateOf(false) }

    FreeformHomeIconSlot(
        itemId = shortcut.id,
        containerWidthPx = containerWidthPx,
        containerHeightPx = containerHeightPx,
        isEditMode = isEditMode,
        onEnterEditMode = onEnterEditMode,
        onHoldReleasedWithoutDrag = { showShortcutMenu = true },
        onTap = { if (!isEditMode) onLaunch() },
        onSavePosition = onSavePosition,
        initialXFraction = initialXFraction,
        initialYFraction = initialYFraction,
        siblingRects = siblingRects,
        mergeCandidates = mergeCandidates,
        onMergeHoverChange = onMergeHoverChange,
        onDropMergeTarget = onDropMergeTarget,
        snapGapDp = snapGapDp,
        includeVerticalCenterSnap = includeVerticalCenterSnap,
        autoScrollController = autoScrollController,
        onSnapStateChange = onSnapStateChange,
        externalDragManaged = externalDragManaged,
        isExternallyDragged = isExternallyDragged,
        isExternallyLifted = isExternallyLifted,
        onDragStateChange = onDragStateChange
    ) {
        Box {
            HomeShortcutTile(
                app = app,
                isEditMode = isEditMode,
                isMergeHighlight = isMergeHighlight,
                onLaunch = onLaunch,
                onRemove = onRemove,
                canMoveToPrevPage = canMoveToPrevPage,
                onMoveToPageDelta = onMoveToPageDelta,
                enableSelfClick = false
            )

            DropdownMenu(
                expanded = showShortcutMenu,
                onDismissRequest = { showShortcutMenu = false },
                containerColor = AmbientColors.DialogSurface
            ) {
                if (app.canUninstall) {
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                tint = AmbientColors.AccentDanger
                            )
                        },
                        text = {
                            Text(
                                text = strings.uninstallAppAction,
                                color = AmbientColors.AccentDanger,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                            )
                        },
                        onClick = {
                            showShortcutMenu = false
                            onUninstallApp()
                        }
                    )
                }
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = AmbientColors.TextSecondary
                        )
                    },
                    text = {
                        Text(strings.removeFromHomeShortcutAction, color = AmbientColors.TextPrimary)
                    },
                    onClick = {
                        showShortcutMenu = false
                        onRemove()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (isPinnedToDock) AmbientColors.AccentWarm else AmbientColors.AccentSky
                        )
                    },
                    text = {
                        Text(
                            text = if (isPinnedToDock) strings.unpinFromDockAction else strings.pinToDockAction,
                            color = AmbientColors.TextPrimary
                        )
                    },
                    onClick = {
                        showShortcutMenu = false
                        onTogglePinToDock()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = AmbientColors.AccentSky
                        )
                    },
                    text = {
                        Text(strings.editLayoutAction, color = AmbientColors.TextPrimary)
                    },
                    onClick = {
                        showShortcutMenu = false
                        onEnterEditMode()
                    }
                )
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = AmbientColors.TextSecondary
                        )
                    },
                    text = {
                        Text(
                            text = if (pt) "Info do App" else "App Info",
                            color = AmbientColors.TextPrimary
                        )
                    },
                    onClick = {
                        showShortcutMenu = false
                        onOpenAppInfo()
                    }
                )
            }
        }
    }
}

@Composable
private fun FreeformHomeFolderTile(
    folder: HomeAppFolder,
    appsByKey: Map<String, LaunchableApp>,
    containerWidthPx: Float,
    containerHeightPx: Float,
    isEditMode: Boolean,
    isMergeHighlight: Boolean = false,
    onEnterEditMode: () -> Unit,
    onOpenFolder: () -> Unit,
    onRemove: () -> Unit,
    canMoveToPrevPage: Boolean = false,
    onMoveToPageDelta: ((Int) -> Unit)? = null,
    onSavePosition: (Float, Float) -> Unit,
    initialXFraction: Float = folder.xFraction,
    initialYFraction: Float = folder.yFraction,
    siblingRects: List<HomeLayoutRectDp> = emptyList(),
    snapGapDp: Float = 10f,
    includeVerticalCenterSnap: Boolean = false,
    autoScrollController: MobileCanvasDragAutoScroller? = null,
    onSnapStateChange: (ActiveHomeSnapState) -> Unit = {},
    externalDragManaged: Boolean = false,
    isExternallyDragged: Boolean = false,
    isExternallyLifted: Boolean = false,
    onDragStateChange: (Boolean) -> Unit = {}
) {
    FreeformHomeIconSlot(
        itemId = folder.id,
        containerWidthPx = containerWidthPx,
        containerHeightPx = containerHeightPx,
        isEditMode = isEditMode,
        onEnterEditMode = onEnterEditMode,
        onTap = onOpenFolder,
        onSavePosition = onSavePosition,
        initialXFraction = initialXFraction,
        initialYFraction = initialYFraction,
        siblingRects = siblingRects,
        mergeCandidates = emptyList(),
        onMergeHoverChange = {},
        onDropMergeTarget = {},
        snapGapDp = snapGapDp,
        includeVerticalCenterSnap = includeVerticalCenterSnap,
        autoScrollController = autoScrollController,
        onSnapStateChange = onSnapStateChange,
        externalDragManaged = externalDragManaged,
        isExternallyDragged = isExternallyDragged,
        isExternallyLifted = isExternallyLifted,
        onDragStateChange = onDragStateChange
    ) {
        HomeFolderTile(
            folder = folder,
            appsByKey = appsByKey,
            isEditMode = isEditMode,
            isMergeHighlight = isMergeHighlight,
            onOpen = onOpenFolder,
            onRemove = onRemove,
            canMoveToPrevPage = canMoveToPrevPage,
            onMoveToPageDelta = onMoveToPageDelta,
            enableSelfClick = false
        )
    }
}

@Composable
private fun FreeformHomeIconSlot(
    itemId: String,
    containerWidthPx: Float,
    containerHeightPx: Float,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onHoldReleasedWithoutDrag: (() -> Unit)? = null,
    onTap: () -> Unit,
    onSavePosition: (Float, Float) -> Unit,
    initialXFraction: Float,
    initialYFraction: Float,
    siblingRects: List<HomeLayoutRectDp>,
    mergeCandidates: List<HomeMergeCandidateDp>,
    onMergeHoverChange: (String?) -> Unit,
    onDropMergeTarget: (HomeMergeCandidateDp) -> Unit,
    snapGapDp: Float,
    includeVerticalCenterSnap: Boolean,
    autoScrollController: MobileCanvasDragAutoScroller?,
    onSnapStateChange: (ActiveHomeSnapState) -> Unit,
    externalDragManaged: Boolean = false,
    isExternallyDragged: Boolean = false,
    isExternallyLifted: Boolean = false,
    onDragStateChange: (Boolean) -> Unit = {},
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val tileWidthDp = 78.dp
    val tileHeightDp = 80.dp
    val widthPx = with(density) { tileWidthDp.toPx() }
    val heightPx = with(density) { tileHeightDp.toPx() }
    val maxX = (containerWidthPx - widthPx).coerceAtLeast(1f)
    val maxY = (containerHeightPx - heightPx).coerceAtLeast(1f)
    val containerWidthDp = with(density) { containerWidthPx.toDp().value }.coerceAtLeast(78f)
    val containerHeightDp = with(density) { containerHeightPx.toDp().value }.coerceAtLeast(80f)

    var isDragging by remember(itemId) { mutableStateOf(false) }
    var isPressed by remember(itemId) { mutableStateOf(false) }
    var posX by remember(itemId) { mutableFloatStateOf(initialXFraction.coerceIn(0f, 1f) * maxX) }
    var posY by remember(itemId) { mutableFloatStateOf(initialYFraction.coerceIn(0f, 1f) * maxY) }
    var lastGuideSig by remember(itemId) { mutableStateOf<Set<Pair<Boolean, Int>>>(emptySet()) }
    var activeMergeTarget by remember(itemId) { mutableStateOf<HomeMergeCandidateDp?>(null) }
    var currentGrabLocalY by remember(itemId) { mutableFloatStateOf(0f) }

    val latestIsEditMode by rememberUpdatedState(isEditMode)
    val latestOnEnterEditMode by rememberUpdatedState(onEnterEditMode)
    val latestOnHoldReleasedWithoutDrag by rememberUpdatedState(onHoldReleasedWithoutDrag)
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnDragStateChange by rememberUpdatedState(onDragStateChange)
    val latestSave by rememberUpdatedState(onSavePosition)
    val latestSiblings by rememberUpdatedState(siblingRects)
    val latestMergeCandidates by rememberUpdatedState(mergeCandidates)
    val latestOnMergeHover by rememberUpdatedState(onMergeHoverChange)
    val latestOnDropMerge by rememberUpdatedState(onDropMergeTarget)
    val latestOnSnapChange by rememberUpdatedState(onSnapStateChange)
    val latestAutoScroller by rememberUpdatedState(autoScrollController)
    val latestMaxX by rememberUpdatedState(maxX)
    val latestMaxY by rememberUpdatedState(maxY)
    val latestInitXFrac by rememberUpdatedState(initialXFraction)
    val latestInitYFrac by rememberUpdatedState(initialYFraction)

    DisposableEffect(itemId) {
        onDispose { latestOnDragStateChange(false) }
    }

    val iconScale by animateFloatAsState(
        targetValue = when {
            isDragging || isExternallyLifted -> 1.12f
            isPressed && !isEditMode -> FlagshipMotion.ICON_PRESS_SCALE
            else -> 1f
        },
        animationSpec = if (isPressed) {
            FlagshipMotion.pressSpring()
        } else {
            spring(
                dampingRatio = 0.80f,
                stiffness = 680f
            )
        },
        label = "homeIconLiftScale"
    )

    LaunchedEffect(initialXFraction, initialYFraction, maxX, maxY, isDragging) {
        if (!isDragging) {
            posX = initialXFraction.coerceIn(0f, 1f) * maxX
            posY = initialYFraction.coerceIn(0f, 1f) * maxY
        }
    }

    val applyIconMove: (dx: Float, dy: Float, enableYSnap: Boolean) -> Unit = { dx, dy, enableYSnap ->
        val rawLeftDp = with(density) { (posX + dx).coerceIn(0f, latestMaxX).toDp().value }
        val rawTopDp = with(density) { (posY + dy).coerceIn(0f, latestMaxY).toDp().value }
        val mergeTarget = if (latestMergeCandidates.isNotEmpty()) {
            findHomeFolderMergeTarget(
                draggedCenterXDp = rawLeftDp + 39f,
                draggedCenterYDp = rawTopDp + 40f,
                candidates = latestMergeCandidates
            )
        } else null

        if (mergeTarget != null) {
            posX = with(density) { rawLeftDp.dp.toPx() }.coerceIn(0f, latestMaxX)
            posY = with(density) { rawTopDp.dp.toPx() }.coerceIn(0f, latestMaxY)
            if (activeMergeTarget?.targetId != mergeTarget.targetId) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            activeMergeTarget = mergeTarget
            latestOnMergeHover(mergeTarget.targetId)
            latestOnSnapChange(ActiveHomeSnapState())
        } else {
            if (activeMergeTarget != null) {
                activeMergeTarget = null
                latestOnMergeHover(null)
            }
            val snapped = snapWidgetMoveDp(
                rawLeftDp = rawLeftDp,
                rawTopDp = rawTopDp,
                widthDp = 78f,
                heightDp = 80f,
                containerWidthDp = containerWidthDp,
                containerHeightDp = containerHeightDp,
                siblings = latestSiblings,
                gapDp = snapGapDp,
                includeVerticalCenter = includeVerticalCenterSnap,
                enableYSnap = enableYSnap
            )
            posX = with(density) { snapped.leftDp.dp.toPx() }.coerceIn(0f, latestMaxX)
            posY = with(density) { snapped.topDp.dp.toPx() }.coerceIn(0f, latestMaxY)
            val guideSig = snapped.guides.map { it.isVertical to it.coordDp.roundToInt() }.toSet()
            if (guideSig.isNotEmpty() && guideSig != lastGuideSig) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            lastGuideSig = guideSig
            latestOnSnapChange(
                ActiveHomeSnapState(
                    guides = snapped.guides,
                    activeCardKey = itemId
                )
            )
        }
    }

    val beginSlotDrag: (Float) -> Unit = { startLocalY ->
        isDragging = true
        lastGuideSig = emptySet()
        activeMergeTarget = null
        latestOnMergeHover(null)
        currentGrabLocalY = startLocalY
        latestOnDragStateChange(true)
        latestAutoScroller?.startDrag(
            itemKey = itemId,
            cardTopPx = posY,
            cardHeightPx = heightPx,
            pointerLocalY = startLocalY,
            onScrolled = { consumedPx, speedDpPerSec ->
                applyIconMove(0f, consumedPx, speedDpPerSec < 40f)
                latestAutoScroller?.updateTelemetry(
                    cardTopPx = posY,
                    cardHeightPx = heightPx,
                    pointerLocalY = currentGrabLocalY,
                    moveDeltaYPx = 0f
                )
            }
        )
    }

    val finishSlotDrag: (cancelled: Boolean, restoreOnly: Boolean) -> Unit = { cancelled, restoreOnly ->
        isDragging = false
        lastGuideSig = emptySet()
        val dropTarget = activeMergeTarget
        activeMergeTarget = null
        latestOnMergeHover(null)
        latestAutoScroller?.endDrag(itemId)
        latestOnSnapChange(ActiveHomeSnapState())
        latestOnDragStateChange(false)
        if (!cancelled && !restoreOnly) {
            if (dropTarget != null) {
                latestOnDropMerge(dropTarget)
            } else {
                latestSave(
                    (posX / latestMaxX).coerceIn(0f, 1f),
                    (posY / latestMaxY).coerceIn(0f, 1f)
                )
            }
        } else {
            posX = latestInitXFrac.coerceIn(0f, 1f) * latestMaxX
            posY = latestInitYFrac.coerceIn(0f, 1f) * latestMaxY
        }
    }

    val latestBeginSlotDrag by rememberUpdatedState(beginSlotDrag)
    val latestFinishSlotDrag by rememberUpdatedState(finishSlotDrag)
    val latestApplyIconMove by rememberUpdatedState(applyIconMove)

    Box(
        modifier = Modifier
            .zIndex(if (isDragging || isExternallyLifted) 14f else 2f)
            .offset { IntOffset(posX.coerceIn(0f, maxX).roundToInt(), posY.coerceIn(0f, maxY).roundToInt()) }
            .width(tileWidthDp)
            .height(tileHeightDp)
            .graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
                alpha = if (isExternallyDragged) 0f else 1f
            }
            .then(
                if (externalDragManaged) {
                    Modifier
                } else {
                    Modifier.pointerInput(itemId) {
                        val slop = viewConfiguration.touchSlop
                        val dragOutSlop = with(density) { 10.dp.toPx() }
                        awaitEachGesture {
                            if (!latestIsEditMode) {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                val downPos = down.position
                                var lastPos = downPos
                                var movedTooFar = false
                                var releasedCleanTap = false
                                isPressed = true
                                try {
                                    val timerResult = withTimeoutOrNull(320L) {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                            lastPos = change.position
                                            if (!change.pressed) {
                                                isPressed = false
                                                val finalEvent = awaitPointerEvent(PointerEventPass.Final)
                                                val finalChange = finalEvent.changes.firstOrNull { it.id == down.id }
                                                releasedCleanTap = finalChange == null || !finalChange.isConsumed
                                                break
                                            }
                                            if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > slop) {
                                                movedTooFar = true
                                                isPressed = false
                                                break
                                            }
                                        }
                                        true
                                    }
                                    if (timerResult == null && !movedTooFar) {
                                        isPressed = false
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        latestOnEnterEditMode()
                                        val grabX = lastPos.x
                                        val grabY = lastPos.y
                                        var totalMovedPx = 0f
                                        latestBeginSlotDrag(grabY)
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null || !change.pressed) {
                                                change?.consume()
                                                break
                                            }
                                            change.consume()
                                            val stepDx = change.position.x - grabX
                                            val stepDy = change.position.y - grabY
                                            totalMovedPx += hypot(stepDx, stepDy)
                                            if (totalMovedPx >= dragOutSlop) {
                                                currentGrabLocalY = grabY
                                                val scroller = latestAutoScroller
                                                latestApplyIconMove(stepDx, stepDy, scroller == null || !scroller.suppressMagneticYSnap)
                                                scroller?.updateTelemetry(
                                                    cardTopPx = posY,
                                                    cardHeightPx = heightPx,
                                                    pointerLocalY = grabY,
                                                    moveDeltaYPx = stepDy
                                                )
                                            }
                                        }
                                        val openedMenuInstead = totalMovedPx < dragOutSlop &&
                                            latestOnHoldReleasedWithoutDrag != null
                                        latestFinishSlotDrag(false, openedMenuInstead)
                                        if (openedMenuInstead) {
                                            latestOnHoldReleasedWithoutDrag?.invoke()
                                        }
                                    } else if (releasedCleanTap && !movedTooFar) {
                                        latestOnTap()
                                    }
                                } finally {
                                    isPressed = false
                                }
                            } else {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                                val downPos = down.position
                                var grabX = downPos.x
                                var grabY = downPos.y
                                var startedDrag = false
                                var cancelled = false
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!startedDrag) {
                                        if (change.isConsumed) {
                                            break
                                        }
                                        if (!change.pressed) {
                                            latestOnTap()
                                            break
                                        }
                                        if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > slop) {
                                            startedDrag = true
                                            grabX = change.position.x
                                            grabY = change.position.y
                                            change.consume()
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            latestBeginSlotDrag(grabY)
                                        }
                                    } else {
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        if (change.isConsumed) {
                                            cancelled = true
                                            break
                                        }
                                        change.consume()
                                        val dx = change.position.x - grabX
                                        val dy = change.position.y - grabY
                                        currentGrabLocalY = grabY
                                        val scroller = latestAutoScroller
                                        latestApplyIconMove(dx, dy, scroller == null || !scroller.suppressMagneticYSnap)
                                        scroller?.updateTelemetry(
                                            cardTopPx = posY,
                                            cardHeightPx = heightPx,
                                            pointerLocalY = grabY,
                                            moveDeltaYPx = dy
                                        )
                                    }
                                }
                                if (startedDrag) {
                                    latestFinishSlotDrag(cancelled, false)
                                }
                            }
                        }
                    }
                }
            )
    ) {
        content()
    }
}

internal fun frameBackgroundColor(style: WidgetFrameStyle, opacity: Float): Color {
    val safeOpacity = opacity.coerceIn(0f, 1f)
    val spec = AmbientColors.currentSpec
    return when (style) {
        WidgetFrameStyle.GLASS_DARK -> spec.frameBottomColor.copy(
            alpha = (safeOpacity * 0.58f + 0.34f).coerceIn(0.34f, 0.94f)
        )
        WidgetFrameStyle.GLASS_LIGHT -> spec.frameTopColor.copy(
            alpha = (safeOpacity * 0.54f + 0.34f).coerceIn(0.34f, 0.88f)
        )
        WidgetFrameStyle.BORDERLESS -> Color.Transparent
        WidgetFrameStyle.NEON_HUD -> spec.frameBottomColor.copy(
            alpha = (safeOpacity * 0.56f + 0.38f).coerceIn(0.38f, 0.95f)
        )
        WidgetFrameStyle.MIDNIGHT_SOLID -> spec.frameBottomColor.copy(
            alpha = safeOpacity.coerceAtLeast(0.86f)
        )
    }
}

internal fun frameBackgroundBrush(style: WidgetFrameStyle, opacity: Float): Brush {
    val safeOpacity = opacity.coerceIn(0f, 1f)
    val spec = AmbientColors.currentSpec
    return when (style) {
        WidgetFrameStyle.GLASS_DARK -> {
            val baseAlpha = (safeOpacity * 0.58f + 0.34f).coerceIn(0.34f, 0.94f)
            Brush.verticalGradient(
                colors = listOf(
                    spec.frameTopColor.copy(alpha = (baseAlpha * 0.94f).coerceIn(0.30f, 0.92f)),
                    spec.frameBottomColor.copy(alpha = (baseAlpha * 1.06f).coerceIn(0.38f, 0.96f))
                )
            )
        }
        WidgetFrameStyle.GLASS_LIGHT -> {
            val baseAlpha = (safeOpacity * 0.54f + 0.34f).coerceIn(0.34f, 0.88f)
            Brush.verticalGradient(
                colors = listOf(
                    spec.frameTopColor.copy(alpha = (baseAlpha * 0.96f).coerceIn(0.32f, 0.86f)),
                    spec.frameBottomColor.copy(alpha = (baseAlpha * 1.06f).coerceIn(0.38f, 0.92f))
                )
            )
        }
        WidgetFrameStyle.BORDERLESS -> SolidColor(Color.Transparent)
        WidgetFrameStyle.NEON_HUD -> {
            val baseAlpha = (safeOpacity * 0.56f + 0.38f).coerceIn(0.38f, 0.95f)
            Brush.verticalGradient(
                colors = listOf(
                    spec.frameTopColor.copy(alpha = baseAlpha),
                    spec.frameBottomColor.copy(alpha = (baseAlpha + 0.06f).coerceAtMost(0.96f))
                )
            )
        }
        WidgetFrameStyle.MIDNIGHT_SOLID -> Brush.verticalGradient(
            colors = listOf(
                spec.frameTopColor.copy(alpha = safeOpacity.coerceAtLeast(0.86f)),
                spec.frameBottomColor.copy(alpha = safeOpacity.coerceAtLeast(0.90f))
            )
        )
    }
}

internal fun frameBorderBrush(style: WidgetFrameStyle, isEditMode: Boolean): Brush? {
    val spec = AmbientColors.currentSpec
    if (isEditMode) {
        return SolidColor(spec.accentPrimary.copy(alpha = 0.72f))
    }
    return when (style) {
        WidgetFrameStyle.GLASS_DARK -> spec.specularBorderBrush
        WidgetFrameStyle.GLASS_LIGHT -> Brush.linearGradient(
            listOf(spec.specularRimTop, spec.specularRimBottom)
        )
        WidgetFrameStyle.BORDERLESS -> null
        WidgetFrameStyle.NEON_HUD -> Brush.linearGradient(
            listOf(spec.accentPrimary.copy(alpha = 0.72f), spec.accentSecondary.copy(alpha = 0.48f))
        )
        WidgetFrameStyle.MIDNIGHT_SOLID -> SolidColor(spec.glassBorder)
    }
}

@Composable
internal fun Modifier.widgetTapOrLongPress(
    key: Any,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onTap: (() -> Unit)?
): Modifier {
    val haptic = LocalHapticFeedback.current
    val currentOnEnterEditMode by rememberUpdatedState(onEnterEditMode)
    val currentOnTap by rememberUpdatedState(onTap)
    return pointerInput(key, isEditMode) {
        if (!isEditMode) {
            val slop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val downPos = down.position
                var movedTooFar = false
                var releasedCleanTap = false
                val timerResult = withTimeoutOrNull(450L) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            val finalEvent = awaitPointerEvent(PointerEventPass.Final)
                            val finalChange = finalEvent.changes.firstOrNull { it.id == down.id }
                            releasedCleanTap = finalChange == null || !finalChange.isConsumed
                            break
                        }
                        if (hypot(change.position.x - downPos.x, change.position.y - downPos.y) > slop) {
                            movedTooFar = true
                            break
                        }
                    }
                    true
                }
                if (timerResult == null && !movedTooFar) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    currentOnEnterEditMode()
                } else if (releasedCleanTap && !movedTooFar) {
                    currentOnTap?.invoke()
                }
            }
        }
    }
}

@Composable
private fun Modifier.widgetDragToMove(
    dragKey: Any,
    maxTravelX: Float,
    maxTravelY: Float,
    onStart: (grabLocalY: Float) -> Unit,
    onMove: (deltaX: Float, deltaY: Float, grabLocalY: Float) -> Unit,
    onFinish: (cancelled: Boolean) -> Unit
): Modifier {
    val currentOnStart by rememberUpdatedState(onStart)
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnFinish by rememberUpdatedState(onFinish)

    return pointerInput(dragKey) {
        var grabOffsetX = 0f
        var grabOffsetY = 0f
        detectDragGestures(
            onDragStart = { startOffset ->
                grabOffsetX = startOffset.x
                grabOffsetY = startOffset.y
                currentOnStart(grabOffsetY)
            },
            onDragEnd = { currentOnFinish(false) },
            onDragCancel = { currentOnFinish(true) }
        ) { change, _ ->
            change.consume()
            currentOnMove(change.position.x - grabOffsetX, change.position.y - grabOffsetY, grabOffsetY)
        }
    }
}
