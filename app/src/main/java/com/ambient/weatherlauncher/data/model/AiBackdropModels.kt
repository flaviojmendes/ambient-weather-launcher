package com.ambient.weatherlauncher.data.model

import com.ambient.weatherlauncher.ui.canvas.SkyPhase
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SeasonPtBr(
    val labelPtBr: String,
    val labelEn: String,
    val englishName: String,
    val visualCues: String
) {
    SPRING(
        labelPtBr = "Primavera",
        labelEn = "Spring",
        englishName = "spring",
        visualCues = "blooming seasonal flora, fresh vibrant foliage, soft pollen light"
    ),
    SUMMER(
        labelPtBr = "Verão",
        labelEn = "Summer",
        englishName = "summer",
        visualCues = "lush deep green foliage, vibrant warm atmosphere, rich sunlight"
    ),
    AUTUMN(
        labelPtBr = "Outono",
        labelEn = "Autumn",
        englishName = "autumn",
        visualCues = "golden amber and russet foliage, crisp seasonal atmosphere, warm low-angle light"
    ),
    WINTER(
        labelPtBr = "Inverno",
        labelEn = "Winter",
        englishName = "winter",
        visualCues = "crisp winter air, bare or frost-kissed branches, cool atmospheric tones"
    );

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

fun computeSeasonForLocation(
    epochSec: Long,
    timezoneOffsetSec: Int,
    latitude: Double
): SeasonPtBr {
    val zoneOffset = ZoneOffset.ofTotalSeconds(timezoneOffsetSec.coerceIn(-64_800, 64_800))
    val date = Instant.ofEpochSecond(epochSec).atOffset(zoneOffset).toLocalDate()
    val month = date.monthValue
    val day = date.dayOfMonth

    val northernSeason = when {
        (month == 3 && day >= 20) || month == 4 || month == 5 || (month == 6 && day <= 20) -> SeasonPtBr.SPRING
        (month == 6 && day >= 21) || month == 7 || month == 8 || (month == 9 && day <= 21) -> SeasonPtBr.SUMMER
        (month == 9 && day >= 22) || month == 10 || month == 11 || (month == 12 && day <= 20) -> SeasonPtBr.AUTUMN
        else -> SeasonPtBr.WINTER
    }

    return if (latitude < 0.0) {
        when (northernSeason) {
            SeasonPtBr.SPRING -> SeasonPtBr.AUTUMN
            SeasonPtBr.SUMMER -> SeasonPtBr.WINTER
            SeasonPtBr.AUTUMN -> SeasonPtBr.SPRING
            SeasonPtBr.WINTER -> SeasonPtBr.SUMMER
        }
    } else {
        northernSeason
    }
}

enum class AiVisualStyle(
    val labelPtBr: String,
    val labelEn: String,
    val taglinePtBr: String,
    val taglineEn: String,
    val swatchHex: Long,
    val promptDirective: String
) {
    CINEMATIC_PHOTO(
        labelPtBr = "Fotografia Cinematográfica",
        labelEn = "Cinematic Photography",
        taglinePtBr = "Óptica 24mm ultrarrealista",
        taglineEn = "Ultra-real 24mm optics",
        swatchHex = 0xFF56CCF2L,
        promptDirective = "Medium: Award-winning photorealistic wide-angle architectural and landscape photography, shot on medium format Hasselblad, 24mm lens, volumetric natural lighting, razor-sharp optical realism, 8k."
    ),
    PAINTERLY_ATMOSPHERIC(
        labelPtBr = "Ilustração Atmosférica",
        labelEn = "Atmospheric Illustration",
        taglinePtBr = "Estilo anime cel-shaded",
        taglineEn = "Luminous anime cel-paint",
        swatchHex = 0xFF60A5FAL,
        promptDirective = "Medium: Stylized 2D anime and atmospheric digital illustration in the unmistakable hand-painted background art style of Makoto Shinkai and Studio Ghibli, cel-shaded details, expressive gouache clouds, luminous anime color grading, stylized illustration, NOT a photograph."
    ),
    FINE_ART_OIL(
        labelPtBr = "Pintura Clássica Contemporânea",
        labelEn = "Contemporary Oil Painting",
        taglinePtBr = "Óleo impasto impressionista",
        taglineEn = "Turner & Monet oil brushwork",
        swatchHex = 0xFFF59E0BL,
        promptDirective = "Medium: Museum-grade oil painting on textured canvas in the style of J.M.W. Turner and Claude Monet, bold visible impasto brushwork, palette-knife texture, rich oil pigment glazes, expressive impressionist light, fine art painting, NOT a photograph."
    ),
    MINIMAL_LUXURY(
        labelPtBr = "Minimalismo Arquitetônico",
        labelEn = "Architectural Minimalism",
        taglinePtBr = "Formas puras & claro-escuro",
        taglineEn = "Monolithic chiaroscuro print",
        swatchHex = 0xFFE2E8F0L,
        promptDirective = "Medium: Stylized minimalist architectural art print and geometric editorial illustration, ultra-clean monolithic forms, dramatic chiaroscuro shadows, refined muted luxury palette, serene minimalist design."
    ),
    RUBBER_HOSE(
        labelPtBr = "Cartum Rubber Hose (Anos 30)",
        labelEn = "Rubber Hose 1930s Cartoon",
        taglinePtBr = "Animação retrô traço nanquim",
        taglineEn = "Fleischer ink & bounce retro",
        swatchHex = 0xFFFBBF24L,
        promptDirective = "Medium: Vintage 1930s rubber-hose cartoon background art in classic Fleischer and early animation studio style, bold hand-inked outlines, bouncy undulating rooflines and swaying trees, expressive pie-cut vintage animation styling, faded sepia-cream and early Technicolor cel-painted gouache background, subtle celluloid film grain, authentic 2D hand-drawn animation frame, NOT a photograph."
    ),
    TARSILA_MODERNISM(
        labelPtBr = "Modernismo Tarsila do Amaral",
        labelEn = "Tarsila do Amaral Modernism",
        taglinePtBr = "Curvas modernistas & cores Brasil",
        taglineEn = "1920s Brazilian modernist oil",
        swatchHex = 0xFF22C55EL,
        promptDirective = "Medium: Iconic 1920s Brazilian Anthropophagic modernist oil painting in the unmistakable painterly style of Tarsila do Amaral (Pau-Brasil & Antropofagia era), rounded sculptural geometric buildings, dreamy undulating horizons and rhythmic stylized foliage, vivid yet balanced mineral pigments of terracotta, cobalt blue, tropical emerald, ochre yellow and warm creamy white, smooth luminous sculptural shading, fine art canvas painting, NOT a photograph."
    ),
    ABSTRACT_CUBISM(
        labelPtBr = "Abstrato Geométrico & Cubismo",
        labelEn = "Geometric Abstract & Cubism",
        taglinePtBr = "Planos fraturados & prismas",
        taglineEn = "Braque & Kandinsky planes",
        swatchHex = 0xFFF43F5EL,
        promptDirective = "Medium: Bold avant-garde geometric abstract painting fusing analytical cubism and Kandinsky/Mondrian spatial rhythm, fracturing real buildings, sky, clouds and atmospheric reflections into interlocking angular planes, translucent overlapping color polygons and kinetic diagonal vectors in layered matte gouache and acrylic pigments, stylized fine abstract art, NOT a photograph."
    ),
    ABSTRACT_EXPRESSIONISM(
        labelPtBr = "Expressionismo Abstrato Fluido",
        labelEn = "Fluid Abstract Expressionism",
        taglinePtBr = "Campos cromáticos & textura",
        taglineEn = "Rothko veils & expressive paint",
        swatchHex = 0xFFA855F7L,
        promptDirective = "Medium: Monumental abstract expressionist fine-art painting evoking the atmospheric mood and skyline silhouette purely through sweeping Rothko color-field veils, dynamic palette-knife scrapes, expressive kinetic ink and pigment washes and luminous diffused light harmonies across raw linen canvas, expressive abstract art, NOT a photograph."
    ),
    UKIYOE_WOODBLOCK(
        labelPtBr = "Xilogravura Ukiyo-e",
        labelEn = "Japanese Ukiyo-e Woodblock",
        taglinePtBr = "Gravação Edo em papel washi",
        taglineEn = "Hiroshige ink & bokashi washes",
        swatchHex = 0xFF3B82F6L,
        promptDirective = "Medium: Authentic Edo-period Japanese Ukiyo-e woodblock print inspired by Hiroshige and Hokusai, crisp carved sumi-e ink keyblock contours, graduated bokashi mineral washes of Prussian blue, indigo sky, warm cream and vermilion, stylized calligraphic rain/cloud rhythms on visible fibrous washi handmade paper, traditional woodblock printmaking, NOT a photograph."
    ),
    WATERCOLOR_INK(
        labelPtBr = "Aquarela & Nanquim",
        labelEn = "Watercolor & Ink Wash",
        taglinePtBr = "Manchas fluidas em algodão",
        taglineEn = "Sketch ink & wet pigment blooms",
        swatchHex = 0xFF38BDF8L,
        promptDirective = "Medium: Expressive architectural watercolor and fountain-pen ink illustration on heavy 300gsm cold-press cotton paper, delicate sketched structural ink lines dissolving into luminous wet-on-wet watercolor sky blooms, gentle pigment granulations and sparkling paper-white highlights, hand-painted illustration, NOT a photograph."
    ),
    ART_DECO_POSTER(
        labelPtBr = "Pôster Art Déco Vintage",
        labelEn = "Art Deco Vintage Poster",
        taglinePtBr = "Simetria dourada anos 1930",
        taglineEn = "Streamlined 1930s lithograph",
        swatchHex = 0xFFD97706L,
        promptDirective = "Medium: Glamorous 1930s Art Deco lithographic travel poster art, streamlined stepped geometric architecture, dramatic diagonal sunbeams and sweeping stylized cloud ribbons, opulent metallic champagne gold, deep peacock teal, onyx navy and burnt sienna screenprint gradients, vintage luxury poster illustration, NOT a photograph."
    ),
    NEON_SYNTHWAVE(
        labelPtBr = "Synthwave & Neon Noir",
        labelEn = "Neon Synthwave Noir",
        taglinePtBr = "Reflexos cromo, magenta & ciano",
        taglineEn = "Retro-futuristic neon dusk",
        swatchHex = 0xFFEC4899L,
        promptDirective = "Medium: Atmospheric 1980s retro-futuristic synthwave and neon-noir digital artwork, razor-sharp wet street reflections glowing in electric magenta, laser cyan and ultraviolet dusk mist, analog VHS chrome horizon sheen over stylized nocturnal silhouettes, stylized digital retro art, NOT a raw photograph."
    ),
    PAPERCRAFT_DIORAMA(
        labelPtBr = "Escultura em Papel & Diorama",
        labelEn = "Cut-Paper & Origami Diorama",
        taglinePtBr = "Camadas de papel recortado 3D",
        taglineEn = "Backlit layered paper relief",
        swatchHex = 0xFFF97316L,
        promptDirective = "Medium: Tactile handcrafted multi-layer cut-paper relief and origami architectural diorama, sculpted thick cardstock buildings, trees and layered cloud terraces casting soft directional museum lightbox shadows between recessed paper planes, delicate fibrous paper craft texture, NOT a standard street photograph."
    ),
    STAINED_GLASS_MOSAIC(
        labelPtBr = "Vitral Art Nouveau",
        labelEn = "Art Nouveau Stained Glass",
        taglinePtBr = "Vidro translúcido & luz joia",
        taglineEn = "Tiffany leaded jewel glass",
        swatchHex = 0xFF14B8A6L,
        promptDirective = "Medium: Intricate backlit Art Nouveau stained-glass architectural artwork in the lineage of Alphonse Mucha and Louis Comfort Tiffany, bold dark lead-came contours enclosing jewel-toned translucent sapphire, emerald, amber and ruby glass tesserae glowing radiantly with weather light from behind, fine glass art, NOT a photograph."
    ),
    PIXEL_ART(
        labelPtBr = "Pixel Art 16-Bit",
        labelEn = "16-Bit Pixel Art",
        taglinePtBr = "Grid pixelado & dithering retrô",
        taglineEn = "Crisp retro 16-bit & dithering",
        swatchHex = 0xFF4ADE80L,
        promptDirective = "Medium: Masterpiece atmospheric 16-bit pixel art landscape illustration inspired by classic 1990s SNES and Sierra adventure game backgrounds, crisp hard-edged pixel clusters aligned to a uniform pixel grid, classic Bayer dithering gradients in the sky and water reflections, curated indexed palette, charming hand-pixeled buildings, rooftops and foliage, retro pixel art scenery, NOT a high-res photograph or smooth blur."
    );

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn

    fun tagline(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) taglinePtBr else taglineEn
}

@Serializable
data class LocalPlaceReference(
    val imagePath: String,
    val photoTitle: String? = null,
    val architecturalBrief: String = ""
)

@Serializable
data class LocalPlaceGrounding(
    val latitude: Double,
    val longitude: Double,
    val placeDisplayName: String,
    val architecturalBrief: String,
    val referenceImagePath: String? = null,
    val referencePhotoTitle: String? = null,
    val resolvedAtMillis: Long = 0L,
    val referencePool: List<LocalPlaceReference> = emptyList(),
    val schemaVersion: Int = 1
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 3
    }

    fun coversLocation(lat: Double, lon: Double): Boolean {
        return abs(latitude - lat) <= 0.012 && abs(longitude - lon) <= 0.015
    }

    fun effectivePool(fileExists: (String) -> Boolean = { true }): List<LocalPlaceReference> {
        val poolHits = referencePool.filter { it.imagePath.isNotBlank() && fileExists(it.imagePath) }
        if (poolHits.isNotEmpty()) return poolHits
        val fallback = referenceImagePath?.takeIf { it.isNotBlank() && fileExists(it) } ?: return emptyList()
        return listOf(
            LocalPlaceReference(
                imagePath = fallback,
                photoTitle = referencePhotoTitle,
                architecturalBrief = architecturalBrief
            )
        )
    }

    fun withSelectedReference(ref: LocalPlaceReference): LocalPlaceGrounding = copy(
        referenceImagePath = ref.imagePath,
        referencePhotoTitle = ref.photoTitle ?: referencePhotoTitle,
        architecturalBrief = ref.architecturalBrief.ifBlank { architecturalBrief }
    )
}

