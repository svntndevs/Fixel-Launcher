package com.example.ui.screens

import com.example.model.HomeAppItem
import com.example.model.HomeExternalWidgetItem
import com.example.model.HomeFolderItem
import com.example.model.HomeItem
import com.example.model.HomeWidgetItem
import kotlin.math.abs

data class DragRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)

    fun contains(x: Float, y: Float, slopPx: Float = 0f): Boolean =
        width > 0f &&
            height > 0f &&
            x in (left - slopPx)..(right + slopPx) &&
            y in (top - slopPx)..(bottom + slopPx)
}

enum class DragItemKind {
    APP,
    FOLDER,
    WIDGET
}

data class GridDropEvaluation(
    val hoveredHomePage: Int? = null,
    val hoveredCellIndex: Int? = null,
    val hoveredDockSlot: Int? = null,
    val isFolderMergeTarget: Boolean = false,
    val preferredShiftDirection: Int = 0, // -1 = shift target left (drag on right), +1 = shift target right (drag on left)
    val isRemoveTarget: Boolean = false,
    val canDrop: Boolean = false
)

enum class EdgeSwitchStage {
    IDLE,
    DWELLING,
    WAITING_FOR_SETTLE,
    COOLDOWN
}

data class EdgeSwitchDecision(
    val edgeDirection: Int = 0,
    val targetPagerIndex: Int? = null
)

/**
 * Pure Lawnchair-inspired SpringLoaded page switch controller.
 *
 * Guarantees:
 * - Narrow left/right activation zones restricted vertically to the workspace band.
 * - Deliberate dwell duration before initiating a page flip.
 * - Dwell timer cancels immediately when the pointer exits the zone.
 * - Post-transition cooldown begins strictly AFTER the pager settles so holding at the edge
 *   cannot trigger rapid repeated page jumps.
 */
class EdgePageSwitchController(
    private val dwellDurationMs: Long = 600L,
    private val cooldownDurationMs: Long = 680L
) {
    var stage: EdgeSwitchStage = EdgeSwitchStage.IDLE
        private set

    private var activeEdgeDir: Int = 0
    private var edgeEnteredAtMs: Long = 0L
    private var cooldownUntilMs: Long = 0L

    fun reset() {
        stage = EdgeSwitchStage.IDLE
        activeEdgeDir = 0
        edgeEnteredAtMs = 0L
        cooldownUntilMs = 0L
    }

    fun step(
        pointerX: Float,
        pointerY: Float,
        rootLeft: Float,
        rootWidth: Float,
        workspaceTop: Float,
        workspaceBottom: Float,
        edgeZoneWidthPx: Float,
        currentPagerPage: Int,
        minHomePagerIndex: Int,
        pageCount: Int,
        isPagerScrollInProgress: Boolean,
        nowMs: Long
    ): EdgeSwitchDecision {
        if (rootWidth <= 0f || pageCount <= 0) {
            reset()
            return EdgeSwitchDecision()
        }

        val maxPagerIndex = (pageCount - 1).coerceAtLeast(minHomePagerIndex)
        val inVerticalWorkspaceBand = pointerY in workspaceTop..workspaceBottom
        val localX = pointerX - rootLeft
        val clampedEdgeWidth = edgeZoneWidthPx.coerceIn(1f, rootWidth * 0.14f)

        val dir = if (inVerticalWorkspaceBand) {
            when {
                localX < clampedEdgeWidth && currentPagerPage > minHomePagerIndex -> -1
                localX > (rootWidth - clampedEdgeWidth) && currentPagerPage < maxPagerIndex -> 1
                else -> 0
            }
        } else {
            0
        }

        if (isPagerScrollInProgress) {
            stage = EdgeSwitchStage.WAITING_FOR_SETTLE
            activeEdgeDir = 0
            edgeEnteredAtMs = 0L
            return EdgeSwitchDecision(edgeDirection = dir, targetPagerIndex = null)
        }

        if (stage == EdgeSwitchStage.WAITING_FOR_SETTLE) {
            stage = EdgeSwitchStage.COOLDOWN
            cooldownUntilMs = nowMs + cooldownDurationMs
        }

        if (stage == EdgeSwitchStage.COOLDOWN) {
            if (nowMs < cooldownUntilMs) {
                return EdgeSwitchDecision(edgeDirection = dir, targetPagerIndex = null)
            }
            stage = EdgeSwitchStage.IDLE
        }

        if (dir == 0) {
            stage = EdgeSwitchStage.IDLE
            activeEdgeDir = 0
            edgeEnteredAtMs = 0L
            return EdgeSwitchDecision(edgeDirection = 0, targetPagerIndex = null)
        }

        if (stage != EdgeSwitchStage.DWELLING || activeEdgeDir != dir) {
            stage = EdgeSwitchStage.DWELLING
            activeEdgeDir = dir
            edgeEnteredAtMs = nowMs
            return EdgeSwitchDecision(edgeDirection = dir, targetPagerIndex = null)
        }

        if (nowMs - edgeEnteredAtMs >= dwellDurationMs) {
            val nextPage = (currentPagerPage + dir).coerceIn(minHomePagerIndex, maxPagerIndex)
            return if (nextPage != currentPagerPage) {
                stage = EdgeSwitchStage.WAITING_FOR_SETTLE
                activeEdgeDir = 0
                edgeEnteredAtMs = 0L
                EdgeSwitchDecision(edgeDirection = dir, targetPagerIndex = nextPage)
            } else {
                stage = EdgeSwitchStage.COOLDOWN
                cooldownUntilMs = nowMs + cooldownDurationMs
                EdgeSwitchDecision(edgeDirection = dir, targetPagerIndex = null)
            }
        }

        return EdgeSwitchDecision(edgeDirection = dir, targetPagerIndex = null)
    }
}

