package com.ambient.weatherlauncher.data.api

import android.util.Base64
import com.ambient.weatherlauncher.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import java.io.IOException
import java.util.concurrent.TimeUnit

@Serializable
data class OpenAiImageRequest(
    val model: String = IMAGE_MODEL,
    val prompt: String,
    val n: Int = 1,
    val size: String = IMAGE_SIZE,
    val quality: String = IMAGE_QUALITY
) {
    companion object {
        const val IMAGE_MODEL = "gpt-image-2.6-sunburst"
        const val IMAGE_SIZE = "1536x1024"
        const val IMAGE_QUALITY = "medium"
    }
}

@Serializable
data class OpenAiImageResponse(
    val data: List<OpenAiImageItem> = emptyList()
)

@Serializable
data class OpenAiImageItem(
    @SerialName("b64_json")
    val b64Json: String? = null,
    val url: String? = null,
    @SerialName("revised_prompt")
    val revisedPrompt: String? = null
)

@Serializable
private data class ChatCompletionsResponse(
    val choices: List<ChatChoiceDto> = emptyList()
)

@Serializable
private data class ChatChoiceDto(
    val message: ChatMessageDto? = null
)

@Serializable
private data class ChatMessageDto(
    val content: String? = null
)

@Serializable
data class CuratedLandmarkSpec(
    val index: Int = -1,
    val brief: String = ""
)

@Serializable
data class VisionCuratedSceneResponse(
    val selectedIndex: Int = -1,
    val selectedLandmarks: List<CuratedLandmarkSpec> = emptyList(),
    val selectedIndices: List<Int> = emptyList(),
    val placeDisplayName: String = "",
    val architecturalBrief: String = ""
)

data class VisionPhotoCandidate(
    val title: String,
    val imageBytes: ByteArray,
    val mimeType: String
)

@Serializable
private data class OpenAiErrorEnvelope(
    val error: OpenAiErrorDetail? = null
)

@Serializable
private data class OpenAiErrorDetail(
    val message: String? = null
)

class OpenAiHttpException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

class OpenAiImageService {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private val client: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        OkHttpClient.Builder()
            .connectTimeout(90, TimeUnit.SECONDS)
            .readTimeout(150, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    suspend fun generateImage(apiKey: String, prompt: String): OpenAiImageItem {
        val payload = json.encodeToString(OpenAiImageRequest(prompt = prompt))
        val rawBody = executeOpenAiPost(
            url = GENERATIONS_ENDPOINT,
            apiKey = apiKey,
            body = payload.toRequestBody(JSON_MEDIA_TYPE)
        )
        val parsed = json.decodeFromString<OpenAiImageResponse>(rawBody)
        return parsed.data.firstOrNull()
            ?: throw IOException("OpenAI returned no generated image.")
    }

    suspend fun editImageWithReference(
        apiKey: String,
        prompt: String,
        referenceBytes: ByteArray,
        mimeType: String,
        quality: String = OpenAiImageRequest.IMAGE_QUALITY
    ): OpenAiImageItem {
        val mediaType = mimeType.toMediaType()
        val ext = if (mimeType.contains("png", ignoreCase = true)) "png" else "jpg"
        val multipartBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("model", OpenAiImageRequest.IMAGE_MODEL)
            .addFormDataPart("prompt", prompt)
            .addFormDataPart("size", OpenAiImageRequest.IMAGE_SIZE)
            .addFormDataPart("quality", quality)
            .addFormDataPart("n", "1")
            .addFormDataPart(
                "image[]",
                "reference.$ext",
                referenceBytes.toRequestBody(mediaType)
            )
            .build()

        val rawBody = executeOpenAiPost(
            url = EDITS_ENDPOINT,
            apiKey = apiKey,
            body = multipartBody
        )
        val parsed = json.decodeFromString<OpenAiImageResponse>(rawBody)
        return parsed.data.firstOrNull()
            ?: throw IOException("OpenAI returned no edited image.")
    }

    suspend fun curateLocalSceneWithVision(
        apiKey: String,
        instructionText: String,
        candidates: List<VisionPhotoCandidate>
    ): VisionCuratedSceneResponse? {
        val contentParts: JsonArray = buildJsonArray {
            add(
                buildJsonObject {
                    put("type", JsonPrimitive("text"))
                    put("text", JsonPrimitive(instructionText))
                }
            )
            candidates.forEachIndexed { idx, candidate ->
                add(
                    buildJsonObject {
                        put("type", JsonPrimitive("text"))
                        put("text", JsonPrimitive("Candidate $idx: ${candidate.title}"))
                    }
                )
                val b64 = Base64.encodeToString(candidate.imageBytes, Base64.NO_WRAP)
                val safeMime = if (candidate.mimeType.contains("png", ignoreCase = true)) {
                    "image/png"
                } else {
                    "image/jpeg"
                }
                add(
                    buildJsonObject {
                        put("type", JsonPrimitive("image_url"))
                        put(
                            "image_url",
                            buildJsonObject {
                                put("url", JsonPrimitive("data:$safeMime;base64,$b64"))
                                put("detail", JsonPrimitive("low"))
                            }
                        )
                    }
                )
            }
        }

        val payload: JsonObject = buildJsonObject {
            put("model", JsonPrimitive(VISION_CURATOR_MODEL))
            put("reasoning_effort", JsonPrimitive("low"))
            put(
                "response_format",
                buildJsonObject {
                    put("type", JsonPrimitive("json_object"))
                }
            )
            put(
                "messages",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", JsonPrimitive("user"))
                            put("content", contentParts)
                        }
                    )
                }
            )
        }

        val rawBody = executeOpenAiPost(
            url = CHAT_COMPLETIONS_ENDPOINT,
            apiKey = apiKey,
            body = payload.toString().toRequestBody(JSON_MEDIA_TYPE)
        )
        val completion = json.decodeFromString<ChatCompletionsResponse>(rawBody)
        val rawJson = completion.choices.firstOrNull()?.message?.content ?: return null
        return runCatching {
            json.decodeFromString<VisionCuratedSceneResponse>(rawJson)
        }.getOrNull()
    }

    suspend fun downloadBytes(url: String): ByteArray =
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw OpenAiHttpException(
                        statusCode = response.code,
                        message = "Failed to download generated image (${response.code})."
                    )
                }
                response.body?.bytes()
                    ?: throw IOException("Empty response body downloading image.")
            }
        }

    private suspend fun executeOpenAiPost(
        url: String,
        apiKey: String,
        body: RequestBody
    ): String = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${apiKey.trim()}")
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiErrorMessage = runCatching {
                    json.decodeFromString<OpenAiErrorEnvelope>(rawBody).error?.message
                }.getOrNull()?.takeIf { it.isNotBlank() }
                throw OpenAiHttpException(
                    statusCode = response.code,
                    message = apiErrorMessage ?: "OpenAI HTTP ${response.code}"
                )
            }
            rawBody
        }
    }

    companion object {
        private const val GENERATIONS_ENDPOINT = "https://api.openai.com/v1/images/generations"
        private const val EDITS_ENDPOINT = "https://api.openai.com/v1/images/edits"
        private const val CHAT_COMPLETIONS_ENDPOINT = "https://api.openai.com/v1/chat/completions"
        private const val VISION_CURATOR_MODEL = "gpt-6.1-terra"
        private val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()
    }
}
