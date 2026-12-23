package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowUp
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SortByAlpha
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.SwipeDown
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppInfo
import com.example.model.DrawerLayout
import com.example.model.DrawerSort
import com.example.model.FixelSettingsState
import com.example.model.GridSize
import com.example.ui.components.rememberFixelHaptics
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val DOUBLE_TAP_OPTIONS = listOf(
    "Lock Screen",
    "Toggle Search",
    "Open App Drawer",
    "Expand Quick Settings"
)

private val SWIPE_DOWN_OPTIONS = listOf(
    "Expand Quick Settings",
    "Toggle Search",
    "Open App Drawer",
    "None"
)

private val FOLDER_STYLE_OPTIONS = listOf(
    "Material Card",
    "Glass Pill",
    "Minimal Outline",
    "Solid Surface"
)

@Composable
fun AppDrawerSettingsScreen(
    fixelSettings: FixelSettingsState,
    installedApps: List<AppInfo>,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onToggleHiddenPackage: (String) -> Unit,
    onBack: () -> Unit
) {
    var showHiddenDialog by remember { mutableStateOf(false) }

    FixelSubScreenScaffold(
        title = "App drawer",
        onBack = onBack
    ) {
        item {
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.GridView,
                    title = "Vertical drawer layout",
                    subtitle = "Scroll alphabetically with quick side index",
                    checked = fixelSettings.drawerLayout == DrawerLayout.VERTICAL,
                    onCheckedChange = { isVertical ->
                        onUpdateSettings {
                            it.copy(
                                drawerLayout = if (isVertical) DrawerLayout.VERTICAL else DrawerLayout.HORIZONTAL
                            )
                        }
                    },
                    testTag = "drawer_layout_switch"
                )
                FixelRowDivider()
                FixelStepperRow(
                    icon = Icons.Outlined.ViewColumn,
                    title = "Drawer columns",
                    subtitle = "App columns per row in drawer",
                    valueText = "${fixelSettings.drawerColumns}",
                    canDecrement = fixelSettings.drawerColumns > GridSize.MIN_COLS,
                    canIncrement = fixelSettings.drawerColumns < 6,
                    onDecrement = {
                        onUpdateSettings {
                            it.copy(drawerColumns = (it.drawerColumns - 1).coerceAtLeast(GridSize.MIN_COLS))
                        }
                    },
                    onIncrement = {
                        onUpdateSettings {
                            it.copy(drawerColumns = (it.drawerColumns + 1).coerceAtMost(6))
                        }
                    }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Search,
                    title = "Drawer search bar",
                    subtitle = "Instant filter across installed apps",
                    checked = fixelSettings.drawerSearchEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(drawerSearchEnabled = checked) }
                    }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "App suggestions",
                    subtitle = "Top row of context-aware app shortcuts",
                    checked = fixelSettings.appSuggestionsEnabled,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(appSuggestionsEnabled = checked) }
                    }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.FastForward,
                    title = "Fast A-Z scroll index",
                    subtitle = "Show alphabet scrubber rail on the right edge",
                    checked = fixelSettings.fastScrollIndex,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(fastScrollIndex = checked) }
                    }
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.VisibilityOff,
                    title = "Hidden applications",
                    subtitle = "${fixelSettings.hiddenPackages.size} apps hidden from drawer",
                    onClick = { showHiddenDialog = true },
                    testTag = "drawer_hidden_apps_row"
                )
            }
        }

        item {
            FixelSettingsGroupCard {
                FixelChoiceChipsRow(
                    icon = Icons.Outlined.SortByAlpha,
                    title = "Sort apps",
                    options = DrawerSort.entries,
                    selectedOption = fixelSettings.drawerSort,
                    labelOf = { it.displayName },
                    onSelect = { sort -> onUpdateSettings { it.copy(drawerSort = sort) } }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Label,
                    title = "Show drawer labels",
                    subtitle = "Display app titles under drawer icons",
                    checked = fixelSettings.showDrawerLabels,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showDrawerLabels = checked) }
                    }
                )
            }
        }
    }

    if (showHiddenDialog) {
        var filter by remember { mutableStateOf("") }
        val filtered = remember(installedApps, filter) {
            val q = filter.trim()
            if (q.isEmpty()) installedApps
            else installedApps.filter {
                it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
            }
        }
        AlertDialog(
            onDismissRequest = { showHiddenDialog = false },
            title = { Text("Hidden applications", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        placeholder = { Text("Search installed apps") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(filtered, key = { it.componentKey }) { app ->
                            val isHidden = app.packageName in fixelSettings.hiddenPackages ||
                                app.componentKey in fixelSettings.hiddenPackages
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onToggleHiddenPackage(app.packageName) }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isHidden,
                                    onCheckedChange = { onToggleHiddenPackage(app.packageName) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = app.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
fun GesturesSettingsScreen(
    fixelSettings: FixelSettingsState,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onBack: () -> Unit
) {
    val haptics = rememberFixelHaptics(fixelSettings.hapticFeedback)
    var gesturePingLabel by remember { mutableStateOf<String?>(null) }
    var pingActive by remember { mutableStateOf(false) }
    var activePickerTitle by remember { mutableStateOf<String?>(null) }
    var activePickerOptions by remember { mutableStateOf<List<String>>(emptyList()) }
    var activePickerCurrent by remember { mutableStateOf("") }
    var activePickerOnSelect by remember { mutableStateOf<(String) -> Unit>({}) }

    val pulseScale by animateFloatAsState(
        targetValue = if (pingActive) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 520f),
        label = "gesturePulseScale"
    )

    LaunchedEffect(gesturePingLabel) {
        if (gesturePingLabel != null) {
            pingActive = true
            delay(180L)
            pingActive = false
            delay(900L)
            gesturePingLabel = null
        }
    }

    FixelSubScreenScaffold(
        title = "Gestures",
        onBack = onBack
    ) {
        item {
            FixelSettingsGroupCard {
                FixelNavigationRow(
                    icon = Icons.Outlined.TouchApp,
                    title = "Double tap home screen",
                    subtitle = fixelSettings.doubleTapAction,
                    showChevron = false,
                    onClick = {
                        activePickerTitle = "Double tap home screen"
                        activePickerOptions = DOUBLE_TAP_OPTIONS
                        activePickerCurrent = fixelSettings.doubleTapAction
                        activePickerOnSelect = { chosen ->
                            onUpdateSettings { it.copy(doubleTapAction = chosen) }
                            gesturePingLabel = "Double tap → $chosen"
                        }
                    }
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.SwipeDown,
                    title = "Swipe down action",
                    subtitle = fixelSettings.swipeDownAction,
                    showChevron = false,
                    onClick = {
                        activePickerTitle = "Swipe down action"
                        activePickerOptions = SWIPE_DOWN_OPTIONS
                        activePickerCurrent = fixelSettings.swipeDownAction
                        activePickerOnSelect = { chosen ->
                            onUpdateSettings { it.copy(swipeDownAction = chosen) }
                            gesturePingLabel = "Swipe down → $chosen"
                        }
                    }
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.KeyboardDoubleArrowUp,
                    title = "Swipe up from bottom edge",
                    subtitle = "Circle to Search · Google Lens · Translate · Apps",
                    showChevron = false,
                    onClick = {
                        haptics.tap()
                        gesturePingLabel = "Bottom swipe menu ready"
                    }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Vibration,
                    title = "Haptic feedback",
                    subtitle = "Crisp tactile pulse on gesture triggers, swipes & scrolls",
                    checked = fixelSettings.hapticFeedback,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(hapticFeedback = checked) }
                    }
                )
            }
        }

        item {
            Button(
                onClick = {
                    haptics.confirm()
                    gesturePingLabel = "Animated Spring Pulse"
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(pulseScale)
            ) {
                Text(
                    text = "Test animated gesture trigger",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }

        item {
            AnimatedVisibility(
                visible = gesturePingLabel != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = "Gesture: ${gesturePingLabel.orEmpty()}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
    }

    val dialogTitle = activePickerTitle
    if (dialogTitle != null) {
        FixelOptionPickerDialog(
            title = dialogTitle,
            options = activePickerOptions,
            selected = activePickerCurrent,
            onSelect = activePickerOnSelect,
            onDismiss = { activePickerTitle = null }
        )
    }
}

@Composable
fun FoldersSettingsScreen(
    fixelSettings: FixelSettingsState,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onBack: () -> Unit
) {
    var showStyleDialog by remember { mutableStateOf(false) }

    FixelSubScreenScaffold(
        title = "Folders",
        subtitle = "Style, grid columns & labels",
        onBack = onBack
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(if (fixelSettings.folderStyle == "Glass Pill") 24.dp else 18.dp))
                            .background(Color(fixelSettings.folderBackgroundHex).copy(alpha = fixelSettings.folderTransparency))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(2) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    repeat(2) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fixelSettings.folderCustomTitle.ifBlank { "Folder" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${fixelSettings.folderStyle} · ${fixelSettings.folderColumns}×${fixelSettings.folderRows}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            FixelSettingsGroupCard {
                FixelNavigationRow(
                    icon = Icons.Outlined.Style,
                    title = "Folder style",
                    subtitle = fixelSettings.folderStyle,
                    onClick = { showStyleDialog = true }
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.Opacity,
                    title = "Folder transparency",
                    valueLabel = "${(fixelSettings.folderTransparency * 100).roundToInt()}%",
                    value = fixelSettings.folderTransparency,
                    valueRange = 0.55f..1.0f,
                    steps = 8,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(folderTransparency = next) }
                    }
                )
                FixelRowDivider()
                FixelStepperRow(
                    icon = Icons.Outlined.ViewColumn,
                    title = "Folder columns",
                    subtitle = "Icons across inside expanded folder",
                    valueText = "${fixelSettings.folderColumns}",
                    canDecrement = fixelSettings.folderColumns > 2,
                    canIncrement = fixelSettings.folderColumns < 4,
                    onDecrement = {
                        onUpdateSettings { it.copy(folderColumns = (it.folderColumns - 1).coerceAtLeast(2)) }
                    },
                    onIncrement = {
                        onUpdateSettings { it.copy(folderColumns = (it.folderColumns + 1).coerceAtMost(4)) }
                    }
                )
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.FormatSize,
                    title = "Folder icon size",
                    valueLabel = "${fixelSettings.folderIconSizeDp.roundToInt()} dp",
                    value = fixelSettings.folderIconSizeDp,
                    valueRange = 34f..54f,
                    steps = 9,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(folderIconSizeDp = next.roundToInt().toFloat()) }
                    }
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Label,
                    title = "Show labels inside folders",
                    subtitle = "Display app titles under icons when open",
                    checked = fixelSettings.showFolderLabels,
                    onCheckedChange = { checked ->
                        onUpdateSettings { it.copy(showFolderLabels = checked) }
                    }
                )
                FixelRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FixelTonalIconBadge(icon = Icons.Outlined.Edit, contentDescription = "Default folder title")
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Default folder title", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = fixelSettings.folderCustomTitle,
                        onValueChange = { next ->
                            onUpdateSettings { it.copy(folderCustomTitle = next) }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showStyleDialog) {
        FixelOptionPickerDialog(
            title = "Folder style",
            options = FOLDER_STYLE_OPTIONS,
            selected = fixelSettings.folderStyle,
            onSelect = { chosen -> onUpdateSettings { it.copy(folderStyle = chosen) } },
            onDismiss = { showStyleDialog = false }
        )
    }
}
