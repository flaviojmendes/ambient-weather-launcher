package com.ambient.weatherlauncher.data.model

import kotlin.math.abs

enum class StudioTransitionTrigger {
    AUTO_TIDY,
    AI_ORGANIZE,
    AI_UNDO
}

enum class StudioFlightTargetKind {
    CANVAS_SLOT,
    FOLDER_ABSORB
}

data class StudioAppFlightSpec(
    val stableAppKey: String,
    val sourceNodeKey: String,
    val targetNodeKey: String,
    val fromXFrac: Float,
    val fromYFrac: Float,
    val toXFrac: Float,
    val toYFrac: Float,
    val targetKind: StudioFlightTargetKind,
    val targetFolderName: String? = null,
    val accentHex: Long = 0xFF56CCF2L,
    val delayMs: Int = 0
)

data class StudioLayoutTransitionEvent(
    val id: Long,
    val pageId: String,
    val trigger: StudioTransitionTrigger,
    val headlineEn: String,
    val headlinePtBr: String,
    val doneEn: String,
    val donePtBr: String,
    val movedItemsCount: Int,
    val flights: List<StudioAppFlightSpec>
)

object StudioTransitionPlanner {

    private const val POSITION_DELTA_THRESHOLD = 0.008f
    private const val MAX_REPRESENTATIVE_APPS_PER_FOLDER = 3

