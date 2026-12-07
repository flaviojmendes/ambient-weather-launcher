package com.ambient.weatherlauncher.data.model

import com.ambient.weatherlauncher.ui.theme.isPortuguese
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.roundToLong

const val TIME_SCRUB_MAX_HOURS: Float = 48f
const val TIME_SCRUB_NOW_THRESHOLD_HOURS: Float = 0.05f
const val TIME_SCRUB_RAIN_PROB_THRESHOLD: Double = 0.40

data class TimeScrubCalendarPin(
    val event: CalendarEventItem,
    val offsetHours: Float,
    val weatherId: Int,
    val isRainLikely: Boolean,
    val tempCelsius: Double?,
    val precipProbability: Double = 0.0
)

data class TimeScrubCurveSample(
    val offsetHours: Float,
    val tempCelsius: Double,
    val precipProbability: Double,
    val weatherId: Int,
    val isNight: Boolean
)

private data class ScrubForecastAnchor(
    val timestampSec: Long,
    val tempCelsius: Double,
    val windSpeedMs: Double,
    val windDeg: Int,
    val humidityPercent: Int,
    val cloudCoveragePercent: Int,
    val weatherId: Int,
    val weatherMain: String,
    val weatherDescription: String,
    val iconCode: String,
    val precipitationProbability: Double,
    val rain1hMm: Double,
    val snow1hMm: Double
)

/**
 * Smoothly interpolates a [WeatherSnapshot] at [offsetHours] (0..48h) ahead of [nowMillis]
 * using `hourlyForecast` (and extending gracefully via `dailyForecast` when hourly data ends early).
 *
 * Shifts `observationTimestampSec`, `fetchedAtMillis`, and day-matched `sunriseTimestampSec` /
 * `sunsetTimestampSec` so sky lighting, solar phase, cloud coverage, wind, and precipitation
 * particles evolve continuously as the user scrubs.
 *
 * When `offsetHours <= 0.05f`, returns [base] unmodified.
 */
fun interpolateWeatherAtOffsetHours(
    base: WeatherSnapshot,
    offsetHours: Float,
    nowMillis: Long
): WeatherSnapshot {
    if (offsetHours <= TIME_SCRUB_NOW_THRESHOLD_HOURS) {
        return base
    }
    val clampedHours = offsetHours.coerceIn(0f, TIME_SCRUB_MAX_HOURS)
    val offsetMillis = (clampedHours.toDouble() * 3_600_000.0).roundToLong()
    val targetMillis = nowMillis + offsetMillis
    val targetSec = targetMillis / 1000L

    val anchors = buildScrubAnchors(base, nowMillis)
    val eval = evaluateAnchorsAt(anchors, targetSec)

    val (resolvedSunrise, resolvedSunset) = resolveSolarBoundsForTarget(
        base = base,
        nowMillis = nowMillis,
        targetSec = targetSec
    )
    val isTargetNight = computeSolarLocalSeconds(
        nowEpochSec = targetSec,
        sunriseTimestampSec = resolvedSunrise,
        sunsetTimestampSec = resolvedSunset,
        timezoneOffsetSec = base.timezoneOffsetSec
    ).isNight

    val baseFeelsDelta = base.feelsLikeCelsius - base.tempCelsius
    val windDelta = eval.windSpeedMs - base.windSpeedMs
    val humidityDelta = (eval.humidityPercent - base.humidityPercent) / 100.0
    val feelsLike = eval.tempCelsius +
        baseFeelsDelta -
        (windDelta * 0.35) +
        (if (eval.tempCelsius >= 20.0) humidityDelta * 2.0 else 0.0)

    return base.copy(
        weatherId = eval.weatherId,
        weatherMain = eval.weatherMain,
        weatherDescription = eval.weatherDescription,
        iconCode = adjustIconCodeForDayNight(eval.iconCode, isTargetNight),
        tempCelsius = eval.tempCelsius,
        feelsLikeCelsius = feelsLike,
        humidityPercent = eval.humidityPercent,
        windSpeedMs = eval.windSpeedMs,
        windDeg = eval.windDeg,
        cloudCoveragePercent = eval.cloudCoveragePercent,
        observationTimestampSec = targetSec,
        sunriseTimestampSec = resolvedSunrise,
        sunsetTimestampSec = resolvedSunset,
        fetchedAtMillis = targetMillis,
        rain1hMm = eval.rain1hMm.takeIf { it > 0.01 },
        snow1hMm = eval.snow1hMm.takeIf { it > 0.01 }
    )
}

