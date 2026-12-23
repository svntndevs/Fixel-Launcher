package com.example.ui.components

import android.appwidget.AppWidgetHostView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ExternalWidgetHostManager
import com.example.model.BatteryStatus
import com.example.model.HomeExternalWidgetItem
import com.example.model.HomeWidgetItem
import com.example.model.WidgetType
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class WidgetResizeEdge {
    TOP,
    BOTTOM,
    LEFT,
    RIGHT
}

@Composable
fun ExternalAppWidgetCard(
    widget: HomeExternalWidgetItem,
    widgetHostManager: ExternalWidgetHostManager,
    widthDp: Int,
    heightDp: Int,
    isMovingMode: Boolean,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalMarginDp: Dp = 8.dp,
    verticalMarginDp: Dp = 8.dp,
    cornerRadiusDp: Dp = 24.dp
) {
    val isBound = remember(widget.appWidgetId, widget.providerPackage, widget.providerClass) {
        widgetHostManager.isWidgetBound(widget.appWidgetId)
    }
    val providerInfo = remember(widget.providerPackage, widget.providerClass) {
        widgetHostManager.getProviderInfo(widget.providerPackage, widget.providerClass)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = horizontalMarginDp, vertical = verticalMarginDp)
            .clip(RoundedCornerShape(cornerRadiusDp))
            .let { mod ->
                if (isMovingMode) {
                    mod.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(cornerRadiusDp)
                    )
                } else {
                    mod
                }
            }
            .testTag("external_widget_${widget.appWidgetId}")
    ) {
        if (isBound && providerInfo != null) {
            val paddedW = (widthDp - (horizontalMarginDp.value * 2).toInt()).coerceAtLeast(32)
            val paddedH = (heightDp - (verticalMarginDp.value * 2).toInt()).coerceAtLeast(32)
            androidx.compose.runtime.key(widget.appWidgetId) {
                AndroidView(
                    factory = { ctx ->
                        val container = FrameLayout(ctx).apply {
                            clipChildren = false
                            clipToPadding = false
                        }
                        val hostView = widgetHostManager.createHostView(
                            viewContext = ctx,
                            appWidgetId = widget.appWidgetId,
                            providerPackage = widget.providerPackage,
                            providerClass = widget.providerClass,
                            widthDp = paddedW,
                            heightDp = paddedH
                        )
                        if (hostView != null) {
                            (hostView.parent as? ViewGroup)?.removeView(hostView)
                            container.addView(
                                hostView,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                            container.tag = paddedW to paddedH
                        }
                        container
                    },
                    update = { container ->
                        val hostView = container.getChildAt(0) as? AppWidgetHostView ?: return@AndroidView
                        val targetSize = paddedW to paddedH
                        val lastSize = container.tag as? Pair<*, *>
                        if (lastSize != targetSize) {
                            container.tag = targetSize
                            widgetHostManager.updateHostViewSize(hostView, paddedW, paddedH)
                            hostView.requestLayout()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onRemoveClick() }
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                ) {
                    Text(
                        text = widget.label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Widget unavailable • Tap to remove",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun WidgetResizeOverlay(
    widgetId: String,
    spanCols: Int,
    spanRows: Int,
    widthDp: Dp,
    heightDp: Dp,
    isValidPlacement: Boolean,
    canReconfigure: Boolean,
    onEdgeDragStart: (WidgetResizeEdge, Offset) -> Unit,
    onEdgeDragMove: (WidgetResizeEdge, Offset) -> Unit,
    onEdgeDragEnd: () -> Unit,
    onEdgeDragCancel: () -> Unit,
    onMoveClick: () -> Unit,
    onReconfigureClick: (() -> Unit)?,
    onRemoveClick: () -> Unit,
    onDoneClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isValidPlacement) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }

    Box(modifier = modifier.size(width = widthDp, height = heightDp)) {
        // Padded Lawnchair-style resize frame matching the 6dp widget inset
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .border(
                    width = 2.5.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(22.dp)
                )
                .background(
                    color = borderColor.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(22.dp)
                )
        )

        // Compact span badge + Done pill placed neatly inside top-left / center so edges stay unobstructed
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            shape = CircleShape,
            shadowElevation = 6.dp,
            tonalElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.Center)
                .testTag("widget_resize_pill_$widgetId")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(onClick = onDoneClick)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${spanCols}×${spanRows}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = borderColor
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Done resizing",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // 4 Lawnchair-style edge handles positioned inside the padded cell border (48dp touch targets)
        ResizeEdgeHandle(
            edge = WidgetResizeEdge.TOP,
            widgetId = widgetId,
            color = borderColor,
            onDragStart = onEdgeDragStart,
            onDragMove = onEdgeDragMove,
            onDragEnd = onEdgeDragEnd,
            onDragCancel = onEdgeDragCancel,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-6).dp)
        )
        ResizeEdgeHandle(
            edge = WidgetResizeEdge.BOTTOM,
            widgetId = widgetId,
            color = borderColor,
            onDragStart = onEdgeDragStart,
            onDragMove = onEdgeDragMove,
            onDragEnd = onEdgeDragEnd,
            onDragCancel = onEdgeDragCancel,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 6.dp)
        )
        ResizeEdgeHandle(
            edge = WidgetResizeEdge.LEFT,
            widgetId = widgetId,
            color = borderColor,
            onDragStart = onEdgeDragStart,
            onDragMove = onEdgeDragMove,
            onDragEnd = onEdgeDragEnd,
            onDragCancel = onEdgeDragCancel,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-6).dp)
        )
        ResizeEdgeHandle(
            edge = WidgetResizeEdge.RIGHT,
            widgetId = widgetId,
            color = borderColor,
            onDragStart = onEdgeDragStart,
            onDragMove = onEdgeDragMove,
            onDragEnd = onEdgeDragEnd,
            onDragCancel = onEdgeDragCancel,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 6.dp)
        )
    }
}