    fun buildTransitionEvent(
        beforePage: DrawerPageConfig,
        afterPage: DrawerPageConfig,
        trigger: StudioTransitionTrigger,
        eventId: Long = System.nanoTime(),
        maxFlights: Int = 18
    ): StudioLayoutTransitionEvent {
        val beforeAppsByKey = beforePage.apps.associateBy { it.stableAppKey }
        val beforeAppIndexByKey = beforePage.apps.mapIndexed { idx, item -> item.stableAppKey to idx }.toMap()
        val beforeFoldersById = beforePage.folders.associateBy { it.id }

        val beforeFolderByAppKey = mutableMapOf<String, DrawerFolderItem>()
        beforePage.folders.forEach { folder ->
            folder.appKeys.forEach { appKey ->
                beforeFolderByAppKey.putIfAbsent(appKey, folder)
            }
        }

        val flights = mutableListOf<StudioAppFlightSpec>()

        // 1. Canvas app slot flights (apps moving across grid or promoted from a folder/catalog)
        afterPage.apps.forEachIndexed { afterIdx, afterApp ->
            if (flights.size >= maxFlights) return@forEachIndexed
            val appKey = afterApp.stableAppKey
            val prevApp = beforeAppsByKey[appKey]
            val prevIdx = beforeAppIndexByKey[appKey]
            val prevFolder = beforeFolderByAppKey[appKey]

            val (srcKey, fromX, fromY, changed) = when {
                prevApp != null -> {
                    val movedFrac = abs(prevApp.xFraction - afterApp.xFraction) > POSITION_DELTA_THRESHOLD ||
                        abs(prevApp.yFraction - afterApp.yFraction) > POSITION_DELTA_THRESHOLD
                    val movedOrder = prevIdx != afterIdx
                    Quad("app:$appKey", prevApp.xFraction, prevApp.yFraction, movedFrac || movedOrder)
                }
                prevFolder != null -> Quad("folder:${prevFolder.id}", prevFolder.xFraction, prevFolder.yFraction, true)
                else -> Quad("dock", 0.50f, 0.04f, true)
            }

            if (changed) {
                flights += StudioAppFlightSpec(
                    stableAppKey = appKey,
                    sourceNodeKey = srcKey,
                    targetNodeKey = "app:$appKey",
                    fromXFrac = fromX.coerceIn(0.02f, 0.98f),
                    fromYFrac = fromY.coerceIn(0.02f, 0.98f),
                    toXFrac = afterApp.xFraction.coerceIn(0.02f, 0.98f),
                    toYFrac = afterApp.yFraction.coerceIn(0.02f, 0.98f),
                    targetKind = StudioFlightTargetKind.CANVAS_SLOT,
                    accentHex = 0xFF56CCF2L,
                    delayMs = flights.size * 14
                )
            }
        }

        // 2. Folder absorb flights (representative apps flying into suggested/tidied folders)
        afterPage.folders.forEach { afterFolder ->
            if (flights.size >= maxFlights) return@forEach
            val prevSameFolder = beforeFoldersById[afterFolder.id]
            val folderMoved = prevSameFolder == null ||
                abs(prevSameFolder.xFraction - afterFolder.xFraction) > POSITION_DELTA_THRESHOLD ||
                abs(prevSameFolder.yFraction - afterFolder.yFraction) > POSITION_DELTA_THRESHOLD

            val folderAppCandidates = afterFolder.appKeys.take(MAX_REPRESENTATIVE_APPS_PER_FOLDER)
            folderAppCandidates.forEach { appKey ->
                if (flights.size >= maxFlights) return@forEach
                val prevCanvasApp = beforeAppsByKey[appKey]
                val prevOtherFolder = beforeFolderByAppKey[appKey]?.takeIf { it.id != afterFolder.id }
                val shouldAnimateToFolder = when {
                    prevCanvasApp != null -> true
                    prevOtherFolder != null -> true
                    trigger == StudioTransitionTrigger.AI_ORGANIZE || trigger == StudioTransitionTrigger.AI_UNDO -> true
                    folderMoved -> true
                    else -> false
                }
                if (!shouldAnimateToFolder) return@forEach

                val (srcKey, fromX, fromY) = when {
                    prevCanvasApp != null -> Triple("app:$appKey", prevCanvasApp.xFraction, prevCanvasApp.yFraction)
                    prevOtherFolder != null -> Triple("folder:${prevOtherFolder.id}", prevOtherFolder.xFraction, prevOtherFolder.yFraction)
                    prevSameFolder != null -> Triple("folder:${prevSameFolder.id}", prevSameFolder.xFraction, prevSameFolder.yFraction)
                    else -> Triple("dock", 0.50f, 0.04f)
                }

                flights += StudioAppFlightSpec(
                    stableAppKey = appKey,
                    sourceNodeKey = srcKey,
                    targetNodeKey = "folder:${afterFolder.id}",
                    fromXFrac = fromX.coerceIn(0.02f, 0.98f),
                    fromYFrac = fromY.coerceIn(0.02f, 0.98f),
                    toXFrac = afterFolder.xFraction.coerceIn(0.02f, 0.98f),
                    toYFrac = afterFolder.yFraction.coerceIn(0.02f, 0.98f),
                    targetKind = StudioFlightTargetKind.FOLDER_ABSORB,
                    targetFolderName = afterFolder.name,
                    accentHex = afterFolder.accentHex,
                    delayMs = flights.size * 14
                )
            }
        }

        // If Auto-Tidy was tapped on an already-aligned canvas, give top canvas apps a gentle settle wave
        // so the user always sees crisp visual feedback instead of a silent no-op.
        if (flights.isEmpty() && trigger == StudioTransitionTrigger.AUTO_TIDY) {
            afterPage.apps.take(8).forEachIndexed { idx, app ->
                flights += StudioAppFlightSpec(
                    stableAppKey = app.stableAppKey,
                    sourceNodeKey = "app:${app.stableAppKey}",
                    targetNodeKey = "app:${app.stableAppKey}",
                    fromXFrac = (app.xFraction - 0.02f).coerceIn(0.02f, 0.98f),
                    fromYFrac = (app.yFraction - 0.03f).coerceIn(0.02f, 0.98f),
                    toXFrac = app.xFraction.coerceIn(0.02f, 0.98f),
                    toYFrac = app.yFraction.coerceIn(0.02f, 0.98f),
                    targetKind = StudioFlightTargetKind.CANVAS_SLOT,
                    accentHex = 0xFF4ADE80L,
                    delayMs = idx * 14
                )
            }
        }

        val displacedCount = countDisplacedItems(beforePage, afterPage)
        val effectiveCount = maxOf(displacedCount, flights.size)

        val (headEn, headPt, doneEn, donePt) = when (trigger) {
            StudioTransitionTrigger.AUTO_TIDY -> arrayOf(
                "Aligning Bento • Moving $effectiveCount items into grid…",
                "Alinhando Bento • Movendo $effectiveCount itens…",
                if (afterPage.folders.isNotEmpty() || afterPage.apps.isNotEmpty()) {
                    "Studio Bento aligned (${afterPage.apps.size} apps, ${afterPage.folders.size} folders)"
                } else {
                    "Studio Bento aligned"
                },
                "Bento alinhado (${afterPage.apps.size} apps, ${afterPage.folders.size} pastas)"
            )
            StudioTransitionTrigger.AI_ORGANIZE -> arrayOf(
                "Sending ${afterPage.apps.size} shortcuts & apps into ${afterPage.folders.size} folders…",
                "Enviando ${afterPage.apps.size} atalhos e apps para ${afterPage.folders.size} pastas…",
                "AI organized ${afterPage.folders.size} folders & ${afterPage.apps.size} studio shortcuts",
                "IA organizou ${afterPage.folders.size} pastas e ${afterPage.apps.size} atalhos"
            )
            StudioTransitionTrigger.AI_UNDO -> arrayOf(
                "Restoring previous Studio layout…",
                "Restaurando layout anterior do Estúdio…",
                "Previous Studio layout restored",
                "Layout anterior restaurado"
            )
        }

        return StudioLayoutTransitionEvent(
            id = eventId,
            pageId = afterPage.id,
            trigger = trigger,
            headlineEn = headEn,
            headlinePtBr = headPt,
            doneEn = doneEn,
            donePtBr = donePt,
            movedItemsCount = effectiveCount,
            flights = flights
        )
    }

