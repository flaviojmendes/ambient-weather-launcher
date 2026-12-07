package com.ambient.weatherlauncher.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ambient.weatherlauncher.data.model.CalendarVisualStyle
import com.ambient.weatherlauncher.data.model.DrawerBuiltInWidgetType
import com.ambient.weatherlauncher.data.model.ExtendedWeatherMetrics
import com.ambient.weatherlauncher.data.model.MiniWidgetVisualStyle
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetContentTint
import com.ambient.weatherlauncher.ui.canvas.WeatherConditionIcon
import com.ambient.weatherlauncher.ui.theme.AmbientColors
import com.ambient.weatherlauncher.ui.theme.currentComposeLocale
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import com.ambient.weatherlauncher.viewmodel.DeviceSensorSnapshot
import com.ambient.weatherlauncher.viewmodel.DeviceTelemetrySnapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SAMPLE_PREVIEW_TELEMETRY = DeviceTelemetrySnapshot(
    batteryPercent = 86,
    isCharging = true,
    chargeSource = "USB",
    batteryTempCelsius = 31f,
    ramUsedMb = 5400L,
    ramTotalMb = 12288L,
    storageFreeGb = 142.0,
    storageTotalGb = 256.0,
    networkLabel = "Wi-Fi",
    downBandwidthMbps = 320,
    signalPercent = 88,
    signalDbm = -54,
    signalBars = 4,
    mediaVolumePercent = 65,
    audioOutputRoute = "Bluetooth",
    activeAudioDeviceName = "Pixel Buds"
)

private val SAMPLE_PREVIEW_SENSORS = DeviceSensorSnapshot(
    hasBarometer = true,
    pressureHpa = 1017.4f,
    sessionBaselinePressureHpa = 1015.8f,
    gpsAltitudeMeters = 620.0,
    hasLightSensor = true,
    ambientLux = 480f,
    hasOrientationSensor = true,
    azimuthDeg = 315,
    pitchDeg = 1.2f,
    rollDeg = -0.8f,
    hasMagnetometer = true,
    magneticFieldUt = 46f,
    hasAccelerometer = true,
    gForce = 1.01f,
    peakGForce = 1.28f,
    linearAccelMs2 = 0.08f
)

private val SAMPLE_PREVIEW_WEATHER = WeatherSnapshot(
    cityName = "Preview",
    countryCode = "",
    latitude = 0.0,
    longitude = 0.0,
    weatherId = 801,
    weatherMain = "Clouds",
    weatherDescription = "Partly cloudy",
    iconCode = "02d",
    tempCelsius = 22.0,
    feelsLikeCelsius = 22.0,
    tempMinCelsius = 14.0,
    tempMaxCelsius = 25.0,
    humidityPercent = 58,
    windSpeedMs = 5.0,
    windDeg = 315,
    cloudCoveragePercent = 25,
    observationTimestampSec = 0L,
    sunriseTimestampSec = 0L,
    sunsetTimestampSec = 0L,
    timezoneOffsetSec = 0,
    hourlyForecast = emptyList(),
    fetchedAtMillis = 0L,
    pressureHpa = 1018,
    extendedMetrics = ExtendedWeatherMetrics(
        dewPointCelsius = 13.0,
        uvIndex = 4.2,
        surfacePressureHpa = 1017.4,
        pressureMslHpa = 1018.2,
        shortwaveRadiationWm2 = 420.0,
        freezingLevelMeters = 2400.0,
        capeJoulesPerKg = 450.0
    )
)

@Composable
internal fun WidgetCatalogPreviewTile(
    title: String,
    isActive: Boolean,
    accent: Color = AmbientColors.AccentSky,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    previewContent: @Composable () -> Unit
) {
    val tileShape = RoundedCornerShape(16.dp)
    val borderColor = if (isActive) accent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.12f)
    val cardBg = if (isActive) accent.copy(alpha = 0.13f) else Color(0x88060D1C)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(tileShape)
            .background(cardBg)
            .border(1.dp, borderColor, tileShape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp
                ),
                color = AmbientColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isActive) accent else Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = null,
                    tint = if (isActive) AmbientColors.DeepNightNavy else AmbientColors.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF152544).copy(alpha = 0.85f),
                            Color(0xFF0A1326).copy(alpha = 0.95f)
                        )
                    )
                )
                .border(0.75.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            previewContent()
        }
    }
}