@Serializable
data class AiBackdropMetadata(
    val sceneKey: String,
    val promptUsed: String,
    val contextSummaryPtBr: String,
    val filePath: String,
    val generatedAtMillis: Long,
    val placeLabelUsed: String? = null,
    val usedReferencePhoto: Boolean = false,
    val lastUsedAtMillis: Long = 0L,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val referenceImageUsed: String? = null,
    val referencePhotoTitleUsed: String? = null
) {
    val effectiveLastUsedMillis: Long
        get() = if (lastUsedAtMillis > 0L) lastUsedAtMillis else generatedAtMillis
}

data class AiBackdropCachePruneResult(
    val retained: List<AiBackdropMetadata>,
    val evictedFilePaths: List<String>
)

object AiSceneCachePolicy {
    const val CACHE_TTL_MILLIS: Long = 15L * 24L * 60L * 60L * 1000L
    const val MAX_CACHED_SCENES: Int = 64
    private const val CLOCK_SKEW_TOLERANCE_MILLIS: Long = 6L * 60L * 60L * 1000L
    private const val CITY_REGION_TOLERANCE_DEG: Double = 0.25
    private const val TIGHT_LOCALITY_LAT_TOLERANCE_DEG: Double = 0.05
    private const val TIGHT_LOCALITY_LON_TOLERANCE_DEG: Double = 0.06

