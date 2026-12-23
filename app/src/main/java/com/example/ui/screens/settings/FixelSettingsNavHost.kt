package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.AppIconCache
import com.example.data.CityLocationResult
import com.example.model.FeedTopic
import com.example.model.FixelRoute
import com.example.model.FixelSettingsState
import com.example.model.scaledDurationMillis
import com.example.ui.LauncherUiState

fun fixelRouteDisplayTitle(route: String?): String = when (route) {
    FixelRoute.MAIN_SETTINGS -> "Main"
    FixelRoute.HOME_SCREEN -> "Home screen"
    FixelRoute.DESKTOP_GRID -> "Grid & padding"
    FixelRoute.APPEARANCE -> "Appearance"
    FixelRoute.ICON_SETTINGS -> "Icon settings"
    FixelRoute.TEXT_SETTINGS -> "Text"
    FixelRoute.ICON_PACKS -> "Icon packs"
    FixelRoute.APP_DRAWER -> "App drawer"
    FixelRoute.GESTURES -> "Gestures"
    FixelRoute.FOLDERS -> "Folders"
    FixelRoute.WIDGETS -> "Widgets"
    FixelRoute.SEARCH -> "Search & feed"
    FixelRoute.DISCOVER -> "Discover"
    FixelRoute.BACKUP_RESTORE -> "System & backup"
    FixelRoute.PERMISSIONS -> "Permissions & system"
    FixelRoute.ABOUT -> "About"
    else -> "Settings"
}

