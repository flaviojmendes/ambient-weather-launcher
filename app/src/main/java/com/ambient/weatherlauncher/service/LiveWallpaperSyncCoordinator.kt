package com.ambient.weatherlauncher.service

import com.ambient.weatherlauncher.data.model.AiSceneCachePolicy
import com.ambient.weatherlauncher.data.model.AiScenePromptBuilder
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.computeSeasonForLocation
import com.ambient.weatherlauncher.data.repository.AiBackdropResult
import com.ambient.weatherlauncher.data.repository.AiBackdropRepository
import com.ambient.weatherlauncher.data.repository.PreferencesStore
import com.ambient.weatherlauncher.data.repository.WeatherRepository
import com.ambient.weatherlauncher.ui.canvas.WeatherSkyPalettes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

internal fun shouldRefreshWeatherInBackground(
    weather: WeatherSnapshot?,
    nowMillis: Long,
    lastAttemptMillis: Long,
    refreshIntervalMillis: Long = 20L * 60_000L,
    minRetryCooldownMillis: Long = 3L * 60_000L
): Boolean {
    if (lastAttemptMillis > 0L && (nowMillis - lastAttemptMillis) < minRetryCooldownMillis) {
        return false
    }
    if (weather == null) return true
    return (nowMillis - weather.fetchedAtMillis) >= refreshIntervalMillis
}

class LiveWallpaperSyncCoordinator(
    private val preferencesStore: PreferencesStore,
    private val weatherRepository: WeatherRepository,
    private val aiBackdropRepository: AiBackdropRepository
) {
    private val syncMutex = Mutex()
    private var lastWeatherAttemptMillis: Long = 0L
    private var lastAiErrorSceneKey: String? = null
    private var lastAiErrorKey: String? = null
    private var lastAiErrorAtMillis: Long = 0L

    suspend fun syncIfStale(forceWeather: Boolean = false) = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val nowMillis = System.currentTimeMillis()
            val settings = preferencesStore.settingsFlow.first()
            val cachedWeather = weatherRepository.cachedWeatherFlow.first()

            if (weatherRepository.resolveEffectiveApiKey(settings).isNotBlank() &&
                (forceWeather || shouldRefreshWeatherInBackground(cachedWeather, nowMillis, lastWeatherAttemptMillis))
            ) {
                lastWeatherAttemptMillis = nowMillis
                runCatching { weatherRepository.refreshWeather(settings) }
            }

            val latestWeather = weatherRepository.cachedWeatherFlow.first() ?: return@withLock
            if (!settings.enableAiBackdrop) return@withLock
            val effectiveOpenAiKey = aiBackdropRepository.resolveEffectiveOpenAiKey(settings)
            if (effectiveOpenAiKey.isBlank()) return@withLock

            val checkMillis = System.currentTimeMillis()
            val nowEpochSec = checkMillis / 1000L
            val phase = WeatherSkyPalettes.compute(latestWeather, nowEpochSec).phase
            val season = computeSeasonForLocation(
                epochSec = nowEpochSec,
                timezoneOffsetSec = latestWeather.timezoneOffsetSec,
                latitude = latestWeather.latitude
            )
            val targetSceneKey = AiScenePromptBuilder.buildSceneKey(
                weather = latestWeather,
                phase = phase,
                season = season,
                style = settings.aiVisualStyle
            )

            val activeBackdrop = aiBackdropRepository.cachedBackdropFlow.first()
            val activeValid = activeBackdrop != null &&
                activeBackdrop.filePath.isNotBlank() &&
                File(activeBackdrop.filePath).exists() &&
                AiSceneCachePolicy.matchesScene(
                    entry = activeBackdrop,
                    targetSceneKey = targetSceneKey,
                    latitude = latestWeather.latitude,
                    longitude = latestWeather.longitude,
                    nowMillis = checkMillis
                )
            if (activeValid) return@withLock

            val reusable = aiBackdropRepository.findAndActivateCachedBackdrop(
                weather = latestWeather,
                phase = phase,
                settings = settings,
                nowMillis = checkMillis
            )
            if (reusable != null) return@withLock

            val inAiCooldown = lastAiErrorSceneKey == targetSceneKey &&
                lastAiErrorKey == effectiveOpenAiKey &&
                (checkMillis - lastAiErrorAtMillis) < AI_ERROR_COOLDOWN_MS
            if (inAiCooldown) return@withLock

            val result = runCatching {
                aiBackdropRepository.generateBackdrop(
                    weather = latestWeather,
                    phase = phase,
                    settings = settings,
                    forceRefresh = false,
                    isManual = false
                )
            }.getOrNull()

            if (result is AiBackdropResult.Error || result is AiBackdropResult.DailyAutoLimitReached) {
                lastAiErrorSceneKey = targetSceneKey
                lastAiErrorKey = effectiveOpenAiKey
                lastAiErrorAtMillis = checkMillis
            } else if (result is AiBackdropResult.Success) {
                lastAiErrorSceneKey = null
                lastAiErrorKey = null
                lastAiErrorAtMillis = 0L
            }
        }
    }

    companion object {
        private const val AI_ERROR_COOLDOWN_MS = 30L * 60_000L
    }
}
