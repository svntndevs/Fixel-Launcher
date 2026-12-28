package com.example.ui.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.model.FolderBackgroundMode
import com.example.model.FolderShape
import com.example.model.ThemeMode
import kotlin.math.roundToInt

data class FolderAnchorBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

enum class FolderHorizontalAnchor {
    START,
    CENTER,
    END
}

data class AnchoredFolderPlacement(
    val xPx: Int,
    val yPx: Int,
    val maxHeightPx: Int,
    val horizontalAnchor: FolderHorizontalAnchor = FolderHorizontalAnchor.CENTER
)

fun computeAnchoredFolderPlacement(
    containerWidthPx: Float,
    containerHeightPx: Float,
    safeLeftPx: Float,
    safeTopPx: Float,
    safeRightPx: Float,
    safeBottomPx: Float,
    cardWidthPx: Float,
    cardHeightPx: Float,
    anchorBounds: FolderAnchorBounds?,
    downwardOffsetPx: Float = 0f
): AnchoredFolderPlacement {
    val usableLeft = safeLeftPx.coerceIn(0f, containerWidthPx)
    val usableRight = safeRightPx.coerceIn(usableLeft + 1f, containerWidthPx.coerceAtLeast(usableLeft + 1f))
    val usableTop = safeTopPx.coerceIn(0f, containerHeightPx)
    val usableBottom = safeBottomPx.coerceIn(usableTop + 1f, containerHeightPx.coerceAtLeast(usableTop + 1f))
    val usableWidth = (usableRight - usableLeft).coerceAtLeast(1f)
    val usableHeight = (usableBottom - usableTop).coerceAtLeast(1f)

    val effectiveWidth = cardWidthPx.coerceIn(1f, usableWidth)
    val effectiveHeight = cardHeightPx.coerceIn(1f, usableHeight)

    val rawX: Float
    val rawY: Float
    val horizontalAnchor: FolderHorizontalAnchor

    if (anchorBounds != null) {
        val anchorCenterX = (anchorBounds.left + anchorBounds.right) * 0.5f
        val relativeX = ((anchorCenterX - usableLeft) / usableWidth).coerceIn(0f, 1f)
        horizontalAnchor = when {
            relativeX < 0.44f -> FolderHorizontalAnchor.START
            relativeX > 0.56f -> FolderHorizontalAnchor.END
            else -> FolderHorizontalAnchor.CENTER
        }
        rawX = when (horizontalAnchor) {
            FolderHorizontalAnchor.START -> anchorBounds.left
            FolderHorizontalAnchor.END -> anchorBounds.right - effectiveWidth
            FolderHorizontalAnchor.CENTER -> anchorCenterX - effectiveWidth * 0.5f
        }
        val anchorMidY = (anchorBounds.top + anchorBounds.bottom) * 0.5f
        val anchorY = anchorMidY - effectiveHeight * 0.58f + downwardOffsetPx
        val middleY = usableTop + (usableHeight - effectiveHeight) * 0.45f
        rawY = anchorY * 0.65f + middleY * 0.35f
    } else {
        horizontalAnchor = FolderHorizontalAnchor.CENTER
        rawX = usableLeft + (usableWidth - effectiveWidth) * 0.5f
        rawY = usableTop + (usableHeight - effectiveHeight) * 0.40f
    }

    val maxX = (usableRight - effectiveWidth).coerceAtLeast(usableLeft)
    val maxY = (usableBottom - effectiveHeight).coerceAtLeast(usableTop)

    return AnchoredFolderPlacement(
        xPx = rawX.coerceIn(usableLeft, maxX).roundToInt(),
        yPx = rawY.coerceIn(usableTop, maxY).roundToInt(),
        maxHeightPx = usableHeight.roundToInt(),
        horizontalAnchor = horizontalAnchor
    )
}

enum class FolderScreenCorner {
    TOP_START,
    TOP_END,
    BOTTOM_START,
    BOTTOM_END
}

fun computeFullScreenFolderCorner(
    containerWidthPx: Float,
    containerHeightPx: Float,
    anchorBounds: FolderAnchorBounds?
): FolderScreenCorner {
    if (anchorBounds == null || containerWidthPx <= 0f || containerHeightPx <= 0f) {
        return FolderScreenCorner.BOTTOM_START
    }
    val centerX = (anchorBounds.left + anchorBounds.right) * 0.5f
    val centerY = (anchorBounds.top + anchorBounds.bottom) * 0.5f
    val isRight = centerX >= containerWidthPx * 0.5f
    val isBottom = centerY >= containerHeightPx * 0.5f
    return when {
        !isBottom && !isRight -> FolderScreenCorner.TOP_START
        !isBottom && isRight -> FolderScreenCorner.TOP_END
        isBottom && !isRight -> FolderScreenCorner.BOTTOM_START
        else -> FolderScreenCorner.BOTTOM_END
    }
}

