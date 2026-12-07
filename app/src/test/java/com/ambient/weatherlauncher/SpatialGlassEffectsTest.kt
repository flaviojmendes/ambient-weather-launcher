package com.ambient.weatherlauncher

import android.hardware.SensorManager
import android.view.Surface
import com.ambient.weatherlauncher.ui.theme.DeviceTiltState
import com.ambient.weatherlauncher.ui.theme.computeBaselineRelativeTilt
import com.ambient.weatherlauncher.ui.theme.computeRainIntensity
import com.ambient.weatherlauncher.ui.theme.extractAdaptiveBackdropPalette
import com.ambient.weatherlauncher.ui.theme.isRainWeatherCondition
import com.ambient.weatherlauncher.ui.theme.lowPassTiltFilter
import com.ambient.weatherlauncher.ui.theme.remapAccelerometerToDisplay
import com.ambient.weatherlauncher.ui.theme.resolveDisplayRemapAxes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class SpatialGlassEffectsTest {

    @Test
    fun lowPassTiltFilterSmoothlyConvergesAndClampsInputs() {
        val initial = DeviceTiltState(0f, 0f)
        val step1 = lowPassTiltFilter(initial, rawX = 1f, rawY = -1f, alpha = 0.2f)
        assertEquals(0.2f, step1.tiltX, 0.0001f)
        assertEquals(-0.2f, step1.tiltY, 0.0001f)

        // Out-of-bounds raw inputs must clamp to [-1f, 1f]
        val clamped = lowPassTiltFilter(initial, rawX = 5.5f, rawY = -9.2f, alpha = 1f)
        assertEquals(1f, clamped.tiltX, 0.0001f)
        assertEquals(-1f, clamped.tiltY, 0.0001f)

        // Non-finite inputs must be safely ignored without producing NaN
        val safeNan = lowPassTiltFilter(step1, rawX = Float.NaN, rawY = Float.POSITIVE_INFINITY, alpha = 0.5f)
        assertEquals(step1.tiltX, safeNan.tiltX, 0.0001f)
        assertEquals(step1.tiltY, safeNan.tiltY, 0.0001f)
    }

    @Test
    fun lowPassTiltFilterSuppressesMicroJitterWithinDeadzone() {
        val resting = DeviceTiltState(0f, 0f)
        val jitterAtZero = lowPassTiltFilter(resting, rawX = 0.003f, rawY = -0.004f, alpha = 0.14f)
        assertEquals(0f, jitterAtZero.tiltX, 0.0001f)
        assertEquals(0f, jitterAtZero.tiltY, 0.0001f)

        val steady = DeviceTiltState(0.45f, -0.30f)
        val microNoise = lowPassTiltFilter(steady, rawX = 0.453f, rawY = -0.302f, alpha = 0.14f)
        assertEquals(0.45f, microNoise.tiltX, 0.0001f)
        assertEquals(-0.30f, microNoise.tiltY, 0.0001f)
    }

    @Test
    fun isRainWeatherConditionMatchesOpenWeatherMapRainRange() {
        // Thunderstorms, drizzle, and rain (200..599)
        assertTrue(isRainWeatherCondition(200))
        assertTrue(isRainWeatherCondition(232))
        assertTrue(isRainWeatherCondition(300))
        assertTrue(isRainWeatherCondition(321))
        assertTrue(isRainWeatherCondition(500))
        assertTrue(isRainWeatherCondition(504))
        assertTrue(isRainWeatherCondition(531))
        assertTrue(isRainWeatherCondition(599))

        // Non-rain conditions (below 200, snow 600..699, atmosphere 700..799, clear/clouds 800+)
        assertFalse(isRainWeatherCondition(199))
        assertFalse(isRainWeatherCondition(600))
        assertFalse(isRainWeatherCondition(601))
        assertFalse(isRainWeatherCondition(701))
        assertFalse(isRainWeatherCondition(800))
        assertFalse(isRainWeatherCondition(804))
    }

    @Test
    fun computeRainIntensityScalesWithConditionAndRainfallRate() {
        assertEquals(0f, computeRainIntensity(weatherId = 800, rain1hMm = 0.0), 0.0001f)
        assertEquals(0f, computeRainIntensity(weatherId = 601, rain1hMm = 3.0), 0.0001f)

        val lightDrizzle = computeRainIntensity(weatherId = 300, rain1hMm = 0.0)
        val lightRain = computeRainIntensity(weatherId = 500, rain1hMm = 0.0)
        val lightRainWet = computeRainIntensity(weatherId = 500, rain1hMm = 4.0)
        val heavyRain = computeRainIntensity(weatherId = 502, rain1hMm = 0.0)
        val severeStorm = computeRainIntensity(weatherId = 202, rain1hMm = 12.0)

        assertTrue(lightDrizzle > 0f)
        assertTrue(lightRain > lightDrizzle)
        assertTrue(lightRainWet > lightRain)
        assertTrue(heavyRain > lightRain)
        assertTrue(severeStorm >= heavyRain)
        assertTrue(severeStorm <= 1f)

        // Handles NaN / negative rainfall safely
        val nanRain = computeRainIntensity(weatherId = 501, rain1hMm = Double.NaN)
        val negRain = computeRainIntensity(weatherId = 501, rain1hMm = -5.0)
        assertEquals(nanRain, negRain, 0.0001f)
        assertTrue(nanRain in 0.1f..1f)
    }

    @Test
    fun extractAdaptiveBackdropPaletteHandlesEmptyAndTransparentBuffers() {
        val emptyPalette = extractAdaptiveBackdropPalette(IntArray(0))
        assertEquals(0xFF, (emptyPalette.primaryAccentArgb ushr 24) and 0xFF)
        assertEquals(0xFF, (emptyPalette.secondaryAccentArgb ushr 24) and 0xFF)
        assertEquals(0xFF, (emptyPalette.deepTintArgb ushr 24) and 0xFF)

        val transparentPixels = IntArray(16) { 0x00FF0000 }
        val transparentPalette = extractAdaptiveBackdropPalette(transparentPixels)
        assertEquals(emptyPalette, transparentPalette)
    }

    @Test
    fun extractAdaptiveBackdropPaletteExtractsDominantAndContrastingAccentsWithDarkTint() {
        // 70% vibrant sunset orange-amber, 30% vivid cobalt blue
        val pixels = IntArray(100) { idx ->
            if (idx < 70) 0xFFE86A24.toInt() else 0xFF1F6EE5.toInt()
        }
        val palette = extractAdaptiveBackdropPalette(pixels)

        // Primary accent should be warm (red channel clearly dominates blue)
        val primR = (palette.primaryAccentArgb ushr 16) and 0xFF
        val primB = palette.primaryAccentArgb and 0xFF
        assertTrue("Expected warm primary accent, got r=$primR b=$primB", primR > primB + 40)

        // Secondary accent should pick up the contrasting cool blue cluster (blue dominates red)
        val secR = (palette.secondaryAccentArgb ushr 16) and 0xFF
        val secB = palette.secondaryAccentArgb and 0xFF
        assertTrue("Expected cool secondary accent, got r=$secR b=$secB", secB > secR + 40)

        // Deep tint must be dark enough for legible frosted glass cards
        val tintR = (palette.deepTintArgb ushr 16) and 0xFF
        val tintG = (palette.deepTintArgb ushr 8) and 0xFF
        val tintB = palette.deepTintArgb and 0xFF
        val maxTintChannel = maxOf(tintR, tintG, tintB)
        assertTrue("Expected dark glass tint, got maxChannel=$maxTintChannel", maxTintChannel < 85)
        assertEquals(0xFF, (palette.deepTintArgb ushr 24) and 0xFF)
        assertNotEquals(palette.primaryAccentArgb, palette.secondaryAccentArgb)
    }

    @Test
    fun extractAdaptiveBackdropPaletteHandlesMonochromeGracefully() {
        val grayPixels = IntArray(64) { 0xFF555555.toInt() }
        val palette = extractAdaptiveBackdropPalette(grayPixels)

        assertEquals(0xFF, (palette.primaryAccentArgb ushr 24) and 0xFF)
        assertEquals(0xFF, (palette.secondaryAccentArgb ushr 24) and 0xFF)
        assertEquals(0xFF, (palette.deepTintArgb ushr 24) and 0xFF)
        val tintMax = maxOf(
            (palette.deepTintArgb ushr 16) and 0xFF,
            (palette.deepTintArgb ushr 8) and 0xFF,
            palette.deepTintArgb and 0xFF
        )
        assertTrue("Monochrome deep tint should remain dark", tintMax < 70)
    }

    @Test
    fun resolveDisplayRemapAxesMatchesAllFourRotations() {
        assertEquals(SensorManager.AXIS_X to SensorManager.AXIS_Y, resolveDisplayRemapAxes(Surface.ROTATION_0))
        assertEquals(SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X, resolveDisplayRemapAxes(Surface.ROTATION_90))
        assertEquals(SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y, resolveDisplayRemapAxes(Surface.ROTATION_180))
        assertEquals(SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X, resolveDisplayRemapAxes(Surface.ROTATION_270))
    }

    @Test
    fun remapAccelerometerToDisplayRotatesGravityIntoScreenFrame() {
        assertEquals(0.4f to -0.2f, remapAccelerometerToDisplay(0.4f, -0.2f, Surface.ROTATION_0))
        assertEquals(0.2f to 0.4f, remapAccelerometerToDisplay(0.4f, -0.2f, Surface.ROTATION_90))
        assertEquals(-0.4f to 0.2f, remapAccelerometerToDisplay(0.4f, -0.2f, Surface.ROTATION_180))
        assertEquals(-0.2f to -0.4f, remapAccelerometerToDisplay(0.4f, -0.2f, Surface.ROTATION_270))
    }

    @Test
    fun computeBaselineRelativeTiltCentersAngledStandAndWrapsAcrossPi() {
        val fullRad = 0.5f
        // Resting at 1.1 rad (e.g. tablet in a folio stand) -> zero tilt at baseline
        assertEquals(0f, computeBaselineRelativeTilt(angleRad = 1.1f, baselineRad = 1.1f, fullTiltRad = fullRad), 0.0001f)
        // Slight +0.25 rad tilt from stand baseline -> +0.5 normalized tilt
        assertEquals(0.5f, computeBaselineRelativeTilt(angleRad = 1.35f, baselineRad = 1.1f, fullTiltRad = fullRad), 0.0001f)
        // Wrap-around across +PI / -PI boundary stays smooth instead of jumping 2*PI
        val nearPlusPi = (PI - 0.1).toFloat()
        val nearMinusPi = (-PI + 0.1).toFloat()
        assertEquals(0.4f, computeBaselineRelativeTilt(angleRad = nearMinusPi, baselineRad = nearPlusPi, fullTiltRad = fullRad), 0.01f)
    }

    @Test
    fun resolveSystemBarImmersivePolicyKeepsSystemStatusBarWhenCustomBarDisabled() {
        val studio = resolveSystemBarImmersivePolicy(showStudioMode = true, hasCustomStatusBarWidget = false)
        assertFalse(studio.hideStatusBar)
        assertFalse(studio.hideNavigationBar)

        val launcherNoCustomBar = resolveSystemBarImmersivePolicy(showStudioMode = false, hasCustomStatusBarWidget = false)
        assertFalse("System status bar should stay visible when custom bar is off", launcherNoCustomBar.hideStatusBar)
        assertTrue(launcherNoCustomBar.hideNavigationBar)

        val launcherWithCustomBar = resolveSystemBarImmersivePolicy(showStudioMode = false, hasCustomStatusBarWidget = true)
        assertTrue("System status bar should hide when custom status bar replaces it", launcherWithCustomBar.hideStatusBar)
        assertTrue(launcherWithCustomBar.hideNavigationBar)
    }
}