    fun canonicalBucket(bucket: String): String = when (bucket.uppercase()) {
        "PARTLY_CLOUDY", "OVERCAST" -> "CLOUDY"
        "DRIZZLE", "HEAVY_RAIN" -> "RAIN"
        else -> bucket
    }

    fun canonicalSceneKey(sceneKey: String): String {
        val parts = sceneKey.split('|')
        if (parts.size < 6) return sceneKey
        return buildString {
            parts.forEachIndexed { index, part ->
                if (index > 0) append('|')
                append(if (index == 4) canonicalBucket(part) else part)
            }
        }
    }

    fun isWithinTtl(
        generatedAtMillis: Long,
        nowMillis: Long,
        ttlMillis: Long = CACHE_TTL_MILLIS
    ): Boolean {
        if (generatedAtMillis <= 0L) return false
        if (generatedAtMillis - nowMillis > CLOCK_SKEW_TOLERANCE_MILLIS) return false
        return (nowMillis - generatedAtMillis) <= ttlMillis
    }

    fun sceneContextSuffix(sceneKey: String): String? {
        val normalized = canonicalSceneKey(sceneKey)
        val firstPipe = normalized.indexOf('|')
        val secondPipe = if (firstPipe >= 0) normalized.indexOf('|', firstPipe + 1) else -1
        return if (secondPipe >= 0 && secondPipe + 1 < normalized.length) {
            normalized.substring(secondPipe + 1)
        } else {
            null
        }
    }

