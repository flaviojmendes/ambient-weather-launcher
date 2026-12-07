package com.ambient.weatherlauncher.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

enum class StudioOrganizeMode {
    SMART_FOLDERS,
    WORK_AND_FOCUS,
    DAILY_ESSENTIALS,
    CUSTOM_PROMPT
}

enum class StudioBackendKind {
    GEMINI_NANO_ON_DEVICE,
    GEMINI_NANO_DOWNLOADABLE,
    GEMINI_NANO_DOWNLOADING,
    LOCAL_SMART_FALLBACK
}

enum class StudioNanoAvailabilityState {
    CHECKING,
    AVAILABLE,
    DOWNLOADABLE,
    DOWNLOADING,
    UNAVAILABLE
}

sealed interface StudioNanoDownloadState {
    data object Idle : StudioNanoDownloadState
    data class Started(val totalBytes: Long) : StudioNanoDownloadState
    data class InProgress(val downloadedBytes: Long, val totalBytes: Long) : StudioNanoDownloadState
    data object Completed : StudioNanoDownloadState
    data class Failed(val message: String) : StudioNanoDownloadState
}

data class IndexedStudioApp(
    val index: Int,
    val app: LaunchableApp,
    val launchCount: Int
)

data class StudioFolderDraft(
    val name: String,
    val appKeys: List<String>,
    val accentHex: Long
)

data class StudioOrganizePlan(
    val mode: StudioOrganizeMode,
    val targetPageId: String,
    val summary: String,
    val folders: List<StudioFolderDraft>,
    val canvasAppKeys: List<String>,
    val backendUsed: StudioBackendKind,
    val fallbackReason: String? = null,
    val generatedAtMillis: Long = System.currentTimeMillis()
)

data class StudioOrganizerUiState(
    val availability: StudioNanoAvailabilityState = StudioNanoAvailabilityState.CHECKING,
    val downloadState: StudioNanoDownloadState = StudioNanoDownloadState.Idle,
    val modelName: String = "",
    val isGenerating: Boolean = false,
    val pendingPlan: StudioOrganizePlan? = null,
    val errorMessage: String? = null,
    val canUndo: Boolean = false,
    val lastTransition: StudioLayoutTransitionEvent? = null
) {
    val activeBackendKind: StudioBackendKind
        get() = when (availability) {
            StudioNanoAvailabilityState.AVAILABLE -> StudioBackendKind.GEMINI_NANO_ON_DEVICE
            StudioNanoAvailabilityState.DOWNLOADABLE -> StudioBackendKind.GEMINI_NANO_DOWNLOADABLE
            StudioNanoAvailabilityState.DOWNLOADING -> StudioBackendKind.GEMINI_NANO_DOWNLOADING
            StudioNanoAvailabilityState.CHECKING,
            StudioNanoAvailabilityState.UNAVAILABLE -> StudioBackendKind.LOCAL_SMART_FALLBACK
        }
}

@Serializable
private data class NanoOrganizePayload(
    val summary: String? = null,
    val pins: List<Int> = emptyList(),
    val folders: List<NanoFolderPayload> = emptyList()
)

@Serializable
private data class NanoFolderPayload(
    val name: String = "",
    val ids: List<Int> = emptyList(),
    @SerialName("color")
    val color: String? = null
)

object StudioAiOrganizerEngine {

    private const val MAX_CANVAS_APPS = 12
    private const val MAX_FOLDERS = 10
    private const val MAX_CHUNK_SIZE = 32
    private const val MAX_AI_APP_CANDIDATES = 128

    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val ACCENT_PALETTE: Map<String, Long> = linkedMapOf(
        "sky" to 0xFF56CCF2L,
        "warm" to 0xFFF59E0BL,
        "amber" to 0xFFF59E0BL,
        "pink" to 0xFFF472B6L,
        "rose" to 0xFFF472B6L,
        "green" to 0xFF4ADE80L,
        "mint" to 0xFF4ADE80L,
        "violet" to 0xFFA78BFAL,
        "purple" to 0xFFA78BFAL,
        "blue" to 0xFF60A5FAL,
        "cyan" to 0xFF22D3EEL
    )

