package com.ambient.weatherlauncher.data.model

import com.ambient.weatherlauncher.ui.theme.isPortuguese
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

@Serializable
data class WeatherSnapshot(
    val cityName: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val weatherId: Int,
    val weatherMain: String,
    val weatherDescription: String,
    val iconCode: String,
    val tempCelsius: Double,
    val feelsLikeCelsius: Double,
    val tempMinCelsius: Double,
    val tempMaxCelsius: Double,
    val humidityPercent: Int,
    val windSpeedMs: Double,
    val windDeg: Int,
    val cloudCoveragePercent: Int,
    val observationTimestampSec: Long,
    val sunriseTimestampSec: Long,
    val sunsetTimestampSec: Long,
    val timezoneOffsetSec: Int,
    val hourlyForecast: List<HourlyForecastPoint>,
    val fetchedAtMillis: Long,
    val pressureHpa: Int = 1013,
    val seaLevelPressureHpa: Int? = null,
    val groundLevelPressureHpa: Int? = null,
    val visibilityMeters: Int? = null,
    val windGustMs: Double? = null,
    val rain1hMm: Double? = null,
    val rain3hMm: Double? = null,
    val snow1hMm: Double? = null,
    val snow3hMm: Double? = null,
    val extendedMetrics: ExtendedWeatherMetrics? = null,
    val minutelyRain: List<MinutelyPrecipPoint> = emptyList(),
    val minutely15Steps: List<Minutely15Point> = emptyList(),
    val dailyForecast: List<DailyForecastPoint> = emptyList(),
    val airQuality: AirQualitySnapshot? = null
) {
    /**
     * Returns true when the current wall-clock time at the weather location falls between
     * sunset and sunrise, using local time-of-day so stale cached responses still track
     * day/night accurately.
     */
    fun isNightAt(nowEpochSec: Long): Boolean {
        val solar = computeSolarLocalSeconds(
            nowEpochSec = nowEpochSec,
            sunriseTimestampSec = sunriseTimestampSec,
            sunsetTimestampSec = sunsetTimestampSec,
            timezoneOffsetSec = timezoneOffsetSec
        )
        return solar.isNight
    }
}

@Serializable
data class HourlyForecastPoint(
    val timestampSec: Long,
    val tempCelsius: Double,
    val weatherId: Int,
    val iconCode: String,
    val description: String,
    val precipitationProbability: Double,
    val rainMm: Double = 0.0,
    val snowMm: Double = 0.0,
    val windSpeedMs: Double = 0.0,
    val windDeg: Int = 0,
    val humidityPercent: Int = 0
)

@Serializable
data class ExtendedWeatherMetrics(
    val dewPointCelsius: Double? = null,
    val uvIndex: Double? = null,
    val surfacePressureHpa: Double? = null,
    val pressureMslHpa: Double? = null,
    val currentRainMm: Double? = null,
    val currentShowersMm: Double? = null,
    val currentSnowfallCm: Double? = null,
    val snowDepthCm: Double? = null,
    val cloudLowPercent: Int? = null,
    val cloudMidPercent: Int? = null,
    val cloudHighPercent: Int? = null,
    val capeJoulesPerKg: Double? = null,
    val shortwaveRadiationWm2: Double? = null,
    val freezingLevelMeters: Double? = null,
    val elevationMeters: Double? = null,
    val todayDaylightSeconds: Double? = null,
    val todaySunshineSeconds: Double? = null,
    val todayPrecipHours: Double? = null,
    val todayPrecipSumMm: Double? = null,
    val todayRainSumMm: Double? = null,
    val todaySnowfallSumCm: Double? = null,
    val todayUvMax: Double? = null,
    val todayWindMaxKmh: Double? = null,
    val todayWindGustMaxKmh: Double? = null,
    val todayDominantWindDeg: Int? = null
)

@Serializable
data class Minutely15Point(
    val timestampSec: Long,
    val precipMm: Double,
    val rainMm: Double,
    val showersMm: Double,
    val snowfallCm: Double,
    val windSpeedKmh: Double? = null,
    val windGustsKmh: Double? = null,
    val visibilityMeters: Double? = null,
    val freezingLevelMeters: Double? = null
)

