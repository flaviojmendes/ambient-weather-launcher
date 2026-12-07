package com.ambient.weatherlauncher.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Battery4Bar
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.data.model.MiniWidgetVisualStyle
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.viewmodel.AmbientLightZone
import com.ambient.weatherlauncher.viewmodel.BaroTrendState
import com.ambient.weatherlauncher.viewmodel.DeviceSensorSnapshot
import com.ambient.weatherlauncher.viewmodel.DeviceTelemetryReader
import com.ambient.weatherlauncher.viewmodel.rememberLifecycleDeviceTelemetry
import com.ambient.weatherlauncher.viewmodel.DeviceTelemetrySnapshot
import com.ambient.weatherlauncher.viewmodel.FreezingZone
import com.ambient.weatherlauncher.viewmodel.MagneticZone
import com.ambient.weatherlauncher.viewmodel.MotionLevel
import com.ambient.weatherlauncher.viewmodel.RelativeWindSector
import com.ambient.weatherlauncher.viewmodel.SensorFusionMath
import com.ambient.weatherlauncher.viewmodel.rememberLiveDeviceSensors
import com.ambient.weatherlauncher.viewmodel.sensorNeedsForWidgetKind
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

internal sealed interface MiniGaugeVisualSpec {
    data object StandardRing : MiniGaugeVisualSpec
    data class AltitudeFreezeMeter(
        val altitudeFraction: Float,
        val aboveFreezing: Boolean,
        val hasFreezingLine: Boolean
    ) : MiniGaugeVisualSpec

    data class CompassWindDial(
        val headingDeg: Float,
        val relativeWindDeg: Float?,
        val hasHeading: Boolean
    ) : MiniGaugeVisualSpec

    data class SpiritLevelBubble(
        val pitchDeg: Float,
        val rollDeg: Float,
        val isLevel: Boolean,
        val hasReading: Boolean
    ) : MiniGaugeVisualSpec
}

internal data class MiniWidgetDisplayModel(
    val shortLabel: String,
    val hudCode: String,
    val primaryValue: String,
    val secondaryLine: String,
    val fraction: Float,
    val discreteBars: Int,
    val maxBars: Int,
    val isSignalKind: Boolean,
    val icon: ImageVector,
    val statusColor: Color,
    val isAlert: Boolean = false,
    val gaugeSpec: MiniGaugeVisualSpec = MiniGaugeVisualSpec.StandardRing
)

internal enum class MiniLayoutAspect {
    MICRO,
    WIDE_STRIP,
    TALL_PORTRAIT,
    BALANCED
}

internal fun classifyMiniLayoutAspect(availWidthDp: Float, availHeightDp: Float): MiniLayoutAspect {
    return when {
        availWidthDp < 96f || availHeightDp < 58f -> MiniLayoutAspect.MICRO
        availWidthDp >= 180f && availWidthDp >= availHeightDp * 2.0f && availHeightDp < 130f -> MiniLayoutAspect.WIDE_STRIP
        availWidthDp < 142f || availHeightDp >= availWidthDp * 0.92f -> MiniLayoutAspect.TALL_PORTRAIT
        else -> MiniLayoutAspect.BALANCED
    }
}

internal fun computeMiniAdaptiveScale(
    availWidthDp: Float,
    availHeightDp: Float,
    userScale: Float
): Float {
    val wRatio = (availWidthDp / 160f).coerceAtLeast(0.42f)
    val hRatio = (availHeightDp / 88f).coerceAtLeast(0.45f)
    return (sqrt(wRatio * hRatio).coerceIn(0.65f, 2.75f)) * userScale
}

@Composable
internal fun rememberFitMiniFontSp(
    text: String,
    desiredSp: Float,
    minSp: Float,
    maxWidthDp: Float,
    maxHeightDp: Float,
    style: TextStyle,
    maxLines: Int = 1
): Float {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val safeMin = minSp.coerceAtMost(desiredSp)
    val maxWidthPx = with(density) { maxWidthDp.coerceAtLeast(8f).dp.toPx() }
    val maxHeightPx = with(density) { maxHeightDp.coerceAtLeast(8f).dp.toPx() }

    return remember(text, desiredSp, safeMin, maxWidthPx, maxHeightPx, style, maxLines) {
        if (text.isEmpty() || maxWidthPx <= 4f || maxHeightPx <= 4f) {
            return@remember safeMin
        }

        fun fits(spValue: Float): Boolean {
            val lineH = (spValue * if (maxLines == 1) 1.05f else 1.14f).sp
            val result = textMeasurer.measure(
                text = text,
                style = style.copy(fontSize = spValue.sp, lineHeight = lineH),
                maxLines = maxLines,
                softWrap = maxLines > 1,
                constraints = if (maxLines > 1) {
                    Constraints(maxWidth = maxWidthPx.roundToInt().coerceAtLeast(1))
                } else {
                    Constraints()
                }
            )
            return if (maxLines == 1) {
                result.size.width <= maxWidthPx && result.size.height <= maxHeightPx
            } else {
                !result.hasVisualOverflow &&
                    result.lineCount <= maxLines &&
                    result.size.width <= maxWidthPx &&
                    result.size.height <= maxHeightPx
            }
        }

        if (fits(desiredSp)) return@remember desiredSp
        if (!fits(safeMin)) return@remember safeMin
        var low = safeMin
        var high = desiredSp
        repeat(7) {
            val mid = (low + high) * 0.5f
            if (fits(mid)) {
                low = mid
            } else {
                high = mid
            }
        }
        low
    }
}

@Composable
fun MiniSystemWidgetContent(
    config: WeatherWidgetConfig,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow,
    weather: WeatherSnapshot? = null,
    isNightPeriod: Boolean = false
) {
    val context = LocalContext.current
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)

    val needsTelemetry = remember(config.kind) {
        config.kind.isMiniDeviceInfoWidget || config.kind == WeatherWidgetKind.MINI_THERMAL_COMFORT
    }
    val snapshot = rememberLifecycleDeviceTelemetry(
        context = context,
        enabled = needsTelemetry,
        intervalMs = 10_000L
    )

    val sensorNeeds = remember(config.kind) { sensorNeedsForWidgetKind(config.kind) }
    val sensorSnapshot = rememberLiveDeviceSensors(context = context, needs = sensorNeeds)

    val model = remember(config.kind, snapshot, sensorSnapshot, weather, isNightPeriod, palette, pt) {
        buildMiniWidgetDisplayModel(
            kind = config.kind,
            s = snapshot,
            palette = palette,
            pt = pt,
            sensor = sensorSnapshot,
            weather = weather,
            isNightPeriod = isNightPeriod
        )
    }

    RenderMiniWidgetVisual(
        model = model,
        visualStyle = config.miniVisualStyle,
        palette = palette,
        scale = scale,
        availWidthDp = availWidthDp,
        availHeightDp = availHeightDp,
        textShadow = textShadow
    )
}

@Composable
internal fun RenderMiniWidgetVisual(
    model: MiniWidgetDisplayModel,
    visualStyle: MiniWidgetVisualStyle,
    palette: WidgetTintPalette,
    scale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow
) {
    val aspect = classifyMiniLayoutAspect(availWidthDp, availHeightDp)
    val adaptiveScale = computeMiniAdaptiveScale(availWidthDp, availHeightDp, scale)
    val userScale = scale.coerceIn(0.75f, 1.35f)

    when (visualStyle) {
        MiniWidgetVisualStyle.RING_GAUGE -> MiniRingGaugeStyle(
            model = model,
            aspect = aspect,
            palette = palette,
            fitScale = adaptiveScale,
            userScale = userScale,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            textShadow = textShadow
        )

        MiniWidgetVisualStyle.METRIC_PILL -> MiniCleanMetricStyle(
            model = model,
            aspect = aspect,
            palette = palette,
            fitScale = adaptiveScale,
            userScale = userScale,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            textShadow = textShadow
        )

        MiniWidgetVisualStyle.BAR_METER -> MiniBarMeterStyle(
            model = model,
            aspect = aspect,
            palette = palette,
            fitScale = adaptiveScale,
            userScale = userScale,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            textShadow = textShadow
        )

        MiniWidgetVisualStyle.TECH_HUD -> MiniTechHudStyle(
            model = model,
            aspect = aspect,
            palette = palette,
            fitScale = adaptiveScale,
            userScale = userScale,
            availWidthDp = availWidthDp,
            availHeightDp = availHeightDp,
            textShadow = textShadow
        )
    }
}