@Composable
internal fun WeatherWidgetMiniaturePreview(
    config: WeatherWidgetConfig
) {
    val locale = currentComposeLocale()
    val pt = isPortuguese(locale)

    if (config.kind.isMiniSystemWidget) {
        MiniWidgetMiniaturePreview(
            kind = config.kind,
            visualStyle = config.miniVisualStyle,
            contentTint = config.contentTint,
            pt = pt
        )
        return
    }

    when (config.kind) {
        WeatherWidgetKind.CLOCK_DATE -> ClockDateMiniature(pt)
        WeatherWidgetKind.CURRENT_WEATHER -> CurrentWeatherMiniature(pt)
        WeatherWidgetKind.HOURLY_FORECAST -> HourlyForecastMiniature()
        WeatherWidgetKind.CALENDAR -> CalendarMiniature(config.calendarVisualStyle, pt)
        WeatherWidgetKind.GMAIL_INBOX -> GmailMiniature(pt)
        WeatherWidgetKind.ANDROID_STATUS_BAR -> StatusBarMiniature()
        WeatherWidgetKind.DAILY_FORECAST -> DailyForecastMiniature(pt)
        WeatherWidgetKind.RAIN_PER_MINUTE -> RainPerMinuteMiniature(pt)
        WeatherWidgetKind.WIND_COMPASS -> WindCompassMiniature(pt)
        WeatherWidgetKind.AIR_QUALITY_POLLEN -> AirQualityMiniature(pt)
        WeatherWidgetKind.ATMOSPHERE_PRESSURE -> AtmosphereMiniature(pt)
        WeatherWidgetKind.SUN_MOON_UV -> SunMoonUvMiniature()
        WeatherWidgetKind.SNOW_FROST -> SnowFrostMiniature(pt)
        WeatherWidgetKind.STORM_INSTABILITY -> StormInstabilityMiniature(pt)
        else -> Unit
    }
}

@Composable
internal fun DrawerBuiltInMiniaturePreview(type: DrawerBuiltInWidgetType) {
    val pt = isPortuguese(currentComposeLocale())
    when (type) {
        DrawerBuiltInWidgetType.DEVICE_TELEMETRY -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    MiniStatChip("BAT", "86%", Color(0xFF4ADE80), Modifier.weight(1f))
                    MiniStatChip("RAM", "5.4G", AmbientColors.AccentSky, Modifier.weight(1f))
                    MiniStatChip("NET", "Wi-Fi", AmbientColors.AccentWarm, Modifier.weight(1f))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.64f)
                            .clip(CircleShape)
                            .background(AmbientColors.AccentSky)
                    )
                }
                Text(
                    text = if (pt) "Armazenamento • Áudio" else "Storage • Audio route",
                    fontSize = 9.sp,
                    color = AmbientColors.TextMuted,
                    maxLines = 1
                )
            }
        }

        DrawerBuiltInWidgetType.RECENT_FREQUENT -> {
            val colors = listOf(
                Color(0xFF38BDF8),
                Color(0xFF4ADE80),
                Color(0xFFFFB74D),
                Color(0xFFA78BFA)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (pt) "MAIS USADOS" else "FREQUENT APPS",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AmbientColors.AccentWarm,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    colors.forEach { tint ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tint.copy(alpha = 0.25f))
                                    .border(1.dp, tint.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.35f))
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun MiniStatChip(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, fontSize = 8.sp, color = AmbientColors.TextMuted, maxLines = 1)
        Text(text = value, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

@Composable
private fun MiniWidgetMiniaturePreview(
    kind: WeatherWidgetKind,
    visualStyle: MiniWidgetVisualStyle,
    contentTint: WidgetContentTint,
    pt: Boolean
) {
    val palette = remember(contentTint) { resolveTintPalette(contentTint) }
    val model = remember(kind, visualStyle, palette, pt) {
        buildMiniWidgetDisplayModel(
            kind = kind,
            s = SAMPLE_PREVIEW_TELEMETRY,
            palette = palette,
            pt = pt,
            sensor = SAMPLE_PREVIEW_SENSORS,
            weather = SAMPLE_PREVIEW_WEATHER,
            isNightPeriod = false
        )
    }
    val textShadow = remember {
        Shadow(color = Color(0x88000000), offset = Offset(0f, 1f), blurRadius = 6f)
    }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        RenderMiniWidgetVisual(
            model = model,
            visualStyle = visualStyle,
            palette = palette,
            scale = 0.94f,
            availWidthDp = maxWidth.value.coerceAtLeast(80f),
            availHeightDp = maxHeight.value.coerceAtLeast(60f),
            textShadow = textShadow
        )
    }
}

@Composable
private fun ClockDateMiniature(pt: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "14:27",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            color = AmbientColors.TextPrimary
        )
        Text(
            text = if (pt) "SEX, 20 NOV" else "FRI, NOV 20",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = AmbientColors.AccentSky
        )
    }
}