object WorkspaceDropEvaluator {

    fun isPagerSettledForDrop(
        isScrollInProgress: Boolean,
        currentPage: Int,
        targetPage: Int,
        currentPageOffsetFraction: Float
    ): Boolean {
        return !isScrollInProgress &&
            currentPage == targetPage &&
            abs(currentPageOffsetFraction) < 0.04f
    }

    fun computeOccupiedCells(items: List<HomeItem>, cols: Int, rows: Int): Set<Int> {
        if (cols <= 0 || rows <= 0) return emptySet()
        val totalCells = cols * rows
        val set = mutableSetOf<Int>()
        items.forEach { item ->
            when (item) {
                is HomeAppItem, is HomeFolderItem -> {
                    if (item.cellIndex in 0 until totalCells) {
                        set.add(item.cellIndex)
                    }
                }
                is HomeWidgetItem -> {
                    val sr = item.cellIndex / cols
                    val sc = item.cellIndex % cols
                    val spanC = item.spanCols.coerceAtLeast(1)
                    val spanR = item.spanRows.coerceAtLeast(1)
                    for (dr in 0 until spanR) {
                        for (dc in 0 until spanC) {
                            val r = sr + dr
                            val c = sc + dc
                            if (r in 0 until rows && c in 0 until cols) {
                                set.add(r * cols + c)
                            }
                        }
                    }
                }
                is HomeExternalWidgetItem -> {
                    val sr = item.cellIndex / cols
                    val sc = item.cellIndex % cols
                    val spanC = item.spanCols.coerceAtLeast(1)
                    val spanR = item.spanRows.coerceAtLeast(1)
                    for (dr in 0 until spanR) {
                        for (dc in 0 until spanC) {
                            val r = sr + dr
                            val c = sc + dc
                            if (r in 0 until rows && c in 0 until cols) {
                                set.add(r * cols + c)
                            }
                        }
                    }
                }
            }
        }
        return set
    }

    fun canPlaceSpanAt(
        topRow: Int,
        leftCol: Int,
        spanCols: Int,
        spanRows: Int,
        cols: Int,
        rows: Int,
        occupied: Set<Int>
    ): Boolean {
        if (spanCols <= 0 || spanRows <= 0) return false
        if (leftCol < 0 || topRow < 0) return false
        if (leftCol + spanCols > cols || topRow + spanRows > rows) return false
        for (dr in 0 until spanRows) {
            for (dc in 0 until spanCols) {
                val cell = (topRow + dr) * cols + (leftCol + dc)
                if (cell in occupied) return false
            }
        }
        return true
    }

