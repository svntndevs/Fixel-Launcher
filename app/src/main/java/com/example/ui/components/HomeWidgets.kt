package com.example.ui.components

import android.Manifest
import android.appwidget.AppWidgetHostView
import android.view.ViewGroup
import android.widget.FrameLayout
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import com.example.data.AppIconCache
import com.example.model.AppInfo
import com.example.model.ClockTextAccentColor
import com.example.model.WidgetAccentColor
import com.example.ui.screens.settings.FixelThinSlider
import com.example.ui.theme.CLOCK_WIDGET_FONT_OPTIONS
import com.example.ui.theme.normalizeClockWidgetFontId
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.ExternalWidgetHostManager
import com.example.data.GoogleCalendarSyncHelper
import com.example.model.BatteryStatus
import com.example.model.CalendarEventItem
import com.example.model.HomeExternalWidgetItem
import com.example.model.HomeWidgetItem
import com.example.model.IconShapeOption
import com.example.model.TemperatureUnit
import com.example.model.WeatherForecastState
import com.example.model.WidgetType
import com.example.model.formatTemperature
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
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
fun CustomTimerDurationDialog(
    initialSeconds: Int,
    onConfirmSeconds: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val clampedInitial = initialSeconds.coerceIn(5, 43_200)
    var hours by remember(clampedInitial) { mutableIntStateOf(clampedInitial / 3600) }
    var minutes by remember(clampedInitial) { mutableIntStateOf((clampedInitial % 3600) / 60) }
    var seconds by remember(clampedInitial) { mutableIntStateOf(clampedInitial % 60) }

    val totalSeconds = (hours * 3600 + minutes * 60 + seconds).coerceIn(5, 43_200)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("custom_timer_dialog"),
        title = {
            Text(
                text = "Custom timer",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formatTimerMmSs(totalSeconds),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                            .testTag("custom_timer_preview_text")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TimerUnitStepper(
                        label = "Hours",
                        value = hours,
                        onDecrement = {
                            hours = if (hours <= 0) 12 else hours - 1
                        },
                        onIncrement = {
                            hours = if (hours >= 12) 0 else hours + 1
                        },
                        tagPrefix = "hours",
                        modifier = Modifier.weight(1f)
                    )
                    TimerUnitStepper(
                        label = "Min",
                        value = minutes,
                        onDecrement = {
                            minutes = if (minutes <= 0) 59 else minutes - 1
                        },
                        onIncrement = {
                            minutes = if (minutes >= 59) 0 else minutes + 1
                        },
                        tagPrefix = "minutes",
                        modifier = Modifier.weight(1f)
                    )
                    TimerUnitStepper(
                        label = "Sec",
                        value = seconds,
                        onDecrement = {
                            seconds = if (seconds <= 0) 55 else (seconds - 5).coerceAtLeast(0)
                        },
                        onIncrement = {
                            seconds = if (seconds >= 55) 0 else seconds + 5
                        },
                        tagPrefix = "seconds",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        15 to "15s",
                        30 to "30s",
                        120 to "2m",
                        1800 to "30m"
                    ).forEach { (presetSec, label) ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    hours = presetSec / 3600
                                    minutes = (presetSec % 3600) / 60
                                    seconds = presetSec % 60
                                }
                                .testTag("custom_timer_quick_$presetSec")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSeconds(totalSeconds) },
                modifier = Modifier.testTag("custom_timer_confirm_button")
            ) {
                Text("Set timer")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("custom_timer_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun TimerUnitStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(
                onClick = onIncrement,
                modifier = Modifier.testTag("custom_timer_${tagPrefix}_inc")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase $label"
                )
            }
            Text(
                text = value.toString().padStart(2, '0'),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onDecrement,
                modifier = Modifier.testTag("custom_timer_${tagPrefix}_dec")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Decrease $label"
                )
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
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    onEdgeActivated: () -> Unit = {},
    onBodyDragStart: ((Offset) -> Unit)? = null,
    onBodyDragMove: ((Offset) -> Unit)? = null,
    onBodyDragEnd: ((Boolean, Offset) -> Unit)? = null,
    onBodyDragCancel: (() -> Unit)? = null
) {
    val haptics = rememberFixelHaptics(hapticsEnabled)
    var frameCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestBodyDragStart by rememberUpdatedState(onBodyDragStart)
    val latestBodyDragMove by rememberUpdatedState(onBodyDragMove)
    val latestBodyDragEnd by rememberUpdatedState(onBodyDragEnd)
    val latestBodyDragCancel by rememberUpdatedState(onBodyDragCancel)
    val borderColor = if (isValidPlacement) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.error
    }

    BoxWithConstraints(modifier = modifier.size(width = widthDp, height = heightDp)) {
        val isShortWidget = maxHeight < 115.dp
        val isCompactWidget = maxWidth < 120.dp || maxHeight < 120.dp
        val horizontalHandleSize = minOf(48.dp, (maxWidth * 0.24f).coerceAtLeast(24.dp))
        val verticalHandleSize = minOf(48.dp, (maxHeight * 0.24f).coerceAtLeast(24.dp))
        val handleEdgeInset = if (isCompactWidget) 4.dp else 6.dp
        // Padded Lawnchair-style resize frame matching the 6dp widget inset.
        // Dragging anywhere inside the frame body moves the widget directly.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .onGloballyPositioned { frameCoords = it }
                .border(
                    width = 2.5.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(22.dp)
                )
                .background(
                    color = borderColor.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(22.dp)
                )
                .let { mod ->
                    if (onBodyDragStart != null && onBodyDragMove != null && onBodyDragEnd != null) {
                        mod.pointerInput(widgetId) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                val touchSlop = viewConfiguration.touchSlop
                                var dragging = false
                                var lastWinPos = frameCoords?.takeIf { it.isAttached }?.localToWindow(downPos) ?: downPos
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        if (dragging) {
                                            change.consume()
                                            lastWinPos = frameCoords?.takeIf { it.isAttached }?.localToWindow(change.position) ?: change.position
                                        }
                                        break
                                    }
                                    val dist = (change.position - downPos).getDistance()
                                    if (!dragging && dist > touchSlop * 0.55f) {
                                        dragging = true
                                        change.consume()
                                        lastWinPos = frameCoords?.takeIf { it.isAttached }?.localToWindow(change.position) ?: change.position
                                        haptics.trigger(FixelHapticEvent.LONG_PRESS_WIDGET)
                                        latestBodyDragStart?.invoke(lastWinPos)
                                    } else if (dragging) {
                                        change.consume()
                                        lastWinPos = frameCoords?.takeIf { it.isAttached }?.localToWindow(change.position) ?: change.position
                                        latestBodyDragMove?.invoke(lastWinPos)
                                    }
                                }
                                if (dragging) {
                                    latestBodyDragEnd?.invoke(true, lastWinPos)
                                } else {
                                    latestBodyDragCancel?.invoke()
                                }
                            }
                        }
                    } else {
                        mod
                    }
                }
        )

        // Compact span badge + Done pill placed outside top edge on tiny widgets so body stays draggable
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            shape = CircleShape,
            shadowElevation = 6.dp,
            tonalElevation = 4.dp,
            modifier = Modifier
                .align(if (isShortWidget || isCompactWidget) Alignment.TopCenter else Alignment.Center)
                .then(if (isShortWidget || isCompactWidget) Modifier.offset(y = (-24).dp) else Modifier)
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

        // 4 Lawnchair-style edge handles sized so they never cover the center drag body on 1x1/2x2 widgets
        ResizeEdgeHandle(
            edge = WidgetResizeEdge.TOP,
            widgetId = widgetId,
            color = borderColor,
            handleSizeDp = verticalHandleSize,
            hapticsEnabled = hapticsEnabled,
            onEdgeActivated = onEdgeActivated,
            onDragStart = onEdgeDragStart,
            onDragMove = onEdgeDragMove,
            onDragEnd = onEdgeDragEnd,
            onDragCancel = onEdgeDragCancel,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = -handleEdgeInset)
        )
        ResizeEdgeHandle(
            edge = WidgetResizeEdge.BOTTOM,
            widgetId = widgetId,
            color = borderColor,
            handleSizeDp = verticalHandleSize,
            hapticsEnabled = hapticsEnabled,
            onEdgeActivated = onEdgeActivated,
            onDragStart = onEdgeDragStart,
            onDragMove = onEdgeDragMove,
            onDragEnd = onEdgeDragEnd,
            onDragCancel = onEdgeDragCancel,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = handleEdgeInset)
        )
        ResizeEdgeHandle(
            edge = WidgetResizeEdge.LEFT,
            widgetId = widgetId,
            color = borderColor,
            handleSizeDp = horizontalHandleSize,
            hapticsEnabled = hapticsEnabled,
            onEdgeActivated = onEdgeActivated,
            onDragStart = onEdgeDragStart,
            onDragMove = onEdgeDragMove,
            onDragEnd = onEdgeDragEnd,
            onDragCancel = onEdgeDragCancel,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = -handleEdgeInset)
        )
        ResizeEdgeHandle(
            edge = WidgetResizeEdge.RIGHT,
            widgetId = widgetId,
            color = borderColor,
            handleSizeDp = horizontalHandleSize,
            hapticsEnabled = hapticsEnabled,
            onEdgeActivated = onEdgeActivated,
            onDragStart = onEdgeDragStart,
            onDragMove = onEdgeDragMove,
            onDragEnd = onEdgeDragEnd,
            onDragCancel = onEdgeDragCancel,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = handleEdgeInset)
        )
    }
}

