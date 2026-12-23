package com.example.ui.components

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.TwoFingerSwipeAction
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.math.roundToInt

suspend fun captureActivityWindowBitmap(activity: Activity?): Bitmap? {
    if (activity == null) return null
    val window = activity.window ?: return null
    val decorView = window.decorView
    val width = decorView.width
    val height = decorView.height
    if (width <= 0 || height <= 0) return null

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        return suspendCancellableCoroutine { cont ->
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            runCatching {
                PixelCopy.request(
                    window,
                    bitmap,
                    { result ->
                        if (cont.isActive) {
                            if (result == PixelCopy.SUCCESS) {
                                cont.resume(bitmap)
                            } else {
                                bitmap.recycle()
                                cont.resume(captureViewFallback(decorView, width, height))
                            }
                        }
                    },
                    Handler(Looper.getMainLooper())
                )
            }.onFailure {
                bitmap.recycle()
                if (cont.isActive) {
                    cont.resume(captureViewFallback(decorView, width, height))
                }
            }
        }
    }
    return captureViewFallback(decorView, width, height)
}

private fun captureViewFallback(view: android.view.View, width: Int, height: Int): Bitmap? {
    return runCatching {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        view.draw(canvas)
        bitmap
    }.getOrNull()
}

@Composable
fun ScreenLensOverlay(
    initialMode: TwoFingerSwipeAction,
    screenshot: Bitmap?,
    onSearchSelectionWithLens: (Bitmap?, RectF?) -> Unit,
    onTranslateSelection: (Bitmap?, RectF?, String?) -> Unit,
    onWebSearch: (String) -> Unit,
    onOpenSystemAssist: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeMode by remember(initialMode) {
        mutableStateOf(
            if (initialMode == TwoFingerSwipeAction.NONE) {
                TwoFingerSwipeAction.CIRCLE_TO_SEARCH
            } else {
                initialMode
            }
        )
    }
    var searchText by remember { mutableStateOf("") }
    val strokePoints = remember { mutableStateListOf<Offset>() }
    var selectedRectPx by remember { mutableStateOf<Rect?>(null) }

    val density = LocalDensity.current
    val infiniteTransition = rememberInfiniteTransition(label = "lens_aura")
    val auraShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_shift"
    )

    val googleColors = remember {
        listOf(
            Color(0xFF4285F4),
            Color(0xFFEA4335),
            Color(0xFFFBBC05),
            Color(0xFF34A853),
            Color(0xFF4285F4)
        )
    }

    val latestScreenshot by rememberUpdatedState(screenshot)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("screen_lens_overlay")
    ) {
        val canvasWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val canvasHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        // Frozen live screen snapshot underneath
        if (screenshot != null) {
            Image(
                bitmap = screenshot.asImageBitmap(),
                contentDescription = "Captured screen",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Interactive Circle / Tap Selection & Glowing Aura Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(canvasWidthPx, canvasHeightPx) {
                    detectTapGestures { tapOffset ->
                        val halfBox = with(density) { 64.dp.toPx() }
                        val left = (tapOffset.x - halfBox).coerceIn(0f, canvasWidthPx - 40f)
                        val top = (tapOffset.y - halfBox).coerceIn(0f, canvasHeightPx - 40f)
                        val right = (tapOffset.x + halfBox).coerceIn(left + 40f, canvasWidthPx)
                        val bottom = (tapOffset.y + halfBox).coerceIn(top + 40f, canvasHeightPx)
                        strokePoints.clear()
                        selectedRectPx = Rect(left, top, right, bottom)
                    }
                }
                .pointerInput(canvasWidthPx, canvasHeightPx) {
                    detectDragGestures(
                        onDragStart = { start ->
                            selectedRectPx = null
                            strokePoints.clear()
                            strokePoints.add(start)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            strokePoints.add(change.position)
                        },
                        onDragEnd = {
                            if (strokePoints.size >= 2) {
                                var minX = Float.MAX_VALUE
                                var minY = Float.MAX_VALUE
                                var maxX = Float.MIN_VALUE
                                var maxY = Float.MIN_VALUE
                                strokePoints.forEach { p ->
                                    if (p.x < minX) minX = p.x
                                    if (p.y < minY) minY = p.y
                                    if (p.x > maxX) maxX = p.x
                                    if (p.y > maxY) maxY = p.y
                                }
                                val pad = with(density) { 12.dp.toPx() }
                                val minSize = with(density) { 56.dp.toPx() }
                                val cx = (minX + maxX) / 2f
                                val cy = (minY + maxY) / 2f
                                val w = ((maxX - minX) + pad * 2f).coerceAtLeast(minSize)
                                val h = ((maxY - minY) + pad * 2f).coerceAtLeast(minSize)
                                val left = (cx - w / 2f).coerceIn(0f, canvasWidthPx - 40f)
                                val top = (cy - h / 2f).coerceIn(0f, canvasHeightPx - 40f)
                                val right = (cx + w / 2f).coerceIn(left + 40f, canvasWidthPx)
                                val bottom = (cy + h / 2f).coerceIn(top + 40f, canvasHeightPx)
                                selectedRectPx = Rect(left, top, right, bottom)
                            }
                        },
                        onDragCancel = {
                            strokePoints.clear()
                        }
                    )
                }
        ) {
            val rect = selectedRectPx
            if (rect != null) {
                val cutoutPath = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            rect = rect,
                            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                        )
                    )
                }
                clipPath(cutoutPath, clipOp = ClipOp.Difference) {
                    drawRect(color = Color.Black.copy(alpha = 0.50f))
                }
                drawRoundRect(
                    brush = Brush.linearGradient(googleColors),
                    topLeft = Offset(rect.left, rect.top),
                    size = Size(rect.width, rect.height),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = Stroke(width = 3.5.dp.toPx())
                )
            } else {
                drawRect(color = Color.Black.copy(alpha = 0.28f))
            }

            // Screen edge iridescent halo
            val edgeBrush = Brush.linearGradient(
                colors = googleColors,
                start = Offset(0f, size.height * auraShift),
                end = Offset(size.width, size.height * (1f - auraShift))
            )
            drawRoundRect(
                brush = edgeBrush,
                topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                size = Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                style = Stroke(width = 4.dp.toPx())
            )

            // Active finger scribble / circle stroke
            if (strokePoints.size > 1) {
                val fingerPath = Path().apply {
                    moveTo(strokePoints.first().x, strokePoints.first().y)
                    for (i in 1 until strokePoints.size) {
                        lineTo(strokePoints[i].x, strokePoints[i].y)
                    }
                }
                drawPath(
                    path = fingerPath,
                    brush = Brush.linearGradient(googleColors),
                    style = Stroke(
                        width = 8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

        // Top overlay header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Surface(
                color = Color(0xFF151922).copy(alpha = 0.84f),
                shape = CircleShape,
                tonalElevation = 6.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = when (activeMode) {
                            TwoFingerSwipeAction.TRANSLATE -> Icons.Rounded.Translate
                            TwoFingerSwipeAction.GOOGLE_LENS -> Icons.Rounded.CenterFocusStrong
                            else -> Icons.Rounded.AutoAwesome
                        },
                        contentDescription = null,
                        tint = Color(0xFF8AB4F8),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when (activeMode) {
                            TwoFingerSwipeAction.TRANSLATE -> "Circle or tap text to translate"
                            TwoFingerSwipeAction.GOOGLE_LENS -> "Circle area for Google Lens"
                            else -> "Circle or tap anything to search"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = Color(0xFF151922).copy(alpha = 0.84f),
                    shape = CircleShape,
                    modifier = Modifier.testTag("lens_system_assist_button")
                ) {
                    IconButton(onClick = onOpenSystemAssist, modifier = Modifier.size(42.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "System Assist",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    color = Color(0xFF151922).copy(alpha = 0.84f),
                    shape = CircleShape,
                    modifier = Modifier.testTag("lens_overlay_close_button")
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(42.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Circle to Search",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Contextual floating action bar for circled selection
        val activeSelection = selectedRectPx
        val normalizedSelection = remember(activeSelection, canvasWidthPx, canvasHeightPx) {
            activeSelection?.let { r ->
                RectF(
                    (r.left / canvasWidthPx).coerceIn(0f, 1f),
                    (r.top / canvasHeightPx).coerceIn(0f, 1f),
                    (r.right / canvasWidthPx).coerceIn(0f, 1f),
                    (r.bottom / canvasHeightPx).coerceIn(0f, 1f)
                )
            }
        }

        AnimatedVisibility(
            visible = activeSelection != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            if (activeSelection != null) {
                val placeBelow = activeSelection.bottom < canvasHeightPx * 0.68f
                val actionY = if (placeBelow) {
                    (activeSelection.bottom + with(density) { 12.dp.toPx() }).roundToInt()
                } else {
                    (activeSelection.top - with(density) { 64.dp.toPx() }).coerceAtLeast(with(density) { 76.dp.toPx() }).roundToInt()
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, actionY) },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = CircleShape,
                        shadowElevation = 10.dp,
                        tonalElevation = 6.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            if (activeMode == TwoFingerSwipeAction.TRANSLATE) {
                                Button(
                                    onClick = { onTranslateSelection(latestScreenshot, normalizedSelection, null) },
                                    modifier = Modifier.testTag("lens_action_translate_selection")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Translate,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Translate")
                                }
                                FilledTonalButton(
                                    onClick = { onSearchSelectionWithLens(latestScreenshot, normalizedSelection) },
                                    modifier = Modifier.testTag("lens_action_search_selection")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CenterFocusStrong,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Lens")
                                }
                            } else {
                                Button(
                                    onClick = { onSearchSelectionWithLens(latestScreenshot, normalizedSelection) },
                                    modifier = Modifier.testTag("lens_action_search_selection")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CenterFocusStrong,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Search with Lens")
                                }
                                FilledTonalButton(
                                    onClick = { onTranslateSelection(latestScreenshot, normalizedSelection, null) },
                                    modifier = Modifier.testTag("lens_action_translate_selection")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Translate,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Translate")
                                }
                            }
                            IconButton(
                                onClick = {
                                    selectedRectPx = null
                                    strokePoints.clear()
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear selection",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Floating Mode Selector + Google Search / Translate / Lens Pill
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    TwoFingerSwipeAction.CIRCLE_TO_SEARCH to "Circle to Search",
                    TwoFingerSwipeAction.GOOGLE_LENS to "Google Lens",
                    TwoFingerSwipeAction.TRANSLATE to "Translate"
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = activeMode == mode,
                        onClick = { activeMode = mode },
                        label = { Text(label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(0xFF151922).copy(alpha = 0.84f),
                            labelColor = Color.White,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("lens_mode_chip_${mode.name.lowercase()}")
                    )
                }
            }

            Surface(
                color = Color(0xFF1A1E29).copy(alpha = 0.94f),
                shape = CircleShape,
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Surface(
                        color = Color.White,
                        shape = CircleShape,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "G",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4285F4)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(modifier = Modifier.weight(1f)) {
                        if (searchText.isEmpty()) {
                            Text(
                                text = "Search, translate, or circle screen",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 15.sp
                            ),
                            cursorBrush = SolidColor(Color(0xFF8AB4F8)),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (searchText.isNotBlank()) {
                                        onWebSearch(searchText)
                                    } else {
                                        onSearchSelectionWithLens(latestScreenshot, normalizedSelection)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lens_search_input")
                        )
                    }

                    if (searchText.isNotBlank()) {
                        IconButton(
                            onClick = { onWebSearch(searchText) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search text",
                                tint = Color(0xFF8AB4F8)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            onTranslateSelection(
                                latestScreenshot,
                                normalizedSelection,
                                searchText.takeIf { it.isNotBlank() }
                            )
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("lens_bottom_translate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = "Translate screen",
                            tint = if (activeMode == TwoFingerSwipeAction.TRANSLATE) {
                                Color(0xFF8AB4F8)
                            } else {
                                Color.White
                            }
                        )
                    }

                    IconButton(
                        onClick = {
                            onSearchSelectionWithLens(latestScreenshot, normalizedSelection)
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("lens_bottom_google_lens_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Open Google Lens",
                            tint = if (activeMode == TwoFingerSwipeAction.GOOGLE_LENS) {
                                Color(0xFF8AB4F8)
                            } else {
                                Color.White
                            }
                        )
                    }
                }
            }
        }
    }
}