    private val CYCLING_ACCENTS: List<Long> = listOf(
        0xFF56CCF2L,
        0xFF4ADE80L,
        0xFFF472B6L,
        0xFFF59E0BL,
        0xFFA78BFAL,
        0xFF60A5FAL,
        0xFF22D3EEL
    )

    private enum class SemanticBucket(
        val id: String,
        val titleEn: String,
        val titlePtBr: String,
        val accentHex: Long,
        val tokens: Set<String>
    ) {
        AI_DEV(
            id = "ai_dev",
            titleEn = "AI & Dev",
            titlePtBr = "IA e Dev",
            accentHex = 0xFFA78BFAL,
            tokens = setOf(
                "gemini", "chatgpt", "openai", "claude", "perplexity", "copilot", "bard",
                "github", "gitlab", "termux", "vscode", "android studio", "postman", "docker",
                "adb", "tailscale", "wireguard", "ssh"
            )
        ),
        FINANCE_BANKING(
            id = "finance",
            titleEn = "Finance & Banks",
            titlePtBr = "Finanças e Bancos",
            accentHex = 0xFF4ADE80L,
            tokens = setOf(
                "bank", "banco", "nubank", "inter", "itau", "itaú", "bradesco", "santander",
                "c6bank", "com.c6bank", "banco do brasil", "br.com.bb", "com.bb.", "caixa",
                "picpay", "mercadopago", "mercado pago", "paypal", "wise", "revolut", "stripe",
                "wallet", "carteira", "xp", "btg", "nomad", "robinhood", "coinbase", "binance",
                "venmo", "cashapp", "splitwise"
            )
        ),
        WORK_MAIL(
            id = "work",
            titleEn = "Work & Mail",
            titlePtBr = "Trabalho e E-mail",
            accentHex = 0xFF56CCF2L,
            tokens = setOf(
                "gmail", "outlook", "mail", "spark", "proton", "calendar", "agenda", "meet",
                "zoom", "teams", "slack", "notion", "obsidian", "trello", "jira", "asana",
                "linear", "figma", "docs", "sheets", "slides", "drive", "dropbox", "onedrive",
                "keep", "notes", "notas", "tasks", "todo", "office", "acrobat", "pdf", "authenticator"
            )
        ),
        SOCIAL_CHAT(
            id = "social",
            titleEn = "Social & Chat",
            titlePtBr = "Social e Mensagens",
            accentHex = 0xFF60A5FAL,
            tokens = setOf(
                "whatsapp", "telegram", "signal", "discord", "instagram", "threads", "facebook",
                "messenger", "linkedin", "reddit", "twitter", "com.x.android", "bluesky", "mastodon",
                "snapchat", "wechat", "messages", "mensagens", "phone", "telefone", "contacts"
            )
        ),
        TRAVEL_MAPS(
            id = "travel",
            titleEn = "Travel & Maps",
            titlePtBr = "Viagem e Mapas",
            accentHex = 0xFF22D3EEL,
            tokens = setOf(
                "maps", "waze", "uber", "99", "lyft", "grab", "moovit", "transit", "citymapper",
                "airbnb", "booking", "expedia", "tripadvisor", "flight", "latam", "azul", "gol",
                "united", "delta", "ryanair", "earth", "compass", "parking", "tesla", "waze"
            )
        ),
        MEDIA_PLAY(
            id = "media",
            titleEn = "Media & Music",
            titlePtBr = "Mídia e Música",
            accentHex = 0xFFF472B6L,
            tokens = setOf(
                "spotify", "youtube", "yt music", "music", "música", "netflix", "prime video",
                "disney", "max", "hbo", "apple tv", "twitch", "vlc", "plex", "audible",
                "pocket casts", "podcasts", "soundcloud", "deezer", "tidal", "tiktok", "kino"
            )
        ),
        PHOTO_CAMERA(
            id = "photo",
            titleEn = "Photo & Camera",
            titlePtBr = "Foto e Câmera",
            accentHex = 0xFFF59E0BL,
            tokens = setOf(
                "camera", "câmera", "photos", "fotos", "gallery", "galeria", "lightroom",
                "snapseed", "vsco", "capcut", "inshot", "canva", "recorder", "gravador"
            )
        ),
        SHOPPING_FOOD(
            id = "shop",
            titleEn = "Shop & Delivery",
            titlePtBr = "Compras e Delivery",
            accentHex = 0xFFF59E0BL,
            tokens = setOf(
                "amazon", "mercado livre", "mercadolivre", "shopee", "aliexpress", "shein",
                "magalu", "ifood", "ubereats", "uber eats", "doordash", "rappi", "zé delivery",
                "starbucks", "mcdonald", "ebay", "etsy", "walmart", "target"
            )
        ),
        HEALTH_FIT(
            id = "health",
            titleEn = "Health & Fitness",
            titlePtBr = "Saúde e Fitness",
            accentHex = 0xFF4ADE80L,
            tokens = setOf(
                "health", "saúde", "fit", "strava", "garmin", "nike", "adidas", "peloton",
                "myfitnesspal", "whoop", "oura", "sleep", "meditation", "calm", "headspace",
                "alltrails", "gym", "wellhub", "gympass"
            )
        ),
        GAMES(
            id = "games",
            titleEn = "Games",
            titlePtBr = "Jogos",
            accentHex = 0xFFA78BFAL,
            tokens = setOf(
                "game", "jogo", "chess", "minecraft", "roblox", "steam", "xbox", "playstation",
                "nintendo", "brawl", "clash", "genshin", "pokemon", "pokémon", "sudoku", "wordle"
            )
        ),
        UTILITIES(
            id = "tools",
            titleEn = "System & Tools",
            titlePtBr = "Sistema e Ferramentas",
            accentHex = 0xFF56CCF2L,
            tokens = setOf(
                "settings", "configurações", "files", "arquivos", "clock", "relógio",
                "calculator", "calculadora", "weather", "clima", "browser", "chrome", "firefox",
                "brave", "edge", "1password", "bitwarden", "keepass", "home", "smartthings", "alexa"
            )
        )
    }