@Composable
private fun ResizeEdgeHandle(
    edge: WidgetResizeEdge,
    widgetId: String,
    color: Color,
    handleSizeDp: Dp = 48.dp,
    hapticsEnabled: Boolean,
    onEdgeActivated: () -> Unit,
    onDragStart: (WidgetResizeEdge, Offset) -> Unit,
    onDragMove: (WidgetResizeEdge, Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberFixelHaptics(hapticsEnabled)
    var handleCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val latestActivated by rememberUpdatedState(onEdgeActivated)
    val latestStart by rememberUpdatedState(onDragStart)
    val latestMove by rememberUpdatedState(onDragMove)
    val latestEnd by rememberUpdatedState(onDragEnd)
    val latestCancel by rememberUpdatedState(onDragCancel)

    Box(
        modifier = modifier
            .size(handleSizeDp)
            .onGloballyPositioned { handleCoords = it }
            .pointerInput(widgetId, edge) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    haptics.trigger(FixelHapticEvent.ENTER_DRAG_OR_EDIT_MODE)
                    latestActivated()
                    val startWinPos = handleCoords?.localToWindow(down.position) ?: down.position
                    val touchSlop = viewConfiguration.touchSlop
                    var dragging = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        // Always consume edge-handle drag events so parent vertical swipe (Quick Settings/Notifications) never fires.
                        change.consume()
                        val dx = change.position.x - down.position.x
                        val dy = change.position.y - down.position.y
                        if (!dragging && (abs(dx) > touchSlop * 0.35f || abs(dy) > touchSlop * 0.35f)) {
                            dragging = true
                            latestStart(edge, startWinPos)
                        }
                        if (dragging) {
                            val winPos = handleCoords?.localToWindow(change.position) ?: change.position
                            latestMove(edge, winPos)
                        }
                    }
                    if (dragging) {
                        latestEnd()
                    } else {
                        latestCancel()
                    }
                }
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
    weatherState: WeatherForecastState = WeatherForecastState(),
    calendarEvents: List<CalendarEventItem> = emptyList(),
    quickNoteText: String = "",
    clockShowWeather: Boolean = true,
    clockShowDate: Boolean = true,
    clockShowSeconds: Boolean = false,
    clockPreset: SemifinalistClockPreset = SemifinalistClockPreset.DEFAULT,
    clockFontFamily: String = "Big Shoulders",
    clockSizeScale: Float = 1.0f,
    clockSubheaderSizeScale: Float = 1.0f,
    clockHeaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    clockSubheaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    clockUse24Hour: Boolean = false,
    clockShowClock: Boolean = true,
    clockShowStatusDot: Boolean = true,
    clockShowSlimBar: Boolean = true,
    clockShowTimer: Boolean = true,
    clockTimerDurationSec: Int = 300,
    clockTimerEndEpochMs: Long = 0L,
    clockTimerPausedRemainingSec: Int = -1,
    isClockTimerRinging: Boolean = false,
    onToggleClockTimer: () -> Unit = {},
    onResetClockTimer: () -> Unit = {},
    preferDarkForegroundOnTransparent: Boolean = true,
    calendarDatesOnly: Boolean = true,
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    currentTempF: Int = 68,
    wallpaperPreviewUri: String? = null,
    wallpaperFallbackRes: Int = 0,
    wallpaperFolderName: String? = null,
    wallpaperImageCount: Int = 0,
    wallpaperHasFolder: Boolean = false,
    onEditNoteClick: () -> Unit = {},
    onClockClick: (() -> Unit)? = null,
    onRefreshWeatherClick: (() -> Unit)? = null,
    onOpenCalendarAppClick: (() -> Unit)? = null,
    onAddCalendarEvent: ((dateIso: String, timeLabel: String, title: String) -> Unit)? = null,
    onRemoveCalendarEvent: ((String) -> Unit)? = null,
    isGoogleCalendarSynced: Boolean = false,
    onToggleGoogleCalendarSync: ((Boolean) -> Unit)? = null,
    onRefreshGoogleCalendar: (() -> Unit)? = null,
    onWallpaperChangerClick: (() -> Unit)? = null,
    onWidgetTap: ((WidgetType) -> Unit)? = null,
    onWifiClick: () -> Unit = {},
    onBluetoothClick: () -> Unit = {},
    onDisplayClick: () -> Unit = {},
    onSoundClick: () -> Unit = {},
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
    backgroundOpacity: Float = 0.0f,
    accentColor: WidgetAccentColor = WidgetAccentColor.THEME_ICONS,
    hapticsEnabled: Boolean = true,
    iconSize: Dp? = null,
    iconShape: IconShapeOption = IconShapeOption.CIRCLE,
    compactIconPadding: Boolean = false,
    showWallpaperIconLabel: Boolean = false,
    labelTextScale: Float = 1.0f,
    twoLineLabels: Boolean = false
) {
    val haptics = rememberFixelHaptics(hapticsEnabled)
    val density = LocalDensity.current
    val dragStartSlopPx = remember(density) { with(density) { 8.dp.toPx() } }
    var showLocalRemovePill by remember { mutableStateOf(false) }
    var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var suppressTapUntilElapsedMs by remember { mutableLongStateOf(0L) }

    val latestOnLongPressOnly by rememberUpdatedState(onLongPressOnly)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)
    val latestOpenCalendarAppClick by rememberUpdatedState(onOpenCalendarAppClick)

    fun isChildTapSuppressed(): Boolean = android.os.SystemClock.elapsedRealtime() < suppressTapUntilElapsedMs

    val guardedOpenCalendarAppClick: (() -> Unit)? = if (onOpenCalendarAppClick != null) {
        {
            if (!isChildTapSuppressed()) {
                latestOpenCalendarAppClick?.invoke()
            }
        }
    } else {
        null
    }

    val handleTap: () -> Unit = {
        if (isChildTapSuppressed()) {
            // Ignore synthetic release taps immediately following a long-press or drag
        } else if (showLocalRemovePill) {
            showLocalRemovePill = false
        } else if (onWidgetTap != null) {
            onWidgetTap.invoke(widget.widgetType)
        } else {
            when (widget.widgetType) {
                WidgetType.WEATHER -> onRefreshWeatherClick?.invoke()
                WidgetType.DIGITAL_CLOCK -> onClockClick?.invoke()
                WidgetType.CALENDAR -> guardedOpenCalendarAppClick?.invoke()
                WidgetType.WALLPAPER_CHANGER -> onWallpaperChangerClick?.invoke()
            }
        }
    }

    val dragEnabled = onDragStart != null && onDragMove != null && onDragEnd != null
    val gestureModifier = Modifier
        .clickable(onClick = handleTap)
        .pointerInput(widget.id, dragStartSlopPx, dragEnabled) {
            detectFixelItemGestures(
                dragEnabled = dragEnabled,
                holdToDragReadyMs = FixelGestureTimings.WIDGET_HOLD_TO_DRAG_READY_MS,
                holdToMenuMs = FixelGestureTimings.WIDGET_HOLD_TO_MENU_MS,
                dragSlopPx = dragStartSlopPx,
                blockChildClicksAfterHoldReady = true,
                toWindowOffset = { local ->
                    layoutCoords?.takeIf { it.isAttached }?.localToWindow(local) ?: local
                },
                onHoldReady = {
                    suppressTapUntilElapsedMs = android.os.SystemClock.elapsedRealtime() + 900L
                },
                onHoldCancelled = {
                    // Only clear if we didn't just open the menu (menu handler refreshes the window right after).
                },
                onOptionMenuHold = {
                    suppressTapUntilElapsedMs = android.os.SystemClock.elapsedRealtime() + 1_100L
                    haptics.trigger(FixelHapticEvent.LONG_PRESS_WIDGET)
                    val longPressAction = latestOnLongPressOnly
                    if (longPressAction != null) {
                        longPressAction()
                    } else {
                        showLocalRemovePill = !showLocalRemovePill
                    }
                },
                onDragStart = { winPos ->
                    suppressTapUntilElapsedMs = android.os.SystemClock.elapsedRealtime() + 1_100L
                    haptics.trigger(FixelHapticEvent.LONG_PRESS_WIDGET)
                    latestOnDragStart?.invoke(winPos)
                },
                onDragMove = { winPos ->
                    latestOnDragMove?.invoke(winPos)
                },
                onDragEnd = { winPos ->
                    suppressTapUntilElapsedMs = android.os.SystemClock.elapsedRealtime() + 400L
                    latestOnDragEnd?.invoke(true, winPos)
                },
                onDragCancel = {
                    latestOnDragCancel?.invoke()
                }
            )
        }

    val isSingleIconWallpaperWidget = widget.widgetType == WidgetType.WALLPAPER_CHANGER &&
        widget.spanCols <= 1 &&
        widget.spanRows <= 1

    Box(
        contentAlignment = if (isSingleIconWallpaperWidget) Alignment.Center else Alignment.TopStart,
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isSingleIconWallpaperWidget) {
                    Modifier.clip(RoundedCornerShape(14.dp))
                } else {
                    Modifier
                        .padding(horizontal = horizontalMarginDp, vertical = verticalMarginDp)
                        .clip(RoundedCornerShape(cornerRadiusDp))
                }
            )
            .onGloballyPositioned { layoutCoords = it }
            .then(gestureModifier)
            .testTag("widget_${widget.widgetType.name}_${widget.id}")
    ) {
        when (widget.widgetType) {
            WidgetType.WEATHER -> FixelWeatherWidget(
                weatherState = weatherState,
                temperatureUnit = temperatureUnit,
                fallbackTempF = currentTempF,
                cornerRadiusDp = cornerRadiusDp,
                backgroundOpacity = backgroundOpacity,
                accentColor = accentColor
            )
            WidgetType.CALENDAR -> FixelCalendarWidget(
                events = calendarEvents,
                onAddEvent = onAddCalendarEvent,
                onRemoveEvent = onRemoveCalendarEvent,
                onOpenCalendarApp = guardedOpenCalendarAppClick,
                isGoogleCalendarSynced = isGoogleCalendarSynced,
                onToggleGoogleCalendarSync = onToggleGoogleCalendarSync,
                onRefreshGoogleCalendar = onRefreshGoogleCalendar,
                datesOnly = calendarDatesOnly,
                cornerRadiusDp = cornerRadiusDp,
                backgroundOpacity = backgroundOpacity,
                accentColor = accentColor
            )
            WidgetType.DIGITAL_CLOCK -> FixelClockWidget(
                preset = clockPreset,
                clockFontFamilyId = clockFontFamily,
                clockSizeScale = clockSizeScale,
                clockSubheaderSizeScale = clockSubheaderSizeScale,
                clockHeaderColor = clockHeaderColor,
                clockSubheaderColor = clockSubheaderColor,
                use24Hour = clockUse24Hour,
                showClock = clockShowClock,
                showDate = clockShowDate,
                showWeather = clockShowWeather,
                showSeconds = clockShowSeconds,
                showStatusDot = clockShowStatusDot,
                showSlimBar = clockShowSlimBar,
                showTimer = clockShowTimer,
                timerDurationSec = clockTimerDurationSec,
                timerEndEpochMs = clockTimerEndEpochMs,
                timerPausedRemainingSec = clockTimerPausedRemainingSec,
                isTimerRinging = isClockTimerRinging,
                onToggleTimer = onToggleClockTimer,
                onResetTimer = onResetClockTimer,
                weather = weatherState,
                temperatureUnit = temperatureUnit,
                backgroundOpacity = backgroundOpacity,
                accentColor = accentColor,
                cornerRadiusDp = cornerRadiusDp,
                preferDarkForegroundOnTransparent = preferDarkForegroundOnTransparent
            )
            WidgetType.WALLPAPER_CHANGER -> WallpaperChangerWidget(
                spanCols = widget.spanCols,
                spanRows = widget.spanRows,
                previewUri = wallpaperPreviewUri,
                fallbackDrawableRes = wallpaperFallbackRes,
                folderName = wallpaperFolderName,
                imageCount = wallpaperImageCount,
                hasFolder = wallpaperHasFolder,
                cornerRadiusDp = cornerRadiusDp,
                backgroundOpacity = backgroundOpacity,
                accentColor = accentColor,
                iconSize = iconSize,
                iconShape = iconShape,
                compactIconPadding = compactIconPadding,
                showLabel = showWallpaperIconLabel,
                labelTextScale = labelTextScale,
                twoLineLabels = twoLineLabels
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

private val FixelCardDivider = Color.White.copy(alpha = 0.22f)
private val FixelClockColon = Color(0xFFCDE5FF)
private val FixelTextWhite = Color(0xFFF9FAFB)
private val FixelTextMuted = Color(0xFFD1D5DB)
private val WidgetTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.68f),
    offset = Offset(0f, 1.5f),
    blurRadius = 5f
)

@Composable
private fun WidgetAccentColor.resolveAccentPair(): Pair<Color, Color> = when (this) {
    WidgetAccentColor.THEME_ICONS ->
        MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.secondary
    else -> Color(primaryHex) to Color(secondaryHex)
}

@Composable
internal fun FixelWidgetBackdropBox(
    backgroundOpacity: Float,
    cornerRadiusDp: Dp,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val clamped = backgroundOpacity.coerceIn(0f, 1f)
    val shape = RoundedCornerShape(cornerRadiusDp)
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (clamped > 0.01f) {
                    Modifier
                        .clip(shape)
                        .background(Color(0xFF14181F).copy(alpha = 0.90f * clamped), shape)
                        .border(1.dp, Color.White.copy(alpha = 0.14f * clamped), shape)
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun FixelBuiltInWidgetPreview(
    widgetType: WidgetType,
    formattedTime: String,
    formattedDate: String,
    batteryStatus: BatteryStatus,
    weatherState: WeatherForecastState,
    calendarEvents: List<CalendarEventItem>,
    temperatureUnit: TemperatureUnit,
    backgroundOpacity: Float = 0.0f,
    accentColor: WidgetAccentColor = WidgetAccentColor.THEME_ICONS,
    isGoogleCalendarSynced: Boolean = false,
    onToggleGoogleCalendarSync: ((Boolean) -> Unit)? = null,
    onRefreshGoogleCalendar: (() -> Unit)? = null,
    clockShowWeather: Boolean = true,
    clockShowDate: Boolean = true,
    clockShowSeconds: Boolean = false,
    clockPreset: SemifinalistClockPreset = SemifinalistClockPreset.DEFAULT,
    clockFontFamily: String = "Big Shoulders",
    clockSizeScale: Float = 1.0f,
    clockSubheaderSizeScale: Float = 1.0f,
    clockHeaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    clockSubheaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    clockUse24Hour: Boolean = false,
    clockShowClock: Boolean = true,
    clockShowStatusDot: Boolean = true,
    clockShowSlimBar: Boolean = true,
    clockShowTimer: Boolean = true,
    clockTimerDurationSec: Int = 300,
    clockTimerEndEpochMs: Long = 0L,
    clockTimerPausedRemainingSec: Int = -1,
    preferDarkForegroundOnTransparent: Boolean = false,
    calendarDatesOnly: Boolean = true,
    modifier: Modifier = Modifier
) {
    when (widgetType) {
        WidgetType.WEATHER -> FixelWeatherWidget(
            weatherState = weatherState,
            temperatureUnit = temperatureUnit,
            fallbackTempF = weatherState.currentTempF ?: 68,
            cornerRadiusDp = 20.dp,
            backgroundOpacity = backgroundOpacity,
            accentColor = accentColor,
            modifier = modifier
        )
        WidgetType.CALENDAR -> FixelCalendarWidget(
            events = calendarEvents,
            onAddEvent = null,
            onRemoveEvent = null,
            onOpenCalendarApp = null,
            isGoogleCalendarSynced = isGoogleCalendarSynced,
            onToggleGoogleCalendarSync = onToggleGoogleCalendarSync,
            onRefreshGoogleCalendar = onRefreshGoogleCalendar,
            datesOnly = calendarDatesOnly,
            cornerRadiusDp = 20.dp,
            backgroundOpacity = backgroundOpacity,
            accentColor = accentColor,
            modifier = modifier
        )
        WidgetType.DIGITAL_CLOCK -> FixelClockWidget(
            preset = clockPreset,
            clockFontFamilyId = clockFontFamily,
            clockSizeScale = clockSizeScale,
            clockSubheaderSizeScale = clockSubheaderSizeScale,
            clockHeaderColor = clockHeaderColor,
            clockSubheaderColor = clockSubheaderColor,
            use24Hour = clockUse24Hour,
            showClock = clockShowClock,
            showDate = clockShowDate,
            showWeather = clockShowWeather,
            showSeconds = clockShowSeconds,
            showStatusDot = clockShowStatusDot,
            showSlimBar = clockShowSlimBar,
            showTimer = clockShowTimer,
            timerDurationSec = clockTimerDurationSec,
            timerEndEpochMs = clockTimerEndEpochMs,
            timerPausedRemainingSec = clockTimerPausedRemainingSec,
            weather = weatherState,
            temperatureUnit = temperatureUnit,
            backgroundOpacity = backgroundOpacity,
            accentColor = accentColor,
            cornerRadiusDp = 20.dp,
            preferDarkForegroundOnTransparent = preferDarkForegroundOnTransparent,
            modifier = modifier
        )
        WidgetType.WALLPAPER_CHANGER -> Box(modifier = modifier)
    }
}

@Composable
private fun FixelWeatherWidget(
    weatherState: WeatherForecastState,
    temperatureUnit: TemperatureUnit,
    fallbackTempF: Int,
    cornerRadiusDp: Dp = 24.dp,
    backgroundOpacity: Float = 0.0f,
    accentColor: WidgetAccentColor = WidgetAccentColor.THEME_ICONS,
    modifier: Modifier = Modifier
) {
    val (primaryAccent, secondaryAccent) = accentColor.resolveAccentPair()
    val activeTempF = weatherState.currentTempF ?: fallbackTempF
    val tempDisplay = if (weatherState.currentTempF != null) {
        formatTemperature(activeTempF, temperatureUnit).removeSuffix("C").removeSuffix("F")
    } else {
        "--°"
    }
    val conditionText = weatherState.conditionLabel.ifBlank {
        if (weatherState.isLoading) "Updating..." else "Clear"
    }
    val locationText = weatherState.locationName.ifBlank { "Local Weather" }

    FixelWidgetBackdropBox(
        backgroundOpacity = backgroundOpacity,
        cornerRadiusDp = cornerRadiusDp,
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val containerHeight = maxHeight
            val isWideCompact = containerHeight < 126.dp && maxWidth >= 180.dp
            val isTinySquare = maxWidth < 180.dp && containerHeight < 126.dp

            if (isWideCompact) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FixelWeatherEmblemCanvas(
                        weatherCode = weatherState.currentWeatherCode,
                        primaryAccent = primaryAccent,
                        secondaryAccent = secondaryAccent,
                        modifier = Modifier.size(minOf(48.dp, containerHeight - 16.dp).coerceAtLeast(32.dp))
                    )
                    Text(
                        text = tempDisplay,
                        style = TextStyle(
                            color = FixelTextWhite,
                            fontSize = 32.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = WidgetTextShadow
                        ),
                        maxLines = 1
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = conditionText,
                            style = TextStyle(
                                color = FixelTextWhite,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                shadow = WidgetTextShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = secondaryAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = locationText,
                                style = TextStyle(
                                    color = FixelTextMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    shadow = WidgetTextShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else if (isTinySquare) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FixelWeatherEmblemCanvas(
                            weatherCode = weatherState.currentWeatherCode,
                            primaryAccent = primaryAccent,
                            secondaryAccent = secondaryAccent,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = tempDisplay,
                            style = TextStyle(
                                color = FixelTextWhite,
                                fontSize = 24.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold,
                                shadow = WidgetTextShadow
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = conditionText,
                        style = TextStyle(
                            color = FixelTextWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = WidgetTextShadow
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = locationText,
                        style = TextStyle(
                            color = FixelTextMuted,
                            fontSize = 11.sp,
                            shadow = WidgetTextShadow
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        FixelWeatherEmblemCanvas(
                            weatherCode = weatherState.currentWeatherCode,
                            primaryAccent = primaryAccent,
                            secondaryAccent = secondaryAccent,
                            modifier = Modifier.size(58.dp)
                        )
                        Text(
                            text = tempDisplay,
                            style = TextStyle(
                                color = FixelTextWhite,
                                fontSize = 44.sp,
                                lineHeight = 46.sp,
                                fontWeight = FontWeight.Bold,
                                shadow = WidgetTextShadow
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = conditionText,
                        style = TextStyle(
                            color = FixelTextWhite,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            shadow = WidgetTextShadow
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = secondaryAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = locationText,
                            style = TextStyle(
                                color = FixelTextMuted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                shadow = WidgetTextShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FixelWeatherEmblemCanvas(
    weatherCode: Int,
    primaryAccent: Color,
    secondaryAccent: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val isCloudyOrPrecip = weatherCode >= 2
        val isRain = weatherCode in 51..86 || weatherCode >= 95

        // Sun sphere + radial ticks in secondary accent
        val sunCenter = if (isCloudyOrPrecip) {
            Offset(w * 0.65f, h * 0.36f)
        } else {
            Offset(w * 0.50f, h * 0.48f)
        }
        val sunRadius = if (isCloudyOrPrecip) w * 0.19f else w * 0.24f
        val rayInner = sunRadius * 1.28f
        val rayOuter = sunRadius * 1.66f
        val rayCount = 8
        for (i in 0 until rayCount) {
            val angleRad = (i * (360.0 / rayCount) - 90.0) * PI / 180.0
            drawLine(
                color = secondaryAccent,
                start = Offset(
                    sunCenter.x + rayInner * cos(angleRad).toFloat(),
                    sunCenter.y + rayInner * sin(angleRad).toFloat()
                ),
                end = Offset(
                    sunCenter.x + rayOuter * cos(angleRad).toFloat(),
                    sunCenter.y + rayOuter * sin(angleRad).toFloat()
                ),
                strokeWidth = (w * 0.055f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = secondaryAccent,
            radius = sunRadius,
            center = sunCenter
        )

        if (isCloudyOrPrecip) {
            val cloudPath = Path().apply {
                val baseY = h * 0.78f
                moveTo(w * 0.20f, baseY)
                lineTo(w * 0.67f, baseY)
                cubicTo(
                    w * 0.80f, baseY,
                    w * 0.81f, h * 0.52f,
                    w * 0.65f, h * 0.51f
                )
                cubicTo(
                    w * 0.61f, h * 0.34f,
                    w * 0.35f, h * 0.34f,
                    w * 0.31f, h * 0.50f
                )
                cubicTo(
                    w * 0.13f, h * 0.51f,
                    w * 0.10f, baseY,
                    w * 0.20f, baseY
                )
                close()
            }
            drawPath(path = cloudPath, color = Color(0xFF1F2A3E))
            drawPath(
                path = cloudPath,
                color = primaryAccent,
                style = Stroke(width = (w * 0.075f).coerceAtLeast(2.2f), cap = StrokeCap.Round)
            )
        }

        if (isRain) {
            val dropPositions = listOf(0.32f, 0.48f, 0.64f)
            dropPositions.forEach { xFrac ->
                drawLine(
                    color = FixelClockColon,
                    start = Offset(w * xFrac, h * 0.84f),
                    end = Offset(w * (xFrac - 0.04f), h * 0.95f),
                    strokeWidth = (w * 0.048f).coerceAtLeast(1.6f),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}


@Composable
private fun FixelCalendarWidget(
    events: List<CalendarEventItem>,
    onAddEvent: ((dateIso: String, timeLabel: String, title: String) -> Unit)?,
    onRemoveEvent: ((String) -> Unit)?,
    onOpenCalendarApp: (() -> Unit)?,
    isGoogleCalendarSynced: Boolean = false,
    onToggleGoogleCalendarSync: ((Boolean) -> Unit)? = null,
    onRefreshGoogleCalendar: (() -> Unit)? = null,
    datesOnly: Boolean = true,
    cornerRadiusDp: Dp = 24.dp,
    backgroundOpacity: Float = 0.70f,
    accentColor: WidgetAccentColor = WidgetAccentColor.THEME_ICONS,
    modifier: Modifier = Modifier
) {
    val (primaryAccent, secondaryAccent) = accentColor.resolveAccentPair()
    val context = LocalContext.current
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleGoogleCalendarSync?.invoke(true)
        }
    }
    val todayCal = remember { Calendar.getInstance() }
    val todayIso = remember {
        String.format(
            Locale.US,
            "%04d-%02d-%02d",
            todayCal.get(Calendar.YEAR),
            todayCal.get(Calendar.MONTH) + 1,
            todayCal.get(Calendar.DAY_OF_MONTH)
        )
    }
    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDateIso by remember { mutableStateOf(todayIso) }
    var showAddEventDialog by remember { mutableStateOf(false) }

    val displayCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val displayYear = displayCal.get(Calendar.YEAR)
    val displayMonthZeroBased = displayCal.get(Calendar.MONTH)
    val monthHeaderText = remember(displayYear, displayMonthZeroBased) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            .format(displayCal.time)
            .uppercase(Locale.getDefault())
    }
    val firstDayOfWeekOffset = (displayCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthIsoDates = remember(displayYear, displayMonthZeroBased, daysInMonth) {
        Array(daysInMonth + 1) { day ->
            if (day == 0) "" else String.format(Locale.US, "%04d-%02d-%02d", displayYear, displayMonthZeroBased + 1, day)
        }
    }

    val eventsByDate = remember(events) { events.groupBy { it.dateIso } }
    val selectedDayEvents = eventsByDate[selectedDateIso].orEmpty()
    val nextSummaryEvent = remember(events, todayIso) {
        events.firstOrNull { it.dateIso >= todayIso } ?: events.firstOrNull()
    }
    val selectedDateHeading = remember(selectedDateIso, todayIso) {
        val prefix = if (selectedDateIso == todayIso) "TODAY · " else ""
        val parsed = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDateIso)
        }.getOrNull()
        val formatted = if (parsed != null) {
            SimpleDateFormat("MMM d", Locale.getDefault()).format(parsed).uppercase(Locale.getDefault())
        } else {
            selectedDateIso
        }
        prefix + formatted
    }

    FixelWidgetBackdropBox(
        backgroundOpacity = backgroundOpacity,
        cornerRadiusDp = cornerRadiusDp,
        modifier = modifier
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val compact = maxHeight < 185.dp || maxWidth < 250.dp
            val veryTight = maxHeight < 155.dp
            val pad = if (compact) 10.dp else 14.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad),
                verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = monthHeaderText,
                            style = TextStyle(
                                color = FixelTextWhite,
                                fontSize = when {
                                    datesOnly && !compact -> 17.sp
                                    datesOnly -> 14.sp
                                    compact -> 13.sp
                                    else -> 15.5.sp
                                },
                                fontWeight = FontWeight.Bold,
                                shadow = WidgetTextShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = onOpenCalendarApp != null) {
                                    onOpenCalendarApp?.invoke()
                                }
                        )
                        if (onAddEvent != null) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous month",
                                tint = FixelTextWhite,
                                modifier = Modifier
                                    .size(if (compact) 20.dp else 22.dp)
                                    .clip(CircleShape)
                                    .clickable { monthOffset -= 1 }
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next month",
                                tint = FixelTextWhite,
                                modifier = Modifier
                                    .size(if (compact) 20.dp else 22.dp)
                                    .clip(CircleShape)
                                    .clickable { monthOffset += 1 }
                            )
                        }
                    }

                    if (!datesOnly) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val hasCalendarPerm = GoogleCalendarSyncHelper.hasReadCalendarPermission(context)
                            val syncActive = isGoogleCalendarSynced && hasCalendarPerm
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (syncActive) {
                                            secondaryAccent.copy(alpha = 0.28f)
                                        } else {
                                            Color.Black.copy(alpha = 0.36f)
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (syncActive) {
                                            secondaryAccent.copy(alpha = 0.78f)
                                        } else {
                                            primaryAccent.copy(alpha = 0.78f)
                                        },
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable(enabled = onToggleGoogleCalendarSync != null) {
                                        if (syncActive) {
                                            onToggleGoogleCalendarSync?.invoke(false)
                                        } else if (hasCalendarPerm) {
                                            onToggleGoogleCalendarSync?.invoke(true)
                                        } else {
                                            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .testTag("calendar_google_sync_chip")
                            ) {
                                Icon(
                                    imageVector = if (syncActive) Icons.Rounded.Check else Icons.Rounded.Sync,
                                    contentDescription = if (syncActive) {
                                        "Google Calendar synced"
                                    } else {
                                        "Sync Google Calendar"
                                    },
                                    tint = if (syncActive) secondaryAccent else primaryAccent.copy(alpha = 0.92f),
                                    modifier = Modifier.size(if (compact) 12.dp else 13.dp)
                                )
                                Text(
                                    text = if (syncActive) "Google" else "Sync Google",
                                    style = TextStyle(
                                        color = FixelTextWhite,
                                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        shadow = WidgetTextShadow
                                    ),
                                    maxLines = 1
                                )
                            }

                            if (syncActive && onRefreshGoogleCalendar != null) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh Google Calendar events",
                                    tint = FixelTextWhite,
                                    modifier = Modifier
                                        .size(if (compact) 17.dp else 19.dp)
                                        .clip(CircleShape)
                                        .clickable { onRefreshGoogleCalendar.invoke() }
                                        .testTag("calendar_google_sync_refresh")
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = FixelCardDivider, thickness = 1.dp)

                if (!datesOnly) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = onAddEvent != null) {
                                if (nextSummaryEvent == null) showAddEventDialog = true
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(secondaryAccent)
                        )
                        Text(
                            text = if (nextSummaryEvent != null) {
                                "Next: ${nextSummaryEvent.title} at ${nextSummaryEvent.timeLabel}"
                            } else {
                                "No upcoming events"
                            },
                            style = TextStyle(
                                color = FixelTextMuted,
                                fontSize = if (compact) 11.5.sp else 12.5.sp,
                                shadow = WidgetTextShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (onAddEvent != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.36f))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
                                    .clickable { showAddEventDialog = true }
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+ Event",
                                    style = TextStyle(
                                        color = FixelTextWhite,
                                        fontSize = if (compact) 10.5.sp else 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        shadow = WidgetTextShadow
                                    )
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = FixelCardDivider, thickness = 1.dp)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
                ) {
                    // Calendar Dates Grid
                    Column(
                        modifier = Modifier
                            .weight(if (datesOnly) 1f else 1.18f)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        val dayLetters = listOf("S", "M", "T", "W", "T", "F", "S")
                        Row(modifier = Modifier.fillMaxWidth()) {
                            dayLetters.forEach { d ->
                                Text(
                                    text = d,
                                    color = FixelTextMuted,
                                    fontSize = when {
                                        veryTight -> 10.5.sp
                                        datesOnly && !compact -> 13.5.sp
                                        datesOnly -> 12.sp
                                        compact -> 11.sp
                                        else -> 12.sp
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        val totalCells = firstDayOfWeekOffset + daysInMonth
                        val rowCount = ((totalCells + 6) / 7).coerceIn(5, 6)
                        val dateFontSize = when {
                            veryTight && datesOnly -> 13.sp
                            veryTight -> 11.5.sp
                            datesOnly && !compact -> 16.5.sp
                            datesOnly -> 14.sp
                            compact -> 12.sp
                            else -> 14.5.sp
                        }
                        for (rowIdx in 0 until rowCount) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (colIdx in 0 until 7) {
                                    val cellPos = rowIdx * 7 + colIdx
                                    val dayNumber = cellPos - firstDayOfWeekOffset + 1
                                    if (dayNumber in 1..daysInMonth) {
                                        val cellIso = monthIsoDates[dayNumber]
                                        val isToday = cellIso == todayIso
                                        val isSelected = !datesOnly && cellIso == selectedDateIso
                                        val dayEvents = if (datesOnly) emptyList() else eventsByDate[cellIso].orEmpty()

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .padding(1.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .then(
                                                    when {
                                                        isToday -> Modifier.background(secondaryAccent)
                                                        isSelected -> Modifier
                                                            .background(primaryAccent.copy(alpha = 0.24f))
                                                            .border(1.dp, primaryAccent, RoundedCornerShape(8.dp))
                                                        else -> Modifier
                                                    }
                                                )
                                                .clickable(enabled = onAddEvent != null || (datesOnly && onOpenCalendarApp != null)) {
                                                    if (datesOnly) {
                                                        onOpenCalendarApp?.invoke()
                                                    } else {
                                                        selectedDateIso = cellIso
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = dayNumber.toString(),
                                                    style = TextStyle(
                                                        color = when {
                                                            isToday -> Color.White
                                                            isSelected -> FixelTextWhite
                                                            else -> FixelTextWhite.copy(alpha = 0.90f)
                                                        },
                                                        fontSize = dateFontSize,
                                                        lineHeight = dateFontSize,
                                                        fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        shadow = WidgetTextShadow
                                                    ),
                                                    maxLines = 1
                                                )
                                                if (dayEvents.isNotEmpty()) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(if (veryTight) 3.dp else 4.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                when {
                                                                    isToday -> Color.White
                                                                    dayEvents.first().accentIsGreen -> secondaryAccent
                                                                    else -> primaryAccent
                                                                }
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    // Right: Selected Day Agenda (hidden when datesOnly == true)
                    if (!datesOnly) {
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
                        ) {
                            Text(
                                text = selectedDateHeading,
                                style = TextStyle(
                                    color = FixelTextMuted,
                                    fontSize = if (compact) 10.5.sp else 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    shadow = WidgetTextShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (selectedDayEvents.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "No events",
                                        style = TextStyle(
                                            color = FixelTextMuted,
                                            fontSize = if (compact) 11.5.sp else 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            shadow = WidgetTextShadow
                                        )
                                    )
                                    if (onAddEvent != null) {
                                        Text(
                                            text = "Tap + Event to schedule",
                                            style = TextStyle(
                                                color = primaryAccent.copy(alpha = 0.92f),
                                                fontSize = if (compact) 10.5.sp else 11.5.sp,
                                                shadow = WidgetTextShadow
                                            ),
                                            modifier = Modifier.clickable { showAddEventDialog = true }
                                        )
                                    }
                                }
                            } else {
                                selectedDayEvents.take(3).forEachIndexed { idx, event ->
                                    val barColor = if (event.accentIsGreen || idx % 2 == 1) secondaryAccent else primaryAccent
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable(enabled = onRemoveEvent != null || (event.isSynced && onOpenCalendarApp != null)) {
                                                if (event.isSynced) {
                                                    onOpenCalendarApp?.invoke()
                                                } else {
                                                    onRemoveEvent?.invoke(event.id)
                                                }
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(if (compact) 16.dp else 20.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(barColor)
                                        )
                                        Text(
                                            text = "${event.timeLabel} · ${event.title}",
                                            style = TextStyle(
                                                color = FixelTextWhite,
                                                fontSize = if (compact) 11.sp else 12.5.sp,
                                                shadow = WidgetTextShadow
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEventDialog && onAddEvent != null) {
        var timeInput by remember { mutableStateOf("9:00 AM") }
        var titleInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddEventDialog = false },
            title = {
                Text(
                    text = "Add event ($selectedDateHeading)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = timeInput,
                        onValueChange = { timeInput = it },
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Event title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = titleInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddEvent(selectedDateIso, timeInput.trim().ifEmpty { "All day" }, trimmed)
                            showAddEventDialog = false
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEventDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}


@Composable
fun WidgetAccentSwatchRow(
    selected: WidgetAccentColor,
    onSelect: (WidgetAccentColor) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WidgetAccentColor.entries.forEach { preset ->
            val isSelected = preset == selected
            val (primaryColor, secondaryColor) = preset.resolveAccentPair()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(preset) }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("widget_accent_${preset.name.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                        .padding(3.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().clip(CircleShape)) {
                        drawArc(
                            color = primaryColor,
                            startAngle = 135f,
                            sweepAngle = 180f,
                            useCenter = true
                        )
                        drawArc(
                            color = secondaryColor,
                            startAngle = -45f,
                            sweepAngle = 180f,
                            useCenter = true
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "${preset.displayName} selected",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = preset.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ClockTextAccentSwatchRow(
    selected: ClockTextAccentColor,
    onSelect: (ClockTextAccentColor) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ClockTextAccentColor.entries.forEach { preset ->
            val isSelected = preset == selected
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(preset) }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("${testTagPrefix}_${preset.name.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                        .padding(3.dp)
                ) {
                    val hex = preset.colorHex
                    when {
                        preset == ClockTextAccentColor.THEME_ICONS -> {
                            val themePrimary = MaterialTheme.colorScheme.primary
                            val themeContainer = MaterialTheme.colorScheme.primaryContainer
                            Canvas(modifier = Modifier.fillMaxSize().clip(CircleShape)) {
                                drawArc(
                                    color = themePrimary,
                                    startAngle = 135f,
                                    sweepAngle = 180f,
                                    useCenter = true
                                )
                                drawArc(
                                    color = themeContainer,
                                    startAngle = -45f,
                                    sweepAngle = 180f,
                                    useCenter = true
                                )
                            }
                        }
                        hex == null -> {
                            Canvas(modifier = Modifier.fillMaxSize().clip(CircleShape)) {
                                drawArc(
                                    color = Color(0xFFF9FAFB),
                                    startAngle = 135f,
                                    sweepAngle = 180f,
                                    useCenter = true
                                )
                                drawArc(
                                    color = Color(0xFF1F2329),
                                    startAngle = -45f,
                                    sweepAngle = 180f,
                                    useCenter = true
                                )
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(Color(hex))
                            )
                        }
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "${preset.displayName} selected",
                            tint = when (preset) {
                                ClockTextAccentColor.WHITE, ClockTextAccentColor.AUTO -> Color(0xFF16A34A)
                                ClockTextAccentColor.THEME_ICONS -> MaterialTheme.colorScheme.onPrimary
                                else -> Color.White
                            },
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = preset.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ClockWidgetOptionsDialog(
    widgetTitle: String = "Digital Clock",
    widgetType: WidgetType = WidgetType.DIGITAL_CLOCK,
    clockPreset: SemifinalistClockPreset = SemifinalistClockPreset.DEFAULT,
    use24Hour: Boolean = false,
    showClock: Boolean = true,
    showWeather: Boolean,
    showDate: Boolean,
    showSeconds: Boolean,
    showStatusDot: Boolean = true,
    showSlimBar: Boolean = true,
    showTimer: Boolean = true,
    timerDurationSec: Int = 300,
    timerEndEpochMs: Long = 0L,
    timerPausedRemainingSec: Int = -1,
    isTimerRinging: Boolean = false,
    fontFamilyName: String = "Big Shoulders",
    clockSizeScale: Float = 1.0f,
    clockSubheaderSizeScale: Float = 1.0f,
    clockHeaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    clockSubheaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    backgroundOpacity: Float = 0.0f,
    accentColor: WidgetAccentColor = WidgetAccentColor.THEME_ICONS,
    tapAppComponentKey: String? = null,
    installedApps: List<AppInfo> = emptyList(),
    appIconCache: AppIconCache? = null,
    canMoveClockWidget: Boolean,
    onMoveClockWidget: () -> Unit,
    onSelectPreset: (SemifinalistClockPreset) -> Unit = {},
    onToggleUse24Hour: (Boolean) -> Unit = {},
    onToggleShowClock: (Boolean) -> Unit = {},
    onToggleWeather: (Boolean) -> Unit,
    onToggleDate: (Boolean) -> Unit,
    onToggleSeconds: (Boolean) -> Unit,
    onToggleStatusDot: (Boolean) -> Unit = {},
    onToggleSlimBar: (Boolean) -> Unit = {},
    onToggleShowTimer: (Boolean) -> Unit = {},
    onSelectTimerDurationSec: (Int) -> Unit = {},
    onToggleTimerRunning: () -> Unit = {},
    onResetTimer: () -> Unit = {},
    onStopTimerAlarm: () -> Unit = {},
    onPreviewTimerAlarm: () -> Unit = {},
    onSelectFontFamily: ((String) -> Unit)? = null,
    onChangeClockSizeScale: ((Float) -> Unit)? = null,
    onChangeClockSubheaderSizeScale: ((Float) -> Unit)? = null,
    onSelectHeaderColor: ((ClockTextAccentColor) -> Unit)? = null,
    onSelectSubheaderColor: ((ClockTextAccentColor) -> Unit)? = null,
    onSelectTemperatureUnit: ((TemperatureUnit) -> Unit)? = null,
    onChangeBackgroundOpacity: ((Float) -> Unit)? = null,
    onSelectAccentColor: ((WidgetAccentColor) -> Unit)? = null,
    onSelectTapApp: ((String?) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showTapAppPicker by remember { mutableStateOf(false) }
    var showCustomTimerDialog by remember { mutableStateOf(false) }
    val normalizedFontId = remember(fontFamilyName) { normalizeClockWidgetFontId(fontFamilyName) }
    val isTimerRunning = timerEndEpochMs > 0L

    CompactWidgetCustomizeSheet(
        title = widgetTitle,
        icon = Icons.Rounded.Schedule,
        doneButtonTag = "clock_options_done_button",
        sheetTag = "clock_options_customize_sheet",
        onDismiss = onDismiss
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Clock layout preset",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                SemifinalistClockPreset.entries.forEach { preset ->
                    val selected = preset == clockPreset
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPreset(preset) }
                            .testTag("clock_dialog_preset_${preset.indexNumber}")
                    ) {
                        Text(
                            text = "${preset.indexNumber} · ${preset.shortLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }

        if (onSelectFontFamily != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Clock display font",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    CLOCK_WIDGET_FONT_OPTIONS.forEach { option ->
                        val selected = normalizedFontId == option.id
                        val tagSuffix = option.id.lowercase().replace(' ', '_')
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(12.dp),
                            border = if (selected) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectFontFamily(option.id) }
                                .testTag("clock_font_option_$tagSuffix")
                        ) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = option.timeFontFamily),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        if (onChangeClockSizeScale != null) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Font / text size",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(clockSizeScale * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FixelThinSlider(
                    value = clockSizeScale.coerceIn(0.70f, 2.00f),
                    onValueChange = { next ->
                        val snapped = ((next * 20f).roundToInt() / 20f).coerceIn(0.70f, 2.00f)
                        onChangeClockSizeScale(snapped)
                    },
                    valueRange = 0.70f..2.00f,
                    steps = 25,
                    modifier = Modifier.testTag("clock_dialog_text_size_slider")
                )
            }
        }

        if (onChangeClockSubheaderSizeScale != null) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sub-header font size",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(clockSubheaderSizeScale * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FixelThinSlider(
                    value = clockSubheaderSizeScale.coerceIn(0.70f, 2.00f),
                    onValueChange = { next ->
                        val snapped = ((next * 20f).roundToInt() / 20f).coerceIn(0.70f, 2.00f)
                        onChangeClockSubheaderSizeScale(snapped)
                    },
                    valueRange = 0.70f..2.00f,
                    steps = 25,
                    modifier = Modifier.testTag("clock_dialog_subheader_size_slider")
                )
            }
        }

        if (onSelectHeaderColor != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Header accent color",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ClockTextAccentSwatchRow(
                    selected = clockHeaderColor,
                    onSelect = onSelectHeaderColor,
                    testTagPrefix = "clock_dialog_header_color"
                )
            }
        }

        if (onSelectSubheaderColor != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Sub-header accent color",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ClockTextAccentSwatchRow(
                    selected = clockSubheaderColor,
                    onSelect = onSelectSubheaderColor,
                    testTagPrefix = "clock_dialog_subheader_color"
                )
            }
        }

        if (onChangeBackgroundOpacity != null) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Background opacity",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${(backgroundOpacity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FixelThinSlider(
                    value = backgroundOpacity.coerceIn(0f, 1f),
                    onValueChange = onChangeBackgroundOpacity,
                    valueRange = 0f..1f
                )
            }
        }

        if (onSelectAccentColor != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Status & timer dot accent",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                WidgetAccentSwatchRow(
                    selected = accentColor,
                    onSelect = onSelectAccentColor
                )
            }
        }

        ClockOptionToggleRow(
            label = "Show time",
            checked = showClock,
            onCheckedChange = onToggleShowClock,
            tag = "clock_option_time_toggle"
        )
        ClockOptionToggleRow(
            label = "24-hour clock",
            checked = use24Hour,
            onCheckedChange = onToggleUse24Hour,
            tag = "clock_option_24h_toggle"
        )
        ClockOptionToggleRow(
            label = "Show date",
            checked = showDate,
            onCheckedChange = onToggleDate,
            tag = "clock_option_date_toggle"
        )
        ClockOptionToggleRow(
            label = "Show weather",
            checked = showWeather,
            onCheckedChange = onToggleWeather,
            tag = "clock_option_weather_toggle"
        )
        ClockOptionToggleRow(
            label = "Show seconds",
            checked = showSeconds,
            onCheckedChange = onToggleSeconds,
            tag = "clock_option_seconds_toggle"
        )
        ClockOptionToggleRow(
            label = "Status indicator dot",
            checked = showStatusDot,
            onCheckedChange = onToggleStatusDot,
            tag = "clock_option_status_dot_toggle"
        )
        ClockOptionToggleRow(
            label = "Slim pill bar",
            checked = showSlimBar,
            onCheckedChange = onToggleSlimBar,
            tag = "clock_option_slim_bar_toggle"
        )
        ClockOptionToggleRow(
            label = "Countdown timer",
            checked = showTimer,
            onCheckedChange = onToggleShowTimer,
            tag = "clock_option_timer_toggle"
        )

        if (showTimer) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(10.dp)
                ) {
                    val remaining = computeTimerRemainingSeconds(
                        durationSec = timerDurationSec,
                        endEpochMs = timerEndEpochMs,
                        pausedRemainingSec = timerPausedRemainingSec
                    )
                    val presetDurations = listOf(60 to "1m", 300 to "5m", 600 to "10m", 900 to "15m")
                    val isCustomDuration = presetDurations.none { it.first == timerDurationSec }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isTimerRinging) "Timer ringing" else "Timer ${formatTimerMmSs(remaining)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isTimerRinging) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                            if (isCustomDuration) {
                                Text(
                                    text = "Custom: ${formatTimerMmSs(timerDurationSec)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = onPreviewTimerAlarm,
                                modifier = Modifier.testTag("clock_dialog_timer_test_sound")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = "Test alarm sound",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (isTimerRinging) {
                                Button(
                                    onClick = onStopTimerAlarm,
                                    modifier = Modifier.testTag("clock_dialog_timer_stop_alarm")
                                ) {
                                    Text("Stop")
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = onToggleTimerRunning,
                                    modifier = Modifier.testTag("clock_dialog_timer_play_pause")
                                ) {
                                    Icon(
                                        imageVector = if (isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isTimerRunning) "Pause timer" else "Start timer",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isTimerRunning) "Pause" else "Start")
                                }
                                OutlinedButton(
                                    onClick = onResetTimer,
                                    modifier = Modifier.testTag("clock_dialog_timer_reset")
                                ) {
                                    Text("Reset")
                                }
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        presetDurations.forEach { (sec, label) ->
                            val selected = timerDurationSec == sec
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectTimerDurationSec(sec) }
                                    .testTag("clock_dialog_timer_duration_$sec")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            color = if (isCustomDuration) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showCustomTimerDialog = true }
                                .testTag("clock_dialog_timer_custom_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (isCustomDuration) formatTimerMmSs(timerDurationSec) else "Custom",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCustomDuration) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (onSelectTemperatureUnit != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Temperature",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TemperatureUnit.entries.forEach { unit ->
                        val selected = unit == temperatureUnit
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectTemperatureUnit(unit) }
                                .testTag("clock_option_temp_${unit.name.lowercase()}")
                        ) {
                            Text(
                                text = unit.symbol,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (onSelectTapApp != null) {
            WidgetTapAppSettingsRow(
                widgetType = widgetType,
                tapAppComponentKey = tapAppComponentKey,
                installedApps = installedApps,
                onClick = { showTapAppPicker = true },
                testTag = "clock_options_tap_app_row"
            )
        }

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
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reposition on Home")
            }
        }
    }

    if (showCustomTimerDialog) {
        CustomTimerDurationDialog(
            initialSeconds = timerDurationSec,
            onConfirmSeconds = { sec ->
                onSelectTimerDurationSec(sec)
                showCustomTimerDialog = false
            },
            onDismiss = { showCustomTimerDialog = false }
        )
    }

    if (showTapAppPicker && onSelectTapApp != null) {
        WidgetTapAppPickerDialog(
            widgetType = widgetType,
            currentTapAppKey = tapAppComponentKey,
            installedApps = installedApps,
            appIconCache = appIconCache,
            onSelectApp = { key ->
                onSelectTapApp(key)
                showTapAppPicker = false
            },
            onDismiss = { showTapAppPicker = false }
        )
    }
}

@Composable
fun CalendarWidgetOptionsDialog(
    datesOnly: Boolean,
    isGoogleCalendarSynced: Boolean,
    backgroundOpacity: Float,
    accentColor: WidgetAccentColor,
    tapAppComponentKey: String? = null,
    installedApps: List<AppInfo> = emptyList(),
    appIconCache: AppIconCache? = null,
    onToggleDatesOnly: (Boolean) -> Unit,
    onToggleGoogleCalendarSync: ((Boolean) -> Unit)? = null,
    onChangeBackgroundOpacity: (Float) -> Unit,
    onSelectAccentColor: (WidgetAccentColor) -> Unit,
    onSelectTapApp: ((String?) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showTapAppPicker by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleGoogleCalendarSync?.invoke(true)
        }
    }
    val hasCalendarPerm = GoogleCalendarSyncHelper.hasReadCalendarPermission(context)
    val syncActive = isGoogleCalendarSynced && hasCalendarPerm

    CompactWidgetCustomizeSheet(
        title = "Calendar",
        icon = Icons.Rounded.CalendarToday,
        doneButtonTag = "calendar_options_done_button",
        sheetTag = "calendar_options_customize_sheet",
        onDismiss = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ClockOptionToggleRow(
                label = "Show calendar dates only",
                checked = datesOnly,
                onCheckedChange = onToggleDatesOnly,
                tag = "calendar_option_dates_only_toggle"
            )
            Text(
                text = "Hide events bar & agenda panel for full-width dates",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (onToggleGoogleCalendarSync != null) {
            ClockOptionToggleRow(
                label = "Sync Google Calendar",
                checked = syncActive,
                onCheckedChange = { enable ->
                    if (!enable) {
                        onToggleGoogleCalendarSync(false)
                    } else if (hasCalendarPerm) {
                        onToggleGoogleCalendarSync(true)
                    } else {
                        calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                    }
                },
                tag = "calendar_option_google_sync_toggle"
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Background opacity",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${(backgroundOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            FixelThinSlider(
                value = backgroundOpacity.coerceIn(0f, 1f),
                onValueChange = onChangeBackgroundOpacity,
                valueRange = 0f..1f
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Accent color",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            WidgetAccentSwatchRow(
                selected = accentColor,
                onSelect = onSelectAccentColor
            )
        }

        if (onSelectTapApp != null) {
            WidgetTapAppSettingsRow(
                widgetType = WidgetType.CALENDAR,
                tapAppComponentKey = tapAppComponentKey,
                installedApps = installedApps,
                onClick = { showTapAppPicker = true },
                testTag = "calendar_options_tap_app_row"
            )
        }
    }

    if (showTapAppPicker && onSelectTapApp != null) {
        WidgetTapAppPickerDialog(
            widgetType = WidgetType.CALENDAR,
            currentTapAppKey = tapAppComponentKey,
            installedApps = installedApps,
            appIconCache = appIconCache,
            onSelectApp = { key ->
                onSelectTapApp(key)
                showTapAppPicker = false
            },
            onDismiss = { showTapAppPicker = false }
        )
    }
}

@Composable
fun BuiltInWidgetStyleDialog(
    widgetTitle: String,
    widgetType: WidgetType = WidgetType.WEATHER,
    backgroundOpacity: Float,
    accentColor: WidgetAccentColor,
    temperatureUnit: TemperatureUnit? = null,
    tapAppComponentKey: String? = null,
    installedApps: List<AppInfo> = emptyList(),
    appIconCache: AppIconCache? = null,
    onSelectTemperatureUnit: ((TemperatureUnit) -> Unit)? = null,
    onChangeBackgroundOpacity: (Float) -> Unit,
    onSelectAccentColor: (WidgetAccentColor) -> Unit,
    onSelectTapApp: ((String?) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var showTapAppPicker by remember { mutableStateOf(false) }

    CompactWidgetCustomizeSheet(
        title = widgetTitle,
        icon = Icons.Rounded.Palette,
        doneButtonTag = "widget_style_done_button",
        sheetTag = "widget_style_customize_sheet",
        onDismiss = onDismiss
    ) {
        if (temperatureUnit != null && onSelectTemperatureUnit != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Temperature",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TemperatureUnit.entries.forEach { unit ->
                        val selected = unit == temperatureUnit
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectTemperatureUnit(unit) }
                                .testTag("widget_style_temp_${unit.name.lowercase()}")
                        ) {
                            Text(
                                text = unit.symbol,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Background opacity",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${(backgroundOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            FixelThinSlider(
                value = backgroundOpacity.coerceIn(0f, 1f),
                onValueChange = onChangeBackgroundOpacity,
                valueRange = 0f..1f
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Accent color",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            WidgetAccentSwatchRow(
                selected = accentColor,
                onSelect = onSelectAccentColor
            )
        }

        if (onSelectTapApp != null) {
            WidgetTapAppSettingsRow(
                widgetType = widgetType,
                tapAppComponentKey = tapAppComponentKey,
                installedApps = installedApps,
                onClick = { showTapAppPicker = true },
                testTag = "widget_style_tap_app_row"
            )
        }
    }

    if (showTapAppPicker && onSelectTapApp != null) {
        WidgetTapAppPickerDialog(
            widgetType = widgetType,
            currentTapAppKey = tapAppComponentKey,
            installedApps = installedApps,
            appIconCache = appIconCache,
            onSelectApp = { key ->
                onSelectTapApp(key)
                showTapAppPicker = false
            },
            onDismiss = { showTapAppPicker = false }
        )
    }
}

@Composable
private fun CompactWidgetCustomizeSheet(
    title: String,
    icon: ImageVector,
    doneButtonTag: String,
    sheetTag: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.14f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
    ) {
        val maxSheetHeight = (maxHeight * 0.50f).coerceAtLeast(220.dp)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            tonalElevation = 8.dp,
            shadowElevation = 16.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(max = maxSheetHeight)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag(sheetTag)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 32.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 2.dp, bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag(doneButtonTag)
                    ) {
                        Text("Done")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    content = content
                )
            }
        }
    }
}

fun defaultWidgetTapAppLabel(widgetType: WidgetType): String = when (widgetType) {
    WidgetType.DIGITAL_CLOCK -> "Default (Clock app)"
    WidgetType.CALENDAR -> "Default (Calendar app)"
    WidgetType.WEATHER -> "Default (Weather app / Refresh)"
    WidgetType.WALLPAPER_CHANGER -> "Default (Next wallpaper)"
}

fun resolveWidgetTapAppSummary(
    widgetType: WidgetType,
    tapAppComponentKey: String?,
    installedApps: List<AppInfo>
): String {
    val key = tapAppComponentKey?.trim()?.takeIf { it.isNotEmpty() }
        ?: return defaultWidgetTapAppLabel(widgetType)
    val app = installedApps.firstOrNull { it.componentKey == key || it.packageName == key }
    return app?.label ?: key.substringBefore('/')
}

@Composable
private fun WidgetTapAppSettingsRow(
    widgetType: WidgetType,
    tapAppComponentKey: String?,
    installedApps: List<AppInfo>,
    onClick: () -> Unit,
    testTag: String
) {
    val summary = remember(widgetType, tapAppComponentKey, installedApps) {
        resolveWidgetTapAppSummary(widgetType, tapAppComponentKey, installedApps)
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Open on tap",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Choose app",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun WidgetTapAppPickerDialog(
    widgetType: WidgetType,
    currentTapAppKey: String?,
    installedApps: List<AppInfo>,
    appIconCache: AppIconCache? = null,
    onSelectApp: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            installedApps
        } else {
            installedApps.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "${widgetType.displayName} tap action",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search apps") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("widget_tap_app_search_input")
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    item(key = "__default__") {
                        val isDefault = currentTapAppKey.isNullOrBlank()
                        Surface(
                            color = if (isDefault) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectApp(null) }
                                .testTag("widget_tap_app_default_option")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = defaultWidgetTapAppLabel(widgetType),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isDefault) FontWeight.SemiBold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Use built-in system behavior",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isDefault) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    items(
                        items = filteredApps,
                        key = { it.componentKey }
                    ) { app ->
                        val isSelected = currentTapAppKey == app.componentKey ||
                            currentTapAppKey == app.packageName
                        WidgetTapAppPickerItemRow(
                            app = app,
                            appIconCache = appIconCache,
                            selected = isSelected,
                            onClick = { onSelectApp(app.componentKey) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun WidgetTapAppPickerItemRow(
    app: AppInfo,
    appIconCache: AppIconCache?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bmp by produceState<ImageBitmap?>(
        initialValue = null,
        app.componentKey,
        appIconCache
    ) {
        value = appIconCache?.loadAppIcon(
            componentKey = app.componentKey,
            packageName = app.packageName,
            activityName = app.activityName
        )
    }

    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("widget_tap_app_option_${app.packageName}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                val loaded = bmp
                if (loaded != null) {
                    Image(
                        bitmap = loaded,
                        contentDescription = app.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = app.label.take(1).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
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
            .padding(vertical = 1.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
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
    onDismiss: () -> Unit,
    alignAtTop: Boolean = false
) {
    // Non-blocking overlay so the widget's resize edges remain immediately visible and interactive.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (alignAtTop) {
                    Modifier.statusBarsPadding().padding(top = 18.dp, start = 20.dp, end = 20.dp)
                } else {
                    Modifier.navigationBarsPadding().padding(bottom = 24.dp, start = 20.dp, end = 20.dp)
                }
            ),
        contentAlignment = if (alignAtTop) Alignment.TopCenter else Alignment.BottomCenter
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f),
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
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
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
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
                            text = "$widgetSpanLabel · Tap an edge to resize",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("widget_menu_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close widget menu",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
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

@Composable
private fun WallpaperChangerWidget(
    spanCols: Int,
    spanRows: Int,
    previewUri: String?,
    fallbackDrawableRes: Int,
    folderName: String?,
    imageCount: Int,
    hasFolder: Boolean,
    cornerRadiusDp: Dp,
    backgroundOpacity: Float,
    accentColor: WidgetAccentColor = WidgetAccentColor.THEME_ICONS,
    iconSize: Dp? = null,
    iconShape: IconShapeOption = IconShapeOption.CIRCLE,
    compactIconPadding: Boolean = false,
    showLabel: Boolean = false,
    labelTextScale: Float = 1.0f,
    twoLineLabels: Boolean = false
) {
    if (spanCols <= 1 && spanRows <= 1) {
        val targetShape = remember(iconShape) { iconShapeFor(iconShape) }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compactIconPadding) 1.dp else 2.dp,
                    vertical = if (compactIconPadding) 2.dp else 4.dp
                )
        ) {
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                val resolvedSize = iconSize ?: (maxWidth - 4.dp).coerceIn(36.dp, 68.dp)
                Box(
                    modifier = Modifier
                        .size(resolvedSize)
                        .clip(targetShape)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_wallpaper_changer_tile),
                        contentDescription = "Wallpaper Changer",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            if (showLabel) {
                Spacer(modifier = Modifier.height(if (compactIconPadding) 3.dp else 5.dp))
                val fontSize = (11.5f * labelTextScale).sp
                Text(
                    text = "Wallpaper",
                    maxLines = if (twoLineLabels) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    color = Color.White,
                    style = TextStyle(
                        fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                        fontSize = fontSize,
                        lineHeight = (13.5f * labelTextScale).sp,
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
        return
    }

    val (primaryAccent, _) = accentColor.resolveAccentPair()
    FixelWidgetBackdropBox(
        backgroundOpacity = backgroundOpacity,
        cornerRadiusDp = cornerRadiusDp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_wallpaper_changer_tile),
                contentDescription = "Wallpaper Changer",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, primaryAccent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasFolder) {
                        folderName?.takeIf { it.isNotBlank() } ?: "Random wallpaper"
                    } else {
                        "Wallpaper Changer"
                    },
                    style = TextStyle(
                        color = FixelTextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        shadow = WidgetTextShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hasFolder && imageCount > 0) {
                        "$imageCount photos · Tap"
                    } else {
                        "Tap to pick folder"
                    },
                    style = TextStyle(
                        color = FixelTextMuted,
                        fontSize = 11.sp,
                        shadow = WidgetTextShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}



