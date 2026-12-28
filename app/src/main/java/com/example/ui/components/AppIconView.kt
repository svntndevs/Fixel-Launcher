package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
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
import com.example.model.IconShapeOption
import com.example.model.LauncherSettings
import com.example.model.resolveIconPackId
import com.example.model.toLegacyShapeOption
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

data class IconVisualStyle(
    val iconPackId: String = "fixel_adaptive",
    val iconShape: IconShapeOption = IconShapeOption.CIRCLE,
    val themedIconsEnabled: Boolean = false,
    val adaptiveIcons: Boolean = true,
    val adaptiveColorStyle: AdaptiveIconColorStyle = AdaptiveIconColorStyle.WALLPAPER_TONAL,
    val labelTextScale: Float = 1.0f,
    val twoLineLabels: Boolean = false
)

fun FixelSettingsState.toHomeIconVisualStyle(
    packageName: String? = null,
    labelTextScale: Float = textScale,
    twoLineLabels: Boolean = false
): IconVisualStyle = IconVisualStyle(
    iconPackId = if (packageName != null) resolveIconPackId(packageName, this) else activeIconPackId,
    iconShape = iconShape.toLegacyShapeOption(),
    themedIconsEnabled = monochromeThemedIcons,
    adaptiveIcons = adaptiveIcons,
    adaptiveColorStyle = if (dynamicColors) AdaptiveIconColorStyle.WALLPAPER_TONAL else AdaptiveIconColorStyle.VIBRANT_PIXEL,
    labelTextScale = labelTextScale,
    twoLineLabels = twoLineLabels
)

fun FixelSettingsState.toDrawerIconVisualStyle(
    packageName: String? = null,
    labelTextScale: Float = textScale,
    twoLineLabels: Boolean = false
): IconVisualStyle = IconVisualStyle(
    iconPackId = if (packageName != null) resolveIconPackId(packageName, this) else activeIconPackId,
    iconShape = iconShape.toLegacyShapeOption(),
    themedIconsEnabled = monochromeThemedIcons,
    adaptiveIcons = adaptiveIcons,
    adaptiveColorStyle = if (dynamicColors) AdaptiveIconColorStyle.WALLPAPER_TONAL else AdaptiveIconColorStyle.VIBRANT_PIXEL,
    labelTextScale = labelTextScale,
    twoLineLabels = twoLineLabels
)

fun LauncherSettings.toHomeIconVisualStyle(): IconVisualStyle = IconVisualStyle(
    iconPackId = selectedIconPackId,
    iconShape = iconShape,
    themedIconsEnabled = themedIconsEnabled,
    adaptiveIcons = true,
    adaptiveColorStyle = adaptiveColorStyle,
    labelTextScale = labelTextScale,
    twoLineLabels = twoLineLabels
)

fun LauncherSettings.toDrawerIconVisualStyle(): IconVisualStyle = IconVisualStyle(
    iconPackId = selectedIconPackId,
    iconShape = iconShape,
    themedIconsEnabled = themedIconsEnabled && themedIconsInDrawer,
    adaptiveIcons = true,
    adaptiveColorStyle = adaptiveColorStyle,
    labelTextScale = labelTextScale,
    twoLineLabels = twoLineLabels
)

private val SquircleShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = 0.08f
    moveTo(w * 0.5f, 0f)
    cubicTo(w * (1f - c), 0f, w, h * c, w, h * 0.5f)
    cubicTo(w, h * (1f - c), w * (1f - c), h, w * 0.5f, h)
    cubicTo(w * c, h, 0f, h * (1f - c), 0f, h * 0.5f)
    cubicTo(0f, h * c, w * c, 0f, w * 0.5f, 0f)
    close()
}

