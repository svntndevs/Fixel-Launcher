package com.example.ui.screens.settings

import android.content.Intent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.AppIconCache
import com.example.model.FeedTopic
import com.example.model.FixelRoute
import com.example.model.FixelSettingsState
import com.example.ui.LauncherUiState

@Composable
fun FixelSettingsNavHost(
    state: LauncherUiState,
    appIconCache: AppIconCache,
    startRoute: String = FixelRoute.MAIN_SETTINGS,
    onClose: () -> Unit,
    onUpdateSettings: ((FixelSettingsState) -> FixelSettingsState) -> Unit,
    onSetPerAppOverride: (packageName: String, packId: String?) -> Unit,
    onRefreshIconPacks: () -> Unit = {},
    onToggleHiddenPackage: (String) -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenWidgetsPicker: () -> Unit,
    onToggleAtAGlance: (Boolean) -> Unit,
    onUpdateClockOptions: (showWeather: Boolean?, showDate: Boolean?, showSeconds: Boolean?) -> Unit,
    onOpenWebSearch: () -> Unit,
    createAccountPickerIntent: () -> Intent,
    onGoogleAccountPicked: (String) -> Unit,
    onDisconnectGoogleAccount: () -> Unit,
    onToggleTopic: (FeedTopic) -> Unit,
    onRefreshFeed: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSaveSnapshot: () -> Unit,
    onCopyBackupJson: () -> Unit,
    onShareBackup: () -> Unit,
    onRestoreBackupJson: (String) -> Unit,
    onResetLayout: () -> Unit,
    onSetDefaultLauncher: () -> Unit
) {
    val navController = rememberNavController()
    val animDuration = (240f * state.fixelSettings.animationScale).toInt().coerceIn(100, 420)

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
                    onNavigateToRoute = { route -> navController.navigate(route) }
                )
            }

        composable(FixelRoute.HOME_SCREEN) {
            HomeScreenSettingsScreen(
                fixelSettings = state.fixelSettings,
                onUpdateSettings = onUpdateSettings,
                onNavigateToRoute = { route -> navController.navigate(route) },
                onOpenWallpapers = onOpenWallpapers,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
            )
        }

        composable(FixelRoute.DESKTOP_GRID) {
            DesktopGridSettingsScreen(
                fixelSettings = state.fixelSettings,
                onUpdateSettings = onUpdateSettings,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
            )
        }

        composable(FixelRoute.APPEARANCE) {
            AppearanceSettingsScreen(
                fixelSettings = state.fixelSettings,
                availableIconPacks = state.availableIconPacks,
                onUpdateSettings = onUpdateSettings,
                onNavigateToRoute = { route -> navController.navigate(route) },
                onOpenWallpapers = onOpenWallpapers,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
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
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
            )
        }

        composable(FixelRoute.APP_DRAWER) {
            AppDrawerSettingsScreen(
                fixelSettings = state.fixelSettings,
                installedApps = state.installedApps,
                onUpdateSettings = onUpdateSettings,
                onToggleHiddenPackage = onToggleHiddenPackage,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
            )
        }

        composable(FixelRoute.GESTURES) {
            GesturesSettingsScreen(
                fixelSettings = state.fixelSettings,
                onUpdateSettings = onUpdateSettings,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
            )
        }

        composable(FixelRoute.FOLDERS) {
            FoldersSettingsScreen(
                fixelSettings = state.fixelSettings,
                onUpdateSettings = onUpdateSettings,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
            )
        }

        composable(FixelRoute.WIDGETS) {
            WidgetsSettingsScreen(
                state = state,
                onUpdateSettings = onUpdateSettings,
                onToggleAtAGlance = onToggleAtAGlance,
                onUpdateClockOptions = onUpdateClockOptions,
                onOpenWidgetsPicker = onOpenWidgetsPicker,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
            )
        }

        composable(FixelRoute.SEARCH) {
            SearchSettingsScreen(
                fixelSettings = state.fixelSettings,
                onUpdateSettings = onUpdateSettings,
                onNavigateToDiscover = { navController.navigate(FixelRoute.DISCOVER) },
                onOpenWebSearch = onOpenWebSearch,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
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
                onRefreshFeed = onRefreshFeed,
                onShowMessage = onShowMessage,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
            )
        }

        composable(FixelRoute.BACKUP_RESTORE) {
            BackupRestoreSettingsScreen(
                fixelSettings = state.fixelSettings,
                isDefaultLauncher = state.isDefaultLauncher,
                onUpdateSettings = onUpdateSettings,
                onSaveSnapshot = onSaveSnapshot,
                onCopyBackupJson = onCopyBackupJson,
                onShareBackup = onShareBackup,
                onRestoreBackupJson = onRestoreBackupJson,
                onResetLayout = onResetLayout,
                onSetDefaultLauncher = onSetDefaultLauncher,
                onOpenAbout = { navController.navigate(FixelRoute.ABOUT) },
                onShowMessage = onShowMessage,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
            )
        }

        composable(FixelRoute.ABOUT) {
            AboutFixelScreen(
                isDefaultLauncher = state.isDefaultLauncher,
                onSetDefaultLauncher = onSetDefaultLauncher,
                onBack = {
                    if (!navController.popBackStack()) onClose()
                }
            )
        }
        }
    }
}
