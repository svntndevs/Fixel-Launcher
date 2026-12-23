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
    anchorFolders: Boolean = false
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