internal fun buildMiniWidgetDisplayModel(
    kind: WeatherWidgetKind,
    s: DeviceTelemetrySnapshot,
    palette: WidgetTintPalette,
    pt: Boolean,
    sensor: DeviceSensorSnapshot = DeviceSensorSnapshot.EMPTY,
    weather: WeatherSnapshot? = null,
    isNightPeriod: Boolean = false
): MiniWidgetDisplayModel {
    return when (kind) {
        WeatherWidgetKind.MINI_BATTERY -> {
            val pct = s.batteryPercent.coerceIn(0, 100)
            val statusColor = when {
                s.isCharging -> palette.good
                pct <= 18 -> palette.danger
                pct <= 35 -> palette.warm
                else -> palette.accent
            }
            val icon = when {
                s.isCharging -> Icons.Rounded.BatteryChargingFull
                pct <= 18 -> Icons.Rounded.BatteryAlert
                pct >= 90 -> Icons.Rounded.BatteryFull
                else -> Icons.Rounded.Battery4Bar
            }
            val sourceLabel = when (s.chargeSource) {
                "Full" -> if (pt) "Completa" else "Full"
                "AC" -> if (pt) "Tomada AC" else "AC Power"
                "USB" -> "USB"
                "Wireless" -> if (pt) "Sem fio" else "Wireless"
                else -> if (pt) "Bateria" else "Battery"
            }
            val tempStr = "%.0f°C".format(s.batteryTempCelsius)
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Bateria" else "Battery",
                hudCode = "PWR // BAT",
                primaryValue = "$pct%",
                secondaryLine = if (s.isCharging) "$sourceLabel • $tempStr" else "$tempStr • $sourceLabel",
                fraction = (pct / 100f).coerceIn(0f, 1f),
                discreteBars = ((pct + 12) / 25).coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = icon,
                statusColor = statusColor,
                isAlert = pct <= 18 && !s.isCharging
            )
        }

        WeatherWidgetKind.MINI_NETWORK_SIGNAL -> {
            val isOffline = s.networkLabel == "Offline"
            val signalPct = s.signalPercent ?: when (s.signalBars) {
                4 -> 92
                3 -> 72
                2 -> 46
                1 -> 22
                else -> 0
            }
            val statusColor = when {
                isOffline -> palette.danger
                s.signalBars >= 3 -> palette.good
                s.signalBars == 2 -> palette.warm
                else -> palette.accent
            }
            val icon = when {
                isOffline -> Icons.Rounded.WifiOff
                s.networkLabel == "Cellular" -> Icons.Rounded.SignalCellularAlt
                else -> Icons.Rounded.Wifi
            }
            val barsWord = if (pt) {
                if (s.signalBars == 1) "barra" else "barras"
            } else {
                if (s.signalBars == 1) "bar" else "bars"
            }
            val secondary = if (isOffline) {
                if (pt) "Sem conexão" else "No connection"
            } else {
                buildString {
                    append("${s.signalBars}/4 $barsWord")
                    if (s.signalDbm != null) {
                        append(" • ${s.signalDbm} dBm")
                    } else if (s.downBandwidthMbps > 0) {
                        append(" • ${s.downBandwidthMbps} Mbps")
                    }
                }
            }
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Sinal de Rede" else "Network Signal",
                hudCode = "NET // ${s.networkLabel.uppercase()}",
                primaryValue = if (isOffline) "Off" else s.networkLabel,
                secondaryLine = secondary,
                fraction = if (isOffline) 0f else (signalPct / 100f).coerceIn(0f, 1f),
                discreteBars = if (isOffline) 0 else s.signalBars.coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = true,
                icon = icon,
                statusColor = statusColor,
                isAlert = isOffline
            )
        }

        WeatherWidgetKind.MINI_STORAGE -> {
            val total = s.storageTotalGb.coerceAtLeast(1.0)
            val free = s.storageFreeGb.coerceIn(0.0, total)
            val used = (total - free).coerceAtLeast(0.0)
            val usedFrac = (used / total).toFloat().coerceIn(0f, 1f)
            val usedPct = (usedFrac * 100f).roundToInt()
            val statusColor = when {
                usedPct >= 90 -> palette.danger
                usedPct >= 75 -> palette.warm
                else -> palette.accent
            }
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Armazenamento" else "Storage",
                hudCode = "DSK // $usedPct% USED",
                primaryValue = "${"%.0f".format(free)} GB",
                secondaryLine = if (pt) {
                    "Livres de ${"%.0f".format(total)} GB"
                } else {
                    "Free of ${"%.0f".format(total)} GB"
                },
                fraction = usedFrac,
                discreteBars = (usedFrac * 4f).roundToInt().coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = Icons.Rounded.Storage,
                statusColor = statusColor,
                isAlert = usedPct >= 90
            )
        }

        WeatherWidgetKind.MINI_MEMORY_RAM -> {
            val totalMb = s.ramTotalMb.coerceAtLeast(1L)
            val usedMb = s.ramUsedMb.coerceIn(0L, totalMb)
            val frac = (usedMb.toFloat() / totalMb.toFloat()).coerceIn(0f, 1f)
            val usedPct = (frac * 100f).roundToInt()
            val usedGb = usedMb / 1024.0
            val totalGb = totalMb / 1024.0
            val statusColor = when {
                usedPct >= 88 -> palette.danger
                usedPct >= 72 -> palette.warm
                else -> palette.accent
            }
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Memória RAM" else "Memory RAM",
                hudCode = "MEM // $usedPct% USED",
                primaryValue = "${"%.1f".format(usedGb)} GB",
                secondaryLine = "${usedPct}% • ${"%.0f".format(totalGb)} GB total",
                fraction = frac,
                discreteBars = (frac * 4f).roundToInt().coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = Icons.Rounded.Memory,
                statusColor = statusColor,
                isAlert = usedPct >= 88
            )
        }

        WeatherWidgetKind.MINI_MEDIA_AUDIO -> {
            val pct = s.mediaVolumePercent.coerceIn(0, 100)
            val icon = when {
                pct == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                s.audioOutputRoute == "Bluetooth" -> Icons.Rounded.BluetoothAudio
                s.audioOutputRoute == "Wired" -> Icons.Rounded.Headphones
                else -> Icons.AutoMirrored.Rounded.VolumeUp
            }
            val routeLabel = when (s.audioOutputRoute) {
                "Bluetooth" -> s.activeAudioDeviceName ?: "Bluetooth"
                "Wired" -> s.activeAudioDeviceName ?: (if (pt) "Fone com fio" else "Wired")
                else -> if (pt) "Alto-falante" else "Speaker"
            }
            val statusColor = when {
                s.audioOutputRoute == "Bluetooth" -> palette.good
                pct == 0 -> palette.muted
                else -> palette.accent
            }
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Áudio & BT" else "Audio & BT",
                hudCode = "AUD // ${s.audioOutputRoute.uppercase()}",
                primaryValue = "$pct%",
                secondaryLine = routeLabel,
                fraction = (pct / 100f).coerceIn(0f, 1f),
                discreteBars = ((pct + 12) / 25).coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = icon,
                statusColor = statusColor
            )
        }

        WeatherWidgetKind.MINI_ALTITUDE_FREEZE -> {
            val (altM, srcEn, srcPt) = SensorFusionMath.resolveAltitudeMeters(sensor, weather)
            val freeze = SensorFusionMath.computeFreezingAltitudeFusion(
                currentAltitudeMeters = altM,
                altitudeSourceEn = srcEn,
                altitudeSourcePt = srcPt,
                freezingLevelMeters = weather?.extendedMetrics?.freezingLevelMeters,
                surfaceTempC = weather?.tempCelsius
            )
            val statusColor = when (freeze.zone) {
                FreezingZone.ABOVE_FREEZING -> Color(0xFF7DD3FC)
                FreezingZone.FREEZE_ZONE -> palette.danger
                FreezingZone.COLD_APPROACH -> palette.warm
                FreezingZone.SAFE_MARGIN -> palette.accent
                FreezingZone.UNKNOWN -> palette.muted
            }
            val primary = freeze.currentAltitudeMeters?.let { "${it.roundToInt()} m" } ?: "-- m"
            val margin = freeze.marginToFreezingMeters
            val secondary = when {
                margin != null && margin <= 0.0 -> {
                    val above = abs(margin).roundToInt()
                    if (pt) "↑${above}m acima de 0°C!" else "↑${above}m above 0°C!"
                }
                margin != null -> {
                    val mInt = margin.roundToInt()
                    if (pt) "+${mInt}m até 0°C • ${freeze.altitudeSourcePt}" else "+${mInt}m to 0°C • ${freeze.altitudeSourceEn}"
                }
                freeze.freezingLevelMeters != null -> {
                    if (pt) "0°C em ${freeze.freezingLevelMeters.roundToInt()}m" else "0°C at ${freeze.freezingLevelMeters.roundToInt()}m"
                }
                else -> if (pt) freeze.altitudeSourcePt else freeze.altitudeSourceEn
            }
            val icon = if (freeze.zone == FreezingZone.ABOVE_FREEZING || freeze.zone == FreezingZone.FREEZE_ZONE) {
                Icons.Rounded.AcUnit
            } else {
                Icons.Rounded.Terrain
            }
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Altímetro & 0°C" else "Altimeter & 0°C",
                hudCode = if (freeze.zone == FreezingZone.ABOVE_FREEZING) "ALT // ICE!" else "ALT // 0°C",
                primaryValue = primary,
                secondaryLine = secondary,
                fraction = freeze.altitudeToFreezeFraction,
                discreteBars = (freeze.altitudeToFreezeFraction * 4f).roundToInt().coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = icon,
                statusColor = statusColor,
                isAlert = freeze.zone == FreezingZone.ABOVE_FREEZING || freeze.zone == FreezingZone.FREEZE_ZONE,
                gaugeSpec = MiniGaugeVisualSpec.AltitudeFreezeMeter(
                    altitudeFraction = freeze.altitudeToFreezeFraction,
                    aboveFreezing = freeze.zone == FreezingZone.ABOVE_FREEZING,
                    hasFreezingLine = freeze.freezingLevelMeters != null
                )
            )
        }

        WeatherWidgetKind.MINI_BARO_PRESSURE -> {
            val baro = SensorFusionMath.computePressureAnomalyFusion(
                localBaroHpa = sensor.pressureHpa?.toDouble(),
                weatherSurfaceHpa = weather?.extendedMetrics?.surfacePressureHpa ?: weather?.groundLevelPressureHpa?.toDouble(),
                weatherMslHpa = weather?.extendedMetrics?.pressureMslHpa ?: weather?.pressureHpa?.toDouble(),
                sessionBaselineHpa = sensor.sessionBaselinePressureHpa?.toDouble(),
                capeJoulesPerKg = weather?.extendedMetrics?.capeJoulesPerKg
            )
            val statusColor = when (baro.trend) {
                BaroTrendState.STORM_LOW -> palette.danger
                BaroTrendState.FALLING_FRONT -> palette.warm
                BaroTrendState.RISING_CLEARING -> palette.good
                BaroTrendState.HIGH_STABLE -> palette.accent
                BaroTrendState.STEADY -> palette.accent
                BaroTrendState.UNKNOWN -> palette.muted
            }
            val primary = baro.effectivePressureHpa?.let { "${"%.1f".format(it)}" } ?: "--"
            val trendWord = when (baro.trend) {
                BaroTrendState.STORM_LOW -> if (pt) "Baixa • Alerta" else "Low • Unsettled"
                BaroTrendState.FALLING_FRONT -> if (pt) "Caindo • Frente" else "Falling • Front"
                BaroTrendState.RISING_CLEARING -> if (pt) "Subindo • Firme" else "Rising • Clearing"
                BaroTrendState.HIGH_STABLE -> if (pt) "Alta • Estável" else "High • Stable"
                BaroTrendState.STEADY -> if (pt) "Estável" else "Steady"
                BaroTrendState.UNKNOWN -> if (pt) "Sem sensor" else "No sensor"
            }
            val deltaPart = baro.deltaVsForecastHpa?.let { d ->
                val sign = if (d >= 0) "+" else ""
                " • ${sign}${"%.1f".format(d)}"
            } ?: ""
            val secondary = "hPa • $trendWord$deltaPart"
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Barômetro" else "Barometer",
                hudCode = if (baro.isLiveHardwareBaro) "BAR // LIVE" else "BAR // MET",
                primaryValue = primary,
                secondaryLine = secondary,
                fraction = baro.gaugeFraction,
                discreteBars = (baro.gaugeFraction * 4f).roundToInt().coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = Icons.Rounded.Compress,
                statusColor = statusColor,
                isAlert = baro.trend == BaroTrendState.STORM_LOW
            )
        }

        WeatherWidgetKind.MINI_COMPASS_WIND -> {
            val cw = SensorFusionMath.computeHeadingWindFusion(
                headingDeg = sensor.azimuthDeg,
                windFromDeg = weather?.windDeg,
                windSpeedMs = weather?.windSpeedMs
            )
            val statusColor = when (cw.sector) {
                RelativeWindSector.HEADWIND -> palette.warm
                RelativeWindSector.TAILWIND -> palette.good
                RelativeWindSector.CROSSWIND_LEFT,
                RelativeWindSector.CROSSWIND_RIGHT -> palette.accent
                RelativeWindSector.CALM -> palette.secondary
                RelativeWindSector.UNKNOWN -> palette.muted
            }
            val primary = cw.headingDeg?.let { "${cw.headingCardinal} $it°" }
                ?: if (pt) "Sem bússola" else "No compass"
            val speedStr = cw.windSpeedKmh?.let { "${it.roundToInt()} km/h" } ?: ""
            val secondary = when (cw.sector) {
                RelativeWindSector.HEADWIND -> if (pt) "Vento de Proa $speedStr" else "Headwind $speedStr"
                RelativeWindSector.TAILWIND -> if (pt) "Vento de Cauda $speedStr" else "Tailwind $speedStr"
                RelativeWindSector.CROSSWIND_RIGHT -> if (pt) "Lateral Dir. $speedStr" else "Crosswind R $speedStr"
                RelativeWindSector.CROSSWIND_LEFT -> if (pt) "Lateral Esq. $speedStr" else "Crosswind L $speedStr"
                RelativeWindSector.CALM -> if (pt) "Vento Calmo" else "Calm Wind"
                RelativeWindSector.UNKNOWN -> if (pt) "Aguardando sensor" else "Waiting sensor"
            }
            val frac = cw.headingDeg?.let { it / 360f } ?: 0f
            val windBars = cw.windSpeedKmh?.let { (it / 12.0).roundToInt().coerceIn(1, 4) } ?: 0
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Bússola & Vento" else "Compass & Wind",
                hudCode = "HDG // WND",
                primaryValue = primary,
                secondaryLine = secondary.trim(),
                fraction = frac,
                discreteBars = windBars,
                maxBars = 4,
                isSignalKind = false,
                icon = Icons.Rounded.Explore,
                statusColor = statusColor,
                gaugeSpec = MiniGaugeVisualSpec.CompassWindDial(
                    headingDeg = (cw.headingDeg ?: 0).toFloat(),
                    relativeWindDeg = cw.signedRelativeDeg?.toFloat(),
                    hasHeading = cw.headingDeg != null
                )
            )
        }

        WeatherWidgetKind.MINI_LUX_SOLAR -> {
            val luxFusion = SensorFusionMath.computeLuxSolarFusion(
                ambientLux = sensor.ambientLux,
                solarWm2 = weather?.extendedMetrics?.shortwaveRadiationWm2,
                uvIndex = weather?.extendedMetrics?.uvIndex,
                isNight = isNightPeriod
            )
            val statusColor = when (luxFusion.zone) {
                AmbientLightZone.DIRECT_SUN -> palette.danger
                AmbientLightZone.OUTDOOR_SHADE -> palette.warm
                AmbientLightZone.BRIGHT_INDOOR -> palette.good
                AmbientLightZone.INDOOR_NORMAL -> palette.accent
                AmbientLightZone.DIM_INDOOR, AmbientLightZone.PITCH_DARK -> palette.secondary
                AmbientLightZone.UNKNOWN -> palette.muted
            }
            val primary = luxFusion.ambientLux?.let { SensorFusionMath.formatCompactLux(it) } ?: "-- lx"
            val zoneText = when (luxFusion.zone) {
                AmbientLightZone.PITCH_DARK -> if (pt) "Escuro" else "Dark"
                AmbientLightZone.DIM_INDOOR -> if (pt) "Interno Fraco" else "Dim Indoor"
                AmbientLightZone.INDOOR_NORMAL -> if (pt) "Interno" else "Indoor"
                AmbientLightZone.BRIGHT_INDOOR -> if (pt) "Claro Interno" else "Bright Indoor"
                AmbientLightZone.OUTDOOR_SHADE -> if (pt) "Externo Sombra" else "Outdoor Shade"
                AmbientLightZone.DIRECT_SUN -> if (pt) "Sol Direto" else "Direct Sun"
                AmbientLightZone.UNKNOWN -> if (pt) "Sem sensor" else "No sensor"
            }
            val uvPart = luxFusion.outdoorUvIndex?.let { uv ->
                val prefix = if (luxFusion.likelyOutdoors) "UV" else if (pt) "Ext. UV" else "Out UV"
                " • $prefix ${"%.1f".format(uv)}"
            } ?: luxFusion.outdoorSolarWm2?.let { wm2 ->
                " • ${wm2.roundToInt()} W/m²"
            } ?: ""
            val icon = if (isNightPeriod && !luxFusion.likelyOutdoors) Icons.Rounded.NightsStay else Icons.Rounded.LightMode
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Luz & UV" else "Light & UV",
                hudCode = if (luxFusion.likelyOutdoors) "LUX // SUN" else "LUX // UV",
                primaryValue = primary,
                secondaryLine = "$zoneText$uvPart",
                fraction = luxFusion.logFraction,
                discreteBars = (luxFusion.logFraction * 4f).roundToInt().coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = icon,
                statusColor = statusColor,
                isAlert = luxFusion.likelyOutdoors && (luxFusion.outdoorUvIndex ?: 0.0) >= 8.0
            )
        }

        WeatherWidgetKind.MINI_THERMAL_COMFORT -> {
            val th = SensorFusionMath.computeThermalComfortFusion(
                ambientTempC = sensor.ambientTempCelsius,
                batteryTempC = s.batteryTempCelsius,
                weatherTempC = weather?.tempCelsius,
                feelsLikeC = weather?.feelsLikeCelsius,
                dewPointC = weather?.extendedMetrics?.dewPointCelsius
            )
            val dewComfort = th.dewPointC?.let { dp ->
                when {
                    dp < 6.0 -> if (pt) "Seco" else "Dry"
                    dp < 15.0 -> if (pt) "Conforto" else "Comfy"
                    dp < 19.0 -> if (pt) "Úmido" else "Humid"
                    else -> if (pt) "Abafado" else "Muggy"
                }
            }
            val statusColor = when {
                th.batteryTempC >= 41f -> palette.danger
                (th.primaryTempC ?: 20.0) >= 31.0 -> palette.warm
                (th.primaryTempC ?: 20.0) <= 6.0 -> Color(0xFF7DD3FC)
                else -> palette.good
            }
            val primary = th.primaryTempC?.let { "${"%.1f".format(it)}°" }
                ?: "${"%.0f".format(th.batteryTempC)}°"
            val secondary = when {
                th.usesHardwareAmbientSensor && th.deltaIndoorOutdoorC != null -> {
                    val sign = if (th.deltaIndoorOutdoorC >= 0) "+" else ""
                    val outLabel = if (pt) "Ext" else "Out"
                    "$outLabel ${"%.0f".format(th.outdoorTempC ?: 0.0)}° (Δ$sign${"%.0f".format(th.deltaIndoorOutdoorC)}°)"
                }
                th.dewPointC != null -> {
                    val dpLabel = if (pt) "Orv" else "Dew"
                    val devLabel = if (pt) "Ap" else "Dev"
                    "$dpLabel ${"%.0f".format(th.dewPointC)}° • ${dewComfort ?: ""} • $devLabel ${"%.0f".format(th.batteryTempC)}°"
                }
                else -> {
                    val devLabel = if (pt) "Aparelho" else "Device"
                    "$devLabel ${"%.1f".format(th.batteryTempC)}°C"
                }
            }
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Térmica & Orvalho" else "Thermal & Dew",
                hudCode = if (th.usesHardwareAmbientSensor) "THM // AMB" else "THM // DEW",
                primaryValue = primary,
                secondaryLine = secondary.trim(),
                fraction = th.comfortFraction,
                discreteBars = (th.comfortFraction * 4f).roundToInt().coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = Icons.Rounded.Thermostat,
                statusColor = statusColor,
                isAlert = th.batteryTempC >= 41f
            )
        }

        WeatherWidgetKind.MINI_AIR_DENSITY -> {
            val pressureUsed = sensor.pressureHpa?.toDouble()
                ?: weather?.extendedMetrics?.surfacePressureHpa
                ?: weather?.pressureHpa?.toDouble()
            val tempUsed = sensor.ambientTempCelsius?.toDouble() ?: weather?.tempCelsius
            val humidityUsed = sensor.ambientHumidityPercent?.roundToInt() ?: weather?.humidityPercent
            val air = SensorFusionMath.computeAirDensityFusion(
                pressureHpa = pressureUsed,
                tempCelsius = tempUsed,
                humidityPercent = humidityUsed
            )
            val statusColor = when {
                air.airDensityKgM3 == null -> palette.muted
                air.isThinAir -> palette.warm
                air.isDenseAir -> palette.good
                else -> palette.accent
            }
            val primary = air.densityAltitudeMeters?.let { "DA ${it.roundToInt()}m" } ?: "--"
            val secondary = if (air.airDensityKgM3 != null && air.speedOfSoundMs != null) {
                val tag = when {
                    air.isThinAir -> if (pt) "Rarefeito" else "Thin"
                    air.isDenseAir -> if (pt) "Denso" else "Dense"
                    else -> if (pt) "Padrão" else "Std"
                }
                "${"%.2f".format(air.airDensityKgM3)} kg/m³ • $tag • ${air.speedOfSoundMs.roundToInt()}m/s"
            } else {
                if (pt) "Aguardando clima/baro" else "Waiting baro/weather"
            }
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Alt. Densidade" else "Density Alt",
                hudCode = "AIR // RHO",
                primaryValue = primary,
                secondaryLine = secondary,
                fraction = air.performanceFraction,
                discreteBars = (air.performanceFraction * 4f).roundToInt().coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = Icons.Rounded.Air,
                statusColor = statusColor
            )
        }

        WeatherWidgetKind.MINI_INCLINOMETER -> {
            val lvl = SensorFusionMath.computeLevelStatus(sensor.pitchDeg, sensor.rollDeg)
            val statusColor = when {
                lvl.totalTiltDeg == null -> palette.muted
                lvl.isLevel -> palette.good
                lvl.totalTiltDeg <= 10f -> palette.accent
                else -> palette.warm
            }
            val primary = lvl.totalTiltDeg?.let { "${"%.1f".format(it)}°" } ?: "--°"
            val secondary = if (lvl.pitchDeg != null && lvl.rollDeg != null) {
                val badge = if (lvl.isLevel) (if (pt) "Nivelado" else "Level") else (if (pt) "Inclinado" else "Tilted")
                "$badge • P ${lvl.pitchDeg.roundToInt()}° R ${lvl.rollDeg.roundToInt()}°"
            } else {
                if (pt) "Sem giroscópio" else "No orientation sensor"
            }
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Nível de Bolha" else "Spirit Level",
                hudCode = if (lvl.isLevel) "LVL // OK" else "LVL // TILT",
                primaryValue = primary,
                secondaryLine = secondary,
                fraction = lvl.levelAccuracyFraction,
                discreteBars = (lvl.levelAccuracyFraction * 4f).roundToInt().coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = Icons.Rounded.Straighten,
                statusColor = statusColor,
                gaugeSpec = MiniGaugeVisualSpec.SpiritLevelBubble(
                    pitchDeg = lvl.pitchDeg ?: 0f,
                    rollDeg = lvl.rollDeg ?: 0f,
                    isLevel = lvl.isLevel,
                    hasReading = lvl.totalTiltDeg != null
                )
            )
        }

        WeatherWidgetKind.MINI_MAGNETOMETER -> {
            val mag = SensorFusionMath.classifyMagneticFieldUt(sensor.magneticFieldUt)
            val statusColor = when (mag.zone) {
                MagneticZone.MAGNET_NEAR -> palette.danger
                MagneticZone.ELEVATED_EMF -> palette.warm
                MagneticZone.EARTH_NORMAL -> palette.good
                MagneticZone.LOW_SHIELDED -> palette.accent
                MagneticZone.UNKNOWN -> palette.muted
            }
            val primary = mag.microTesla?.let { "${it.roundToInt()} µT" } ?: "-- µT"
            val secondary = when (mag.zone) {
                MagneticZone.MAGNET_NEAR -> if (pt) "Imã / EMF Forte!" else "Magnet / Strong EMF!"
                MagneticZone.ELEVATED_EMF -> if (pt) "Campo Elevado" else "Elevated Field"
                MagneticZone.EARTH_NORMAL -> if (pt) "Campo Terrestre Normal" else "Normal Earth Field"
                MagneticZone.LOW_SHIELDED -> if (pt) "Campo Baixo / Blindado" else "Low / Shielded Field"
                MagneticZone.UNKNOWN -> if (pt) "Sem magnetômetro" else "No magnetometer"
            }
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Campo Magnético" else "Magnetic Field",
                hudCode = if (mag.zone == MagneticZone.MAGNET_NEAR) "MAG // EMF!" else "MAG // uT",
                primaryValue = primary,
                secondaryLine = secondary,
                fraction = mag.fraction,
                discreteBars = (mag.fraction * 4f).roundToInt().coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = Icons.Rounded.Sensors,
                statusColor = statusColor,
                isAlert = mag.zone == MagneticZone.MAGNET_NEAR
            )
        }

        WeatherWidgetKind.MINI_MOTION_GFORCE -> {
            val motion = SensorFusionMath.classifyMotionGForce(
                gForce = sensor.gForce,
                peakGForce = sensor.peakGForce,
                linearMs2 = sensor.linearAccelMs2
            )
            val statusColor = when (motion.level) {
                MotionLevel.HIGH_G -> palette.danger
                MotionLevel.ACTIVE -> palette.warm
                MotionLevel.LIGHT_MOTION -> palette.accent
                MotionLevel.STILL -> palette.good
                MotionLevel.UNKNOWN -> palette.muted
            }
            val primary = motion.gForce?.let { "${"%.2f".format(it)} g" } ?: "-- g"
            val stateLabel = when (motion.level) {
                MotionLevel.STILL -> if (pt) "Parado" else "Still"
                MotionLevel.LIGHT_MOTION -> if (pt) "Leve" else "Light"
                MotionLevel.ACTIVE -> if (pt) "Ativo" else "Active"
                MotionLevel.HIGH_G -> if (pt) "Alta Força G" else "High G"
                MotionLevel.UNKNOWN -> if (pt) "Sem acelerômetro" else "No accelerometer"
            }
            val peakPart = motion.peakGForce?.let { " • ${if (pt) "Pico" else "Peak"} ${"%.2f".format(it)}g" } ?: ""
            MiniWidgetDisplayModel(
                shortLabel = if (pt) "Movimento & G" else "Motion & G",
                hudCode = "ACC // G",
                primaryValue = primary,
                secondaryLine = "$stateLabel$peakPart",
                fraction = motion.fraction,
                discreteBars = (motion.fraction * 4f).roundToInt().coerceIn(0, 4),
                maxBars = 4,
                isSignalKind = false,
                icon = Icons.Rounded.Vibration,
                statusColor = statusColor,
                isAlert = motion.level == MotionLevel.HIGH_G
            )
        }

        else -> MiniWidgetDisplayModel(
            shortLabel = kind.title(),
            hudCode = "SYS",
            primaryValue = "--",
            secondaryLine = "",
            fraction = 0f,
            discreteBars = 0,
            maxBars = 4,
            isSignalKind = false,
            icon = Icons.Rounded.Memory,
            statusColor = palette.accent
        )
    }
}

