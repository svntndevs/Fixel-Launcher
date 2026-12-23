package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.example.model.FixelRoute
import com.example.ui.ActiveModalSheet
import com.example.ui.LauncherViewModel
import com.example.ui.screens.settings.FixelSettingsNavHost
import com.example.ui.theme.PixelLauncherTheme
import kotlinx.coroutines.flow.MutableStateFlow
import java.lang.ref.WeakReference

/**
 * Lightweight process-local bridge allowing FixelSettingsActivity to share the active
 * LauncherViewModel instance with MainActivity while running in its own independent task
 * (so it minimizes and resumes in Recent Apps like a normal Android app).
 */
object FixelSettingsSession {
    @Volatile
    private var viewModelRef: WeakReference<LauncherViewModel>? = null

    fun bind(viewModel: LauncherViewModel) {
        viewModelRef = WeakReference(viewModel)
    }

    fun get(): LauncherViewModel? = viewModelRef?.get()
}

class FixelSettingsActivity : ComponentActivity() {

    private val pendingRouteFlow = MutableStateFlow<String?>(null)

    private val sharedViewModel: LauncherViewModel by lazy {
        FixelSettingsSession.get() ?: ViewModelProvider(this)[LauncherViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialRoute = intent?.getStringExtra(EXTRA_START_ROUTE)?.takeIf { it.isNotBlank() }
        val startDestination = initialRoute ?: FixelRoute.MAIN_SETTINGS
        val fallbackParent = if (startDestination != FixelRoute.MAIN_SETTINGS) {
            FixelRoute.MAIN_SETTINGS
        } else {
            null
        }

        setContent {
            val state by sharedViewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            val navController = rememberNavController()
            val pendingRoute by pendingRouteFlow.collectAsStateWithLifecycle()

            LaunchedEffect(pendingRoute) {
                val target = pendingRoute ?: return@LaunchedEffect
                pendingRouteFlow.value = null
                runCatching {
                    navController.navigate(target) {
                        launchSingleTop = true
                    }
                }
            }

            LaunchedEffect(state.toastMessage) {
                val msg = state.toastMessage ?: return@LaunchedEffect
                snackbarHostState.showSnackbar(msg)
                sharedViewModel.clearToast()
            }

            PixelLauncherTheme(
                fixelSettings = state.fixelSettings,
                paletteSeed = state.activeWallpaper.seed,
                customWallpaperUri = state.settings.customWallpaperUri ?: state.settings.lastRotatedWallpaperUri,
                wallpaperDrawableRes = state.activeWallpaper.drawableRes
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    FixelSettingsNavHost(
                        state = state,
                        appIconCache = sharedViewModel.appIconCache,
                        startRoute = startDestination,
                        fallbackParentRoute = fallbackParent,
                        navController = navController,
                        onClose = { finish() },
                        onMinimize = { moveTaskToBack(true) },
                        onMinimizeWithRoute = { moveTaskToBack(true) },
                        onUpdateSettings = sharedViewModel::updateFixelSettings,
                        onSetPerAppOverride = sharedViewModel::setPerAppIconPackOverride,
                        onRefreshIconPacks = sharedViewModel::refreshIconPacks,
                        onToggleHiddenPackage = sharedViewModel::toggleHiddenPackage,
                        onOpenWallpapers = { openMainModal(ActiveModalSheet.WALLPAPERS) },
                        onOpenWidgetsPicker = { openMainModal(ActiveModalSheet.WIDGETS_PICKER) },
                        onToggleAtAGlance = { sharedViewModel.toggleSetting(showAtAGlance = it) },
                        onUpdateClockOptions = { weather, date, seconds ->
                            sharedViewModel.updateClockOptions(weather, date, seconds)
                        },
                        onToggleClockTimer = sharedViewModel::toggleClockTimer,
                        onResetClockTimer = sharedViewModel::resetClockTimer,
                        onSearchWeatherCities = sharedViewModel::searchWeatherCities,
                        onClearCitySearchResults = sharedViewModel::clearCitySearchResults,
                        onSelectCustomWeatherLocation = sharedViewModel::selectCustomWeatherLocation,
                        onUseAutomaticWeatherLocation = sharedViewModel::useAutomaticWeatherLocation,
                        createAccountPickerIntent = sharedViewModel::createGoogleAccountChooserIntent,
                        onGoogleAccountPicked = sharedViewModel::onGoogleAccountPicked,
                        onDisconnectGoogleAccount = sharedViewModel::disconnectGoogleAccount,
                        onToggleTopic = sharedViewModel::toggleFeedTopic,
                        onAddCustomTopic = sharedViewModel::addCustomFeedTopic,
                        onToggleCustomTopic = sharedViewModel::toggleCustomFeedTopic,
                        onRemoveCustomTopic = sharedViewModel::removeCustomFeedTopic,
                        onRefreshFeed = { sharedViewModel.refreshGoogleFeed(force = true) },
                        onShowMessage = sharedViewModel::showToast,
                        onSaveBackupFile = sharedViewModel::saveBackupToUri,
                        onRestoreBackupJson = sharedViewModel::restoreFixelBackup,
                        onRestoreBackupFile = sharedViewModel::restoreBackupFromUri,
                        onResetLayout = sharedViewModel::resetHomeLayout,
                        onSetDefaultLauncher = sharedViewModel::openDefaultHomeSettings,
                        onRefreshAppsAndPermissions = sharedViewModel::refreshApps
                    )

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 24.dp)
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Only jump routes when a specific destination was explicitly requested;
        // normal Recents/task resumes keep the user on the exact screen they left.
        val requestedRoute = intent.getStringExtra(EXTRA_START_ROUTE)?.takeIf { it.isNotBlank() }
        if (requestedRoute != null) {
            pendingRouteFlow.value = requestedRoute
        }
    }

    private fun openMainModal(modal: ActiveModalSheet) {
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN_HOME_MODAL, modal.name)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        startActivity(intent)
    }

    companion object {
        const val EXTRA_START_ROUTE = "com.example.EXTRA_SETTINGS_START_ROUTE"
        const val EXTRA_OPEN_HOME_MODAL = "com.example.EXTRA_OPEN_HOME_MODAL"

        fun createIntent(context: Context, startRoute: String? = null): Intent {
            return Intent(context, FixelSettingsActivity::class.java).apply {
                if (!startRoute.isNullOrBlank()) {
                    putExtra(EXTRA_START_ROUTE, startRoute)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
