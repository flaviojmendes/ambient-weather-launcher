package com.ambient.weatherlauncher.ui.widgets

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Masks
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetContentTint
import com.ambient.weatherlauncher.data.model.computeMoonPhaseInfo
import com.ambient.weatherlauncher.data.model.computeSolarLocalSeconds
import com.ambient.weatherlauncher.data.model.formatBeaufortLabel
import com.ambient.weatherlauncher.data.model.formatWindCompass
import com.ambient.weatherlauncher.ui.canvas.WeatherConditionIcon
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.viewmodel.DashboardUiState
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class WidgetTintPalette(
    val primary: Color,
    val secondary: Color,
    val muted: Color,
    val accent: Color,
    val warm: Color,
    val good: Color,
    val danger: Color
)

fun resolveTintPalette(tint: WidgetContentTint): WidgetTintPalette = when (tint) {
    WidgetContentTint.ORIGINAL -> WidgetTintPalette(
        primary = AmbientColors.TextPrimary,
        secondary = AmbientColors.TextSecondary,
        muted = AmbientColors.TextMuted,
        accent = AmbientColors.AccentSky,
        warm = AmbientColors.AccentWarm,
        good = Color(0xFF4ADE80),
        danger = AmbientColors.AccentDanger
    )

    WidgetContentTint.AMBIENT_WHITE -> WidgetTintPalette(
        primary = Color(0xFFFFFFFF),
        secondary = Color(0xE0F1F5F9),
        muted = Color(0xB3CBD5E1),
        accent = Color(0xFFFFFFFF),
        warm = Color(0xFFE2E8F0),
        good = Color(0xFFE2E8F0),
        danger = Color(0xFFFCA5A5)
    )

    WidgetContentTint.WARM_AMBER -> WidgetTintPalette(
        primary = Color(0xFFFFF5DC),
        secondary = Color(0xFFFFD88E),
        muted = Color(0xCCB98B45),
        accent = Color(0xFFFFB74D),
        warm = Color(0xFFFF9800),
        good = Color(0xFFFDE047),
        danger = Color(0xFFFB7185)
    )

    WidgetContentTint.CYAN_HUD -> WidgetTintPalette(
        primary = Color(0xFFE0FBFF),
        secondary = Color(0xFF9EEFFF),
        muted = Color(0xB367E8F9),
        accent = Color(0xFF38BDF8),
        warm = Color(0xFF22D3EE),
        good = Color(0xFF34D399),
        danger = Color(0xFFF87171)
    )

    WidgetContentTint.MONOCHROME -> WidgetTintPalette(
        primary = Color(0xFFF8FAFC),
        secondary = Color(0xFFD4D4D8),
        muted = Color(0xFFA1A1AA),
        accent = Color(0xFFFFFFFF),
        warm = Color(0xFFD4D4D8),
        good = Color(0xFFE4E4E7),
        danger = Color(0xFFA1A1AA)
    )
}

@Composable
fun BuiltInWeatherWidgetContent(
    config: WeatherWidgetConfig,
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    gmailActions: GmailWidgetActions = GmailWidgetActions(),
    calendarActions: CalendarWidgetActions = CalendarWidgetActions(),
    modifier: Modifier = Modifier
) {
    val palette = remember(config.contentTint, AmbientColors.activeTheme) { resolveTintPalette(config.contentTint) }
    val scale = config.contentScale.coerceIn(0.75f, 1.35f)
    val textShadow = remember {
        Shadow(
            color = Color(0x5A000000),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val rawWDp = maxWidth.value
        val rawHDp = maxHeight.value
        val hPad = (rawWDp * 0.045f).coerceIn(6f, 13f)
        val vPad = if (config.kind == WeatherWidgetKind.ANDROID_STATUS_BAR && rawHDp <= 64f) {
            (rawHDp * 0.06f).coerceIn(2.5f, 5f)
        } else {
            (rawHDp * 0.045f).coerceIn(5f, 11f)
        }
        val wDp = (rawWDp - hPad * 2f).coerceAtLeast(48f)
        val hDp = (rawHDp - vPad * 2f).coerceAtLeast(36f)
        val weather = uiState.weather

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad.dp, vertical = vPad.dp)
        ) {
            when (config.kind) {
                WeatherWidgetKind.CLOCK_DATE -> ClockDateWidgetContent(
                    uiState = uiState,
                    nowMillis = nowMillis,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp,
                    textShadow = textShadow
                )

                WeatherWidgetKind.CURRENT_WEATHER -> CurrentWeatherHeroWidgetContent(
                    weather = weather,
                    isNightPeriod = isNightPeriod,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp,
                    textShadow = textShadow
                )

                WeatherWidgetKind.HOURLY_FORECAST -> HourlyForecastWidgetContent(
                    weather = weather,
                    use24HourClock = uiState.settings.use24HourClock,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp
                )

                WeatherWidgetKind.RAIN_PER_MINUTE -> RainPerMinuteWidgetContent(
                    weather = weather,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp
                )

                WeatherWidgetKind.SNOW_FROST -> SnowFrostWidgetContent(
                    weather = weather,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp
                )

                WeatherWidgetKind.WIND_COMPASS -> WindCompassWidgetContent(
                    weather = weather,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp
                )

                WeatherWidgetKind.AIR_QUALITY_POLLEN -> AirQualityPollenWidgetContent(
                    weather = weather,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp
                )

                WeatherWidgetKind.ATMOSPHERE_PRESSURE -> AtmospherePressureWidgetContent(
                    weather = weather,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp
                )

                WeatherWidgetKind.SUN_MOON_UV -> SunMoonUvWidgetContent(
                    weather = weather,
                    nowMillis = nowMillis,
                    use24HourClock = uiState.settings.use24HourClock,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp
                )

                WeatherWidgetKind.DAILY_FORECAST -> DailyForecastWidgetContent(
                    weather = weather,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp
                )

                WeatherWidgetKind.STORM_INSTABILITY -> StormInstabilityWidgetContent(
                    weather = weather,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp
                )

                WeatherWidgetKind.GMAIL_INBOX -> GmailInboxWidgetContent(
                    gmailState = uiState.gmailState,
                    contentTint = config.contentTint,
                    nowMillis = nowMillis,
                    palette = palette,
                    scale = scale,
                    actions = gmailActions
                )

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
                WeatherWidgetKind.MINI_MOTION_GFORCE -> MiniSystemWidgetContent(
                    config = config,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp,
                    textShadow = textShadow,
                    weather = weather,
                    isNightPeriod = isNightPeriod
                )

                WeatherWidgetKind.ANDROID_STATUS_BAR -> AndroidStatusBarWidgetContent(
                    config = config,
                    uiState = uiState,
                    nowMillis = nowMillis,
                    isNightPeriod = isNightPeriod,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp,
                    textShadow = textShadow
                )

                WeatherWidgetKind.CALENDAR -> CalendarWidgetContent(
                    calendarState = uiState.calendarState,
                    weather = weather,
                    visualStyle = config.calendarVisualStyle,
                    use24HourClock = uiState.settings.use24HourClock,
                    nowMillis = nowMillis,
                    isNightPeriod = isNightPeriod,
                    contentTint = config.contentTint,
                    palette = palette,
                    scale = scale,
                    availWidthDp = wDp,
                    availHeightDp = hDp,
                    textShadow = textShadow,
                    actions = calendarActions
                )
            }
        }
    }
}