@Composable
private fun RadialGaugeVisual(
    model: MiniWidgetDisplayModel,
    palette: WidgetTintPalette,
    sizeDp: Dp,
    strokeDp: Dp
) {
    when (val spec = model.gaugeSpec) {
        is MiniGaugeVisualSpec.SpiritLevelBubble -> {
            SpiritLevelBubbleVisual(
                spec = spec,
                statusColor = model.statusColor,
                sizeDp = sizeDp
            )
            return
        }

        is MiniGaugeVisualSpec.CompassWindDial -> {
            CompassWindDialVisual(
                spec = spec,
                statusColor = model.statusColor,
                palette = palette,
                sizeDp = sizeDp
            )
            return
        }

        is MiniGaugeVisualSpec.AltitudeFreezeMeter -> {
            AltitudeFreezeMeterVisual(
                spec = spec,
                model = model,
                palette = palette,
                sizeDp = sizeDp,
                strokeDp = strokeDp
            )
            return
        }

        MiniGaugeVisualSpec.StandardRing -> Unit
    }

    Box(
        modifier = Modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeDp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            if (model.fraction > 0.01f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            model.statusColor.copy(alpha = 0.72f),
                            model.statusColor,
                            palette.primary.copy(alpha = 0.92f)
                        )
                    ),
                    startAngle = 135f,
                    sweepAngle = 270f * model.fraction.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = model.icon,
            contentDescription = model.shortLabel,
            tint = model.statusColor,
            modifier = Modifier.size(sizeDp * 0.40f)
        )
    }
}