data class ResolvedFolderPalette(
    val isDark: Boolean,
    val surfaceColor: Color,
    val contentColor: Color,
    val secondaryContentColor: Color,
    val borderColor: Color
)

fun resolveFolderPalette(
    mode: FolderBackgroundMode,
    themeMode: ThemeMode,
    systemInDarkTheme: Boolean,
    transparency: Float,
    folderStyle: String
): ResolvedFolderPalette {
    val isDark = when (mode) {
        FolderBackgroundMode.LIGHT -> false
        FolderBackgroundMode.DARK -> true
        FolderBackgroundMode.SYSTEM -> when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> systemInDarkTheme
        }
    }

    val baseAlpha = when (folderStyle) {
        "Solid Surface" -> 0.99f
        else -> transparency.coerceIn(0.65f, 1.0f)
    }

    return if (isDark) {
        ResolvedFolderPalette(
            isDark = true,
            surfaceColor = Color(0xFF1E2220).copy(alpha = baseAlpha),
            contentColor = Color(0xFFF3F6F3),
            secondaryContentColor = Color(0xFFC4CEC7),
            borderColor = Color.White.copy(alpha = 0.14f)
        )
    } else {
        ResolvedFolderPalette(
            isDark = false,
            surfaceColor = Color(0xFFF4F7F4).copy(alpha = baseAlpha),
            contentColor = Color(0xFF171C18),
            secondaryContentColor = Color(0xFF4B564E),
            borderColor = Color(0xFF171C18).copy(alpha = 0.10f)
        )
    }
}

private val FolderSquircleShape: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = 0.12f
    moveTo(w * 0.5f, 0f)
    cubicTo(w * (1f - c), 0f, w, h * c, w, h * 0.5f)
    cubicTo(w, h * (1f - c), w * (1f - c), h, w * 0.5f, h)
    cubicTo(w * c, h, 0f, h * (1f - c), 0f, h * 0.5f)
    cubicTo(0f, h * c, w * c, 0f, w * 0.5f, 0f)
    close()
}

fun defaultCornerRadiusForFolderShape(shape: FolderShape): Float = when (shape) {
    FolderShape.CIRCLE -> 44f
    FolderShape.SQUIRCLE -> 26f
    FolderShape.ROUNDED_SQUARE -> 24f
    FolderShape.SQUARE -> 4f
    FolderShape.ROUNDED_RECTANGLE -> 18f
}

fun folderClosedIconShapeFor(shape: FolderShape, cornerRadiusDp: Float = 24f): Shape = when (shape) {
    FolderShape.CIRCLE -> CircleShape
    FolderShape.SQUIRCLE -> FolderSquircleShape
    FolderShape.ROUNDED_SQUARE,
    FolderShape.SQUARE,
    FolderShape.ROUNDED_RECTANGLE -> RoundedCornerShape((cornerRadiusDp.coerceIn(0f, 44f) * 0.65f).dp)
}

fun folderCardShapeFor(shape: FolderShape, cornerRadiusDp: Float = 24f): Shape = when (shape) {
    FolderShape.SQUIRCLE -> if (kotlin.math.abs(cornerRadiusDp - 26f) < 1f) {
        FolderSquircleShape
    } else {
        RoundedCornerShape(cornerRadiusDp.coerceIn(0f, 44f).dp)
    }
    FolderShape.CIRCLE,
    FolderShape.ROUNDED_SQUARE,
    FolderShape.SQUARE,
    FolderShape.ROUNDED_RECTANGLE -> RoundedCornerShape(cornerRadiusDp.coerceIn(0f, 44f).dp)
}

data class FolderGridLayoutSpec(
    val effectiveColumns: Int,
    val rowCount: Int,
    val compactIconDp: Float,
    val gridSpacingDp: Float,
    val cellWidthDp: Float,
    val rowHeightDp: Float,
    val innerPadHDp: Float,
    val innerPadVDp: Float,
    val gridWidthDp: Float,
    val cardWidthDp: Float,
    val headerChromeDp: Float,
    val estimatedGridHeightDp: Float,
    val estimatedCardHeightDp: Float
)

