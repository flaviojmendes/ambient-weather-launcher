package com.ambient.weatherlauncher.data.repository

import android.util.Log
import com.ambient.weatherlauncher.data.model.AppUsageStat
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.StudioAiOrganizerEngine
import com.ambient.weatherlauncher.data.model.StudioNanoAvailabilityState
import com.ambient.weatherlauncher.data.model.StudioNanoDownloadState
import com.ambient.weatherlauncher.data.model.StudioOrganizeMode
import com.ambient.weatherlauncher.data.model.StudioOrganizePlan
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class StudioNanoStatusSnapshot(
    val availability: StudioNanoAvailabilityState,
    val modelName: String = ""
)

/**
 * On-device Gemini Nano Studio Organizer powered by Android AICore & ML Kit GenAI Prompt API.
 * Completely free, private, and offline on supported Pixel devices, with an automatic
 * deterministic Smart Local Engine fallback on devices without AICore (e.g. tablets).
 */
class StudioAiOrganizerService {

    companion object {
        private const val TAG = "StudioAiOrganizer"
        private const val CHUNK_SIZE = 20
        private const val MAX_NANO_BATCHES = 3
        private const val NANO_MAX_OUTPUT_TOKENS = 256
    }

    @Volatile
    private var modelInstance: GenerativeModel? = null

    private fun getOrCreateModel(): GenerativeModel {
        modelInstance?.let { return it }
        return synchronized(this) {
            modelInstance ?: Generation.getClient().also { modelInstance = it }
        }
    }

    suspend fun checkAvailability(): StudioNanoStatusSnapshot = withContext(Dispatchers.IO) {
        val statusCode = runCatching {
            getOrCreateModel().checkStatus()
        }.onFailure { err ->
            Log.w(TAG, "AICore prompt status check failed: ${err.message}")
        }.getOrNull()

        val state = when (statusCode) {
            FeatureStatus.AVAILABLE -> StudioNanoAvailabilityState.AVAILABLE
            FeatureStatus.DOWNLOADABLE -> StudioNanoAvailabilityState.DOWNLOADABLE
            FeatureStatus.DOWNLOADING -> StudioNanoAvailabilityState.DOWNLOADING
            else -> StudioNanoAvailabilityState.UNAVAILABLE
        }

        val modelName = if (state == StudioNanoAvailabilityState.AVAILABLE) {
            runCatching { getOrCreateModel().getBaseModelName() }.getOrDefault("")
        } else {
            ""
        }

        Log.i(TAG, "AICore status=$state ($statusCode), model='$modelName'")

        StudioNanoStatusSnapshot(
            availability = state,
            modelName = modelName
        )
    }

    fun downloadModel(): Flow<StudioNanoDownloadState> {
        var expectedBytes = 0L
        return getOrCreateModel()
            .download()
            .map { status ->
                when (status) {
                    is DownloadStatus.DownloadStarted -> {
                        expectedBytes = status.bytesToDownload
                        StudioNanoDownloadState.Started(expectedBytes)
                    }
                    is DownloadStatus.DownloadProgress -> {
                        StudioNanoDownloadState.InProgress(
                            downloadedBytes = status.totalBytesDownloaded,
                            totalBytes = expectedBytes
                        )
                    }
                    DownloadStatus.DownloadCompleted -> StudioNanoDownloadState.Completed
                    is DownloadStatus.DownloadFailed -> StudioNanoDownloadState.Failed(
                        status.e.localizedMessage ?: "Gemini Nano download error (${status.e.errorCode})"
                    )
                }
            }
            .catch { err ->
                emit(StudioNanoDownloadState.Failed(err.localizedMessage ?: "Download unavailable"))
            }
            .flowOn(Dispatchers.IO)
    }

