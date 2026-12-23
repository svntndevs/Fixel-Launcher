package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import coil.compose.AsyncImage
import com.example.data.AppIconCache
import com.example.data.ExternalWidgetHostManager
import com.example.model.AppInfo
import com.example.model.FeedTopic
import com.example.model.FixelSettingsState
import com.example.model.HomeAppItem
import com.example.model.HomeExternalWidgetItem
import com.example.model.HomeFolderItem
import com.example.model.HomeItem
import com.example.model.HomeWidgetItem
import com.example.model.SearchBarPosition
import com.example.model.SearchProvider
import com.example.model.WidgetType
import com.example.ui.ContextMenuTarget
import com.example.ui.LauncherUiState
import com.example.ui.components.AppIconItem
import com.example.ui.components.AtAGlanceWidget
import com.example.ui.components.ExternalAppWidgetCard
import com.example.ui.components.FixelHaptics
import com.example.ui.components.FolderIconCell
import com.example.ui.components.HomeWidgetCard
import com.example.ui.components.PixelDockSearchBar
import com.example.ui.components.WidgetResizeEdge
import com.example.ui.components.WidgetResizeOverlay
import com.example.ui.components.rememberFixelHaptics
import com.example.ui.components.toHomeIconVisualStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

data class DrawerDragStartRequest(
    val requestId: Long,
    val app: AppInfo,
    val startWindowPos: Offset
)

private sealed interface DragSource {
    val spanCols: Int
    val spanRows: Int

    data class HomeItemDrag(
        val item: HomeItem,
        val app: AppInfo? = null,
        val folderApps: List<AppInfo> = emptyList(),
        override val spanCols: Int = 1,
        override val spanRows: Int = 1
    ) : DragSource

    data class DockAppDrag(
        val dockIndex: Int,
        val app: AppInfo
    ) : DragSource {
        override val spanCols: Int = 1
        override val spanRows: Int = 1
    }

    data class DrawerAppDrag(
        val app: AppInfo
    ) : DragSource {
        override val spanCols: Int = 1
        override val spanRows: Int = 1
    }
}

private data class ActiveHomeDrag(
    val source: DragSource,
    val pointerWindowPos: Offset,
    val previewWidthPx: Float,
    val previewHeightPx: Float,
    val hoveredHomePage: Int? = null,
    val hoveredCellIndex: Int? = null,
    val hoveredDockSlot: Int? = null,
    val isFolderMergeTarget: Boolean = false,
    val isRemoveTarget: Boolean = false,
    val canDrop: Boolean = false
)

private data class DragHitResult(
    val hoveredHomePage: Int?,
    val hoveredCellIndex: Int?,
    val hoveredDockSlot: Int?,
    val isFolderMergeTarget: Boolean,
    val isRemoveTarget: Boolean,
    val canDrop: Boolean
)

private data class ActiveWidgetResize(
    val widgetId: String,
    val origCol: Int,
    val origRow: Int,
    val origSpanCols: Int,
    val origSpanRows: Int,
    val startWindowPos: Offset = Offset.Zero,
    val previewCol: Int = origCol,
    val previewRow: Int = origRow,
    val previewSpanCols: Int = origSpanCols,
    val previewSpanRows: Int = origSpanRows,
    val isValid: Boolean = true
)

