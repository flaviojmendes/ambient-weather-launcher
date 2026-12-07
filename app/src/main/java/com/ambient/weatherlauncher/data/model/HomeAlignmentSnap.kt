package com.ambient.weatherlauncher.data.model

import kotlin.math.abs
import kotlin.math.roundToInt

data class HomeLayoutRectDp(
    val key: String,
    val leftDp: Float,
    val topDp: Float,
    val widthDp: Float,
    val heightDp: Float
) {
    val rightDp: Float get() = leftDp + widthDp
    val bottomDp: Float get() = topDp + heightDp
    val centerXDp: Float get() = leftDp + widthDp * 0.5f
    val centerYDp: Float get() = topDp + heightDp * 0.5f
}

data class AlignmentGuideLineDp(
    val isVertical: Boolean,
    val coordDp: Float,
    val isEmphasized: Boolean = false
)

data class SnapMoveResultDp(
    val leftDp: Float,
    val topDp: Float,
    val guides: List<AlignmentGuideLineDp>
)

data class SnapResizeResultDp(
    val widthDp: Float,
    val heightDp: Float,
    val guides: List<AlignmentGuideLineDp>,
    val matchedWidthDp: Int?,
    val matchedHeightDp: Int?
)

private data class AxisSnapCandidate(
    val targetCoordDp: Float,
    val guideCoordDp: Float,
    val priorityBiasDp: Float = 0f,
    val emphasized: Boolean = false
)

private fun findBestAxisSnap(
    rawCoordDp: Float,
    minCoordDp: Float,
    maxCoordDp: Float,
    candidates: List<AxisSnapCandidate>,
    toleranceDp: Float
): AxisSnapCandidate? {
    var best: AxisSnapCandidate? = null
    var bestScore = Float.MAX_VALUE
    for (candidate in candidates) {
        if (candidate.targetCoordDp < minCoordDp - 0.5f || candidate.targetCoordDp > maxCoordDp + 0.5f) {
            continue
        }
        val dist = abs(candidate.targetCoordDp - rawCoordDp)
        if (dist <= toleranceDp) {
            val score = dist + candidate.priorityBiasDp
            if (score < bestScore) {
                bestScore = score
                best = candidate.copy(
                    targetCoordDp = candidate.targetCoordDp.coerceIn(minCoordDp, maxCoordDp)
                )
            }
        }
    }
    return best
}

fun snapWidgetMoveDp(
    rawLeftDp: Float,
    rawTopDp: Float,
    widthDp: Float,
    heightDp: Float,
    containerWidthDp: Float,
    containerHeightDp: Float,
    siblings: List<HomeLayoutRectDp>,
    toleranceDp: Float = 8f,
    gapDp: Float = 10f,
    includeVerticalCenter: Boolean = false,
    enableYSnap: Boolean = true
): SnapMoveResultDp {
    val maxLeft = (containerWidthDp - widthDp).coerceAtLeast(0f)
    val maxTop = (containerHeightDp - heightDp).coerceAtLeast(0f)
    val clampedRawLeft = rawLeftDp.coerceIn(0f, maxLeft)
    val clampedRawTop = rawTopDp.coerceIn(0f, maxTop)

    val xCandidates = buildList {
        add(AxisSnapCandidate(0f, 0f, priorityBiasDp = 0.4f))
        add(AxisSnapCandidate(maxLeft, containerWidthDp, priorityBiasDp = 0.4f))
        add(
            AxisSnapCandidate(
                targetCoordDp = (containerWidthDp - widthDp) * 0.5f,
                guideCoordDp = containerWidthDp * 0.5f,
                priorityBiasDp = 0.6f
            )
        )
        for (s in siblings) {
            add(AxisSnapCandidate(s.leftDp, s.leftDp))
            add(AxisSnapCandidate(s.rightDp - widthDp, s.rightDp))
            add(AxisSnapCandidate(s.centerXDp - widthDp * 0.5f, s.centerXDp, priorityBiasDp = 0.3f))
            add(AxisSnapCandidate(s.rightDp + gapDp, s.rightDp + gapDp, priorityBiasDp = 0.25f))
            add(AxisSnapCandidate(s.leftDp - gapDp - widthDp, s.leftDp - gapDp, priorityBiasDp = 0.25f))
        }
    }

    val yCandidates = buildList {
        add(AxisSnapCandidate(0f, 0f, priorityBiasDp = 0.4f))
        if (includeVerticalCenter) {
            add(
                AxisSnapCandidate(
                    targetCoordDp = (containerHeightDp - heightDp) * 0.5f,
                    guideCoordDp = containerHeightDp * 0.5f,
                    priorityBiasDp = 0.6f
                )
            )
        }
        for (s in siblings) {
            add(AxisSnapCandidate(s.topDp, s.topDp))
            add(AxisSnapCandidate(s.bottomDp - heightDp, s.bottomDp))
            add(AxisSnapCandidate(s.centerYDp - heightDp * 0.5f, s.centerYDp, priorityBiasDp = 0.3f))
            add(AxisSnapCandidate(s.bottomDp + gapDp, s.bottomDp + gapDp, priorityBiasDp = 0.25f))
            add(AxisSnapCandidate(s.topDp - gapDp - heightDp, s.topDp - gapDp, priorityBiasDp = 0.25f))
        }
    }

    val bestX = findBestAxisSnap(clampedRawLeft, 0f, maxLeft, xCandidates, toleranceDp)
    val bestY = if (enableYSnap) {
        findBestAxisSnap(clampedRawTop, 0f, maxTop, yCandidates, toleranceDp)
    } else {
        null
    }

    val guides = buildList {
        if (bestX != null) {
            add(AlignmentGuideLineDp(isVertical = true, coordDp = bestX.guideCoordDp))
        }
        if (bestY != null) {
            add(AlignmentGuideLineDp(isVertical = false, coordDp = bestY.guideCoordDp))
        }
    }

    return SnapMoveResultDp(
        leftDp = bestX?.targetCoordDp ?: clampedRawLeft,
        topDp = bestY?.targetCoordDp ?: clampedRawTop,
        guides = guides
    )
}

