package com.example.ui.screens.settings

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.RoundedCorner
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FeedTopic
import com.example.model.FixelSettingsState
import com.example.model.SearchProvider
import com.example.ui.LauncherUiState
import kotlin.math.roundToInt

@Composable
fun WidgetsSettingsScreen(
    state: LauncherUiState,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onToggleAtAGlance: (Boolean) -> Unit,
    onUpdateClockOptions: (showWeather: Boolean?, showDate: Boolean?, showSeconds: Boolean?) -> Unit,
    onOpenWidgetsPicker: () -> Unit,
    onBack: () -> Unit
) {
    val fixel = state.fixelSettings

    FixelSubScreenScaffold(
        title = "Widgets",
        subtitle = "Sizing, margins, corner radius & At a Glance",
        onBack = onBack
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
                FixelRowDivider()
                FixelSliderRow(
                    icon = Icons.Outlined.Opacity,
                    title = "Widget background opacity",
                    valueLabel = "${(fixel.widgetBackgroundOpacity * 100).roundToInt()}%",
                    value = fixel.widgetBackgroundOpacity,
                    valueRange = 0.40f..1.0f,
                    steps = 11,
                    onValueChange = { next ->
                        onUpdateSettings { it.copy(widgetBackgroundOpacity = next) }
                    }
                )
            }
        }

        item {
            FixelSettingsGroupCard {
                FixelSwitchRow(
                    icon = Icons.Outlined.WbSunny,
                    title = "At a Glance header",
                    subtitle = "Date, weather & battery summary on page 1",
                    checked = state.settings.showAtAGlance,
                    onCheckedChange = onToggleAtAGlance
                )
                FixelRowDivider()
                FixelSwitchRow(
                    icon = Icons.Outlined.Schedule,
                    title = "Clock widget seconds",
                    subtitle = "Live seconds ticker inside digital clock widget",
                    checked = state.settings.clockShowSeconds,
                    onCheckedChange = { checked -> onUpdateClockOptions(null, null, checked) }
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
}

@Composable
fun SearchSettingsScreen(
    fixelSettings: FixelSettingsState,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onNavigateToDiscover: () -> Unit,
    onOpenWebSearch: () -> Unit,
    onBack: () -> Unit
) {
    FixelSubScreenScaffold(
        title = "Search & feed",
        onBack = onBack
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
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Search,
                    title = "Launch ${fixelSettings.searchProvider.displayName}",
                    subtitle = "Open web search page now",
                    onClick = onOpenWebSearch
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
    onRefreshFeed: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val fixel = state.fixelSettings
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
        onBack = onBack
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
}

@Composable
fun BackupRestoreSettingsScreen(
    fixelSettings: FixelSettingsState,
    isDefaultLauncher: Boolean,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onSaveSnapshot: () -> Unit,
    onCopyBackupJson: () -> Unit,
    onShareBackup: () -> Unit,
    onRestoreBackupJson: (String) -> Unit,
    onResetLayout: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenAbout: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    var showRestoreDialog by remember { mutableStateOf(false) }
    var restoreInput by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

    FixelSubScreenScaffold(
        title = "System & backup",
        onBack = onBack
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
                    icon = Icons.Outlined.Restore,
                    title = "Create backup now",
                    subtitle = "Save grid, icon pack, and gesture preferences",
                    showChevron = false,
                    onClick = onSaveSnapshot,
                    testTag = "save_backup_snapshot_button"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.ContentCopy,
                    title = "Copy configuration JSON",
                    subtitle = "Copy portable Fixel backup to clipboard",
                    showChevron = false,
                    onClick = onCopyBackupJson
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Share,
                    title = "Export & share backup",
                    subtitle = "Send settings JSON via share sheet",
                    showChevron = false,
                    onClick = onShareBackup
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Restore,
                    title = "Restore from JSON",
                    subtitle = "Import a previously exported configuration",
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
                    icon = Icons.Outlined.Info,
                    title = "About Fixel Launcher",
                    subtitle = "Version 1.6.0 · Android 16 Material You",
                    onClick = onOpenAbout,
                    testTag = "category_about"
                )
                if (!isDefaultLauncher) {
                    FixelRowDivider()
                    FixelNavigationRow(
                        icon = Icons.Outlined.Home,
                        title = "Set Fixel as default launcher",
                        subtitle = "Make Fixel your home screen app",
                        onClick = onSetDefaultLauncher
                    )
                }
            }
        }
    }

    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore Fixel Configuration", fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = restoreInput,
                    onValueChange = { restoreInput = it },
                    placeholder = { Text("Paste Fixel JSON here") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRestoreBackupJson(restoreInput)
                        showRestoreDialog = false
                    }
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
            text = { Text("Restores baseline grid, icon shape, pack, gestures, and starter home layout.") },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings { FixelSettingsState() }
                        onResetLayout()
                        onShowMessage("Reset to Fixel defaults")
                        showResetDialog = false
                    }
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AboutFixelScreen(
    isDefaultLauncher: Boolean,
    onSetDefaultLauncher: () -> Unit,
    onBack: () -> Unit
) {
    var showLicensesDialog by remember { mutableStateOf(false) }

    FixelSubScreenScaffold(
        title = "About Fixel Launcher",
        onBack = onBack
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
                        text = "Make your home yours · Pixel & Lawnchair style",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            onClick = onSetDefaultLauncher,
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