    /**
     * Sorts and numbers apps stably for prompt-compact indexing (`most used` -> alphabetical).
     */
    fun indexAppsForOrganizing(
        apps: List<LaunchableApp>,
        usageStats: Map<String, AppUsageStat>,
        maxApps: Int = MAX_AI_APP_CANDIDATES
    ): List<IndexedStudioApp> {
        return apps
            .distinctBy { it.stableKey }
            .sortedWith(
                compareByDescending<LaunchableApp> { usageStats[it.stableKey]?.launchCount ?: 0 }
                    .thenBy { it.label.lowercase(Locale.ROOT) }
            )
            .take(maxApps)
            .mapIndexed { index, app ->
                IndexedStudioApp(
                    index = index,
                    app = app,
                    launchCount = usageStats[app.stableKey]?.launchCount ?: 0
                )
            }
    }

    /**
     * Splits indexed apps into compact token-safe chunks for Gemini Nano inference.
     */
    fun chunkIndexedApps(
        indexedApps: List<IndexedStudioApp>,
        chunkSize: Int = MAX_CHUNK_SIZE
    ): List<List<IndexedStudioApp>> {
        if (indexedApps.isEmpty()) return emptyList()
        return indexedApps.chunked(chunkSize.coerceAtLeast(8))
    }