fun snapWidgetResizeDp(
    fixedLeftDp: Float,
    fixedTopDp: Float,
    rawWidthDp: Float,
    rawHeightDp: Float,
    minW: Float,
    maxW: Float,
    minH: Float,
    maxH: Float,
    containerWidthDp: Float,
    siblings: List<HomeLayoutRectDp>,
    resizeX: Boolean,
    resizeY: Boolean,
    toleranceDp: Float = 7f,
    gapDp: Float = 10f
): SnapResizeResultDp {
    val safeMaxW = maxW.coerceAtLeast(minW)
    val safeMaxH = maxH.coerceAtLeast(minH)
    val clampedRawW = rawWidthDp.coerceIn(minW, safeMaxW)
    val clampedRawH = rawHeightDp.coerceIn(minH, safeMaxH)

    var bestW: AxisSnapCandidate? = null
    var matchedWidthDp: Int? = null
    if (resizeX) {
        val wCandidates = buildList {
            // Matching sibling card widths
            for (s in siblings) {
                add(AxisSnapCandidate(s.widthDp, fixedLeftDp + s.widthDp, emphasized = true))
                // Align right edge to sibling right edge or clean gutter left of sibling
                add(AxisSnapCandidate(s.rightDp - fixedLeftDp, s.rightDp, priorityBiasDp = 0.2f))
                add(
                    AxisSnapCandidate(
                        targetCoordDp = (s.leftDp - gapDp) - fixedLeftDp,
                        guideCoordDp = s.leftDp - gapDp,
                        priorityBiasDp = 0.25f
                    )
                )
            }
            // Canvas span conveniences: full canvas, half split with gutter, right canvas edge
            add(
                AxisSnapCandidate(
                    targetCoordDp = containerWidthDp - fixedLeftDp,
                    guideCoordDp = containerWidthDp,
                    priorityBiasDp = 0.8f
                )
            )
            add(
                AxisSnapCandidate(
                    targetCoordDp = (containerWidthDp - gapDp) * 0.5f,
                    guideCoordDp = fixedLeftDp + (containerWidthDp - gapDp) * 0.5f,
                    priorityBiasDp = 2.5f
                )
            )
        }
        bestW = findBestAxisSnap(clampedRawW, minW, safeMaxW, wCandidates, toleranceDp)
        if (bestW != null) {
            val roundedW = bestW.targetCoordDp.roundToInt()
            if (siblings.any { it.widthDp.roundToInt() == roundedW }) {
                matchedWidthDp = roundedW
            }
        }
    }

    var bestH: AxisSnapCandidate? = null
    var matchedHeightDp: Int? = null
    if (resizeY) {
        val hCandidates = buildList {
            for (s in siblings) {
                add(AxisSnapCandidate(s.heightDp, fixedTopDp + s.heightDp, emphasized = true))
                add(AxisSnapCandidate(s.bottomDp - fixedTopDp, s.bottomDp, priorityBiasDp = 0.2f))
                add(
                    AxisSnapCandidate(
                        targetCoordDp = (s.topDp - gapDp) - fixedTopDp,
                        guideCoordDp = s.topDp - gapDp,
                        priorityBiasDp = 0.25f
                    )
                )
            }
        }
        bestH = findBestAxisSnap(clampedRawH, minH, safeMaxH, hCandidates, toleranceDp)
        if (bestH != null) {
            val roundedH = bestH.targetCoordDp.roundToInt()
            if (siblings.any { it.heightDp.roundToInt() == roundedH }) {
                matchedHeightDp = roundedH
            }
        }
    }

    val guides = buildList {
        if (bestW != null) {
            add(
                AlignmentGuideLineDp(
                    isVertical = true,
                    coordDp = bestW.guideCoordDp,
                    isEmphasized = bestW.emphasized || matchedWidthDp != null
                )
            )
        }
        if (bestH != null) {
            add(
                AlignmentGuideLineDp(
                    isVertical = false,
                    coordDp = bestH.guideCoordDp,
                    isEmphasized = bestH.emphasized || matchedHeightDp != null
                )
            )
        }
    }

    return SnapResizeResultDp(
        widthDp = bestW?.targetCoordDp ?: clampedRawW,
        heightDp = bestH?.targetCoordDp ?: clampedRawH,
        guides = guides,
        matchedWidthDp = matchedWidthDp,
        matchedHeightDp = matchedHeightDp
    )
}