    fun matchesScene(
        entry: AiBackdropMetadata,
        targetSceneKey: String,
        latitude: Double?,
        longitude: Double?,
        nowMillis: Long,
        ttlMillis: Long = CACHE_TTL_MILLIS
    ): Boolean {
        if (!isWithinTtl(entry.generatedAtMillis, nowMillis, ttlMillis)) return false
        if (canonicalSceneKey(entry.sceneKey) == canonicalSceneKey(targetSceneKey)) {
            val eLat = entry.latitude
            val eLon = entry.longitude
            if (eLat != null && eLon != null && latitude != null && longitude != null) {
                return abs(eLat - latitude) <= CITY_REGION_TOLERANCE_DEG &&
                    abs(eLon - longitude) <= CITY_REGION_TOLERANCE_DEG
            }
            return true
        }
        return matchesTightLocalitySuffix(entry, targetSceneKey, latitude, longitude)
    }

    private fun matchesTightLocalitySuffix(
        entry: AiBackdropMetadata,
        targetSceneKey: String,
        latitude: Double?,
        longitude: Double?
    ): Boolean {
        val eLat = entry.latitude ?: return false
        val eLon = entry.longitude ?: return false
        if (latitude == null || longitude == null) return false
        val entrySuffix = sceneContextSuffix(entry.sceneKey) ?: return false
        val targetSuffix = sceneContextSuffix(targetSceneKey) ?: return false
        return entrySuffix == targetSuffix &&
            abs(eLat - latitude) <= TIGHT_LOCALITY_LAT_TOLERANCE_DEG &&
            abs(eLon - longitude) <= TIGHT_LOCALITY_LON_TOLERANCE_DEG
    }

