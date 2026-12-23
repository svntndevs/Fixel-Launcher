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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
    onBack: () -> Unit
) {
    FixelSubScreenScaffold(
        title = "Home screen",
        subtitle = "Grid, dock, icons, search bar, folders & widgets",
        onBack = onBack
    ) {
        item {
            FixelSettingsGroupCard {
                FixelSliderRow(
                    icon = Icons.Outlined.ViewColumn,
                    title = "Desktop columns",
                    valueLabel = "${fixelSettings.gridColumns} cols",
                    value = fixelSettings.gridColumns.toFloat(),
                    valueRange = 3f..6f,
                    steps = 2,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(gridColumns = next.roundToInt().coerceIn(3, 6)) }
                    },
                    testTag = "home_columns_slider"
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.TableRows,
                    title = "Desktop rows",
                    valueLabel = "${fixelSettings.gridRows} rows",
                    value = fixelSettings.gridRows.toFloat(),
                    valueRange = 3f..7f,
                    steps = 3,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(gridRows = next.roundToInt().coerceIn(3, 7)) }
                    },
                    testTag = "home_rows_slider"
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.FormatSize,
                    title = "Icon size",
                    valueLabel = "${fixelSettings.homeIconSizeDp.roundToInt()} dp",
                    value = fixelSettings.homeIconSizeDp,
                    valueRange = 36f..68f,
                    steps = 15,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(homeIconSizeDp = next.roundToInt().toFloat()) }
                    },
                    testTag = "home_icon_size_slider"
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Label,
                    title = "Show icon labels",
                    subtitle = "Display app names below home icons",
                    checked = fixelSettings.showHomeLabels,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showHomeLabels = checked) }
                    },
                    testTag = "toggle_home_labels"
                )
            }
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
                        title = "Dock icons",
                        valueLabel = "${fixelSettings.dockIconCount}",
                        value = fixelSettings.dockIconCount.toFloat(),
                        valueRange = 3f..6f,
                        steps = 2,
                        onValueChange = { next ->
                            onUpdateSettings { it.copy(dockIconCount = next.roundToInt().coerceIn(3, 6)) }
                        },
                        testTag = "dock_count_slider"
                    )
                }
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
                    subtitle = "${fixelSettings.gridColumns}×${fixelSettings.gridRows} layout & margins",
                    onClick = { onNavigateToRoute(FixelRoute.DESKTOP_GRID) },
                    testTag = "nav_desktop_grid"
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
                    subtitle = "Home/lock wallpapers & clock customization",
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
    onBack: () -> Unit
) {
    FixelSubScreenScaffold(
        title = "Grid preview & padding",
        subtitle = "Adjust columns, rows, and workspace margins",
        onBack = onBack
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
                        text = "${fixelSettings.gridColumns} × ${fixelSettings.gridRows} Grid Preview",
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
                            repeat(fixelSettings.gridRows) { rowIndex ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    repeat(fixelSettings.gridColumns) { colIndex ->
                                        val isHighlight = rowIndex == 0 && colIndex < 2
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val presets = listOf(4 to 5, 4 to 6, 5 to 5, 5 to 6)
                        presets.forEach { (cols, rows) ->
                            FilterChip(
                                selected = fixelSettings.gridColumns == cols && fixelSettings.gridRows == rows,
                                onClick = {
                                    onUpdateSettings { it.copy(gridColumns = cols, gridRows = rows) }
                                },
                                label = { Text("${cols}×${rows}") }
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
                    title = "Columns",
                    subtitle = "App columns per home screen row",
                    valueText = "${fixelSettings.gridColumns}",
                    canDecrement = fixelSettings.gridColumns > GridSize.MIN_COLS,
                    canIncrement = fixelSettings.gridColumns < GridSize.MAX_COLS,
                    onDecrement = {
                        onUpdateSettings {
                            it.copy(gridColumns = (it.gridColumns - 1).coerceAtLeast(GridSize.MIN_COLS))
                        }
                    },
                    onIncrement = {
                        onUpdateSettings {
                            it.copy(gridColumns = (it.gridColumns + 1).coerceAtMost(GridSize.MAX_COLS))
                        }
                    },
                    testTag = "grid_columns_stepper"
                )
                FixelRowDivider()
                FixelStepperRow(
                    icon = Icons.Outlined.TableRows,
                    title = "Rows",
                    subtitle = "Vertical rows per home page",
                    valueText = "${fixelSettings.gridRows}",
                    canDecrement = fixelSettings.gridRows > GridSize.MIN_ROWS,
                    canIncrement = fixelSettings.gridRows < GridSize.MAX_ROWS,
                    onDecrement = {
                        onUpdateSettings {
                            it.copy(gridRows = (it.gridRows - 1).coerceAtLeast(GridSize.MIN_ROWS))
                        }
                    },
                    onIncrement = {
                        onUpdateSettings {
                            it.copy(gridRows = (it.gridRows + 1).coerceAtMost(GridSize.MAX_ROWS))
                        }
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