/**
 * Smoothly interpolates precipitation probability (`0.0..1.0`) at [offsetHours] from [nowMillis].
 */
fun interpolatePrecipitationProbabilityAtOffsetHours(
    base: WeatherSnapshot,
    offsetHours: Float,
    nowMillis: Long
): Double {
    val clampedHours = offsetHours.coerceIn(0f, TIME_SCRUB_MAX_HOURS)
    val targetSec = (nowMillis + (clampedHours.toDouble() * 3_600_000.0).roundToLong()) / 1000L
    val anchors = buildScrubAnchors(base, nowMillis)
    return evaluateAnchorsAt(anchors, targetSec).precipitationProbability.coerceIn(0.0, 1.0)
}

/**
 * Returns true when precipitation is likely at a forecast point:
 * probability >= 40% (`0.40`) OR active rain/drizzle/storm/snow weatherId (`200..699`).
 */
fun isTimeScrubRainLikely(
    weatherId: Int,
    precipitationProbability: Double
): Boolean {
    val normalized = normalizePrecipProbability(precipitationProbability)
    return normalized >= TIME_SCRUB_RAIN_PROB_THRESHOLD || weatherId in 200..699
}

/**
 * Projects upcoming timed [CalendarEventItem]s within `0..maxHours` from [nowMillis] onto the
 * time-scrub timeline with their interpolated forecast weather, temperature, and rain warning flag.
 */
fun buildTimeScrubCalendarPins(
    events: List<CalendarEventItem>,
    weather: WeatherSnapshot,
    nowMillis: Long,
    maxHours: Float = TIME_SCRUB_MAX_HOURS
): List<TimeScrubCalendarPin> {
    if (events.isEmpty() || maxHours <= 0f) return emptyList()
    val safeMaxHours = maxHours.coerceAtLeast(0f)
    val horizonMillis = nowMillis + (safeMaxHours.toDouble() * 3_600_000.0).roundToLong()

    return events
        .asSequence()
        .filter { !it.allDay }
        .filter { it.startMillis in nowMillis..horizonMillis }
        .sortedWith(compareBy<CalendarEventItem> { it.startMillis }.thenBy { it.title })
        .map { event ->
            val offsetHours = ((event.startMillis - nowMillis) / 3_600_000.0)
                .toFloat()
                .coerceIn(0f, safeMaxHours)
            val forecastAtEvent = interpolateWeatherAtOffsetHours(
                base = weather,
                offsetHours = offsetHours,
                nowMillis = nowMillis
            )
            val precipProb = interpolatePrecipitationProbabilityAtOffsetHours(
                base = weather,
                offsetHours = offsetHours,
                nowMillis = nowMillis
            )
            TimeScrubCalendarPin(
                event = event,
                offsetHours = offsetHours,
                weatherId = forecastAtEvent.weatherId,
                isRainLikely = isTimeScrubRainLikely(forecastAtEvent.weatherId, precipProb),
                tempCelsius = forecastAtEvent.tempCelsius,
                precipProbability = precipProb
            )
        }
        .toList()
}

/**
 * Samples evenly spaced points across `0..maxHours` for drawing the 48h temperature sparkline,
 * precipitation probability underlay, and solar day/night ribbon.
 */