@Composable
private fun CurrentWeatherMiniature(pt: Boolean) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        WeatherConditionIcon(
            weatherId = 801,
            isNight = false,
            modifier = Modifier.size(38.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "22°",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = AmbientColors.TextPrimary
            )
            Text(
                text = if (pt) "Nuvens dispersas" else "Partly cloudy",
                fontSize = 9.5.sp,
                color = AmbientColors.TextSecondary,
                maxLines = 1
            )
            Text(
                text = if (pt) "M 25° • m 14°" else "H 25° • L 14°",
                fontSize = 8.5.sp,
                color = AmbientColors.AccentSky,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HourlyForecastMiniature() {
    val points = listOf(
        Triple("15h", 800, "23°"),
        Triple("18h", 801, "20°"),
        Triple("21h", 500, "17°"),
        Triple("00h", 802, "15°")
    )
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        points.forEach { (hour, id, temp) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(text = hour, fontSize = 8.5.sp, color = AmbientColors.TextMuted)
                WeatherConditionIcon(weatherId = id, isNight = hour == "00h", modifier = Modifier.size(16.dp))
                Text(text = temp, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = AmbientColors.TextPrimary)
            }
        }
    }
}

@Composable
private fun CalendarMiniature(style: CalendarVisualStyle, pt: Boolean) {
    when (style) {
        CalendarVisualStyle.MONTH_GRID -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (pt) "NOVEMBRO" else "NOVEMBER",
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AmbientColors.AccentSky
                )
                for (row in 0 until 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        for (col in 0 until 7) {
                            val day = row * 7 + col + 10
                            val isToday = day == 20
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) AmbientColors.AccentSky else Color.Transparent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$day",
                                    fontSize = 8.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday) AmbientColors.DeepNightNavy else AmbientColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        CalendarVisualStyle.NEXT_UP_FOCUS -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(AmbientColors.AccentSky.copy(alpha = 0.22f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (pt) "EM 25 MIN" else "IN 25 MIN",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = AmbientColors.AccentSky
                    )
                }
                Text(
                    text = if (pt) "Revisão de Produto" else "Product Design Sync",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AmbientColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "15:00 – 15:45",
                    fontSize = 9.sp,
                    color = AmbientColors.TextMuted
                )
            }
        }

        else -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                val events = listOf(
                    Triple("09:30", if (pt) "Reunião" else "Standup", AmbientColors.AccentSky),
                    Triple("14:00", if (pt) "Almoço" else "Design Sync", Color(0xFF4ADE80)),
                    Triple("17:15", if (pt) "Academia" else "Gym", AmbientColors.AccentWarm)
                )
                events.forEach { (time, label, barColor) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(12.dp)
                                .clip(CircleShape)
                                .background(barColor)
                        )
                        Text(text = time, fontSize = 8.5.sp, color = AmbientColors.TextMuted)
                        Text(
                            text = label,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = AmbientColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GmailMiniature(pt: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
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
                Icon(
                    imageVector = Icons.Rounded.Mail,
                    contentDescription = null,
                    tint = Color(0xFFF87171),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Gmail",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AmbientColors.TextPrimary
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFF87171).copy(alpha = 0.22f))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = if (pt) "3 novas" else "3 new",
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFFCA5A5)
                )
            }
        }
        repeat(2) { idx ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (idx == 0) AmbientColors.AccentSky else Color.Transparent)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (idx == 0) "Alex Rivera" else "GitHub",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AmbientColors.TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = if (idx == 0) (if (pt) "Plano da viagem" else "Trip itinerary") else "PR #42 merged",
                        fontSize = 8.sp,
                        color = AmbientColors.TextMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBarMiniature() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(Color(0xCC0A162C))
                .border(1.dp, AmbientColors.AccentSky.copy(alpha = 0.35f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "14:27",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = AmbientColors.TextPrimary
                )
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = AmbientColors.AccentSky,
                    modifier = Modifier.size(11.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = AmbientColors.TextSecondary,
                    modifier = Modifier.size(11.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "86%",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF4ADE80)
                )
            }
        }
    }
}