@Composable
private fun AltitudeFreezeMeterVisual(
    spec: MiniGaugeVisualSpec.AltitudeFreezeMeter,
    model: MiniWidgetDisplayModel,
    palette: WidgetTintPalette,
    sizeDp: Dp,
    strokeDp: Dp
) {
    val iceCyan = Color(0xFF7DD3FC)
    Box(
        modifier = Modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeDp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val radius = (size.minDimension - strokePx) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Base altitude track
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Upper freezing zone arc highlight (top 18% of track)
            if (spec.hasFreezingLine) {
                drawArc(
                    color = iceCyan.copy(alpha = if (spec.aboveFreezing) 0.85f else 0.35f),
                    startAngle = 355f,
                    sweepAngle = 50f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Current altitude sweep
            val sweepFrac = spec.altitudeFraction.coerceIn(0.03f, 1f)
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = 0.78f),
                        model.statusColor,
                        iceCyan
                    )
                ),
                startAngle = 135f,
                sweepAngle = 270f * sweepFrac,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Freezing line crisp tick marker at 90% of arc (378 deg = 18 deg)
            if (spec.hasFreezingLine) {
                val freezeRad = (135.0 + 270.0 * 0.90) * PI / 180.0
                val inner = Offset(
                    center.x + ((radius - strokePx * 0.9f) * cos(freezeRad)).toFloat(),
                    center.y + ((radius - strokePx * 0.9f) * sin(freezeRad)).toFloat()
                )
                val outer = Offset(
                    center.x + ((radius + strokePx * 0.65f) * cos(freezeRad)).toFloat(),
                    center.y + ((radius + strokePx * 0.65f) * sin(freezeRad)).toFloat()
                )
                drawLine(color = iceCyan, start = inner, end = outer, strokeWidth = strokePx * 0.55f, cap = StrokeCap.Round)
            }

            // Live altitude beacon dot
            val dotRad = (135.0 + 270.0 * sweepFrac) * PI / 180.0
            val dotPos = Offset(
                center.x + (radius * cos(dotRad)).toFloat(),
                center.y + (radius * sin(dotRad)).toFloat()
            )
            drawCircle(color = Color.White, radius = strokePx * 0.68f, center = dotPos)
        }
        Icon(
            imageVector = model.icon,
            contentDescription = model.shortLabel,
            tint = model.statusColor,
            modifier = Modifier.size(sizeDp * 0.38f)
        )
    }
}

@Composable
private fun CompassWindDialVisual(
    spec: MiniGaugeVisualSpec.CompassWindDial,
    statusColor: Color,
    palette: WidgetTintPalette,
    sizeDp: Dp
) {
    Box(
        modifier = Modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.45f
            val stroke = (size.minDimension * 0.055f).coerceAtLeast(1.5f)

            // Outer dial ring
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.24f),
                radius = radius,
                center = center,
                style = Stroke(width = stroke)
            )

            // 8 compass tick marks rotated by -headingDeg so North orbits accurately
            val headingOffset = if (spec.hasHeading) -spec.headingDeg else 0f
            for (i in 0 until 8) {
                val deg = i * 45f + headingOffset - 90f
                val rad = deg * PI / 180.0
                val isNorth = i == 0
                val isCardinal = i % 2 == 0
                val innerR = radius * if (isNorth) 0.66f else if (isCardinal) 0.76f else 0.84f
                val start = Offset(
                    center.x + (innerR * cos(rad)).toFloat(),
                    center.y + (innerR * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (radius * cos(rad)).toFloat(),
                    center.y + (radius * sin(rad)).toFloat()
                )
                drawLine(
                    color = if (isNorth) Color(0xFFFF6B6B) else Color.White.copy(alpha = if (isCardinal) 0.55f else 0.24f),
                    start = start,
                    end = end,
                    strokeWidth = if (isNorth) stroke * 1.45f else stroke * 0.75f,
                    cap = StrokeCap.Round
                )
            }

            // Phone forward lubber line (top fixed tick)
            drawLine(
                color = palette.primary.copy(alpha = 0.9f),
                start = Offset(center.x, center.y - radius * 1.06f),
                end = Offset(center.x, center.y - radius * 0.78f),
                strokeWidth = stroke * 1.25f,
                cap = StrokeCap.Round
            )

            // Relative wind vector arrow (points FROM where wind hits the user toward center)
            val relWind = spec.relativeWindDeg
            if (relWind != null) {
                val windFromRad = (relWind - 90f) * PI / 180.0
                val tailR = radius * 0.72f
                val tipR = radius * 0.34f
                val tail = Offset(
                    center.x + (tailR * cos(windFromRad)).toFloat(),
                    center.y + (tailR * sin(windFromRad)).toFloat()
                )
                val tip = Offset(
                    center.x - (tipR * cos(windFromRad)).toFloat(),
                    center.y - (tipR * sin(windFromRad)).toFloat()
                )
                drawLine(
                    color = statusColor,
                    start = tail,
                    end = tip,
                    strokeWidth = stroke * 1.35f,
                    cap = StrokeCap.Round
                )
                // Arrowhead at tip (pointing in direction wind flows)
                val flowRad = windFromRad + PI
                val headLen = radius * 0.24f
                val leftWing = Offset(
                    tip.x - (headLen * cos(flowRad - 0.52)).toFloat(),
                    tip.y - (headLen * sin(flowRad - 0.52)).toFloat()
                )
                val rightWing = Offset(
                    tip.x - (headLen * cos(flowRad + 0.52)).toFloat(),
                    tip.y - (headLen * sin(flowRad + 0.52)).toFloat()
                )
                val path = Path().apply {
                    moveTo(tip.x, tip.y)
                    lineTo(leftWing.x, leftWing.y)
                    lineTo(rightWing.x, rightWing.y)
                    close()
                }
                drawPath(path = path, color = statusColor)
            } else {
                drawCircle(color = statusColor, radius = radius * 0.14f, center = center)
            }
        }
    }
}