    fun findReusableScene(
        entries: List<AiBackdropMetadata>,
        targetSceneKey: String,
        latitude: Double?,
        longitude: Double?,
        nowMillis: Long,
        ttlMillis: Long = CACHE_TTL_MILLIS,
        fileExists: (String) -> Boolean
    ): AiBackdropMetadata? {
        val canonicalTarget = canonicalSceneKey(targetSceneKey)
        val valid = entries.filter { entry ->
            entry.filePath.isNotBlank() &&
                fileExists(entry.filePath) &&
                isWithinTtl(entry.generatedAtMillis, nowMillis, ttlMillis)
        }
        val exactMatch = valid
            .filter { entry ->
                canonicalSceneKey(entry.sceneKey) == canonicalTarget &&
                    run {
                        val eLat = entry.latitude
                        val eLon = entry.longitude
                        if (eLat != null && eLon != null && latitude != null && longitude != null) {
                            abs(eLat - latitude) <= CITY_REGION_TOLERANCE_DEG &&
                                abs(eLon - longitude) <= CITY_REGION_TOLERANCE_DEG
                        } else {
                            true
                        }
                    }
            }
            .maxByOrNull { it.generatedAtMillis }

        if (exactMatch != null) return exactMatch

        return valid
            .filter { entry -> matchesTightLocalitySuffix(entry, targetSceneKey, latitude, longitude) }
            .maxByOrNull { it.generatedAtMillis }
    }

    fun pruneExpired(
        entries: List<AiBackdropMetadata>,
        nowMillis: Long,
        ttlMillis: Long = CACHE_TTL_MILLIS,
        maxEntries: Int = MAX_CACHED_SCENES,
        fileExists: (String) -> Boolean
    ): AiBackdropCachePruneResult {
        val kept = mutableListOf<AiBackdropMetadata>()
        val expiredOrMissing = mutableListOf<AiBackdropMetadata>()

        entries.forEach { entry ->
            if (entry.filePath.isNotBlank() &&
                fileExists(entry.filePath) &&
                isWithinTtl(entry.generatedAtMillis, nowMillis, ttlMillis)
            ) {
                kept += entry
            } else {
                expiredOrMissing += entry
            }
        }

        val deduplicated = kept
            .sortedByDescending { it.generatedAtMillis }
            .distinctBy { it.filePath }
            .sortedByDescending { it.effectiveLastUsedMillis }

        val retained = deduplicated.take(maxEntries)
        val retainedPaths = retained.map { it.filePath }.toSet()
        val evictedPaths = (expiredOrMissing + deduplicated.drop(maxEntries))
            .map { it.filePath }
            .filter { it.isNotBlank() && !retainedPaths.contains(it) }
            .distinct()

        return AiBackdropCachePruneResult(
            retained = retained,
            evictedFilePaths = evictedPaths
        )
    }

