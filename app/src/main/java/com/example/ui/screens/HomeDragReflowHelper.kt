package com.example.ui.screens

import com.example.model.HomeAppItem
import com.example.model.HomeExternalWidgetItem
import com.example.model.HomeFolderItem
import com.example.model.HomeItem
import com.example.model.HomeWidgetItem

/**
 * Computes Pixel-style cell index overrides for single-cell items (apps & folders) on a Home page
 * when a dragged item dwells over an occupied cell.
 *
 * Widgets ([HomeWidgetItem] and [HomeExternalWidgetItem]) stay anchored as fixed obstacles, and
 * single-cell icons flow around them left or right into the nearest vacant cell.
 *
 * Returns:
 * - `null` if [targetCell] is out of bounds, blocked by a widget, or no free non-widget cell exists.
 * - an empty map if [targetCell] is already unoccupied.
 * - a non-empty map of `itemId -> newCellIndex` if existing icons should shift to vacate [targetCell].
 */
fun computeHomeReflowOverrides(
    pageItems: List<HomeItem>,
    cols: Int,
    rows: Int,
    targetCell: Int,
    draggedItemId: String?,
    draggedOrigCellOnSamePage: Int?,
    anchorFolders: Boolean = false,
    preferredShiftDirection: Int = 0
): Map<String, Int>? {
    if (cols <= 0 || rows <= 0) return null
    val totalCells = cols * rows
    if (targetCell !in 0 until totalCells) return null

    val otherItems = pageItems.filter { it.id != draggedItemId }
    val anchoredCells = mutableSetOf<Int>()
    otherItems.forEach { item ->
        when (item) {
            is HomeWidgetItem, is HomeExternalWidgetItem -> {
                val (spanCols, spanRows) = when (item) {
                    is HomeWidgetItem -> item.spanCols to item.spanRows
                    is HomeExternalWidgetItem -> item.spanCols to item.spanRows
                }
                val startRow = (item.cellIndex / cols).coerceIn(0, rows - 1)
                val startCol = (item.cellIndex % cols).coerceIn(0, cols - 1)
                val clampedCols = spanCols.coerceIn(1, cols - startCol)
                val clampedRows = spanRows.coerceIn(1, rows - startRow)
                for (dr in 0 until clampedRows) {
                    for (dc in 0 until clampedCols) {
                        anchoredCells.add((startRow + dr) * cols + (startCol + dc))
                    }
                }
            }
            is HomeFolderItem -> {
                if (anchorFolders && item.cellIndex in 0 until totalCells) {
                    anchoredCells.add(item.cellIndex)
                }
            }
            else -> Unit
        }
    }

    if (targetCell in anchoredCells) return null

    val movableByCell = mutableMapOf<Int, HomeItem>()
    otherItems.forEach { item ->
        val isMovableType = item is HomeAppItem || (!anchorFolders && item is HomeFolderItem)
        if (isMovableType &&
            item.cellIndex in 0 until totalCells &&
            item.cellIndex !in anchoredCells
        ) {
            movableByCell[item.cellIndex] = item
        }
    }

    if (!movableByCell.containsKey(targetCell)) {
        return emptyMap()
    }

    val movableOrder = (0 until totalCells).filter { it !in anchoredCells }
    val targetPos = movableOrder.indexOf(targetCell)
    if (targetPos < 0) return null

    var leftEmptyPos = -1
    for (p in (targetPos - 1) downTo 0) {
        if (!movableByCell.containsKey(movableOrder[p])) {
            leftEmptyPos = p
            break
        }
    }

    var rightEmptyPos = -1
    for (p in (targetPos + 1) until movableOrder.size) {
        if (!movableByCell.containsKey(movableOrder[p])) {
            rightEmptyPos = p
            break
        }
    }

    if (leftEmptyPos < 0 && rightEmptyPos < 0) {
        return null
    }

    val shiftLeft: Boolean = when {
        leftEmptyPos < 0 -> false
        rightEmptyPos < 0 -> true
        preferredShiftDirection < 0 -> true
        preferredShiftDirection > 0 -> false
        draggedOrigCellOnSamePage != null && draggedOrigCellOnSamePage in movableOrder -> {
            val origPos = movableOrder.indexOf(draggedOrigCellOnSamePage)
            when {
                origPos < targetPos -> true
                origPos > targetPos -> false
                else -> (rightEmptyPos - targetPos) > (targetPos - leftEmptyPos)
            }
        }
        else -> {
            val leftDist = targetPos - leftEmptyPos
            val rightDist = rightEmptyPos - targetPos
            leftDist < rightDist
        }
    }

    val overrides = mutableMapOf<String, Int>()
    if (shiftLeft) {
        for (p in (leftEmptyPos + 1)..targetPos) {
            val occupant = movableByCell[movableOrder[p]] ?: continue
            overrides[occupant.id] = movableOrder[p - 1]
        }
    } else {
        for (p in targetPos until rightEmptyPos) {
            val occupant = movableByCell[movableOrder[p]] ?: continue
            overrides[occupant.id] = movableOrder[p + 1]
        }
    }

    if (overrides.isEmpty()) return null

    // Verify complete atomic plan: no anchored collision, no out-of-bounds, and no duplicate target cells
    val finalCells = mutableSetOf(targetCell)
    otherItems.forEach { item ->
        val isMovableType = item is HomeAppItem || (!anchorFolders && item is HomeFolderItem)
        if (isMovableType) {
            val finalCell = overrides[item.id] ?: item.cellIndex
            if (finalCell !in 0 until totalCells) return null
            if (finalCell in anchoredCells) return null
            if (!finalCells.add(finalCell)) return null
        }
    }
    return overrides
}