@Serializable
data class MinutelyPrecipPoint(
    val minuteOffset: Int,
    val timestampSec: Long,
    val precipMmPerHour: Double,
    val mmPerMinute: Double,
    val snowCmPerHour: Double,
    val isShowers: Boolean = false
)

@Serializable
data class DailyForecastPoint(
    val timestampSec: Long,
    val weatherId: Int,
    val wmoCode: Int,
    val tempMinCelsius: Double,
    val tempMaxCelsius: Double,
    val apparentMinCelsius: Double? = null,
    val apparentMaxCelsius: Double? = null,
    val precipProbabilityMax: Int = 0,
    val precipSumMm: Double = 0.0,
    val snowfallSumCm: Double = 0.0,
    val uvIndexMax: Double? = null,
    val windMaxKmh: Double? = null,
    val windGustsMaxKmh: Double? = null,
    val sunriseSec: Long? = null,
    val sunsetSec: Long? = null
)

@Serializable
data class AirQualitySnapshot(
    val openWeatherAqi: Int? = null,
    val europeanAqi: Int? = null,
    val usAqi: Int? = null,
    val pm25: Double? = null,
    val pm10: Double? = null,
    val ozone: Double? = null,
    val no2: Double? = null,
    val so2: Double? = null,
    val co: Double? = null,
    val nh3: Double? = null,
    val dust: Double? = null,
    val alderPollen: Double? = null,
    val birchPollen: Double? = null,
    val grassPollen: Double? = null,
    val mugwortPollen: Double? = null,
    val olivePollen: Double? = null,
    val ragweedPollen: Double? = null
)

data class MoonPhaseInfo(
    val phaseFraction: Double,
    val illuminationPercent: Int,
    val ageDays: Double,
    val nameEn: String,
    val namePtBr: String
) {
    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) namePtBr else nameEn
}

data class SolarLocalSeconds(
    val nowSec: Int,
    val sunriseSec: Int,
    val sunsetSec: Int,
    val isNight: Boolean
)

fun computeSolarLocalSeconds(
    nowEpochSec: Long,
    sunriseTimestampSec: Long,
    sunsetTimestampSec: Long,
    timezoneOffsetSec: Int
): SolarLocalSeconds {
    val safeOffset = timezoneOffsetSec.coerceIn(-64_800, 64_800)
    val zoneOffset = ZoneOffset.ofTotalSeconds(safeOffset)
    val nowSec = Instant.ofEpochSecond(nowEpochSec).atOffset(zoneOffset).toLocalTime().toSecondOfDay()

    // Fallback to standard 06:00 / 18:00 if timestamps are absent
    val sunriseSec = if (sunriseTimestampSec > 0L) {
        Instant.ofEpochSecond(sunriseTimestampSec).atOffset(zoneOffset).toLocalTime().toSecondOfDay()
    } else {
        6 * 3600
    }
    val sunsetSec = if (sunsetTimestampSec > 0L) {
        Instant.ofEpochSecond(sunsetTimestampSec).atOffset(zoneOffset).toLocalTime().toSecondOfDay()
    } else {
        18 * 3600
    }

    val isNight = if (sunsetSec >= sunriseSec) {
        nowSec < sunriseSec || nowSec >= sunsetSec
    } else {
        nowSec >= sunsetSec && nowSec < sunriseSec
    }

    return SolarLocalSeconds(
        nowSec = nowSec,
        sunriseSec = sunriseSec,
        sunsetSec = sunsetSec,
        isNight = isNight
    )
}

/**
 * Signed shortest distance in seconds on a 24h cycle (`targetSec - currentSec`),
 * within `[-43200, 43200]`.
 */
fun circularTimeDeltaSec(currentSec: Int, targetSec: Int): Int {
    val daySec = 86_400
    var diff = (targetSec - currentSec) % daySec
    if (diff > daySec / 2) diff -= daySec
    if (diff < -daySec / 2) diff += daySec
    return diff
}