    /**
     * Finds a deterministic placement for a span of [spanCols] x [spanRows] without ever
     * shrinking the widget's span. First checks the desired top-left anchor, then searches
     * adjacent candidate positions within 1 cell whose footprint still relates to the drop spot.
     */
    fun findWidgetPlacement(
        desiredCol: Int,
        desiredRow: Int,
        spanCols: Int,
        spanRows: Int,
        cols: Int,
        rows: Int,
        occupied: Set<Int>
    ): Int? {
        if (spanCols <= 0 || spanRows <= 0 || spanCols > cols || spanRows > rows) {
            return null
        }
        val clampedCol = desiredCol.coerceIn(0, cols - spanCols)
        val clampedRow = desiredRow.coerceIn(0, rows - spanRows)
        if (canPlaceSpanAt(clampedRow, clampedCol, spanCols, spanRows, cols, rows, occupied)) {
            return clampedRow * cols + clampedCol
        }

        // Deterministic 1-cell neighborhood sorted by squared distance, preferring row/col stability
        val candidates = mutableListOf<Triple<Int, Int, Int>>()
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val r = (clampedRow + dr).coerceIn(0, rows - spanRows)
                val c = (clampedCol + dc).coerceIn(0, cols - spanCols)
                val distSq = (r - clampedRow) * (r - clampedRow) + (c - clampedCol) * (c - clampedCol)
                candidates.add(Triple(distSq, r, c))
            }
        }
        candidates
            .distinctBy { it.second * cols + it.third }
            .sortedWith(compareBy<Triple<Int, Int, Int>> { it.first }.thenBy { it.second }.thenBy { it.third })
            .forEach { (_, r, c) ->
                if (canPlaceSpanAt(r, c, spanCols, spanRows, cols, rows, occupied)) {
                    return r * cols + c
                }
            }
        return null
    }

    fun evaluateDropTarget(
        pointerX: Float,
        pointerY: Float,
        kind: DragItemKind,
        spanCols: Int,
        spanRows: Int,
        draggedItemId: String?,
        targetHomePage: Int,
        onFeedPage: Boolean,
        allowGridDrop: Boolean,
        cols: Int,
        rows: Int,
        pageItems: List<HomeItem>,
        removeZoneBottomY: Float?,
        dockRect: DragRect?,
        dockEnabled: Boolean,
        dockCols: Int,
        dockSlopPx: Float,
        gridRect: DragRect?,
        gridSlopPx: Float
    ): GridDropEvaluation {
        if (cols <= 0 || rows <= 0 || onFeedPage) {
            return GridDropEvaluation()
        }

        // 1. Top "Remove" target bar
        if (removeZoneBottomY != null && pointerY <= removeZoneBottomY) {
            return GridDropEvaluation(
                isRemoveTarget = true,
                canDrop = true
            )
        }

        // 2. Hotseat Dock hit-test (apps only)
        if (kind == DragItemKind.APP &&
            dockEnabled &&
            dockRect != null &&
            dockRect.contains(pointerX, pointerY, slopPx = dockSlopPx)
        ) {
            val safeDockCols = dockCols.coerceIn(1, 7)
            val relX = ((pointerX - dockRect.left) / dockRect.width).coerceIn(0f, 0.9999f)
            val slot = (relX * safeDockCols).toInt().coerceIn(0, safeDockCols - 1)
            return GridDropEvaluation(
                hoveredDockSlot = slot,
                canDrop = true
            )
        }

        // 3. Home Workspace Grid hit-test (only when pager is settled on a single page)
        if (!allowGridDrop || gridRect == null || !gridRect.contains(pointerX, pointerY, slopPx = gridSlopPx)) {
            return GridDropEvaluation()
        }

        val relX = ((pointerX - gridRect.left) / gridRect.width).coerceIn(0f, 0.9999f)
        val relY = ((pointerY - gridRect.top) / gridRect.height).coerceIn(0f, 0.9999f)
        val rawCol = (relX * cols).toInt().coerceIn(0, cols - 1)
        val rawRow = (relY * rows).toInt().coerceIn(0, rows - 1)

        val filteredPageItems = pageItems.filter { it.page == targetHomePage && it.id != draggedItemId }

        if (kind == DragItemKind.WIDGET) {
            if (spanCols <= 0 || spanRows <= 0 || spanCols > cols || spanRows > rows) {
                val fallbackRow = (rawRow - spanRows.coerceAtLeast(1) / 2).coerceIn(0, (rows - 1).coerceAtLeast(0))
                val fallbackCol = (rawCol - spanCols.coerceAtLeast(1) / 2).coerceIn(0, (cols - 1).coerceAtLeast(0))
                return GridDropEvaluation(
                    hoveredHomePage = targetHomePage,
                    hoveredCellIndex = fallbackRow * cols + fallbackCol,
                    canDrop = false
                )
            }
            val desiredCol = (rawCol - spanCols / 2).coerceIn(0, cols - spanCols)
            val desiredRow = (rawRow - spanRows / 2).coerceIn(0, rows - spanRows)
            val desiredCell = desiredRow * cols + desiredCol
            val occupied = computeOccupiedCells(filteredPageItems, cols, rows)
            if (canPlaceSpanAt(desiredRow, desiredCol, spanCols, spanRows, cols, rows, occupied)) {
                return GridDropEvaluation(
                    hoveredHomePage = targetHomePage,
                    hoveredCellIndex = desiredCell,
                    canDrop = true
                )
            }
            // Prefer moving colliding items/widgets out of the way right where the user dragged
            val reflowPlan = computeWidgetAwareReflowOverrides(
                pageItems = filteredPageItems,
                cols = cols,
                rows = rows,
                targetCell = desiredCell,
                targetSpanCols = spanCols,
                targetSpanRows = spanRows,
                draggedItemId = draggedItemId,
                draggedOrigCellOnSamePage = null
            )
            if (reflowPlan != null) {
                return GridDropEvaluation(
                    hoveredHomePage = targetHomePage,
                    hoveredCellIndex = desiredCell,
                    canDrop = true
                )
            }
            val validCell = findWidgetPlacement(
                desiredCol = desiredCol,
                desiredRow = desiredRow,
                spanCols = spanCols,
                spanRows = spanRows,
                cols = cols,
                rows = rows,
                occupied = occupied
            )
            return if (validCell != null) {
                GridDropEvaluation(
                    hoveredHomePage = targetHomePage,
                    hoveredCellIndex = validCell,
                    canDrop = true
                )
            } else {
                GridDropEvaluation(
                    hoveredHomePage = targetHomePage,
                    hoveredCellIndex = desiredCell,
                    canDrop = false
                )
            }
        }

        // Single-cell item (App or Folder)
        val targetCell = rawRow * cols + rawCol
        val occupant = filteredPageItems.firstOrNull { item ->
            when (item) {
                is HomeAppItem, is HomeFolderItem -> item.cellIndex == targetCell
                is HomeWidgetItem -> {
                    val sr = item.cellIndex / cols
                    val sc = item.cellIndex % cols
                    rawRow in sr until (sr + item.spanRows.coerceAtLeast(1)) &&
                        rawCol in sc until (sc + item.spanCols.coerceAtLeast(1))
                }
                is HomeExternalWidgetItem -> {
                    val sr = item.cellIndex / cols
                    val sc = item.cellIndex % cols
                    rawRow in sr until (sr + item.spanRows.coerceAtLeast(1)) &&
                        rawCol in sc until (sc + item.spanCols.coerceAtLeast(1))
                }
            }
        }

        val isWidgetOccupant = occupant is HomeWidgetItem || occupant is HomeExternalWidgetItem
        val canReflowWidget = if (isWidgetOccupant) {
            computeWidgetAwareReflowOverrides(
                pageItems = filteredPageItems,
                cols = cols,
                rows = rows,
                targetCell = targetCell,
                targetSpanCols = 1,
                targetSpanRows = 1,
                draggedItemId = draggedItemId,
                draggedOrigCellOnSamePage = null
            ) != null
        } else {
            false
        }
        val isSingleCellOccupant = occupant is HomeAppItem || occupant is HomeFolderItem
        val cellRelX = ((relX * cols) - rawCol).coerceIn(0f, 1f)
        val preferredShiftDirection = when {
            !isSingleCellOccupant -> 0
            cellRelX > (1f - EDGE_REPLACE_ZONE_FRACTION) -> -1 // dragged icon on right -> shift target left
            cellRelX < EDGE_REPLACE_ZONE_FRACTION -> 1         // dragged icon on left -> shift target right
            else -> 0
        }
        val isFolderMerge = !isWidgetOccupant &&
            kind == DragItemKind.APP &&
            isSingleCellOccupant &&
            preferredShiftDirection == 0

        return GridDropEvaluation(
            hoveredHomePage = targetHomePage,
            hoveredCellIndex = targetCell,
            isFolderMergeTarget = isFolderMerge,
            preferredShiftDirection = preferredShiftDirection,
            canDrop = !isWidgetOccupant || canReflowWidget
        )
    }

    const val EDGE_REPLACE_ZONE_FRACTION = 0.22f
    const val FOLDER_GROUP_DWELL_MS = 1000L

    fun shouldAllowWorkspaceReflow(
        dragKind: DragItemKind,
        isFolderMergeTarget: Boolean
    ): Boolean = !isFolderMergeTarget

    fun shouldStartFolderDwell(
        dragKind: DragItemKind,
        hoveredHomePage: Int?,
        hoveredCellIndex: Int?,
        hoveredDockSlot: Int?,
        isRemoveTarget: Boolean,
        isFolderMergeTarget: Boolean
    ): Boolean {
        return dragKind == DragItemKind.APP &&
            hoveredHomePage != null &&
            hoveredCellIndex != null &&
            hoveredDockSlot == null &&
            !isRemoveTarget &&
            isFolderMergeTarget
    }

    fun shouldMatchPendingDropSnap(
        snapItemId: String?,
        snapPage: Int,
        snapCell: Int,
        targetItemId: String,
        targetPage: Int,
        targetCell: Int,
        allowCellFallbackSnap: Boolean
    ): Boolean {
        if (snapItemId != null) {
            return snapItemId == targetItemId
        }
        return allowCellFallbackSnap && snapPage == targetPage && snapCell == targetCell
    }
}