    suspend fun generateOrganizePlan(
        apps: List<LaunchableApp>,
        usageStats: Map<String, AppUsageStat>,
        mode: StudioOrganizeMode,
        customInstruction: String,
        targetPageId: String,
        ptBr: Boolean
    ): StudioOrganizePlan = withContext(Dispatchers.IO) {
        val status = checkAvailability()
        if (status.availability != StudioNanoAvailabilityState.AVAILABLE) {
            val reason = when (status.availability) {
                StudioNanoAvailabilityState.DOWNLOADABLE ->
                    if (ptBr) "Gemini Nano pronto para baixar — organizado com motor local agora"
                    else "Gemini Nano model not downloaded yet — organized with local engine"
                StudioNanoAvailabilityState.DOWNLOADING ->
                    if (ptBr) "Gemini Nano baixando — organizado com motor local agora"
                    else "Gemini Nano downloading — organized with local engine"
                else ->
                    if (ptBr) "Dispositivo sem AICore — organizado localmente sem rede"
                    else "On-device AICore unavailable here — organized with local engine"
            }
            return@withContext StudioAiOrganizerEngine.buildLocalSmartStudioPlan(
                apps = apps,
                usageStats = usageStats,
                mode = mode,
                customInstruction = customInstruction,
                targetPageId = targetPageId,
                ptBr = ptBr,
                fallbackReason = reason
            )
        }

        val indexed = StudioAiOrganizerEngine.indexAppsForOrganizing(
            apps = apps,
            usageStats = usageStats,
            maxApps = CHUNK_SIZE * MAX_NANO_BATCHES
        )
        val chunks = StudioAiOrganizerEngine.chunkIndexedApps(indexed, chunkSize = CHUNK_SIZE)
            .take(MAX_NANO_BATCHES)

        if (chunks.isEmpty()) {
            return@withContext StudioAiOrganizerEngine.buildLocalSmartStudioPlan(
                apps = apps,
                usageStats = usageStats,
                mode = mode,
                customInstruction = customInstruction,
                targetPageId = targetPageId,
                ptBr = ptBr
            )
        }

        val model = getOrCreateModel()
        runCatching { model.warmup() }

        val rawResponses = mutableListOf<String>()
        val discoveredFolderNames = linkedSetOf<String>()
        var lastError: String? = null

        chunks.forEachIndexed { batchIdx, chunk ->
            val prompt = StudioAiOrganizerEngine.buildStudioOrganizePrompt(
                chunk = chunk,
                mode = mode,
                customInstruction = customInstruction,
                ptBr = ptBr,
                batchIndex = batchIdx,
                batchCount = chunks.size,
                existingFolderNames = discoveredFolderNames.toList()
            )
            val batchText = runCatching {
                val request = generateContentRequest(TextPart(prompt)) {
                    temperature = 0.15f
                    maxOutputTokens = NANO_MAX_OUTPUT_TOKENS
                }
                val response = model.generateContent(request)
                response.candidates.firstOrNull()?.text.orEmpty()
            }.onSuccess { text ->
                Log.i(TAG, "Gemini Nano batch $batchIdx output (${text.length} chars): ${text.take(220)}")
            }.onFailure { err ->
                Log.w(TAG, "Gemini Nano batch $batchIdx failed: ${err.message}")
                lastError = err.localizedMessage
            }.getOrNull()

            if (!batchText.isNullOrBlank()) {
                rawResponses += batchText
                StudioAiOrganizerEngine.parseGeminiStudioPlanResponses(
                    rawResponses = listOf(batchText),
                    indexedApps = indexed,
                    mode = mode,
                    targetPageId = targetPageId,
                    ptBr = ptBr
                )?.folders?.forEach { discoveredFolderNames += it.name }
            }
        }

        val parsedPlan = StudioAiOrganizerEngine.parseGeminiStudioPlanResponses(
            rawResponses = rawResponses,
            indexedApps = indexed,
            mode = mode,
            targetPageId = targetPageId,
            ptBr = ptBr
        )

        if (parsedPlan != null && (parsedPlan.folders.isNotEmpty() || parsedPlan.canvasAppKeys.isNotEmpty())) {
            parsedPlan
        } else {
            StudioAiOrganizerEngine.buildLocalSmartStudioPlan(
                apps = apps,
                usageStats = usageStats,
                mode = mode,
                customInstruction = customInstruction,
                targetPageId = targetPageId,
                ptBr = ptBr,
                fallbackReason = lastError ?: if (ptBr) {
                    "Resposta do Gemini Nano fora do formato — aplicado motor local"
                } else {
                    "Gemini Nano returned unformatted output — applied local engine"
                }
            )
        }
    }

    fun close() {
        runCatching { modelInstance?.close() }
        modelInstance = null
    }
}
