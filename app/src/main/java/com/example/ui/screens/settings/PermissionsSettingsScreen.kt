package com.example.ui.screens.settings

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SettingsApplications
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FixelPermissionStatusSnapshot
import com.example.data.FixelPermissionsHelper
import com.example.service.FixelScreenLockAccessibilityService

@Composable
fun PermissionsSettingsScreen(
    onRefreshAppsAndPermissions: () -> Unit,
    onRebuildStarterFolders: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    onMinimize: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val accessibilityConnected by FixelScreenLockAccessibilityService.isConnectedFlow.collectAsStateWithLifecycle()

    var snapshot by remember(context, accessibilityConnected) {
        mutableStateOf(FixelPermissionsHelper.readStatusSnapshot(context))
    }
    var showRebuildStarterWarning by remember { mutableStateOf(false) }

    fun refreshSnapshot(alsoRefreshApps: Boolean = false) {
        snapshot = FixelPermissionsHelper.readStatusSnapshot(context)
        if (alsoRefreshApps) {
            onRefreshAppsAndPermissions()
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshSnapshot(alsoRefreshApps = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val defaultHomeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshSnapshot(alsoRefreshApps = true)
    }

    val batteryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshSnapshot(alsoRefreshApps = false)
    }

    val deviceAdminLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        refreshSnapshot(alsoRefreshApps = false)
        if (FixelPermissionsHelper.isDeviceAdminEnabled(context)) {
            onShowMessage("Fixel Device Administrator activated for double-tap screen off")
        }
    }

    val notificationsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshSnapshot(alsoRefreshApps = false)
        if (!granted) {
            val activity = context as? Activity
            val canShowRationale = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (!canShowRationale) {
                FixelPermissionsHelper.openNotificationSettings(context)
            } else {
                onShowMessage("Notification permission allows status & timer alerts")
            }
        }
    }

    val installedAppsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshSnapshot(alsoRefreshApps = true)
        if (!granted) {
            onShowMessage("Enable Installed Apps permission in App Info if ColorOS restricts the drawer")
            FixelPermissionsHelper.openAppDetailsSettings(context)
        } else {
            onShowMessage("Installed apps permission granted")
        }
    }

    val calendarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshSnapshot(alsoRefreshApps = false)
        if (!granted) {
            val activity = context as? Activity
            val canShowRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.READ_CALENDAR
                )
            if (!canShowRationale) {
                FixelPermissionsHelper.openAppDetailsSettings(context)
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshSnapshot(alsoRefreshApps = false)
        if (!granted) {
            val activity = context as? Activity
            val canShowRationale = activity != null &&
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            if (!canShowRationale) {
                FixelPermissionsHelper.openAppDetailsSettings(context)
            }
        }
    }

    val progressFraction = (snapshot.essentialReadyCount.toFloat() / snapshot.essentialTotalCount.toFloat())
        .coerceIn(0f, 1f)

    FixelSubScreenScaffold(
        title = "Permissions & system",
        subtitle = "Launcher role, battery, ColorOS app access & screen off",
        onBack = onBack,
        onMinimize = onMinimize
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FixelTonalIconBadge(
                                icon = Icons.Outlined.AdminPanelSettings,
                                contentDescription = "Permissions health"
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${snapshot.essentialReadyCount} of ${snapshot.essentialTotalCount} core launcher permissions active",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Keeping Default Home and Unrestricted Battery ensures wake-up returns cleanly to Fixel's main screen.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    refreshSnapshot(alsoRefreshApps = true)
                                    onShowMessage("Refreshed permissions & installed apps")
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("permissions_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Refresh status",
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Refresh status")
                            }
                        }
                    }
                }
            }
        }

        item {
            FixelSectionHeader("Core & ColorOS / OEM stability")
        }

        item {
            FixelSettingsGroupCard {
                PermissionStatusRow(
                    icon = Icons.Outlined.Home,
                    title = "Default Home launcher",
                    subtitle = if (snapshot.isDefaultLauncher) {
                        "Fixel is active · Home key & screen wake stay on Fixel"
                    } else {
                        "Required so waking up or pressing Home lands on Fixel"
                    },
                    granted = snapshot.isDefaultLauncher,
                    actionLabel = if (snapshot.isDefaultLauncher) "Active" else "Set default",
                    onClick = {
                        FixelPermissionsHelper.requestDefaultHomeLauncher(
                            context = context,
                            launchRoleChooser = { roleIntent ->
                                defaultHomeLauncher.launch(roleIntent)
                            }
                        )
                    },
                    testTag = "permissions_default_home_row"
                )
                FixelRowDivider()
                PermissionStatusRow(
                    icon = Icons.Outlined.BatteryChargingFull,
                    title = "Unrestricted battery & background",
                    subtitle = if (snapshot.ignoringBatteryOptimizations) {
                        "Battery optimization disabled · Prevents OEM kill on sleep"
                    } else {
                        "Allow unrestricted battery so ColorOS keeps Fixel alive on wake"
                    },
                    granted = snapshot.ignoringBatteryOptimizations,
                    actionLabel = if (snapshot.ignoringBatteryOptimizations) "Allowed" else "Allow",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !snapshot.ignoringBatteryOptimizations) {
                            runCatching {
                                batteryLauncher.launch(
                                    FixelPermissionsHelper.createRequestIgnoreBatteryOptimizationsIntent(context)
                                )
                            }.onFailure {
                                FixelPermissionsHelper.openBatteryOptimizationSettings(context)
                            }
                        } else {
                            FixelPermissionsHelper.openBatteryOptimizationSettings(context)
                        }
                    },
                    testTag = "permissions_battery_row"
                )
                FixelRowDivider()
                val installedAppsDone = !snapshot.installedAppsPermissionSupported || snapshot.installedAppsGranted
                PermissionStatusRow(
                    icon = Icons.Outlined.Apps,
                    title = "Installed apps list access",
                    subtitle = when {
                        snapshot.installedAppsPermissionSupported && !snapshot.installedAppsGranted ->
                            "Required on ColorOS CN to populate the App Drawer"
                        snapshot.installedAppsPermissionSupported && snapshot.installedAppsGranted ->
                            "Granted · All user & system apps can load in drawer"
                        else ->
                            "Allowed by system · Tap to review OEM app-list settings"
                    },
                    granted = installedAppsDone,
                    actionLabel = if (installedAppsDone) "Allowed" else "Allow",
                    onClick = {
                        if (snapshot.installedAppsPermissionSupported && !snapshot.installedAppsGranted) {
                            installedAppsLauncher.launch(FixelPermissionsHelper.PERMISSION_GET_INSTALLED_APPS)
                        } else {
                            FixelPermissionsHelper.openAppDetailsSettings(context)
                        }
                    },
                    testTag = "permissions_installed_apps_row"
                )
                FixelRowDivider()
                PermissionStatusRow(
                    icon = Icons.Outlined.NotificationsActive,
                    title = "Notifications & alerts",
                    subtitle = if (snapshot.notificationsGranted) {
                        "Allowed · Timers, widget updates & status reminders active"
                    } else {
                        "Allow notification access for timers and launcher alerts"
                    },
                    granted = snapshot.notificationsGranted,
                    actionLabel = if (snapshot.notificationsGranted) "Allowed" else "Allow",
                    onClick = {
                        if (!snapshot.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            FixelPermissionsHelper.openNotificationSettings(context)
                        }
                    },
                    testTag = "permissions_notifications_row"
                )
            }
        }

        item {
            FixelSectionHeader("Double-tap screen off")
        }

        item {
            FixelSettingsGroupCard {
                PermissionStatusRow(
                    icon = Icons.Outlined.Lock,
                    title = "Device Administrator lock",
                    subtitle = if (snapshot.deviceAdminEnabled) {
                        "Active · Double-tap empty home locks screen directly"
                    } else {
                        "Set Fixel as Device Admin for instant double-tap sleep"
                    },
                    granted = snapshot.deviceAdminEnabled,
                    actionLabel = if (snapshot.deviceAdminEnabled) "Active" else "Activate",
                    onClick = {
                        if (!snapshot.deviceAdminEnabled) {
                            runCatching {
                                deviceAdminLauncher.launch(
                                    FixelPermissionsHelper.createAddDeviceAdminIntent(context)
                                )
                            }.onFailure {
                                FixelPermissionsHelper.openDeviceAdminSettings(context)
                            }
                        } else {
                            FixelPermissionsHelper.openDeviceAdminSettings(context)
                        }
                    },
                    testTag = "permissions_device_admin_row"
                )
                FixelRowDivider()
                PermissionStatusRow(
                    icon = Icons.Outlined.AccessibilityNew,
                    title = "Screen lock accessibility service",
                    subtitle = if (snapshot.accessibilityLockEnabled) {
                        "Connected · Double-tap empty home locks screen cleanly"
                    } else {
                        "Alternative or biometric-friendly double-tap screen off"
                    },
                    granted = snapshot.accessibilityLockEnabled,
                    actionLabel = if (snapshot.accessibilityLockEnabled) "Enabled" else "Enable",
                    onClick = {
                        FixelScreenLockAccessibilityService.openAccessibilitySettings(context)
                    },
                    testTag = "permissions_accessibility_lock_row"
                )
                FixelRowDivider()
                PermissionStatusRow(
                    icon = Icons.Outlined.Tune,
                    title = "Modify system settings (Auto Sleep)",
                    subtitle = if (snapshot.canWriteSystemSettings) {
                        "Allowed · Enables automatic display timeout sleep mode"
                    } else {
                        "Optional permission for non-accessibility Auto Sleep timeout"
                    },
                    granted = snapshot.canWriteSystemSettings,
                    actionLabel = if (snapshot.canWriteSystemSettings) "Allowed" else "Allow",
                    onClick = {
                        FixelPermissionsHelper.openWriteSettingsPermission(context)
                    },
                    testTag = "permissions_write_settings_row"
                )
            }
        }

        item {
            FixelSectionHeader("Widgets, usage & HyperOS navigation")
        }

        item {
            FixelSettingsGroupCard {
                PermissionStatusRow(
                    icon = Icons.Outlined.QueryStats,
                    title = "App usage data (Most used folders)",
                    subtitle = if (snapshot.usageAccessGranted) {
                        "Allowed · Ranks Android most-used apps into 4 home folders"
                    } else {
                        "Allow Usage Access to rank your 4 starter folders by real usage"
                    },
                    granted = snapshot.usageAccessGranted,
                    actionLabel = if (snapshot.usageAccessGranted) "Allowed" else "Allow",
                    onClick = {
                        FixelPermissionsHelper.openUsageAccessSettings(context)
                    },
                    testTag = "permissions_usage_access_row"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Folder,
                    title = "Sort home into 4 most-used folders",
                    subtitle = "Rebuild default home grid with Social, Media, Tools & Lifestyle folders",
                    onClick = { showRebuildStarterWarning = true },
                    testTag = "permissions_rebuild_starter_folders_row"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.Gesture,
                    title = if (snapshot.isHyperOsDevice) {
                        "HyperOS system navigation settings"
                    } else {
                        "System navigation & gestures"
                    },
                    subtitle = if (snapshot.isHyperOsDevice) {
                        "Review Xiaomi HyperOS gesture navigation & full-screen options"
                    } else {
                        "Open OS navigation bar & system gesture settings"
                    },
                    onClick = { FixelPermissionsHelper.openSystemNavigationSettings(context) },
                    testTag = "permissions_system_navigation_row"
                )
                FixelRowDivider()
                PermissionStatusRow(
                    icon = Icons.Outlined.CalendarToday,
                    title = "Calendar events",
                    subtitle = if (snapshot.calendarGranted) {
                        "Allowed · Upcoming events sync to Fixel Calendar widget"
                    } else {
                        "Optional read access to display calendar events on Home"
                    },
                    granted = snapshot.calendarGranted,
                    actionLabel = if (snapshot.calendarGranted) "Allowed" else "Allow",
                    onClick = {
                        if (!snapshot.calendarGranted) {
                            calendarLauncher.launch(Manifest.permission.READ_CALENDAR)
                        } else {
                            FixelPermissionsHelper.openAppDetailsSettings(context)
                        }
                    },
                    testTag = "permissions_calendar_row"
                )
                FixelRowDivider()
                PermissionStatusRow(
                    icon = Icons.Outlined.LocationOn,
                    title = "Approximate weather location",
                    subtitle = if (snapshot.locationGranted) {
                        "Allowed · Local forecast updates automatically"
                    } else {
                        "Optional coarse location for At a Glance & Weather feed"
                    },
                    granted = snapshot.locationGranted,
                    actionLabel = if (snapshot.locationGranted) "Allowed" else "Allow",
                    onClick = {
                        if (!snapshot.locationGranted) {
                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        } else {
                            FixelPermissionsHelper.openAppDetailsSettings(context)
                        }
                    },
                    testTag = "permissions_location_row"
                )
                FixelRowDivider()
                FixelNavigationRow(
                    icon = Icons.Outlined.SettingsApplications,
                    title = "Open Fixel App Info (Auto-launch & OEM)",
                    subtitle = "Manage ColorOS / HyperOS Auto-launch, Battery & App List toggles",
                    onClick = { FixelPermissionsHelper.openAppDetailsSettings(context) },
                    testTag = "permissions_app_info_row"
                )
            }
        }
    }

    if (showRebuildStarterWarning) {
        AlertDialog(
            onDismissRequest = { showRebuildStarterWarning = false },
            title = {
                Text(
                    text = "Reset to default Home screen?",
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    text = "Warning: This will replace your current Home screen pages, custom folders, and placed widgets with the default 4 most-used category folders (Social, Media, Tools, and Lifestyle)."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRebuildStarterWarning = false
                        onRebuildStarterFolders()
                        onShowMessage("Sorted home screen into 4 most-used category folders")
                    },
                    modifier = Modifier.testTag("permissions_reset_warning_confirm")
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRebuildStarterWarning = false },
                    modifier = Modifier.testTag("permissions_reset_warning_cancel")
                ) {
                    Text("Cancel")
                }
            },
            modifier = Modifier.testTag("permissions_reset_warning_dialog")
        )
    }
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FixelTonalIconBadge(
            icon = icon,
            contentDescription = title,
            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (granted) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                if (granted) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (granted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    }
                )
            }
        }
    }
}