    fun mergeAndPruneCache(
        entries: List<AiBackdropMetadata>,
        incoming: AiBackdropMetadata,
        nowMillis: Long,
        ttlMillis: Long = CACHE_TTL_MILLIS,
        maxEntries: Int = MAX_CACHED_SCENES,
        fileExists: (String) -> Boolean
    ): AiBackdropCachePruneResult {
        val validExisting = mutableListOf<AiBackdropMetadata>()
        val deadExisting = mutableListOf<AiBackdropMetadata>()

        val canonicalIncoming = canonicalSceneKey(incoming.sceneKey)
        entries.forEach { existing ->
            val replacedSameScene = canonicalSceneKey(existing.sceneKey) == canonicalIncoming &&
                existing.filePath != incoming.filePath &&
                run {
                    val eLat = existing.latitude
                    val eLon = existing.longitude
                    val iLat = incoming.latitude
                    val iLon = incoming.longitude
                    if (eLat != null && eLon != null && iLat != null && iLon != null) {
                        abs(eLat - iLat) <= CITY_REGION_TOLERANCE_DEG &&
                            abs(eLon - iLon) <= CITY_REGION_TOLERANCE_DEG
                    } else {
                        true
                    }
                }
            if (replacedSameScene ||
                existing.filePath == incoming.filePath ||
                existing.filePath.isBlank() ||
                !fileExists(existing.filePath) ||
                !isWithinTtl(existing.generatedAtMillis, nowMillis, ttlMillis)
            ) {
                deadExisting += existing
            } else {
                validExisting += existing
            }
        }

        val combined = listOf(incoming) + validExisting.sortedByDescending { it.effectiveLastUsedMillis }
        val retained = combined.take(maxEntries)
        val retainedPaths = retained.map { it.filePath }.toSet()
        val evictedPaths = (deadExisting + combined.drop(maxEntries))
            .map { it.filePath }
            .filter { it.isNotBlank() && !retainedPaths.contains(it) }
            .distinct()

        return AiBackdropCachePruneResult(
            retained = retained,
            evictedFilePaths = evictedPaths
        )
    }

    /**
     * Picks the least-used reference landmark photo from [pool], avoiding [avoidImagePath]
     * and [avoidPhotoTitle] whenever the pool contains distinct local landmarks.
     */
    fun selectNextLandmarkReference(
        pool: List<LocalPlaceReference>,
        recentScenes: List<AiBackdropMetadata>,
        avoidImagePath: String?,
        avoidPhotoTitle: String? = null
    ): LocalPlaceReference? {
        if (pool.isEmpty()) return null
        if (pool.size == 1) return pool.first()

        val usageByPath = mutableMapOf<String, Int>()
        val usageByTitle = mutableMapOf<String, Int>()
        val lastUsedByPath = mutableMapOf<String, Long>()
        val lastUsedByTitle = mutableMapOf<String, Long>()

        recentScenes.forEach { scene ->
            scene.referenceImageUsed?.let { refPath ->
                usageByPath[refPath] = (usageByPath[refPath] ?: 0) + 1
                if (scene.generatedAtMillis > (lastUsedByPath[refPath] ?: 0L)) {
                    lastUsedByPath[refPath] = scene.generatedAtMillis
                }
            }
            scene.referencePhotoTitleUsed?.takeIf { it.isNotBlank() }?.let { refTitle ->
                usageByTitle[refTitle] = (usageByTitle[refTitle] ?: 0) + 1
                if (scene.generatedAtMillis > (lastUsedByTitle[refTitle] ?: 0L)) {
                    lastUsedByTitle[refTitle] = scene.generatedAtMillis
                }
            }
        }

        val preferredPool = pool.filterNot { ref ->
            (avoidImagePath != null && ref.imagePath == avoidImagePath) ||
                (!avoidPhotoTitle.isNullOrBlank() && ref.photoTitle == avoidPhotoTitle)
        }.ifEmpty { pool }

        return preferredPool.minWithOrNull(
            compareBy<LocalPlaceReference> { ref ->
                (usageByTitle[ref.photoTitle] ?: 0) + (usageByPath[ref.imagePath] ?: 0)
            }
                .thenBy { ref ->
                    maxOf(lastUsedByTitle[ref.photoTitle] ?: 0L, lastUsedByPath[ref.imagePath] ?: 0L)
                }
                .thenBy { pool.indexOf(it) }
        ) ?: pool.first()
    }
}

@Serializable
data class AiDailyGenerationUsage(
    val dateKey: String = "",
    val count: Int = 0
)

object AiDailyQuotaPolicy {
    const val DEFAULT_DAILY_AUTO_LIMIT = 30