/**
 * Widget-aware reflow solver that lets apps, folders, and widgets displace existing
 * [HomeWidgetItem]s and [HomeExternalWidgetItem]s (as well as apps and folders)
 * without ever shrinking a widget's span or creating overlaps.
 *
 * Returns:
 * - `null` if [targetCell] is out of bounds, the span exceeds the grid, or no valid non-overlapping layout exists.
 * - an empty map if the target footprint is already clear.
 * - a map of `itemId -> newCellIndex` for every displaced item (apps, folders, and/or widgets).
 */
fun computeWidgetAwareReflowOverrides(
    pageItems: List<HomeItem>,
    cols: Int,
    rows: Int,
    targetCell: Int,
    targetSpanCols: Int = 1,
    targetSpanRows: Int = 1,
    draggedItemId: String?,
    draggedOrigCellOnSamePage: Int?,
    anchorFolders: Boolean = false,
    preferredShiftDirection: Int = 0
): Map<String, Int>? {
    if (cols <= 0 || rows <= 0) return null
    if (targetSpanCols <= 0 || targetSpanRows <= 0 || targetSpanCols > cols || targetSpanRows > rows) {
        return null
    }
    val totalCells = cols * rows
    if (targetCell !in 0 until totalCells) return null
    val targetRow = targetCell / cols
    val targetCol = targetCell % cols
    if (targetRow + targetSpanRows > rows || targetCol + targetSpanCols > cols) return null

    val otherItems = pageItems.filter { it.id != draggedItemId }
    val targetFootprint = rectCells(targetRow, targetCol, targetSpanCols, targetSpanRows, cols)

    val itemById = otherItems.associateBy { it.id }
    val initialPositions = mutableMapOf<String, Int>()
    otherItems.forEach { item ->
        val (sc, sr) = itemSpan(item)
        if (sc > cols || sr > rows) return null
        initialPositions[item.id] = item.cellIndex.coerceIn(0, totalCells - 1)
    }

    // Fast path: already completely clear
    val initiallyColliding = otherItems.filter { item ->
        itemFootprintCells(item, initialPositions.getValue(item.id), cols, rows)
            .any { it in targetFootprint }
    }
    if (initiallyColliding.isEmpty()) {
        return emptyMap()
    }

    // Fast path: single-cell target hitting only single-cell app/folder preserves horizontal left/right feel
    if (targetSpanCols == 1 && targetSpanRows == 1 &&
        initiallyColliding.all { it is HomeAppItem || it is HomeFolderItem }
    ) {
        val horizontal = computeHomeReflowOverrides(
            pageItems = pageItems,
            cols = cols,
            rows = rows,
            targetCell = targetCell,
            draggedItemId = draggedItemId,
            draggedOrigCellOnSamePage = draggedOrigCellOnSamePage,
            anchorFolders = anchorFolders,
            preferredShiftDirection = preferredShiftDirection
        )
        if (horizontal != null) {
            return horizontal
        }
    }

    // Quick feasibility check: total cell area must fit within the grid
    val totalRequiredArea = targetFootprint.size + otherItems.sumOf { item ->
        val (sc, sr) = itemSpan(item)
        sc * sr
    }
    if (totalRequiredArea > totalCells) {
        return null
    }

    // Choose natural push directions based on approach side and target row
    val origRow = draggedOrigCellOnSamePage?.takeIf { it in 0 until totalCells }?.div(cols)
    val candidateDirections = buildList {
        when {
            preferredShiftDirection < 0 -> {
                add(0 to -1)
                add(0 to 1)
            }
            preferredShiftDirection > 0 -> {
                add(0 to 1)
                add(0 to -1)
            }
        }
        if (origRow != null && origRow < targetRow) {
            add(-1 to 0) // dragged from above -> push obstacle up toward origin
            add(1 to 0)
        } else {
            add(1 to 0)  // dragged from below or top/folder -> push obstacle down
            add(-1 to 0)
        }
        add(0 to 1)
        add(0 to -1)
    }.distinct()

    // Phase 1: Try clean directional cascade push (preserves visual order!)
    for ((dr, dc) in candidateDirections) {
        val result = tryDirectionalCascadePush(
            otherItems = otherItems,
            itemById = itemById,
            initialPositions = initialPositions,
            targetRow = targetRow,
            targetCol = targetCol,
            targetSpanCols = targetSpanCols,
            targetSpanRows = targetSpanRows,
            targetFootprint = targetFootprint,
            cols = cols,
            rows = rows,
            dr = dr,
            dc = dc
        )
        if (result != null) {
            return result
        }
    }

    // Phase 2: Fallback nearest-spot relocation (first keeping non-colliding widgets anchored,
    // then allowing all widgets to relocate if the page is tight).
    val relocStrict = tryNearestRelocation(
        otherItems = otherItems,
        initialPositions = initialPositions,
        targetFootprint = targetFootprint,
        cols = cols,
        rows = rows,
        allowMovingNonCollidingWidgets = false,
        preferredShiftDirection = preferredShiftDirection
    )
    if (relocStrict != null) return relocStrict

    return tryNearestRelocation(
        otherItems = otherItems,
        initialPositions = initialPositions,
        targetFootprint = targetFootprint,
        cols = cols,
        rows = rows,
        allowMovingNonCollidingWidgets = true,
        preferredShiftDirection = preferredShiftDirection
    )
}

