package com.ambient.weatherlauncher.data.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/**
 * Pure physics and state-transition formulas inspired by Lawnchair / AOSP Launcher3
 * (`AllAppsTransitionController`, `DepthController`, `WorkspaceStateTransitionAnimation`,
 * and `SpringLoadedDragController`).
 */
data class WorkspaceDepthState(
    val wallpaperZoom: Float,
    val wallpaperBlurDp: Float,
    val workspaceScale: Float,
    val workspaceAlpha: Float,
    val dockScale: Float,
    val dockAlpha: Float,
    val drawerTranslationFraction: Float,
    val drawerContentAlpha: Float,
    val drawerScrimAlpha: Float,
    val springLoadedPageScale: Float,
    val springLoadedCardBorderAlpha: Float,
    val springLoadedCardFillAlpha: Float
)

object LawnchairMotionPhysics {
    const val SPRING_LOADED_PAGE_SCALE: Float = 0.91f
    const val EDGE_FLIP_SPRING_LOADED_DELAY_MS: Long = 340L
    const val DRAWER_SPRING_DAMPING_RATIO: Float = 0.87f
    const val DRAWER_SPRING_STIFFNESS: Float = 420f
    const val DRAWER_FLING_VELOCITY_DP_PER_SEC: Float = 360f
}

/**
 * Maps continuous transition fractions into synchronized Launcher3 depth, scale, alpha,
 * and blur properties:
 * - [drawerProgress]: `0f` = Home (`NORMAL`), `1f` = App Drawer (`ALL_APPS`)
 * - [springLoadedProgress]: `0f` = resting Home, `1f` = `SPRING_LOADED` drag mode
 * - [dragOutToHomeProgress]: `0f` = inside Drawer, `1f` = dragging an app out to place on Home
 */
fun computeWorkspaceDepthState(
    drawerProgress: Float,
    springLoadedProgress: Float = 0f,
    dragOutToHomeProgress: Float = 0f
): WorkspaceDepthState {
    val d = drawerProgress.coerceIn(0f, 1f)
    val s = springLoadedProgress.coerceIn(0f, 1f)
    val dragOut = dragOutToHomeProgress.coerceIn(0f, 1f)

    // When dragging an app out from Drawer onto Home, peel away blur/dim to preview Home cleanly.
    val effectiveDrawerDepth = d * (1f - dragOut * 0.85f)

    val wallpaperZoom = (effectiveDrawerDepth * 0.85f + s * 0.35f + d * dragOut * 0.35f)
        .coerceIn(0f, 1f)
    val wallpaperBlurDp = (effectiveDrawerDepth * 16f).coerceIn(0f, 16f)

    val homeFocusScale = if (dragOut > 0f) {
        lerpFloat(1f - 0.08f * d, LawnchairMotionPhysics.SPRING_LOADED_PAGE_SCALE + 0.03f, dragOut)
    } else {
        1f - 0.08f * d
    }
    val homeFocusAlpha = if (dragOut > 0f) {
        val baseAlpha = (1f - d * 1.18f).coerceIn(0.18f, 1f)
        lerpFloat(baseAlpha, 0.95f, dragOut)
    } else {
        (1f - d * 1.18f).coerceIn(0.18f, 1f)
    }

    val dockScale = lerpFloat(1f - 0.06f * d, 1f, dragOut)
    val dockAlpha = if (dragOut > 0f) {
        val baseDockAlpha = (1f - d * 1.55f).coerceIn(0f, 1f)
        lerpFloat(baseDockAlpha, 0.96f, dragOut)
    } else {
        (1f - d * 1.55f).coerceIn(0f, 1f)
    }

    val drawerTranslationFraction = (1f - d).coerceIn(0f, 1f)
    val drawerContentAlpha = ((d - 0.06f) / 0.64f).coerceIn(0f, 1f)
    val drawerScrimAlpha = (effectiveDrawerDepth * 0.92f).coerceIn(0f, 1f)

    val springLoadedPageScale = lerpFloat(1f, LawnchairMotionPhysics.SPRING_LOADED_PAGE_SCALE, s)
    val springLoadedCardBorderAlpha = (s * 0.56f).coerceIn(0f, 0.56f)
    val springLoadedCardFillAlpha = (s * 0.08f).coerceIn(0f, 0.08f)

    return WorkspaceDepthState(
        wallpaperZoom = wallpaperZoom,
        wallpaperBlurDp = wallpaperBlurDp,
        workspaceScale = homeFocusScale.coerceIn(0.84f, 1f),
        workspaceAlpha = homeFocusAlpha,
        dockScale = dockScale.coerceIn(0.86f, 1f),
        dockAlpha = dockAlpha,
        drawerTranslationFraction = drawerTranslationFraction,
        drawerContentAlpha = drawerContentAlpha,
        drawerScrimAlpha = drawerScrimAlpha,
        springLoadedPageScale = springLoadedPageScale,
        springLoadedCardBorderAlpha = springLoadedCardBorderAlpha,
        springLoadedCardFillAlpha = springLoadedCardFillAlpha
    )
}