@Composable
private fun SpiritLevelBubbleVisual(
    spec: MiniGaugeVisualSpec.SpiritLevelBubble,
    statusColor: Color,
    sizeDp: Dp
) {
    Box(
        modifier = Modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.45f
            val stroke = (size.minDimension * 0.05f).coerceAtLeast(1.3f)

            // Outer spirit vial ring
            drawCircle(
                color = statusColor.copy(alpha = if (spec.isLevel) 0.18f else 0.08f),
                radius = radius,
                center = center
            )
            drawCircle(
                color = statusColor.copy(alpha = if (spec.isLevel) 0.85f else 0.35f),
                radius = radius,
                center = center,
                style = Stroke(width = stroke)
            )
            // Target center reticle
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = radius * 0.36f,
                center = center,
                style = Stroke(width = stroke * 0.75f)
            )
            // Crosshairs
            drawLine(
                color = Color.White.copy(alpha = 0.18f),
                start = Offset(center.x - radius * 0.86f, center.y),
                end = Offset(center.x + radius * 0.86f, center.y),
                strokeWidth = stroke * 0.6f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.18f),
                start = Offset(center.x, center.y - radius * 0.86f),
                end = Offset(center.x, center.y + radius * 0.86f),
                strokeWidth = stroke * 0.6f
            )

            // Live bubble offset clamped inside vial
            val maxShift = radius * 0.56f
            val normX = (spec.rollDeg / 30f).coerceIn(-1f, 1f)
            val normY = (-spec.pitchDeg / 30f).coerceIn(-1f, 1f)
            val mag = kotlin.math.hypot(normX.toDouble(), normY.toDouble()).toFloat()
            val clampedX = if (mag > 1f) normX / mag else normX
            val clampedY = if (mag > 1f) normY / mag else normY
            val bubbleCenter = Offset(
                center.x + clampedX * maxShift,
                center.y + clampedY * maxShift
            )
            val bubbleR = radius * 0.26f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.95f), statusColor),
                    center = Offset(bubbleCenter.x - bubbleR * 0.25f, bubbleCenter.y - bubbleR * 0.25f),
                    radius = bubbleR * 1.25f
                ),
                radius = bubbleR,
                center = bubbleCenter
            )
        }
    }
}

@Composable
private fun MiniLevelMeter(
    model: MiniWidgetDisplayModel,
    barHeightDp: Dp = if (model.isSignalKind) 18.dp else 10.dp,
    modifier: Modifier = Modifier
) {
    val corner = (barHeightDp.value * 0.30f).coerceIn(2f, 6f).dp
    val gap = (barHeightDp.value * 0.24f).coerceIn(2.5f, 5.5f).dp
    if (model.isSignalKind) {
        Row(
            modifier = modifier.height(barHeightDp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.Bottom
        ) {
            val fractions = floatArrayOf(0.32f, 0.54f, 0.77f, 1.0f)
            fractions.forEachIndexed { idx, heightFrac ->
                val active = idx < model.discreteBars
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(heightFrac)
                        .clip(RoundedCornerShape(corner))
                        .background(
                            if (active) model.statusColor else Color.White.copy(alpha = 0.14f)
                        )
                )
            }
        }
    } else {
        val segments = 10
        val activeSegments = (model.fraction * segments).roundToInt().coerceIn(0, segments)
        Row(
            modifier = modifier.height(barHeightDp),
            horizontalArrangement = Arrangement.spacedBy(gap * 0.75f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(segments) { idx ->
                val active = idx < activeSegments
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(corner))
                        .background(
                            if (active) model.statusColor else Color.White.copy(alpha = 0.14f)
                        )
                )
            }
        }
    }
}

