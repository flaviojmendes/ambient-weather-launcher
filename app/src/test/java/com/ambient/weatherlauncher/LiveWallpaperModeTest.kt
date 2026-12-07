package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.AppExperienceMode
import com.ambient.weatherlauncher.data.model.LiveWallpaperOverlayMode
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.resolveEffectiveWallpaperCompanionMode
import com.ambient.weatherlauncher.data.model.shouldShowLiveWallpaperOverlay
import com.ambient.weatherlauncher.service.shouldRefreshWeatherInBackground
import com.ambient.weatherlauncher.ui.canvas.computeParallaxCropBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveWallpaperModeTest {

    @Test
    fun resolveEffectiveWallpaperCompanionModeRoutesPhonesToStudioAndTabletsToLauncher() {
        // Phone using Pixel Launcher -> Live Wallpaper Studio
        assertTrue(
            resolveEffectiveWallpaperCompanionMode(
                mode = AppExperienceMode.AUTO,
                smallestWidthDp = 412,
                isDefaultHomeLauncher = false,
                launchedFromHomeIntent = false,
                launchedFromWallpaperSettings = false
            )
        )

        // Tablet -> Full Launcher
        assertFalse(
            resolveEffectiveWallpaperCompanionMode(
                mode = AppExperienceMode.AUTO,
                smallestWidthDp = 800,
                isDefaultHomeLauncher = false,
                launchedFromHomeIntent = false,
                launchedFromWallpaperSettings = false
            )
        )

        // System HOME intent or default launcher always keeps Launcher mode (unless Wallpaper Settings alias)
        assertFalse(
            resolveEffectiveWallpaperCompanionMode(
                mode = AppExperienceMode.LIVE_WALLPAPER_COMPANION,
                smallestWidthDp = 412,
                isDefaultHomeLauncher = false,
                launchedFromHomeIntent = true,
                launchedFromWallpaperSettings = false
            )
        )
        assertFalse(
            resolveEffectiveWallpaperCompanionMode(
                mode = AppExperienceMode.LIVE_WALLPAPER_COMPANION,
                smallestWidthDp = 412,
                isDefaultHomeLauncher = true,
                launchedFromHomeIntent = false,
                launchedFromWallpaperSettings = false
            )
        )

        // Wallpaper Settings activity-alias always opens Studio even on a tablet
        assertTrue(
            resolveEffectiveWallpaperCompanionMode(
                mode = AppExperienceMode.LAUNCHER,
                smallestWidthDp = 800,
                isDefaultHomeLauncher = true,
                launchedFromHomeIntent = false,
                launchedFromWallpaperSettings = true
            )
        )

        // Explicit mode overrides on non-HOME launch
        assertFalse(
            resolveEffectiveWallpaperCompanionMode(
                mode = AppExperienceMode.LAUNCHER,
                smallestWidthDp = 412,
                isDefaultHomeLauncher = false,
                launchedFromHomeIntent = false,
                launchedFromWallpaperSettings = false
            )
        )
        assertTrue(
            resolveEffectiveWallpaperCompanionMode(
                mode = AppExperienceMode.LIVE_WALLPAPER_COMPANION,
                smallestWidthDp = 800,
                isDefaultHomeLauncher = false,
                launchedFromHomeIntent = false,
                launchedFromWallpaperSettings = false
            )
        )
    }

    @Test
    fun computeParallaxCropBoundsPansAndZoomsWithinSourceBounds() {
        val leftPage = computeParallaxCropBounds(
            srcW = 1536,
            srcH = 1024,
            dstW = 1080,
            dstH = 2400,
            parallaxOffsetX = 0f,
            zoomProgress = 0f
        )
        val centerPage = computeParallaxCropBounds(
            srcW = 1536,
            srcH = 1024,
            dstW = 1080,
            dstH = 2400,
            parallaxOffsetX = 0.5f,
            zoomProgress = 0f
        )
        val rightPage = computeParallaxCropBounds(
            srcW = 1536,
            srcH = 1024,
            dstW = 1080,
            dstH = 2400,
            parallaxOffsetX = 1f,
            zoomProgress = 0f
        )
        val zoomedCenter = computeParallaxCropBounds(
            srcW = 1536,
            srcH = 1024,
            dstW = 1080,
            dstH = 2400,
            parallaxOffsetX = 0.5f,
            zoomProgress = 1f
        )

        assertTrue(leftPage.left in 0 until leftPage.right)
        assertTrue(rightPage.right <= 1536)
        assertTrue(leftPage.left < centerPage.left)
        assertTrue(centerPage.left < rightPage.left)
        assertTrue((zoomedCenter.right - zoomedCenter.left) < (centerPage.right - centerPage.left))
        assertTrue((zoomedCenter.bottom - zoomedCenter.top) < (centerPage.bottom - centerPage.top))

        // Tall portrait source stays safely in bounds too
        val tallZoomed = computeParallaxCropBounds(
            srcW = 1024,
            srcH = 1792,
            dstW = 1080,
            dstH = 2400,
            parallaxOffsetX = 0.8f,
            zoomProgress = 0.5f
        )
        assertTrue(tallZoomed.left >= 0 && tallZoomed.right <= 1024)
        assertTrue(tallZoomed.top >= 0 && tallZoomed.bottom <= 1792)
        assertTrue(tallZoomed.right > tallZoomed.left && tallZoomed.bottom > tallZoomed.top)
    }

    @Test
    fun shouldRefreshWeatherInBackgroundRespectsIntervalAndRetryCooldown() {
        val baseNow = 10_000_000L
        assertTrue(shouldRefreshWeatherInBackground(weather = null, nowMillis = baseNow, lastAttemptMillis = 0L))
        assertFalse(shouldRefreshWeatherInBackground(weather = null, nowMillis = baseNow, lastAttemptMillis = baseNow - 30_000L))

        val freshWeather = sampleSnapshot(fetchedAtMillis = baseNow - 5L * 60_000L)
        assertFalse(shouldRefreshWeatherInBackground(weather = freshWeather, nowMillis = baseNow, lastAttemptMillis = 0L))

        val staleWeather = sampleSnapshot(fetchedAtMillis = baseNow - 25L * 60_000L)
        assertTrue(shouldRefreshWeatherInBackground(weather = staleWeather, nowMillis = baseNow, lastAttemptMillis = 0L))
        assertFalse(shouldRefreshWeatherInBackground(weather = staleWeather, nowMillis = baseNow, lastAttemptMillis = baseNow - 60_000L))
        assertTrue(shouldRefreshWeatherInBackground(weather = staleWeather, nowMillis = baseNow, lastAttemptMillis = baseNow - 4L * 60_000L))
    }

    @Test
    fun shouldShowLiveWallpaperOverlayFollowsOverlayModeAndKeyguard() {
        assertFalse(shouldShowLiveWallpaperOverlay(LiveWallpaperOverlayMode.OFF, isKeyguardLocked = true))
        assertFalse(shouldShowLiveWallpaperOverlay(LiveWallpaperOverlayMode.OFF, isKeyguardLocked = false))

        assertTrue(shouldShowLiveWallpaperOverlay(LiveWallpaperOverlayMode.LOCK_SCREEN_ONLY, isKeyguardLocked = true))
        assertFalse(shouldShowLiveWallpaperOverlay(LiveWallpaperOverlayMode.LOCK_SCREEN_ONLY, isKeyguardLocked = false))

        assertTrue(shouldShowLiveWallpaperOverlay(LiveWallpaperOverlayMode.ALWAYS, isKeyguardLocked = true))
        assertTrue(shouldShowLiveWallpaperOverlay(LiveWallpaperOverlayMode.ALWAYS, isKeyguardLocked = false))
    }

    private fun sampleSnapshot(fetchedAtMillis: Long): WeatherSnapshot = WeatherSnapshot(
        cityName = "London",
        countryCode = "GB",
        latitude = 51.5,
        longitude = -0.12,
        weatherId = 500,
        weatherMain = "Rain",
        weatherDescription = "light rain",
        iconCode = "10d",
        tempCelsius = 14.0,
        feelsLikeCelsius = 13.0,
        tempMinCelsius = 11.0,
        tempMaxCelsius = 16.0,
        humidityPercent = 82,
        windSpeedMs = 4.2,
        windDeg = 210,
        cloudCoveragePercent = 75,
        observationTimestampSec = fetchedAtMillis / 1000L,
        sunriseTimestampSec = (fetchedAtMillis / 1000L) - 10_000L,
        sunsetTimestampSec = (fetchedAtMillis / 1000L) + 15_000L,
        timezoneOffsetSec = 0,
        hourlyForecast = emptyList(),
        fetchedAtMillis = fetchedAtMillis
    )
}