fun sampleTimeScrubCurve(
    weather: WeatherSnapshot,
    nowMillis: Long,
    maxHours: Float = TIME_SCRUB_MAX_HOURS,
    steps: Int = 25
): List<TimeScrubCurveSample> {
    val count = steps.coerceAtLeast(2)
    val safeMax = maxHours.coerceAtLeast(1f)
    return List(count) { idx ->
        val offset = (idx.toFloat() / (count - 1).toFloat()) * safeMax
        val snapshot = interpolateWeatherAtOffsetHours(weather, offset, nowMillis)
        val precip = interpolatePrecipitationProbabilityAtOffsetHours(weather, offset, nowMillis)
        val targetSec = (nowMillis + (offset.toDouble() * 3_600_000.0).roundToLong()) / 1000L
        TimeScrubCurveSample(
            offsetHours = offset,
            tempCelsius = snapshot.tempCelsius,
            precipProbability = precip,
            weatherId = snapshot.weatherId,
            isNight = snapshot.isNightAt(targetSec)
        )
    }
}

/**
 * Formats the primary scrubbed time header (e.g. `"Now"`, `"+6h · Today 20:00"`,
 * `"+19h · Tomorrow 09:00"` / PT-BR equivalents).
 */
fun formatTimeScrubTargetLabel(
    offsetHours: Float,
    nowMillis: Long,
    timezoneOffsetSec: Int,
    use24HourClock: Boolean,
    locale: Locale = Locale.getDefault()
): String {
    val pt = isPortuguese(locale)
    if (offsetHours <= TIME_SCRUB_NOW_THRESHOLD_HOURS) {
        return if (pt) "Agora" else "Now"
    }
    val clamped = offsetHours.coerceIn(0f, TIME_SCRUB_MAX_HOURS)
    val safeZone = ZoneOffset.ofTotalSeconds(timezoneOffsetSec.coerceIn(-64_800, 64_800))
    val nowZdt = Instant.ofEpochMilli(nowMillis).atOffset(safeZone)
    val targetMillis = nowMillis + (clamped.toDouble() * 3_600_000.0).roundToLong()
    val targetZdt = Instant.ofEpochMilli(targetMillis).atOffset(safeZone)

    val totalMinutes = (clamped * 60f).roundToInt()
    val deltaTag = when {
        totalMinutes < 60 -> "+${totalMinutes}m"
        totalMinutes % 60 < 15 -> "+${totalMinutes / 60}h"
        totalMinutes % 60 >= 45 -> "+${(totalMinutes / 60) + 1}h"
        else -> "+${totalMinutes / 60}h30"
    }

    val dayLabel = CalendarLogic.formatRelativeDayLabel(
        date = targetZdt.toLocalDate(),
        today = nowZdt.toLocalDate(),
        pt = pt,
        locale = locale
    )
    val timePattern = if (use24HourClock) "HH:mm" else "h:mm a"
    val timeText = targetZdt.format(DateTimeFormatter.ofPattern(timePattern, locale))
    return "$deltaTag · $dayLabel $timeText"
}

/**
 * Formats a compact event + weather summary pill such as `"6 PM Run · 70% rain"` or
 * `"18:00 Corrida · 70% chuva"`.
 */
fun formatCalendarPinWeatherPill(
    pin: TimeScrubCalendarPin,
    timezoneOffsetSec: Int,
    use24HourClock: Boolean,
    locale: Locale = Locale.getDefault()
): String {
    val pt = isPortuguese(locale)
    val safeZone = ZoneOffset.ofTotalSeconds(timezoneOffsetSec.coerceIn(-64_800, 64_800))
    val eventZdt = Instant.ofEpochMilli(pin.event.startMillis).atOffset(safeZone)
    val timePattern = when {
        use24HourClock -> "HH:mm"
        eventZdt.minute == 0 -> "h a"
        else -> "h:mm a"
    }
    val timeText = eventZdt.format(DateTimeFormatter.ofPattern(timePattern, locale))
    val title = pin.event.title.ifBlank { if (pt) "Evento" else "Event" }
    val precipPct = (normalizePrecipProbability(pin.precipProbability) * 100.0).roundToInt()

    val weatherTag = when {
        pin.isRainLikely && pin.weatherId in 600..699 -> {
            if (precipPct > 0) {
                if (pt) "$precipPct% neve" else "$precipPct% snow"
            } else {
                if (pt) "Neve" else "Snow"
            }
        }
        pin.isRainLikely -> {
            if (precipPct > 0) {
                if (pt) "$precipPct% chuva" else "$precipPct% rain"
            } else if (pin.weatherId in 200..232) {
                if (pt) "Tempestade" else "Storm"
            } else {
                if (pt) "Chuva" else "Rain"
            }
        }
        pin.tempCelsius != null -> "${pin.tempCelsius.roundToInt()}°"
        else -> if (pt) "Tempo firme" else "Dry"
    }
    return "$timeText $title · $weatherTag"
}