private data class ActiveReflowState(
    val page: Int,
    val targetCell: Int,
    val overrides: Map<String, Int>
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PixelHomeScreen(
    state: LauncherUiState,
    appIconCache: AppIconCache,
    widgetHostManager: ExternalWidgetHostManager,
    movingItemId: String?,
    onCancelMovingItem: () -> Unit,
    onMoveItemToCell: (itemId: String, page: Int, cellIndex: Int, cellOverrides: Map<String, Int>) -> Unit,
    onMoveDockAppToHome: (dockIndex: Int, targetPage: Int, targetCell: Int, cellOverrides: Map<String, Int>) -> Unit,
    onReorderDockApp: (fromIndex: Int, toIndex: Int) -> Unit,
    onMoveHomeAppToDock: (homeItemId: String, targetDockIndex: Int) -> Unit,
    onToggleExternalWidgetOverlay: (appWidgetId: Int) -> Unit,
    onToggleWidgetOverlay: (itemId: String) -> Unit,
    onResizeWidget: (itemId: String, newCellIndex: Int, newSpanCols: Int, newSpanRows: Int) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (ContextMenuTarget) -> Unit,
    onFolderClick: (HomeFolderItem) -> Unit,
    onFolderLongClick: (HomeFolderItem) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (String) -> Unit,
    onReconfigureWidget: (HomeExternalWidgetItem) -> Unit,
    onOpenClockOptions: (String) -> Unit,
    onDismissExternalWidgetOverlay: () -> Unit,
    onEditQuickNote: () -> Unit,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onSoundClick: () -> Unit,
    onEmptyHomeLongPress: () -> Unit,
    onOpenDrawer: (Boolean) -> Unit,
    onSwipeDown: () -> Unit,
    onVoiceSearch: () -> Unit,
    onLensSearch: () -> Unit,
    onCircleToSearch: () -> Unit = {},
    onTranslateScreen: () -> Unit = {},
    onOpenLawnchairSettings: () -> Unit,
    createAccountPickerIntent: () -> Intent,
    onGoogleAccountPicked: (String) -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onEnsureFeedLoaded: () -> Unit,
    onRefreshFeed: () -> Unit,
    onToggleTopic: (FeedTopic) -> Unit,
    onToggleSaveArticle: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    drawerDragStartRequest: DrawerDragStartRequest? = null,
    onAddDrawerAppAtHomeCell: (AppInfo, Int, Int, Map<String, Int>) -> Unit = { _, _, _, _ -> },
    onPinDrawerAppToDockAt: (AppInfo, Int) -> Unit = { _, _ -> },
    onRemoveDockApp: (Int) -> Unit = {},
    onDrawerDragFinished: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val fixel = state.fixelSettings
    val haptics = rememberFixelHaptics(fixel.hapticFeedback)
    val density = LocalDensity.current
    val hasGoogleFeed = fixel.discoverEnabled
    val feedOffset = if (hasGoogleFeed) 1 else 0

    var activeDrag by remember { mutableStateOf<ActiveHomeDrag?>(null) }
    var activeReflow by remember { mutableStateOf<ActiveReflowState?>(null) }
    var pendingCommitReflow by remember { mutableStateOf<ActiveReflowState?>(null) }
    var lastDragWindowPos by remember { mutableStateOf<Offset?>(null) }
    var lockedToastShownInDrag by remember { mutableStateOf(false) }
    var showMinimizeGestureMenu by remember { mutableStateOf(false) }

    LaunchedEffect(state.homeItems) {
        pendingCommitReflow = null
    }
    LaunchedEffect(pendingCommitReflow) {
        if (pendingCommitReflow != null) {
            delay(450L)
            pendingCommitReflow = null
        }
    }

    BackHandler(enabled = showMinimizeGestureMenu) {
        showMinimizeGestureMenu = false
    }

    var pendingCreatedHomePage by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.totalHomePages, pendingCreatedHomePage) {
        val pending = pendingCreatedHomePage
        if (pending != null) {
            if (state.totalHomePages > pending) {
                pendingCreatedHomePage = null
            } else {
                delay(650L)
                pendingCreatedHomePage = null
            }
        }
    }

    val minRequiredHomePages = ((pendingCreatedHomePage ?: 0) + 1).coerceAtLeast(state.totalHomePages)
    val extraDragPage = if (activeDrag != null) 1 else 0
    val pageCount = minRequiredHomePages + feedOffset + extraDragPage
    val initialHomePagerIndex = feedOffset
    val pagerState = rememberPagerState(
        initialPage = initialHomePagerIndex,
        pageCount = { pageCount }
    )

    LaunchedEffect(pageCount) {
        if (pagerState.currentPage >= pageCount) {
            pagerState.scrollToPage((pageCount - 1).coerceAtLeast(0))
        }
    }

    val isOnFeedPage = hasGoogleFeed && pagerState.currentPage == 0
    val targetHomePage = (pagerState.targetPage - feedOffset).coerceAtLeast(0)
    val isTargetOnFeed = hasGoogleFeed && pagerState.targetPage == 0
    val isPageTransitionClear = !pagerState.isScrollInProgress || abs(pagerState.currentPageOffsetFraction) < 0.18f
    val currentHomePage = (pagerState.currentPage - feedOffset).coerceAtLeast(0)
    val feedRevealFraction = if (!hasGoogleFeed) 0f else when (pagerState.currentPage) {
        0 -> (1f - pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
        1 -> (-pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
        else -> 0f
    }
    val iconSize = fixel.homeIconSizeDp.dp
    val iconVisualStyle = fixel.toHomeIconVisualStyle()

    var lastSettledHapticPage by remember { mutableIntStateOf(initialHomePagerIndex) }
    LaunchedEffect(pagerState.settledPage) {
        if (pagerState.settledPage != lastSettledHapticPage) {
            lastSettledHapticPage = pagerState.settledPage
            haptics.tick()
        }
    }

    var rootWindowTopLeft by remember { mutableStateOf(Offset.Zero) }
    var rootSizePx by remember { mutableStateOf(IntSize.Zero) }
    var dockBlockHeightPx by remember { mutableIntStateOf(0) }
    val gridWindowRects = remember { mutableStateMapOf<Int, Rect>() }
    var dockWindowRect by remember { mutableStateOf<Rect?>(null) }

    val latestState by rememberUpdatedState(state)
    val latestTargetHomePage by rememberUpdatedState(targetHomePage)
    val latestTargetOnFeed by rememberUpdatedState(isTargetOnFeed)
    val latestIsPageTransitionClear by rememberUpdatedState(isPageTransitionClear)
    val latestOnMoveItemToCell by rememberUpdatedState(onMoveItemToCell)
    val latestOnMoveDockAppToHome by rememberUpdatedState(onMoveDockAppToHome)
    val latestOnReorderDockApp by rememberUpdatedState(onReorderDockApp)
    val latestOnMoveHomeAppToDock by rememberUpdatedState(onMoveHomeAppToDock)
    val latestOnRemoveWidget by rememberUpdatedState(onRemoveWidget)
    val latestOnRemoveDockApp by rememberUpdatedState(onRemoveDockApp)
    val latestOnAddDrawerAppAtHomeCell by rememberUpdatedState(onAddDrawerAppAtHomeCell)
    val latestOnPinDrawerAppToDockAt by rememberUpdatedState(onPinDrawerAppToDockAt)
    val latestOnDrawerDragFinished by rememberUpdatedState(onDrawerDragFinished)
    val latestOnToggleExternalOverlay by rememberUpdatedState(onToggleExternalWidgetOverlay)
    val latestOnDismissExternalOverlay by rememberUpdatedState(onDismissExternalWidgetOverlay)
    val latestOnShowMessage by rememberUpdatedState(onShowMessage)

    fun viewportNormalizedGridRect(homePage: Int): Rect? {
        val rawRect = gridWindowRects[homePage]
            ?: gridWindowRects[0]
            ?: gridWindowRects.values.firstOrNull()
            ?: return null
        if (rootSizePx.width <= 0) return rawRect
        val horizontalPadPx = with(density) { 8.dp.toPx() }
        return Rect(
            left = rootWindowTopLeft.x + horizontalPadPx,
            top = rawRect.top,
            right = (rootWindowTopLeft.x + rootSizePx.width.toFloat() - horizontalPadPx)
                .coerceAtLeast(rootWindowTopLeft.x + horizontalPadPx + 1f),
            bottom = rawRect.bottom
        )
    }

    fun evaluateDropTarget(
        windowPos: Offset,
        source: DragSource,
        targetHomePage: Int,
        onFeedPage: Boolean,
        allowGridDrop: Boolean = latestIsPageTransitionClear
    ): DragHitResult {
        val currentState = latestState
        val cols = currentState.fixelSettings.gridColumns.coerceAtLeast(1)
        val rows = currentState.fixelSettings.gridRows.coerceAtLeast(1)

        // 0. Check Top "Remove" zone across all drags
        val removeZoneBottomPx = rootWindowTopLeft.y + with(density) { 94.dp.toPx() }
        if (!onFeedPage && rootSizePx.height > 0 && windowPos.y <= removeZoneBottomPx) {
            return DragHitResult(
                hoveredHomePage = null,
                hoveredCellIndex = null,
                hoveredDockSlot = null,
                isFolderMergeTarget = false,
                isRemoveTarget = true,
                canDrop = true
            )
        }

        // 1. Check Hotseat Dock hit-test
        val dockRect = dockWindowRect
        val dockCols = currentState.fixelSettings.dockIconCount.coerceIn(3, 6)
        val dockEligible = currentState.fixelSettings.dockEnabled && (
            source is DragSource.DockAppDrag ||
                source is DragSource.DrawerAppDrag ||
                (source is DragSource.HomeItemDrag && source.item is HomeAppItem)
            )
        val dockSlopPx = with(density) { 14.dp.toPx() }
        if (!onFeedPage && dockEligible && dockRect != null && dockRect.width > 0f) {
            if (windowPos.x in (dockRect.left - dockSlopPx)..(dockRect.right + dockSlopPx) &&
                windowPos.y in (dockRect.top - dockSlopPx)..(dockRect.bottom + dockSlopPx)
            ) {
                val relX = ((windowPos.x - dockRect.left) / dockRect.width).coerceIn(0f, 0.999f)
                val slot = (relX * dockCols).toInt().coerceIn(0, dockCols - 1)
                return DragHitResult(
                    hoveredHomePage = null,
                    hoveredCellIndex = null,
                    hoveredDockSlot = slot,
                    isFolderMergeTarget = false,
                    isRemoveTarget = false,
                    canDrop = true
                )
            }
        }

        // 2. Strictly lock Home Workspace Grid hit-test to a settled single page
        if (!allowGridDrop || onFeedPage) {
            return DragHitResult(
                hoveredHomePage = null,
                hoveredCellIndex = null,
                hoveredDockSlot = null,
                isFolderMergeTarget = false,
                isRemoveTarget = false,
                canDrop = false
            )
        }

        val gridRect = viewportNormalizedGridRect(targetHomePage)
        val gridSlopPx = with(density) { 44.dp.toPx() }
        if (gridRect != null && gridRect.width > 0f && gridRect.height > 0f) {
            if (windowPos.y in (gridRect.top - gridSlopPx)..(gridRect.bottom + gridSlopPx)) {
                val relX = ((windowPos.x - gridRect.left) / gridRect.width).coerceIn(0f, 0.999f)
                val relY = ((windowPos.y - gridRect.top) / gridRect.height).coerceIn(0f, 0.999f)
                val rawCol = (relX * cols).toInt().coerceIn(0, cols - 1)
                val rawRow = (relY * rows).toInt().coerceIn(0, rows - 1)

                val spanCols = source.spanCols.coerceIn(1, cols)
                val spanRows = source.spanRows.coerceIn(1, rows)
                val adjCol = (rawCol - spanCols / 2).coerceIn(0, cols - spanCols)
                val adjRow = (rawRow - spanRows / 2).coerceIn(0, rows - spanRows)
                val targetCell = adjRow * cols + adjCol

                val excludeId = (source as? DragSource.HomeItemDrag)?.item?.id
                val pageItems = currentState.homeItems.filter { it.page == targetHomePage && it.id != excludeId }

                val isMultiCellWidget = source is DragSource.HomeItemDrag &&
                    (source.item is HomeWidgetItem || source.item is HomeExternalWidgetItem)

                if (isMultiCellWidget) {
                    val occupied = computeOccupiedCells(pageItems, cols)
                    var free = true
                    for (dr in 0 until spanRows) {
                        for (dc in 0 until spanCols) {
                            if ((adjRow + dr) * cols + (adjCol + dc) in occupied) {
                                free = false
                                break
                            }
                        }
                        if (!free) break
                    }
                    return DragHitResult(
                        hoveredHomePage = targetHomePage,
                        hoveredCellIndex = targetCell,
                        hoveredDockSlot = null,
                        isFolderMergeTarget = false,
                        isRemoveTarget = false,
                        canDrop = free
                    )
                } else {
                    val occupant = findOccupantAtCell(pageItems, targetCell, cols)
                    val isWidgetOccupant = occupant is HomeWidgetItem || occupant is HomeExternalWidgetItem
                    val isDraggingApp = source is DragSource.DockAppDrag ||
                        source is DragSource.DrawerAppDrag ||
                        (source is DragSource.HomeItemDrag && source.item is HomeAppItem)
                    val isFolderMerge = !isWidgetOccupant && isDraggingApp &&
                        (occupant is HomeAppItem || occupant is HomeFolderItem)
                    return DragHitResult(
                        hoveredHomePage = targetHomePage,
                        hoveredCellIndex = targetCell,
                        hoveredDockSlot = null,
                        isFolderMergeTarget = isFolderMerge,
                        isRemoveTarget = false,
                        canDrop = !isWidgetOccupant
                    )
                }
            }
        }

        return DragHitResult(
            hoveredHomePage = null,
            hoveredCellIndex = null,
            hoveredDockSlot = null,
            isFolderMergeTarget = false,
            isRemoveTarget = false,
            canDrop = false
        )
    }

    fun startDrag(source: DragSource, windowPos: Offset, previewWidthPx: Float, previewHeightPx: Float) {
        if (latestState.settings.lockHomeLayout || latestState.fixelSettings.lockHomeScreen) {
            if (!lockedToastShownInDrag) {
                lockedToastShownInDrag = true
                latestOnShowMessage("Home layout is locked in Fixel Settings")
            }
            if (source is DragSource.DrawerAppDrag) {
                latestOnDrawerDragFinished()
            }
            return
        }
        showMinimizeGestureMenu = false
        lockedToastShownInDrag = false
        activeReflow = null
        lastDragWindowPos = windowPos
        latestOnDismissExternalOverlay()
        onCancelMovingItem()
        haptics.longPress()
        val hit = evaluateDropTarget(
            windowPos = windowPos,
            source = source,
            targetHomePage = latestTargetHomePage,
            onFeedPage = latestTargetOnFeed,
            allowGridDrop = latestIsPageTransitionClear
        )
        activeDrag = ActiveHomeDrag(
            source = source,
            pointerWindowPos = windowPos,
            previewWidthPx = previewWidthPx,
            previewHeightPx = previewHeightPx,
            hoveredHomePage = hit.hoveredHomePage,
            hoveredCellIndex = hit.hoveredCellIndex,
            hoveredDockSlot = hit.hoveredDockSlot,
            isFolderMergeTarget = hit.isFolderMergeTarget,
            isRemoveTarget = hit.isRemoveTarget,
            canDrop = hit.canDrop
        )
    }

    fun updateDrag(windowPos: Offset) {
        if (latestState.settings.lockHomeLayout || latestState.fixelSettings.lockHomeScreen) {
            if (!lockedToastShownInDrag) {
                lockedToastShownInDrag = true
                latestOnShowMessage("Home layout is locked in Fixel Settings")
            }
            return
        }
        val current = activeDrag ?: return
        lastDragWindowPos = windowPos
        val hit = evaluateDropTarget(
            windowPos = windowPos,
            source = current.source,
            targetHomePage = latestTargetHomePage,
            onFeedPage = latestTargetOnFeed,
            allowGridDrop = latestIsPageTransitionClear
        )
        activeDrag = current.copy(
            pointerWindowPos = windowPos,
            hoveredHomePage = hit.hoveredHomePage,
            hoveredCellIndex = hit.hoveredCellIndex,
            hoveredDockSlot = hit.hoveredDockSlot,
            isFolderMergeTarget = hit.isFolderMergeTarget,
            isRemoveTarget = hit.isRemoveTarget,
            canDrop = hit.canDrop
        )
    }

    fun finishDrag(didDrag: Boolean, windowPos: Offset) {
        lockedToastShownInDrag = false
        lastDragWindowPos = null
        val current = activeDrag
        if (current?.source is DragSource.DrawerAppDrag) {
            latestOnDrawerDragFinished()
        }
        if (!didDrag || current == null) {
            activeDrag = null
            activeReflow = null
            return
        }

        // Always evaluate final drop strictly on a single target home page (never mid-transition)
        val dropHomePage = latestTargetHomePage
        val dropOnFeed = latestTargetOnFeed
        val hit = evaluateDropTarget(
            windowPos = windowPos,
            source = current.source,
            targetHomePage = dropHomePage,
            onFeedPage = dropOnFeed,
            allowGridDrop = !dropOnFeed
        )
        if (!hit.canDrop) {
            if (!dropOnFeed && hit.hoveredHomePage != null) {
                latestOnShowMessage("Not enough free space at that spot")
            }
            activeDrag = null
            activeReflow = null
            return
        }

        val matchingReflow = activeReflow?.takeIf {
            !hit.isRemoveTarget &&
                hit.hoveredDockSlot == null &&
                it.page == hit.hoveredHomePage &&
                it.targetCell == hit.hoveredCellIndex
        }
        val dropOverrides = matchingReflow?.overrides ?: emptyMap()
        if (matchingReflow != null) {
            pendingCommitReflow = matchingReflow
        }

        haptics.confirm()
        if (hit.hoveredHomePage != null && hit.hoveredHomePage >= latestState.totalHomePages) {
            pendingCreatedHomePage = hit.hoveredHomePage
        }
        activeDrag = null
        activeReflow = null

        if (hit.isRemoveTarget) {
            when (val src = current.source) {
                is DragSource.HomeItemDrag -> latestOnRemoveWidget(src.item.id)
                is DragSource.DockAppDrag -> latestOnRemoveDockApp(src.dockIndex)
                is DragSource.DrawerAppDrag -> Unit
            }
            return
        }

        when (val src = current.source) {
            is DragSource.HomeItemDrag -> {
                if (hit.hoveredDockSlot != null && src.item is HomeAppItem) {
                    latestOnMoveHomeAppToDock(src.item.id, hit.hoveredDockSlot)
                } else if (hit.hoveredHomePage != null && hit.hoveredCellIndex != null) {
                    latestOnMoveItemToCell(src.item.id, hit.hoveredHomePage, hit.hoveredCellIndex, dropOverrides)
                }
            }
            is DragSource.DockAppDrag -> {
                if (hit.hoveredDockSlot != null) {
                    latestOnReorderDockApp(src.dockIndex, hit.hoveredDockSlot)
                } else if (hit.hoveredHomePage != null && hit.hoveredCellIndex != null) {
                    latestOnMoveDockAppToHome(src.dockIndex, hit.hoveredHomePage, hit.hoveredCellIndex, dropOverrides)
                }
            }
            is DragSource.DrawerAppDrag -> {
                if (hit.hoveredDockSlot != null) {
                    latestOnPinDrawerAppToDockAt(src.app, hit.hoveredDockSlot)
                } else if (hit.hoveredHomePage != null && hit.hoveredCellIndex != null) {
                    latestOnAddDrawerAppAtHomeCell(src.app, hit.hoveredHomePage, hit.hoveredCellIndex, dropOverrides)
                }
            }
        }
    }

    fun cancelDrag() {
        lockedToastShownInDrag = false
        lastDragWindowPos = null
        val wasDrawerDrag = activeDrag?.source is DragSource.DrawerAppDrag
        activeDrag = null
        activeReflow = null
        if (wasDrawerDrag) {
            latestOnDrawerDragFinished()
        }
    }

    // Start cross-surface drag from App Drawer -> immediately switch to Home Page 1
    LaunchedEffect(drawerDragStartRequest?.requestId) {
        val req = drawerDragStartRequest ?: return@LaunchedEffect
        val targetPagerIndex = feedOffset.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        if (pagerState.currentPage != targetPagerIndex) {
            pagerState.scrollToPage(targetPagerIndex)
        }
        val gridRect = viewportNormalizedGridRect(0)
        val cols = latestState.fixelSettings.gridColumns.coerceAtLeast(1)
        val rows = latestState.fixelSettings.gridRows.coerceAtLeast(1)
        val cellW = (gridRect?.width ?: with(density) { 80.dp.toPx() * cols }) / cols
        val cellH = (gridRect?.height ?: with(density) { 92.dp.toPx() * rows }) / rows
        startDrag(
            source = DragSource.DrawerAppDrag(app = req.app),
            windowPos = req.startWindowPos,
            previewWidthPx = cellW,
            previewHeightPx = cellH
        )
    }

    // Haptic tick as dragged icon enters new cell, dock slot, or top remove pill
    var lastHoverSignature by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(
        activeDrag?.hoveredHomePage,
        activeDrag?.hoveredCellIndex,
        activeDrag?.hoveredDockSlot,
        activeDrag?.isRemoveTarget
    ) {
        val drag = activeDrag
        if (drag == null) {
            lastHoverSignature = null
            return@LaunchedEffect
        }
        val sig = when {
            drag.isRemoveTarget -> "remove"
            drag.hoveredDockSlot != null -> "dock:${drag.hoveredDockSlot}"
            drag.hoveredCellIndex != null -> "grid:${drag.hoveredHomePage}:${drag.hoveredCellIndex}"
            else -> null
        }
        if (sig != null && sig != lastHoverSignature) {
            haptics.tick()
        }
        lastHoverSignature = sig
    }

    // Pixel-style dwell reflow: holding a dragged icon over an occupied cell shifts neighbors left/right
    LaunchedEffect(
        activeDrag?.hoveredHomePage,
        activeDrag?.hoveredCellIndex,
        activeDrag?.hoveredDockSlot,
        activeDrag?.isRemoveTarget
    ) {
        val drag = activeDrag
        if (drag == null ||
            drag.isRemoveTarget ||
            drag.hoveredDockSlot != null ||
            drag.hoveredHomePage == null ||
            drag.hoveredCellIndex == null
        ) {
            activeReflow = null
            return@LaunchedEffect
        }
        val targetPage = drag.hoveredHomePage
        val targetCell = drag.hoveredCellIndex

        val existing = activeReflow
        if (existing != null && (existing.page != targetPage || existing.targetCell != targetCell)) {
            activeReflow = null
        }

        val isMultiCellWidget = drag.source is DragSource.HomeItemDrag &&
            (drag.source.item is HomeWidgetItem || drag.source.item is HomeExternalWidgetItem)
        if (isMultiCellWidget) {
            activeReflow = null
            return@LaunchedEffect
        }

        val currentState = latestState
        val pageItems = currentState.homeItems.filter { it.page == targetPage }
        val draggedItem = (drag.source as? DragSource.HomeItemDrag)?.item
        val draggedOrigCell = if (draggedItem != null && draggedItem.page == targetPage) {
            draggedItem.cellIndex
        } else {
            null
        }
        val cols = currentState.fixelSettings.gridColumns.coerceAtLeast(1)
        val rows = currentState.fixelSettings.gridRows.coerceAtLeast(1)

        val computed = computeHomeReflowOverrides(
            pageItems = pageItems,
            cols = cols,
            rows = rows,
            targetCell = targetCell,
            draggedItemId = draggedItem?.id,
            draggedOrigCellOnSamePage = draggedOrigCell
        )
        if (computed.isNullOrEmpty()) {
            activeReflow = null
            return@LaunchedEffect
        }

        val dwellMs = if (draggedItem is HomeFolderItem) 220L else 420L
        delay(dwellMs)

        val stillDrag = activeDrag
        if (stillDrag != null &&
            stillDrag.hoveredHomePage == targetPage &&
            stillDrag.hoveredCellIndex == targetCell &&
            !stillDrag.isRemoveTarget &&
            stillDrag.hoveredDockSlot == null
        ) {
            activeReflow = ActiveReflowState(
                page = targetPage,
                targetCell = targetCell,
                overrides = computed
            )
            haptics.tick()
        }
    }

    // Re-evaluate hover cell when page settles or switches mid-drag
    LaunchedEffect(targetHomePage, isTargetOnFeed, isPageTransitionClear, activeDrag != null) {
        val current = activeDrag ?: return@LaunchedEffect
        val hit = evaluateDropTarget(
            windowPos = current.pointerWindowPos,
            source = current.source,
            targetHomePage = targetHomePage,
            onFeedPage = isTargetOnFeed,
            allowGridDrop = isPageTransitionClear
        )
        activeDrag = current.copy(
            hoveredHomePage = hit.hoveredHomePage,
            hoveredCellIndex = hit.hoveredCellIndex,
            hoveredDockSlot = hit.hoveredDockSlot,
            isFolderMergeTarget = hit.isFolderMergeTarget,
            isRemoveTarget = hit.isRemoveTarget,
            canDrop = hit.canDrop
        )
    }

    // Edge-hover automatic page flipping while dragging
    val latestActiveDrag by rememberUpdatedState(activeDrag)
    val latestPageCount by rememberUpdatedState(pageCount)
    val latestRootTopLeft by rememberUpdatedState(rootWindowTopLeft)
    val latestRootWidth by rememberUpdatedState(rootSizePx.width)
    var dragEdgeFlipDirection by remember { mutableStateOf(0) }

    LaunchedEffect(activeDrag != null) {
        if (activeDrag == null) {
            dragEdgeFlipDirection = 0
            return@LaunchedEffect
        }
        var currentEdgeDir = 0
        var edgeEnteredAt = 0L
        while (latestActiveDrag != null) {
            val drag = latestActiveDrag ?: break
            val width = latestRootWidth
            if (width > 0 && !pagerState.isScrollInProgress) {
                val edgeThresholdPx = with(density) { 56.dp.toPx() }
                val localX = drag.pointerWindowPos.x - latestRootTopLeft.x
                val minHomePagerIndex = feedOffset
                val dir = when {
                    localX < edgeThresholdPx && pagerState.currentPage > minHomePagerIndex -> -1
                    localX > width - edgeThresholdPx && pagerState.currentPage < latestPageCount - 1 -> 1
                    else -> 0
                }
                dragEdgeFlipDirection = dir
                if (dir == 0) {
                    currentEdgeDir = 0
                    edgeEnteredAt = 0L
                } else if (dir != currentEdgeDir) {
                    currentEdgeDir = dir
                    edgeEnteredAt = SystemClock.uptimeMillis()
                } else if (SystemClock.uptimeMillis() - edgeEnteredAt >= 340L) {
                    val nextPage = (pagerState.currentPage + dir)
                        .coerceIn(minHomePagerIndex, (latestPageCount - 1).coerceAtLeast(minHomePagerIndex))
                    if (nextPage != pagerState.currentPage) {
                        haptics.tick()
                        launch { pagerState.animateScrollToPage(nextPage) }
                    }
                    edgeEnteredAt = SystemClock.uptimeMillis() + 620L
                }
            } else {
                dragEdgeFlipDirection = 0
                currentEdgeDir = 0
                edgeEnteredAt = 0L
            }
            delay(32L)
        }
        dragEdgeFlipDirection = 0
    }

    // Wire 3rd-party AppWidgetHostView long-press + drag directly to Home drag controller
    DisposableEffect(widgetHostManager) {
        val listener = object : ExternalWidgetHostManager.WidgetDragListener {
            override fun onWidgetLongPressOnly(appWidgetId: Int) {
                latestOnToggleExternalOverlay(appWidgetId)
            }

            override fun onWidgetDragStart(appWidgetId: Int, winX: Float, winY: Float) {
                val item = latestState.homeItems
                    .filterIsInstance<HomeExternalWidgetItem>()
                    .firstOrNull { it.appWidgetId == appWidgetId } ?: return
                val gridRect = viewportNormalizedGridRect(latestTargetHomePage)
                val cols = latestState.fixelSettings.gridColumns.coerceAtLeast(1)
                val rows = latestState.fixelSettings.gridRows.coerceAtLeast(1)
                val cellW = (gridRect?.width ?: 400f) / cols
                val cellH = (gridRect?.height ?: 500f) / rows
                val spanCols = item.spanCols.coerceIn(1, cols)
                val spanRows = item.spanRows.coerceIn(1, rows)
                startDrag(
                    source = DragSource.HomeItemDrag(
                        item = item,
                        spanCols = spanCols,
                        spanRows = spanRows
                    ),
                    windowPos = Offset(winX, winY),
                    previewWidthPx = cellW * spanCols,
                    previewHeightPx = cellH * spanRows
                )
            }

            override fun onWidgetDragMove(appWidgetId: Int, winX: Float, winY: Float) {
                updateDrag(Offset(winX, winY))
            }

            override fun onWidgetDragEnd(appWidgetId: Int, winX: Float, winY: Float) {
                finishDrag(didDrag = true, windowPos = Offset(winX, winY))
            }

            override fun onWidgetDragCancel(appWidgetId: Int) {
                cancelDrag()
            }
        }
        widgetHostManager.setWidgetDragListener(listener)
        onDispose {
            widgetHostManager.setWidgetDragListener(null)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootWindowTopLeft = coords.positionInWindow()
                rootSizePx = coords.size
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        val current = activeDrag ?: continue
                        val pressed = event.changes.firstOrNull { it.pressed }
                        if (pressed != null) {
                            val winPos = rootWindowTopLeft + pressed.position
                            lastDragWindowPos = winPos
                            val dx = winPos.x - current.pointerWindowPos.x
                            val dy = winPos.y - current.pointerWindowPos.y
                            if (dx * dx + dy * dy > 4f) {
                                updateDrag(winPos)
                            }
                        } else {
                            val releasePos = event.changes.firstOrNull()?.let { rootWindowTopLeft + it.position }
                                ?: lastDragWindowPos
                                ?: current.pointerWindowPos
                            finishDrag(didDrag = true, windowPos = releasePos)
                        }
                    }
                }
            }
            .testTag("pixel_home_screen")
    ) {
        // Wallpaper Background
        WallpaperBackdrop(
            customWallpaperUri = state.settings.customWallpaperUri,
            presetDrawableRes = state.activeWallpaper.drawableRes
        )

        // Subtle vertical gradient scrim for crisp legibility over bright wallpapers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.22f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.28f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isOnFeedPage, activeDrag != null) {
                    if (activeDrag != null) return@pointerInput
                    var totalDrag = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            totalDrag += dragAmount
                            if (totalDrag < -68f && !isOnFeedPage) {
                                totalDrag = 0f
                                haptics.tick()
                                onOpenDrawer(false)
                            } else if (totalDrag > 58f && !isOnFeedPage) {
                                totalDrag = 0f
                                haptics.tick()
                                onSwipeDown()
                            }
                        }
                    )
                }
        ) {
            val measuredDockReserveDp = with(density) { dockBlockHeightPx.toDp() }
            val fallbackDockReserveDp = when {
                fixel.dockEnabled && fixel.searchBarPosition == SearchBarPosition.BOTTOM_DOCK -> 146.dp
                fixel.dockEnabled || fixel.searchBarPosition == SearchBarPosition.BOTTOM_DOCK -> 82.dp
                else -> 24.dp
            }
            val bottomDockReserveDp = maxOf(measuredDockReserveDp, fallbackDockReserveDp)

            // Main Horizontal Pager fills 100% edge-to-edge so Page 0 Google Feed covers dock & search bar smoothly
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = if (activeDrag != null) pageCount.coerceAtLeast(1) else 1,
                userScrollEnabled = activeDrag == null,
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
            ) { pagerIndex ->
                if (hasGoogleFeed && pagerIndex == 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                    ) {
                        GoogleFeedScreen(
                            state = state,
                            isPageActive = pagerState.settledPage == 0 && !pagerState.isScrollInProgress,
                            createAccountPickerIntent = createAccountPickerIntent,
                            onGoogleAccountPicked = onGoogleAccountPicked,
                            onDisconnectGoogleAccount = onDisconnectGoogleAccount,
                            onEnsureFeedLoaded = onEnsureFeedLoaded,
                            onRefreshFeed = onRefreshFeed,
                            onToggleTopic = onToggleTopic,
                            onToggleSaveArticle = onToggleSaveArticle,
                            onOpenArticle = onOpenArticle,
                            onSearchTap = { onOpenDrawer(true) },
                            onVoiceTap = onVoiceSearch,
                            onLensTap = onLensSearch,
                            onShowMessage = onShowMessage
                        )
                    }
                } else {
                    val homePage = pagerIndex - feedOffset
                    val pageItems = remember(state.homeItems, homePage) {
                        state.homeItems.filter { it.page == homePage }
                    }
                    val searchPlaceholder = if (fixel.searchProvider != SearchProvider.GOOGLE) {
                        "Search apps & ${fixel.searchProvider.displayName}"
                    } else null

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(bottom = bottomDockReserveDp)
                            .clipToBounds()
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    showMinimizeGestureMenu = false
                                    if (movingItemId != null) onCancelMovingItem()
                                    if (state.selectedExternalWidgetOverlayId != null) {
                                        onDismissExternalWidgetOverlay()
                                    }
                                },
                                onLongClick = {
                                    if (activeDrag == null) {
                                        showMinimizeGestureMenu = false
                                        haptics.longPress()
                                        onEmptyHomeLongPress()
                                    }
                                }
                            )
                            .padding(horizontal = 0.dp, vertical = 2.dp)
                    ) {
                        if (fixel.searchBarPosition == SearchBarPosition.TOP_HEADER) {
                            PixelDockSearchBar(
                                themedMode = false,
                                onSearchTap = { onOpenDrawer(true) },
                                onVoiceTap = onVoiceSearch,
                                onLensTap = onLensSearch,
                                showVoiceButton = fixel.voiceSearchEnabled,
                                showLensButton = fixel.lensShortcutEnabled,
                                placeholderText = searchPlaceholder,
                                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 6.dp)
                            )
                        }

                        if (homePage == 0 && state.settings.showAtAGlance) {
                            AtAGlanceWidget(
                                formattedDate = state.formattedDate,
                                formattedTime = state.formattedTime,
                                formattedTimeWithSeconds = state.formattedTimeWithSeconds,
                                batteryStatus = state.batteryStatus,
                                textColor = Color.White,
                                showWeather = state.settings.clockShowWeather,
                                showDate = state.settings.clockShowDate,
                                showSeconds = state.settings.clockShowSeconds,
                                onOpenSettings = onOpenLawnchairSettings,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        val pageReflowOverrides = when {
                            activeReflow?.page == homePage -> activeReflow!!.overrides
                            pendingCommitReflow?.page == homePage -> pendingCommitReflow!!.overrides
                            else -> emptyMap()
                        }
                        val isReflowActiveForHoveredCell = activeReflow != null &&
                            activeReflow!!.page == activeDrag?.hoveredHomePage &&
                            activeReflow!!.targetCell == activeDrag?.hoveredCellIndex

                        WorkspaceGridPage(
                            homePage = homePage,
                            cols = fixel.gridColumns,
                            rows = fixel.gridRows,
                            pageItems = pageItems,
                            state = state,
                            appIconCache = appIconCache,
                            widgetHostManager = widgetHostManager,
                            iconSize = iconSize,
                            movingItemId = movingItemId,
                            activeDrag = activeDrag,
                            reflowOverrides = pageReflowOverrides,
                            isReflowActiveOnHoveredCell = isReflowActiveForHoveredCell,
                            haptics = haptics,
                            onGridPositioned = { rect ->
                                if (rect.height > 0f) {
                                    gridWindowRects[homePage] = rect
                                }
                            },
                            onStartItemDrag = ::startDrag,
                            onMoveItemDrag = ::updateDrag,
                            onEndItemDrag = ::finishDrag,
                            onCancelItemDrag = ::cancelDrag,
                            onMoveItemToCell = { id, page, cell ->
                                onMoveItemToCell(id, page, cell, emptyMap())
                            },
                            onToggleWidgetOverlay = onToggleWidgetOverlay,
                            onResizeWidget = onResizeWidget,
                            onShowMessage = onShowMessage,
                            onAppClick = { app ->
                                haptics.tap()
                                onAppClick(app)
                            },
                            onAppLongClick = onAppLongClick,
                            onFolderClick = { folder ->
                                haptics.tap()
                                onFolderClick(folder)
                            },
                            onFolderLongClick = onFolderLongClick,
                            onRemoveWidget = onRemoveWidget,
                            onMoveWidget = onMoveWidget,
                            onReconfigureWidget = onReconfigureWidget,
                            onOpenClockOptions = onOpenClockOptions,
                            onDismissExternalWidgetOverlay = onDismissExternalWidgetOverlay,
                            onEditQuickNote = onEditQuickNote,
                            onWifiClick = onWifiClick,
                            onBluetoothClick = onBluetoothClick,
                            onDisplayClick = onDisplayClick,
                            onSoundClick = onSoundClick,
                            onEmptyLongPress = onEmptyHomeLongPress,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(
                                    horizontal = fixel.horizontalPaddingDp.dp,
                                    vertical = fixel.verticalPaddingDp.dp
                                )
                        )
                    }
                }
            }

            if (movingItemId != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                    ) {
                        Text(
                            text = "Tap any empty cell or app to drop",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        IconButton(
                            onClick = onCancelMovingItem,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancel move",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Top "Remove" Drop Zone visible during any drag on home pages
            val draggingNow = activeDrag
            AnimatedVisibility(
                visible = draggingNow != null && !isTargetOnFeed,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
            ) {
                val isOverRemove = draggingNow?.isRemoveTarget == true
                Surface(
                    color = if (isOverRemove) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
                    },
                    shape = RoundedCornerShape(50),
                    tonalElevation = 6.dp,
                    shadowElevation = if (isOverRemove) 12.dp else 4.dp,
                    modifier = Modifier
                        .graphicsLayer {
                            val s = if (isOverRemove) 1.07f else 1f
                            scaleX = s
                            scaleY = s
                        }
                        .border(
                            width = if (isOverRemove) 2.dp else 1.dp,
                            color = if (isOverRemove) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(50)
                        )
                        .testTag("home_top_remove_drop_zone")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove",
                            tint = if (isOverRemove) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (draggingNow?.source is DragSource.DrawerAppDrag) "Cancel" else "Remove",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isOverRemove) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Bottom Dock + Page Dots + Bottom Search Bar: smoothly slides away 1:1 with Page 0 Discover reveal
            if (feedRevealFraction < 0.995f) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .onSizeChanged { dockBlockHeightPx = it.height }
                        .graphicsLayer {
                            translationX = feedRevealFraction * rootSizePx.width.toFloat()
                            alpha = (1f - feedRevealFraction * 1.18f).coerceIn(0f, 1f)
                        }
                ) {
                    val visibleHomeDots = (minRequiredHomePages + extraDragPage).coerceAtLeast(1)
                    if (visibleHomeDots > 1) {
                        val activeHomePage = currentHomePage
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            for (p in 0 until visibleHomeDots) {
                                val active = p == activeHomePage
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(width = if (active) 16.dp else 6.dp, height = 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) Color.White else Color.White.copy(alpha = 0.45f)
                                        )
                                )
                            }
                        }
                    }

                    if (fixel.dockEnabled) {
                        val dockSlots = fixel.dockIconCount.coerceIn(3, 6)
                        val dockIconSize = if (dockSlots >= 6) minOf(iconSize, 46.dp) else iconSize
                        val draggedDockIndex = (activeDrag?.source as? DragSource.DockAppDrag)?.dockIndex
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(fixel.dockSpacingDp.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = fixel.horizontalPaddingDp.dp, vertical = 4.dp)
                                .onGloballyPositioned { coords ->
                                    dockWindowRect = Rect(coords.positionInWindow(), coords.size.toSize())
                                }
                                .testTag("pixel_hotseat_dock")
                        ) {
                            for (idx in 0 until dockSlots) {
                                val app = state.dockApps.getOrNull(idx)
                                val isDropSlotHighlighted = activeDrag?.hoveredDockSlot == idx
                                val isBeingDragged = draggedDockIndex == idx
                                val dockSlotSizePx = with(density) { (dockIconSize + 14.dp).toPx() }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .let { mod ->
                                            if (isDropSlotHighlighted) {
                                                mod
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                                    .border(
                                                        width = 2.dp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        shape = CircleShape
                                                    )
                                            } else {
                                                mod
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (app != null) {
                                        AppIconItem(
                                            app = app,
                                            appIconCache = appIconCache,
                                            iconSize = dockIconSize,
                                            showLabel = false,
                                            labelColor = Color.White,
                                            hasTextShadow = true,
                                            visualStyle = fixel.toHomeIconVisualStyle(app.packageName),
                                            onClick = {
                                                haptics.tap()
                                                onAppClick(app)
                                            },
                                            onLongClick = {
                                                onAppLongClick(ContextMenuTarget(app = app, isInDock = true))
                                            },
                                            dragKey = "dock_${idx}_${app.componentKey}",
                                            onDragStart = { winPos ->
                                                startDrag(
                                                    source = DragSource.DockAppDrag(dockIndex = idx, app = app),
                                                    windowPos = winPos,
                                                    previewWidthPx = dockSlotSizePx,
                                                    previewHeightPx = dockSlotSizePx
                                                )
                                            },
                                            onDragMove = ::updateDrag,
                                            onDragEnd = ::finishDrag,
                                            onDragCancel = ::cancelDrag,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .alpha(if (isBeingDragged) 0.15f else 1f)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(dockIconSize + 10.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (fixel.searchBarPosition == SearchBarPosition.BOTTOM_DOCK) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val searchPlaceholder = if (fixel.searchProvider != SearchProvider.GOOGLE) {
                            "Search apps & ${fixel.searchProvider.displayName}"
                        } else null

                        PixelDockSearchBar(
                            themedMode = false,
                            onSearchTap = { onOpenDrawer(true) },
                            onVoiceTap = onVoiceSearch,
                            onLensTap = onLensSearch,
                            showVoiceButton = fixel.voiceSearchEnabled,
                            showLensButton = fixel.lensShortcutEnabled,
                            placeholderText = searchPlaceholder,
                            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 2.dp, bottom = 6.dp)
                        )
                    }

                    // Bottom Swipe-Up Quick Bar (Google Lens, Circle, Translate, Apps)
                    AnimatedVisibility(
                        visible = showMinimizeGestureMenu,
                        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
                    ) {
                        MinimizeGestureQuickBar(
                            showLensShortcut = state.settings.showBottomLensShortcut,
                            onLensClick = {
                                showMinimizeGestureMenu = false
                                onLensSearch()
                            },
                            onCircleToSearchClick = {
                                showMinimizeGestureMenu = false
                                onCircleToSearch()
                            },
                            onTranslateClick = {
                                showMinimizeGestureMenu = false
                                onTranslateScreen()
                            },
                            onAllAppsClick = {
                                showMinimizeGestureMenu = false
                                onOpenDrawer(false)
                            },
                            onDismiss = { showMinimizeGestureMenu = false }
                        )
                    }
                }
            }
        }

        // Invisible swipe-up trigger over the system bottom navigation bar inset (no duplicate line or extra spacing)
        if (!isOnFeedPage && feedRevealFraction < 0.25f && activeDrag == null) {
            BottomEdgeSwipeUpTrigger(
                onSwipeUpFromBottom = {
                    haptics.longPress()
                    showMinimizeGestureMenu = !showMinimizeGestureMenu
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // Edge-flip zone glow while dragging near screen edges
        if (activeDrag != null && dragEdgeFlipDirection != 0) {
            val isLeftEdge = dragEdgeFlipDirection < 0
            Box(
                modifier = Modifier
                    .align(if (isLeftEdge) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(vertical = 96.dp)
                    .size(width = 18.dp, height = 220.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = if (isLeftEdge) {
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                    Color.Transparent
                                )
                            } else {
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                )
                            }
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
            )
        }

        // Floating Drag Preview Overlay (follows finger seamlessly across grid, pages, and dock)
        val currentDrag = activeDrag
        if (currentDrag != null) {
            FloatingDragPreview(
                drag = currentDrag,
                rootWindowTopLeft = rootWindowTopLeft,
                appIconCache = appIconCache,
                iconSize = iconSize,
                visualStyle = iconVisualStyle,
                showHomeLabels = state.fixelSettings.showHomeLabels,
                formattedTime = state.formattedTime,
                formattedTimeWithSeconds = state.formattedTimeWithSeconds,
                formattedDate = state.formattedDate,
                batteryStatus = state.batteryStatus,
                quickNoteText = state.settings.quickNoteText,
                clockShowWeather = state.settings.clockShowWeather,
                clockShowDate = state.settings.clockShowDate,
                clockShowSeconds = state.settings.clockShowSeconds
            )
        }
    }
}

@Composable
private fun BottomEdgeSwipeUpTrigger(
    onSwipeUpFromBottom: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragTriggered by remember { mutableStateOf(false) }
    var dragAccumY by remember { mutableStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = {
                        dragTriggered = false
                        dragAccumY = 0f
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccumY += dragAmount
                        if (!dragTriggered && dragAccumY < -24f) {
                            dragTriggered = true
                            onSwipeUpFromBottom()
                        }
                    }
                )
            }
            .testTag("bottom_minimize_gesture_bar")
    )
}

@Composable
private fun MinimizeGestureQuickBar(
    showLensShortcut: Boolean,
    onLensClick: () -> Unit,
    onCircleToSearchClick: () -> Unit,
    onTranslateClick: () -> Unit,
    onAllAppsClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        tonalElevation = 8.dp,
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("minimize_gesture_quick_bar")
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Minimize & Quick Search",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close minimize bar",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (showLensShortcut) {
                    MinimizeActionChip(
                        icon = Icons.Rounded.CenterFocusStrong,
                        label = "Google Lens",
                        onClick = onLensClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("minimize_action_lens")
                    )
                }
                MinimizeActionChip(
                    icon = Icons.Rounded.Gesture,
                    label = "Circle",
                    onClick = onCircleToSearchClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("minimize_action_circle")
                )
                MinimizeActionChip(
                    icon = Icons.Rounded.Translate,
                    label = "Translate",
                    onClick = onTranslateClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("minimize_action_translate")
                )
                MinimizeActionChip(
                    icon = Icons.Rounded.Apps,
                    label = "Apps",
                    onClick = onAllAppsClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("minimize_action_apps")
                )
            }
        }
    }
}

