package com.example

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ExternalWidgetHostManager
import com.example.data.FixelPermissionsHelper
import com.example.service.FixelScreenLockAccessibilityService
import com.example.model.AppInfo
import com.example.model.AppLaunchAnimation
import com.example.model.FixelRoute
import com.example.model.HomeExternalWidgetItem
import com.example.model.HomeFolderItem
import com.example.model.HomeWidgetItem
import com.example.model.TwoFingerSwipeAction
import com.example.model.WidgetType
import com.example.model.normalizeAnimationSpeed
import com.example.model.scaledDurationMillis
import com.example.model.scaledStiffness
import com.example.ui.ActiveModalSheet
import com.example.ui.ContextMenuTarget
import com.example.ui.LauncherViewModel
import com.example.ui.components.AppContextMenuModal
import com.example.ui.components.BuiltInWidgetStyleDialog
import com.example.ui.components.CalendarWidgetOptionsDialog
import com.example.ui.components.ClockWidgetOptionsDialog
import com.example.ui.components.ExpandedFolderOverlay
import com.example.ui.components.FolderAnchorBounds
import com.example.ui.components.HomeEmptyLongPressMenu
import com.example.ui.components.PerAppIconPickerDialog
import com.example.ui.components.ScreenLensOverlay
import com.example.ui.components.SemifinalistClockPreset
import com.example.ui.components.WidgetLongPressMenuDialog
import com.example.ui.components.captureActivityWindowBitmap
import com.example.ui.components.observeGlobalLongPressVibrate
import com.example.ui.components.toHomeIconVisualStyle
import com.example.ui.screens.AppDrawerSheet
import com.example.ui.screens.DrawerDragEndRequest
import com.example.ui.screens.DrawerDragMoveUpdate
import com.example.ui.screens.DrawerDragStartRequest
import com.example.ui.screens.PixelHomeScreen
import com.example.ui.screens.QuickNoteEditorDialog
import com.example.ui.screens.WallpaperAndStyleSheet
import com.example.ui.screens.WidgetsPickerSheet
import com.example.ui.screens.settings.FixelSettingsNavHost
import com.example.ui.screens.settings.fixelRouteDisplayTitle
import com.example.ui.theme.PixelLauncherTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private val launcherViewModel: LauncherViewModel by lazy {
        ViewModelProvider(this)[LauncherViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureMaxDisplayRefreshRate()
        FixelSettingsSession.bind(launcherViewModel)
        handleWidgetIntent(intent)
        setContent {
            PixelLauncherApp(viewModel = launcherViewModel)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureMaxDisplayRefreshRate()
        }
    }

    private fun configureMaxDisplayRefreshRate() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M) return
        val targetDisplay = runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
        }.getOrNull() ?: return

        val activeMode = targetDisplay.mode
        val supportedModes = targetDisplay.supportedModes
        val bestMode = supportedModes
            .filter { mode ->
                mode.physicalWidth == activeMode.physicalWidth &&
                    mode.physicalHeight == activeMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: supportedModes.maxByOrNull { it.refreshRate }
            ?: return

        val currentAttrs = window.attributes
        if (currentAttrs.preferredDisplayModeId != bestMode.modeId ||
            currentAttrs.preferredRefreshRate != bestMode.refreshRate
        ) {
            window.attributes = currentAttrs.apply {
                preferredDisplayModeId = bestMode.modeId
                preferredRefreshRate = bestMode.refreshRate
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val handledWallpaper = handleWidgetIntent(intent)
        if (!handledWallpaper && intent.hasCategory(Intent.CATEGORY_HOME)) {
            launcherViewModel.returnToMainHomeScreen()
        }
    }

    private fun handleWidgetIntent(intent: Intent?): Boolean {
        if (intent?.getBooleanExtra(com.example.widget.WallpaperWidgetProvider.EXTRA_OPEN_WALLPAPERS, false) == true) {
            intent.removeExtra(com.example.widget.WallpaperWidgetProvider.EXTRA_OPEN_WALLPAPERS)
            launcherViewModel.openModal(ActiveModalSheet.WALLPAPERS)
            return true
        }
        val modalName = intent?.getStringExtra(FixelSettingsActivity.EXTRA_OPEN_HOME_MODAL)
        if (!modalName.isNullOrBlank()) {
            intent.removeExtra(FixelSettingsActivity.EXTRA_OPEN_HOME_MODAL)
            val modal = ActiveModalSheet.entries.firstOrNull { it.name == modalName }
            if (modal != null) {
                launcherViewModel.openModal(modal)
                return true
            }
        }
        return false
    }

    override fun onStart() {
        super.onStart()
        launcherViewModel.widgetHostManager.startListening()
    }

    override fun onStop() {
        super.onStop()
        launcherViewModel.widgetHostManager.stopListening()
    }

    @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ExternalWidgetHostManager.REQUEST_CONFIGURE_APPWIDGET) {
            launcherViewModel.onWidgetConfigureResult(resultCode == Activity.RESULT_OK)
        }
    }
}

