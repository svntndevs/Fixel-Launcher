package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppIconCache
import com.example.model.AppInfo
import com.example.model.DrawerLayout
import com.example.ui.LauncherUiState
import com.example.ui.components.AppIconItem
import com.example.ui.components.IconVisualStyle
import com.example.ui.components.computeDrawerIconSizeDp
import com.example.ui.components.toDrawerIconVisualStyle
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class DrawerCategoryFilter(val label: String) {
    ALL("All"),
    SOCIAL("Social"),
    MEDIA("Media"),
    UTILITIES("Utilities"),
    SYSTEM("System")
}

private fun AppInfo.matchesCategory(category: DrawerCategoryFilter): Boolean {
    if (category == DrawerCategoryFilter.ALL) return true
    val pkg = packageName.lowercase()
    val lbl = label.lowercase()
    return when (category) {
        DrawerCategoryFilter.ALL -> true
        DrawerCategoryFilter.SOCIAL -> pkg.contains("messag") || pkg.contains("mail") ||
            pkg.contains("chat") || pkg.contains("phone") || pkg.contains("dialer") ||
            pkg.contains("contacts") || pkg.contains("whatsapp") || pkg.contains("telegram") ||
            lbl.contains("messages") || lbl.contains("phone") || lbl.contains("mail")
        DrawerCategoryFilter.MEDIA -> pkg.contains("camera") || pkg.contains("gallery") ||
            pkg.contains("photos") || pkg.contains("music") || pkg.contains("youtube") ||
            pkg.contains("spotify") || pkg.contains("video") || pkg.contains("audio") ||
            lbl.contains("camera") || lbl.contains("photos") || lbl.contains("music")
        DrawerCategoryFilter.UTILITIES -> pkg.contains("calc") || pkg.contains("clock") ||
            pkg.contains("deskclock") || pkg.contains("calendar") || pkg.contains("files") ||
            pkg.contains("notes") || pkg.contains("chrome") || pkg.contains("browser") ||
            pkg.contains("maps") || pkg.contains("keep")
        DrawerCategoryFilter.SYSTEM -> pkg.contains("settings") || pkg.contains("vending") ||
            pkg.contains("android") || lbl.contains("settings")
    }
}

