package com.example.ui.screens.settings

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FontDownload
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.ViewHeadline
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppIconCache
import com.example.data.AppRepository
import com.example.data.CityLocationResult
import com.example.data.FixelPermissionsHelper
import com.example.model.FeedTopic
import com.example.model.FixelSettingsState
import com.example.model.SearchProvider
import com.example.model.TemperatureUnit
import com.example.model.WidgetType
import com.example.ui.LauncherUiState
import com.example.ui.components.ClockTextAccentSwatchRow
import com.example.ui.components.SemifinalistClockPreset
import com.example.ui.components.WidgetAccentSwatchRow
import com.example.ui.components.WidgetTapAppPickerDialog
import com.example.ui.components.computeTimerRemainingSeconds
import com.example.ui.components.formatTimerMmSs
import com.example.ui.components.resolveWidgetTapAppSummary
import com.example.ui.screens.WeatherLocationPickerDialog
import com.example.ui.theme.CLOCK_WIDGET_FONT_OPTIONS
import com.example.ui.theme.normalizeClockWidgetFontId
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WidgetsSettingsScreen(
    state: LauncherUiState,
    appIconCache: AppIconCache? = null,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onToggleAtAGlance: (Boolean) -> Unit,
    onUpdateClockOptions: (showWeather: Boolean?, showDate: Boolean?, showSeconds: Boolean?) -> Unit,
    onToggleClockTimerRunning: () -> Unit = {},
    onResetClockTimer: () -> Unit = {},
    onSearchWeatherCities: (String) -> Unit = {},
    onClearCitySearchResults: () -> Unit = {},
    onSelectCustomWeatherLocation: (CityLocationResult) -> Unit = {},
    onUseAutomaticWeatherLocation: () -> Unit = {},
    onOpenWidgetsPicker: () -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val fixel = state.fixelSettings
    var selectedWidgetType by remember { mutableStateOf(WidgetType.DIGITAL_CLOCK) }
    var showTapAppPicker by remember { mutableStateOf(false) }
    var showWeatherLocationDialog by remember { mutableStateOf(false) }
    val selectedStyle = fixel.styleForWidget(selectedWidgetType)

    FixelSubScreenScaffold(
        title = "Widgets",
        subtitle = "Per-widget appearance, Calendar, Clock & At a Glance",
        onBack = onBack,
        onMinimize = onMinimize
    ) {
        item {
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.AspectRatio,
                    title = "Allow widget resizing",
                    subtitle = "Show resize handles on widget long-press menu",
                    checked = fixel.widgetResizeEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(widgetResizeEnabled = checked) }
                    }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.GridOn,
                    title = "Snap widgets to grid",
                    subtitle = "Align widgets cleanly to grid cells",
                    checked = fixel.snapToGrid,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(snapToGrid = checked) }
                    }
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.SpaceBar,
                    title = "Horizontal margin",
                    valueLabel = "${fixel.widgetHorizontalMarginDp.roundToInt()} dp",
                    value = fixel.widgetHorizontalMarginDp,
                    valueRange = 0f..24f,
                    steps = 11,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(widgetHorizontalMarginDp = next.roundToInt().toFloat()) }
                    }
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.SpaceBar,
                    title = "Vertical margin",
                    valueLabel = "${fixel.widgetVerticalMarginDp.roundToInt()} dp",
                    value = fixel.widgetVerticalMarginDp,
                    valueRange = 0f..24f,
                    steps = 11,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(widgetVerticalMarginDp = next.roundToInt().toFloat()) }
                    }
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.RoundedCorner,
                    title = "Corner radius",
                    valueLabel = "${fixel.widgetCornerRadiusDp.roundToInt()} dp",
                    value = fixel.widgetCornerRadiusDp,
                    valueRange = 8f..32f,
                    steps = 11,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(widgetCornerRadiusDp = next.roundToInt().toFloat()) }
                    }
                )
            }
        }

        item {
            FixelSettingsGroupCard {
                FixelChoiceChipsRow(
                    icon = Icons.Outlined.Palette,
                    title = "Customize built-in widget",
                    subtitle = "Each widget stores its own opacity and accent colors",
                    options = WidgetType.entries,
                    selectedOption = selectedWidgetType,
                    labelOf = { it.displayName },
                    onSelect = { selectedWidgetType = it },
                    testTag = "widgets_per_widget_selector_row",
                    testTagPrefix = "widgets_style_selector"
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.Opacity,
                    title = "${selectedWidgetType.displayName} opacity",
                    subtitle = "0% is completely transparent",
                    valueLabel = "${(selectedStyle.backgroundOpacity * 100).roundToInt()}%",
                    value = selectedStyle.backgroundOpacity,
                    valueRange = 0.0f..1.0f,
                    onValueChange = { next ->
                        onUpdateSettings {
                            it.withWidgetStyle(selectedWidgetType) { style ->
                                style.copy(backgroundOpacity = next.coerceIn(0f, 1f))
                            }
                        }
                    },
                    testTag = "widgets_opacity_slider"
                )
                FixelRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = "Widget accent colors",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedWidgetType.displayName} accent color",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = selectedStyle.accentColor.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    WidgetAccentSwatchRow(
                        selected = selectedStyle.accentColor,
                        onSelect = { preset ->
                            onUpdateSettings {
                                it.withWidgetStyle(selectedWidgetType) { style ->
                                    style.copy(accentColor = preset)
                                }
                            }
                        }
                    )
                }
                FixelRowDivider()
                val tapAppSummary = remember(
                    selectedWidgetType,
                    selectedStyle.tapAppComponentKey,
                    state.installedApps
                ) {
                    resolveWidgetTapAppSummary(
                        widgetType = selectedWidgetType,
                        tapAppComponentKey = selectedStyle.tapAppComponentKey,
                        installedApps = state.installedApps
                    )
                }
                FixelNavigationRow(
                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                    title = "${selectedWidgetType.displayName} tap action",
                    subtitle = tapAppSummary,
                    onClick = { showTapAppPicker = true },
                    testTag = "widgets_tap_app_row"
                )
            }
        }

        item {
            val activePreset = SemifinalistClockPreset.fromRaw(fixel.clockPreset)
            val normalizedFontId = normalizeClockWidgetFontId(fixel.clockFontFamily)
            val isTimerRunning = fixel.clockTimerEndEpochMs > 0L
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.CalendarToday,
                    title = "Calendar: Show dates only",
                    subtitle = "Hide events bar & agenda panel so dates expand full width",
                    checked = fixel.calendarDatesOnly,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(calendarDatesOnly = checked) }
                    },
                    testTag = "settings_calendar_dates_only_toggle"
                )
                FixelRowDivider()
                FixelChoiceChipsRow(
                    icon = Icons.Outlined.Style,
                    title = "Digital Clock preset",
                    subtitle = activePreset.displayName,
                    options = SemifinalistClockPreset.entries,
                    selectedOption = activePreset,
                    labelOf = { "${it.indexNumber} · ${it.shortLabel}" },
                    onSelect = { preset ->
                        onUpdateSettings { it.copy(clockPreset = preset.id) }
                    },
                    testTag = "settings_clock_preset_row",
                    testTagPrefix = "settings_clock_preset"
                )
                FixelRowDivider()
                FixelChoiceChipsRow(
                    icon = Icons.Outlined.FontDownload,
                    title = "Clock widget font",
                    subtitle = "8 curated display & minimalist typefaces",
                    options = CLOCK_WIDGET_FONT_OPTIONS,
                    selectedOption = CLOCK_WIDGET_FONT_OPTIONS.firstOrNull { it.id == normalizedFontId }
                        ?: CLOCK_WIDGET_FONT_OPTIONS.first(),
                    labelOf = { it.displayName },
                    onSelect = { fontOption ->
                        onUpdateSettings { it.copy(clockFontFamily = fontOption.id) }
                    },
                    testTag = "settings_clock_font_row",
                    testTagPrefix = "settings_clock_font"
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.FormatSize,
                    title = "Digital Clock text size",
                    subtitle = "Scale clock numerals, date headline & slim bar (up to 200%)",
                    valueLabel = "${(fixel.clockSizeScale * 100f).roundToInt()}%",
                    value = fixel.clockSizeScale,
                    valueRange = 0.70f..2.00f,
                    steps = 25,
                    onValueChange = { next ->
                        val snapped = ((next * 20f).roundToInt() / 20f).coerceIn(0.70f, 2.00f)
                        onUpdateSettings { it.copy(clockSizeScale = snapped) }
                    },
                    testTag = "settings_clock_text_size_slider"
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.FormatSize,
                    title = "Clock sub-header font size",
                    subtitle = "Scale date, weather & timer pill text relative to the clock",
                    valueLabel = "${(fixel.clockSubheaderSizeScale * 100f).roundToInt()}%",
                    value = fixel.clockSubheaderSizeScale,
                    valueRange = 0.70f..2.00f,
                    steps = 25,
                    onValueChange = { next ->
                        val snapped = ((next * 20f).roundToInt() / 20f).coerceIn(0.70f, 2.00f)
                        onUpdateSettings { it.copy(clockSubheaderSizeScale = snapped) }
                    },
                    testTag = "settings_clock_subheader_size_slider"
                )
                FixelRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Header text accent · ${fixel.clockHeaderColor.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ClockTextAccentSwatchRow(
                        selected = fixel.clockHeaderColor,
                        onSelect = { color ->
                            onUpdateSettings { it.copy(clockHeaderColor = color) }
                        },
                        testTagPrefix = "settings_clock_header_color"
                    )
                    Text(
                        text = "Sub-header & pill accent · ${fixel.clockSubheaderColor.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ClockTextAccentSwatchRow(
                        selected = fixel.clockSubheaderColor,
                        onSelect = { color ->
                            onUpdateSettings { it.copy(clockSubheaderColor = color) }
                        },
                        testTagPrefix = "settings_clock_subheader_color"
                    )
                }
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Schedule,
                    title = "Clock: Show time",
                    subtitle = "Display hour and minute numerals",
                    checked = fixel.clockShowClock,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(clockShowClock = checked) }
                    },
                    testTag = "settings_clock_show_time_toggle"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Schedule,
                    title = "Clock: 24-hour format",
                    subtitle = "Use 24-hour clock numerals",
                    checked = fixel.clockUse24Hour,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(clockUse24Hour = checked) }
                    },
                    testTag = "settings_clock_24h_toggle"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Today,
                    title = "Clock: Show date",
                    subtitle = "Display date header inside Digital Clock widget",
                    checked = state.settings.clockShowDate,
                    onCheckedChange = { checked -> onUpdateClockOptions(null, checked, null) }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Schedule,
                    title = "Clock: Show seconds",
                    subtitle = "Live seconds ticker inside Digital Clock widget",
                    checked = state.settings.clockShowSeconds,
                    onCheckedChange = { checked -> onUpdateClockOptions(null, null, checked) }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.WbSunny,
                    title = "Digital Clock: Show weather",
                    subtitle = "Show temperature & condition on clock info line",
                    checked = state.settings.clockShowWeather,
                    onCheckedChange = { checked -> onUpdateClockOptions(checked, null, null) }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Status indicator dot",
                    subtitle = "Minimalist dot separator between time and weather",
                    checked = fixel.clockShowStatusDot,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(clockShowStatusDot = checked) }
                    },
                    testTag = "settings_clock_status_dot_toggle"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.ViewHeadline,
                    title = "Slim pill bar",
                    subtitle = "Soft underline capsule for date-header presets",
                    checked = fixel.clockShowSlimBar,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(clockShowSlimBar = checked) }
                    },
                    testTag = "settings_clock_slim_bar_toggle"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Timer,
                    title = "Countdown timer",
                    subtitle = "Show interactive timer pill inside Digital Clock widget",
                    checked = fixel.clockShowTimer,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(clockShowTimer = checked) }
                    },
                    testTag = "settings_clock_timer_toggle"
                )
                if (fixel.clockShowTimer) {
                    FixelRowDivider()
                    val remaining = computeTimerRemainingSeconds(
                        durationSec = fixel.clockTimerDurationSec,
                        endEpochMs = fixel.clockTimerEndEpochMs,
                        pausedRemainingSec = fixel.clockTimerPausedRemainingSec
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Timer ${formatTimerMmSs(remaining)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilledTonalButton(
                                    onClick = onToggleClockTimerRunning,
                                    modifier = Modifier.testTag("settings_clock_timer_play_pause")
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
                                    modifier = Modifier.testTag("settings_clock_timer_reset")
                                ) {
                                    Text("Reset")
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(60 to "1m", 300 to "5m", 600 to "10m", 900 to "15m").forEach { (sec, label) ->
                                val selected = fixel.clockTimerDurationSec == sec
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onUpdateSettings {
                                                it.copy(
                                                    clockTimerDurationSec = sec,
                                                    clockTimerEndEpochMs = 0L,
                                                    clockTimerPausedRemainingSec = -1
                                                )
                                            }
                                        }
                                        .testTag("settings_clock_timer_duration_$sec")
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
                        }
                    }
                }
            }
        }

        item {
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.WbSunny,
                    title = "At a Glance header",
                    subtitle = "Date & weather summary on top of page 1",
                    checked = state.settings.showAtAGlance,
                    onCheckedChange = onToggleAtAGlance
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.LocationOn,
                    title = "Weather location",
                    subtitle = if (fixel.weatherUseCustomLocation && fixel.weatherCustomCityName.isNotBlank()) {
                        fixel.weatherCustomCityName
                    } else {
                        "Automatic (GPS/IP) • ${state.weatherState.locationName}"
                    },
                    onClick = {
                        onClearCitySearchResults()
                        showWeatherLocationDialog = true
                    },
                    testTag = "settings_widgets_weather_location"
                )
                FixelRowDivider()
                FixelChoiceChipsRow(
                    icon = Icons.Outlined.Thermostat,
                    title = "Temperature unit",
                    subtitle = "Applies to Weather feed, At a Glance & Digital Clock",
                    options = TemperatureUnit.entries,
                    selectedOption = fixel.temperatureUnit,
                    labelOf = { it.displayName },
                    onSelect = { unit -> onUpdateSettings { it.copy(temperatureUnit = unit) } },
                    testTag = "widgets_temperature_unit_row",
                    testTagPrefix = "widgets_temp_unit"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.AddBox,
                    title = "Add Fixel or system widget",
                    subtitle = "Browse built-in and installed app widgets",
                    onClick = onOpenWidgetsPicker,
                    testTag = "settings_open_widget_picker"
                )
            }
        }
    }

    if (showTapAppPicker) {
        WidgetTapAppPickerDialog(
            widgetType = selectedWidgetType,
            currentTapAppKey = selectedStyle.tapAppComponentKey,
            installedApps = state.installedApps,
            appIconCache = appIconCache,
            onSelectApp = { key ->
                onUpdateSettings {
                    it.withWidgetStyle(selectedWidgetType) { style ->
                        style.copy(tapAppComponentKey = key)
                    }
                }
                showTapAppPicker = false
            },
            onDismiss = { showTapAppPicker = false }
        )
    }

    if (showWeatherLocationDialog) {
        WeatherLocationPickerDialog(
            isUsingCustomLocation = fixel.weatherUseCustomLocation,
            currentCityName = state.weatherState.locationName,
            searchResults = state.citySearchResults,
            isSearching = state.isSearchingCities,
            onSearchQueryChange = onSearchWeatherCities,
            onSelectCity = { city ->
                showWeatherLocationDialog = false
                onSelectCustomWeatherLocation(city)
            },
            onUseAutomatic = {
                showWeatherLocationDialog = false
                onUseAutomaticWeatherLocation()
            },
            onDismiss = {
                showWeatherLocationDialog = false
                onClearCitySearchResults()
            }
        )
    }
}

