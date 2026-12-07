package com.ambient.weatherlauncher.ui.widgets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.ViewCompat
import com.ambient.weatherlauncher.data.model.CalendarEventItem
import com.ambient.weatherlauncher.data.model.DashboardNotification
import com.ambient.weatherlauncher.data.model.LiveActivityItem
import com.ambient.weatherlauncher.data.model.LiveActivityKind
import com.ambient.weatherlauncher.data.model.LiveMediaSessionState
import com.ambient.weatherlauncher.data.model.StatusBarConfig
import com.ambient.weatherlauncher.data.model.StatusBarVisualMode
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WidgetFrameStyle
import com.ambient.weatherlauncher.data.model.extractLiveActivities
import com.ambient.weatherlauncher.data.model.formatMediaTimeMs
import com.ambient.weatherlauncher.service.DashboardNotificationListener
import com.ambient.weatherlauncher.ui.canvas.WeatherConditionIcon
import com.ambient.weatherlauncher.ui.theme.LocalLauncherEffectsActive
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.flagshipSheetSurface
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import com.ambient.weatherlauncher.ui.theme.tactilePressScale
import com.ambient.weatherlauncher.viewmodel.DashboardUiState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ambient.weatherlauncher.viewmodel.DeviceTelemetryReader
import com.ambient.weatherlauncher.viewmodel.rememberLifecycleDeviceTelemetry
import com.ambient.weatherlauncher.viewmodel.DeviceTelemetrySnapshot
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

internal enum class StatusBarCutoutMode {
    NO_TOP_CUTOUT,
    CENTER_NOTCH_SPLIT_EARS,
    SIDE_OFFSET_BAND,
    BELOW_WIDE_NOTCH
}

internal data class StatusBarCutoutRectDp(
    val leftDp: Float,
    val topDp: Float,
    val rightDp: Float,
    val bottomDp: Float
)

internal data class StatusBarNotchGeometry(
    val mode: StatusBarCutoutMode,
    val topOffsetDp: Float,
    val barHeightDp: Float,
    val startPaddingDp: Float,
    val endPaddingDp: Float,
    val leftEarWidthDp: Float = 0f,
    val centerGapDp: Float = 0f,
    val rightEarWidthDp: Float = 0f
) {
    val totalConsumedTopDp: Float get() = topOffsetDp + barHeightDp
}

internal fun resolveNotchAwareStatusBarGeometry(
    screenWidthDp: Float,
    safeInsetTopDp: Float,
    safeInsetLeftDp: Float,
    safeInsetRightDp: Float,
    topCutoutRectsDp: List<StatusBarCutoutRectDp>
): StatusBarNotchGeometry {
    val safeW = screenWidthDp.coerceAtLeast(200f)
    val baseStart = maxOf(10f, safeInsetLeftDp + 6f)
    val baseEnd = maxOf(10f, safeInsetRightDp + 6f)
    val topCutouts = topCutoutRectsDp.filter { rect ->
        rect.bottomDp > 0f &&
            rect.rightDp > rect.leftDp &&
            rect.topDp <= safeInsetTopDp.coerceAtLeast(24f)
    }

    if (topCutouts.isEmpty()) {
        if (safeInsetTopDp > 28f) {
            return StatusBarNotchGeometry(
                mode = StatusBarCutoutMode.BELOW_WIDE_NOTCH,
                topOffsetDp = safeInsetTopDp,
                barHeightDp = 42f,
                startPaddingDp = baseStart,
                endPaddingDp = baseEnd
            )
        }
        return StatusBarNotchGeometry(
            mode = StatusBarCutoutMode.NO_TOP_CUTOUT,
            topOffsetDp = 4f,
            barHeightDp = 44f,
            startPaddingDp = baseStart,
            endPaddingDp = baseEnd
        )
    }

    val cutLeft = topCutouts.minOf { it.leftDp }.coerceIn(0f, safeW)
    val cutRight = topCutouts.maxOf { it.rightDp }.coerceIn(cutLeft, safeW)
    val cutBottom = topCutouts.maxOf { it.bottomDp }.coerceAtLeast(safeInsetTopDp)
    val safetyGap = 8f

    val leftEar = (cutLeft - baseStart - safetyGap).coerceAtLeast(0f)
    val rightEar = (safeW - cutRight - baseEnd - safetyGap).coerceAtLeast(0f)

    return when {
        leftEar >= 88f && rightEar >= 88f -> {
            val gap = (safeW - baseStart - baseEnd - leftEar - rightEar).coerceAtLeast(0f)
            StatusBarNotchGeometry(
                mode = StatusBarCutoutMode.CENTER_NOTCH_SPLIT_EARS,
                topOffsetDp = 0f,
                barHeightDp = maxOf(cutBottom + 2f, 44f).coerceAtMost(66f),
                startPaddingDp = baseStart,
                endPaddingDp = baseEnd,
                leftEarWidthDp = leftEar,
                centerGapDp = gap,
                rightEarWidthDp = rightEar
            )
        }

        leftEar < 56f && rightEar >= 150f -> StatusBarNotchGeometry(
            mode = StatusBarCutoutMode.SIDE_OFFSET_BAND,
            topOffsetDp = 0f,
            barHeightDp = maxOf(cutBottom + 2f, 44f).coerceAtMost(64f),
            startPaddingDp = maxOf(baseStart, cutRight + safetyGap),
            endPaddingDp = baseEnd
        )

        rightEar < 56f && leftEar >= 150f -> StatusBarNotchGeometry(
            mode = StatusBarCutoutMode.SIDE_OFFSET_BAND,
            topOffsetDp = 0f,
            barHeightDp = maxOf(cutBottom + 2f, 44f).coerceAtMost(64f),
            startPaddingDp = baseStart,
            endPaddingDp = maxOf(baseEnd, (safeW - cutLeft) + safetyGap)
        )

        else -> StatusBarNotchGeometry(
            mode = StatusBarCutoutMode.BELOW_WIDE_NOTCH,
            topOffsetDp = maxOf(cutBottom, safeInsetTopDp) + 2f,
            barHeightDp = 42f,
            startPaddingDp = baseStart,
            endPaddingDp = baseEnd
        )
    }
}

@Composable
internal fun rememberStatusBarNotchGeometry(screenWidthDp: Float): StatusBarNotchGeometry {
    val view = LocalView.current
    val density = LocalDensity.current
    val layoutDir = LocalLayoutDirection.current
    val cutoutInsets = WindowInsets.displayCutout

    val safeInsetTopDp = with(density) { cutoutInsets.getTop(density).toDp().value }
    val safeInsetLeftDp = with(density) { cutoutInsets.getLeft(density, layoutDir).toDp().value }
    val safeInsetRightDp = with(density) { cutoutInsets.getRight(density, layoutDir).toDp().value }

    val rootCutout = remember(view, safeInsetTopDp, safeInsetLeftDp, safeInsetRightDp, screenWidthDp) {
        ViewCompat.getRootWindowInsets(view)?.displayCutout
    }
    val densityVal = density.density.coerceAtLeast(1f)
    val topRects = remember(rootCutout, densityVal) {
        rootCutout?.boundingRects.orEmpty().map { rect ->
            StatusBarCutoutRectDp(
                leftDp = rect.left / densityVal,
                topDp = rect.top / densityVal,
                rightDp = rect.right / densityVal,
                bottomDp = rect.bottom / densityVal
            )
        }
    }

    return remember(screenWidthDp, safeInsetTopDp, safeInsetLeftDp, safeInsetRightDp, topRects) {
        resolveNotchAwareStatusBarGeometry(
            screenWidthDp = screenWidthDp,
            safeInsetTopDp = safeInsetTopDp,
            safeInsetLeftDp = safeInsetLeftDp,
            safeInsetRightDp = safeInsetRightDp,
            topCutoutRectsDp = topRects
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PinnedTopAndroidStatusBar(
    config: WeatherWidgetConfig,
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    isEditMode: Boolean,
    onOpenConfigHub: () -> Unit,
    onEnterEditMode: () -> Unit = {},
    onOpenStyle: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    calendarEvents: List<CalendarEventItem> = uiState.calendarState.visibleEvents
) {
    val context = LocalContext.current
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val palette = remember(config.contentTint, AmbientColors.activeTheme) { resolveTintPalette(config.contentTint) }
    val userScale = config.contentScale.coerceIn(0.75f, 1.35f)
    val textShadow = remember {
        Shadow(
            color = Color(0x99000000),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f
        )
    }

    val mediaSession by DashboardNotificationListener.activeMediaSession.collectAsState()
    val mediaArtwork by DashboardNotificationListener.activeMediaArtwork.collectAsState()
    val ongoingLiveNotifs by DashboardNotificationListener.ongoingLiveNotifications.collectAsState()
    val liveActivities = rememberLiveActivities(
        notifications = uiState.notifications,
        ongoingLiveNotifications = ongoingLiveNotifs,
        calendarEvents = calendarEvents,
        mediaSession = mediaSession,
        nowMillis = nowMillis,
        pt = pt
    )

    val telemetry = rememberLifecycleDeviceTelemetry(context = context, intervalMs = 10_000L)

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val screenWidthDp = maxWidth.value
        val geometry = rememberStatusBarNotchGeometry(screenWidthDp = screenWidthDp)
        val hasCustomFrame = config.frameStyle != WidgetFrameStyle.BORDERLESS
        val frameBg = remember(config.frameStyle, config.backgroundOpacity, AmbientColors.activeTheme) {
            frameBackgroundBrush(config.frameStyle, config.backgroundOpacity)
        }
        val frameBorder = remember(config.frameStyle, isEditMode, AmbientColors.activeTheme) {
            frameBorderBrush(config.frameStyle, isEditMode)
        }
        val barCorner = RoundedCornerShape(
            bottomStart = config.cornerRadiusDp.coerceIn(0, 26).dp,
            bottomEnd = config.cornerRadiusDp.coerceIn(0, 26).dp
        )

        val barInteractionSource = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(geometry.totalConsumedTopDp.dp)
                .tactilePressScale(
                    interactionSource = barInteractionSource,
                    pressedScale = 0.985f,
                    pressedAlpha = 0.95f
                )
                .then(
                    if (hasCustomFrame && geometry.mode != StatusBarCutoutMode.CENTER_NOTCH_SPLIT_EARS) {
                        val borderBrush = frameBorder
                        Modifier
                            .clip(barCorner)
                            .background(frameBg)
                            .then(
                                if (borderBrush != null) {
                                    Modifier.border(
                                        width = if (isEditMode) 1.15.dp else 0.65.dp,
                                        brush = borderBrush,
                                        shape = barCorner
                                    )
                                } else Modifier
                            )
                    } else if (hasCustomFrame) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xA6050B17).copy(alpha = (config.backgroundOpacity * 0.80f).coerceIn(0.22f, 0.80f)),
                                    Color.Transparent
                                )
                            )
                        )
                    } else Modifier
                )
                .combinedClickable(
                    interactionSource = barInteractionSource,
                    indication = null,
                    onClick = onOpenConfigHub,
                    onLongClick = if (!isEditMode) onEnterEditMode else null
                )
                .padding(
                    top = geometry.topOffsetDp.dp,
                    start = geometry.startPaddingDp.dp,
                    end = geometry.endPaddingDp.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            if (geometry.mode == StatusBarCutoutMode.CENTER_NOTCH_SPLIT_EARS) {
                RenderSplitNotchStatusBar(
                    sbConfig = config.statusBarConfig,
                    telemetry = telemetry,
                    weather = uiState.weather,
                    notifications = uiState.notifications,
                    nowMillis = nowMillis,
                    use24Hour = uiState.settings.use24HourClock,
                    isNightPeriod = isNightPeriod,
                    palette = palette,
                    userScale = userScale,
                    geometry = geometry,
                    isEditMode = isEditMode,
                    onOpenStyle = onOpenStyle,
                    onRemove = onRemove,
                    textShadow = textShadow,
                    pt = pt,
                    locale = locale,
                    mediaSession = mediaSession,
                    mediaArtwork = mediaArtwork,
                    liveActivities = liveActivities
                )
            } else {
                val innerW = (screenWidthDp - geometry.startPaddingDp - geometry.endPaddingDp).coerceAtLeast(160f)
                val editReserve = if (isEditMode) 60f else 0f
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                        RenderAndroidStatusBar(
                            sbConfig = config.statusBarConfig,
                            telemetry = telemetry,
                            weather = uiState.weather,
                            notifications = uiState.notifications,
                            nowMillis = nowMillis,
                            use24Hour = uiState.settings.use24HourClock,
                            isNightPeriod = isNightPeriod,
                            palette = palette,
                            userScale = userScale,
                            availWidthDp = (innerW - editReserve).coerceAtLeast(140f),
                            availHeightDp = geometry.barHeightDp,
                            textShadow = textShadow,
                            mediaSession = mediaSession,
                            mediaArtwork = mediaArtwork,
                            liveActivities = liveActivities
                        )
                    }
                    if (isEditMode) {
                        PinnedStatusBarEditActions(onOpenStyle = onOpenStyle, onRemove = onRemove)
                    }
                }
            }
        }
    }
}