    /**
     * Builds a tight, schema-enforced prompt for Gemini Nano with short numeric IDs
     * instead of verbose Android package names to preserve on-device token budget.
     */
    fun buildStudioOrganizePrompt(
        chunk: List<IndexedStudioApp>,
        mode: StudioOrganizeMode,
        customInstruction: String,
        ptBr: Boolean,
        batchIndex: Int,
        batchCount: Int,
        existingFolderNames: List<String>
    ): String {
        val languageName = if (ptBr) "Portuguese (pt-BR)" else "English"
        val goal = when (mode) {
            StudioOrganizeMode.SMART_FOLDERS ->
                "Group these apps into 3 to 6 clean, cohesive thematic folders and pick up to 6 daily-driver pin IDs."
            StudioOrganizeMode.WORK_AND_FOCUS ->
                "Prioritize deep work: group Work/Mail/Docs/AI/Tools cleanly into focus folders, put entertainment/games into a secondary Leisure folder, and pick work-essential pin IDs."
            StudioOrganizeMode.DAILY_ESSENTIALS ->
                "Create a minimalist layout: keep only up to 4 compact essential folders using high-utility apps and pick up to 8 top-used pin IDs."
            StudioOrganizeMode.CUSTOM_PROMPT ->
                "Follow this user instruction strictly: \"${customInstruction.trim().take(240)}\"."
        }

        val reuseHint = if (existingFolderNames.isNotEmpty()) {
            "Prefer reusing these folder names when apps fit: ${existingFolderNames.joinToString(", ")}."
        } else ""

        val appCatalog = chunk.joinToString("\n") { entry ->
            val catCode = entry.app.category.name.take(4)
            val usageTag = if (entry.launchCount > 0) "*${entry.launchCount}" else ""
            val safeLabel = entry.app.label.replace("|", " ").replace("\n", " ").take(26)
            "${entry.index}|$safeLabel|$catCode$usageTag"
        }

        return buildString {
            appendLine("You organize apps on an Android Studio workspace. Respond with ONLY minified single-line JSON (NO markdown fences, NO newlines, NO indentation).")
            appendLine("Output language for folder names and summary: $languageName.")
            appendLine("Batch ${batchIndex + 1}/$batchCount. $goal")
            if (reuseHint.isNotBlank()) appendLine(reuseHint)
            appendLine("Colors allowed: sky, warm, pink, green, violet, blue, cyan.")
            appendLine("""Schema: {"summary":"short 1-line summary","pins":[0,1],"folders":[{"name":"Folder Name","color":"sky","ids":[2,3]}]}""")
            appendLine("Rules: Use ONLY integer IDs listed below. Never invent IDs. Avoid 1-app folders unless matching user request.")
            appendLine("Apps (id|name|cat*launches):")
            append(appCatalog)
        }
    }

