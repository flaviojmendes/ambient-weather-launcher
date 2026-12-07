package com.ambient.weatherlauncher.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.data.model.CalendarEventItem
import com.ambient.weatherlauncher.data.model.TIME_SCRUB_MAX_HOURS
import com.ambient.weatherlauncher.data.model.TIME_SCRUB_NOW_THRESHOLD_HOURS
import com.ambient.weatherlauncher.data.model.TimeScrubCalendarPin
import com.ambient.weatherlauncher.data.model.TimeScrubCurveSample
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.buildTimeScrubCalendarPins
import com.ambient.weatherlauncher.data.model.formatCalendarPinWeatherPill
import com.ambient.weatherlauncher.data.model.formatTimeScrubTargetLabel
import com.ambient.weatherlauncher.data.model.interpolatePrecipitationProbabilityAtOffsetHours
import com.ambient.weatherlauncher.data.model.interpolateWeatherAtOffsetHours
import com.ambient.weatherlauncher.data.model.isTimeScrubRainLikely
import com.ambient.weatherlauncher.data.model.sampleTimeScrubCurve
import com.ambient.weatherlauncher.ui.canvas.WeatherConditionIcon
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.FlagshipMotion
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.flagshipSheetSurface
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.tactileClickable
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun TimeScrubSkyOverlay(
    weather: WeatherSnapshot,
    calendarEvents: List<CalendarEventItem>,
    nowMillis: Long,
    offsetHours: Float,
    use24HourClock: Boolean,
    onOffsetHoursChange: (Float) -> Unit,
    onResetToNow: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = AmbientColors.currentSpec
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val view = LocalView.current
    val density = LocalDensity.current

    val clampedOffset = offsetHours.coerceIn(0f, TIME_SCRUB_MAX_HOURS)
    val isAtNow = clampedOffset <= TIME_SCRUB_NOW_THRESHOLD_HOURS

    val scrubbedWeather = remember(weather, clampedOffset, nowMillis) {
        interpolateWeatherAtOffsetHours(weather, clampedOffset, nowMillis)
    }
    val scrubbedPrecipProb = remember(weather, clampedOffset, nowMillis) {
        interpolatePrecipitationProbabilityAtOffsetHours(weather, clampedOffset, nowMillis)
    }
    val scrubbedPrecipPercent = (scrubbedPrecipProb * 100.0).roundToInt().coerceIn(0, 100)
    val isScrubbedRainLikely = isTimeScrubRainLikely(scrubbedWeather.weatherId, scrubbedPrecipProb)

    val targetEpochSec = (nowMillis + (clampedOffset.toDouble() * 3_600_000.0).roundToLong()) / 1000L
    val isTargetNight = remember(scrubbedWeather, targetEpochSec) {
        scrubbedWeather.isNightAt(targetEpochSec)
    }

    val curveSamples = remember(weather, nowMillis) {
        sampleTimeScrubCurve(weather, nowMillis, maxHours = TIME_SCRUB_MAX_HOURS, steps = 25)
    }
    val calendarPins = remember(calendarEvents, weather, nowMillis) {
        buildTimeScrubCalendarPins(calendarEvents, weather, nowMillis, maxHours = TIME_SCRUB_MAX_HOURS)
    }

    var pinnedSelectionId by remember { mutableStateOf<Long?>(null) }

    // Highlight either an explicitly tapped pin (while scrubber stays near it) or the closest pin under the playhead
    val activePin = remember(calendarPins, clampedOffset, pinnedSelectionId) {
        val explicit = pinnedSelectionId?.let { id ->
            calendarPins.firstOrNull { it.event.id == id && abs(it.offsetHours - clampedOffset) <= 0.85f }
        }
        explicit ?: calendarPins
            .filter { abs(it.offsetHours - clampedOffset) <= 0.65f }
            .minByOrNull { abs(it.offsetHours - clampedOffset) }
    }

    // Crisp haptic ticks whenever scrubbing crosses a whole-hour boundary
    var lastHapticHour by remember { mutableIntStateOf(clampedOffset.roundToInt()) }
    LaunchedEffect(clampedOffset) {
        val wholeHour = clampedOffset.roundToInt()
        if (wholeHour != lastHapticHour) {
            lastHapticHour = wholeHour
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    val targetLabel = remember(clampedOffset, nowMillis, weather.timezoneOffsetSec, use24HourClock, locale) {
        formatTimeScrubTargetLabel(
            offsetHours = clampedOffset,
            nowMillis = nowMillis,
            timezoneOffsetSec = weather.timezoneOffsetSec,
            use24HourClock = use24HourClock,
            locale = locale
        )
    }

    val cardRadius = spec.cardCornerRadiusDp.coerceIn(18, 28).dp
    val cardShape = RoundedCornerShape(cardRadius)
    val latestOnOffsetChange by rememberUpdatedState(onOffsetHoursChange)
    val latestPins by rememberUpdatedState(calendarPins)

    Column(
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .flagshipSheetSurface(shape = cardShape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Top Telemetry + Controls Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                WeatherConditionIcon(
                    weatherId = scrubbedWeather.weatherId,
                    isNight = isTargetNight,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${scrubbedWeather.tempCelsius.roundToInt()}°",
                    color = spec.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = targetLabel,
                        color = if (isAtNow) spec.textPrimary else spec.accentPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = scrubbedWeather.weatherDescription.ifBlank { scrubbedWeather.weatherMain },
                            color = spec.textSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (scrubbedPrecipPercent >= 10 || isScrubbedRainLikely) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = if (isScrubbedRainLikely) Color(0xFF60CFFF) else spec.textMuted,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "$scrubbedPrecipPercent%",
                                    color = if (isScrubbedRainLikely) Color(0xFF7DD3FC) else spec.textMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        val windKmh = (scrubbedWeather.windSpeedMs * 3.6).roundToInt()
                        if (windKmh >= 5) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Air,
                                    contentDescription = null,
                                    tint = spec.textMuted,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "$windKmh",
                                    color = spec.textMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Quick "Now" reset chip
                val nowChipShape = RoundedCornerShape(999.dp)
                Row(
                    modifier = Modifier
                        .clip(nowChipShape)
                        .background(
                            if (isAtNow) {
                                spec.glassCardBg.copy(alpha = 0.55f)
                            } else {
                                spec.accentPrimary.copy(alpha = 0.22f)
                            }
                        )
                        .border(
                            width = 0.75.dp,
                            color = if (isAtNow) spec.glassBorder else spec.accentPrimary.copy(alpha = 0.65f),
                            shape = nowChipShape
                        )
                        .tactileClickable(
                            enabled = !isAtNow,
                            pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                            hapticOnTap = true
                        ) {
                            pinnedSelectionId = null
                            onResetToNow()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = if (isAtNow) spec.textMuted else spec.accentPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (pt) "Agora" else "Now",
                        color = if (isAtNow) spec.textMuted else spec.textPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Close HUD button
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(spec.glassCardBg.copy(alpha = 0.72f))
                        .border(0.75.dp, spec.glassBorder, CircleShape)
                        .tactileClickable(
                            pressedScale = FlagshipMotion.ICON_PRESS_SCALE,
                            hapticOnTap = true
                        ) {
                            onClose()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (pt) "Fechar linha do tempo" else "Close time scrub",
                        tint = spec.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // 2. Active Calendar Event + Weather Pill (appears when tapping a pin or scrubbing over one)
        AnimatedVisibility(
            visible = activePin != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            activePin?.let { pin ->
                CalendarPinInsightPill(
                    pin = pin,
                    timezoneOffsetSec = weather.timezoneOffsetSec,
                    use24HourClock = use24HourClock,
                    locale = locale
                )
            }
        }

        // 3. Draggable 0..48h Timeline Sparkline + Glowing Calendar Event Pins
        val trackPaddingPx = with(density) { 12.dp.toPx() }
        val pinHitRadiusPx = with(density) { 22.dp.toPx() }
        val minTemp = remember(curveSamples) { curveSamples.minOfOrNull { it.tempCelsius } ?: weather.tempCelsius }
        val maxTemp = remember(curveSamples) { curveSamples.maxOfOrNull { it.tempCelsius } ?: weather.tempCelsius }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        val usableWidth = (size.width - trackPaddingPx * 2f).coerceAtLeast(1f)
                        val tappedPin = latestPins.minByOrNull { pin ->
                            val pinX = trackPaddingPx + (pin.offsetHours / TIME_SCRUB_MAX_HOURS) * usableWidth
                            abs(tapOffset.x - pinX)
                        }?.takeIf { pin ->
                            val pinX = trackPaddingPx + (pin.offsetHours / TIME_SCRUB_MAX_HOURS) * usableWidth
                            abs(tapOffset.x - pinX) <= pinHitRadiusPx
                        }

                        if (tappedPin != null) {
                            pinnedSelectionId = tappedPin.event.id
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            latestOnOffsetChange(tappedPin.offsetHours)
                        } else {
                            pinnedSelectionId = null
                            val frac = ((tapOffset.x - trackPaddingPx) / usableWidth).coerceIn(0f, 1f)
                            latestOnOffsetChange(frac * TIME_SCRUB_MAX_HOURS)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val usableWidth = (size.width - trackPaddingPx * 2f).coerceAtLeast(1f)
                        val frac = ((change.position.x - trackPaddingPx) / usableWidth).coerceIn(0f, 1f)
                        val nextOffset = frac * TIME_SCRUB_MAX_HOURS
                        if (pinnedSelectionId != null) {
                            pinnedSelectionId = null
                        }
                        latestOnOffsetChange(nextOffset)
                    }
                }
        ) {
            TimeScrubSparklineCanvas(
                samples = curveSamples,
                pins = calendarPins,
                activePin = activePin,
                offsetHours = clampedOffset,
                accentPrimary = spec.accentPrimary,
                accentSecondary = spec.accentSecondary,
                accentDanger = spec.accentDanger,
                textPrimary = spec.textPrimary,
                borderSubtle = spec.glassBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
            )

            // Subtle high/low temperature corner markers for immediate sparkline scale context
            Text(
                text = "${maxTemp.roundToInt()}°",
                color = spec.textMuted.copy(alpha = 0.85f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 4.dp)
            )
            Text(
                text = "${minTemp.roundToInt()}°",
                color = spec.textMuted.copy(alpha = 0.7f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 14.dp, end = 4.dp)
            )
        }

        // 4. Hour Axis Markers (0h, +12h, +24h, +36h, +48h)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val axisMarkers = listOf(
                0f to (if (pt) "Agora" else "Now"),
                12f to "+12h",
                24f to "+24h",
                36f to "+36h",
                48f to "+48h"
            )
            axisMarkers.forEach { (hour, label) ->
                val isNear = abs(clampedOffset - hour) <= 2.5f
                Text(
                    text = label,
                    color = if (isNear) spec.accentPrimary else spec.textMuted,
                    fontSize = 10.5.sp,
                    fontWeight = if (isNear) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .tactileClickable(
                            pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                            hapticOnTap = true,
                            showRipple = false
                        ) {
                            pinnedSelectionId = null
                            if (hour <= TIME_SCRUB_NOW_THRESHOLD_HOURS) {
                                onResetToNow()
                            } else {
                                onOffsetHoursChange(hour)
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        // 5. Compact Upcoming Calendar Event Quick-Snap Strip (only shown when events exist in 0..48h)
        if (calendarPins.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                calendarPins.take(6).forEach { pin ->
                    val isSelected = activePin?.event?.id == pin.event.id &&
                        activePin.event.startMillis == pin.event.startMillis
                    val pinAccent = if (pin.isRainLikely) {
                        Color(0xFF60CFFF)
                    } else {
                        safeCalendarColor(pin.event.calendarColor)
                    }
                    val chipShape = RoundedCornerShape(999.dp)
                    Row(
                        modifier = Modifier
                            .clip(chipShape)
                            .background(
                                if (isSelected) pinAccent.copy(alpha = 0.24f) else spec.glassCardBg.copy(alpha = 0.6f)
                            )
                            .border(
                                width = 0.75.dp,
                                color = if (isSelected) pinAccent.copy(alpha = 0.8f) else spec.glassBorder,
                                shape = chipShape
                            )
                            .tactileClickable(
                                pressedScale = FlagshipMotion.CHIP_PRESS_SCALE,
                                hapticOnTap = true
                            ) {
                                pinnedSelectionId = pin.event.id
                                onOffsetHoursChange(pin.offsetHours)
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(pinAccent)
                        )
                        Text(
                            text = pin.event.title.ifBlank { if (pt) "Evento" else "Event" },
                            color = spec.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 120.dp)
                        )
                        if (pin.isRainLikely) {
                            val pct = (pin.precipProbability * 100.0).roundToInt().coerceIn(0, 100)
                            Icon(
                                imageVector = Icons.Rounded.Umbrella,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(11.dp)
                            )
                            if (pct > 0) {
                                Text(
                                    text = "$pct%",
                                    color = Color(0xFF7DD3FC),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else if (pin.tempCelsius != null) {
                            Text(
                                text = "${pin.tempCelsius.roundToInt()}°",
                                color = spec.textMuted,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarPinInsightPill(
    pin: TimeScrubCalendarPin,
    timezoneOffsetSec: Int,
    use24HourClock: Boolean,
    locale: java.util.Locale
) {
    val spec = AmbientColors.currentSpec
    val pillShape = RoundedCornerShape(14.dp)
    val accent = if (pin.isRainLikely) Color(0xFF60CFFF) else safeCalendarColor(pin.event.calendarColor)
    val summaryText = remember(pin, timezoneOffsetSec, use24HourClock, locale) {
        formatCalendarPinWeatherPill(
            pin = pin,
            timezoneOffsetSec = timezoneOffsetSec,
            use24HourClock = use24HourClock,
            locale = locale
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(pillShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.22f),
                        spec.glassCardBg.copy(alpha = 0.78f)
                    )
                )
            )
            .border(0.75.dp, accent.copy(alpha = 0.55f), pillShape)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (pin.isRainLikely) Icons.Rounded.Umbrella else Icons.Rounded.Event,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = summaryText,
            color = spec.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        pin.tempCelsius?.let { temp ->
            if (pin.isRainLikely) {
                Text(
                    text = "${temp.roundToInt()}°",
                    color = spec.textSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun TimeScrubSparklineCanvas(
    samples: List<TimeScrubCurveSample>,
    pins: List<TimeScrubCalendarPin>,
    activePin: TimeScrubCalendarPin?,
    offsetHours: Float,
    accentPrimary: Color,
    accentSecondary: Color,
    accentDanger: Color,
    textPrimary: Color,
    borderSubtle: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val padX = 12.dp.toPx()
        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
        val curveTop = 16.dp.toPx()
        val curveBottom = size.height - 22.dp.toPx()
        val curveHeight = (curveBottom - curveTop).coerceAtLeast(12f)
        val railY = size.height - 10.dp.toPx()

        if (samples.size < 2) return@Canvas

        val minT = samples.minOf { it.tempCelsius }
        val maxT = samples.maxOf { it.tempCelsius }
        val tempSpan = (maxT - minT).coerceAtLeast(2.0)

        fun xForHour(hour: Float): Float =
            padX + (hour.coerceIn(0f, TIME_SCRUB_MAX_HOURS) / TIME_SCRUB_MAX_HOURS) * usableW

        fun yForTemp(temp: Double): Float {
            val norm = ((temp - minT) / tempSpan).toFloat().coerceIn(0f, 1f)
            return curveBottom - norm * curveHeight
        }

        // 1. Subtle 12h vertical grid hairlines
        listOf(12f, 24f, 36f).forEach { h ->
            val gx = xForHour(h)
            drawLine(
                color = borderSubtle.copy(alpha = 0.55f),
                start = Offset(gx, curveTop - 4.dp.toPx()),
                end = Offset(gx, railY - 4.dp.toPx()),
                strokeWidth = 0.75.dp.toPx()
            )
        }

        // 2. Precipitation probability underlay bars
        val barWidth = (usableW / samples.size.toFloat()) * 0.52f
        samples.forEach { sample ->
            val prob = sample.precipProbability.toFloat().coerceIn(0f, 1f)
            if (prob >= 0.12f) {
                val bx = xForHour(sample.offsetHours)
                val barH = prob * (curveHeight * 0.62f)
                val barColor = if (prob >= 0.40f) {
                    Color(0xFF38BDF8).copy(alpha = 0.28f + prob * 0.25f)
                } else {
                    Color(0xFF7DD3FC).copy(alpha = 0.16f)
                }
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(bx - barWidth * 0.5f, curveBottom - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }

        // 3. Smooth temperature sparkline curve + area gradient
        val points = samples.map { Offset(xForHour(it.offsetHours), yForTemp(it.tempCelsius)) }
        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val curr = points[i]
                val midX = (prev.x + curr.x) * 0.5f
                cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(points.last().x, curveBottom + 2.dp.toPx())
            lineTo(points.first().x, curveBottom + 2.dp.toPx())
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentPrimary.copy(alpha = 0.26f),
                    accentPrimary.copy(alpha = 0.02f)
                ),
                startY = curveTop,
                endY = curveBottom + 4.dp.toPx()
            )
        )
        drawPath(
            path = linePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    accentPrimary,
                    accentSecondary,
                    accentPrimary.copy(alpha = 0.9f)
                ),
                startX = padX,
                endX = padX + usableW
            ),
            style = Stroke(
                width = 2.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // 4. Day / Night solar ribbon track along bottom rail
        val railHeight = 5.dp.toPx()
        val ribbonStops = samples.mapIndexed { idx, sample ->
            val stop = idx.toFloat() / (samples.size - 1).toFloat()
            val tint = when {
                sample.weatherId in 200..232 -> Color(0xFF475569)
                sample.isNight -> Color(0xFF1E3A5F)
                else -> Color(0xFFFBBF24).copy(alpha = 0.72f)
            }
            stop to tint
        }.toTypedArray()

        drawRoundRect(
            brush = Brush.horizontalGradient(
                colorStops = ribbonStops,
                startX = padX,
                endX = padX + usableW
            ),
            topLeft = Offset(padX, railY - railHeight * 0.5f),
            size = Size(usableW, railHeight),
            cornerRadius = CornerRadius(railHeight * 0.5f, railHeight * 0.5f)
        )

        // Active scrubbed progress overlay on rail
        val thumbX = xForHour(offsetHours)
        if (thumbX > padX + 1f) {
            drawRoundRect(
                color = accentPrimary,
                topLeft = Offset(padX, railY - railHeight * 0.5f),
                size = Size((thumbX - padX).coerceAtLeast(0f), railHeight),
                cornerRadius = CornerRadius(railHeight * 0.5f, railHeight * 0.5f)
            )
        }

        // 5. Glowing Calendar event pins along the timeline
        val pinY = 10.dp.toPx()
        pins.forEach { pin ->
            val px = xForHour(pin.offsetHours)
            val isHighlighted = activePin != null &&
                activePin.event.id == pin.event.id &&
                activePin.event.startMillis == pin.event.startMillis
            val pinColor = when {
                pin.isRainLikely && pin.weatherId in 200..232 -> accentDanger
                pin.isRainLikely -> Color(0xFF38BDF8)
                else -> safeCalendarColor(pin.event.calendarColor)
            }
            val glowRadius = (if (isHighlighted) 13.dp else 9.5.dp).toPx()
            val dotRadius = (if (isHighlighted) 5.5.dp else 4.2.dp).toPx()

            // Vertical pin stem
            drawLine(
                color = pinColor.copy(alpha = if (isHighlighted) 0.85f else 0.48f),
                start = Offset(px, pinY + dotRadius),
                end = Offset(px, railY - railHeight * 0.5f),
                strokeWidth = (if (isHighlighted) 1.5.dp else 1.dp).toPx(),
                cap = StrokeCap.Round
            )
            // Soft outer halo glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        pinColor.copy(alpha = if (isHighlighted) 0.55f else 0.36f),
                        Color.Transparent
                    ),
                    center = Offset(px, pinY),
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = Offset(px, pinY)
            )
            // Pin core
            drawCircle(
                color = pinColor,
                radius = dotRadius,
                center = Offset(px, pinY)
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isHighlighted) 0.95f else 0.78f),
                radius = dotRadius * 0.42f,
                center = Offset(px, pinY)
            )
        }

        // 6. Active Playhead Line & Luminous Scrubber Thumb
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(
                    textPrimary.copy(alpha = 0.25f),
                    accentPrimary.copy(alpha = 0.92f),
                    textPrimary
                ),
                startY = curveTop - 4.dp.toPx(),
                endY = railY
            ),
            start = Offset(thumbX, curveTop - 4.dp.toPx()),
            end = Offset(thumbX, railY),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        val thumbGlow = 15.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentPrimary.copy(alpha = 0.45f),
                    Color.Transparent
                ),
                center = Offset(thumbX, railY),
                radius = thumbGlow
            ),
            radius = thumbGlow,
            center = Offset(thumbX, railY)
        )
        drawCircle(
            color = textPrimary,
            radius = 7.dp.toPx(),
            center = Offset(thumbX, railY)
        )
        drawCircle(
            color = accentPrimary,
            radius = 4.dp.toPx(),
            center = Offset(thumbX, railY)
        )
    }
}

private fun safeCalendarColor(raw: Long): Color {
    val resolved = if (raw == 0L) 0xFF38BDF8L else (raw or 0xFF000000L)
    return Color(resolved)
}