@Composable
private fun PinnedStatusBarEditActions(
    onOpenStyle: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onOpenStyle,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(AmbientColors.AccentWarm.copy(alpha = 0.28f))
        ) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = AmbientColors.AccentWarm,
                modifier = Modifier.size(13.dp)
            )
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(AmbientColors.AccentDanger.copy(alpha = 0.28f))
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = AmbientColors.AccentDanger,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun RenderSplitNotchStatusBar(
    sbConfig: StatusBarConfig,
    telemetry: DeviceTelemetrySnapshot,
    weather: WeatherSnapshot?,
    notifications: List<DashboardNotification>,
    nowMillis: Long,
    use24Hour: Boolean,
    isNightPeriod: Boolean,
    palette: WidgetTintPalette,
    userScale: Float,
    geometry: StatusBarNotchGeometry,
    isEditMode: Boolean,
    onOpenStyle: () -> Unit,
    onRemove: () -> Unit,
    textShadow: Shadow,
    pt: Boolean,
    locale: Locale,
    mediaSession: LiveMediaSessionState? = null,
    mediaArtwork: Bitmap? = null,
    liveActivities: List<LiveActivityItem> = emptyList()
) {
    val isCyber = sbConfig.visualMode == StatusBarVisualMode.CYBER_STRIP
    val isCapsule = sbConfig.visualMode == StatusBarVisualMode.DYNAMIC_CAPSULE
    val isPills = sbConfig.visualMode == StatusBarVisualMode.MODULAR_PILLS
    val clockFontFamily = if (isCyber) FontFamily.Monospace else FontFamily.SansSerif
    val noPad = PlatformTextStyle(includeFontPadding = false)
    val primaryLive = liveActivities.firstOrNull()
    val liveAccent = remember(primaryLive) { primaryLive?.let { Color(it.accentColorArgb) } }

    val scale = ((geometry.barHeightDp / 46f).coerceIn(0.84f, 1.15f)) * userScale.coerceIn(0.75f, 1.25f)
    val clockText = remember(nowMillis / 1_000L, use24Hour, sbConfig.showSeconds, locale) {
        formatStatusBarClockText(nowMillis, use24Hour, sbConfig.showSeconds, locale = locale)
    }
    val dateText = remember(nowMillis / 60_000L, locale) {
        formatStatusBarDateText(nowMillis, locale = locale)
    }
    val alarmText = remember(telemetry.nextAlarmEpochMs, use24Hour, locale) {
        formatNextAlarmLabel(telemetry.nextAlarmEpochMs, use24Hour = use24Hour, locale = locale)
    }
    val (tickerText, tickerIsNotif) = remember(telemetry, notifications, pt) {
        buildStatusBarTickerText(telemetry, notifications, pt)
    }

    val earPillModifier: (Modifier) -> Modifier = { base ->
        when {
            isCapsule -> base
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (liveAccent != null) {
                        Brush.horizontalGradient(
                            listOf(
                                liveAccent.copy(alpha = 0.18f),
                                Color(0x7809142A)
                            )
                        )
                    } else {
                        SolidColor(Color(0x6E09142A))
                    }
                )
                .border(
                    width = if (liveAccent != null) 0.75.dp else 0.6.dp,
                    color = (liveAccent ?: palette.accent).copy(alpha = if (liveAccent != null) 0.45f else 0.24f),
                    shape = RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)

            isCyber -> base
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0x5E040A16))
                .border(0.6.dp, palette.accent.copy(alpha = 0.24f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp)

            else -> base
        }
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Ear (left of physical camera / notch)
        Box(
            modifier = Modifier
                .width(geometry.leftEarWidthDp.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = earPillModifier(Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (sbConfig.showClock) {
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = clockFontFamily,
                            fontSize = (13.5f * scale).coerceIn(11.5f, 17f).sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = TextUnit.Unspecified,
                            platformStyle = noPad,
                            shadow = textShadow
                        ),
                        color = palette.primary,
                        maxLines = 1
                    )
                }
                if (primaryLive != null && geometry.leftEarWidthDp >= 102f) {
                    LiveActivityMiniEarBadge(
                        activity = primaryLive,
                        mediaSession = mediaSession,
                        mediaArtwork = mediaArtwork,
                        scale = scale * 0.92f,
                        showTitle = geometry.leftEarWidthDp >= 146f,
                        isMono = isCyber
                    )
                } else {
                    if (sbConfig.showDate && geometry.leftEarWidthDp >= 158f) {
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = clockFontFamily,
                                fontSize = (10f * scale).coerceIn(8.5f, 13f).sp,
                                lineHeight = TextUnit.Unspecified,
                                platformStyle = noPad,
                                shadow = textShadow
                            ),
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (sbConfig.showWeatherPill && weather != null && geometry.leftEarWidthDp >= 112f) {
                        StatusWeatherBadge(
                            weather = weather,
                            isNightPeriod = isNightPeriod,
                            palette = palette,
                            scale = scale * 0.92f,
                            usePillBg = isPills && !isCapsule,
                            isMono = isCyber
                        )
                    } else if (sbConfig.showNotificationTicker && tickerIsNotif && geometry.leftEarWidthDp >= 130f) {
                        Text(
                            text = tickerText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = clockFontFamily,
                                fontSize = (10f * scale).coerceIn(8.5f, 13f).sp,
                                lineHeight = TextUnit.Unspecified,
                                platformStyle = noPad
                            ),
                            color = palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Physical Camera / Notch Clear Bridge
        Spacer(modifier = Modifier.width(geometry.centerGapDp.dp))

        // Right Ear (right of physical camera / notch)
        Box(
            modifier = Modifier
                .width(geometry.rightEarWidthDp.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (isEditMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (sbConfig.showBattery) {
                        StatusBatteryBadge(
                            telemetry = telemetry,
                            palette = palette,
                            scale = scale * 0.9f,
                            compact = true,
                            isPill = isPills,
                            isMono = isCyber
                        )
                    }
                    PinnedStatusBarEditActions(onOpenStyle = onOpenStyle, onRemove = onRemove)
                }
            } else {
                Row(
                    modifier = earPillModifier(Modifier),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (sbConfig.showNotifications && notifications.isNotEmpty()) {
                        StatusNotifCountBadge(notifications.size, palette, scale * 0.92f, isMono = isCyber)
                    }
                    if (sbConfig.showAlarm && alarmText != null && geometry.rightEarWidthDp >= 165f) {
                        StatusChipItem(
                            icon = Icons.Rounded.Alarm,
                            text = alarmText,
                            tint = palette.warm,
                            scale = scale * 0.90f,
                            usePill = false,
                            isMono = isCyber
                        )
                    }
                    if (sbConfig.showVpnSaver && telemetry.isVpnActive) {
                        StatusChipItem(
                            icon = Icons.Rounded.Security,
                            text = "",
                            tint = palette.accent,
                            scale = scale * 0.92f,
                            usePill = false,
                            isMono = isCyber
                        )
                    }
                    if (sbConfig.showVpnSaver && telemetry.isPowerSaveMode) {
                        StatusChipItem(
                            icon = Icons.Rounded.BatterySaver,
                            text = "",
                            tint = palette.warm,
                            scale = scale * 0.92f,
                            usePill = false,
                            isMono = isCyber
                        )
                    }
                    if (sbConfig.showAudioRinger) {
                        StatusAudioRingerIcon(
                            telemetry = telemetry,
                            palette = palette,
                            scale = scale * 0.92f,
                            showBtLabel = false,
                            isMono = isCyber
                        )
                    }
                    if (sbConfig.showNetwork) {
                        StatusNetworkCompact(
                            telemetry = telemetry,
                            palette = palette,
                            scale = scale * 0.92f,
                            showSpeedText = geometry.rightEarWidthDp >= 168f && !isCapsule,
                            isMono = isCyber
                        )
                    }
                    if (sbConfig.showBattery) {
                        StatusBatteryBadge(
                            telemetry = telemetry,
                            palette = palette,
                            scale = scale * 0.92f,
                            compact = true,
                            isPill = isPills && !isCapsule,
                            isMono = isCyber
                        )
                    }
                }
            }
        }
    }
}

internal enum class StatusBarAspect {
    COMPACT_PILL,
    SLIM_BAR,
    WIDE_BAR,
    TWO_ROW_HUB
}

internal fun classifyStatusBarAspect(availWidthDp: Float, availHeightDp: Float): StatusBarAspect {
    return when {
        availWidthDp < 210f && availHeightDp < 92f -> StatusBarAspect.COMPACT_PILL
        availHeightDp >= 92f || availWidthDp < 235f -> StatusBarAspect.TWO_ROW_HUB
        availHeightDp < 54f -> StatusBarAspect.SLIM_BAR
        else -> StatusBarAspect.WIDE_BAR
    }
}

internal fun formatStatusBarClockText(
    nowMillis: Long,
    use24Hour: Boolean,
    showSeconds: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String {
    val pattern = when {
        use24Hour && showSeconds -> "HH:mm:ss"
        use24Hour -> "HH:mm"
        showSeconds -> "h:mm:ss a"
        else -> "h:mm a"
    }
    return Instant.ofEpochMilli(nowMillis)
        .atZone(zoneId)
        .format(DateTimeFormatter.ofPattern(pattern, locale))
}

internal fun formatStatusBarDateText(
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String = Instant.ofEpochMilli(nowMillis)
    .atZone(zoneId)
    .format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))

internal fun formatNextAlarmLabel(
    epochMs: Long?,
    use24Hour: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault()
): String? {
    if (epochMs == null || epochMs <= 0L) return null
    val pattern = if (use24Hour) "HH:mm" else "h:mm a"
    return Instant.ofEpochMilli(epochMs)
        .atZone(zoneId)
        .format(DateTimeFormatter.ofPattern(pattern, locale))
}

internal fun buildStatusBarTickerText(
    telemetry: DeviceTelemetrySnapshot,
    notifications: List<DashboardNotification>,
    pt: Boolean
): Pair<String, Boolean> {
    val topNotif = notifications.firstOrNull()
    if (topNotif != null) {
        val headline = topNotif.title.ifBlank { topNotif.appName }
        val snippet = if (notifications.size > 1) {
            "$headline (+${notifications.size - 1})"
        } else {
            "${topNotif.appName}: $headline"
        }
        return snippet to true
    }
    if (telemetry.audioOutputRoute == "Bluetooth") {
        val name = telemetry.activeAudioDeviceName ?: "Bluetooth"
        return "$name • ${telemetry.mediaVolumePercent}%" to false
    }
    if (telemetry.isCharging) {
        val src = when (telemetry.chargeSource) {
            "Full" -> if (pt) "Carga completa" else "Charged"
            "Wireless" -> if (pt) "Sem fio" else "Wireless"
            else -> telemetry.chargeSource
        }
        return "$src ${telemetry.batteryPercent}%" to false
    }
    if (telemetry.isDndActive) {
        return (if (pt) "Não Perturbe" else "Do Not Disturb") to false
    }
    return (if (pt) "Sem avisos" else "All clear") to false
}

@Composable
fun AndroidStatusBarWidgetContent(
    config: WeatherWidgetConfig,
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow,
    calendarEvents: List<CalendarEventItem> = uiState.calendarState.visibleEvents
) {
    val context = LocalContext.current
    val pt = isPortuguese(currentComposeLocale())
    val mediaSession by DashboardNotificationListener.activeMediaSession.collectAsState()
    val mediaArtwork by DashboardNotificationListener.activeMediaArtwork.collectAsState()
    val ongoingLiveNotifs by DashboardNotificationListener.ongoingLiveNotifications.collectAsState()
    val liveActivities = rememberLiveActivities(
        notifications = uiState.notifications,
        ongoingLiveNotifications = ongoingLiveNotifs,
        calendarEvents = calendarEvents,
        mediaSession = mediaSession,
        nowMillis = nowMillis,
        pt = pt
    )

    val telemetry = rememberLifecycleDeviceTelemetry(context = context, intervalMs = 10_000L)

    RenderAndroidStatusBar(
        sbConfig = config.statusBarConfig,
        telemetry = telemetry,
        weather = uiState.weather,
        notifications = uiState.notifications,
        nowMillis = nowMillis,
        use24Hour = uiState.settings.use24HourClock,
        isNightPeriod = isNightPeriod,
        palette = palette,
        userScale = scale,
        availWidthDp = availWidthDp,
        availHeightDp = availHeightDp,
        textShadow = textShadow,
        mediaSession = mediaSession,
        mediaArtwork = mediaArtwork,
        liveActivities = liveActivities
    )
}

@Composable
internal fun RenderAndroidStatusBar(
    sbConfig: StatusBarConfig,
    telemetry: DeviceTelemetrySnapshot,
    weather: WeatherSnapshot?,
    notifications: List<DashboardNotification>,
    nowMillis: Long,
    use24Hour: Boolean,
    isNightPeriod: Boolean,
    palette: WidgetTintPalette,
    userScale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow,
    mediaSession: LiveMediaSessionState? = null,
    mediaArtwork: Bitmap? = null,
    liveActivities: List<LiveActivityItem> = emptyList()
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val aspect = classifyStatusBarAspect(availWidthDp, availHeightDp)
    val isCyber = sbConfig.visualMode == StatusBarVisualMode.CYBER_STRIP
    val isCapsule = sbConfig.visualMode == StatusBarVisualMode.DYNAMIC_CAPSULE
    val isPills = sbConfig.visualMode == StatusBarVisualMode.MODULAR_PILLS
    val isSplit = sbConfig.visualMode == StatusBarVisualMode.SPLIT_DOCK
    val primaryLive = liveActivities.firstOrNull()
    val liveAccent = remember(primaryLive) { primaryLive?.let { Color(it.accentColorArgb) } }

    val baseHScale = when (aspect) {
        StatusBarAspect.SLIM_BAR -> (availHeightDp / 40f).coerceIn(0.82f, 1.15f)
        StatusBarAspect.COMPACT_PILL -> (availHeightDp / 56f).coerceIn(0.75f, 1.25f)
        StatusBarAspect.WIDE_BAR -> (availHeightDp / 62f).coerceIn(0.85f, 1.45f)
        StatusBarAspect.TWO_ROW_HUB -> ((availHeightDp / 108f).coerceIn(0.82f, 1.85f) *
            (availWidthDp / 340f).coerceIn(0.76f, 1.45f)).let { kotlin.math.sqrt(it) }
    } * userScale.coerceIn(0.75f, 1.35f)

    val noFontPad = PlatformTextStyle(includeFontPadding = false)
    val clockFontFamily = if (isCyber) FontFamily.Monospace else FontFamily.SansSerif
    val clockText = remember(nowMillis / 1_000L, use24Hour, sbConfig.showSeconds, locale) {
        formatStatusBarClockText(
            nowMillis = nowMillis,
            use24Hour = use24Hour,
            showSeconds = sbConfig.showSeconds,
            locale = locale
        )
    }
    val dateText = remember(nowMillis / 60_000L, locale) {
        formatStatusBarDateText(nowMillis = nowMillis, locale = locale)
    }
    val alarmText = remember(telemetry.nextAlarmEpochMs, use24Hour, locale) {
        formatNextAlarmLabel(telemetry.nextAlarmEpochMs, use24Hour = use24Hour, locale = locale)
    }
    val (tickerText, tickerIsNotif) = remember(telemetry, notifications, pt) {
        buildStatusBarTickerText(telemetry, notifications, pt)
    }

    val barContainerModifier = when {
        isCapsule -> Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (liveAccent != null) {
                    Brush.horizontalGradient(
                        listOf(
                            Color(0x6E060D1E),
                            liveAccent.copy(alpha = 0.22f),
                            Color(0x6E060D1E)
                        )
                    )
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            Color(0x5E060D1E),
                            Color(0x7A0B1730),
                            Color(0x5E060D1E)
                        )
                    )
                }
            )
            .border(
                width = if (liveAccent != null) 0.85.dp else 0.65.dp,
                color = (liveAccent ?: palette.accent).copy(alpha = if (liveAccent != null) 0.46f else 0.24f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = (10f * baseHScale.coerceIn(0.8f, 1.4f)).dp)

        isCyber -> Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x52040A16))
            .border(0.6.dp, (liveAccent ?: palette.accent).copy(alpha = 0.28f), RoundedCornerShape(8.dp))
            .padding(horizontal = (8f * baseHScale.coerceIn(0.8f, 1.3f)).dp)

        else -> Modifier.fillMaxSize()
    }

    Box(
        modifier = barContainerModifier,
        contentAlignment = Alignment.Center
    ) {
        when (aspect) {
            StatusBarAspect.COMPACT_PILL -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (sbConfig.showClock) {
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = clockFontFamily,
                                fontSize = (15f * baseHScale).coerceIn(12f, 22f).sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = TextUnit.Unspecified,
                                platformStyle = noFontPad,
                                shadow = textShadow
                            ),
                            color = palette.primary,
                            maxLines = 1
                        )
                    } else if (sbConfig.showWeatherPill && weather != null) {
                        StatusWeatherBadge(weather, isNightPeriod, palette, baseHScale, usePillBg = isPills, isMono = isCyber)
                    }
                    if (primaryLive != null) {
                        LiveActivityCompactCapsule(
                            activity = primaryLive,
                            extraCount = (liveActivities.size - 1).coerceAtLeast(0),
                            mediaSession = mediaSession,
                            mediaArtwork = mediaArtwork,
                            scale = baseHScale * 0.9f,
                            isMono = isCyber,
                            compactMode = availWidthDp < 185f,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(horizontal = 4.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (primaryLive == null && sbConfig.showNotifications && notifications.isNotEmpty()) {
                            StatusNotifCountBadge(notifications.size, palette, baseHScale, isMono = isCyber)
                        }
                        if (sbConfig.showNetwork && (primaryLive == null || availWidthDp >= 175f)) {
                            StatusNetworkCompact(telemetry, palette, baseHScale, showSpeedText = false, isMono = isCyber)
                        }
                        if (sbConfig.showBattery) {
                            StatusBatteryBadge(telemetry, palette, baseHScale, compact = true, isPill = isPills, isMono = isCyber)
                        }
                    }
                }
            }

            StatusBarAspect.SLIM_BAR, StatusBarAspect.WIDE_BAR -> {
                val isSlim = aspect == StatusBarAspect.SLIM_BAR
                val pillBg = isPills || (isSplit && !isSlim)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left cluster: Clock, Date, Weather
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((6f * baseHScale.coerceIn(0.8f, 1.25f)).dp)
                    ) {
                        if (sbConfig.showClock) {
                            Text(
                                text = clockText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = clockFontFamily,
                                    fontSize = ((if (isSlim) 14.5f else 17f) * baseHScale).coerceIn(12.5f, 26f).sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = TextUnit.Unspecified,
                                    platformStyle = noFontPad,
                                    shadow = textShadow
                                ),
                                color = palette.primary,
                                maxLines = 1
                            )
                        }
                        if (sbConfig.showDate && !isSlim && availWidthDp >= 295f && primaryLive == null) {
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = clockFontFamily,
                                    fontSize = (11f * baseHScale).coerceIn(9.5f, 15f).sp,
                                    lineHeight = TextUnit.Unspecified,
                                    platformStyle = noFontPad
                                ),
                                color = palette.muted,
                                maxLines = 1
                            )
                        }
                        if (sbConfig.showWeatherPill && weather != null) {
                            StatusWeatherBadge(
                                weather = weather,
                                isNightPeriod = isNightPeriod,
                                palette = palette,
                                scale = baseHScale,
                                usePillBg = pillBg,
                                isMono = isCyber
                            )
                        }
                    }

                    if (isSplit && availWidthDp >= 320f && (primaryLive != null || sbConfig.showNotificationTicker)) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .width(1.dp)
                                .height((18f * baseHScale).coerceIn(14f, 28f).dp)
                                .background(palette.muted.copy(alpha = 0.28f))
                        )
                    }

                    // Center Live Activities Dynamic Island Capsule or fallback live ticker pill
                    if (primaryLive != null && availWidthDp >= 240f) {
                        LiveActivityCompactCapsule(
                            activity = primaryLive,
                            extraCount = (liveActivities.size - 1).coerceAtLeast(0),
                            mediaSession = mediaSession,
                            mediaArtwork = mediaArtwork,
                            scale = baseHScale,
                            isMono = isCyber,
                            compactMode = availWidthDp < 290f,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(horizontal = 6.dp)
                        )
                    } else if (sbConfig.showNotificationTicker && availWidthDp >= 285f) {
                        val tickerAccent = if (tickerIsNotif) palette.accent else palette.secondary
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(horizontal = 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isCapsule || isPills) tickerAccent.copy(alpha = 0.14f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    0.65.dp,
                                    tickerAccent.copy(alpha = if (tickerIsNotif) 0.48f else 0.20f),
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(
                                    horizontal = (8f * baseHScale.coerceIn(0.8f, 1.2f)).dp,
                                    vertical = (3f * baseHScale.coerceIn(0.75f, 1.2f)).dp
                                )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size((5.5f * baseHScale.coerceIn(0.8f, 1.3f)).dp)
                                        .clip(CircleShape)
                                        .background(if (tickerIsNotif) palette.good else tickerAccent)
                                )
                                Text(
                                    text = tickerText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = clockFontFamily,
                                        fontSize = (10.5f * baseHScale).coerceIn(9f, 14f).sp,
                                        fontWeight = if (tickerIsNotif) FontWeight.SemiBold else FontWeight.Medium,
                                        lineHeight = TextUnit.Unspecified,
                                        platformStyle = noFontPad
                                    ),
                                    color = palette.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Right telemetry cluster: Notifs count, Alarm, Ringer/DND, Audio, VPN/Saver, Network, Battery
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((5.5f * baseHScale.coerceIn(0.8f, 1.25f)).dp)
                    ) {
                        if (sbConfig.showNotifications && notifications.isNotEmpty() && availWidthDp >= 250f) {
                            StatusNotifCountBadge(notifications.size, palette, baseHScale, isMono = isCyber)
                        }
                        if (sbConfig.showAlarm && alarmText != null && availWidthDp >= 325f && !isSlim) {
                            StatusChipItem(
                                icon = Icons.Rounded.Alarm,
                                text = alarmText,
                                tint = palette.warm,
                                scale = baseHScale,
                                usePill = pillBg,
                                isMono = isCyber
                            )
                        }
                        if (sbConfig.showVpnSaver) {
                            if (telemetry.isVpnActive) {
                                StatusChipItem(
                                    icon = Icons.Rounded.Security,
                                    text = if (availWidthDp >= 360f && !isSlim) "VPN" else "",
                                    tint = palette.accent,
                                    scale = baseHScale,
                                    usePill = pillBg,
                                    isMono = isCyber
                                )
                            }
                            if (telemetry.isPowerSaveMode) {
                                StatusChipItem(
                                    icon = Icons.Rounded.BatterySaver,
                                    text = "",
                                    tint = palette.warm,
                                    scale = baseHScale,
                                    usePill = false,
                                    isMono = isCyber
                                )
                            }
                        }
                        if (sbConfig.showAudioRinger) {
                            StatusAudioRingerIcon(
                                telemetry = telemetry,
                                palette = palette,
                                scale = baseHScale,
                                showBtLabel = telemetry.audioOutputRoute == "Bluetooth" && availWidthDp >= 380f && !isSlim,
                                isMono = isCyber
                            )
                        }
                        if (sbConfig.showNetwork) {
                            StatusNetworkCompact(
                                telemetry = telemetry,
                                palette = palette,
                                scale = baseHScale,
                                showSpeedText = availWidthDp >= 370f && !isSlim,
                                isMono = isCyber
                            )
                        }
                        if (sbConfig.showBattery) {
                            StatusBatteryBadge(
                                telemetry = telemetry,
                                palette = palette,
                                scale = baseHScale,
                                compact = availWidthDp < 270f || isSlim,
                                isPill = pillBg,
                                isMono = isCyber
                            )
                        }
                    }
                }
            }

            StatusBarAspect.TWO_ROW_HUB -> {
                val showThirdRow = availHeightDp >= 145f
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Row 1: Clock + Date + Weather + Power/Battery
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
                            if (sbConfig.showClock) {
                                Text(
                                    text = clockText,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = clockFontFamily,
                                        fontSize = (20f * baseHScale).coerceIn(15f, 34f).sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = TextUnit.Unspecified,
                                        platformStyle = noFontPad,
                                        shadow = textShadow
                                    ),
                                    color = palette.primary,
                                    maxLines = 1
                                )
                            }
                            if (sbConfig.showDate) {
                                Text(
                                    text = dateText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = clockFontFamily,
                                        fontSize = (11.5f * baseHScale).coerceIn(9.5f, 17f).sp,
                                        lineHeight = TextUnit.Unspecified,
                                        platformStyle = noFontPad
                                    ),
                                    color = palette.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (sbConfig.showWeatherPill && weather != null) {
                                StatusWeatherBadge(weather, isNightPeriod, palette, baseHScale, usePillBg = true, isMono = isCyber)
                            }
                            if (sbConfig.showBattery) {
                                StatusBatteryBadge(telemetry, palette, baseHScale, compact = false, isPill = true, isMono = isCyber)
                            }
                        }
                    }

                    // Middle Live Activity Island banner (or fallback notification pulse bar) when taller
                    if (showThirdRow && primaryLive != null) {
                        LiveActivityHubBanner(
                            activity = primaryLive,
                            extraCount = (liveActivities.size - 1).coerceAtLeast(0),
                            mediaSession = mediaSession,
                            mediaArtwork = mediaArtwork,
                            palette = palette,
                            scale = baseHScale,
                            isMono = isCyber
                        )
                    } else if (showThirdRow && sbConfig.showNotificationTicker) {
                        val tickerAccent = if (tickerIsNotif) palette.accent else palette.secondary
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tickerAccent.copy(alpha = 0.12f))
                                .border(0.65.dp, tickerAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = if (tickerIsNotif) Icons.Rounded.Notifications else Icons.Rounded.NotificationsNone,
                                contentDescription = null,
                                tint = tickerAccent,
                                modifier = Modifier.size((15f * baseHScale).coerceIn(13f, 22f).dp)
                            )
                            Text(
                                text = tickerText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = clockFontFamily,
                                    fontSize = (11.5f * baseHScale).coerceIn(10f, 16f).sp,
                                    lineHeight = TextUnit.Unspecified,
                                    platformStyle = noFontPad
                                ),
                                color = palette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (notifications.isNotEmpty()) {
                                StatusNotifCountBadge(notifications.size, palette, baseHScale, isMono = isCyber)
                            }
                        }
                    }

                    // Bottom Telemetry Chips Row: Network, Audio/Ringer, Alarm, VPN/Saver
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (sbConfig.showNetwork) {
                                StatusNetworkCompact(telemetry, palette, baseHScale, showSpeedText = availWidthDp >= 220f, isMono = isCyber)
                            }
                            if (sbConfig.showAudioRinger) {
                                StatusAudioRingerIcon(
                                    telemetry = telemetry,
                                    palette = palette,
                                    scale = baseHScale,
                                    showBtLabel = availWidthDp >= 240f,
                                    isMono = isCyber
                                )
                            }
                            if (sbConfig.showVpnSaver && telemetry.isVpnActive) {
                                StatusChipItem(Icons.Rounded.Security, "VPN", palette.accent, baseHScale, usePill = true, isMono = isCyber)
                            }
                            if (sbConfig.showVpnSaver && telemetry.isPowerSaveMode) {
                                StatusChipItem(Icons.Rounded.BatterySaver, if (pt) "Econ." else "Saver", palette.warm, baseHScale, usePill = true, isMono = isCyber)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (sbConfig.showAlarm && alarmText != null) {
                                StatusChipItem(Icons.Rounded.Alarm, alarmText, palette.warm, baseHScale, usePill = true, isMono = isCyber)
                            }
                            if (!showThirdRow && sbConfig.showNotifications && notifications.isNotEmpty()) {
                                StatusNotifCountBadge(notifications.size, palette, baseHScale, isMono = isCyber)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusWeatherBadge(
    weather: WeatherSnapshot,
    isNightPeriod: Boolean,
    palette: WidgetTintPalette,
    scale: Float,
    usePillBg: Boolean,
    isMono: Boolean
) {
    val noPad = PlatformTextStyle(includeFontPadding = false)
    val mod = if (usePillBg) {
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
            .padding(
                horizontal = (6.5f * scale.coerceIn(0.8f, 1.25f)).dp,
                vertical = (2.5f * scale.coerceIn(0.75f, 1.2f)).dp
            )
    } else Modifier

    Row(
        modifier = mod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        WeatherConditionIcon(
            weatherId = weather.weatherId,
            isNight = isNightPeriod,
            modifier = Modifier.size((14f * scale).coerceIn(11f, 20f).dp)
        )
        Text(
            text = "${weather.tempCelsius.roundToInt()}°",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = if (isMono) FontFamily.Monospace else FontFamily.SansSerif,
                fontSize = (11.5f * scale).coerceIn(9.5f, 16f).sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = TextUnit.Unspecified,
                platformStyle = noPad
            ),
            color = palette.primary,
            maxLines = 1
        )
    }
}

@Composable
private fun StatusNotifCountBadge(
    count: Int,
    palette: WidgetTintPalette,
    scale: Float,
    isMono: Boolean
) {
    val noPad = PlatformTextStyle(includeFontPadding = false)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(palette.accent.copy(alpha = 0.16f))
            .border(0.5.dp, palette.accent.copy(alpha = 0.32f), RoundedCornerShape(999.dp))
            .padding(horizontal = (6f * scale.coerceIn(0.8f, 1.2f)).dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Notifications,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size((11.5f * scale).coerceIn(9.5f, 16f).dp)
        )
        Text(
            text = count.coerceAtMost(99).toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = if (isMono) FontFamily.Monospace else FontFamily.SansSerif,
                fontSize = (10f * scale).coerceIn(8.5f, 14f).sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                lineHeight = TextUnit.Unspecified,
                platformStyle = noPad
            ),
            color = palette.primary,
            maxLines = 1
        )
    }
}

