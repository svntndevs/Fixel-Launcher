package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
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
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val themedIconsEnabled: Boolean = false,
    val adaptiveIcons: Boolean = true,
    val adaptiveColorStyle: AdaptiveIconColorStyle = AdaptiveIconColorStyle.WALLPAPER_TONAL,
    val labelTextScale: Float = 1.0f,
    val twoLineLabels: Boolean = false
)

fun FixelSettingsState.toHomeIconVisualStyle(packageName: String? = null): IconVisualStyle = IconVisualStyle(
    iconPackId = if (packageName != null) resolveIconPackId(packageName, this) else activeIconPackId,
    iconShape = iconShape.toLegacyShapeOption(),
    themedIconsEnabled = monochromeThemedIcons,
    adaptiveIcons = adaptiveIcons,
    adaptiveColorStyle = if (dynamicColors) AdaptiveIconColorStyle.WALLPAPER_TONAL else AdaptiveIconColorStyle.VIBRANT_PIXEL,
    labelTextScale = 1.0f,
    twoLineLabels = false
)

fun FixelSettingsState.toDrawerIconVisualStyle(packageName: String? = null): IconVisualStyle = IconVisualStyle(
    iconPackId = if (packageName != null) resolveIconPackId(packageName, this) else activeIconPackId,
    iconShape = iconShape.toLegacyShapeOption(),
    themedIconsEnabled = monochromeThemedIcons,
    adaptiveIcons = adaptiveIcons,
    adaptiveColorStyle = if (dynamicColors) AdaptiveIconColorStyle.WALLPAPER_TONAL else AdaptiveIconColorStyle.VIBRANT_PIXEL,
    labelTextScale = 1.0f,
    twoLineLabels = false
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
    compactPadding: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "iconPressScale"
    )
    var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val useMonochromeGlyph = visualStyle.themedIconsEnabled ||
        visualStyle.iconPackId == BuiltInIconPack.MONOCHROME_INK.id ||
        visualStyle.iconPackId == "lawnicons"

    val bitmapState by produceState<ImageBitmap?>(
        initialValue = null,
        app.componentKey,
        visualStyle.iconPackId,
        useMonochromeGlyph
    ) {
        value = appIconCache.loadAppIcon(
            componentKey = app.componentKey,
            packageName = app.packageName,
            activityName = app.activityName,
            iconPackId = visualStyle.iconPackId,
            monochromeForThemed = useMonochromeGlyph
        )
    }

    val latestOnLongClick by rememberUpdatedState(onLongClick)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

    val gestureModifier = if (onDragStart != null && onDragMove != null && onDragEnd != null) {
        val slopPx = with(androidx.compose.ui.platform.LocalDensity.current) { 6.dp.toPx() }
        Modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .pointerInput(dragKey) {
                var didDrag = false
                var startWinPos = Offset.Zero
                var lastPos = Offset.Zero
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        didDrag = false
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val winPos = layoutCoords?.localToWindow(localOffset) ?: localOffset
                        startWinPos = winPos
                        lastPos = winPos
                        latestOnDragStart?.invoke(winPos)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val winPos = layoutCoords?.localToWindow(change.position) ?: change.position
                        lastPos = winPos
                        if (!didDrag && (winPos - startWinPos).getDistance() >= slopPx) {
                            didDrag = true
                        }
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
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongClick()
            }
        )
    }

    val isExternalPack = !visualStyle.iconPackId.startsWith("builtin:") &&
        visualStyle.iconPackId !in setOf(
        "system_default",
        "fixel_adaptive",
        "lawnicons",
        "delta_minimal",
        "borealis",
        "pix_material"
    )

    val shape = remember(visualStyle.iconShape, visualStyle.adaptiveIcons, isExternalPack, useMonochromeGlyph) {
        when {
            isExternalPack && !useMonochromeGlyph -> RoundedCornerShape(0.dp)
            visualStyle.adaptiveIcons -> iconShapeFor(visualStyle.iconShape)
            else -> RoundedCornerShape(10.dp)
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
    } else if (isExternalPack) {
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
        useMonochromeGlyph -> Modifier.border(
            width = 0.75.dp,
            color = themedGlyphColor.copy(alpha = 0.14f),
            shape = shape
        )
        isExternalPack -> Modifier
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
        isExternalPack -> Modifier.fillMaxSize()
        visualStyle.iconPackId == BuiltInIconPack.PASTEL_PILLOW.id ||
            visualStyle.iconPackId == BuiltInIconPack.OBSIDIAN_GLASS.id ||
            visualStyle.iconPackId == "delta_minimal" ||
            visualStyle.iconPackId == "borealis" ->
            Modifier
                .fillMaxSize(0.76f)
                .clip(shape)
        visualStyle.iconPackId == BuiltInIconPack.PIXEL_CLASSIC.id ||
            visualStyle.iconPackId == "fixel_adaptive" ||
            visualStyle.iconPackId == "pix_material" ->
            Modifier
                .fillMaxSize(0.92f)
                .clip(shape)
        else -> Modifier.fillMaxSize()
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
        Box(
            modifier = Modifier
                .size(iconSize)
                .scale(pressScale)
                .let { if (isExternalPack && !useMonochromeGlyph) it else it.clip(shape) }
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

        if (showLabel) {
            Spacer(modifier = Modifier.height(if (compactPadding) 3.dp else 5.dp))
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