internal fun estimateCloudCoverageForWeatherId(
    weatherId: Int,
    precipProbability: Double = 0.0
): Int {
    val baseClouds = when (weatherId) {
        800 -> 8
        801 -> 24
        802 -> 48
        803 -> 72
        804 -> 94
        in 700..781 -> 65
        in 300..321 -> 82
        500, 520 -> 78
        501, 521 -> 88
        in 502..599 -> 96
        in 600..699 -> 92
        in 200..232 -> 98
        else -> 50
    }
    val probBoost = if (weatherId == 800) {
        0
    } else {
        (normalizePrecipProbability(precipProbability) * 16.0).roundToInt()
    }
    return (baseClouds + probBoost).coerceIn(0, 100)
}

internal fun interpolateAngleDeg(fromDeg: Int, toDeg: Int, frac: Double): Int {
    val a = ((fromDeg % 360) + 360) % 360
    val b = ((toDeg % 360) + 360) % 360
    var diff = b - a
    if (diff > 180) diff -= 360
    if (diff < -180) diff += 360
    val result = (a + diff * frac).roundToInt()
    return ((result % 360) + 360) % 360
}

private fun buildScrubAnchors(
    base: WeatherSnapshot,
    nowMillis: Long
): List<ScrubForecastAnchor> {
    val nowSec = nowMillis / 1000L
    val sortedHourly = base.hourlyForecast.sortedBy { it.timestampSec }

    val nearestCurrentPrecip = sortedHourly
        .minByOrNull { abs(it.timestampSec - nowSec) }
        ?.takeIf { abs(it.timestampSec - nowSec) <= 3600L }
        ?.let { normalizePrecipProbability(it.precipitationProbability) }
        ?: inferredPrecipProbability(base.weatherId)

    val anchors = ArrayList<ScrubForecastAnchor>(sortedHourly.size + 8)
    anchors.add(
        ScrubForecastAnchor(
            timestampSec = nowSec,
            tempCelsius = base.tempCelsius,
            windSpeedMs = base.windSpeedMs,
            windDeg = base.windDeg,
            humidityPercent = base.humidityPercent,
            cloudCoveragePercent = base.cloudCoveragePercent,
            weatherId = base.weatherId,
            weatherMain = base.weatherMain,
            weatherDescription = base.weatherDescription,
            iconCode = base.iconCode,
            precipitationProbability = nearestCurrentPrecip,
            rain1hMm = base.rain1hMm ?: 0.0,
            snow1hMm = base.snow1hMm ?: 0.0
        )
    )

    val horizonSec = nowSec + (TIME_SCRUB_MAX_HOURS.toLong() + 6L) * 3600L
    for (pt in sortedHourly) {
        if (pt.timestampSec <= nowSec || pt.timestampSec > horizonSec) continue
        val normProb = normalizePrecipProbability(pt.precipitationProbability)
        val humidity = if (pt.humidityPercent > 0) pt.humidityPercent else base.humidityPercent
        anchors.add(
            ScrubForecastAnchor(
                timestampSec = pt.timestampSec,
                tempCelsius = pt.tempCelsius,
                windSpeedMs = pt.windSpeedMs,
                windDeg = pt.windDeg,
                humidityPercent = humidity,
                cloudCoveragePercent = estimateCloudCoverageForWeatherId(pt.weatherId, normProb),
                weatherId = pt.weatherId,
                weatherMain = weatherMainForId(pt.weatherId),
                weatherDescription = pt.description.ifBlank { weatherMainForId(pt.weatherId) }
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
                iconCode = pt.iconCode.ifBlank { defaultIconForWeatherId(pt.weatherId) },
                precipitationProbability = normProb,
                rain1hMm = (pt.rainMm / 3.0).coerceAtLeast(0.0),
                snow1hMm = (pt.snowMm / 3.0).coerceAtLeast(0.0)
            )
        )
    }

    // Extend smoothly beyond the last hourly forecast point up to 48h using dailyForecast if present
    val lastHourlySec = anchors.last().timestampSec
    val maxTargetSec = nowSec + TIME_SCRUB_MAX_HOURS.toLong() * 3600L
    if (lastHourlySec < maxTargetSec && base.dailyForecast.isNotEmpty()) {
        val safeZone = ZoneOffset.ofTotalSeconds(base.timezoneOffsetSec.coerceIn(-64_800, 64_800))
        val dailyByDate = base.dailyForecast.associateBy { daily ->
            Instant.ofEpochSecond(daily.timestampSec).atOffset(safeZone).toLocalDate()
        }
        var sampleSec = lastHourlySec + 3L * 3600L
        while (sampleSec <= maxTargetSec + 3L * 3600L) {
            val zdt = Instant.ofEpochSecond(sampleSec).atOffset(safeZone)
            val daily = dailyByDate[zdt.toLocalDate()]
            if (daily != null) {
                val hourFloat = zdt.hour + zdt.minute / 60.0
                // Simple diurnal wave: minimum around 05:00, maximum around 15:00
                val diurnal = 0.5 - 0.5 * cos(2.0 * PI * ((hourFloat - 5.0) / 24.0))
                val temp = daily.tempMinCelsius + (daily.tempMaxCelsius - daily.tempMinCelsius) * diurnal
                val normProb = (daily.precipProbabilityMax / 100.0).coerceIn(0.0, 1.0)
                val windMs = daily.windMaxKmh?.div(3.6)?.times(0.65) ?: anchors.last().windSpeedMs
                anchors.add(
                    ScrubForecastAnchor(
                        timestampSec = sampleSec,
                        tempCelsius = temp,
                        windSpeedMs = windMs,
                        windDeg = anchors.last().windDeg,
                        humidityPercent = anchors.last().humidityPercent,
                        cloudCoveragePercent = estimateCloudCoverageForWeatherId(daily.weatherId, normProb),
                        weatherId = daily.weatherId,
                        weatherMain = weatherMainForId(daily.weatherId),
                        weatherDescription = weatherMainForId(daily.weatherId),
                        iconCode = defaultIconForWeatherId(daily.weatherId),
                        precipitationProbability = normProb,
                        rain1hMm = (daily.precipSumMm / 24.0).coerceAtLeast(0.0),
                        snow1hMm = (daily.snowfallSumCm * 10.0 / 24.0).coerceAtLeast(0.0)
                    )
                )
            }
            sampleSec += 3L * 3600L
        }
    }

    return anchors
}