    /**
     * Parses one or more Gemini Nano text responses into a strictly validated [StudioOrganizePlan],
     * automatically discarding hallucinated indices, deduplicating across batches, and resolving valid keys.
     */
    fun parseGeminiStudioPlanResponses(
        rawResponses: List<String>,
        indexedApps: List<IndexedStudioApp>,
        mode: StudioOrganizeMode,
        targetPageId: String,
        ptBr: Boolean
    ): StudioOrganizePlan? {
        if (indexedApps.isEmpty() || rawResponses.isEmpty()) return null
        val appsByIndex = indexedApps.associateBy { it.index }

        val mergedPins = linkedSetOf<String>()
        val mergedFoldersByKey = linkedMapOf<String, MutablePair>()
        val summaries = mutableListOf<String>()

        rawResponses.forEach { raw ->
            val parsed = decodeSingleNanoResponse(raw) ?: return@forEach
            parsed.summary?.trim()?.takeIf { it.isNotBlank() }?.let { summaries += it }

            parsed.pins.forEach { idx ->
                appsByIndex[idx]?.let { entry ->
                    if (mergedPins.size < MAX_CANVAS_APPS) {
                        mergedPins += entry.app.stableKey
                    }
                }
            }

            parsed.folders.forEach { folder ->
                val cleanName = folder.name.trim().take(28)
                if (cleanName.isBlank()) return@forEach
                val validKeys = folder.ids
                    .mapNotNull { appsByIndex[it]?.app?.stableKey }
                    .distinct()
                if (validKeys.isEmpty()) return@forEach

                val normKey = cleanName.lowercase(Locale.ROOT)
                val existing = mergedFoldersByKey[normKey]
                if (existing == null) {
                    val accent = resolveAccentHex(folder.color, mergedFoldersByKey.size)
                    mergedFoldersByKey[normKey] = MutablePair(
                        displayName = cleanName,
                        accentHex = accent,
                        appKeys = validKeys.toCollection(linkedSetOf())
                    )
                } else {
                    existing.appKeys.addAll(validKeys)
                }
            }
        }

        // Deduplicate app keys across folders (first folder wins) and drop empties
        val usedInFolders = hashSetOf<String>()
        val cleanFolders = mutableListOf<StudioFolderDraft>()
        mergedFoldersByKey.values.forEachIndexed { idx, bucket ->
            val uniqueForFolder = bucket.appKeys.filter { usedInFolders.add(it) }
            if (uniqueForFolder.isNotEmpty() && cleanFolders.size < MAX_FOLDERS) {
                cleanFolders += StudioFolderDraft(
                    name = bucket.displayName,
                    appKeys = uniqueForFolder,
                    accentHex = bucket.accentHex.takeIf { it != 0L } ?: CYCLING_ACCENTS[idx % CYCLING_ACCENTS.size]
                )
            }
        }

        if (cleanFolders.isEmpty() && mergedPins.isEmpty()) return null

        // Ensure canvas pins aren't empty if the model put everything into folders
        if (mergedPins.isEmpty()) {
            indexedApps
                .take(8)
                .mapTo(mergedPins) { it.app.stableKey }
        }

        val summary = summaries.firstOrNull() ?: if (ptBr) {
            "${cleanFolders.size} pastas e ${mergedPins.size} atalhos organizados pelo Gemini Nano"
        } else {
            "Gemini Nano organized ${cleanFolders.size} folders & ${mergedPins.size} studio shortcuts"
        }

        return StudioOrganizePlan(
            mode = mode,
            targetPageId = targetPageId,
            summary = summary,
            folders = cleanFolders,
            canvasAppKeys = mergedPins.take(MAX_CANVAS_APPS),
            backendUsed = StudioBackendKind.GEMINI_NANO_ON_DEVICE
        )
    }