    private fun countDisplacedItems(
        beforePage: DrawerPageConfig,
        afterPage: DrawerPageConfig
    ): Int {
        var count = 0
        val beforeApps = beforePage.apps.associateBy { it.stableAppKey }
        afterPage.apps.forEachIndexed { idx, app ->
            val prev = beforeApps[app.stableAppKey]
            val prevIdx = beforePage.apps.indexOfFirst { it.stableAppKey == app.stableAppKey }
            if (prev == null ||
                prevIdx != idx ||
                abs(prev.xFraction - app.xFraction) > POSITION_DELTA_THRESHOLD ||
                abs(prev.yFraction - app.yFraction) > POSITION_DELTA_THRESHOLD
            ) {
                count++
            }
        }
        val beforeFolders = beforePage.folders.associateBy { it.id }
        afterPage.folders.forEachIndexed { idx, folder ->
            val prev = beforeFolders[folder.id]
            val prevIdx = beforePage.folders.indexOfFirst { it.id == folder.id }
            if (prev == null ||
                prevIdx != idx ||
                abs(prev.xFraction - folder.xFraction) > POSITION_DELTA_THRESHOLD ||
                abs(prev.yFraction - folder.yFraction) > POSITION_DELTA_THRESHOLD
            ) {
                count++
            }
        }
        val beforeWeather = beforePage.weatherWidgets.associateBy { it.id }
        afterPage.weatherWidgets.forEach { w ->
            val prev = beforeWeather[w.id]?.config
            if (prev == null ||
                abs(prev.xFraction - w.config.xFraction) > POSITION_DELTA_THRESHOLD ||
                abs(prev.yFraction - w.config.yFraction) > POSITION_DELTA_THRESHOLD
            ) {
                count++
            }
        }
        val beforeCmd = beforePage.commandWidgets.associateBy { it.id }
        afterPage.commandWidgets.forEach { c ->
            val prev = beforeCmd[c.id]
            if (prev == null ||
                abs(prev.xFraction - c.xFraction) > POSITION_DELTA_THRESHOLD ||
                abs(prev.yFraction - c.yFraction) > POSITION_DELTA_THRESHOLD
            ) {
                count++
            }
        }
        val beforeAndroid = beforePage.androidWidgets.associateBy { it.appWidgetId }
        afterPage.androidWidgets.forEach { a ->
            val prev = beforeAndroid[a.appWidgetId]
            if (prev == null ||
                abs(prev.xFraction - a.xFraction) > POSITION_DELTA_THRESHOLD ||
                abs(prev.yFraction - a.yFraction) > POSITION_DELTA_THRESHOLD
            ) {
                count++
            }
        }
        return count
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