private fun itemSpan(item: HomeItem): Pair<Int, Int> = when (item) {
    is HomeWidgetItem -> item.spanCols.coerceAtLeast(1) to item.spanRows.coerceAtLeast(1)
    is HomeExternalWidgetItem -> item.spanCols.coerceAtLeast(1) to item.spanRows.coerceAtLeast(1)
    else -> 1 to 1
}

private fun isWidgetItem(item: HomeItem): Boolean =
    item is HomeWidgetItem || item is HomeExternalWidgetItem

private fun rectCells(topRow: Int, leftCol: Int, spanCols: Int, spanRows: Int, cols: Int): Set<Int> {
    val cells = HashSet<Int>(spanCols * spanRows)
    for (dr in 0 until spanRows) {
        for (dc in 0 until spanCols) {
            cells.add((topRow + dr) * cols + (leftCol + dc))
        }
    }
    return cells
}

private fun itemFootprintCells(item: HomeItem, cellIndex: Int, cols: Int, rows: Int): Set<Int> {
    val (spanCols, spanRows) = itemSpan(item)
    val row = (cellIndex / cols).coerceIn(0, (rows - spanRows).coerceAtLeast(0))
    val col = (cellIndex % cols).coerceIn(0, (cols - spanCols).coerceAtLeast(0))
    return rectCells(row, col, spanCols.coerceAtMost(cols), spanRows.coerceAtMost(rows), cols)
}