    fun localDateKey(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate().toString()

    fun normalizedForDate(
        usage: AiDailyGenerationUsage,
        todayDateKey: String = localDateKey()
    ): AiDailyGenerationUsage = if (usage.dateKey == todayDateKey) {
        usage.copy(count = usage.count.coerceAtLeast(0))
    } else {
        AiDailyGenerationUsage(dateKey = todayDateKey, count = 0)
    }

    fun canGenerate(
        usage: AiDailyGenerationUsage,
        isManualRequest: Boolean,
        todayDateKey: String = localDateKey(),
        dailyAutoLimit: Int = DEFAULT_DAILY_AUTO_LIMIT
    ): Boolean {
        if (isManualRequest) return true
        val normalized = normalizedForDate(usage, todayDateKey)
        return normalized.count < dailyAutoLimit
    }

    fun recordGeneration(
        usage: AiDailyGenerationUsage,
        todayDateKey: String = localDateKey()
    ): AiDailyGenerationUsage {
        val normalized = normalizedForDate(usage, todayDateKey)
        return normalized.copy(count = normalized.count + 1)
    }
}

sealed interface AiGenerationStatus {
    data object Idle : AiGenerationStatus
    data class Generating(val contextSummaryPtBr: String) : AiGenerationStatus
    data class Ready(val metadata: AiBackdropMetadata) : AiGenerationStatus
    data object MissingApiKey : AiGenerationStatus
    data class DailyAutoLimitReached(val usedCount: Int, val limit: Int) : AiGenerationStatus
    data class Error(val message: String) : AiGenerationStatus
}

object AiScenePromptBuilder {

    const val SCENE_KEY_VERSION = "v3"

    fun weatherBucket(weatherId: Int, cloudCoverage: Int = 0): String {
        return when {
            weatherId in 200..232 -> "THUNDERSTORM"
            weatherId in 300..321 || weatherId in 500..599 -> "RAIN"
            weatherId in 600..699 -> "SNOW"
            weatherId in 701..781 -> "MIST"
            weatherId in 801..804 -> "CLOUDY"
            else -> "CLEAR"
        }
    }

    fun skyPhaseLabelPtBr(phase: SkyPhase): String {
        return when (phase) {
            SkyPhase.DAWN -> "Amanhecer"
            SkyPhase.DAY -> "Dia"
            SkyPhase.SUNSET -> "Entardecer"
            SkyPhase.NIGHT -> "Noite"
        }
    }

    fun skyPhaseLabel(phase: SkyPhase, locale: Locale = Locale.getDefault()): String {
        if (isPortuguese(locale)) return skyPhaseLabelPtBr(phase)
        return when (phase) {
            SkyPhase.DAWN -> "Dawn"
            SkyPhase.DAY -> "Day"
            SkyPhase.SUNSET -> "Sunset"
            SkyPhase.NIGHT -> "Night"
        }
    }

    fun buildSceneKey(
        weather: WeatherSnapshot,
        phase: SkyPhase,
        season: SeasonPtBr,
        style: AiVisualStyle
    ): String {
        val bucket = weatherBucket(weather.weatherId, weather.cloudCoveragePercent)
        val citySlug = weather.cityName.trim().lowercase()
        val countrySlug = weather.countryCode.trim().lowercase()
        return "$citySlug|$countrySlug|${season.name}|${phase.name}|$bucket|${style.name}|$SCENE_KEY_VERSION"
    }

    fun buildContextSummaryPtBr(
        weather: WeatherSnapshot,
        phase: SkyPhase,
        season: SeasonPtBr,
        locale: Locale = Locale.getDefault()
    ): String {
        val locality = if (weather.countryCode.isNotBlank()) {
            "${weather.cityName}, ${weather.countryCode}"
        } else {
            weather.cityName
        }
        return "$locality • ${season.label(locale)} • ${skyPhaseLabel(phase, locale)} (${weather.weatherDescription.lowercase()})"
    }