    /**
     * Deterministic, zero-network local organizer used as an automatic fallback
     * on devices without AICore (e.g. Galaxy Tab) or while Nano isn't ready yet.
     */
    fun buildLocalSmartStudioPlan(
        apps: List<LaunchableApp>,
        usageStats: Map<String, AppUsageStat>,
        mode: StudioOrganizeMode,
        customInstruction: String = "",
        targetPageId: String,
        ptBr: Boolean,
        fallbackReason: String? = null
    ): StudioOrganizePlan {
        if (apps.isEmpty()) {
            return StudioOrganizePlan(
                mode = mode,
                targetPageId = targetPageId,
                summary = if (ptBr) "Nenhum app encontrado para organizar" else "No installed apps found to organize",
                folders = emptyList(),
                canvasAppKeys = emptyList(),
                backendUsed = StudioBackendKind.LOCAL_SMART_FALLBACK,
                fallbackReason = fallbackReason
            )
        }

        val indexed = indexAppsForOrganizing(apps, usageStats, maxApps = apps.size)
        val bucketMap = linkedMapOf<SemanticBucket, MutableList<LaunchableApp>>()
        SemanticBucket.entries.forEach { bucketMap[it] = mutableListOf() }

        indexed.forEach { entry ->
            val bucket = classifySemanticBucket(entry.app)
            bucketMap.getValue(bucket).add(entry.app)
        }

        val queryLower = customInstruction.trim().lowercase(Locale.ROOT)
        val focusedBuckets = resolveRequestedBuckets(queryLower)

        val orderedBuckets = when {
            mode == StudioOrganizeMode.CUSTOM_PROMPT && focusedBuckets.isNotEmpty() -> {
                focusedBuckets + SemanticBucket.entries.filterNot { it in focusedBuckets }
            }
            mode == StudioOrganizeMode.WORK_AND_FOCUS -> listOf(
                SemanticBucket.WORK_MAIL,
                SemanticBucket.AI_DEV,
                SemanticBucket.FINANCE_BANKING,
                SemanticBucket.UTILITIES,
                SemanticBucket.TRAVEL_MAPS,
                SemanticBucket.SOCIAL_CHAT,
                SemanticBucket.HEALTH_FIT,
                SemanticBucket.MEDIA_PLAY,
                SemanticBucket.GAMES
            )
            mode == StudioOrganizeMode.DAILY_ESSENTIALS -> listOf(
                SemanticBucket.WORK_MAIL,
                SemanticBucket.SOCIAL_CHAT,
                SemanticBucket.FINANCE_BANKING,
                SemanticBucket.TRAVEL_MAPS,
                SemanticBucket.MEDIA_PLAY
            )
            else -> SemanticBucket.entries.toList()
        }

        val minFolderSize = if (mode == StudioOrganizeMode.DAILY_ESSENTIALS) 2 else 1
        val maxFoldersForMode = when (mode) {
            StudioOrganizeMode.DAILY_ESSENTIALS -> 5
            else -> MAX_FOLDERS
        }

        val folders = orderedBuckets
            .mapNotNull { bucket ->
                val list = bucketMap[bucket].orEmpty()
                if (list.size < minFolderSize) return@mapNotNull null
                StudioFolderDraft(
                    name = if (ptBr) bucket.titlePtBr else bucket.titleEn,
                    appKeys = list.take(18).map { it.stableKey },
                    accentHex = bucket.accentHex
                )
            }
            .take(maxFoldersForMode)

        val canvasAppCount = when (mode) {
            StudioOrganizeMode.DAILY_ESSENTIALS -> 8
            StudioOrganizeMode.WORK_AND_FOCUS -> 8
            else -> 8
        }

        val pinnedCandidates = when {
            mode == StudioOrganizeMode.CUSTOM_PROMPT && focusedBuckets.isNotEmpty() -> {
                val matching = focusedBuckets.flatMap { bucketMap[it].orEmpty() }
                (matching + indexed.map { it.app }).distinctBy { it.stableKey }
            }
            mode == StudioOrganizeMode.WORK_AND_FOCUS -> {
                val workApps = indexed.filter {
                    val b = classifySemanticBucket(it.app)
                    b == SemanticBucket.WORK_MAIL || b == SemanticBucket.AI_DEV || b == SemanticBucket.FINANCE_BANKING
                }.map { it.app }
                (workApps + indexed.map { it.app }).distinctBy { it.stableKey }
            }
            else -> indexed.map { it.app }
        }.take(canvasAppCount).map { it.stableKey }

        val summary = if (ptBr) {
            "Organização inteligente: ${folders.size} pastas temáticas e ${pinnedCandidates.size} atalhos principais"
        } else {
            "Smart Engine built ${folders.size} themed folders & ${pinnedCandidates.size} quick-launch icons"
        }

        return StudioOrganizePlan(
            mode = mode,
            targetPageId = targetPageId,
            summary = summary,
            folders = folders,
            canvasAppKeys = pinnedCandidates,
            backendUsed = StudioBackendKind.LOCAL_SMART_FALLBACK,
            fallbackReason = fallbackReason
        )
    }