@Composable
fun PixelLauncherApp(
    viewModel: LauncherViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var movingItemId by remember { mutableStateOf<String?>(null) }
    var activeScreenLens by remember { mutableStateOf<Pair<TwoFingerSwipeAction, Bitmap?>?>(null) }
    var activeDrawerDragApp by remember { mutableStateOf<AppInfo?>(null) }
    var activeFolderDragId by remember { mutableStateOf<String?>(null) }
    var activeFolderDragTitle by remember { mutableStateOf<String?>(null) }
    var suppressDrawerFlashUntilClosed by remember { mutableStateOf(false) }
    var drawerDragStartRequest by remember { mutableStateOf<DrawerDragStartRequest?>(null) }
    var drawerDragMoveUpdate by remember { mutableStateOf<DrawerDragMoveUpdate?>(null) }
    var drawerDragEndRequest by remember { mutableStateOf<DrawerDragEndRequest?>(null) }
    var dragCancelSignal by remember { mutableIntStateOf(0) }
    var drawerDragSeq by remember { mutableLongStateOf(0L) }
    var lastLaunchedIconBounds by remember { mutableStateOf<android.graphics.Rect?>(null) }
    var pendingReturnMorphBounds by remember { mutableStateOf<android.graphics.Rect?>(null) }
    var launchedExternalApp by remember { mutableStateOf(false) }
    var pausedForLaunchedApp by remember { mutableStateOf(false) }
    var pausedWhileAutoSleep by remember { mutableStateOf(false) }
    var rootSizePx by remember { mutableStateOf(IntSize.Zero) }
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hostView = LocalView.current

    fun dismissSoftwareKeyboard() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(hostView.windowToken, 0)
    }

    LaunchedEffect(activeDrawerDragApp) {
        if (activeDrawerDragApp != null) {
            dismissSoftwareKeyboard()
        }
    }

    LaunchedEffect(state.isDrawerOpen) {
        if (state.isDrawerOpen && activeDrawerDragApp == null) {
            suppressDrawerFlashUntilClosed = false
        }
    }

    LaunchedEffect(state.isAutoSleepOverlayActive) {
        if (!state.isAutoSleepOverlayActive) {
            pausedWhileAutoSleep = false
        }
    }

    LaunchedEffect(launchedExternalApp) {
        if (launchedExternalApp) {
            delay(1200L)
            if (!pausedForLaunchedApp) {
                launchedExternalApp = false
                lastLaunchedIconBounds = null
            }
        }
    }

    fun launchAppWithMorph(app: AppInfo, sourceBounds: android.graphics.Rect?) {
        val speed = normalizeAnimationSpeed(state.fixelSettings.animationScale)
        if (
            sourceBounds != null &&
            state.fixelSettings.appLaunchAnimation == AppLaunchAnimation.ICON_MORPH &&
            speed > 0.05f
        ) {
            lastLaunchedIconBounds = sourceBounds
            launchedExternalApp = true
            pausedForLaunchedApp = false
        } else {
            lastLaunchedIconBounds = null
            launchedExternalApp = false
            pausedForLaunchedApp = false
        }
        viewModel.launchApp(app, sourceBounds, hostView)
    }

    fun cancelAllActiveDrags() {
        movingItemId = null
        activeDrawerDragApp = null
        activeFolderDragId = null
        activeFolderDragTitle = null
        suppressDrawerFlashUntilClosed = false
        drawerDragStartRequest = null
        drawerDragMoveUpdate = null
        drawerDragEndRequest = null
        dragCancelSignal += 1
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    cancelAllActiveDrags()
                    if (state.isAutoSleepOverlayActive) {
                        pausedWhileAutoSleep = true
                    }
                    if (launchedExternalApp) {
                        pausedForLaunchedApp = true
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    cancelAllActiveDrags()
                    if (state.isAutoSleepOverlayActive) {
                        pausedWhileAutoSleep = true
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    if (
                        pausedWhileAutoSleep &&
                        state.isAutoSleepOverlayActive &&
                        (powerManager?.isInteractive != false)
                    ) {
                        pausedWhileAutoSleep = false
                        viewModel.cancelAutoSleepDimOverlay()
                    }
                    viewModel.refreshSystemStatusOnResume()
                    val speed = normalizeAnimationSpeed(state.fixelSettings.animationScale)
                    if (
                        launchedExternalApp &&
                        pausedForLaunchedApp &&
                        lastLaunchedIconBounds != null &&
                        state.fixelSettings.appLaunchAnimation == AppLaunchAnimation.ICON_MORPH &&
                        speed > 0.05f
                    ) {
                        pendingReturnMorphBounds = lastLaunchedIconBounds
                    }
                    launchedExternalApp = false
                    pausedForLaunchedApp = false
                    lastLaunchedIconBounds = null
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(context) {
        val wakeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                when (action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        viewModel.onSystemScreenOff()
                    }
                    Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                        pausedWhileAutoSleep = false
                        cancelAllActiveDrags()
                        activeScreenLens = null
                        viewModel.cancelAutoSleepDimOverlay()
                        viewModel.returnToMainHomeScreen()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        runCatching {
            ContextCompat.registerReceiver(
                context,
                wakeReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        }
        onDispose {
            runCatching { context.unregisterReceiver(wakeReceiver) }
        }
    }

    fun triggerScreenLens(mode: TwoFingerSwipeAction) {
        if (mode == TwoFingerSwipeAction.NONE || activeScreenLens != null) return
        coroutineScope.launch {
            val captured = captureActivityWindowBitmap(context as? Activity)
            activeScreenLens = mode to captured
        }
    }

    val bindWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onWidgetBindResult(granted = result.resultCode == Activity.RESULT_OK)
    }

    val googlePhotoConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onGooglePhotoConsentResult(granted = result.resultCode == Activity.RESULT_OK)
    }

    val deviceAdminPromptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        viewModel.refreshSystemStatusOnResume()
        if (FixelPermissionsHelper.isDeviceAdminEnabled(context)) {
            viewModel.showToast("Device Administrator enabled for double-tap screen off")
        }
    }

    LaunchedEffect(state.pendingWidgetBindIntent) {
        val intent = state.pendingWidgetBindIntent
        if (intent != null) {
            viewModel.consumePendingBindIntent()
            runCatching {
                bindWidgetLauncher.launch(intent)
            }.onFailure {
                viewModel.onWidgetBindResult(granted = false)
            }
        }
    }

    LaunchedEffect(state.pendingGooglePhotoConsentIntent) {
        val intent = state.pendingGooglePhotoConsentIntent
        if (intent != null) {
            viewModel.consumePendingGooglePhotoConsentIntent()
            runCatching {
                googlePhotoConsentLauncher.launch(intent)
            }.onFailure {
                viewModel.onGooglePhotoConsentResult(granted = false)
            }
        }
    }

    LaunchedEffect(state.pendingWidgetConfigureId) {
        val appWidgetId = state.pendingWidgetConfigureId
        val activity = context as? Activity
        if (appWidgetId != null && activity != null) {
            viewModel.consumePendingConfigureId()
            val launched = viewModel.widgetHostManager.launchConfigureActivity(activity, appWidgetId)
            if (!launched) {
                viewModel.onWidgetConfigureLaunchFailed()
            }
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    PixelLauncherTheme(
        fixelSettings = state.fixelSettings,
        paletteSeed = state.activeWallpaper.seed,
        customWallpaperUri = state.settings.customWallpaperUri ?: state.settings.lastRotatedWallpaperUri,
        wallpaperDrawableRes = state.activeWallpaper.drawableRes
    ) {
        var editingBuiltInWidgetType by remember { mutableStateOf<WidgetType?>(null) }
        var editingIconApp by remember { mutableStateOf<AppInfo?>(null) }

        LaunchedEffect(state.returnToMainHomeSignal) {
            if (state.returnToMainHomeSignal > 0L) {
                editingBuiltInWidgetType = null
                editingIconApp = null
                activeScreenLens = null
            }
        }

        val hasDismissibleUiState = editingIconApp != null ||
            editingBuiltInWidgetType != null ||
            activeScreenLens != null ||
            activeDrawerDragApp != null ||
            activeFolderDragId != null ||
            movingItemId != null ||
            state.showScreenOffPermissionPrompt ||
            state.widgetActionMenuId != null ||
            state.selectedExternalWidgetOverlayId != null ||
            state.contextMenuTarget != null ||
            state.showHomeActionMenu ||
            state.activeModal != ActiveModalSheet.NONE ||
            state.openFolderId != null ||
            state.isDrawerOpen

        BackHandler(enabled = true) {
            if (state.isAutoSleepOverlayActive) {
                return@BackHandler
            } else if (editingIconApp != null) {
                editingIconApp = null
            } else if (editingBuiltInWidgetType != null) {
                editingBuiltInWidgetType = null
            } else if (activeScreenLens != null) {
                activeScreenLens = null
            } else if (activeDrawerDragApp != null || activeFolderDragId != null || movingItemId != null) {
                cancelAllActiveDrags()
            } else if (hasDismissibleUiState) {
                viewModel.handleBackPressed()
            }
            // Bare Home screen with no open overlays: absorb back cleanly so no activity exit/relaunch animation plays.
        }

        val animSpeed = normalizeAnimationSpeed(state.fixelSettings.animationScale)
        val isDrawerBackdropVisible = state.isDrawerOpen && activeDrawerDragApp == null && activeFolderDragId == null
        val drawerBackdropDim by animateFloatAsState(
            targetValue = if (isDrawerBackdropVisible) 0.28f else 0f,
            animationSpec = if (animSpeed <= 0.05f) snap() else tween(scaledDurationMillis(95, animSpeed)),
            label = "drawerBackdropDim"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { rootSizePx = it }
                .observeGlobalLongPressVibrate(state.fixelSettings.hapticFeedback)
        ) {
            PixelHomeScreen(
                state = state,
                appIconCache = viewModel.appIconCache,
                widgetHostManager = viewModel.widgetHostManager,
                movingItemId = movingItemId,
                drawerDragStartRequest = drawerDragStartRequest,
                drawerDragMoveUpdate = drawerDragMoveUpdate,
                drawerDragEndRequest = drawerDragEndRequest,
                dragCancelSignal = dragCancelSignal,
                onCancelMovingItem = { movingItemId = null },
                onMoveItemToCell = { itemId, page, cell, cellOverrides ->
                    viewModel.moveHomeItemToCell(itemId, page, cell, cellOverrides)
                    movingItemId = null
                },
                onAddDrawerAppAtHomeCell = viewModel::addAppAtHomeCell,
                onPinDrawerAppToDockAt = viewModel::pinAppToDockAt,
                onMoveFolderAppToHomeCell = viewModel::moveAppFromFolderToHomeCell,
                onMoveFolderAppToDockAt = viewModel::moveAppFromFolderToDockAt,
                onRemoveFolderApp = { folderId, app ->
                    val title = activeFolderDragTitle ?: "Folder"
                    val removed = viewModel.removeAppFromFolder(folderId, app.componentKey)
                    if (removed) {
                        viewModel.showToast("Removed ${app.label} from $title")
                    }
                },
                onMoveDockAppToHome = viewModel::moveDockAppToCell,
                onReorderDockApp = viewModel::reorderDockApp,
                onMoveHomeAppToDock = viewModel::moveHomeAppToDock,
                onRemoveDockApp = viewModel::removeDockAppAt,
                onDrawerDragFinished = {
                    val wasFolderDrag = activeFolderDragId != null
                    suppressDrawerFlashUntilClosed = !wasFolderDrag
                    activeDrawerDragApp = null
                    activeFolderDragId = null
                    activeFolderDragTitle = null
                    drawerDragStartRequest = null
                    drawerDragMoveUpdate = null
                    drawerDragEndRequest = null
                    if (!wasFolderDrag) {
                        viewModel.closeDrawer()
                    }
                },
                onDrawerDragCancelled = {
                    suppressDrawerFlashUntilClosed = false
                    activeDrawerDragApp = null
                    activeFolderDragId = null
                    activeFolderDragTitle = null
                    drawerDragStartRequest = null
                    drawerDragMoveUpdate = null
                    drawerDragEndRequest = null
                },
                onToggleExternalWidgetOverlay = viewModel::toggleExternalWidgetOverlay,
                onToggleWidgetOverlay = viewModel::toggleWidgetOverlay,
                onResizeWidget = viewModel::resizeHomeWidget,
                onAppClick = { app -> launchAppWithMorph(app, null) },
                onAppClickWithBounds = ::launchAppWithMorph,
                onAppLongClick = { target -> viewModel.openContextMenu(target) },
                onFolderClick = { folder, anchorBounds ->
                    viewModel.openFolder(folder.id, anchorBounds)
                },
                onFolderLongClick = { folder ->
                    if (state.settings.lockHomeLayout || state.fixelSettings.lockHomeScreen) {
                        viewModel.showToast("Home layout is locked in Fixel Settings")
                    } else {
                        movingItemId = folder.id
                        viewModel.showToast("Tap a cell on Home to move ${folder.title}")
                    }
                },
                onRemoveWidget = { widgetId -> viewModel.removeHomeItem(widgetId) },
                onMoveWidget = { widgetId ->
                    if (state.settings.lockHomeLayout || state.fixelSettings.lockHomeScreen) {
                        viewModel.showToast("Home layout is locked in Fixel Settings")
                    } else {
                        movingItemId = widgetId
                        viewModel.showToast("Tap an empty cell on Home to move widget")
                    }
                },
                onReconfigureWidget = { item -> viewModel.reconfigureExistingExternalWidget(item) },
                onOpenClockOptions = { widgetId -> viewModel.openClockOptions(widgetId) },
                onRefreshWeather = { viewModel.refreshWeather() },
                onToggleClockTimer = viewModel::toggleClockTimer,
                onResetClockTimer = viewModel::resetClockTimer,
                onSearchWeatherCities = viewModel::searchWeatherCities,
                onClearCitySearchResults = viewModel::clearCitySearchResults,
                onSelectCustomWeatherLocation = viewModel::selectCustomWeatherLocation,
                onUseAutomaticWeatherLocation = viewModel::useAutomaticWeatherLocation,
                onOpenCalendarApp = { viewModel.openCalendarApp() },
                onAddCalendarEvent = viewModel::addCalendarEvent,
                onRemoveCalendarEvent = viewModel::removeCalendarEvent,
                onToggleGoogleCalendarSync = viewModel::setGoogleCalendarSyncEnabled,
                onRefreshGoogleCalendar = { viewModel.refreshSyncedCalendarEvents(showFeedback = true) },
                onWallpaperChangerClick = { viewModel.changeWallpaperNow(openSettingsIfUnconfigured = true) },
                onBuiltInWidgetTap = viewModel::handleBuiltInWidgetTap,
                onDismissExternalWidgetOverlay = viewModel::dismissExternalWidgetOverlay,
                onDismissWidgetActionMenu = viewModel::dismissWidgetActionMenu,
                onEditQuickNote = { viewModel.openModal(ActiveModalSheet.NOTE_EDITOR) },
                onWifiClick = { viewModel.openSystemWifiSettings() },
                onBluetoothClick = { viewModel.openSystemBluetoothSettings() },
                onDisplayClick = { viewModel.openSystemDisplaySettings() },
                onSoundClick = { viewModel.openSystemSoundSettings() },
                onEmptyHomeLongPress = { viewModel.setShowHomeActionMenu(true) },
                onOpenDrawer = { focusSearch -> viewModel.openDrawer(focusSearch) },
                onSwipeDown = { viewModel.handleSwipeDownOnHome() },
                onDoubleTapHome = { viewModel.handleDoubleTapOnHome() },
                onVoiceSearch = { viewModel.openVoiceSearch() },
                onLensSearch = { triggerScreenLens(TwoFingerSwipeAction.GOOGLE_LENS) },
                onCircleToSearch = { triggerScreenLens(TwoFingerSwipeAction.CIRCLE_TO_SEARCH) },
                onTranslateScreen = { triggerScreenLens(TwoFingerSwipeAction.TRANSLATE) },
                onOpenLawnchairSettings = { viewModel.openModal(ActiveModalSheet.LAWNCHAIR_SETTINGS) },
                createAccountPickerIntent = viewModel::createGoogleAccountChooserIntent,
                onGoogleAccountPicked = viewModel::onGoogleAccountPicked,
                onDisconnectGoogleAccount = viewModel::disconnectGoogleAccount,
                onUpdateGoogleAccountPhoto = viewModel::updateGoogleAccountPhoto,
                onSyncGoogleAccountPhoto = { viewModel.syncGoogleAccountPhoto(fromUserAction = true) },
                onEnsureFeedLoaded = viewModel::ensureFeedLoaded,
                onRefreshFeed = { viewModel.refreshGoogleFeed(force = true) },
                onToggleTopic = viewModel::toggleFeedTopic,
                onAddCustomTopic = viewModel::addCustomFeedTopic,
                onToggleCustomTopic = viewModel::toggleCustomFeedTopic,
                onRemoveCustomTopic = viewModel::removeCustomFeedTopic,
                onToggleSaveArticle = viewModel::toggleArticleSaved,
                onOpenArticle = viewModel::openArticleUrl,
                onShowMessage = viewModel::showToast,
                onCurrentHomePageChanged = viewModel::updateCurrentHomePage
            )

            if (drawerBackdropDim > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = drawerBackdropDim))
                )
            }

            // Fast, GPU-friendly Sheet Rise bottom-anchored App Drawer reveal
            val drawerEnterDuration = scaledDurationMillis(45, animSpeed)
            val drawerExitDuration = if (suppressDrawerFlashUntilClosed) 0 else scaledDurationMillis(110, animSpeed)
            AnimatedVisibility(
                visible = state.isDrawerOpen || activeDrawerDragApp != null,
                enter = fadeIn(animationSpec = tween(drawerEnterDuration)),
                exit = fadeOut(
                    animationSpec = tween(
                        durationMillis = drawerExitDuration,
                        easing = FastOutLinearInEasing
                    )
                )
            ) {
                DisposableEffect(Unit) {
                    onDispose {
                        suppressDrawerFlashUntilClosed = false
                    }
                }
                val drawerStretch by transition.animateFloat(
                    transitionSpec = {
                        if (targetState == EnterExitState.Visible) {
                            if (animSpeed <= 0.05f) {
                                tween(0)
                            } else {
                                spring(
                                    dampingRatio = 0.90f,
                                    stiffness = scaledStiffness(1950f, animSpeed)
                                )
                            }
                        } else {
                            tween(
                                durationMillis = drawerExitDuration,
                                easing = FastOutLinearInEasing
                            )
                        }
                    },
                    label = "pixelDrawerStretch"
                ) { enterExit ->
                    if (enterExit == EnterExitState.Visible) 1f else 0f
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 1.0f)
                            translationY = (1f - drawerStretch.coerceAtMost(1.01f)) * size.height * 0.08f
                            scaleY = (0.93f + 0.07f * drawerStretch).coerceIn(0.90f, 1.015f)
                            scaleX = (0.985f + 0.015f * drawerStretch.coerceAtMost(1.01f)).coerceIn(0.96f, 1.01f)
                            alpha = if (activeDrawerDragApp != null || suppressDrawerFlashUntilClosed) {
                                0f
                            } else {
                                (drawerStretch * 3.0f).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    AppDrawerSheet(
                        state = state,
                        appIconCache = viewModel.appIconCache,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onWebSearch = viewModel::openWebSearch,
                        onAppClick = { app -> launchAppWithMorph(app, null) },
                        onAppClickWithBounds = ::launchAppWithMorph,
                        onAppLongClick = { app ->
                            viewModel.openContextMenu(ContextMenuTarget(app = app))
                        },
                        onStartDragToHome = { app, winPos ->
                            dismissSoftwareKeyboard()
                            suppressDrawerFlashUntilClosed = true
                            drawerDragSeq += 1L
                            drawerDragMoveUpdate = null
                            drawerDragEndRequest = null
                            activeDrawerDragApp = app
                            drawerDragStartRequest = DrawerDragStartRequest(
                                requestId = drawerDragSeq,
                                app = app,
                                startWindowPos = winPos
                            )
                        },
                        onDragToHomeMove = { winPos ->
                            drawerDragMoveUpdate = DrawerDragMoveUpdate(
                                requestId = drawerDragSeq,
                                windowPos = winPos
                            )
                        },
                        onDragToHomeEnd = { commit, winPos ->
                            drawerDragEndRequest = DrawerDragEndRequest(
                                requestId = drawerDragSeq,
                                commit = commit,
                                windowPos = winPos
                            )
                        },
                        onDragToHomeCancel = {
                            cancelAllActiveDrags()
                        },
                        dragCancelSignal = dragCancelSignal,
                        onDismiss = viewModel::closeDrawer
                    )
                }
            }

            // Expanded Folder Overlay with snappy subtle bounce scale transition
            val openFolder = state.openFolderId?.let { id ->
                state.homeItems.filterIsInstance<HomeFolderItem>().find { it.id == id }
            }
            var cachedFolder by remember { mutableStateOf<HomeFolderItem?>(null) }
            var cachedAnchorBounds by remember { mutableStateOf<FolderAnchorBounds?>(null) }
            if (openFolder != null) {
                cachedFolder = openFolder
                cachedAnchorBounds = state.openFolderAnchorBounds
            }

            val folderExitDuration = if (activeFolderDragId != null) 0 else scaledDurationMillis(115, animSpeed)
            AnimatedVisibility(
                visible = openFolder != null || activeFolderDragId != null,
                enter = fadeIn(animationSpec = tween(scaledDurationMillis(90, animSpeed))),
                exit = fadeOut(animationSpec = tween(folderExitDuration, easing = FastOutLinearInEasing))
            ) {
                val activeFolder = openFolder ?: cachedFolder
                val activeAnchorBounds = if (openFolder != null) {
                    state.openFolderAnchorBounds
                } else {
                    cachedAnchorBounds
                }
                if (activeFolder != null) {
                    DisposableEffect(activeFolder.id) {
                        onDispose {
                            if (state.openFolderId == null && activeFolderDragId == null) {
                                cachedFolder = null
                                cachedAnchorBounds = null
                            }
                        }
                    }
                    val bounceProgress by transition.animateFloat(
                        transitionSpec = {
                            if (targetState == EnterExitState.Visible) {
                                if (animSpeed <= 0.05f) {
                                    tween(0)
                                } else {
                                    spring(
                                        dampingRatio = 0.84f,
                                        stiffness = scaledStiffness(1150f, animSpeed)
                                    )
                                }
                            } else {
                                tween(durationMillis = folderExitDuration, easing = FastOutLinearInEasing)
                            }
                        },
                        label = "folderBounce"
                    ) { enterExit ->
                        if (enterExit == EnterExitState.Visible) 1f else 0f
                    }
                    val folderApps = activeFolder.appComponentKeys.mapNotNull { state.appMap[it] }
                    val folderBottomReserve = (
                        (if (state.fixelSettings.dockEnabled) {
                            if (state.fixelSettings.showDockLabels) 118 else 96
                        } else {
                            18
                        }) + if (state.fixelSettings.searchBarPosition == com.example.model.SearchBarPosition.BOTTOM_DOCK) 64 else 14
                    ).dp
                    ExpandedFolderOverlay(
                        folder = activeFolder,
                        apps = folderApps,
                        appIconCache = viewModel.appIconCache,
                        visualStyle = state.fixelSettings.toHomeIconVisualStyle(
                            twoLineLabels = state.settings.twoLineLabels
                        ),
                        fixelSettings = state.fixelSettings,
                        anchorBounds = activeAnchorBounds,
                        bottomReserveDp = folderBottomReserve,
                        bounceProgress = bounceProgress,
                        onDismiss = { viewModel.openFolder(null) },
                        onRenameFolder = { title -> viewModel.renameFolder(activeFolder.id, title) },
                        onAppClick = { app -> launchAppWithMorph(app, null) },
                        onAppClickWithBounds = ::launchAppWithMorph,
                        onAppLongClick = { app ->
                            viewModel.openContextMenu(
                                ContextMenuTarget(app = app, folderId = activeFolder.id)
                            )
                        },
                        onReorderApp = { componentKey, targetIndex ->
                            viewModel.reorderFolderApps(activeFolder.id, componentKey, targetIndex)
                        },
                        onRemoveAppFromFolder = { app ->
                            val removed = viewModel.removeAppFromFolder(activeFolder.id, app.componentKey)
                            if (removed) {
                                viewModel.showToast("Removed ${app.label} from ${activeFolder.title.ifBlank { "folder" }}")
                            }
                        },
                        isHandedOffToHomeExternal = activeFolderDragId == activeFolder.id,
                        onStartDragToHome = { app, winPos ->
                            cachedFolder = activeFolder
                            cachedAnchorBounds = activeAnchorBounds
                            activeFolderDragId = activeFolder.id
                            activeFolderDragTitle = activeFolder.title
                            drawerDragSeq += 1L
                            drawerDragMoveUpdate = null
                            drawerDragEndRequest = null
                            drawerDragStartRequest = DrawerDragStartRequest(
                                requestId = drawerDragSeq,
                                app = app,
                                startWindowPos = winPos,
                                sourceFolderId = activeFolder.id
                            )
                            viewModel.openFolder(null)
                        },
                        onDragToHomeMove = { winPos ->
                            drawerDragMoveUpdate = DrawerDragMoveUpdate(
                                requestId = drawerDragSeq,
                                windowPos = winPos
                            )
                        },
                        onDragToHomeEnd = { commit, winPos ->
                            drawerDragEndRequest = DrawerDragEndRequest(
                                requestId = drawerDragSeq,
                                commit = commit,
                                windowPos = winPos
                            )
                        },
                        onDragToHomeCancel = {
                            cancelAllActiveDrags()
                        }
                    )
                }
            }

            // Home Empty Space Long-Press Menu (Wallpapers / Widgets / Fixel Settings)
            if (state.showHomeActionMenu) {
                HomeEmptyLongPressMenu(
                    onDismiss = { viewModel.setShowHomeActionMenu(false) },
                    onWallpapers = { viewModel.openModal(ActiveModalSheet.WALLPAPERS) },
                    onWidgets = { viewModel.openModal(ActiveModalSheet.WIDGETS_PICKER) },
                    onLawnchairSettings = { viewModel.openModal(ActiveModalSheet.LAWNCHAIR_SETTINGS) }
                )
            }

            // Launch Fixel Settings in its own independent Activity task so it minimizes and resumes like a normal app
            LaunchedEffect(state.activeModal) {
                val explicitRoute = when (state.activeModal) {
                    ActiveModalSheet.LAWNCHAIR_SETTINGS -> null
                    ActiveModalSheet.ICON_SETTINGS -> FixelRoute.ICON_SETTINGS
                    ActiveModalSheet.PERMISSIONS -> FixelRoute.PERMISSIONS
                    ActiveModalSheet.HIDDEN_APPS -> FixelRoute.APP_DRAWER
                    else -> return@LaunchedEffect
                }
                FixelSettingsSession.bind(viewModel)
                context.startActivity(FixelSettingsActivity.createIntent(context, explicitRoute))
                viewModel.closeModal()
            }

            // Modals: Wallpapers / Widgets Picker
            val modalExitDuration = scaledDurationMillis(130, animSpeed)
            AnimatedVisibility(
                visible = state.activeModal == ActiveModalSheet.WALLPAPERS ||
                    state.activeModal == ActiveModalSheet.WIDGETS_PICKER,
                enter = slideInVertically(
                    initialOffsetY = { it / 4 },
                    animationSpec = if (animSpeed <= 0.05f) {
                        tween(0)
                    } else {
                        spring(
                            dampingRatio = 0.86f,
                            stiffness = scaledStiffness(1080f, animSpeed)
                        )
                    }
                ) + fadeIn(tween(scaledDurationMillis(110, animSpeed))),
                exit = slideOutVertically(
                    targetOffsetY = { it / 4 },
                    animationSpec = tween(modalExitDuration, easing = FastOutLinearInEasing)
                ) + fadeOut(tween(scaledDurationMillis(105, animSpeed)))
            ) {
                when (state.activeModal) {
                    ActiveModalSheet.WALLPAPERS -> {
                        WallpaperAndStyleSheet(
                            state = state,
                            appIconCache = viewModel.appIconCache,
                            onBack = viewModel::closeModal,
                            onSelectWallpaperPreset = viewModel::selectWallpaperPreset,
                            onSelectCustomWallpaper = viewModel::selectCustomWallpaperUri,
                            onImportWallpaperFolder = viewModel::importWallpaperFolder,
                            onClearWallpaperFolder = viewModel::clearWallpaperFolder,
                            onRefreshWallpaperFolder = viewModel::refreshWallpaperFolder,
                            onChangeWallpaperNow = { viewModel.changeWallpaperNow(openSettingsIfUnconfigured = false) },
                            onToggleWallpaperAutoRotate = viewModel::setWallpaperAutoRotate,
                            onSelectWallpaperRotationInterval = viewModel::setWallpaperRotationIntervalHours,
                            onToggleWallpaperDarken = { enabled ->
                                viewModel.updateFixelSettings { it.copy(wallpaperDarkenEnabled = enabled) }
                            },
                            onChangeWallpaperDarkTransparency = { transparency ->
                                viewModel.updateFixelSettings {
                                    it.copy(
                                        wallpaperDarkenEnabled = true,
                                        wallpaperDarkTransparency = transparency.coerceIn(0f, 0.90f)
                                    )
                                }
                            },
                            onUpdateClockOptions = viewModel::updateClockOptions,
                            onSelectClockPreset = viewModel::selectClockPreset,
                            onSelectClockFont = { font ->
                                viewModel.updateFixelSettings { it.copy(clockFontFamily = font) }
                            },
                            onChangeClockSizeScale = { scale ->
                                viewModel.updateFixelSettings {
                                    it.copy(clockSizeScale = scale.coerceIn(0.70f, 2.00f))
                                }
                            },
                            onChangeClockSubheaderSizeScale = { scale ->
                                viewModel.updateFixelSettings {
                                    it.copy(clockSubheaderSizeScale = scale.coerceIn(0.70f, 2.00f))
                                }
                            },
                            onSelectClockHeaderColor = { accent ->
                                viewModel.updateFixelSettings { it.copy(clockHeaderColor = accent) }
                            },
                            onSelectClockSubheaderColor = { accent ->
                                viewModel.updateFixelSettings { it.copy(clockSubheaderColor = accent) }
                            },
                            onToggleClock24Hour = { enabled ->
                                viewModel.updateFixelSettings { it.copy(clockUse24Hour = enabled) }
                            },
                            onToggleClockShowTime = { enabled ->
                                viewModel.updateFixelSettings { it.copy(clockShowClock = enabled) }
                            },
                            onToggleClockStatusDot = { enabled ->
                                viewModel.updateFixelSettings { it.copy(clockShowStatusDot = enabled) }
                            },
                            onToggleClockSlimBar = { enabled ->
                                viewModel.updateFixelSettings { it.copy(clockShowSlimBar = enabled) }
                            },
                            onToggleClockTimer = { enabled ->
                                viewModel.updateFixelSettings { it.copy(clockShowTimer = enabled) }
                            },
                            onSelectClockTimerDuration = viewModel::setClockTimerDuration,
                            onToggleClockTimerRunning = viewModel::toggleClockTimer,
                            onResetClockTimer = viewModel::resetClockTimer,
                            onStopClockTimerAlarm = { viewModel.stopClockTimerAlarm(resetToFull = true) },
                            onPreviewClockTimerAlarm = viewModel::previewClockTimerAlarm,
                            onMoveHomeClockWidget = {
                                val clockWidget = state.homeItems
                                    .filterIsInstance<HomeWidgetItem>()
                                    .firstOrNull { it.widgetType == WidgetType.DIGITAL_CLOCK }
                                if (state.settings.lockHomeLayout || state.fixelSettings.lockHomeScreen) {
                                    viewModel.showToast("Home layout is locked in Fixel Settings")
                                } else if (clockWidget != null) {
                                    viewModel.closeModal()
                                    movingItemId = clockWidget.id
                                    viewModel.showToast("Tap an empty cell on Home to move clock widget")
                                } else {
                                    viewModel.addWidgetToHome(WidgetType.DIGITAL_CLOCK)
                                    viewModel.closeModal()
                                }
                            }
                        )
                    }
                    ActiveModalSheet.LAWNCHAIR_SETTINGS,
                    ActiveModalSheet.ICON_SETTINGS,
                    ActiveModalSheet.PERMISSIONS,
                    ActiveModalSheet.HIDDEN_APPS -> Unit
                    ActiveModalSheet.WIDGETS_PICKER -> {
                        WidgetsPickerSheet(
                            state = state,
                            widgetGroups = state.installedWidgetGroups,
                            appIconCache = viewModel.appIconCache,
                            widgetHostManager = viewModel.widgetHostManager,
                            isReplacingWidget = state.replacingWidgetId != null,
                            onSelectClockPreset = viewModel::selectClockPreset,
                            onAddBuiltInWidget = { widget -> viewModel.addWidgetToHome(widget) },
                            onAddExternalWidget = { info -> viewModel.requestAddExternalWidget(info) },
                            onBack = viewModel::closeModal
                        )
                    }
                    else -> Unit
                }
            }

            if (state.activeModal == ActiveModalSheet.NOTE_EDITOR) {
                QuickNoteEditorDialog(
                    initialText = state.settings.quickNoteText,
                    onDismiss = viewModel::closeModal,
                    onSave = viewModel::updateQuickNote
                )
            }

            if (state.activeModal == ActiveModalSheet.CLOCK_OPTIONS) {
                val targetClockItem = state.editingClockWidgetId?.let { id ->
                    state.homeItems.filterIsInstance<HomeWidgetItem>().firstOrNull { it.id == id }
                } ?: state.homeItems
                    .filterIsInstance<HomeWidgetItem>()
                    .firstOrNull { it.widgetType == WidgetType.DIGITAL_CLOCK }
                val targetClockId = targetClockItem?.id
                val targetClockType = targetClockItem?.widgetType ?: WidgetType.DIGITAL_CLOCK
                val clockStyle = state.fixelSettings.styleForWidget(targetClockType)
                ClockWidgetOptionsDialog(
                    widgetTitle = targetClockType.displayName,
                    widgetType = targetClockType,
                    clockPreset = SemifinalistClockPreset.fromRaw(state.fixelSettings.clockPreset),
                    use24Hour = state.fixelSettings.clockUse24Hour,
                    showClock = state.fixelSettings.clockShowClock,
                    showWeather = state.settings.clockShowWeather,
                    showDate = state.settings.clockShowDate,
                    showSeconds = state.settings.clockShowSeconds,
                    showStatusDot = state.fixelSettings.clockShowStatusDot,
                    showSlimBar = state.fixelSettings.clockShowSlimBar,
                    showTimer = state.fixelSettings.clockShowTimer,
                    timerDurationSec = state.fixelSettings.clockTimerDurationSec,
                    timerEndEpochMs = state.fixelSettings.clockTimerEndEpochMs,
                    timerPausedRemainingSec = state.fixelSettings.clockTimerPausedRemainingSec,
                    isTimerRinging = state.isTimerRinging,
                    fontFamilyName = state.fixelSettings.clockFontFamily,
                    clockSizeScale = state.fixelSettings.clockSizeScale,
                    clockSubheaderSizeScale = state.fixelSettings.clockSubheaderSizeScale,
                    temperatureUnit = state.fixelSettings.temperatureUnit,
                    backgroundOpacity = clockStyle.backgroundOpacity,
                    accentColor = clockStyle.accentColor,
                    clockHeaderColor = state.fixelSettings.clockHeaderColor,
                    clockSubheaderColor = state.fixelSettings.clockSubheaderColor,
                    tapAppComponentKey = clockStyle.tapAppComponentKey,
                    installedApps = state.installedApps,
                    appIconCache = viewModel.appIconCache,
                    canMoveClockWidget = targetClockId != null,
                    onMoveClockWidget = {
                        viewModel.closeModal()
                        if (state.settings.lockHomeLayout || state.fixelSettings.lockHomeScreen) {
                            viewModel.showToast("Home layout is locked in Fixel Settings")
                        } else if (targetClockId != null) {
                            movingItemId = targetClockId
                            viewModel.showToast("Tap an empty cell on Home to move clock widget")
                        }
                    },
                    onSelectPreset = viewModel::selectClockPreset,
                    onToggleUse24Hour = { enabled ->
                        viewModel.updateFixelSettings { it.copy(clockUse24Hour = enabled) }
                    },
                    onToggleShowClock = { enabled ->
                        viewModel.updateFixelSettings { it.copy(clockShowClock = enabled) }
                    },
                    onToggleWeather = { viewModel.updateClockOptions(showWeather = it) },
                    onToggleDate = { viewModel.updateClockOptions(showDate = it) },
                    onToggleSeconds = { viewModel.updateClockOptions(showSeconds = it) },
                    onToggleStatusDot = { enabled ->
                        viewModel.updateFixelSettings { it.copy(clockShowStatusDot = enabled) }
                    },
                    onToggleSlimBar = { enabled ->
                        viewModel.updateFixelSettings { it.copy(clockShowSlimBar = enabled) }
                    },
                    onToggleShowTimer = { enabled ->
                        viewModel.updateFixelSettings { it.copy(clockShowTimer = enabled) }
                    },
                    onSelectTimerDurationSec = viewModel::setClockTimerDuration,
                    onToggleTimerRunning = viewModel::toggleClockTimer,
                    onResetTimer = viewModel::resetClockTimer,
                    onStopTimerAlarm = { viewModel.stopClockTimerAlarm(resetToFull = true) },
                    onPreviewTimerAlarm = viewModel::previewClockTimerAlarm,
                    onSelectFontFamily = { font ->
                        viewModel.updateFixelSettings { it.copy(clockFontFamily = font) }
                    },
                    onChangeClockSizeScale = { scale ->
                        viewModel.updateFixelSettings {
                            it.copy(clockSizeScale = scale.coerceIn(0.70f, 2.00f))
                        }
                    },
                    onChangeClockSubheaderSizeScale = { scale ->
                        viewModel.updateFixelSettings {
                            it.copy(clockSubheaderSizeScale = scale.coerceIn(0.70f, 2.00f))
                        }
                    },
                    onSelectTemperatureUnit = { unit ->
                        viewModel.updateFixelSettings { it.copy(temperatureUnit = unit) }
                    },
                    onChangeBackgroundOpacity = { opacity ->
                        viewModel.updateFixelSettings {
                            it.withWidgetStyle(targetClockType) { style ->
                                style.copy(backgroundOpacity = opacity.coerceIn(0f, 1f))
                            }
                        }
                    },
                    onSelectAccentColor = { accent ->
                        viewModel.updateFixelSettings {
                            it.withWidgetStyle(targetClockType) { style ->
                                style.copy(accentColor = accent)
                            }
                        }
                    },
                    onSelectHeaderColor = { accent ->
                        viewModel.updateFixelSettings { it.copy(clockHeaderColor = accent) }
                    },
                    onSelectSubheaderColor = { accent ->
                        viewModel.updateFixelSettings { it.copy(clockSubheaderColor = accent) }
                    },
                    onSelectTapApp = { key ->
                        viewModel.updateFixelSettings {
                            it.withWidgetStyle(targetClockType) { style ->
                                style.copy(tapAppComponentKey = key)
                            }
                        }
                    },
                    onDismiss = viewModel::closeModal
                )
            }

            val styleDialogType = editingBuiltInWidgetType
            if (styleDialogType != null) {
                val widgetStyle = state.fixelSettings.styleForWidget(styleDialogType)
                if (styleDialogType == WidgetType.CALENDAR) {
                    CalendarWidgetOptionsDialog(
                        datesOnly = state.fixelSettings.calendarDatesOnly,
                        isGoogleCalendarSynced = state.settings.googleCalendarSyncEnabled,
                        backgroundOpacity = widgetStyle.backgroundOpacity,
                        accentColor = widgetStyle.accentColor,
                        tapAppComponentKey = widgetStyle.tapAppComponentKey,
                        installedApps = state.installedApps,
                        appIconCache = viewModel.appIconCache,
                        onToggleDatesOnly = { datesOnly ->
                            viewModel.updateFixelSettings { it.copy(calendarDatesOnly = datesOnly) }
                        },
                        onToggleGoogleCalendarSync = viewModel::setGoogleCalendarSyncEnabled,
                        onChangeBackgroundOpacity = { opacity ->
                            viewModel.updateFixelSettings {
                                it.withWidgetStyle(WidgetType.CALENDAR) { style ->
                                    style.copy(backgroundOpacity = opacity.coerceIn(0f, 1f))
                                }
                            }
                        },
                        onSelectAccentColor = { accent ->
                            viewModel.updateFixelSettings {
                                it.withWidgetStyle(WidgetType.CALENDAR) { style ->
                                    style.copy(accentColor = accent)
                                }
                            }
                        },
                        onSelectTapApp = { key ->
                            viewModel.updateFixelSettings {
                                it.withWidgetStyle(WidgetType.CALENDAR) { style ->
                                    style.copy(tapAppComponentKey = key)
                                }
                            }
                        },
                        onDismiss = { editingBuiltInWidgetType = null }
                    )
                } else {
                    BuiltInWidgetStyleDialog(
                        widgetTitle = styleDialogType.displayName,
                        widgetType = styleDialogType,
                        backgroundOpacity = widgetStyle.backgroundOpacity,
                        accentColor = widgetStyle.accentColor,
                        temperatureUnit = if (styleDialogType == WidgetType.WEATHER) {
                            state.fixelSettings.temperatureUnit
                        } else {
                            null
                        },
                        tapAppComponentKey = widgetStyle.tapAppComponentKey,
                        installedApps = state.installedApps,
                        appIconCache = viewModel.appIconCache,
                        onSelectTemperatureUnit = if (styleDialogType == WidgetType.WEATHER) {
                            { unit -> viewModel.updateFixelSettings { it.copy(temperatureUnit = unit) } }
                        } else {
                            null
                        },
                        onChangeBackgroundOpacity = { opacity ->
                            viewModel.updateFixelSettings {
                                it.withWidgetStyle(styleDialogType) { style ->
                                    style.copy(backgroundOpacity = opacity.coerceIn(0f, 1f))
                                }
                            }
                        },
                        onSelectAccentColor = { accent ->
                            viewModel.updateFixelSettings {
                                it.withWidgetStyle(styleDialogType) { style ->
                                    style.copy(accentColor = accent)
                                }
                            }
                        },
                        onSelectTapApp = { key ->
                            viewModel.updateFixelSettings {
                                it.withWidgetStyle(styleDialogType) { style ->
                                    style.copy(tapAppComponentKey = key)
                                }
                            }
                        },
                        onDismiss = { editingBuiltInWidgetType = null }
                    )
                }
            }

            // Widget Tap-and-Hold Action Menu (Resize, Change, Customize, Remove)
            val menuWidgetId = state.widgetActionMenuId
            val menuWidget = menuWidgetId?.let { id ->
                state.homeItems.find { it.id == id }
            }
            if (menuWidget is HomeWidgetItem || menuWidget is HomeExternalWidgetItem) {
                val widgetLabel = when (menuWidget) {
                    is HomeWidgetItem -> menuWidget.widgetType.displayName
                    is HomeExternalWidgetItem -> menuWidget.label
                    else -> "Widget"
                }
                val spanCols = when (menuWidget) {
                    is HomeWidgetItem -> menuWidget.spanCols
                    is HomeExternalWidgetItem -> menuWidget.spanCols
                    else -> 1
                }
                val spanRows = when (menuWidget) {
                    is HomeWidgetItem -> menuWidget.spanRows
                    is HomeExternalWidgetItem -> menuWidget.spanRows
                    else -> 1
                }
                val isBuiltInClock = menuWidget is HomeWidgetItem &&
                    menuWidget.widgetType == WidgetType.DIGITAL_CLOCK
                val isBuiltInStylable = menuWidget is HomeWidgetItem && !isBuiltInClock &&
                    (menuWidget.widgetType != WidgetType.WALLPAPER_CHANGER || spanCols > 1 || spanRows > 1)
                val isExternalReconfigurable = if (menuWidget is HomeExternalWidgetItem) {
                    val info = viewModel.widgetHostManager.getProviderInfo(
                        menuWidget.providerPackage,
                        menuWidget.providerClass
                    )
                    info != null &&
                        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P &&
                        (info.widgetFeatures and android.appwidget.AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0 &&
                        info.configure != null
                } else {
                    false
                }
                val gridCols = state.fixelSettings.gridColumns.coerceAtLeast(1)
                val gridRows = state.fixelSettings.gridRows.coerceAtLeast(1)
                val menuWidgetRow = (menuWidget.cellIndex / gridCols).coerceIn(0, gridRows - 1)
                val alignMenuAtTop = menuWidgetRow >= (gridRows / 2)
                WidgetLongPressMenuDialog(
                    widgetLabel = widgetLabel,
                    widgetSpanLabel = "${spanCols}×${spanRows} widget",
                    canCustomize = isBuiltInClock || isBuiltInStylable || isExternalReconfigurable,
                    alignAtTop = alignMenuAtTop,
                    onResizeClick = { viewModel.startResizingWidget(menuWidget.id) },
                    onChangeWidgetClick = { viewModel.startReplacingWidget(menuWidget.id) },
                    onCustomizeClick = when {
                        menuWidget is HomeExternalWidgetItem && isExternalReconfigurable -> {
                            {
                                viewModel.dismissWidgetActionMenu()
                                viewModel.reconfigureExistingExternalWidget(menuWidget)
                            }
                        }
                        isBuiltInClock -> {
                            {
                                viewModel.dismissWidgetActionMenu()
                                viewModel.openClockOptions(menuWidget.id)
                            }
                        }
                        isBuiltInStylable -> {
                            {
                                viewModel.dismissWidgetActionMenu()
                                editingBuiltInWidgetType = menuWidget.widgetType
                            }
                        }
                        else -> null
                    },
                    onRemoveClick = {
                        viewModel.dismissWidgetActionMenu()
                        viewModel.removeHomeItem(menuWidget.id)
                    },
                    onDismiss = viewModel::dismissWidgetActionMenu
                )
            }

            // App Context Menu (Shortcuts, Pin, Remove, Move, Info, Uninstall)
            val contextTarget = state.contextMenuTarget
            if (contextTarget != null) {
                AppContextMenuModal(
                    target = contextTarget,
                    shortcuts = state.contextMenuShortcuts,
                    onDismiss = viewModel::dismissContextMenu,
                    onShortcutClick = viewModel::launchShortcut,
                    onPinToHome = { viewModel.pinAppToHome(contextTarget.app) },
                    onPinToDock = { viewModel.pinAppToDock(contextTarget.app) },
                    onAddToFolder = { viewModel.addAppToFolderOrCreate(contextTarget.app) },
                    onMoveOnHome = null,
                    onChangeIcon = {
                        val targetApp = contextTarget.app
                        viewModel.dismissContextMenu()
                        editingIconApp = targetApp
                    },
                    onRemoveFromLocation = when {
                        contextTarget.homeItemId != null -> {
                            { viewModel.removeHomeItem(contextTarget.homeItemId) }
                        }
                        contextTarget.isInDock -> {
                            { viewModel.removeFromDock(contextTarget.app.componentKey) }
                        }
                        contextTarget.folderId != null -> {
                            {
                                viewModel.removeAppFromFolder(
                                    contextTarget.folderId,
                                    contextTarget.app.componentKey
                                )
                            }
                        }
                        else -> null
                    },
                    onAppInfo = { viewModel.openAppInfo(contextTarget.app.packageName) },
                    onUninstall = { viewModel.uninstallApp(contextTarget.app.packageName) }
                )
            }

            val iconPickerApp = editingIconApp
            if (iconPickerApp != null) {
                PerAppIconPickerDialog(
                    app = iconPickerApp,
                    fixelSettings = state.fixelSettings,
                    availableIconPacks = state.availableIconPacks,
                    appIconCache = viewModel.appIconCache,
                    onRefreshIconPacks = viewModel::refreshIconPacks,
                    onSelectOverride = { overridePackOrDrawable ->
                        viewModel.setPerAppIconPackOverride(
                            packageName = iconPickerApp.packageName,
                            packId = overridePackOrDrawable
                        )
                    },
                    onDismiss = { editingIconApp = null }
                )
            }

            AnimatedVisibility(
                visible = activeScreenLens != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val lensSession = activeScreenLens
                if (lensSession != null) {
                    ScreenLensOverlay(
                        initialMode = lensSession.first,
                        screenshot = lensSession.second,
                        onSearchSelectionWithLens = { bmp, crop ->
                            viewModel.searchScreenRegionWithLens(bmp, crop)
                        },
                        onTranslateSelection = { bmp, crop, query ->
                            viewModel.translateScreenRegion(bmp, crop, query)
                        },
                        onWebSearch = { query ->
                            viewModel.openWebSearch(query)
                        },
                        onOpenSystemAssist = {
                            viewModel.launchSystemCircleToSearchOrAssist()
                        },
                        onDismiss = {
                            activeScreenLens = null
                        }
                    )
                }
            }

            val returnMorphTarget = pendingReturnMorphBounds
            if (returnMorphTarget != null && rootSizePx.width > 0 && rootSizePx.height > 0 && animSpeed > 0.05f) {
                val morphProgress = remember(returnMorphTarget) { Animatable(1f) }
                LaunchedEffect(returnMorphTarget) {
                    morphProgress.snapTo(1f)
                    morphProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(
                            durationMillis = scaledDurationMillis(230, animSpeed),
                            easing = FastOutSlowInEasing
                        )
                    )
                    pendingReturnMorphBounds = null
                }
                val windowLoc = remember(hostView, rootSizePx) {
                    IntArray(2).also { hostView.getLocationInWindow(it) }
                }
                val targetLeft = (returnMorphTarget.left - windowLoc[0]).toFloat()
                    .coerceIn(0f, rootSizePx.width.toFloat())
                val targetTop = (returnMorphTarget.top - windowLoc[1]).toFloat()
                    .coerceIn(0f, rootSizePx.height.toFloat())
                val targetW = returnMorphTarget.width().toFloat().coerceAtLeast(1f)
                val targetH = returnMorphTarget.height().toFloat().coerceAtLeast(1f)
                val p = morphProgress.value.coerceIn(0f, 1f)
                val curLeft = targetLeft * (1f - p)
                val curTop = targetTop * (1f - p)
                val curW = targetW + (rootSizePx.width.toFloat() - targetW) * p
                val curH = targetH + (rootSizePx.height.toFloat() - targetH) * p
                val cornerRadius = (24f * (1f - p)).dp

                Box(
                    modifier = Modifier
                        .offset { IntOffset(curLeft.roundToInt(), curTop.roundToInt()) }
                        .size(
                            width = with(density) { curW.toDp() },
                            height = with(density) { curH.toDp() }
                        )
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f * p))
                )
            }

            if (state.showScreenOffPermissionPrompt) {
                AlertDialog(
                    onDismissRequest = viewModel::dismissScreenOffPermissionPrompt,
                    title = {
                        Text(
                            text = "Allow permission to turn off screen",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Activate Device Administrator (recommended) or Accessibility Service permission to lock the screen on double-tap, or Modify System Settings for Auto Sleep.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    viewModel.dismissScreenOffPermissionPrompt()
                                    runCatching {
                                        deviceAdminPromptLauncher.launch(
                                            FixelPermissionsHelper.createAddDeviceAdminIntent(context)
                                        )
                                    }.onFailure {
                                        FixelPermissionsHelper.openDeviceAdminSettings(context)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("screen_off_enable_device_admin_button")
                            ) {
                                Text("Activate Device Administrator (Recommended)")
                            }
                            TextButton(
                                onClick = {
                                    viewModel.dismissScreenOffPermissionPrompt()
                                    FixelScreenLockAccessibilityService.openAccessibilitySettings(context)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("screen_off_enable_accessibility_button")
                            ) {
                                Text("Enable Accessibility Service")
                            }
                            TextButton(
                                onClick = {
                                    viewModel.dismissScreenOffPermissionPrompt()
                                    FixelPermissionsHelper.openWriteSettingsPermission(context)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("screen_off_enable_write_settings_button")
                            ) {
                                Text("Modify System Settings (Auto Sleep)")
                            }
                            TextButton(
                                onClick = {
                                    viewModel.dismissScreenOffPermissionPrompt()
                                    viewModel.openModal(ActiveModalSheet.PERMISSIONS)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("screen_off_open_permissions_hub_button")
                            ) {
                                Text("Open All Permissions")
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(
                            onClick = viewModel::dismissScreenOffPermissionPrompt,
                            modifier = Modifier.testTag("screen_off_permission_dismiss_button")
                        ) {
                            Text("Not now")
                        }
                    }
                )
            }

            AnimatedVisibility(
                visible = state.isTimerRinging,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("timer_alarm_ringing_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Timer alarm ringing",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Timer finished",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Clock countdown complete",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                            )
                        }
                        FilledTonalButton(
                            onClick = viewModel::addOneMinuteToTimer,
                            modifier = Modifier.testTag("timer_alarm_add_minute_button")
                        ) {
                            Text("+1m")
                        }
                        Button(
                            onClick = { viewModel.stopClockTimerAlarm(resetToFull = true) },
                            modifier = Modifier.testTag("timer_alarm_stop_button")
                        ) {
                            Text("Stop")
                        }
                    }
                }
            }

            if (state.fixelSettings.hyperOsGestureNavAssist && !state.isAutoSleepOverlayActive) {
                val haptic = LocalHapticFeedback.current
                val edgeSwipeThresholdPx = remember(density) { with(density) { 26.dp.toPx() } }
                val bottomSwipeThresholdPx = remember(density) { with(density) { 22.dp.toPx() } }

                fun performAssistBack() {
                    if (state.fixelSettings.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    when {
                        editingIconApp != null -> editingIconApp = null
                        editingBuiltInWidgetType != null -> editingBuiltInWidgetType = null
                        activeScreenLens != null -> activeScreenLens = null
                        activeDrawerDragApp != null || movingItemId != null -> cancelAllActiveDrags()
                        hasDismissibleUiState -> viewModel.handleBackPressed()
                        !FixelScreenLockAccessibilityService.performBack() -> {
                            viewModel.showToast("Enable Fixel Lock & Gesture Nav in Accessibility for global Back")
                        }
                    }
                }

                fun performAssistHome() {
                    if (state.fixelSettings.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    editingIconApp = null
                    editingBuiltInWidgetType = null
                    activeScreenLens = null
                    cancelAllActiveDrags()
                    if (hasDismissibleUiState) {
                        viewModel.returnToMainHomeScreen()
                    } else if (!FixelScreenLockAccessibilityService.performHome()) {
                        viewModel.returnToMainHomeScreen()
                    }
                }

                fun performAssistRecents() {
                    if (state.fixelSettings.hapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    if (!FixelScreenLockAccessibilityService.performRecents()) {
                        viewModel.showToast("Enable Fixel Lock & Gesture Nav in Accessibility for Recents")
                    }
                }

                // Left edge inward swipe -> Back
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(18.dp)
                        .fillMaxHeight(0.58f)
                        .pointerInput(edgeSwipeThresholdPx, hasDismissibleUiState) {
                            var triggered = false
                            var totalDx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    triggered = false
                                    totalDx = 0f
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    totalDx += dragAmount
                                    if (!triggered && totalDx >= edgeSwipeThresholdPx) {
                                        triggered = true
                                        change.consume()
                                        performAssistBack()
                                    }
                                }
                            )
                        }
                        .testTag("hyperos_left_back_gesture_zone")
                )

                // Right edge inward swipe -> Back
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(18.dp)
                        .fillMaxHeight(0.58f)
                        .pointerInput(edgeSwipeThresholdPx, hasDismissibleUiState) {
                            var triggered = false
                            var totalDx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    triggered = false
                                    totalDx = 0f
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    totalDx += dragAmount
                                    if (!triggered && totalDx <= -edgeSwipeThresholdPx) {
                                        triggered = true
                                        change.consume()
                                        performAssistBack()
                                    }
                                }
                            )
                        }
                        .testTag("hyperos_right_back_gesture_zone")
                )

                // Bottom pill swipe-up -> Home (quick flick) or Recents (held drag)
                if (!state.fixelSettings.showBottomNavigationPill) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .width(136.dp)
                            .height(22.dp)
                            .pointerInput(bottomSwipeThresholdPx, hasDismissibleUiState) {
                                var triggered = false
                                var totalDy = 0f
                                var dragStartMs = 0L
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        triggered = false
                                        totalDy = 0f
                                        dragStartMs = System.currentTimeMillis()
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        totalDy += dragAmount
                                        if (!triggered && totalDy <= -bottomSwipeThresholdPx) {
                                            val elapsed = System.currentTimeMillis() - dragStartMs
                                            if (elapsed >= 220L) {
                                                triggered = true
                                                change.consume()
                                                performAssistRecents()
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (!triggered && totalDy <= -bottomSwipeThresholdPx) {
                                            performAssistHome()
                                        }
                                    }
                                )
                            }
                            .testTag("hyperos_bottom_home_gesture_zone")
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f))
                        )
                    }
                }
            }

            if (state.fixelSettings.showBottomNavigationPill && !state.isAutoSleepOverlayActive) {
                val haptic = LocalHapticFeedback.current
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 6.dp)
                        .testTag("hyperos_bottom_navigation_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (state.fixelSettings.hapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                when {
                                    editingIconApp != null -> editingIconApp = null
                                    editingBuiltInWidgetType != null -> editingBuiltInWidgetType = null
                                    activeScreenLens != null -> activeScreenLens = null
                                    activeDrawerDragApp != null || movingItemId != null -> cancelAllActiveDrags()
                                    hasDismissibleUiState -> viewModel.handleBackPressed()
                                    !FixelScreenLockAccessibilityService.performBack() -> {
                                        viewModel.showToast("Enable Fixel Lock & Gesture Nav in Accessibility for global Back")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("hyperos_nav_pill_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (state.fixelSettings.hapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                editingIconApp = null
                                editingBuiltInWidgetType = null
                                activeScreenLens = null
                                cancelAllActiveDrags()
                                if (hasDismissibleUiState) {
                                    viewModel.returnToMainHomeScreen()
                                } else if (!FixelScreenLockAccessibilityService.performHome()) {
                                    viewModel.returnToMainHomeScreen()
                                }
                            },
                            modifier = Modifier.testTag("hyperos_nav_pill_home")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = "Home",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (state.fixelSettings.hapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                if (!FixelScreenLockAccessibilityService.performRecents()) {
                                    viewModel.showToast("Enable Fixel Lock & Gesture Nav in Accessibility for Recents")
                                }
                            },
                            modifier = Modifier.testTag("hyperos_nav_pill_recents")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ViewAgenda,
                                contentDescription = "Recents",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 84.dp)
            )

            if (state.isAutoSleepOverlayActive) {
                DisposableEffect(context) {
                    val activity = context as? Activity
                    val window = activity?.window
                    val previousBrightness = window?.attributes?.screenBrightness
                        ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    runCatching {
                        window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        if (window != null) {
                            window.attributes = window.attributes.apply {
                                screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_OFF
                            }
                        }
                    }
                    onDispose {
                        runCatching {
                            if (window != null) {
                                window.attributes = window.attributes.apply {
                                    screenBrightness = previousBrightness
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                        .testTag("auto_sleep_black_overlay")
                )
            }
        }
    }
}
