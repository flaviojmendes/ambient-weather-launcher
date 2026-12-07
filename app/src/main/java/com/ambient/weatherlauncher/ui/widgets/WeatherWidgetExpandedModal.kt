package com.ambient.weatherlauncher.ui.widgets

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Masks
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ambient.weatherlauncher.data.model.AiScenePromptBuilder
import com.ambient.weatherlauncher.data.model.MiniWidgetVisualStyle
import com.ambient.weatherlauncher.data.model.MinutelyPrecipPoint
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.computeMoonPhaseInfo
import com.ambient.weatherlauncher.data.model.computeSeasonForLocation
import com.ambient.weatherlauncher.data.model.computeSolarLocalSeconds
import com.ambient.weatherlauncher.data.model.formatBeaufortLabel
import com.ambient.weatherlauncher.data.model.formatWindCompass
import com.ambient.weatherlauncher.ui.canvas.WeatherConditionIcon
import com.ambient.weatherlauncher.ui.canvas.WeatherSkyPalettes
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.ui.theme.rememberAppStrings
import com.ambient.weatherlauncher.viewmodel.DashboardUiState
import com.ambient.weatherlauncher.viewmodel.DeviceTelemetryReader
import com.ambient.weatherlauncher.viewmodel.rememberLifecycleDeviceTelemetry
import com.ambient.weatherlauncher.viewmodel.SensorFusionMath
import com.ambient.weatherlauncher.viewmodel.SensorNeed
import com.ambient.weatherlauncher.viewmodel.rememberLiveDeviceSensors
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class RainIntensityTier(val labelEn: String, val labelPtBr: String) {
    DRY("Dry", "Seco"),
    TRACE("Trace Mist", "Garôa Mínima"),
    LIGHT("Light Rain", "Chuva Fraca"),
    MODERATE("Moderate Rain", "Chuva Moderada"),
    HEAVY("Heavy Rain", "Chuva Forte"),
    TORRENTIAL("Downpour", "Torrencial");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

data class RainHourSummary(
    val currentMmPerMin: Double,
    val currentMmPerHour: Double,
    val peakMinuteOffset: Int,
    val peakMmPerMin: Double,
    val peakMmPerHour: Double,
    val total60mMm: Double,
    val wetMinutesCount: Int,
    val firstWetMinuteOffset: Int?,
    val lastWetMinuteOffset: Int?,
    val intensity: RainIntensityTier,
    val windowSummaryEn: String,
    val windowSummaryPt: String
) {
    fun windowSummary(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) windowSummaryPt else windowSummaryEn
}

object WeatherWidgetExpandedLogic {

    fun classifyRainTier(mmPerHour: Double): RainIntensityTier = when {
        mmPerHour < 0.05 -> RainIntensityTier.DRY
        mmPerHour < 0.4 -> RainIntensityTier.TRACE
        mmPerHour < 2.5 -> RainIntensityTier.LIGHT
        mmPerHour < 7.6 -> RainIntensityTier.MODERATE
        mmPerHour < 20.0 -> RainIntensityTier.HEAVY
        else -> RainIntensityTier.TORRENTIAL
    }

    fun summarizeRainHour(
        curve: List<MinutelyPrecipPoint>,
        rain1hMm: Double?
    ): RainHourSummary {
        val currentPoint = curve.firstOrNull()
        val currentMmMin = currentPoint?.mmPerMinute ?: ((rain1hMm ?: 0.0) / 60.0)
        val currentMmHr = currentPoint?.precipMmPerHour ?: (rain1hMm ?: 0.0)

        val peakPoint = curve.maxByOrNull { it.precipMmPerHour }
        val peakOffset = peakPoint?.minuteOffset ?: 0
        val peakMmHr = (peakPoint?.precipMmPerHour ?: 0.0).coerceAtLeast(currentMmHr)
        val peakMmMin = (peakPoint?.mmPerMinute ?: (peakMmHr / 60.0)).coerceAtLeast(currentMmMin)

        val total60m = if (curve.isNotEmpty()) {
            curve.sumOf { it.mmPerMinute }
        } else {
            (rain1hMm ?: 0.0).coerceAtLeast(0.0)
        }

        val wetIndices = curve.indices.filter { curve[it].precipMmPerHour >= 0.05 }
        val wetCount = wetIndices.size
        val firstWet = wetIndices.firstOrNull()?.let { curve[it].minuteOffset }
        val lastWet = wetIndices.lastOrNull()?.let { curve[it].minuteOffset }

        val (summaryEn, summaryPt) = when {
            wetCount == 0 && currentMmHr < 0.05 ->
                "Dry for the next 60 minutes" to "Sem chuva prevista nos próximos 60 min"
            wetCount >= 55 ->
                "Continuous precipitation through the hour" to "Precipitação contínua durante toda a hora"
            firstWet != null && firstWet <= 3 && lastWet != null && lastWet < 54 ->
                "Rain tapers off around +${lastWet + 1}m" to "Chuva diminui por volta de +${lastWet + 1} min"
            firstWet != null && firstWet > 3 ->
                "Precipitation arrives around +${firstWet}m" to "Chuva começa por volta de +${firstWet} min"
            else ->
                "$wetCount wet minutes expected this hour" to "$wetCount min com precipitação nesta hora"
        }

        return RainHourSummary(
            currentMmPerMin = currentMmMin,
            currentMmPerHour = currentMmHr,
            peakMinuteOffset = peakOffset,
            peakMmPerMin = peakMmMin,
            peakMmPerHour = peakMmHr,
            total60mMm = total60m,
            wetMinutesCount = wetCount,
            firstWetMinuteOffset = firstWet,
            lastWetMinuteOffset = lastWet,
            intensity = classifyRainTier(peakMmHr.coerceAtLeast(currentMmHr)),
            windowSummaryEn = summaryEn,
            windowSummaryPt = summaryPt
        )
    }

    fun classifyBarometricRegime(pressureHpa: Int, pt: Boolean): String = when {
        pressureHpa < 1002 -> if (pt) "Baixa Pressão (Instável / Ciclônico)" else "Low Pressure (Unsettled / Cyclonic)"
        pressureHpa <= 1020 -> if (pt) "Pressão Normal (Equilíbrio)" else "Normal Pressure (Steady)"
        else -> if (pt) "Alta Pressão (Anticiclônico / Estável)" else "High Pressure (Stable / Settled)"
    }

    fun classifyDewPointComfort(dewPointC: Double, pt: Boolean): String = when {
        dewPointC < 5.0 -> if (pt) "Ar Seco / Frio" else "Crisp / Dry Air"
        dewPointC < 12.0 -> if (pt) "Muito Confortável" else "Very Comfortable"
        dewPointC < 16.0 -> if (pt) "Confortável" else "Comfortable"
        dewPointC < 20.0 -> if (pt) "Umidade Perceptível" else "Slightly Humid"
        else -> if (pt) "Abafado" else "Muggy / Humid"
    }
}

@Composable
fun WeatherWidgetExpandedDialog(
    initialConfig: WeatherWidgetConfig,
    allWidgetConfigs: List<WeatherWidgetConfig>,
    uiState: DashboardUiState,
    nowMillis: Long,
    isNightPeriod: Boolean,
    onRequestStyle: (WeatherWidgetKind) -> Unit,
    onUpdateWeatherWidget: (WeatherWidgetConfig) -> Unit = {},
    onDismiss: () -> Unit
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val themeSpec = AmbientColors.currentSpec

    var activeKind by remember(initialConfig.kind) { mutableStateOf(initialConfig.kind) }
    var showTapAppPicker by remember { mutableStateOf(false) }
    val activeConfig = remember(activeKind, allWidgetConfigs, initialConfig) {
        allWidgetConfigs.firstOrNull { it.kind == activeKind }
            ?: if (initialConfig.kind == activeKind) initialConfig else activeKind.toDefaultConfig()
    }
    val palette = remember(activeConfig.contentTint, AmbientColors.activeTheme) { resolveTintPalette(activeConfig.contentTint) }
    val weather = uiState.weather
    val configuredTapApp = remember(activeConfig.tapAppKey, uiState.launchableApps) {
        resolveWeatherWidgetTapApp(activeConfig, uiState.launchableApps)
    }

    if (showTapAppPicker) {
        WeatherTapAppPickerDialog(
            widgetTitle = activeKind.title(locale),
            selectedAppKey = activeConfig.tapAppKey,
            installedApps = uiState.launchableApps,
            onSelectAppKey = { newKey ->
                onUpdateWeatherWidget(activeConfig.copy(tapAppKey = newKey))
            },
            onDismiss = { showTapAppPicker = false }
        )
        return
    }

    val sheetShape = RoundedCornerShape(themeSpec.cardCornerRadiusDp.coerceIn(14, 28).dp)

    Box(
        modifier = Modifier
            .zIndex(92f)
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .displayCutoutPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 980.dp)
                .heightIn(max = 690.dp)
                .clip(sheetShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            themeSpec.dialogSurfaceElevated.copy(alpha = 0.97f),
                            themeSpec.dialogSurface.copy(alpha = 0.98f)
                        )
                    )
                )
                .border(1.dp, themeSpec.specularBorderBrush, sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // ── Top Expanded Dossier Header ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accent.copy(alpha = 0.16f))
                            .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = expandedKindIcon(activeKind),
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = activeKind.title(locale),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val placeText = weather?.let {
                            if (it.countryCode.isNotBlank()) "${it.cityName}, ${it.countryCode}" else it.cityName
                        } ?: strings.locationPending
                        Text(
                            text = "$placeText • ${activeKind.description(locale)}",
                            style = MaterialTheme.typography.bodySmall,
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
                    if (supportsConfigurableTapApp(activeKind)) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.accent.copy(alpha = 0.14f))
                                .border(0.75.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
                                .clickable { showTapAppPicker = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = configuredTapApp?.label
                                    ?: if (pt) "App ao tocar" else "Tap app",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeContentDesc,
                            tint = AmbientColors.TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Module Switcher Strip across all 11 Telemetry Widgets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WeatherWidgetKind.entries
                    .filterNot {
                        it == WeatherWidgetKind.GMAIL_INBOX ||
                            it.isMiniSystemWidget
                    }
                    .forEach { kind ->
                    val selected = kind == activeKind
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) palette.accent.copy(alpha = 0.24f)
                                else Color.White.copy(alpha = 0.05f)
                            )
                            .border(
                                1.dp,
                                if (selected) palette.accent else AmbientColors.GlassBorder,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { activeKind = kind }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = expandedKindIcon(kind),
                            contentDescription = null,
                            tint = if (selected) palette.accent else palette.muted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = kind.title(locale),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) palette.primary else palette.secondary,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = AmbientColors.GlassBorder)
            Spacer(modifier = Modifier.height(12.dp))

            // ── Scrollable Detailed Telemetry Body ──
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (activeKind) {
                    WeatherWidgetKind.RAIN_PER_MINUTE -> ExpandedRainPerMinuteView(
                        weather = weather,
                        nowMillis = nowMillis,
                        use24Hour = uiState.settings.use24HourClock,
                        isNight = isNightPeriod,
                        palette = palette,
                        locale = locale
                    )

                    WeatherWidgetKind.HOURLY_FORECAST -> ExpandedHourlyView(
                        weather = weather,
                        use24Hour = uiState.settings.use24HourClock,
                        palette = palette,
                        locale = locale
                    )

                    WeatherWidgetKind.DAILY_FORECAST -> ExpandedDailyView(
                        weather = weather,
                        use24Hour = uiState.settings.use24HourClock,
                        palette = palette,
                        locale = locale
                    )

                    WeatherWidgetKind.WIND_COMPASS -> ExpandedWindView(
                        weather = weather,
                        use24Hour = uiState.settings.use24HourClock,
                        palette = palette,
                        locale = locale
                    )

                    WeatherWidgetKind.SNOW_FROST -> ExpandedSnowFrostView(
                        weather = weather,
                        use24Hour = uiState.settings.use24HourClock,
                        palette = palette,
                        locale = locale
                    )

                    WeatherWidgetKind.AIR_QUALITY_POLLEN -> ExpandedAirQualityView(
                        weather = weather,
                        palette = palette,
                        locale = locale
                    )

                    WeatherWidgetKind.ATMOSPHERE_PRESSURE -> ExpandedAtmosphereView(
                        weather = weather,
                        palette = palette,
                        locale = locale
                    )

                    WeatherWidgetKind.SUN_MOON_UV -> ExpandedSunMoonUvView(
                        weather = weather,
                        nowMillis = nowMillis,
                        use24Hour = uiState.settings.use24HourClock,
                        palette = palette,
                        locale = locale
                    )

                    WeatherWidgetKind.STORM_INSTABILITY -> ExpandedStormView(
                        weather = weather,
                        palette = palette,
                        locale = locale
                    )

                    WeatherWidgetKind.CURRENT_WEATHER -> ExpandedCurrentWeatherView(
                        weather = weather,
                        isNight = isNightPeriod,
                        palette = palette,
                        locale = locale,
                        onJumpToKind = { activeKind = it }
                    )

                    WeatherWidgetKind.CLOCK_DATE -> ExpandedClockView(
                        weather = weather,
                        nowMillis = nowMillis,
                        use24Hour = uiState.settings.use24HourClock,
                        palette = palette,
                        locale = locale
                    )

                    WeatherWidgetKind.GMAIL_INBOX,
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
                    WeatherWidgetKind.MINI_MOTION_GFORCE,
                    WeatherWidgetKind.ANDROID_STATUS_BAR,
                    WeatherWidgetKind.CALENDAR -> Unit
                }
            }
        }
    }
}

