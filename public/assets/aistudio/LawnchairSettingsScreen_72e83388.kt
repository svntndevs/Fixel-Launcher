package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppInfo
import com.example.model.FeedTopic
import com.example.model.GridSize
import com.example.model.SwipeDownAction
import com.example.ui.LauncherUiState

private enum class FixelSettingsCategory(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    HOME_SCREEN(
        title = "Home screen",
        subtitle = "Grid, dock, icons, labels, search bar, padding",
        icon = Icons.Outlined.GridView
    ),
    APPEARANCE(
        title = "Appearance",
        subtitle = "Themes, colors, icon packs, icon shapes, fonts",
        icon = Icons.Outlined.Palette
    ),
    APP_DRAWER(
        title = "App drawer",
        subtitle = "Layout, search, categories, suggestions, scrolling",
        icon = Icons.Outlined.Apps
    ),
    GESTURES(
        title = "Gestures",
        subtitle = "Swipe, double tap, pinch, long press, shortcuts",
        icon = Icons.Outlined.PanTool
    ),
    FOLDERS(
        title = "Folders",
        subtitle = "Folder style, grid, size, labels, opening animation",
        icon = Icons.Outlined.Folder
    ),
    WIDGETS(
        title = "Widgets",
        subtitle = "Widget sizing, margins, resizing, widget settings",
        icon = Icons.Outlined.Layers
    ),
    SEARCH(
        title = "Search",
        subtitle = "Google search, web search, app, suggestions",
        icon = Icons.Rounded.Search
    ),
    GOOGLE_DISCOVER(
        title = "Google Discover",
        subtitle = "Left-side feed integration and feed preferences",
        icon = Icons.Outlined.ChromeReaderMode
    ),
    BACKUP_RESTORE(
        title = "Backup & restore",
        subtitle = "Save layouts, restore configurations, export settings",
        icon = Icons.Outlined.Lock
    ),
    ABOUT_FIXEL(
        title = "About Fixel",
        subtitle = "Version, changelog, credits, licenses",
        icon = Icons.Outlined.Info
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LawnchairSettingsScreen(
    state: LauncherUiState,
    exportedJson: String,
    onBack: () -> Unit,
    onCopyToLawnchair: () -> Unit,
    onShareToLawnchair: () -> Unit,
    onOpenLawnchair: () -> Unit,
    onSelectGridSize: (GridSize) -> Unit,
    onSelectDrawerColumns: (Int) -> Unit,
    onOpenIconSettings: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenWidgetsPicker: () -> Unit,
    onSelectSwipeDownAction: (SwipeDownAction) -> Unit,
    onToggleBottomLensShortcut: (Boolean) -> Unit,
    onToggleGoogleFeed: (Boolean) -> Unit,
    onToggleFeedTopic: (FeedTopic) -> Unit,
    onToggleAtAGlance: (Boolean) -> Unit,
    onUpdateClockOptions: (showWeather: Boolean?, showDate: Boolean?, showSeconds: Boolean?) -> Unit,
    onToggleDock: (Boolean) -> Unit,
    onToggleDockSearchBar: (Boolean) -> Unit,
    onToggleSuggestions: (Boolean) -> Unit,
    onToggleHomeLabels: (Boolean) -> Unit,
    onToggleDrawerLabels: (Boolean) -> Unit,
    onToggleThemedIcons: (Boolean) -> Unit,
    onToggleThemedIconsInDrawer: (Boolean) -> Unit,
    onToggleTwoLineLabels: (Boolean) -> Unit,
    onToggleLockLayout: (Boolean) -> Unit,
    onOpenHiddenApps: () -> Unit,
    onOpenWebSearch: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onResetLayout: () -> Unit
) {
    var activeCategory by remember { mutableStateOf<FixelSettingsCategory?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var showJsonPreview by remember { mutableStateOf(false) }

    BackHandler(enabled = activeCategory != null) {
        activeCategory = null
    }

    val currentCategory = activeCategory

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("lawnchair_settings_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentCategory == null) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_fixel_logo_fg),
                                contentDescription = "Fixel logo",
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = currentCategory?.title ?: stringResource(R.string.lawnchair_settings),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (currentCategory != null) {
                                activeCategory = null
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("lawnchair_back_button")
                    ) {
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

            if (currentCategory == null) {
                // Clean 10-category list matching Fixel Settings layout
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    val entries = FixelSettingsCategory.entries
                    items(entries, key = { it.name }) { category ->
                        FixelSettingsCategoryRow(
                            icon = category.icon,
                            title = category.title,
                            subtitle = category.subtitle,
                            onClick = { activeCategory = category },
                            modifier = Modifier.testTag("settings_cat_${category.name.lowercase()}")
                        )
                        if (category != entries.last()) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (currentCategory) {
                        FixelSettingsCategory.HOME_SCREEN -> {
                            item {
                                val activeGrid = state.settings.gridSize
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Rounded.GridView,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column {
                                                    Text("Desktop grid", style = MaterialTheme.typography.titleMedium)
                                                    Text(
                                                        text = "Choose presets or customize columns & rows",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = activeGrid.displayName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            GridSize.PRESETS.forEach { preset ->
                                                FilterChip(
                                                    selected = activeGrid == preset,
                                                    onClick = { onSelectGridSize(preset) },
                                                    label = { Text(preset.displayName) }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        GridAxisStepperRow(
                                            label = "Columns",
                                            value = activeGrid.columns,
                                            minValue = GridSize.MIN_COLS,
                                            maxValue = GridSize.MAX_COLS,
                                            onDecrement = {
                                                onSelectGridSize(
                                                    GridSize.clamped(activeGrid.columns - 1, activeGrid.rows)
                                                )
                                            },
                                            onIncrement = {
                                                onSelectGridSize(
                                                    GridSize.clamped(activeGrid.columns + 1, activeGrid.rows)
                                                )
                                            },
                                            minusTag = "grid_cols_minus",
                                            plusTag = "grid_cols_plus"
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        GridAxisStepperRow(
                                            label = "Rows",
                                            value = activeGrid.rows,
                                            minValue = GridSize.MIN_ROWS,
                                            maxValue = GridSize.MAX_ROWS,
                                            onDecrement = {
                                                onSelectGridSize(
                                                    GridSize.clamped(activeGrid.columns, activeGrid.rows - 1)
                                                )
                                            },
                                            onIncrement = {
                                                onSelectGridSize(
                                                    GridSize.clamped(activeGrid.columns, activeGrid.rows + 1)
                                                )
                                            },
                                            minusTag = "grid_rows_minus",
                                            plusTag = "grid_rows_plus"
                                        )
                                    }
                                }
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Dock,
                                    title = "Show Dock",
                                    subtitle = "Keep hotseat app dock pinned at the bottom",
                                    checked = state.settings.showDock,
                                    onCheckedChange = onToggleDock
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Search,
                                    title = "Dock search bar",
                                    subtitle = "Show Pixel search pill below the Dock",
                                    checked = state.settings.showDockSearchBar,
                                    onCheckedChange = onToggleDockSearchBar
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Label,
                                    title = "Home icon labels",
                                    subtitle = "Display app and folder names under desktop icons",
                                    checked = state.settings.showHomeLabels,
                                    onCheckedChange = onToggleHomeLabels
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Lock,
                                    title = "Lock desktop",
                                    subtitle = "Prevent adding, moving, or removing Home items",
                                    checked = state.settings.lockHomeLayout,
                                    onCheckedChange = onToggleLockLayout
                                )
                            }
                        }

                        FixelSettingsCategory.APPEARANCE -> {
                            item {
                                LawnchairActionRow(
                                    icon = Icons.Rounded.Wallpaper,
                                    title = "Wallpaper & style",
                                    subtitle = "Current: ${state.activeWallpaper.name}",
                                    onClick = onOpenWallpapers
                                )
                            }
                            item {
                                val activePackName = state.availableIconPacks
                                    .find { it.id == state.settings.selectedIconPackId }?.label
                                    ?: "System Default"
                                LawnchairActionRow(
                                    icon = Icons.Rounded.Style,
                                    title = "Icon pack, shape & size",
                                    subtitle = "$activePackName • ${state.settings.iconShape.displayName} • ${(state.settings.iconScale * 100).toInt()}%",
                                    onClick = onOpenIconSettings,
                                    modifier = Modifier.testTag("open_icon_settings_row")
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Palette,
                                    title = "Pixel adaptive icon colors",
                                    subtitle = "Tint icons using your wallpaper Material You palette (${state.settings.adaptiveColorStyle.displayName})",
                                    checked = state.settings.themedIconsEnabled,
                                    onCheckedChange = onToggleThemedIcons
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Label,
                                    title = "Two-line app labels",
                                    subtitle = "Allow long app titles to wrap onto two lines",
                                    checked = state.settings.twoLineLabels,
                                    onCheckedChange = onToggleTwoLineLabels
                                )
                            }
                        }

                        FixelSettingsCategory.APP_DRAWER -> {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Drawer grid columns", style = MaterialTheme.typography.titleMedium)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Customize App Drawer columns independently of Home",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            FilterChip(
                                                selected = state.settings.drawerColumns == 0,
                                                onClick = { onSelectDrawerColumns(0) },
                                                label = { Text("Match Home (${state.settings.gridSize.columns})") }
                                            )
                                            (4..7).forEach { colCount ->
                                                FilterChip(
                                                    selected = state.settings.drawerColumns == colCount,
                                                    onClick = { onSelectDrawerColumns(colCount) },
                                                    label = { Text("$colCount") }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = stringResource(R.string.suggestions),
                                    subtitle = "Show frequently used apps at top of drawer",
                                    checked = state.settings.showSuggestions,
                                    onCheckedChange = onToggleSuggestions
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Label,
                                    title = "Drawer icon labels",
                                    subtitle = "Show app names below icons in the App Drawer",
                                    checked = state.settings.showDrawerLabels,
                                    onCheckedChange = onToggleDrawerLabels
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Palette,
                                    title = "Adaptive colors in drawer",
                                    subtitle = "Apply Pixel themed icon colors inside the App Drawer",
                                    checked = state.settings.themedIconsInDrawer,
                                    onCheckedChange = onToggleThemedIconsInDrawer
                                )
                            }
                            item {
                                LawnchairActionRow(
                                    icon = Icons.Rounded.VisibilityOff,
                                    title = "Hidden apps",
                                    subtitle = if (state.settings.hiddenApps.isEmpty()) {
                                        "No apps hidden"
                                    } else {
                                        "${state.settings.hiddenApps.size} app(s) hidden"
                                    },
                                    onClick = onOpenHiddenApps
                                )
                            }
                        }

                        FixelSettingsCategory.GESTURES -> {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Gesture,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("Swipe down on Home", style = MaterialTheme.typography.titleMedium)
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            SwipeDownAction.entries.forEach { action ->
                                                FilterChip(
                                                    selected = state.settings.swipeDownAction == action,
                                                    onClick = { onSelectSwipeDownAction(action) },
                                                    label = {
                                                        Text(
                                                            when (action) {
                                                                SwipeDownAction.NONE -> "Off"
                                                                SwipeDownAction.SEARCH -> "Search"
                                                                SwipeDownAction.NOTIFICATIONS -> "Notifications"
                                                            }
                                                        )
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.CenterFocusStrong,
                                    title = "Minimize gesture Lens shortcut",
                                    subtitle = "Show Google Lens shortcut when swiping from the bottom minimize bar",
                                    checked = state.settings.showBottomLensShortcut,
                                    onCheckedChange = onToggleBottomLensShortcut,
                                    modifier = Modifier.testTag("bottom_lens_shortcut_switch")
                                )
                            }
                        }

                        FixelSettingsCategory.FOLDERS -> {
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Label,
                                    title = "Show folder labels on Home",
                                    subtitle = "Display folder names beneath desktop folder icons",
                                    checked = state.settings.showHomeLabels,
                                    onCheckedChange = onToggleHomeLabels
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Folder,
                                    title = "Two-line labels inside folders",
                                    subtitle = "Wrap long app names inside expanded folders",
                                    checked = state.settings.twoLineLabels,
                                    onCheckedChange = onToggleTwoLineLabels
                                )
                            }
                            item {
                                LawnchairActionRow(
                                    icon = Icons.Rounded.Style,
                                    title = "Folder icon shape & scale",
                                    subtitle = "Current: ${state.settings.iconShape.displayName} • ${(state.settings.iconScale * 100).toInt()}%",
                                    onClick = onOpenIconSettings
                                )
                            }
                        }

                        FixelSettingsCategory.WIDGETS -> {
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Schedule,
                                    title = stringResource(R.string.at_a_glance),
                                    subtitle = "Display date, weather summary, and battery status on Page 1",
                                    checked = state.settings.showAtAGlance,
                                    onCheckedChange = onToggleAtAGlance
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.WbSunny,
                                    title = "Show weather in Clock & Glance",
                                    subtitle = "Include current weather badge alongside date and time",
                                    checked = state.settings.clockShowWeather,
                                    onCheckedChange = { onUpdateClockOptions(it, null, null) }
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.CalendarToday,
                                    title = "Show date in Clock widget",
                                    subtitle = "Include formatted date string inside clock widgets",
                                    checked = state.settings.clockShowDate,
                                    onCheckedChange = { onUpdateClockOptions(null, it, null) }
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Timer,
                                    title = "Show seconds in digital clock",
                                    subtitle = "Display live seconds counter on digital clock",
                                    checked = state.settings.clockShowSeconds,
                                    onCheckedChange = { onUpdateClockOptions(null, null, it) }
                                )
                            }
                            item {
                                LawnchairActionRow(
                                    icon = Icons.Rounded.Widgets,
                                    title = "Add widget to Home",
                                    subtitle = "Browse built-in and 3rd-party Android app widgets",
                                    onClick = onOpenWidgetsPicker
                                )
                            }
                        }

                        FixelSettingsCategory.SEARCH -> {
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Search,
                                    title = "Dock search bar",
                                    subtitle = "Show Google Search pill below the Home Dock",
                                    checked = state.settings.showDockSearchBar,
                                    onCheckedChange = onToggleDockSearchBar
                                )
                            }
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = "App drawer suggestions",
                                    subtitle = "Prioritize your most frequently launched apps",
                                    checked = state.settings.showSuggestions,
                                    onCheckedChange = onToggleSuggestions
                                )
                            }
                            item {
                                LawnchairActionRow(
                                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                    title = "Open Google Web Search",
                                    subtitle = "Launch Google Search in your default browser",
                                    onClick = onOpenWebSearch
                                )
                            }
                        }

                        FixelSettingsCategory.GOOGLE_DISCOVER -> {
                            item {
                                LawnchairSwitchRow(
                                    icon = Icons.Rounded.Newspaper,
                                    title = "Google Feed (Page 0)",
                                    subtitle = "Swipe left-to-right from Home for Discover articles",
                                    checked = state.settings.showGoogleFeed,
                                    onCheckedChange = onToggleGoogleFeed
                                )
                            }
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Feed topics", style = MaterialTheme.typography.titleMedium)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Select categories shown in your Page 0 Discover feed",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            FeedTopic.entries.forEach { topic ->
                                                FilterChip(
                                                    selected = topic in state.settings.feedTopics,
                                                    onClick = { onToggleFeedTopic(topic) },
                                                    label = { Text(topic.displayName) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Feed status", style = MaterialTheme.typography.titleMedium)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val accountLabel = state.googleAccount.email ?: "No Google account linked"
                                        Text(
                                            text = "$accountLabel • ${state.settings.savedArticleLinks.size} saved story(s)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        FixelSettingsCategory.BACKUP_RESTORE -> {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = stringResource(R.string.copy_to_lawnchair),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Export your workspace grid, dock, search bar, gestures, and feed configuration as Lawnchair-compatible JSON.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Button(
                                                onClick = onCopyToLawnchair,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("copy_lawnchair_json_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Copy")
                                            }
                                            FilledTonalButton(
                                                onClick = onShareToLawnchair,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Share,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Share")
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            OutlinedButton(
                                                onClick = { showJsonPreview = true },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("View JSON")
                                            }
                                            if (state.installedLawnchairPackage != null) {
                                                OutlinedButton(
                                                    onClick = onOpenLawnchair,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Open Lawnchair")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item {
                                LawnchairActionRow(
                                    icon = Icons.Rounded.Home,
                                    title = stringResource(R.string.set_default_launcher),
                                    subtitle = if (state.isDefaultLauncher) {
                                        "Fixel is currently your default launcher"
                                    } else {
                                        "Choose default Home app in Android Settings"
                                    },
                                    onClick = onSetDefaultLauncher
                                )
                            }
                            item {
                                LawnchairActionRow(
                                    icon = Icons.Rounded.RestartAlt,
                                    title = "Reset workspace",
                                    subtitle = "Restore default Home pages and Dock",
                                    onClick = { confirmReset = true }
                                )
                            }
                        }

                        FixelSettingsCategory.ABOUT_FIXEL -> {
                            item {
                                val context = LocalContext.current
                                val versionName = remember(context) {
                                    runCatching {
                                        @Suppress("DEPRECATION")
                                        context.packageManager.getPackageInfo(context.packageName, 0).versionName
                                    }.getOrNull() ?: "1.0"
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(18.dp)
                                    ) {
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_fixel_logo_fg),
                                            contentDescription = "Fixel icon",
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(14.dp))
                                        Column {
                                            Text(
                                                text = stringResource(R.string.app_name),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Version $versionName",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Highlights", style = MaterialTheme.typography.titleMedium)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "• Flexible Home grid & adaptive Pixel themed icons\n• Full-screen Page 0 Google Discover feed\n• Resizable built-in & 3rd-party Android widgets\n• Swipe-down notifications & swipe-up app drawer",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 20.sp
                                        )
                                    }
                                }
                            }
                            if (state.installedLawnchairPackage != null) {
                                item {
                                    LawnchairActionRow(
                                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                        title = "Open Lawnchair",
                                        subtitle = "Launch installed Lawnchair companion app",
                                        onClick = onOpenLawnchair
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showJsonPreview) {
        AlertDialog(
            onDismissRequest = { showJsonPreview = false },
            title = { Text("Lawnchair Settings JSON") },
            text = {
                Text(
                    text = exportedJson,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .height(280.dp)
                        .verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCopyToLawnchair()
                    showJsonPreview = false
                }) {
                    Text("Copy")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJsonPreview = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset workspace?") },
            text = { Text("This restores the default Home pages and Dock layout.") },
            confirmButton = {
                Button(onClick = {
                    confirmReset = false
                    onResetLayout()
                }) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FixelSettingsCategoryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiddenAppsSheet(
    apps: List<AppInfo>,
    hiddenKeys: Set<String>,
    onToggleHidden: (String) -> Unit,
    onBack: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("Hidden apps", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(apps, key = { it.componentKey }) { app ->
                    val isHidden = app.componentKey in hiddenKeys
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onToggleHidden(app.componentKey) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Checkbox(
                                checked = isHidden,
                                onCheckedChange = { onToggleHidden(app.componentKey) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickNoteEditorDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Note") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                minLines = 3,
                maxLines = 6,
                label = { Text("Note") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = {
                onSave(text)
                onDismiss()
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun LawnchairSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun GridAxisStepperRow(
    label: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    minusTag: String,
    plusTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = onDecrement,
                enabled = value > minValue,
                modifier = Modifier
                    .size(36.dp)
                    .testTag(minusTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Decrease $label",
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.width(24.dp),
                textAlign = TextAlign.Center
            )
            FilledTonalIconButton(
                onClick = onIncrement,
                enabled = value < maxValue,
                modifier = Modifier
                    .size(36.dp)
                    .testTag(plusTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase $label",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun LawnchairActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