@Composable
private fun ResizeEdgeHandle(
    edge: WidgetResizeEdge,
    widgetId: String,
    color: Color,
    onDragStart: (WidgetResizeEdge, Offset) -> Unit,
    onDragMove: (WidgetResizeEdge, Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestStart by rememberUpdatedState(onDragStart)
    val latestMove by rememberUpdatedState(onDragMove)
    val latestEnd by rememberUpdatedState(onDragEnd)
    val latestCancel by rememberUpdatedState(onDragCancel)

    Box(
        modifier = modifier
            .size(48.dp)
            .onGloballyPositioned { handleCoords = it }
            .pointerInput(widgetId, edge) {
                detectDragGestures(
                    onDragStart = { localOffset ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val winPos = handleCoords?.localToWindow(localOffset) ?: localOffset
                        latestStart(edge, winPos)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val winPos = handleCoords?.localToWindow(change.position) ?: change.position
                        latestMove(edge, winPos)
                    },
                    onDragEnd = { latestEnd() },
                    onDragCancel = { latestCancel() }
                )
            }
            .testTag("resize_handle_${edge.name.lowercase()}_$widgetId"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(3.dp, color, CircleShape)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeWidgetCard(
    widget: HomeWidgetItem,
    formattedTime: String,
    formattedTimeWithSeconds: String = formattedTime,
    formattedDate: String,
    batteryStatus: BatteryStatus,
    quickNoteText: String,
    clockShowWeather: Boolean = true,
    clockShowDate: Boolean = true,
    clockShowSeconds: Boolean = false,
    onEditNoteClick: () -> Unit,
    onClockClick: (() -> Unit)? = null,
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onSoundClick: () -> Unit,
    onRemoveWidget: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPressOnly: (() -> Unit)? = null,
    onDragStart: ((windowPos: Offset) -> Unit)? = null,
    onDragMove: ((windowPos: Offset) -> Unit)? = null,
    onDragEnd: ((didDrag: Boolean, windowPos: Offset) -> Unit)? = null,
    onDragCancel: (() -> Unit)? = null,
    horizontalMarginDp: Dp = 8.dp,
    verticalMarginDp: Dp = 8.dp,
    cornerRadiusDp: Dp = 24.dp,
    backgroundOpacity: Float = 1.0f
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragStartSlopPx = remember(density) { with(density) { 24.dp.toPx() } }
    var showLocalRemovePill by remember { mutableStateOf(false) }
    var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val latestOnLongPressOnly by rememberUpdatedState(onLongPressOnly)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

    val gestureModifier = if (onDragStart != null && onDragMove != null && onDragEnd != null) {
        Modifier
            .clickable {
                if (showLocalRemovePill) {
                    showLocalRemovePill = false
                } else if (widget.widgetType == WidgetType.QUICK_NOTE) {
                    onEditNoteClick()
                } else if (widget.widgetType == WidgetType.ANALOG_CLOCK || widget.widgetType == WidgetType.DIGITAL_CLOCK_BATTERY) {
                    onClockClick?.invoke()
                }
            }
            .pointerInput(widget.id, dragStartSlopPx) {
                var didDrag = false
                var startPos = Offset.Zero
                var lastPos = Offset.Zero
                detectDragGesturesAfterLongPress(
                    onDragStart = { localOffset ->
                        didDrag = false
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val winPos = layoutCoords?.localToWindow(localOffset) ?: localOffset
                        startPos = winPos
                        lastPos = winPos
                        val longPressAction = latestOnLongPressOnly
                        if (longPressAction != null) {
                            longPressAction()
                        } else {
                            didDrag = true
                            latestOnDragStart?.invoke(winPos)
                        }
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val winPos = layoutCoords?.localToWindow(change.position) ?: change.position
                        lastPos = winPos
                        if (!didDrag) {
                            val dist = hypot(winPos.x - startPos.x, winPos.y - startPos.y)
                            if (dist >= dragStartSlopPx) {
                                didDrag = true
                                latestOnDragStart?.invoke(winPos)
                            }
                        } else {
                            latestOnDragMove?.invoke(winPos)
                        }
                    },
                    onDragEnd = {
                        if (didDrag) {
                            latestOnDragEnd?.invoke(true, lastPos)
                        }
                    },
                    onDragCancel = {
                        if (didDrag) {
                            latestOnDragCancel?.invoke()
                        }
                    }
                )
            }
    } else {
        Modifier.combinedClickable(
            onClick = {
                if (showLocalRemovePill) {
                    showLocalRemovePill = false
                } else if (widget.widgetType == WidgetType.QUICK_NOTE) {
                    onEditNoteClick()
                } else if (widget.widgetType == WidgetType.ANALOG_CLOCK || widget.widgetType == WidgetType.DIGITAL_CLOCK_BATTERY) {
                    onClockClick?.invoke()
                }
            },
            onLongClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val longPressAction = latestOnLongPressOnly
                if (longPressAction != null) {
                    longPressAction()
                } else {
                    showLocalRemovePill = !showLocalRemovePill
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = horizontalMarginDp, vertical = verticalMarginDp)
            .clip(RoundedCornerShape(cornerRadiusDp))
            .onGloballyPositioned { layoutCoords = it }
            .then(gestureModifier)
            .testTag("widget_${widget.widgetType.name}_${widget.id}")
    ) {
        when (widget.widgetType) {
            WidgetType.ANALOG_CLOCK -> PixelAnalogClockWidget(
                formattedDate = formattedDate,
                showWeather = clockShowWeather,
                showDate = clockShowDate,
                showSeconds = clockShowSeconds
            )
            WidgetType.DIGITAL_CLOCK_BATTERY -> DigitalClockBatteryWidget(
                formattedTime = formattedTime,
                formattedTimeWithSeconds = formattedTimeWithSeconds,
                formattedDate = formattedDate,
                batteryStatus = batteryStatus,
                showWeather = clockShowWeather,
                showDate = clockShowDate,
                showSeconds = clockShowSeconds,
                cornerRadiusDp = cornerRadiusDp,
                backgroundOpacity = backgroundOpacity
            )
            WidgetType.QUICK_CONTROLS -> QuickControlsWidget(
                onWifiClick = onWifiClick,
                onBluetoothClick = onBluetoothClick,
                onDisplayClick = onDisplayClick,
                onSoundClick = onSoundClick,
                cornerRadiusDp = cornerRadiusDp,
                backgroundOpacity = backgroundOpacity
            )
            WidgetType.QUICK_NOTE -> QuickNoteWidget(
                noteText = quickNoteText,
                onClick = onEditNoteClick,
                cornerRadiusDp = cornerRadiusDp,
                backgroundOpacity = backgroundOpacity
            )
        }

        if (showLocalRemovePill && onLongPressOnly == null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = CircleShape,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                IconButton(
                    onClick = {
                        showLocalRemovePill = false
                        onRemoveWidget()
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove widget",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PixelAnalogClockWidget(
    formattedDate: String,
    showWeather: Boolean,
    showDate: Boolean,
    showSeconds: Boolean
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val faceColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f)
    val hourHandColor = MaterialTheme.colorScheme.onPrimaryContainer
    val minuteHandColor = MaterialTheme.colorScheme.primary
    val secondHandColor = MaterialTheme.colorScheme.tertiary
    val centerDotColor = MaterialTheme.colorScheme.onPrimaryContainer

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            val path = Path()
            val lobes = 12
            val steps = 180
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (2.0 * PI)
                val r = radius * (0.91f + 0.08f * cos(lobes * theta).toFloat())
                val x = center.x + r * cos(theta).toFloat()
                val y = center.y + r * sin(theta).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = faceColor)

            for (h in 0 until 12) {
                val angle = (h * 30.0 - 90.0) * PI / 180.0
                val markerR = radius * 0.74f
                drawCircle(
                    color = hourHandColor.copy(alpha = 0.25f),
                    radius = radius * 0.028f,
                    center = Offset(
                        center.x + markerR * cos(angle).toFloat(),
                        center.y + markerR * sin(angle).toFloat()
                    )
                )
            }

            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val seconds = cal.get(Calendar.SECOND)
            val minutes = cal.get(Calendar.MINUTE)
            val hours = cal.get(Calendar.HOUR)

            val hourAngle = ((hours + minutes / 60.0) * 30.0 - 90.0) * PI / 180.0
            val minAngle = ((minutes + seconds / 60.0) * 6.0 - 90.0) * PI / 180.0
            val secAngle = (seconds * 6.0 - 90.0) * PI / 180.0

            drawLine(
                color = hourHandColor,
                start = center,
                end = Offset(
                    center.x + radius * 0.44f * cos(hourAngle).toFloat(),
                    center.y + radius * 0.44f * sin(hourAngle).toFloat()
                ),
                strokeWidth = radius * 0.10f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = minuteHandColor,
                start = center,
                end = Offset(
                    center.x + radius * 0.65f * cos(minAngle).toFloat(),
                    center.y + radius * 0.65f * sin(minAngle).toFloat()
                ),
                strokeWidth = radius * 0.075f,
                cap = StrokeCap.Round
            )
            if (showSeconds) {
                drawLine(
                    color = secondHandColor,
                    start = center,
                    end = Offset(
                        center.x + radius * 0.72f * cos(secAngle).toFloat(),
                        center.y + radius * 0.72f * sin(secAngle).toFloat()
                    ),
                    strokeWidth = radius * 0.032f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(color = centerDotColor, radius = radius * 0.07f, center = center)
        }

        if (showDate || showWeather) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    if (showDate) {
                        Text(
                            text = formattedDate.ifEmpty { "Sun, Dec 6" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (showDate && showWeather) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (showWeather) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = "Weather",
                            tint = Color(0xFFFFB300),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "68°F",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalClockBatteryWidget(
    formattedTime: String,
    formattedTimeWithSeconds: String,
    formattedDate: String,
    batteryStatus: BatteryStatus,
    showWeather: Boolean,
    showDate: Boolean,
    showSeconds: Boolean,
    cornerRadiusDp: Dp = 22.dp,
    backgroundOpacity: Float = 1.0f
) {
    val displayTime = if (showSeconds) {
        formattedTimeWithSeconds.ifEmpty { formattedTime.ifEmpty { "7:48:00" } }
    } else {
        formattedTime.ifEmpty { "7:48" }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = (0.9f * backgroundOpacity).coerceIn(0.35f, 1f)),
        shape = RoundedCornerShape(cornerRadiusDp),
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTight = maxWidth < 160.dp || maxHeight < 76.dp
            val hPad = if (isTight) 8.dp else 14.dp
            val vPad = if (isTight) 4.dp else 8.dp

            if (maxWidth < 130.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = displayTime,
                        style = if (showSeconds) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    if (showWeather) {
                        Text(
                            text = "68°F • ${batteryStatus.levelPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = "${batteryStatus.levelPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = hPad, vertical = vPad),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTime,
                            style = when {
                                isTight && showSeconds -> MaterialTheme.typography.titleMedium
                                isTight -> MaterialTheme.typography.titleLarge
                                showSeconds -> MaterialTheme.typography.headlineSmall
                                else -> MaterialTheme.typography.headlineMedium
                            },
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        if (showDate || showWeather) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (showDate) {
                                    Text(
                                        text = formattedDate.ifEmpty { "Sun, Dec 6" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (showDate && showWeather) {
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (showWeather) {
                                    Icon(
                                        imageVector = Icons.Rounded.WbSunny,
                                        contentDescription = "Weather",
                                        tint = Color(0xFFFFCA58),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "68°F",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isTight) 8.dp else 12.dp,
                                vertical = if (isTight) 4.dp else 7.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = "Battery",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${batteryStatus.levelPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickControlsWidget(
    onWifiClick: () -> Unit,
    onBluetoothClick: () -> Unit,
    onDisplayClick: () -> Unit,
    onSoundClick: () -> Unit,
    cornerRadiusDp: Dp = 22.dp,
    backgroundOpacity: Float = 1.0f
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = (0.90f * backgroundOpacity).coerceIn(0.35f, 1f)),
        shape = RoundedCornerShape(cornerRadiusDp),
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val compact = maxWidth < 190.dp || maxHeight < 78.dp
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = if (compact) 2.dp else 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickTileChip(Icons.Rounded.Wifi, "Wi-Fi", compact, onWifiClick)
                QuickTileChip(Icons.Rounded.Bluetooth, "BT", compact, onBluetoothClick)
                QuickTileChip(Icons.Rounded.Brightness6, "Display", compact, onDisplayClick)
                QuickTileChip(Icons.Rounded.VolumeUp, "Sound", compact, onSoundClick)
            }
        }
    }
}

@Composable
private fun QuickTileChip(
    icon: ImageVector,
    label: String,
    compact: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 3.dp else 6.dp, vertical = if (compact) 2.dp else 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 28.dp else 34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(if (compact) 15.dp else 18.dp)
            )
        }
        if (!compact) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickNoteWidget(
    noteText: String,
    onClick: () -> Unit,
    cornerRadiusDp: Dp = 20.dp,
    backgroundOpacity: Float = 1.0f
) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = (0.93f * backgroundOpacity).coerceIn(0.35f, 1f)),
        shape = RoundedCornerShape(cornerRadiusDp),
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(cornerRadiusDp))
            .clickable(onClick = onClick)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val pad = if (maxWidth < 120.dp || maxHeight < 100.dp) 6.dp else 12.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = "Quick note",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Quick Note",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = noteText,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f),
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ClockWidgetOptionsDialog(
    showWeather: Boolean,
    showDate: Boolean,
    showSeconds: Boolean,
    canMoveClockWidget: Boolean,
    onMoveClockWidget: () -> Unit,
    onToggleWeather: (Boolean) -> Unit,
    onToggleDate: (Boolean) -> Unit,
    onToggleSeconds: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Clock widget",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (canMoveClockWidget) {
                    FilledTonalButton(
                        onClick = onMoveClockWidget,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clock_options_move_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DriveFileMove,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Move Clock Widget")
                    }
                }
                ClockOptionToggleRow(
                    label = "Show weather",
                    checked = showWeather,
                    onCheckedChange = onToggleWeather,
                    tag = "clock_option_weather_toggle"
                )
                ClockOptionToggleRow(
                    label = "Show date",
                    checked = showDate,
                    onCheckedChange = onToggleDate,
                    tag = "clock_option_date_toggle"
                )
                ClockOptionToggleRow(
                    label = "Show seconds",
                    checked = showSeconds,
                    onCheckedChange = onToggleSeconds,
                    tag = "clock_option_seconds_toggle"
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("clock_options_done_button")
            ) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun ClockOptionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
fun WidgetLongPressMenuDialog(
    widgetLabel: String,
    widgetSpanLabel: String,
    canCustomize: Boolean,
    onResizeClick: () -> Unit,
    onChangeWidgetClick: () -> Unit,
    onCustomizeClick: (() -> Unit)?,
    onRemoveClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("widget_action_menu_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = widgetLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = widgetSpanLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(10.dp))

                WidgetMenuActionRow(
                    icon = Icons.Rounded.AspectRatio,
                    title = "Resize",
                    subtitle = "Drag edges to resize widget",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onResizeClick,
                    tag = "widget_menu_resize"
                )
                Spacer(modifier = Modifier.height(6.dp))
                WidgetMenuActionRow(
                    icon = Icons.Rounded.SwapHoriz,
                    title = "Change",
                    subtitle = "Swap with another widget",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onChangeWidgetClick,
                    tag = "widget_menu_change"
                )
                if (canCustomize && onCustomizeClick != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    WidgetMenuActionRow(
                        icon = Icons.Rounded.Settings,
                        title = "Customize",
                        subtitle = "Adjust widget preferences",
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onCustomizeClick,
                        tag = "widget_menu_customize"
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                WidgetMenuActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Remove",
                    subtitle = "Remove from Home screen",
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onRemoveClick,
                    tag = "widget_menu_remove"
                )
            }
        }
    }
}

@Composable
private fun WidgetMenuActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tint == MaterialTheme.colorScheme.error) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}