data class EdgeAutoScrollVelocity(
    val velocityDpPerSec: Float,
    val topEdgeIntensity: Float,
    val bottomEdgeIntensity: Float
)

/**
 * Computes organic edge auto-scroll speed (dp/sec) when dragging an item near the top or bottom
 * of a vertically scrollable phone home canvas.
 * Negative values scroll UP (toward earlier/higher items); positive values scroll DOWN.
 */
fun computeEdgeAutoScrollVelocityDp(
    pointerViewportYDp: Float,
    cardTopViewportYDp: Float,
    cardBottomViewportYDp: Float,
    viewportHeightDp: Float,
    startPointerViewportYDp: Float = pointerViewportYDp,
    minPointerViewportYDp: Float = pointerViewportYDp,
    maxPointerViewportYDp: Float = pointerViewportYDp,
    lastMoveDeltaYDp: Float = 0f,
    topEdgeZoneDp: Float = 104f,
    bottomEdgeZoneDp: Float = 140f,
    minCruiseSpeedDpPerSec: Float = 72f,
    maxSpeedDpPerSec: Float = 640f,
    minIntentDp: Float = 6f
): EdgeAutoScrollVelocity {
    if (viewportHeightDp <= 48f) {
        return EdgeAutoScrollVelocity(0f, 0f, 0f)
    }
    val effectiveTopZone = minOf(topEdgeZoneDp, viewportHeightDp * 0.28f).coerceAtLeast(36f)
    val effectiveBottomZone = minOf(bottomEdgeZoneDp, viewportHeightDp * 0.34f).coerceAtLeast(44f)
    val topThresholdByCard = effectiveTopZone * 0.65f
    val bottomThresholdByCard = effectiveBottomZone * 0.72f

    val pointerTopRatio = ((effectiveTopZone - pointerViewportYDp) / effectiveTopZone).coerceIn(0f, 1f)
    val movedUpIntent = maxPointerViewportYDp >= effectiveTopZone ||
        pointerViewportYDp <= startPointerViewportYDp - minIntentDp
    val cardTopActive = cardTopViewportYDp < topThresholdByCard && lastMoveDeltaYDp < -0.5f && pointerViewportYDp < viewportHeightDp * 0.5f
    val cardTopRatio = if (cardTopActive) {
        ((topThresholdByCard - cardTopViewportYDp) / topThresholdByCard).coerceIn(0f, 1f) * 0.85f
    } else {
        0f
    }
    val topPointerActive = pointerViewportYDp < effectiveTopZone && movedUpIntent
    val rawTopIntensity = if (topPointerActive || cardTopActive) maxOf(if (topPointerActive) pointerTopRatio else 0f, cardTopRatio) else 0f

    val pointerBottomDist = viewportHeightDp - pointerViewportYDp
    val pointerBottomRatio = ((effectiveBottomZone - pointerBottomDist) / effectiveBottomZone).coerceIn(0f, 1f)
    val movedDownIntent = minPointerViewportYDp <= viewportHeightDp - effectiveBottomZone ||
        pointerViewportYDp >= startPointerViewportYDp + minIntentDp
    val cardBottomDist = viewportHeightDp - cardBottomViewportYDp
    val cardBottomActive = cardBottomDist < bottomThresholdByCard && lastMoveDeltaYDp > 0.5f && pointerViewportYDp > viewportHeightDp * 0.5f
    val cardBottomRatio = if (cardBottomActive) {
        ((bottomThresholdByCard - cardBottomDist) / bottomThresholdByCard).coerceIn(0f, 1f) * 0.85f
    } else {
        0f
    }
    val bottomPointerActive = pointerBottomDist < effectiveBottomZone && movedDownIntent
    val rawBottomIntensity = if (bottomPointerActive || cardBottomActive) maxOf(if (bottomPointerActive) pointerBottomRatio else 0f, cardBottomRatio) else 0f

    val useTop = rawTopIntensity > rawBottomIntensity && rawTopIntensity > 0f
    val useBottom = rawBottomIntensity > 0f && !useTop

    return when {
        useTop -> {
            val curved = rawTopIntensity * (0.35f + 0.65f * rawTopIntensity)
            val speed = minCruiseSpeedDpPerSec * rawTopIntensity.coerceIn(0f, 1f) +
                (maxSpeedDpPerSec - minCruiseSpeedDpPerSec) * curved
            EdgeAutoScrollVelocity(
                velocityDpPerSec = -speed,
                topEdgeIntensity = rawTopIntensity,
                bottomEdgeIntensity = 0f
            )
        }
        useBottom -> {
            val curved = rawBottomIntensity * (0.35f + 0.65f * rawBottomIntensity)
            val speed = minCruiseSpeedDpPerSec * rawBottomIntensity.coerceIn(0f, 1f) +
                (maxSpeedDpPerSec - minCruiseSpeedDpPerSec) * curved
            EdgeAutoScrollVelocity(
                velocityDpPerSec = speed,
                topEdgeIntensity = 0f,
                bottomEdgeIntensity = rawBottomIntensity
            )
        }
        else -> EdgeAutoScrollVelocity(0f, 0f, 0f)
    }
}

