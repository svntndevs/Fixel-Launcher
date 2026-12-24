package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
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
import coil.request.ImageRequest
import com.example.data.AppIconCache
import com.example.data.CityLocationResult
import com.example.data.ExternalWidgetHostManager
import com.example.ui.components.FixelHapticEvent
import com.example.ui.components.SemifinalistClockPreset
import com.example.model.AppInfo
import com.example.model.FeedTopic
import com.example.model.FixelSettingsState
import com.example.model.HomeAppItem
import com.example.model.HomeExternalWidgetItem
import com.example.model.HomeFolderItem
import com.example.model.HomeItem
import com.example.model.HomePageTransition
import com.example.model.HomeWidgetItem
import com.example.model.IconShapeOption
import com.example.model.SearchBarPosition
import com.example.model.SearchProvider
import com.example.model.TemperatureUnit
import com.example.model.WidgetType
import com.example.model.normalizeAnimationSpeed
import com.example.model.scaledDurationMillis
import com.example.model.scaledStiffness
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
import com.example.ui.components.computeDockIconSizeDp
import com.example.ui.components.computeHomeCellIconMetrics
import com.example.ui.components.rememberFixelHaptics
import com.example.ui.components.toHomeIconVisualStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

data class DrawerDragStartRequest(
    val requestId: Long,
    val app: AppInfo,
    val startWindowPos: Offset,
    val sourceFolderId: String? = null
)

data class DrawerDragMoveUpdate(
    val requestId: Long,
    val windowPos: Offset
)

data class DrawerDragEndRequest(
    val requestId: Long,
    val commit: Boolean,
    val windowPos: Offset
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
        val app: AppInfo,
        val sourceFolderId: String? = null
    ) : DragSource {
        override val spanCols: Int = 1
        override val spanRows: Int = 1
    }
}

