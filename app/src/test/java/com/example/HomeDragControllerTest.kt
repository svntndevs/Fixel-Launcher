package com.example

import com.example.model.HomeAppItem
import com.example.model.HomeFolderItem
import com.example.model.HomeWidgetItem
import com.example.model.WidgetType
import com.example.ui.screens.DragItemKind
import com.example.ui.screens.DragRect
import com.example.ui.screens.EdgePageSwitchController
import com.example.ui.screens.EdgeSwitchStage
import com.example.ui.screens.WorkspaceDropEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDragControllerTest {

    private val gridRect = DragRect(left = 40f, top = 200f, right = 1040f, bottom = 1400f)
    private val dockRect = DragRect(left = 40f, top = 1440f, right = 1040f, bottom = 1620f)

    @Test
    fun `pager settled guard rejects mid-transition and mismatched target page`() {
        assertTrue(
            WorkspaceDropEvaluator.isPagerSettledForDrop(
                isScrollInProgress = false,
                currentPage = 1,
                targetPage = 1,
                currentPageOffsetFraction = 0.01f
            )
        )
        assertFalse(
            WorkspaceDropEvaluator.isPagerSettledForDrop(
                isScrollInProgress = true,
                currentPage = 1,
                targetPage = 1,
                currentPageOffsetFraction = 0f
            )
        )
        assertFalse(
            WorkspaceDropEvaluator.isPagerSettledForDrop(
                isScrollInProgress = false,
                currentPage = 1,
                targetPage = 2,
                currentPageOffsetFraction = 0f
            )
        )
        assertFalse(
            WorkspaceDropEvaluator.isPagerSettledForDrop(
                isScrollInProgress = false,
                currentPage = 1,
                targetPage = 1,
                currentPageOffsetFraction = 0.18f
            )
        )
    }

    @Test
    fun `drop evaluation snaps strictly within grid or dock or remove zones`() {
        val gridHit = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 540f,
            pointerY = 500f,
            kind = DragItemKind.APP,
            spanCols = 1,
            spanRows = 1,
            draggedItemId = "dragged",
            targetHomePage = 0,
            onFeedPage = false,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = emptyList(),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertTrue(gridHit.canDrop)
        assertEquals(0, gridHit.hoveredHomePage)
        assertEquals(6, gridHit.hoveredCellIndex)
        assertNull(gridHit.hoveredDockSlot)

        val dockHit = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 640f,
            pointerY = 1520f,
            kind = DragItemKind.APP,
            spanCols = 1,
            spanRows = 1,
            draggedItemId = "dragged",
            targetHomePage = 0,
            onFeedPage = false,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = emptyList(),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertTrue(dockHit.canDrop)
        assertEquals(3, dockHit.hoveredDockSlot)

        val removeHitLeft = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 300f,
            pointerY = 90f,
            kind = DragItemKind.WIDGET,
            spanCols = 2,
            spanRows = 2,
            draggedItemId = "w1",
            targetHomePage = 0,
            onFeedPage = false,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = emptyList(),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertTrue(removeHitLeft.canDrop)
        assertTrue(removeHitLeft.isRemoveTarget)

        val removeHitRight = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 800f,
            pointerY = 90f,
            kind = DragItemKind.APP,
            spanCols = 1,
            spanRows = 1,
            draggedItemId = "a1",
            targetHomePage = 0,
            onFeedPage = false,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = emptyList(),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertTrue(removeHitRight.canDrop)
        assertTrue(removeHitRight.isRemoveTarget)
    }

    @Test
    fun `grid drop rejected when pager transition is active or on Google Feed`() {
        val midTransitionHit = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 540f,
            pointerY = 500f,
            kind = DragItemKind.WIDGET,
            spanCols = 2,
            spanRows = 2,
            draggedItemId = "w1",
            targetHomePage = 1,
            onFeedPage = false,
            allowGridDrop = false,
            cols = 4,
            rows = 5,
            pageItems = emptyList(),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertFalse(midTransitionHit.canDrop)
        assertNull(midTransitionHit.hoveredCellIndex)

        val feedHit = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 540f,
            pointerY = 500f,
            kind = DragItemKind.APP,
            spanCols = 1,
            spanRows = 1,
            draggedItemId = "a1",
            targetHomePage = 0,
            onFeedPage = true,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = emptyList(),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertFalse(feedHit.canDrop)
    }

    @Test
    fun `widget placement rejects overlap on full page and never shrinks span`() {
        // Fill rows 0..4 with 1x1 items except cell 19 (bottom-right), so a 2x2 widget cannot fit
        val items = (0 until 19).map { idx ->
            HomeAppItem(
                id = "app_$idx",
                componentKey = "pkg/$idx",
                page = 0,
                cellIndex = idx
            )
        }
        val fullHit = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 300f,
            pointerY = 500f,
            kind = DragItemKind.WIDGET,
            spanCols = 2,
            spanRows = 2,
            draggedItemId = "dragged_widget",
            targetHomePage = 0,
            onFeedPage = false,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = items,
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertFalse(fullHit.canDrop)

        // Single-cell app dragged onto another app highlights folder merge
        val mergeHit = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 100f,
            pointerY = 260f,
            kind = DragItemKind.APP,
            spanCols = 1,
            spanRows = 1,
            draggedItemId = "other_app",
            targetHomePage = 0,
            onFeedPage = false,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = listOf(
                HomeAppItem(id = "cell0", componentKey = "a/b", page = 0, cellIndex = 0)
            ),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertTrue(mergeHit.canDrop)
        assertTrue(mergeHit.isFolderMergeTarget)
    }

    @Test
    fun `edge page switch requires dwell, cancels on exit, and enforces post-settle cooldown`() {
        val controller = EdgePageSwitchController(dwellDurationMs = 600L, cooldownDurationMs = 680L)

        // 1. Inside right edge at t=1000 -> starts dwelling, does NOT flip yet
        var decision = controller.step(
            pointerX = 1060f,
            pointerY = 700f,
            rootLeft = 0f,
            rootWidth = 1080f,
            workspaceTop = 180f,
            workspaceBottom = 1420f,
            edgeZoneWidthPx = 48f,
            currentPagerPage = 1,
            minHomePagerIndex = 1,
            pageCount = 4,
            isPagerScrollInProgress = false,
            nowMs = 1000L
        )
        assertEquals(1, decision.edgeDirection)
        assertNull(decision.targetPagerIndex)
        assertEquals(EdgeSwitchStage.DWELLING, controller.stage)

        // 2. Exit edge zone at t=1400 -> timer resets immediately
        decision = controller.step(
            pointerX = 540f,
            pointerY = 700f,
            rootLeft = 0f,
            rootWidth = 1080f,
            workspaceTop = 180f,
            workspaceBottom = 1420f,
            edgeZoneWidthPx = 48f,
            currentPagerPage = 1,
            minHomePagerIndex = 1,
            pageCount = 4,
            isPagerScrollInProgress = false,
            nowMs = 1400L
        )
        assertEquals(0, decision.edgeDirection)
        assertEquals(EdgeSwitchStage.IDLE, controller.stage)

        // 3. Re-enter right edge at t=1500, reach dwell at t=2100 -> flips once to page 2
        controller.step(1060f, 700f, 0f, 1080f, 180f, 1420f, 48f, 1, 1, 4, false, 1500L)
        decision = controller.step(1060f, 700f, 0f, 1080f, 180f, 1420f, 48f, 1, 1, 4, false, 2100L)
        assertEquals(2, decision.targetPagerIndex)
        assertEquals(EdgeSwitchStage.WAITING_FOR_SETTLE, controller.stage)

        // 4. Scroll completes at t=2350 -> enters COOLDOWN; immediate holding does NOT flip page 2->3
        decision = controller.step(1060f, 700f, 0f, 1080f, 180f, 1420f, 48f, 2, 1, 4, false, 2350L)
        assertNull(decision.targetPagerIndex)
        assertEquals(EdgeSwitchStage.COOLDOWN, controller.stage)

        decision = controller.step(1060f, 700f, 0f, 1080f, 180f, 1420f, 48f, 2, 1, 4, false, 2900L)
        assertNull(decision.targetPagerIndex)

        // 5. Left edge at minHomePagerIndex = 1 (Google Feed on 0) NEVER flips to feed
        controller.reset()
        decision = controller.step(12f, 700f, 0f, 1080f, 180f, 1420f, 48f, 1, 1, 4, false, 4000L)
        assertEquals(0, decision.edgeDirection)
        assertNull(decision.targetPagerIndex)
    }

    @Test
    fun `folder dwell requires 1s over home folder merge target and suppresses reflow`() {
        assertEquals(1000L, WorkspaceDropEvaluator.FOLDER_GROUP_DWELL_MS)

        assertFalse(
            WorkspaceDropEvaluator.shouldAllowWorkspaceReflow(
                dragKind = DragItemKind.APP,
                isFolderMergeTarget = true
            )
        )
        assertTrue(
            WorkspaceDropEvaluator.shouldAllowWorkspaceReflow(
                dragKind = DragItemKind.APP,
                isFolderMergeTarget = false
            )
        )
        assertTrue(
            WorkspaceDropEvaluator.shouldAllowWorkspaceReflow(
                dragKind = DragItemKind.WIDGET,
                isFolderMergeTarget = false
            )
        )

        assertTrue(
            WorkspaceDropEvaluator.shouldStartFolderDwell(
                dragKind = DragItemKind.APP,
                hoveredHomePage = 0,
                hoveredCellIndex = 3,
                hoveredDockSlot = null,
                isRemoveTarget = false,
                isFolderMergeTarget = true
            )
        )
        assertFalse(
            WorkspaceDropEvaluator.shouldStartFolderDwell(
                dragKind = DragItemKind.APP,
                hoveredHomePage = 0,
                hoveredCellIndex = 3,
                hoveredDockSlot = 1,
                isRemoveTarget = false,
                isFolderMergeTarget = true
            )
        )
        assertFalse(
            WorkspaceDropEvaluator.shouldStartFolderDwell(
                dragKind = DragItemKind.APP,
                hoveredHomePage = 0,
                hoveredCellIndex = 3,
                hoveredDockSlot = null,
                isRemoveTarget = true,
                isFolderMergeTarget = true
            )
        )
        assertFalse(
            WorkspaceDropEvaluator.shouldStartFolderDwell(
                dragKind = DragItemKind.FOLDER,
                hoveredHomePage = 0,
                hoveredCellIndex = 3,
                hoveredDockSlot = null,
                isRemoveTarget = false,
                isFolderMergeTarget = true
            )
        )
        assertFalse(
            WorkspaceDropEvaluator.shouldStartFolderDwell(
                dragKind = DragItemKind.WIDGET,
                hoveredHomePage = 0,
                hoveredCellIndex = 3,
                hoveredDockSlot = null,
                isRemoveTarget = false,
                isFolderMergeTarget = true
            )
        )
    }

    @Test
    fun `dragging app onto existing folder targets folder cell and suppresses reflow`() {
        val folderCell = 0
        val hit = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 100f,
            pointerY = 260f,
            kind = DragItemKind.APP,
            spanCols = 1,
            spanRows = 1,
            draggedItemId = "dragged_app",
            targetHomePage = 0,
            onFeedPage = false,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = listOf(
                HomeFolderItem(
                    id = "folder_0",
                    title = "Games",
                    appComponentKeys = listOf("a/1", "b/2"),
                    page = 0,
                    cellIndex = folderCell
                )
            ),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertTrue(hit.canDrop)
        assertTrue(hit.isFolderMergeTarget)
        assertEquals(folderCell, hit.hoveredCellIndex)
        assertFalse(
            WorkspaceDropEvaluator.shouldAllowWorkspaceReflow(
                dragKind = DragItemKind.APP,
                isFolderMergeTarget = hit.isFolderMergeTarget
            )
        )
    }

    @Test
    fun `pending drop snap keeps folders anchored when icons drop into them`() {
        // Dropping a home app onto a folder must never match the folder by cell fallback
        assertFalse(
            WorkspaceDropEvaluator.shouldMatchPendingDropSnap(
                snapItemId = "dragged_home_app",
                snapPage = 0,
                snapCell = 19,
                targetItemId = "folder_19",
                targetPage = 0,
                targetCell = 19,
                allowCellFallbackSnap = false
            )
        )
        // Dropping a dock/drawer app (null itemId) onto a folder cell must never snap the folder
        assertFalse(
            WorkspaceDropEvaluator.shouldMatchPendingDropSnap(
                snapItemId = null,
                snapPage = 0,
                snapCell = 19,
                targetItemId = "folder_19",
                targetPage = 0,
                targetCell = 19,
                allowCellFallbackSnap = false
            )
        )
        // Dropping a dock/drawer app onto an empty cell still snaps the newly spawned HomeAppItem
        assertTrue(
            WorkspaceDropEvaluator.shouldMatchPendingDropSnap(
                snapItemId = null,
                snapPage = 0,
                snapCell = 5,
                targetItemId = "new_home_app",
                targetPage = 0,
                targetCell = 5,
                allowCellFallbackSnap = true
            )
        )
        // Moving the folder itself onto a new cell snaps only that folder
        assertTrue(
            WorkspaceDropEvaluator.shouldMatchPendingDropSnap(
                snapItemId = "folder_19",
                snapPage = 0,
                snapCell = 8,
                targetItemId = "folder_19",
                targetPage = 0,
                targetCell = 8,
                allowCellFallbackSnap = false
            )
        )
    }

    @Test
    fun `edge replace zones set preferred shift direction instead of folder merge`() {
        val folder = HomeFolderItem(
            id = "f1",
            title = "Social",
            appComponentKeys = listOf("pkg/a", "pkg/b"),
            page = 0,
            cellIndex = 1 // col 1 in 4-col grid over [40..1040] -> x in [290..540]
        )
        // Left edge of col 1 (x = 305 -> relX = 0.06) -> shift target right (+1), do NOT merge
        val leftEdgeHit = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 305f,
            pointerY = 260f,
            kind = DragItemKind.APP,
            spanCols = 1,
            spanRows = 1,
            draggedItemId = "drag_app",
            targetHomePage = 0,
            onFeedPage = false,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = listOf(folder),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertTrue(leftEdgeHit.canDrop)
        assertFalse(leftEdgeHit.isFolderMergeTarget)
        assertEquals(1, leftEdgeHit.preferredShiftDirection)

        // Right edge of col 1 (x = 525 -> relX = 0.94) -> shift target left (-1), do NOT merge
        val rightEdgeHit = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 525f,
            pointerY = 260f,
            kind = DragItemKind.APP,
            spanCols = 1,
            spanRows = 1,
            draggedItemId = "drag_app",
            targetHomePage = 0,
            onFeedPage = false,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = listOf(folder),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertTrue(rightEdgeHit.canDrop)
        assertFalse(rightEdgeHit.isFolderMergeTarget)
        assertEquals(-1, rightEdgeHit.preferredShiftDirection)

        // Center of col 1 (x = 415 -> relX = 0.50) -> merge into folder, no shift preference
        val centerHit = WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = 415f,
            pointerY = 260f,
            kind = DragItemKind.APP,
            spanCols = 1,
            spanRows = 1,
            draggedItemId = "drag_app",
            targetHomePage = 0,
            onFeedPage = false,
            allowGridDrop = true,
            cols = 4,
            rows = 5,
            pageItems = listOf(folder),
            removeZoneBottomY = 120f,
            dockRect = dockRect,
            dockEnabled = true,
            dockCols = 5,
            dockSlopPx = 10f,
            gridRect = gridRect,
            gridSlopPx = 8f
        )
        assertTrue(centerHit.canDrop)
        assertTrue(centerHit.isFolderMergeTarget)
        assertEquals(0, centerHit.preferredShiftDirection)
    }

    @Test
    fun `folder drag-out only triggers when pulled far enough upward or onto exit pill`() {
        val cardBounds = com.example.ui.components.FolderAnchorBounds(
            left = 100f,
            top = 500f,
            right = 980f,
            bottom = 1100f
        )
        // Reordering inside the folder or right above the header does NOT eject
        assertFalse(
            com.example.ui.components.shouldEjectFolderAppToHome(
                pointerY = 700f,
                cardBounds = cardBounds,
                containerTopY = 0f,
                pullUpThresholdPx = 96f,
                minTopReachPx = 120f
            )
        )
        assertFalse(
            com.example.ui.components.shouldEjectFolderAppToHome(
                pointerY = 460f,
                cardBounds = cardBounds,
                containerTopY = 0f,
                pullUpThresholdPx = 96f,
                minTopReachPx = 120f
            )
        )
        // Dragging further up past card top - threshold ejects cleanly to Home
        assertTrue(
            com.example.ui.components.shouldEjectFolderAppToHome(
                pointerY = 390f,
                cardBounds = cardBounds,
                containerTopY = 0f,
                pullUpThresholdPx = 96f,
                minTopReachPx = 120f
            )
        )
        // Over exit pill ejects even for tall / full-screen folders
        assertTrue(
            com.example.ui.components.shouldEjectFolderAppToHome(
                pointerY = 600f,
                cardBounds = cardBounds,
                containerTopY = 0f,
                pullUpThresholdPx = 96f,
                minTopReachPx = 120f,
                overExitPill = true
            )
        )
    }

    @Test
    fun `normalizeSingleAndEmptyFolders unwraps one-icon folders and drops empty ones`() {
        val normalized = com.example.ui.normalizeSingleAndEmptyFolders(
            listOf(
                HomeFolderItem("f_empty", "Empty", emptyList(), page = 0, cellIndex = 0),
                HomeFolderItem("f_one", "Single", listOf("pkg/a"), page = 1, cellIndex = 3),
                HomeFolderItem("f_dup", "Dup", listOf("pkg/b", "pkg/b"), page = 0, cellIndex = 4),
                HomeFolderItem("f_two", "Pair", listOf("pkg/c", "pkg/d"), page = 0, cellIndex = 5),
                HomeAppItem("a1", "pkg/e", page = 0, cellIndex = 6)
            )
        )
        assertEquals(4, normalized.size)
        assertTrue(normalized.none { it.id == "f_empty" })
        val unwrappedOne = normalized.first { it.id == "f_one" } as HomeAppItem
        assertEquals("pkg/a", unwrappedOne.componentKey)
        assertEquals(1, unwrappedOne.page)
        assertEquals(3, unwrappedOne.cellIndex)
        val unwrappedDup = normalized.first { it.id == "f_dup" } as HomeAppItem
        assertEquals("pkg/b", unwrappedDup.componentKey)
        val keptFolder = normalized.first { it.id == "f_two" } as HomeFolderItem
        assertEquals(listOf("pkg/c", "pkg/d"), keptFolder.appComponentKeys)
    }
}
