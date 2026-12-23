package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppIconCache
import com.example.model.AppInfo
import com.example.model.LockScreenElement
import com.example.model.LockScreenElementKind
import com.example.model.WallpaperPreset
import com.example.ui.LauncherUiState
import com.example.ui.components.AppIconItem
import com.example.ui.components.toHomeIconVisualStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperAndStyleSheet(
    state: LauncherUiState,
    appIconCache: AppIconCache,
    onBack: () -> Unit,
    onSelectWallpaperPreset: (WallpaperPreset) -> Unit,
    onSelectCustomWallpaper: (String) -> Unit,
    onMoveLockScreenElement: (elementId: String, xFraction: Float, yFraction: Float) -> Unit,
    onToggleLockScreenElement: (elementId: String) -> Unit,
    onResetLockScreenLayout: () -> Unit,
    onUpdateClockOptions: (showWeather: Boolean?, showDate: Boolean?, showSeconds: Boolean?) -> Unit,
    onMoveHomeClockWidget: () -> Unit
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let { onSelectCustomWallpaper(it.toString()) }
        }
    )

    val previewApps = remember(state.dockApps, state.visibleDrawerApps) {
        (state.dockApps + state.visibleDrawerApps).distinctBy { it.componentKey }.take(4)
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Lock screen, 1 = Home screen
    var selectedElementId by remember { mutableStateOf<String?>("lock_clock") }
    var showFullscreenLockPreview by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("wallpapers_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.wallpapers),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("wallpapers_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("wallpaper_tab_lock_screen")
                ) {
                    Text("Lock screen")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("wallpaper_tab_home_screen")
                ) {
                    Text("Home screen")
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (selectedTab == 0) {
                    item {
                        LockScreenInteractiveEditorCard(
                            state = state,
                            selectedElementId = selectedElementId,
                            onSelectElement = { id -> selectedElementId = id },
                            onMoveElement = onMoveLockScreenElement,
                            onOpenFullscreen = { showFullscreenLockPreview = true },
                            onResetPositions = onResetLockScreenLayout
                        )
                    }

                    item {
                        ClockCustomizationCard(
                            showWeather = state.settings.clockShowWeather,
                            showDate = state.settings.clockShowDate,
                            showSeconds = state.settings.clockShowSeconds,
                            primaryMoveLabel = "Move Lock Clock",
                            secondaryMoveLabel = "Move Home Clock Widget",
                            onPrimaryMoveClick = {
                                val clockElement = state.settings.lockScreenElements.find { it.id == "lock_clock" }
                                if (clockElement != null && !clockElement.isEnabled) {
                                    onToggleLockScreenElement("lock_clock")
                                }
                                selectedElementId = "lock_clock"
                            },
                            onSecondaryMoveClick = onMoveHomeClockWidget,
                            onUpdateClockOptions = onUpdateClockOptions
                        )
                    }

                    item {
                        LockScreenElementsControlCard(
                            elements = state.settings.lockScreenElements,
                            selectedElementId = selectedElementId,
                            onSelectForMove = { element ->
                                if (!element.isEnabled) {
                                    onToggleLockScreenElement(element.id)
                                }
                                selectedElementId = element.id
                            },
                            onToggleElement = onToggleLockScreenElement,
                            onResetPositions = onResetLockScreenLayout
                        )
                    }
                } else {
                    item {
                        LiveHomePreviewCard(
                            state = state,
                            previewApps = previewApps,
                            appIconCache = appIconCache
                        )
                    }

                    item {
                        ClockCustomizationCard(
                            showWeather = state.settings.clockShowWeather,
                            showDate = state.settings.clockShowDate,
                            showSeconds = state.settings.clockShowSeconds,
                            primaryMoveLabel = "Move Clock Widget",
                            secondaryMoveLabel = null,
                            onPrimaryMoveClick = onMoveHomeClockWidget,
                            onSecondaryMoveClick = null,
                            onUpdateClockOptions = onUpdateClockOptions
                        )
                    }
                }

                item {
                    WallpaperPickerCard(
                        state = state,
                        onPickCustomPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onSelectWallpaperPreset = onSelectWallpaperPreset
                    )
                }
            }
        }
    }

    if (showFullscreenLockPreview) {
        Dialog(
            onDismissRequest = { showFullscreenLockPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                LockScreenCanvas(
                    state = state,
                    selectedElementId = selectedElementId,
                    compactPreview = false,
                    onSelectElement = { selectedElementId = it },
                    onMoveElement = onMoveLockScreenElement,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                ) {
                    IconButton(onClick = { showFullscreenLockPreview = false }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close fullscreen lock preview",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LockScreenInteractiveEditorCard(
    state: LauncherUiState,
    selectedElementId: String?,
    onSelectElement: (String?) -> Unit,
    onMoveElement: (String, Float, Float) -> Unit,
    onOpenFullscreen: () -> Unit,
    onResetPositions: () -> Unit
) {
    val selectedElement = state.settings.lockScreenElements.find { it.id == selectedElementId && it.isEnabled }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lock screen layout",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (selectedElement != null) {
                            "Drag any item or tap canvas to place ${selectedElement.title}"
                        } else {
                            "Drag the clock, icons, or widgets anywhere"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenFullscreen,
                    modifier = Modifier.testTag("lock_screen_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "Fullscreen lock preview"
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .testTag("lock_screen_canvas")
            ) {
                LockScreenCanvas(
                    state = state,
                    selectedElementId = selectedElementId,
                    compactPreview = true,
                    onSelectElement = onSelectElement,
                    onMoveElement = onMoveElement,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = { onSelectElement("lock_clock") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lock_move_clock_quick_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenWith,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Move Clock", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onResetPositions,
                    modifier = Modifier.testTag("lock_reset_layout_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LockScreenCanvas(
    state: LauncherUiState,
    selectedElementId: String?,
    compactPreview: Boolean,
    onSelectElement: (String?) -> Unit,
    onMoveElement: (String, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var activeDragId by remember { mutableStateOf<String?>(null) }
    var dragPreviewX by remember { mutableStateOf(0.5f) }
    var dragPreviewY by remember { mutableStateOf(0.5f) }

    val latestSelectedId by rememberUpdatedState(selectedElementId)
    val latestOnSelect by rememberUpdatedState(onSelectElement)
    val latestOnMove by rememberUpdatedState(onMoveElement)

    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        WallpaperPreviewImage(
            customWallpaperUri = state.settings.customWallpaperUri,
            presetDrawableRes = state.activeWallpaper.drawableRes
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.12f),
                            Color.Black.copy(alpha = 0.36f)
                        )
                    )
                )
                .pointerInput(widthPx, heightPx) {
                    detectTapGestures { offset ->
                        val targetId = latestSelectedId
                        if (targetId != null) {
                            val nx = (offset.x / widthPx).coerceIn(0.08f, 0.92f)
                            val ny = (offset.y / heightPx).coerceIn(0.08f, 0.92f)
                            latestOnMove(targetId, nx, ny)
                        }
                    }
                }
        )

        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Lock status",
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
                .size(18.dp)
        )

        state.settings.lockScreenElements
            .filter { it.isEnabled }
            .forEach { element ->
                val isDragging = activeDragId == element.id
                val isSelected = selectedElementId == element.id
                val xFrac = if (isDragging) dragPreviewX else element.xFraction
                val yFrac = if (isDragging) dragPreviewY else element.yFraction

                var itemWidthPx by remember(element.id) { mutableIntStateOf(0) }
                var itemHeightPx by remember(element.id) { mutableIntStateOf(0) }

                val centerOffsetX = (xFrac * widthPx - itemWidthPx / 2f).roundToInt()
                val centerOffsetY = (yFrac * heightPx - itemHeightPx / 2f).roundToInt()

                Box(
                    modifier = Modifier
                        .offset { IntOffset(centerOffsetX, centerOffsetY) }
                        .pointerInput(element.id, widthPx, heightPx) {
                            detectDragGestures(
                                onDragStart = {
                                    latestOnSelect(element.id)
                                    activeDragId = element.id
                                    dragPreviewX = element.xFraction
                                    dragPreviewY = element.yFraction
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragPreviewX = (dragPreviewX + dragAmount.x / widthPx).coerceIn(0.08f, 0.92f)
                                    dragPreviewY = (dragPreviewY + dragAmount.y / heightPx).coerceIn(0.08f, 0.92f)
                                },
                                onDragEnd = {
                                    if (activeDragId == element.id) {
                                        latestOnMove(element.id, dragPreviewX, dragPreviewY)
                                        activeDragId = null
                                    }
                                },
                                onDragCancel = {
                                    activeDragId = null
                                }
                            )
                        }
                        .clickable { latestOnSelect(element.id) }
                        .let { mod ->
                            if (isSelected) {
                                mod
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(
                                        width = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            } else {
                                mod
                            }
                        }
                        .padding(4.dp)
                        .testTag("lock_element_${element.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.ui.layout.Layout(
                        content = {
                            LockScreenElementView(
                                element = element,
                                state = state,
                                compact = compactPreview
                            )
                        }
                    ) { measurables, constraints ->
                        val placeable = measurables.first().measure(constraints)
                        itemWidthPx = placeable.width
                        itemHeightPx = placeable.height
                        layout(placeable.width, placeable.height) {
                            placeable.place(0, 0)
                        }
                    }
                }
            }
    }
}

@Composable
private fun LockScreenElementView(
    element: LockScreenElement,
    state: LauncherUiState,
    compact: Boolean
) {
    val shadow = Shadow(
        color = Color.Black.copy(alpha = 0.45f),
        offset = Offset(0f, 2f),
        blurRadius = 6f
    )
    val showSeconds = state.settings.clockShowSeconds
    val showDate = state.settings.clockShowDate
    val showWeather = state.settings.clockShowWeather
    val displayTime = if (showSeconds) {
        state.formattedTimeWithSeconds.ifEmpty { "7:48:00" }
    } else {
        state.formattedTime.ifEmpty { "7:48" }
    }

    when (element.kind) {
        LockScreenElementKind.CLOCK -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = displayTime,
                    color = Color.White,
                    style = TextStyle(
                        fontSize = when {
                            compact && showSeconds -> 36.sp
                            compact -> 44.sp
                            showSeconds -> 52.sp
                            else -> 64.sp
                        },
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1).sp,
                        shadow = shadow
                    ),
                    maxLines = 1
                )
                if (showDate || showWeather) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showDate) {
                            Text(
                                text = state.formattedDate.ifEmpty { "Sun, Dec 6" },
                                color = Color.White.copy(alpha = 0.92f),
                                style = TextStyle(
                                    fontSize = if (compact) 12.sp else 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    shadow = shadow
                                ),
                                maxLines = 1
                            )
                        }
                        if (showDate && showWeather) {
                            Text(
                                text = "•",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = if (compact) 12.sp else 14.sp
                            )
                        }
                        if (showWeather) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = "Weather",
                                tint = Color(0xFFFFCA58),
                                modifier = Modifier.size(if (compact) 13.dp else 16.dp)
                            )
                            Text(
                                text = "68°F",
                                color = Color.White.copy(alpha = 0.92f),
                                style = TextStyle(
                                    fontSize = if (compact) 12.sp else 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    shadow = shadow
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        LockScreenElementKind.WIDGET -> {
            when (element.iconKey) {
                "weather" -> {
                    Surface(
                        color = Color.Black.copy(alpha = 0.38f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = "Weather widget",
                                tint = Color(0xFFFFCA58),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (showWeather) "68°F • Clear" else "At a Glance",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
                else -> {
                    Surface(
                        color = Color.Black.copy(alpha = 0.38f),
                        shape = CircleShape
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = "Battery widget",
                                tint = Color(0xFF9DF0B8),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${state.batteryStatus.levelPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        LockScreenElementKind.ICON -> {
            val iconVector = lockIconVector(element.iconKey)
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = CircleShape,
                modifier = Modifier.size(if (compact) 40.dp else 48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = element.title,
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 20.dp else 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockCustomizationCard(
    showWeather: Boolean,
    showDate: Boolean,
    showSeconds: Boolean,
    primaryMoveLabel: String,
    secondaryMoveLabel: String?,
    onPrimaryMoveClick: () -> Unit,
    onSecondaryMoveClick: (() -> Unit)?,
    onUpdateClockOptions: (showWeather: Boolean?, showDate: Boolean?, showSeconds: Boolean?) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Clock widget options",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Move clock or customize date, weather, and seconds",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                FilledTonalButton(
                    onClick = onPrimaryMoveClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("clock_card_primary_move_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DriveFileMove,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(primaryMoveLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (secondaryMoveLabel != null && onSecondaryMoveClick != null) {
                    OutlinedButton(
                        onClick = onSecondaryMoveClick,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clock_card_secondary_move_button")
                    ) {
                        Text(secondaryMoveLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            WallpaperSwitchRow(
                label = "Weather",
                subtitle = "Show temperature & condition on clock",
                checked = showWeather,
                onCheckedChange = { onUpdateClockOptions(it, null, null) },
                testTag = "wallpaper_clock_weather_switch"
            )
            WallpaperSwitchRow(
                label = "Date",
                subtitle = "Include day and date with clock",
                checked = showDate,
                onCheckedChange = { onUpdateClockOptions(null, it, null) },
                testTag = "wallpaper_clock_date_switch"
            )
            WallpaperSwitchRow(
                label = "Seconds",
                subtitle = "Show live ticking seconds",
                checked = showSeconds,
                onCheckedChange = { onUpdateClockOptions(null, null, it) },
                testTag = "wallpaper_clock_seconds_switch"
            )
        }
    }
}

@Composable
private fun LockScreenElementsControlCard(
    elements: List<LockScreenElement>,
    selectedElementId: String?,
    onSelectForMove: (LockScreenElement) -> Unit,
    onToggleElement: (String) -> Unit,
    onResetPositions: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lock screen icons & widgets",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Select Move or drag directly on preview",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = onResetPositions) {
                    Text("Reset")
                }
            }

            elements.forEach { element ->
                val isSelected = selectedElementId == element.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = when (element.kind) {
                            LockScreenElementKind.CLOCK -> Icons.Rounded.Schedule
                            LockScreenElementKind.WIDGET -> Icons.Rounded.Widgets
                            LockScreenElementKind.ICON -> lockIconVector(element.iconKey)
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = element.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (element.kind) {
                                LockScreenElementKind.CLOCK -> "Lock screen clock"
                                LockScreenElementKind.WIDGET -> "Lock screen widget"
                                LockScreenElementKind.ICON -> "Lock screen shortcut icon"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectForMove(element) }
                            .testTag("lock_element_move_btn_${element.id}")
                    ) {
                        Text(
                            text = if (isSelected) "Moving" else "Move",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = element.isEnabled,
                        onCheckedChange = { onToggleElement(element.id) },
                        modifier = Modifier.testTag("lock_element_toggle_${element.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun WallpaperSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun WallpaperPickerCard(
    state: LauncherUiState,
    onPickCustomPhoto: () -> Unit,
    onSelectWallpaperPreset: (WallpaperPreset) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Choose wallpaper",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pixel artwork or pick a photo from your library",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .size(width = 112.dp, height = 180.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onPickCustomPhoto)
                            .testTag("pick_custom_wallpaper")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Choose photo",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.choose_photo),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                items(state.wallpaperPresets) { preset ->
                    val selected = state.settings.customWallpaperUri == null &&
                        state.settings.selectedWallpaperId == preset.id
                    Box(
                        modifier = Modifier
                            .size(width = 112.dp, height = 180.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { onSelectWallpaperPreset(preset) }
                            .testTag("wallpaper_preset_${preset.id}")
                    ) {
                        Image(
                            painter = painterResource(id = preset.drawableRes),
                            contentDescription = preset.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveHomePreviewCard(
    state: LauncherUiState,
    previewApps: List<AppInfo>,
    appIconCache: AppIconCache
) {
    val displayTime = if (state.settings.clockShowSeconds) {
        state.formattedTimeWithSeconds.ifEmpty { "7:48:00" }
    } else {
        state.formattedTime.ifEmpty { "7:48" }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(28.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(28.dp)
            )
    ) {
        WallpaperPreviewImage(
            customWallpaperUri = state.settings.customWallpaperUri,
            presetDrawableRes = state.activeWallpaper.drawableRes
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.24f))
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Text(
                    text = displayTime,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (state.settings.clockShowDate) {
                        Text(
                            text = state.formattedDate.ifEmpty { "Sun, Dec 6" },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    if (state.settings.clockShowDate && state.settings.clockShowWeather) {
                        Text(text = "•", color = Color.White.copy(alpha = 0.7f))
                    }
                    if (state.settings.clockShowWeather) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = "Weather",
                            tint = Color(0xFFFFCA58),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "68°F",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${state.activeWallpaper.name} • ${state.settings.gridSize.displayName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                previewApps.forEach { app ->
                    AppIconItem(
                        app = app,
                        appIconCache = appIconCache,
                        iconSize = (46f * state.settings.iconScale).dp,
                        showLabel = state.settings.showHomeLabels,
                        labelColor = Color.White,
                        hasTextShadow = true,
                        visualStyle = state.settings.toHomeIconVisualStyle(),
                        onClick = {},
                        onLongClick = {},
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun WallpaperPreviewImage(
    customWallpaperUri: String?,
    presetDrawableRes: Int
) {
    if (!customWallpaperUri.isNullOrBlank()) {
        AsyncImage(
            model = Uri.parse(customWallpaperUri),
            contentDescription = "Preview wallpaper",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Image(
            painter = painterResource(id = presetDrawableRes),
            contentDescription = "Preview wallpaper",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun lockIconVector(iconKey: String): ImageVector {
    return when (iconKey) {
        "phone" -> Icons.Rounded.Phone
        "flashlight" -> Icons.Rounded.FlashlightOn
        "camera" -> Icons.Rounded.PhotoCamera
        else -> Icons.Rounded.Lock
    }
}