private data class ActiveHomeDrag(
    val source: DragSource,
    val previewWidthPx: Float,
    val previewHeightPx: Float,
    val hoveredHomePage: Int? = null,
    val hoveredCellIndex: Int? = null,
    val hoveredDockSlot: Int? = null,
    val isFolderMergeTarget: Boolean = false,
    val preferredShiftDirection: Int = 0,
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

private data class PendingDropSnap(
    val snapId: Long,
    val page: Int,
    val cellIndex: Int,
    val itemId: String?,
    val dropWindowPos: Offset,
    val previewWidthPx: Float,
    val previewHeightPx: Float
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
    onAppClickWithBounds: ((AppInfo, android.graphics.Rect?) -> Unit)? = null,
    onAppLongClick: (ContextMenuTarget) -> Unit,
    onFolderClick: (HomeFolderItem, com.example.ui.components.FolderAnchorBounds?) -> Unit,
    onFolderLongClick: (HomeFolderItem) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (String) -> Unit,
    onReconfigureWidget: (HomeExternalWidgetItem) -> Unit,
    onOpenClockOptions: (String) -> Unit,
    onRefreshWeather: () -> Unit = {},
    onToggleClockTimer: () -> Unit = {},
    onResetClockTimer: () -> Unit = {},
    onSearchWeatherCities: (String) -> Unit = {},
    onClearCitySearchResults: () -> Unit = {},
    onSelectCustomWeatherLocation: (CityLocationResult) -> Unit = {},
    onUseAutomaticWeatherLocation: () -> Unit = {},
    onOpenCalendarApp: () -> Unit = {},
    onAddCalendarEvent: (dateIso: String, timeLabel: String, title: String) -> Unit = { _, _, _ -> },
    onRemoveCalendarEvent: (String) -> Unit = {},
    onToggleGoogleCalendarSync: (Boolean) -> Unit = {},
    onRefreshGoogleCalendar: () -> Unit = {},
    onWallpaperChangerClick: () -> Unit = {},
    onBuiltInWidgetTap: ((WidgetType) -> Unit)? = null,
    onDismissExternalWidgetOverlay: () -> Unit,
    onDismissWidgetActionMenu: () -> Unit = {},
    onEditQuickNote: () -> Unit,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onSoundClick: () -> Unit,
    onEmptyHomeLongPress: () -> Unit,
    onOpenDrawer: (Boolean) -> Unit,
    onSwipeDown: () -> Unit,
    onDoubleTapHome: () -> Unit = {},
    onVoiceSearch: () -> Unit,
    onLensSearch: () -> Unit,
    onCircleToSearch: () -> Unit = {},
    onTranslateScreen: () -> Unit = {},
    onOpenLawnchairSettings: () -> Unit,
    createAccountPickerIntent: () -> Intent,
    onGoogleAccountPicked: (String) -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onUpdateGoogleAccountPhoto: (String?) -> Unit = {},
    onSyncGoogleAccountPhoto: () -> Unit = {},
    onEnsureFeedLoaded: () -> Unit,
    onRefreshFeed: () -> Unit,
    onToggleTopic: (FeedTopic) -> Unit,
    onAddCustomTopic: (String) -> Unit = {},
    onToggleCustomTopic: (String) -> Unit = {},
    onRemoveCustomTopic: (String) -> Unit = {},
    onToggleSaveArticle: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    drawerDragStartRequest: DrawerDragStartRequest? = null,
    drawerDragMoveUpdate: DrawerDragMoveUpdate? = null,
    drawerDragEndRequest: DrawerDragEndRequest? = null,
    dragCancelSignal: Int = 0,
    onAddDrawerAppAtHomeCell: (AppInfo, Int, Int, Map<String, Int>) -> Unit = { _, _, _, _ -> },
    onPinDrawerAppToDockAt: (AppInfo, Int) -> Unit = { _, _ -> },
    onMoveFolderAppToHomeCell: (String, AppInfo, Int, Int, Map<String, Int>) -> Unit = { _, _, _, _, _ -> },
    onMoveFolderAppToDockAt: (String, AppInfo, Int) -> Unit = { _, _, _ -> },
    onRemoveFolderApp: (String, AppInfo) -> Unit = { _, _ -> },
    onRemoveDockApp: (Int) -> Unit = {},
    onDrawerDragFinished: () -> Unit = {},
    onDrawerDragCancelled: () -> Unit = {},
    onCurrentHomePageChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val fixel = state.fixelSettings
    val animSpeed = normalizeAnimationSpeed(fixel.animationScale)
    val haptics = rememberFixelHaptics(fixel.hapticFeedback)
    val density = LocalDensity.current
    val hasGoogleFeed = fixel.discoverEnabled
    val feedOffset = if (hasGoogleFeed) 1 else 0

    LaunchedEffect(fixel.hapticFeedback) {
        widgetHostManager.hapticsEnabled = fixel.hapticFeedback
    }

    var activeDrag by remember { mutableStateOf<ActiveHomeDrag?>(null) }
    val dragPointerWindowPosState = remember { mutableStateOf<Offset?>(null) }
    var activeReflow by remember { mutableStateOf<ActiveReflowState?>(null) }
    var pendingCommitReflow by remember { mutableStateOf<ActiveReflowState?>(null) }
    var pendingDropSnap by remember { mutableStateOf<PendingDropSnap?>(null) }
    var nextDropSnapId by remember { mutableLongStateOf(1L) }
    var pendingRemovedItemId by remember { mutableStateOf<String?>(null) }
    var lockedToastShownInDrag by remember { mutableStateOf(false) }
    var showMinimizeGestureMenu by remember { mutableStateOf(false) }
    val edgeSwitchController = remember { EdgePageSwitchController(dwellDurationMs = 600L, cooldownDurationMs = 680L) }

    LaunchedEffect(state.homeItems) {
        pendingCommitReflow = null
        pendingRemovedItemId = null
    }
    LaunchedEffect(pendingCommitReflow) {
        if (pendingCommitReflow != null) {
            delay(450L)
            pendingCommitReflow = null
        }
    }
    LaunchedEffect(pendingDropSnap?.snapId) {
        if (pendingDropSnap != null) {
            delay(450L)
            pendingDropSnap = null
        }
    }
    LaunchedEffect(pendingRemovedItemId) {
        if (pendingRemovedItemId != null) {
            delay(350L)
            pendingRemovedItemId = null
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

    LaunchedEffect(state.returnToMainHomeSignal) {
        if (state.returnToMainHomeSignal > 0L) {
            showMinimizeGestureMenu = false
            activeDrag = null
            dragPointerWindowPosState.value = null
            activeReflow = null
            val targetHomeIndex = initialHomePagerIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
            if (pagerState.currentPage != targetHomeIndex || pagerState.currentPageOffsetFraction != 0f) {
                pagerState.scrollToPage(targetHomeIndex)
            }
        }
    }

    var lastHandledScrollSeq by remember { mutableLongStateOf(0L) }
    LaunchedEffect(state.scrollToHomePageRequest, pageCount) {
        val req = state.scrollToHomePageRequest ?: return@LaunchedEffect
        if (req.first == lastHandledScrollSeq) return@LaunchedEffect
        val targetIndex = feedOffset + req.second.coerceAtLeast(0)
        if (targetIndex < pageCount) {
            lastHandledScrollSeq = req.first
            val clampedTarget = targetIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
            if (pagerState.currentPage != clampedTarget || pagerState.currentPageOffsetFraction != 0f) {
                pagerState.animateScrollToPage(clampedTarget)
            }
        }
    }

    val isOnFeedPage by remember(hasGoogleFeed) {
        derivedStateOf { hasGoogleFeed && pagerState.currentPage == 0 }
    }
    val targetHomePage by remember(feedOffset) {
        derivedStateOf { (pagerState.targetPage - feedOffset).coerceAtLeast(0) }
    }
    val isTargetOnFeed by remember(hasGoogleFeed) {
        derivedStateOf { hasGoogleFeed && pagerState.targetPage == 0 }
    }
    val isPageTransitionClear by remember {
        derivedStateOf {
            WorkspaceDropEvaluator.isPagerSettledForDrop(
                isScrollInProgress = pagerState.isScrollInProgress,
                currentPage = pagerState.currentPage,
                targetPage = pagerState.targetPage,
                currentPageOffsetFraction = pagerState.currentPageOffsetFraction
            )
        }
    }
    val currentHomePage by remember(feedOffset) {
        derivedStateOf { (pagerState.currentPage - feedOffset).coerceAtLeast(0) }
    }
    LaunchedEffect(targetHomePage, isTargetOnFeed) {
        if (!isTargetOnFeed) {
            onCurrentHomePageChanged(targetHomePage)
        }
    }
    fun computeFeedRevealFraction(): Float {
        if (!hasGoogleFeed) return 0f
        return when (pagerState.currentPage) {
            0 -> (1f - pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
            1 -> (-pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
            else -> 0f
        }
    }
    val showDockContainer by remember(hasGoogleFeed) {
        derivedStateOf {
            !hasGoogleFeed ||
                pagerState.currentPage > 0 ||
                pagerState.currentPageOffsetFraction > 0.005f
        }
    }
    val canShowBottomSwipeUpTrigger by remember(hasGoogleFeed) {
        derivedStateOf {
            !hasGoogleFeed || (
                pagerState.currentPage > 0 &&
                    (pagerState.currentPage > 1 || pagerState.currentPageOffsetFraction > -0.25f)
                )
        }
    }
    val iconSize = fixel.homeIconSizeDp.dp
    val iconVisualStyle = remember(
        fixel.activeIconPackId,
        fixel.iconShape,
        fixel.monochromeThemedIcons,
        fixel.adaptiveIcons,
        fixel.dynamicColors,
        fixel.textScale,
        state.settings.twoLineLabels
    ) {
        fixel.toHomeIconVisualStyle(
            labelTextScale = fixel.textScale,
            twoLineLabels = state.settings.twoLineLabels
        )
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
    val latestOnMoveFolderAppToHomeCell by rememberUpdatedState(onMoveFolderAppToHomeCell)
    val latestOnMoveFolderAppToDockAt by rememberUpdatedState(onMoveFolderAppToDockAt)
    val latestOnRemoveFolderApp by rememberUpdatedState(onRemoveFolderApp)
    val latestOnDrawerDragFinished by rememberUpdatedState(onDrawerDragFinished)
    val latestOnDrawerDragCancelled by rememberUpdatedState(onDrawerDragCancelled)
    val latestOnToggleExternalOverlay by rememberUpdatedState(onToggleExternalWidgetOverlay)
    val latestOnDismissExternalOverlay by rememberUpdatedState(onDismissExternalWidgetOverlay)
    val latestOnShowMessage by rememberUpdatedState(onShowMessage)

    fun viewportNormalizedGridRect(homePage: Int): DragRect? {
        val pageMeasured = gridWindowRects[homePage]
        val horizontalPadPx = with(density) { fixel.horizontalPaddingDp.dp.toPx() }
        val rootLeft = rootWindowTopLeft.x
        val rootRight = rootLeft + rootSizePx.width.toFloat()
        if (pageMeasured != null && pageMeasured.width > 0f && pageMeasured.height > 0f) {
            val isWithinViewport = rootSizePx.width <= 0 ||
                (pageMeasured.left >= rootLeft - 4f && pageMeasured.right <= rootRight + 4f)
            return if (isWithinViewport) {
                DragRect(
                    left = pageMeasured.left,
                    top = pageMeasured.top,
                    right = pageMeasured.right,
                    bottom = pageMeasured.bottom
                )
            } else {
                val normalizedLeft = rootLeft + horizontalPadPx
                val normalizedRight = (rootRight - horizontalPadPx).coerceAtLeast(normalizedLeft + 1f)
                DragRect(
                    left = normalizedLeft,
                    top = pageMeasured.top,
                    right = normalizedRight,
                    bottom = pageMeasured.bottom
                )
            }
        }
        val anyRect = gridWindowRects[0] ?: gridWindowRects.values.firstOrNull() ?: return null
        if (rootSizePx.width <= 0) {
            return DragRect(anyRect.left, anyRect.top, anyRect.right, anyRect.bottom)
        }
        val normalizedLeft = rootLeft + horizontalPadPx
        val normalizedRight = (rootRight - horizontalPadPx).coerceAtLeast(normalizedLeft + 1f)
        return DragRect(
            left = normalizedLeft,
            top = anyRect.top,
            right = normalizedRight,
            bottom = anyRect.bottom
        )
    }

    fun evaluateDropTarget(
        windowPos: Offset,
        source: DragSource,
        targetHomePage: Int,
        onFeedPage: Boolean,
        allowGridDrop: Boolean = latestIsPageTransitionClear
    ): GridDropEvaluation {
        val currentState = latestState
        val cols = currentState.fixelSettings.gridColumns.coerceAtLeast(1)
        val rows = currentState.fixelSettings.gridRows.coerceAtLeast(1)
        val gridRect = viewportNormalizedGridRect(targetHomePage)
        val minRemoveBottom = rootWindowTopLeft.y + with(density) { 56.dp.toPx() }
        val defaultRemoveBottom = rootWindowTopLeft.y + with(density) { 88.dp.toPx() }
        val removeZoneBottomY = if (rootSizePx.height > 0) {
            if (gridRect != null) {
                minOf(defaultRemoveBottom, maxOf(minRemoveBottom, gridRect.top - with(density) { 2.dp.toPx() }))
            } else {
                defaultRemoveBottom
            }
        } else {
            null
        }
        val dockDragRect = dockWindowRect?.let {
            DragRect(it.left, it.top, it.right, it.bottom)
        }
        val itemKind = when (source) {
            is DragSource.DockAppDrag,
            is DragSource.DrawerAppDrag -> DragItemKind.APP
            is DragSource.HomeItemDrag -> when (source.item) {
                is HomeAppItem -> DragItemKind.APP
                is HomeFolderItem -> DragItemKind.FOLDER
                is HomeWidgetItem,
                is HomeExternalWidgetItem -> DragItemKind.WIDGET
            }
        }
        val draggedId = (source as? DragSource.HomeItemDrag)?.item?.id
        return WorkspaceDropEvaluator.evaluateDropTarget(
            pointerX = windowPos.x,
            pointerY = windowPos.y,
            kind = itemKind,
            spanCols = source.spanCols,
            spanRows = source.spanRows,
            draggedItemId = draggedId,
            targetHomePage = targetHomePage,
            onFeedPage = onFeedPage,
            allowGridDrop = allowGridDrop,
            cols = cols,
            rows = rows,
            pageItems = currentState.homeItems,
            removeZoneBottomY = removeZoneBottomY,
            dockRect = dockDragRect,
            dockEnabled = currentState.fixelSettings.dockEnabled,
            dockCols = currentState.fixelSettings.dockIconCount.coerceIn(3, 7),
            dockSlopPx = with(density) { 10.dp.toPx() },
            gridRect = gridRect,
            gridSlopPx = with(density) { 8.dp.toPx() }
        )
    }

    fun startDrag(source: DragSource, windowPos: Offset, previewWidthPx: Float, previewHeightPx: Float) {
        val isFolderHandOff = source is DragSource.DrawerAppDrag && source.sourceFolderId != null
        if (latestState.openFolderId != null && !isFolderHandOff) {
            if (source is DragSource.DrawerAppDrag) {
                latestOnDrawerDragCancelled()
            }
            return
        }
        if (latestState.settings.lockHomeLayout || latestState.fixelSettings.lockHomeScreen) {
            if (!lockedToastShownInDrag) {
                lockedToastShownInDrag = true
                latestOnShowMessage("Home layout is locked in Fixel Settings")
            }
            if (source is DragSource.DrawerAppDrag) {
                latestOnDrawerDragCancelled()
            }
            return
        }
        showMinimizeGestureMenu = false
        lockedToastShownInDrag = false
        activeReflow = null
        pendingDropSnap = null
        pendingRemovedItemId = null
        edgeSwitchController.reset()
        dragPointerWindowPosState.value = windowPos
        latestOnDismissExternalOverlay()
        onCancelMovingItem()
        if (source is DragSource.DrawerAppDrag) {
            haptics.trigger(FixelHapticEvent.ENTER_DRAG_OR_EDIT_MODE)
        }
        val hit = evaluateDropTarget(
            windowPos = windowPos,
            source = source,
            targetHomePage = latestTargetHomePage,
            onFeedPage = latestTargetOnFeed,
            allowGridDrop = latestIsPageTransitionClear
        )
        activeDrag = ActiveHomeDrag(
            source = source,
            previewWidthPx = previewWidthPx,
            previewHeightPx = previewHeightPx,
            hoveredHomePage = hit.hoveredHomePage,
            hoveredCellIndex = hit.hoveredCellIndex,
            hoveredDockSlot = hit.hoveredDockSlot,
            isFolderMergeTarget = hit.isFolderMergeTarget,
            preferredShiftDirection = hit.preferredShiftDirection,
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
        // Update floating preview offset directly without recomposing workspace pages
        dragPointerWindowPosState.value = windowPos
        val hit = evaluateDropTarget(
            windowPos = windowPos,
            source = current.source,
            targetHomePage = latestTargetHomePage,
            onFeedPage = latestTargetOnFeed,
            allowGridDrop = latestIsPageTransitionClear
        )
        if (hit.isFolderMergeTarget ||
            hit.isRemoveTarget ||
            hit.hoveredDockSlot != null ||
            activeReflow?.let { it.page != hit.hoveredHomePage || it.targetCell != hit.hoveredCellIndex } == true
        ) {
            activeReflow = null
        }
        if (current.hoveredHomePage != hit.hoveredHomePage ||
            current.hoveredCellIndex != hit.hoveredCellIndex ||
            current.hoveredDockSlot != hit.hoveredDockSlot ||
            current.isFolderMergeTarget != hit.isFolderMergeTarget ||
            current.preferredShiftDirection != hit.preferredShiftDirection ||
            current.isRemoveTarget != hit.isRemoveTarget ||
            current.canDrop != hit.canDrop
        ) {
            activeDrag = current.copy(
                hoveredHomePage = hit.hoveredHomePage,
                hoveredCellIndex = hit.hoveredCellIndex,
                hoveredDockSlot = hit.hoveredDockSlot,
                isFolderMergeTarget = hit.isFolderMergeTarget,
                preferredShiftDirection = hit.preferredShiftDirection,
                isRemoveTarget = hit.isRemoveTarget,
                canDrop = hit.canDrop
            )
        }
    }

    fun finishDrag(didDrag: Boolean, windowPos: Offset) {
        lockedToastShownInDrag = false
        dragPointerWindowPosState.value = null
        edgeSwitchController.reset()
        val current = activeDrag
        if (!didDrag || current == null) {
            activeDrag = null
            activeReflow = null
            if (current?.source is DragSource.DrawerAppDrag) {
                latestOnDrawerDragCancelled()
            }
            return
        }

        // Strict placement guard: never accept a grid drop while a page transition is in progress or on feed
        val dropHomePage = latestTargetHomePage
        val dropOnFeed = latestTargetOnFeed
        val gridAllowed = !dropOnFeed && latestIsPageTransitionClear
        val hit = evaluateDropTarget(
            windowPos = windowPos,
            source = current.source,
            targetHomePage = dropHomePage,
            onFeedPage = dropOnFeed,
            allowGridDrop = gridAllowed
        )
        if (!hit.canDrop) {
            if (!dropOnFeed && !gridAllowed) {
                latestOnShowMessage("Wait for page transition to finish")
            } else if (!dropOnFeed && hit.hoveredHomePage != null) {
                latestOnShowMessage("Not enough free space at that spot")
            }
            activeDrag = null
            activeReflow = null
            if (current.source is DragSource.DrawerAppDrag) {
                latestOnDrawerDragCancelled()
            }
            return
        }

        val matchingReflow = activeReflow?.takeIf {
            !hit.isRemoveTarget &&
                !hit.isFolderMergeTarget &&
                hit.hoveredDockSlot == null &&
                it.page == hit.hoveredHomePage &&
                it.targetCell == hit.hoveredCellIndex
        }
        val dragKind = when (current.source) {
            is DragSource.DrawerAppDrag -> DragItemKind.APP
            is DragSource.DockAppDrag -> DragItemKind.APP
            is DragSource.HomeItemDrag -> when (current.source.item) {
                is HomeFolderItem -> DragItemKind.FOLDER
                is HomeWidgetItem, is HomeExternalWidgetItem -> DragItemKind.WIDGET
                else -> DragItemKind.APP
            }
        }
        val immediateEdgeOverrides = if (
            matchingReflow == null &&
            !hit.isRemoveTarget &&
            !hit.isFolderMergeTarget &&
            hit.hoveredDockSlot == null &&
            hit.hoveredHomePage != null &&
            hit.hoveredCellIndex != null
        ) {
            val currentState = latestState
            val draggedItem = (current.source as? DragSource.HomeItemDrag)?.item
            val draggedOrigCell = if (draggedItem != null && draggedItem.page == hit.hoveredHomePage) {
                draggedItem.cellIndex
            } else {
                null
            }
            val pageItems = currentState.homeItems.filter { it.page == hit.hoveredHomePage }
            val cols = currentState.fixelSettings.gridColumns.coerceAtLeast(1)
            val rows = currentState.fixelSettings.gridRows.coerceAtLeast(1)
            val spanCols = current.source.spanCols.coerceAtLeast(1)
            val spanRows = current.source.spanRows.coerceAtLeast(1)
            val targetHitsWidget = if (dragKind != DragItemKind.WIDGET) {
                pageItems.any { item ->
                    item.id != draggedItem?.id && (item is HomeWidgetItem || item is HomeExternalWidgetItem) &&
                        run {
                            val sr = item.cellIndex / cols
                            val sc = item.cellIndex % cols
                            val scSpan = (item as? HomeWidgetItem)?.spanCols ?: (item as? HomeExternalWidgetItem)?.spanCols ?: 1
                            val srSpan = (item as? HomeWidgetItem)?.spanRows ?: (item as? HomeExternalWidgetItem)?.spanRows ?: 1
                            val tr = hit.hoveredCellIndex / cols
                            val tc = hit.hoveredCellIndex % cols
                            tr in sr until (sr + srSpan.coerceAtLeast(1)) &&
                                tc in sc until (sc + scSpan.coerceAtLeast(1))
                        }
                }
            } else {
                false
            }
            if (dragKind == DragItemKind.WIDGET || hit.preferredShiftDirection != 0 || targetHitsWidget) {
                computeWidgetAwareReflowOverrides(
                    pageItems = pageItems,
                    cols = cols,
                    rows = rows,
                    targetCell = hit.hoveredCellIndex,
                    targetSpanCols = spanCols,
                    targetSpanRows = spanRows,
                    draggedItemId = draggedItem?.id,
                    draggedOrigCellOnSamePage = draggedOrigCell,
                    anchorFolders = false,
                    preferredShiftDirection = hit.preferredShiftDirection
                ) ?: emptyMap()
            } else {
                emptyMap()
            }
        } else {
            emptyMap()
        }
        val dropOverrides = when {
            hit.isFolderMergeTarget -> emptyMap()
            matchingReflow != null -> matchingReflow.overrides
            else -> immediateEdgeOverrides
        }
        if (matchingReflow != null) {
            pendingCommitReflow = matchingReflow
        } else if (immediateEdgeOverrides.isNotEmpty() &&
            hit.hoveredHomePage != null &&
            hit.hoveredCellIndex != null
        ) {
            pendingCommitReflow = ActiveReflowState(
                page = hit.hoveredHomePage,
                targetCell = hit.hoveredCellIndex,
                overrides = immediateEdgeOverrides
            )
        }

        if (hit.hoveredHomePage != null && hit.hoveredHomePage >= latestState.totalHomePages) {
            pendingCreatedHomePage = hit.hoveredHomePage
        }
        if (hit.isRemoveTarget ||
            hit.isFolderMergeTarget ||
            (current.source is DragSource.HomeItemDrag && hit.hoveredDockSlot != null)
        ) {
            pendingDropSnap = null
            pendingRemovedItemId = (current.source as? DragSource.HomeItemDrag)?.item?.id
        } else if (hit.hoveredHomePage != null && hit.hoveredCellIndex != null) {
            pendingDropSnap = PendingDropSnap(
                snapId = nextDropSnapId++,
                page = hit.hoveredHomePage,
                cellIndex = hit.hoveredCellIndex,
                itemId = (current.source as? DragSource.HomeItemDrag)?.item?.id,
                dropWindowPos = dragPointerWindowPosState.value ?: windowPos,
                previewWidthPx = current.previewWidthPx,
                previewHeightPx = current.previewHeightPx
            )
        }
        activeDrag = null
        activeReflow = null

        if (hit.isRemoveTarget) {
            when (val src = current.source) {
                is DragSource.HomeItemDrag -> latestOnRemoveWidget(src.item.id)
                is DragSource.DockAppDrag -> latestOnRemoveDockApp(src.dockIndex)
                is DragSource.DrawerAppDrag -> {
                    val folderId = src.sourceFolderId
                    if (folderId != null) {
                        latestOnRemoveFolderApp(folderId, src.app)
                        latestOnDrawerDragFinished()
                    } else {
                        latestOnDrawerDragCancelled()
                    }
                }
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
                val folderId = src.sourceFolderId
                if (hit.hoveredDockSlot != null) {
                    if (folderId != null) {
                        latestOnMoveFolderAppToDockAt(folderId, src.app, hit.hoveredDockSlot)
                    } else {
                        latestOnPinDrawerAppToDockAt(src.app, hit.hoveredDockSlot)
                    }
                    latestOnDrawerDragFinished()
                } else if (hit.hoveredHomePage != null && hit.hoveredCellIndex != null) {
                    if (folderId != null) {
                        latestOnMoveFolderAppToHomeCell(folderId, src.app, hit.hoveredHomePage, hit.hoveredCellIndex, dropOverrides)
                    } else {
                        latestOnAddDrawerAppAtHomeCell(src.app, hit.hoveredHomePage, hit.hoveredCellIndex, dropOverrides)
                    }
                    latestOnDrawerDragFinished()
                } else {
                    latestOnDrawerDragCancelled()
                }
            }
        }
    }

    fun cancelDrag() {
        lockedToastShownInDrag = false
        dragPointerWindowPosState.value = null
        edgeSwitchController.reset()
        val wasDrawerDrag = activeDrag?.source is DragSource.DrawerAppDrag
        activeDrag = null
        activeReflow = null
        pendingDropSnap = null
        if (wasDrawerDrag) {
            latestOnDrawerDragCancelled()
        }
    }

    LaunchedEffect(dragCancelSignal) {
        if (dragCancelSignal > 0 && activeDrag != null) {
            cancelDrag()
        }
    }

    // Start cross-surface drag from App Drawer (switch to Page 1) or Folder (stay on current page)
    LaunchedEffect(drawerDragStartRequest?.requestId) {
        val req = drawerDragStartRequest ?: return@LaunchedEffect
        val targetHomeIdx = if (req.sourceFolderId != null) {
            latestTargetHomePage
        } else {
            val targetPagerIndex = feedOffset.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
            if (pagerState.currentPage != targetPagerIndex) {
                pagerState.scrollToPage(targetPagerIndex)
            }
            0
        }
        val gridRect = viewportNormalizedGridRect(targetHomeIdx)
        val cols = latestState.fixelSettings.gridColumns.coerceAtLeast(1)
        val rows = latestState.fixelSettings.gridRows.coerceAtLeast(1)
        val cellW = (gridRect?.width ?: with(density) { 76.dp.toPx() * cols }) / cols
        val cellH = (gridRect?.height ?: with(density) { 88.dp.toPx() * rows }) / rows
        startDrag(
            source = DragSource.DrawerAppDrag(app = req.app, sourceFolderId = req.sourceFolderId),
            windowPos = req.startWindowPos,
            previewWidthPx = cellW,
            previewHeightPx = cellH
        )
    }

    LaunchedEffect(drawerDragMoveUpdate) {
        val update = drawerDragMoveUpdate ?: return@LaunchedEffect
        if (activeDrag?.source is DragSource.DrawerAppDrag) {
            updateDrag(update.windowPos)
        }
    }

    LaunchedEffect(drawerDragEndRequest) {
        val endReq = drawerDragEndRequest ?: return@LaunchedEffect
        if (activeDrag?.source is DragSource.DrawerAppDrag) {
            if (endReq.commit) {
                finishDrag(didDrag = true, windowPos = endReq.windowPos)
            } else {
                cancelDrag()
            }
        }
    }

    var folderDwellTargetCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val folderDwellProgress = remember { Animatable(0f) }

    // Pixel-style 1-second dwell on top of another app icon / folder automatically groups them
    LaunchedEffect(
        activeDrag?.source,
        activeDrag?.hoveredHomePage,
        activeDrag?.hoveredCellIndex,
        activeDrag?.hoveredDockSlot,
        activeDrag?.isRemoveTarget,
        activeDrag?.isFolderMergeTarget
    ) {
        val drag = activeDrag
        val targetPage = drag?.hoveredHomePage
        val targetCell = drag?.hoveredCellIndex
        val dragKind = when (drag?.source) {
            is DragSource.DrawerAppDrag -> DragItemKind.APP
            is DragSource.DockAppDrag -> DragItemKind.APP
            is DragSource.HomeItemDrag -> when (drag.source.item) {
                is HomeFolderItem -> DragItemKind.FOLDER
                is HomeWidgetItem, is HomeExternalWidgetItem -> DragItemKind.WIDGET
                else -> DragItemKind.APP
            }
            null -> DragItemKind.APP
        }
        val canDwellGroup = drag != null && WorkspaceDropEvaluator.shouldStartFolderDwell(
            dragKind = dragKind,
            hoveredHomePage = targetPage,
            hoveredCellIndex = targetCell,
            hoveredDockSlot = drag.hoveredDockSlot,
            isRemoveTarget = drag.isRemoveTarget,
            isFolderMergeTarget = drag.isFolderMergeTarget
        )
        if (!canDwellGroup || targetPage == null || targetCell == null) {
            folderDwellTargetCell = null
            folderDwellProgress.snapTo(0f)
            return@LaunchedEffect
        }

        folderDwellTargetCell = targetPage to targetCell
        folderDwellProgress.snapTo(0f)
        folderDwellProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = WorkspaceDropEvaluator.FOLDER_GROUP_DWELL_MS.toInt(),
                easing = LinearEasing
            )
        )

        val stillDrag = activeDrag
        if (stillDrag != null &&
            stillDrag.hoveredHomePage == targetPage &&
            stillDrag.hoveredCellIndex == targetCell &&
            stillDrag.hoveredDockSlot == null &&
            !stillDrag.isRemoveTarget &&
            stillDrag.isFolderMergeTarget
        ) {
            haptics.trigger(FixelHapticEvent.ENTER_DRAG_OR_EDIT_MODE)
            pendingDropSnap = null
            pendingRemovedItemId = (stillDrag.source as? DragSource.HomeItemDrag)?.item?.id
            dragPointerWindowPosState.value = null
            edgeSwitchController.reset()
            activeDrag = null
            activeReflow = null
            folderDwellTargetCell = null
            folderDwellProgress.snapTo(0f)
            when (val src = stillDrag.source) {
                is DragSource.HomeItemDrag -> {
                    latestOnMoveItemToCell(src.item.id, targetPage, targetCell, emptyMap())
                }
                is DragSource.DockAppDrag -> {
                    latestOnMoveDockAppToHome(src.dockIndex, targetPage, targetCell, emptyMap())
                }
                is DragSource.DrawerAppDrag -> {
                    latestOnAddDrawerAppAtHomeCell(src.app, targetPage, targetCell, emptyMap())
                    latestOnDrawerDragFinished()
                }
            }
        }
    }

    // Pixel-style dwell reflow: shifts neighbors only when NOT merging into a folder
    LaunchedEffect(
        activeDrag?.hoveredHomePage,
        activeDrag?.hoveredCellIndex,
        activeDrag?.hoveredDockSlot,
        activeDrag?.isRemoveTarget,
        activeDrag?.isFolderMergeTarget,
        activeDrag?.preferredShiftDirection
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

        val dragKind = when (drag.source) {
            is DragSource.DrawerAppDrag -> DragItemKind.APP
            is DragSource.DockAppDrag -> DragItemKind.APP
            is DragSource.HomeItemDrag -> when (drag.source.item) {
                is HomeFolderItem -> DragItemKind.FOLDER
                is HomeWidgetItem, is HomeExternalWidgetItem -> DragItemKind.WIDGET
                else -> DragItemKind.APP
            }
        }
        if (!WorkspaceDropEvaluator.shouldAllowWorkspaceReflow(dragKind, drag.isFolderMergeTarget)) {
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

        val computed = computeWidgetAwareReflowOverrides(
            pageItems = pageItems,
            cols = cols,
            rows = rows,
            targetCell = targetCell,
            targetSpanCols = drag.source.spanCols.coerceAtLeast(1),
            targetSpanRows = drag.source.spanRows.coerceAtLeast(1),
            draggedItemId = draggedItem?.id,
            draggedOrigCellOnSamePage = draggedOrigCell,
            anchorFolders = false,
            preferredShiftDirection = drag.preferredShiftDirection
        )
        if (computed.isNullOrEmpty()) {
            activeReflow = null
            return@LaunchedEffect
        }

        val movesWidget = computed.keys.any { id ->
            pageItems.any { it.id == id && (it is HomeWidgetItem || it is HomeExternalWidgetItem) }
        }
        val dwellMs = if (
            draggedItem is HomeFolderItem ||
            dragKind == DragItemKind.WIDGET ||
            drag.preferredShiftDirection != 0 ||
            movesWidget
        ) {
            180L
        } else {
            420L
        }
        delay(dwellMs)

        val stillDrag = activeDrag
        if (stillDrag != null &&
            stillDrag.hoveredHomePage == targetPage &&
            stillDrag.hoveredCellIndex == targetCell &&
            !stillDrag.isRemoveTarget &&
            stillDrag.hoveredDockSlot == null &&
            !stillDrag.isFolderMergeTarget
        ) {
            activeReflow = ActiveReflowState(
                page = targetPage,
                targetCell = targetCell,
                overrides = computed
            )
        }
    }

    // Re-evaluate hover cell when page settles or switches mid-drag
    LaunchedEffect(targetHomePage, isTargetOnFeed, isPageTransitionClear, activeDrag != null) {
        val current = activeDrag ?: return@LaunchedEffect
        val pointerPos = dragPointerWindowPosState.value ?: return@LaunchedEffect
        val hit = evaluateDropTarget(
            windowPos = pointerPos,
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
            preferredShiftDirection = hit.preferredShiftDirection,
            isRemoveTarget = hit.isRemoveTarget,
            canDrop = hit.canDrop
        )
    }

    // Controlled edge-hover page switching with dwell & true post-settle cooldown
    val latestActiveDrag by rememberUpdatedState(activeDrag)
    val latestPageCount by rememberUpdatedState(pageCount)
    val latestRootTopLeft by rememberUpdatedState(rootWindowTopLeft)
    val latestRootWidth by rememberUpdatedState(rootSizePx.width)
    val latestRootHeight by rememberUpdatedState(rootSizePx.height)
    var dragEdgeFlipDirection by remember { mutableIntStateOf(0) }
    var resizingPageIds by remember { mutableStateOf(emptySet<Int>()) }
    val isWidgetResizing = resizingPageIds.isNotEmpty()
    val latestIsOnFeedPage by rememberUpdatedState(isOnFeedPage)
    val latestOpenFolderId by rememberUpdatedState(state.openFolderId)
    val latestIsWidgetResizing by rememberUpdatedState(isWidgetResizing)
    val latestSelectedOverlayId by rememberUpdatedState(state.selectedExternalWidgetOverlayId)
    val latestWidgetMenuId by rememberUpdatedState(state.widgetActionMenuId)

    LaunchedEffect(activeDrag != null) {
        if (activeDrag == null) {
            dragEdgeFlipDirection = 0
            edgeSwitchController.reset()
            return@LaunchedEffect
        }
        val edgeZoneWidthPx = with(density) { 38.dp.toPx() }
        while (latestActiveDrag != null) {
            val pointerPos = dragPointerWindowPosState.value
            val width = latestRootWidth
            if (pointerPos != null && width > 0) {
                val activeGrid = viewportNormalizedGridRect(latestTargetHomePage)
                val workspaceTop = activeGrid?.top ?: (latestRootTopLeft.y + with(density) { 96.dp.toPx() })
                val workspaceBottom = activeGrid?.bottom ?: (latestRootTopLeft.y + latestRootHeight - with(density) { 120.dp.toPx() })
                val decision = edgeSwitchController.step(
                    pointerX = pointerPos.x,
                    pointerY = pointerPos.y,
                    rootLeft = latestRootTopLeft.x,
                    rootWidth = width.toFloat(),
                    workspaceTop = workspaceTop,
                    workspaceBottom = workspaceBottom,
                    edgeZoneWidthPx = edgeZoneWidthPx,
                    currentPagerPage = pagerState.currentPage,
                    minHomePagerIndex = feedOffset,
                    pageCount = latestPageCount,
                    isPagerScrollInProgress = pagerState.isScrollInProgress,
                    nowMs = SystemClock.uptimeMillis()
                )
                dragEdgeFlipDirection = decision.edgeDirection
                val targetPage = decision.targetPagerIndex
                if (targetPage != null) {
                    launch { pagerState.animateScrollToPage(targetPage) }
                }
            } else {
                dragEdgeFlipDirection = 0
                edgeSwitchController.reset()
            }
            delay(24L)
        }
        dragEdgeFlipDirection = 0
        edgeSwitchController.reset()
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
                val spanCols = item.spanCols.coerceAtLeast(1)
                val spanRows = item.spanRows.coerceAtLeast(1)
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
                val activeId = (activeDrag?.source as? DragSource.HomeItemDrag)?.item?.let {
                    (it as? HomeExternalWidgetItem)?.appWidgetId
                }
                // Only cancel if this widget owns the drag and pager isn't actively animating across pages
                if (activeId == appWidgetId && !pagerState.isScrollInProgress) {
                    cancelDrag()
                }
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
                        if (activeDrag == null || latestState.openFolderId != null) continue
                        val pressed = event.changes.firstOrNull { it.pressed }
                        if (pressed != null) {
                            val winPos = rootWindowTopLeft + pressed.position
                            val lastPos = dragPointerWindowPosState.value
                            val dx = winPos.x - (lastPos?.x ?: winPos.x)
                            val dy = winPos.y - (lastPos?.y ?: winPos.y)
                            if (lastPos == null || dx * dx + dy * dy > 1f) {
                                updateDrag(winPos)
                            }
                        } else {
                            val releasePos = event.changes.firstOrNull()?.let { rootWindowTopLeft + it.position }
                                ?: dragPointerWindowPosState.value
                                ?: Offset.Zero
                            finishDrag(didDrag = true, windowPos = releasePos)
                        }
                    }
                }
            }
            .testTag("pixel_home_screen")
    ) {
        // Wallpaper Background with subtle parallax and drawer/folder zoom-out
        WallpaperBackdrop(
            customWallpaperUri = state.settings.customWallpaperUri,
            presetDrawableRes = state.activeWallpaper.drawableRes,
            parallaxFractionProvider = {
                if (pageCount > 1) {
                    ((pagerState.currentPage + pagerState.currentPageOffsetFraction) / (pageCount - 1).toFloat())
                        .coerceIn(0f, 1f)
                } else {
                    0.5f
                }
            },
            isZoomedOut = state.isDrawerOpen || state.openFolderId != null,
            wallpaperZoomEnabled = fixel.wallpaperZoomEnabled,
            animSpeed = animSpeed
        )

        if (fixel.wallpaperDarkenEnabled && fixel.wallpaperDarkTransparency > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = fixel.wallpaperDarkTransparency.coerceIn(0f, 0.90f)))
                    .testTag("home_wallpaper_darken_scrim")
            )
        }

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

        val layoutDirection = LocalLayoutDirection.current
        val systemGestureInsets = WindowInsets.systemGestures
        val navBarInsets = WindowInsets.navigationBars
        val statusBarInsets = WindowInsets.statusBars
        val leftGestureMarginPx = maxOf(
            systemGestureInsets.getLeft(density, layoutDirection),
            with(density) { 20.dp.roundToPx() }
        ).toFloat()
        val rightGestureMarginPx = maxOf(
            systemGestureInsets.getRight(density, layoutDirection),
            with(density) { 20.dp.roundToPx() }
        ).toFloat()
        val topGestureMarginPx = maxOf(
            systemGestureInsets.getTop(density),
            statusBarInsets.getTop(density)
        ).toFloat()
        val bottomGestureMarginPx = maxOf(
            systemGestureInsets.getBottom(density),
            navBarInsets.getBottom(density),
            with(density) { 24.dp.roundToPx() }
        ).toFloat()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(
                    leftGestureMarginPx,
                    rightGestureMarginPx,
                    topGestureMarginPx,
                    bottomGestureMarginPx
                ) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (
                            latestActiveDrag != null ||
                            latestOpenFolderId != null ||
                            latestIsWidgetResizing
                        ) {
                            return@awaitEachGesture
                        }
                        val startPos = down.position
                        if (
                            startPos.x <= leftGestureMarginPx ||
                            startPos.x >= size.width - rightGestureMarginPx ||
                            startPos.y <= topGestureMarginPx ||
                            startPos.y >= size.height - bottomGestureMarginPx
                        ) {
                            // Leave system edge & bottom navigation bar touches untouched for HyperOS/Android gestures
                            return@awaitEachGesture
                        }
                        var fired = false
                        val touchSlop = viewConfiguration.touchSlop
                        val swipeUpThresholdPx = maxOf(touchSlop + 4f, with(density) { 14.dp.toPx() })
                        val swipeDownThresholdPx = maxOf(touchSlop + 12f, with(density) { 20.dp.toPx() })
                        while (!fired) {
                            val event = awaitPointerEvent()
                            if (
                                latestActiveDrag != null ||
                                latestOpenFolderId != null ||
                                latestIsWidgetResizing
                            ) {
                                break
                            }
                            if (event.changes.count { it.pressed } > 1) break
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val dx = change.position.x - startPos.x
                            val dy = change.position.y - startPos.y
                            if (abs(dy) > touchSlop && abs(dy) > abs(dx) * 1.05f) {
                                val hasWidgetOverlay = latestSelectedOverlayId != null ||
                                    latestWidgetMenuId != null
                                if (
                                    dy < -swipeUpThresholdPx &&
                                    !latestIsOnFeedPage &&
                                    (!change.isConsumed || !hasWidgetOverlay)
                                ) {
                                    fired = true
                                    change.consume()
                                    haptics.trigger(FixelHapticEvent.SWIPE_OPEN_DRAWER)
                                    onOpenDrawer(false)
                                } else if (
                                    dy > swipeDownThresholdPx &&
                                    !latestIsOnFeedPage &&
                                    !hasWidgetOverlay &&
                                    !change.isConsumed
                                ) {
                                    fired = true
                                    change.consume()
                                    onSwipeDown()
                                }
                            }
                        }
                    }
                }
        ) {
            val measuredDockReserveDp = with(density) { dockBlockHeightPx.toDp() }
            val fallbackDockReserveDp = when {
                fixel.dockEnabled && fixel.searchBarPosition == SearchBarPosition.BOTTOM_DOCK -> 136.dp
                fixel.dockEnabled || fixel.searchBarPosition == SearchBarPosition.BOTTOM_DOCK -> 76.dp
                else -> 16.dp
            }
            val bottomDockReserveDp = if (dockBlockHeightPx > 0) measuredDockReserveDp else fallbackDockReserveDp

            // Main Horizontal Pager fills 100% edge-to-edge so Page 0 Google Feed covers dock & search bar smoothly
            val pagerSnapSpec: AnimationSpec<Float> = if (
                animSpeed <= 0.05f || fixel.homePageTransition == HomePageTransition.NONE
            ) {
                snap()
            } else {
                spring(
                    dampingRatio = 0.86f,
                    stiffness = scaledStiffness(460f, animSpeed)
                )
            }
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = (pageCount - 1).coerceIn(1, 2),
                flingBehavior = PagerDefaults.flingBehavior(
                    state = pagerState,
                    snapPositionalThreshold = 0.22f,
                    snapAnimationSpec = pagerSnapSpec
                ),
                userScrollEnabled = activeDrag == null &&
                    state.openFolderId == null &&
                    state.selectedExternalWidgetOverlayId == null &&
                    state.widgetActionMenuId == null,
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
            ) { pagerIndex ->
                val isFeedPage = hasGoogleFeed && pagerIndex == 0
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .graphicsLayer {
                            clip = true
                            val pageOffset = (pagerState.currentPage - pagerIndex) + pagerState.currentPageOffsetFraction
                            val absOffset = abs(pageOffset).coerceIn(0f, 1f)
                            when (fixel.homePageTransition) {
                                HomePageTransition.PIXEL_GLIDE -> {
                                    // Keep pages 100% full-width edge-to-edge with zero scale shrink or sibling overlap
                                    alpha = if (isFeedPage) 1f else 1f - absOffset * 0.08f
                                }
                                HomePageTransition.DEPTH_STACK -> {
                                    if (!isFeedPage && pageOffset < 0f) {
                                        val s = 1f - absOffset * 0.14f
                                        scaleX = s
                                        scaleY = s
                                        alpha = 1f - absOffset * 0.45f
                                    }
                                }
                                HomePageTransition.FADE -> {
                                    if (!isFeedPage) {
                                        translationX = pageOffset * size.width
                                        alpha = (1f - absOffset).coerceIn(0f, 1f)
                                    }
                                }
                                HomePageTransition.NONE -> {
                                    if (!isFeedPage) {
                                        translationX = pageOffset * size.width
                                        alpha = if (absOffset < 0.5f) 1f else 0f
                                    }
                                }
                            }
                        }
                ) {
                if (isFeedPage) {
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
                            onUpdateGoogleAccountPhoto = onUpdateGoogleAccountPhoto,
                            onSyncGoogleAccountPhoto = onSyncGoogleAccountPhoto,
                            onEnsureFeedLoaded = onEnsureFeedLoaded,
                            onRefreshFeed = onRefreshFeed,
                            onToggleTopic = onToggleTopic,
                            onAddCustomTopic = onAddCustomTopic,
                            onToggleCustomTopic = onToggleCustomTopic,
                            onRemoveCustomTopic = onRemoveCustomTopic,
                            onToggleSaveArticle = onToggleSaveArticle,
                            onOpenArticle = onOpenArticle,
                            onShowMessage = onShowMessage,
                            onSearchWeatherCities = onSearchWeatherCities,
                            onClearCitySearchResults = onClearCitySearchResults,
                            onSelectCustomWeatherLocation = onSelectCustomWeatherLocation,
                            onUseAutomaticWeatherLocation = onUseAutomaticWeatherLocation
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
                            .then(if (dockBlockHeightPx == 0) Modifier.navigationBarsPadding() else Modifier)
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
                                onDoubleClick = {
                                    if (activeDrag == null) {
                                        showMinimizeGestureMenu = false
                                        onDoubleTapHome()
                                    }
                                },
                                onLongClick = {
                                    if (activeDrag == null) {
                                        showMinimizeGestureMenu = false
                                        haptics.trigger(FixelHapticEvent.LONG_PRESS_EMPTY_HOME)
                                        onEmptyHomeLongPress()
                                    }
                                }
                            )
                    ) {
                        if (fixel.searchBarPosition == SearchBarPosition.TOP_HEADER) {
                            PixelDockSearchBar(
                                themedMode = fixel.monochromeThemedIcons,
                                onSearchTap = { onOpenDrawer(true) },
                                onVoiceTap = onVoiceSearch,
                                onLensTap = onLensSearch,
                                showVoiceButton = fixel.voiceSearchEnabled,
                                showLensButton = fixel.lensShortcutEnabled,
                                placeholderText = searchPlaceholder,
                                modifier = Modifier.padding(
                                    start = fixel.horizontalPaddingDp.dp,
                                    end = fixel.horizontalPaddingDp.dp,
                                    top = 4.dp,
                                    bottom = 6.dp
                                )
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
                                temperatureUnit = fixel.temperatureUnit,
                                currentTempF = state.weatherState.currentTempF ?: 68,
                                textScale = fixel.textScale,
                                onOpenSettings = onOpenLawnchairSettings,
                                modifier = Modifier.padding(
                                    horizontal = fixel.horizontalPaddingDp.dp,
                                    vertical = 4.dp
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        val pageReflowOverrides = when {
                            activeReflow?.page == homePage -> activeReflow!!.overrides
                            pendingCommitReflow?.page == homePage -> pendingCommitReflow!!.overrides
                            else -> emptyMap()
                        }
                        val isReflowActiveForHoveredCell = activeReflow != null &&
                            activeReflow!!.page == activeDrag?.hoveredHomePage &&
                            activeReflow!!.targetCell == activeDrag?.hoveredCellIndex

                        val pageFolderDwellProgress = if (
                            folderDwellTargetCell != null &&
                            folderDwellTargetCell?.first == homePage &&
                            folderDwellTargetCell?.second == activeDrag?.hoveredCellIndex
                        ) {
                            folderDwellProgress.value
                        } else {
                            0f
                        }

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
                            pendingDropSnap = pendingDropSnap,
                            pendingRemovedItemId = pendingRemovedItemId,
                            isReflowActiveOnHoveredCell = isReflowActiveForHoveredCell,
                            folderDwellProgress = pageFolderDwellProgress,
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
                                onAppClick(app)
                            },
                            onAppClickWithBounds = onAppClickWithBounds,
                            onAppLongClick = onAppLongClick,
                            onFolderClick = { folder, anchor ->
                                onFolderClick(folder, anchor)
                            },
                            onFolderLongClick = onFolderLongClick,
                            onRemoveWidget = onRemoveWidget,
                            onMoveWidget = onMoveWidget,
                            onReconfigureWidget = onReconfigureWidget,
                            onOpenClockOptions = onOpenClockOptions,
                            onRefreshWeather = onRefreshWeather,
                            onToggleClockTimer = onToggleClockTimer,
                            onResetClockTimer = onResetClockTimer,
                            onOpenCalendarApp = onOpenCalendarApp,
                            onAddCalendarEvent = onAddCalendarEvent,
                            onRemoveCalendarEvent = onRemoveCalendarEvent,
                            onToggleGoogleCalendarSync = onToggleGoogleCalendarSync,
                            onRefreshGoogleCalendar = onRefreshGoogleCalendar,
                            onWallpaperChangerClick = onWallpaperChangerClick,
                            onBuiltInWidgetTap = onBuiltInWidgetTap,
                            onDismissExternalWidgetOverlay = onDismissExternalWidgetOverlay,
                            onDismissWidgetActionMenu = onDismissWidgetActionMenu,
                            onEditQuickNote = onEditQuickNote,
                            onWifiClick = onWifiClick,
                            onBluetoothClick = onBluetoothClick,
                            onDisplayClick = onDisplayClick,
                            onSoundClick = onSoundClick,
                            onEmptyLongPress = onEmptyHomeLongPress,
                            onDoubleTapHome = onDoubleTapHome,
                            onActiveResizeChanged = { resizing ->
                                resizingPageIds = if (resizing) {
                                    resizingPageIds + homePage
                                } else {
                                    resizingPageIds - homePage
                                }
                            },
                            animSpeed = animSpeed,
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
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(90)),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(90)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
            ) {
                val isOverRemove = draggingNow?.isRemoveTarget == true
                Surface(
                    color = if (isOverRemove) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
                    },
                    shape = RoundedCornerShape(50),
                    tonalElevation = 4.dp,
                    shadowElevation = if (isOverRemove) 10.dp else 4.dp,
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
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove",
                            tint = if (isOverRemove) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (draggingNow?.source is DragSource.DrawerAppDrag &&
                                (draggingNow.source as DragSource.DrawerAppDrag).sourceFolderId == null
                            ) {
                                "Cancel"
                            } else {
                                "Remove"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isOverRemove) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Bottom Dock + Page Dots + Bottom Search Bar: smoothly slides away 1:1 with Page 0 Discover reveal
            if (showDockContainer) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .onSizeChanged { dockBlockHeightPx = it.height }
                        .graphicsLayer {
                            val reveal = computeFeedRevealFraction()
                            translationX = reveal * rootSizePx.width.toFloat()
                            alpha = (1f - reveal * 1.18f).coerceIn(0f, 1f)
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
                        val dockSlots = fixel.dockIconCount.coerceIn(3, 7)
                        val dockIconSize = computeDockIconSizeDp(
                            requestedHomeIconDp = fixel.dockIconSizeDp,
                            dockSlots = dockSlots
                        ).dp
                        val draggedDockIndex = (activeDrag?.source as? DragSource.DockAppDrag)?.dockIndex
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(fixel.dockSpacingDp.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = fixel.dockHorizontalPaddingDp.dp,
                                    vertical = fixel.dockVerticalPaddingDp.dp
                                )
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
                                        androidx.compose.runtime.key(
                                            idx,
                                            app.componentKey,
                                            fixel.activeIconPackId,
                                            fixel.perAppIconPackOverrides[app.packageName],
                                            fixel.iconShape,
                                            fixel.monochromeThemedIcons
                                        ) {
                                            AppIconItem(
                                                app = app,
                                                appIconCache = appIconCache,
                                                iconSize = dockIconSize,
                                                showLabel = fixel.showDockLabels,
                                                labelColor = Color.White,
                                                hasTextShadow = true,
                                                visualStyle = fixel.toHomeIconVisualStyle(
                                                    packageName = app.packageName,
                                                    labelTextScale = fixel.textScale,
                                                    twoLineLabels = state.settings.twoLineLabels
                                                ),
                                                onClick = {
                                                    onAppClick(app)
                                                },
                                                onClickWithBounds = onAppClickWithBounds?.let { handler ->
                                                    { bounds -> handler(app, bounds) }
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
                                                hapticsEnabled = fixel.hapticFeedback,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .alpha(if (isBeingDragged) 0f else 1f)
                                            )
                                        }
                                    } else {
                                        Spacer(
                                            modifier = Modifier.height(
                                                dockIconSize + if (fixel.showDockLabels) 26.dp else 10.dp
                                            )
                                        )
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
                            themedMode = fixel.monochromeThemedIcons,
                            onSearchTap = { onOpenDrawer(true) },
                            onVoiceTap = onVoiceSearch,
                            onLensTap = onLensSearch,
                            showVoiceButton = fixel.voiceSearchEnabled,
                            showLensButton = fixel.lensShortcutEnabled,
                            placeholderText = searchPlaceholder,
                            modifier = Modifier.padding(
                                start = fixel.horizontalPaddingDp.dp,
                                end = fixel.horizontalPaddingDp.dp,
                                top = 2.dp,
                                bottom = 8.dp
                            )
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

        // Positioned safely above system navigationBars inset so HyperOS/Android bottom gestures stay unobstructed
        if (canShowBottomSwipeUpTrigger && activeDrag == null && !fixel.hyperOsGestureNavAssist) {
            BottomEdgeSwipeUpTrigger(
                onSwipeUpFromBottom = {
                    showMinimizeGestureMenu = !showMinimizeGestureMenu
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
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

        // Floating Drag Preview Overlay (reads pointer pos inside offset lambda cleanly)
        val currentDrag = activeDrag
        if (currentDrag != null) {
            FloatingDragPreview(
                drag = currentDrag,
                pointerWindowPosProvider = { dragPointerWindowPosState.value ?: Offset.Zero },
                rootWindowTopLeft = rootWindowTopLeft,
                appIconCache = appIconCache,
                iconSize = iconSize,
                visualStyle = iconVisualStyle,
                showHomeLabels = state.fixelSettings.showHomeLabels,
                showFolderLabels = state.fixelSettings.showFolderLabels,
                formattedTime = state.formattedTime,
                formattedTimeWithSeconds = state.formattedTimeWithSeconds,
                formattedDate = state.formattedDate,
                batteryStatus = state.batteryStatus,
                weatherState = state.weatherState,
                calendarEvents = state.settings.calendarEvents,
                isGoogleCalendarSynced = state.settings.googleCalendarSyncEnabled,
                quickNoteText = state.settings.quickNoteText,
                clockShowWeather = state.settings.clockShowWeather,
                clockShowDate = state.settings.clockShowDate,
                clockShowSeconds = state.settings.clockShowSeconds,
                temperatureUnit = fixel.temperatureUnit,
                currentTempF = state.weatherState.currentTempF ?: 68,
                fixelSettings = fixel,
                preferDarkClockForeground = !state.activeWallpaper.isDark &&
                    state.settings.customWallpaperUri == null &&
                    state.settings.lastRotatedWallpaperUri == null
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
            .widthIn(max = 160.dp)
            .fillMaxWidth(0.42f)
            .height(20.dp)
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
    pointerWindowPosProvider: () -> Offset,
    rootWindowTopLeft: Offset,
    appIconCache: AppIconCache,
    iconSize: Dp,
    visualStyle: com.example.ui.components.IconVisualStyle,
    showHomeLabels: Boolean,
    showFolderLabels: Boolean = true,
    formattedTime: String,
    formattedTimeWithSeconds: String,
    formattedDate: String,
    batteryStatus: com.example.model.BatteryStatus,
    weatherState: com.example.model.WeatherForecastState = com.example.model.WeatherForecastState(),
    calendarEvents: List<com.example.model.CalendarEventItem> = emptyList(),
    isGoogleCalendarSynced: Boolean = false,
    quickNoteText: String,
    clockShowWeather: Boolean,
    clockShowDate: Boolean,
    clockShowSeconds: Boolean,
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    currentTempF: Int = 68,
    fixelSettings: FixelSettingsState = FixelSettingsState(),
    preferDarkClockForeground: Boolean = true
) {
    val density = LocalDensity.current
    val widthDp = with(density) { drag.previewWidthPx.toDp() }.coerceAtLeast(64.dp)
    val heightDp = with(density) { drag.previewHeightPx.toDp() }.coerceAtLeast(64.dp)

    Box(
        modifier = Modifier
            .offset {
                val pointerWindowPos = pointerWindowPosProvider()
                val localOffset = pointerWindowPos - rootWindowTopLeft -
                    Offset(drag.previewWidthPx / 2f, drag.previewHeightPx / 2f)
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
        contentAlignment = Alignment.Center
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
                            showLabel = showHomeLabels && showFolderLabels,
                            labelColor = Color.White,
                            visualStyle = visualStyle,
                            onClick = {},
                            onLongClick = {}
                        )
                    }
                    is HomeWidgetItem -> {
                        val itemStyle = fixelSettings.styleForWidget(item.widgetType)
                        HomeWidgetCard(
                            widget = item,
                            formattedTime = formattedTime,
                            formattedTimeWithSeconds = formattedTimeWithSeconds,
                            formattedDate = formattedDate,
                            batteryStatus = batteryStatus,
                            weatherState = weatherState,
                            calendarEvents = calendarEvents,
                            isGoogleCalendarSynced = isGoogleCalendarSynced,
                            quickNoteText = quickNoteText,
                            clockShowWeather = clockShowWeather,
                            clockShowDate = clockShowDate,
                            clockShowSeconds = clockShowSeconds,
                            clockPreset = SemifinalistClockPreset.fromRaw(fixelSettings.clockPreset),
                            clockFontFamily = fixelSettings.clockFontFamily,
                            clockSizeScale = fixelSettings.clockSizeScale,
                            clockSubheaderSizeScale = fixelSettings.clockSubheaderSizeScale,
                            clockHeaderColor = fixelSettings.clockHeaderColor,
                            clockSubheaderColor = fixelSettings.clockSubheaderColor,
                            clockUse24Hour = fixelSettings.clockUse24Hour,
                            clockShowClock = fixelSettings.clockShowClock,
                            clockShowStatusDot = fixelSettings.clockShowStatusDot,
                            clockShowSlimBar = fixelSettings.clockShowSlimBar,
                            clockShowTimer = fixelSettings.clockShowTimer,
                            clockTimerDurationSec = fixelSettings.clockTimerDurationSec,
                            clockTimerEndEpochMs = fixelSettings.clockTimerEndEpochMs,
                            clockTimerPausedRemainingSec = fixelSettings.clockTimerPausedRemainingSec,
                            preferDarkForegroundOnTransparent = preferDarkClockForeground,
                            calendarDatesOnly = fixelSettings.calendarDatesOnly,
                            temperatureUnit = temperatureUnit,
                            currentTempF = currentTempF,
                            onEditNoteClick = {},
                            onWifiClick = {},
                            onBluetoothClick = {},
                            onDisplayClick = {},
                            onSoundClick = {},
                            onRemoveWidget = {},
                            backgroundOpacity = itemStyle.backgroundOpacity,
                            accentColor = itemStyle.accentColor,
                            iconSize = iconSize,
                            iconShape = visualStyle.iconShape,
                            showWallpaperIconLabel = showHomeLabels,
                            labelTextScale = visualStyle.labelTextScale,
                            twoLineLabels = visualStyle.twoLineLabels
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
    presetDrawableRes: Int,
    parallaxFractionProvider: () -> Float,
    isZoomedOut: Boolean,
    wallpaperZoomEnabled: Boolean,
    animSpeed: Float
) {
    val context = LocalContext.current
    val data: Any = remember(customWallpaperUri, presetDrawableRes) {
        if (!customWallpaperUri.isNullOrBlank()) Uri.parse(customWallpaperUri) else presetDrawableRes
    }
    val request = remember(data, context) {
        ImageRequest.Builder(context)
            .data(data)
            .size(1440, 2560)
            .crossfade(160)
            .build()
    }
    val restingScale = if (wallpaperZoomEnabled) 1.07f else 1.03f
    val targetScale = if (isZoomedOut && wallpaperZoomEnabled) 1.01f else restingScale
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (animSpeed <= 0.05f) {
            snap()
        } else {
            tween(durationMillis = scaledDurationMillis(240, animSpeed))
        },
        label = "wallpaperZoomScale"
    )
    AsyncImage(
        model = request,
        contentDescription = "Home wallpaper",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val tx = (0.5f - parallaxFractionProvider()) * size.width * (scale - 1f) * 0.45f
                scaleX = scale
                scaleY = scale
                translationX = tx
            }
    )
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
    pendingDropSnap: PendingDropSnap? = null,
    pendingRemovedItemId: String? = null,
    isReflowActiveOnHoveredCell: Boolean = false,
    folderDwellProgress: Float = 0f,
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
    onAppClickWithBounds: ((AppInfo, android.graphics.Rect?) -> Unit)? = null,
    onAppLongClick: (ContextMenuTarget) -> Unit,
    onFolderClick: (HomeFolderItem, com.example.ui.components.FolderAnchorBounds?) -> Unit,
    onFolderLongClick: (HomeFolderItem) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (String) -> Unit,
    onReconfigureWidget: (HomeExternalWidgetItem) -> Unit,
    onOpenClockOptions: (String) -> Unit,
    onRefreshWeather: () -> Unit = {},
    onToggleClockTimer: () -> Unit = {},
    onResetClockTimer: () -> Unit = {},
    onOpenCalendarApp: () -> Unit = {},
    onAddCalendarEvent: (dateIso: String, timeLabel: String, title: String) -> Unit = { _, _, _ -> },
    onRemoveCalendarEvent: (String) -> Unit = {},
    onToggleGoogleCalendarSync: (Boolean) -> Unit = {},
    onRefreshGoogleCalendar: () -> Unit = {},
    onWallpaperChangerClick: () -> Unit = {},
    onBuiltInWidgetTap: ((WidgetType) -> Unit)? = null,
    onDismissExternalWidgetOverlay: () -> Unit,
    onDismissWidgetActionMenu: () -> Unit = {},
    onEditQuickNote: () -> Unit,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onSoundClick: () -> Unit,
    onEmptyLongPress: () -> Unit,
    onDoubleTapHome: () -> Unit = {},
    onActiveResizeChanged: (Boolean) -> Unit = {},
    animSpeed: Float = 1.0f,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val draggedHomeItemId = (activeDrag?.source as? DragSource.HomeItemDrag)?.item?.id
    var activeResize by remember(homePage) { mutableStateOf<ActiveWidgetResize?>(null) }
    val latestOnActiveResizeChanged by rememberUpdatedState(onActiveResizeChanged)
    LaunchedEffect(activeResize != null) {
        latestOnActiveResizeChanged(activeResize != null)
    }
    DisposableEffect(Unit) {
        onDispose { latestOnActiveResizeChanged(false) }
    }
    var gridWindowRect by remember(homePage) { mutableStateOf<Rect?>(null) }
    val occupiedCells = remember(pageItems, cols) {
        computeOccupiedCells(pageItems, cols)
    }

    BoxWithConstraints(
        modifier = modifier.onGloballyPositioned { coords ->
            val rect = Rect(coords.positionInWindow(), coords.size.toSize())
            gridWindowRect = rect
            onGridPositioned(rect)
        }
    ) {
        val cellWidth = maxWidth / cols
        val cellHeight = maxHeight / rows
        val cellWidthPx = with(density) { cellWidth.toPx() }
        val cellHeightPx = with(density) { cellHeight.toPx() }
        val homeVisualStyle = remember(
            state.fixelSettings.activeIconPackId,
            state.fixelSettings.iconShape,
            state.fixelSettings.monochromeThemedIcons,
            state.fixelSettings.adaptiveIcons,
            state.fixelSettings.dynamicColors,
            state.fixelSettings.textScale,
            state.settings.twoLineLabels
        ) {
            state.fixelSettings.toHomeIconVisualStyle(
                labelTextScale = state.fixelSettings.textScale,
                twoLineLabels = state.settings.twoLineLabels
            )
        }
        val homeCellMetrics = remember(
            iconSize,
            cellWidth,
            cellHeight,
            state.fixelSettings.showHomeLabels,
            state.settings.twoLineLabels,
            state.fixelSettings.textScale
        ) {
            computeHomeCellIconMetrics(
                requestedIconDp = iconSize.value,
                cellWidthDp = cellWidth.value,
                cellHeightDp = cellHeight.value,
                showLabels = state.fixelSettings.showHomeLabels,
                twoLineLabels = state.settings.twoLineLabels,
                labelTextScale = state.fixelSettings.textScale
            )
        }
        val fittedIconSize = homeCellMetrics.iconSizeDp.dp

        // Empty cells (composed only while moving an item or in edit mode so idle pager scrolls stay fast)
        if (movingItemId != null || state.fixelSettings.editMode) {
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
                                    onDoubleClick = {
                                        if (activeDrag == null && movingItemId == null) {
                                            onDoubleTapHome()
                                        }
                                    },
                                    onLongClick = {
                                        if (activeDrag == null) {
                                            haptics.trigger(FixelHapticEvent.LONG_PRESS_EMPTY_HOME)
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
            val hoveredOccupant = pageItems.firstOrNull {
                it.id != draggedHomeItemId && (reflowOverrides[it.id] ?: it.cellIndex) == hCell
            }
            val labelShiftDp = -((if (homeCellMetrics.useCompactPadding) 3f else 5f) + 13.5f * state.fixelSettings.textScale) / 2f

            if (activeDrag.isFolderMergeTarget && !isReflowActiveOnHoveredCell) {
                val ringColor = MaterialTheme.colorScheme.primary
                val targetShowsLabel = state.fixelSettings.showHomeLabels &&
                    (hoveredOccupant !is HomeFolderItem || state.fixelSettings.showFolderLabels)
                val ringOffsetY = if (targetShowsLabel) labelShiftDp.dp else 0.dp
                Box(
                    modifier = Modifier
                        .offset(x = cellWidth * hCol, y = cellHeight * hRow)
                        .size(width = cellWidth, height = cellHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .offset(y = ringOffsetY)
                            .size(fittedIconSize + 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(fittedIconSize + 10.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f + 0.16f * folderDwellProgress))
                                .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                        )
                        if (folderDwellProgress > 0f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 3.dp.toPx()
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * folderDwellProgress.coerceIn(0f, 1f),
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                }
            } else {
                val highlightColor = if (activeDrag.canDrop) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
                if (spanCols == 1 && spanRows == 1) {
                    val iconHighlightSide = (fittedIconSize + 14.dp).coerceAtMost(minOf(cellWidth, cellHeight))
                    val highlightShape = if (homeVisualStyle.iconShape == IconShapeOption.CIRCLE) {
                        CircleShape
                    } else {
                        RoundedCornerShape(18.dp)
                    }
                    val highlightOffsetY = if (state.fixelSettings.showHomeLabels) labelShiftDp.dp else 0.dp
                    Box(
                        modifier = Modifier
                            .offset(x = cellWidth * hCol, y = cellHeight * hRow)
                            .size(width = cellWidth, height = cellHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(y = highlightOffsetY)
                                .size(iconHighlightSide)
                                .clip(highlightShape)
                                .background(highlightColor.copy(alpha = 0.22f))
                                .border(2.dp, highlightColor, highlightShape)
                        )
                    }
                } else {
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
        }

        // Render placed apps, folders, and widgets
        pageItems.forEach { item ->
            androidx.compose.runtime.key(item.id) {
                val effectiveCellIndex = reflowOverrides[item.id] ?: item.cellIndex
                val r = (effectiveCellIndex / cols).coerceIn(0, rows - 1)
                val c = (effectiveCellIndex % cols).coerceIn(0, cols - 1)
                val isBeingDragged = draggedHomeItemId == item.id
                val isHiddenForPendingCommit = pendingRemovedItemId == item.id ||
                    (pendingDropSnap != null && pendingDropSnap.itemId == item.id && pendingDropSnap.page != homePage)

                when (item) {
                    is HomeAppItem -> {
                        val app = state.appMap[item.componentKey]
                        if (app != null) {
                            val itemOffsetPx = rememberGridItemOffset(
                                itemId = item.id,
                                homePage = homePage,
                                effectiveCellIndex = effectiveCellIndex,
                                targetOffsetPx = Offset(cellWidthPx * c, cellHeightPx * r),
                                cellWidthPx = cellWidthPx,
                                cellHeightPx = cellHeightPx,
                                gridWindowRect = gridWindowRect,
                                pendingDropSnap = pendingDropSnap,
                                allowCellFallbackSnap = true,
                                animSpeed = animSpeed
                            )
                            Box(
                                modifier = Modifier
                                    .offset {
                                        val offset = itemOffsetPx.value
                                        IntOffset(
                                            x = offset.x.roundToInt(),
                                            y = offset.y.roundToInt()
                                        )
                                    }
                                    .size(width = cellWidth, height = cellHeight)
                                    .alpha(
                                        when {
                                            isHiddenForPendingCommit -> 0f
                                            isBeingDragged -> 0f
                                            else -> 1f
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                AppIconItem(
                                    app = app,
                                    appIconCache = appIconCache,
                                    iconSize = fittedIconSize,
                                    showLabel = state.fixelSettings.showHomeLabels,
                                    labelColor = Color.White,
                                    hasTextShadow = true,
                                    visualStyle = state.fixelSettings.toHomeIconVisualStyle(
                                        packageName = app.packageName,
                                        labelTextScale = state.fixelSettings.textScale,
                                        twoLineLabels = state.settings.twoLineLabels
                                    ),
                                    compactPadding = homeCellMetrics.useCompactPadding,
                                    onClick = {
                                        if (movingItemId != null && movingItemId != item.id) {
                                            onMoveItemToCell(movingItemId, homePage, item.cellIndex)
                                        } else {
                                            onAppClick(app)
                                        }
                                    },
                                    onClickWithBounds = onAppClickWithBounds?.let { handler ->
                                        { bounds ->
                                            if (movingItemId != null && movingItemId != item.id) {
                                                onMoveItemToCell(movingItemId, homePage, item.cellIndex)
                                            } else {
                                                handler(app, bounds)
                                            }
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
                                    onDragCancel = onCancelItemDrag,
                                    hapticsEnabled = state.fixelSettings.hapticFeedback
                                )
                            }
                        }
                    }

                    is HomeFolderItem -> {
                        val folderApps = item.appComponentKeys.mapNotNull { state.appMap[it] }
                        if (folderApps.isNotEmpty()) {
                            val itemOffsetPx = rememberGridItemOffset(
                                itemId = item.id,
                                homePage = homePage,
                                effectiveCellIndex = effectiveCellIndex,
                                targetOffsetPx = Offset(cellWidthPx * c, cellHeightPx * r),
                                cellWidthPx = cellWidthPx,
                                cellHeightPx = cellHeightPx,
                                gridWindowRect = gridWindowRect,
                                pendingDropSnap = pendingDropSnap,
                                animSpeed = animSpeed
                            )
                            Box(
                                modifier = Modifier
                                    .offset {
                                        val offset = itemOffsetPx.value
                                        IntOffset(
                                            x = offset.x.roundToInt(),
                                            y = offset.y.roundToInt()
                                        )
                                    }
                                    .size(width = cellWidth, height = cellHeight)
                                    .alpha(
                                        when {
                                            isHiddenForPendingCommit -> 0f
                                            isBeingDragged -> 0f
                                            else -> 1f
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                FolderIconCell(
                                    folder = item,
                                    apps = folderApps,
                                    appIconCache = appIconCache,
                                    iconSize = fittedIconSize,
                                    showLabel = state.fixelSettings.showHomeLabels && state.fixelSettings.showFolderLabels,
                                    labelColor = Color.White,
                                    visualStyle = homeVisualStyle,
                                    fixelSettings = state.fixelSettings,
                                    compactPadding = homeCellMetrics.useCompactPadding,
                                    onClickWithAnchor = { anchor ->
                                        if (movingItemId != null && movingItemId != item.id) {
                                            onMoveItemToCell(movingItemId, homePage, item.cellIndex)
                                        } else {
                                            onFolderClick(item, anchor)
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
                                    onDragCancel = onCancelItemDrag,
                                    hapticsEnabled = state.fixelSettings.hapticFeedback
                                )
                            }
                        }
                    }

                    is HomeWidgetItem -> {
                        val spanCols = item.spanCols.coerceAtLeast(1)
                        val spanRows = item.spanRows.coerceAtLeast(1)
                        val drawCols = spanCols.coerceIn(1, cols - c)
                        val drawRows = spanRows.coerceIn(1, rows - r)
                        val itemOffsetPx = rememberGridItemOffset(
                            itemId = item.id,
                            homePage = homePage,
                            effectiveCellIndex = effectiveCellIndex,
                            targetOffsetPx = Offset(cellWidthPx * c, cellHeightPx * r),
                            cellWidthPx = cellWidthPx,
                            cellHeightPx = cellHeightPx,
                            gridWindowRect = gridWindowRect,
                            pendingDropSnap = pendingDropSnap,
                            animSpeed = animSpeed
                        )
                        val widgetStyle = state.fixelSettings.styleForWidget(item.widgetType)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .offset {
                                    val offset = itemOffsetPx.value
                                    IntOffset(
                                        x = offset.x.roundToInt(),
                                        y = offset.y.roundToInt()
                                    )
                                }
                                .size(width = cellWidth * drawCols, height = cellHeight * drawRows)
                                .alpha(
                                    when {
                                        isHiddenForPendingCommit -> 0f
                                        isBeingDragged -> 0f
                                        else -> 1f
                                    }
                                )
                        ) {
                            HomeWidgetCard(
                                widget = item,
                                formattedTime = state.formattedTime,
                                formattedTimeWithSeconds = state.formattedTimeWithSeconds,
                                formattedDate = state.formattedDate,
                                batteryStatus = state.batteryStatus,
                                weatherState = state.weatherState,
                                calendarEvents = state.settings.calendarEvents,
                                quickNoteText = state.settings.quickNoteText,
                                clockShowWeather = state.settings.clockShowWeather,
                                clockShowDate = state.settings.clockShowDate,
                                clockShowSeconds = state.settings.clockShowSeconds,
                                clockPreset = SemifinalistClockPreset.fromRaw(state.fixelSettings.clockPreset),
                                clockFontFamily = state.fixelSettings.clockFontFamily,
                                clockSizeScale = state.fixelSettings.clockSizeScale,
                                clockSubheaderSizeScale = state.fixelSettings.clockSubheaderSizeScale,
                                clockHeaderColor = state.fixelSettings.clockHeaderColor,
                                clockSubheaderColor = state.fixelSettings.clockSubheaderColor,
                                clockUse24Hour = state.fixelSettings.clockUse24Hour,
                                clockShowClock = state.fixelSettings.clockShowClock,
                                clockShowStatusDot = state.fixelSettings.clockShowStatusDot,
                                clockShowSlimBar = state.fixelSettings.clockShowSlimBar,
                                clockShowTimer = state.fixelSettings.clockShowTimer,
                                clockTimerDurationSec = state.fixelSettings.clockTimerDurationSec,
                                clockTimerEndEpochMs = state.fixelSettings.clockTimerEndEpochMs,
                                clockTimerPausedRemainingSec = state.fixelSettings.clockTimerPausedRemainingSec,
                                isClockTimerRinging = state.isTimerRinging,
                                onToggleClockTimer = onToggleClockTimer,
                                onResetClockTimer = onResetClockTimer,
                                preferDarkForegroundOnTransparent = !(state.fixelSettings.wallpaperDarkenEnabled &&
                                    state.fixelSettings.wallpaperDarkTransparency >= 0.30f) &&
                                    !state.activeWallpaper.isDark &&
                                    state.settings.customWallpaperUri == null &&
                                    state.settings.lastRotatedWallpaperUri == null,
                                calendarDatesOnly = state.fixelSettings.calendarDatesOnly,
                                temperatureUnit = state.fixelSettings.temperatureUnit,
                                currentTempF = state.weatherState.currentTempF ?: 68,
                                wallpaperPreviewUri = state.settings.customWallpaperUri
                                    ?: state.settings.lastRotatedWallpaperUri
                                    ?: state.settings.wallpaperFolderImageUris.firstOrNull(),
                                wallpaperFallbackRes = state.activeWallpaper.drawableRes,
                                wallpaperFolderName = state.settings.wallpaperFolderName,
                                wallpaperImageCount = state.settings.wallpaperFolderImageUris.size,
                                wallpaperHasFolder = !state.settings.wallpaperFolderTreeUri.isNullOrBlank() &&
                                    state.settings.wallpaperFolderImageUris.isNotEmpty(),
                                onEditNoteClick = onEditQuickNote,
                                onClockClick = { onOpenClockOptions(item.id) },
                                onRefreshWeatherClick = onRefreshWeather,
                                onOpenCalendarAppClick = {
                                    if (onBuiltInWidgetTap != null) {
                                        onBuiltInWidgetTap(WidgetType.CALENDAR)
                                    } else {
                                        onOpenCalendarApp()
                                    }
                                },
                                onAddCalendarEvent = onAddCalendarEvent,
                                onRemoveCalendarEvent = onRemoveCalendarEvent,
                                isGoogleCalendarSynced = state.settings.googleCalendarSyncEnabled,
                                onToggleGoogleCalendarSync = onToggleGoogleCalendarSync,
                                onRefreshGoogleCalendar = onRefreshGoogleCalendar,
                                onWallpaperChangerClick = onWallpaperChangerClick,
                                onWidgetTap = onBuiltInWidgetTap,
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
                                            spanCols = spanCols,
                                            spanRows = spanRows
                                        ),
                                        winPos,
                                        cellWidthPx * spanCols,
                                        cellHeightPx * spanRows
                                    )
                                },
                                onDragMove = onMoveItemDrag,
                                onDragEnd = onEndItemDrag,
                                onDragCancel = onCancelItemDrag,
                                horizontalMarginDp = state.fixelSettings.widgetHorizontalMarginDp.dp,
                                verticalMarginDp = state.fixelSettings.widgetVerticalMarginDp.dp,
                                cornerRadiusDp = state.fixelSettings.widgetCornerRadiusDp.dp,
                                backgroundOpacity = widgetStyle.backgroundOpacity,
                                accentColor = widgetStyle.accentColor,
                                hapticsEnabled = state.fixelSettings.hapticFeedback,
                                iconSize = fittedIconSize,
                                iconShape = homeVisualStyle.iconShape,
                                compactIconPadding = homeCellMetrics.useCompactPadding,
                                showWallpaperIconLabel = state.fixelSettings.showHomeLabels,
                                labelTextScale = state.fixelSettings.textScale,
                                twoLineLabels = state.settings.twoLineLabels
                            )
                        }
                    }

                    is HomeExternalWidgetItem -> {
                        val spanCols = item.spanCols.coerceAtLeast(1)
                        val spanRows = item.spanRows.coerceAtLeast(1)
                        val drawCols = spanCols.coerceIn(1, cols - c)
                        val drawRows = spanRows.coerceIn(1, rows - r)
                        val widthDp = (cellWidth * drawCols).value.toInt()
                        val heightDp = (cellHeight * drawRows).value.toInt()
                        val itemOffsetPx = rememberGridItemOffset(
                            itemId = item.id,
                            homePage = homePage,
                            effectiveCellIndex = effectiveCellIndex,
                            targetOffsetPx = Offset(cellWidthPx * c, cellHeightPx * r),
                            cellWidthPx = cellWidthPx,
                            cellHeightPx = cellHeightPx,
                            gridWindowRect = gridWindowRect,
                            pendingDropSnap = pendingDropSnap,
                            animSpeed = animSpeed
                        )
                        Box(
                            modifier = Modifier
                                .offset {
                                    val offset = itemOffsetPx.value
                                    IntOffset(
                                        x = offset.x.roundToInt(),
                                        y = offset.y.roundToInt()
                                    )
                                }
                                .size(width = cellWidth * drawCols, height = cellHeight * drawRows)
                                .alpha(
                                    when {
                                        isHiddenForPendingCommit -> 0f
                                        isBeingDragged -> 0f
                                        else -> 1f
                                    }
                                )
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
            val isBuiltInClock = selectedWidget is HomeWidgetItem &&
                selectedWidget.widgetType == WidgetType.DIGITAL_CLOCK
            val canReconfigure = isExternalReconfigurable || isBuiltInClock

            WidgetResizeOverlay(
                widgetId = selectedWidget.id,
                spanCols = drawSpanCols,
                spanRows = drawSpanRows,
                widthDp = cellWidth * drawSpanCols,
                heightDp = cellHeight * drawSpanRows,
                isValidPlacement = isValid,
                canReconfigure = canReconfigure,
                hapticsEnabled = state.fixelSettings.hapticFeedback,
                onEdgeActivated = {
                    onDismissWidgetActionMenu()
                },
                onBodyDragStart = { winPos ->
                    activeResize = null
                    onDismissWidgetActionMenu()
                    onStartItemDrag(
                        DragSource.HomeItemDrag(
                            item = selectedWidget,
                            spanCols = baseSpanCols,
                            spanRows = baseSpanRows
                        ),
                        winPos,
                        cellWidthPx * baseSpanCols,
                        cellHeightPx * baseSpanRows
                    )
                },
                onBodyDragMove = onMoveItemDrag,
                onBodyDragEnd = onEndItemDrag,
                onBodyDragCancel = onCancelItemDrag,
                onEdgeDragStart = { _, startWinPos ->
                    onDismissWidgetActionMenu()
                    if (state.settings.lockHomeLayout || state.fixelSettings.lockHomeScreen) {
                        onShowMessage("Home layout is locked in Fixel Settings")
                    } else {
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

@Composable
private fun rememberGridItemOffset(
    itemId: String,
    homePage: Int,
    effectiveCellIndex: Int,
    targetOffsetPx: Offset,
    cellWidthPx: Float,
    cellHeightPx: Float,
    gridWindowRect: Rect?,
    pendingDropSnap: PendingDropSnap?,
    allowCellFallbackSnap: Boolean = false,
    animSpeed: Float = 1.0f
): State<Offset> {
    val handledSnapId = remember(itemId) { mutableLongStateOf(-1L) }
    val unconsumedSnap = if (
        pendingDropSnap != null &&
        pendingDropSnap.snapId != handledSnapId.longValue &&
        WorkspaceDropEvaluator.shouldMatchPendingDropSnap(
            snapItemId = pendingDropSnap.itemId,
            snapPage = pendingDropSnap.page,
            snapCell = pendingDropSnap.cellIndex,
            targetItemId = itemId,
            targetPage = homePage,
            targetCell = effectiveCellIndex,
            allowCellFallbackSnap = allowCellFallbackSnap
        )
    ) {
        pendingDropSnap
    } else {
        null
    }

    val isAwaitingMoveCommit = unconsumedSnap != null &&
        unconsumedSnap.itemId == itemId &&
        (unconsumedSnap.page != homePage || unconsumedSnap.cellIndex != effectiveCellIndex)

    val rawDropLocalOffset = remember(
        unconsumedSnap?.snapId,
        gridWindowRect,
        cellWidthPx,
        cellHeightPx
    ) {
        if (unconsumedSnap != null && gridWindowRect != null && cellWidthPx > 0f && cellHeightPx > 0f) {
            unconsumedSnap.dropWindowPos - gridWindowRect.topLeft -
                Offset(unconsumedSnap.previewWidthPx / 2f, unconsumedSnap.previewHeightPx / 2f)
        } else {
            null
        }
    }

    val dropStartOffset = remember(
        unconsumedSnap?.snapId,
        isAwaitingMoveCommit,
        rawDropLocalOffset,
        targetOffsetPx,
        cellWidthPx,
        cellHeightPx
    ) {
        if (unconsumedSnap == null) {
            null
        } else if (isAwaitingMoveCommit) {
            rawDropLocalOffset ?: targetOffsetPx
        } else if (rawDropLocalOffset != null && cellWidthPx > 0f && cellHeightPx > 0f) {
            Offset(
                x = rawDropLocalOffset.x.coerceIn(targetOffsetPx.x - cellWidthPx, targetOffsetPx.x + cellWidthPx),
                y = rawDropLocalOffset.y.coerceIn(targetOffsetPx.y - cellHeightPx, targetOffsetPx.y + cellHeightPx)
            )
        } else {
            targetOffsetPx
        }
    }

    val animatable = remember(itemId) {
        Animatable(dropStartOffset ?: targetOffsetPx, Offset.VectorConverter)
    }
    var lastCellSize by remember(itemId) { mutableStateOf(Offset(cellWidthPx, cellHeightPx)) }
    var lastEffectiveCell by remember(itemId) { mutableIntStateOf(effectiveCellIndex) }

    LaunchedEffect(targetOffsetPx, pendingDropSnap?.snapId, isAwaitingMoveCommit) {
        val sizeChanged = lastCellSize.x != cellWidthPx || lastCellSize.y != cellHeightPx
        lastCellSize = Offset(cellWidthPx, cellHeightPx)
        val cellChanged = lastEffectiveCell != effectiveCellIndex
        lastEffectiveCell = effectiveCellIndex

        if (isAwaitingMoveCommit && dropStartOffset != null) {
            animatable.snapTo(dropStartOffset)
        } else if (unconsumedSnap != null && dropStartOffset != null) {
            handledSnapId.longValue = unconsumedSnap.snapId
            animatable.snapTo(dropStartOffset)
            if (animSpeed > 0.05f && (dropStartOffset - targetOffsetPx).getDistance() > 1.5f) {
                animatable.animateTo(
                    targetValue = targetOffsetPx,
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = scaledStiffness(1400f, animSpeed)
                    )
                )
            } else {
                animatable.snapTo(targetOffsetPx)
            }
        } else if (sizeChanged && !cellChanged) {
            animatable.snapTo(targetOffsetPx)
        } else if ((animatable.targetValue - targetOffsetPx).getDistance() > 0.5f) {
            if (animSpeed <= 0.05f) {
                animatable.snapTo(targetOffsetPx)
            } else {
                animatable.animateTo(
                    targetValue = targetOffsetPx,
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = scaledStiffness(1150f, animSpeed)
                    )
                )
            }
        }
    }

    val activeSnapId = unconsumedSnap?.snapId
    return remember(animatable, dropStartOffset, activeSnapId) {
        derivedStateOf {
            if (activeSnapId != null && dropStartOffset != null && handledSnapId.longValue != activeSnapId) {
                dropStartOffset
            } else {
                animatable.value
            }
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