/**
 * Evaluates whether an unconsumed vertical pull-down gesture should trigger the notifications panel.
 */
fun updateOverscrollPullDownState(
    currentAccumulatedPx: Float,
    unconsumedDeltaYPx: Float,
    scrollValuePx: Int,
    isEditMode: Boolean,
    triggerThresholdPx: Float
): Pair<Float, Boolean> {
    if (isEditMode || scrollValuePx > 0 || triggerThresholdPx <= 1f) {
        return 0f to false
    }
    val next = (currentAccumulatedPx + unconsumedDeltaYPx).coerceIn(0f, triggerThresholdPx * 1.4f)
    return if (next >= triggerThresholdPx) {
        0f to true
    } else {
        next to false
    }
}

/**
 * Evaluates whether an unconsumed vertical swipe-up gesture at the bottom of the Home scroll
 * (when there is nothing left to scroll) should open the App Drawer.
 * [unconsumedDeltaYPx] is negative when dragging upward.
 */
fun updateOverscrollPullUpState(
    currentAccumulatedPx: Float,
    unconsumedDeltaYPx: Float,
    scrollValuePx: Int,
    maxScrollValuePx: Int,
    isEditMode: Boolean,
    triggerThresholdPx: Float
): Pair<Float, Boolean> {
    val atBottom = maxScrollValuePx <= 0 || scrollValuePx >= (maxScrollValuePx - 2).coerceAtLeast(0)
    if (isEditMode || !atBottom || triggerThresholdPx <= 1f) {
        return 0f to false
    }
    val next = (currentAccumulatedPx + (-unconsumedDeltaYPx)).coerceIn(0f, triggerThresholdPx * 1.4f)
    return if (next >= triggerThresholdPx) {
        0f to true
    } else {
        next to false
    }
}