@Composable
fun SearchSettingsScreen(
    fixelSettings: FixelSettingsState,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onNavigateToDiscover: () -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    FixelSubScreenScaffold(
        title = "Search & feed",
        onBack = onBack,
        onMinimize = onMinimize
    ) {
        item {
            FixelSettingsGroupCard {
                val providers = SearchProvider.entries
                FixelNavigationRow(
                    icon = Icons.Outlined.Search,
                    title = "Search provider",
                    subtitle = fixelSettings.searchProvider.displayName,
                    showChevron = false,
                    onClick = {
                        val nextIdx = (providers.indexOf(fixelSettings.searchProvider) + 1) % providers.size
                        onUpdateSettings { it.copy(searchProvider = providers[nextIdx]) }
                    },
                    testTag = "search_provider_cycle_row"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "Search suggestions",
                    subtitle = "Show recent apps & quick queries while typing",
                    checked = fixelSettings.searchSuggestions,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(searchSuggestions = checked) }
                    }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Explore,
                    title = "Google Discover feed",
                    subtitle = "Left-swipe full-screen feed panel next to home",
                    checked = fixelSettings.discoverEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(discoverEnabled = checked) }
                    },
                    testTag = "toggle_discover_feed"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Newspaper,
                    title = "Discover account & topics",
                    subtitle = "Manage Google account, topics & feed refresh",
                    onClick = onNavigateToDiscover,
                    testTag = "nav_discover_preferences"
                )
            }
        }
    }
}