@Composable
fun AppDrawerSheet(
    state: LauncherUiState,
    appIconCache: AppIconCache,
    onSearchQueryChange: (String) -> Unit,
    onWebSearch: (String) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppClickWithBounds: ((AppInfo, android.graphics.Rect?) -> Unit)? = null,
    onAppLongClick: (AppInfo) -> Unit,
    onStartDragToHome: (AppInfo, Offset) -> Unit = { _, _ -> },
    onDragToHomeMove: (Offset) -> Unit = {},
    onDragToHomeEnd: (Boolean, Offset) -> Unit = { _, _ -> },
    onDragToHomeCancel: () -> Unit = {},
    dragCancelSignal: Int = 0,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fixel = state.fixelSettings
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()
    val cols = fixel.drawerColumns.coerceIn(3, 6)
    val iconSize = computeDrawerIconSizeDp(
        requestedDrawerIconDp = fixel.drawerIconSizeDp,
        drawerCols = cols
    ).dp

    var isIconLongPressActive by remember { mutableStateOf(false) }
    var isDraggingToHome by remember { mutableStateOf(false) }
    val latestSuppressSwipeDismiss by rememberUpdatedState(isIconLongPressActive || isDraggingToHome)
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val hostView = LocalView.current
    val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = hostView.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(hostView.windowToken, 0)
    }

    LaunchedEffect(isDraggingToHome, state.isDrawerOpen) {
        if (isDraggingToHome || !state.isDrawerOpen) {
            dismissKeyboard()
        }
    }

    LaunchedEffect(dragCancelSignal) {
        if (dragCancelSignal > 0) {
            isIconLongPressActive = false
            isDraggingToHome = false
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            isIconLongPressActive = false
            isDraggingToHome = false
        }
    }

    var selectedCategory by remember { mutableStateOf(DrawerCategoryFilter.ALL) }
    val categoryApps = remember(state.filteredDrawerApps, selectedCategory, fixel.drawerCategoriesEnabled) {
        if (!fixel.drawerCategoriesEnabled || selectedCategory == DrawerCategoryFilter.ALL) {
            state.filteredDrawerApps
        } else {
            state.filteredDrawerApps.filter { it.matchesCategory(selectedCategory) }
        }
    }

    val letters = remember { listOf("#") + ('A'..'Z').map { it.toString() } }
    var activeScrubLetter by remember { mutableStateOf<String?>(null) }
    var railHeightPx by remember { mutableStateOf(1) }
    var headerBottomRootPx by remember { mutableFloatStateOf(0f) }
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val letterIndexMap = remember(categoryApps, state.suggestedApps, fixel.appSuggestionsEnabled, state.searchQuery) {
        val headerOffset = if (state.searchQuery.isBlank() && fixel.appSuggestionsEnabled && state.suggestedApps.isNotEmpty()) {
            2
        } else {
            0
        }
        val map = mutableMapOf<String, Int>()
        categoryApps.forEachIndexed { idx, app ->
            val first = app.label.firstOrNull()?.uppercaseChar()
            val key = if (first != null && first in 'A'..'Z') first.toString() else "#"
            if (!map.containsKey(key)) {
                map[key] = idx + headerOffset
            }
        }
        map
    }

    val density = LocalDensity.current
    val swipeDismissThresholdPx = remember(density, fixel.gestureSensitivity) {
        with(density) { (44f - (fixel.gestureSensitivity * 16f)).coerceIn(24f, 44f).dp.toPx() }
    }
    val railExclusionWidthPx = remember(density) { with(density) { 30.dp.toPx() } }
    var overscrollDownPx by remember { mutableFloatStateOf(0f) }

    val drawerNestedScroll = remember(gridState, swipeDismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) {
                    overscrollDownPx = 0f
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && !gridState.canScrollBackward && available.y > 0f) {
                    overscrollDownPx += available.y
                    if (overscrollDownPx >= swipeDismissThresholdPx) {
                        overscrollDownPx = 0f
                        latestOnDismiss()
                        return available
                    }
                } else if (available.y <= 0f) {
                    overscrollDownPx = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!gridState.canScrollBackward && available.y > 750f) {
                    overscrollDownPx = 0f
                    latestOnDismiss()
                    return available
                }
                overscrollDownPx = 0f
                return Velocity.Zero
            }
        }
    }

    val layoutDirection = LocalLayoutDirection.current
    val systemGestureInsets = WindowInsets.systemGestures
    val navBarInsets = WindowInsets.navigationBars
    val leftEdgeExclusionPx = maxOf(
        systemGestureInsets.getLeft(density, layoutDirection),
        with(density) { 20.dp.roundToPx() }
    ).toFloat()
    val rightEdgeExclusionPx = maxOf(
        systemGestureInsets.getRight(density, layoutDirection),
        with(density) { 20.dp.roundToPx() }
    ).toFloat()
    val bottomEdgeExclusionPx = maxOf(
        systemGestureInsets.getBottom(density),
        navBarInsets.getBottom(density),
        with(density) { 24.dp.roundToPx() }
    ).toFloat()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = fixel.drawerTransparency.coerceIn(0.6f, 1f)),
        modifier = modifier
            .fillMaxSize()
            .pointerInput(
                gridState,
                swipeDismissThresholdPx,
                railExclusionWidthPx,
                fixel.drawerLayout,
                leftEdgeExclusionPx,
                rightEdgeExclusionPx,
                bottomEdgeExclusionPx
            ) {
                awaitPointerEventScope {
                    var trackedPointerId: PointerId? = null
                    var startPos = Offset.Zero
                    var startedInHeader = false
                    var atTopAtStart = false
                    var excludedOnRail = false
                    var dismissed = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (latestSuppressSwipeDismiss) {
                            trackedPointerId = null
                            dismissed = false
                            continue
                        }
                        val activeChanges = event.changes.filter { it.pressed }

                        if (trackedPointerId == null) {
                            val down = activeChanges.firstOrNull { !it.previousPressed }
                            if (down != null) {
                                val inSystemGestureEdge = down.position.x <= leftEdgeExclusionPx ||
                                    down.position.x >= size.width - rightEdgeExclusionPx ||
                                    down.position.y >= size.height - bottomEdgeExclusionPx
                                if (inSystemGestureEdge) {
                                    continue
                                }
                                trackedPointerId = down.id
                                startPos = down.position
                                startedInHeader = down.position.y <= headerBottomRootPx
                                atTopAtStart = fixel.drawerLayout == DrawerLayout.HORIZONTAL || !gridState.canScrollBackward
                                excludedOnRail = fixel.fastScrollIndex &&
                                    fixel.drawerLayout == DrawerLayout.VERTICAL &&
                                    down.position.x > (size.width - railExclusionWidthPx) &&
                                    down.position.y > headerBottomRootPx
                                dismissed = false
                            }
                            continue
                        }

                        if (activeChanges.size > 1) {
                            trackedPointerId = null
                            continue
                        }

                        val current = event.changes.firstOrNull { it.id == trackedPointerId }
                        if (current == null || !current.pressed) {
                            trackedPointerId = null
                            continue
                        }

                        if (!dismissed && !excludedOnRail) {
                            val dx = current.position.x - startPos.x
                            val dy = current.position.y - startPos.y
                            val canCloseBySwipe = startedInHeader ||
                                fixel.drawerLayout == DrawerLayout.HORIZONTAL ||
                                (atTopAtStart && !gridState.canScrollBackward)
                            if (canCloseBySwipe &&
                                dy >= swipeDismissThresholdPx &&
                                dy > abs(dx) * 1.15f
                            ) {
                                dismissed = true
                                current.consume()
                                latestOnDismiss()
                            }
                        } else if (dismissed) {
                            current.consume()
                        }
                    }
                }
            }
            .testTag("app_drawer_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Pull Handle + Search Bar + Optional Category Filter Chips
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        headerBottomRootPx = coords.positionInRoot().y + coords.size.height
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                        .clickable { onDismiss() }
                )

                if (fixel.drawerSearchEnabled) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search apps",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.search_your_phone),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                    )
                                }
                                BasicTextField(
                                    value = state.searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drawer_search_input")
                                )
                            }
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Close app drawer",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (fixel.drawerCategoriesEnabled && state.searchQuery.isBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DrawerCategoryFilter.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    selectedCategory = cat
                                },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
            }

            if (fixel.drawerLayout == DrawerLayout.HORIZONTAL && state.searchQuery.isBlank()) {
                val perPage = (cols * fixel.drawerRows.coerceIn(4, 8)).coerceAtLeast(cols * 4)
                val pages = remember(categoryApps, perPage) {
                    categoryApps.chunked(perPage).ifEmpty { listOf(emptyList()) }
                }
                val pagerState = rememberPagerState(pageCount = { pages.size })
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) { pageIdx ->
                        val pageApps = pages[pageIdx]
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pageApps.chunked(cols).forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rowApps.forEach { app ->
                                        DrawerDraggableAppIcon(
                                            app = app,
                                            appIconCache = appIconCache,
                                            iconSize = iconSize,
                                            showLabel = fixel.showDrawerLabels,
                                            visualStyle = fixel.toDrawerIconVisualStyle(
                                                packageName = app.packageName,
                                                labelTextScale = fixel.textScale,
                                                twoLineLabels = state.settings.twoLineLabels
                                            ),
                                            dragKey = "drawer_h_${app.componentKey}",
                                            hapticsEnabled = fixel.hapticFeedback,
                                            onAppClick = { onAppClick(app) },
                                            onAppClickWithBounds = onAppClickWithBounds?.let { cb ->
                                                { bounds -> cb(app, bounds) }
                                            },
                                            onAppLongClick = { onAppLongClick(app) },
                                            onLongPressChanged = { isIconLongPressActive = it },
                                            onPromoteDragToHome = { winPos ->
                                                dismissKeyboard()
                                                isDraggingToHome = true
                                                onStartDragToHome(app, winPos)
                                            },
                                            onDragMove = onDragToHomeMove,
                                            onDragEnd = { winPos ->
                                                isDraggingToHome = false
                                                onDragToHomeEnd(true, winPos)
                                            },
                                            onDragCancel = {
                                                isDraggingToHome = false
                                                onDragToHomeCancel()
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat((cols - rowApps.size).coerceAtLeast(0)) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                    if (pages.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            repeat(pages.size) { p ->
                                val active = p == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(width = if (active) 16.dp else 6.dp, height = 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        )
                                )
                            }
                        }
                    }
                }
            } else {
                // Vertical Grid + Optional A-Z Scroller
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .nestedScroll(drawerNestedScroll)
                ) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(cols),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = if (fixel.fastScrollIndex) 26.dp else 12.dp,
                            top = 6.dp,
                            bottom = 28.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (state.searchQuery.isBlank() &&
                            selectedCategory == DrawerCategoryFilter.ALL &&
                            fixel.appSuggestionsEnabled &&
                            state.suggestedApps.isNotEmpty()
                        ) {
                            item(span = { GridItemSpan(cols) }) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        state.suggestedApps.take(cols).forEach { app ->
                                            DrawerDraggableAppIcon(
                                                app = app,
                                                appIconCache = appIconCache,
                                                iconSize = iconSize,
                                                showLabel = fixel.showDrawerLabels,
                                                visualStyle = fixel.toDrawerIconVisualStyle(
                                                    packageName = app.packageName,
                                                    labelTextScale = fixel.textScale,
                                                    twoLineLabels = state.settings.twoLineLabels
                                                ),
                                                dragKey = "drawer_s_${app.componentKey}",
                                                hapticsEnabled = fixel.hapticFeedback,
                                                onAppClick = { onAppClick(app) },
                                                onAppClickWithBounds = onAppClickWithBounds?.let { cb ->
                                                    { bounds -> cb(app, bounds) }
                                                },
                                                onAppLongClick = { onAppLongClick(app) },
                                                onLongPressChanged = { isIconLongPressActive = it },
                                                onPromoteDragToHome = { winPos ->
                                                    dismissKeyboard()
                                                    isDraggingToHome = true
                                                    onStartDragToHome(app, winPos)
                                                },
                                                onDragMove = onDragToHomeMove,
                                                onDragEnd = { winPos ->
                                                    isDraggingToHome = false
                                                    onDragToHomeEnd(true, winPos)
                                                },
                                                onDragCancel = {
                                                    isDraggingToHome = false
                                                    onDragToHomeCancel()
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat((cols - state.suggestedApps.take(cols).size).coerceAtLeast(0)) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            item(span = { GridItemSpan(cols) }) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (categoryApps.isEmpty()) {
                            item(span = { GridItemSpan(cols) }) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 40.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.no_apps_found),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            items(
                                items = categoryApps,
                                key = { it.componentKey }
                            ) { app ->
                                DrawerDraggableAppIcon(
                                    app = app,
                                    appIconCache = appIconCache,
                                    iconSize = iconSize,
                                    showLabel = fixel.showDrawerLabels,
                                    visualStyle = fixel.toDrawerIconVisualStyle(
                                        packageName = app.packageName,
                                        labelTextScale = fixel.textScale,
                                        twoLineLabels = state.settings.twoLineLabels
                                    ),
                                    dragKey = "drawer_v_${app.componentKey}",
                                    hapticsEnabled = fixel.hapticFeedback,
                                    onAppClick = { onAppClick(app) },
                                    onAppClickWithBounds = onAppClickWithBounds?.let { cb ->
                                        { bounds -> cb(app, bounds) }
                                    },
                                    onAppLongClick = { onAppLongClick(app) },
                                    onLongPressChanged = { isIconLongPressActive = it },
                                    onPromoteDragToHome = { winPos ->
                                        dismissKeyboard()
                                        isDraggingToHome = true
                                        onStartDragToHome(app, winPos)
                                    },
                                    onDragMove = onDragToHomeMove,
                                    onDragEnd = { winPos ->
                                        isDraggingToHome = false
                                        onDragToHomeEnd(true, winPos)
                                    },
                                    onDragCancel = {
                                        isDraggingToHome = false
                                        onDragToHomeCancel()
                                    }
                                )
                            }
                        }

                        if (state.searchQuery.isNotBlank()) {
                            item(span = { GridItemSpan(cols) }) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, start = 4.dp, end = 4.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { onWebSearch(state.searchQuery) }
                                        .testTag("search_web_chip")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "Search ${fixel.searchProvider.displayName} for \"${state.searchQuery}\"",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // A-Z Fast Scroller Rail
                    if (fixel.fastScrollIndex && state.searchQuery.isBlank() && categoryApps.size > 10) {
                        Column(
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(24.dp)
                                .padding(vertical = 12.dp)
                                .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                                .pointerInput(letterIndexMap, letters) {
                                    detectVerticalDragGestures(
                                        onDragStart = { offset ->
                                            val idx = ((offset.y / railHeightPx) * letters.size)
                                                .toInt()
                                                .coerceIn(0, letters.lastIndex)
                                            val letter = letters[idx]
                                            activeScrubLetter = letter
                                            letterIndexMap[letter]?.let { targetIdx ->
                                                coroutineScope.launch {
                                                    gridState.scrollToItem(targetIdx)
                                                }
                                            }
                                        },
                                        onVerticalDrag = { change, _ ->
                                            val idx = ((change.position.y / railHeightPx) * letters.size)
                                                .toInt()
                                                .coerceIn(0, letters.lastIndex)
                                            val letter = letters[idx]
                                            if (activeScrubLetter != letter) {
                                                activeScrubLetter = letter
                                                letterIndexMap[letter]?.let { targetIdx ->
                                                    coroutineScope.launch {
                                                        gridState.scrollToItem(targetIdx)
                                                    }
                                                }
                                            }
                                        },
                                        onDragEnd = { activeScrubLetter = null },
                                        onDragCancel = { activeScrubLetter = null }
                                    )
                                }
                        ) {
                            letters.forEach { letter ->
                                val isActive = activeScrubLetter == letter
                                val isAvailable = letterIndexMap.containsKey(letter)
                                Text(
                                    text = letter,
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isActive -> MaterialTheme.colorScheme.primary
                                        isAvailable -> MaterialTheme.colorScheme.onSurfaceVariant
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                    }
                                )
                            }
                        }
                    }

                    val bubbleLetter = activeScrubLetter
                    if (bubbleLetter != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = bubbleLetter,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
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
private fun DrawerDraggableAppIcon(
    app: AppInfo,
    appIconCache: AppIconCache,
    iconSize: Dp,
    showLabel: Boolean,
    visualStyle: IconVisualStyle,
    dragKey: Any,
    hapticsEnabled: Boolean,
    onAppClick: () -> Unit,
    onAppClickWithBounds: ((android.graphics.Rect?) -> Unit)? = null,
    onAppLongClick: () -> Unit,
    onLongPressChanged: (Boolean) -> Unit,
    onPromoteDragToHome: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: (Offset) -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var promotedToDrag by remember(dragKey) { mutableStateOf(false) }

    AppIconItem(
        app = app,
        appIconCache = appIconCache,
        iconSize = iconSize,
        showLabel = showLabel,
        labelColor = MaterialTheme.colorScheme.onSurface,
        hasTextShadow = false,
        visualStyle = visualStyle,
        dragKey = dragKey,
        hapticsEnabled = hapticsEnabled,
        holdToDragReadyMs = com.example.ui.components.FixelGestureTimings.DRAWER_HOLD_TO_DRAG_READY_MS,
        holdToMenuMs = com.example.ui.components.FixelGestureTimings.DRAWER_HOLD_TO_MENU_MS,
        dragSlopDp = 12.dp,
        onClick = onAppClick,
        onClickWithBounds = onAppClickWithBounds,
        onLongClick = {
            onLongPressChanged(false)
            onAppLongClick()
        },
        onHoldReady = {
            promotedToDrag = false
            onLongPressChanged(true)
        },
        onHoldCancelled = {
            if (!promotedToDrag) {
                onLongPressChanged(false)
            }
        },
        onDragStart = { winPos ->
            promotedToDrag = true
            onLongPressChanged(true)
            onPromoteDragToHome(winPos)
        },
        onDragMove = { winPos ->
            if (promotedToDrag) {
                onDragMove(winPos)
            }
        },
        onDragEnd = { _, winPos ->
            onLongPressChanged(false)
            if (promotedToDrag) {
                promotedToDrag = false
                onDragEnd(winPos)
            }
        },
        onDragCancel = {
            onLongPressChanged(false)
            if (promotedToDrag) {
                promotedToDrag = false
                onDragCancel()
            }
        },
        modifier = modifier
    )
}