private fun evaluateAnchorsAt(
    anchors: List<ScrubForecastAnchor>,
    targetSec: Long
): ScrubForecastAnchor {
    if (anchors.size == 1 || targetSec <= anchors.first().timestampSec) {
        return anchors.first()
    }
    if (targetSec >= anchors.last().timestampSec) {
        return anchors.last()
    }

    val idxAfter = anchors.indexOfFirst { it.timestampSec >= targetSec }
    if (idxAfter <= 0) return anchors.first()

    val prev = anchors[idxAfter - 1]
    val next = anchors[idxAfter]
    val span = (next.timestampSec - prev.timestampSec).coerceAtLeast(1L).toDouble()
    val frac = ((targetSec - prev.timestampSec).toDouble() / span).coerceIn(0.0, 1.0)

    val dominant = if (frac < 0.5) prev else next
    return ScrubForecastAnchor(
        timestampSec = targetSec,
        tempCelsius = lerpDouble(prev.tempCelsius, next.tempCelsius, frac),
        windSpeedMs = lerpDouble(prev.windSpeedMs, next.windSpeedMs, frac).coerceAtLeast(0.0),
        windDeg = interpolateAngleDeg(prev.windDeg, next.windDeg, frac),
        humidityPercent = lerpDouble(
            prev.humidityPercent.toDouble(),
            next.humidityPercent.toDouble(),
            frac
        ).roundToInt().coerceIn(0, 100),
        cloudCoveragePercent = lerpDouble(
            prev.cloudCoveragePercent.toDouble(),
            next.cloudCoveragePercent.toDouble(),
            frac
        ).roundToInt().coerceIn(0, 100),
        weatherId = dominant.weatherId,
        weatherMain = dominant.weatherMain,
        weatherDescription = dominant.weatherDescription,
        iconCode = dominant.iconCode,
        precipitationProbability = lerpDouble(
            prev.precipitationProbability,
            next.precipitationProbability,
            frac
        ).coerceIn(0.0, 1.0),
        rain1hMm = lerpDouble(prev.rain1hMm, next.rain1hMm, frac).coerceAtLeast(0.0),
        snow1hMm = lerpDouble(prev.snow1hMm, next.snow1hMm, frac).coerceAtLeast(0.0)
    )
}