@Composable
private fun DailyForecastMiniature(pt: Boolean) {
    val rows = listOf(
        Triple(if (pt) "Hoje" else "Today", "14°", "25°"),
        Triple(if (pt) "Sáb" else "Sat", "15°", "24°"),
        Triple(if (pt) "Dom" else "Sun", "12°", "21°"),
        Triple(if (pt) "Seg" else "Mon", "11°", "19°")
    )
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        rows.forEachIndexed { idx, (day, low, high) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = day,
                    fontSize = 9.sp,
                    color = AmbientColors.TextSecondary,
                    modifier = Modifier.width(30.dp),
                    maxLines = 1
                )
                Text(text = low, fontSize = 8.5.sp, color = AmbientColors.TextMuted)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.85f - idx * 0.12f)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(AmbientColors.AccentSky, AmbientColors.AccentWarm)
                                )
                            )
                    )
                }
                Text(
                    text = high,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AmbientColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun RainPerMinuteMiniature(pt: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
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
                Icon(
                    imageVector = Icons.Rounded.Umbrella,
                    contentDescription = null,
                    tint = AmbientColors.AccentSky,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (pt) "Chuva 60m" else "60m Rain",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AmbientColors.TextPrimary
                )
            }
            Text(
                text = "1.4 mm/h",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = AmbientColors.AccentSky
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            val w = size.width
            val h = size.height
            val samples = listOf(0.15f, 0.28f, 0.72f, 0.92f, 0.65f, 0.35f, 0.18f, 0.10f)
            val step = w / (samples.size - 1)
            val fillPath = Path().apply {
                moveTo(0f, h)
                samples.forEachIndexed { i, v ->
                    lineTo(i * step, h * (1f - v * 0.88f))
                }
                lineTo(w, h)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    listOf(AmbientColors.AccentSky.copy(alpha = 0.45f), Color.Transparent)
                )
            )
            val strokePath = Path().apply {
                samples.forEachIndexed { i, v ->
                    val ptOffset = Offset(i * step, h * (1f - v * 0.88f))
                    if (i == 0) moveTo(ptOffset.x, ptOffset.y) else lineTo(ptOffset.x, ptOffset.y)
                }
            }
            drawPath(
                path = strokePath,
                color = AmbientColors.AccentSky,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = if (pt) "Agora" else "Now", fontSize = 8.sp, color = AmbientColors.TextMuted)
            Text(text = "+30m", fontSize = 8.sp, color = AmbientColors.TextMuted)
            Text(text = "+60m", fontSize = 8.sp, color = AmbientColors.TextMuted)
        }
    }
}