/**
 * Potential drop target on the Home screen when merging a dragged shortcut into a folder.
 */
data class HomeMergeCandidateDp(
    val targetId: String,
    val isFolder: Boolean,
    val centerXDp: Float,
    val centerYDp: Float
)

/**
 * Finds the nearest home icon or folder within [mergeRadiusDp] of a dragged shortcut center.
 */
fun findHomeFolderMergeTarget(
    draggedCenterXDp: Float,
    draggedCenterYDp: Float,
    candidates: List<HomeMergeCandidateDp>,
    mergeRadiusDp: Float = 36f
): HomeMergeCandidateDp? {
    var best: HomeMergeCandidateDp? = null
    var bestDist = mergeRadiusDp
    for (candidate in candidates) {
        val dist = kotlin.math.hypot(
            (draggedCenterXDp - candidate.centerXDp).toDouble(),
            (draggedCenterYDp - candidate.centerYDp).toDouble()
        ).toFloat()
        if (dist <= bestDist) {
            bestDist = dist
            best = candidate
        }
    }
    return best
}

data class HomePagedGridSpec(
    val columns: Int,
    val rows: Int,
    val topMarginDp: Float,
    val rowStepDp: Float,
    val tileWidthDp: Float = 78f,
    val tileHeightDp: Float = 80f
) {
    fun cellToPoint(col: Int, row: Int, pageIndex: Int): HomeShortcutPoint {
        val safeCol = col.coerceIn(0, (columns - 1).coerceAtLeast(0))
        val safeRow = row.coerceIn(0, (rows - 1).coerceAtLeast(0))
        val xFraction = if (columns <= 1) 0f else (safeCol.toFloat() / (columns - 1)).coerceIn(0f, 1f)
        val yDp = (topMarginDp + safeRow * rowStepDp).coerceAtLeast(4f)
        return HomeShortcutPoint(
            xFraction = xFraction,
            yDp = yDp,
            pageIndex = pageIndex.coerceAtLeast(0)
        )
    }

    fun cellRectDp(col: Int, row: Int, canvasWidthDp: Float): HomeLayoutRectDp {
        val safeCol = col.coerceIn(0, (columns - 1).coerceAtLeast(0))
        val safeRow = row.coerceIn(0, (rows - 1).coerceAtLeast(0))
        val xFraction = if (columns <= 1) 0f else (safeCol.toFloat() / (columns - 1)).coerceIn(0f, 1f)
        val leftDp = xFraction * (canvasWidthDp - tileWidthDp).coerceAtLeast(0f)
        val topDp = (topMarginDp + safeRow * rowStepDp).coerceAtLeast(4f)
        return HomeLayoutRectDp(
            key = "grid_${safeCol}_${safeRow}",
            leftDp = leftDp,
            topDp = topDp,
            widthDp = tileWidthDp,
            heightDp = tileHeightDp
        )
    }

    fun nearestCell(centerXDp: Float, centerYDp: Float, canvasWidthDp: Float): Pair<Int, Int> {
        val maxLeft = (canvasWidthDp - tileWidthDp).coerceAtLeast(1f)
        val rawLeft = (centerXDp - tileWidthDp * 0.5f).coerceIn(0f, maxLeft)
        val xFraction = (rawLeft / maxLeft).coerceIn(0f, 1f)
        val col = if (columns <= 1) 0 else (xFraction * (columns - 1)).roundToInt().coerceIn(0, columns - 1)
        val row = if (rows <= 1) 0 else {
            (((centerYDp - tileHeightDp * 0.5f) - topMarginDp) / rowStepDp)
                .roundToInt()
                .coerceIn(0, rows - 1)
        }
        return col to row
    }
}

fun computeHomePagedGridSpec(
    canvasWidthDp: Float,
    viewportHeightDp: Float,
    isLandscape: Boolean
): HomePagedGridSpec {
    val safeW = canvasWidthDp.coerceAtLeast(240f)
    val safeH = viewportHeightDp.coerceAtLeast(280f)
    val columns = if (isLandscape || safeW >= 560f) {
        ((safeW / 86f).toInt()).coerceIn(5, 8)
    } else {
        4
    }
    val topMarginDp = 8f
    val rows = ((safeH - topMarginDp) / 88f).toInt().coerceIn(4, 8)
    val rowStepDp = if (rows <= 1) {
        88f
    } else {
        ((safeH - topMarginDp - 80f) / (rows - 1)).coerceIn(82f, 108f)
    }
    return HomePagedGridSpec(
        columns = columns,
        rows = rows,
        topMarginDp = topMarginDp,
        rowStepDp = rowStepDp
    )
}

