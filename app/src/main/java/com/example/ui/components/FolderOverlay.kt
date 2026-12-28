package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppIconCache
import com.example.model.AdaptiveIconColorStyle
import com.example.model.AppInfo
import com.example.model.BuiltInIconPack
import com.example.model.FixelSettingsState
import com.example.model.FolderShape
import com.example.model.HomeFolderItem

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderIconCell(
    folder: HomeFolderItem,
    apps: List<AppInfo>,
    appIconCache: AppIconCache,
    iconSize: Dp,
    showLabel: Boolean,
    labelColor: Color,
    onClick: () -> Unit = {},
    onClickWithAnchor: ((FolderAnchorBounds?) -> Unit)? = null,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualStyle: IconVisualStyle = IconVisualStyle(),
    fixelSettings: FixelSettingsState = FixelSettingsState(),
    onDragStart: ((windowPos: Offset) -> Unit)? = null,
    onDragMove: ((windowPos: Offset) -> Unit)? = null,
    onDragEnd: ((didDrag: Boolean, windowPos: Offset) -> Unit)? = null,
    onDragCancel: (() -> Unit)? = null,
    hapticsEnabled: Boolean = true,
    compactPadding: Boolean = false
) {
    val haptics = rememberFixelHaptics(hapticsEnabled)
    val previewCap = if (fixelSettings.folderPreviewCount > 4) 9 else 4
    val previewSide = if (previewCap == 9) 3 else 2
    val previewApps = remember(apps, previewCap) { apps.take(previewCap) }
    var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val latestOnClick by rememberUpdatedState(onClick)
    val latestOnClickWithAnchor by rememberUpdatedState(onClickWithAnchor)
    val latestOnLongClick by rememberUpdatedState(onLongClick)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

    val handleTap: () -> Unit = {
        val anchor = layoutCoords?.takeIf { it.isAttached }?.let { coords ->
            val pos = coords.positionInWindow()
            FolderAnchorBounds(
                left = pos.x,
                top = pos.y,
                right = pos.x + coords.size.width.toFloat(),
                bottom = pos.y + coords.size.height.toFloat()
            )
        }
        if (latestOnClickWithAnchor != null) {
            latestOnClickWithAnchor?.invoke(anchor)
        } else {
            latestOnClick()
        }
    }

    val dragEnabled = onDragStart != null && onDragMove != null && onDragEnd != null
    val slopPx = with(LocalDensity.current) { 6.dp.toPx() }
    val gestureModifier = Modifier
        .clickable(onClick = handleTap)
        .pointerInput(folder.id, dragEnabled) {
            detectFixelItemGestures(
                dragEnabled = dragEnabled,
                dragSlopPx = slopPx,
                toWindowOffset = { local ->
                    layoutCoords?.takeIf { it.isAttached }?.localToWindow(local) ?: local
                },
                onOptionMenuHold = {
                    haptics.trigger(FixelHapticEvent.LONG_PRESS_HOME_ITEM)
                    latestOnLongClick()
                },
                onDragStart = { winPos ->
                    haptics.trigger(FixelHapticEvent.LONG_PRESS_HOME_ITEM)
                    latestOnDragStart?.invoke(winPos)
                },
                onDragMove = { winPos ->
                    latestOnDragMove?.invoke(winPos)
                },
                onDragEnd = { winPos ->
                    latestOnDragEnd?.invoke(true, winPos)
                },
                onDragCancel = {
                    latestOnDragCancel?.invoke()
                }
            )
        }

    val shape = remember(fixelSettings.folderShape, fixelSettings.folderCornerRadiusDp) {
        folderClosedIconShapeFor(fixelSettings.folderShape, fixelSettings.folderCornerRadiusDp)
    }
    val closedPalette = resolveFolderPalette(
        mode = fixelSettings.folderBackgroundMode,
        themeMode = fixelSettings.themeMode,
        systemInDarkTheme = isSystemInDarkTheme(),
        transparency = fixelSettings.folderTransparency.coerceAtMost(0.84f),
        folderStyle = fixelSettings.folderStyle
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .onGloballyPositioned { layoutCoords = it }
            .clip(RoundedCornerShape(14.dp))
            .then(gestureModifier)
            .padding(
                horizontal = if (compactPadding) 1.dp else 2.dp,
                vertical = if (compactPadding) 2.dp else 4.dp
            )
            .testTag("folder_icon_${folder.id}")
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(shape)
                .background(
                    if (visualStyle.themedIconsEnabled) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.84f)
                    } else {
                        closedPalette.surfaceColor
                    }
                )
                .then(
                    if (visualStyle.themedIconsEnabled) {
                        Modifier
                    } else {
                        Modifier.border(
                            width = 1.dp,
                            color = closedPalette.borderColor,
                            shape = shape
                        )
                    }
                )
                .padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            val cellMiniSize = (iconSize - if (previewSide == 3) 16.dp else 14.dp) / previewSide
            Column(
                verticalArrangement = Arrangement.spacedBy(if (previewSide == 3) 2.dp else 2.5.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (row in 0 until previewSide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(if (previewSide == 3) 2.dp else 2.5.dp)) {
                        for (col in 0 until previewSide) {
                            val app = previewApps.getOrNull(row * previewSide + col)
                            if (app != null) {
                                MiniFolderAppIcon(
                                    app = app,
                                    appIconCache = appIconCache,
                                    miniSize = cellMiniSize,
                                    visualStyle = fixelSettings.toHomeIconVisualStyle(
                                        packageName = app.packageName,
                                        labelTextScale = fixelSettings.textScale
                                    )
                                )
                            } else {
                                Spacer(modifier = Modifier.size(cellMiniSize))
                            }
                        }
                    }
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(if (compactPadding) 3.dp else 5.dp))
            Text(
                text = folder.title,
                maxLines = if (visualStyle.twoLineLabels) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                color = labelColor,
                style = TextStyle(
                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                    fontSize = (11.5f * visualStyle.labelTextScale).sp,
                    lineHeight = (13.5f * visualStyle.labelTextScale).sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.55f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MiniFolderAppIcon(
    app: AppInfo,
    appIconCache: AppIconCache,
    miniSize: Dp,
    visualStyle: IconVisualStyle
) {
    val useMonochromeGlyph = visualStyle.themedIconsEnabled ||
        visualStyle.iconPackId == BuiltInIconPack.MONOCHROME_INK.id ||
        visualStyle.iconPackId == "lawnicons"
    var bmp by remember(
        app.componentKey,
        visualStyle.iconPackId,
        visualStyle.iconShape,
        useMonochromeGlyph
    ) {
        mutableStateOf(
            appIconCache.getCachedAppIcon(
                componentKey = app.componentKey,
                sizePx = 96,
                iconPackId = visualStyle.iconPackId,
                monochromeForThemed = useMonochromeGlyph,
                iconShape = visualStyle.iconShape
            )
        )
    }
    LaunchedEffect(
        app.componentKey,
        visualStyle.iconPackId,
        visualStyle.iconShape,
        useMonochromeGlyph
    ) {
        if (bmp == null) {
            bmp = appIconCache.loadAppIcon(
                componentKey = app.componentKey,
                packageName = app.packageName,
                activityName = app.activityName,
                sizePx = 96,
                iconPackId = visualStyle.iconPackId,
                monochromeForThemed = useMonochromeGlyph,
                iconShape = visualStyle.iconShape
            )
        }
    }

    val shape = remember(visualStyle.iconShape) { iconShapeFor(visualStyle.iconShape) }
    val bgColor = if (useMonochromeGlyph) {
        when (visualStyle.adaptiveColorStyle) {
            AdaptiveIconColorStyle.WALLPAPER_TONAL -> MaterialTheme.colorScheme.primaryContainer
            AdaptiveIconColorStyle.VIBRANT_PIXEL -> MaterialTheme.colorScheme.primary
            AdaptiveIconColorStyle.MONOCHROME -> MaterialTheme.colorScheme.surfaceContainerHighest
        }
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    }
    val tintColor = when (visualStyle.adaptiveColorStyle) {
        AdaptiveIconColorStyle.WALLPAPER_TONAL -> MaterialTheme.colorScheme.onPrimaryContainer
        AdaptiveIconColorStyle.VIBRANT_PIXEL -> MaterialTheme.colorScheme.onPrimary
        AdaptiveIconColorStyle.MONOCHROME -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier
            .size(miniSize)
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bmp
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = null,
                colorFilter = if (useMonochromeGlyph) ColorFilter.tint(tintColor) else null,
                modifier = if (useMonochromeGlyph) Modifier.fillMaxSize(0.70f) else Modifier.fillMaxSize(),
                contentScale = if (useMonochromeGlyph) ContentScale.Fit else ContentScale.Crop
            )
        }
    }
}

@Composable
fun ExpandedFolderOverlay(
    folder: HomeFolderItem,
    apps: List<AppInfo>,
    appIconCache: AppIconCache,
    visualStyle: IconVisualStyle = IconVisualStyle(),
    fixelSettings: FixelSettingsState = FixelSettingsState(),
    anchorBounds: FolderAnchorBounds? = null,
    bottomReserveDp: Dp = 96.dp,
    bounceProgress: Float = 1f,
    onDismiss: () -> Unit,
    onRenameFolder: (String) -> Unit,
    onReorderApp: (componentKey: String, targetIndex: Int) -> Unit = { _, _ -> },
    onRemoveAppFromFolder: (AppInfo) -> Unit = {},
    onStartDragToHome: ((app: AppInfo, windowPos: Offset) -> Unit)? = null,
    onDragToHomeMove: ((windowPos: Offset) -> Unit)? = null,
    onDragToHomeEnd: ((commit: Boolean, windowPos: Offset) -> Unit)? = null,
    onDragToHomeCancel: (() -> Unit)? = null,
    isHandedOffToHomeExternal: Boolean = false,
    onAppClick: (AppInfo) -> Unit,
    onAppClickWithBounds: ((AppInfo, android.graphics.Rect?) -> Unit)? = null,
    onAppLongClick: (AppInfo) -> Unit
) {
    var titleText by remember(folder.id) { mutableStateOf(folder.title) }
    var committedTitle by remember(folder.id) { mutableStateOf(folder.title) }
    val latestTitleText by rememberUpdatedState(titleText)
    val latestOnRenameFolder by rememberUpdatedState(onRenameFolder)
    val focusManager = LocalFocusManager.current

    fun commitFolderTitle() {
        val next = latestTitleText.trim()
        if (next != committedTitle) {
            committedTitle = next
            latestOnRenameFolder(next)
        }
    }

    DisposableEffect(folder.id) {
        onDispose {
            commitFolderTitle()
        }
    }

    val density = LocalDensity.current
    val folderLabelScale = (fixelSettings.textScale * if (fixelSettings.folderFullScreen) 0.90f else 0.85f)
        .coerceIn(0.72f, 1.80f)
    val layoutSpec = remember(
        apps.size,
        fixelSettings.folderColumns,
        fixelSettings.folderRows,
        fixelSettings.folderIconSizeDp,
        fixelSettings.showFolderLabels,
        fixelSettings.folderShape,
        fixelSettings.folderFullScreen,
        folderLabelScale,
        visualStyle.twoLineLabels
    ) {
        computeFolderGridLayoutSpec(
            appCount = apps.size,
            configuredColumns = fixelSettings.folderColumns,
            configuredMaxRows = fixelSettings.folderRows,
            folderIconSizeDp = fixelSettings.folderIconSizeDp,
            showLabels = fixelSettings.showFolderLabels,
            shape = fixelSettings.folderShape,
            isFullScreen = fixelSettings.folderFullScreen,
            labelTextScale = folderLabelScale,
            twoLineLabels = visualStyle.twoLineLabels
        )
    }
    val effectiveColumns = layoutSpec.effectiveColumns
    val compactIconDp = layoutSpec.compactIconDp
    val cardWidthDp = layoutSpec.cardWidthDp.dp
    val headerChromeDp = layoutSpec.headerChromeDp.dp
    val innerPadH = layoutSpec.innerPadHDp.dp
    val innerPadV = layoutSpec.innerPadVDp.dp
    val gridSpacingDp = layoutSpec.gridSpacingDp.dp
    val estimatedGridHeightDp = layoutSpec.estimatedGridHeightDp.dp
    val estimatedCardHeightDp = layoutSpec.estimatedCardHeightDp.dp

    val palette = resolveFolderPalette(
        mode = fixelSettings.folderBackgroundMode,
        themeMode = fixelSettings.themeMode,
        systemInDarkTheme = isSystemInDarkTheme(),
        transparency = fixelSettings.folderTransparency,
        folderStyle = fixelSettings.folderStyle
    )
    val cardShape = remember(fixelSettings.folderShape, fixelSettings.folderCornerRadiusDp) {
        folderCardShapeFor(fixelSettings.folderShape, fixelSettings.folderCornerRadiusDp)
    }
    val animatedScale = (0.28f + 0.72f * bounceProgress).coerceAtLeast(0.01f)
    val animatedAlpha = (bounceProgress * 1.85f).coerceIn(0f, 1f)
    val backdropColor = if (fixelSettings.folderFullScreen) {
        palette.surfaceColor.copy(alpha = palette.surfaceColor.alpha.coerceAtLeast(0.94f))
    } else {
        Color.Black.copy(alpha = 0.36f * animatedAlpha)
    }

    var containerWindowTopLeft by remember { mutableStateOf(Offset.Zero) }
    var folderCardWindowBounds by remember(folder.id) { mutableStateOf<FolderAnchorBounds?>(null) }
    var removePillWindowRect by remember(folder.id) { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var draggingApp by remember(folder.id) { mutableStateOf<AppInfo?>(null) }
    var dragWindowPos by remember(folder.id) { mutableStateOf(Offset.Zero) }
    var handedOffToHome by remember(folder.id) { mutableStateOf(false) }
    val pullUpThresholdPx = remember(density) { with(density) { 32.dp.toPx() } }
    val minTopReachPx = remember(density) { with(density) { 48.dp.toPx() } }
    val visuallyHandedOff = handedOffToHome || isHandedOffToHomeExternal
    val canDragToHome = onStartDragToHome != null &&
        onDragToHomeMove != null &&
        onDragToHomeEnd != null

    val latestOnStartDragToHome by rememberUpdatedState(onStartDragToHome)
    val latestOnDragToHomeMove by rememberUpdatedState(onDragToHomeMove)
    val latestOnDragToHomeEnd by rememberUpdatedState(onDragToHomeEnd)
    val latestOnDragToHomeCancel by rememberUpdatedState(onDragToHomeCancel)

    fun isEjectToHomePosition(winPos: Offset): Boolean {
        val overPill = removePillWindowRect?.contains(winPos) == true
        return shouldEjectFolderAppToHome(
            pointerY = winPos.y,
            cardBounds = folderCardWindowBounds,
            containerTopY = containerWindowTopLeft.y,
            pullUpThresholdPx = pullUpThresholdPx,
            minTopReachPx = minTopReachPx,
            overExitPill = overPill
        )
    }

    val isExitTarget = draggingApp != null && !visuallyHandedOff && isEjectToHomePosition(dragWindowPos)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = if (visuallyHandedOff) 0f else 1f
            }
            .background(if (visuallyHandedOff) Color.Transparent else backdropColor)
            .clickable(
                enabled = !visuallyHandedOff,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    commitFolderTitle()
                    onDismiss()
                }
            )
            .pointerInput(folder.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { containerWindowTopLeft = it.positionInWindow() }
        ) {
            val containerWidthPx = with(density) { maxWidth.toPx() }
            val containerHeightPx = with(density) { maxHeight.toPx() }
            val safePadPx = with(density) { 12.dp.toPx() }
            val clampedBottomReserveDp = bottomReserveDp
                .coerceAtMost(maxHeight * 0.34f)
                .coerceAtLeast(14.dp)
            val bottomReservePx = with(density) { clampedBottomReserveDp.toPx() }
            val safeBottomPx = (containerHeightPx - bottomReservePx).coerceAtLeast(safePadPx + 140f)
            val safeRightPx = (containerWidthPx - safePadPx).coerceAtLeast(safePadPx + 140f)
            val usableWidthDp = with(density) { (safeRightPx - safePadPx).toDp() }
            val actualCardWidthDp = cardWidthDp.coerceAtMost(usableWidthDp)
            val minCellAllowance = if (fixelSettings.folderFullScreen) 3f else 2f
            val availableGridWidthDp = (actualCardWidthDp.value - innerPadH.value * 2f).coerceAtLeast(72f)
            val maxSafeIconDp = (
                (availableGridWidthDp - (effectiveColumns - 1).coerceAtLeast(0) * gridSpacingDp.value) /
                    effectiveColumns - minCellAllowance
                ).coerceAtLeast(24f)
            val resolvedCompactIconDp = minOf(compactIconDp, maxSafeIconDp)
            val resolvedGridWidthDp = (
                effectiveColumns * (resolvedCompactIconDp + minCellAllowance) +
                    (effectiveColumns - 1).coerceAtLeast(0) * gridSpacingDp.value
                ).coerceAtMost(availableGridWidthDp).dp
            val cardWidthPx = with(density) { actualCardWidthDp.toPx() }
            val cardHeightPx = with(density) { estimatedCardHeightDp.toPx() }

            val localAnchor = anchorBounds?.let { win ->
                FolderAnchorBounds(
                    left = win.left - containerWindowTopLeft.x,
                    top = win.top - containerWindowTopLeft.y,
                    right = win.right - containerWindowTopLeft.x,
                    bottom = win.bottom - containerWindowTopLeft.y
                )
            }

            val placement = computeAnchoredFolderPlacement(
                containerWidthPx = containerWidthPx,
                containerHeightPx = containerHeightPx,
                safeLeftPx = safePadPx,
                safeTopPx = safePadPx,
                safeRightPx = safeRightPx,
                safeBottomPx = safeBottomPx,
                cardWidthPx = cardWidthPx,
                cardHeightPx = cardHeightPx,
                anchorBounds = localAnchor,
                downwardOffsetPx = 0f
            )
            val maxCardHeightDp = with(density) { placement.maxHeightPx.toDp() }.coerceAtLeast(140.dp)
            val maxGridHeightDp = (maxCardHeightDp - headerChromeDp).coerceAtLeast(72.dp)
            val popupOrigin = if (localAnchor != null && cardWidthPx > 0f && cardHeightPx > 0f) {
                val anchorCenterX = (localAnchor.left + localAnchor.right) * 0.5f
                val anchorCenterY = (localAnchor.top + localAnchor.bottom) * 0.5f
                val pivotX = ((anchorCenterX - placement.xPx) / cardWidthPx).coerceIn(0.05f, 0.95f)
                val pivotY = ((anchorCenterY - placement.yPx) / cardHeightPx).coerceIn(0.05f, 0.95f)
                TransformOrigin(pivotX, pivotY)
            } else {
                TransformOrigin.Center
            }

            if (fixelSettings.folderFullScreen) {
                Surface(
                    color = Color.Transparent,
                    shape = RectangleShape,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .offset { IntOffset(placement.xPx, placement.yPx) }
                        .width(actualCardWidthDp)
                        .heightIn(max = maxCardHeightDp)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInWindow()
                            folderCardWindowBounds = FolderAnchorBounds(
                                left = pos.x,
                                top = pos.y,
                                right = pos.x + coords.size.width.toFloat(),
                                bottom = pos.y + coords.size.height.toFloat()
                            )
                        }
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                            alpha = animatedAlpha
                            transformOrigin = popupOrigin
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("expanded_folder_overlay")
                ) {
                    ExpandedFolderContent(
                        folderId = folder.id,
                        titleText = titleText,
                        onTitleChange = {
                            titleText = it
                        },
                        onTitleDone = {
                            commitFolderTitle()
                            focusManager.clearFocus()
                        },
                        onClose = {
                            commitFolderTitle()
                            onDismiss()
                        },
                        apps = apps,
                        appIconCache = appIconCache,
                        fixelSettings = fixelSettings,
                        twoLineLabels = visualStyle.twoLineLabels,
                        folderLabelScale = folderLabelScale,
                        palette = palette,
                        effectiveColumns = effectiveColumns,
                        compactIconDp = resolvedCompactIconDp,
                        gridSpacingDp = gridSpacingDp,
                        innerPadH = innerPadH,
                        innerPadV = innerPadV,
                        preferredGridWidthDp = resolvedGridWidthDp,
                        maxGridHeightDp = minOf(estimatedGridHeightDp, maxGridHeightDp),
                        horizontalAnchor = placement.horizontalAnchor,
                        draggingAppKey = draggingApp?.componentKey,
                        suppressDropHighlight = isExitTarget || visuallyHandedOff,
                        onStartDragApp = { app, winPos ->
                            handedOffToHome = false
                            draggingApp = app
                            dragWindowPos = winPos
                        },
                        onMoveDragApp = { winPos ->
                            dragWindowPos = winPos
                            val active = draggingApp
                            if (active != null && canDragToHome) {
                                if (!handedOffToHome && isEjectToHomePosition(winPos)) {
                                    handedOffToHome = true
                                    removePillWindowRect = null
                                    commitFolderTitle()
                                    latestOnStartDragToHome?.invoke(active, winPos)
                                } else if (handedOffToHome) {
                                    latestOnDragToHomeMove?.invoke(winPos)
                                }
                            }
                        },
                        onFinishDragApp = { app, targetIndex, winPos ->
                            val wasHandedOff = handedOffToHome
                            val shouldRemove = !wasHandedOff && !canDragToHome && isEjectToHomePosition(winPos)
                            handedOffToHome = false
                            draggingApp = null
                            removePillWindowRect = null
                            if (wasHandedOff) {
                                latestOnDragToHomeEnd?.invoke(true, winPos)
                            } else if (shouldRemove) {
                                onRemoveAppFromFolder(app)
                            } else if (targetIndex != null) {
                                onReorderApp(app.componentKey, targetIndex)
                            }
                        },
                        onCancelDragApp = {
                            val wasHandedOff = handedOffToHome
                            handedOffToHome = false
                            draggingApp = null
                            removePillWindowRect = null
                            if (wasHandedOff) {
                                latestOnDragToHomeCancel?.invoke()
                            }
                        },
                        onAppClick = onAppClick,
                        onAppClickWithBounds = onAppClickWithBounds,
                        onAppLongClick = onAppLongClick
                    )
                }
            } else {
                Surface(
                    color = palette.surfaceColor,
                    shape = cardShape,
                    tonalElevation = if (fixelSettings.folderStyle == "Minimal Outline") 0.dp else 8.dp,
                    shadowElevation = if (fixelSettings.folderStyle == "Minimal Outline") 0.dp else 8.dp,
                    modifier = Modifier
                        .offset { IntOffset(placement.xPx, placement.yPx) }
                        .width(actualCardWidthDp)
                        .heightIn(max = maxCardHeightDp)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInWindow()
                            folderCardWindowBounds = FolderAnchorBounds(
                                left = pos.x,
                                top = pos.y,
                                right = pos.x + coords.size.width.toFloat(),
                                bottom = pos.y + coords.size.height.toFloat()
                            )
                        }
                        .border(
                            width = if (fixelSettings.folderStyle == "Minimal Outline") 1.5.dp else 1.dp,
                            color = palette.borderColor,
                            shape = cardShape
                        )
                        .graphicsLayer {
                            scaleX = animatedScale
                            scaleY = animatedScale
                            alpha = animatedAlpha
                            transformOrigin = popupOrigin
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("expanded_folder_overlay")
                ) {
                    ExpandedFolderContent(
                        folderId = folder.id,
                        titleText = titleText,
                        onTitleChange = {
                            titleText = it
                        },
                        onTitleDone = {
                            commitFolderTitle()
                            focusManager.clearFocus()
                        },
                        onClose = {
                            commitFolderTitle()
                            onDismiss()
                        },
                        apps = apps,
                        appIconCache = appIconCache,
                        fixelSettings = fixelSettings,
                        twoLineLabels = visualStyle.twoLineLabels,
                        folderLabelScale = folderLabelScale,
                        palette = palette,
                        effectiveColumns = effectiveColumns,
                        compactIconDp = resolvedCompactIconDp,
                        gridSpacingDp = gridSpacingDp,
                        innerPadH = innerPadH,
                        innerPadV = innerPadV,
                        preferredGridWidthDp = resolvedGridWidthDp,
                        maxGridHeightDp = minOf(estimatedGridHeightDp, maxGridHeightDp),
                        horizontalAnchor = placement.horizontalAnchor,
                        draggingAppKey = draggingApp?.componentKey,
                        suppressDropHighlight = isExitTarget || visuallyHandedOff,
                        onStartDragApp = { app, winPos ->
                            handedOffToHome = false
                            draggingApp = app
                            dragWindowPos = winPos
                        },
                        onMoveDragApp = { winPos ->
                            dragWindowPos = winPos
                            val active = draggingApp
                            if (active != null && canDragToHome) {
                                if (!handedOffToHome && isEjectToHomePosition(winPos)) {
                                    handedOffToHome = true
                                    removePillWindowRect = null
                                    commitFolderTitle()
                                    latestOnStartDragToHome?.invoke(active, winPos)
                                } else if (handedOffToHome) {
                                    latestOnDragToHomeMove?.invoke(winPos)
                                }
                            }
                        },
                        onFinishDragApp = { app, targetIndex, winPos ->
                            val wasHandedOff = handedOffToHome
                            val shouldRemove = !wasHandedOff && !canDragToHome && isEjectToHomePosition(winPos)
                            handedOffToHome = false
                            draggingApp = null
                            removePillWindowRect = null
                            if (wasHandedOff) {
                                latestOnDragToHomeEnd?.invoke(true, winPos)
                            } else if (shouldRemove) {
                                onRemoveAppFromFolder(app)
                            } else if (targetIndex != null) {
                                onReorderApp(app.componentKey, targetIndex)
                            }
                        },
                        onCancelDragApp = {
                            val wasHandedOff = handedOffToHome
                            handedOffToHome = false
                            draggingApp = null
                            removePillWindowRect = null
                            if (wasHandedOff) {
                                latestOnDragToHomeCancel?.invoke()
                            }
                        },
                        onAppClick = onAppClick,
                        onAppClickWithBounds = onAppClickWithBounds,
                        onAppLongClick = onAppLongClick
                    )
                }
            }

            if (draggingApp != null && !visuallyHandedOff) {
                Surface(
                    shape = CircleShape,
                    color = if (isExitTarget) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
                    },
                    border = BorderStroke(
                        width = if (isExitTarget) 1.5.dp else 1.dp,
                        color = if (isExitTarget) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInWindow()
                            removePillWindowRect = androidx.compose.ui.geometry.Rect(
                                left = pos.x,
                                top = pos.y,
                                right = pos.x + coords.size.width.toFloat(),
                                bottom = pos.y + coords.size.height.toFloat()
                            )
                        }
                        .testTag("folder_remove_drop_zone")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = if (canDragToHome) Icons.Rounded.Home else Icons.Rounded.DeleteOutline,
                            contentDescription = "Move to Home",
                            tint = if (isExitTarget) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (canDragToHome) {
                                if (isExitTarget) "Move to Home" else "Drag up to move to Home"
                            } else if (isExitTarget) {
                                "Release to remove from folder"
                            } else {
                                "Drag up to remove"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isExitTarget) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }

            // Floating drag preview for in-folder reordering before Home hand-off
            val floatingApp = draggingApp
            if (floatingApp != null && !visuallyHandedOff) {
                val previewBoxDp = (resolvedCompactIconDp + 16f).dp
                val previewSizePx = with(density) { previewBoxDp.toPx() }
                val localOffset = dragWindowPos - containerWindowTopLeft
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (localOffset.x - previewSizePx * 0.5f).toInt(),
                                y = (localOffset.y - previewSizePx * 0.55f).toInt()
                            )
                        }
                        .size(previewBoxDp)
                        .graphicsLayer {
                            scaleX = 1.12f
                            scaleY = 1.12f
                        }
                ) {
                    AppIconItem(
                        app = floatingApp,
                        appIconCache = appIconCache,
                        iconSize = resolvedCompactIconDp.dp,
                        showLabel = false,
                        labelColor = palette.contentColor,
                        hasTextShadow = false,
                        visualStyle = fixelSettings.toHomeIconVisualStyle(
                            packageName = floatingApp.packageName,
                            labelTextScale = fixelSettings.textScale
                        ),
                        onClick = {},
                        onLongClick = {}
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedFolderContent(
    folderId: String,
    titleText: String,
    onTitleChange: (String) -> Unit,
    onTitleDone: () -> Unit = {},
    onClose: () -> Unit,
    apps: List<AppInfo>,
    appIconCache: AppIconCache,
    fixelSettings: FixelSettingsState,
    twoLineLabels: Boolean,
    folderLabelScale: Float,
    palette: ResolvedFolderPalette,
    effectiveColumns: Int,
    compactIconDp: Float,
    gridSpacingDp: Dp,
    innerPadH: Dp,
    innerPadV: Dp,
    preferredGridWidthDp: Dp,
    maxGridHeightDp: Dp,
    horizontalAnchor: FolderHorizontalAnchor = FolderHorizontalAnchor.CENTER,
    draggingAppKey: String?,
    suppressDropHighlight: Boolean = false,
    onStartDragApp: (AppInfo, Offset) -> Unit,
    onMoveDragApp: (Offset) -> Unit,
    onFinishDragApp: (AppInfo, Int?, Offset) -> Unit,
    onCancelDragApp: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppClickWithBounds: ((AppInfo, android.graphics.Rect?) -> Unit)? = null,
    onAppLongClick: (AppInfo) -> Unit
) {
    val itemWindowRects = remember(folderId) { androidx.compose.runtime.mutableStateMapOf<Int, androidx.compose.ui.geometry.Rect>() }
    var hoveredTargetIndex by remember(folderId) { mutableStateOf<Int?>(null) }
    val latestApps by rememberUpdatedState(apps)

    fun resolveHoveredIndex(winPos: Offset): Int? {
        itemWindowRects.entries.firstOrNull { (idx, rect) ->
            idx in latestApps.indices && rect.contains(winPos)
        }?.let { return it.key }
        return itemWindowRects.entries
            .filter { it.key in latestApps.indices }
            .minByOrNull { (_, rect) ->
                val dx = winPos.x - rect.center.x
                val dy = winPos.y - rect.center.y
                dx * dx + dy * dy
            }?.key
    }

    val contentHorizontalAlignment = when (horizontalAnchor) {
        FolderHorizontalAnchor.START -> Alignment.Start
        FolderHorizontalAnchor.END -> Alignment.End
        FolderHorizontalAnchor.CENTER -> Alignment.CenterHorizontally
    }
    val titleBoxAlignment = when (horizontalAnchor) {
        FolderHorizontalAnchor.START -> Alignment.CenterStart
        FolderHorizontalAnchor.END -> Alignment.CenterEnd
        FolderHorizontalAnchor.CENTER -> Alignment.Center
    }
    val titleTextAlign = when (horizontalAnchor) {
        FolderHorizontalAnchor.START -> TextAlign.Start
        FolderHorizontalAnchor.END -> TextAlign.End
        FolderHorizontalAnchor.CENTER -> TextAlign.Center
    }

    Column(
        modifier = Modifier.padding(horizontal = innerPadH, vertical = innerPadV),
        horizontalAlignment = contentHorizontalAlignment
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val titleTextStyle = MaterialTheme.typography.titleLarge.copy(
                color = palette.contentColor,
                fontWeight = FontWeight.Bold,
                fontSize = if (fixelSettings.folderFullScreen) 20.sp else 18.sp,
                textAlign = titleTextAlign
            )
            BasicTextField(
                value = titleText,
                onValueChange = onTitleChange,
                singleLine = true,
                textStyle = titleTextStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onTitleDone() }),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = titleBoxAlignment
                    ) {
                        if (titleText.isEmpty()) {
                            Text(
                                text = "Folder name",
                                style = titleTextStyle.copy(
                                    color = palette.contentColor.copy(alpha = 0.45f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 6.dp, end = 6.dp)
                    .testTag("folder_title_input")
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("folder_close_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(palette.contentColor.copy(alpha = 0.08f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close folder",
                        tint = palette.contentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (fixelSettings.folderFullScreen) 10.dp else 8.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(effectiveColumns),
            userScrollEnabled = draggingAppKey == null,
            contentPadding = PaddingValues(bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(gridSpacingDp),
            horizontalArrangement = Arrangement.spacedBy(gridSpacingDp),
            modifier = Modifier
                .width(preferredGridWidthDp)
                .weight(1f, fill = false)
                .heightIn(min = 52.dp, max = maxGridHeightDp)
        ) {
            items(
                count = apps.size,
                key = { index -> apps[index].componentKey }
            ) { index ->
                val app = apps[index]
                val isDraggingThis = draggingAppKey == app.componentKey
                val isDropHovered = draggingAppKey != null &&
                    !suppressDropHighlight &&
                    !isDraggingThis &&
                    hoveredTargetIndex == index
                Box(
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInWindow()
                            itemWindowRects[index] = androidx.compose.ui.geometry.Rect(
                                left = pos.x,
                                top = pos.y,
                                right = pos.x + coords.size.width.toFloat(),
                                bottom = pos.y + coords.size.height.toFloat()
                            )
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (isDropHovered) {
                                Modifier
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                            } else {
                                Modifier
                            }
                        )
                        .graphicsLayer {
                            alpha = if (isDraggingThis) 0.15f else 1f
                        }
                ) {
                    AppIconItem(
                        app = app,
                        appIconCache = appIconCache,
                        iconSize = compactIconDp.dp,
                        showLabel = fixelSettings.showFolderLabels,
                        labelColor = palette.contentColor,
                        hasTextShadow = false,
                        visualStyle = fixelSettings.toHomeIconVisualStyle(
                            packageName = app.packageName,
                            labelTextScale = folderLabelScale,
                            twoLineLabels = twoLineLabels
                        ),
                        dragKey = "${folderId}_${app.componentKey}",
                        onDragStart = { winPos ->
                            hoveredTargetIndex = index
                            onStartDragApp(app, winPos)
                        },
                        onDragMove = { winPos ->
                            hoveredTargetIndex = resolveHoveredIndex(winPos)
                            onMoveDragApp(winPos)
                        },
                        onDragEnd = { didDrag, winPos ->
                            val resolved = if (didDrag) resolveHoveredIndex(winPos) ?: hoveredTargetIndex else null
                            hoveredTargetIndex = null
                            onFinishDragApp(app, resolved, winPos)
                        },
                        onDragCancel = {
                            hoveredTargetIndex = null
                            onCancelDragApp()
                        },
                        hapticsEnabled = fixelSettings.hapticFeedback,
                        onClick = { onAppClick(app) },
                        onClickWithBounds = onAppClickWithBounds?.let { cb ->
                            { bounds -> cb(app, bounds) }
                        },
                        onLongClick = { onAppLongClick(app) },
                        compactPadding = true,
                        labelSpacingDp = 2.dp
                    )
                }
            }
        }
    }
}