private fun tryDirectionalCascadePush(
    otherItems: List<HomeItem>,
    itemById: Map<String, HomeItem>,
    initialPositions: Map<String, Int>,
    targetRow: Int,
    targetCol: Int,
    targetSpanCols: Int,
    targetSpanRows: Int,
    targetFootprint: Set<Int>,
    cols: Int,
    rows: Int,
    dr: Int,
    dc: Int
): Map<String, Int>? {
    val positions = initialPositions.toMutableMap()
    val fixedCells = targetFootprint.toMutableSet()
    val placedIds = mutableSetOf<String>()
    val queue = ArrayDeque<String>()

    // Seed with items initially overlapping the target footprint
    otherItems
        .filter { item ->
            itemFootprintCells(item, positions.getValue(item.id), cols, rows)
                .any { it in targetFootprint }
        }
        .sortedByDescending { item ->
            val (sc, sr) = itemSpan(item)
            sc * sr
        }
        .forEach { queue.addLast(it.id) }

    var steps = 0
    val maxSteps = otherItems.size * 6 + 8
    while (queue.isNotEmpty()) {
        if (++steps > maxSteps) return null
        val id = queue.removeFirst()
        if (id in placedIds) continue
        val item = itemById[id] ?: continue
        val (sc, sr) = itemSpan(item)
        val curCell = positions.getValue(id)
        val curRow = curCell / cols
        val curCol = curCell % cols

        val currentFootprint = rectCells(curRow, curCol, sc, sr, cols)
        if (currentFootprint.none { it in fixedCells }) {
            // Still clear of already-fixed items; defer until done unless bumped later
            continue
        }

        // Compute minimal shift along (dr, dc) to clear target/current fixed area
        var newRow = curRow
        var newCol = curCol
        val shiftStep = when {
            dr > 0 -> ((targetRow + targetSpanRows) - curRow).coerceAtLeast(1)
            dr < 0 -> (curRow + sr - targetRow).coerceAtLeast(1)
            dc > 0 -> ((targetCol + targetSpanCols) - curCol).coerceAtLeast(1)
            dc < 0 -> (curCol + sc - targetCol).coerceAtLeast(1)
            else -> 1
        }
        var foundSpot: Int? = null
        var attemptRow = curRow + dr * shiftStep
        var attemptCol = curCol + dc * shiftStep
        while (attemptRow in 0..(rows - sr) && attemptCol in 0..(cols - sc)) {
            val candFootprint = rectCells(attemptRow, attemptCol, sc, sr, cols)
            if (candFootprint.none { it in fixedCells }) {
                foundSpot = attemptRow * cols + attemptCol
                break
            }
            attemptRow += dr
            attemptCol += dc
        }

        // If pure ray push hit grid edge, try stepping 1 unit at a time from current spot
        if (foundSpot == null) {
            var r = curRow + dr
            var c = curCol + dc
            while (r in 0..(rows - sr) && c in 0..(cols - sc)) {
                val candFootprint = rectCells(r, c, sc, sr, cols)
                if (candFootprint.none { it in fixedCells }) {
                    foundSpot = r * cols + c
                    break
                }
                r += dr
                c += dc
            }
        }

        // Single-cell items can slide to the nearest free spot when pushed into a wall
        if (foundSpot == null && !isWidgetItem(item)) {
            foundSpot = findNearestFreePlacement(
                origRow = curRow,
                origCol = curCol,
                spanCols = sc,
                spanRows = sr,
                cols = cols,
                rows = rows,
                blocked = fixedCells,
                preferredDr = dr,
                preferredDc = dc
            )
        }

        if (foundSpot == null) return null
        newRow = foundSpot / cols
        newCol = foundSpot % cols
        val newFootprint = rectCells(newRow, newCol, sc, sr, cols)
        positions[id] = foundSpot
        fixedCells.addAll(newFootprint)
        placedIds.add(id)

        // Enqueue any unplaced items bumped by this new footprint
        otherItems.forEach { other ->
            if (other.id !in placedIds) {
                val otherCell = positions.getValue(other.id)
                val otherFootprint = itemFootprintCells(other, otherCell, cols, rows)
                if (otherFootprint.any { it in newFootprint }) {
                    queue.addLast(other.id)
                }
            }
        }
    }

    // Place any remaining unplaced single-cell/widget items that might collide with each other
    val remaining = otherItems.filter { it.id !in placedIds }
    for (item in remaining) {
        val (sc, sr) = itemSpan(item)
        val curCell = positions.getValue(item.id)
        val fp = itemFootprintCells(item, curCell, cols, rows)
        if (fp.any { it in fixedCells }) {
            val spot = findNearestFreePlacement(
                origRow = curCell / cols,
                origCol = curCell % cols,
                spanCols = sc,
                spanRows = sr,
                cols = cols,
                rows = rows,
                blocked = fixedCells,
                preferredDr = dr,
                preferredDc = dc
            ) ?: return null
            positions[item.id] = spot
            fixedCells.addAll(itemFootprintCells(item, spot, cols, rows))
        } else {
            fixedCells.addAll(fp)
        }
    }

    return buildValidatedDiff(otherItems, initialPositions, positions, targetFootprint, cols, rows)
}