/**
 * Converts meteorological wind degrees (0 = from North) to locale-aware compass abbreviation.
 */
fun formatWindCompass(deg: Int, locale: Locale = Locale.getDefault()): String {
    val directions = if (locale.language.equals("pt", ignoreCase = true)) {
        listOf("N", "NE", "L", "SE", "S", "SO", "O", "NO")
    } else {
        listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    }
    val normalized = ((deg % 360) + 360) % 360
    val index = ((normalized + 22.5) / 45.0).toInt() % directions.size
    return directions[index]
}

fun formatWindCompassPtBr(deg: Int): String = formatWindCompass(deg, Locale("pt", "BR"))

fun WeatherSnapshot.isFallbackAmbientNight(nowEpochSec: Long): Boolean {
    return if (sunriseTimestampSec > 0L && sunsetTimestampSec > 0L) {
        isNightAt(nowEpochSec)
    } else {
        val hour = Instant.ofEpochSecond(nowEpochSec)
            .atZone(java.time.ZoneId.systemDefault())
            .hour
        hour < 6 || hour >= 18
    }
}

fun defaultAmbientTimeCondition(nowEpochSec: Long): SolarLocalSeconds {
    val offsetSec = java.time.ZoneId.systemDefault()
        .rules
        .getOffset(Instant.ofEpochSecond(nowEpochSec))
        .totalSeconds
    val nowSec = Instant.ofEpochSecond(nowEpochSec)
        .atOffset(ZoneOffset.ofTotalSeconds(offsetSec))
        .toLocalTime()
        .toSecondOfDay()
    val sunriseSec = 6 * 3600
    val sunsetSec = 18 * 3600
    return SolarLocalSeconds(
        nowSec = nowSec,
        sunriseSec = sunriseSec,
        sunsetSec = sunsetSec,
        isNight = abs(nowSec - 12 * 3600) >= 6 * 3600
    )
}

/**
 * Generates a smooth 60-minute precipitation profile (0..59 min from [nowEpochSec])
 * derived from 15-minute intervals and anchored by observed 1h precipitation rates.
 */
fun interpolateMinutelyCurve(
    steps: List<Minutely15Point>,
    nowEpochSec: Long,
    currentRain1hMm: Double? = null,
    currentSnow1hMm: Double? = null
): List<MinutelyPrecipPoint> {
    val sorted = steps.sortedBy { it.timestampSec }
    val observedRateMmH = (currentRain1hMm ?: 0.0).coerceAtLeast(0.0)
    val observedSnowCmH = ((currentSnow1hMm ?: 0.0) / 10.0).coerceAtLeast(0.0)

    if (sorted.isEmpty()) {
        return (0 until 60).map { minute ->
            MinutelyPrecipPoint(
                minuteOffset = minute,
                timestampSec = nowEpochSec + minute * 60L,
                precipMmPerHour = observedRateMmH,
                mmPerMinute = observedRateMmH / 60.0,
                snowCmPerHour = observedSnowCmH,
                isShowers = false
            )
        }
    }

    return (0 until 60).map { minute ->
        val t = nowEpochSec + minute * 60L
        val idxAfter = sorted.indexOfFirst { it.timestampSec >= t }
        val (rateMmH, snowCmH, showersFlag) = when {
            idxAfter <= 0 -> {
                val first = sorted.first()
                val stepMmH = (first.precipMm * 4.0).coerceAtLeast(0.0)
                val stepSnowCmH = (first.snowfallCm * 4.0).coerceAtLeast(0.0)
                val decay = (1.0 - (minute / 15.0)).coerceIn(0.0, 1.0)
                val anchoredMmH = maxOf(stepMmH, observedRateMmH * decay)
                val anchoredSnowCmH = maxOf(stepSnowCmH, observedSnowCmH * decay)
                Triple(anchoredMmH, anchoredSnowCmH, first.showersMm > first.rainMm * 0.5 && first.showersMm > 0.05)
            }

            else -> {
                val prev = sorted[idxAfter - 1]
                val next = sorted[idxAfter]
                val span = (next.timestampSec - prev.timestampSec).coerceAtLeast(1L).toDouble()
                val frac = ((t - prev.timestampSec).toDouble() / span).coerceIn(0.0, 1.0)
                val mmH = (prev.precipMm + (next.precipMm - prev.precipMm) * frac) * 4.0
                val sCmH = (prev.snowfallCm + (next.snowfallCm - prev.snowfallCm) * frac) * 4.0
                val showers = next.showersMm > next.rainMm * 0.5 && next.showersMm > 0.05
                Triple(mmH.coerceAtLeast(0.0), sCmH.coerceAtLeast(0.0), showers)
            }
        }
        MinutelyPrecipPoint(
            minuteOffset = minute,
            timestampSec = t,
            precipMmPerHour = rateMmH,
            mmPerMinute = rateMmH / 60.0,
            snowCmPerHour = snowCmH,
            isShowers = showersFlag
        )
    }
}