fun computeFolderGridLayoutSpec(
    appCount: Int,
    configuredColumns: Int,
    configuredMaxRows: Int,
    folderIconSizeDp: Float,
    showLabels: Boolean,
    shape: FolderShape,
    isFullScreen: Boolean,
    labelTextScale: Float = 1.0f,
    twoLineLabels: Boolean = false
): FolderGridLayoutSpec {
    val safeConfiguredCols = configuredColumns.coerceIn(2, 5)
    val effectiveColumns = if (appCount in 1 until safeConfiguredCols) {
        appCount.coerceAtLeast(2)
    } else {
        safeConfiguredCols
    }
    val maxVisibleRows = configuredMaxRows.coerceIn(2, 5)
    val rowCount = ((appCount + effectiveColumns - 1) / effectiveColumns).coerceIn(1, maxVisibleRows)
    val compactIconDp = if (isFullScreen) {
        folderIconSizeDp.coerceIn(32f, 56f)
    } else {
        (folderIconSizeDp * 0.85f).coerceIn(28f, 44f)
    }
    val gridSpacingDp = if (isFullScreen) 1.5f else 1f
    val cellWidthDp = compactIconDp + if (isFullScreen) 3f else 2f
    val clampedLabelScale = labelTextScale.coerceIn(0.72f, 1.80f)
    val labelLinesFactor = if (twoLineLabels) 2f else 1f
    val rowHeightDp = compactIconDp + if (showLabels) {
        4f + 2f + 15.0f * clampedLabelScale * labelLinesFactor
    } else {
        4f
    }
    val innerPadHDp = when {
        isFullScreen -> 8f
        shape == FolderShape.CIRCLE -> 12f
        else -> 8f
    }
    val innerPadVDp = when {
        isFullScreen -> 6f
        shape == FolderShape.CIRCLE -> 12f
        else -> 6f
    }
    val gridWidthDp = effectiveColumns * cellWidthDp + (effectiveColumns - 1).coerceAtLeast(0) * gridSpacingDp
    val minCardWidthForTitleDp = if (isFullScreen) 232f else 220f
    val cardWidthDp = maxOf(gridWidthDp + innerPadHDp * 2f, minCardWidthForTitleDp)
    val headerChromeDp = when {
        isFullScreen -> 70f
        shape == FolderShape.CIRCLE -> 80f
        else -> 66f
    }
    val estimatedGridHeightDp = rowHeightDp * rowCount + (rowCount - 1).coerceAtLeast(0) * gridSpacingDp + 4f
    val estimatedCardHeightDp = headerChromeDp + estimatedGridHeightDp

    return FolderGridLayoutSpec(
        effectiveColumns = effectiveColumns,
        rowCount = rowCount,
        compactIconDp = compactIconDp,
        gridSpacingDp = gridSpacingDp,
        cellWidthDp = cellWidthDp,
        rowHeightDp = rowHeightDp,
        innerPadHDp = innerPadHDp,
        innerPadVDp = innerPadVDp,
        gridWidthDp = gridWidthDp,
        cardWidthDp = cardWidthDp,
        headerChromeDp = headerChromeDp,
        estimatedGridHeightDp = estimatedGridHeightDp,
        estimatedCardHeightDp = estimatedCardHeightDp
    )
}

fun isPointerOutsideFolderBounds(
    pointerX: Float,
    pointerY: Float,
    bounds: FolderAnchorBounds?,
    slopPx: Float = 0f
): Boolean {
    if (bounds == null) return false
    val safeSlop = slopPx.coerceAtLeast(0f)
    return pointerX < bounds.left - safeSlop ||
        pointerX > bounds.right + safeSlop ||
        pointerY < bounds.top - safeSlop ||
        pointerY > bounds.bottom + safeSlop
}

/**
 * Returns true once the user drags an app far enough upward above the folder card
 * (or into the top drag-out pill) so normal reordering inside the folder stays undisturbed.
 */
fun shouldEjectFolderAppToHome(
    pointerY: Float,
    cardBounds: FolderAnchorBounds?,
    containerTopY: Float,
    pullUpThresholdPx: Float,
    minTopReachPx: Float,
    overExitPill: Boolean = false
): Boolean {
    if (overExitPill) return true
    if (cardBounds == null) return false
    val triggerY = maxOf(
        containerTopY + minTopReachPx.coerceAtLeast(0f),
        cardBounds.top - pullUpThresholdPx.coerceAtLeast(0f)
    )
    return pointerY < triggerY
}