private fun tryNearestRelocation(
    otherItems: List<HomeItem>,
    initialPositions: Map<String, Int>,
    targetFootprint: Set<Int>,
    cols: Int,
    rows: Int,
    allowMovingNonCollidingWidgets: Boolean,
    preferredShiftDirection: Int
): Map<String, Int>? {
    val occupied = targetFootprint.toMutableSet()
    val positions = initialPositions.toMutableMap()
    val placedIds = mutableSetOf<String>()
    val preferredDc = when {
        preferredShiftDirection < 0 -> -1
        preferredShiftDirection > 0 -> 1
        else -> 0
    }

    // 1. Lock non-colliding widgets first if requested
    if (!allowMovingNonCollidingWidgets) {
        otherItems.filter { isWidgetItem(it) }.forEach { widget ->
            val fp = itemFootprintCells(widget, initialPositions.getValue(widget.id), cols, rows)
            if (fp.none { it in occupied }) {
                occupied.addAll(fp)
                placedIds.add(widget.id)
            }
        }
    }

    // 2. Place remaining widgets (largest area first), preferring their original position if clear
    val widgetsToPlace = otherItems
        .filter { isWidgetItem(it) && it.id !in placedIds }
        .sortedWith(
            compareByDescending<HomeItem> {
                val (sc, sr) = itemSpan(it)
                sc * sr
            }.thenBy { initialPositions.getValue(it.id) }
        )
    for (widget in widgetsToPlace) {
        val (sc, sr) = itemSpan(widget)
        val origCell = initialPositions.getValue(widget.id)
        val origFp = itemFootprintCells(widget, origCell, cols, rows)
        val placedCell = if (origFp.none { it in occupied }) {
            origCell
        } else {
            findNearestFreePlacement(
                origRow = origCell / cols,
                origCol = origCell % cols,
                spanCols = sc,
                spanRows = sr,
                cols = cols,
                rows = rows,
                blocked = occupied,
                preferredDr = 1,
                preferredDc = preferredDc
            ) ?: return null
        }
        positions[widget.id] = placedCell
        occupied.addAll(itemFootprintCells(widget, placedCell, cols, rows))
        placedIds.add(widget.id)
    }

    // 3. Keep non-colliding single-cell items in place
    val singleItems = otherItems.filter { !isWidgetItem(it) }
    singleItems.forEach { item ->
        val origCell = initialPositions.getValue(item.id)
        val fp = itemFootprintCells(item, origCell, cols, rows)
        if (fp.none { it in occupied }) {
            occupied.addAll(fp)
            placedIds.add(item.id)
        }
    }

    // 4. Relocate colliding single-cell items to nearest free cells
    singleItems
        .filter { it.id !in placedIds }
        .sortedBy { initialPositions.getValue(it.id) }
        .forEach { item ->
            val origCell = initialPositions.getValue(item.id)
            val newCell = findNearestFreePlacement(
                origRow = origCell / cols,
                origCol = origCell % cols,
                spanCols = 1,
                spanRows = 1,
                cols = cols,
                rows = rows,
                blocked = occupied,
                preferredDr = 1,
                preferredDc = preferredDc
            ) ?: return null
            positions[item.id] = newCell
            occupied.add(newCell)
            placedIds.add(item.id)
        }

    return buildValidatedDiff(otherItems, initialPositions, positions, targetFootprint, cols, rows)
}

private fun findNearestFreePlacement(
    origRow: Int,
    origCol: Int,
    spanCols: Int,
    spanRows: Int,
    cols: Int,
    rows: Int,
    blocked: Set<Int>,
    preferredDr: Int,
    preferredDc: Int
): Int? {
    var bestCell: Int? = null
    var bestScore = Int.MAX_VALUE
    for (r in 0..(rows - spanRows)) {
        for (c in 0..(cols - spanCols)) {
            val fp = rectCells(r, c, spanCols, spanRows, cols)
            if (fp.any { it in blocked }) continue
            val dRow = r - origRow
            val dCol = c - origCol
            val distSq = dRow * dRow + dCol * dCol
            val dirPenalty = when {
                preferredDc != 0 && dCol * preferredDc > 0 -> 0
                preferredDr != 0 && dRow * preferredDr > 0 -> 0
                preferredDc != 0 && dCol * preferredDc < 0 -> 2
                preferredDr != 0 && dRow * preferredDr < 0 -> 2
                else -> 1
            }
            val score = distSq * 4 + dirPenalty
            if (score < bestScore) {
                bestScore = score
                bestCell = r * cols + c
            }
        }
    }
    return bestCell
}

private fun buildValidatedDiff(
    otherItems: List<HomeItem>,
    initialPositions: Map<String, Int>,
    finalPositions: Map<String, Int>,
    targetFootprint: Set<Int>,
    cols: Int,
    rows: Int
): Map<String, Int>? {
    val used = targetFootprint.toMutableSet()
    val diff = mutableMapOf<String, Int>()
    for (item in otherItems) {
        val (sc, sr) = itemSpan(item)
        val cell = finalPositions.getValue(item.id)
        val row = cell / cols
        val col = cell % cols
        if (row < 0 || col < 0 || row + sr > rows || col + sc > cols) return null
        val fp = rectCells(row, col, sc, sr, cols)
        if (fp.any { !used.add(it) }) return null
        if (cell != initialPositions.getValue(item.id)) {
            diff[item.id] = cell
        }
    }
    return diff
}