@Composable
fun DiscoverSettingsScreen(
    state: LauncherUiState,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    createAccountPickerIntent: () -> Intent,
    onGoogleAccountPicked: (String) -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onToggleTopic: (FeedTopic) -> Unit,
    onAddCustomTopic: (String) -> Unit = {},
    onToggleCustomTopic: (String) -> Unit = {},
    onRemoveCustomTopic: (String) -> Unit = {},
    onRefreshFeed: () -> Unit,
    onSearchWeatherCities: (String) -> Unit = {},
    onClearCitySearchResults: () -> Unit = {},
    onSelectCustomWeatherLocation: (CityLocationResult) -> Unit = {},
    onUseAutomaticWeatherLocation: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val fixel = state.fixelSettings
    var showWeatherLocationDialog by remember { mutableStateOf(false) }
    var newCustomTopicInput by remember { mutableStateOf("") }
    val accountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            if (!email.isNullOrBlank()) {
                onGoogleAccountPicked(email)
            } else {
                onShowMessage("No Google account selected")
            }
        }
    }

    FixelSubScreenScaffold(
        title = "Discover preferences",
        onBack = onBack,
        onMinimize = onMinimize
    ) {
        item {
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.Newspaper,
                    title = "Enable Google Discover",
                    subtitle = "Full-screen left-side Discover feed on home",
                    checked = fixel.discoverEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(discoverEnabled = checked) }
                    }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Refresh,
                    title = "Auto-refresh feed",
                    subtitle = "Preload stories in the background",
                    checked = fixel.autoRefreshFeed,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(autoRefreshFeed = checked) }
                    }
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.LocationOn,
                    title = "Weather location",
                    subtitle = if (fixel.weatherUseCustomLocation && fixel.weatherCustomCityName.isNotBlank()) {
                        fixel.weatherCustomCityName
                    } else {
                        "Automatic (GPS/IP) • ${state.weatherState.locationName}"
                    },
                    onClick = {
                        onClearCitySearchResults()
                        showWeatherLocationDialog = true
                    },
                    testTag = "settings_discover_weather_location"
                )
                FixelRowDivider()
                FixelChoiceChipsRow(
                    icon = Icons.Outlined.Thermostat,
                    title = "Weather temperature unit",
                    subtitle = "Default is Celsius (°C)",
                    options = TemperatureUnit.entries,
                    selectedOption = fixel.temperatureUnit,
                    labelOf = { it.displayName },
                    onSelect = { unit -> onUpdateSettings { it.copy(temperatureUnit = unit) } },
                    testTag = "discover_temperature_unit_row",
                    testTagPrefix = "discover_temp_unit"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.AccountCircle,
                    title = if (state.googleAccount.isConnected) {
                        state.googleAccount.displayName ?: "Google account connected"
                    } else {
                        "Connect Google account"
                    },
                    subtitle = state.googleAccount.email ?: "Tap to choose Google account",
                    badgeText = if (state.googleAccount.isConnected) "Linked" else null,
                    onClick = {
                        if (state.googleAccount.isConnected) {
                            onDisconnectGoogleAccount()
                        } else {
                            runCatching { accountPickerLauncher.launch(createAccountPickerIntent()) }
                                .onFailure { onShowMessage("Add a Google account in Android Settings first") }
                        }
                    }
                )
                FixelRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Followed topics",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FeedTopic.entries.forEach { topic ->
                            FilterChip(
                                selected = topic in state.settings.feedTopics,
                                onClick = { onToggleTopic(topic) },
                                label = { Text(topic.displayName) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Custom topics (e.g. Anime)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (state.settings.customFeedTopics.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.settings.customFeedTopics.forEach { customTopic ->
                                val isSelected = state.settings.selectedCustomFeedTopics.any {
                                    it.equals(customTopic, ignoreCase = true)
                                }
                                val safeTag = customTopic.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onToggleCustomTopic(customTopic) },
                                    label = { Text(customTopic) },
                                    leadingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Remove $customTopic",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onRemoveCustomTopic(customTopic) }
                                                .testTag("discover_remove_topic_$safeTag")
                                        )
                                    },
                                    modifier = Modifier.testTag("discover_custom_topic_chip_$safeTag")
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = newCustomTopicInput,
                            onValueChange = { newCustomTopicInput = it },
                            placeholder = { Text("Add topic (e.g. Anime, Manga)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("discover_custom_topic_input")
                        )
                        FilledTonalButton(
                            enabled = newCustomTopicInput.trim().isNotEmpty(),
                            onClick = {
                                val cleaned = newCustomTopicInput.trim()
                                if (cleaned.isNotEmpty()) {
                                    onAddCustomTopic(cleaned)
                                    newCustomTopicInput = ""
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("discover_add_custom_topic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Add topic",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Refresh,
                    title = "Refresh feed stories now",
                    subtitle = "Fetch latest articles immediately",
                    onClick = {
                        onRefreshFeed()
                        onShowMessage("Refreshing Discover feed")
                    }
                )
            }
        }
    }

    if (showWeatherLocationDialog) {
        WeatherLocationPickerDialog(
            isUsingCustomLocation = fixel.weatherUseCustomLocation,
            currentCityName = state.weatherState.locationName,
            searchResults = state.citySearchResults,
            isSearching = state.isSearchingCities,
            onSearchQueryChange = onSearchWeatherCities,
            onSelectCity = { city ->
                showWeatherLocationDialog = false
                onSelectCustomWeatherLocation(city)
            },
            onUseAutomatic = {
                showWeatherLocationDialog = false
                onUseAutomaticWeatherLocation()
            },
            onDismiss = {
                showWeatherLocationDialog = false
                onClearCitySearchResults()
            }
        )
    }
}

@Composable
fun BackupRestoreSettingsScreen(
    fixelSettings: FixelSettingsState,
    isDefaultLauncher: Boolean,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onSaveBackupFile: (Uri) -> Unit,
    onRestoreBackupJson: (String) -> Unit,
    onRestoreBackupFile: (Uri) -> Unit = {},
    onResetLayout: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenPermissions: () -> Unit = {},
    onOpenAbout: () -> Unit,
    onShowMessage: (String) -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreInput by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }
    val defaultHomeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { }
    )

    val backupSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri ->
            if (uri != null) {
                onSaveBackupFile(uri)
            }
        }
    )

    val backupFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                showRestoreDialog = false
                onRestoreBackupFile(uri)
            }
        }
    )

    FixelSubScreenScaffold(
        title = "System & backup",
        onBack = onBack,
        onMinimize = onMinimize
    ) {
        item {
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.Refresh,
                    title = "Automatic backup",
                    subtitle = "Last backup: ${fixelSettings.lastBackupLabel}",
                    checked = fixelSettings.autoBackupEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(autoBackupEnabled = checked) }
                    }
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.CloudUpload,
                    title = "Create backup file",
                    subtitle = "Save .json backup to device storage or Google Drive",
                    showChevron = false,
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                        backupSaveLauncher.launch("fixel-backup-$stamp.json")
                    },
                    testTag = "save_backup_snapshot_button"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Restore,
                    title = "Restore launcher backup",
                    subtitle = "Import from local storage or Google Drive (Fixel, Lawnchair, Smart, Nova)",
                    showChevron = false,
                    onClick = { showRestoreDialog = true },
                    testTag = "restore_backup_button"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.DeleteOutline,
                    title = "Reset defaults",
                    subtitle = "Restore Pixel & Lawnchair baseline settings",
                    showChevron = false,
                    onClick = { showResetDialog = true },
                    testTag = "reset_home_layout_button"
                )
            }
        }

        item {
            FixelSettingsGroupCard {
                FixelNavigationRow(
                    icon = Icons.Outlined.AdminPanelSettings,
                    title = "Permissions & system access",
                    subtitle = "Default launcher, notifications, battery & ColorOS app list",
                    onClick = onOpenPermissions,
                    testTag = "open_permissions_hub_row"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Info,
                    title = "About Fixel Launcher",
                    subtitle = "Version 1.6.0 · by svntndevs",
                    onClick = onOpenAbout,
                    testTag = "category_about"
                )
                if (!isDefaultLauncher) {
                    FixelRowDivider()
                    FixelNavigationRow(
                        icon = Icons.Outlined.Home,
                        title = "Set Fixel as default launcher",
                        subtitle = "Make Fixel your home screen app",
                        onClick = {
                            val roleIntent = AppRepository(context).createDefaultHomeRoleIntent()
                            if (roleIntent != null) {
                                runCatching { defaultHomeRoleLauncher.launch(roleIntent) }
                                    .onFailure { onSetDefaultLauncher() }
                            } else {
                                onSetDefaultLauncher()
                            }
                        },
                        testTag = "set_default_launcher_row"
                    )
                }
            }
        }
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore Home Settings", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pick a backup from local device storage or Google Drive. Supports Fixel (.json), Lawnchair (.lawnchairbackup, .json, .bk, .zip), Smart Launcher (.slbk, .zip, .json), and Nova Launcher (.novabackup, .zip, .xml).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { backupFilePicker.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_backup_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = "Choose backup file",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Choose file (Device / Google Drive)")
                    }
                    OutlinedTextField(
                        value = restoreInput,
                        onValueChange = { restoreInput = it },
                        placeholder = { Text("Or paste JSON / XML backup text here") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restore_backup_text_field")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = restoreInput.isNotBlank(),
                    onClick = {
                        onRestoreBackupJson(restoreInput)
                        showRestoreDialog = false
                    },
                    modifier = Modifier.testTag("confirm_restore_text_button")
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset to Fixel defaults?", fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "Warning: This will replace your current Home screen pages, folders, placed widgets, and launcher settings with Fixel's defaults (4 most-used category folders, default grid, dock, icon style, and gestures). Export a backup first if you want to keep your setup."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings { FixelSettingsState() }
                        onResetLayout()
                        onShowMessage("Reset to Fixel defaults")
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("backup_reset_warning_confirm")
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.testTag("backup_reset_warning_cancel")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("backup_reset_warning_dialog")
        )
    }
}