fun wmoCodeToOpenWeatherId(code: Int): Int = when (code) {
    0 -> 800
    1 -> 801
    2 -> 802
    3 -> 804
    45, 48 -> 741
    51, 53, 55, 56, 57 -> 301
    61, 80 -> 500
    63, 81 -> 501
    65, 66, 67, 82 -> 502
    71, 85 -> 600
    73, 77 -> 601
    75, 86 -> 602
    95 -> 201
    96, 99 -> 212
    else -> 802
}

fun computeMoonPhaseInfo(epochSec: Long): MoonPhaseInfo {
    val synodicDays = 29.53058867
    val referenceNewMoonSec = 947_182_440L // 2000-01-06 18:14:00 UTC
    val daysSince = (epochSec - referenceNewMoonSec).toDouble() / 86_400.0
    val cycles = daysSince / synodicDays
    val fraction = ((cycles % 1.0) + 1.0) % 1.0
    val illumination = (((1.0 - cos(2.0 * PI * fraction)) * 0.5) * 100.0)
        .roundToInt()
        .coerceIn(0, 100)
    val ageDays = fraction * synodicDays

    val (nameEn, namePt) = when {
        fraction < 0.0625 || fraction >= 0.9375 -> "New Moon" to "Lua Nova"
        fraction < 0.1875 -> "Waxing Crescent" to "Lua Crescente"
        fraction < 0.3125 -> "First Quarter" to "Quarto Crescente"
        fraction < 0.4375 -> "Waxing Gibbous" to "Gibosa Crescente"
        fraction < 0.5625 -> "Full Moon" to "Lua Cheia"
        fraction < 0.6875 -> "Waning Gibbous" to "Gibosa Minguante"
        fraction < 0.8125 -> "Last Quarter" to "Quarto Minguante"
        else -> "Waning Crescent" to "Lua Minguante"
    }

    return MoonPhaseInfo(
        phaseFraction = fraction,
        illuminationPercent = illumination,
        ageDays = ageDays,
        nameEn = nameEn,
        namePtBr = namePt
    )
}

fun formatBeaufortLabel(windKmh: Double, locale: Locale = Locale.getDefault()): String {
    val pt = isPortuguese(locale)
    return when {
        windKmh < 1.0 -> if (pt) "Calmo" else "Calm"
        windKmh < 12.0 -> if (pt) "Brisa Leve" else "Light Breeze"
        windKmh < 29.0 -> if (pt) "Brisa Moderada" else "Moderate Breeze"
        windKmh < 39.0 -> if (pt) "Brisa Fresca" else "Fresh Breeze"
        windKmh < 50.0 -> if (pt) "Vento Forte" else "Strong Breeze"
        windKmh < 75.0 -> if (pt) "Ventania" else "Gale"
        windKmh < 103.0 -> if (pt) "Tempestade" else "Storm Force"
        else -> if (pt) "Furacão" else "Hurricane Force"
    }
}