@Composable
private fun WindCompassMiniature(pt: Boolean) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Canvas(modifier = Modifier.size(56.dp)) {
            val r = size.minDimension / 2f - 4.dp.toPx()
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = r,
                center = c,
                style = Stroke(width = 1.5.dp.toPx())
            )
            val angleRad = (-45.0) * PI / 180.0
            val tip = Offset(
                c.x + (r * 0.72f * cos(angleRad)).toFloat(),
                c.y + (r * 0.72f * sin(angleRad)).toFloat()
            )
            val tail = Offset(
                c.x - (r * 0.45f * cos(angleRad)).toFloat(),
                c.y - (r * 0.45f * sin(angleRad)).toFloat()
            )
            drawLine(
                color = AmbientColors.AccentSky,
                start = tail,
                end = tip,
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(color = AmbientColors.AccentWarm, radius = 3.5.dp.toPx(), center = tip)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "18 km/h",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AmbientColors.TextPrimary
            )
            Text(
                text = if (pt) "Raj. 29 km/h" else "Gusts 29",
                fontSize = 9.sp,
                color = AmbientColors.AccentSky
            )
            Text(
                text = "NW • Bft 3",
                fontSize = 8.5.sp,
                color = AmbientColors.TextMuted
            )
        }
    }
}

@Composable
private fun AirQualityMiniature(pt: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFF4ADE80).copy(alpha = 0.22f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "AQI 24",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4ADE80)
                )
            }
            Text(
                text = if (pt) "Bom" else "Good",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = AmbientColors.TextPrimary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MiniStatChip("PM2.5", "6.2", AmbientColors.AccentSky, Modifier.weight(1f))
            MiniStatChip("O₃", "38", Color(0xFF4ADE80), Modifier.weight(1f))
            MiniStatChip(if (pt) "Pólen" else "Pollen", if (pt) "Baixo" else "Low", AmbientColors.AccentWarm, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AtmosphereMiniature(pt: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = "1018 hPa", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AmbientColors.TextPrimary)
                Text(text = if (pt) "Orvalho 12°" else "Dew 12°", fontSize = 9.sp, color = AmbientColors.AccentSky)
            }
            Text(text = "10 km", fontSize = 10.sp, color = AmbientColors.TextSecondary)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(0.25f, 0.55f, 0.35f).forEach { frac ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(frac)
                            .clip(CircleShape)
                            .background(AmbientColors.AccentSky.copy(alpha = 0.78f))
                    )
                }
            }
        }
    }
}

@Composable
private fun SunMoonUvMiniature() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(6f, h * 0.85f),
                    end = Offset(w - 6f, h * 0.85f),
                    strokeWidth = 1.dp.toPx()
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.18f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(10f, h * 0.15f),
                    size = Size(w - 20f, h * 1.4f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = AmbientColors.AccentWarm,
                    startAngle = 180f,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = Offset(10f, h * 0.15f),
                    size = Size(w - 20f, h * 1.4f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
                val sunAngle = (180.0 + 115.0) * PI / 180.0
                val rx = (w - 20f) / 2f
                val ry = (h * 1.4f) / 2f
                val cx = 10f + rx
                val cy = h * 0.15f + ry
                drawCircle(
                    color = AmbientColors.AccentWarm,
                    radius = 4.5.dp.toPx(),
                    center = Offset(cx + (rx * cos(sunAngle)).toFloat(), cy + (ry * sin(sunAngle)).toFloat())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "06:42 • 17:58", fontSize = 8.5.sp, color = AmbientColors.TextMuted)
            Text(text = "UV 4", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AmbientColors.AccentWarm)
        }
    }
}

@Composable
private fun SnowFrostMiniature(pt: Boolean) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        Icon(
            imageVector = Icons.Rounded.AcUnit,
            contentDescription = null,
            tint = Color(0xFF7DD3FC),
            modifier = Modifier.size(30.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "-2°C",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = AmbientColors.TextPrimary
            )
            Text(
                text = if (pt) "Neve 1.4 cm/h" else "Snow 1.4 cm/h",
                fontSize = 9.sp,
                color = Color(0xFF7DD3FC)
            )
            Text(
                text = "0°C @ 1,400m",
                fontSize = 8.5.sp,
                color = AmbientColors.TextMuted
            )
        }
    }
}

@Composable
private fun StormInstabilityMiniature(pt: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = AmbientColors.AccentWarm,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "CAPE 640",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = AmbientColors.TextPrimary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.48f)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(AmbientColors.AccentSky, AmbientColors.AccentWarm)
                        )
                    )
            )
        }
        Text(
            text = if (pt) "Energia convectiva moderada" else "Moderate storm energy",
            fontSize = 8.5.sp,
            color = AmbientColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
