package com.example.ui.components

import kotlin.math.min

data class HomeCellIconMetrics(
    val iconSizeDp: Float,
    val useCompactPadding: Boolean
)

/**
 * Computes the rendered icon size and padding mode inside a Home Workspace cell.
 * Preserves the full user-configured [requestedIconDp] across normal grids while gently
 * switching to compact vertical padding before ever shrinking the icon to avoid clipping.
 */
fun computeHomeCellIconMetrics(
    requestedIconDp: Float,
    cellWidthDp: Float,
    cellHeightDp: Float,
    showLabels: Boolean,
    twoLineLabels: Boolean,
    labelTextScale: Float = 1.0f
): HomeCellIconMetrics {
    val safeRequested = requestedIconDp.coerceIn(32f, 76f)
    val safeWidthMax = (cellWidthDp - 4f).coerceAtLeast(28f)

    val clampedScale = labelTextScale.coerceIn(0.85f, 2.00f)
    val textHeightDp = when {
        !showLabels -> 0f
        twoLineLabels -> 28f * clampedScale
        else -> 15f * clampedScale
    }

    // Normal AppIconItem padding: 4dp top + 4dp bottom + 5dp spacer (when label shown)
    val normalOverhead = 8f + (if (showLabels) 5f + textHeightDp else 0f)
    // Compact AppIconItem padding: 2dp top + 2dp bottom + 3dp spacer (when label shown)
    val compactOverhead = 4f + (if (showLabels) 3f + textHeightDp else 0f)

    val normalHeightMax = (cellHeightDp - normalOverhead).coerceAtLeast(28f)
    val compactHeightMax = (cellHeightDp - compactOverhead).coerceAtLeast(28f)

    val useCompact = safeRequested > normalHeightMax && compactHeightMax > normalHeightMax
    val heightMax = if (useCompact) compactHeightMax else normalHeightMax
    val fitted = min(safeRequested, min(safeWidthMax, heightMax)).coerceAtLeast(28f)

    return HomeCellIconMetrics(
        iconSizeDp = fitted,
        useCompactPadding = useCompact
    )
}

fun computeDockIconSizeDp(
    requestedHomeIconDp: Float,
    dockSlots: Int
): Float {
    val safeRequested = requestedHomeIconDp.coerceIn(32f, 76f)
    return if (dockSlots >= 6) min(safeRequested, 54f) else safeRequested
}

fun computeDrawerIconSizeDp(
    requestedDrawerIconDp: Float,
    drawerCols: Int
): Float {
    val safeRequested = requestedDrawerIconDp.coerceIn(32f, 76f)
    return if (drawerCols >= 6) min(safeRequested, 52f) else safeRequested
}