@Composable
private fun HudEqualizerBars(
    model: MiniWidgetDisplayModel,
    maxHeightDp: Float,
    barWidthDp: Float,
    gapDp: Float
) {
    val count = model.maxBars.coerceAtLeast(3)
    Row(
        horizontalArrangement = Arrangement.spacedBy(gapDp.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        repeat(count) { idx ->
            val active = idx < model.discreteBars
            val frac = (0.34f + 0.66f * ((idx + 1).toFloat() / count.toFloat())).coerceIn(0.3f, 1f)
            Box(
                modifier = Modifier
                    .width(barWidthDp.dp)
                    .height((maxHeightDp * frac).coerceAtLeast(4f).dp)
                    .clip(RoundedCornerShape((barWidthDp * 0.35f).coerceIn(1f, 3f).dp))
                    .background(
                        if (active) model.statusColor else Color.White.copy(alpha = 0.16f)
                    )
            )
        }
    }
}

@Composable
private fun MiniGaugeOrIconBadge(
    model: MiniWidgetDisplayModel,
    palette: WidgetTintPalette,
    badgeDp: Dp
) {
    val iconDp = (badgeDp.value * 0.52f).coerceIn(11f, 32f).dp
    when (val spec = model.gaugeSpec) {
        is MiniGaugeVisualSpec.SpiritLevelBubble -> {
            SpiritLevelBubbleVisual(spec = spec, statusColor = model.statusColor, sizeDp = badgeDp)
        }

        is MiniGaugeVisualSpec.CompassWindDial -> {
            CompassWindDialVisual(spec = spec, statusColor = model.statusColor, palette = palette, sizeDp = badgeDp)
        }

        else -> {
            Box(
                modifier = Modifier
                    .size(badgeDp)
                    .clip(CircleShape)
                    .background(model.statusColor.copy(alpha = 0.14f))
                    .border(0.5.dp, model.statusColor.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = model.icon,
                    contentDescription = null,
                    tint = model.statusColor,
                    modifier = Modifier.size(iconDp)
                )
            }
        }
    }
}

@Composable
private fun MiniRingGaugeStyle(
    model: MiniWidgetDisplayModel,
    aspect: MiniLayoutAspect,
    palette: WidgetTintPalette,
    fitScale: Float,
    userScale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow
) {
    val noFontPad = PlatformTextStyle(includeFontPadding = false)
    val labelBaseStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
        lineHeight = TextUnit.Unspecified,
        platformStyle = noFontPad
    )
    val valueBaseStyle = MaterialTheme.typography.titleLarge.copy(
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
        lineHeight = TextUnit.Unspecified,
        shadow = textShadow,
        platformStyle = noFontPad
    )
    val subBaseStyle = MaterialTheme.typography.bodySmall.copy(
        lineHeight = TextUnit.Unspecified,
        platformStyle = noFontPad
    )

    when (aspect) {
        MiniLayoutAspect.MICRO -> {
            val isWideMicro = availWidthDp >= availHeightDp * 1.42f
            if (isWideMicro) {
                val ringDp = (availHeightDp * 0.72f).coerceIn(24f, 44f).dp
                val strokeDp = (ringDp.value * 0.12f).coerceIn(2.8f, 5.5f).dp
                val gapDp = 6f
                val valW = (availWidthDp - ringDp.value - gapDp).coerceAtLeast(32f)
                val valSp = rememberFitMiniFontSp(
                    text = model.primaryValue,
                    desiredSp = (availHeightDp * 0.36f * userScale).coerceIn(13f, 24f),
                    minSp = 10f,
                    maxWidthDp = valW,
                    maxHeightDp = availHeightDp * 0.78f,
                    style = valueBaseStyle
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gapDp.dp, Alignment.CenterHorizontally)
                ) {
                    RadialGaugeVisual(model, palette, ringDp, strokeDp)
                    Text(
                        text = model.primaryValue,
                        style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                val ringDp = (minOf(availWidthDp, availHeightDp) * 0.44f).coerceIn(22f, 38f).dp
                val strokeDp = (ringDp.value * 0.12f).coerceIn(2.6f, 4.8f).dp
                val valSp = rememberFitMiniFontSp(
                    text = model.primaryValue,
                    desiredSp = (availHeightDp * 0.30f * userScale).coerceIn(13f, 24f),
                    minSp = 10f,
                    maxWidthDp = availWidthDp,
                    maxHeightDp = (availHeightDp - ringDp.value - 2f).coerceAtLeast(14f),
                    style = valueBaseStyle
                )
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RadialGaugeVisual(model, palette, ringDp, strokeDp)
                    Text(
                        text = model.primaryValue,
                        style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                        color = palette.primary,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        MiniLayoutAspect.WIDE_STRIP -> {
            val ringDp = (availHeightDp * 0.72f).coerceIn(32f, 84f).dp
            val strokeDp = (ringDp.value * 0.115f).coerceIn(3.5f, 8.5f).dp
            val gapDp = (availHeightDp * 0.11f).coerceIn(8f, 18f)
            val valueBudgetW = (availWidthDp * 0.34f).coerceIn(64f, 220f)
            val midColW = (availWidthDp - ringDp.value - valueBudgetW - gapDp * 2f).coerceAtLeast(70f)

            val labelSp = rememberFitMiniFontSp(
                text = model.shortLabel,
                desiredSp = (11f * fitScale).coerceIn(9.5f, 18f),
                minSp = 8.5f,
                maxWidthDp = midColW,
                maxHeightDp = availHeightDp * 0.28f,
                style = labelBaseStyle
            )
            val subMaxLines = if (availHeightDp >= 78f) 2 else 1
            val subSp = rememberFitMiniFontSp(
                text = model.secondaryLine,
                desiredSp = (11.5f * fitScale).coerceIn(9.5f, 17f),
                minSp = 8.5f,
                maxWidthDp = midColW,
                maxHeightDp = availHeightDp * 0.56f,
                style = subBaseStyle,
                maxLines = subMaxLines
            )
            val valSp = rememberFitMiniFontSp(
                text = model.primaryValue,
                desiredSp = (availHeightDp * 0.36f * userScale).coerceIn(17f, 48f),
                minSp = 13f,
                maxWidthDp = valueBudgetW,
                maxHeightDp = availHeightDp * 0.85f,
                style = valueBaseStyle
            )
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gapDp.dp)
            ) {
                RadialGaugeVisual(model, palette, ringDp, strokeDp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                    Text(
                        text = model.shortLabel,
                        style = labelBaseStyle.copy(fontSize = labelSp.sp),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = model.secondaryLine,
                        style = subBaseStyle.copy(fontSize = subSp.sp, lineHeight = (subSp * 1.12f).sp),
                        color = palette.secondary,
                        maxLines = subMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = model.primaryValue,
                    style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                    color = palette.primary,
                    maxLines = 1,
                    textAlign = TextAlign.End
                )
            }
        }

        MiniLayoutAspect.TALL_PORTRAIT -> {
            val showLabel = availHeightDp >= 82f
            val showSub = availHeightDp >= 70f && model.secondaryLine.isNotBlank()
            val subMaxLines = if (availHeightDp >= 122f) 2 else 1
            val ringFracH = when {
                availHeightDp < 108f -> 0.33f
                availHeightDp < 140f -> 0.38f
                else -> 0.42f
            }
            val ringDp = minOf(availWidthDp * 0.54f, availHeightDp * ringFracH).coerceIn(26f, 128f).dp
            val strokeDp = (ringDp.value * 0.115f).coerceIn(2.8f, 9f).dp
            val gapDp = (availHeightDp * 0.024f).coerceIn(1.5f, 10f)
            val textHeightBudget = (availHeightDp - ringDp.value - gapDp * 2f - 4f).coerceAtLeast(28f)
            val labelFrac = if (showLabel) 0.22f else 0f
            val subFrac = if (showSub) 0.25f else 0f
            val valFrac = (0.94f - labelFrac - subFrac).coerceAtLeast(0.42f)

            val labelSp = rememberFitMiniFontSp(
                text = model.shortLabel,
                desiredSp = (availHeightDp * 0.10f * userScale).coerceIn(9f, 17f),
                minSp = 8f,
                maxWidthDp = availWidthDp,
                maxHeightDp = (textHeightBudget * labelFrac).coerceAtLeast(10f),
                style = labelBaseStyle
            )
            val valSp = rememberFitMiniFontSp(
                text = model.primaryValue,
                desiredSp = (availHeightDp * 0.23f * userScale).coerceIn(14f, 46f),
                minSp = 11f,
                maxWidthDp = availWidthDp,
                maxHeightDp = textHeightBudget * valFrac,
                style = valueBaseStyle
            )
            val subSp = rememberFitMiniFontSp(
                text = model.secondaryLine,
                desiredSp = (availHeightDp * 0.10f * userScale).coerceIn(9f, 16f),
                minSp = 8f,
                maxWidthDp = availWidthDp,
                maxHeightDp = (textHeightBudget * subFrac).coerceAtLeast(10f),
                style = subBaseStyle,
                maxLines = subMaxLines
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gapDp.dp, Alignment.CenterVertically)
            ) {
                RadialGaugeVisual(model, palette, ringDp, strokeDp)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    if (showLabel) {
                        Text(
                            text = model.shortLabel,
                            style = labelBaseStyle.copy(fontSize = labelSp.sp, lineHeight = (labelSp * 1.1f).sp),
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = model.primaryValue,
                        style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = (valSp * 1.05f).sp),
                        color = palette.primary,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showSub) {
                        Text(
                            text = model.secondaryLine,
                            style = subBaseStyle.copy(fontSize = subSp.sp, lineHeight = (subSp * 1.12f).sp),
                            color = palette.secondary,
                            maxLines = subMaxLines,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        MiniLayoutAspect.BALANCED -> {
            val ringDp = minOf(availWidthDp * 0.31f, availHeightDp * 0.64f).coerceIn(36f, 128f).dp
            val strokeDp = (ringDp.value * 0.115f).coerceIn(3.5f, 9f).dp
            val gapDp = (availWidthDp * 0.048f).coerceIn(7f, 18f)
            val textColW = (availWidthDp - ringDp.value - gapDp).coerceAtLeast(58f)
            val showSub = availHeightDp >= 64f && model.secondaryLine.isNotBlank()
            val subMaxLines = if (availHeightDp >= 78f) 2 else 1

            val labelSp = rememberFitMiniFontSp(
                text = model.shortLabel,
                desiredSp = (availHeightDp * 0.125f * userScale).coerceIn(9.5f, 19f),
                minSp = 8.5f,
                maxWidthDp = textColW,
                maxHeightDp = availHeightDp * 0.22f,
                style = labelBaseStyle.copy(letterSpacing = 0.2.sp)
            )
            val valSp = rememberFitMiniFontSp(
                text = model.primaryValue,
                desiredSp = (availHeightDp * 0.285f * userScale).coerceIn(16f, 54f),
                minSp = 12f,
                maxWidthDp = textColW,
                maxHeightDp = availHeightDp * (if (showSub) 0.40f else 0.56f),
                style = valueBaseStyle
            )
            val subSp = rememberFitMiniFontSp(
                text = model.secondaryLine,
                desiredSp = (availHeightDp * 0.12f * userScale).coerceIn(9.5f, 18f),
                minSp = 8.2f,
                maxWidthDp = textColW,
                maxHeightDp = availHeightDp * (if (subMaxLines == 2) 0.34f else 0.22f),
                style = subBaseStyle,
                maxLines = subMaxLines
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gapDp.dp)
            ) {
                RadialGaugeVisual(model, palette, ringDp, strokeDp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy((availHeightDp * 0.02f).coerceIn(1.5f, 6f).dp, Alignment.CenterVertically)
                ) {
                    Text(
                        text = model.shortLabel,
                        style = labelBaseStyle.copy(fontSize = labelSp.sp, lineHeight = (labelSp * 1.1f).sp, letterSpacing = 0.2.sp),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = model.primaryValue,
                        style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = (valSp * 1.05f).sp),
                        color = palette.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showSub) {
                        Text(
                            text = model.secondaryLine,
                            style = subBaseStyle.copy(fontSize = subSp.sp, lineHeight = (subSp * 1.12f).sp),
                            color = palette.secondary,
                            maxLines = subMaxLines,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCleanMetricStyle(
    model: MiniWidgetDisplayModel,
    aspect: MiniLayoutAspect,
    palette: WidgetTintPalette,
    fitScale: Float,
    userScale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow
) {
    val noFontPad = PlatformTextStyle(includeFontPadding = false)
    val labelBaseStyle = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        lineHeight = TextUnit.Unspecified,
        platformStyle = noFontPad
    )
    val valueBaseStyle = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
        lineHeight = TextUnit.Unspecified,
        shadow = textShadow,
        platformStyle = noFontPad
    )
    val subBaseStyle = MaterialTheme.typography.bodySmall.copy(
        lineHeight = TextUnit.Unspecified,
        platformStyle = noFontPad
    )

    when (aspect) {
        MiniLayoutAspect.MICRO -> {
            val isWideMicro = availWidthDp >= availHeightDp * 1.45f
            if (isWideMicro) {
                val iconDp = (availHeightDp * 0.44f).coerceIn(16f, 26f)
                val valW = (availWidthDp - iconDp - 6f).coerceAtLeast(32f)
                val valSp = rememberFitMiniFontSp(
                    text = model.primaryValue,
                    desiredSp = (availHeightDp * 0.38f * userScale).coerceIn(13f, 26f),
                    minSp = 10f,
                    maxWidthDp = valW,
                    maxHeightDp = availHeightDp * 0.82f,
                    style = valueBaseStyle
                )
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(model.icon, contentDescription = null, tint = model.statusColor, modifier = Modifier.size(iconDp.dp))
                    Text(
                        text = model.primaryValue,
                        style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                        color = palette.primary,
                        maxLines = 1
                    )
                }
            } else {
                val iconDp = (availHeightDp * 0.34f).coerceIn(14f, 24f)
                val valSp = rememberFitMiniFontSp(
                    text = model.primaryValue,
                    desiredSp = (availHeightDp * 0.34f * userScale).coerceIn(13f, 26f),
                    minSp = 10f,
                    maxWidthDp = availWidthDp,
                    maxHeightDp = (availHeightDp - iconDp - 4f).coerceAtLeast(16f),
                    style = valueBaseStyle
                )
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(model.icon, contentDescription = null, tint = model.statusColor, modifier = Modifier.size(iconDp.dp))
                    Text(
                        text = model.primaryValue,
                        style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                        color = palette.primary,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        MiniLayoutAspect.WIDE_STRIP -> {
            val badgeDp = (availHeightDp * 0.56f).coerceIn(24f, 60f).dp
            val gapDp = (availHeightDp * 0.12f).coerceIn(8f, 18f)
            val valBudgetW = (availWidthDp * 0.34f).coerceIn(64f, 220f)
            val midColW = (availWidthDp - badgeDp.value - valBudgetW - gapDp * 2f).coerceAtLeast(70f)
            val upperTitle = model.shortLabel.uppercase()
            val labelSp = rememberFitMiniFontSp(
                text = upperTitle,
                desiredSp = (availHeightDp * 0.15f * userScale).coerceIn(9f, 17f),
                minSp = 8f,
                maxWidthDp = midColW,
                maxHeightDp = availHeightDp * 0.28f,
                style = labelBaseStyle
            )
            val subMaxLines = if (availHeightDp >= 78f) 2 else 1
            val subSp = rememberFitMiniFontSp(
                text = model.secondaryLine,
                desiredSp = (availHeightDp * 0.155f * userScale).coerceIn(9.5f, 17f),
                minSp = 8.5f,
                maxWidthDp = midColW,
                maxHeightDp = availHeightDp * 0.54f,
                style = subBaseStyle,
                maxLines = subMaxLines
            )
            val valSp = rememberFitMiniFontSp(
                text = model.primaryValue,
                desiredSp = (availHeightDp * 0.38f * userScale).coerceIn(17f, 48f),
                minSp = 13f,
                maxWidthDp = valBudgetW,
                maxHeightDp = availHeightDp * 0.85f,
                style = valueBaseStyle
            )
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gapDp.dp)
            ) {
                MiniGaugeOrIconBadge(model = model, palette = palette, badgeDp = badgeDp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                    Text(
                        text = upperTitle,
                        style = labelBaseStyle.copy(fontSize = labelSp.sp),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = model.secondaryLine,
                        style = subBaseStyle.copy(fontSize = subSp.sp, lineHeight = (subSp * 1.12f).sp),
                        color = palette.secondary,
                        maxLines = subMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = model.primaryValue,
                    style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                    color = palette.primary,
                    maxLines = 1,
                    textAlign = TextAlign.End
                )
            }
        }

        MiniLayoutAspect.TALL_PORTRAIT, MiniLayoutAspect.BALANCED -> {
            val isTall = aspect == MiniLayoutAspect.TALL_PORTRAIT
            val badgeDp = (minOf(availWidthDp * 0.24f, availHeightDp * 0.28f)).coerceIn(22f, 56f).dp
            val showSub = availHeightDp >= 66f && model.secondaryLine.isNotBlank()
            val subMaxLines = if (availHeightDp >= 96f) 2 else 1
            val subReserve = if (showSub) (availHeightDp * (if (subMaxLines == 2) 0.28f else 0.19f)) else 0f
            val upperTitle = model.shortLabel.uppercase()
            val labelW = (availWidthDp - badgeDp.value - 6f).coerceAtLeast(42f)

            val labelSp = rememberFitMiniFontSp(
                text = upperTitle,
                desiredSp = (availHeightDp * 0.115f * userScale).coerceIn(9f, 18f),
                minSp = 8f,
                maxWidthDp = labelW,
                maxHeightDp = badgeDp.value,
                style = labelBaseStyle
            )
            val heroHeightBudget = (availHeightDp - badgeDp.value - subReserve - 6f).coerceAtLeast(20f)
            val valSp = rememberFitMiniFontSp(
                text = model.primaryValue,
                desiredSp = (availHeightDp * 0.33f * userScale).coerceIn(16f, 56f),
                minSp = 12f,
                maxWidthDp = availWidthDp,
                maxHeightDp = heroHeightBudget,
                style = valueBaseStyle
            )
            val subSp = rememberFitMiniFontSp(
                text = model.secondaryLine,
                desiredSp = (availHeightDp * 0.118f * userScale).coerceIn(9.5f, 18f),
                minSp = 8.2f,
                maxWidthDp = availWidthDp,
                maxHeightDp = subReserve.coerceAtLeast(10f),
                style = subBaseStyle,
                maxLines = subMaxLines
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = upperTitle,
                        style = labelBaseStyle.copy(fontSize = labelSp.sp, lineHeight = (labelSp * 1.1f).sp),
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                    )
                    MiniGaugeOrIconBadge(model = model, palette = palette, badgeDp = badgeDp)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = if (isTall) Alignment.Center else Alignment.CenterStart
                ) {
                    Text(
                        text = model.primaryValue,
                        style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = (valSp * 1.05f).sp),
                        color = palette.primary,
                        maxLines = 1,
                        textAlign = if (isTall) TextAlign.Center else TextAlign.Start,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (showSub) {
                    Text(
                        text = model.secondaryLine,
                        style = subBaseStyle.copy(fontSize = subSp.sp, lineHeight = (subSp * 1.12f).sp),
                        color = palette.secondary,
                        maxLines = subMaxLines,
                        textAlign = if (isTall) TextAlign.Center else TextAlign.Start,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniBarMeterStyle(
    model: MiniWidgetDisplayModel,
    aspect: MiniLayoutAspect,
    palette: WidgetTintPalette,
    fitScale: Float,
    userScale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow
) {
    val noFontPad = PlatformTextStyle(includeFontPadding = false)
    val labelBaseStyle = MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.SemiBold,
        lineHeight = TextUnit.Unspecified,
        platformStyle = noFontPad
    )
    val valueBaseStyle = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
        lineHeight = TextUnit.Unspecified,
        shadow = textShadow,
        platformStyle = noFontPad
    )
    val subBaseStyle = MaterialTheme.typography.bodySmall.copy(
        lineHeight = TextUnit.Unspecified,
        platformStyle = noFontPad
    )

    when (aspect) {
        MiniLayoutAspect.MICRO -> {
            val iconDp = (availHeightDp * 0.28f).coerceIn(12f, 18f)
            val barH = if (model.isSignalKind) (availHeightDp * 0.26f).coerceIn(10f, 16f).dp
            else (availHeightDp * 0.14f).coerceIn(5f, 9f).dp
            val valSp = rememberFitMiniFontSp(
                text = model.primaryValue,
                desiredSp = (availHeightDp * 0.30f * userScale).coerceIn(12f, 22f),
                minSp = 9.5f,
                maxWidthDp = (availWidthDp - iconDp - 6f).coerceAtLeast(30f),
                maxHeightDp = availHeightDp * 0.55f,
                style = valueBaseStyle
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Icon(model.icon, contentDescription = null, tint = model.statusColor, modifier = Modifier.size(iconDp.dp))
                    Text(
                        text = model.primaryValue,
                        style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                        color = palette.primary,
                        maxLines = 1
                    )
                }
                MiniLevelMeter(model = model, barHeightDp = barH, modifier = Modifier.fillMaxWidth())
            }
        }

        MiniLayoutAspect.WIDE_STRIP -> {
            val iconDp = (availHeightDp * 0.30f).coerceIn(16f, 34f)
            val barH = if (model.isSignalKind) (availHeightDp * 0.38f).coerceIn(16f, 34f).dp
            else (availHeightDp * 0.18f).coerceIn(8f, 18f).dp
            val subMaxLines = if (availHeightDp >= 78f) 2 else 1

            if (availWidthDp >= 260f) {
                val gapDp = (availWidthDp * 0.025f).coerceIn(8f, 16f)
                val valBudgetW = (availWidthDp * 0.25f).coerceIn(58f, 180f)
                val textW = ((availWidthDp - iconDp - valBudgetW - gapDp * 3f) * 0.50f).coerceAtLeast(64f)

                val labelSp = rememberFitMiniFontSp(
                    text = model.shortLabel,
                    desiredSp = (availHeightDp * 0.16f * userScale).coerceIn(10f, 18f),
                    minSp = 8.5f,
                    maxWidthDp = textW,
                    maxHeightDp = availHeightDp * 0.28f,
                    style = labelBaseStyle
                )
                val subSp = rememberFitMiniFontSp(
                    text = model.secondaryLine,
                    desiredSp = (availHeightDp * 0.145f * userScale).coerceIn(9.5f, 16f),
                    minSp = 8.2f,
                    maxWidthDp = textW,
                    maxHeightDp = availHeightDp * 0.52f,
                    style = subBaseStyle,
                    maxLines = subMaxLines
                )
                val valSp = rememberFitMiniFontSp(
                    text = model.primaryValue,
                    desiredSp = (availHeightDp * 0.34f * userScale).coerceIn(16f, 44f),
                    minSp = 12f,
                    maxWidthDp = valBudgetW,
                    maxHeightDp = availHeightDp * 0.85f,
                    style = valueBaseStyle
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gapDp.dp)
                ) {
                    Icon(model.icon, contentDescription = null, tint = model.statusColor, modifier = Modifier.size(iconDp.dp))
                    Column(
                        modifier = Modifier.weight(1.05f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = model.shortLabel,
                            style = labelBaseStyle.copy(fontSize = labelSp.sp),
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = model.secondaryLine,
                            style = subBaseStyle.copy(fontSize = subSp.sp, lineHeight = (subSp * 1.12f).sp),
                            color = palette.muted,
                            maxLines = subMaxLines,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MiniLevelMeter(model = model, barHeightDp = barH, modifier = Modifier.weight(0.95f))
                    Text(
                        text = model.primaryValue,
                        style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                        color = palette.primary,
                        maxLines = 1,
                        textAlign = TextAlign.End
                    )
                }
            } else {
                val valBudgetW = (availWidthDp * 0.42f).coerceAtLeast(52f)
                val labelW = (availWidthDp - iconDp - valBudgetW - 14f).coerceAtLeast(48f)
                val labelSp = rememberFitMiniFontSp(
                    text = model.shortLabel,
                    desiredSp = (availHeightDp * 0.16f * userScale).coerceIn(10f, 16f),
                    minSp = 8.5f,
                    maxWidthDp = labelW,
                    maxHeightDp = availHeightDp * 0.32f,
                    style = labelBaseStyle
                )
                val valSp = rememberFitMiniFontSp(
                    text = model.primaryValue,
                    desiredSp = (availHeightDp * 0.25f * userScale).coerceIn(14f, 28f),
                    minSp = 11f,
                    maxWidthDp = valBudgetW,
                    maxHeightDp = availHeightDp * 0.38f,
                    style = valueBaseStyle
                )
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(model.icon, contentDescription = null, tint = model.statusColor, modifier = Modifier.size(iconDp.dp))
                            Text(
                                text = model.shortLabel,
                                style = labelBaseStyle.copy(fontSize = labelSp.sp),
                                color = palette.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = model.primaryValue,
                            style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                            color = palette.primary,
                            maxLines = 1
                        )
                    }
                    MiniLevelMeter(model = model, barHeightDp = barH, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        MiniLayoutAspect.TALL_PORTRAIT, MiniLayoutAspect.BALANCED -> {
            val isTall = aspect == MiniLayoutAspect.TALL_PORTRAIT
            val compactRowMode = availHeightDp < 68f
            val iconDp = (availHeightDp * 0.15f).coerceIn(13f, 28f)
            val barH = if (model.isSignalKind) (availHeightDp * 0.19f).coerceIn(13f, 34f).dp
            else (availHeightDp * 0.105f).coerceIn(6.5f, 18f).dp
            val showSub = availHeightDp >= 68f && model.secondaryLine.isNotBlank()
            val subMaxLines = if (availHeightDp >= 102f) 2 else 1
            val subReserve = if (showSub) availHeightDp * (if (subMaxLines == 2) 0.26f else 0.18f) else 0f

            val headerReservedRight = if (compactRowMode) availWidthDp * 0.40f else 0f
            val labelW = (availWidthDp - iconDp - headerReservedRight - 8f).coerceAtLeast(42f)
            val labelSp = rememberFitMiniFontSp(
                text = model.shortLabel,
                desiredSp = (availHeightDp * 0.125f * userScale).coerceIn(9.5f, 18f),
                minSp = 8.5f,
                maxWidthDp = labelW,
                maxHeightDp = availHeightDp * 0.20f,
                style = labelBaseStyle
            )
            val heroValMaxW = if (compactRowMode) headerReservedRight else availWidthDp
            val heroValMaxH = if (compactRowMode) availHeightDp * 0.40f
            else (availHeightDp - availHeightDp * 0.20f - barH.value - subReserve - 12f).coerceAtLeast(18f)
            val valSp = rememberFitMiniFontSp(
                text = model.primaryValue,
                desiredSp = (availHeightDp * 0.285f * userScale).coerceIn(15f, 52f),
                minSp = 11.5f,
                maxWidthDp = heroValMaxW,
                maxHeightDp = heroValMaxH,
                style = valueBaseStyle
            )
            val subSp = rememberFitMiniFontSp(
                text = model.secondaryLine,
                desiredSp = (availHeightDp * 0.115f * userScale).coerceIn(9.5f, 17f),
                minSp = 8.2f,
                maxWidthDp = availWidthDp,
                maxHeightDp = subReserve.coerceAtLeast(10f),
                style = subBaseStyle,
                maxLines = subMaxLines
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((5f * fitScale.coerceIn(0.8f, 1.5f)).dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = model.icon,
                            contentDescription = null,
                            tint = model.statusColor,
                            modifier = Modifier.size(iconDp.dp)
                        )
                        Text(
                            text = model.shortLabel,
                            style = labelBaseStyle.copy(fontSize = labelSp.sp, lineHeight = (labelSp * 1.1f).sp),
                            color = palette.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (compactRowMode) {
                        Text(
                            text = model.primaryValue,
                            style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                            color = palette.primary,
                            maxLines = 1
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy((availHeightDp * 0.045f).coerceIn(3f, 12f).dp, Alignment.CenterVertically),
                    horizontalAlignment = if (isTall) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    if (!compactRowMode) {
                        Text(
                            text = model.primaryValue,
                            style = valueBaseStyle.copy(fontSize = valSp.sp, lineHeight = (valSp * 1.05f).sp),
                            color = palette.primary,
                            maxLines = 1,
                            textAlign = if (isTall) TextAlign.Center else TextAlign.Start,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    MiniLevelMeter(model = model, barHeightDp = barH, modifier = Modifier.fillMaxWidth())
                }

                if (showSub) {
                    Text(
                        text = model.secondaryLine,
                        style = subBaseStyle.copy(fontSize = subSp.sp, lineHeight = (subSp * 1.12f).sp),
                        color = palette.muted,
                        maxLines = subMaxLines,
                        textAlign = if (isTall) TextAlign.Center else TextAlign.Start,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniTechHudStyle(
    model: MiniWidgetDisplayModel,
    aspect: MiniLayoutAspect,
    palette: WidgetTintPalette,
    fitScale: Float,
    userScale: Float,
    availWidthDp: Float,
    availHeightDp: Float,
    textShadow: Shadow
) {
    val noFontPad = PlatformTextStyle(includeFontPadding = false)
    val hudLabelStyle = MaterialTheme.typography.labelSmall.copy(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
        lineHeight = TextUnit.Unspecified,
        platformStyle = noFontPad
    )
    val hudValueStyle = MaterialTheme.typography.titleLarge.copy(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        lineHeight = TextUnit.Unspecified,
        shadow = textShadow,
        platformStyle = noFontPad
    )
    val hudSubStyle = MaterialTheme.typography.bodySmall.copy(
        fontFamily = FontFamily.Monospace,
        lineHeight = TextUnit.Unspecified,
        platformStyle = noFontPad
    )

    when (aspect) {
        MiniLayoutAspect.MICRO -> {
            val dotDp = (availHeightDp * 0.10f).coerceIn(4f, 6f)
            val hudSp = rememberFitMiniFontSp(
                text = model.hudCode,
                desiredSp = (availHeightDp * 0.16f * userScale).coerceIn(8f, 12f),
                minSp = 7f,
                maxWidthDp = (availWidthDp - dotDp - 6f).coerceAtLeast(30f),
                maxHeightDp = availHeightDp * 0.28f,
                style = hudLabelStyle
            )
            val valSp = rememberFitMiniFontSp(
                text = model.primaryValue,
                desiredSp = (availHeightDp * 0.34f * userScale).coerceIn(13f, 24f),
                minSp = 10f,
                maxWidthDp = availWidthDp,
                maxHeightDp = availHeightDp * 0.62f,
                style = hudValueStyle
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(modifier = Modifier.size(dotDp.dp).clip(CircleShape).background(model.statusColor))
                    Text(
                        text = model.hudCode,
                        style = hudLabelStyle.copy(fontSize = hudSp.sp),
                        color = model.statusColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = model.primaryValue,
                    style = hudValueStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                    color = palette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        MiniLayoutAspect.WIDE_STRIP -> {
            val dotDp = (availHeightDp * 0.09f).coerceIn(5f, 9f)
            val showEq = availWidthDp >= 255f
            val barMaxH = (availHeightDp * 0.38f).coerceIn(16f, 38f)
            val barW = (availHeightDp * 0.065f).coerceIn(3.5f, 7f)
            val barGap = (availHeightDp * 0.035f).coerceIn(2f, 4f)
            val barsCount = model.maxBars.coerceAtLeast(3)
            val eqReserveW = if (showEq) barsCount * barW + (barsCount - 1) * barGap + 10f else 0f
            val hudBudgetW = (availWidthDp * 0.22f).coerceIn(66f, 128f)
            val valBudgetW = (availWidthDp * 0.28f).coerceIn(60f, 185f)
            val pillBudgetW = (availWidthDp - dotDp - hudBudgetW - eqReserveW - valBudgetW - 28f).coerceAtLeast(60f)
            val subMaxLines = if (availHeightDp >= 78f) 2 else 1

            val hudSp = rememberFitMiniFontSp(
                text = model.hudCode,
                desiredSp = (availHeightDp * 0.14f * userScale).coerceIn(9f, 16f),
                minSp = 8f,
                maxWidthDp = hudBudgetW,
                maxHeightDp = availHeightDp * 0.35f,
                style = hudLabelStyle
            )
            val subSp = rememberFitMiniFontSp(
                text = model.secondaryLine,
                desiredSp = (availHeightDp * 0.135f * userScale).coerceIn(9f, 16f),
                minSp = 8f,
                maxWidthDp = (pillBudgetW - 14f).coerceAtLeast(44f),
                maxHeightDp = availHeightDp * 0.62f,
                style = hudSubStyle,
                maxLines = subMaxLines
            )
            val valSp = rememberFitMiniFontSp(
                text = model.primaryValue,
                desiredSp = (availHeightDp * 0.34f * userScale).coerceIn(16f, 44f),
                minSp = 12f,
                maxWidthDp = valBudgetW,
                maxHeightDp = availHeightDp * 0.85f,
                style = hudValueStyle
            )
            val pillCorner = (availHeightDp * 0.10f).coerceIn(6f, 12f).dp

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.size(dotDp.dp).clip(CircleShape).background(model.statusColor))
                    Text(
                        text = model.hudCode,
                        style = hudLabelStyle.copy(fontSize = hudSp.sp),
                        color = model.statusColor,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(pillCorner))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(0.5.dp, model.statusColor.copy(alpha = 0.28f), RoundedCornerShape(pillCorner))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = model.secondaryLine,
                        style = hudSubStyle.copy(fontSize = subSp.sp, lineHeight = (subSp * 1.12f).sp),
                        color = palette.secondary,
                        maxLines = subMaxLines,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showEq) {
                    HudEqualizerBars(model = model, maxHeightDp = barMaxH, barWidthDp = barW, gapDp = barGap)
                }
                Text(
                    text = model.primaryValue,
                    style = hudValueStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                    color = palette.primary,
                    maxLines = 1,
                    textAlign = TextAlign.End
                )
            }
        }

        MiniLayoutAspect.TALL_PORTRAIT, MiniLayoutAspect.BALANCED -> {
            val isNarrow = availWidthDp < 118f
            val dotDp = (availHeightDp * 0.065f).coerceIn(5f, 9f)
            val iconDp = (availHeightDp * 0.15f).coerceIn(13f, 26f)
            val barMaxH = (availHeightDp * 0.24f).coerceIn(15f, 44f)
            val barW = (availHeightDp * 0.045f).coerceIn(3.5f, 7.5f)
            val barGap = (availHeightDp * 0.025f).coerceIn(2f, 4.5f)
            val barsCount = model.maxBars.coerceAtLeast(3)
            val eqTotalW = barsCount * barW + (barsCount - 1) * barGap

            val showPill = availHeightDp >= 66f && model.secondaryLine.isNotBlank()
            val subMaxLines = if (availHeightDp >= 82f) 2 else 1
            val pillReserve = if (showPill) availHeightDp * (if (subMaxLines == 2) 0.26f else 0.18f) else 0f

            val hudSp = rememberFitMiniFontSp(
                text = model.hudCode,
                desiredSp = (availHeightDp * 0.112f * userScale).coerceIn(9f, 17f),
                minSp = 7.8f,
                maxWidthDp = (availWidthDp - dotDp - iconDp - 12f).coerceAtLeast(42f),
                maxHeightDp = availHeightDp * 0.18f,
                style = hudLabelStyle
            )
            val valBudgetW = if (isNarrow) availWidthDp else (availWidthDp - eqTotalW - 10f).coerceAtLeast(52f)
            val valHeroMaxH = (availHeightDp - iconDp - pillReserve - (if (isNarrow) barMaxH * 0.72f + 10f else 8f)).coerceAtLeast(18f)
            val valSp = rememberFitMiniFontSp(
                text = model.primaryValue,
                desiredSp = (availHeightDp * 0.29f * userScale).coerceIn(15f, 50f),
                minSp = 11.5f,
                maxWidthDp = valBudgetW,
                maxHeightDp = valHeroMaxH,
                style = hudValueStyle
            )
            val subSp = rememberFitMiniFontSp(
                text = model.secondaryLine,
                desiredSp = (availHeightDp * 0.11f * userScale).coerceIn(9f, 16f),
                minSp = 7.8f,
                maxWidthDp = (availWidthDp - 14f).coerceAtLeast(44f),
                maxHeightDp = pillReserve.coerceAtLeast(10f),
                style = hudSubStyle,
                maxLines = subMaxLines
            )
            val pillCorner = (availHeightDp * 0.075f).coerceIn(6f, 12f).dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(dotDp.dp)
                                .clip(CircleShape)
                                .background(model.statusColor)
                        )
                        Text(
                            text = model.hudCode,
                            style = hudLabelStyle.copy(fontSize = hudSp.sp),
                            color = model.statusColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = model.icon,
                        contentDescription = null,
                        tint = palette.muted,
                        modifier = Modifier.size(iconDp.dp)
                    )
                }

                if (isNarrow) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = model.primaryValue,
                            style = hudValueStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                            color = palette.primary,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Ellipsis
                        )
                        HudEqualizerBars(
                            model = model,
                            maxHeightDp = (barMaxH * 0.72f).coerceIn(11f, 26f),
                            barWidthDp = barW,
                            gapDp = barGap
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = model.primaryValue,
                            style = hudValueStyle.copy(fontSize = valSp.sp, lineHeight = valSp.sp),
                            color = palette.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 6.dp)
                        )
                        HudEqualizerBars(model = model, maxHeightDp = barMaxH, barWidthDp = barW, gapDp = barGap)
                    }
                }

                if (showPill) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(pillCorner))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(0.5.dp, model.statusColor.copy(alpha = 0.25f), RoundedCornerShape(pillCorner))
                            .padding(
                                horizontal = (7f * fitScale.coerceIn(0.85f, 1.5f)).dp,
                                vertical = (2.5f * fitScale.coerceIn(0.85f, 1.4f)).dp
                            )
                    ) {
                        Text(
                            text = model.secondaryLine,
                            style = hudSubStyle.copy(fontSize = subSp.sp, lineHeight = (subSp * 1.12f).sp),
                            color = palette.secondary,
                            maxLines = subMaxLines,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