/**
 * Computes normalized `[0f..1f]` wallpaper parallax offset matching Lawnchair / Launcher3
 * `Workspace` page scroll semantics (`0.5f` centered on single-page setups).
 */
fun computeNormalizedWorkspaceParallax(
    currentPage: Int,
    pageOffsetFraction: Float,
    pageCount: Int,
    enableParallax: Boolean = true
): Float {
    if (!enableParallax || pageCount <= 1) return 0.5f
    val maxPage = (pageCount - 1).coerceAtLeast(1).toFloat()
    val continuousPage = (currentPage + pageOffsetFraction).coerceIn(0f, maxPage)
    return (continuousPage / maxPage).coerceIn(0f, 1f)
}

/**
 * Determines whether releasing an interactive vertical drawer drag should settle open (`true`)
 * or closed (`false`).
 *
 * Negative [velocityYDpsPerSec] indicates upward finger velocity (opening drawer);
 * positive velocity indicates downward velocity (closing drawer).
 */
fun resolveDrawerSettleTarget(
    currentProgress: Float,
    velocityYDpsPerSec: Float,
    isCurrentlyOpen: Boolean
): Boolean {
    val p = currentProgress.coerceIn(0f, 1f)
    if (abs(velocityYDpsPerSec) >= LawnchairMotionPhysics.DRAWER_FLING_VELOCITY_DP_PER_SEC) {
        return velocityYDpsPerSec < 0f
    }
    val threshold = if (isCurrentlyOpen) 0.72f else 0.28f
    return p >= threshold
}

/**
 * Projects a screen-space coordinate (dp) into the unscaled local coordinate space of a
 * centered, scaled (`SPRING_LOADED`) page container so floating items align with grid slots.
 */
fun mapScreenToSpringLoadedWorkspaceCoord(
    screenCoordDp: Float,
    viewportCenterDp: Float,
    workspaceScale: Float
): Float {
    val safeScale = workspaceScale.coerceIn(0.5f, 1.5f)
    return viewportCenterDp + (screenCoordDp - viewportCenterDp) / safeScale
}

/**
 * Computes any extra top padding (dp) needed beyond Compose's `statusBars.union(displayCutout)`
 * top inset so top-anchored sheets always clear physical camera cutouts plus [breathingGapDp]
 * without double-counting insets.
 */
fun computeAdditionalNotchTopPaddingDp(
    composeUnionTopInsetDp: Float,
    cutoutBoundingBottomDp: Float,
    breathingGapDp: Float = 6f
): Float {
    if (cutoutBoundingBottomDp <= 0f) return 0f
    val desiredTopClearance = cutoutBoundingBottomDp + breathingGapDp.coerceAtLeast(0f)
    return (desiredTopClearance - composeUnionTopInsetDp.coerceAtLeast(0f)).coerceAtLeast(0f)
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return start + (stop - start) * t
}

sealed interface NiagaraDrawerRow {
    val key: String

    data class Header(
        override val key: String,
        val title: String,
        val isFavoriteSection: Boolean = false
    ) : NiagaraDrawerRow

    data class AppItem(
        override val key: String,
        val app: LaunchableApp,
        val isPinnedFavorite: Boolean
    ) : NiagaraDrawerRow
}

fun niagaraSectionLetterForLabel(label: String): String {
    val first = label.trim().firstOrNull()?.uppercaseChar() ?: return "#"
    return if (first in 'A'..'Z') first.toString() else "#"
}

/**
 * Builds a Niagara-style alphabetical sectioned drawer list with optional `★` pinned favorites
 * group at the top and a map of section key -> first list row index for the wave scrubber.
 */
fun buildNiagaraDrawerRows(
    apps: List<LaunchableApp>,
    pinnedKeys: Set<String>,
    includeFavoritesSection: Boolean = true,
    includeLetterHeaders: Boolean = true
): Pair<List<NiagaraDrawerRow>, Map<String, Int>> {
    val rows = mutableListOf<NiagaraDrawerRow>()
    val sectionIndexMap = LinkedHashMap<String, Int>()

    if (includeFavoritesSection && pinnedKeys.isNotEmpty()) {
        val appsByKey = apps.associateBy { it.stableKey }
        val favApps = pinnedKeys.mapNotNull { appsByKey[it] }
        if (favApps.isNotEmpty()) {
            sectionIndexMap["★"] = rows.size
            rows += NiagaraDrawerRow.Header(
                key = "niagara_header_fav",
                title = "★",
                isFavoriteSection = true
            )
            favApps.forEach { app ->
                rows += NiagaraDrawerRow.AppItem(
                    key = "niagara_fav_${app.stableKey}",
                    app = app,
                    isPinnedFavorite = true
                )
            }
        }
    }

    var currentSection: String? = null
    apps.forEach { app ->
        val letter = niagaraSectionLetterForLabel(app.label)
        if (letter != currentSection) {
            currentSection = letter
            sectionIndexMap.putIfAbsent(letter, rows.size)
            if (includeLetterHeaders) {
                rows += NiagaraDrawerRow.Header(
                    key = "niagara_header_$letter",
                    title = letter,
                    isFavoriteSection = false
                )
            }
        }
        rows += NiagaraDrawerRow.AppItem(
            key = "niagara_app_${app.stableKey}",
            app = app,
            isPinnedFavorite = pinnedKeys.contains(app.stableKey)
        )
    }

    return rows to sectionIndexMap
}