@Composable
private fun ExpandedRainPerMinuteView(
    weather: WeatherSnapshot?,
    nowMillis: Long,
    use24Hour: Boolean,
    isNight: Boolean,
    palette: WidgetTintPalette,
    locale: Locale
) {
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    if (weather == null) {
        ExpandedEmptyState(strings.awaitingWeatherData, palette)
        return
    }

    val curve = weather.minutelyRain
    val summary = remember(curve, weather.rain1hMm) {
        WeatherWidgetExpandedLogic.summarizeRainHour(curve, weather.rain1hMm)
    }
    val showersMm = weather.extendedMetrics?.currentShowersMm ?: 0.0
    val ext = weather.extendedMetrics
    val zoneOffset = remember(weather.timezoneOffsetSec) {
        ZoneOffset.ofTotalSeconds(weather.timezoneOffsetSec.coerceIn(-64_800, 64_800))
    }
    val timePattern = remember(use24Hour) {
        DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a", locale)
    }

    // Selected minute index when user scrubs or taps the 60-minute radar bar chart
    var selectedIdx by remember(weather.fetchedAtMillis) {
        mutableIntStateOf(
            curve.indices.maxByOrNull { curve[it].precipMmPerHour } ?: 0
        )
    }

    // 1. Live Hero Intensity Strip
    ResponsiveKpiFlow(maxWideColumns = 4) {
        ExpandedKpiCard(
            title = strings.rainRatePerMinLabel,
            primary = "%.3f mm/min".format(summary.currentMmPerMin),
            secondary = "%.1f mm/h • %s".format(summary.currentMmPerHour, summary.intensity.label(locale)),
            accent = palette.accent,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
        ExpandedKpiCard(
            title = if (pt) "Pico Previsto" else "Forecast Peak",
            primary = "%.3f mm/min".format(summary.peakMmPerMin),
            secondary = if (summary.peakMmPerHour >= 0.05) {
                if (pt) "em +${summary.peakMinuteOffset} min (%.1f mm/h)".format(summary.peakMmPerHour)
                else "at +${summary.peakMinuteOffset}m (%.1f mm/h)".format(summary.peakMmPerHour)
            } else {
                strings.dryNextHour
            },
            accent = palette.warm,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
        ExpandedKpiCard(
            title = if (pt) "Acumulado 60m" else "60-Min Total",
            primary = "%.2f mm".format(summary.total60mMm),
            secondary = "${summary.wetMinutesCount}/60 ${if (pt) "min úmidos" else "wet mins"}",
            accent = palette.accent,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
        ExpandedKpiCard(
            title = "${strings.rain1hLabel} / ${strings.showersLabel}",
            primary = "%.1f / %.1f mm".format(weather.rain1hMm ?: 0.0, weather.rain3hMm ?: showersMm),
            secondary = ext?.todayRainSumMm?.let {
                if (pt) "Hoje: %.1f mm (%.1fh)".format(it, ext.todayPrecipHours ?: 0.0)
                else "Today: %.1f mm (%.1fh)".format(it, ext.todayPrecipHours ?: 0.0)
            } ?: strings.humidityFmt(weather.humidityPercent),
            accent = palette.good,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
    }

    // Smart Window Status Banner
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.accent.copy(alpha = 0.14f))
            .border(1.dp, palette.accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Umbrella, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
            Text(
                text = summary.windowSummary(locale),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.primary
            )
        }
        Text(
            text = if (pt) "Arraste ou toque no gráfico abaixo para inspecionar cada minuto" else "Tap or drag across chart to inspect every minute",
            style = MaterialTheme.typography.bodySmall,
            color = palette.secondary
        )
    }

    // 2. Interactive 60-Minute Precipitation Bar + Cumulative Scrubber Chart
    val maxScaleMmHr = summary.peakMmPerHour.coerceAtLeast(2.5)
    val pointCount = curve.size.coerceAtLeast(60)
    val safeSelectedIdx = selectedIdx.coerceIn(0, pointCount - 1)
    val selectedPoint = curve.getOrNull(safeSelectedIdx)
    val cumulativeToSelected = remember(curve, safeSelectedIdx) {
        curve.take(safeSelectedIdx + 1).sumOf { it.mmPerMinute }
    }
    val selectedTimeLabel = remember(selectedPoint, safeSelectedIdx, nowMillis, zoneOffset, timePattern) {
        val ts = selectedPoint?.timestampSec ?: ((nowMillis / 1000L) + safeSelectedIdx * 60L)
        Instant.ofEpochSecond(ts).atOffset(zoneOffset).format(timePattern)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x66040A18))
            .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Active Scrubber Readout Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accent.copy(alpha = 0.20f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "+${selectedPoint?.minuteOffset ?: safeSelectedIdx}m • $selectedTimeLabel",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.accent
                    )
                }
                val selMmMin = selectedPoint?.mmPerMinute ?: 0.0
                val selMmHr = selectedPoint?.precipMmPerHour ?: 0.0
                Text(
                    text = "%.3f mm/min (%.2f mm/h)".format(selMmMin, selMmHr),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primary
                )
                Text(
                    text = WeatherWidgetExpandedLogic.classifyRainTier(selMmHr).label(locale),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.warm
                )
            }
            Text(
                text = if (pt) {
                    "Acum. até +${safeSelectedIdx}m: %.2f mm".format(cumulativeToSelected)
                } else {
                    "Cumul. by +${safeSelectedIdx}m: %.2f mm".format(cumulativeToSelected)
                },
                style = MaterialTheme.typography.labelMedium,
                color = palette.secondary
            )
        }

        val scrubAtX: (Float, Float) -> Unit = { xPos, totalWidth ->
            if (totalWidth > 1f) {
                val frac = (xPos / totalWidth).coerceIn(0f, 0.999f)
                selectedIdx = (frac * pointCount).toInt().coerceIn(0, pointCount - 1)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Y-axis reference scale labels
            Column(
                modifier = Modifier
                    .width(58.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("%.1f mm/h".format(maxScaleMmHr), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.muted, maxLines = 1)
                Text("%.1f".format(maxScaleMmHr * 0.5), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.muted, maxLines = 1)
                Text("0.0", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.muted, maxLines = 1)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(pointCount) {
                        detectTapGestures { offset ->
                            scrubAtX(offset.x, size.width.toFloat())
                        }
                    }
                    .pointerInput(pointCount) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            scrubAtX(change.position.x, size.width.toFloat())
                        }
                    }
            ) {
                val chartW = size.width
                val chartH = size.height
                if (chartW <= 0f || chartH <= 0f) return@Canvas

                listOf(0.05f, 0.5f, 0.98f).forEach { frac ->
                    val y = chartH * frac
                    drawLine(
                        color = palette.muted.copy(alpha = 0.24f),
                        start = Offset(0f, y),
                        end = Offset(chartW, y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                val stepW = chartW / pointCount.toFloat()
                val barW = (stepW * 0.72f).coerceAtLeast(2f)
                for (i in 0 until pointCount) {
                    val mmHr = curve.getOrNull(i)?.precipMmPerHour ?: 0.0
                    val ratio = (mmHr / maxScaleMmHr).toFloat().coerceIn(0f, 1f)
                    val h = (chartH * ratio).coerceAtLeast(3.dp.toPx())
                    val isSelected = i == safeSelectedIdx
                    val baseColor = when {
                        isSelected -> Color.White
                        mmHr <= 0.01 -> palette.accent.copy(alpha = 0.22f)
                        mmHr < 2.5 -> palette.accent.copy(alpha = 0.85f)
                        else -> palette.warm
                    }
                    drawRoundRect(
                        color = baseColor,
                        topLeft = Offset(i * stepW + (stepW - barW) / 2f, chartH - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                    )
                }

                // Vertical inspection cursor for the selected minute
                val selX = safeSelectedIdx * stepW + stepW / 2f
                drawLine(
                    color = palette.accent.copy(alpha = 0.85f),
                    start = Offset(selX, 0f),
                    end = Offset(selX, chartH),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 66.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("0m", "+10m", "+20m", "+30m", "+40m", "+50m", "+60m").forEach { marker ->
                Text(
                    text = marker,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                    color = palette.muted
                )
            }
        }
    }

    // 3. Detailed 15-Minute Hydrological Checkpoints (Rain, Showers, Wind, Freezing Level)
    if (weather.minutely15Steps.isNotEmpty()) {
        SectionSubTitle(
            title = if (pt) "Blocos de 15 Minutos (Detalhamento Hidrológico)" else "15-Minute Hydrological Breakdown",
            palette = palette
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            weather.minutely15Steps.take(4).forEachIndexed { idx, step ->
                val blockTime = Instant.ofEpochSecond(step.timestampSec).atOffset(zoneOffset).format(timePattern)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (idx == 0) "0m" else "+${idx * 15}m",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                        Text(text = blockTime, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    }
                    Text(
                        text = "%.2f mm".format(step.precipMm),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.primary
                    )
                    Text(
                        text = if (pt) {
                            "Chuva %.2f • Panc. %.2f".format(step.rainMm, step.showersMm)
                        } else {
                            "Rain %.2f • Showers %.2f".format(step.rainMm, step.showersMm)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                        color = palette.secondary
                    )
                    step.windSpeedKmh?.let { w ->
                        val g = step.windGustsKmh ?: w
                        Text(
                            text = "${w.roundToInt()}–${g.roundToInt()} km/h",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = palette.muted
                        )
                    }
                }
            }
        }
    }

    // 4. Upcoming 24h Rain Probability & Accumulation Strip
    if (weather.hourlyForecast.isNotEmpty()) {
        SectionSubTitle(
            title = if (pt) "Previsão de Chuva nas Próximas Horas" else "Upcoming Hourly Precipitation",
            palette = palette
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            weather.hourlyForecast.take(10).forEach { point ->
                val hrLabel = Instant.ofEpochSecond(point.timestampSec).atOffset(zoneOffset).format(timePattern)
                val probPct = (point.precipitationProbability * 100).roundToInt()
                Column(
                    modifier = Modifier
                        .width(92.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(hrLabel, style = MaterialTheme.typography.labelMedium, color = palette.secondary)
                    WeatherConditionIcon(weatherId = point.weatherId, isNight = isNight, modifier = Modifier.size(22.dp))
                    Text("${probPct}%", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.accent)
                    Text(
                        text = if (point.rainMm >= 0.05) "%.1f mm".format(point.rainMm) else "0.0 mm",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedHourlyView(
    weather: WeatherSnapshot?,
    use24Hour: Boolean,
    palette: WidgetTintPalette,
    locale: Locale
) {
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    if (weather == null || weather.hourlyForecast.isEmpty()) {
        ExpandedEmptyState(strings.awaitingWeatherData, palette)
        return
    }

    val points = weather.hourlyForecast.take(16)
    val zoneOffset = ZoneOffset.ofTotalSeconds(weather.timezoneOffsetSec.coerceIn(-64_800, 64_800))
    val timeFmt = DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h a", locale)
    var selectedSlot by remember { mutableIntStateOf(0) }
    val clampedSlot = selectedSlot.coerceIn(0, points.lastIndex)
    val focused = points[clampedSlot]

    val minT = points.minOf { it.tempCelsius }
    val maxT = points.maxOf { it.tempCelsius }
    val spanT = (maxT - minT).coerceAtLeast(1.0)

    ResponsiveKpiFlow(maxWideColumns = 3) {
        val focusedTime = Instant.ofEpochSecond(focused.timestampSec).atOffset(zoneOffset).format(timeFmt)
        ExpandedKpiCard(
            title = if (pt) "Horário Selecionado" else "Selected Hour",
            primary = "$focusedTime • ${focused.tempCelsius.roundToInt()}°C",
            secondary = focused.description.replaceFirstChar { it.titlecase(locale) },
            accent = palette.accent,
            palette = palette,
            modifier = Modifier.weight(1.3f)
        )
        ExpandedKpiCard(
            title = if (pt) "Precipitação" else "Precipitation",
            primary = "${(focused.precipitationProbability * 100).roundToInt()}%",
            secondary = if (focused.snowMm >= 0.1) "%.1f cm ${if (pt) "neve" else "snow"}".format(focused.snowMm / 10.0) else "%.1f mm".format(focused.rainMm),
            accent = palette.warm,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
        ExpandedKpiCard(
            title = "${strings.windSpeedLabel} / ${if (pt) "Umidade" else "Humidity"}",
            primary = "${(focused.windSpeedMs * 3.6).roundToInt()} km/h ${formatWindCompass(focused.windDeg, locale)}",
            secondary = strings.humidityFmt(focused.humidityPercent),
            accent = palette.good,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
    }

    // Smooth Temperature Trend Canvas
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(145.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x66040A18))
            .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (points.size < 2) return@Canvas
            val stepX = w / (points.size - 1).toFloat()
            val path = Path()
            val coords = points.mapIndexed { idx, p ->
                val x = idx * stepX
                val y = h - (((p.tempCelsius - minT) / spanT).toFloat() * (h * 0.72f) + h * 0.14f)
                Offset(x, y)
            }
            path.moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val cur = coords[i]
                val midX = (prev.x + cur.x) / 2f
                path.cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(listOf(palette.accent, palette.warm)),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            coords.forEachIndexed { idx, ptOffset ->
                val isSel = idx == clampedSlot
                drawCircle(
                    color = if (isSel) Color.White else palette.warm,
                    radius = if (isSel) 6.dp.toPx() else 3.5.dp.toPx(),
                    center = ptOffset
                )
            }
        }
    }

    // Selectable Hour Cards
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        points.forEachIndexed { idx, point ->
            val label = Instant.ofEpochSecond(point.timestampSec).atOffset(zoneOffset).format(timeFmt)
            val isSel = idx == clampedSlot
            val isNightHr = point.iconCode.endsWith("n")
            Column(
                modifier = Modifier
                    .width(98.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSel) palette.accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
                    .border(1.dp, if (isSel) palette.accent else AmbientColors.GlassBorder, RoundedCornerShape(14.dp))
                    .clickable { selectedSlot = idx }
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = palette.secondary)
                WeatherConditionIcon(weatherId = point.weatherId, isNight = isNightHr, modifier = Modifier.size(26.dp))
                Text("${point.tempCelsius.roundToInt()}°", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                Text("${(point.precipitationProbability * 100).roundToInt()}% • ${"%.1f".format(point.rainMm)}mm", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = palette.accent)
                Text("${(point.windSpeedMs * 3.6).roundToInt()} km/h", style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = palette.muted)
            }
        }
    }
}

@Composable
private fun ExpandedDailyView(
    weather: WeatherSnapshot?,
    use24Hour: Boolean,
    palette: WidgetTintPalette,
    locale: Locale
) {
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    if (weather == null || weather.dailyForecast.isEmpty()) {
        ExpandedEmptyState(strings.awaitingWeatherData, palette)
        return
    }

    val days = weather.dailyForecast.take(7)
    var selectedDayIdx by remember { mutableIntStateOf(0) }
    val safeIdx = selectedDayIdx.coerceIn(0, days.lastIndex)
    val selectedDay = days[safeIdx]

    val zoneOffset = ZoneOffset.ofTotalSeconds(weather.timezoneOffsetSec.coerceIn(-64_800, 64_800))
    val dayFmt = DateTimeFormatter.ofPattern("EEEE, d MMM", locale)
    val shortDayFmt = DateTimeFormatter.ofPattern("EEE d/M", locale)
    val timeFmt = DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a", locale)
    val weekMin = days.minOf { it.tempMinCelsius }
    val weekMax = days.maxOf { it.tempMaxCelsius }
    val weekSpan = (weekMax - weekMin).coerceAtLeast(1.0)

    // Highlight Dossier for Selected Day
    val selTitle = if (safeIdx == 0) {
        "${strings.todayLabel} • ${Instant.ofEpochSecond(selectedDay.timestampSec).atOffset(zoneOffset).format(dayFmt)}"
    } else {
        Instant.ofEpochSecond(selectedDay.timestampSec).atOffset(zoneOffset).format(dayFmt)
            .replaceFirstChar { it.titlecase(locale) }
    }
    val sunriseTxt = selectedDay.sunriseSec?.let {
        Instant.ofEpochSecond(it).atOffset(zoneOffset).format(timeFmt)
    } ?: "--"
    val sunsetTxt = selectedDay.sunsetSec?.let {
        Instant.ofEpochSecond(it).atOffset(zoneOffset).format(timeFmt)
    } ?: "--"

    ResponsiveKpiFlow(maxWideColumns = 3) {
        ExpandedKpiCard(
            title = selTitle,
            primary = "${selectedDay.tempMinCelsius.roundToInt()}° / ${selectedDay.tempMaxCelsius.roundToInt()}°",
            secondary = if (selectedDay.apparentMinCelsius != null && selectedDay.apparentMaxCelsius != null) {
                "${if (pt) "Sensação" else "Feels like"}: ${selectedDay.apparentMinCelsius.roundToInt()}°–${selectedDay.apparentMaxCelsius.roundToInt()}°"
            } else "",
            accent = palette.warm,
            palette = palette,
            modifier = Modifier.weight(1.3f)
        )
        ExpandedKpiCard(
            title = if (pt) "Precipitação & Neve" else "Precip & Snow",
            primary = "${selectedDay.precipProbabilityMax}% • ${"%.1f".format(selectedDay.precipSumMm)} mm",
            secondary = if (selectedDay.snowfallSumCm > 0.05) "%.1f cm ${if (pt) "neve" else "snow"}".format(selectedDay.snowfallSumCm) else "${strings.uvMaxLabel}: ${selectedDay.uvIndexMax?.let { "%.1f".format(it) } ?: "--"}",
            accent = palette.accent,
            palette = palette,
            modifier = Modifier.weight(1f)
        )
        ExpandedKpiCard(
            title = "${strings.windSpeedLabel} & Solar",
            primary = "${selectedDay.windMaxKmh?.roundToInt() ?: 0} / ${selectedDay.windGustsMaxKmh?.roundToInt() ?: 0} km/h",
            secondary = "${strings.sunriseLabel} $sunriseTxt • ${strings.sunsetLabel} $sunsetTxt",
            accent = palette.good,
            palette = palette,
            modifier = Modifier.weight(1.2f)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        days.forEachIndexed { idx, day ->
            val isSel = idx == safeIdx
            val label = if (idx == 0) {
                strings.todayLabel
            } else {
                Instant.ofEpochSecond(day.timestampSec).atOffset(zoneOffset).format(shortDayFmt)
                    .replaceFirstChar { it.titlecase(locale) }
            }
            val startFrac = ((day.tempMinCelsius - weekMin) / weekSpan).toFloat().coerceIn(0f, 0.85f)
            val widthFrac = ((day.tempMaxCelsius - day.tempMinCelsius) / weekSpan).toFloat().coerceIn(0.12f, 1f - startFrac)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSel) palette.accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.05f))
                    .border(1.dp, if (isSel) palette.accent else AmbientColors.GlassBorder, RoundedCornerShape(14.dp))
                    .clickable { selectedDayIdx = idx }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = palette.primary, modifier = Modifier.width(86.dp), maxLines = 1)
                WeatherConditionIcon(weatherId = day.weatherId, isNight = false, modifier = Modifier.size(26.dp))
                Text("${day.precipProbabilityMax}% (${"%.1f".format(day.precipSumMm)}mm)", style = MaterialTheme.typography.bodySmall, color = palette.accent, modifier = Modifier.width(108.dp))
                Text("${day.tempMinCelsius.roundToInt()}°", style = MaterialTheme.typography.bodyMedium, color = palette.muted, modifier = Modifier.width(34.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (startFrac > 0.01f) Spacer(modifier = Modifier.weight(startFrac))
                        Box(
                            modifier = Modifier
                                .weight(widthFrac)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(palette.accent, palette.warm)))
                        )
                        val tail = (1f - startFrac - widthFrac).coerceAtLeast(0f)
                        if (tail > 0.01f) Spacer(modifier = Modifier.weight(tail))
                    }
                }
                Text("${day.tempMaxCelsius.roundToInt()}°", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.primary, modifier = Modifier.width(36.dp))
                Text(
                    text = if (pt) "Vento ${day.windMaxKmh?.roundToInt() ?: 0}" else "Wind ${day.windMaxKmh?.roundToInt() ?: 0}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    modifier = Modifier.width(68.dp),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun ExpandedWindView(
    weather: WeatherSnapshot?,
    use24Hour: Boolean,
    palette: WidgetTintPalette,
    locale: Locale
) {
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    if (weather == null) {
        ExpandedEmptyState(strings.awaitingWeatherData, palette)
        return
    }
    val windKmh = weather.windSpeedMs * 3.6
    val gustMs = weather.windGustMs ?: (weather.windSpeedMs * 1.35)
    val gustKmh = gustMs * 3.6
    val mph = weather.windSpeedMs * 2.23694
    val knots = weather.windSpeedMs * 1.94384
    val compass = formatWindCompass(weather.windDeg, locale)
    val beaufort = formatBeaufortLabel(windKmh, locale)
    val dominantDeg = weather.extendedMetrics?.todayDominantWindDeg
    val peakToday = weather.extendedMetrics?.todayWindGustMaxKmh ?: weather.extendedMetrics?.todayWindMaxKmh ?: gustKmh

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Large 180.dp Precision Rose
        Box(
            modifier = Modifier
                .size(188.dp)
                .clip(CircleShape)
                .background(Color(0x66040A18))
                .border(1.dp, AmbientColors.GlassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val radius = size.minDimension * 0.45f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = palette.muted.copy(alpha = 0.25f), radius = radius, center = center, style = Stroke(2.dp.toPx()))
                for (tick in 0 until 36) {
                    val rad = Math.toRadians(tick * 10.0)
                    val isCardinal = tick % 9 == 0
                    val innerR = when {
                        isCardinal -> radius * 0.72f
                        tick % 3 == 0 -> radius * 0.82f
                        else -> radius * 0.90f
                    }
                    drawLine(
                        color = if (isCardinal) palette.warm else palette.muted.copy(alpha = 0.45f),
                        start = Offset(center.x + (cos(rad) * innerR).toFloat(), center.y + (sin(rad) * innerR).toFloat()),
                        end = Offset(center.x + (cos(rad) * radius).toFloat(), center.y + (sin(rad) * radius).toFloat()),
                        strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.dp.toPx()
                    )
                }
                val bearingRad = (weather.windDeg - 90.0) * PI / 180.0
                val tip = Offset(center.x + (cos(bearingRad) * radius * 0.84f).toFloat(), center.y + (sin(bearingRad) * radius * 0.84f).toFloat())
                val tail = Offset(center.x - (cos(bearingRad) * radius * 0.64f).toFloat(), center.y - (sin(bearingRad) * radius * 0.64f).toFloat())
                drawLine(color = palette.accent, start = tail, end = tip, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = palette.warm, radius = 6.dp.toPx(), center = tip)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(compass, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                Text("${weather.windDeg}°", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpandedKpiCard(strings.windSpeedLabel, "${windKmh.roundToInt()} km/h", "%.1f m/s • %.0f mph • %.0f kn".format(weather.windSpeedMs, mph, knots), palette.accent, palette, Modifier.weight(1f))
                ExpandedKpiCard(strings.windGustsLabel, "${gustKmh.roundToInt()} km/h", "%.1f m/s".format(gustMs), palette.warm, palette, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExpandedKpiCard(if (pt) "Escala Beaufort" else "Beaufort Scale", beaufort, if (pt) "Fator de rajada: %.2f×".format((gustKmh / windKmh.coerceAtLeast(1.0))) else "Gust factor: %.2f×".format((gustKmh / windKmh.coerceAtLeast(1.0))), palette.good, palette, Modifier.weight(1f))
                ExpandedKpiCard(strings.dailyPeakWindLabel, "${peakToday.roundToInt()} km/h", dominantDeg?.let { "${if (pt) "Dominante" else "Dominant"}: ${formatWindCompass(it, locale)} (${it}°)" } ?: compass, palette.secondary, palette, Modifier.weight(1f))
            }
        }
    }

    if (weather.minutely15Steps.any { it.windSpeedKmh != null }) {
        val zoneOffset = ZoneOffset.ofTotalSeconds(weather.timezoneOffsetSec.coerceIn(-64_800, 64_800))
        val timeFmt = DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a", locale)
        SectionSubTitle(if (pt) "Projeção de Vento & Rajadas (15 min)" else "15-Minute Wind & Gust Trajectory", palette)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            weather.minutely15Steps.take(4).forEachIndexed { idx, step ->
                ExpandedKpiCard(
                    title = if (idx == 0) Instant.ofEpochSecond(step.timestampSec).atOffset(zoneOffset).format(timeFmt) else "+${idx * 15}m (${Instant.ofEpochSecond(step.timestampSec).atOffset(zoneOffset).format(timeFmt)})",
                    primary = "${step.windSpeedKmh?.roundToInt() ?: "--"} km/h",
                    secondary = "${strings.windGustsLabel}: ${step.windGustsKmh?.roundToInt() ?: "--"} km/h",
                    accent = palette.accent,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExpandedSnowFrostView(
    weather: WeatherSnapshot?,
    use24Hour: Boolean,
    palette: WidgetTintPalette,
    locale: Locale
) {
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    if (weather == null) {
        ExpandedEmptyState(strings.awaitingWeatherData, palette)
        return
    }
    val ext = weather.extendedMetrics
    val snowRateCmH = ext?.currentSnowfallCm?.times(4.0) ?: ((weather.snow1hMm ?: 0.0) / 10.0)
    val snowDepth = ext?.snowDepthCm ?: 0.0
    val snow24h = ext?.todaySnowfallSumCm ?: 0.0
    val freezingLevel = ext?.freezingLevelMeters
    val elevation = ext?.elevationMeters
    val dew = ext?.dewPointCelsius ?: weather.tempCelsius
    val dewSpread = weather.tempCelsius - dew
    val frostLabel = when {
        weather.tempCelsius <= 0.5 || snowRateCmH > 0.0 || snowDepth > 0.1 -> strings.frostHigh
        weather.tempCelsius <= 3.0 || dew <= 0.5 -> strings.frostModerate
        else -> strings.frostNone
    }

    ResponsiveKpiFlow(maxWideColumns = 4) {
        ExpandedKpiCard(strings.snowfallRateLabel, "%.2f cm/h".format(snowRateCmH), "${strings.snow1h3hLabel}: %.1f / %.1f mm".format(weather.snow1hMm ?: 0.0, weather.snow3hMm ?: 0.0), palette.accent, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.snowDepthLabel, "%.1f cm".format(snowDepth), "${strings.snow24hLabel}: %.1f cm".format(snow24h), palette.secondary, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.freezingLevelLabel, freezingLevel?.let { "${it.roundToInt()} m" } ?: "--", elevation?.let { if (pt) "Altitude local: ${it.roundToInt()} m" else "Site elev: ${it.roundToInt()} m" } ?: "", palette.warm, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.frostRiskLabel, frostLabel, "${strings.dewPointLabel}: %.1f°C (Δ %.1f°)".format(dew, dewSpread), if (frostLabel == strings.frostHigh) palette.danger else palette.good, palette, Modifier.weight(1f))
    }

    if (weather.minutely15Steps.any { it.freezingLevelMeters != null }) {
        val zoneOffset = ZoneOffset.ofTotalSeconds(weather.timezoneOffsetSec.coerceIn(-64_800, 64_800))
        val timeFmt = DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a", locale)
        SectionSubTitle(if (pt) "Isoterma 0°C e Precipitação Sólida (15 min)" else "0°C Freezing Level & Snowfall (15-min steps)", palette)
        ResponsiveKpiFlow(maxWideColumns = 4) {
            weather.minutely15Steps.take(4).forEachIndexed { idx, step ->
                ExpandedKpiCard(
                    title = "+${idx * 15}m (${Instant.ofEpochSecond(step.timestampSec).atOffset(zoneOffset).format(timeFmt)})",
                    primary = step.freezingLevelMeters?.let { "${it.roundToInt()} m" } ?: "--",
                    secondary = if (pt) "Neve: %.2f cm".format(step.snowfallCm) else "Snow: %.2f cm".format(step.snowfallCm),
                    accent = palette.accent,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ExpandedAirQualityView(
    weather: WeatherSnapshot?,
    palette: WidgetTintPalette,
    locale: Locale
) {
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val aqi = weather?.airQuality
    if (weather == null || aqi == null) {
        ExpandedEmptyState(strings.awaitingWeatherData, palette)
        return
    }
    val mainAqi = aqi.europeanAqi ?: aqi.openWeatherAqi?.times(20)
    ResponsiveKpiFlow(maxWideColumns = 3) {
        ExpandedKpiCard("European AQI", "${aqi.europeanAqi ?: "--"}", strings.aqiLevelLabel(mainAqi), palette.accent, palette, Modifier.weight(1f))
        ExpandedKpiCard("US EPA AQI", "${aqi.usAqi ?: "--"}", if (pt) "Escala 0–500" else "0–500 scale", palette.warm, palette, Modifier.weight(1f))
        ExpandedKpiCard("OWM Index", aqi.openWeatherAqi?.let { "$it / 5" } ?: "--", strings.dustLabel + ": ${aqi.dust?.let { "%.0f μg".format(it) } ?: "--"}", palette.good, palette, Modifier.weight(1f))
    }

    SectionSubTitle(if (pt) "Concentração de Poluentes vs Diretriz OMS (μg/m³)" else "Pollutant Levels vs WHO Guidelines (μg/m³)", palette)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x66040A18))
            .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PollutantProgressRow("PM2.5", aqi.pm25, 25.0, palette.accent, palette)
        PollutantProgressRow("PM10", aqi.pm10, 50.0, palette.accent, palette)
        PollutantProgressRow("O₃ (Ozone)", aqi.ozone, 120.0, palette.warm, palette)
        PollutantProgressRow("NO₂", aqi.no2, 40.0, palette.secondary, palette)
        PollutantProgressRow("SO₂", aqi.so2, 40.0, palette.good, palette)
        PollutantProgressRow("CO", aqi.co, 1000.0, palette.muted, palette)
    }

    SectionSubTitle(strings.pollenLabel, palette)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val allergens = listOf(
            strings.grassPollenLabel to aqi.grassPollen,
            strings.birchPollenLabel to aqi.birchPollen,
            strings.alderPollenLabel to aqi.alderPollen,
            strings.olivePollenLabel to aqi.olivePollen,
            strings.mugwortPollenLabel to aqi.mugwortPollen,
            strings.ragweedPollenLabel to aqi.ragweedPollen
        )
        allergens.forEach { (name, value) ->
            ExpandedKpiCard(
                title = name,
                primary = value?.let { "${it.roundToInt()} g/m³" } ?: "0 g/m³",
                secondary = if ((value ?: 0.0) > 10.0) (if (pt) "Elevado" else "Elevated") else (if (pt) "Baixo" else "Low"),
                accent = if ((value ?: 0.0) > 10.0) palette.warm else palette.good,
                palette = palette,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PollutantProgressRow(
    label: String,
    value: Double?,
    refMax: Double,
    barColor: Color,
    palette: WidgetTintPalette
) {
    val safeVal = value ?: 0.0
    val frac = (safeVal / refMax).toFloat().coerceIn(0.02f, 1f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.secondary, modifier = Modifier.width(88.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
        Text(value?.let { "%.1f μg/m³".format(it) } ?: "--", style = MaterialTheme.typography.bodySmall, color = palette.primary, modifier = Modifier.width(86.dp), textAlign = TextAlign.End)
    }
}

@Composable
private fun ExpandedAtmosphereView(
    weather: WeatherSnapshot?,
    palette: WidgetTintPalette,
    locale: Locale
) {
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    if (weather == null) {
        ExpandedEmptyState(strings.awaitingWeatherData, palette)
        return
    }
    val ext = weather.extendedMetrics
    val msl = weather.seaLevelPressureHpa ?: ext?.pressureMslHpa?.roundToInt() ?: weather.pressureHpa
    val surface = weather.groundLevelPressureHpa ?: ext?.surfacePressureHpa?.roundToInt()
    val dew = ext?.dewPointCelsius ?: weather.tempCelsius
    val visKm = weather.visibilityMeters?.let { it / 1000.0 }
    val inHg = msl * 0.02953

    ResponsiveKpiFlow(maxWideColumns = 4) {
        ExpandedKpiCard(strings.seaLevelLabel, "$msl hPa", "%.2f inHg • %s".format(inHg, WeatherWidgetExpandedLogic.classifyBarometricRegime(msl, pt)), palette.accent, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.surfaceLabel, surface?.let { "$it hPa" } ?: "--", ext?.elevationMeters?.let { "${it.roundToInt()} m" } ?: "", palette.secondary, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.dewPointLabel, "%.1f°C".format(dew), WeatherWidgetExpandedLogic.classifyDewPointComfort(dew, pt), palette.warm, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.visibilityLabel, visKm?.let { "%.1f km".format(it) } ?: "--", strings.humidityFmt(weather.humidityPercent), palette.good, palette, Modifier.weight(1f))
    }

    SectionSubTitle("${strings.cloudLayersLabel} (${weather.cloudCoveragePercent}%)", palette)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x66040A18))
            .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val high = (ext?.cloudHighPercent ?: weather.cloudCoveragePercent).coerceIn(0, 100)
        val mid = (ext?.cloudMidPercent ?: weather.cloudCoveragePercent).coerceIn(0, 100)
        val low = (ext?.cloudLowPercent ?: weather.cloudCoveragePercent).coerceIn(0, 100)
        PollutantProgressRow("${strings.cloudHighLabel} (>6km)", high.toDouble(), 100.0, palette.secondary, palette)
        PollutantProgressRow("${strings.cloudMidLabel} (2–6km)", mid.toDouble(), 100.0, palette.warm, palette)
        PollutantProgressRow("${strings.cloudLowLabel} (<2km)", low.toDouble(), 100.0, palette.accent, palette)
    }
}

@Composable
private fun ExpandedSunMoonUvView(
    weather: WeatherSnapshot?,
    nowMillis: Long,
    use24Hour: Boolean,
    palette: WidgetTintPalette,
    locale: Locale
) {
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    if (weather == null) {
        ExpandedEmptyState(strings.awaitingWeatherData, palette)
        return
    }
    val nowSec = nowMillis / 1000L
    val solar = computeSolarLocalSeconds(nowSec, weather.sunriseTimestampSec, weather.sunsetTimestampSec, weather.timezoneOffsetSec)
    val zoneOffset = ZoneOffset.ofTotalSeconds(weather.timezoneOffsetSec.coerceIn(-64_800, 64_800))
    val timeFmt = DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "h:mm a", locale)
    val sunriseStr = Instant.ofEpochSecond(weather.sunriseTimestampSec).atOffset(zoneOffset).format(timeFmt)
    val sunsetStr = Instant.ofEpochSecond(weather.sunsetTimestampSec).atOffset(zoneOffset).format(timeFmt)
    val moon = computeMoonPhaseInfo(nowSec)
    val ext = weather.extendedMetrics
    val uvNow = ext?.uvIndex ?: 0.0
    val uvMax = ext?.todayUvMax ?: uvNow
    val daylightHrs = (ext?.todayDaylightSeconds ?: (solar.sunsetSec - solar.sunriseSec).toDouble()) / 3600.0
    val sunshineHrs = (ext?.todaySunshineSeconds ?: 0.0) / 3600.0
    val lunarDays = moon.phaseFraction * 29.53

    ResponsiveKpiFlow(maxWideColumns = 4) {
        ExpandedKpiCard(strings.sunriseLabel, sunriseStr, "${strings.daylightLabel}: %.1f h".format(daylightHrs), palette.warm, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.sunsetLabel, sunsetStr, if (pt) "Sol efetivo: %.1f h".format(sunshineHrs) else "Effective sun: %.1f h".format(sunshineHrs), palette.accent, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.uvIndexLabel, "%.1f (${strings.uvRiskLabel(uvNow)})".format(uvNow), "${strings.uvMaxLabel}: %.1f (${strings.uvRiskLabel(uvMax)})".format(uvMax), palette.warm, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.solarRadiationLabel, ext?.shortwaveRadiationWm2?.let { "${it.roundToInt()} W/m²" } ?: "--", if (solar.isNight) (if (pt) "Noite" else "Nighttime") else (if (pt) "Diurno" else "Daylight"), palette.good, palette, Modifier.weight(1f))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x66040A18))
            .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        MoonPhaseDisc(phaseFraction = moon.phaseFraction, litColor = palette.warm, modifier = Modifier.size(64.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(moon.label(locale), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.primary)
            Text(
                text = "${strings.illuminationFmt(moon.illuminationPercent)} • ${if (pt) "Idade lunar" else "Lunar age"}: ${"%.1f".format(lunarDays)} / 29.5d",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondary
            )
        }
    }
}

@Composable
private fun ExpandedStormView(
    weather: WeatherSnapshot?,
    palette: WidgetTintPalette,
    locale: Locale
) {
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    if (weather == null) {
        ExpandedEmptyState(strings.awaitingWeatherData, palette)
        return
    }
    val ext = weather.extendedMetrics
    val cape = ext?.capeJoulesPerKg ?: 0.0
    ResponsiveKpiFlow(maxWideColumns = 3) {
        ExpandedKpiCard(strings.stormEnergyCapeLabel, "${cape.roundToInt()} J/kg", strings.capeRiskLabel(cape), if (cape >= 1000.0) palette.danger else palette.accent, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.precipTodayLabel, ext?.todayPrecipSumMm?.let { "%.1f mm".format(it) } ?: "--", "${strings.precipHoursTodayLabel}: ${ext?.todayPrecipHours?.let { "%.1f h".format(it) } ?: "--"}", palette.warm, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.elevationLabel, ext?.elevationMeters?.let { "${it.roundToInt()} m" } ?: "--", "${strings.pressureLabel}: ${weather.pressureHpa} hPa", palette.secondary, palette, Modifier.weight(1f))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x66040A18))
            .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(if (pt) "Escala Convectiva (CAPE J/kg)" else "Convective Instability Gauge (CAPE J/kg)", style = MaterialTheme.typography.labelLarge, color = palette.primary)
        PollutantProgressRow("CAPE", cape, 2500.0, if (cape >= 1000.0) palette.warm else palette.good, palette)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExpandedCurrentWeatherView(
    weather: WeatherSnapshot?,
    isNight: Boolean,
    palette: WidgetTintPalette,
    locale: Locale,
    onJumpToKind: (WeatherWidgetKind) -> Unit
) {
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    if (weather == null) {
        ExpandedEmptyState(strings.awaitingWeatherData, palette)
        return
    }
    val windKmh = weather.windSpeedMs * 3.6
    val deltaFeels = weather.feelsLikeCelsius - weather.tempCelsius

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        WeatherConditionIcon(weatherId = weather.weatherId, isNight = isNight, modifier = Modifier.size(72.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("${weather.tempCelsius.roundToInt()}°C", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Light), color = palette.primary)
            Text(weather.weatherDescription.replaceFirstChar { it.titlecase(locale) }, style = MaterialTheme.typography.titleMedium, color = palette.secondary)
            Text(
                text = "${strings.feelsLikeFmt(weather.feelsLikeCelsius.roundToInt())} (${if (deltaFeels >= 0) "+" else ""}${"%.1f".format(deltaFeels)}°)",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }
    }

    ResponsiveKpiFlow(maxWideColumns = 3) {
        ExpandedKpiCard(if (pt) "Umidade & Nuvens" else "Humidity & Clouds", "${weather.humidityPercent}%", "${strings.cloudLayersLabel}: ${weather.cloudCoveragePercent}%", palette.accent, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.windSpeedLabel, "${windKmh.roundToInt()} km/h", formatWindCompass(weather.windDeg, locale), palette.warm, palette, Modifier.weight(1f))
        ExpandedKpiCard(strings.pressureLabel, "${weather.pressureHpa} hPa", "${strings.visibilityLabel}: ${weather.visibilityMeters?.let { "%.1f km".format(it / 1000.0) } ?: "--"}", palette.good, palette, Modifier.weight(1f))
    }

    SectionSubTitle(if (pt) "Acesso Direto aos Painéis" else "Jump to Detailed Telemetry", palette)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            WeatherWidgetKind.RAIN_PER_MINUTE,
            WeatherWidgetKind.HOURLY_FORECAST,
            WeatherWidgetKind.DAILY_FORECAST,
            WeatherWidgetKind.AIR_QUALITY_POLLEN,
            WeatherWidgetKind.WIND_COMPASS
        ).forEach { target ->
            TextButton(
                onClick = { onJumpToKind(target) },
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(12.dp))
            ) {
                Text(target.title(locale), color = palette.accent)
            }
        }
    }
}

@Composable
private fun ExpandedClockView(
    weather: WeatherSnapshot?,
    nowMillis: Long,
    use24Hour: Boolean,
    palette: WidgetTintPalette,
    locale: Locale
) {
    val pt = isPortuguese(locale)
    val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault())
    val timeText = nowZoned.format(DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm:ss" else "hh:mm:ss a", locale))
    val datePattern = DateFormat.getBestDateTimePattern(locale, "EEEEMMMMdYYYY")
    val dateText = nowZoned.format(DateTimeFormatter.ofPattern(datePattern, locale))
    val weekNum = nowZoned.get(WeekFields.of(locale).weekOfWeekBasedYear())
    val dayOfYear = nowZoned.dayOfYear

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x66040A18))
            .border(1.dp, AmbientColors.GlassBorder, RoundedCornerShape(18.dp))
            .padding(20.dp)
    ) {
        val isCompactClock = maxWidth < 400.dp
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (isCompactClock) 44.sp else 68.sp,
                    fontWeight = FontWeight.ExtraLight
                ),
                color = palette.primary,
                maxLines = 1
            )
            Text(dateText.replaceFirstChar { it.titlecase(locale) }, style = MaterialTheme.typography.titleMedium, color = palette.secondary)
        }
    }

    ResponsiveKpiFlow(maxWideColumns = 3) {
        ExpandedKpiCard(if (pt) "Calendário" else "Calendar", "${if (pt) "Semana" else "Week"} $weekNum", "${if (pt) "Dia" else "Day"} $dayOfYear / 365", palette.accent, palette, Modifier.weight(1f))
        val tzLabel = ZoneId.systemDefault().rules.getOffset(Instant.ofEpochMilli(nowMillis)).id
        ExpandedKpiCard(if (pt) "Fuso Horário" else "Timezone", "UTC$tzLabel", ZoneId.systemDefault().id, palette.secondary, palette, Modifier.weight(1f))
        if (weather != null) {
            val phase = WeatherSkyPalettes.compute(weather, nowMillis / 1000L).phase
            val season = computeSeasonForLocation(nowMillis / 1000L, weather.timezoneOffsetSec, weather.latitude)
            ExpandedKpiCard(if (pt) "Fase & Estação" else "Solar Season", season.label(locale), AiScenePromptBuilder.skyPhaseLabel(phase, locale), palette.warm, palette, Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceTelemetryExpandedDialog(
    focusedMiniConfig: WeatherWidgetConfig? = null,
    weather: WeatherSnapshot? = null,
    isNightPeriod: Boolean = false,
    onSelectMiniVisualStyle: ((MiniWidgetVisualStyle) -> Unit)? = null,
    onRequestFrameStyle: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)
    val strings = rememberAppStrings()
    val palette = remember(focusedMiniConfig?.contentTint, AmbientColors.activeTheme) {
        resolveTintPalette(focusedMiniConfig?.contentTint ?: com.ambient.weatherlauncher.data.model.WidgetContentTint.ORIGINAL)
    }

    val snapshot = rememberLifecycleDeviceTelemetry(context = context, intervalMs = 5_000L)

    val allSensorNeeds = remember { SensorNeed.entries.toSet() }
    val sensorSnapshot = rememberLiveDeviceSensors(context = context, needs = allSensorNeeds)

    val ramFrac = if (snapshot.ramTotalMb > 0L) (snapshot.ramUsedMb.toFloat() / snapshot.ramTotalMb.toFloat()).coerceIn(0f, 1f) else 0f
    val storageUsedGb = (snapshot.storageTotalGb - snapshot.storageFreeGb).coerceAtLeast(0.0)
    val storageFrac = if (snapshot.storageTotalGb > 0.0) (storageUsedGb / snapshot.storageTotalGb).toFloat().coerceIn(0f, 1f) else 0f

    val altInfo = remember(sensorSnapshot, weather) { SensorFusionMath.resolveAltitudeMeters(sensorSnapshot, weather) }
    val freezeFusion = remember(altInfo, weather) {
        SensorFusionMath.computeFreezingAltitudeFusion(
            currentAltitudeMeters = altInfo.first,
            altitudeSourceEn = altInfo.second,
            altitudeSourcePt = altInfo.third,
            freezingLevelMeters = weather?.extendedMetrics?.freezingLevelMeters,
            surfaceTempC = weather?.tempCelsius
        )
    }
    val baroFusion = remember(sensorSnapshot, weather) {
        SensorFusionMath.computePressureAnomalyFusion(
            localBaroHpa = sensorSnapshot.pressureHpa?.toDouble(),
            weatherSurfaceHpa = weather?.extendedMetrics?.surfacePressureHpa ?: weather?.groundLevelPressureHpa?.toDouble(),
            weatherMslHpa = weather?.extendedMetrics?.pressureMslHpa ?: weather?.pressureHpa?.toDouble(),
            sessionBaselineHpa = sensorSnapshot.sessionBaselinePressureHpa?.toDouble(),
            capeJoulesPerKg = weather?.extendedMetrics?.capeJoulesPerKg
        )
    }
    val compassWind = remember(sensorSnapshot.azimuthDeg, weather?.windDeg, weather?.windSpeedMs) {
        SensorFusionMath.computeHeadingWindFusion(
            headingDeg = sensorSnapshot.azimuthDeg,
            windFromDeg = weather?.windDeg,
            windSpeedMs = weather?.windSpeedMs
        )
    }
    val luxFusion = remember(sensorSnapshot.ambientLux, weather?.extendedMetrics?.shortwaveRadiationWm2, weather?.extendedMetrics?.uvIndex, isNightPeriod) {
        SensorFusionMath.computeLuxSolarFusion(
            ambientLux = sensorSnapshot.ambientLux,
            solarWm2 = weather?.extendedMetrics?.shortwaveRadiationWm2,
            uvIndex = weather?.extendedMetrics?.uvIndex,
            isNight = isNightPeriod
        )
    }
    val airFusion = remember(sensorSnapshot.pressureHpa, sensorSnapshot.ambientTempCelsius, sensorSnapshot.ambientHumidityPercent, weather) {
        SensorFusionMath.computeAirDensityFusion(
            pressureHpa = sensorSnapshot.pressureHpa?.toDouble()
                ?: weather?.extendedMetrics?.surfacePressureHpa
                ?: weather?.pressureHpa?.toDouble(),
            tempCelsius = sensorSnapshot.ambientTempCelsius?.toDouble() ?: weather?.tempCelsius,
            humidityPercent = sensorSnapshot.ambientHumidityPercent?.roundToInt() ?: weather?.humidityPercent
        )
    }
    val levelStatus = remember(sensorSnapshot.pitchDeg, sensorSnapshot.rollDeg) {
        SensorFusionMath.computeLevelStatus(sensorSnapshot.pitchDeg, sensorSnapshot.rollDeg)
    }
    val magStatus = remember(sensorSnapshot.magneticFieldUt) {
        SensorFusionMath.classifyMagneticFieldUt(sensorSnapshot.magneticFieldUt)
    }
    val motionStatus = remember(sensorSnapshot.gForce, sensorSnapshot.peakGForce, sensorSnapshot.linearAccelMs2) {
        SensorFusionMath.classifyMotionGForce(sensorSnapshot.gForce, sensorSnapshot.peakGForce, sensorSnapshot.linearAccelMs2)
    }

    Box(
        modifier = Modifier
            .zIndex(94f)
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .displayCutoutPadding()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(AmbientColors.DialogSurface)
                .border(1.dp, AmbientColors.SpecularBorderBrush, RoundedCornerShape(26.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = focusedMiniConfig?.kind?.let { expandedKindIcon(it) } ?: Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        focusedMiniConfig?.kind?.title(locale)
                            ?: if (pt) "Telemetria Detalhada do Dispositivo" else "Detailed Device Telemetry",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeContentDesc, tint = palette.primary)
                    }
                }
            }

            if (focusedMiniConfig != null && onSelectMiniVisualStyle != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (pt) "ESTILO DE VISUALIZAÇÃO DO MINI WIDGET" else "MINI WIDGET VISUALIZATION STYLE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        ),
                        color = palette.accent
                    )
                    val previewModel = remember(focusedMiniConfig.kind, snapshot, sensorSnapshot, weather, isNightPeriod, palette, pt) {
                        buildMiniWidgetDisplayModel(
                            kind = focusedMiniConfig.kind,
                            s = snapshot,
                            palette = palette,
                            pt = pt,
                            sensor = sensorSnapshot,
                            weather = weather,
                            isNightPeriod = isNightPeriod
                        )
                    }
                    val noShadow = remember { androidx.compose.ui.graphics.Shadow.None }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MiniWidgetVisualStyle.entries.forEach { styleOption ->
                            val selected = focusedMiniConfig.miniVisualStyle == styleOption
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 148.dp, max = 180.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) palette.accent.copy(alpha = 0.20f)
                                        else Color.White.copy(alpha = 0.05f)
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) palette.accent else AmbientColors.GlassBorder,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectMiniVisualStyle(styleOption) }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(68.dp)
                                ) {
                                    RenderMiniWidgetVisual(
                                        model = previewModel,
                                        visualStyle = styleOption,
                                        palette = palette,
                                        scale = 0.90f,
                                        availWidthDp = 152f,
                                        availHeightDp = 68f,
                                        textShadow = noShadow
                                    )
                                }
                                Text(
                                    text = styleOption.label(locale),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) palette.accent else palette.secondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = AmbientColors.GlassBorder)
            }

            SectionSubTitle(
                title = if (pt) "Sensores & Fusão Atmosférica ao Vivo" else "Live Sensors & Atmospheric Fusion",
                palette = palette
            )
            ResponsiveKpiFlow(maxWideColumns = 2) {
                ExpandedKpiCard(
                    title = if (pt) "Altímetro & Linha de Congelamento (0°C)" else "Altimeter & 0°C Freezing Line",
                    primary = freezeFusion.currentAltitudeMeters?.let { "${it.roundToInt()} m (${if (pt) freezeFusion.altitudeSourcePt else freezeFusion.altitudeSourceEn})" }
                        ?: if (pt) "Sem altímetro" else "No altimeter",
                    secondary = buildString {
                        freezeFusion.marginToFreezingMeters?.let { m ->
                            if (m <= 0) append(if (pt) "Acima de 0°C por ${abs(m).roundToInt()}m" else "Above 0°C by ${abs(m).roundToInt()}m")
                            else append(if (pt) "+${m.roundToInt()}m até 0°C" else "+${m.roundToInt()}m to 0°C")
                        }
                        freezeFusion.snowLineMeters?.let { snow ->
                            if (isNotEmpty()) append(" • ")
                            append(if (pt) "Neve ~${snow.roundToInt()}m" else "Snow ~${snow.roundToInt()}m")
                        }
                        freezeFusion.estimatedTempAtAltC?.let { t ->
                            if (isNotEmpty()) append(" • ")
                            append("${"%.1f".format(t)}°C")
                        }
                    }.ifBlank { if (pt) "Aguardando dados do clima" else "Waiting for weather data" },
                    accent = Color(0xFF7DD3FC),
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                ExpandedKpiCard(
                    title = if (pt) "Barômetro & Densidade do Ar" else "Live Barometer & Air Density",
                    primary = baroFusion.effectivePressureHpa?.let { "${"%.1f".format(it)} hPa" } ?: "-- hPa",
                    secondary = buildString {
                        airFusion.densityAltitudeMeters?.let { da ->
                            append("DA ${da.roundToInt()}m")
                        }
                        airFusion.airDensityKgM3?.let { rho ->
                            if (isNotEmpty()) append(" • ")
                            append("${"%.2f".format(rho)} kg/m³")
                        }
                        airFusion.speedOfSoundMs?.let { sos ->
                            if (isNotEmpty()) append(" • ")
                            append("${sos.roundToInt()} m/s")
                        }
                    }.ifBlank { if (pt) "Barômetro indisponível" else "Barometer unavailable" },
                    accent = palette.accent,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                ExpandedKpiCard(
                    title = if (pt) "Bússola & Vento Relativo" else "Compass & Relative Wind",
                    primary = compassWind.headingDeg?.let { "${compassWind.headingCardinal} $it°" }
                        ?: if (pt) "Sem bússola" else "No compass",
                    secondary = buildString {
                        compassWind.headwindComponentKmh?.let { hw ->
                            val label = if (hw >= 0) (if (pt) "Proa" else "Head") else (if (pt) "Cauda" else "Tail")
                            append("$label ${abs(hw).roundToInt()} km/h")
                        }
                        compassWind.crosswindComponentKmh?.let { cw ->
                            if (isNotEmpty()) append(" • ")
                            val side = if (cw >= 0) (if (pt) "Dir" else "R") else (if (pt) "Esq" else "L")
                            append("${if (pt) "Lat" else "Cross"} $side ${abs(cw).roundToInt()} km/h")
                        }
                    }.ifBlank { if (pt) "Gire o aparelho para medir" else "Rotate device to measure" },
                    accent = palette.warm,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                ExpandedKpiCard(
                    title = if (pt) "Luz Ambiente (Lux) & UV" else "Ambient Light (Lux) & UV",
                    primary = luxFusion.ambientLux?.let { SensorFusionMath.formatCompactLux(it) } ?: "-- lx",
                    secondary = buildString {
                        append(if (luxFusion.likelyOutdoors) (if (pt) "Externo" else "Outdoors") else (if (pt) "Interno / Sombra" else "Indoors / Shade"))
                        luxFusion.outdoorUvIndex?.let { uv -> append(" • UV ${"%.1f".format(uv)}") }
                        luxFusion.outdoorSolarWm2?.let { wm -> append(" • ${wm.roundToInt()} W/m²") }
                    },
                    accent = palette.good,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                ExpandedKpiCard(
                    title = if (pt) "Nível 2D & Campo Magnético" else "2D Spirit Level & Magnetometer",
                    primary = buildString {
                        append(levelStatus.totalTiltDeg?.let { "${"%.1f".format(it)}°" } ?: "--°")
                        append(" • ")
                        append(magStatus.microTesla?.let { "${it.roundToInt()} µT" } ?: "-- µT")
                    },
                    secondary = buildString {
                        if (levelStatus.pitchDeg != null && levelStatus.rollDeg != null) {
                            append("P ${levelStatus.pitchDeg.roundToInt()}° R ${levelStatus.rollDeg.roundToInt()}°")
                        }
                        motionStatus.gForce?.let { g ->
                            if (isNotEmpty()) append(" • ")
                            append("${"%.2f".format(g)} g")
                            motionStatus.peakGForce?.let { pk -> append(" (max ${"%.2f".format(pk)}g)") }
                        }
                    }.ifBlank { if (pt) "Sensores de movimento indisponíveis" else "Motion sensors unavailable" },
                    accent = if (levelStatus.isLevel) palette.good else palette.secondary,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = AmbientColors.GlassBorder)
            SectionSubTitle(
                title = if (pt) "Sistema & Telemetria do Aparelho" else "System & Device Telemetry",
                palette = palette
            )
            ResponsiveKpiFlow(maxWideColumns = 2) {
                ExpandedKpiCard(
                    title = if (pt) "Bateria & Térmica" else "Battery & Thermal",
                    primary = "${snapshot.batteryPercent}% (${"%.1f°C".format(snapshot.batteryTempCelsius)})",
                    secondary = "${snapshot.chargeSource} • " + if (snapshot.isCharging) (if (pt) "Carregando" else "Charging") else (if (pt) "Em bateria" else "Discharging"),
                    accent = if (snapshot.isCharging) palette.good else palette.accent,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                ExpandedKpiCard(
                    title = if (pt) "Sinal de Rede" else "Network & Signal",
                    primary = "${snapshot.networkLabel} • ${snapshot.signalBars}/4",
                    secondary = buildString {
                        snapshot.signalDbm?.let { append("$it dBm • ") }
                        append("${snapshot.downBandwidthMbps} Mbps")
                    },
                    accent = palette.good,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                ExpandedKpiCard(
                    title = "RAM",
                    primary = "${snapshot.ramUsedMb} / ${snapshot.ramTotalMb} MB",
                    secondary = "${(ramFrac * 100).roundToInt()}% ${if (pt) "em uso" else "used"}",
                    accent = palette.warm,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                ExpandedKpiCard(
                    title = if (pt) "Armazenamento Interno" else "Internal Storage",
                    primary = "${"%.1f".format(snapshot.storageFreeGb)} GB ${if (pt) "livres" else "free"}",
                    secondary = "${"%.1f".format(storageUsedGb)} / ${"%.1f".format(snapshot.storageTotalGb)} GB (${(storageFrac * 100).roundToInt()}%)",
                    accent = palette.accent,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                ExpandedKpiCard(
                    title = if (pt) "Áudio & Bluetooth" else "Audio & Bluetooth",
                    primary = "${snapshot.mediaVolumePercent}%",
                    secondary = "${snapshot.audioOutputRoute}${snapshot.activeAudioDeviceName?.let { " • $it" } ?: ""}",
                    accent = palette.secondary,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResponsiveKpiFlow(
    maxWideColumns: Int = 4,
    modifier: Modifier = Modifier,
    content: @Composable FlowRowScope.() -> Unit
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cols = when {
            maxWidth < 320.dp -> 1
            maxWidth < 540.dp -> 2.coerceAtMost(maxWideColumns)
            else -> maxWideColumns
        }
        FlowRow(
            maxItemsInEachRow = cols,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
private fun ExpandedKpiCard(
    title: String,
    primary: String,
    secondary: String,
    accent: Color,
    palette: WidgetTintPalette,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x66040A18))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(primary, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (secondary.isNotBlank()) {
            Text(secondary, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = accent, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SectionSubTitle(title: String, palette: WidgetTintPalette) {
    Text(
        text = title.uppercase(Locale.getDefault()),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = palette.secondary
    )
}

@Composable
private fun ExpandedEmptyState(message: String, palette: WidgetTintPalette) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
    }
}

private fun expandedKindIcon(kind: WeatherWidgetKind): ImageVector = when (kind) {
    WeatherWidgetKind.CLOCK_DATE -> Icons.Rounded.Schedule
    WeatherWidgetKind.CURRENT_WEATHER -> Icons.Rounded.WbSunny
    WeatherWidgetKind.HOURLY_FORECAST -> Icons.Rounded.WbSunny
    WeatherWidgetKind.RAIN_PER_MINUTE -> Icons.Rounded.Umbrella
    WeatherWidgetKind.SNOW_FROST -> Icons.Rounded.AcUnit
    WeatherWidgetKind.WIND_COMPASS -> Icons.Rounded.Air
    WeatherWidgetKind.AIR_QUALITY_POLLEN -> Icons.Rounded.Masks
    WeatherWidgetKind.ATMOSPHERE_PRESSURE -> Icons.Rounded.Compress
    WeatherWidgetKind.SUN_MOON_UV -> Icons.Rounded.WbSunny
    WeatherWidgetKind.DAILY_FORECAST -> Icons.Rounded.CalendarMonth
    WeatherWidgetKind.STORM_INSTABILITY -> Icons.Rounded.Bolt
    WeatherWidgetKind.GMAIL_INBOX -> Icons.Rounded.Mail
    WeatherWidgetKind.MINI_BATTERY -> Icons.Rounded.BatteryChargingFull
    WeatherWidgetKind.MINI_NETWORK_SIGNAL -> Icons.Rounded.Wifi
    WeatherWidgetKind.MINI_STORAGE -> Icons.Rounded.Storage
    WeatherWidgetKind.MINI_MEMORY_RAM -> Icons.Rounded.Memory
    WeatherWidgetKind.MINI_MEDIA_AUDIO -> Icons.AutoMirrored.Rounded.VolumeUp
    WeatherWidgetKind.MINI_ALTITUDE_FREEZE -> Icons.Rounded.Terrain
    WeatherWidgetKind.MINI_BARO_PRESSURE -> Icons.Rounded.Compress
    WeatherWidgetKind.MINI_COMPASS_WIND -> Icons.Rounded.Explore
    WeatherWidgetKind.MINI_LUX_SOLAR -> Icons.Rounded.LightMode
    WeatherWidgetKind.MINI_THERMAL_COMFORT -> Icons.Rounded.Thermostat
    WeatherWidgetKind.MINI_AIR_DENSITY -> Icons.Rounded.Air
    WeatherWidgetKind.MINI_INCLINOMETER -> Icons.Rounded.Straighten
    WeatherWidgetKind.MINI_MAGNETOMETER -> Icons.Rounded.Sensors
    WeatherWidgetKind.MINI_MOTION_GFORCE -> Icons.Rounded.Vibration
    WeatherWidgetKind.ANDROID_STATUS_BAR -> Icons.Rounded.ViewStream
    WeatherWidgetKind.CALENDAR -> Icons.Rounded.CalendarMonth
}