internal fun fitMaxClockFontSp(
    desiredSp: Float,
    minSp: Float,
    maxWidthPx: Float,
    measureWidthPx: (Float) -> Int
): Float {
    val safeMin = minSp.coerceAtMost(desiredSp)
    if (maxWidthPx <= 1f) return safeMin
    if (measureWidthPx(desiredSp) <= maxWidthPx) return desiredSp
    var low = safeMin
    var high = desiredSp
    if (measureWidthPx(low) >= maxWidthPx) return low
    repeat(6) {
        val mid = (low + high) * 0.5f
        if (measureWidthPx(mid) <= maxWidthPx) {
            low = mid
        } else {
            high = mid
        }
    }
    return low
}

@Composable
private fun ClockDateWidgetContent(
    uiState: DashboardUiState,
    nowMillis: Long,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow
) {
    val locale = currentComposeLocale()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val displayLargeStyle = MaterialTheme.typography.displayLarge
    val nowEpochSec = nowMillis / 1000L
    val nowZoned = remember(nowEpochSec) {
        ZonedDateTimeWrapper.fromEpochMillis(nowMillis)
    }
    val clockPattern = if (uiState.settings.use24HourClock) "HH:mm" else "hh:mm a"
    val timeText = remember(nowZoned.minute, nowZoned.hour, clockPattern, locale) {
        nowZoned.format(DateTimeFormatter.ofPattern(clockPattern, locale))
    }
    val datePattern = remember(locale) {
        DateFormat.getBestDateTimePattern(locale, "EEEEMMMMd")
    }
    val dateText = remember(nowZoned.dayOfYear, nowZoned.year, datePattern, locale) {
        nowZoned.format(DateTimeFormatter.ofPattern(datePattern, locale))
    }

    val isWideRibbon = availHeightDp < 78f && availWidthDp >= 230f
    val targetClockSp = (availHeightDp * (if (isWideRibbon) 0.72f else 0.54f) * scale).coerceIn(22f, 118f)
    val maxClockWidthDp = if (isWideRibbon) availWidthDp * 0.55f else availWidthDp - 2f
    val maxClockWidthPx = with(density) { maxClockWidthDp.coerceAtLeast(1f).dp.toPx() }
    val clockFontSizeSp = remember(timeText, targetClockSp, maxClockWidthPx, displayLargeStyle) {
        fitMaxClockFontSp(
            desiredSp = targetClockSp,
            minSp = 20f,
            maxWidthPx = maxClockWidthPx
        ) { candidateSp ->
            textMeasurer.measure(
                text = timeText,
                style = displayLargeStyle.copy(
                    fontSize = candidateSp.sp,
                    lineHeight = (candidateSp * 1.02f).sp,
                    letterSpacing = (-2.5f * (candidateSp / 96f)).sp
                ),
                maxLines = 1,
                softWrap = false
            ).size.width
        }
    }
    val dateFontSizeSp = (targetClockSp * 0.22f).coerceIn(11f, 26f)
    val allowTwoDateLines = availHeightDp >= 78f && availWidthDp < 245f

    if (isWideRibbon) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = timeText,
                style = displayLargeStyle.copy(
                    fontSize = clockFontSizeSp.sp,
                    lineHeight = (clockFontSizeSp * 1.02f).sp,
                    letterSpacing = (-2.5f * (clockFontSizeSp / 96f)).sp,
                    shadow = textShadow
                ),
                color = palette.primary,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = dateText,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = dateFontSizeSp.sp,
                    lineHeight = (dateFontSizeSp * 1.15f).sp,
                    shadow = textShadow
                ),
                color = palette.secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = timeText,
                style = displayLargeStyle.copy(
                    fontSize = clockFontSizeSp.sp,
                    lineHeight = (clockFontSizeSp * 1.02f).sp,
                    letterSpacing = (-2.5f * (clockFontSizeSp / 96f)).sp,
                    shadow = textShadow
                ),
                color = palette.primary,
                maxLines = 1,
                softWrap = false
            )
            if (availHeightDp >= 52f) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = dateFontSizeSp.sp,
                        lineHeight = (dateFontSizeSp * 1.18f).sp,
                        shadow = textShadow
                    ),
                    color = palette.secondary,
                    maxLines = if (allowTwoDateLines) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private object ZonedDateTimeWrapper {
    fun fromEpochMillis(millis: Long): java.time.ZonedDateTime =
        java.time.ZonedDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrentWeatherHeroWidgetContent(
    weather: WeatherSnapshot?,
    isNightPeriod: Boolean,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    if (weather == null) {
        AwaitingTelemetryBox(strings.awaitingWeatherData, palette)
        return
    }

    val windKmh = (weather.windSpeedMs * 3.6).roundToInt()
    val windCompass = formatWindCompass(weather.windDeg, locale)
    val isShortStrip = availHeightDp < 105f
    val isNarrowOrPortrait = availWidthDp < 230f || availHeightDp > availWidthDp * 1.12f
    val tempFontSp = (minOf(availHeightDp * 0.34f, availWidthDp * (if (isNarrowOrPortrait) 0.24f else 0.14f)) * scale)
        .coerceIn(24f, 82f)
    val iconDp = (tempFontSp * 0.96f).dp.coerceIn(30.dp, 86.dp)
    val showDetailPills = availHeightDp >= (if (isNarrowOrPortrait) 175f else 135f) && availWidthDp >= 160f

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center
    ) {
        if (isNarrowOrPortrait && !isShortStrip) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WeatherConditionIcon(
                    weatherId = weather.weatherId,
                    isNight = isNightPeriod,
                    modifier = Modifier.size(iconDp)
                )
                Text(
                    text = "${weather.tempCelsius.roundToInt()}°",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = tempFontSp.sp,
                        fontWeight = FontWeight.Light,
                        shadow = textShadow
                    ),
                    color = palette.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = weather.weatherDescription,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = (16f * scale).coerceIn(13f, 24f).sp,
                    shadow = textShadow
                ),
                color = palette.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = strings.highLowFmt(
                    weather.tempMaxCelsius.roundToInt(),
                    weather.tempMinCelsius.roundToInt()
                ),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = (12f * scale).coerceIn(10f, 16f).sp,
                    shadow = textShadow
                ),
                color = palette.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isShortStrip) 10.dp else 14.dp)
            ) {
                WeatherConditionIcon(
                    weatherId = weather.weatherId,
                    isNight = isNightPeriod,
                    modifier = Modifier.size(iconDp)
                )

                Text(
                    text = "${weather.tempCelsius.roundToInt()}°",
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = tempFontSp.sp,
                        fontWeight = FontWeight.Light,
                        shadow = textShadow
                    ),
                    color = palette.primary
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = weather.weatherDescription,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = ((if (isShortStrip) 16f else 20f) * scale).coerceIn(13f, 26f).sp,
                            shadow = textShadow
                        ),
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isShortStrip) {
                        Text(
                            text = strings.feelsLikeFmt(weather.feelsLikeCelsius.roundToInt()),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (13.5f * scale).coerceIn(10.5f, 18f).sp,
                                shadow = textShadow
                            ),
                            color = palette.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = strings.highLowFmt(
                            weather.tempMaxCelsius.roundToInt(),
                            weather.tempMinCelsius.roundToInt()
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (12.5f * scale).coerceIn(10f, 17f).sp,
                            shadow = textShadow
                        ),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showDetailPills) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniMetricPill(
                    icon = Icons.Rounded.WaterDrop,
                    label = strings.humidityFmt(weather.humidityPercent),
                    palette = palette,
                    scale = scale
                )
                MiniMetricPill(
                    icon = Icons.Rounded.Air,
                    label = strings.windFmt(windKmh, windCompass),
                    palette = palette,
                    scale = scale
                )
            }
        }
    }
}