private val HexagonShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = min(cx, cy)
    for (i in 0 until 6) {
        val angle = (PI / 3.0) * i - (PI / 2.0)
        val x = (cx + r * cos(angle)).toFloat()
        val y = (cy + r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun iconShapeFor(option: IconShapeOption): Shape = when (option) {
    IconShapeOption.SYSTEM -> RoundedCornerShape(percent = 24)
    IconShapeOption.CIRCLE -> CircleShape
    IconShapeOption.SQUIRCLE -> SquircleShape
    IconShapeOption.ROUNDED_SQUARE -> RoundedCornerShape(percent = 24)
    IconShapeOption.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 14
    )
    IconShapeOption.PEBBLE -> RoundedCornerShape(
        topStartPercent = 44,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 34
    )
    IconShapeOption.HEXAGON -> HexagonShape
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconItem(
    app: AppInfo,
    appIconCache: AppIconCache,
    iconSize: Dp,
    showLabel: Boolean,
    labelColor: Color,
    hasTextShadow: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualStyle: IconVisualStyle = IconVisualStyle(),
    dragKey: Any? = app.componentKey,
    onDragStart: ((windowPos: Offset) -> Unit)? = null,
    onDragMove: ((windowPos: Offset) -> Unit)? = null,
    onDragEnd: ((didDrag: Boolean, windowPos: Offset) -> Unit)? = null,
    onDragCancel: (() -> Unit)? = null,
    onHoldReady: (() -> Unit)? = null,
    onHoldCancelled: (() -> Unit)? = null,
    holdToDragReadyMs: Long = FixelGestureTimings.DEFAULT_HOLD_TO_DRAG_READY_MS,
    holdToMenuMs: Long = FixelGestureTimings.DEFAULT_HOLD_TO_MENU_MS,
    dragSlopDp: Dp = 6.dp,
    compactPadding: Boolean = false,
    labelSpacingDp: Dp? = null,
    hapticsEnabled: Boolean = true,
    onClickWithBounds: ((android.graphics.Rect?) -> Unit)? = null
) {
    val haptics = rememberFixelHaptics(hapticsEnabled)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 850f),
        label = "iconPressScale"
    )
    var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val useMonochromeGlyph = visualStyle.themedIconsEnabled ||
        visualStyle.iconPackId == BuiltInIconPack.MONOCHROME_INK.id ||
        visualStyle.iconPackId == "lawnicons"

    var bitmapState by remember(
        app.componentKey,
        visualStyle.iconPackId,
        visualStyle.iconShape,
        useMonochromeGlyph
    ) {
        mutableStateOf(
            appIconCache.getCachedAppIcon(
                componentKey = app.componentKey,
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
        if (bitmapState == null) {
            bitmapState = appIconCache.loadAppIcon(
                componentKey = app.componentKey,
                packageName = app.packageName,
                activityName = app.activityName,
                iconPackId = visualStyle.iconPackId,
                monochromeForThemed = useMonochromeGlyph,
                iconShape = visualStyle.iconShape
            )
        }
    }

    val latestOnClick by rememberUpdatedState(onClick)
    val latestOnClickWithBounds by rememberUpdatedState(onClickWithBounds)
    val latestOnLongClick by rememberUpdatedState(onLongClick)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)
    val latestOnHoldReady by rememberUpdatedState(onHoldReady)
    val latestOnHoldCancelled by rememberUpdatedState(onHoldCancelled)

    fun invokeTap() {
        val cb = latestOnClickWithBounds
        if (cb != null) {
            val coords = layoutCoords?.takeIf { it.isAttached }
            val bounds = coords?.let {
                val pos = it.positionInWindow()
                android.graphics.Rect(
                    pos.x.toInt(),
                    pos.y.toInt(),
                    (pos.x + it.size.width).toInt(),
                    (pos.y + it.size.height).toInt()
                )
            }
            cb(bounds)
        } else {
            latestOnClick()
        }
    }

    val dragEnabled = onDragStart != null && onDragMove != null && onDragEnd != null
    val slopPx = with(androidx.compose.ui.platform.LocalDensity.current) { dragSlopDp.toPx() }
    val gestureModifier = Modifier
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = ::invokeTap
        )
        .pointerInput(dragKey, dragEnabled, holdToDragReadyMs, holdToMenuMs, slopPx) {
            detectFixelItemGestures(
                dragEnabled = dragEnabled,
                holdToDragReadyMs = holdToDragReadyMs,
                holdToMenuMs = holdToMenuMs,
                dragSlopPx = slopPx,
                toWindowOffset = { local ->
                    layoutCoords?.takeIf { it.isAttached }?.localToWindow(local) ?: local
                },
                onHoldReady = {
                    latestOnHoldReady?.invoke()
                },
                onHoldCancelled = {
                    latestOnHoldCancelled?.invoke()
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

    val isExternalPack = visualStyle.iconPackId.startsWith(com.example.model.CUSTOM_ICON_DRAWABLE_PREFIX) ||
        (
            !visualStyle.iconPackId.startsWith("builtin:") &&
                visualStyle.iconPackId !in setOf(
                    "system_default",
                    "fixel_adaptive",
                    "lawnicons",
                    "delta_minimal",
                    "borealis",
                    "pix_material"
                )
            )

    val isSystemShape = visualStyle.iconShape == IconShapeOption.SYSTEM
    val shape = remember(visualStyle.iconShape, isExternalPack, useMonochromeGlyph) {
        when {
            isSystemShape && !useMonochromeGlyph -> RoundedCornerShape(0.dp)
            isExternalPack && !useMonochromeGlyph -> RoundedCornerShape(0.dp)
            else -> iconShapeFor(visualStyle.iconShape)
        }
    }
    val themedContainerColor: Color
    val themedGlyphColor: Color
    if (useMonochromeGlyph) {
        val style = if (!visualStyle.themedIconsEnabled &&
            (visualStyle.iconPackId == BuiltInIconPack.MONOCHROME_INK.id || visualStyle.iconPackId == "lawnicons")
        ) {
            AdaptiveIconColorStyle.MONOCHROME
        } else {
            visualStyle.adaptiveColorStyle
        }
        when (style) {
            AdaptiveIconColorStyle.WALLPAPER_TONAL -> {
                themedContainerColor = MaterialTheme.colorScheme.primaryContainer
                themedGlyphColor = MaterialTheme.colorScheme.onPrimaryContainer
            }
            AdaptiveIconColorStyle.VIBRANT_PIXEL -> {
                themedContainerColor = MaterialTheme.colorScheme.primary
                themedGlyphColor = MaterialTheme.colorScheme.onPrimary
            }
            AdaptiveIconColorStyle.MONOCHROME -> {
                themedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                themedGlyphColor = MaterialTheme.colorScheme.onSurface
            }
        }
    } else if (isExternalPack || isSystemShape) {
        themedContainerColor = Color.Transparent
        themedGlyphColor = MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        themedContainerColor = when (visualStyle.iconPackId) {
            BuiltInIconPack.PASTEL_PILLOW.id, "delta_minimal" ->
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.88f)
            BuiltInIconPack.OBSIDIAN_GLASS.id, "borealis" ->
                MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.90f)
            "pix_material" ->
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
            "fixel_adaptive" ->
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
            else ->
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
        }
        themedGlyphColor = MaterialTheme.colorScheme.onPrimaryContainer
    }

    val borderModifier = when {
        useMonochromeGlyph -> Modifier
        isExternalPack || isSystemShape -> Modifier
        visualStyle.iconPackId == BuiltInIconPack.OBSIDIAN_GLASS.id || visualStyle.iconPackId == "borealis" -> Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            shape = shape
        )
        visualStyle.iconPackId == BuiltInIconPack.PASTEL_PILLOW.id || visualStyle.iconPackId == "delta_minimal" -> Modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.12f),
            shape = shape
        )
        else -> Modifier
    }

    val innerContentModifier = when {
        useMonochromeGlyph -> Modifier.fillMaxSize(0.68f)
        isExternalPack || isSystemShape -> Modifier.fillMaxSize()
        visualStyle.iconPackId == BuiltInIconPack.PASTEL_PILLOW.id ||
            visualStyle.iconPackId == BuiltInIconPack.OBSIDIAN_GLASS.id ||
            visualStyle.iconPackId == "delta_minimal" ||
            visualStyle.iconPackId == "borealis" ->
            Modifier
                .fillMaxSize(0.76f)
                .clip(shape)
        else -> Modifier
            .fillMaxSize()
            .clip(shape)
    }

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
            .testTag("app_icon_${app.packageName}")
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val effectiveIconSize = if (maxWidth.value.isFinite() && maxWidth > 0.dp) {
                minOf(iconSize, maxWidth)
            } else {
                iconSize
            }
            Box(
                modifier = Modifier
                    .size(effectiveIconSize)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .let { if ((isExternalPack || isSystemShape) && !useMonochromeGlyph) it else it.clip(shape) }
                    .background(themedContainerColor)
                    .then(borderModifier),
                contentAlignment = Alignment.Center
            ) {
                val bmp = bitmapState
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = app.label,
                        colorFilter = if (useMonochromeGlyph) ColorFilter.tint(themedGlyphColor) else null,
                        modifier = innerContentModifier,
                        contentScale = if (useMonochromeGlyph || isExternalPack) ContentScale.Fit else ContentScale.Crop
                    )
                } else {
                    Text(
                        text = app.label.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = themedGlyphColor
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(labelSpacingDp ?: if (compactPadding) 3.dp else 5.dp))
            val fontSize = (11.5f * visualStyle.labelTextScale).sp
            Text(
                text = app.label,
                maxLines = if (visualStyle.twoLineLabels) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                color = labelColor,
                style = TextStyle(
                    fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                    fontSize = fontSize,
                    lineHeight = (13.5f * visualStyle.labelTextScale).sp,
                    fontWeight = FontWeight.Medium,
                    shadow = if (hasTextShadow) {
                        Shadow(
                            color = Color.Black.copy(alpha = 0.55f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    } else {
                        null
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