@Composable
private fun StatusChipItem(
    icon: ImageVector,
    text: String,
    tint: Color,
    scale: Float,
    usePill: Boolean,
    isMono: Boolean
) {
    val noPad = PlatformTextStyle(includeFontPadding = false)
    val mod = if (usePill) {
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.12f))
            .border(0.5.dp, tint.copy(alpha = 0.26f), RoundedCornerShape(999.dp))
            .padding(horizontal = (5.5f * scale.coerceIn(0.8f, 1.2f)).dp, vertical = 2.dp)
    } else Modifier
    Row(
        modifier = mod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((13f * scale).coerceIn(10f, 18f).dp)
        )
        if (text.isNotEmpty()) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (isMono) FontFamily.Monospace else FontFamily.SansSerif,
                    fontSize = (10f * scale).coerceIn(8.5f, 14f).sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = TextUnit.Unspecified,
                    platformStyle = noPad
                ),
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatusAudioRingerIcon(
    telemetry: DeviceTelemetrySnapshot,
    palette: WidgetTintPalette,
    scale: Float,
    showBtLabel: Boolean,
    isMono: Boolean
) {
    val icon = when {
        telemetry.isDndActive -> Icons.Rounded.DoNotDisturbOn
        telemetry.audioOutputRoute == "Bluetooth" -> Icons.Rounded.BluetoothAudio
        telemetry.audioOutputRoute == "Wired" -> Icons.Rounded.Headphones
        telemetry.ringerMode == AudioManager.RINGER_MODE_VIBRATE -> Icons.Rounded.Vibration
        telemetry.ringerMode == AudioManager.RINGER_MODE_SILENT -> Icons.AutoMirrored.Rounded.VolumeOff
        else -> Icons.AutoMirrored.Rounded.VolumeUp
    }
    val tint = when {
        telemetry.isDndActive -> palette.danger
        telemetry.audioOutputRoute == "Bluetooth" -> palette.good
        telemetry.ringerMode != AudioManager.RINGER_MODE_NORMAL -> palette.warm
        else -> palette.secondary
    }
    val label = if (showBtLabel) {
        when {
            telemetry.isDndActive -> "DND"
            telemetry.audioOutputRoute == "Bluetooth" -> telemetry.activeAudioDeviceName?.take(10) ?: "BT"
            telemetry.ringerMode == AudioManager.RINGER_MODE_VIBRATE -> "Vib"
            telemetry.ringerMode == AudioManager.RINGER_MODE_SILENT -> "Mute"
            else -> "${telemetry.mediaVolumePercent}%"
        }
    } else ""

    StatusChipItem(icon = icon, text = label, tint = tint, scale = scale, usePill = false, isMono = isMono)
}