    fun buildPrompt(
        weather: WeatherSnapshot,
        phase: SkyPhase,
        season: SeasonPtBr,
        style: AiVisualStyle,
        placeGrounding: LocalPlaceGrounding? = null,
        forceVarietyCue: Boolean = false
    ): String {
        val fallbackLocality = if (weather.countryCode.isNotBlank()) {
            "${weather.cityName}, ${weather.countryCode}"
        } else {
            weather.cityName
        }
        val locality = placeGrounding?.placeDisplayName?.takeIf { it.isNotBlank() } ?: fallbackLocality

        val climateZone = when {
            abs(weather.latitude) < 23.5 -> "tropical climate zone"
            abs(weather.latitude) < 40.0 -> "subtropical/warm temperate climate zone"
            abs(weather.latitude) < 60.0 -> "temperate climate zone"
            else -> "high-latitude subpolar climate zone"
        }

        val phaseLighting = when (phase) {
            SkyPhase.DAWN -> "early dawn twilight, soft rose-amber horizon glow breaking through deep indigo upper sky, gentle morning mist"
            SkyPhase.DAY -> if (weather.cloudCoveragePercent > 75) {
                "diffused overcast daylight, soft atmospheric slate cloud light"
            } else {
                "crisp natural daylight, expansive luminous sky, clear atmospheric perspective"
            }
            SkyPhase.SUNSET -> "golden hour sunset, dramatic burnt amber, coral and violet sky reflections across architecture and landscape"
            SkyPhase.NIGHT -> "deep nocturnal ambiance, midnight indigo sky, subtle warm indoor and street lights reflecting weather surfaces"
        }

        val weatherAtmosphere = when {
            weather.weatherId in 200..232 -> "dramatic thunderstorm clouds, wet reflective streets and rooftops, electric atmospheric tension"
            weather.weatherId in 502..504 || weather.weatherId == 522 || weather.weatherId == 531 -> "heavy rainstorm, glistening wet surfaces, moody rain-veiled skyline and damp foliage"
            weather.weatherId in 300..321 || weather.weatherId in 500..599 -> "steady rainfall, glistening damp reflective tarmac and rooftops, moody soft rain atmosphere"
            weather.weatherId in 600..699 -> "snowfall dusting rooftops, trees and streets, serene winter precipitation"
            weather.weatherId in 701..781 -> "soft atmospheric mist and low-lying haze drifting through the local streets and hillsides"
            weather.weatherId in 803..804 -> "thick layered overcast cloud canopy with moody diffused sky tones"
            weather.weatherId in 801..802 -> "sculpted cumulus clouds drifting across an expansive sky"
            else -> "crystal clear transparent sky with clean atmospheric visibility"
        }

        val tempRounded = weather.tempCelsius.roundToInt()
        val windKmh = (weather.windSpeedMs * 3.6).roundToInt()
        val elevationHint = weather.extendedMetrics?.elevationMeters?.let { ", elevation ${it.roundToInt()} m" }.orEmpty()
        val snowDepthHint = weather.extendedMetrics?.snowDepthCm
            ?.takeIf { it >= 0.5 }
            ?.let { ", accumulated snow depth ${"%.0f".format(it)} cm on the ground" }
            .orEmpty()

        val hasRefPhoto = !placeGrounding?.referenceImagePath.isNullOrBlank()
        val architecturalBrief = placeGrounding?.architecturalBrief?.takeIf { it.isNotBlank() }

        return buildString {
            append("${style.promptDirective} ")
            if (hasRefPhoto) {
                append("Subject & Faithful Local Blueprint: Use the attached real photograph of $locality as the exact architectural, roofline, street layout, and geographic reference. Preserve the real local buildings, window proportions, stone walls/facades, road geometry, hills, and neighborhood character accurately. ")
                if (architecturalBrief != null) {
                    append("Location character: $architecturalBrief ")
                }
                append("Cleanly remove all painted wall lettering, shop/pub signs, street signs, logos, traffic light poles, modern parked vehicles, and clutter so there is ZERO text anywhere. ")
            } else {
                append("Subject: Authentic wide 16:9 panoramic view of $locality ($climateZone, ${"%.4f".format(weather.latitude)}°, ${"%.4f".format(weather.longitude)}°$elevationHint). ")
                if (architecturalBrief != null) {
                    append("Real local setting & architecture: $architecturalBrief ")
                } else {
                    append("Depict authentic vernacular neighborhood architecture, realistic streets, native trees and horizon topography of this exact place without fantasy landmarks, Alps steeples, or unrelated canals. ")
                }
            }
            append("Season: ${season.englishName} (${season.visualCues}). ")
            append("Time of day lighting: $phaseLighting. ")
            append("Current weather: ${weather.weatherDescription} (${weather.weatherMain}), $weatherAtmosphere, temperature ${tempRounded}°C, humidity ${weather.humidityPercent}%, wind ${windKmh} km/h, cloud cover ${weather.cloudCoveragePercent}%$snowDepthHint. ")
            append("Render strictly in the specified visual medium (${style.labelEn}) from foreground to sky. ")
            if (forceVarietyCue) {
                append("Choose a fresh perspective, distinct local landmark angle, and varied streetscape composition. ")
            }
            append("Strictly NO text, NO letters, NO numbers, NO signage, NO clocks, NO UI overlays, NO watermarks, NO borders. ")
            append("Compose cleanly with atmospheric depth suitable as a smart display wallpaper.")
        }
    }
}
