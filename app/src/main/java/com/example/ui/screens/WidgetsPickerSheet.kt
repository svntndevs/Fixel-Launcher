package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppIconCache
import com.example.data.ExternalWidgetHostManager
import com.example.model.ExternalWidgetGroup
import com.example.model.ExternalWidgetProviderInfo
import com.example.model.WidgetType
import com.example.ui.LauncherUiState
import com.example.ui.components.ClockPresetPickerGalleryCard
import com.example.ui.components.FixelBuiltInWidgetPreview
import com.example.ui.components.SemifinalistClockPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetsPickerSheet(
    state: LauncherUiState,
    widgetGroups: List<ExternalWidgetGroup>,
    appIconCache: AppIconCache,
    widgetHostManager: ExternalWidgetHostManager,
    isReplacingWidget: Boolean = false,
    onSelectClockPreset: (SemifinalistClockPreset) -> Unit = {},
    onAddBuiltInWidget: (WidgetType) -> Unit,
    onAddExternalWidget: (ExternalWidgetProviderInfo) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val expandedPackages = remember { mutableStateMapOf<String, Boolean>() }

    val trimmedQuery = searchQuery.trim()
    val filteredBuiltIn = remember(trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            WidgetType.entries
        } else {
            WidgetType.entries.filter {
                it.displayName.contains(trimmedQuery, ignoreCase = true) ||
                    it.description.contains(trimmedQuery, ignoreCase = true)
            }
        }
    }

    val filteredExternalGroups = remember(widgetGroups, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            widgetGroups
        } else {
            widgetGroups.mapNotNull { group ->
                if (group.appLabel.contains(trimmedQuery, ignoreCase = true)) {
                    group
                } else {
                    val matchingWidgets = group.widgets.filter {
                        it.widgetLabel.contains(trimmedQuery, ignoreCase = true) ||
                            it.description.contains(trimmedQuery, ignoreCase = true)
                    }
                    if (matchingWidgets.isNotEmpty()) group.copy(widgets = matchingWidgets) else null
                }
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("widgets_picker_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        text = if (isReplacingWidget) "Change widget" else stringResource(R.string.widgets),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("widgets_back_button")) {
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

            // Widget Search Pill
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search widgets",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_widgets),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("widgets_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (filteredBuiltIn.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.built_in_widgets),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    items(filteredBuiltIn, key = { it.name }) { widget ->
                        BuiltInWidgetCard(
                            widget = widget,
                            state = state,
                            actionLabel = if (isReplacingWidget) "Use" else "Add",
                            onSelectClockPreset = onSelectClockPreset,
                            onAdd = { onAddBuiltInWidget(widget) }
                        )
                    }
                }

                if (filteredExternalGroups.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.installed_app_widgets),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    items(filteredExternalGroups, key = { it.packageName }) { group ->
                        val isExpanded = trimmedQuery.isNotEmpty() ||
                            (expandedPackages[group.packageName] == true)
                        ExternalWidgetGroupCard(
                            group = group,
                            expanded = isExpanded,
                            actionLabel = if (isReplacingWidget) "Use" else "Add",
                            appIconCache = appIconCache,
                            widgetHostManager = widgetHostManager,
                            onToggleExpand = {
                                val next = !(expandedPackages[group.packageName] == true)
                                expandedPackages[group.packageName] = next
                            },
                            onAddExternalWidget = onAddExternalWidget
                        )
                    }
                }

                if (filteredBuiltIn.isEmpty() && filteredExternalGroups.isEmpty()) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.no_widgets_found),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuiltInWidgetCard(
    widget: WidgetType,
    state: LauncherUiState,
    actionLabel: String,
    onSelectClockPreset: (SemifinalistClockPreset) -> Unit,
    onAdd: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onAdd)
            .testTag("widget_option_${widget.name}")
    ) {
        if (widget == WidgetType.WALLPAPER_CHANGER) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_wallpaper_changer_tile),
                        contentDescription = widget.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = widget.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = widget.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${widget.defaultSpanCols}×${widget.defaultSpanRows}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(onClick = onAdd) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(actionLabel)
                }
            }
        } else {
            val previewHeight = when (widget) {
                WidgetType.WEATHER -> 212.dp
                WidgetType.CALENDAR -> 216.dp
                WidgetType.DIGITAL_CLOCK -> 218.dp
                WidgetType.WALLPAPER_CHANGER -> 48.dp
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = widget.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${widget.defaultSpanCols}×${widget.defaultSpanRows}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = widget.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledTonalButton(onClick = onAdd) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(actionLabel)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                val widgetStyle = state.fixelSettings.styleForWidget(widget)
                if (widget == WidgetType.DIGITAL_CLOCK) {
                    ClockPresetPickerGalleryCard(
                        selectedPreset = SemifinalistClockPreset.fromRaw(state.fixelSettings.clockPreset),
                        onSelectPreset = onSelectClockPreset,
                        clockFontFamilyId = state.fixelSettings.clockFontFamily,
                        clockSizeScale = state.fixelSettings.clockSizeScale,
                        clockSubheaderSizeScale = state.fixelSettings.clockSubheaderSizeScale,
                        use24Hour = state.fixelSettings.clockUse24Hour,
                        showClock = state.fixelSettings.clockShowClock,
                        showDate = state.settings.clockShowDate,
                        showWeather = state.settings.clockShowWeather,
                        showSeconds = state.settings.clockShowSeconds,
                        showStatusDot = state.fixelSettings.clockShowStatusDot,
                        showSlimBar = state.fixelSettings.clockShowSlimBar,
                        showTimer = state.fixelSettings.clockShowTimer,
                        timerDurationSec = state.fixelSettings.clockTimerDurationSec,
                        timerEndEpochMs = state.fixelSettings.clockTimerEndEpochMs,
                        timerPausedRemainingSec = state.fixelSettings.clockTimerPausedRemainingSec,
                        weather = state.weatherState,
                        temperatureUnit = state.fixelSettings.temperatureUnit,
                        accentColor = widgetStyle.accentColor,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = androidx.compose.ui.graphics.Color(0xFF1A212C).copy(alpha = 0.65f),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(previewHeight)
                        ) {
                            FixelBuiltInWidgetPreview(
                                widgetType = widget,
                                formattedTime = state.formattedTime,
                                formattedDate = state.formattedDate,
                                batteryStatus = state.batteryStatus,
                                weatherState = state.weatherState,
                                calendarEvents = state.settings.calendarEvents,
                                temperatureUnit = state.fixelSettings.temperatureUnit,
                                backgroundOpacity = widgetStyle.backgroundOpacity,
                                accentColor = widgetStyle.accentColor,
                                isGoogleCalendarSynced = state.settings.googleCalendarSyncEnabled,
                                clockShowWeather = state.settings.clockShowWeather,
                                clockShowDate = state.settings.clockShowDate,
                                clockShowSeconds = state.settings.clockShowSeconds,
                                clockPreset = SemifinalistClockPreset.fromRaw(state.fixelSettings.clockPreset),
                                clockFontFamily = state.fixelSettings.clockFontFamily,
                                clockSizeScale = state.fixelSettings.clockSizeScale,
                                clockSubheaderSizeScale = state.fixelSettings.clockSubheaderSizeScale,
                                clockUse24Hour = state.fixelSettings.clockUse24Hour,
                                clockShowClock = state.fixelSettings.clockShowClock,
                                clockShowStatusDot = state.fixelSettings.clockShowStatusDot,
                                clockShowSlimBar = state.fixelSettings.clockShowSlimBar,
                                clockShowTimer = state.fixelSettings.clockShowTimer,
                                clockTimerDurationSec = state.fixelSettings.clockTimerDurationSec,
                                clockTimerEndEpochMs = state.fixelSettings.clockTimerEndEpochMs,
                                clockTimerPausedRemainingSec = state.fixelSettings.clockTimerPausedRemainingSec,
                                calendarDatesOnly = state.fixelSettings.calendarDatesOnly,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalWidgetGroupCard(
    group: ExternalWidgetGroup,
    expanded: Boolean,
    actionLabel: String,
    appIconCache: AppIconCache,
    widgetHostManager: ExternalWidgetHostManager,
    onToggleExpand: () -> Unit,
    onAddExternalWidget: (ExternalWidgetProviderInfo) -> Unit
) {
    val appIcon by produceState<ImageBitmap?>(
        initialValue = null,
        group.packageName
    ) {
        value = appIconCache.loadPackageIcon(group.packageName)
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("external_widget_group_${group.packageName}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = appIcon
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = group.appLabel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = group.appLabel.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.appLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (group.widgets.size == 1) {
                            "1 widget"
                        } else {
                            "${group.widgets.size} widgets"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                ) {
                    group.widgets.forEach { info ->
                        ExternalWidgetPreviewRow(
                            info = info,
                            actionLabel = actionLabel,
                            widgetHostManager = widgetHostManager,
                            onAdd = { onAddExternalWidget(info) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalWidgetPreviewRow(
    info: ExternalWidgetProviderInfo,
    actionLabel: String,
    widgetHostManager: ExternalWidgetHostManager,
    onAdd: () -> Unit
) {
    val preview by produceState<ImageBitmap?>(
        initialValue = null,
        info.providerKey
    ) {
        value = widgetHostManager.loadWidgetPreview(
            providerPackage = info.providerPackage,
            providerClass = info.providerClass
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onAdd)
            .testTag("external_widget_option_${info.providerPackage}_${info.providerClass}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = info.widgetLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${info.spanCols}×${info.spanRows}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (info.needsConfigure) {
                            Text(
                                text = "• Setup required",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(onClick = onAdd) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(actionLabel)
                }
            }

            if (info.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = info.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val bmp = preview
            if (bmp != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 76.dp, max = 148.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .padding(10.dp)
                ) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "${info.widgetLabel} preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.heightIn(max = 126.dp)
                    )
                }
            }
        }
    }
}
