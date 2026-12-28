package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AppIconCache
import com.example.data.WallpaperRotationPlanner
import com.example.model.AppInfo
import com.example.model.ClockTextAccentColor
import com.example.model.WallpaperPreset
import com.example.model.WidgetType
import com.example.ui.LauncherUiState
import com.example.ui.components.AppIconItem
import com.example.ui.components.ClockTextAccentSwatchRow
import com.example.ui.components.CustomTimerDurationDialog
import com.example.ui.components.FixelClockWidget
import com.example.ui.components.SemifinalistClockPreset
import com.example.ui.components.computeTimerRemainingSeconds
import com.example.ui.components.formatTimerMmSs
import com.example.ui.components.toHomeIconVisualStyle
import com.example.ui.screens.settings.FixelThinSlider
import com.example.ui.theme.CLOCK_WIDGET_FONT_OPTIONS
import com.example.ui.theme.normalizeClockWidgetFontId
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WallpaperAndStyleSheet(
    state: LauncherUiState,
    appIconCache: AppIconCache,
    onBack: () -> Unit,
    onSelectWallpaperPreset: (WallpaperPreset) -> Unit,
    onSelectCustomWallpaper: (String) -> Unit,
    onImportWallpaperFolder: (Uri) -> Unit = {},
    onClearWallpaperFolder: () -> Unit = {},
    onRefreshWallpaperFolder: () -> Unit = {},
    onChangeWallpaperNow: () -> Unit = {},
    onToggleWallpaperAutoRotate: (Boolean) -> Unit = {},
    onSelectWallpaperRotationInterval: (Int) -> Unit = {},
    onToggleWallpaperDarken: (Boolean) -> Unit = {},
    onChangeWallpaperDarkTransparency: (Float) -> Unit = {},
    onUpdateClockOptions: (showWeather: Boolean?, showDate: Boolean?, showSeconds: Boolean?) -> Unit,
    onSelectClockPreset: (SemifinalistClockPreset) -> Unit = {},
    onSelectClockFont: (String) -> Unit = {},
    onChangeClockSizeScale: (Float) -> Unit = {},
    onChangeClockSubheaderSizeScale: (Float) -> Unit = {},
    onSelectClockHeaderColor: (ClockTextAccentColor) -> Unit = {},
    onSelectClockSubheaderColor: (ClockTextAccentColor) -> Unit = {},
    onToggleClock24Hour: (Boolean) -> Unit = {},
    onToggleClockShowTime: (Boolean) -> Unit = {},
    onToggleClockStatusDot: (Boolean) -> Unit = {},
    onToggleClockSlimBar: (Boolean) -> Unit = {},
    onToggleClockTimer: (Boolean) -> Unit = {},
    onSelectClockTimerDuration: (Int) -> Unit = {},
    onToggleClockTimerRunning: () -> Unit = {},
    onResetClockTimer: () -> Unit = {},
    onStopClockTimerAlarm: () -> Unit = {},
    onPreviewClockTimerAlarm: () -> Unit = {},
    onMoveHomeClockWidget: () -> Unit
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            uri?.let { onSelectCustomWallpaper(it.toString()) }
        }
    )

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
        onResult = { treeUri ->
            treeUri?.let { onImportWallpaperFolder(it) }
        }
    )

    val previewApps = remember(state.dockApps, state.visibleDrawerApps) {
        (state.dockApps + state.visibleDrawerApps).distinctBy { it.componentKey }.take(5)
    }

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

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val homePreviewHeight = (maxHeight * 0.30f).coerceIn(176.dp, 232.dp)

                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                            .testTag("wallpaper_pinned_preview")
                    ) {
                        LiveHomePreviewCard(
                            state = state,
                            previewApps = previewApps,
                            appIconCache = appIconCache,
                            previewHeight = homePreviewHeight
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("wallpaper_settings_scroll_list")
                    ) {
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

                        item {
                            WallpaperDarkenCard(
                                darkenEnabled = state.fixelSettings.wallpaperDarkenEnabled,
                                darkTransparency = state.fixelSettings.wallpaperDarkTransparency,
                                onToggleDarken = onToggleWallpaperDarken,
                                onChangeDarkTransparency = onChangeWallpaperDarkTransparency
                            )
                        }

                        item {
                            ClockCustomizationCard(
                                state = state,
                                onMoveHomeClockWidget = onMoveHomeClockWidget,
                                onUpdateClockOptions = onUpdateClockOptions,
                                onSelectClockPreset = onSelectClockPreset,
                                onSelectClockFont = onSelectClockFont,
                                onChangeClockSizeScale = onChangeClockSizeScale,
                                onChangeClockSubheaderSizeScale = onChangeClockSubheaderSizeScale,
                                onSelectClockHeaderColor = onSelectClockHeaderColor,
                                onSelectClockSubheaderColor = onSelectClockSubheaderColor,
                                onToggleClock24Hour = onToggleClock24Hour,
                                onToggleClockShowTime = onToggleClockShowTime,
                                onToggleClockStatusDot = onToggleClockStatusDot,
                                onToggleClockSlimBar = onToggleClockSlimBar,
                                onToggleClockTimer = onToggleClockTimer,
                                onSelectClockTimerDuration = onSelectClockTimerDuration,
                                onToggleClockTimerRunning = onToggleClockTimerRunning,
                                onResetClockTimer = onResetClockTimer,
                                onStopClockTimerAlarm = onStopClockTimerAlarm,
                                onPreviewClockTimerAlarm = onPreviewClockTimerAlarm
                            )
                        }

                        item {
                            WallpaperFolderChangerCard(
                                state = state,
                                onPickFolder = {
                                    val initial = state.settings.wallpaperFolderTreeUri?.let {
                                        runCatching { Uri.parse(it) }.getOrNull()
                                    }
                                    folderPickerLauncher.launch(initial)
                                },
                                onRefreshFolder = onRefreshWallpaperFolder,
                                onClearFolder = onClearWallpaperFolder,
                                onChangeNow = onChangeWallpaperNow,
                                onToggleAutoRotate = onToggleWallpaperAutoRotate,
                                onSelectIntervalHours = onSelectWallpaperRotationInterval,
                                onSelectThumbnail = onSelectCustomWallpaper
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockCustomizationCard(
    state: LauncherUiState,
    onMoveHomeClockWidget: () -> Unit,
    onUpdateClockOptions: (showWeather: Boolean?, showDate: Boolean?, showSeconds: Boolean?) -> Unit,
    onSelectClockPreset: (SemifinalistClockPreset) -> Unit,
    onSelectClockFont: (String) -> Unit,
    onChangeClockSizeScale: (Float) -> Unit,
    onChangeClockSubheaderSizeScale: (Float) -> Unit,
    onSelectClockHeaderColor: (ClockTextAccentColor) -> Unit,
    onSelectClockSubheaderColor: (ClockTextAccentColor) -> Unit,
    onToggleClock24Hour: (Boolean) -> Unit,
    onToggleClockShowTime: (Boolean) -> Unit,
    onToggleClockStatusDot: (Boolean) -> Unit,
    onToggleClockSlimBar: (Boolean) -> Unit,
    onToggleClockTimer: (Boolean) -> Unit,
    onSelectClockTimerDuration: (Int) -> Unit,
    onToggleClockTimerRunning: () -> Unit,
    onResetClockTimer: () -> Unit,
    onStopClockTimerAlarm: () -> Unit,
    onPreviewClockTimerAlarm: () -> Unit
) {
    val fixel = state.fixelSettings
    val selectedPreset = SemifinalistClockPreset.fromRaw(fixel.clockPreset)
    val selectedFontId = normalizeClockWidgetFontId(fixel.clockFontFamily)
    val isTimerRunning = fixel.clockTimerEndEpochMs > 0L
    val isTimerRinging = state.isTimerRinging
    var showCustomTimerDialog by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        text = "Home clock style",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Preset layout, typography, minimalist status bar & timer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FilledTonalButton(
                onClick = onMoveHomeClockWidget,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clock_card_primary_move_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DriveFileMove,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Move Clock Widget", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Preset layout",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    SemifinalistClockPreset.entries.forEach { preset ->
                        val selected = preset == selectedPreset
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectClockPreset(preset) },
                            label = { Text("${preset.indexNumber} · ${preset.shortLabel}") },
                            modifier = Modifier.testTag("wallpaper_clock_preset_${preset.indexNumber}")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Clock font",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    CLOCK_WIDGET_FONT_OPTIONS.forEach { option ->
                        val selected = option.id == selectedFontId
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectClockFont(option.id) },
                            label = { Text(option.displayName) },
                            modifier = Modifier.testTag(
                                "wallpaper_clock_font_${option.id.lowercase().replace(' ', '_')}"
                            )
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Font / text size",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${(fixel.clockSizeScale * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FixelThinSlider(
                    value = fixel.clockSizeScale.coerceIn(0.70f, 2.00f),
                    onValueChange = { next ->
                        val snapped = ((next * 20f).roundToInt() / 20f).coerceIn(0.70f, 2.00f)
                        onChangeClockSizeScale(snapped)
                    },
                    valueRange = 0.70f..2.00f,
                    steps = 25,
                    modifier = Modifier.testTag("wallpaper_clock_text_size_slider")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sub-header font size",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${(fixel.clockSubheaderSizeScale * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FixelThinSlider(
                    value = fixel.clockSubheaderSizeScale.coerceIn(0.70f, 2.00f),
                    onValueChange = { next ->
                        val snapped = ((next * 20f).roundToInt() / 20f).coerceIn(0.70f, 2.00f)
                        onChangeClockSubheaderSizeScale(snapped)
                    },
                    valueRange = 0.70f..2.00f,
                    steps = 25,
                    modifier = Modifier.testTag("wallpaper_clock_subheader_size_slider")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Header accent color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                ClockTextAccentSwatchRow(
                    selected = fixel.clockHeaderColor,
                    onSelect = onSelectClockHeaderColor,
                    testTagPrefix = "wallpaper_clock_header_color"
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Sub-header accent color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                ClockTextAccentSwatchRow(
                    selected = fixel.clockSubheaderColor,
                    onSelect = onSelectClockSubheaderColor,
                    testTagPrefix = "wallpaper_clock_subheader_color"
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))

            WallpaperSwitchRow(
                label = "Show time",
                subtitle = "Display hour and minute readout",
                checked = fixel.clockShowClock,
                onCheckedChange = onToggleClockShowTime,
                testTag = "wallpaper_clock_show_time_switch"
            )
            WallpaperSwitchRow(
                label = "24-hour clock",
                subtitle = "Use 24-hour time formatting",
                checked = fixel.clockUse24Hour,
                onCheckedChange = onToggleClock24Hour,
                testTag = "wallpaper_clock_24h_switch"
            )
            WallpaperSwitchRow(
                label = "Date",
                subtitle = "Include day and date header",
                checked = state.settings.clockShowDate,
                onCheckedChange = { onUpdateClockOptions(null, it, null) },
                testTag = "wallpaper_clock_date_switch"
            )
            WallpaperSwitchRow(
                label = "Weather",
                subtitle = "Show temperature and condition on clock",
                checked = state.settings.clockShowWeather,
                onCheckedChange = { onUpdateClockOptions(it, null, null) },
                testTag = "wallpaper_clock_weather_switch"
            )
            WallpaperSwitchRow(
                label = "Seconds",
                subtitle = "Show live ticking seconds",
                checked = state.settings.clockShowSeconds,
                onCheckedChange = { onUpdateClockOptions(null, null, it) },
                testTag = "wallpaper_clock_seconds_switch"
            )
            WallpaperSwitchRow(
                label = "Status indicator dot",
                subtitle = "Minimalist status accent dot",
                checked = fixel.clockShowStatusDot,
                onCheckedChange = onToggleClockStatusDot,
                testTag = "wallpaper_clock_status_dot_switch"
            )
            WallpaperSwitchRow(
                label = "Slim pill bar",
                subtitle = "Soft underline capsule beneath date presets",
                checked = fixel.clockShowSlimBar,
                onCheckedChange = onToggleClockSlimBar,
                testTag = "wallpaper_clock_slim_bar_switch"
            )
            WallpaperSwitchRow(
                label = "Countdown timer",
                subtitle = "Show interactive timer pill on clock widget",
                checked = fixel.clockShowTimer,
                onCheckedChange = onToggleClockTimer,
                testTag = "wallpaper_clock_timer_switch"
            )

            if (fixel.clockShowTimer) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        val remaining = computeTimerRemainingSeconds(
                            durationSec = fixel.clockTimerDurationSec,
                            endEpochMs = fixel.clockTimerEndEpochMs,
                            pausedRemainingSec = fixel.clockTimerPausedRemainingSec
                        )
                        val presetDurations = listOf(60 to "1m", 300 to "5m", 600 to "10m", 900 to "15m")
                        val isCustomDuration = presetDurations.none { it.first == fixel.clockTimerDurationSec }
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
                                        text = "Custom: ${formatTimerMmSs(fixel.clockTimerDurationSec)}",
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
                                    onClick = onPreviewClockTimerAlarm,
                                    modifier = Modifier.testTag("wallpaper_clock_timer_test_sound")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Test alarm sound",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (isTimerRinging) {
                                    Button(
                                        onClick = onStopClockTimerAlarm,
                                        modifier = Modifier.testTag("wallpaper_clock_timer_stop_alarm")
                                    ) {
                                        Text("Stop")
                                    }
                                } else {
                                    FilledTonalButton(
                                        onClick = onToggleClockTimerRunning,
                                        modifier = Modifier.testTag("wallpaper_clock_timer_play_pause")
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
                                        onClick = onResetClockTimer,
                                        modifier = Modifier.testTag("wallpaper_clock_timer_reset")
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
                                val selected = fixel.clockTimerDurationSec == sec
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectClockTimerDuration(sec) }
                                        .testTag("wallpaper_clock_timer_duration_$sec")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 8.dp)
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
                                    .testTag("wallpaper_clock_timer_custom_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isCustomDuration) formatTimerMmSs(fixel.clockTimerDurationSec) else "Custom",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isCustomDuration) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomTimerDialog) {
        CustomTimerDurationDialog(
            initialSeconds = fixel.clockTimerDurationSec,
            onConfirmSeconds = { sec ->
                onSelectClockTimerDuration(sec)
                showCustomTimerDialog = false
            },
            onDismiss = { showCustomTimerDialog = false }
        )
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
            .minimumInteractiveComponentSize()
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
                text = "Fixel curated artwork or pick a photo from your library",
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
                        val context = LocalContext.current
                        val thumbReq = remember(preset.drawableRes, context) {
                            ImageRequest.Builder(context)
                                .data(preset.drawableRes)
                                .size(360, 600)
                                .crossfade(120)
                                .build()
                        }
                        AsyncImage(
                            model = thumbReq,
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
private fun WallpaperDarkenCard(
    darkenEnabled: Boolean,
    darkTransparency: Float,
    onToggleDarken: (Boolean) -> Unit,
    onChangeDarkTransparency: (Float) -> Unit
) {
    val clampedAlpha = darkTransparency.coerceIn(0f, 0.90f)
    val percentLabel = "${(clampedAlpha * 100f).roundToInt()}%"

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallpaper_darken_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            WallpaperSwitchRow(
                label = "Darken wallpaper",
                subtitle = "Dim the Home background for crisp icon & clock readability",
                checked = darkenEnabled,
                onCheckedChange = onToggleDarken,
                testTag = "wallpaper_darken_switch"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Dark transparency",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (darkenEnabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    text = if (darkenEnabled) percentLabel else "Off ($percentLabel)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (darkenEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.testTag("wallpaper_darken_percent_label")
                )
            }

            FixelThinSlider(
                value = clampedAlpha,
                onValueChange = { onChangeDarkTransparency(it.coerceIn(0.05f, 0.90f)) },
                valueRange = 0.05f..0.90f,
                modifier = Modifier.testTag("wallpaper_darken_slider")
            )
        }
    }
}

@Composable
private fun WallpaperFolderChangerCard(
    state: LauncherUiState,
    onPickFolder: () -> Unit,
    onRefreshFolder: () -> Unit,
    onClearFolder: () -> Unit,
    onChangeNow: () -> Unit,
    onToggleAutoRotate: (Boolean) -> Unit,
    onSelectIntervalHours: (Int) -> Unit,
    onSelectThumbnail: (String) -> Unit
) {
    val settings = state.settings
    val hasFolder = !settings.wallpaperFolderTreeUri.isNullOrBlank()
    val imageUris = settings.wallpaperFolderImageUris
    val activeUri = settings.lastRotatedWallpaperUri ?: settings.customWallpaperUri

    LaunchedEffect(settings.wallpaperFolderTreeUri) {
        if (hasFolder) {
            onRefreshFolder()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallpaper_folder_changer_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_wallpaper_changer_tile),
                        contentDescription = "Wallpaper Changer",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wallpaper folder & randomizer",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (hasFolder) {
                            val name = settings.wallpaperFolderName ?: "Selected folder"
                            "$name · ${imageUris.size} ${if (imageUris.size == 1) "image" else "images"}"
                        } else {
                            "Import a folder via Android file picker to rotate Home wallpapers"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (hasFolder) {
                    IconButton(
                        onClick = onRefreshFolder,
                        modifier = Modifier.testTag("wallpaper_folder_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Rescan folder"
                        )
                    }
                }
            }

            if (!settings.wallpaperRotationError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = settings.wallpaperRotationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = onPickFolder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wallpaper_pick_folder_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreateNewFolder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (hasFolder) "Replace folder" else "Select folder")
                }

                if (hasFolder) {
                    OutlinedButton(
                        onClick = onClearFolder,
                        modifier = Modifier.testTag("wallpaper_clear_folder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear folder",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }

            if (imageUris.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallpaper_folder_thumbnails")
                ) {
                    items(imageUris.take(24), key = { it }) { uriStr ->
                        val isCurrent = activeUri == uriStr
                        Box(
                            modifier = Modifier
                                .size(width = 64.dp, height = 96.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isCurrent) 2.5.dp else 1.dp,
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onSelectThumbnail(uriStr) }
                        ) {
                            AsyncImage(
                                model = Uri.parse(uriStr),
                                contentDescription = "Folder wallpaper thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Button(
                    onClick = onChangeNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallpaper_change_now_button")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_wallpaper_changer_tile),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Change wallpaper now")
                }
            }

            HorizontalDivider()

            WallpaperSwitchRow(
                label = "Auto-rotate Home wallpaper",
                subtitle = "Periodically switch to a non-repeating image from your folder",
                checked = settings.wallpaperAutoRotateEnabled,
                onCheckedChange = onToggleAutoRotate,
                testTag = "wallpaper_auto_rotate_switch"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Interval",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                WallpaperRotationPlanner.ALLOWED_INTERVAL_HOURS.forEach { hours ->
                    val selected = settings.wallpaperRotationIntervalHours == hours
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectIntervalHours(hours) },
                        label = { Text("${hours}h") },
                        modifier = Modifier.testTag("wallpaper_interval_${hours}h")
                    )
                }
            }

            Text(
                text = "Changes Home screen wallpaper only. Android Doze and battery optimization may delay exact background rotation timing.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LiveHomePreviewCard(
    state: LauncherUiState,
    previewApps: List<AppInfo>,
    appIconCache: AppIconCache,
    previewHeight: Dp = 200.dp
) {
    val fixel = state.fixelSettings
    val clockStyle = fixel.styleForWidget(WidgetType.DIGITAL_CLOCK)
    val isDarkenedForWhiteInk = fixel.wallpaperDarkenEnabled && fixel.wallpaperDarkTransparency >= 0.30f
    val preferDarkClockForeground = !isDarkenedForWhiteInk &&
        !state.activeWallpaper.isDark &&
        state.settings.customWallpaperUri == null &&
        state.settings.lastRotatedWallpaperUri == null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(previewHeight)
            .clip(RoundedCornerShape(24.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        WallpaperPreviewImage(
            customWallpaperUri = state.settings.customWallpaperUri,
            presetDrawableRes = state.activeWallpaper.drawableRes
        )

        if (fixel.wallpaperDarkenEnabled && fixel.wallpaperDarkTransparency > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = fixel.wallpaperDarkTransparency.coerceIn(0f, 0.90f)))
                    .testTag("wallpaper_preview_darken_scrim")
            )
        }

        // Gentle bottom gradient for white app labels; light top remains clean for Fixel Horizon contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.28f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            FixelClockWidget(
                preset = SemifinalistClockPreset.fromRaw(fixel.clockPreset),
                clockFontFamilyId = fixel.clockFontFamily,
                clockSizeScale = fixel.clockSizeScale,
                clockSubheaderSizeScale = fixel.clockSubheaderSizeScale,
                clockHeaderColor = fixel.clockHeaderColor,
                clockSubheaderColor = fixel.clockSubheaderColor,
                use24Hour = fixel.clockUse24Hour,
                showClock = fixel.clockShowClock,
                showDate = state.settings.clockShowDate,
                showWeather = state.settings.clockShowWeather,
                showSeconds = state.settings.clockShowSeconds,
                showStatusDot = fixel.clockShowStatusDot,
                showSlimBar = fixel.clockShowSlimBar,
                showTimer = fixel.clockShowTimer,
                timerDurationSec = fixel.clockTimerDurationSec,
                timerEndEpochMs = fixel.clockTimerEndEpochMs,
                timerPausedRemainingSec = fixel.clockTimerPausedRemainingSec,
                isTimerRinging = state.isTimerRinging,
                weather = state.weatherState,
                temperatureUnit = fixel.temperatureUnit,
                backgroundOpacity = clockStyle.backgroundOpacity,
                accentColor = clockStyle.accentColor,
                preferDarkForegroundOnTransparent = preferDarkClockForeground,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height((previewHeight * 0.56f).coerceAtLeast(92.dp))
            )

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
                        iconSize = (fixel.homeIconSizeDp * 0.72f).dp.coerceIn(28.dp, 46.dp),
                        showLabel = state.settings.showHomeLabels,
                        labelColor = Color.White,
                        hasTextShadow = true,
                        visualStyle = fixel.toHomeIconVisualStyle(
                            packageName = app.packageName,
                            labelTextScale = fixel.textScale,
                            twoLineLabels = state.settings.twoLineLabels
                        ),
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
    val context = LocalContext.current
    val data: Any = remember(customWallpaperUri, presetDrawableRes) {
        if (!customWallpaperUri.isNullOrBlank()) Uri.parse(customWallpaperUri) else presetDrawableRes
    }
    val request = remember(data, context) {
        ImageRequest.Builder(context)
            .data(data)
            .size(1080, 1920)
            .crossfade(140)
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = "Preview wallpaper",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
}
