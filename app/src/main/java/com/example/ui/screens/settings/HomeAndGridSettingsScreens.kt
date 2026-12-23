package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dock
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Grid4x4
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableRows
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.FixelRoute
import com.example.model.FixelSettingsState
import com.example.model.GridSize
import com.example.model.SearchBarPosition
import kotlin.math.roundToInt

@Composable
fun HomeScreenSettingsScreen(
    fixelSettings: FixelSettingsState,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onOpenWallpapers: () -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    FixelSubScreenScaffold(
        title = "Home screen",
        subtitle = "Desktop grid, dock, search bar, folders & widgets",
        onBack = onBack,
        onMinimize = onMinimize
    ) {
        item {
            FixelSettingsGroupCard {
                val cols = fixelSettings.gridColumns.coerceIn(GridSize.MIN_COLS, GridSize.MAX_COLS)
                val rows = fixelSettings.gridRows.coerceIn(GridSize.MIN_ROWS, GridSize.MAX_ROWS)
                FixelStepperRow(
                    icon = Icons.Outlined.ViewColumn,
                    title = "Horizontal grid (Columns)",
                    subtitle = "App columns across each home page (${GridSize.MIN_COLS}–${GridSize.MAX_COLS})",
                    valueText = "$cols",
                    canDecrement = cols > GridSize.MIN_COLS,
                    canIncrement = cols < GridSize.MAX_COLS,
                    onDecrement = {
                        val updatedCols = (cols - 1).coerceIn(GridSize.MIN_COLS, GridSize.MAX_COLS)
                        onUpdateSettings { it.copy(gridColumns = updatedCols) }
                    },
                    onIncrement = {
                        val updatedCols = (cols + 1).coerceIn(GridSize.MIN_COLS, GridSize.MAX_COLS)
                        onUpdateSettings { it.copy(gridColumns = updatedCols) }
                    },
                    testTag = "home_grid_columns_stepper"
                )
                FixelRowDivider()
                FixelStepperRow(
                    icon = Icons.Outlined.TableRows,
                    title = "Vertical grid (Rows)",
                    subtitle = "App rows on each home page (${GridSize.MIN_ROWS}–${GridSize.MAX_ROWS})",
                    valueText = "$rows",
                    canDecrement = rows > GridSize.MIN_ROWS,
                    canIncrement = rows < GridSize.MAX_ROWS,
                    onDecrement = {
                        val updatedRows = (rows - 1).coerceIn(GridSize.MIN_ROWS, GridSize.MAX_ROWS)
                        onUpdateSettings { it.copy(gridRows = updatedRows) }
                    },
                    onIncrement = {
                        val updatedRows = (rows + 1).coerceIn(GridSize.MIN_ROWS, GridSize.MAX_ROWS)
                        onUpdateSettings { it.copy(gridRows = updatedRows) }
                    },
                    testTag = "home_grid_rows_stepper"
                )
                FixelRowDivider()
                val order = SearchBarPosition.entries
                FixelNavigationRow(
                    icon = Icons.Outlined.Search,
                    title = "Search bar position",
                    subtitle = "Currently: ${fixelSettings.searchBarPosition.displayName}",
                    onClick = {
                        val nextIdx = (order.indexOf(fixelSettings.searchBarPosition) + 1) % order.size
                        onUpdateSettings { it.copy(searchBarPosition = order[nextIdx]) }
                    },
                    trailing = {
                        Text(
                            text = fixelSettings.searchBarPosition.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    testTag = "search_bar_position_row"
                )
            }
        }

        item {
            FixelSectionHeader("Dock")
        }

        item {
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.Dock,
                    title = "Enable dock",
                    subtitle = "Pin favorite apps along the bottom edge",
                    checked = fixelSettings.dockEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(dockEnabled = checked) }
                    },
                    testTag = "toggle_dock"
                )
                if (fixelSettings.dockEnabled) {
                    FixelRowDivider()
                    FixelSliderRow(
                        icon = Icons.Outlined.Apps,
                        title = "Number of dock icons",
                        valueLabel = "${fixelSettings.dockIconCount}",
                        value = fixelSettings.dockIconCount.toFloat(),
                        valueRange = 3f..6f,
                        steps = 2,
                        onValueChange = { next ->
                            onUpdateSettings { it.copy(dockIconCount = next.roundToInt().coerceIn(3, 6)) }
                        },
                        testTag = "dock_count_slider"
                    )
                    FixelRowDivider()
                    FixelSliderRow(
                        icon = Icons.Outlined.FormatSize,
                        title = "Dock icon size",
                        valueLabel = "${fixelSettings.dockIconSizeDp.roundToInt()} dp",
                        value = fixelSettings.dockIconSizeDp,
                        valueRange = 36f..68f,
                        steps = 15,
                        onValueChange = { next ->
                            onUpdateSettings { it.copy(dockIconSizeDp = next.roundToInt().toFloat()) }
                        },
                        testTag = "dock_icon_size_slider"
                    )
                    FixelRowDivider()
                    FixelSwitchRow(
                        icon = Icons.AutoMirrored.Outlined.Label,
                        title = "Show dock icon labels",
                        subtitle = "Display app names underneath dock shortcuts",
                        checked = fixelSettings.showDockLabels,
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(showDockLabels = checked) }
                        },
                        testTag = "toggle_dock_labels"
                    )
                }
            }
        }

        item {
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.Lock,
                    title = "Lock home screen",
                    subtitle = "Prevent accidental drags, resizes, or removals",
                    checked = fixelSettings.lockHomeScreen,
                    onCheckedChange = { checked ->
                        onUpdateSettings {
                            it.copy(
                                lockHomeScreen = checked,
                                editMode = if (checked) false else it.editMode
                            )
                        }
                    },
                    testTag = "toggle_lock_home"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.GridView,
                    title = "Grid preview & padding",
                    subtitle = "${fixelSettings.gridColumns}×${fixelSettings.gridRows} grid & margins",
                    onClick = { onNavigateToRoute(FixelRoute.DESKTOP_GRID) },
                    testTag = "nav_desktop_grid"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Label,
                    title = "Show folder labels",
                    subtitle = "Display folder names on Home screen and inside folders",
                    checked = fixelSettings.showFolderLabels,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showFolderLabels = checked) }
                    },
                    testTag = "home_toggle_folder_labels"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Folder,
                    title = "Folders",
                    subtitle = "${fixelSettings.folderStyle} · ${fixelSettings.folderColumns}×${fixelSettings.folderRows}",
                    onClick = { onNavigateToRoute(FixelRoute.FOLDERS) },
                    testTag = "category_folders"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Widgets,
                    title = "Widgets",
                    subtitle = "Widget margins, rounding & clock styling",
                    onClick = { onNavigateToRoute(FixelRoute.WIDGETS) },
                    testTag = "category_widgets"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Wallpaper,
                    title = "Wallpapers & style",
                    subtitle = "Home wallpapers, randomizer & clock style",
                    onClick = onOpenWallpapers,
                    testTag = "home_wallpaper_shortcut"
                )
            }
        }
    }
}

