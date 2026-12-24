package com.example

import com.example.model.HomeAppItem
import com.example.model.HomeFolderItem
import com.example.model.HomeWidgetItem
import com.example.model.WidgetType
import com.example.ui.screens.computeHomeReflowOverrides
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDragReflowHelperTest {

    @Test
    fun `empty cell returns empty overrides map`() {
        val items = listOf(
            HomeAppItem(id = "a1", componentKey = "pkg/1", page = 0, cellIndex = 0)
        )
        val overrides = computeHomeReflowOverrides(
            pageItems = items,
            cols = 4,
            rows = 5,
            targetCell = 5,
            draggedItemId = "other",
            draggedOrigCellOnSamePage = null
        )
        assertNotNull(overrides)
        assertTrue(overrides!!.isEmpty())
    }

    @Test
    fun `reflow shifts apps around fixed multi-cell widget without overlap or out-of-bounds`() {
        // 4x4 grid; 2x2 widget sits at cells (0,1,4,5); apps at cells 2 and 3
        val widget = HomeWidgetItem(
            id = "w1",
            widgetType = WidgetType.DIGITAL_CLOCK,
            page = 0,
            cellIndex = 0,
            spanCols = 2,
            spanRows = 2
        )
        val app2 = HomeAppItem(id = "a2", componentKey = "pkg/2", page = 0, cellIndex = 2)
        val app3 = HomeAppItem(id = "a3", componentKey = "pkg/3", page = 0, cellIndex = 3)

        val overrides = computeHomeReflowOverrides(
            pageItems = listOf(widget, app2, app3),
            cols = 4,
            rows = 4,
            targetCell = 2,
            draggedItemId = "dragged",
            draggedOrigCellOnSamePage = null
        )
        assertNotNull(overrides)
        val newCellA2 = overrides!!["a2"] ?: app2.cellIndex
        val newCellA3 = overrides["a3"] ?: app3.cellIndex

        val widgetCells = setOf(0, 1, 4, 5)
        assertFalse(newCellA2 in widgetCells)
        assertFalse(newCellA3 in widgetCells)
        assertFalse(newCellA2 == 2)
        assertFalse(newCellA3 == 2)
        assertFalse(newCellA2 == newCellA3)
        assertTrue(newCellA2 in 0 until 16)
        assertTrue(newCellA3 in 0 until 16)
    }

    @Test
    fun `reflow returns null for widget cells, out-of-bounds target, and full pages`() {
        val widget = HomeWidgetItem(
            id = "w1",
            widgetType = WidgetType.DIGITAL_CLOCK,
            page = 0,
            cellIndex = 0,
            spanCols = 2,
            spanRows = 1
        )
        assertNull(
            computeHomeReflowOverrides(
                pageItems = listOf(widget),
                cols = 4,
                rows = 4,
                targetCell = 1,
                draggedItemId = "dragged",
                draggedOrigCellOnSamePage = null
            )
        )
        assertNull(
            computeHomeReflowOverrides(
                pageItems = listOf(widget),
                cols = 4,
                rows = 4,
                targetCell = 16,
                draggedItemId = "dragged",
                draggedOrigCellOnSamePage = null
            )
        )

        val fullApps = (0 until 16).map { idx ->
            HomeAppItem(id = "app_$idx", componentKey = "pkg/$idx", page = 0, cellIndex = idx)
        }
        assertNull(
            computeHomeReflowOverrides(
                pageItems = fullApps,
                cols = 4,
                rows = 4,
                targetCell = 5,
                draggedItemId = "external_dragged",
                draggedOrigCellOnSamePage = null
            )
        )
        assertEquals(16, fullApps.size)
    }

    @Test
    fun `reflow anchors folders when anchorFolders is enabled`() {
        val app1 = HomeAppItem(id = "a1", componentKey = "pkg/1", page = 0, cellIndex = 1)
        val app2 = HomeAppItem(id = "a2", componentKey = "pkg/2", page = 0, cellIndex = 2)
        val folder = HomeFolderItem(
            id = "f3",
            title = "Folder",
            appComponentKeys = listOf("pkg/x", "pkg/y"),
            page = 0,
            cellIndex = 3
        )
        // Targeting the folder cell itself is rejected when folders are anchored
        assertNull(
            computeHomeReflowOverrides(
                pageItems = listOf(app1, app2, folder),
                cols = 4,
                rows = 4,
                targetCell = 3,
                draggedItemId = "dragged_app",
                draggedOrigCellOnSamePage = null,
                anchorFolders = true
            )
        )
        // Reflowing past an anchored folder never moves the folder
        val overrides = computeHomeReflowOverrides(
            pageItems = listOf(app1, app2, folder),
            cols = 4,
            rows = 4,
            targetCell = 2,
            draggedItemId = "dragged_app",
            draggedOrigCellOnSamePage = null,
            anchorFolders = true
        )
        assertNotNull(overrides)
        assertFalse(overrides!!.containsKey(folder.id))
        assertEquals(4, overrides[app2.id])
    }

    @Test
    fun `reflow honors preferredShiftDirection for both icons and folders`() {
        // Row 0: [empty(0), folder(1), empty(2), app(3)]
        val folder = HomeFolderItem(
            id = "f1",
            title = "Tools",
            appComponentKeys = listOf("pkg/a", "pkg/b"),
            page = 0,
            cellIndex = 1
        )
        val app = HomeAppItem(id = "a3", componentKey = "pkg/c", page = 0, cellIndex = 3)

        // Dragging on the RIGHT side of folder (-1) shifts folder LEFT to cell 0
        val shiftLeftOverrides = computeHomeReflowOverrides(
            pageItems = listOf(folder, app),
            cols = 4,
            rows = 4,
            targetCell = 1,
            draggedItemId = "other",
            draggedOrigCellOnSamePage = null,
            anchorFolders = false,
            preferredShiftDirection = -1
        )
        assertEquals(0, shiftLeftOverrides?.get("f1"))

        // Dragging on the LEFT side of folder (+1) shifts folder RIGHT to cell 2
        val shiftRightOverrides = computeHomeReflowOverrides(
            pageItems = listOf(folder, app),
            cols = 4,
            rows = 4,
            targetCell = 1,
            draggedItemId = "other",
            draggedOrigCellOnSamePage = null,
            anchorFolders = false,
            preferredShiftDirection = 1
        )
        assertEquals(2, shiftRightOverrides?.get("f1"))
    }

    @Test
    fun `widget-aware reflow moves widget and cascades icons when app dragged onto top widget`() {
        // 4x5 grid; 4x2 clock widget at row 0..1 (cells 0..7); folder at row 2 col 0 (cell 8)
        val clock = HomeWidgetItem(
            id = "clock",
            widgetType = WidgetType.DIGITAL_CLOCK,
            page = 0,
            cellIndex = 0,
            spanCols = 4,
            spanRows = 2
        )
        val folder = HomeFolderItem(
            id = "folder",
            title = "Apps",
            appComponentKeys = listOf("pkg/a", "pkg/b"),
            page = 0,
            cellIndex = 8
        )
        val overrides = com.example.ui.screens.computeWidgetAwareReflowOverrides(
            pageItems = listOf(clock, folder),
            cols = 4,
            rows = 5,
            targetCell = 1, // dragged from folder onto top widget row 0 col 1
            targetSpanCols = 1,
            targetSpanRows = 1,
            draggedItemId = null,
            draggedOrigCellOnSamePage = null
        )
        assertNotNull(overrides)
        val newClockCell = overrides!!["clock"] ?: clock.cellIndex
        val newFolderCell = overrides["folder"] ?: folder.cellIndex
        // Clock shifts down from row 0..1 to row 1..2 (cell 4)
        assertEquals(4, newClockCell)
        // Folder moves cleanly out of row 2 so nothing overlaps the clock or target cell 1
        assertTrue(newFolderCell >= 12)
        assertTrue(newFolderCell in 0 until 20)
    }

    @Test
    fun `widget-aware reflow moves existing widget when another widget is dragged onto it`() {
        // 4x5 grid; 4x1 weather at row 0 (cell 0); dragging 4x2 clock onto row 0 (cell 0)
        val weather = HomeWidgetItem(
            id = "weather",
            widgetType = WidgetType.WEATHER,
            page = 0,
            cellIndex = 0,
            spanCols = 4,
            spanRows = 1
        )
        val clock = HomeWidgetItem(
            id = "clock",
            widgetType = WidgetType.DIGITAL_CLOCK,
            page = 0,
            cellIndex = 12,
            spanCols = 4,
            spanRows = 2
        )
        val overrides = com.example.ui.screens.computeWidgetAwareReflowOverrides(
            pageItems = listOf(weather, clock),
            cols = 4,
            rows = 5,
            targetCell = 0,
            targetSpanCols = 4,
            targetSpanRows = 2,
            draggedItemId = "clock",
            draggedOrigCellOnSamePage = 12
        )
        assertNotNull(overrides)
        val newWeatherCell = overrides!!["weather"] ?: weather.cellIndex
        // Weather pushed cleanly below the 4x2 clock (row 2 -> cell 8)
        assertEquals(8, newWeatherCell)
    }

    @Test
    fun `widget-aware reflow returns null when grid is mathematically full`() {
        // 4x5 grid filled completely with 20 single-cell apps; dragging a new app onto cell 0 cannot fit
        val fullApps = (0 until 20).map { idx ->
            HomeAppItem(id = "app_$idx", componentKey = "pkg/$idx", page = 0, cellIndex = idx)
        }
        assertNull(
            com.example.ui.screens.computeWidgetAwareReflowOverrides(
                pageItems = fullApps,
                cols = 4,
                rows = 5,
                targetCell = 0,
                targetSpanCols = 1,
                targetSpanRows = 1,
                draggedItemId = null,
                draggedOrigCellOnSamePage = null
            )
        )
    }
}