    /**
     * Applies [plan] safely onto [workspace] target page, preserving all user weather widgets,
     * built-in command widgets, and native Android widgets, and calls [DrawerWorkspaceDefaults.tidyPageLayout]
     * so nothing ever overlaps.
     */
    fun applyStudioOrganizePlan(
        workspace: DrawerWorkspaceConfig,
        plan: StudioOrganizePlan,
        installedAppsByKey: Map<String, LaunchableApp>
    ): DrawerWorkspaceConfig {
        val targetExists = workspace.pages.any { it.id == plan.targetPageId }
        val resolvedTargetId = if (targetExists) plan.targetPageId else workspace.activePageId

        val updatedPages = workspace.pages.map { page ->
            if (page.id != resolvedTargetId) return@map page

            val existingAppsByKey = page.apps.associateBy { it.stableAppKey }
            val nextApps = plan.canvasAppKeys
                .mapNotNull { key ->
                    installedAppsByKey[key] ?: return@mapNotNull null
                    key
                }
                .distinct()
                .take(MAX_CANVAS_APPS)
                .mapIndexed { idx, key ->
                    val existing = existingAppsByKey[key]
                    val pkg = installedAppsByKey.getValue(key).packageName
                    val act = installedAppsByKey.getValue(key).activityName
                    existing ?: DrawerAppItem(
                        id = "ai_app_${idx}_${pkg.takeLast(8)}_${plan.generatedAtMillis % 10000}",
                        packageName = pkg,
                        activityName = act,
                        xFraction = 0.35f,
                        yFraction = 0.08f
                    )
                }

            val existingFoldersByName = page.folders.associateBy { it.name.trim().lowercase(Locale.ROOT) }
            val nextFolders = plan.folders
                .mapIndexedNotNull { idx, draft ->
                    val validKeys = draft.appKeys.filter { installedAppsByKey.containsKey(it) }.distinct()
                    if (validKeys.isEmpty()) return@mapIndexedNotNull null
                    val reuse = existingFoldersByName[draft.name.trim().lowercase(Locale.ROOT)]
                    DrawerFolderItem(
                        id = reuse?.id ?: "ai_folder_${idx}_${plan.generatedAtMillis % 10000}",
                        name = draft.name,
                        xFraction = 0.35f + (idx % 3) * 0.14f,
                        yFraction = 0.60f,
                        appKeys = validKeys,
                        accentHex = draft.accentHex
                    )
                }

            val updatedPage = page.copy(
                apps = nextApps,
                folders = nextFolders
            )
            DrawerWorkspaceDefaults.tidyPageLayout(updatedPage)
        }

        return workspace.copy(
            pages = updatedPages,
            activePageId = resolvedTargetId
        )
    }

    private data class MutablePair(
        val displayName: String,
        val accentHex: Long,
        val appKeys: LinkedHashSet<String>
    )

    private fun decodeSingleNanoResponse(raw: String): NanoOrganizePayload? {
        val cleaned = raw
            .replace("```json", "", ignoreCase = true)
            .replace("```", "")
            .trim()
        val jsonSlice = extractFirstJsonObject(cleaned)
        if (jsonSlice != null) {
            runCatching {
                lenientJson.decodeFromString(NanoOrganizePayload.serializer(), jsonSlice)
            }.getOrNull()?.let { return it }
        }
        return parseLineFallbackFormat(cleaned)
    }

