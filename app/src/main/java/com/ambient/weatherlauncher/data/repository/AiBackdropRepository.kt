package com.ambient.weatherlauncher.data.repository

import android.content.Context
import android.util.Base64
import com.ambient.weatherlauncher.BuildConfig
import com.ambient.weatherlauncher.data.api.OpenAiHttpException
import com.ambient.weatherlauncher.data.api.OpenAiImageService
import com.ambient.weatherlauncher.data.model.AiBackdropMetadata
import com.ambient.weatherlauncher.data.model.AiDailyGenerationUsage
import com.ambient.weatherlauncher.data.model.AiDailyQuotaPolicy
import com.ambient.weatherlauncher.data.model.AiSceneCachePolicy
import com.ambient.weatherlauncher.data.model.AiScenePromptBuilder
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.computeSeasonForLocation
import com.ambient.weatherlauncher.ui.canvas.SkyPhase
import com.ambient.weatherlauncher.ui.theme.appStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

sealed interface AiBackdropResult {
    data class Success(val metadata: AiBackdropMetadata) : AiBackdropResult
    data object MissingApiKey : AiBackdropResult
    data class DailyAutoLimitReached(val usedCount: Int, val limit: Int) : AiBackdropResult
    data class Error(val message: String) : AiBackdropResult
}