@Composable
fun AboutFixelScreen(
    isDefaultLauncher: Boolean,
    onSetDefaultLauncher: () -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showLicensesDialog by remember { mutableStateOf(false) }
    val defaultHomeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = { }
    )

    FixelSubScreenScaffold(
        title = "About Fixel Launcher",
        onBack = onBack,
        onMinimize = onMinimize
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_fixel_logo_fg),
                                contentDescription = "Fixel Launcher logo",
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Fixel Launcher",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "A fix for the Pixel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Developer: svntndevs",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("about_developer_name")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Version 1.6.0 · Android 16 Material You",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    if (isDefaultLauncher) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Active home app",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Active default home launcher",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                val roleIntent = AppRepository(context).createDefaultHomeRoleIntent()
                                if (roleIntent != null) {
                                    runCatching { defaultHomeRoleLauncher.launch(roleIntent) }
                                        .onFailure { onSetDefaultLauncher() }
                                } else {
                                    onSetDefaultLauncher()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Set Fixel as Default Launcher")
                        }
                    }
                }
            }
        }

        item {
            FixelSettingsGroupCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Open-source & AndroidX stack",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Jetpack Compose, Material 3, Navigation Compose, DataStore Preferences, Coil, and Android AppWidgetHost.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(onClick = { showLicensesDialog = true }) {
                        Text("View Open-Source Licenses")
                    }
                }
            }
        }
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open-Source Licenses", fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    text = "Apache License 2.0:\n" +
                        "• AndroidX Jetpack Compose & Material 3\n" +
                        "• AndroidX Navigation Compose\n" +
                        "• AndroidX DataStore\n" +
                        "• Kotlin Coroutines & Serialization\n" +
                        "• Coil Image Loader",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
