package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppIconCache
import com.example.model.AdaptiveIconColorStyle
import com.example.model.AppInfo
import com.example.model.BuiltInIconPack
import com.example.model.FixelSettingsState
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
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualStyle: IconVisualStyle = IconVisualStyle(),
    fixelSettings: FixelSettingsState = FixelSettingsState(),
    onDragStart: ((windowPos: Offset) -> Unit)? = null,
    onDragMove: ((windowPos: Offset) -> Unit)? = null,
    onDragEnd: ((didDrag: Boolean, windowPos: Offset) -> Unit)? = null,
    onDragCancel: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    val previewCap = if (fixelSettings.folderPreviewCount > 4) 9 else 4
    val previewSide = if (previewCap == 9) 3 else 2
    val previewApps = remember(apps, previewCap) { apps.take(previewCap) }
    var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val latestOnLongClick by rememberUpdatedState(onLongClick)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

    val gestureModifier = if (onDragStart != null && onDragMove != null && onDragEnd != null) {
        Modifier
            .clickable(onClick = onClick)
            .pointerInput(folder.id) {
                var didDrag = false
                var lastPos = Offset.Zero
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        didDrag = false
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val winPos = layoutCoords?.localToWindow(localOffset) ?: localOffset
                        lastPos = winPos
                        latestOnDragStart?.invoke(winPos)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        didDrag = true
                        val winPos = layoutCoords?.localToWindow(change.position) ?: change.position
                        lastPos = winPos
                        latestOnDragMove?.invoke(winPos)
                    },
                    onDragEnd = {
                        latestOnDragEnd?.invoke(didDrag, lastPos)
                        if (!didDrag) {
                            latestOnLongClick()
                        }
                    },
                    onDragCancel = {
                        latestOnDragCancel?.invoke()
                    }
                )
            }
    } else {
        Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            }
        )
    }

    val shape = remember(visualStyle.iconShape) { iconShapeFor(visualStyle.iconShape) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .onGloballyPositioned { layoutCoords = it }
            .clip(RoundedCornerShape(14.dp))
            .then(gestureModifier)
            .padding(horizontal = 2.dp, vertical = 4.dp)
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
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                    }
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    shape = shape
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
                                    visualStyle = fixelSettings.toHomeIconVisualStyle(app.packageName)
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
            Spacer(modifier = Modifier.height(5.dp))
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
    val bmp by produceState<ImageBitmap?>(
        initialValue = null,
        app.componentKey,
        visualStyle.iconPackId,
        useMonochromeGlyph
    ) {
        value = appIconCache.loadAppIcon(
            componentKey = app.componentKey,
            packageName = app.packageName,
            activityName = app.activityName,
            sizePx = 96,
            iconPackId = visualStyle.iconPackId,
            monochromeForThemed = useMonochromeGlyph
        )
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
    bounceProgress: Float = 1f,
    onDismiss: () -> Unit,
    onRenameFolder: (String) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit
) {
    var titleText by remember(folder.id, folder.title) { mutableStateOf(folder.title) }
    val effectiveColumns = fixelSettings.folderColumns.coerceIn(2, 4)
        .let { configured -> if (apps.size in 2..configured) apps.size else configured }
    val maxVisibleRows = fixelSettings.folderRows.coerceIn(2, 4)
    val rowCount = ((apps.size + effectiveColumns - 1) / effectiveColumns).coerceIn(1, maxVisibleRows)
    val compactIconDp = fixelSettings.folderIconSizeDp.coerceIn(34f, 48f)
    val rowHeightDp = (compactIconDp + if (fixelSettings.showFolderLabels) 26f else 10f).toInt()
    val maxCardWidth = when (effectiveColumns) {
        2 -> 166.dp
        3 -> 220.dp
        else -> 268.dp
    }
    val clampedAlpha = bounceProgress.coerceIn(0f, 1f)
    val animatedScale = (0.84f + 0.16f * bounceProgress).coerceAtLeast(0.78f)
    val cardCorner = when (fixelSettings.folderStyle) {
        "Glass Pill" -> 30.dp
        "Minimal Outline" -> 20.dp
        else -> 24.dp
    }
    val surfaceColor = when (fixelSettings.folderStyle) {
        "Solid Surface" -> MaterialTheme.colorScheme.surface.copy(alpha = 0.99f)
        "Minimal Outline" -> MaterialTheme.colorScheme.surface.copy(alpha = fixelSettings.folderTransparency)
        else -> Color(fixelSettings.folderBackgroundHex).copy(alpha = fixelSettings.folderTransparency)
    }
    val contentColor = if (fixelSettings.folderStyle == "Solid Surface" || fixelSettings.folderStyle == "Minimal Outline") {
        MaterialTheme.colorScheme.onSurface
    } else if (fixelSettings.folderBackgroundHex == 0xFF232723L) {
        Color.White
    } else {
        Color(0xFF171A17)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f * clampedAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    onRenameFolder(titleText)
                    onDismiss()
                }
            )
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = androidx.compose.ui.BiasAlignment(0f, 0.24f)
    ) {
        Surface(
            color = surfaceColor,
            shape = RoundedCornerShape(cardCorner),
            tonalElevation = if (fixelSettings.folderStyle == "Minimal Outline") 0.dp else 8.dp,
            shadowElevation = (14f * clampedAlpha).dp,
            modifier = Modifier
                .widthIn(max = maxCardWidth)
                .fillMaxWidth()
                .then(
                    if (fixelSettings.folderStyle == "Minimal Outline") {
                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(cardCorner))
                    } else {
                        Modifier
                    }
                )
                .graphicsLayer {
                    scaleX = animatedScale
                    scaleY = animatedScale
                    alpha = (clampedAlpha * 1.45f).coerceIn(0f, 1f)
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("expanded_folder_overlay")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = titleText,
                        onValueChange = {
                            titleText = it
                            onRenameFolder(it)
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            color = contentColor,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp)
                            .testTag("folder_title_input")
                    )
                    IconButton(
                        onClick = {
                            onRenameFolder(titleText)
                            onDismiss()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close folder",
                            tint = contentColor.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(effectiveColumns),
                    contentPadding = PaddingValues(0.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.height((rowHeightDp * rowCount).dp)
                ) {
                    items(apps, key = { it.componentKey }) { app ->
                        AppIconItem(
                            app = app,
                            appIconCache = appIconCache,
                            iconSize = compactIconDp.dp,
                            showLabel = fixelSettings.showFolderLabels,
                            labelColor = contentColor,
                            hasTextShadow = false,
                            visualStyle = fixelSettings.toHomeIconVisualStyle(app.packageName),
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) },
                            compactPadding = true
                        )
                    }
                }
            }
        }
    }
}