/**
 * Computes the horizontal wave curve offset (in dp, negative = leftward arc under thumb)
 * for an alphabet rail slot at [slotIndex] while touching/scrubbing at [touchSlotFloat].
 */
fun computeAlphabetWaveOffsetDp(
    slotIndex: Int,
    touchSlotFloat: Float,
    isTouching: Boolean,
    maxAmplitudeDp: Float = 38f,
    radiusSlots: Float = 3.2f
): Float {
    if (!isTouching || radiusSlots <= 0f) return 0f
    val dist = abs(slotIndex - touchSlotFloat)
    if (dist >= radiusSlots) return 0f
    val weight = (cos((dist / radiusSlots) * PI) + 1.0) * 0.5
    return -(maxAmplitudeDp * weight.toFloat())
}

enum class DrawerDragDropZone {
    HOME_CANVAS,
    DOCK,
    CANCEL
}

data class DrawerHomeDropCoords(
    val xFraction: Float,
    val yFraction: Float,
    val mobileYDp: Float,
    val pageIndex: Int
)

/**
 * Classifies where a continuous drawer-to-home drag pointer currently hovers:
 * - [DrawerDragDropZone.CANCEL]: top cancel pill zone
 * - [DrawerDragDropZone.DOCK]: bottom Home dock zone (when dock is enabled)
 * - [DrawerDragDropZone.HOME_CANVAS]: anywhere else on the Home workspace
 */
fun resolveDrawerDragDropZone(
    pointerYPx: Float,
    rootHeightPx: Float,
    topCancelBottomPx: Float,
    dockZoneTopPx: Float,
    showHomeDock: Boolean
): DrawerDragDropZone {
    if (rootHeightPx <= 0f) return DrawerDragDropZone.HOME_CANVAS
    if (pointerYPx <= topCancelBottomPx) return DrawerDragDropZone.CANCEL
    if (showHomeDock && pointerYPx >= dockZoneTopPx) return DrawerDragDropZone.DOCK
    return DrawerDragDropZone.HOME_CANVAS
}

/**
 * Determines whether the dragged app is held near the left (`-1`) or right (`+1`) screen edge
 * to trigger a Lawnchair-style page flip onto an adjacent Home page.
 */
fun resolveDrawerEdgePageFlipDirection(
    pointerXPx: Float,
    rootWidthPx: Float,
    edgeThresholdPx: Float
): Int {
    if (rootWidthPx <= 0f || edgeThresholdPx <= 0f) return 0
    return when {
        pointerXPx <= edgeThresholdPx -> -1
        pointerXPx >= rootWidthPx - edgeThresholdPx -> 1
        else -> 0
    }
}

/**
 * Maps a root-space release point from a drawer-to-home drag into exact Home shortcut coordinates
 * (both freeform fractions and mobile/paged dp point), centering the shortcut under the finger.
 */
fun computeDrawerDragHomeDropCoords(
    pointerXPx: Float,
    pointerYPx: Float,
    rootWidthPx: Float,
    rootHeightPx: Float,
    density: Float,
    homeTopInsetDp: Float,
    homeScrollOffsetDp: Float,
    homeHorizontalPageIndex: Int?,
    shortcutHalfWidthDp: Float = 36f,
    shortcutHalfHeightDp: Float = 40f
): DrawerHomeDropCoords {
    val safeDensity = density.coerceAtLeast(1f)
    val safeW = rootWidthPx.coerceAtLeast(1f)
    val safeH = rootHeightPx.coerceAtLeast(1f)

    val centeredXPx = pointerXPx - shortcutHalfWidthDp * safeDensity
    val centeredYPx = pointerYPx - shortcutHalfHeightDp * safeDensity
    val maxFreeformX = (safeW - shortcutHalfWidthDp * 2f * safeDensity).coerceAtLeast(1f)
    val maxFreeformY = (safeH - shortcutHalfHeightDp * 2f * safeDensity).coerceAtLeast(1f)

    val xFrac = (centeredXPx / maxFreeformX).coerceIn(0.02f, 0.94f)
    val yFrac = (centeredYPx / maxFreeformY).coerceIn(0.04f, 0.86f)

    val pointerYDp = pointerYPx / safeDensity
    val effectiveScrollDp = if (homeHorizontalPageIndex != null) 0f else homeScrollOffsetDp
    val mobileYDp = (pointerYDp - homeTopInsetDp + effectiveScrollDp - shortcutHalfHeightDp)
        .coerceAtLeast(12f)

    return DrawerHomeDropCoords(
        xFraction = xFrac,
        yFraction = yFrac,
        mobileYDp = mobileYDp,
        pageIndex = homeHorizontalPageIndex ?: 0
    )
}