@Composable
private fun StatusNetworkCompact(
    telemetry: DeviceTelemetrySnapshot,
    palette: WidgetTintPalette,
    scale: Float,
    showSpeedText: Boolean,
    isMono: Boolean
) {
    val noPad = PlatformTextStyle(includeFontPadding = false)
    val icon = when {
        telemetry.isAirplaneMode -> Icons.Rounded.AirplanemodeActive
        telemetry.networkLabel == "Offline" -> Icons.Rounded.WifiOff
        telemetry.networkLabel == "Cellular" -> Icons.Rounded.SignalCellularAlt
        else -> Icons.Rounded.Wifi
    }
    val tint = when {
        telemetry.isAirplaneMode -> palette.warm
        telemetry.networkLabel == "Offline" -> palette.danger
        telemetry.signalBars >= 3 -> palette.good
        telemetry.signalBars == 2 -> palette.warm
        else -> palette.accent
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size((14f * scale).coerceIn(11f, 20f).dp)
        )
        if (showSpeedText && !telemetry.isAirplaneMode && telemetry.networkLabel != "Offline") {
            val detail = when {
                telemetry.signalDbm != null -> "${telemetry.signalDbm}"
                telemetry.downBandwidthMbps > 0 -> "${telemetry.downBandwidthMbps}M"
                else -> telemetry.networkLabel
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (isMono) FontFamily.Monospace else FontFamily.SansSerif,
                    fontSize = (9.8f * scale).coerceIn(8.5f, 14f).sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = TextUnit.Unspecified,
                    platformStyle = noPad
                ),
                color = palette.secondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StatusBatteryBadge(
    telemetry: DeviceTelemetrySnapshot,
    palette: WidgetTintPalette,
    scale: Float,
    compact: Boolean,
    isPill: Boolean,
    isMono: Boolean
) {
    val noPad = PlatformTextStyle(includeFontPadding = false)
    val pct = telemetry.batteryPercent.coerceIn(0, 100)
    val color = when {
        telemetry.isCharging -> palette.good
        pct <= 18 -> palette.danger
        pct <= 35 -> palette.warm
        else -> palette.primary
    }
    val icon = when {
        telemetry.isCharging -> Icons.Rounded.BatteryChargingFull
        pct <= 18 -> Icons.Rounded.BatteryAlert
        else -> Icons.Rounded.BatteryFull
    }
    val mod = if (isPill) {
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.12f))
            .border(0.5.dp, color.copy(alpha = 0.26f), RoundedCornerShape(999.dp))
            .padding(
                horizontal = (6f * scale.coerceIn(0.8f, 1.25f)).dp,
                vertical = (2.5f * scale.coerceIn(0.75f, 1.2f)).dp
            )
    } else Modifier

    Row(
        modifier = mod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size((13.5f * scale).coerceIn(11f, 20f).dp)
        )
        Text(
            text = if (compact || !telemetry.isCharging) "$pct%" else "$pct%⚡",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = if (isMono) FontFamily.Monospace else FontFamily.SansSerif,
                fontSize = (11f * scale).coerceIn(9.5f, 16f).sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
                lineHeight = TextUnit.Unspecified,
                platformStyle = noPad
            ),
            color = color,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatusBarExpandedDialog(
    widgetConfig: WeatherWidgetConfig,
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    isEditingLauncher: Boolean = true,
    onEnterLauncherEditMode: (() -> Unit)? = null,
    onUpdateStatusBarConfig: (StatusBarConfig) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onDismissNotification: (String) -> Unit,
    onRequestFrameStyle: () -> Unit,
    onDismiss: () -> Unit,
    calendarEvents: List<CalendarEventItem> = uiState.calendarState.visibleEvents
) {
    val context = LocalContext.current
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val sb = widgetConfig.statusBarConfig
    val palette = remember(widgetConfig.contentTint, AmbientColors.activeTheme) { resolveTintPalette(widgetConfig.contentTint) }

    val mediaSession by DashboardNotificationListener.activeMediaSession.collectAsState()
    val mediaArtwork by DashboardNotificationListener.activeMediaArtwork.collectAsState()
    val ongoingLiveNotifs by DashboardNotificationListener.ongoingLiveNotifications.collectAsState()
    val liveActivities = rememberLiveActivities(
        notifications = uiState.notifications,
        ongoingLiveNotifications = ongoingLiveNotifs,
        calendarEvents = calendarEvents,
        mediaSession = mediaSession,
        nowMillis = nowMillis,
        pt = pt
    )

    val telemetry = rememberLifecycleDeviceTelemetry(context = context, intervalMs = 5_000L)

    val noShadow = remember { Shadow.None }
    val alarmText = remember(telemetry.nextAlarmEpochMs, uiState.settings.use24HourClock, locale) {
        formatNextAlarmLabel(telemetry.nextAlarmEpochMs, uiState.settings.use24HourClock, locale = locale)
    }

    Box(
        modifier = Modifier
            .zIndex(94f)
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
                .widthIn(max = 820.dp)
                .heightIn(max = 690.dp)
                .fillMaxWidth()
                .flagshipSheetSurface(RoundedCornerShape(28.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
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
                        imageVector = Icons.Rounded.ViewStream,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (pt) "Barra de Status · Central & Estilo" else "Reimagined Status Bar Hub",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isEditingLauncher) {
                                if (pt) "Personalize estilo, módulos e atalhos rápidos" else "Customize visual style, active modules & system controls"
                            } else {
                                if (pt) "Controles rápidos & notificações ao vivo" else "Quick system controls & live notifications"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isEditingLauncher && onEnterLauncherEditMode != null) {
                        Row(
                            modifier = Modifier
                                .tactileClickable(
                                    pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                    hapticOnTap = true,
                                    showRipple = false
                                ) {
                                    onEnterLauncherEditMode()
                                }
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.14f))
                                .border(0.65.dp, palette.accent.copy(alpha = 0.34f), CircleShape)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (pt) "Configurar" else "Customize",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .tactileClickable(
                                pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                                showRipple = false,
                                onClick = onDismiss
                            )
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeContentDesc,
                            tint = palette.secondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Live Interactive Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .border(0.65.dp, AmbientColors.GlassBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                RenderAndroidStatusBar(
                    sbConfig = sb,
                    telemetry = telemetry,
                    weather = uiState.weather,
                    notifications = uiState.notifications,
                    nowMillis = nowMillis,
                    use24Hour = uiState.settings.use24HourClock,
                    isNightPeriod = isNightPeriod,
                    palette = palette,
                    userScale = 1.0f,
                    availWidthDp = 340f,
                    availHeightDp = 48f,
                    textShadow = noShadow,
                    mediaSession = mediaSession,
                    mediaArtwork = mediaArtwork,
                    liveActivities = liveActivities
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Interactive Dynamic Island Card (Now Playing + Timers / Deliveries / Rides / Nav / Calls / Meetings)
                if (mediaSession != null || liveActivities.isNotEmpty()) {
                    DynamicIslandExpandedCard(
                        mediaSession = mediaSession,
                        mediaArtwork = mediaArtwork,
                        liveActivities = liveActivities,
                        palette = palette,
                        pt = pt,
                        onOpenMediaApp = {
                            if (DashboardNotificationListener.openActiveMediaApp(context)) {
                                onDismiss()
                            }
                        },
                        onClickActivity = { item ->
                            if (openLiveActivityTarget(context, item)) {
                                onDismiss()
                            }
                        }
                    )
                }

                if (isEditingLauncher) {
                    // Visual Preset Switcher
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (pt) "ESTILO DA BARRA" else "STATUS BAR PRESET",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.7.sp),
                            color = palette.accent.copy(alpha = 0.9f)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusBarVisualMode.entries.forEach { mode ->
                                val selected = sb.visualMode == mode
                                Row(
                                    modifier = Modifier
                                        .tactileClickable(
                                            pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                            hapticOnTap = true,
                                            showRipple = false
                                        ) { onUpdateStatusBarConfig(sb.copy(visualMode = mode)) }
                                        .clip(CircleShape)
                                        .background(if (selected) palette.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.045f))
                                        .border(
                                            width = if (selected) 0.9.dp else 0.6.dp,
                                            color = if (selected) palette.accent.copy(alpha = 0.52f) else AmbientColors.GlassBorder,
                                            shape = CircleShape
                                        )
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = mode.label(locale),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) palette.accent else palette.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick Android Controls
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (pt) "CONTROLES RÁPIDOS DO SISTEMA" else "QUICK SYSTEM CONTROLS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp),
                        color = palette.accent
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickSystemActionChip(
                            icon = Icons.Rounded.Wifi,
                            label = if (pt) "Internet (${telemetry.networkLabel})" else "Internet (${telemetry.networkLabel})",
                            accent = palette.good,
                            onClick = { launchSafeSettingsPanel(context, if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS) }
                        )
                        QuickSystemActionChip(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            label = if (pt) "Volume (${telemetry.mediaVolumePercent}%)" else "Audio (${telemetry.mediaVolumePercent}%)",
                            accent = palette.accent,
                            onClick = { launchSafeSettingsPanel(context, if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_VOLUME else Settings.ACTION_SOUND_SETTINGS) }
                        )
                        QuickSystemActionChip(
                            icon = Icons.Rounded.BluetoothAudio,
                            label = if (pt) "Bluetooth" else "Bluetooth",
                            accent = palette.secondary,
                            onClick = { launchSafeSettingsPanel(context, Settings.ACTION_BLUETOOTH_SETTINGS) }
                        )
                        QuickSystemActionChip(
                            icon = Icons.Rounded.Alarm,
                            label = alarmText?.let { "${if (pt) "Alarme" else "Alarm"} $it" } ?: (if (pt) "Alarmes" else "Alarms"),
                            accent = palette.warm,
                            onClick = { launchSafeSettingsPanel(context, AlarmClock.ACTION_SHOW_ALARMS) }
                        )
                        if (!uiState.isNotificationAccessEnabled) {
                            QuickSystemActionChip(
                                icon = Icons.Rounded.Notifications,
                                label = if (pt) "Ativar Notificações" else "Enable Notification Access",
                                accent = palette.danger,
                                onClick = {
                                    onDismiss()
                                    onOpenNotificationSettings()
                                }
                            )
                        }
                    }
                }

                // Live Notifications Snapshot
                if (uiState.notifications.isNotEmpty()) {
                    HorizontalDivider(thickness = 0.5.dp, color = AmbientColors.GlassBorder.copy(alpha = 0.7f))
                    Text(
                        text = if (pt) "NOTIFICAÇÕES ATIVAS (${uiState.notifications.size})" else "LIVE NOTIFICATIONS (${uiState.notifications.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.7.sp),
                        color = palette.accent.copy(alpha = 0.9f)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        uiState.notifications.take(4).forEach { notif ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tactileClickable(
                                        pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                                        showRipple = false
                                    ) {
                                        runCatching { notif.contentIntent?.send() }
                                        onDismiss()
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.045f))
                                    .border(0.6.dp, AmbientColors.GlassBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${notif.appName} • ${notif.title}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (notif.text.isNotBlank()) {
                                        Text(
                                            text = notif.text,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (notif.isClearable) {
                                    IconButton(
                                        onClick = { onDismissNotification(notif.key) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = null,
                                            tint = palette.muted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isEditingLauncher) {
                    HorizontalDivider(color = AmbientColors.GlassBorder)

                    // Configurable Modules Matrix
                    Text(
                        text = if (pt) "MÓDULOS VISÍVEIS NA BARRA" else "CONFIGURABLE MODULES",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp),
                        color = palette.accent
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusModuleToggleRow(if (pt) "Relógio Digital" else "Digital Clock", sb.showClock, palette) {
                            onUpdateStatusBarConfig(sb.copy(showClock = it))
                        }
                        StatusModuleToggleRow(if (pt) "Mostrar Segundos" else "Live Seconds", sb.showSeconds, palette) {
                            onUpdateStatusBarConfig(sb.copy(showSeconds = it))
                        }
                        StatusModuleToggleRow(if (pt) "Data Curta" else "Short Date", sb.showDate, palette) {
                            onUpdateStatusBarConfig(sb.copy(showDate = it))
                        }
                        StatusModuleToggleRow(if (pt) "Pílula de Clima Atual" else "Live Weather Pill", sb.showWeatherPill, palette) {
                            onUpdateStatusBarConfig(sb.copy(showWeatherPill = it))
                        }
                        StatusModuleToggleRow(if (pt) "Ticker / Notificação ao Vivo" else "Live Notification / Media Ticker", sb.showNotificationTicker, palette) {
                            onUpdateStatusBarConfig(sb.copy(showNotificationTicker = it))
                        }
                        StatusModuleToggleRow(if (pt) "Badge de Contagem de Avisos" else "Notification Counter Badge", sb.showNotifications, palette) {
                            onUpdateStatusBarConfig(sb.copy(showNotifications = it))
                        }
                        StatusModuleToggleRow(if (pt) "Próximo Alarme" else "Next Alarm Time", sb.showAlarm, palette) {
                            onUpdateStatusBarConfig(sb.copy(showAlarm = it))
                        }
                        StatusModuleToggleRow(if (pt) "Áudio, Bluetooth & DND/Toque" else "Audio Route, Ringer & DND", sb.showAudioRinger, palette) {
                            onUpdateStatusBarConfig(sb.copy(showAudioRinger = it))
                        }
                        StatusModuleToggleRow(if (pt) "Sinal Wi-Fi / Celular & Velocidade" else "Network Signal & Link Speed", sb.showNetwork, palette) {
                            onUpdateStatusBarConfig(sb.copy(showNetwork = it))
                        }
                        StatusModuleToggleRow(if (pt) "Ícones VPN & Economia de Bateria" else "VPN & Battery Saver Badges", sb.showVpnSaver, palette) {
                            onUpdateStatusBarConfig(sb.copy(showVpnSaver = it))
                        }
                        StatusModuleToggleRow(if (pt) "Bateria & Carregamento" else "Battery & Charging Pill", sb.showBattery, palette) {
                            onUpdateStatusBarConfig(sb.copy(showBattery = it))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSystemActionChip(
    icon: ImageVector,
    label: String,
    accent: Color,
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
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.11f))
            .border(0.65.dp, accent.copy(alpha = 0.28f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = AmbientColors.TextPrimary)
    }
}

@Composable
private fun StatusModuleToggleRow(
    title: String,
    checked: Boolean,
    palette: WidgetTintPalette,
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
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.primary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AmbientColors.DeepNightNavy,
                checkedTrackColor = palette.accent
            )
        )
    }
}

private fun launchSafeSettingsPanel(context: Context, action: String) {
    runCatching {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.onFailure {
        runCatching {
            val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallback)
        }
    }
}

@Composable
private fun rememberLiveActivities(
    notifications: List<DashboardNotification>,
    ongoingLiveNotifications: List<DashboardNotification>,
    calendarEvents: List<CalendarEventItem>,
    mediaSession: LiveMediaSessionState?,
    nowMillis: Long,
    pt: Boolean
): List<LiveActivityItem> {
    val timeBucket = nowMillis / 10_000L
    return remember(notifications, ongoingLiveNotifications, calendarEvents, mediaSession, timeBucket, pt) {
        val merged = if (ongoingLiveNotifications.isEmpty()) {
            notifications
        } else {
            val seen = HashSet<String>(notifications.size + ongoingLiveNotifications.size)
            buildList {
                ongoingLiveNotifications.forEach { n ->
                    if (seen.add(n.key)) add(n)
                }
                notifications.forEach { n ->
                    if (seen.add(n.key)) add(n)
                }
            }
        }
        extractLiveActivities(
            notifications = merged,
            calendarEvents = calendarEvents,
            mediaSession = mediaSession,
            nowMillis = nowMillis,
            pt = pt
        )
    }
}

private fun liveActivityIconFor(kind: LiveActivityKind, titleHint: String = ""): ImageVector {
    return when (kind) {
        LiveActivityKind.MEDIA_PLAYING -> Icons.Rounded.MusicNote
        LiveActivityKind.TIMER -> Icons.Rounded.Timer
        LiveActivityKind.NAVIGATION -> Icons.Rounded.Navigation
        LiveActivityKind.ONGOING_CALL -> Icons.Rounded.Call
        LiveActivityKind.ONGOING_MEETING -> Icons.Rounded.Event
        LiveActivityKind.DELIVERY_RIDE -> {
            val lower = titleHint.lowercase(Locale.ROOT)
            if (lower.contains("uber") && !lower.contains("eats") ||
                lower.contains("ride") || lower.contains("driver") ||
                lower.contains("motorista") || lower.contains("corrida") ||
                lower.contains("bolt") || lower.contains("lyft") || lower.contains("99")
            ) {
                Icons.Rounded.DirectionsCar
            } else {
                Icons.Rounded.LocalShipping
            }
        }
    }
}

private fun liveActivityKindLabel(kind: LiveActivityKind, pt: Boolean): String {
    return when (kind) {
        LiveActivityKind.MEDIA_PLAYING -> if (pt) "Tocando agora" else "Now Playing"
        LiveActivityKind.TIMER -> if (pt) "Temporizador" else "Timer"
        LiveActivityKind.DELIVERY_RIDE -> if (pt) "Entrega / Viagem" else "Delivery / Ride"
        LiveActivityKind.NAVIGATION -> if (pt) "Navegação" else "Navigation"
        LiveActivityKind.ONGOING_CALL -> if (pt) "Chamada ativa" else "Ongoing Call"
        LiveActivityKind.ONGOING_MEETING -> if (pt) "Reunião" else "Meeting"
    }
}

private fun openLiveActivityTarget(context: Context, item: LiveActivityItem): Boolean {
    item.notificationKey?.let { key ->
        if (DashboardNotificationListener.openNotificationContent(key)) return true
    }
    item.calendarEventId?.let { eventId ->
        val opened = runCatching {
            val uri = Uri.parse("content://com.android.calendar/events/$eventId")
            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (opened) return true
    }
    return false
}

@Composable
private fun AnimatedAudioWaveform(
    color: Color,
    isPlaying: Boolean,
    barHeightDp: Dp = 12.dp,
    barWidthDp: Dp = 2.2.dp,
    modifier: Modifier = Modifier
) {
    val effectsActive = LocalLauncherEffectsActive.current
    val heights = if (isPlaying && effectsActive) {
        val transition = rememberInfiniteTransition(label = "liveAudioWave")
        val bar1 by transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 480, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "waveBar1"
        )
        val bar2 by transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 0.30f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 420, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "waveBar2"
        )
        val bar3 by transition.animateFloat(
            initialValue = 0.42f,
            targetValue = 0.96f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 540, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "waveBar3"
        )
        listOf(bar1, bar2, bar3)
    } else {
        listOf(0.32f, 0.55f, 0.32f)
    }
    Row(
        modifier = modifier.height(barHeightDp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.8.dp)
    ) {
        heights.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(barWidthDp)
                    .height(barHeightDp * frac.coerceIn(0.22f, 1f))
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun LiveActivityIconWithProgressRing(
    icon: ImageVector,
    accent: Color,
    progress: Float?,
    sizeDp: Dp,
    artwork: Bitmap? = null
) {
    Box(
        modifier = Modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        if (progress != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 1.8.dp.toPx()
                drawArc(
                    color = accent.copy(alpha = 0.22f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        val innerSize = if (progress != null) sizeDp - 4.dp else sizeDp
        if (artwork != null && !artwork.isRecycled) {
            val imageBitmap = remember(artwork) { artwork.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(innerSize)
                    .clip(CircleShape)
                    .border(0.6.dp, accent.copy(alpha = 0.65f), CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(innerSize)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(innerSize * 0.64f)
                )
            }
        }
    }
}

@Composable
private fun LiveActivityMiniEarBadge(
    activity: LiveActivityItem,
    mediaSession: LiveMediaSessionState?,
    mediaArtwork: Bitmap?,
    scale: Float,
    showTitle: Boolean,
    isMono: Boolean
) {
    val accent = remember(activity.accentColorArgb) { Color(activity.accentColorArgb) }
    val isMedia = activity.kind == LiveActivityKind.MEDIA_PLAYING
    val isPlaying = isMedia && mediaSession?.isPlaying == true
    val noPad = PlatformTextStyle(includeFontPadding = false)

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(accent.copy(alpha = 0.18f))
            .border(0.65.dp, accent.copy(alpha = 0.52f), RoundedCornerShape(999.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        LiveActivityIconWithProgressRing(
            icon = liveActivityIconFor(activity.kind, "${activity.title} ${activity.subtitle}"),
            accent = accent,
            progress = activity.progress,
            sizeDp = (14f * scale).coerceIn(12f, 17f).dp,
            artwork = if (isMedia) mediaArtwork else null
        )
        if (showTitle) {
            Text(
                text = activity.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (isMono) FontFamily.Monospace else FontFamily.SansSerif,
                    fontSize = (9.5f * scale).coerceIn(8.5f, 12f).sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = TextUnit.Unspecified,
                    platformStyle = noPad
                ),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 64.dp)
            )
        }
        if (isPlaying) {
            AnimatedAudioWaveform(
                color = accent,
                isPlaying = true,
                barHeightDp = (10f * scale).coerceIn(8f, 13f).dp,
                barWidthDp = 1.8.dp
            )
        } else if (activity.badgeText.isNotBlank()) {
            Text(
                text = activity.badgeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (isMono) FontFamily.Monospace else FontFamily.SansSerif,
                    fontSize = (9f * scale).coerceIn(8f, 11.5f).sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                    lineHeight = TextUnit.Unspecified,
                    platformStyle = noPad
                ),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LiveActivityCompactCapsule(
    activity: LiveActivityItem,
    extraCount: Int,
    mediaSession: LiveMediaSessionState?,
    mediaArtwork: Bitmap?,
    scale: Float,
    isMono: Boolean,
    compactMode: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = remember(activity.accentColorArgb) { Color(activity.accentColorArgb) }
    val isMedia = activity.kind == LiveActivityKind.MEDIA_PLAYING
    val isPlaying = isMedia && mediaSession?.isPlaying == true
    val noPad = PlatformTextStyle(includeFontPadding = false)
    val fontFamily = if (isMono) FontFamily.Monospace else FontFamily.SansSerif

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = 0.24f),
                        Color(0x9C0A1529),
                        accent.copy(alpha = 0.16f)
                    )
                )
            )
            .border(0.8.dp, accent.copy(alpha = 0.58f), RoundedCornerShape(999.dp))
            .padding(
                horizontal = (7f * scale.coerceIn(0.8f, 1.2f)).dp,
                vertical = (2.8f * scale.coerceIn(0.75f, 1.2f)).dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        LiveActivityIconWithProgressRing(
            icon = liveActivityIconFor(activity.kind, "${activity.title} ${activity.subtitle}"),
            accent = accent,
            progress = activity.progress,
            sizeDp = (16.5f * scale).coerceIn(13.5f, 22f).dp,
            artwork = if (isMedia) mediaArtwork else null
        )

        if (!compactMode) {
            Text(
                text = activity.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = fontFamily,
                    fontSize = (10.5f * scale).coerceIn(9f, 14f).sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = TextUnit.Unspecified,
                    platformStyle = noPad
                ),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }

        if (isPlaying) {
            AnimatedAudioWaveform(
                color = accent,
                isPlaying = true,
                barHeightDp = (11.5f * scale).coerceIn(9f, 15f).dp,
                barWidthDp = 2.dp
            )
        } else if (activity.badgeText.isNotBlank()) {
            Text(
                text = activity.badgeText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = fontFamily,
                    fontSize = (9.5f * scale).coerceIn(8.5f, 13f).sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                    lineHeight = TextUnit.Unspecified,
                    platformStyle = noPad
                ),
                color = accent,
                maxLines = 1
            )
        }

        if (extraCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.28f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "+$extraCount",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = fontFamily,
                        fontSize = (8.5f * scale).coerceIn(7.5f, 11f).sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = TextUnit.Unspecified,
                        platformStyle = noPad
                    ),
                    color = AmbientColors.TextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LiveActivityHubBanner(
    activity: LiveActivityItem,
    extraCount: Int,
    mediaSession: LiveMediaSessionState?,
    mediaArtwork: Bitmap?,
    palette: WidgetTintPalette,
    scale: Float,
    isMono: Boolean
) {
    val accent = remember(activity.accentColorArgb) { Color(activity.accentColorArgb) }
    val isMedia = activity.kind == LiveActivityKind.MEDIA_PLAYING
    val isPlaying = isMedia && mediaSession?.isPlaying == true
    val noPad = PlatformTextStyle(includeFontPadding = false)
    val fontFamily = if (isMono) FontFamily.Monospace else FontFamily.SansSerif

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = 0.22f),
                        Color(0x990A1428)
                    )
                )
            )
            .border(0.75.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiveActivityIconWithProgressRing(
                icon = liveActivityIconFor(activity.kind, "${activity.title} ${activity.subtitle}"),
                accent = accent,
                progress = activity.progress,
                sizeDp = (24f * scale).coerceIn(20f, 30f).dp,
                artwork = if (isMedia) mediaArtwork else null
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = fontFamily,
                        fontSize = (11.5f * scale).coerceIn(10f, 15.5f).sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = TextUnit.Unspecified,
                        platformStyle = noPad
                    ),
                    color = palette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (activity.subtitle.isNotBlank()) {
                    Text(
                        text = activity.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = fontFamily,
                            fontSize = (9.5f * scale).coerceIn(8.5f, 13f).sp,
                            lineHeight = TextUnit.Unspecified,
                            platformStyle = noPad
                        ),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isPlaying) {
                AnimatedAudioWaveform(
                    color = accent,
                    isPlaying = true,
                    barHeightDp = 12.dp,
                    barWidthDp = 2.dp
                )
            }
            if (isMedia) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false
                        ) { DashboardNotificationListener.toggleMediaPlayPause() }
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.24f))
                        .border(0.6.dp, accent.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = AmbientColors.TextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            } else if (activity.badgeText.isNotBlank()) {
                Text(
                    text = if (extraCount > 0) "${activity.badgeText} · +$extraCount" else activity.badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = fontFamily,
                        fontSize = (10f * scale).coerceIn(9f, 13.5f).sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                        lineHeight = TextUnit.Unspecified,
                        platformStyle = noPad
                    ),
                    color = accent,
                    maxLines = 1
                )
            }
        }
        activity.progress?.let { prog ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(prog.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accent)
                )
            }
        }
    }
}