@Composable
fun FixelSettingsNavHost(
    state: LauncherUiState,
    appIconCache: AppIconCache,
    startRoute: String = FixelRoute.MAIN_SETTINGS,
    fallbackParentRoute: String? = null,
    navController: NavHostController = rememberNavController(),
    onClose: () -> Unit,
    onMinimize: () -> Unit = onClose,
    onMinimizeWithRoute: ((String?) -> Unit)? = null,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onSetPerAppOverride: (packageName: String, packId: String?) -> Unit,
    onRefreshIconPacks: () -> Unit = {},
    onToggleHiddenPackage: (String) -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenWidgetsPicker: () -> Unit,
    onToggleAtAGlance: (Boolean) -> Unit,
    onUpdateClockOptions: (showWeather: Boolean?, showDate: Boolean?, showSeconds: Boolean?) -> Unit,
    onToggleClockTimer: () -> Unit = {},
    onResetClockTimer: () -> Unit = {},
    onSearchWeatherCities: (String) -> Unit = {},
    onClearCitySearchResults: () -> Unit = {},
    onSelectCustomWeatherLocation: (CityLocationResult) -> Unit = {},
    onUseAutomaticWeatherLocation: () -> Unit = {},
    createAccountPickerIntent: () -> Intent,
    onGoogleAccountPicked: (String) -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onToggleTopic: (FeedTopic) -> Unit,
    onAddCustomTopic: (String) -> Unit = {},
    onToggleCustomTopic: (String) -> Unit = {},
    onRemoveCustomTopic: (String) -> Unit = {},
    onRefreshFeed: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSaveBackupFile: (Uri) -> Unit,
    onRestoreBackupJson: (String) -> Unit,
    onRestoreBackupFile: (Uri) -> Unit = {},
    onResetLayout: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onRefreshAppsAndPermissions: () -> Unit = {}
) {
    val animDuration = scaledDurationMillis(220, state.fixelSettings.animationScale)
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: startRoute
    val handleMinimize: () -> Unit = {
        onMinimizeWithRoute?.invoke(currentRoute) ?: onMinimize()
    }

    fun navigateBackFrom(currentRoute: String) {
        if (navController.popBackStack()) return
        if (fallbackParentRoute != null && currentRoute != fallbackParentRoute) {
            navController.navigate(fallbackParentRoute) {
                popUpTo(currentRoute) { inclusive = true }
                launchSingleTop = true
            }
        } else {
            onClose()
        }
    }

    CompositionLocalProvider(LocalFixelHapticsEnabled provides state.fixelSettings.hapticFeedback) {
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(animDuration)
                )
            },
            exitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(animDuration)
                )
            },
            popEnterTransition = {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(animDuration)
                )
            },
            popExitTransition = {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(animDuration)
                )
            }
        ) {
            composable(FixelRoute.MAIN_SETTINGS) {
                FixelMainSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    availableIconPacks = state.availableIconPacks,
                    onClose = onClose,
                    onMinimize = handleMinimize,
                    onNavigateToRoute = { route -> navController.navigate(route) }
                )
            }

            composable(FixelRoute.HOME_SCREEN) {
                HomeScreenSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    onUpdateSettings = onUpdateSettings,
                    onNavigateToRoute = { route -> navController.navigate(route) },
                    onOpenWallpapers = onOpenWallpapers,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.HOME_SCREEN) }
                )
            }

            composable(FixelRoute.DESKTOP_GRID) {
                DesktopGridSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    onUpdateSettings = onUpdateSettings,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.DESKTOP_GRID) }
                )
            }

            composable(FixelRoute.APPEARANCE) {
                AppearanceSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    availableIconPacks = state.availableIconPacks,
                    onUpdateSettings = onUpdateSettings,
                    onNavigateToRoute = { route -> navController.navigate(route) },
                    onOpenWallpapers = onOpenWallpapers,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.APPEARANCE) }
                )
            }

            composable(FixelRoute.ICON_SETTINGS) {
                IconSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    installedApps = state.installedApps,
                    availableIconPacks = state.availableIconPacks,
                    appIconCache = appIconCache,
                    onUpdateSettings = onUpdateSettings,
                    onNavigateToRoute = { route -> navController.navigate(route) },
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.ICON_SETTINGS) }
                )
            }

            composable(FixelRoute.TEXT_SETTINGS) {
                TextSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    installedApps = state.installedApps,
                    appIconCache = appIconCache,
                    onUpdateSettings = onUpdateSettings,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.TEXT_SETTINGS) }
                )
            }

            composable(FixelRoute.ICON_PACKS) {
                IconPacksSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    installedApps = state.installedApps,
                    availableIconPacks = state.availableIconPacks,
                    appIconCache = appIconCache,
                    onUpdateSettings = onUpdateSettings,
                    onSetPerAppOverride = onSetPerAppOverride,
                    onRefreshIconPacks = onRefreshIconPacks,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.ICON_PACKS) }
                )
            }

            composable(FixelRoute.APP_DRAWER) {
                AppDrawerSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    installedApps = state.installedApps,
                    onUpdateSettings = onUpdateSettings,
                    onToggleHiddenPackage = onToggleHiddenPackage,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.APP_DRAWER) }
                )
            }

            composable(FixelRoute.GESTURES) {
                GesturesSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    onUpdateSettings = onUpdateSettings,
                    onOpenPermissions = { navController.navigate(FixelRoute.PERMISSIONS) },
                    onShowMessage = onShowMessage,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.GESTURES) }
                )
            }

            composable(FixelRoute.FOLDERS) {
                FoldersSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    onUpdateSettings = onUpdateSettings,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.FOLDERS) }
                )
            }

            composable(FixelRoute.WIDGETS) {
                WidgetsSettingsScreen(
                    state = state,
                    appIconCache = appIconCache,
                    onUpdateSettings = onUpdateSettings,
                    onToggleAtAGlance = onToggleAtAGlance,
                    onUpdateClockOptions = onUpdateClockOptions,
                    onToggleClockTimerRunning = onToggleClockTimer,
                    onResetClockTimer = onResetClockTimer,
                    onSearchWeatherCities = onSearchWeatherCities,
                    onClearCitySearchResults = onClearCitySearchResults,
                    onSelectCustomWeatherLocation = onSelectCustomWeatherLocation,
                    onUseAutomaticWeatherLocation = onUseAutomaticWeatherLocation,
                    onOpenWidgetsPicker = onOpenWidgetsPicker,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.WIDGETS) }
                )
            }

            composable(FixelRoute.SEARCH) {
                SearchSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    onUpdateSettings = onUpdateSettings,
                    onNavigateToDiscover = { navController.navigate(FixelRoute.DISCOVER) },
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.SEARCH) }
                )
            }

            composable(FixelRoute.DISCOVER) {
                DiscoverSettingsScreen(
                    state = state,
                    onUpdateSettings = onUpdateSettings,
                    createAccountPickerIntent = createAccountPickerIntent,
                    onGoogleAccountPicked = onGoogleAccountPicked,
                    onDisconnectGoogleAccount = onDisconnectGoogleAccount,
                    onToggleTopic = onToggleTopic,
                    onAddCustomTopic = onAddCustomTopic,
                    onToggleCustomTopic = onToggleCustomTopic,
                    onRemoveCustomTopic = onRemoveCustomTopic,
                    onRefreshFeed = onRefreshFeed,
                    onSearchWeatherCities = onSearchWeatherCities,
                    onClearCitySearchResults = onClearCitySearchResults,
                    onSelectCustomWeatherLocation = onSelectCustomWeatherLocation,
                    onUseAutomaticWeatherLocation = onUseAutomaticWeatherLocation,
                    onShowMessage = onShowMessage,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.DISCOVER) }
                )
            }

            composable(FixelRoute.BACKUP_RESTORE) {
                BackupRestoreSettingsScreen(
                    fixelSettings = state.fixelSettings,
                    isDefaultLauncher = state.isDefaultLauncher,
                    onUpdateSettings = onUpdateSettings,
                    onSaveBackupFile = onSaveBackupFile,
                    onRestoreBackupJson = onRestoreBackupJson,
                    onRestoreBackupFile = onRestoreBackupFile,
                    onResetLayout = onResetLayout,
                    onSetDefaultLauncher = onSetDefaultLauncher,
                    onOpenPermissions = { navController.navigate(FixelRoute.PERMISSIONS) },
                    onOpenAbout = { navController.navigate(FixelRoute.ABOUT) },
                    onShowMessage = onShowMessage,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.BACKUP_RESTORE) }
                )
            }

            composable(FixelRoute.PERMISSIONS) {
                PermissionsSettingsScreen(
                    onRefreshAppsAndPermissions = onRefreshAppsAndPermissions,
                    onRebuildStarterFolders = onResetLayout,
                    onShowMessage = onShowMessage,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.PERMISSIONS) }
                )
            }

            composable(FixelRoute.ABOUT) {
                AboutFixelScreen(
                    isDefaultLauncher = state.isDefaultLauncher,
                    onSetDefaultLauncher = onSetDefaultLauncher,
                    onMinimize = handleMinimize,
                    onBack = { navigateBackFrom(FixelRoute.ABOUT) }
                )
            }
        }
    }
}