@Composable
fun DesktopGridSettingsScreen(
    fixelSettings: FixelSettingsState,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val cols = fixelSettings.gridColumns.coerceIn(GridSize.MIN_COLS, GridSize.MAX_COLS)
    val rows = fixelSettings.gridRows.coerceIn(GridSize.MIN_ROWS, GridSize.MAX_ROWS)
    FixelSubScreenScaffold(
        title = "Grid preview & padding",
        subtitle = "Adjust horizontal columns, vertical rows & workspace margins",
        onBack = onBack,
        onMinimize = onMinimize
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${cols} × ${rows} Home Grid",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(18.dp)
                            )
                            .padding(
                                horizontal = (fixelSettings.horizontalPaddingDp * 0.6f).coerceIn(6f, 22f).dp,
                                vertical = (fixelSettings.verticalPaddingDp * 0.6f).coerceIn(6f, 18f).dp
                            )
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (fixelSettings.searchBarPosition == SearchBarPosition.TOP_HEADER) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                )
                            }
                            repeat(rows) { rowIndex ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    repeat(cols) { colIndex ->
                                        val isHighlight = rowIndex == 0 && colIndex == 0
                                        Box(
                                            modifier = Modifier
                                                .size((fixelSettings.homeIconSizeDp * 0.34f).dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (isHighlight) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                                )
                                        )
                                    }
                                }
                            }
                            if (fixelSettings.dockEnabled) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                                        .padding(vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    repeat(fixelSettings.dockIconCount) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f))
                                        )
                                    }
                                }
                            }
                            if (fixelSettings.searchBarPosition == SearchBarPosition.BOTTOM_DOCK) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GridSize.PRESETS) { preset ->
                            FilterChip(
                                selected = cols == preset.columns && rows == preset.rows,
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(gridColumns = preset.columns, gridRows = preset.rows)
                                    }
                                },
                                label = { Text(preset.displayName) }
                            )
                        }
                    }
                }
            }
        }

        item {
            FixelSettingsGroupCard {
                FixelStepperRow(
                    icon = Icons.Outlined.ViewColumn,
                    title = "Horizontal columns",
                    subtitle = "Columns across each home screen page (${GridSize.MIN_COLS}–${GridSize.MAX_COLS})",
                    valueText = "$cols",
                    canDecrement = cols > GridSize.MIN_COLS,
                    canIncrement = cols < GridSize.MAX_COLS,
                    onDecrement = {
                        val next = (cols - 1).coerceIn(GridSize.MIN_COLS, GridSize.MAX_COLS)
                        onUpdateSettings { it.copy(gridColumns = next) }
                    },
                    onIncrement = {
                        val next = (cols + 1).coerceIn(GridSize.MIN_COLS, GridSize.MAX_COLS)
                        onUpdateSettings { it.copy(gridColumns = next) }
                    },
                    testTag = "grid_columns_stepper"
                )
                FixelRowDivider()
                FixelStepperRow(
                    icon = Icons.Outlined.TableRows,
                    title = "Vertical rows",
                    subtitle = "Rows down each home screen page (${GridSize.MIN_ROWS}–${GridSize.MAX_ROWS})",
                    valueText = "$rows",
                    canDecrement = rows > GridSize.MIN_ROWS,
                    canIncrement = rows < GridSize.MAX_ROWS,
                    onDecrement = {
                        val next = (rows - 1).coerceIn(GridSize.MIN_ROWS, GridSize.MAX_ROWS)
                        onUpdateSettings { it.copy(gridRows = next) }
                    },
                    onIncrement = {
                        val next = (rows + 1).coerceIn(GridSize.MIN_ROWS, GridSize.MAX_ROWS)
                        onUpdateSettings { it.copy(gridRows = next) }
                    },
                    testTag = "grid_rows_stepper"
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.Grid4x4,
                    title = "Horizontal padding",
                    valueLabel = "${fixelSettings.horizontalPaddingDp.roundToInt()} dp",
                    value = fixelSettings.horizontalPaddingDp,
                    valueRange = 4f..32f,
                    steps = 13,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(horizontalPaddingDp = next.roundToInt().toFloat()) }
                    }
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.Grid4x4,
                    title = "Vertical padding",
                    valueLabel = "${fixelSettings.verticalPaddingDp.roundToInt()} dp",
                    value = fixelSettings.verticalPaddingDp,
                    valueRange = 4f..28f,
                    steps = 11,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(verticalPaddingDp = next.roundToInt().toFloat()) }
                    }
                )
            }
        }
    }
}