private fun resolveSolarBoundsForTarget(
    base: WeatherSnapshot,
    nowMillis: Long,
    targetSec: Long
): Pair<Long, Long> {
    val safeZone = ZoneOffset.ofTotalSeconds(base.timezoneOffsetSec.coerceIn(-64_800, 64_800))
    val baseDate: LocalDate = Instant.ofEpochMilli(nowMillis).atOffset(safeZone).toLocalDate()
    val targetDate: LocalDate = Instant.ofEpochSecond(targetSec).atOffset(safeZone).toLocalDate()

    val matchingDaily = base.dailyForecast.firstOrNull { daily ->
        val dailyDate = Instant.ofEpochSecond(daily.timestampSec).atOffset(safeZone).toLocalDate()
        dailyDate == targetDate && daily.sunriseSec != null && daily.sunsetSec != null
    }
    if (matchingDaily != null && matchingDaily.sunriseSec != null && matchingDaily.sunsetSec != null) {
        return matchingDaily.sunriseSec to matchingDaily.sunsetSec
    }

    val dayDelta = ChronoUnit.DAYS.between(baseDate, targetDate)
    val sunrise = if (base.sunriseTimestampSec > 0L) {
        base.sunriseTimestampSec + dayDelta * 86_400L
    } else {
        base.sunriseTimestampSec
    }
    val sunset = if (base.sunsetTimestampSec > 0L) {
        base.sunsetTimestampSec + dayDelta * 86_400L
    } else {
        base.sunsetTimestampSec
    }
    return sunrise to sunset
}

private fun normalizePrecipProbability(raw: Double): Double {
    if (raw.isNaN() || raw <= 0.0) return 0.0
    return if (raw > 1.0) (raw / 100.0).coerceIn(0.0, 1.0) else raw.coerceIn(0.0, 1.0)
}

private fun inferredPrecipProbability(weatherId: Int): Double = when (weatherId) {
    in 200..232 -> 0.85
    in 502..599 -> 0.85
    501, 521 -> 0.70
    500, 520 -> 0.55
    in 300..321 -> 0.50
    in 600..699 -> 0.75
    else -> 0.0
}

private fun weatherMainForId(weatherId: Int): String = when (weatherId) {
    in 200..232 -> "Thunderstorm"
    in 300..321 -> "Drizzle"
    in 500..599 -> "Rain"
    in 600..699 -> "Snow"
    in 700..781 -> "Mist"
    800 -> "Clear"
    in 801..804 -> "Clouds"
    else -> "Clouds"
}

private fun defaultIconForWeatherId(weatherId: Int): String = when (weatherId) {
    in 200..232 -> "11d"
    in 300..321 -> "09d"
    in 500..599 -> "10d"
    in 600..699 -> "13d"
    in 700..781 -> "50d"
    800 -> "01d"
    801 -> "02d"
    802 -> "03d"
    else -> "04d"
}

private fun adjustIconCodeForDayNight(iconCode: String, isNight: Boolean): String {
    val suffix = if (isNight) 'n' else 'd'
    return when {
        iconCode.isBlank() -> "01$suffix"
        iconCode.endsWith('d') || iconCode.endsWith('n') -> iconCode.dropLast(1) + suffix
        else -> iconCode
    }
}

private fun lerpDouble(a: Double, b: Double, frac: Double): Double = a + (b - a) * frac
