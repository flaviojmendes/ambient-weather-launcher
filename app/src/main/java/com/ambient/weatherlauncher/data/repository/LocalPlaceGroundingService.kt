package com.ambient.weatherlauncher.data.repository

import android.content.Context
import com.ambient.weatherlauncher.data.api.OpenAiImageService
import com.ambient.weatherlauncher.data.api.VisionPhotoCandidate
import com.ambient.weatherlauncher.data.model.LocalPlaceGrounding
import com.ambient.weatherlauncher.data.model.LocalPlaceReference
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class CommonsCandidateMeta(
    val index: Int,
    val title: String,
    val thumbUrl: String,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val fromWikipedia: Boolean = false
)

private data class WikipediaGeoResult(
    val summaries: List<String>,
    val photoCandidates: List<CommonsCandidateMeta>
)

class LocalPlaceGroundingService(
    context: Context,
    private val openAiImageService: OpenAiImageService
) {
    private val groundingDir = File(context.applicationContext.filesDir, "place_grounding")
    private val groundingFile = File(groundingDir, "grounding.json")
    private val referencePhotoFile = File(groundingDir, "reference_photo.jpg")

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private val geoClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun resolvePlaceGrounding(
        weather: WeatherSnapshot,
        openAiApiKey: String,
        forceRefresh: Boolean = false
    ): LocalPlaceGrounding = coroutineScope {
        val lat = weather.latitude
        val lon = weather.longitude

        if (!forceRefresh) {
            loadCachedGroundingIfValid(lat, lon)?.let { return@coroutineScope it }
        }

        val nominatimDeferred = async { fetchNominatimAddress(lat, lon) }
        val wikiDeferred = async { fetchWikipediaNearbyData(lat, lon) }
        val commonsDeferred = async { fetchCommonsLandscapeCandidates(lat, lon) }

        val addressText = nominatimDeferred.await()
        val wikiData = wikiDeferred.await()
        val wikiNotes = wikiData.summaries
        val rawCommons = commonsDeferred.await()

        val seenSubjects = mutableSetOf<String>()
        val mergedMetas = buildList {
            // Prioritize distinct Wikipedia local landmarks first so 1 landmark never monopolizes the pool
            wikiData.photoCandidates.forEach { wikiMeta ->
                val subjKey = commonsSubjectKey(wikiMeta.title)
                if (seenSubjects.add(subjKey)) {
                    add(wikiMeta)
                }
            }
            rawCommons.forEach { commonsMeta ->
                val subjKey = commonsSubjectKey(commonsMeta.title)
                if (seenSubjects.add(subjKey)) {
                    add(commonsMeta)
                }
            }
        }.take(MAX_VISION_CANDIDATES)

        val downloadedCandidates = mergedMetas.map { meta ->
            async {
                val bytes = downloadCandidateBytes(meta.thumbUrl)
                if (bytes != null && bytes.isNotEmpty()) {
                    meta to VisionPhotoCandidate(
                        title = meta.title.removePrefix("File:").substringBeforeLast('.'),
                        imageBytes = bytes,
                        mimeType = meta.mimeType
                    )
                } else {
                    null
                }
            }
        }.awaitAll().filterNotNull()

        val elevationText = weather.extendedMetrics?.elevationMeters
            ?.let { "${it.roundToInt()} m above sea level" }
            ?: "unknown elevation"

        val fallbackPlace = addressText?.takeIf { it.isNotBlank() }
            ?: if (weather.countryCode.isNotBlank()) "${weather.cityName}, ${weather.countryCode}" else weather.cityName

        val instruction = buildString {
            append("You are curating a diverse local visual profile for an ambient weather wallpaper at GPS (${"%.5f".format(lat)}, ${"%.5f".format(lon)}), elevation $elevationText.\n")
            if (!addressText.isNullOrBlank()) {
                append("Reverse-geocoded address: $addressText.\n")
            }
            if (wikiNotes.isNotEmpty()) {
                append("Local geographic & historical facts: ${wikiNotes.joinToString(" | ")}.\n")
            }
            append(
                "Inspect all candidate photographs attached (taken within 8 km of these coordinates). " +
                    "We want VARIETY across this exact area so wallpapers do NOT repeat only one building. " +
                    "Select ALL distinct authentic outdoor views (up to 8): village/city streets, cottages, local landmarks, hills/mountains, parks, bridges, coastline, harbor, or neighborhood avenues representative of this place—avoiding picking multiple photos of the exact same building unless no other scenic views qualify. " +
                    "Reject candy/food, close-ups, animals/pets, indoor scenes, plaques, graves, blurry blobs, road signs, or overly dark unidentifiable night frames. If none qualify, return an empty selectedLandmarks list and selectedIndex = -1.\n" +
                    "Return strict JSON: {\"selectedIndex\": int, \"selectedLandmarks\": [{\"index\": int, \"brief\": string}], \"placeDisplayName\": string, \"architecturalBrief\": string}.\n" +
                    "- selectedIndex: index of the best primary establishing shot (or -1 if none).\n" +
                    "- selectedLandmarks: list of all qualified diverse candidates with a concise 1-2 sentence visual brief describing that specific view's architecture/landscape/trees/topography.\n" +
                    "- placeDisplayName: clean natural English placename combining neighborhood/village, district/county, and country.\n" +
                    "- architecturalBrief: 2-3 vivid concrete sentences summarizing the authentic regional building materials, rooflines, streetscapes, and surrounding topography—explicitly avoiding foreign clichés."
            )
        }

        val curated = runCatching {
            openAiImageService.curateLocalSceneWithVision(
                apiKey = openAiApiKey,
                instructionText = instruction,
                candidates = downloadedCandidates.map { it.second }
            )
        }.getOrNull()

        val chosenLandmarks: List<Triple<CommonsCandidateMeta, VisionPhotoCandidate, String>> = buildList {
            val seenIndices = mutableSetOf<Int>()
            curated?.selectedLandmarks?.forEach { spec ->
                val pair = downloadedCandidates.getOrNull(spec.index)
                if (pair != null && seenIndices.add(spec.index)) {
                    add(Triple(pair.first, pair.second, spec.brief.trim()))
                }
            }
            curated?.selectedIndices?.forEach { idx ->
                val pair = downloadedCandidates.getOrNull(idx)
                if (pair != null && seenIndices.add(idx)) {
                    add(Triple(pair.first, pair.second, ""))
                }
            }
            val primaryIdx = curated?.selectedIndex ?: -1
            if (primaryIdx >= 0 && seenIndices.add(primaryIdx)) {
                downloadedCandidates.getOrNull(primaryIdx)?.let { pair ->
                    add(0, Triple(pair.first, pair.second, ""))
                }
            }
            // If vision returned <= 1 item despite vetted Wikipedia landmarks existing, keep pool diverse
            if (size < 3) {
                downloadedCandidates.forEachIndexed { idx, pair ->
                    if (size < MAX_POOL_REFERENCES && pair.first.fromWikipedia && seenIndices.add(idx)) {
                        add(Triple(pair.first, pair.second, ""))
                    }
                }
            }
        }.take(MAX_POOL_REFERENCES)

        val savedReferences = saveReferencePool(chosenLandmarks)

        val fallbackBrief = buildString {
            if (!addressText.isNullOrBlank()) {
                append("Located at $addressText ($elevationText). ")
            }
            if (wikiNotes.isNotEmpty()) {
                append(wikiNotes.take(2).joinToString(" "))
            }
        }.trim()

        val primaryRef = savedReferences.firstOrNull()
        val grounding = LocalPlaceGrounding(
            latitude = lat,
            longitude = lon,
            placeDisplayName = curated?.placeDisplayName?.takeIf { it.isNotBlank() } ?: fallbackPlace,
            architecturalBrief = curated?.architecturalBrief?.takeIf { it.isNotBlank() } ?: fallbackBrief,
            referenceImagePath = primaryRef?.imagePath,
            referencePhotoTitle = primaryRef?.photoTitle,
            resolvedAtMillis = System.currentTimeMillis(),
            referencePool = savedReferences,
            schemaVersion = LocalPlaceGrounding.CURRENT_SCHEMA_VERSION
        )
        persistGrounding(grounding)
        grounding
    }

    private suspend fun loadCachedGroundingIfValid(lat: Double, lon: Double): LocalPlaceGrounding? =
        withContext(Dispatchers.IO) {
            if (!groundingFile.exists()) return@withContext null
            val cached = runCatching {
                json.decodeFromString<LocalPlaceGrounding>(groundingFile.readText())
            }.getOrNull() ?: return@withContext null

            val ageMillis = System.currentTimeMillis() - cached.resolvedAtMillis
            if (!cached.coversLocation(lat, lon) || ageMillis > GROUNDING_TTL_MS) {
                return@withContext null
            }
            if (cached.schemaVersion < LocalPlaceGrounding.CURRENT_SCHEMA_VERSION) {
                return@withContext null
            }
            val validPool = cached.effectivePool { path -> File(path).exists() }
            if (cached.referencePool.isNotEmpty() && validPool.isEmpty()) {
                return@withContext null
            }
            if (validPool.isEmpty() && !cached.referenceImagePath.isNullOrBlank() && !File(cached.referenceImagePath).exists()) {
                return@withContext null
            }
            cached
        }

    private suspend fun saveReferencePool(
        chosen: List<Triple<CommonsCandidateMeta, VisionPhotoCandidate, String>>
    ): List<LocalPlaceReference> = withContext(Dispatchers.IO) {
        if (!groundingDir.exists()) {
            groundingDir.mkdirs()
        }
        groundingDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("ref_") || file.name == referencePhotoFile.name) {
                runCatching { file.delete() }
            }
        }
        chosen.mapIndexedNotNull { slot, (meta, candidate, brief) ->
            runCatching {
                val ext = if (candidate.mimeType.contains("png", ignoreCase = true)) "png" else "jpg"
                val target = File(groundingDir, "ref_${slot}_${System.currentTimeMillis()}.$ext")
                target.writeBytes(candidate.imageBytes)
                LocalPlaceReference(
                    imagePath = target.absolutePath,
                    photoTitle = meta.title,
                    architecturalBrief = brief
                )
            }.getOrNull()
        }
    }

    private suspend fun persistGrounding(grounding: LocalPlaceGrounding) = withContext(Dispatchers.IO) {
        runCatching {
            if (!groundingDir.exists()) groundingDir.mkdirs()
            groundingFile.writeText(json.encodeToString(grounding))
        }
    }

    private suspend fun fetchNominatimAddress(lat: Double, lon: Double): String? = withContext(Dispatchers.IO) {
        val url =
            "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&zoom=16&addressdetails=1"
        val raw = executeGetString(url) ?: return@withContext null
        runCatching {
            val root = json.parseToJsonElement(raw).jsonObject
            formatNominatimPlaceSummary(root)
        }.getOrNull()
    }

    private suspend fun fetchWikipediaNearbyData(lat: Double, lon: Double): WikipediaGeoResult =
        withContext(Dispatchers.IO) {
            val url =
                "https://en.wikipedia.org/w/api.php?action=query&generator=geosearch&ggscoord=$lat|$lon&ggsradius=5500&ggslimit=22&prop=extracts|pageimages&exintro=1&explaintext=1&exsentences=2&piprop=thumbnail|name&pithumbsize=1024&format=json"
            val raw = executeGetString(url) ?: return@withContext WikipediaGeoResult(emptyList(), emptyList())
            runCatching {
                val pages = json.parseToJsonElement(raw).jsonObject["query"]
                    ?.jsonObject?.get("pages")?.jsonObject
                    ?: return@withContext WikipediaGeoResult(emptyList(), emptyList())

                val sortedElems = pages.values
                    .map { it.jsonObject }
                    .sortedBy { it["index"]?.jsonPrimitive?.intOrNull ?: 999 }

                val summaries = sortedElems.mapNotNull { obj ->
                    val title = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val extract = obj["extract"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (title.isBlank()) null else "$title: ${extract.take(220)}"
                }.take(5)

                val photos = sortedElems.mapIndexedNotNull { idx, obj ->
                    val articleTitle = obj["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val pageImage = obj["pageimage"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    val thumb = obj["thumbnail"]?.jsonObject ?: return@mapIndexedNotNull null
                    val thumbUrl = thumb["source"]?.jsonPrimitive?.contentOrNull ?: return@mapIndexedNotNull null
                    val width = thumb["width"]?.jsonPrimitive?.intOrNull ?: 0
                    val height = thumb["height"]?.jsonPrimitive?.intOrNull ?: 0

                    val lowerFile = pageImage.lowercase()
                    val mime = when {
                        lowerFile.endsWith(".png") -> "image/png"
                        lowerFile.endsWith(".jpg") || lowerFile.endsWith(".jpeg") -> "image/jpeg"
                        else -> return@mapIndexedNotNull null
                    }
                    if (width < 500 || height < 350 || width < height) return@mapIndexedNotNull null
                    val photoLabel = "$articleTitle ($pageImage)"
                    if (!isLikelyScenicCommonsTitle(pageImage) || !isLikelyScenicCommonsTitle(articleTitle)) {
                        return@mapIndexedNotNull null
                    }

                    CommonsCandidateMeta(
                        index = idx,
                        title = if (articleTitle.isNotBlank()) articleTitle else pageImage,
                        thumbUrl = thumbUrl,
                        width = width,
                        height = height,
                        mimeType = mime,
                        fromWikipedia = true
                    )
                }.take(8)

                WikipediaGeoResult(
                    summaries = summaries,
                    photoCandidates = photos
                )
            }.getOrDefault(WikipediaGeoResult(emptyList(), emptyList()))
        }

    private suspend fun fetchCommonsLandscapeCandidates(lat: Double, lon: Double): List<CommonsCandidateMeta> =
        withContext(Dispatchers.IO) {
            val near = queryCommons(lat, lon, radiusMeters = 3500)
            val wide = queryCommons(lat, lon, radiusMeters = 8500)
            val combined = (near + wide).distinctBy { it.title }
            val diverseBySubject = linkedMapOf<String, CommonsCandidateMeta>()
            combined.forEach { candidate ->
                val stem = commonsSubjectKey(candidate.title)
                diverseBySubject.putIfAbsent(stem, candidate)
            }
            val uniqueFirst = diverseBySubject.values.toList()
            val remainder = combined.filterNot { candidate ->
                uniqueFirst.any { it.title == candidate.title }
            }
            (uniqueFirst + remainder).take(MAX_VISION_CANDIDATES)
        }

    private fun queryCommons(lat: Double, lon: Double, radiusMeters: Int): List<CommonsCandidateMeta> {
        val url =
            "https://commons.wikimedia.org/w/api.php?action=query&generator=geosearch&ggscoord=$lat|$lon&ggsradius=$radiusMeters&ggsnamespace=6&ggslimit=25&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=1024&format=json"
        val raw = executeGetString(url) ?: return emptyList()
        return runCatching {
            val pages = json.parseToJsonElement(raw).jsonObject["query"]
                ?.jsonObject?.get("pages")?.jsonObject
                ?: return emptyList()

            pages.values
                .mapNotNull { elem ->
                    val obj = elem.jsonObject
                    val index = obj["index"]?.jsonPrimitive?.intOrNull ?: 999
                    val title = obj["title"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val info = obj["imageinfo"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@mapNotNull null
                    val width = info["width"]?.jsonPrimitive?.intOrNull ?: 0
                    val height = info["height"]?.jsonPrimitive?.intOrNull ?: 0
                    val mime = info["mime"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val thumbUrl = info["thumburl"]?.jsonPrimitive?.contentOrNull
                        ?: info["url"]?.jsonPrimitive?.contentOrNull
                        ?: return@mapNotNull null

                    if (mime !in SUPPORTED_MIMES || width < 500 || height < 350 || width < height) {
                        return@mapNotNull null
                    }
                    if (!isLikelyScenicCommonsTitle(title)) {
                        return@mapNotNull null
                    }

                    CommonsCandidateMeta(
                        index = index,
                        title = title,
                        thumbUrl = thumbUrl,
                        width = width,
                        height = height,
                        mimeType = mime
                    )
                }
                .sortedBy { it.index }
                .take(15)
        }.getOrDefault(emptyList())
    }

    private suspend fun downloadCandidateBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            geoClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val bytes = resp.body?.bytes() ?: return@runCatching null
                if (bytes.size > MAX_REFERENCE_BYTES) null else bytes
            }
        }.getOrNull()
    }

    private fun executeGetString(url: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        geoClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else resp.body?.string()
        }
    }.getOrNull()

    companion object {
        private const val USER_AGENT = "AmbientWeatherLauncher/1.0 (https://ambient.weatherlauncher.local)"
        private const val GROUNDING_TTL_MS = 15L * 24L * 60L * 60L * 1000L
        private const val MAX_REFERENCE_BYTES = 4 * 1024 * 1024
        private const val MAX_VISION_CANDIDATES = 12
        private const val MAX_POOL_REFERENCES = 8
        private val SUPPORTED_MIMES = setOf("image/jpeg", "image/png")

        private val EXCLUDED_TITLE_KEYWORDS = listOf(
            "plaque", "grave", "headstone", "tombstone", "memorial tablet",
            "coat of arms", "locator map", "osm map", "diagram", "blueprint",
            "logo", "emblem", "signature", "floor plan", "selfie", "qr code",
            "whiskey", "drank", "bottle", "cocktail"
        )

        fun isLikelyScenicCommonsTitle(title: String): Boolean {
            val lower = title.lowercase()
            return EXCLUDED_TITLE_KEYWORDS.none { lower.contains(it) }
        }

        fun commonsSubjectKey(title: String): String {
            return title
                .removePrefix("File:")
                .substringBeforeLast('.')
                .substringBefore(" - geograph.org.uk")
                .substringBefore(",")
                .lowercase()
                .replace(Regex("\\d+"), "")
                .replace(Regex("[^a-z\\s]"), " ")
                .trim()
                .replace(Regex("\\s+"), " ")
                .ifBlank { title.lowercase() }
        }

        fun formatNominatimPlaceSummary(root: JsonObject): String? {
            val addr = root["address"]?.jsonObject
            if (addr != null) {
                val micro = listOf("road", "neighbourhood", "suburb", "village", "town", "city_district", "municipality", "county", "state", "country")
                    .mapNotNull { key -> addr[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() } }
                    .distinct()
                if (micro.isNotEmpty()) {
                    return micro.joinToString(", ")
                }
            }
            return root["display_name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        }
    }
}