class AiBackdropRepository(
    context: Context,
    private val openAiImageService: OpenAiImageService,
    private val localPlaceGroundingService: LocalPlaceGroundingService,
    private val preferencesStore: PreferencesStore
) {
    private val backdropDir = File(context.applicationContext.filesDir, "ai_backdrops")
    private val cacheMutex = Mutex()

    val cachedBackdropFlow: Flow<AiBackdropMetadata?> = preferencesStore.cachedAiBackdropFlow
    val dailyUsageFlow: Flow<AiDailyGenerationUsage> = preferencesStore.aiDailyUsageFlow

    fun resolveEffectiveOpenAiKey(settings: LauncherSettings): String {
        return settings.customOpenAiApiKey.trim().ifBlank {
            BuildConfig.OPENAI_API_KEY.trim()
        }
    }

    /**
     * Looks up a matching scene in the 15-day multi-scene cache and promotes it to active if found.
     * Prunes any expired (>15d) or missing-file cache entries along the way.
     */
    suspend fun findAndActivateCachedBackdrop(
        weather: WeatherSnapshot,
        phase: SkyPhase,
        settings: LauncherSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): AiBackdropMetadata? = cacheMutex.withLock {
        val season = computeSeasonForLocation(
            epochSec = nowMillis / 1000L,
            timezoneOffsetSec = weather.timezoneOffsetSec,
            latitude = weather.latitude
        )
        val targetSceneKey = AiScenePromptBuilder.buildSceneKey(
            weather = weather,
            phase = phase,
            season = season,
            style = settings.aiVisualStyle
        )

        val currentActive = preferencesStore.cachedAiBackdropFlow.first()
        val rawArchive = preferencesStore.cachedAiBackdropArchiveFlow.first()
        val combinedRaw = if (currentActive != null && rawArchive.none { it.filePath == currentActive.filePath }) {
            listOf(currentActive) + rawArchive
        } else {
            rawArchive
        }

        val pruned = AiSceneCachePolicy.pruneExpired(
            entries = combinedRaw,
            nowMillis = nowMillis,
            fileExists = { path -> File(path).exists() }
        )

        if (pruned.evictedFilePaths.isNotEmpty()) {
            deleteFilesQuietly(pruned.evictedFilePaths)
        }

        val match = AiSceneCachePolicy.findReusableScene(
            entries = pruned.retained,
            targetSceneKey = targetSceneKey,
            latitude = weather.latitude,
            longitude = weather.longitude,
            nowMillis = nowMillis,
            fileExists = { path -> File(path).exists() }
        )

        if (match != null) {
            val activated = match.copy(lastUsedAtMillis = nowMillis)
            val updatedArchive = listOf(activated) + pruned.retained.filterNot { it.filePath == match.filePath }
            preferencesStore.saveAiBackdropCacheState(
                active = activated,
                archive = updatedArchive
            )
            return@withLock activated
        }

        val activeExpired = currentActive != null &&
            pruned.retained.none { it.filePath == currentActive.filePath }
        if (activeExpired || pruned.evictedFilePaths.isNotEmpty() || pruned.retained.size != rawArchive.size) {
            preferencesStore.saveAiBackdropCacheState(
                active = if (activeExpired) null else currentActive,
                archive = pruned.retained
            )
        }
        null
    }

    suspend fun generateBackdrop(
        weather: WeatherSnapshot,
        phase: SkyPhase,
        settings: LauncherSettings,
        forceRefresh: Boolean = false,
        isManual: Boolean = false
    ): AiBackdropResult {
        val apiKey = resolveEffectiveOpenAiKey(settings)
        if (apiKey.isBlank()) {
            return AiBackdropResult.MissingApiKey
        }

        val nowMillis = System.currentTimeMillis()
        if (!forceRefresh) {
            findAndActivateCachedBackdrop(
                weather = weather,
                phase = phase,
                settings = settings,
                nowMillis = nowMillis
            )?.let { reusable ->
                return AiBackdropResult.Success(reusable)
            }
        }

        val todayDateKey = AiDailyQuotaPolicy.localDateKey(nowMillis)
        val currentDailyUsage = AiDailyQuotaPolicy.normalizedForDate(
            usage = preferencesStore.aiDailyUsageFlow.first(),
            todayDateKey = todayDateKey
        )
        if (!AiDailyQuotaPolicy.canGenerate(
                usage = currentDailyUsage,
                isManualRequest = isManual,
                todayDateKey = todayDateKey
            )
        ) {
            return AiBackdropResult.DailyAutoLimitReached(
                usedCount = currentDailyUsage.count,
                limit = AiDailyQuotaPolicy.DEFAULT_DAILY_AUTO_LIMIT
            )
        }

        val nowEpochSec = nowMillis / 1000L
        val season = computeSeasonForLocation(
            epochSec = nowEpochSec,
            timezoneOffsetSec = weather.timezoneOffsetSec,
            latitude = weather.latitude
        )
        val sceneKey = AiScenePromptBuilder.buildSceneKey(
            weather = weather,
            phase = phase,
            season = season,
            style = settings.aiVisualStyle
        )
        val contextSummary = AiScenePromptBuilder.buildContextSummaryPtBr(
            weather = weather,
            phase = phase,
            season = season
        )

        val rawGrounding = runCatching {
            localPlaceGroundingService.resolvePlaceGrounding(
                weather = weather,
                openAiApiKey = apiKey,
                forceRefresh = false
            )
        }.getOrNull()

        val recentScenesForRotation = cacheMutex.withLock {
            val active = preferencesStore.cachedAiBackdropFlow.first()
            val archive = preferencesStore.cachedAiBackdropArchiveFlow.first()
            if (active != null && archive.none { it.filePath == active.filePath }) {
                listOf(active) + archive
            } else {
                archive
            }
        }
        val lastActiveScene = recentScenesForRotation.firstOrNull()
        val lastActiveRef = lastActiveScene?.referenceImageUsed
        val lastActivePhotoTitle = lastActiveScene?.referencePhotoTitleUsed

        val chosenReference = rawGrounding?.let { g ->
            val pool = withContext(Dispatchers.IO) {
                g.effectivePool { path -> File(path).exists() }
            }
            AiSceneCachePolicy.selectNextLandmarkReference(
                pool = pool,
                recentScenes = recentScenesForRotation,
                avoidImagePath = lastActiveRef,
                avoidPhotoTitle = lastActivePhotoTitle
            )
        }
        val grounding = if (rawGrounding != null && chosenReference != null) {
            rawGrounding.withSelectedReference(chosenReference)
        } else {
            rawGrounding
        }

        // On explicit user regeneration (forceRefresh), avoid re-editing the exact same reference landmark
        // if no distinct alternative landmark was available; fall back to a fresh descriptive text-to-image scene.
        val isRepeatedReferenceOnForce = forceRefresh &&
            grounding?.referencePhotoTitle != null &&
            grounding.referencePhotoTitle == lastActivePhotoTitle

        val referenceBytes = if (isRepeatedReferenceOnForce) {
            null
        } else {
            grounding?.referenceImagePath
                ?.takeIf { it.isNotBlank() }
                ?.let { path ->
                    withContext(Dispatchers.IO) {
                        runCatching { File(path).takeIf { it.exists() }?.readBytes() }.getOrNull()
                    }
                }
        }

        val initialPrompt = AiScenePromptBuilder.buildPrompt(
            weather = weather,
            phase = phase,
            season = season,
            style = settings.aiVisualStyle,
            placeGrounding = if (referenceBytes != null) grounding else grounding?.copy(referenceImagePath = null),
            forceVarietyCue = forceRefresh
        )

        val strings = appStrings()
        return try {
            var usedPrompt = initialPrompt
            var usedRef = false
            val imageItem = if (referenceBytes != null && referenceBytes.isNotEmpty()) {
                val mime = if (grounding?.referenceImagePath?.endsWith(".png", ignoreCase = true) == true) {
                    "image/png"
                } else {
                    "image/jpeg"
                }
                try {
                    usedRef = true
                    openAiImageService.editImageWithReference(
                        apiKey = apiKey,
                        prompt = initialPrompt,
                        referenceBytes = referenceBytes,
                        mimeType = mime
                    )
                } catch (http: OpenAiHttpException) {
                    if (http.statusCode == 401 || http.statusCode == 429) {
                        throw http
                    }
                    // Gracefully fall back to text-to-image enriched with architectural grounding
                    usedRef = false
                    usedPrompt = AiScenePromptBuilder.buildPrompt(
                        weather = weather,
                        phase = phase,
                        season = season,
                        style = settings.aiVisualStyle,
                        placeGrounding = grounding?.copy(referenceImagePath = null)
                    )
                    openAiImageService.generateImage(apiKey = apiKey, prompt = usedPrompt)
                }
            } else {
                openAiImageService.generateImage(apiKey = apiKey, prompt = initialPrompt)
            }

            val bytes = when {
                !imageItem.b64Json.isNullOrBlank() -> Base64.decode(imageItem.b64Json, Base64.DEFAULT)
                !imageItem.url.isNullOrBlank() -> openAiImageService.downloadBytes(imageItem.url)
                else -> return AiBackdropResult.Error(strings.openAiNoImageDataError)
            }

            if (bytes.isEmpty()) {
                return AiBackdropResult.Error(strings.openAiEmptyImageError)
            }

            val generatedMillis = System.currentTimeMillis()
            val savedFile = writeBackdropFile(bytes, sceneKey, generatedMillis)
            val metadata = AiBackdropMetadata(
                sceneKey = sceneKey,
                promptUsed = usedPrompt,
                contextSummaryPtBr = contextSummary,
                filePath = savedFile.absolutePath,
                generatedAtMillis = generatedMillis,
                placeLabelUsed = grounding?.placeDisplayName,
                usedReferencePhoto = usedRef,
                lastUsedAtMillis = generatedMillis,
                latitude = weather.latitude,
                longitude = weather.longitude,
                referenceImageUsed = if (usedRef) grounding?.referenceImagePath else null,
                referencePhotoTitleUsed = if (usedRef) grounding?.referencePhotoTitle else null
            )

            cacheMutex.withLock {
                val currentArchive = preferencesStore.cachedAiBackdropArchiveFlow.first()
                val merged = AiSceneCachePolicy.mergeAndPruneCache(
                    entries = currentArchive,
                    incoming = metadata,
                    nowMillis = generatedMillis,
                    fileExists = { path -> File(path).exists() }
                )
                preferencesStore.saveAiBackdropCacheState(
                    active = metadata,
                    archive = merged.retained
                )
                val retainedPaths = merged.retained
                    .map { it.filePath }
                    .toSet()
                cleanupOrphanAndEvictedFiles(
                    evictedPaths = merged.evictedFilePaths,
                    retainedPaths = retainedPaths
                )
            }

            preferencesStore.recordAiImageGenerated(generatedMillis)

            AiBackdropResult.Success(metadata)
        } catch (http: OpenAiHttpException) {
            val msg = when (http.statusCode) {
                401 -> strings.invalidOpenAiKeyError
                429 -> http.message
                    .takeIf { it.isNotBlank() && !it.startsWith("OpenAI HTTP ") }
                    ?: strings.openAiQuotaError
                400 -> strings.openAiRejectedFmt(http.message)
                else -> strings.openAiServerErrorFmt(http.statusCode, http.message)
            }
            AiBackdropResult.Error(msg)
        } catch (_: IOException) {
            AiBackdropResult.Error(strings.noInternetAiError)
        } catch (e: Exception) {
            AiBackdropResult.Error(e.localizedMessage ?: strings.unexpectedAiError)
        }
    }

    private suspend fun writeBackdropFile(
        bytes: ByteArray,
        sceneKey: String,
        timestampMillis: Long
    ): File = withContext(Dispatchers.IO) {
        if (!backdropDir.exists()) {
            backdropDir.mkdirs()
        }
        val keyHash = sceneKey.hashCode().toUInt().toString(16)
        val target = File(backdropDir, "scene_${timestampMillis}_$keyHash.png")
        target.writeBytes(bytes)
        target
    }

    private suspend fun deleteFilesQuietly(paths: List<String>) = withContext(Dispatchers.IO) {
        paths.forEach { path ->
            runCatching { File(path).delete() }
        }
    }

    private suspend fun cleanupOrphanAndEvictedFiles(
        evictedPaths: List<String>,
        retainedPaths: Set<String>
    ) = withContext(Dispatchers.IO) {
        evictedPaths.forEach { path ->
            if (!retainedPaths.contains(path)) {
                runCatching { File(path).delete() }
            }
        }
        backdropDir.listFiles()?.forEach { file ->
            if (!retainedPaths.contains(file.absolutePath)) {
                runCatching { file.delete() }
            }
        }
    }
}
