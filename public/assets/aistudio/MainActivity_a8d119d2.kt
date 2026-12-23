package com.example

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ExternalWidgetHostManager
import com.example.model.AppInfo
import com.example.model.FixelRoute
import com.example.model.HomeExternalWidgetItem
import com.example.model.HomeFolderItem
import com.example.model.HomeWidgetItem
import com.example.model.TwoFingerSwipeAction
import com.example.model.WidgetType
import com.example.ui.ActiveModalSheet
import com.example.ui.ContextMenuTarget
import com.example.ui.LauncherViewModel
import com.example.ui.components.AppContextMenuModal
import com.example.ui.components.ClockWidgetOptionsDialog
import com.example.ui.components.ExpandedFolderOverlay
import com.example.ui.components.HomeEmptyLongPressMenu
import com.example.ui.components.ScreenLensOverlay
import com.example.ui.components.WidgetLongPressMenuDialog
import com.example.ui.components.captureActivityWindowBitmap
import com.example.ui.components.rememberFixelHaptics
import com.example.ui.components.toHomeIconVisualStyle
import com.example.ui.screens.AppDrawerSheet
import com.example.ui.screens.DrawerDragStartRequest
import com.example.ui.screens.PixelHomeScreen
import com.example.ui.screens.QuickNoteEditorDialog
import com.example.ui.screens.WallpaperAndStyleSheet
import com.example.ui.screens.WidgetsPickerSheet
import com.example.ui.screens.settings.FixelSettingsNavHost
import com.example.ui.theme.PixelLauncherTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val launcherViewModel: LauncherViewModel by lazy {
        ViewModelProvider(this)[LauncherViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixelLauncherApp(viewModel = launcherViewModel)
        }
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
    val haptics = rememberFixelHaptics(state.fixelSettings.hapticFeedback)
    var movingItemId by remember { mutableStateOf<String?>(null) }
    var activeScreenLens by remember { mutableStateOf<Pair<TwoFingerSwipeAction, Bitmap?>?>(null) }
    var activeDrawerDragApp by remember { mutableStateOf<AppInfo?>(null) }
    var drawerDragStartRequest by remember { mutableStateOf<DrawerDragStartRequest?>(null) }
    var drawerDragSeq by remember { mutableLongStateOf(0L) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var drawerHapticReady by remember { mutableStateOf(false) }
    LaunchedEffect(state.isDrawerOpen) {
        if (!drawerHapticReady) {
            drawerHapticReady = true
        } else {
            haptics.tick()
        }
    }
    var folderHapticReady by remember { mutableStateOf(false) }
    LaunchedEffect(state.openFolderId) {
        if (!folderHapticReady) {
            folderHapticReady = true
        } else {
            haptics.tick()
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
        paletteSeed = state.activeWallpaper.seed
    ) {
        BackHandler(
            enabled = activeScreenLens != null ||
                movingItemId != null ||
                state.widgetActionMenuId != null ||
                state.selectedExternalWidgetOverlayId != null ||
                state.contextMenuTarget != null ||
                state.showHomeActionMenu ||
                state.activeModal != ActiveModalSheet.NONE ||
                state.openFolderId != null ||
                state.isDrawerOpen
        ) {
            if (activeScreenLens != null) {
                activeScreenLens = null
            } else if (movingItemId != null) {
                movingItemId = null
            } else {
                viewModel.handleBackPressed()
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            PixelHomeScreen(
                state = state,
                appIconCache = viewModel.appIconCache,
                widgetHostManager = viewModel.widgetHostManager,
                movingItemId = movingItemId,
                drawerDragStartRequest = drawerDragStartRequest,
                onCancelMovingItem = { movingItemId = null },
                onMoveItemToCell = { itemId, page, cell, cellOverrides ->
                    viewModel.moveHomeItemToCell(itemId, page, cell, cellOverrides)
                    movingItemId = null
                },
                onAddDrawerAppAtHomeCell = viewModel::addAppAtHomeCell,
                onPinDrawerAppToDockAt = viewModel::pinAppToDockAt,
                onMoveDockAppToHome = viewModel::moveDockAppToCell,
                onReorderDockApp = viewModel::reorderDockApp,
                onMoveHomeAppToDock = viewModel::moveHomeAppToDock,
                onRemoveDockApp = viewModel::removeDockAppAt,
                onDrawerDragFinished = {
                    activeDrawerDragApp = null
                    viewModel.closeDrawer()
                },
                onToggleExternalWidgetOverlay = viewModel::toggleExternalWidgetOverlay,
                onToggleWidgetOverlay = viewModel::toggleWidgetOverlay,
                onResizeWidget = viewModel::resizeHomeWidget,
                onAppClick = { app -> viewModel.launchApp(app) },
                onAppLongClick = { target -> viewModel.openContextMenu(target) },
                onFolderClick = { folder -> viewModel.openFolder(folder.id) },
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
                onDismissExternalWidgetOverlay = viewModel::dismissExternalWidgetOverlay,
                onEditQuickNote = { viewModel.openModal(ActiveModalSheet.NOTE_EDITOR) },
                onWifiClick = { viewModel.openSystemWifiSettings() },
                onBluetoothClick = { viewModel.openSystemBluetoothSettings() },
                onDisplayClick = { viewModel.openSystemDisplaySettings() },
                onSoundClick = { viewModel.openSystemSoundSettings() },
                onEmptyHomeLongPress = { viewModel.setShowHomeActionMenu(true) },
                onOpenDrawer = { focusSearch -> viewModel.openDrawer(focusSearch) },
                onSwipeDown = { viewModel.handleSwipeDownOnHome() },
                onVoiceSearch = { viewModel.openVoiceSearch() },
                onLensSearch = { triggerScreenLens(TwoFingerSwipeAction.GOOGLE_LENS) },
                onCircleToSearch = { triggerScreenLens(TwoFingerSwipeAction.CIRCLE_TO_SEARCH) },
                onTranslateScreen = { triggerScreenLens(TwoFingerSwipeAction.TRANSLATE) },
                onOpenLawnchairSettings = { viewModel.openModal(ActiveModalSheet.LAWNCHAIR_SETTINGS) },
                createAccountPickerIntent = viewModel::createGoogleAccountChooserIntent,
                onGoogleAccountPicked = viewModel::onGoogleAccountPicked,
                onDisconnectGoogleAccount = viewModel::disconnectGoogleAccount,
                onEnsureFeedLoaded = viewModel::ensureFeedLoaded,
                onRefreshFeed = { viewModel.refreshGoogleFeed(force = true) },
                onToggleTopic = viewModel::toggleFeedTopic,
                onToggleSaveArticle = viewModel::toggleArticleSaved,
                onOpenArticle = viewModel::openArticleUrl,
                onShowMessage = viewModel::showToast
            )

            // Pixel-style short bottom-anchored stretchy App Drawer reveal
            val drawerAnimScale = state.fixelSettings.animationScale.coerceIn(0.5f, 1.5f)
            val drawerExitDuration = (145f * drawerAnimScale).toInt().coerceIn(80, 220)
            AnimatedVisibility(
                visible = state.isDrawerOpen || activeDrawerDragApp != null,
                enter = fadeIn(animationSpec = tween((95f * drawerAnimScale).toInt().coerceIn(60, 160))),
                exit = fadeOut(animationSpec = tween(drawerExitDuration, easing = FastOutLinearInEasing))
            ) {
                val drawerStretch by transition.animateFloat(
                    transitionSpec = {
                        if (targetState == EnterExitState.Visible) {
                            spring(
                                dampingRatio = 0.68f,
                                stiffness = (720f / drawerAnimScale).coerceIn(460f, 1200f)
                            )
                        } else {
                            tween(durationMillis = drawerExitDuration, easing = FastOutLinearInEasing)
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
                            translationY = (1f - drawerStretch.coerceAtMost(1.02f)) * size.height * 0.14f
                            scaleY = (0.88f + 0.12f * drawerStretch).coerceIn(0.84f, 1.035f)
                            scaleX = (0.97f + 0.03f * drawerStretch.coerceAtMost(1.015f)).coerceIn(0.94f, 1.015f)
                            alpha = if (activeDrawerDragApp != null) 0f else (drawerStretch * 2.1f).coerceIn(0f, 1f)
                        }
                ) {
                    AppDrawerSheet(
                        state = state,
                        appIconCache = viewModel.appIconCache,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onWebSearch = viewModel::openWebSearch,
                        onAppClick = viewModel::launchApp,
                        onAppLongClick = { app ->
                            viewModel.openContextMenu(ContextMenuTarget(app = app))
                        },
                        onStartDragToHome = { app, winPos ->
                            drawerDragSeq += 1L
                            activeDrawerDragApp = app
                            drawerDragStartRequest = DrawerDragStartRequest(
                                requestId = drawerDragSeq,
                                app = app,
                                startWindowPos = winPos
                            )
                        },
                        onDragToHomeEnd = { _, _ ->
                            activeDrawerDragApp = null
                            viewModel.closeDrawer()
                        },
                        onDragToHomeCancel = {
                            activeDrawerDragApp = null
                        },
                        onDismiss = viewModel::closeDrawer
                    )
                }
            }

            // Expanded Folder Overlay with snappy subtle bounce scale transition
            val openFolder = state.openFolderId?.let { id ->
                state.homeItems.filterIsInstance<HomeFolderItem>().find { it.id == id }
            }
            var cachedFolder by remember { mutableStateOf<HomeFolderItem?>(null) }
            if (openFolder != null) {
                cachedFolder = openFolder
            }

            AnimatedVisibility(
                visible = openFolder != null,
                enter = fadeIn(animationSpec = tween(130)),
                exit = fadeOut(animationSpec = tween(150, easing = FastOutLinearInEasing))
            ) {
                val activeFolder = openFolder ?: cachedFolder
                if (activeFolder != null) {
                    val bounceProgress by transition.animateFloat(
                        transitionSpec = {
                            if (targetState == EnterExitState.Visible) {
                                spring(dampingRatio = 0.66f, stiffness = 580f)
                            } else {
                                tween(durationMillis = 150, easing = FastOutLinearInEasing)
                            }
                        },
                        label = "folderBounce"
                    ) { enterExit ->
                        if (enterExit == EnterExitState.Visible) 1f else 0f
                    }
                    val folderApps = activeFolder.appComponentKeys.mapNotNull { state.appMap[it] }
                    ExpandedFolderOverlay(
                        folder = activeFolder,
                        apps = folderApps,
                        appIconCache = viewModel.appIconCache,
                        visualStyle = state.fixelSettings.toHomeIconVisualStyle(),
                        fixelSettings = state.fixelSettings,
                        bounceProgress = bounceProgress,
                        onDismiss = { viewModel.openFolder(null) },
                        onRenameFolder = { title -> viewModel.renameFolder(activeFolder.id, title) },
                        onAppClick = viewModel::launchApp,
                        onAppLongClick = { app ->
                            viewModel.openContextMenu(
                                ContextMenuTarget(app = app, folderId = activeFolder.id)
                            )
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

            // Modals: Wallpapers / Fixel Settings / Icon Settings / Widgets / Hidden Apps
            AnimatedVisibility(
                visible = state.activeModal != ActiveModalSheet.NONE &&
                    state.activeModal != ActiveModalSheet.NOTE_EDITOR &&
                    state.activeModal != ActiveModalSheet.CLOCK_OPTIONS,
                enter = slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 540f)
                ) + fadeIn(tween(150)),
                exit = slideOutVertically(
                    targetOffsetY = { it / 3 },
                    animationSpec = tween(160, easing = FastOutLinearInEasing)
                ) + fadeOut(tween(140))
            ) {
                when (state.activeModal) {
                    ActiveModalSheet.WALLPAPERS -> {
                        WallpaperAndStyleSheet(
                            state = state,
                            appIconCache = viewModel.appIconCache,
                            onBack = viewModel::closeModal,
                            onSelectWallpaperPreset = viewModel::selectWallpaperPreset,
                            onSelectCustomWallpaper = viewModel::selectCustomWallpaperUri,
                            onMoveLockScreenElement = viewModel::moveLockScreenElement,
                            onToggleLockScreenElement = viewModel::toggleLockScreenElementEnabled,
                            onResetLockScreenLayout = viewModel::resetLockScreenLayout,
                            onUpdateClockOptions = viewModel::updateClockOptions,
                            onMoveHomeClockWidget = {
                                val clockWidget = state.homeItems
                                    .filterIsInstance<HomeWidgetItem>()
                                    .firstOrNull {
                                        it.widgetType == WidgetType.DIGITAL_CLOCK_BATTERY ||
                                            it.widgetType == WidgetType.ANALOG_CLOCK
                                    }
                                if (state.settings.lockHomeLayout || state.fixelSettings.lockHomeScreen) {
                                    viewModel.showToast("Home layout is locked in Fixel Settings")
                                } else if (clockWidget != null) {
                                    viewModel.closeModal()
                                    movingItemId = clockWidget.id
                                    viewModel.showToast("Tap an empty cell on Home to move clock widget")
                                } else {
                                    viewModel.addWidgetToHome(WidgetType.DIGITAL_CLOCK_BATTERY)
                                    viewModel.closeModal()
                                }
                            }
                        )
                    }
                    ActiveModalSheet.LAWNCHAIR_SETTINGS,
                    ActiveModalSheet.ICON_SETTINGS,
                    ActiveModalSheet.HIDDEN_APPS -> {
                        val startDestination = when (state.activeModal) {
                            ActiveModalSheet.ICON_SETTINGS -> FixelRoute.ICON_PACKS
                            ActiveModalSheet.HIDDEN_APPS -> FixelRoute.APP_DRAWER
                            else -> FixelRoute.MAIN_SETTINGS
                        }
                        FixelSettingsNavHost(
                            state = state,
                            appIconCache = viewModel.appIconCache,
                            startRoute = startDestination,
                            onClose = viewModel::closeModal,
                            onUpdateSettings = viewModel::updateFixelSettings,
                            onSetPerAppOverride = viewModel::setPerAppIconPackOverride,
                            onRefreshIconPacks = viewModel::refreshIconPacks,
                            onToggleHiddenPackage = viewModel::toggleHiddenPackage,
                            onOpenWallpapers = { viewModel.openModal(ActiveModalSheet.WALLPAPERS) },
                            onOpenWidgetsPicker = { viewModel.openModal(ActiveModalSheet.WIDGETS_PICKER) },
                            onToggleAtAGlance = { viewModel.toggleSetting(showAtAGlance = it) },
                            onUpdateClockOptions = { weather, date, seconds ->
                                viewModel.updateClockOptions(weather, date, seconds)
                            },
                            onOpenWebSearch = viewModel::openGoogleSearchPageExternal,
                            createAccountPickerIntent = viewModel::createGoogleAccountChooserIntent,
                            onGoogleAccountPicked = viewModel::onGoogleAccountPicked,
                            onDisconnectGoogleAccount = viewModel::disconnectGoogleAccount,
                            onToggleTopic = viewModel::toggleFeedTopic,
                            onRefreshFeed = { viewModel.refreshGoogleFeed(force = true) },
                            onShowMessage = viewModel::showToast,
                            onSaveSnapshot = viewModel::createBackupSnapshot,
                            onCopyBackupJson = viewModel::copyFixelBackupToClipboard,
                            onShareBackup = viewModel::shareFixelBackup,
                            onRestoreBackupJson = viewModel::restoreFixelBackup,
                            onResetLayout = viewModel::resetHomeLayout,
                            onSetDefaultLauncher = viewModel::openDefaultHomeSettings
                        )
                    }
                    ActiveModalSheet.WIDGETS_PICKER -> {
                        WidgetsPickerSheet(
                            widgetGroups = state.installedWidgetGroups,
                            appIconCache = viewModel.appIconCache,
                            widgetHostManager = viewModel.widgetHostManager,
                            isReplacingWidget = state.replacingWidgetId != null,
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
                val targetClockId = state.editingClockWidgetId ?: state.homeItems
                    .filterIsInstance<HomeWidgetItem>()
                    .firstOrNull {
                        it.widgetType == WidgetType.DIGITAL_CLOCK_BATTERY ||
                            it.widgetType == WidgetType.ANALOG_CLOCK
                    }?.id
                ClockWidgetOptionsDialog(
                    showWeather = state.settings.clockShowWeather,
                    showDate = state.settings.clockShowDate,
                    showSeconds = state.settings.clockShowSeconds,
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
                    onToggleWeather = { viewModel.updateClockOptions(showWeather = it) },
                    onToggleDate = { viewModel.updateClockOptions(showDate = it) },
                    onToggleSeconds = { viewModel.updateClockOptions(showSeconds = it) },
                    onDismiss = viewModel::closeModal
                )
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
                val isBuiltInClock = menuWidget is HomeWidgetItem && (
                    menuWidget.widgetType == WidgetType.ANALOG_CLOCK ||
                        menuWidget.widgetType == WidgetType.DIGITAL_CLOCK_BATTERY
                    )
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
                WidgetLongPressMenuDialog(
                    widgetLabel = widgetLabel,
                    widgetSpanLabel = "${spanCols}×${spanRows} widget",
                    canCustomize = isBuiltInClock || isExternalReconfigurable,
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
                    onMoveOnHome = contextTarget.homeItemId?.let { itemId ->
                        {
                            if (state.settings.lockHomeLayout || state.fixelSettings.lockHomeScreen) {
                                viewModel.dismissContextMenu()
                                viewModel.showToast("Home layout is locked in Fixel Settings")
                            } else {
                                viewModel.dismissContextMenu()
                                movingItemId = itemId
                            }
                        }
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

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 84.dp)
            )
        }
    }
}
