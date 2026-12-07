package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.CalendarEventItem
import com.ambient.weatherlauncher.data.model.DailyForecastPoint
import com.ambient.weatherlauncher.data.model.HourlyForecastPoint
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.buildTimeScrubCalendarPins
import com.ambient.weatherlauncher.data.model.formatCalendarPinWeatherPill
import com.ambient.weatherlauncher.data.model.formatTimeScrubTargetLabel
import com.ambient.weatherlauncher.data.model.interpolatePrecipitationProbabilityAtOffsetHours
import com.ambient.weatherlauncher.data.model.interpolateWeatherAtOffsetHours
import com.ambient.weatherlauncher.data.model.isTimeScrubRainLikely
import com.ambient.weatherlauncher.data.model.sampleTimeScrubCurve
import com.ambient.weatherlauncher.ui.canvas.SkyPhase
import com.ambient.weatherlauncher.ui.canvas.WeatherSkyPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class TimeScrubTest {

    // 2026-11-20T12:00:00Z (UTC, timezoneOffsetSec = 0)
    // Sunrise = 06:00Z, Sunset = 18:00Z
    private val sunriseSec = 1_795_154_400L // 2026-11-20 06:00:00 UTC
    private val noonSec = sunriseSec + 6L * 3600L // 12:00:00 UTC
    private val sunsetSec = sunriseSec + 12L * 3600L // 18:00:00 UTC
    private val nowMillis = noonSec * 1000L

    private fun sampleSnapshot(
        hourly: List<HourlyForecastPoint> = emptyList(),
        daily: List<DailyForecastPoint> = emptyList(),
        weatherId: Int = 800,
        clouds: Int = 10,
        temp: Double = 22.0,
        feelsLike: Double = 22.0,
        humidity: Int = 50,
        windSpeedMs: Double = 3.0,
        windDeg: Int = 350
    ): WeatherSnapshot = WeatherSnapshot(
        cityName = "Dublin",
        countryCode = "IE",
        latitude = 53.35,
        longitude = -6.26,
        weatherId = weatherId,
        weatherMain = "Clear",
        weatherDescription = "Clear sky",
        iconCode = "01d",
        tempCelsius = temp,
        feelsLikeCelsius = feelsLike,
        tempMinCelsius = 14.0,
        tempMaxCelsius = 24.0,
        humidityPercent = humidity,
        windSpeedMs = windSpeedMs,
        windDeg = windDeg,
        cloudCoveragePercent = clouds,
        observationTimestampSec = noonSec,
        sunriseTimestampSec = sunriseSec,
        sunsetTimestampSec = sunsetSec,
        timezoneOffsetSec = 0,
        hourlyForecast = hourly,
        fetchedAtMillis = nowMillis,
        dailyForecast = daily
    )

    private fun timedEvent(
        id: Long,
        title: String,
        offsetHours: Double,
        durationHours: Double = 1.0,
        allDay: Boolean = false
    ): CalendarEventItem {
        val start = nowMillis + (offsetHours * 3_600_000.0).toLong()
        val end = start + (durationHours * 3_600_000.0).toLong()
        return CalendarEventItem(
            id = id,
            calendarId = 1L,
            calendarDisplayName = "Personal",
            title = title,
            startMillis = start,
            endMillis = end,
            allDay = allDay
        )
    }

    @Test
    fun `offset at or below 0_05 hours returns exact base snapshot`() {
        val base = sampleSnapshot(
            hourly = listOf(
                HourlyForecastPoint(
                    timestampSec = noonSec + 3L * 3600L,
                    tempCelsius = 14.0,
                    weatherId = 501,
                    iconCode = "10d",
                    description = "moderate rain",
                    precipitationProbability = 0.85,
                    rainMm = 6.0,
                    windSpeedMs = 9.0,
                    windDeg = 180,
                    humidityPercent = 90
                )
            )
        )

        assertSame(base, interpolateWeatherAtOffsetHours(base, 0f, nowMillis))
        assertSame(base, interpolateWeatherAtOffsetHours(base, 0.05f, nowMillis))
        assertSame(base, interpolateWeatherAtOffsetHours(base, -2f, nowMillis))
    }

    @Test
    fun `midpoint between hourly points smoothly interpolates temp wind humidity clouds and circular wind direction`() {
        val h3 = HourlyForecastPoint(
            timestampSec = noonSec + 3L * 3600L,
            tempCelsius = 20.0,
            weatherId = 800,
            iconCode = "01d",
            description = "clear sky",
            precipitationProbability = 0.10,
            rainMm = 0.0,
            windSpeedMs = 4.0,
            windDeg = 350,
            humidityPercent = 40
        )
        val h6 = HourlyForecastPoint(
            timestampSec = noonSec + 6L * 3600L,
            tempCelsius = 14.0,
            weatherId = 804,
            iconCode = "04n",
            description = "overcast clouds",
            precipitationProbability = 0.50,
            rainMm = 0.0,
            windSpeedMs = 8.0,
            windDeg = 10,
            humidityPercent = 80
        )
        val base = sampleSnapshot(hourly = listOf(h3, h6))

        // Midpoint between +3h and +6h is +4.5h
        val mid = interpolateWeatherAtOffsetHours(base, 4.5f, nowMillis)
        assertEquals(17.0, mid.tempCelsius, 0.01)
        assertEquals(6.0, mid.windSpeedMs, 0.01)
        assertEquals(60, mid.humidityPercent)
        // Circular interpolation from 350° to 10° passes through 0° (North), NOT 180°!
        assertEquals(0, mid.windDeg)
        // Cloud coverage smoothly rises between clear (8%) and overcast (~100%)
        assertTrue("Expected interpolated cloud coverage in 40..70, got ${mid.cloudCoveragePercent}", mid.cloudCoveragePercent in 40..70)
        // Timestamp and fetchedAtMillis shifted accurately by +4.5h
        val expectedSec = noonSec + (4.5 * 3600.0).toLong()
        assertEquals(expectedSec, mid.observationTimestampSec)
        assertEquals(nowMillis + (4.5 * 3_600_000.0).toLong(), mid.fetchedAtMillis)
        // Precipitation probability interpolated cleanly at midpoint (0.10..0.50 -> 0.30)
        assertEquals(0.30, interpolatePrecipitationProbabilityAtOffsetHours(base, 4.5f, nowMillis), 0.01)
    }

    @Test
    fun `rain and thunderstorm boundary transitions weatherId icon day-night and sky palette smoothly`() {
        val h3Clear = HourlyForecastPoint(
            timestampSec = noonSec + 3L * 3600L, // 15:00 UTC (day)
            tempCelsius = 21.0,
            weatherId = 800,
            iconCode = "01d",
            description = "clear sky",
            precipitationProbability = 0.05,
            rainMm = 0.0,
            windSpeedMs = 3.0,
            windDeg = 90,
            humidityPercent = 45
        )
        val h6Storm = HourlyForecastPoint(
            timestampSec = noonSec + 6L * 3600L, // 18:00 UTC (sunset)
            tempCelsius = 16.0,
            weatherId = 201,
            iconCode = "11d",
            description = "thunderstorm with rain",
            precipitationProbability = 0.90,
            rainMm = 9.0,
            windSpeedMs = 12.0,
            windDeg = 210,
            humidityPercent = 92
        )
        val h12NightRain = HourlyForecastPoint(
            timestampSec = noonSec + 12L * 3600L, // 00:00 UTC next day (night)
            tempCelsius = 13.0,
            weatherId = 501,
            iconCode = "10d", // deliberately 'd' to verify night adjustment -> 'n'
            description = "moderate rain",
            precipitationProbability = 0.75,
            rainMm = 4.5,
            windSpeedMs = 7.0,
            windDeg = 220,
            humidityPercent = 88
        )
        val base = sampleSnapshot(hourly = listOf(h3Clear, h6Storm, h12NightRain))

        // Just before midpoint (frac = 0.40 -> +4.2h): still clear sky, clouds building
        val beforeBoundary = interpolateWeatherAtOffsetHours(base, 4.2f, nowMillis)
        assertEquals(800, beforeBoundary.weatherId)
        assertTrue(beforeBoundary.cloudCoveragePercent > 30)

        // At and past midpoint (frac = 0.55 -> +4.65h): crosses into thunderstorm
        val afterBoundary = interpolateWeatherAtOffsetHours(base, 4.65f, nowMillis)
        assertEquals(201, afterBoundary.weatherId)
        assertEquals("Thunderstorm", afterBoundary.weatherMain)
        assertNotNull(afterBoundary.rain1hMm)
        assertTrue((afterBoundary.rain1hMm ?: 0.0) > 1.0)

        // At +6h (18:00 UTC = sunset): SkyPalette computes SUNSET phase
        val atSunset = interpolateWeatherAtOffsetHours(base, 6.0f, nowMillis)
        assertEquals(SkyPhase.SUNSET, WeatherSkyPalettes.compute(atSunset, atSunset.observationTimestampSec).phase)

        // At +12h (00:00 UTC next day): SkyPalette computes NIGHT phase & icon switches to 'n'
        val atMidnight = interpolateWeatherAtOffsetHours(base, 12.0f, nowMillis)
        assertEquals(501, atMidnight.weatherId)
        assertTrue(atMidnight.iconCode.endsWith('n'))
        assertEquals(SkyPhase.NIGHT, WeatherSkyPalettes.compute(atMidnight, atMidnight.observationTimestampSec).phase)
        assertEquals(sunriseSec + 86_400L, atMidnight.sunriseTimestampSec)
        assertEquals(sunsetSec + 86_400L, atMidnight.sunsetTimestampSec)
    }

    @Test
    fun `48h scrub extends smoothly via daily forecast and clamps beyond 48 hours`() {
        val day1Sunrise = sunriseSec + 86_400L + 120L
        val day1Sunset = sunsetSec + 86_400L - 120L
        val day2Sunrise = sunriseSec + 2L * 86_400L + 240L
        val day2Sunset = sunsetSec + 2L * 86_400L - 240L

        val base = sampleSnapshot(
            hourly = listOf(
                HourlyForecastPoint(
                    timestampSec = noonSec + 6L * 3600L,
                    tempCelsius = 18.0,
                    weatherId = 802,
                    iconCode = "03d",
                    description = "scattered clouds",
                    precipitationProbability = 0.20,
                    windSpeedMs = 4.0,
                    windDeg = 100,
                    humidityPercent = 65
                )
            ),
            daily = listOf(
                DailyForecastPoint(
                    timestampSec = noonSec,
                    weatherId = 801,
                    wmoCode = 1,
                    tempMinCelsius = 14.0,
                    tempMaxCelsius = 22.0,
                    precipProbabilityMax = 20,
                    sunriseSec = sunriseSec,
                    sunsetSec = sunsetSec
                ),
                DailyForecastPoint(
                    timestampSec = noonSec + 86_400L,
                    weatherId = 500,
                    wmoCode = 61,
                    tempMinCelsius = 11.0,
                    tempMaxCelsius = 17.0,
                    precipProbabilityMax = 70,
                    sunriseSec = day1Sunrise,
                    sunsetSec = day1Sunset
                ),
                DailyForecastPoint(
                    timestampSec = noonSec + 2L * 86_400L,
                    weatherId = 800,
                    wmoCode = 0,
                    tempMinCelsius = 10.0,
                    tempMaxCelsius = 20.0,
                    precipProbabilityMax = 10,
                    sunriseSec = day2Sunrise,
                    sunsetSec = day2Sunset
                )
            )
        )

        val at30h = interpolateWeatherAtOffsetHours(base, 30f, nowMillis)
        assertEquals(day1Sunrise, at30h.sunriseTimestampSec)
        assertEquals(day1Sunset, at30h.sunsetTimestampSec)
        assertEquals(500, at30h.weatherId)

        val at48h = interpolateWeatherAtOffsetHours(base, 48f, nowMillis)
        val at72hClamped = interpolateWeatherAtOffsetHours(base, 72f, nowMillis)
        assertEquals(day2Sunrise, at48h.sunriseTimestampSec)
        assertEquals(at48h.observationTimestampSec, at72hClamped.observationTimestampSec)
        assertEquals(at48h.tempCelsius, at72hClamped.tempCelsius, 0.001)

        val curve = sampleTimeScrubCurve(base, nowMillis, steps = 25)
        assertEquals(25, curve.size)
        assertEquals(0f, curve.first().offsetHours, 0.001f)
        assertEquals(48f, curve.last().offsetHours, 0.001f)
    }

    @Test
    fun `calendar pins project upcoming timed events within 48h and detect rain warnings accurately`() {
        val base = sampleSnapshot(
            hourly = listOf(
                // +3h: Dry & sunny, pop = 10%
                HourlyForecastPoint(
                    timestampSec = noonSec + 3L * 3600L,
                    tempCelsius = 24.0,
                    weatherId = 800,
                    iconCode = "01d",
                    description = "clear sky",
                    precipitationProbability = 0.10,
                    windSpeedMs = 2.0,
                    windDeg = 90,
                    humidityPercent = 45
                ),
                // +6h: Cloudy but pop = 40% (exact threshold -> rain likely!)
                HourlyForecastPoint(
                    timestampSec = noonSec + 6L * 3600L,
                    tempCelsius = 19.0,
                    weatherId = 803,
                    iconCode = "04d",
                    description = "broken clouds",
                    precipitationProbability = 0.40,
                    windSpeedMs = 5.0,
                    windDeg = 120,
                    humidityPercent = 70
                ),
                // +9h: Rain weatherId = 500 even with low pop = 0.0 -> rain likely!
                HourlyForecastPoint(
                    timestampSec = noonSec + 9L * 3600L,
                    tempCelsius = 16.0,
                    weatherId = 500,
                    iconCode = "10n",
                    description = "light rain",
                    precipitationProbability = 0.0,
                    rainMm = 2.1,
                    windSpeedMs = 6.0,
                    windDeg = 160,
                    humidityPercent = 85
                ),
                // +12h: Thunderstorm 201 with 80% pop -> rain likely!
                HourlyForecastPoint(
                    timestampSec = noonSec + 12L * 3600L,
                    tempCelsius = 15.0,
                    weatherId = 201,
                    iconCode = "11n",
                    description = "thunderstorm",
                    precipitationProbability = 0.80,
                    rainMm = 12.0,
                    windSpeedMs = 11.0,
                    windDeg = 200,
                    humidityPercent = 92
                )
            )
        )

        val events = listOf(
            timedEvent(1L, "Past Sync", offsetHours = -1.5), // excluded: past
            timedEvent(2L, "All Day Holiday", offsetHours = 2.0, allDay = true), // excluded: allDay
            timedEvent(3L, "Far Future Flight", offsetHours = 50.0), // excluded: > 48h
            timedEvent(4L, "Evening Storm Commute", offsetHours = 12.0), // out-of-order input to verify sorting
            timedEvent(5L, "Afternoon Coffee", offsetHours = 3.0),
            timedEvent(6L, "6 PM Run", offsetHours = 6.0),
            timedEvent(7L, "Late Walk", offsetHours = 9.0)
        )

        val pins = buildTimeScrubCalendarPins(events, base, nowMillis, maxHours = 48f)
        assertEquals(4, pins.size)
        // Sorted chronologically by offsetHours
        assertEquals(
            listOf("Afternoon Coffee", "6 PM Run", "Late Walk", "Evening Storm Commute"),
            pins.map { it.event.title }
        )

        // +3h: sunny, 10% pop -> not rain likely
        assertEquals(3.0f, pins[0].offsetHours, 0.01f)
        assertEquals(800, pins[0].weatherId)
        assertFalse(pins[0].isRainLikely)
        assertEquals(24.0, pins[0].tempCelsius ?: 0.0, 0.1)

        // +6h: cloudy 803, pop = 40% -> rain likely via probability threshold
        assertEquals(6.0f, pins[1].offsetHours, 0.01f)
        assertEquals(803, pins[1].weatherId)
        assertTrue(pins[1].isRainLikely)
        assertEquals(19.0, pins[1].tempCelsius ?: 0.0, 0.1)

        // +9h: rain 500, pop = 0% -> rain likely via weatherId 200..699
        assertEquals(9.0f, pins[2].offsetHours, 0.01f)
        assertEquals(500, pins[2].weatherId)
        assertTrue(pins[2].isRainLikely)

        // +12h: storm 201, pop = 80% -> rain likely
        assertEquals(12.0f, pins[3].offsetHours, 0.01f)
        assertEquals(201, pins[3].weatherId)
        assertTrue(pins[3].isRainLikely)

        // Direct boundary assertions for isTimeScrubRainLikely
        assertFalse(isTimeScrubRainLikely(weatherId = 802, precipitationProbability = 0.39))
        assertTrue(isTimeScrubRainLikely(weatherId = 802, precipitationProbability = 0.40))
        assertTrue(isTimeScrubRainLikely(weatherId = 601, precipitationProbability = 0.0))
        assertFalse(isTimeScrubRainLikely(weatherId = 741, precipitationProbability = 0.25))
    }

    @Test
    fun `target time and calendar pin pill formatting localize cleanly for EN and PT-BR`() {
        val enUs = Locale.US
        val ptBr = Locale("pt", "BR")

        assertEquals("Now", formatTimeScrubTargetLabel(0f, nowMillis, 0, true, enUs))
        assertEquals("Agora", formatTimeScrubTargetLabel(0f, nowMillis, 0, true, ptBr))

        val plus6En = formatTimeScrubTargetLabel(6f, nowMillis, 0, true, enUs)
        assertTrue("Expected '+6h · Today 18:00', got '$plus6En'", plus6En.contains("+6h") && plus6En.contains("Today") && plus6En.contains("18:00"))

        val plus24Pt = formatTimeScrubTargetLabel(24f, nowMillis, 0, true, ptBr)
        assertTrue("Expected '+24h · Amanhã 12:00', got '$plus24Pt'", plus24Pt.contains("+24h") && plus24Pt.contains("Amanhã") && plus24Pt.contains("12:00"))

        val rainPin = buildTimeScrubCalendarPins(
            events = listOf(timedEvent(10L, "Run", offsetHours = 6.0)),
            weather = sampleSnapshot(
                hourly = listOf(
                    HourlyForecastPoint(
                        timestampSec = noonSec + 6L * 3600L,
                        tempCelsius = 18.0,
                        weatherId = 501,
                        iconCode = "10d",
                        description = "rain",
                        precipitationProbability = 0.70
                    )
                )
            ),
            nowMillis = nowMillis
        ).first()

        val pillEn12 = formatCalendarPinWeatherPill(rainPin, 0, use24HourClock = false, locale = enUs)
        assertTrue("Got '$pillEn12'", pillEn12.contains("6 PM") && pillEn12.contains("Run") && pillEn12.contains("70% rain"))

        val pillPt24 = formatCalendarPinWeatherPill(rainPin, 0, use24HourClock = true, locale = ptBr)
        assertTrue("Got '$pillPt24'", pillPt24.contains("18:00") && pillPt24.contains("Run") && pillPt24.contains("70% chuva"))
    }
}