fun findNearestFreePagedGridCell(
    desiredCol: Int,
    desiredRow: Int,
    spec: HomePagedGridSpec,
    canvasWidthDp: Float,
    occupiedRects: List<HomeLayoutRectDp>
): Pair<Int, Int> {
    val safeDesiredCol = desiredCol.coerceIn(0, (spec.columns - 1).coerceAtLeast(0))
    val safeDesiredRow = desiredRow.coerceIn(0, (spec.rows - 1).coerceAtLeast(0))
    val insetDp = 10f

    fun isCellFree(col: Int, row: Int): Boolean {
        val candidate = spec.cellRectDp(col, row, canvasWidthDp)
        val cLeft = candidate.leftDp + insetDp
        val cRight = candidate.rightDp - insetDp
        val cTop = candidate.topDp + insetDp
        val cBottom = candidate.bottomDp - insetDp
        return occupiedRects.none { occ ->
            cLeft < occ.rightDp &&
                cRight > occ.leftDp &&
                cTop < occ.bottomDp &&
                cBottom > occ.topDp
        }
    }

    if (isCellFree(safeDesiredCol, safeDesiredRow)) {
        return safeDesiredCol to safeDesiredRow
    }

    var bestCell: Pair<Int, Int>? = null
    var bestDistSq = Int.MAX_VALUE
    for (r in 0 until spec.rows) {
        for (c in 0 until spec.columns) {
            if (!isCellFree(c, r)) continue
            val dc = c - safeDesiredCol
            val dr = r - safeDesiredRow
            val distSq = dc * dc + dr * dr
            if (distSq < bestDistSq) {
                bestDistSq = distSq
                bestCell = c to r
            }
        }
    }
    return bestCell ?: (safeDesiredCol to safeDesiredRow)
}

enum class PagedEdgeFlipDirection {
    NONE,
    PREVIOUS,
    NEXT,
    CREATE_NEXT
}

fun detectPagedEdgeFlipDirection(
    pointerXDp: Float,
    pointerYDp: Float,
    canvasWidthDp: Float,
    currentPage: Int,
    pageCount: Int,
    currentPageHasOtherItems: Boolean,
    edgeZoneDp: Float = 36f,
    topExcludeDp: Float = 56f
): PagedEdgeFlipDirection {
    if (pointerYDp <= topExcludeDp) return PagedEdgeFlipDirection.NONE
    if (pointerXDp <= edgeZoneDp && currentPage > 0) {
        return PagedEdgeFlipDirection.PREVIOUS
    }
    if (pointerXDp >= canvasWidthDp - edgeZoneDp) {
        return when {
            currentPage < pageCount - 1 -> PagedEdgeFlipDirection.NEXT
            currentPageHasOtherItems -> PagedEdgeFlipDirection.CREATE_NEXT
            else -> PagedEdgeFlipDirection.NONE
        }
    }
    return PagedEdgeFlipDirection.NONE
}

enum class TopDragDropZone {
    NONE,
    REMOVE,
    UNINSTALL
}

fun detectTopDragDropZone(
    pointerXDp: Float,
    pointerYDp: Float,
    startPointerYDp: Float,
    totalDragDistanceDp: Float,
    canvasWidthDp: Float,
    canUninstall: Boolean
): TopDragDropZone {
    if (pointerYDp > 52f || totalDragDistanceDp < 24f) {
        return TopDragDropZone.NONE
    }
    if (startPointerYDp <= 58f && pointerYDp >= startPointerYDp - 12f) {
        return TopDragDropZone.NONE
    }
    val center = canvasWidthDp * 0.5f
    val halfSpan = (if (canUninstall) 130f else 84f).coerceAtMost(canvasWidthDp * 0.48f)
    if (abs(pointerXDp - center) > halfSpan) {
        return TopDragDropZone.NONE
    }
    return if (canUninstall && pointerXDp >= center) {
        TopDragDropZone.UNINSTALL
    } else {
        TopDragDropZone.REMOVE
    }
}