@Composable
private fun HourlyForecastWidgetContent(
    weather: WeatherSnapshot?,
    use24HourClock: Boolean,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    if (weather == null || weather.hourlyForecast.isEmpty()) {
        AwaitingTelemetryBox(strings.awaitingWeatherData, palette)
        return
    }

    val isVerticalList = availWidthDp < 185f && availHeightDp >= 170f
    val maxColumns = (availWidthDp / 68f).roundToInt().coerceIn(2, 8)
    val visiblePoints = weather.hourlyForecast.take(if (isVerticalList) 6 else maxColumns)
    val zoneOffset = remember(weather.timezoneOffsetSec) {
        ZoneOffset.ofTotalSeconds(weather.timezoneOffsetSec.coerceIn(-64_800, 64_800))
    }
    val pattern = if (use24HourClock) "HH:mm" else "ha"
    val minTemp = visiblePoints.minOfOrNull { it.tempCelsius } ?: 0.0
    val maxTemp = visiblePoints.maxOfOrNull { it.tempCelsius } ?: 1.0
    val tempSpan = (maxTemp - minTemp).coerceAtLeast(1.0)
    val showHeader = availHeightDp >= 112f
    val showBarAndPrecip = availHeightDp >= 132f

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showHeader) {
            WidgetSectionHeader(
                icon = Icons.Rounded.WbSunny,
                title = strings.upcomingHoursHeader,
                palette = palette,
                scale = scale
            )
        }

        if (isVerticalList) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                visiblePoints.forEach { point ->
                    val timeLabel = remember(point.timestampSec, zoneOffset, pattern, locale) {
                        Instant.ofEpochSecond(point.timestampSec)
                            .atOffset(zoneOffset)
                            .format(DateTimeFormatter.ofPattern(pattern, locale))
                    }
                    val isForecastNight = remember(point.timestampSec, weather.sunriseTimestampSec, weather.sunsetTimestampSec, weather.timezoneOffsetSec) {
                        if (point.iconCode.endsWith("n")) true
                        else if (point.iconCode.endsWith("d")) false
                        else computeSolarLocalSeconds(
                            nowEpochSec = point.timestampSec,
                            sunriseTimestampSec = weather.sunriseTimestampSec,
                            sunsetTimestampSec = weather.sunsetTimestampSec,
                            timezoneOffsetSec = weather.timezoneOffsetSec
                        ).isNight
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.045f))
                            .border(0.5.dp, AmbientColors.GlassBorder.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = (11f * scale).sp),
                            color = palette.secondary,
                            maxLines = 1
                        )
                        WeatherConditionIcon(
                            weatherId = point.weatherId,
                            isNight = isForecastNight,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "${point.tempCelsius.roundToInt()}°",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = (13.5f * scale).sp),
                            color = palette.primary
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                visiblePoints.forEach { point ->
                    val timeLabel = remember(point.timestampSec, zoneOffset, pattern, locale) {
                        Instant.ofEpochSecond(point.timestampSec)
                            .atOffset(zoneOffset)
                            .format(DateTimeFormatter.ofPattern(pattern, locale))
                    }
                    val isForecastNight = remember(point.timestampSec, weather.sunriseTimestampSec, weather.sunsetTimestampSec, weather.timezoneOffsetSec) {
                        if (point.iconCode.endsWith("n")) {
                            true
                        } else if (point.iconCode.endsWith("d")) {
                            false
                        } else {
                            computeSolarLocalSeconds(
                                nowEpochSec = point.timestampSec,
                                sunriseTimestampSec = weather.sunriseTimestampSec,
                                sunsetTimestampSec = weather.sunsetTimestampSec,
                                timezoneOffsetSec = weather.timezoneOffsetSec
                            ).isNight
                        }
                    }
                    val relativeTempFraction = ((point.tempCelsius - minTemp) / tempSpan)
                        .toFloat()
                        .coerceIn(0.22f, 1f)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.045f))
                            .border(0.5.dp, AmbientColors.GlassBorder.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = (11f * scale).coerceIn(9.5f, 14f).sp),
                            color = palette.secondary,
                            maxLines = 1
                        )
                        WeatherConditionIcon(
                            weatherId = point.weatherId,
                            isNight = isForecastNight,
                            modifier = Modifier.size((26f * scale).coerceIn(18f, 36f).dp)
                        )
                        Text(
                            text = "${point.tempCelsius.roundToInt()}°",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = (14.5f * scale).coerceIn(11.5f, 19f).sp),
                            color = palette.primary
                        )
                        if (showBarAndPrecip) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(relativeTempFraction)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(Brush.horizontalGradient(listOf(palette.accent, palette.warm)))
                                )
                            }
                            val precipText = when {
                                point.snowMm >= 0.1 -> "%.1fcm".format(point.snowMm / 10.0)
                                point.rainMm >= 0.1 -> "%.1fmm".format(point.rainMm)
                                (point.precipitationProbability * 100).roundToInt() >= 15 ->
                                    "${(point.precipitationProbability * 100).roundToInt()}%"
                                else -> ""
                            }
                            Text(
                                text = precipText,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = (10f * scale).coerceIn(8.5f, 13f).sp),
                                color = palette.accent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RainPerMinuteWidgetContent(
    weather: WeatherSnapshot?,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    if (weather == null) {
        AwaitingTelemetryBox(strings.awaitingWeatherData, palette)
        return
    }

    val curve = weather.minutelyRain
    val currentPoint = curve.firstOrNull()
    val currentMmMin = currentPoint?.mmPerMinute ?: ((weather.rain1hMm ?: 0.0) / 60.0)
    val currentMmHr = currentPoint?.precipMmPerHour ?: (weather.rain1hMm ?: 0.0)
    val peakPoint = curve.maxByOrNull { it.precipMmPerHour }
    val peakMmHr = (peakPoint?.precipMmPerHour ?: 0.0).coerceAtLeast(currentMmHr)
    val maxScaleMmHr = peakMmHr.coerceAtLeast(2.5)
    val showersMm = weather.extendedMetrics?.currentShowersMm ?: 0.0
    val showHeader = availHeightDp >= 115f
    val showStatsRow = availHeightDp >= 135f
    val showCheckpointsRow = availHeightDp >= 175f && availWidthDp >= 215f && weather.minutely15Steps.isNotEmpty()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showHeader) {
            WidgetSectionHeader(
                icon = Icons.Rounded.Umbrella,
                title = WeatherWidgetKind.RAIN_PER_MINUTE.title(locale),
                trailing = if (peakMmHr > 0.05 && peakPoint != null) {
                    strings.rainPeakFmt(peakPoint.minuteOffset, peakPoint.mmPerMinute)
                } else {
                    strings.dryNextHour
                },
                palette = palette,
                scale = scale
            )
        }

        if (showStatsRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (availWidthDp >= 180f) {
                    TelemetryStatCell(
                        label = strings.rainRatePerMinLabel,
                        value = "%.3f mm/m".format(currentMmMin),
                        palette = palette,
                        scale = scale,
                        modifier = Modifier.weight(1f)
                    )
                }
                TelemetryStatCell(
                    label = strings.rainRatePerHourLabel,
                    value = "%.1f mm/h".format(currentMmHr),
                    palette = palette,
                    scale = scale,
                    modifier = Modifier.weight(1f)
                )
                if (availWidthDp >= 265f) {
                    TelemetryStatCell(
                        label = "${strings.rain1hLabel} / ${strings.showersLabel}",
                        value = "%.1f / %.1f mm".format(weather.rain1hMm ?: 0.0, showersMm),
                        palette = palette,
                        scale = scale,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 60-minute rain-by-minute bar chart
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.25f))
                .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val chartW = size.width
                val chartH = size.height
                if (chartW <= 0f || chartH <= 0f) return@Canvas

                listOf(0.5f, 0.98f).forEach { frac ->
                    val y = chartH * frac
                    drawLine(
                        color = palette.muted.copy(alpha = 0.22f),
                        start = Offset(0f, y),
                        end = Offset(chartW, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val barCount = curve.size.coerceAtLeast(60)
                val stepW = chartW / barCount.toFloat()
                val barW = (stepW * 0.72f).coerceAtLeast(1.5f)
                for (i in 0 until barCount) {
                    val mmHr = curve.getOrNull(i)?.precipMmPerHour ?: 0.0
                    val ratio = (mmHr / maxScaleMmHr).toFloat().coerceIn(0f, 1f)
                    val h = (chartH * ratio).coerceAtLeast(2.dp.toPx())
                    val barColor = when {
                        mmHr <= 0.01 -> palette.accent.copy(alpha = 0.20f)
                        mmHr < 2.5 -> palette.accent.copy(alpha = 0.78f)
                        else -> palette.warm
                    }
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(i * stepW + (stepW - barW) / 2f, chartH - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val markers = if (availWidthDp < 210f) listOf("0m", "+30m", "+60m") else listOf("0m", "+15m", "+30m", "+45m", "+60m")
                markers.forEach { marker ->
                    Text(
                        text = marker,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = (9.5f * scale).sp),
                        color = palette.muted
                    )
                }
            }
        }

        if (showCheckpointsRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                weather.minutely15Steps.take(4).forEachIndexed { idx, step ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${if (idx == 0) "0m" else "+${idx * 15}m"}: %.1fmm".format(step.precipMm),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = (10f * scale).sp),
                            color = if (step.precipMm > 0.05) palette.accent else palette.secondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SnowFrostWidgetContent(
    weather: WeatherSnapshot?,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    if (weather == null) {
        AwaitingTelemetryBox(strings.awaitingWeatherData, palette)
        return
    }

    val ext = weather.extendedMetrics
    val snowfallRateCmH = (ext?.currentSnowfallCm?.times(4.0))
        ?: ((weather.snow1hMm ?: 0.0) / 10.0)
    val snowDepthCm = ext?.snowDepthCm ?: 0.0
    val snow24hCm = ext?.todaySnowfallSumCm ?: 0.0
    val freezingLevelM = ext?.freezingLevelMeters
    val dewPoint = ext?.dewPointCelsius ?: weather.tempCelsius
    val frostLabel = when {
        weather.tempCelsius <= 0.5 || snowfallRateCmH > 0.0 || snowDepthCm > 0.1 -> strings.frostHigh
        weather.tempCelsius <= 3.0 || dewPoint <= 0.5 -> strings.frostModerate
        else -> strings.frostNone
    }

    val cells = listOf(
        StatCellData(strings.snowfallRateLabel, "%.2f cm/h".format(snowfallRateCmH)),
        StatCellData(strings.snowDepthLabel, "%.1f cm".format(snowDepthCm)),
        StatCellData(strings.freezingLevelLabel, freezingLevelM?.let { "${it.roundToInt()} m" } ?: "--"),
        StatCellData(strings.snow1h3hLabel, "%.1f / %.1f mm".format(weather.snow1hMm ?: 0.0, weather.snow3hMm ?: 0.0)),
        StatCellData(strings.snow24hLabel, "%.1f cm".format(snow24hCm)),
        StatCellData(strings.frostRiskLabel, frostLabel)
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (availHeightDp >= 100f) {
            WidgetSectionHeader(
                icon = Icons.Rounded.AcUnit,
                title = WeatherWidgetKind.SNOW_FROST.title(locale),
                trailing = frostLabel,
                palette = palette,
                scale = scale
            )
        }
        AdaptiveTelemetryGrid(
            cells = cells,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp - if (availHeightDp >= 100f) 24f else 0f,
            palette = palette,
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}

@Composable
private fun WindCompassWidgetContent(
    weather: WeatherSnapshot?,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    if (weather == null) {
        AwaitingTelemetryBox(strings.awaitingWeatherData, palette)
        return
    }

    val windKmh = weather.windSpeedMs * 3.6
    val gustKmh = (weather.windGustMs ?: (weather.windSpeedMs * 1.4)) * 3.6
    val compass = formatWindCompass(weather.windDeg, locale)
    val beaufort = formatBeaufortLabel(windKmh, locale)
    val peakTodayKmh = weather.extendedMetrics?.todayWindGustMaxKmh
        ?: weather.extendedMetrics?.todayWindMaxKmh
    val isPortraitStack = availWidthDp < 225f || availHeightDp > availWidthDp * 1.12f
    val showHeader = availHeightDp >= 112f
    val dialSizeDp = if (isPortraitStack) {
        (minOf(availWidthDp * 0.56f, availHeightDp * 0.36f) * scale).coerceIn(58f, 148f).dp
    } else {
        (minOf(availHeightDp * 0.62f, availWidthDp * 0.34f) * scale).coerceIn(56f, 144f).dp
    }

    val compassDial: @Composable () -> Unit = {
        Box(
            modifier = Modifier.size(dialSizeDp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension * 0.45f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    color = palette.muted.copy(alpha = 0.25f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                for (tick in 0 until 12) {
                    val angleRad = Math.toRadians(tick * 30.0)
                    val innerR = if (tick % 3 == 0) radius * 0.78f else radius * 0.88f
                    drawLine(
                        color = if (tick % 3 == 0) palette.secondary else palette.muted.copy(alpha = 0.5f),
                        start = Offset(
                            center.x + (cos(angleRad) * innerR).toFloat(),
                            center.y + (sin(angleRad) * innerR).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(angleRad) * radius).toFloat(),
                            center.y + (sin(angleRad) * radius).toFloat()
                        ),
                        strokeWidth = if (tick % 3 == 0) 2.2.dp.toPx() else 1.2.dp.toPx()
                    )
                }

                val bearingRad = (weather.windDeg - 90.0) * PI / 180.0
                val tip = Offset(
                    center.x + (cos(bearingRad) * radius * 0.82f).toFloat(),
                    center.y + (sin(bearingRad) * radius * 0.82f).toFloat()
                )
                val tail = Offset(
                    center.x - (cos(bearingRad) * radius * 0.62f).toFloat(),
                    center.y - (sin(bearingRad) * radius * 0.62f).toFloat()
                )
                drawLine(
                    color = palette.accent,
                    start = tail,
                    end = tip,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = palette.warm,
                    radius = 4.5.dp.toPx(),
                    center = tip
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = compass,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (13.5f * scale).coerceIn(11f, 18f).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.primary
                )
                Text(
                    text = "${weather.windDeg}°",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = (9.5f * scale).sp),
                    color = palette.muted
                )
            }
        }
    }

    val windCells = listOfNotNull(
        StatCellData(strings.windSpeedLabel, "${windKmh.roundToInt()} km/h"),
        StatCellData(strings.windGustsLabel, "${gustKmh.roundToInt()} km/h"),
        if (availHeightDp >= 130f) {
            StatCellData(
                strings.dailyPeakWindLabel,
                peakTodayKmh?.let { "${it.roundToInt()} km/h" } ?: "${gustKmh.roundToInt()} km/h"
            )
        } else null
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (showHeader) {
            WidgetSectionHeader(
                icon = Icons.Rounded.Air,
                title = WeatherWidgetKind.WIND_COMPASS.title(locale),
                trailing = beaufort,
                palette = palette,
                scale = scale
            )
        }

        if (isPortraitStack) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                compassDial()
                AdaptiveTelemetryGrid(
                    cells = windCells,
                    availWidthDp = availWidthDp,
                    availHeightDp = (availHeightDp - dialSizeDp.value - 36f).coerceAtLeast(48f),
                    palette = palette,
                    scale = scale,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                compassDial()
                AdaptiveTelemetryGrid(
                    cells = windCells,
                    availWidthDp = (availWidthDp - dialSizeDp.value - 10f).coerceAtLeast(80f),
                    availHeightDp = availHeightDp - if (showHeader) 24f else 0f,
                    palette = palette,
                    scale = scale,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AirQualityPollenWidgetContent(
    weather: WeatherSnapshot?,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    val aqi = weather?.airQuality
    if (weather == null || aqi == null) {
        AwaitingTelemetryBox(strings.awaitingWeatherData, palette)
        return
    }

    val mainAqiValue = aqi.europeanAqi ?: aqi.openWeatherAqi?.times(20)
    val aqiCategory = strings.aqiLevelLabel(mainAqiValue)
    val aqiColor = when {
        mainAqiValue == null -> palette.muted
        mainAqiValue <= 20 -> palette.good
        mainAqiValue <= 40 -> palette.accent
        mainAqiValue <= 60 -> palette.warm
        else -> palette.danger
    }

    val pollenEntries = listOfNotNull(
        aqi.grassPollen?.takeIf { it > 0.5 }?.let { "${strings.grassPollenLabel}: ${it.roundToInt()}" },
        aqi.birchPollen?.takeIf { it > 0.5 }?.let { "${strings.birchPollenLabel}: ${it.roundToInt()}" },
        aqi.alderPollen?.takeIf { it > 0.5 }?.let { "${strings.alderPollenLabel}: ${it.roundToInt()}" },
        aqi.olivePollen?.takeIf { it > 0.5 }?.let { "${strings.olivePollenLabel}: ${it.roundToInt()}" },
        aqi.mugwortPollen?.takeIf { it > 0.5 }?.let { "${strings.mugwortPollenLabel}: ${it.roundToInt()}" },
        aqi.ragweedPollen?.takeIf { it > 0.5 }?.let { "${strings.ragweedPollenLabel}: ${it.roundToInt()}" }
    )
    val pollutantCells = listOf(
        StatCellData("PM2.5", aqi.pm25?.let { "%.1f".format(it) } ?: "--"),
        StatCellData("PM10", aqi.pm10?.let { "%.1f".format(it) } ?: "--"),
        StatCellData("O₃", aqi.ozone?.let { "%.0f".format(it) } ?: "--"),
        StatCellData("NO₂", aqi.no2?.let { "%.1f".format(it) } ?: "--"),
        StatCellData("SO₂", aqi.so2?.let { "%.1f".format(it) } ?: "--"),
        StatCellData("CO", aqi.co?.let { "%.0f".format(it) } ?: "--"),
        StatCellData(strings.dustLabel, aqi.dust?.let { "%.0f μg".format(it) } ?: "--")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WidgetSectionHeader(
            icon = Icons.Rounded.Masks,
            title = WeatherWidgetKind.AIR_QUALITY_POLLEN.title(locale),
            trailing = aqiCategory,
            trailingColor = aqiColor,
            palette = palette,
            scale = scale
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(aqiColor.copy(alpha = 0.20f))
                    .border(1.dp, aqiColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "EAQI ${aqi.europeanAqi ?: "--"}",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = (14f * scale).sp),
                    color = palette.primary
                )
            }
            if (availWidthDp >= 210f) {
                TelemetryStatCell(
                    label = "US AQI",
                    value = aqi.usAqi?.toString() ?: "--",
                    palette = palette,
                    scale = scale
                )
            }
            if (availWidthDp >= 290f) {
                TelemetryStatCell(
                    label = "OWM (1-5)",
                    value = aqi.openWeatherAqi?.let { "$it / 5" } ?: "--",
                    palette = palette,
                    scale = scale
                )
            }
        }

        AdaptiveTelemetryGrid(
            cells = pollutantCells,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            palette = palette,
            scale = scale,
            scrollable = false,
            modifier = Modifier.fillMaxWidth()
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${strings.pollenLabel}:",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = (11f * scale).sp),
                color = palette.muted,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            if (pollenEntries.isEmpty()) {
                Text(
                    text = strings.noSignificantPollen,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = (11f * scale).sp),
                    color = palette.good
                )
            } else {
                pollenEntries.forEach { entry ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.warm.copy(alpha = 0.18f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$entry g/m³",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = (10.5f * scale).sp),
                            color = palette.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AtmospherePressureWidgetContent(
    weather: WeatherSnapshot?,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    if (weather == null) {
        AwaitingTelemetryBox(strings.awaitingWeatherData, palette)
        return
    }

    val ext = weather.extendedMetrics
    val mslPressure = weather.seaLevelPressureHpa ?: ext?.pressureMslHpa?.roundToInt() ?: weather.pressureHpa
    val surfacePressure = weather.groundLevelPressureHpa ?: ext?.surfacePressureHpa?.roundToInt()
    val visibilityKm = weather.visibilityMeters?.let { it / 1000.0 }
    val cloudLow = ext?.cloudLowPercent ?: weather.cloudCoveragePercent
    val cloudMid = ext?.cloudMidPercent ?: weather.cloudCoveragePercent
    val cloudHigh = ext?.cloudHighPercent ?: weather.cloudCoveragePercent
    val cells = listOf(
        StatCellData(strings.dewPointLabel, ext?.dewPointCelsius?.let { "%.1f°C".format(it) } ?: "--"),
        StatCellData(strings.seaLevelLabel, "$mslPressure hPa"),
        StatCellData(strings.surfaceLabel, surfacePressure?.let { "$it hPa" } ?: "--"),
        StatCellData(strings.visibilityLabel, visibilityKm?.let { "%.1f km".format(it) } ?: "--")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WidgetSectionHeader(
            icon = Icons.Rounded.Compress,
            title = WeatherWidgetKind.ATMOSPHERE_PRESSURE.title(locale),
            trailing = "$mslPressure hPa",
            palette = palette,
            scale = scale
        )

        AdaptiveTelemetryGrid(
            cells = cells,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            palette = palette,
            scale = scale,
            scrollable = false,
            modifier = Modifier.fillMaxWidth()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.24f))
                .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "${strings.cloudLayersLabel} (${weather.cloudCoveragePercent}%)",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = (11f * scale).sp),
                color = palette.secondary
            )
            CloudLayerProgressRow(strings.cloudLowLabel, cloudLow, palette.accent, palette, scale)
            CloudLayerProgressRow(strings.cloudMidLabel, cloudMid, palette.warm, palette, scale)
            CloudLayerProgressRow(strings.cloudHighLabel, cloudHigh, palette.secondary, palette, scale)
        }
    }
}

@Composable
private fun CloudLayerProgressRow(
    label: String,
    percent: Int,
    barColor: Color,
    palette: WidgetTintPalette,
    scale: Float
) {
    val safePct = percent.coerceIn(0, 100)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = (10.5f * scale).sp),
            color = palette.muted,
            modifier = Modifier.width(42.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(safePct / 100f)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
        Text(
            text = "$safePct%",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = (10.5f * scale).sp),
            color = palette.primary,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun SunMoonUvWidgetContent(
    weather: WeatherSnapshot?,
    nowMillis: Long,
    use24HourClock: Boolean,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    if (weather == null) {
        AwaitingTelemetryBox(strings.awaitingWeatherData, palette)
        return
    }

    val nowSec = nowMillis / 1000L
    val solar = remember(nowSec / 30L, weather.sunriseTimestampSec, weather.sunsetTimestampSec, weather.timezoneOffsetSec) {
        computeSolarLocalSeconds(
            nowEpochSec = nowSec,
            sunriseTimestampSec = weather.sunriseTimestampSec,
            sunsetTimestampSec = weather.sunsetTimestampSec,
            timezoneOffsetSec = weather.timezoneOffsetSec
        )
    }
    val daySpanSec = (solar.sunsetSec - solar.sunriseSec).coerceAtLeast(3600)
    val solarProgress = if (solar.isNight) {
        if (solar.nowSec >= solar.sunsetSec) 1f else 0f
    } else {
        ((solar.nowSec - solar.sunriseSec).toFloat() / daySpanSec.toFloat()).coerceIn(0f, 1f)
    }
    val zoneOffset = ZoneOffset.ofTotalSeconds(weather.timezoneOffsetSec.coerceIn(-64_800, 64_800))
    val timePattern = DateTimeFormatter.ofPattern(if (use24HourClock) "HH:mm" else "h:mm a", locale)
    val sunriseStr = if (weather.sunriseTimestampSec > 0L) {
        Instant.ofEpochSecond(weather.sunriseTimestampSec).atOffset(zoneOffset).format(timePattern)
    } else "06:00"
    val sunsetStr = if (weather.sunsetTimestampSec > 0L) {
        Instant.ofEpochSecond(weather.sunsetTimestampSec).atOffset(zoneOffset).format(timePattern)
    } else "18:00"

    val moon = remember(nowSec / 3600L) { computeMoonPhaseInfo(nowSec) }
    val ext = weather.extendedMetrics
    val uvNow = ext?.uvIndex ?: 0.0
    val uvMax = ext?.todayUvMax ?: uvNow
    val daylightHrs = (ext?.todayDaylightSeconds ?: daySpanSec.toDouble()) / 3600.0
    val radiation = ext?.shortwaveRadiationWm2
    val arcHeightDp = (availHeightDp * 0.28f * scale).coerceIn(42f, 92f).dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (availHeightDp >= 110f) {
            WidgetSectionHeader(
                icon = Icons.Rounded.WbSunny,
                title = WeatherWidgetKind.SUN_MOON_UV.title(locale),
                trailing = "${strings.uvIndexLabel} %.1f (${strings.uvRiskLabel(uvNow)})".format(uvNow),
                palette = palette,
                scale = scale
            )
        }

        // Solar Horizon Arc
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(arcHeightDp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.24f))
                .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val baseY = h * 0.78f
                drawLine(
                    color = palette.muted.copy(alpha = 0.35f),
                    start = Offset(0f, baseY),
                    end = Offset(w, baseY),
                    strokeWidth = 1.dp.toPx()
                )
                val arcPath = Path().apply {
                    moveTo(w * 0.06f, baseY)
                    quadraticTo(w * 0.5f, h * 0.04f, w * 0.94f, baseY)
                }
                drawPath(
                    path = arcPath,
                    color = palette.warm.copy(alpha = 0.45f),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                )

                val t = solarProgress
                val x = (1f - t) * (1f - t) * (w * 0.06f) +
                    2f * (1f - t) * t * (w * 0.5f) +
                    t * t * (w * 0.94f)
                val y = (1f - t) * (1f - t) * baseY +
                    2f * (1f - t) * t * (h * 0.04f) +
                    t * t * baseY
                drawCircle(
                    color = palette.warm.copy(alpha = 0.30f),
                    radius = 10.dp.toPx(),
                    center = Offset(x, y)
                )
                drawCircle(
                    color = if (solar.isNight) palette.muted else palette.warm,
                    radius = 5.5.dp.toPx(),
                    center = Offset(x, y)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (availWidthDp < 230f) sunriseStr else "${strings.sunriseLabel} $sunriseStr",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = (9.5f * scale).sp),
                    color = palette.secondary
                )
                if (availWidthDp >= 250f) {
                    Text(
                        text = "${strings.daylightLabel} %.1fh".format(daylightHrs),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = (9.5f * scale).sp),
                        color = palette.muted
                    )
                }
                Text(
                    text = if (availWidthDp < 230f) sunsetStr else "${strings.sunsetLabel} $sunsetStr",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = (9.5f * scale).sp),
                    color = palette.secondary
                )
            }
        }

        if (availWidthDp >= 270f) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TelemetryStatCell(
                    label = strings.uvMaxLabel,
                    value = "%.1f (${strings.uvRiskLabel(uvMax)})".format(uvMax),
                    palette = palette,
                    scale = scale,
                    modifier = Modifier.weight(1f)
                )
                TelemetryStatCell(
                    label = strings.solarRadiationLabel,
                    value = radiation?.let { "${it.roundToInt()} W/m²" } ?: "--",
                    palette = palette,
                    scale = scale,
                    modifier = Modifier.weight(1f)
                )
                MoonPhaseMiniCard(moon.phaseFraction, moon.label(locale), strings.illuminationFmt(moon.illuminationPercent), palette, scale, Modifier.weight(1.35f))
            }
        } else {
            AdaptiveTelemetryGrid(
                cells = listOf(
                    StatCellData(strings.uvMaxLabel, "%.1f (${strings.uvRiskLabel(uvMax)})".format(uvMax)),
                    StatCellData(strings.solarRadiationLabel, radiation?.let { "${it.roundToInt()} W/m²" } ?: "--")
                ),
                availWidthDp = availWidthDp,
                availHeightDp = availHeightDp,
                palette = palette,
                scale = scale,
                scrollable = false,
                modifier = Modifier.fillMaxWidth()
            )
            MoonPhaseMiniCard(moon.phaseFraction, moon.label(locale), strings.illuminationFmt(moon.illuminationPercent), palette, scale, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MoonPhaseMiniCard(
    phaseFraction: Double,
    moonLabel: String,
    illuminationText: String,
    palette: WidgetTintPalette,
    scale: Float,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.24f))
            .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MoonPhaseDisc(
            phaseFraction = phaseFraction,
            litColor = palette.warm,
            modifier = Modifier.size((26f * scale).coerceIn(20f, 34f).dp)
        )
        Column {
            Text(
                text = moonLabel,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = (11f * scale).sp,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = illuminationText,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = (10f * scale).sp),
                color = palette.muted,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun MoonPhaseDisc(
    phaseFraction: Double,
    litColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.46f
        val center = Offset(size.width / 2f, size.height / 2f)
        // Dark lunar base
        drawCircle(
            color = Color.White.copy(alpha = 0.14f),
            radius = r,
            center = center
        )
        // Approximate illuminated crescent / gibbous offset
        val shift = cos(phaseFraction * 2.0 * PI).toFloat()
        drawCircle(
            color = litColor.copy(alpha = 0.9f),
            radius = r,
            center = center
        )
        if (absDeltaFromFull(phaseFraction) > 0.04) {
            val shadowCenterOffset = if (phaseFraction < 0.5) -r * 0.55f * (1f + shift) else r * 0.55f * (1f + shift)
            drawCircle(
                color = Color(0xFF0A1428),
                radius = r * 0.96f,
                center = Offset(center.x + shadowCenterOffset * 0.6f, center.y)
            )
        }
        drawCircle(
            color = litColor.copy(alpha = 0.55f),
            radius = r,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

private fun absDeltaFromFull(phaseFraction: Double): Double =
    kotlin.math.abs(phaseFraction - 0.5)

@Composable
private fun DailyForecastWidgetContent(
    weather: WeatherSnapshot?,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    if (weather == null || weather.dailyForecast.isEmpty()) {
        AwaitingTelemetryBox(strings.awaitingWeatherData, palette)
        return
    }

    val days = weather.dailyForecast.take(7)
    val weekMin = days.minOf { it.tempMinCelsius }
    val weekMax = days.maxOf { it.tempMaxCelsius }
    val weekSpan = (weekMax - weekMin).coerceAtLeast(1.0)
    val zoneOffset = ZoneOffset.ofTotalSeconds(weather.timezoneOffsetSec.coerceIn(-64_800, 64_800))
    val dayFormatter = remember(locale) { DateTimeFormatter.ofPattern("EEE", locale) }
    val showPrecip = availWidthDp >= 245f
    val showRangeBar = availWidthDp >= 175f
    val compactDayCol = availWidthDp < 225f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (availHeightDp >= 115f) {
            WidgetSectionHeader(
                icon = Icons.Rounded.CalendarMonth,
                title = strings.weeklyOutlookHeader,
                palette = palette,
                scale = scale
            )
        }

        days.forEachIndexed { idx, day ->
            val label = if (idx == 0) {
                strings.todayLabel
            } else {
                Instant.ofEpochSecond(day.timestampSec)
                    .atOffset(zoneOffset)
                    .format(dayFormatter)
                    .replaceFirstChar { it.titlecase(locale) }
            }
            val startFrac = ((day.tempMinCelsius - weekMin) / weekSpan).toFloat().coerceIn(0f, 0.85f)
            val widthFrac = ((day.tempMaxCelsius - day.tempMinCelsius) / weekSpan).toFloat().coerceIn(0.12f, 1f - startFrac)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(horizontal = if (compactDayCol) 8.dp else 10.dp, vertical = 5.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compactDayCol) 5.dp else 8.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (12f * scale).coerceIn(10f, 15f).sp,
                        fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = palette.primary,
                    modifier = Modifier.width(if (compactDayCol) 38.dp else 50.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                WeatherConditionIcon(
                    weatherId = day.weatherId,
                    isNight = false,
                    modifier = Modifier.size((21f * scale).coerceIn(16f, 28f).dp)
                )

                if (showPrecip) {
                    Text(
                        text = when {
                            day.snowfallSumCm >= 0.2 -> "%.1fcm".format(day.snowfallSumCm)
                            day.precipProbabilityMax >= 15 -> "${day.precipProbabilityMax}%"
                            else -> ""
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = (10f * scale).sp),
                        color = palette.accent,
                        modifier = Modifier.width(36.dp),
                        maxLines = 1
                    )
                }

                Text(
                    text = "${day.tempMinCelsius.roundToInt()}°",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = (11.5f * scale).sp),
                    color = palette.muted,
                    modifier = Modifier.width(26.dp)
                )

                if (showRangeBar) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (startFrac > 0.01f) {
                                Spacer(modifier = Modifier.weight(startFrac))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(widthFrac)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(palette.accent, palette.warm)))
                            )
                            val tail = (1f - startFrac - widthFrac).coerceAtLeast(0f)
                            if (tail > 0.01f) {
                                Spacer(modifier = Modifier.weight(tail))
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Text(
                    text = "${day.tempMaxCelsius.roundToInt()}°",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (12f * scale).sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.primary,
                    modifier = Modifier.width(28.dp)
                )
            }
        }
    }
}

@Composable
private fun StormInstabilityWidgetContent(
    weather: WeatherSnapshot?,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float
) {
    val strings = rememberAppStrings()
    val locale = currentComposeLocale()
    if (weather == null) {
        AwaitingTelemetryBox(strings.awaitingWeatherData, palette)
        return
    }

    val ext = weather.extendedMetrics
    val cape = ext?.capeJoulesPerKg ?: 0.0
    val capeRating = strings.capeRiskLabel(cape)
    val cells = listOf(
        StatCellData(strings.stormEnergyCapeLabel, "${cape.roundToInt()} J/kg"),
        StatCellData(strings.precipHoursTodayLabel, ext?.todayPrecipHours?.let { "%.1f h".format(it) } ?: "--"),
        StatCellData(strings.precipTodayLabel, ext?.todayPrecipSumMm?.let { "%.1f mm".format(it) } ?: "--"),
        StatCellData(strings.elevationLabel, ext?.elevationMeters?.let { "${it.roundToInt()} m" } ?: "--")
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (availHeightDp >= 100f) {
            WidgetSectionHeader(
                icon = Icons.Rounded.Bolt,
                title = WeatherWidgetKind.STORM_INSTABILITY.title(locale),
                trailing = capeRating,
                trailingColor = if (cape >= 1000.0) palette.warm else palette.accent,
                palette = palette,
                scale = scale
            )
        }
        AdaptiveTelemetryGrid(
            cells = cells,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp - if (availHeightDp >= 100f) 24f else 0f,
            palette = palette,
            scale = scale,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )
    }
}

@Composable
private fun WidgetSectionHeader(
    icon: ImageVector,
    title: String,
    palette: WidgetTintPalette,
    scale: Float,
    trailing: String? = null,
    trailingColor: Color = palette.accent
) {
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size((15f * scale).coerceIn(12f, 20f).dp)
            )
            Text(
                text = title.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = (10.5f * scale).coerceIn(9f, 13.5f).sp,
                    letterSpacing = 0.65.sp
                ),
                color = palette.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!trailing.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(trailingColor.copy(alpha = 0.13f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = (10.5f * scale).coerceIn(9f, 13.5f).sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    ),
                    color = trailingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

internal data class StatCellData(
    val label: String,
    val value: String
)

internal fun chooseAdaptiveTelemetryColumns(
    availWidthDp: Float,
    availHeightDp: Float,
    itemCount: Int
): Int {
    if (itemCount <= 1) return 1
    return when {
        availWidthDp >= 380f && itemCount >= 4 && availHeightDp < availWidthDp * 0.55f -> 4
        availWidthDp >= 295f && itemCount == 3 -> 3
        availWidthDp >= 295f && itemCount >= 5 && availHeightDp >= 120f -> 3
        availWidthDp >= 165f -> 2
        else -> 1
    }.coerceAtMost(itemCount)
}

@Composable
private fun AdaptiveTelemetryGrid(
    cells: List<StatCellData>,
    availWidthDp: Float,
    availHeightDp: Float,
    palette: WidgetTintPalette,
    scale: Float,
    scrollable: Boolean = true,
    modifier: Modifier = Modifier
) {
    val cols = chooseAdaptiveTelemetryColumns(availWidthDp, availHeightDp, cells.size)
    val rows = remember(cells, cols) { cells.chunked(cols) }
    val colMod = if (scrollable) modifier.verticalScroll(rememberScrollState()) else modifier
    Column(
        modifier = colMod,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { rowCells ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (scrollable && rows.size * 54f <= availHeightDp) Modifier.weight(1f) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowCells.forEach { cell ->
                    TelemetryStatCell(
                        label = cell.label,
                        value = cell.value,
                        palette = palette,
                        scale = scale,
                        modifier = Modifier
                            .weight(1f)
                            .then(if (scrollable && rows.size * 54f <= availHeightDp) Modifier.fillMaxHeight() else Modifier)
                    )
                }
                repeat(cols - rowCells.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatCell(
    label: String,
    value: String,
    palette: WidgetTintPalette,
    scale: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.5.dp, AmbientColors.GlassBorder.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 6.5.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = (10f * scale).coerceIn(8.5f, 13f).sp),
            color = palette.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = (13.5f * scale).coerceIn(11f, 18f).sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = palette.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniMetricPill(
    icon: ImageVector,
    label: String,
    palette: WidgetTintPalette,
    scale: Float
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.5.dp, AmbientColors.GlassBorder.copy(alpha = 0.7f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size((14.5f * scale).coerceIn(12f, 19f).dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = (12f * scale).coerceIn(10.5f, 15.5f).sp,
                fontFeatureSettings = "tnum"
            ),
            color = palette.primary,
            maxLines = 1
        )
    }
}

@Composable
private fun AwaitingTelemetryBox(
    message: String,
    palette: WidgetTintPalette
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted
        )
    }
}