@Composable
private fun MinimizeActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FloatingDragPreview(
    drag: ActiveHomeDrag,
    rootWindowTopLeft: Offset,
    appIconCache: AppIconCache,
    iconSize: Dp,
    visualStyle: com.example.ui.components.IconVisualStyle,
    showHomeLabels: Boolean,
    formattedTime: String,
    formattedTimeWithSeconds: String,
    formattedDate: String,
    batteryStatus: com.example.model.BatteryStatus,
    quickNoteText: String,
    clockShowWeather: Boolean,
    clockShowDate: Boolean,
    clockShowSeconds: Boolean
) {
    val density = LocalDensity.current
    val widthDp = with(density) { drag.previewWidthPx.toDp() }.coerceAtLeast(64.dp)
    val heightDp = with(density) { drag.previewHeightPx.toDp() }.coerceAtLeast(64.dp)
    val localOffset = drag.pointerWindowPos - rootWindowTopLeft -
        Offset(drag.previewWidthPx / 2f, drag.previewHeightPx / 2f)

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = localOffset.x.roundToInt(),
                    y = localOffset.y.roundToInt()
                )
            }
            .size(width = widthDp, height = heightDp)
            .graphicsLayer {
                scaleX = 1.08f
                scaleY = 1.08f
                alpha = 0.94f
            },
        contentAlignment = Alignment.TopCenter
    ) {
        when (val src = drag.source) {
            is DragSource.DrawerAppDrag -> {
                AppIconItem(
                    app = src.app,
                    appIconCache = appIconCache,
                    iconSize = iconSize,
                    showLabel = showHomeLabels,
                    labelColor = Color.White,
                    hasTextShadow = true,
                    visualStyle = visualStyle,
                    onClick = {},
                    onLongClick = {}
                )
            }
            is DragSource.DockAppDrag -> {
                AppIconItem(
                    app = src.app,
                    appIconCache = appIconCache,
                    iconSize = iconSize,
                    showLabel = false,
                    labelColor = Color.White,
                    hasTextShadow = true,
                    visualStyle = visualStyle,
                    onClick = {},
                    onLongClick = {}
                )
            }
            is DragSource.HomeItemDrag -> {
                when (val item = src.item) {
                    is HomeAppItem -> {
                        val app = src.app
                        if (app != null) {
                            AppIconItem(
                                app = app,
                                appIconCache = appIconCache,
                                iconSize = iconSize,
                                showLabel = showHomeLabels,
                                labelColor = Color.White,
                                hasTextShadow = true,
                                visualStyle = visualStyle,
                                onClick = {},
                                onLongClick = {}
                            )
                        }
                    }
                    is HomeFolderItem -> {
                        FolderIconCell(
                            folder = item,
                            apps = src.folderApps,
                            appIconCache = appIconCache,
                            iconSize = iconSize,
                            showLabel = showHomeLabels,
                            labelColor = Color.White,
                            visualStyle = visualStyle,
                            onClick = {},
                            onLongClick = {}
                        )
                    }
                    is HomeWidgetItem -> {
                        HomeWidgetCard(
                            widget = item,
                            formattedTime = formattedTime,
                            formattedTimeWithSeconds = formattedTimeWithSeconds,
                            formattedDate = formattedDate,
                            batteryStatus = batteryStatus,
                            quickNoteText = quickNoteText,
                            clockShowWeather = clockShowWeather,
                            clockShowDate = clockShowDate,
                            clockShowSeconds = clockShowSeconds,
                            onEditNoteClick = {},
                            onWifiClick = {},
                            onBluetoothClick = {},
                            onDisplayClick = {},
                            onSoundClick = {},
                            onRemoveWidget = {}
                        )
                    }
                    is HomeExternalWidgetItem -> {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(18.dp),
                            shadowElevation = 10.dp,
                            tonalElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(18.dp)
                                )
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Widgets,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.spanCols}×${item.spanRows} widget",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperBackdrop(
    customWallpaperUri: String?,
    presetDrawableRes: Int
) {
    if (!customWallpaperUri.isNullOrBlank()) {
        AsyncImage(
            model = Uri.parse(customWallpaperUri),
            contentDescription = "Home wallpaper",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Image(
            painter = painterResource(id = presetDrawableRes),
            contentDescription = "Home wallpaper",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkspaceGridPage(
    homePage: Int,
    cols: Int,
    rows: Int,
    pageItems: List<HomeItem>,
    state: LauncherUiState,
    appIconCache: AppIconCache,
    widgetHostManager: ExternalWidgetHostManager,
    iconSize: Dp,
    movingItemId: String?,
    activeDrag: ActiveHomeDrag?,
    reflowOverrides: Map<String, Int> = emptyMap(),
    isReflowActiveOnHoveredCell: Boolean = false,
    haptics: FixelHaptics,
    onGridPositioned: (Rect) -> Unit,
    onStartItemDrag: (DragSource, Offset, Float, Float) -> Unit,
    onMoveItemDrag: (Offset) -> Unit,
    onEndItemDrag: (Boolean, Offset) -> Unit,
    onCancelItemDrag: () -> Unit,
    onMoveItemToCell: (itemId: String, page: Int, cellIndex: Int) -> Unit,
    onToggleWidgetOverlay: (itemId: String) -> Unit,
    onResizeWidget: (itemId: String, newCellIndex: Int, newSpanCols: Int, newSpanRows: Int) -> Unit,
    onShowMessage: (String) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (ContextMenuTarget) -> Unit,
    onFolderClick: (HomeFolderItem) -> Unit,
    onFolderLongClick: (HomeFolderItem) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (String) -> Unit,
    onReconfigureWidget: (HomeExternalWidgetItem) -> Unit,
    onOpenClockOptions: (String) -> Unit,
    onDismissExternalWidgetOverlay: () -> Unit,
    onEditQuickNote: () -> Unit,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onSoundClick: () -> Unit,
    onEmptyLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val draggedHomeItemId = (activeDrag?.source as? DragSource.HomeItemDrag)?.item?.id
    var activeResize by remember(homePage) { mutableStateOf<ActiveWidgetResize?>(null) }
    val occupiedCells = remember(pageItems, cols) {
        computeOccupiedCells(pageItems, cols)
    }

    BoxWithConstraints(
        modifier = modifier.onGloballyPositioned { coords ->
            onGridPositioned(Rect(coords.positionInWindow(), coords.size.toSize()))
        }
    ) {
        val cellWidth = maxWidth / cols
        val cellHeight = maxHeight / rows
        val cellWidthPx = with(density) { cellWidth.toPx() }
        val cellHeightPx = with(density) { cellHeight.toPx() }
        val homeVisualStyle = state.fixelSettings.toHomeIconVisualStyle()
        val labelReserve = if (state.fixelSettings.showHomeLabels) {
            if (state.settings.twoLineLabels) 34.dp else 24.dp
        } else {
            10.dp
        }
        val fittedIconSize = minOf(
            iconSize,
            (cellWidth - 10.dp).coerceAtLeast(28.dp),
            (cellHeight - labelReserve).coerceAtLeast(28.dp)
        )

        // Empty cells (clickable when in move mode, long-clickable for Launcher Menu)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cellIndex = r * cols + c
                if (cellIndex !in occupiedCells) {
                    Box(
                        modifier = Modifier
                            .offset(x = cellWidth * c, y = cellHeight * r)
                            .size(width = cellWidth, height = cellHeight)
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (movingItemId != null) {
                                        onMoveItemToCell(movingItemId, homePage, cellIndex)
                                    } else if (state.selectedExternalWidgetOverlayId != null) {
                                        onDismissExternalWidgetOverlay()
                                    }
                                },
                                onLongClick = {
                                    if (activeDrag == null) {
                                        haptics.longPress()
                                        onEmptyLongPress()
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (movingItemId != null) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Place here",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else if (state.fixelSettings.editMode) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }
        }

        // Live Drop Target Footprint Highlight while dragging
        if (activeDrag != null &&
            activeDrag.hoveredHomePage == homePage &&
            activeDrag.hoveredCellIndex != null
        ) {
            val hCell = activeDrag.hoveredCellIndex
            val hRow = (hCell / cols).coerceIn(0, rows - 1)
            val hCol = (hCell % cols).coerceIn(0, cols - 1)
            val spanCols = activeDrag.source.spanCols.coerceIn(1, cols - hCol)
            val spanRows = activeDrag.source.spanRows.coerceIn(1, rows - hRow)

            if (activeDrag.isFolderMergeTarget && !isReflowActiveOnHoveredCell) {
                Box(
                    modifier = Modifier
                        .offset(x = cellWidth * hCol, y = cellHeight * hRow)
                        .size(width = cellWidth, height = cellHeight)
                        .padding(top = 2.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .size(iconSize + 14.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
                            .border(2.5.dp, Color.White, CircleShape)
                    )
                }
            } else {
                val highlightColor = if (activeDrag.canDrop) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
                Box(
                    modifier = Modifier
                        .offset(x = cellWidth * hCol, y = cellHeight * hRow)
                        .size(width = cellWidth * spanCols, height = cellHeight * spanRows)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(highlightColor.copy(alpha = 0.22f))
                        .border(2.dp, highlightColor, RoundedCornerShape(20.dp))
                )
            }
        }

        // Render placed apps, folders, and widgets
        pageItems.forEach { item ->
            androidx.compose.runtime.key(item.id) {
                val effectiveCellIndex = if (item is HomeAppItem || item is HomeFolderItem) {
                    reflowOverrides[item.id] ?: item.cellIndex
                } else {
                    item.cellIndex
                }
                val r = (effectiveCellIndex / cols).coerceIn(0, rows - 1)
                val c = (effectiveCellIndex % cols).coerceIn(0, cols - 1)
                val isBeingDragged = draggedHomeItemId == item.id

                when (item) {
                    is HomeAppItem -> {
                        val app = state.appMap[item.componentKey]
                        if (app != null) {
                            val animatedOffsetPx by animateOffsetAsState(
                                targetValue = Offset(cellWidthPx * c, cellHeightPx * r),
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                                label = "homeAppCellOffset_${item.id}"
                            )
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            x = animatedOffsetPx.x.roundToInt(),
                                            y = animatedOffsetPx.y.roundToInt()
                                        )
                                    }
                                    .size(width = cellWidth, height = cellHeight)
                                    .alpha(if (isBeingDragged) 0.15f else 1f),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                AppIconItem(
                                    app = app,
                                    appIconCache = appIconCache,
                                    iconSize = fittedIconSize,
                                    showLabel = state.fixelSettings.showHomeLabels,
                                    labelColor = Color.White,
                                    hasTextShadow = true,
                                    visualStyle = state.fixelSettings.toHomeIconVisualStyle(app.packageName),
                                    onClick = {
                                        if (movingItemId != null && movingItemId != item.id) {
                                            onMoveItemToCell(movingItemId, homePage, item.cellIndex)
                                        } else {
                                            onAppClick(app)
                                        }
                                    },
                                    onLongClick = {
                                        onAppLongClick(
                                            ContextMenuTarget(app = app, homeItemId = item.id)
                                        )
                                    },
                                    dragKey = item.id,
                                    onDragStart = { winPos ->
                                        onStartItemDrag(
                                            DragSource.HomeItemDrag(item = item, app = app),
                                            winPos,
                                            cellWidthPx,
                                            cellHeightPx
                                        )
                                    },
                                    onDragMove = onMoveItemDrag,
                                    onDragEnd = onEndItemDrag,
                                    onDragCancel = onCancelItemDrag
                                )
                            }
                        }
                    }

                    is HomeFolderItem -> {
                        val folderApps = item.appComponentKeys.mapNotNull { state.appMap[it] }
                        if (folderApps.isNotEmpty()) {
                            val animatedOffsetPx by animateOffsetAsState(
                                targetValue = Offset(cellWidthPx * c, cellHeightPx * r),
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                                label = "homeFolderCellOffset_${item.id}"
                            )
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            x = animatedOffsetPx.x.roundToInt(),
                                            y = animatedOffsetPx.y.roundToInt()
                                        )
                                    }
                                    .size(width = cellWidth, height = cellHeight)
                                    .alpha(if (isBeingDragged) 0.15f else 1f),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                FolderIconCell(
                                    folder = item,
                                    apps = folderApps,
                                    appIconCache = appIconCache,
                                    iconSize = fittedIconSize,
                                    showLabel = state.fixelSettings.showHomeLabels,
                                    labelColor = Color.White,
                                    visualStyle = homeVisualStyle,
                                    fixelSettings = state.fixelSettings,
                                    onClick = {
                                        if (movingItemId != null && movingItemId != item.id) {
                                            onMoveItemToCell(movingItemId, homePage, item.cellIndex)
                                        } else {
                                            onFolderClick(item)
                                        }
                                    },
                                    onLongClick = { onFolderLongClick(item) },
                                    onDragStart = { winPos ->
                                        onStartItemDrag(
                                            DragSource.HomeItemDrag(item = item, folderApps = folderApps),
                                            winPos,
                                            cellWidthPx,
                                            cellHeightPx
                                        )
                                    },
                                    onDragMove = onMoveItemDrag,
                                    onDragEnd = onEndItemDrag,
                                    onDragCancel = onCancelItemDrag
                                )
                            }
                        }
                    }

                    is HomeWidgetItem -> {
                        val wCols = item.spanCols.coerceIn(1, cols - c)
                        val wRows = item.spanRows.coerceIn(1, rows - r)
                        Box(
                            modifier = Modifier
                                .offset(x = cellWidth * c, y = cellHeight * r)
                                .size(width = cellWidth * wCols, height = cellHeight * wRows)
                                .alpha(if (isBeingDragged) 0.18f else 1f)
                        ) {
                            HomeWidgetCard(
                                widget = item,
                                formattedTime = state.formattedTime,
                                formattedTimeWithSeconds = state.formattedTimeWithSeconds,
                                formattedDate = state.formattedDate,
                                batteryStatus = state.batteryStatus,
                                quickNoteText = state.settings.quickNoteText,
                                clockShowWeather = state.settings.clockShowWeather,
                                clockShowDate = state.settings.clockShowDate,
                                clockShowSeconds = state.settings.clockShowSeconds,
                                onEditNoteClick = onEditQuickNote,
                                onClockClick = { onOpenClockOptions(item.id) },
                                onWifiClick = onWifiClick,
                                onBluetoothClick = onBluetoothClick,
                                onDisplayClick = onDisplayClick,
                                onSoundClick = onSoundClick,
                                onRemoveWidget = { onRemoveWidget(item.id) },
                                onLongPressOnly = { onToggleWidgetOverlay(item.id) },
                                onDragStart = { winPos ->
                                    onStartItemDrag(
                                        DragSource.HomeItemDrag(
                                            item = item,
                                            spanCols = wCols,
                                            spanRows = wRows
                                        ),
                                        winPos,
                                        cellWidthPx * wCols,
                                        cellHeightPx * wRows
                                    )
                                },
                                onDragMove = onMoveItemDrag,
                                onDragEnd = onEndItemDrag,
                                onDragCancel = onCancelItemDrag,
                                horizontalMarginDp = state.fixelSettings.widgetHorizontalMarginDp.dp,
                                verticalMarginDp = state.fixelSettings.widgetVerticalMarginDp.dp,
                                cornerRadiusDp = state.fixelSettings.widgetCornerRadiusDp.dp,
                                backgroundOpacity = state.fixelSettings.widgetBackgroundOpacity
                            )
                        }
                    }

                    is HomeExternalWidgetItem -> {
                        val wCols = item.spanCols.coerceIn(1, cols - c)
                        val wRows = item.spanRows.coerceIn(1, rows - r)
                        val widthDp = (cellWidth * wCols).value.toInt()
                        val heightDp = (cellHeight * wRows).value.toInt()
                        Box(
                            modifier = Modifier
                                .offset(x = cellWidth * c, y = cellHeight * r)
                                .size(width = cellWidth * wCols, height = cellHeight * wRows)
                                .alpha(if (isBeingDragged) 0.18f else 1f)
                        ) {
                            ExternalAppWidgetCard(
                                widget = item,
                                widgetHostManager = widgetHostManager,
                                widthDp = widthDp,
                                heightDp = heightDp,
                                isMovingMode = movingItemId == item.id,
                                onRemoveClick = { onRemoveWidget(item.id) },
                                horizontalMarginDp = state.fixelSettings.widgetHorizontalMarginDp.dp,
                                verticalMarginDp = state.fixelSettings.widgetVerticalMarginDp.dp,
                                cornerRadiusDp = state.fixelSettings.widgetCornerRadiusDp.dp
                            )
                        }
                    }
                }
            }
        }

        // Unified Resize Frame + 4 Edge Grab Handles for selected built-in or external widget
        val selectedWidgetId = state.selectedExternalWidgetOverlayId
        val selectedWidget = if (selectedWidgetId != null && activeDrag == null) {
            pageItems.firstOrNull {
                it.id == selectedWidgetId && (it is HomeWidgetItem || it is HomeExternalWidgetItem)
            }
        } else {
            null
        }
        if (selectedWidget != null) {
            val baseRow = (selectedWidget.cellIndex / cols).coerceIn(0, rows - 1)
            val baseCol = (selectedWidget.cellIndex % cols).coerceIn(0, cols - 1)
            val baseSpanCols = when (selectedWidget) {
                is HomeWidgetItem -> selectedWidget.spanCols
                is HomeExternalWidgetItem -> selectedWidget.spanCols
                else -> 1
            }.coerceIn(1, cols - baseCol)
            val baseSpanRows = when (selectedWidget) {
                is HomeWidgetItem -> selectedWidget.spanRows
                is HomeExternalWidgetItem -> selectedWidget.spanRows
                else -> 1
            }.coerceIn(1, rows - baseRow)

            val resizeState = activeResize?.takeIf { it.widgetId == selectedWidget.id }
            val drawCol = resizeState?.previewCol ?: baseCol
            val drawRow = resizeState?.previewRow ?: baseRow
            val drawSpanCols = resizeState?.previewSpanCols ?: baseSpanCols
            val drawSpanRows = resizeState?.previewSpanRows ?: baseSpanRows
            val isValid = resizeState?.isValid ?: true

            val isExternalReconfigurable = if (selectedWidget is HomeExternalWidgetItem) {
                val info = remember(selectedWidget.providerPackage, selectedWidget.providerClass) {
                    widgetHostManager.getProviderInfo(
                        selectedWidget.providerPackage,
                        selectedWidget.providerClass
                    )
                }
                info != null &&
                    android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P &&
                    (info.widgetFeatures and android.appwidget.AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0 &&
                    info.configure != null
            } else {
                false
            }
            val isBuiltInClock = selectedWidget is HomeWidgetItem && (
                selectedWidget.widgetType == WidgetType.ANALOG_CLOCK ||
                    selectedWidget.widgetType == WidgetType.DIGITAL_CLOCK_BATTERY
                )
            val canReconfigure = isExternalReconfigurable || isBuiltInClock

            WidgetResizeOverlay(
                widgetId = selectedWidget.id,
                spanCols = drawSpanCols,
                spanRows = drawSpanRows,
                widthDp = cellWidth * drawSpanCols,
                heightDp = cellHeight * drawSpanRows,
                isValidPlacement = isValid,
                canReconfigure = canReconfigure,
                onEdgeDragStart = { _, startWinPos ->
                    if (state.settings.lockHomeLayout || state.fixelSettings.lockHomeScreen) {
                        onShowMessage("Home layout is locked in Fixel Settings")
                    } else {
                        haptics.tap()
                        activeResize = ActiveWidgetResize(
                            widgetId = selectedWidget.id,
                            origCol = baseCol,
                            origRow = baseRow,
                            origSpanCols = baseSpanCols,
                            origSpanRows = baseSpanRows,
                            startWindowPos = startWinPos
                        )
                    }
                },
                onEdgeDragMove = { edge, currentWinPos ->
                    val current = activeResize ?: return@WidgetResizeOverlay
                    if (current.widgetId != selectedWidget.id) return@WidgetResizeOverlay
                    val nextDx = currentWinPos.x - current.startWindowPos.x
                    val nextDy = currentWinPos.y - current.startWindowPos.y

                    var nextCol = current.origCol
                    var nextRow = current.origRow
                    var nextSpanCols = current.origSpanCols
                    var nextSpanRows = current.origSpanRows

                    when (edge) {
                        WidgetResizeEdge.RIGHT -> {
                            val dCols = (nextDx / cellWidthPx).roundToInt()
                            nextSpanCols = (current.origSpanCols + dCols).coerceIn(1, cols - current.origCol)
                        }
                        WidgetResizeEdge.LEFT -> {
                            val dCols = (nextDx / cellWidthPx).roundToInt()
                            val rightEdge = current.origCol + current.origSpanCols
                            nextCol = (current.origCol + dCols).coerceIn(0, rightEdge - 1)
                            nextSpanCols = rightEdge - nextCol
                        }
                        WidgetResizeEdge.BOTTOM -> {
                            val dRows = (nextDy / cellHeightPx).roundToInt()
                            nextSpanRows = (current.origSpanRows + dRows).coerceIn(1, rows - current.origRow)
                        }
                        WidgetResizeEdge.TOP -> {
                            val dRows = (nextDy / cellHeightPx).roundToInt()
                            val bottomEdge = current.origRow + current.origSpanRows
                            nextRow = (current.origRow + dRows).coerceIn(0, bottomEdge - 1)
                            nextSpanRows = bottomEdge - nextRow
                        }
                    }

                    val otherOccupied = computeOccupiedCells(
                        items = pageItems.filterNot { it.id == selectedWidget.id },
                        cols = cols
                    )
                    var fits = true
                    for (dr in 0 until nextSpanRows) {
                        for (dc in 0 until nextSpanCols) {
                            if ((nextRow + dr) * cols + (nextCol + dc) in otherOccupied) {
                                fits = false
                                break
                            }
                        }
                        if (!fits) break
                    }

                    if (nextCol != current.previewCol ||
                        nextRow != current.previewRow ||
                        nextSpanCols != current.previewSpanCols ||
                        nextSpanRows != current.previewSpanRows
                    ) {
                        haptics.tick()
                    }
                    activeResize = current.copy(
                        previewCol = nextCol,
                        previewRow = nextRow,
                        previewSpanCols = nextSpanCols,
                        previewSpanRows = nextSpanRows,
                        isValid = fits
                    )
                },
                onEdgeDragEnd = {
                    val finished = activeResize
                    activeResize = null
                    if (finished != null && finished.widgetId == selectedWidget.id) {
                        if (finished.isValid) {
                            haptics.confirm()
                            onResizeWidget(
                                selectedWidget.id,
                                finished.previewRow * cols + finished.previewCol,
                                finished.previewSpanCols,
                                finished.previewSpanRows
                            )
                        } else {
                            onShowMessage("Not enough free space to resize widget")
                        }
                    }
                },
                onEdgeDragCancel = {
                    activeResize = null
                },
                onMoveClick = {
                    activeResize = null
                    onDismissExternalWidgetOverlay()
                    onMoveWidget(selectedWidget.id)
                },
                onReconfigureClick = when {
                    selectedWidget is HomeExternalWidgetItem -> {
                        {
                            activeResize = null
                            onReconfigureWidget(selectedWidget)
                        }
                    }
                    isBuiltInClock -> {
                        {
                            activeResize = null
                            onDismissExternalWidgetOverlay()
                            onOpenClockOptions(selectedWidget.id)
                        }
                    }
                    else -> null
                },
                onRemoveClick = {
                    activeResize = null
                    onRemoveWidget(selectedWidget.id)
                },
                onDoneClick = {
                    activeResize = null
                    onDismissExternalWidgetOverlay()
                },
                modifier = Modifier.offset(x = cellWidth * drawCol, y = cellHeight * drawRow)
            )
        }
    }
}

private fun computeOccupiedCells(items: List<HomeItem>, cols: Int): Set<Int> {
    val set = mutableSetOf<Int>()
    items.forEach { item ->
        when (item) {
            is HomeAppItem, is HomeFolderItem -> set.add(item.cellIndex)
            is HomeWidgetItem -> {
                val sr = item.cellIndex / cols
                val sc = item.cellIndex % cols
                for (dr in 0 until item.spanRows) {
                    for (dc in 0 until item.spanCols) {
                        set.add((sr + dr) * cols + (sc + dc))
                    }
                }
            }
            is HomeExternalWidgetItem -> {
                val sr = item.cellIndex / cols
                val sc = item.cellIndex % cols
                for (dr in 0 until item.spanRows) {
                    for (dc in 0 until item.spanCols) {
                        set.add((sr + dr) * cols + (sc + dc))
                    }
                }
            }
        }
    }
    return set
}

private fun findOccupantAtCell(items: List<HomeItem>, cell: Int, cols: Int): HomeItem? {
    val targetRow = cell / cols
    val targetCol = cell % cols
    return items.firstOrNull { item ->
        when (item) {
            is HomeAppItem, is HomeFolderItem -> item.cellIndex == cell
            is HomeWidgetItem -> {
                val sr = item.cellIndex / cols
                val sc = item.cellIndex % cols
                targetRow in sr until (sr + item.spanRows) &&
                    targetCol in sc until (sc + item.spanCols)
            }
            is HomeExternalWidgetItem -> {
                val sr = item.cellIndex / cols
                val sc = item.cellIndex % cols
                targetRow in sr until (sr + item.spanRows) &&
                    targetCol in sc until (sc + item.spanCols)
            }
        }
    }
}
