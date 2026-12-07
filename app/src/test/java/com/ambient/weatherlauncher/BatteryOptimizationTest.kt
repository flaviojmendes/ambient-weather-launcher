package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.repository.WEATHER_LOCATION_CACHE_MAX_AGE_MS
import com.ambient.weatherlauncher.data.repository.isCachedLocationFreshForWeather
import com.ambient.weatherlauncher.ui.canvas.computeAtmosphereFrameIntervalNanos
import com.ambient.weatherlauncher.ui.components.computeClockTickDelayMillis
import com.ambient.weatherlauncher.ui.theme.computeRaindropFrameIntervalNanos
import com.ambient.weatherlauncher.ui.theme.shouldRunTiltSensor
import com.ambient.weatherlauncher.viewmodel.computeTelemetryPollIntervalMs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryOptimizationTest {

    @Test
    fun shouldRunTiltSensor_disablesWhenNotEnabledOrPowerSaverOn() {
        assertTrue(shouldRunTiltSensor(enabled = true, isPowerSaveMode = false))
        assertFalse(shouldRunTiltSensor(enabled = false, isPowerSaveMode = false))
        assertFalse(shouldRunTiltSensor(enabled = true, isPowerSaveMode = true))
        assertFalse(shouldRunTiltSensor(enabled = false, isPowerSaveMode = true))
    }

    @Test
    fun computeRaindropFrameIntervalNanos_throttlesInNormalAndPowerSaver() {
        val normal = computeRaindropFrameIntervalNanos(isPowerSaveMode = false)
        val powerSave = computeRaindropFrameIntervalNanos(isPowerSaveMode = true)

        assertTrue("Normal raindrops should run <= 30fps (>= 33ms)", normal >= 33_000_000L)
        assertTrue("Power Saver raindrops should be slower than normal", powerSave > normal)
        assertEquals(42_000_000L, normal)
        assertEquals(84_000_000L, powerSave)
    }

    @Test
    fun computeAtmosphereFrameIntervalNanos_adaptsByWeatherAndPowerSaver() {
        val rainInterval = computeAtmosphereFrameIntervalNanos(weatherId = 501, isPowerSaveMode = false)
        val stormInterval = computeAtmosphereFrameIntervalNanos(weatherId = 202, isPowerSaveMode = false)
        val snowInterval = computeAtmosphereFrameIntervalNanos(weatherId = 601, isPowerSaveMode = false)
        val calmCloudsInterval = computeAtmosphereFrameIntervalNanos(weatherId = 803, isPowerSaveMode = false)
        val powerSaverRain = computeAtmosphereFrameIntervalNanos(weatherId = 501, isPowerSaveMode = true)

        assertEquals(33_000_000L, rainInterval)
        assertEquals(33_000_000L, stormInterval)
        assertEquals(33_000_000L, snowInterval)
        assertEquals(50_000_000L, calmCloudsInterval)
        assertEquals(66_000_000L, powerSaverRain)
        assertTrue(calmCloudsInterval > rainInterval)
        assertTrue(powerSaverRain > calmCloudsInterval)
    }

    @Test
    fun computeTelemetryPollIntervalMs_enforcesFloorAndDoublesInPowerSaver() {
        assertEquals(10_000L, computeTelemetryPollIntervalMs(baseIntervalMs = 10_000L, isPowerSaveMode = false))
        assertEquals(20_000L, computeTelemetryPollIntervalMs(baseIntervalMs = 10_000L, isPowerSaveMode = true))
        assertEquals(3_000L, computeTelemetryPollIntervalMs(baseIntervalMs = 500L, isPowerSaveMode = false))
        assertEquals(30_000L, computeTelemetryPollIntervalMs(baseIntervalMs = 20_000L, isPowerSaveMode = true))
    }

    @Test
    fun isCachedLocationFreshForWeather_acceptsFreshAndRejectsStaleOrInaccurate() {
        assertTrue(isCachedLocationFreshForWeather(ageMs = 0L, accuracyMeters = 25f))
        assertTrue(isCachedLocationFreshForWeather(ageMs = 5L * 60L * 1000L, accuracyMeters = 800f))
        assertTrue(isCachedLocationFreshForWeather(ageMs = WEATHER_LOCATION_CACHE_MAX_AGE_MS, accuracyMeters = 1_500f))
        assertTrue(isCachedLocationFreshForWeather(ageMs = 60_000L, accuracyMeters = null))

        assertFalse(isCachedLocationFreshForWeather(ageMs = -1L, accuracyMeters = 20f))
        assertFalse(isCachedLocationFreshForWeather(ageMs = WEATHER_LOCATION_CACHE_MAX_AGE_MS + 1L, accuracyMeters = 20f))
        assertFalse(isCachedLocationFreshForWeather(ageMs = 60_000L, accuracyMeters = 2_500f))
    }

    @Test
    fun computeClockTickDelayMillis_alignsToMinuteOrSecondBoundaries() {
        // 12.345s into a minute -> 47.655s remaining until next minute
        val nowMs = 60_000L * 100L + 12_345L
        assertEquals(47_655L, computeClockTickDelayMillis(nowMillis = nowMs, needsSeconds = false))
        assertEquals(655L, computeClockTickDelayMillis(nowMillis = nowMs, needsSeconds = true))

        // Exact minute boundary -> full minute or full second
        val exactMinute = 60_000L * 200L
        assertEquals(60_000L, computeClockTickDelayMillis(nowMillis = exactMinute, needsSeconds = false))
        assertEquals(1_000L, computeClockTickDelayMillis(nowMillis = exactMinute, needsSeconds = true))

        // Near boundary -> respects safety floor so timer never busy-spins
        val nearMinuteEnd = 60_000L * 200L + 59_950L
        assertEquals(250L, computeClockTickDelayMillis(nowMillis = nearMinuteEnd, needsSeconds = false))
        assertEquals(100L, computeClockTickDelayMillis(nowMillis = nearMinuteEnd, needsSeconds = true))
    }
}