    private fun extractFirstJsonObject(text: String): String? {
        val start = text.indexOf('{')
        if (start < 0) return null
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until text.length) {
            val ch = text[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inString) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (ch == '{') depth++
                else if (ch == '}') {
                    depth--
                    if (depth == 0) return text.substring(start, i + 1)
                }
            }
        }
        return null
    }

    /**
     * Graceful fallback parser if Gemini Nano answers in simple line bullets like:
     * `FOLDER: Finance | 2, 5, 9` or `Finance: 2, 5, 9`.
     */
    private fun parseLineFallbackFormat(text: String): NanoOrganizePayload? {
        val folders = mutableListOf<NanoFolderPayload>()
        val pins = mutableListOf<Int>()
        val numberRegex = Regex("""\d+""")

        text.lines().forEach { line ->
            val trimmed = line.trim().trimStart('-', '*', '•', ' ')
            if (trimmed.isBlank()) return@forEach
            val sepIdx = trimmed.indexOfAny(charArrayOf(':', '|', '='))
            if (sepIdx <= 0) return@forEach

            val rawHead = trimmed.substring(0, sepIdx)
                .removePrefix("FOLDER")
                .removePrefix("Folder")
                .trim(' ', ':', '|', '=', '"')
            val tail = trimmed.substring(sepIdx + 1)
            val ids = numberRegex.findAll(tail).mapNotNull { it.value.toIntOrNull() }.toList()
            if (ids.isEmpty()) return@forEach

            if (rawHead.equals("pins", ignoreCase = true) || rawHead.equals("pin", ignoreCase = true)) {
                pins.addAll(ids)
            } else if (rawHead.length in 2..28) {
                folders += NanoFolderPayload(name = rawHead, ids = ids)
            }
        }

        return if (folders.isNotEmpty() || pins.isNotEmpty()) {
            NanoOrganizePayload(pins = pins, folders = folders)
        } else null
    }

    private fun resolveAccentHex(colorToken: String?, index: Int): Long {
        val key = colorToken?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return ACCENT_PALETTE[key] ?: CYCLING_ACCENTS[index % CYCLING_ACCENTS.size]
    }

    private fun classifySemanticBucket(app: LaunchableApp): SemanticBucket {
        val haystack = "${app.label} ${app.packageName}".lowercase(Locale.ROOT)
        SemanticBucket.entries.forEach { bucket ->
            if (bucket != SemanticBucket.UTILITIES && bucket.tokens.any { token -> haystack.contains(token) }) {
                return bucket
            }
        }
        if (SemanticBucket.UTILITIES.tokens.any { token -> haystack.contains(token) }) {
            return SemanticBucket.UTILITIES
        }
        return when (app.category) {
            AppCategory.PRODUCTIVITY -> SemanticBucket.WORK_MAIL
            AppCategory.COMMUNICATION -> SemanticBucket.SOCIAL_CHAT
            AppCategory.INTERNET -> SemanticBucket.TRAVEL_MAPS
            AppCategory.MEDIA -> SemanticBucket.MEDIA_PLAY
            AppCategory.GAMES -> SemanticBucket.GAMES
            AppCategory.SYSTEM, AppCategory.UTILITIES -> SemanticBucket.UTILITIES
        }
    }

    private fun resolveRequestedBuckets(queryLower: String): List<SemanticBucket> {
        if (queryLower.isBlank()) return emptyList()
        val matched = mutableListOf<Pair<Int, SemanticBucket>>()
        fun addIfMatches(bucket: SemanticBucket, vararg keywords: String) {
            val earliestIdx = keywords
                .mapNotNull { kw ->
                    if (kw.length <= 2) {
                        Regex("""\b${Regex.escape(kw)}\b""").find(queryLower)?.range?.first
                    } else {
                        queryLower.indexOf(kw).takeIf { it >= 0 }
                    }
                }
                .minOrNull()
            if (earliestIdx != null) {
                matched += earliestIdx to bucket
            }
        }
        addIfMatches(SemanticBucket.FINANCE_BANKING, "bank", "banco", "finan", "money", "dinheiro", "pay", "pagamento")
        addIfMatches(SemanticBucket.WORK_MAIL, "work", "trabalho", "office", "mail", "email", "focus", "foco", "produt")
        addIfMatches(SemanticBucket.AI_DEV, "ai", "ia", "gemini", "gpt", "dev", "code", "código")
        addIfMatches(SemanticBucket.TRAVEL_MAPS, "travel", "viag", "map", "uber", "transit", "voo", "flight", "ride")
        addIfMatches(SemanticBucket.SOCIAL_CHAT, "social", "chat", "messag", "mensag", "amigo")
        addIfMatches(SemanticBucket.MEDIA_PLAY, "media", "mídia", "midia", "music", "músic", "video", "vídeo", "stream")
        addIfMatches(SemanticBucket.PHOTO_CAMERA, "photo", "foto", "camera", "câmera", "gallery", "galeria")
        addIfMatches(SemanticBucket.SHOPPING_FOOD, "shop", "compra", "food", "comida", "delivery", "ifood", "mercado")
        addIfMatches(SemanticBucket.HEALTH_FIT, "health", "saúde", "saude", "fit", "gym", "exerc")
        addIfMatches(SemanticBucket.GAMES, "game", "jogo", "play")
        addIfMatches(SemanticBucket.UTILITIES, "tool", "ferrament", "system", "sistema", "util")
        return matched.sortedBy { it.first }.map { it.second }.distinct()
    }
}