@Composable
fun DynamicIslandExpandedCard(
    mediaSession: LiveMediaSessionState?,
    mediaArtwork: Bitmap?,
    liveActivities: List<LiveActivityItem>,
    palette: WidgetTintPalette,
    pt: Boolean,
    onOpenMediaApp: () -> Unit,
    onClickActivity: (LiveActivityItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val nonMediaActivities = remember(liveActivities) {
        liveActivities.filter { it.kind != LiveActivityKind.MEDIA_PLAYING }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (pt) "ATIVIDADES AO VIVO · ILHA DINÂMICA" else "LIVE ACTIVITIES · DYNAMIC ISLAND",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            ),
            color = palette.accent
        )

        if (mediaSession != null) {
            DynamicIslandMediaCard(
                mediaSession = mediaSession,
                mediaArtwork = mediaArtwork,
                palette = palette,
                pt = pt,
                onOpenMediaApp = onOpenMediaApp
            )
        }

        if (nonMediaActivities.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                nonMediaActivities.forEach { item ->
                    DynamicIslandActivityRow(
                        item = item,
                        palette = palette,
                        pt = pt,
                        onClick = { onClickActivity(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DynamicIslandMediaCard(
    mediaSession: LiveMediaSessionState,
    mediaArtwork: Bitmap?,
    palette: WidgetTintPalette,
    pt: Boolean,
    onOpenMediaApp: () -> Unit
) {
    val accent = remember(mediaSession.accentColorArgb) { Color(mediaSession.accentColorArgb) }
    var livePosMs by remember(mediaSession) { mutableLongStateOf(mediaSession.positionMs) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(mediaSession.progressFraction ?: 0f) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(mediaSession, lifecycleOwner) {
        livePosMs = mediaSession.positionMs
        if (!isScrubbing) {
            scrubFraction = mediaSession.progressFraction ?: 0f
        }
        if (!mediaSession.isPlaying || mediaSession.durationMs <= 0L) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (mediaSession.isPlaying && mediaSession.durationMs > 0L) {
                delay(1_000L)
                if (!isScrubbing) {
                    livePosMs = (livePosMs + 1_000L).coerceAtMost(mediaSession.durationMs)
                    scrubFraction = (livePosMs.toFloat() / mediaSession.durationMs.toFloat()).coerceIn(0f, 1f)
                }
            }
        }
    }

    val displayedPosMs = if (isScrubbing && mediaSession.durationMs > 0L) {
        (scrubFraction * mediaSession.durationMs).toLong()
    } else {
        livePosMs
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.28f),
                        AmbientColors.DialogSurfaceElevated.copy(alpha = 0.94f),
                        AmbientColors.DialogSurface.copy(alpha = 0.96f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.65f),
                        Color.White.copy(alpha = 0.14f),
                        accent.copy(alpha = 0.28f)
                    )
                ),
                shape = RoundedCornerShape(22.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Artwork + Title / Artist + Waveform
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tactileClickable(
                    pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                    showRipple = false,
                    onClick = onOpenMediaApp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.42f), Color(0xFF101B30))
                        )
                    )
                    .border(0.9.dp, accent.copy(alpha = 0.60f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (mediaArtwork != null && !mediaArtwork.isRecycled) {
                    val img = remember(mediaArtwork) { mediaArtwork.asImageBitmap() }
                    Image(
                        bitmap = img,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.20f))
                            .border(0.5.dp, accent.copy(alpha = 0.45f), CircleShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = mediaSession.appLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            color = accent,
                            maxLines = 1
                        )
                    }
                    if (mediaSession.isPlaying) {
                        AnimatedAudioWaveform(
                            color = accent,
                            isPlaying = true,
                            barHeightDp = 11.dp,
                            barWidthDp = 2.dp
                        )
                    } else {
                        Text(
                            text = if (pt) "Pausado" else "Paused",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                }
                Text(
                    text = mediaSession.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (mediaSession.artist.isNotBlank()) {
                    Text(
                        text = mediaSession.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Scrubbable Progress Slider
        if (mediaSession.durationMs > 0L) {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Slider(
                    value = scrubFraction.coerceIn(0f, 1f),
                    onValueChange = { fraction ->
                        isScrubbing = true
                        scrubFraction = fraction.coerceIn(0f, 1f)
                    },
                    onValueChangeFinished = {
                        val targetMs = (scrubFraction * mediaSession.durationMs).toLong()
                        livePosMs = targetMs
                        isScrubbing = false
                        DashboardNotificationListener.seekMediaTo(targetMs)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatMediaTimeMs(displayedPosMs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontSize = 10.5.sp
                        ),
                        color = palette.muted
                    )
                    Text(
                        text = formatMediaTimeMs(mediaSession.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                            fontSize = 10.5.sp
                        ),
                        color = palette.muted
                    )
                }
            }
        }

        // Transport Controls Row: Previous / Play-Pause / Next
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false
                        ) { DashboardNotificationListener.skipMediaPrevious() }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = if (pt) "Anterior" else "Previous",
                        tint = palette.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false
                        ) { DashboardNotificationListener.toggleMediaPlayPause() }
                        .clip(CircleShape)
                        .background(accent)
                        .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mediaSession.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (mediaSession.isPlaying) {
                            if (pt) "Pausar" else "Pause"
                        } else {
                            if (pt) "Reproduzir" else "Play"
                        },
                        tint = Color(0xFF060E1F),
                        modifier = Modifier.size(25.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false
                        ) { DashboardNotificationListener.skipMediaNext() }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = if (pt) "Próxima" else "Next",
                        tint = palette.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DynamicIslandActivityRow(
    item: LiveActivityItem,
    palette: WidgetTintPalette,
    pt: Boolean,
    onClick: () -> Unit
) {
    val accent = remember(item.accentColorArgb) { Color(item.accentColorArgb) }
    val kindLabel = liveActivityKindLabel(item.kind, pt)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tactileClickable(
                pressedScale = FlagshipMotion.SURFACE_PRESS_SCALE,
                hapticOnTap = true,
                showRipple = false,
                onClick = onClick
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.045f)
                    )
                )
            )
            .border(0.75.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiveActivityIconWithProgressRing(
                icon = liveActivityIconFor(item.kind, "${item.title} ${item.subtitle}"),
                accent = accent,
                progress = item.progress,
                sizeDp = 32.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = kindLabel.uppercase(Locale.ROOT),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.6.sp
                    ),
                    color = accent,
                    maxLines = 1
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.subtitle.isNotBlank()) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (item.badgeText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.20f))
                        .border(0.6.dp, accent.copy(alpha = 0.50f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = item.badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = accent,
                        maxLines = 1
                    )
                }
            }
        }
        item.progress?.let { prog ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(prog.coerceIn(0.03f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accent)
                )
            }
        }
    }
}
