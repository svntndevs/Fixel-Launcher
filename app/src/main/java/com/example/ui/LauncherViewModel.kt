package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppIconCache
import com.example.data.AppRepository
import android.provider.OpenableColumns
import com.example.data.ExternalLauncherBackupImporter
import com.example.data.ExternalLauncherRestoreResult
import com.example.data.ExternalWidgetHostManager
import com.example.data.FeedLoadResult
import com.example.data.GoogleCalendarSyncHelper
import com.example.data.GoogleFeedRepository
import com.example.data.GoogleProfilePhotoResult
import com.example.data.LauncherPreferencesRepository
import com.example.data.FixelSettingsPrefsCodec
import com.example.data.TimerAlarmPlayer
import com.example.data.WallpaperFolderManager
import com.example.data.WallpaperRotationPlanner
import com.example.data.WallpaperRotationScheduler
import com.example.data.WeatherRepository
import com.example.data.CityLocationResult
import com.example.data.CustomWeatherLocation
import com.example.widget.WallpaperWidgetProvider
import com.example.ui.components.SemifinalistClockPreset
import com.example.ui.components.computeTimerRemainingSeconds
import com.example.model.AdaptiveIconColorStyle
import com.example.model.AppInfo
import com.example.model.AppShortcutItem
import com.example.model.BatteryStatus
import com.example.model.BuiltInIconPack
import com.example.model.CalendarEventItem
import com.example.model.DrawerSort
import com.example.model.ExternalWidgetGroup
import com.example.model.ExternalWidgetProviderInfo
import com.example.model.FeedArticle
import com.example.model.FeedTopic
import com.example.model.FixelSettingsState
import com.example.model.GoogleAccountState
import com.example.model.GridSize
import com.example.model.HomeAppItem
import com.example.model.HomeExternalWidgetItem
import com.example.model.HomeFolderItem
import com.example.model.HomeItem
import com.example.model.HomeWidgetItem
import com.example.model.IconPackInfo
import com.example.model.IconShapeOption
import com.example.model.LauncherSettings
import com.example.model.SwipeDownAction
import com.example.model.TwoFingerSwipeAction
import com.example.model.WallpaperPreset
import com.example.model.WeatherForecastState
import com.example.model.WidgetType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class ActiveModalSheet {
    NONE,
    WALLPAPERS,
    LAWNCHAIR_SETTINGS,
    ICON_SETTINGS,
    PERMISSIONS,
    WIDGETS_PICKER,
    HIDDEN_APPS,
    NOTE_EDITOR,
    CLOCK_OPTIONS
}

data class ContextMenuTarget(
    val app: AppInfo,
    val homeItemId: String? = null,
    val isInDock: Boolean = false,
    val folderId: String? = null
)

sealed interface FeedUiState {
    data object Idle : FeedUiState
    data object Loading : FeedUiState
    data class Loaded(val articles: List<FeedArticle>) : FeedUiState
    data class Error(val message: String) : FeedUiState
}

data class PendingExternalWidgetPlacement(
    val appWidgetId: Int,
    val providerInfo: ExternalWidgetProviderInfo,
    val page: Int,
    val cellIndex: Int,
    val isReconfiguringExisting: Boolean = false,
    val replacingWidgetId: String? = null
)

data class LauncherUiState(
    val isLoading: Boolean = true,
    val installedApps: List<AppInfo> = emptyList(),
    val visibleDrawerApps: List<AppInfo> = emptyList(),
    val filteredDrawerApps: List<AppInfo> = emptyList(),
    val suggestedApps: List<AppInfo> = emptyList(),
    val appMap: Map<String, AppInfo> = emptyMap(),
    val installedWidgetGroups: List<ExternalWidgetGroup> = emptyList(),
    val availableIconPacks: List<IconPackInfo> = emptyList(),
    val settings: LauncherSettings = LauncherSettings(),
    val fixelSettings: FixelSettingsState = FixelSettingsState(),
    val googleAccount: GoogleAccountState = GoogleAccountState(),
    val feedState: FeedUiState = FeedUiState.Idle,
    val isFeedRefreshing: Boolean = false,
    val weatherState: WeatherForecastState = WeatherForecastState(),
    val citySearchResults: List<CityLocationResult> = emptyList(),
    val isSearchingCities: Boolean = false,
    val dockApps: List<AppInfo> = emptyList(),
    val homeItems: List<HomeItem> = emptyList(),
    val totalHomePages: Int = 2,
    val wallpaperPresets: List<WallpaperPreset> = LauncherPreferencesRepository.WALLPAPER_PRESETS,
    val activeWallpaper: WallpaperPreset = LauncherPreferencesRepository.WALLPAPER_PRESETS.first(),
    val searchQuery: String = "",
    val isDrawerOpen: Boolean = false,
    val batteryStatus: BatteryStatus = BatteryStatus(),
    val formattedDate: String = "",
    val formattedTime: String = "",
    val formattedTimeWithSeconds: String = "",
    val dayGreeting: String = "Good evening",
    val activeModal: ActiveModalSheet = ActiveModalSheet.NONE,
    val openFolderId: String? = null,
    val openFolderAnchorBounds: com.example.ui.components.FolderAnchorBounds? = null,
    val contextMenuTarget: ContextMenuTarget? = null,
    val contextMenuShortcuts: List<AppShortcutItem> = emptyList(),
    val showHomeActionMenu: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val installedLawnchairPackage: String? = null,
    val pendingWidgetBindIntent: Intent? = null,
    val pendingWidgetConfigureId: Int? = null,
    val selectedExternalWidgetOverlayId: String? = null,
    val widgetActionMenuId: String? = null,
    val replacingWidgetId: String? = null,
    val editingClockWidgetId: String? = null,
    val returnToMainHomeSignal: Long = 0L,
    val scrollToHomePageRequest: Pair<Long, Int>? = null,
    val showScreenOffPermissionPrompt: Boolean = false,
    val pendingGooglePhotoConsentIntent: Intent? = null,
    val isTimerRinging: Boolean = false,
    val isAutoSleepOverlayActive: Boolean = false,
    val isSettingsMinimized: Boolean = false,
    val minimizedSettingsModal: ActiveModalSheet? = null,
    val minimizedSettingsRoute: String? = null,
    val toastMessage: String? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    val appIconCache = AppIconCache(application)
    val widgetHostManager = ExternalWidgetHostManager(application)
    private val prefsRepository = LauncherPreferencesRepository(application)
    private val feedRepository = GoogleFeedRepository()
    private val weatherRepository = WeatherRepository()

    private val installedAppsFlow = MutableStateFlow<List<AppInfo>>(emptyList())
    private val widgetGroupsFlow = MutableStateFlow<List<ExternalWidgetGroup>>(emptyList())
    private val iconPacksFlow = MutableStateFlow<List<IconPackInfo>>(emptyList())
    private val searchQueryFlow = MutableStateFlow("")
    private val isDrawerOpenFlow = MutableStateFlow(false)
    private val activeModalFlow = MutableStateFlow(ActiveModalSheet.NONE)
    private val openFolderSelectionFlow = MutableStateFlow<Pair<String?, com.example.ui.components.FolderAnchorBounds?>>(null to null)
    private val contextTargetFlow = MutableStateFlow<ContextMenuTarget?>(null)
    private val contextShortcutsFlow = MutableStateFlow<List<AppShortcutItem>>(emptyList())
    private val showHomeMenuFlow = MutableStateFlow(false)
    private val clockFlow = MutableStateFlow(readClockSnapshot())
    private val toastFlow = MutableStateFlow<String?>(null)
    private val feedStateFlow = MutableStateFlow<FeedUiState>(FeedUiState.Idle)
    private val isFeedRefreshingFlow = MutableStateFlow(false)
    private val weatherStateFlow = MutableStateFlow(WeatherForecastState(isLoading = true))
    private val citySearchResultsFlow = MutableStateFlow<List<CityLocationResult>>(emptyList())
    private val isSearchingCitiesFlow = MutableStateFlow(false)
    private var citySearchJob: Job? = null
    private val pendingBindIntentFlow = MutableStateFlow<Intent?>(null)
    private val pendingConfigureIdFlow = MutableStateFlow<Int?>(null)
    private val selectedExternalWidgetOverlayIdFlow = MutableStateFlow<String?>(null)
    private val widgetActionMenuIdFlow = MutableStateFlow<String?>(null)
    private val replacingWidgetIdFlow = MutableStateFlow<String?>(null)
    private val editingClockWidgetIdFlow = MutableStateFlow<String?>(null)
    private val systemStateTickFlow = MutableStateFlow(0L)
    private val returnToMainHomeSignalFlow = MutableStateFlow(0L)
    private val scrollToHomePageRequestFlow = MutableStateFlow<Pair<Long, Int>?>(null)
    private var scrollToHomePageSeq = 0L
    private val screenOffPermissionPromptFlow = MutableStateFlow(false)
    private val pendingGooglePhotoConsentIntentFlow = MutableStateFlow<Intent?>(null)
    private val isTimerRingingFlow = MutableStateFlow(false)
    private val autoSleepOverlayActiveFlow = MutableStateFlow(false)
    private val isSettingsMinimizedFlow = MutableStateFlow(false)
    private val minimizedSettingsModalFlow = MutableStateFlow<ActiveModalSheet?>(null)
    private val minimizedSettingsRouteFlow = MutableStateFlow<String?>(null)
    private val timerAlarmPlayer by lazy { TimerAlarmPlayer(viewModelScope) }
    private var timerAutoSilenceJob: Job? = null
    private var autoSleepRestoreJob: Job? = null

    private var optimisticHomeGeneration = 0L
    private var optimisticDockGeneration = 0L
    private var optimisticWallpaperGeneration = 0L
    private var wallpaperApplyJob: Job? = null
    private val optimisticHomeItemsFlow = MutableStateFlow<List<HomeItem>?>(null)
    private val optimisticDockKeysFlow = MutableStateFlow<List<String>?>(null)
    private val optimisticWallpaperUriFlow = MutableStateFlow<String?>(null)
    private val syncedCalendarEventsFlow = MutableStateFlow<List<CalendarEventItem>>(emptyList())
    private val fixelSettingsMutex = Mutex()

    private suspend fun commitHomeItemsOptimistically(items: List<HomeItem>) {
        val normalized = normalizeSingleAndEmptyFolders(items)
        val gen = ++optimisticHomeGeneration
        optimisticHomeItemsFlow.value = normalized
        try {
            prefsRepository.saveHomeItems(normalized)
        } finally {
            if (optimisticHomeGeneration == gen) {
                optimisticHomeItemsFlow.value = null
            }
        }
    }

    private suspend fun commitDockKeysOptimistically(dockKeys: List<String>) {
        val gen = ++optimisticDockGeneration
        optimisticDockKeysFlow.value = dockKeys
        try {
            prefsRepository.saveDockItems(dockKeys)
        } finally {
            if (optimisticDockGeneration == gen) {
                optimisticDockKeysFlow.value = null
            }
        }
    }

    private suspend fun commitDockAndHomeItemsOptimistically(
        dockKeys: List<String>,
        items: List<HomeItem>
    ) {
        val normalized = normalizeSingleAndEmptyFolders(items)
        val homeGen = ++optimisticHomeGeneration
        val dockGen = ++optimisticDockGeneration
        optimisticDockKeysFlow.value = dockKeys
        optimisticHomeItemsFlow.value = normalized
        try {
            prefsRepository.saveDockAndHomeItems(dockKeys, normalized)
        } finally {
            if (optimisticDockGeneration == dockGen) {
                optimisticDockKeysFlow.value = null
            }
            if (optimisticHomeGeneration == homeGen) {
                optimisticHomeItemsFlow.value = null
            }
        }
    }

    private var feedRefreshGeneration = 0
    private var feedRefreshJob: Job? = null
    private val seenFeedUrls = LinkedHashSet<String>()
    private var pendingWidgetPlacement: PendingExternalWidgetPlacement? = null
    private var currentActiveHomePage: Int = 0

    private data class ClockSnapshot(
        val dateText: String,
        val timeText: String,
        val timeWithSecondsText: String,
        val greeting: String
    )

    private data class MinimizedSettingsState(
        val isMinimized: Boolean = false,
        val modal: ActiveModalSheet? = null,
        val route: String? = null
    )

    private data class InteractionState(
        val query: String,
        val drawerOpen: Boolean,
        val modal: ActiveModalSheet,
        val folderSelection: Pair<String?, com.example.ui.components.FolderAnchorBounds?>,
        val homeMenu: Boolean,
        val systemStateTick: Long,
        val returnToMainHomeSignal: Long,
        val scrollToHomePageRequest: Pair<Long, Int>?,
        val showScreenOffPermissionPrompt: Boolean,
        val pendingGooglePhotoConsentIntent: Intent?,
        val isTimerRinging: Boolean,
        val isAutoSleepOverlayActive: Boolean,
        val minimizedSettings: MinimizedSettingsState
    )

    private data class SignalState(
        val tick: Long,
        val returnSignal: Long,
        val scrollToPageRequest: Pair<Long, Int>?,
        val screenOffPrompt: Boolean,
        val photoConsentIntent: Intent?,
        val isTimerRinging: Boolean,
        val isAutoSleepOverlayActive: Boolean,
        val minimizedSettings: MinimizedSettingsState
    )

    private data class MenuOverlayState(
        val target: ContextMenuTarget?,
        val shortcuts: List<AppShortcutItem>,
        val toast: String?,
        val feed: FeedUiState,
        val isFeedRefreshing: Boolean,
        val weather: WeatherForecastState,
        val citySearchResults: List<CityLocationResult>,
        val isSearchingCities: Boolean,
        val widgetGroups: List<ExternalWidgetGroup>,
        val iconPacks: List<IconPackInfo>,
        val pendingBindIntent: Intent?,
        val pendingConfigureId: Int?,
        val selectedExternalWidgetOverlayId: String?,
        val widgetActionMenuId: String?,
        val replacingWidgetId: String?,
        val editingClockWidgetId: String?
    )

    private val interactionStateFlow = combine(
        combine(
            searchQueryFlow,
            isDrawerOpenFlow,
            activeModalFlow,
            openFolderSelectionFlow,
            showHomeMenuFlow
        ) { query, drawerOpen, modal, folderSelection, homeMenu ->
            listOf(query, drawerOpen, modal, folderSelection, homeMenu)
        },
        combine(
            combine(systemStateTickFlow, returnToMainHomeSignalFlow) { tick, ret -> tick to ret },
            scrollToHomePageRequestFlow,
            screenOffPermissionPromptFlow,
            pendingGooglePhotoConsentIntentFlow,
            combine(
                isTimerRingingFlow,
                autoSleepOverlayActiveFlow,
                combine(
                    isSettingsMinimizedFlow,
                    minimizedSettingsModalFlow,
                    minimizedSettingsRouteFlow
                ) { isMin, modal, route -> MinimizedSettingsState(isMin, modal, route) }
            ) { ringing, autoSleepDim, minimizedSettings ->
                Triple(ringing, autoSleepDim, minimizedSettings)
            }
        ) { tickAndRet, scrollReq, screenOffPrompt, photoConsentIntent, tail ->
            SignalState(
                tick = tickAndRet.first,
                returnSignal = tickAndRet.second,
                scrollToPageRequest = scrollReq,
                screenOffPrompt = screenOffPrompt,
                photoConsentIntent = photoConsentIntent,
                isTimerRinging = tail.first,
                isAutoSleepOverlayActive = tail.second,
                minimizedSettings = tail.third
            )
        }
    ) { base, signals ->
        @Suppress("UNCHECKED_CAST")
        InteractionState(
            query = base[0] as String,
            drawerOpen = base[1] as Boolean,
            modal = base[2] as ActiveModalSheet,
            folderSelection = base[3] as Pair<String?, com.example.ui.components.FolderAnchorBounds?>,
            homeMenu = base[4] as Boolean,
            systemStateTick = signals.tick,
            returnToMainHomeSignal = signals.returnSignal,
            scrollToHomePageRequest = signals.scrollToPageRequest,
            showScreenOffPermissionPrompt = signals.screenOffPrompt,
            pendingGooglePhotoConsentIntent = signals.photoConsentIntent,
            isTimerRinging = signals.isTimerRinging,
            isAutoSleepOverlayActive = signals.isAutoSleepOverlayActive,
            minimizedSettings = signals.minimizedSettings
        )
    }

    private data class WeatherOverlayBundle(
        val feed: FeedUiState,
        val refreshing: Boolean,
        val weather: WeatherForecastState,
        val cityResults: List<CityLocationResult>,
        val searchingCities: Boolean
    )

    private val weatherOverlayFlow = combine(
        feedStateFlow,
        isFeedRefreshingFlow,
        weatherStateFlow,
        citySearchResultsFlow,
        isSearchingCitiesFlow
    ) { feed, refreshing, weather, cityResults, searching ->
        WeatherOverlayBundle(feed, refreshing, weather, cityResults, searching)
    }

    private val overlayBaseFlow = combine(
        contextTargetFlow,
        contextShortcutsFlow,
        toastFlow,
        weatherOverlayFlow,
        combine(widgetGroupsFlow, iconPacksFlow) { widgets, packs -> widgets to packs }
    ) { target, shortcuts, toast, feedBundle, widgetAndPacks ->
        Triple(target to shortcuts, toast to feedBundle, widgetAndPacks)
    }

    private val menuOverlayFlow = combine(
        overlayBaseFlow,
        pendingBindIntentFlow,
        pendingConfigureIdFlow,
        combine(
            selectedExternalWidgetOverlayIdFlow,
            widgetActionMenuIdFlow,
            replacingWidgetIdFlow,
            editingClockWidgetIdFlow
        ) { selectedOverlayId, widgetMenuId, replacingId, editingClockId ->
            listOf(selectedOverlayId, widgetMenuId, replacingId, editingClockId)
        }
    ) { base, bindIntent, configureId, widgetUiIds ->
        val wb = base.second.second
        MenuOverlayState(
            target = base.first.first,
            shortcuts = base.first.second,
            toast = base.second.first,
            feed = wb.feed,
            isFeedRefreshing = wb.refreshing,
            weather = wb.weather,
            citySearchResults = wb.cityResults,
            isSearchingCities = wb.searchingCities,
            widgetGroups = base.third.first,
            iconPacks = base.third.second,
            pendingBindIntent = bindIntent,
            pendingConfigureId = configureId,
            selectedExternalWidgetOverlayId = widgetUiIds[0],
            widgetActionMenuId = widgetUiIds[1],
            replacingWidgetId = widgetUiIds[2],
            editingClockWidgetId = widgetUiIds[3]
        )
    }

    private val resolvedWorkspaceFlow = combine(
        prefsRepository.workspaceFlow,
        optimisticHomeItemsFlow,
        optimisticDockKeysFlow,
        optimisticWallpaperUriFlow,
        syncedCalendarEventsFlow
    ) { stored, optHome, optDock, optWallpaperUri, syncedCal ->
        val mergedEvents = if (stored.settings.googleCalendarSyncEnabled && syncedCal.isNotEmpty()) {
            (stored.settings.calendarEvents + syncedCal).sortedWith(
                compareBy<CalendarEventItem> { it.dateIso }.thenBy { it.timeLabel }
            )
        } else {
            stored.settings.calendarEvents
        }
        stored.copy(
            settings = stored.settings.copy(
                customWallpaperUri = optWallpaperUri ?: stored.settings.customWallpaperUri,
                calendarEvents = mergedEvents
            ),
            homeItems = optHome ?: stored.homeItems,
            dockComponentKeys = optDock ?: stored.dockComponentKeys
        )
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        installedAppsFlow,
        resolvedWorkspaceFlow,
        appRepository.observeBatteryStatus(),
        clockFlow,
        interactionStateFlow,
        menuOverlayFlow
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val apps = args[0] as List<AppInfo>
        val stored = args[1] as com.example.data.StoredWorkspaceState
        val battery = args[2] as BatteryStatus
        val clock = args[3] as ClockSnapshot
        val interaction = args[4] as InteractionState
        val overlay = args[5] as MenuOverlayState

        val appMap = apps.associateBy { it.componentKey }
        val hiddenKeys = stored.settings.hiddenApps + stored.fixelSettings.hiddenPackages
        val visibleBase = apps.filter {
            it.componentKey !in hiddenKeys && it.packageName !in hiddenKeys
        }
        val visibleDrawer = when (stored.fixelSettings.drawerSort) {
            DrawerSort.ALPHABETICAL -> visibleBase.sortedBy { it.label.lowercase() }
            DrawerSort.MOST_USED -> visibleBase.sortedWith(
                compareByDescending<AppInfo> { stored.launchCounts[it.componentKey] ?: 0 }
                    .thenBy { it.label.lowercase() }
            )
            DrawerSort.RECENTLY_INSTALLED -> visibleBase.sortedWith(
                compareByDescending<AppInfo> { it.lastUpdateTimeMillis }
                    .thenBy { it.label.lowercase() }
            )
        }
        val query = interaction.query.trim()
        val filteredDrawer = if (query.isEmpty()) {
            visibleDrawer
        } else {
            visibleDrawer.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }

        val suggested = visibleDrawer
            .sortedWith(
                compareByDescending<AppInfo> { stored.launchCounts[it.componentKey] ?: 0 }
                    .thenBy { it.label.lowercase() }
            )
            .take(stored.fixelSettings.gridColumns)

        val dockApps = stored.dockComponentKeys.mapNotNull { appMap[it] }
        val validHomeItems = normalizeSingleAndEmptyFolders(
            stored.homeItems.mapNotNull { item ->
                when (item) {
                    is HomeAppItem -> if (appMap.containsKey(item.componentKey)) item else null
                    is HomeFolderItem -> {
                        val remaining = item.appComponentKeys.filter { appMap.containsKey(it) }
                        if (remaining.isNotEmpty()) item.copy(appComponentKeys = remaining) else null
                    }
                    is HomeWidgetItem -> item
                    is HomeExternalWidgetItem -> item
                }
            }
        )
        val maxPage = (validHomeItems.maxOfOrNull { it.page } ?: 0).coerceAtLeast(1)
        val wallpaper = LauncherPreferencesRepository.WALLPAPER_PRESETS
            .find { it.id == stored.settings.selectedWallpaperId }
            ?: LauncherPreferencesRepository.WALLPAPER_PRESETS.first()

        val account = GoogleAccountState(
            email = stored.settings.connectedGoogleEmail,
            displayName = stored.settings.connectedGoogleName,
            photoUrl = stored.settings.connectedGooglePhotoUrl
        )

        val mergedPackIds = overlay.iconPacks.map { it.id }
            .ifEmpty { stored.fixelSettings.installedIconPackIds }
        val resolvedFixelSettings = stored.fixelSettings.copy(
            installedIconPackIds = mergedPackIds
        )

        LauncherUiState(
            isLoading = apps.isEmpty() && !stored.isInitialized,
            installedApps = apps,
            visibleDrawerApps = visibleDrawer,
            filteredDrawerApps = filteredDrawer,
            suggestedApps = suggested,
            appMap = appMap,
            installedWidgetGroups = overlay.widgetGroups,
            availableIconPacks = overlay.iconPacks,
            settings = stored.settings,
            fixelSettings = resolvedFixelSettings,
            googleAccount = account,
            feedState = overlay.feed,
            isFeedRefreshing = overlay.isFeedRefreshing,
            weatherState = overlay.weather,
            citySearchResults = overlay.citySearchResults,
            isSearchingCities = overlay.isSearchingCities,
            dockApps = dockApps,
            homeItems = validHomeItems,
            totalHomePages = maxPage + 1,
            activeWallpaper = wallpaper,
            searchQuery = interaction.query,
            isDrawerOpen = interaction.drawerOpen,
            batteryStatus = battery,
            formattedDate = clock.dateText,
            formattedTime = clock.timeText,
            formattedTimeWithSeconds = clock.timeWithSecondsText,
            dayGreeting = clock.greeting,
            activeModal = interaction.modal,
            openFolderId = interaction.folderSelection.first,
            openFolderAnchorBounds = interaction.folderSelection.second,
            contextMenuTarget = overlay.target,
            contextMenuShortcuts = overlay.shortcuts,
            showHomeActionMenu = interaction.homeMenu,
            isDefaultLauncher = appRepository.isDefaultLauncher(),
            installedLawnchairPackage = appRepository.findInstalledLawnchairPackage(),
            pendingWidgetBindIntent = overlay.pendingBindIntent,
            pendingWidgetConfigureId = overlay.pendingConfigureId,
            selectedExternalWidgetOverlayId = overlay.selectedExternalWidgetOverlayId,
            widgetActionMenuId = overlay.widgetActionMenuId,
            replacingWidgetId = overlay.replacingWidgetId,
            editingClockWidgetId = overlay.editingClockWidgetId,
            returnToMainHomeSignal = interaction.returnToMainHomeSignal,
            scrollToHomePageRequest = interaction.scrollToHomePageRequest,
            showScreenOffPermissionPrompt = interaction.showScreenOffPermissionPrompt,
            pendingGooglePhotoConsentIntent = interaction.pendingGooglePhotoConsentIntent,
            isTimerRinging = interaction.isTimerRinging,
            isAutoSleepOverlayActive = interaction.isAutoSleepOverlayActive,
            isSettingsMinimized = interaction.minimizedSettings.isMinimized,
            minimizedSettingsModal = interaction.minimizedSettings.modal,
            minimizedSettingsRoute = interaction.minimizedSettings.route,
            toastMessage = overlay.toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState()
    )

    init {
        refreshApps()
        viewModelScope.launch {
            prefsRepository.workspaceFlow
                .map {
                    listOf(
                        it.settings.showGoogleFeed,
                        it.settings.feedTopics,
                        it.settings.selectedCustomFeedTopics,
                        it.settings.connectedGoogleEmail
                    )
                }
                .distinctUntilChanged()
                .collect { watched ->
                    val showFeed = watched[0] as Boolean
                    @Suppress("UNCHECKED_CAST")
                    val topics = watched[1] as Set<FeedTopic>
                    @Suppress("UNCHECKED_CAST")
                    val customTopics = watched[2] as Set<String>
                    val email = watched[3] as String?
                    if (showFeed && feedStateFlow.value is FeedUiState.Idle) {
                        preloadGoogleFeed(
                            topics = topics,
                            customTopics = customTopics,
                            accountEmail = email
                        )
                    }
                    if (!email.isNullOrBlank() && uiState.value.googleAccount.photoUrl.isNullOrBlank()) {
                        launch {
                            syncGoogleAccountPhotoInternal(email = email, fromUserAction = false)
                        }
                    }
                }
        }
        viewModelScope.launch {
            appRepository.observePackageChanges().collect {
                refreshApps()
            }
        }
        viewModelScope.launch {
            var initialized = false
            prefsRepository.workspaceFlow
                .map { stored ->
                    listOf(
                        stored.fixelSettings.activeIconPackId,
                        stored.fixelSettings.iconShape,
                        stored.fixelSettings.monochromeThemedIcons,
                        stored.fixelSettings.perAppIconPackOverrides
                    )
                }
                .distinctUntilChanged()
                .collect {
                    if (initialized) {
                        appIconCache.clearPackCache()
                    } else {
                        initialized = true
                    }
                }
        }
        viewModelScope.launch {
            prefsRepository.workspaceFlow
                .map { it.settings.clockShowSeconds }
                .distinctUntilChanged()
                .collectLatest { showSeconds ->
                    while (true) {
                        val next = readClockSnapshot()
                        val current = clockFlow.value
                        if (showSeconds ||
                            next.dateText != current.dateText ||
                            next.timeText != current.timeText ||
                            next.greeting != current.greeting
                        ) {
                            clockFlow.value = next
                        }
                        delay(if (showSeconds) 1_000L else 5_000L)
                    }
                }
        }
        viewModelScope.launch {
            prefsRepository.workspaceFlow
                .map {
                    Triple(
                        it.settings.wallpaperAutoRotateEnabled,
                        it.settings.wallpaperRotationIntervalHours,
                        !it.settings.wallpaperFolderTreeUri.isNullOrBlank() &&
                            it.settings.wallpaperFolderImageUris.isNotEmpty()
                    )
                }
                .distinctUntilChanged()
                .collect { (enabled, intervalHours, hasFolderImages) ->
                    WallpaperRotationScheduler.syncSchedule(
                        context = getApplication(),
                        enabled = enabled,
                        intervalHours = intervalHours,
                        hasFolderImages = hasFolderImages
                    )
                }
        }
        viewModelScope.launch {
            data class WallpaperSyncTarget(
                val initialized: Boolean,
                val presetId: String,
                val customUri: String?,
                val darkenEnabled: Boolean,
                val darkTransparencyPct: Int
            )
            var lastSourceKey: String? = null
            prefsRepository.workspaceFlow
                .map { stored ->
                    val darkPct = if (stored.fixelSettings.wallpaperDarkenEnabled) {
                        (stored.fixelSettings.wallpaperDarkTransparency.coerceIn(0f, 0.90f) * 100f).toInt()
                    } else {
                        0
                    }
                    WallpaperSyncTarget(
                        initialized = stored.isInitialized,
                        presetId = stored.settings.selectedWallpaperId,
                        customUri = stored.settings.customWallpaperUri,
                        darkenEnabled = stored.fixelSettings.wallpaperDarkenEnabled,
                        darkTransparencyPct = darkPct
                    )
                }
                .distinctUntilChanged()
                .collectLatest { target ->
                    if (!target.initialized) return@collectLatest
                    val sourceKey = target.customUri?.takeIf { it.isNotBlank() } ?: "preset:${target.presetId}"
                    val onlyDarkChanged = lastSourceKey == sourceKey
                    lastSourceKey = sourceKey
                    if (onlyDarkChanged) {
                        // Coalesce rapid darken slider drags before calling WallpaperManager IPC.
                        delay(420L)
                    }
                    val appContext = getApplication<Application>()
                    val darkTransparency = target.darkTransparencyPct / 100f
                    val signature = WallpaperFolderManager.buildWallpaperSyncSignature(
                        presetId = target.presetId,
                        customUri = target.customUri,
                        darkenEnabled = target.darkenEnabled,
                        darkTransparency = darkTransparency
                    )
                    if (WallpaperFolderManager.getLastAppliedSignature(appContext) == signature) {
                        return@collectLatest
                    }
                    withContext(Dispatchers.IO) {
                        val customUri = target.customUri
                        if (!customUri.isNullOrBlank()) {
                            WallpaperFolderManager.applyHomeWallpaper(
                                context = appContext,
                                uriString = customUri,
                                darkenEnabled = target.darkenEnabled,
                                darkTransparency = darkTransparency,
                                signature = signature
                            )
                        } else {
                            val preset = LauncherPreferencesRepository.WALLPAPER_PRESETS
                                .find { it.id == target.presetId }
                                ?: LauncherPreferencesRepository.WALLPAPER_PRESETS.first()
                            WallpaperFolderManager.applyDrawableWallpaper(
                                context = appContext,
                                drawableRes = preset.drawableRes,
                                darkenEnabled = target.darkenEnabled,
                                darkTransparency = darkTransparency,
                                signature = signature
                            )
                        }
                    }
                }
        }
        viewModelScope.launch {
            prefsRepository.workspaceFlow
                .map { it.settings.googleCalendarSyncEnabled to it.settings.connectedGoogleEmail }
                .distinctUntilChanged()
                .collect { (syncEnabled, _) ->
                    if (syncEnabled && GoogleCalendarSyncHelper.hasReadCalendarPermission(getApplication())) {
                        refreshSyncedCalendarEvents(showFeedback = false)
                    } else {
                        syncedCalendarEventsFlow.value = emptyList()
                    }
                }
        }
        viewModelScope.launch {
            prefsRepository.workspaceFlow
                .map { currentCustomWeatherLocation(it.fixelSettings) }
                .distinctUntilChanged()
                .collect { customLoc ->
                    refreshWeather(customLoc)
                }
        }
        viewModelScope.launch {
            prefsRepository.workspaceFlow
                .map { it.fixelSettings.clockTimerEndEpochMs }
                .distinctUntilChanged()
                .collectLatest { endEpochMs ->
                    if (endEpochMs > 0L) {
                        val remainingMs = endEpochMs - System.currentTimeMillis()
                        if (remainingMs > 0L) {
                            delay(remainingMs)
                        }
                        onClockTimerFinished()
                    }
                }
        }
    }

    override fun onCleared() {
        timerAutoSilenceJob?.cancel()
        autoSleepRestoreJob?.cancel()
        timerAlarmPlayer.stopAlarm()
        super.onCleared()
    }

    private fun currentCustomWeatherLocation(fixel: FixelSettingsState): CustomWeatherLocation? {
        return if (fixel.weatherUseCustomLocation && fixel.weatherCustomCityName.isNotBlank()) {
            CustomWeatherLocation(
                cityLabel = fixel.weatherCustomCityName,
                latitude = fixel.weatherCustomLatitude,
                longitude = fixel.weatherCustomLongitude
            )
        } else {
            null
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            appIconCache.clearPackCache()
            val apps = appRepository.loadInstalledApps()
            installedAppsFlow.value = apps
            iconPacksFlow.value = appRepository.loadAvailableIconPacks()
            prefsRepository.initializeDefaultLayoutIfNeeded(apps)
            refreshInstalledWidgets(apps)
            systemStateTickFlow.value += 1L
        }
    }

    fun refreshSystemStatusOnResume() {
        com.example.data.FixelPermissionsHelper.restorePendingScreenTimeoutIfNeeded(getApplication())
        systemStateTickFlow.value += 1L
        viewModelScope.launch {
            val apps = appRepository.loadInstalledApps()
            val currentKeys = installedAppsFlow.value.map { it.componentKey }
            val nextKeys = apps.map { it.componentKey }
            if (currentKeys != nextKeys) {
                installedAppsFlow.value = apps
                iconPacksFlow.value = appRepository.loadAvailableIconPacks()
                prefsRepository.initializeDefaultLayoutIfNeeded(apps)
                refreshInstalledWidgets(apps)
            }
        }
    }

    fun refreshIconPacks() {
        viewModelScope.launch {
            appIconCache.clearPackCache()
            iconPacksFlow.value = appRepository.loadAvailableIconPacks()
        }
    }

    fun refreshInstalledWidgets(apps: List<AppInfo> = installedAppsFlow.value) {
        viewModelScope.launch {
            val fixel = uiState.value.fixelSettings
            widgetGroupsFlow.value = widgetHostManager.loadInstalledWidgetGroups(
                installedApps = apps,
                gridCols = fixel.gridColumns,
                gridRows = fixel.gridRows
            )
        }
    }

    fun createGoogleAccountChooserIntent(): Intent = feedRepository.createGoogleAccountChooserIntent()

    fun onGoogleAccountPicked(email: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty()) return
        val display = cleanEmail.substringBefore('@')
            .replace('.', ' ')
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
            .ifEmpty { cleanEmail }

        viewModelScope.launch {
            val previousEmail = uiState.value.googleAccount.email
            prefsRepository.updateSettings {
                it.copy(
                    connectedGoogleEmail = cleanEmail,
                    connectedGoogleName = display,
                    connectedGooglePhotoUrl = if (previousEmail.equals(cleanEmail, ignoreCase = true)) {
                        it.connectedGooglePhotoUrl
                    } else {
                        null
                    }
                )
            }
            refreshGoogleFeed(force = true)
            showToast("Connected $cleanEmail")
            syncGoogleAccountPhotoInternal(email = cleanEmail, fromUserAction = true)
        }
    }

    fun syncGoogleAccountPhoto(fromUserAction: Boolean = true) {
        val email = uiState.value.googleAccount.email?.trim()?.takeIf { it.isNotEmpty() } ?: return
        viewModelScope.launch {
            syncGoogleAccountPhotoInternal(email = email, fromUserAction = fromUserAction)
        }
    }

    private suspend fun syncGoogleAccountPhotoInternal(
        email: String,
        fromUserAction: Boolean
    ) {
        when (val result = feedRepository.resolveGoogleProfilePhotoResult(getApplication(), email)) {
            is GoogleProfilePhotoResult.Resolved -> {
                if (!result.photoUrl.isNullOrBlank() || !result.displayName.isNullOrBlank()) {
                    prefsRepository.updateSettings { current ->
                        if (!current.connectedGoogleEmail.equals(email, ignoreCase = true)) {
                            current
                        } else {
                            val nextPhoto = if (fromUserAction) {
                                result.photoUrl ?: current.connectedGooglePhotoUrl
                            } else {
                                current.connectedGooglePhotoUrl ?: result.photoUrl
                            }
                            val nextName = result.displayName ?: current.connectedGoogleName
                            current.copy(
                                connectedGooglePhotoUrl = nextPhoto,
                                connectedGoogleName = nextName
                            )
                        }
                    }
                }
                if (fromUserAction && !result.photoUrl.isNullOrBlank()) {
                    showToast("Synced Google account photo")
                }
            }
            is GoogleProfilePhotoResult.NeedsConsent -> {
                if (fromUserAction) {
                    pendingGooglePhotoConsentIntentFlow.value = result.consentIntent
                }
            }
            is GoogleProfilePhotoResult.Failed -> {
                if (fromUserAction) {
                    showToast("Couldn't fetch Google photo automatically; you can pick one manually")
                }
            }
        }
    }

    fun consumePendingGooglePhotoConsentIntent() {
        pendingGooglePhotoConsentIntentFlow.value = null
    }

    fun onGooglePhotoConsentResult(granted: Boolean) {
        if (granted) {
            syncGoogleAccountPhoto(fromUserAction = true)
        } else {
            showToast("Google profile photo access declined")
        }
    }

    fun updateGoogleAccountPhoto(uriString: String?) {
        viewModelScope.launch {
            val cleanUri = uriString?.trim()?.takeIf { it.isNotEmpty() }
            val persisted = if (cleanUri == null) {
                null
            } else if (cleanUri.startsWith("https://", ignoreCase = true) ||
                cleanUri.startsWith("http://", ignoreCase = true)
            ) {
                cleanUri
            } else {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val appContext = getApplication<Application>()
                        appContext.filesDir.listFiles { file ->
                            file.name.startsWith("google_profile_avatar_")
                        }?.forEach { it.delete() }
                        val dest = java.io.File(
                            appContext.filesDir,
                            "google_profile_avatar_${System.currentTimeMillis()}.jpg"
                        )
                        val parsed = Uri.parse(cleanUri)
                        appContext.contentResolver.openInputStream(parsed)?.use { input ->
                            dest.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        } ?: return@runCatching null
                        Uri.fromFile(dest).toString()
                    }.getOrNull()
                }
            }
            prefsRepository.updateSettings {
                it.copy(connectedGooglePhotoUrl = persisted)
            }
            if (persisted != null) {
                showToast("Updated profile picture")
            }
        }
    }

    fun disconnectGoogleAccount() {
        viewModelScope.launch {
            prefsRepository.updateSettings {
                it.copy(
                    connectedGoogleEmail = null,
                    connectedGoogleName = null,
                    connectedGooglePhotoUrl = null
                )
            }
            feedStateFlow.value = FeedUiState.Idle
            showToast("Disconnected Google account")
        }
    }

    fun toggleFeedTopic(topic: FeedTopic) {
        viewModelScope.launch {
            var nextTopics = emptySet<FeedTopic>()
            var activeCustom = emptySet<String>()
            var added = false
            prefsRepository.updateSettings { current ->
                val next = current.feedTopics.toMutableSet()
                if (next.add(topic)) {
                    added = true
                } else if (next.size + current.selectedCustomFeedTopics.size > 1) {
                    next.remove(topic)
                }
                nextTopics = next.toSet()
                activeCustom = current.selectedCustomFeedTopics
                current.copy(feedTopics = next)
            }
            refreshGoogleFeed(
                force = true,
                topicsOverride = nextTopics,
                customTopicsOverride = activeCustom,
                resetForTopicChange = true,
                priorityTopic = if (added) topic else null
            )
        }
    }

    fun addCustomFeedTopic(rawTopic: String) {
        val clean = rawTopic.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) return
        viewModelScope.launch {
            var resolvedTopic = clean
            var currentBuiltIn = emptySet<FeedTopic>()
            var nextSelected = emptySet<String>()
            prefsRepository.updateSettings { current ->
                val existing = current.customFeedTopics.firstOrNull { it.equals(clean, ignoreCase = true) }
                val nextCustom = if (existing != null) {
                    resolvedTopic = existing
                    current.customFeedTopics
                } else {
                    current.customFeedTopics + clean
                }
                val updatedSelected = current.selectedCustomFeedTopics
                    .filterNot { it.equals(resolvedTopic, ignoreCase = true) }
                    .toSet() + resolvedTopic
                currentBuiltIn = current.feedTopics
                nextSelected = updatedSelected
                current.copy(
                    customFeedTopics = nextCustom,
                    selectedCustomFeedTopics = updatedSelected
                )
            }
            refreshGoogleFeed(
                force = true,
                topicsOverride = currentBuiltIn,
                customTopicsOverride = nextSelected,
                resetForTopicChange = true,
                priorityCustomTopic = resolvedTopic
            )
            showToast("Following $resolvedTopic")
        }
    }

    fun toggleCustomFeedTopic(topic: String) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            var currentBuiltIn = emptySet<FeedTopic>()
            var nextSelected = emptySet<String>()
            var addedCustom: String? = null
            prefsRepository.updateSettings { current ->
                val activeMatch = current.selectedCustomFeedTopics.firstOrNull { it.equals(clean, ignoreCase = true) }
                val updated = if (activeMatch != null) {
                    if (current.feedTopics.size + current.selectedCustomFeedTopics.size > 1) {
                        current.selectedCustomFeedTopics - activeMatch
                    } else {
                        current.selectedCustomFeedTopics
                    }
                } else {
                    val canonical = current.customFeedTopics.firstOrNull { it.equals(clean, ignoreCase = true) } ?: clean
                    addedCustom = canonical
                    current.selectedCustomFeedTopics + canonical
                }
                currentBuiltIn = current.feedTopics
                nextSelected = updated
                current.copy(selectedCustomFeedTopics = updated)
            }
            refreshGoogleFeed(
                force = true,
                topicsOverride = currentBuiltIn,
                customTopicsOverride = nextSelected,
                resetForTopicChange = true,
                priorityCustomTopic = addedCustom
            )
        }
    }

    fun removeCustomFeedTopic(topic: String) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            var nextBuiltIn = emptySet<FeedTopic>()
            var nextSelected = emptySet<String>()
            prefsRepository.updateSettings { current ->
                val nextCustom = current.customFeedTopics.filterNot { it.equals(clean, ignoreCase = true) }
                val updatedSelected = current.selectedCustomFeedTopics
                    .filterNot { it.equals(clean, ignoreCase = true) }
                    .toSet()
                val updatedTopics = if (current.feedTopics.isEmpty() && updatedSelected.isEmpty()) {
                    setOf(FeedTopic.TOP_STORIES)
                } else {
                    current.feedTopics
                }
                nextBuiltIn = updatedTopics
                nextSelected = updatedSelected
                current.copy(
                    feedTopics = updatedTopics,
                    customFeedTopics = nextCustom,
                    selectedCustomFeedTopics = updatedSelected
                )
            }
            refreshGoogleFeed(
                force = true,
                topicsOverride = nextBuiltIn,
                customTopicsOverride = nextSelected,
                resetForTopicChange = true
            )
        }
    }

    fun toggleArticleSaved(link: String) {
        viewModelScope.launch {
            prefsRepository.updateSettings { current ->
                val next = current.savedArticleLinks.toMutableSet()
                if (!next.add(link)) next.remove(link)
                current.copy(savedArticleLinks = next)
            }
        }
    }

    fun ensureFeedLoaded() {
        val current = feedStateFlow.value
        if (current is FeedUiState.Idle || current is FeedUiState.Error) {
            refreshGoogleFeed(force = false)
        }
        if (weatherStateFlow.value.dailyForecasts.isEmpty() && !weatherStateFlow.value.isLoading) {
            refreshWeather()
        }
    }

    fun refreshWeather(
        customLocation: CustomWeatherLocation? = currentCustomWeatherLocation(uiState.value.fixelSettings)
    ) {
        viewModelScope.launch {
            val prev = weatherStateFlow.value
            if (prev.dailyForecasts.isEmpty() || customLocation != null) {
                weatherStateFlow.value = prev.copy(isLoading = true)
            }
            val latest = weatherRepository.fetchSevenDayWeather(
                context = getApplication(),
                customLocation = customLocation
            )
            weatherStateFlow.value = if (latest.dailyForecasts.isNotEmpty() || prev.dailyForecasts.isEmpty()) {
                latest
            } else {
                prev.copy(isLoading = false)
            }
            if (latest.currentTempF != null) {
                LauncherPreferencesRepository.saveCachedWeatherSnapshot(
                    context = getApplication(),
                    tempF = latest.currentTempF,
                    weatherCode = latest.currentWeatherCode,
                    conditionLabel = latest.conditionLabel
                )
            }
        }
    }

    fun searchWeatherCities(query: String) {
        citySearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            citySearchResultsFlow.value = emptyList()
            isSearchingCitiesFlow.value = false
            return
        }
        citySearchJob = viewModelScope.launch {
            isSearchingCitiesFlow.value = true
            delay(250L)
            val results = weatherRepository.searchCities(trimmed)
            citySearchResultsFlow.value = results
            isSearchingCitiesFlow.value = false
        }
    }

    fun clearCitySearchResults() {
        citySearchJob?.cancel()
        citySearchResultsFlow.value = emptyList()
        isSearchingCitiesFlow.value = false
    }

    fun selectCustomWeatherLocation(city: CityLocationResult) {
        clearCitySearchResults()
        updateFixelSettings {
            it.copy(
                weatherUseCustomLocation = true,
                weatherCustomCityName = city.displayLabel,
                weatherCustomLatitude = city.latitude,
                weatherCustomLongitude = city.longitude
            )
        }
        showToast("Weather set to ${city.displayLabel}")
    }

    fun useAutomaticWeatherLocation() {
        clearCitySearchResults()
        updateFixelSettings {
            it.copy(weatherUseCustomLocation = false)
        }
        showToast("Using automatic weather location")
    }

    fun addCalendarEvent(dateIso: String, timeLabel: String, title: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        val cleanTime = timeLabel.trim().ifBlank { "All day" }
        viewModelScope.launch {
            prefsRepository.updateSettings { current ->
                val nextIndex = current.calendarEvents.count { it.dateIso == dateIso }
                val newEvent = CalendarEventItem(
                    id = UUID.randomUUID().toString(),
                    dateIso = dateIso,
                    timeLabel = cleanTime,
                    title = cleanTitle,
                    accentIsGreen = nextIndex % 2 == 1
                )
                current.copy(calendarEvents = current.calendarEvents + newEvent)
            }
            showToast("Added event for $dateIso")
        }
    }

    fun removeCalendarEvent(eventId: String) {
        if (eventId.startsWith("gcal_")) {
            showToast("Google Calendar events are managed in your Calendar app")
            return
        }
        viewModelScope.launch {
            prefsRepository.updateSettings { current ->
                current.copy(calendarEvents = current.calendarEvents.filterNot { it.id == eventId })
            }
        }
    }

    fun setGoogleCalendarSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            if (!enabled) {
                prefsRepository.updateSettings { it.copy(googleCalendarSyncEnabled = false) }
                syncedCalendarEventsFlow.value = emptyList()
                showToast("Google Calendar sync turned off")
                return@launch
            }
            if (!GoogleCalendarSyncHelper.hasReadCalendarPermission(appContext)) {
                showToast("Grant calendar permission to sync Google Calendar")
                return@launch
            }
            prefsRepository.updateSettings { it.copy(googleCalendarSyncEnabled = true) }
            refreshSyncedCalendarEvents(showFeedback = true)
        }
    }

    fun refreshSyncedCalendarEvents(showFeedback: Boolean = false) {
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            if (!GoogleCalendarSyncHelper.hasReadCalendarPermission(appContext)) {
                syncedCalendarEventsFlow.value = emptyList()
                if (showFeedback) {
                    showToast("Calendar permission required to sync Google Calendar")
                }
                return@launch
            }
            val preferredEmail = uiState.value.googleAccount.email
            val events = withContext(Dispatchers.IO) {
                GoogleCalendarSyncHelper.queryGoogleCalendarEvents(appContext, preferredEmail)
            }
            syncedCalendarEventsFlow.value = events
            if (showFeedback) {
                showToast(
                    if (events.isNotEmpty()) {
                        "Synced ${events.size} Google Calendar events"
                    } else {
                        "Google Calendar synced (no upcoming events)"
                    }
                )
            }
        }
    }

    fun handleBuiltInWidgetTap(widgetType: WidgetType) {
        val customKey = uiState.value.fixelSettings.styleForWidget(widgetType).tapAppComponentKey
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (customKey != null) {
            if (!launchAssignedTapApp(customKey)) {
                showToast("Assigned app not available")
            }
            return
        }
        when (widgetType) {
            WidgetType.DIGITAL_CLOCK -> openDefaultClockApp()
            WidgetType.CALENDAR -> openCalendarApp()
            WidgetType.WEATHER -> {
                refreshWeather()
                openDefaultWeatherAppIfAvailable()
            }
            WidgetType.WALLPAPER_CHANGER -> changeWallpaperNow(openSettingsIfUnconfigured = true)
        }
    }

    private fun launchAssignedTapApp(componentOrPackage: String): Boolean {
        val apps = uiState.value.installedApps
        val matched = apps.firstOrNull {
            it.componentKey == componentOrPackage || it.packageName == componentOrPackage
        }
        if (matched != null) {
            launchApp(matched)
            return true
        }
        val pkg = componentOrPackage.substringBefore('/')
        val appContext = getApplication<Application>()
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        return if (launchIntent != null) {
            runCatching {
                appContext.startActivity(launchIntent)
                closeTransientOverlays()
                true
            }.getOrDefault(false)
        } else {
            false
        }
    }

    fun openDefaultClockApp() {
        val appContext = getApplication<Application>()
        val pm = appContext.packageManager
        val clockIntents = listOf(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory("android.intent.category.APP_CLOCK")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
        for (intent in clockIntents) {
            if (intent.resolveActivity(pm) != null) {
                val started = runCatching {
                    appContext.startActivity(intent)
                    true
                }.getOrDefault(false)
                if (started) {
                    closeTransientOverlays()
                    return
                }
            }
        }
        val clockKeywords = listOf(
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.sec.android.app.clockpackage",
            "com.oneplus.deskclock",
            "com.coloros.alarmclock",
            "deskclock",
            "alarmclock",
            "clock"
        )
        val fallbackApp = findInstalledAppByPriority(clockKeywords, exactLabelFallback = "clock")
        if (fallbackApp != null) {
            launchApp(fallbackApp)
            return
        }
        showToast("No clock app found")
    }

    private fun openDefaultWeatherAppIfAvailable() {
        val appContext = getApplication<Application>()
        val pm = appContext.packageManager
        val weatherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory("android.intent.category.APP_WEATHER")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (weatherIntent.resolveActivity(pm) != null) {
            val started = runCatching {
                appContext.startActivity(weatherIntent)
                true
            }.getOrDefault(false)
            if (started) {
                closeTransientOverlays()
                return
            }
        }
        val weatherKeywords = listOf(
            "com.google.android.apps.weather",
            "com.samsung.android.weather",
            "com.sec.android.daemonapp",
            "com.miui.weather2",
            "weather"
        )
        val fallbackApp = findInstalledAppByPriority(weatherKeywords, exactLabelFallback = "weather")
        if (fallbackApp != null) {
            launchApp(fallbackApp)
        }
    }

    fun openCalendarApp() {
        val app = getApplication<Application>()
        val calIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (calIntent.resolveActivity(app.packageManager) != null) {
            val opened = runCatching {
                app.startActivity(calIntent)
                true
            }.getOrDefault(false)
            if (opened) {
                closeTransientOverlays()
                return
            }
        }
        val calendarKeywords = listOf(
            "com.google.android.calendar",
            "com.android.calendar",
            "com.samsung.android.calendar",
            "calendar"
        )
        val fallbackApp = findInstalledAppByPriority(calendarKeywords, exactLabelFallback = "calendar")
        if (fallbackApp != null) {
            launchApp(fallbackApp)
            return
        }
        showToast("No calendar app found")
    }

    private fun findInstalledAppByPriority(
        packageKeywords: List<String>,
        exactLabelFallback: String
    ): AppInfo? {
        val apps = uiState.value.installedApps
        if (apps.isEmpty()) return null
        for (keyword in packageKeywords) {
            apps.firstOrNull { it.packageName.equals(keyword, ignoreCase = true) }?.let { return it }
            apps.firstOrNull { it.packageName.contains(keyword, ignoreCase = true) }?.let { return it }
        }
        return apps.firstOrNull { it.label.equals(exactLabelFallback, ignoreCase = true) }
            ?: apps.firstOrNull { it.label.contains(exactLabelFallback, ignoreCase = true) }
    }

    private fun recordSeenFeedArticles(articles: List<FeedArticle>) {
        if (articles.isEmpty()) return
        articles.take(12).forEach { article ->
            seenFeedUrls.add(article.link)
        }
        while (seenFeedUrls.size > 72) {
            val first = seenFeedUrls.firstOrNull() ?: break
            seenFeedUrls.remove(first)
        }
    }

    private fun preloadGoogleFeed(
        topics: Set<FeedTopic>,
        customTopics: Set<String>,
        accountEmail: String?
    ) {
        if (feedStateFlow.value is FeedUiState.Loaded || feedStateFlow.value is FeedUiState.Loading || feedRefreshJob?.isActive == true) {
            return
        }
        refreshWeather()
        feedStateFlow.value = FeedUiState.Loading
        val generationSnapshot = feedRefreshGeneration
        lateinit var launchedJob: Job
        launchedJob = viewModelScope.launch {
            when (
                val result = feedRepository.fetchPersonalizedFeed(
                    topics = topics,
                    accountEmail = accountEmail,
                    refreshGeneration = generationSnapshot,
                    previouslySeenUrls = seenFeedUrls.toSet(),
                    customTopics = customTopics
                )
            ) {
                is FeedLoadResult.Success -> {
                    if (feedRefreshJob === launchedJob) {
                        recordSeenFeedArticles(result.articles)
                        feedStateFlow.value = FeedUiState.Loaded(result.articles)
                    }
                }
                is FeedLoadResult.Error -> {
                    if (feedRefreshJob === launchedJob) {
                        feedStateFlow.value = FeedUiState.Error(result.message)
                    }
                }
            }
        }
        feedRefreshJob = launchedJob
    }

    fun refreshGoogleFeed(
        force: Boolean = true,
        topicsOverride: Set<FeedTopic>? = null,
        customTopicsOverride: Set<String>? = null,
        resetForTopicChange: Boolean = false,
        priorityTopic: FeedTopic? = null,
        priorityCustomTopic: String? = null
    ) {
        if (!force && (feedStateFlow.value is FeedUiState.Loaded || feedStateFlow.value is FeedUiState.Loading || isFeedRefreshingFlow.value)) {
            return
        }
        val state = uiState.value
        val resolvedTopics = topicsOverride ?: state.settings.feedTopics
        val resolvedCustomTopics = customTopicsOverride ?: state.settings.selectedCustomFeedTopics
        val accountEmail = state.googleAccount.email

        if (force) {
            feedRefreshJob?.cancel()
            feedRefreshGeneration += 1
        } else if (feedRefreshJob?.isActive == true) {
            return
        }

        if (resetForTopicChange) {
            seenFeedUrls.clear()
        } else {
            refreshWeather()
        }

        val hadArticles = !resetForTopicChange && feedStateFlow.value is FeedUiState.Loaded
        if (hadArticles) {
            isFeedRefreshingFlow.value = true
        } else {
            isFeedRefreshingFlow.value = false
            feedStateFlow.value = FeedUiState.Loading
        }

        val generationSnapshot = feedRefreshGeneration
        lateinit var launchedJob: Job
        launchedJob = viewModelScope.launch {
            try {
                when (
                    val result = feedRepository.fetchPersonalizedFeed(
                        topics = resolvedTopics,
                        accountEmail = accountEmail,
                        refreshGeneration = generationSnapshot,
                        previouslySeenUrls = if (resetForTopicChange) emptySet() else seenFeedUrls.toSet(),
                        customTopics = resolvedCustomTopics,
                        priorityTopic = priorityTopic,
                        priorityCustomTopic = priorityCustomTopic
                    )
                ) {
                    is FeedLoadResult.Success -> {
                        if (feedRefreshJob === launchedJob) {
                            recordSeenFeedArticles(result.articles)
                            feedStateFlow.value = FeedUiState.Loaded(result.articles)
                        }
                    }
                    is FeedLoadResult.Error -> {
                        if (feedRefreshJob === launchedJob) {
                            if (hadArticles) {
                                showToast(result.message)
                            } else {
                                feedStateFlow.value = FeedUiState.Error(result.message)
                            }
                        }
                    }
                }
            } finally {
                if (feedRefreshJob === launchedJob) {
                    isFeedRefreshingFlow.value = false
                }
            }
        }
        feedRefreshJob = launchedJob
    }

    fun openArticleUrl(url: String) {
        appRepository.openUrl(url)
    }

    fun launchApp(
        app: AppInfo,
        sourceBounds: android.graphics.Rect? = null,
        hostView: android.view.View? = null
    ) {
        val fixel = uiState.value.fixelSettings
        val launched = appRepository.launchApp(
            app = app,
            sourceBounds = sourceBounds,
            hostView = hostView,
            launchAnimation = fixel.appLaunchAnimation,
            speedMultiplier = fixel.animationScale
        )
        if (launched) {
            viewModelScope.launch {
                prefsRepository.recordAppLaunch(app.componentKey)
            }
            closeTransientOverlays()
        } else {
            showToast("Unable to launch ${app.label}")
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        if (!appRepository.launchShortcut(shortcut)) {
            showToast("Shortcut unavailable")
        }
        dismissContextMenu()
    }

    fun openDrawer(focusSearch: Boolean = false) {
        showHomeMenuFlow.value = false
        contextTargetFlow.value = null
        openFolderSelectionFlow.value = null to null
        selectedExternalWidgetOverlayIdFlow.value = null
        isDrawerOpenFlow.value = true
        if (!focusSearch) {
            searchQueryFlow.value = ""
        }
    }

    fun closeDrawer() {
        isDrawerOpenFlow.value = false
        searchQueryFlow.value = ""
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun openWebSearch(query: String = searchQueryFlow.value) {
        appRepository.openWebSearch(query, uiState.value.fixelSettings.searchProvider)
    }

    fun openVoiceSearch() {
        if (!appRepository.openVoiceSearch()) {
            openDrawer(focusSearch = true)
            showToast("Voice search unavailable on this device")
        }
    }

    fun openQuickSettingsAction(action: String) {
        appRepository.openSettingsAction(action)
    }

    fun openDefaultHomeSettings() {
        appRepository.openDefaultHomeSettings()
    }

    fun handleSwipeDownOnHome() {
        val actionLabel = uiState.value.fixelSettings.swipeDownAction.lowercase()
        when {
            actionLabel.contains("none") -> Unit
            actionLabel.contains("search") -> openDrawer(focusSearch = true)
            actionLabel.contains("drawer") -> openDrawer(focusSearch = false)
            actionLabel.contains("settings") && !actionLabel.contains("quick") ->
                openModal(ActiveModalSheet.LAWNCHAIR_SETTINGS)
            else -> {
                if (!appRepository.expandNotificationsPanel()) {
                    openQuickSettingsAction(Settings.ACTION_SETTINGS)
                }
            }
        }
    }

    fun handleDoubleTapOnHome() {
        val fixel = uiState.value.fixelSettings
        val actionLabel = fixel.doubleTapAction.lowercase()
        when {
            actionLabel.contains("none") -> Unit
            actionLabel.contains("turn off") ||
                actionLabel.contains("screen off") ||
                actionLabel.contains("lock") -> {
                performDoubleTapScreenOff(fixel.doubleTapScreenOffMode)
            }
            actionLabel.contains("search") -> openDrawer(focusSearch = true)
            actionLabel.contains("drawer") -> openDrawer(focusSearch = false)
            actionLabel.contains("settings") && !actionLabel.contains("quick") ->
                openModal(ActiveModalSheet.LAWNCHAIR_SETTINGS)
            actionLabel.contains("quick") || actionLabel.contains("notification") -> {
                if (!appRepository.expandNotificationsPanel()) {
                    openQuickSettingsAction(Settings.ACTION_SETTINGS)
                }
            }
            else -> openDrawer(focusSearch = true)
        }
    }

    fun performDoubleTapScreenOff(
        mode: com.example.model.DoubleTapScreenOffMode = uiState.value.fixelSettings.doubleTapScreenOffMode
    ) {
        val appContext = getApplication<Application>()
        when (mode) {
            com.example.model.DoubleTapScreenOffMode.INSTANT_LOCK -> {
                if (!com.example.data.FixelPermissionsHelper.lockScreenWithDeviceAdmin(appContext) &&
                    !com.example.service.FixelScreenLockAccessibilityService.lockScreenNow()
                ) {
                    screenOffPermissionPromptFlow.value = true
                }
            }
            com.example.model.DoubleTapScreenOffMode.AUTO_SLEEP -> {
                if (com.example.service.FixelScreenLockAccessibilityService.lockScreenNow()) {
                    return
                }
                if (com.example.data.FixelPermissionsHelper.triggerAutoSleepWithWriteSettings(appContext)) {
                    autoSleepOverlayActiveFlow.value = true
                    autoSleepRestoreJob?.cancel()
                    autoSleepRestoreJob = null
                    return
                }
                if (com.example.data.FixelPermissionsHelper.lockScreenWithDeviceAdmin(appContext)) {
                    return
                }
                screenOffPermissionPromptFlow.value = true
            }
        }
    }

    fun onSystemScreenOff() {
        val appContext = getApplication<Application>()
        if (!autoSleepOverlayActiveFlow.value) {
            com.example.data.FixelPermissionsHelper.restorePendingScreenTimeoutIfNeeded(appContext)
            return
        }
        autoSleepRestoreJob?.cancel()
        autoSleepRestoreJob = viewModelScope.launch {
            delay(1_200L)
            com.example.data.FixelPermissionsHelper.restorePendingScreenTimeoutIfNeeded(appContext)
        }
    }

    fun cancelPendingAutoSleepRestore() {
        autoSleepOverlayActiveFlow.value = false
        autoSleepRestoreJob?.cancel()
        autoSleepRestoreJob = null
    }

    fun cancelAutoSleepDimOverlay() {
        cancelPendingAutoSleepRestore()
        com.example.data.FixelPermissionsHelper.restorePendingScreenTimeoutIfNeeded(getApplication())
    }

    fun dismissScreenOffPermissionPrompt() {
        screenOffPermissionPromptFlow.value = false
    }

    fun updateCurrentHomePage(page: Int) {
        currentActiveHomePage = page.coerceAtLeast(0)
    }

    private fun isSettingsModal(sheet: ActiveModalSheet): Boolean = when (sheet) {
        ActiveModalSheet.LAWNCHAIR_SETTINGS,
        ActiveModalSheet.ICON_SETTINGS,
        ActiveModalSheet.PERMISSIONS,
        ActiveModalSheet.HIDDEN_APPS -> true
        else -> false
    }

    fun returnToMainHomeScreen() {
        if (autoSleepOverlayActiveFlow.value) {
            cancelAutoSleepDimOverlay()
        }
        closeTransientOverlays()
        if (isSettingsModal(activeModalFlow.value)) {
            minimizeSettings(minimizedSettingsRouteFlow.value)
        } else {
            closeModal()
        }
        currentActiveHomePage = 0
        returnToMainHomeSignalFlow.value += 1L
    }

    fun setShowHomeActionMenu(show: Boolean) {
        selectedExternalWidgetOverlayIdFlow.value = null
        widgetActionMenuIdFlow.value = null
        showHomeMenuFlow.value = show
    }

    fun openModal(sheet: ActiveModalSheet) {
        showHomeMenuFlow.value = false
        contextTargetFlow.value = null
        selectedExternalWidgetOverlayIdFlow.value = null
        widgetActionMenuIdFlow.value = null
        if (sheet != ActiveModalSheet.WIDGETS_PICKER) {
            replacingWidgetIdFlow.value = null
        }
        if (sheet != ActiveModalSheet.CLOCK_OPTIONS) {
            editingClockWidgetIdFlow.value = null
        }
        if (isSettingsModal(sheet)) {
            isSettingsMinimizedFlow.value = false
            minimizedSettingsModalFlow.value = null
            minimizedSettingsRouteFlow.value = null
        }
        activeModalFlow.value = sheet
        if (sheet == ActiveModalSheet.WIDGETS_PICKER) {
            refreshInstalledWidgets()
        }
    }

    fun openClockOptions(widgetId: String? = null) {
        showHomeMenuFlow.value = false
        contextTargetFlow.value = null
        selectedExternalWidgetOverlayIdFlow.value = null
        widgetActionMenuIdFlow.value = null
        editingClockWidgetIdFlow.value = widgetId
        activeModalFlow.value = ActiveModalSheet.CLOCK_OPTIONS
    }

    fun minimizeSettings(currentRoute: String? = null) {
        val currentModal = activeModalFlow.value
        val modalToSave = if (isSettingsModal(currentModal)) {
            currentModal
        } else {
            minimizedSettingsModalFlow.value ?: ActiveModalSheet.LAWNCHAIR_SETTINGS
        }
        minimizedSettingsModalFlow.value = modalToSave
        if (!currentRoute.isNullOrBlank()) {
            minimizedSettingsRouteFlow.value = currentRoute
        }
        isSettingsMinimizedFlow.value = true
        editingClockWidgetIdFlow.value = null
        replacingWidgetIdFlow.value = null
        activeModalFlow.value = ActiveModalSheet.NONE
    }

    fun resumeMinimizedSettings() {
        val modal = minimizedSettingsModalFlow.value ?: ActiveModalSheet.LAWNCHAIR_SETTINGS
        showHomeMenuFlow.value = false
        contextTargetFlow.value = null
        selectedExternalWidgetOverlayIdFlow.value = null
        widgetActionMenuIdFlow.value = null
        isDrawerOpenFlow.value = false
        openFolderSelectionFlow.value = null to null
        isSettingsMinimizedFlow.value = false
        activeModalFlow.value = modal
    }

    fun dismissMinimizedSettings() {
        isSettingsMinimizedFlow.value = false
        minimizedSettingsModalFlow.value = null
        minimizedSettingsRouteFlow.value = null
    }

    fun closeModal() {
        if (isSettingsModal(activeModalFlow.value)) {
            isSettingsMinimizedFlow.value = false
            minimizedSettingsModalFlow.value = null
            minimizedSettingsRouteFlow.value = null
        }
        editingClockWidgetIdFlow.value = null
        replacingWidgetIdFlow.value = null
        activeModalFlow.value = ActiveModalSheet.NONE
    }

    fun openFolder(
        folderId: String?,
        anchorBounds: com.example.ui.components.FolderAnchorBounds? = null
    ) {
        selectedExternalWidgetOverlayIdFlow.value = null
        widgetActionMenuIdFlow.value = null
        openFolderSelectionFlow.value = folderId to anchorBounds
    }

    fun openContextMenu(target: ContextMenuTarget) {
        showHomeMenuFlow.value = false
        selectedExternalWidgetOverlayIdFlow.value = null
        widgetActionMenuIdFlow.value = null
        contextTargetFlow.value = target
        contextShortcutsFlow.value = appRepository.getAppShortcuts(target.app.packageName)
    }

    fun dismissContextMenu() {
        contextTargetFlow.value = null
        contextShortcutsFlow.value = emptyList()
    }

    fun dismissExternalWidgetOverlay() {
        selectedExternalWidgetOverlayIdFlow.value = null
        widgetActionMenuIdFlow.value = null
    }

    fun toggleExternalWidgetOverlay(appWidgetId: Int) {
        val target = uiState.value.homeItems
            .filterIsInstance<HomeExternalWidgetItem>()
            .firstOrNull { it.appWidgetId == appWidgetId }
        if (target != null) {
            selectedExternalWidgetOverlayIdFlow.value = target.id
            widgetActionMenuIdFlow.value = target.id
        }
    }

    fun toggleWidgetOverlay(itemId: String) {
        selectedExternalWidgetOverlayIdFlow.value = itemId
        widgetActionMenuIdFlow.value = itemId
    }

    fun dismissWidgetActionMenu() {
        widgetActionMenuIdFlow.value = null
    }

    fun startResizingWidget(itemId: String) {
        if (isHomeLocked()) {
            widgetActionMenuIdFlow.value = null
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        widgetActionMenuIdFlow.value = null
        selectedExternalWidgetOverlayIdFlow.value = itemId
    }

    fun startReplacingWidget(itemId: String) {
        if (isHomeLocked()) {
            widgetActionMenuIdFlow.value = null
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        widgetActionMenuIdFlow.value = null
        selectedExternalWidgetOverlayIdFlow.value = null
        replacingWidgetIdFlow.value = itemId
        activeModalFlow.value = ActiveModalSheet.WIDGETS_PICKER
        refreshInstalledWidgets()
    }

    fun updateFixelSettings(transform: (FixelSettingsState) -> FixelSettingsState) {
        viewModelScope.launch {
            fixelSettingsMutex.withLock {
                var discoveredTurnedOn = false
                var gridChanged = false
                var iconAppearanceChanged = false
                var oldColsForReflow = GridSize.GRID_6X6.columns
                var newGridSize = GridSize.GRID_6X6
                prefsRepository.updateFixelSettings { current ->
                    val candidate = transform(current)
                    val clampedGrid = GridSize.clamped(candidate.gridColumns, candidate.gridRows)
                    if (clampedGrid.columns != current.gridColumns || clampedGrid.rows != current.gridRows) {
                        gridChanged = true
                        oldColsForReflow = current.gridColumns
                        newGridSize = clampedGrid
                    }
                    if (candidate.activeIconPackId != current.activeIconPackId ||
                        candidate.iconShape != current.iconShape ||
                        candidate.monochromeThemedIcons != current.monochromeThemedIcons ||
                        candidate.perAppIconPackOverrides != current.perAppIconPackOverrides
                    ) {
                        iconAppearanceChanged = true
                    }
                    if (!current.discoverEnabled && candidate.discoverEnabled) {
                        discoveredTurnedOn = true
                    }
                    candidate.copy(gridColumns = clampedGrid.columns, gridRows = clampedGrid.rows)
                }
                if (iconAppearanceChanged) {
                    appIconCache.clearPackCache()
                }
                if (gridChanged) {
                    val currentItems = uiState.value.homeItems
                    if (currentItems.isNotEmpty()) {
                        val adjusted = reflowHomeItemsForGrid(
                            items = currentItems,
                            oldCols = oldColsForReflow,
                            newCols = newGridSize.columns,
                            newRows = newGridSize.rows
                        )
                        commitHomeItemsOptimistically(adjusted)
                    }
                    refreshInstalledWidgets()
                }
                if (discoveredTurnedOn) {
                    ensureFeedLoaded()
                }
            }
        }
    }

    fun setPerAppIconPackOverride(packageName: String, packId: String?) {
        updateFixelSettings { current ->
            val updatedMap = current.perAppIconPackOverrides.toMutableMap()
            if (packId.isNullOrBlank()) {
                updatedMap.remove(packageName)
            } else {
                updatedMap[packageName] = packId
            }
            current.copy(perAppIconPackOverrides = updatedMap)
        }
    }

    fun toggleHiddenPackage(packageName: String) {
        updateFixelSettings { current ->
            val next = current.hiddenPackages.toMutableSet()
            if (!next.add(packageName)) {
                next.remove(packageName)
            }
            current.copy(hiddenPackages = next)
        }
    }

    fun buildFixelBackupJson(): String {
        val state = uiState.value
        return FixelSettingsPrefsCodec.encodeFixelBackupJson(
            state = state.fixelSettings,
            legacy = state.settings,
            dockKeys = state.dockApps.map { it.componentKey },
            homeItems = state.homeItems
        )
    }

    fun saveBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val json = buildFixelBackupJson()
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } != null
                }.getOrDefault(false)
            }
            if (saved) {
                val stamp = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
                updateFixelSettings { it.copy(lastBackupLabel = stamp) }
                showToast("Backup file saved ($stamp)")
            } else {
                showToast("Could not write backup file")
            }
        }
    }

    fun restoreFixelBackup(rawJson: String) {
        val state = uiState.value
        val parsed = ExternalLauncherBackupImporter.importFromText(
            rawText = rawJson,
            currentSettings = state.fixelSettings,
            installedApps = state.installedApps,
            availableIconPacks = state.availableIconPacks
        )
        applyExternalRestoreResult(parsed)
    }

    fun restoreBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val state = uiState.value
            val displayName = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    }
                }.getOrNull() ?: uri.lastPathSegment
            }
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
            }
            if (bytes == null || bytes.isEmpty()) {
                showToast("Could not read selected backup file")
                return@launch
            }
            val parsed = withContext(Dispatchers.IO) {
                ExternalLauncherBackupImporter.importFromBytes(
                    bytes = bytes,
                    fileName = displayName,
                    currentSettings = state.fixelSettings,
                    installedApps = state.installedApps,
                    availableIconPacks = state.availableIconPacks,
                    context = app
                )
            }
            applyExternalRestoreResult(parsed)
        }
    }

    private fun applyExternalRestoreResult(result: Result<ExternalLauncherRestoreResult>) {
        result.onSuccess { restored ->
            viewModelScope.launch {
                val prev = uiState.value.fixelSettings
                val next = restored.restoredSettings
                val clamped = GridSize.clamped(next.gridColumns, next.gridRows)
                val restoredHomeItems = restored.restoredHomeItems
                if (!restoredHomeItems.isNullOrEmpty()) {
                    openFolderSelectionFlow.value = null to null
                    selectedExternalWidgetOverlayIdFlow.value = null
                    widgetActionMenuIdFlow.value = null
                    prefsRepository.updateFixelSettings {
                        next.copy(gridColumns = clamped.columns, gridRows = clamped.rows)
                    }
                    commitHomeItemsOptimistically(restoredHomeItems)
                } else if (next.gridColumns != prev.gridColumns || next.gridRows != prev.gridRows) {
                    val currentItems = uiState.value.homeItems
                    if (currentItems.isNotEmpty()) {
                        val adjusted = reflowHomeItemsForGrid(
                            items = currentItems,
                            oldCols = prev.gridColumns,
                            newCols = clamped.columns,
                            newRows = clamped.rows
                        )
                        commitHomeItemsOptimistically(adjusted)
                    }
                    prefsRepository.updateFixelSettings {
                        next.copy(gridColumns = clamped.columns, gridRows = clamped.rows)
                    }
                } else {
                    prefsRepository.updateFixelSettings { next }
                }
                val restoredDock = restored.restoredDockKeys
                if (!restoredDock.isNullOrEmpty()) {
                    commitDockKeysOptimistically(restoredDock.take(next.dockIconCount.coerceIn(3, 7)))
                }
                if (next.activeIconPackId != prev.activeIconPackId ||
                    next.iconShape != prev.iconShape ||
                    next.monochromeThemedIcons != prev.monochromeThemedIcons ||
                    !restored.restoredHomeItems.isNullOrEmpty() ||
                    !restoredDock.isNullOrEmpty()
                ) {
                    appIconCache.clearPackCache()
                }
                showToast(restored.summary)
            }
        }.onFailure { err ->
            showToast(err.message ?: "Invalid backup format")
        }
    }

    fun setIconScale(scale: Float) {
        val clamped = scale.coerceIn(0.64f, 1.30f)
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(iconScale = clamped) }
        }
    }

    fun selectDrawerColumns(columns: Int) {
        viewModelScope.launch {
            val sanitized = if (columns == 0) 0 else columns.coerceIn(GridSize.MIN_COLS, GridSize.MAX_COLS)
            prefsRepository.updateSettings { it.copy(drawerColumns = sanitized) }
        }
    }

    fun selectIconPack(iconPackId: String) {
        viewModelScope.launch {
            appIconCache.clearPackCache()
            prefsRepository.updateSettings { it.copy(selectedIconPackId = iconPackId) }
        }
    }

    fun selectIconShape(shape: IconShapeOption) {
        viewModelScope.launch {
            appIconCache.clearPackCache()
            prefsRepository.updateSettings { it.copy(iconShape = shape) }
        }
    }

    fun setThemedIconsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            appIconCache.clearPackCache()
            prefsRepository.updateSettings { it.copy(themedIconsEnabled = enabled) }
        }
    }

    fun setThemedIconsInDrawer(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(themedIconsInDrawer = enabled) }
        }
    }

    fun selectAdaptiveColorStyle(style: AdaptiveIconColorStyle) {
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(adaptiveColorStyle = style) }
        }
    }

    fun setLabelTextScale(scale: Float) {
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(labelTextScale = scale.coerceIn(0.85f, 2.00f)) }
        }
    }

    fun setTwoLineLabels(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(twoLineLabels = enabled) }
        }
    }

    fun resetIconSettings() {
        viewModelScope.launch {
            prefsRepository.updateSettings {
                it.copy(
                    iconScale = 1.0f,
                    selectedIconPackId = BuiltInIconPack.SYSTEM.id,
                    iconShape = IconShapeOption.CIRCLE,
                    themedIconsEnabled = false,
                    themedIconsInDrawer = true,
                    adaptiveColorStyle = AdaptiveIconColorStyle.WALLPAPER_TONAL,
                    labelTextScale = 1.0f,
                    twoLineLabels = false,
                    showHomeLabels = true,
                    showDrawerLabels = true
                )
            }
            prefsRepository.updateFixelSettings {
                it.copy(
                    homeIconSizeDp = 56f,
                    drawerIconSizeDp = 54f,
                    textScale = 1.0f
                )
            }
            showToast("Icon settings reset")
        }
    }

    fun selectGridSize(gridSize: GridSize) {
        val clamped = GridSize.clamped(gridSize.columns, gridSize.rows)
        viewModelScope.launch {
            fixelSettingsMutex.withLock {
                val state = uiState.value
                val oldCols = state.settings.gridSize.columns
                val currentItems = state.homeItems
                if (currentItems.isNotEmpty() && (clamped.columns != oldCols || clamped.rows != state.settings.gridSize.rows)) {
                    val adjusted = reflowHomeItemsForGrid(
                        items = currentItems,
                        oldCols = oldCols,
                        newCols = clamped.columns,
                        newRows = clamped.rows
                    )
                    commitHomeItemsOptimistically(adjusted)
                }
                prefsRepository.updateSettings { it.copy(gridSize = clamped) }
                refreshInstalledWidgets()
            }
        }
    }

    private fun reflowHomeItemsForGrid(
        items: List<HomeItem>,
        oldCols: Int,
        newCols: Int,
        newRows: Int
    ): List<HomeItem> {
        val result = mutableListOf<HomeItem>()
        // Place widgets first so icons can flow around them cleanly
        val ordered = items.sortedBy {
            when (it) {
                is HomeWidgetItem, is HomeExternalWidgetItem -> 0
                else -> 1
            }
        }
        ordered.forEach { item ->
            val oldRow = (item.cellIndex / oldCols.coerceAtLeast(1)).coerceAtLeast(0)
            val oldCol = (item.cellIndex % oldCols.coerceAtLeast(1)).coerceAtLeast(0)
            when (item) {
                is HomeWidgetItem -> {
                    val spanCols = item.spanCols.coerceIn(1, newCols)
                    val spanRows = item.spanRows.coerceIn(1, newRows)
                    val col = oldCol.coerceIn(0, newCols - spanCols)
                    val row = oldRow.coerceIn(0, newRows - spanRows)
                    val occupied = occupiedCellsOnPage(result, item.page, newCols)
                    val targetCell = findNearestFreeSpanOnPage(
                        occupied = occupied,
                        preferredRow = row,
                        preferredCol = col,
                        spanCols = spanCols,
                        spanRows = spanRows,
                        cols = newCols,
                        rows = newRows
                    )
                    if (targetCell != null) {
                        result.add(
                            item.copy(
                                cellIndex = targetCell,
                                spanCols = spanCols,
                                spanRows = spanRows
                            )
                        )
                    } else {
                        val fallback = findSpotForSpan(result, spanCols, spanRows, newCols, newRows, item.page + 1)
                        if (fallback != null) {
                            result.add(
                                item.copy(
                                    page = fallback.first,
                                    cellIndex = fallback.second,
                                    spanCols = spanCols,
                                    spanRows = spanRows
                                )
                            )
                        } else {
                            result.add(item.copy(cellIndex = row * newCols + col, spanCols = spanCols, spanRows = spanRows))
                        }
                    }
                }
                is HomeExternalWidgetItem -> {
                    val spanCols = item.spanCols.coerceIn(1, newCols)
                    val spanRows = item.spanRows.coerceIn(1, newRows)
                    val col = oldCol.coerceIn(0, newCols - spanCols)
                    val row = oldRow.coerceIn(0, newRows - spanRows)
                    val occupied = occupiedCellsOnPage(result, item.page, newCols)
                    val targetCell = findNearestFreeSpanOnPage(
                        occupied = occupied,
                        preferredRow = row,
                        preferredCol = col,
                        spanCols = spanCols,
                        spanRows = spanRows,
                        cols = newCols,
                        rows = newRows
                    )
                    if (targetCell != null) {
                        result.add(
                            item.copy(
                                cellIndex = targetCell,
                                spanCols = spanCols,
                                spanRows = spanRows
                            )
                        )
                    } else {
                        val fallback = findSpotForSpan(result, spanCols, spanRows, newCols, newRows, item.page + 1)
                        if (fallback != null) {
                            result.add(
                                item.copy(
                                    page = fallback.first,
                                    cellIndex = fallback.second,
                                    spanCols = spanCols,
                                    spanRows = spanRows
                                )
                            )
                        } else {
                            result.add(item.copy(cellIndex = row * newCols + col, spanCols = spanCols, spanRows = spanRows))
                        }
                    }
                }
                is HomeAppItem -> {
                    val occupied = occupiedCellsOnPage(result, item.page, newCols)
                    val preferredCell = if (oldRow < newRows && oldCol < newCols) {
                        oldRow * newCols + oldCol
                    } else {
                        -1
                    }
                    if (preferredCell >= 0 && preferredCell !in occupied) {
                        result.add(item.copy(cellIndex = preferredCell))
                    } else {
                        val spot = findSpotForSpan(result, 1, 1, newCols, newRows, item.page)
                        if (spot != null) {
                            result.add(item.copy(page = spot.first, cellIndex = spot.second))
                        }
                    }
                }
                is HomeFolderItem -> {
                    val occupied = occupiedCellsOnPage(result, item.page, newCols)
                    val preferredCell = if (oldRow < newRows && oldCol < newCols) {
                        oldRow * newCols + oldCol
                    } else {
                        -1
                    }
                    if (preferredCell >= 0 && preferredCell !in occupied) {
                        result.add(item.copy(cellIndex = preferredCell))
                    } else {
                        val spot = findSpotForSpan(result, 1, 1, newCols, newRows, item.page)
                        if (spot != null) {
                            result.add(item.copy(page = spot.first, cellIndex = spot.second))
                        }
                    }
                }
            }
        }
        return result
    }

    private fun findNearestFreeSpanOnPage(
        occupied: Set<Int>,
        preferredRow: Int,
        preferredCol: Int,
        spanCols: Int,
        spanRows: Int,
        cols: Int,
        rows: Int
    ): Int? {
        fun fitsAt(r: Int, c: Int): Boolean {
            for (dr in 0 until spanRows) {
                for (dc in 0 until spanCols) {
                    if ((r + dr) * cols + (c + dc) in occupied) return false
                }
            }
            return true
        }
        if (fitsAt(preferredRow, preferredCol)) return preferredRow * cols + preferredCol
        for (r in 0..(rows - spanRows)) {
            for (c in 0..(cols - spanCols)) {
                if (fitsAt(r, c)) return r * cols + c
            }
        }
        return null
    }

    fun selectSwipeDownAction(action: SwipeDownAction) {
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(swipeDownAction = action) }
        }
    }

    fun selectTwoFingerSwipeAction(action: TwoFingerSwipeAction) {
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(twoFingerSwipeAction = action) }
        }
    }

    fun searchScreenRegionWithLens(screenshot: Bitmap?, normalizedCrop: RectF?) {
        viewModelScope.launch {
            val uri = screenshot?.let {
                appRepository.saveScreenBitmapAndGetUri(it, normalizedCrop)
            }
            appRepository.openGoogleLensWithImage(uri)
        }
    }

    fun translateScreenRegion(screenshot: Bitmap?, normalizedCrop: RectF?, textQuery: String? = null) {
        viewModelScope.launch {
            val uri = if (textQuery.isNullOrBlank()) {
                screenshot?.let { appRepository.saveScreenBitmapAndGetUri(it, normalizedCrop) }
            } else {
                null
            }
            appRepository.openScreenTranslate(uri, textQuery)
        }
    }

    fun launchSystemCircleToSearchOrAssist() {
        if (!appRepository.openSystemCircleToSearchOrAssist()) {
            showToast("System assistant unavailable; circle a region on screen")
        }
    }

    fun selectWallpaperPreset(preset: WallpaperPreset) {
        optimisticWallpaperGeneration++
        optimisticWallpaperUriFlow.value = null
        wallpaperApplyJob?.cancel()
        viewModelScope.launch {
            prefsRepository.updateSettings {
                it.copy(
                    selectedWallpaperId = preset.id,
                    customWallpaperUri = null,
                    wallpaperAutoRotateEnabled = false
                )
            }
            WallpaperWidgetProvider.requestWidgetUpdate(getApplication())
        }
    }

    fun selectCustomWallpaperUri(uriString: String) {
        val gen = ++optimisticWallpaperGeneration
        optimisticWallpaperUriFlow.value = uriString
        wallpaperApplyJob?.cancel()
        viewModelScope.launch {
            try {
                prefsRepository.updateSettings {
                    it.copy(
                        customWallpaperUri = uriString,
                        wallpaperAutoRotateEnabled = false
                    )
                }
            } finally {
                if (optimisticWallpaperGeneration == gen) {
                    optimisticWallpaperUriFlow.value = null
                }
            }
            WallpaperWidgetProvider.requestWidgetUpdate(getApplication())
        }
    }

    fun importWallpaperFolder(treeUri: Uri) {
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            val oldTreeUri = uiState.value.settings.wallpaperFolderTreeUri
            val treeStr = treeUri.toString()

            val persisted = WallpaperFolderManager.persistTreePermission(appContext, treeUri)
            if (!persisted) {
                prefsRepository.updateSettings {
                    it.copy(
                        wallpaperAutoRotateEnabled = false,
                        wallpaperRotationError = "Could not persist read permission for selected folder"
                    )
                }
                showToast("Unable to keep permission for this folder")
                return@launch
            }

            if (!oldTreeUri.isNullOrBlank() && oldTreeUri != treeStr) {
                WallpaperFolderManager.releaseTreePermission(appContext, oldTreeUri)
            }

            val scan = withContext(Dispatchers.IO) {
                WallpaperFolderManager.scanFolderImages(appContext, treeStr)
            }

            if (!scan.permissionValid) {
                prefsRepository.updateSettings {
                    it.copy(
                        wallpaperAutoRotateEnabled = false,
                        wallpaperRotationError = scan.errorMessage
                    )
                }
                showToast(scan.errorMessage ?: "Folder access unavailable")
                return@launch
            }

            val interval = WallpaperRotationPlanner.normalizeIntervalHours(
                uiState.value.settings.wallpaperRotationIntervalHours
            )
            val willAutoRotate = uiState.value.settings.wallpaperAutoRotateEnabled && scan.imageUris.isNotEmpty()

            prefsRepository.updateSettings {
                it.copy(
                    wallpaperFolderTreeUri = treeStr,
                    wallpaperFolderName = scan.folderName ?: "Wallpaper folder",
                    wallpaperFolderImageUris = scan.imageUris,
                    wallpaperAutoRotateEnabled = willAutoRotate,
                    wallpaperRotationIntervalHours = interval,
                    lastRotatedWallpaperUri = null,
                    lastRotatedWallpaperIndex = -1,
                    wallpaperRotationError = scan.errorMessage
                )
            }

            WallpaperRotationScheduler.syncSchedule(
                context = appContext,
                enabled = willAutoRotate,
                intervalHours = interval,
                hasFolderImages = scan.imageUris.isNotEmpty()
            )
            WallpaperWidgetProvider.requestWidgetUpdate(appContext)

            if (scan.imageUris.isEmpty()) {
                showToast(scan.errorMessage ?: "No supported images found in folder")
            } else {
                val skippedNote = if (scan.skippedCount > 0) " (${scan.skippedCount} unreadable skipped)" else ""
                showToast("Loaded ${scan.imageUris.size} wallpapers$skippedNote")
            }
        }
    }

    fun refreshWallpaperFolder() {
        val treeUri = uiState.value.settings.wallpaperFolderTreeUri ?: return
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            val scan = withContext(Dispatchers.IO) {
                WallpaperFolderManager.scanFolderImages(appContext, treeUri)
            }
            prefsRepository.updateSettings {
                it.copy(
                    wallpaperFolderName = scan.folderName ?: it.wallpaperFolderName,
                    wallpaperFolderImageUris = if (scan.permissionValid) scan.imageUris else it.wallpaperFolderImageUris,
                    wallpaperAutoRotateEnabled = it.wallpaperAutoRotateEnabled && scan.permissionValid && scan.imageUris.isNotEmpty(),
                    wallpaperRotationError = scan.errorMessage
                )
            }
            WallpaperWidgetProvider.requestWidgetUpdate(appContext)
            if (!scan.errorMessage.isNullOrBlank()) {
                showToast(scan.errorMessage)
            }
        }
    }

    fun clearWallpaperFolder() {
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            val oldTreeUri = uiState.value.settings.wallpaperFolderTreeUri
            WallpaperRotationScheduler.cancel(appContext)
            WallpaperFolderManager.releaseTreePermission(appContext, oldTreeUri)
            prefsRepository.updateSettings {
                it.copy(
                    wallpaperFolderTreeUri = null,
                    wallpaperFolderName = null,
                    wallpaperFolderImageUris = emptyList(),
                    wallpaperAutoRotateEnabled = false,
                    lastRotatedWallpaperUri = null,
                    lastRotatedWallpaperIndex = -1,
                    wallpaperRotationError = null
                )
            }
            WallpaperWidgetProvider.requestWidgetUpdate(appContext)
            showToast("Wallpaper folder cleared")
        }
    }

    fun changeWallpaperNow(openSettingsIfUnconfigured: Boolean = false) {
        val current = uiState.value.settings
        val treeUri = current.wallpaperFolderTreeUri
        if (treeUri.isNullOrBlank()) {
            showToast("Choose a wallpaper folder first")
            if (openSettingsIfUnconfigured) {
                openModal(ActiveModalSheet.WALLPAPERS)
            }
            return
        }

        val appContext = getApplication<Application>()
        val cachedUris = current.wallpaperFolderImageUris
        if (cachedUris.isNotEmpty()) {
            val nextPair = WallpaperRotationPlanner.pickNextRandomWallpaper(
                uris = cachedUris,
                previousUri = optimisticWallpaperUriFlow.value
                    ?: current.lastRotatedWallpaperUri
                    ?: current.customWallpaperUri,
                previousIndex = current.lastRotatedWallpaperIndex
            )
            if (nextPair != null) {
                val chosenIndex = nextPair.first
                val chosenUri = nextPair.second
                val gen = ++optimisticWallpaperGeneration
                optimisticWallpaperUriFlow.value = chosenUri

                wallpaperApplyJob?.cancel()
                wallpaperApplyJob = viewModelScope.launch(Dispatchers.IO) {
                    try {
                        prefsRepository.updateSettings {
                            it.copy(
                                customWallpaperUri = chosenUri,
                                lastRotatedWallpaperUri = chosenUri,
                                lastRotatedWallpaperIndex = chosenIndex,
                                wallpaperRotationError = null
                            )
                        }
                    } finally {
                        if (optimisticWallpaperGeneration == gen) {
                            optimisticWallpaperUriFlow.value = null
                        }
                    }

                    val fixelSnap = uiState.value.fixelSettings
                    val presetIdSnap = uiState.value.settings.selectedWallpaperId
                    val chosenSig = WallpaperFolderManager.buildWallpaperSyncSignature(
                        presetId = presetIdSnap,
                        customUri = chosenUri,
                        darkenEnabled = fixelSnap.wallpaperDarkenEnabled,
                        darkTransparency = fixelSnap.wallpaperDarkTransparency
                    )
                    var applyResult = WallpaperFolderManager.applyHomeWallpaper(
                        context = appContext,
                        uriString = chosenUri,
                        darkenEnabled = fixelSnap.wallpaperDarkenEnabled,
                        darkTransparency = fixelSnap.wallpaperDarkTransparency,
                        signature = chosenSig
                    )
                    if (applyResult.isFailure && cachedUris.size > 1) {
                        for (fallbackUri in cachedUris.filterIndexed { idx, _ -> idx != chosenIndex }) {
                            val fallbackSig = WallpaperFolderManager.buildWallpaperSyncSignature(
                                presetId = presetIdSnap,
                                customUri = fallbackUri,
                                darkenEnabled = fixelSnap.wallpaperDarkenEnabled,
                                darkTransparency = fixelSnap.wallpaperDarkTransparency
                            )
                            val attempt = WallpaperFolderManager.applyHomeWallpaper(
                                context = appContext,
                                uriString = fallbackUri,
                                darkenEnabled = fixelSnap.wallpaperDarkenEnabled,
                                darkTransparency = fixelSnap.wallpaperDarkTransparency,
                                signature = fallbackSig
                            )
                            if (attempt.isSuccess) {
                                applyResult = attempt
                                val fallbackIndex = cachedUris.indexOf(fallbackUri)
                                if (optimisticWallpaperGeneration == gen) {
                                    optimisticWallpaperUriFlow.value = fallbackUri
                                }
                                prefsRepository.updateSettings {
                                    it.copy(
                                        customWallpaperUri = fallbackUri,
                                        lastRotatedWallpaperUri = fallbackUri,
                                        lastRotatedWallpaperIndex = fallbackIndex,
                                        wallpaperRotationError = null
                                    )
                                }
                                if (optimisticWallpaperGeneration == gen) {
                                    optimisticWallpaperUriFlow.value = null
                                }
                                break
                            }
                        }
                    }
                    WallpaperWidgetProvider.requestWidgetUpdate(appContext)
                    if (applyResult.isFailure) {
                        val errMsg = applyResult.exceptionOrNull()?.localizedMessage
                            ?: "Could not set Home wallpaper from selected folder"
                        prefsRepository.updateSettings {
                            it.copy(wallpaperRotationError = errMsg)
                        }
                    }
                }
                return
            }
        }

        wallpaperApplyJob?.cancel()
        wallpaperApplyJob = viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                prefsRepository.performRandomWallpaperRotation(rescanFolder = true)
            }
            WallpaperWidgetProvider.requestWidgetUpdate(appContext)
            if (!outcome.success) {
                showToast(outcome.errorMessage ?: "Unable to change wallpaper")
                if (openSettingsIfUnconfigured && (!outcome.permissionValid || outcome.refreshedUris.isEmpty())) {
                    openModal(ActiveModalSheet.WALLPAPERS)
                }
            }
        }
    }

    fun setWallpaperAutoRotate(enabled: Boolean) {
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            val current = uiState.value.settings
            if (enabled && (current.wallpaperFolderTreeUri.isNullOrBlank() || current.wallpaperFolderImageUris.isEmpty())) {
                showToast("Select a non-empty wallpaper folder first")
                return@launch
            }
            val interval = WallpaperRotationPlanner.normalizeIntervalHours(
                current.wallpaperRotationIntervalHours
            )
            prefsRepository.updateSettings {
                it.copy(
                    wallpaperAutoRotateEnabled = enabled,
                    wallpaperRotationIntervalHours = interval
                )
            }
            WallpaperRotationScheduler.syncSchedule(
                context = appContext,
                enabled = enabled,
                intervalHours = interval,
                hasFolderImages = current.wallpaperFolderImageUris.isNotEmpty()
            )
            WallpaperWidgetProvider.requestWidgetUpdate(appContext)
        }
    }

    fun setWallpaperRotationIntervalHours(hours: Int) {
        val normalized = WallpaperRotationPlanner.normalizeIntervalHours(hours)
        viewModelScope.launch {
            val appContext = getApplication<Application>()
            val current = uiState.value.settings
            prefsRepository.updateSettings {
                it.copy(wallpaperRotationIntervalHours = normalized)
            }
            WallpaperRotationScheduler.syncSchedule(
                context = appContext,
                enabled = current.wallpaperAutoRotateEnabled,
                intervalHours = normalized,
                hasFolderImages = !current.wallpaperFolderTreeUri.isNullOrBlank() &&
                    current.wallpaperFolderImageUris.isNotEmpty()
            )
        }
    }

    fun updateQuickNote(text: String) {
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(quickNoteText = text) }
        }
    }

    fun toggleSetting(
        showDock: Boolean? = null,
        showDockSearchBar: Boolean? = null,
        showSuggestions: Boolean? = null,
        showAtAGlance: Boolean? = null,
        showGoogleFeed: Boolean? = null,
        showHomeLabels: Boolean? = null,
        showDrawerLabels: Boolean? = null,
        lockHomeLayout: Boolean? = null,
        showBottomLensShortcut: Boolean? = null
    ) {
        viewModelScope.launch {
            prefsRepository.updateSettings { current ->
                current.copy(
                    showDock = showDock ?: current.showDock,
                    showDockSearchBar = showDockSearchBar ?: current.showDockSearchBar,
                    showSuggestions = showSuggestions ?: current.showSuggestions,
                    showAtAGlance = showAtAGlance ?: current.showAtAGlance,
                    showGoogleFeed = showGoogleFeed ?: current.showGoogleFeed,
                    showHomeLabels = showHomeLabels ?: current.showHomeLabels,
                    showDrawerLabels = showDrawerLabels ?: current.showDrawerLabels,
                    lockHomeLayout = lockHomeLayout ?: current.lockHomeLayout,
                    showBottomLensShortcut = showBottomLensShortcut ?: current.showBottomLensShortcut
                )
            }
        }
    }

    fun updateClockOptions(
        showWeather: Boolean? = null,
        showDate: Boolean? = null,
        showSeconds: Boolean? = null
    ) {
        viewModelScope.launch {
            prefsRepository.updateSettings { current ->
                current.copy(
                    clockShowWeather = showWeather ?: current.clockShowWeather,
                    clockShowDate = showDate ?: current.clockShowDate,
                    clockShowSeconds = showSeconds ?: current.clockShowSeconds
                )
            }
        }
    }

    fun selectClockPreset(preset: SemifinalistClockPreset) {
        updateFixelSettings { it.copy(clockPreset = preset.id) }
    }

    private fun onClockTimerFinished() {
        timerAutoSilenceJob?.cancel()
        updateFixelSettings { current ->
            current.copy(
                clockTimerEndEpochMs = 0L,
                clockTimerPausedRemainingSec = 0
            )
        }
        isTimerRingingFlow.value = true
        timerAlarmPlayer.startAlarm(getApplication())
        timerAutoSilenceJob = viewModelScope.launch {
            delay(45_000L)
            timerAlarmPlayer.stopAlarm()
            isTimerRingingFlow.value = false
        }
    }

    fun stopClockTimerAlarm(resetToFull: Boolean = true) {
        timerAutoSilenceJob?.cancel()
        timerAutoSilenceJob = null
        timerAlarmPlayer.stopAlarm()
        isTimerRingingFlow.value = false
        if (resetToFull) {
            updateFixelSettings {
                it.copy(
                    clockTimerEndEpochMs = 0L,
                    clockTimerPausedRemainingSec = -1
                )
            }
        }
    }

    fun previewClockTimerAlarm() {
        timerAutoSilenceJob?.cancel()
        isTimerRingingFlow.value = false
        timerAlarmPlayer.startAlarm(getApplication(), playOneShotPreview = true)
    }

    fun addOneMinuteToTimer() {
        stopClockTimerAlarm(resetToFull = false)
        val now = System.currentTimeMillis()
        updateFixelSettings {
            it.copy(
                clockTimerEndEpochMs = now + 60_000L,
                clockTimerPausedRemainingSec = -1
            )
        }
    }

    fun toggleClockTimer() {
        if (isTimerRingingFlow.value) {
            stopClockTimerAlarm(resetToFull = true)
            return
        }
        val now = System.currentTimeMillis()
        updateFixelSettings { current ->
            if (current.clockTimerEndEpochMs > 0L) {
                val remaining = computeTimerRemainingSeconds(
                    durationSec = current.clockTimerDurationSec,
                    endEpochMs = current.clockTimerEndEpochMs,
                    pausedRemainingSec = current.clockTimerPausedRemainingSec,
                    nowMillis = now
                )
                current.copy(
                    clockTimerEndEpochMs = 0L,
                    clockTimerPausedRemainingSec = remaining
                )
            } else {
                val remaining = if (current.clockTimerPausedRemainingSec > 0) {
                    current.clockTimerPausedRemainingSec
                } else {
                    current.clockTimerDurationSec.coerceIn(5, 43_200)
                }
                current.copy(
                    clockTimerEndEpochMs = now + remaining * 1000L,
                    clockTimerPausedRemainingSec = -1
                )
            }
        }
    }

    fun resetClockTimer() {
        stopClockTimerAlarm(resetToFull = true)
    }

    fun setClockTimerDuration(seconds: Int) {
        stopClockTimerAlarm(resetToFull = false)
        val safeSec = seconds.coerceIn(5, 43_200)
        updateFixelSettings {
            it.copy(
                clockTimerDurationSec = safeSec,
                clockTimerEndEpochMs = 0L,
                clockTimerPausedRemainingSec = -1
            )
        }
    }

    fun toggleAppHidden(componentKey: String) {
        viewModelScope.launch {
            prefsRepository.updateSettings { current ->
                val next = current.hiddenApps.toMutableSet()
                if (!next.add(componentKey)) next.remove(componentKey)
                current.copy(hiddenApps = next)
            }
        }
    }

    fun buildLawnchairSettingsJson(): String {
        val state = uiState.value
        return prefsRepository.exportLawnchairSettingsJson(
            settings = state.settings,
            dockKeys = state.dockApps.map { it.componentKey }
        )
    }

    fun copySettingsToLawnchairClipboard() {
        val json = buildLawnchairSettingsJson()
        val clipboard = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Lawnchair Settings", json))
        showToast("Lawnchair settings JSON copied to clipboard")
    }

    fun shareSettingsToLawnchair() {
        val json = buildLawnchairSettingsJson()
        appRepository.sharePlainText("Lawnchair Settings Backup", json)
    }

    fun openInstalledLawnchair() {
        val pkg = uiState.value.installedLawnchairPackage
        if (pkg != null && appRepository.openLawnchairApp(pkg)) {
            return
        }
        showToast("Lawnchair is not installed on this device")
    }

    fun pinAppToHome(app: AppInfo, targetPage: Int = 0) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            dismissContextMenu()
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val cols = state.fixelSettings.gridColumns
            val rows = state.fixelSettings.gridRows
            val maxCells = cols * rows
            val currentItems = state.homeItems.toMutableList()

            var chosenPage = targetPage
            var chosenCell = -1
            for (page in targetPage..3) {
                val occupied = occupiedCellsOnPage(currentItems, page, cols)
                val free = (0 until maxCells).firstOrNull { it !in occupied }
                if (free != null) {
                    chosenPage = page
                    chosenCell = free
                    break
                }
            }
            if (chosenCell == -1) {
                showToast("Home screen pages are full")
                return@launch
            }
            currentItems.add(
                HomeAppItem(
                    id = UUID.randomUUID().toString(),
                    componentKey = app.componentKey,
                    page = chosenPage,
                    cellIndex = chosenCell
                )
            )
            commitHomeItemsOptimistically(currentItems)
            dismissContextMenu()
            showToast("Added ${app.label} to Home")
        }
    }

    private fun isHomeLocked(): Boolean =
        uiState.value.settings.lockHomeLayout || uiState.value.fixelSettings.lockHomeScreen

    fun addAppAtHomeCell(
        app: AppInfo,
        targetPage: Int,
        targetCell: Int,
        cellOverrides: Map<String, Int> = emptyMap()
    ) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val cols = state.fixelSettings.gridColumns.coerceAtLeast(1)
            val rows = state.fixelSettings.gridRows.coerceAtLeast(1)
            val totalCells = cols * rows
            if (targetPage < 0 || targetCell !in 0 until totalCells) {
                return@launch
            }
            val originalTarget = findItemOccupyingCell(
                items = state.homeItems,
                page = targetPage,
                cell = targetCell,
                cols = cols
            )
            if (cellOverrides.isEmpty() && (originalTarget is HomeAppItem || originalTarget is HomeFolderItem)) {
                val directItems = state.homeItems.toMutableList()
                when (originalTarget) {
                    is HomeAppItem -> {
                        directItems.removeAll { it.id == originalTarget.id }
                        directItems.add(
                            HomeFolderItem(
                                id = UUID.randomUUID().toString(),
                                title = state.fixelSettings.folderCustomTitle.ifBlank { "Folder" },
                                appComponentKeys = listOf(originalTarget.componentKey, app.componentKey).distinct(),
                                page = targetPage,
                                cellIndex = targetCell
                            )
                        )
                    }
                    is HomeFolderItem -> {
                        val idx = directItems.indexOfFirst { it.id == originalTarget.id }
                        if (idx >= 0 && app.componentKey !in originalTarget.appComponentKeys) {
                            directItems[idx] = originalTarget.copy(
                                appComponentKeys = originalTarget.appComponentKeys + app.componentKey
                            )
                        }
                    }
                    else -> Unit
                }
                commitHomeItemsOptimistically(directItems)
                return@launch
            }

            val effectiveOverrides = cellOverrides.ifEmpty {
                com.example.ui.screens.computeWidgetAwareReflowOverrides(
                    pageItems = state.homeItems.filter { it.page == targetPage },
                    cols = cols,
                    rows = rows,
                    targetCell = targetCell,
                    targetSpanCols = 1,
                    targetSpanRows = 1,
                    draggedItemId = null,
                    draggedOrigCellOnSamePage = null
                ) ?: emptyMap()
            }
            val items = applyValidatedCellOverrides(
                items = state.homeItems,
                targetPage = targetPage,
                targetCell = targetCell,
                cellOverrides = effectiveOverrides,
                cols = cols,
                rows = rows
            )?.toMutableList() ?: run {
                showToast("Not enough free space at that spot")
                return@launch
            }

            val occupyingTarget = findItemOccupyingCell(
                items = items,
                page = targetPage,
                cell = targetCell,
                cols = cols
            )

            when (occupyingTarget) {
                is HomeWidgetItem, is HomeExternalWidgetItem -> {
                    showToast("Space is occupied by a widget")
                    return@launch
                }
                is HomeAppItem -> {
                    items.removeAll { it.id == occupyingTarget.id }
                    items.add(
                        HomeFolderItem(
                            id = UUID.randomUUID().toString(),
                            title = state.fixelSettings.folderCustomTitle.ifBlank { "Folder" },
                            appComponentKeys = listOf(occupyingTarget.componentKey, app.componentKey).distinct(),
                            page = targetPage,
                            cellIndex = targetCell
                        )
                    )
                }
                is HomeFolderItem -> {
                    val idx = items.indexOfFirst { it.id == occupyingTarget.id }
                    if (idx >= 0 && app.componentKey !in occupyingTarget.appComponentKeys) {
                        items[idx] = occupyingTarget.copy(
                            appComponentKeys = occupyingTarget.appComponentKeys + app.componentKey
                        )
                    }
                }
                null -> {
                    items.add(
                        HomeAppItem(
                            id = UUID.randomUUID().toString(),
                            componentKey = app.componentKey,
                            page = targetPage,
                            cellIndex = targetCell
                        )
                    )
                }
            }
            commitHomeItemsOptimistically(items)
            dismissContextMenu()
        }
    }

    fun pinAppToDock(app: AppInfo) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            dismissContextMenu()
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val maxDock = state.fixelSettings.dockIconCount.coerceIn(3, 6)
            val currentDock = state.dockApps.map { it.componentKey }.toMutableList()
            if (app.componentKey in currentDock) {
                showToast("${app.label} is already in Dock")
                dismissContextMenu()
                return@launch
            }
            if (currentDock.size >= maxDock) {
                currentDock[currentDock.lastIndex] = app.componentKey
            } else {
                currentDock.add(app.componentKey)
            }
            commitDockKeysOptimistically(currentDock)
            dismissContextMenu()
            showToast("Pinned ${app.label} to Dock")
        }
    }

    fun pinAppToDockAt(app: AppInfo, dockSlot: Int) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val maxDock = state.fixelSettings.dockIconCount.coerceIn(3, 6)
            val currentDock = state.dockApps.map { it.componentKey }.toMutableList()
            val existingIdx = currentDock.indexOf(app.componentKey)
            if (existingIdx >= 0) {
                currentDock.removeAt(existingIdx)
                val insertAt = dockSlot.coerceIn(0, currentDock.size)
                currentDock.add(insertAt, app.componentKey)
            } else if (currentDock.size < maxDock) {
                val insertAt = dockSlot.coerceIn(0, currentDock.size)
                currentDock.add(insertAt, app.componentKey)
            } else {
                val replaceAt = dockSlot.coerceIn(0, currentDock.lastIndex)
                currentDock[replaceAt] = app.componentKey
            }
            commitDockKeysOptimistically(currentDock)
        }
    }

    fun removeFromDock(componentKey: String) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            dismissContextMenu()
            return
        }
        viewModelScope.launch {
            val next = uiState.value.dockApps.map { it.componentKey }.filterNot { it == componentKey }
            commitDockKeysOptimistically(next)
            dismissContextMenu()
        }
    }

    fun removeDockAppAt(dockIndex: Int) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val current = uiState.value.dockApps.map { it.componentKey }.toMutableList()
            if (dockIndex in current.indices) {
                current.removeAt(dockIndex)
                commitDockKeysOptimistically(current)
            }
        }
    }

    fun removeHomeItem(itemId: String) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            dismissContextMenu()
            return
        }
        viewModelScope.launch {
            val target = uiState.value.homeItems.find { it.id == itemId }
            if (target is HomeExternalWidgetItem) {
                widgetHostManager.deleteAppWidgetId(target.appWidgetId)
            }
            selectedExternalWidgetOverlayIdFlow.value = null
            val next = uiState.value.homeItems.filterNot { it.id == itemId }
            commitHomeItemsOptimistically(next)
            dismissContextMenu()
        }
    }

    fun addAppToFolderOrCreate(app: AppInfo, targetFolderId: String? = null, page: Int = 0) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            dismissContextMenu()
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val items = state.homeItems.toMutableList()
            val folder = targetFolderId?.let { id ->
                items.filterIsInstance<HomeFolderItem>().find { it.id == id }
            } ?: items.filterIsInstance<HomeFolderItem>().firstOrNull()

            if (folder != null) {
                if (app.componentKey !in folder.appComponentKeys) {
                    val idx = items.indexOfFirst { it.id == folder.id }
                    if (idx >= 0) {
                        items[idx] = folder.copy(appComponentKeys = folder.appComponentKeys + app.componentKey)
                        commitHomeItemsOptimistically(items)
                        showToast("Added ${app.label} to ${folder.title}")
                    }
                }
            } else {
                val cols = state.settings.gridSize.columns
                val maxCells = cols * state.settings.gridSize.rows
                val occupied = occupiedCellsOnPage(items, page, cols)
                val free = (0 until maxCells).firstOrNull { it !in occupied } ?: 0
                items.add(
                    HomeAppItem(
                        id = UUID.randomUUID().toString(),
                        componentKey = app.componentKey,
                        page = page,
                        cellIndex = free
                    )
                )
                commitHomeItemsOptimistically(items)
                showToast("Added ${app.label} to Home")
            }
            dismissContextMenu()
        }
    }

    fun renameFolder(folderId: String, newTitle: String) {
        viewModelScope.launch {
            val items = uiState.value.homeItems.map { item ->
                if (item is HomeFolderItem && item.id == folderId) {
                    item.copy(title = newTitle.trim().ifEmpty { "Folder" })
                } else {
                    item
                }
            }
            commitHomeItemsOptimistically(items)
        }
    }

    fun removeAppFromFolder(folderId: String, componentKey: String): Boolean {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            dismissContextMenu()
            return false
        }
        viewModelScope.launch {
            val items = normalizeSingleAndEmptyFolders(
                uiState.value.homeItems.mapNotNull { item ->
                    if (item is HomeFolderItem && item.id == folderId) {
                        val remaining = item.appComponentKeys.filterNot { it == componentKey }
                        if (remaining.isEmpty()) null else item.copy(appComponentKeys = remaining)
                    } else {
                        item
                    }
                }
            )
            commitHomeItemsOptimistically(items)
            if (items.none { it is HomeFolderItem && it.id == folderId }) {
                openFolderSelectionFlow.value = null to null
            }
            dismissContextMenu()
        }
        return true
    }

    fun moveAppFromFolderToHomeCell(
        folderId: String,
        app: AppInfo,
        targetPage: Int,
        targetCell: Int,
        cellOverrides: Map<String, Int> = emptyMap()
    ) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val cols = state.fixelSettings.gridColumns.coerceAtLeast(1)
            val rows = state.fixelSettings.gridRows.coerceAtLeast(1)
            val totalCells = cols * rows
            if (targetPage < 0 || targetCell !in 0 until totalCells) {
                return@launch
            }
            val sourceFolder = state.homeItems.filterIsInstance<HomeFolderItem>().find { it.id == folderId }
                ?: return@launch
            // Dropping right back on the center of its own folder keeps it inside with the same folder title.
            if (cellOverrides.isEmpty() &&
                targetPage == sourceFolder.page &&
                targetCell == sourceFolder.cellIndex
            ) {
                return@launch
            }

            val effectiveOverrides = if (cellOverrides.isEmpty()) {
                val targetOccupant = findItemOccupyingCell(
                    items = state.homeItems,
                    page = targetPage,
                    cell = targetCell,
                    cols = cols
                )
                if (targetOccupant is HomeWidgetItem || targetOccupant is HomeExternalWidgetItem) {
                    com.example.ui.screens.computeWidgetAwareReflowOverrides(
                        pageItems = state.homeItems.filter { it.page == targetPage },
                        cols = cols,
                        rows = rows,
                        targetCell = targetCell,
                        targetSpanCols = 1,
                        targetSpanRows = 1,
                        draggedItemId = null,
                        draggedOrigCellOnSamePage = null
                    ) ?: emptyMap()
                } else {
                    emptyMap()
                }
            } else {
                cellOverrides
            }

            val shiftedItems = applyValidatedCellOverrides(
                items = state.homeItems,
                targetPage = targetPage,
                targetCell = targetCell,
                cellOverrides = effectiveOverrides,
                cols = cols,
                rows = rows
            )?.toMutableList() ?: run {
                showToast("Not enough free space at that spot")
                return@launch
            }

            val occupyingTarget = findItemOccupyingCell(
                items = shiftedItems,
                page = targetPage,
                cell = targetCell,
                cols = cols
            )
            if (occupyingTarget is HomeWidgetItem || occupyingTarget is HomeExternalWidgetItem) {
                showToast("Space is occupied by a widget")
                return@launch
            }

            // Remove from source folder first (dissolving to a single HomeAppItem if 1 app remains).
            val updatedList = shiftedItems.mapNotNull { item ->
                if (item is HomeFolderItem && item.id == folderId) {
                    val remaining = item.appComponentKeys.filterNot { it == app.componentKey }
                    when (remaining.size) {
                        0 -> null
                        1 -> HomeAppItem(
                            id = item.id,
                            componentKey = remaining.first(),
                            page = item.page,
                            cellIndex = item.cellIndex
                        )
                        else -> item.copy(appComponentKeys = remaining)
                    }
                } else {
                    item
                }
            }.toMutableList()

            val targetAfterRemoval = findItemOccupyingCell(
                items = updatedList,
                page = targetPage,
                cell = targetCell,
                cols = cols
            )
            when (targetAfterRemoval) {
                is HomeAppItem -> {
                    updatedList.removeAll { it.id == targetAfterRemoval.id }
                    updatedList.add(
                        HomeFolderItem(
                            id = UUID.randomUUID().toString(),
                            title = state.fixelSettings.folderCustomTitle.ifBlank { "Folder" },
                            appComponentKeys = listOf(targetAfterRemoval.componentKey, app.componentKey).distinct(),
                            page = targetPage,
                            cellIndex = targetCell
                        )
                    )
                }
                is HomeFolderItem -> {
                    val idx = updatedList.indexOfFirst { it.id == targetAfterRemoval.id }
                    if (idx >= 0 && app.componentKey !in targetAfterRemoval.appComponentKeys) {
                        updatedList[idx] = targetAfterRemoval.copy(
                            appComponentKeys = targetAfterRemoval.appComponentKeys + app.componentKey
                        )
                    }
                }
                null -> {
                    updatedList.add(
                        HomeAppItem(
                            id = UUID.randomUUID().toString(),
                            componentKey = app.componentKey,
                            page = targetPage,
                            cellIndex = targetCell
                        )
                    )
                }
                else -> return@launch
            }
            commitHomeItemsOptimistically(updatedList)
            openFolderSelectionFlow.value = null to null
            dismissContextMenu()
        }
    }

    fun moveAppFromFolderToDockAt(
        folderId: String,
        app: AppInfo,
        dockSlot: Int
    ) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val maxDock = state.fixelSettings.dockIconCount.coerceIn(3, 6)
            val currentDock = state.dockApps.map { it.componentKey }.toMutableList()
            val existingIdx = currentDock.indexOf(app.componentKey)
            if (existingIdx >= 0) {
                currentDock.removeAt(existingIdx)
                currentDock.add(dockSlot.coerceIn(0, currentDock.size), app.componentKey)
            } else if (currentDock.size < maxDock) {
                currentDock.add(dockSlot.coerceIn(0, currentDock.size), app.componentKey)
            } else {
                currentDock[dockSlot.coerceIn(0, currentDock.lastIndex)] = app.componentKey
            }
            val updatedItems = normalizeSingleAndEmptyFolders(
                state.homeItems.mapNotNull { item ->
                    if (item is HomeFolderItem && item.id == folderId) {
                        val remaining = item.appComponentKeys.filterNot { it == app.componentKey }
                        if (remaining.isEmpty()) null else item.copy(appComponentKeys = remaining)
                    } else {
                        item
                    }
                }
            )
            commitDockAndHomeItemsOptimistically(currentDock, updatedItems)
            openFolderSelectionFlow.value = null to null
            dismissContextMenu()
        }
    }

    fun reorderFolderApps(folderId: String, componentKey: String, targetIndex: Int) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val items = uiState.value.homeItems.map { item ->
                if (item is HomeFolderItem && item.id == folderId) {
                    val keys = item.appComponentKeys.toMutableList()
                    val fromIdx = keys.indexOf(componentKey)
                    if (fromIdx >= 0 && keys.size > 1) {
                        val clampedTarget = targetIndex.coerceIn(0, keys.lastIndex)
                        if (fromIdx != clampedTarget) {
                            keys.removeAt(fromIdx)
                            keys.add(clampedTarget, componentKey)
                            item.copy(appComponentKeys = keys)
                        } else {
                            item
                        }
                    } else {
                        item
                    }
                } else {
                    item
                }
            }
            commitHomeItemsOptimistically(items)
        }
    }

    fun moveHomeItemToCell(
        itemId: String,
        targetPage: Int,
        targetCell: Int,
        cellOverrides: Map<String, Int> = emptyMap()
    ) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val cols = state.fixelSettings.gridColumns.coerceAtLeast(1)
            val rows = state.fixelSettings.gridRows.coerceAtLeast(1)
            val totalCells = cols * rows
            if (targetPage < 0 || targetCell !in 0 until totalCells) {
                return@launch
            }
            val rawMoving = state.homeItems.find { it.id == itemId } ?: return@launch

            if (rawMoving is HomeWidgetItem || rawMoving is HomeExternalWidgetItem) {
                val spanCols = when (rawMoving) {
                    is HomeWidgetItem -> rawMoving.spanCols
                    is HomeExternalWidgetItem -> rawMoving.spanCols
                    else -> 1
                }
                val spanRows = when (rawMoving) {
                    is HomeWidgetItem -> rawMoving.spanRows
                    is HomeExternalWidgetItem -> rawMoving.spanRows
                    else -> 1
                }
                // Never clamp or shrink widget span below its actual span size
                if (spanCols <= 0 || spanRows <= 0 || spanCols > cols || spanRows > rows) {
                    showToast("Widget is larger than this grid")
                    return@launch
                }

                val targetRow = (targetCell / cols).coerceIn(0, rows - spanRows)
                val targetCol = (targetCell % cols).coerceIn(0, cols - spanCols)
                val adjustedCell = targetRow * cols + targetCol
                if (rawMoving.page == targetPage && rawMoving.cellIndex == adjustedCell && cellOverrides.isEmpty()) {
                    return@launch
                }
                val effectiveOverrides = cellOverrides.ifEmpty {
                    com.example.ui.screens.computeWidgetAwareReflowOverrides(
                        pageItems = state.homeItems.filter { it.page == targetPage },
                        cols = cols,
                        rows = rows,
                        targetCell = adjustedCell,
                        targetSpanCols = spanCols,
                        targetSpanRows = spanRows,
                        draggedItemId = itemId,
                        draggedOrigCellOnSamePage = if (rawMoving.page == targetPage) rawMoving.cellIndex else null
                    ) ?: emptyMap()
                }
                val reflowedItems = applyValidatedCellOverrides(
                    items = state.homeItems,
                    targetPage = targetPage,
                    targetCell = adjustedCell,
                    cellOverrides = effectiveOverrides,
                    cols = cols,
                    rows = rows,
                    excludedMovingItemId = itemId,
                    targetSpanCols = spanCols,
                    targetSpanRows = spanRows
                ) ?: run {
                    showToast("Not enough free space at that spot")
                    return@launch
                }
                val updatedItems = reflowedItems.map { item ->
                    if (item.id == itemId) {
                        when (item) {
                            is HomeWidgetItem -> item.copy(page = targetPage, cellIndex = adjustedCell)
                            is HomeExternalWidgetItem -> item.copy(page = targetPage, cellIndex = adjustedCell)
                            else -> item
                        }
                    } else {
                        item
                    }
                }
                commitHomeItemsOptimistically(updatedItems)
                return@launch
            }

            if (rawMoving.page == targetPage && rawMoving.cellIndex == targetCell && cellOverrides.isEmpty()) {
                return@launch
            }

            val originalTarget = findItemOccupyingCell(
                items = state.homeItems.filterNot { it.id == itemId },
                page = targetPage,
                cell = targetCell,
                cols = cols
            )
            if (cellOverrides.isEmpty() &&
                rawMoving is HomeAppItem &&
                (originalTarget is HomeAppItem || originalTarget is HomeFolderItem)
            ) {
                val directItems = state.homeItems.toMutableList()
                when (originalTarget) {
                    is HomeAppItem -> {
                        directItems.removeAll { it.id == rawMoving.id || it.id == originalTarget.id }
                        directItems.add(
                            HomeFolderItem(
                                id = UUID.randomUUID().toString(),
                                title = state.fixelSettings.folderCustomTitle.ifBlank { "Folder" },
                                appComponentKeys = listOf(originalTarget.componentKey, rawMoving.componentKey).distinct(),
                                page = targetPage,
                                cellIndex = targetCell
                            )
                        )
                    }
                    is HomeFolderItem -> {
                        directItems.removeAll { it.id == rawMoving.id }
                        val idx = directItems.indexOfFirst { it.id == originalTarget.id }
                        if (idx >= 0 && rawMoving.componentKey !in originalTarget.appComponentKeys) {
                            directItems[idx] = originalTarget.copy(
                                appComponentKeys = originalTarget.appComponentKeys + rawMoving.componentKey
                            )
                        }
                    }
                    else -> Unit
                }
                commitHomeItemsOptimistically(directItems)
                return@launch
            }

            val effectiveOverrides = if (cellOverrides.isEmpty() &&
                (originalTarget is HomeWidgetItem || originalTarget is HomeExternalWidgetItem)
            ) {
                com.example.ui.screens.computeWidgetAwareReflowOverrides(
                    pageItems = state.homeItems.filter { it.page == targetPage },
                    cols = cols,
                    rows = rows,
                    targetCell = targetCell,
                    targetSpanCols = 1,
                    targetSpanRows = 1,
                    draggedItemId = itemId,
                    draggedOrigCellOnSamePage = if (rawMoving.page == targetPage) rawMoving.cellIndex else null
                ) ?: emptyMap()
            } else {
                cellOverrides
            }

            val items = applyValidatedCellOverrides(
                items = state.homeItems,
                targetPage = targetPage,
                targetCell = targetCell,
                cellOverrides = effectiveOverrides,
                cols = cols,
                rows = rows,
                excludedMovingItemId = itemId
            )?.toMutableList() ?: run {
                showToast("Not enough free space at that spot")
                return@launch
            }
            val moving = items.find { it.id == itemId } ?: return@launch

            val occupyingTarget = findItemOccupyingCell(
                items = items.filterNot { it.id == itemId },
                page = targetPage,
                cell = targetCell,
                cols = cols
            )

            when {
                occupyingTarget is HomeWidgetItem || occupyingTarget is HomeExternalWidgetItem -> {
                    showToast("Space is occupied by a widget")
                    return@launch
                }
                moving is HomeAppItem && occupyingTarget is HomeAppItem -> {
                    items.removeAll { it.id == moving.id || it.id == occupyingTarget.id }
                    items.add(
                        HomeFolderItem(
                            id = UUID.randomUUID().toString(),
                            title = state.fixelSettings.folderCustomTitle.ifBlank { "Folder" },
                            appComponentKeys = listOf(occupyingTarget.componentKey, moving.componentKey).distinct(),
                            page = targetPage,
                            cellIndex = targetCell
                        )
                    )
                }
                moving is HomeAppItem && occupyingTarget is HomeFolderItem -> {
                    items.removeAll { it.id == moving.id }
                    val idx = items.indexOfFirst { it.id == occupyingTarget.id }
                    if (idx >= 0 && moving.componentKey !in occupyingTarget.appComponentKeys) {
                        items[idx] = occupyingTarget.copy(
                            appComponentKeys = occupyingTarget.appComponentKeys + moving.componentKey
                        )
                    }
                }
                moving is HomeFolderItem && (occupyingTarget is HomeAppItem || occupyingTarget is HomeFolderItem) -> {
                    val movingIdx = items.indexOfFirst { it.id == moving.id }
                    val targetIdx = items.indexOfFirst { it.id == occupyingTarget.id }
                    if (movingIdx >= 0 && targetIdx >= 0) {
                        val origPage = moving.page
                        val origCell = moving.cellIndex
                        items[movingIdx] = moving.copy(page = targetPage, cellIndex = targetCell)
                        items[targetIdx] = when (occupyingTarget) {
                            is HomeAppItem -> occupyingTarget.copy(page = origPage, cellIndex = origCell)
                            is HomeFolderItem -> occupyingTarget.copy(page = origPage, cellIndex = origCell)
                            else -> occupyingTarget
                        }
                    }
                }
                occupyingTarget == null -> {
                    val idx = items.indexOfFirst { it.id == itemId }
                    if (idx >= 0) {
                        items[idx] = when (moving) {
                            is HomeAppItem -> moving.copy(page = targetPage, cellIndex = targetCell)
                            is HomeFolderItem -> moving.copy(page = targetPage, cellIndex = targetCell)
                            else -> moving
                        }
                    }
                }
            }
            commitHomeItemsOptimistically(items)
        }
    }

    fun moveDockAppToCell(
        dockIndex: Int,
        targetPage: Int,
        targetCell: Int,
        cellOverrides: Map<String, Int> = emptyMap()
    ) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val cols = state.fixelSettings.gridColumns.coerceAtLeast(1)
            val rows = state.fixelSettings.gridRows.coerceAtLeast(1)
            val totalCells = cols * rows
            if (targetPage < 0 || targetCell !in 0 until totalCells) {
                return@launch
            }
            val currentDock = state.dockApps.map { it.componentKey }.toMutableList()
            val componentKey = currentDock.getOrNull(dockIndex) ?: return@launch

            val originalTarget = findItemOccupyingCell(
                items = state.homeItems,
                page = targetPage,
                cell = targetCell,
                cols = cols
            )
            if (cellOverrides.isEmpty() && (originalTarget is HomeAppItem || originalTarget is HomeFolderItem)) {
                val directItems = state.homeItems.toMutableList()
                when (originalTarget) {
                    is HomeAppItem -> {
                        currentDock.removeAt(dockIndex)
                        directItems.removeAll { it.id == originalTarget.id }
                        directItems.add(
                            HomeFolderItem(
                                id = UUID.randomUUID().toString(),
                                title = state.fixelSettings.folderCustomTitle.ifBlank { "Folder" },
                                appComponentKeys = listOf(originalTarget.componentKey, componentKey).distinct(),
                                page = targetPage,
                                cellIndex = targetCell
                            )
                        )
                    }
                    is HomeFolderItem -> {
                        currentDock.removeAt(dockIndex)
                        val idx = directItems.indexOfFirst { it.id == originalTarget.id }
                        if (idx >= 0 && componentKey !in originalTarget.appComponentKeys) {
                            directItems[idx] = originalTarget.copy(
                                appComponentKeys = originalTarget.appComponentKeys + componentKey
                            )
                        }
                    }
                    else -> Unit
                }
                commitDockAndHomeItemsOptimistically(currentDock, directItems)
                return@launch
            }

            val effectiveOverrides = if (cellOverrides.isEmpty()) {
                val targetOccupant = findItemOccupyingCell(
                    items = state.homeItems,
                    page = targetPage,
                    cell = targetCell,
                    cols = cols
                )
                if (targetOccupant is HomeWidgetItem || targetOccupant is HomeExternalWidgetItem) {
                    com.example.ui.screens.computeWidgetAwareReflowOverrides(
                        pageItems = state.homeItems.filter { it.page == targetPage },
                        cols = cols,
                        rows = rows,
                        targetCell = targetCell,
                        targetSpanCols = 1,
                        targetSpanRows = 1,
                        draggedItemId = null,
                        draggedOrigCellOnSamePage = null
                    ) ?: emptyMap()
                } else {
                    emptyMap()
                }
            } else {
                cellOverrides
            }

            val items = applyValidatedCellOverrides(
                items = state.homeItems,
                targetPage = targetPage,
                targetCell = targetCell,
                cellOverrides = effectiveOverrides,
                cols = cols,
                rows = rows
            )?.toMutableList() ?: run {
                showToast("Not enough free space at that spot")
                return@launch
            }

            val occupyingTarget = findItemOccupyingCell(
                items = items,
                page = targetPage,
                cell = targetCell,
                cols = cols
            )

            when (occupyingTarget) {
                is HomeWidgetItem, is HomeExternalWidgetItem -> {
                    showToast("Space is occupied by a widget")
                    return@launch
                }
                is HomeAppItem -> {
                    currentDock.removeAt(dockIndex)
                    items.removeAll { it.id == occupyingTarget.id }
                    items.add(
                        HomeFolderItem(
                            id = UUID.randomUUID().toString(),
                            title = state.fixelSettings.folderCustomTitle.ifBlank { "Folder" },
                            appComponentKeys = listOf(occupyingTarget.componentKey, componentKey).distinct(),
                            page = targetPage,
                            cellIndex = targetCell
                        )
                    )
                }
                is HomeFolderItem -> {
                    currentDock.removeAt(dockIndex)
                    val idx = items.indexOfFirst { it.id == occupyingTarget.id }
                    if (idx >= 0 && componentKey !in occupyingTarget.appComponentKeys) {
                        items[idx] = occupyingTarget.copy(
                            appComponentKeys = occupyingTarget.appComponentKeys + componentKey
                        )
                    }
                }
                null -> {
                    currentDock.removeAt(dockIndex)
                    items.add(
                        HomeAppItem(
                            id = UUID.randomUUID().toString(),
                            componentKey = componentKey,
                            page = targetPage,
                            cellIndex = targetCell
                        )
                    )
                }
            }
            commitDockAndHomeItemsOptimistically(currentDock, items)
        }
    }

    private fun applyValidatedCellOverrides(
        items: List<HomeItem>,
        targetPage: Int,
        targetCell: Int,
        cellOverrides: Map<String, Int>,
        cols: Int,
        rows: Int,
        excludedMovingItemId: String? = null,
        targetSpanCols: Int = 1,
        targetSpanRows: Int = 1
    ): List<HomeItem>? {
        val totalCells = cols * rows
        if (targetCell !in 0 until totalCells) return null
        val tRow = targetCell / cols
        val tCol = targetCell % cols
        val tSpanC = targetSpanCols.coerceAtLeast(1)
        val tSpanR = targetSpanRows.coerceAtLeast(1)
        if (tRow + tSpanR > rows || tCol + tSpanC > cols) return null
        if (cellOverrides.isEmpty() && tSpanC == 1 && tSpanR == 1) {
            return items
        }

        val mapped = if (cellOverrides.isEmpty()) {
            items
        } else {
            items.map { item ->
                val overrideCell = if (item.page == targetPage && item.id != excludedMovingItemId) {
                    cellOverrides[item.id]
                } else {
                    null
                }
                if (overrideCell == null) {
                    item
                } else {
                    if (overrideCell !in 0 until totalCells) return null
                    when (item) {
                        is HomeAppItem -> item.copy(cellIndex = overrideCell)
                        is HomeFolderItem -> item.copy(cellIndex = overrideCell)
                        is HomeWidgetItem -> {
                            val r = overrideCell / cols
                            val c = overrideCell % cols
                            if (r + item.spanRows.coerceAtLeast(1) > rows ||
                                c + item.spanCols.coerceAtLeast(1) > cols
                            ) {
                                return null
                            }
                            item.copy(cellIndex = overrideCell)
                        }
                        is HomeExternalWidgetItem -> {
                            val r = overrideCell / cols
                            val c = overrideCell % cols
                            if (r + item.spanRows.coerceAtLeast(1) > rows ||
                                c + item.spanCols.coerceAtLeast(1) > cols
                            ) {
                                return null
                            }
                            item.copy(cellIndex = overrideCell)
                        }
                    }
                }
            }
        }

        // Verify zero overlap across the target footprint and EVERY item on targetPage
        val claimedCells = mutableSetOf<Int>()
        for (dr in 0 until tSpanR) {
            for (dc in 0 until tSpanC) {
                claimedCells.add((tRow + dr) * cols + (tCol + dc))
            }
        }
        mapped.filter { it.page == targetPage && it.id != excludedMovingItemId }
            .forEach { item ->
                val r = item.cellIndex / cols
                val c = item.cellIndex % cols
                val (sc, sr) = when (item) {
                    is HomeWidgetItem -> item.spanCols.coerceAtLeast(1) to item.spanRows.coerceAtLeast(1)
                    is HomeExternalWidgetItem -> item.spanCols.coerceAtLeast(1) to item.spanRows.coerceAtLeast(1)
                    else -> 1 to 1
                }
                if (r < 0 || c < 0 || r + sr > rows || c + sc > cols) return null
                for (dr in 0 until sr) {
                    for (dc in 0 until sc) {
                        val cell = (r + dr) * cols + (c + dc)
                        if (!claimedCells.add(cell)) return null
                    }
                }
            }
        return mapped
    }

    fun reorderDockApp(fromIndex: Int, toIndex: Int) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val currentDock = uiState.value.dockApps.map { it.componentKey }.toMutableList()
            if (fromIndex !in currentDock.indices) return@launch
            val clampedTo = toIndex.coerceIn(0, currentDock.lastIndex)
            if (fromIndex == clampedTo) return@launch
            val moved = currentDock.removeAt(fromIndex)
            currentDock.add(clampedTo, moved)
            commitDockKeysOptimistically(currentDock)
        }
    }

    fun moveHomeAppToDock(homeItemId: String, targetDockIndex: Int) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val maxDock = state.fixelSettings.dockIconCount.coerceIn(3, 7)
            val items = state.homeItems.toMutableList()
            val moving = items.find { it.id == homeItemId } as? HomeAppItem ?: return@launch
            val currentDock = state.dockApps.map { it.componentKey }.toMutableList()
            val existingDockIdx = currentDock.indexOf(moving.componentKey)

            items.removeAll { it.id == homeItemId }

            if (existingDockIdx >= 0) {
                currentDock.removeAt(existingDockIdx)
                val insertAt = targetDockIndex.coerceIn(0, currentDock.size)
                currentDock.add(insertAt, moving.componentKey)
            } else if (currentDock.size < maxDock) {
                val insertAt = targetDockIndex.coerceIn(0, currentDock.size)
                currentDock.add(insertAt, moving.componentKey)
            } else {
                val swapIdx = targetDockIndex.coerceIn(0, currentDock.lastIndex)
                val displacedKey = currentDock[swapIdx]
                currentDock[swapIdx] = moving.componentKey
                items.add(
                    HomeAppItem(
                        id = UUID.randomUUID().toString(),
                        componentKey = displacedKey,
                        page = moving.page,
                        cellIndex = moving.cellIndex
                    )
                )
            }
            commitDockAndHomeItemsOptimistically(currentDock, items)
        }
    }

    fun resizeHomeWidget(
        itemId: String,
        newCellIndex: Int,
        newSpanCols: Int,
        newSpanRows: Int
    ) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val cols = state.fixelSettings.gridColumns.coerceAtLeast(1)
            val rows = state.fixelSettings.gridRows.coerceAtLeast(1)
            val items = state.homeItems.toMutableList()
            val idx = items.indexOfFirst { it.id == itemId }
            if (idx < 0) return@launch

            val target = items[idx]
            if (target !is HomeWidgetItem && target !is HomeExternalWidgetItem) return@launch

            val clampedSpanCols = newSpanCols.coerceIn(1, cols)
            val clampedSpanRows = newSpanRows.coerceIn(1, rows)
            val targetRow = (newCellIndex / cols).coerceIn(0, rows - clampedSpanRows)
            val targetCol = (newCellIndex % cols).coerceIn(0, cols - clampedSpanCols)
            val adjustedCell = targetRow * cols + targetCol

            val otherOccupied = occupiedCellsOnPage(
                items = items.filterNot { it.id == itemId },
                page = target.page,
                cols = cols
            )
            for (dr in 0 until clampedSpanRows) {
                for (dc in 0 until clampedSpanCols) {
                    if ((targetRow + dr) * cols + (targetCol + dc) in otherOccupied) {
                        showToast("Not enough free space to resize widget")
                        return@launch
                    }
                }
            }

            items[idx] = when (target) {
                is HomeWidgetItem -> target.copy(
                    cellIndex = adjustedCell,
                    spanCols = clampedSpanCols,
                    spanRows = clampedSpanRows
                )
                is HomeExternalWidgetItem -> target.copy(
                    cellIndex = adjustedCell,
                    spanCols = clampedSpanCols,
                    spanRows = clampedSpanRows
                )
                else -> target
            }
            commitHomeItemsOptimistically(items)
        }
    }

    fun addWidgetToHome(widgetType: WidgetType, preferredPage: Int = currentActiveHomePage) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val cols = state.fixelSettings.gridColumns.coerceAtLeast(1)
            val rows = state.fixelSettings.gridRows.coerceAtLeast(1)
            val spanCols = widgetType.defaultSpanCols.coerceAtMost(cols)
            val spanRows = widgetType.defaultSpanRows.coerceAtMost(rows)
            val replaceId = replacingWidgetIdFlow.value
            val oldTarget = replaceId?.let { id -> state.homeItems.find { it.id == id } }
            val items = state.homeItems.filterNot { it.id == replaceId }.toMutableList()

            val spot = if (oldTarget != null) {
                val oldCol = (oldTarget.cellIndex % cols).coerceIn(0, cols - spanCols)
                val oldRow = (oldTarget.cellIndex / cols).coerceIn(0, rows - spanRows)
                val adjustedCell = oldRow * cols + oldCol
                val occupied = occupiedCellsOnPage(items, oldTarget.page, cols)
                var fits = true
                for (dr in 0 until spanRows) {
                    for (dc in 0 until spanCols) {
                        if ((oldRow + dr) * cols + (oldCol + dc) in occupied) {
                            fits = false
                            break
                        }
                    }
                    if (!fits) break
                }
                if (fits) {
                    oldTarget.page to adjustedCell
                } else {
                    findSpotForSpan(items, spanCols, spanRows, cols, rows, oldTarget.page)
                }
            } else {
                findSpotForSpan(items, spanCols, spanRows, cols, rows, preferredPage)
            }

            if (spot == null) {
                showToast("Not enough space on home pages for ${widgetType.displayName}")
                return@launch
            }

            if (oldTarget is HomeExternalWidgetItem) {
                widgetHostManager.deleteAppWidgetId(oldTarget.appWidgetId)
            }

            items.add(
                HomeWidgetItem(
                    id = UUID.randomUUID().toString(),
                    widgetType = widgetType,
                    page = spot.first,
                    cellIndex = spot.second,
                    spanCols = spanCols,
                    spanRows = spanRows
                )
            )
            commitHomeItemsOptimistically(items)
            scrollToHomePageRequestFlow.value = (++scrollToHomePageSeq) to spot.first
            replacingWidgetIdFlow.value = null
            activeModalFlow.value = ActiveModalSheet.NONE
            showToast(if (oldTarget != null) "Changed to ${widgetType.displayName}" else "Added ${widgetType.displayName} widget")
        }
    }

    fun requestAddExternalWidget(info: ExternalWidgetProviderInfo, preferredPage: Int = currentActiveHomePage) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        val state = uiState.value
        val cols = state.fixelSettings.gridColumns
        val rows = state.fixelSettings.gridRows
        val spanCols = info.spanCols.coerceIn(1, cols)
        val spanRows = info.spanRows.coerceIn(1, rows)
        val replaceId = replacingWidgetIdFlow.value
        val oldTarget = replaceId?.let { id -> state.homeItems.find { it.id == id } }
        val filteredItems = state.homeItems.filterNot { it.id == replaceId }

        val spot = if (oldTarget != null) {
            val oldCol = (oldTarget.cellIndex % cols).coerceIn(0, cols - spanCols)
            val oldRow = (oldTarget.cellIndex / cols).coerceIn(0, rows - spanRows)
            val adjustedCell = oldRow * cols + oldCol
            val occupied = occupiedCellsOnPage(filteredItems, oldTarget.page, cols)
            var fits = true
            for (dr in 0 until spanRows) {
                for (dc in 0 until spanCols) {
                    if ((oldRow + dr) * cols + (oldCol + dc) in occupied) {
                        fits = false
                        break
                    }
                }
                if (!fits) break
            }
            if (fits) {
                oldTarget.page to adjustedCell
            } else {
                findSpotForSpan(filteredItems, spanCols, spanRows, cols, rows, oldTarget.page)
            }
        } else {
            findSpotForSpan(filteredItems, spanCols, spanRows, cols, rows, preferredPage)
        }
        if (spot == null) {
            showToast("Not enough space on home pages for ${info.widgetLabel}")
            return
        }

        val appWidgetId = widgetHostManager.allocateAppWidgetId()
        if (appWidgetId == null) {
            showToast("Unable to allocate widget slot")
            return
        }

        val dm = getApplication<Application>().resources.displayMetrics
        val density = dm.density.coerceAtLeast(1f)
        val screenWidthDp = (dm.widthPixels / density).coerceAtLeast(320f)
        val screenHeightDp = (dm.heightPixels / density).coerceAtLeast(560f)
        val cellWidthDp = (screenWidthDp - 28f).coerceAtLeast(240f) / cols.coerceAtLeast(1)
        val cellHeightDp = (screenHeightDp - 240f).coerceAtLeast(360f) / rows.coerceAtLeast(1)
        val options = widgetHostManager.buildWidgetSizeOptions(
            widthDp = (spanCols * cellWidthDp).toInt().coerceAtLeast(16),
            heightDp = (spanRows * cellHeightDp).toInt().coerceAtLeast(16)
        )
        val providerComponent = ComponentName(info.providerPackage, info.providerClass)

        pendingWidgetPlacement = PendingExternalWidgetPlacement(
            appWidgetId = appWidgetId,
            providerInfo = info.copy(spanCols = spanCols, spanRows = spanRows),
            page = spot.first,
            cellIndex = spot.second,
            isReconfiguringExisting = false,
            replacingWidgetId = replaceId
        )

        val boundDirectly = widgetHostManager.tryBindDirectly(appWidgetId, providerComponent, options)
        if (boundDirectly) {
            proceedAfterWidgetBound()
        } else {
            pendingBindIntentFlow.value = widgetHostManager.createBindIntent(
                appWidgetId = appWidgetId,
                provider = providerComponent,
                options = options
            )
        }
    }

    fun reconfigureExistingExternalWidget(item: HomeExternalWidgetItem) {
        selectedExternalWidgetOverlayIdFlow.value = null
        val dummyInfo = ExternalWidgetProviderInfo(
            providerPackage = item.providerPackage,
            providerClass = item.providerClass,
            appLabel = item.label,
            widgetLabel = item.label,
            description = "",
            spanCols = item.spanCols,
            spanRows = item.spanRows,
            minWidthDp = item.spanCols * 70,
            minHeightDp = item.spanRows * 70,
            needsConfigure = true,
            reconfigurable = true
        )
        pendingWidgetPlacement = PendingExternalWidgetPlacement(
            appWidgetId = item.appWidgetId,
            providerInfo = dummyInfo,
            page = item.page,
            cellIndex = item.cellIndex,
            isReconfiguringExisting = true
        )
        pendingConfigureIdFlow.value = item.appWidgetId
    }

    fun consumePendingBindIntent() {
        pendingBindIntentFlow.value = null
    }

    fun onWidgetBindResult(granted: Boolean) {
        val pending = pendingWidgetPlacement ?: return
        if (!granted) {
            widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
            pendingWidgetPlacement = null
            showToast("Widget permission declined")
            return
        }
        proceedAfterWidgetBound()
    }

    private fun proceedAfterWidgetBound() {
        val pending = pendingWidgetPlacement ?: return
        if (pending.providerInfo.needsConfigure) {
            pendingConfigureIdFlow.value = pending.appWidgetId
        } else {
            finalizeExternalWidgetPlacement(pending)
        }
    }

    fun consumePendingConfigureId() {
        pendingConfigureIdFlow.value = null
    }

    fun onWidgetConfigureLaunchFailed() {
        val pending = pendingWidgetPlacement ?: return
        if (pending.isReconfiguringExisting) {
            pendingWidgetPlacement = null
            showToast("Widget configuration unavailable")
        } else {
            // Fall back to placing widget if provider didn't export a launchable config activity
            finalizeExternalWidgetPlacement(pending)
        }
    }

    fun onWidgetConfigureResult(success: Boolean) {
        val pending = pendingWidgetPlacement ?: return
        if (pending.isReconfiguringExisting) {
            pendingWidgetPlacement = null
            return
        }
        if (success) {
            finalizeExternalWidgetPlacement(pending)
        } else {
            widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
            pendingWidgetPlacement = null
        }
    }

    private fun finalizeExternalWidgetPlacement(pending: PendingExternalWidgetPlacement) {
        pendingWidgetPlacement = null
        viewModelScope.launch {
            val replaceId = pending.replacingWidgetId
            val oldTarget = replaceId?.let { id -> uiState.value.homeItems.find { it.id == id } }
            if (oldTarget is HomeExternalWidgetItem) {
                widgetHostManager.deleteAppWidgetId(oldTarget.appWidgetId)
            }
            val items = uiState.value.homeItems.filterNot { it.id == replaceId }.toMutableList()
            items.add(
                HomeExternalWidgetItem(
                    id = UUID.randomUUID().toString(),
                    appWidgetId = pending.appWidgetId,
                    providerPackage = pending.providerInfo.providerPackage,
                    providerClass = pending.providerInfo.providerClass,
                    label = pending.providerInfo.widgetLabel,
                    page = pending.page,
                    cellIndex = pending.cellIndex,
                    spanCols = pending.providerInfo.spanCols,
                    spanRows = pending.providerInfo.spanRows
                )
            )
            commitHomeItemsOptimistically(items)
            scrollToHomePageRequestFlow.value = (++scrollToHomePageSeq) to pending.page
            replacingWidgetIdFlow.value = null
            activeModalFlow.value = ActiveModalSheet.NONE
            showToast(if (oldTarget != null) "Changed to ${pending.providerInfo.widgetLabel}" else "Added ${pending.providerInfo.widgetLabel} widget")
        }
    }

    fun openAppInfo(packageName: String) {
        dismissContextMenu()
        appRepository.openAppInfo(packageName)
    }

    fun uninstallApp(packageName: String) {
        dismissContextMenu()
        appRepository.requestUninstall(packageName)
    }

    fun resetHomeLayout() {
        viewModelScope.launch {
            uiState.value.homeItems
                .filterIsInstance<HomeExternalWidgetItem>()
                .forEach { widgetHostManager.deleteAppWidgetId(it.appWidgetId) }
            selectedExternalWidgetOverlayIdFlow.value = null
            widgetActionMenuIdFlow.value = null
            replacingWidgetIdFlow.value = null
            optimisticHomeGeneration++
            optimisticDockGeneration++
            optimisticHomeItemsFlow.value = null
            optimisticDockKeysFlow.value = null
            prefsRepository.resetLayout(uiState.value.installedApps)
            activeModalFlow.value = ActiveModalSheet.NONE
            showToast("Home layout reset to defaults")
        }
    }

    fun handleBackPressed(): Boolean {
        return when {
            autoSleepOverlayActiveFlow.value -> true
            screenOffPermissionPromptFlow.value -> {
                screenOffPermissionPromptFlow.value = false
                true
            }
            widgetActionMenuIdFlow.value != null -> {
                widgetActionMenuIdFlow.value = null
                true
            }
            selectedExternalWidgetOverlayIdFlow.value != null -> {
                selectedExternalWidgetOverlayIdFlow.value = null
                true
            }
            contextTargetFlow.value != null -> {
                dismissContextMenu()
                true
            }
            showHomeMenuFlow.value -> {
                showHomeMenuFlow.value = false
                true
            }
            activeModalFlow.value != ActiveModalSheet.NONE -> {
                editingClockWidgetIdFlow.value = null
                replacingWidgetIdFlow.value = null
                activeModalFlow.value = ActiveModalSheet.NONE
                true
            }
            openFolderSelectionFlow.value.first != null -> {
                openFolderSelectionFlow.value = null to null
                true
            }
            isDrawerOpenFlow.value -> {
                closeDrawer()
                true
            }
            else -> false
        }
    }

    fun closeTransientOverlays() {
        isDrawerOpenFlow.value = false
        searchQueryFlow.value = ""
        openFolderSelectionFlow.value = null to null
        contextTargetFlow.value = null
        showHomeMenuFlow.value = false
        selectedExternalWidgetOverlayIdFlow.value = null
        widgetActionMenuIdFlow.value = null
        screenOffPermissionPromptFlow.value = false
        autoSleepOverlayActiveFlow.value = false
    }

    fun showToast(message: String) {
        toastFlow.value = message
    }

    fun clearToast() {
        toastFlow.value = null
    }

    fun openSystemWifiSettings() = openQuickSettingsAction(Settings.ACTION_WIFI_SETTINGS)
    fun openSystemBluetoothSettings() = openQuickSettingsAction(Settings.ACTION_BLUETOOTH_SETTINGS)
    fun openSystemDisplaySettings() = openQuickSettingsAction(Settings.ACTION_DISPLAY_SETTINGS)
    fun openSystemSoundSettings() = openQuickSettingsAction(Settings.ACTION_SOUND_SETTINGS)

    private fun findSpotForSpan(
        items: List<HomeItem>,
        spanCols: Int,
        spanRows: Int,
        cols: Int,
        rows: Int,
        preferredPage: Int
    ): Pair<Int, Int>? {
        val startPage = preferredPage.coerceAtLeast(0)
        val maxPage = maxOf(4, startPage)
        val searchOrder = (startPage..maxPage) + (0 until startPage)
        for (page in searchOrder) {
            val occupied = occupiedCellsOnPage(items, page, cols)
            for (r in 0..(rows - spanRows)) {
                for (c in 0..(cols - spanCols)) {
                    var fits = true
                    for (dr in 0 until spanRows) {
                        for (dc in 0 until spanCols) {
                            val cell = (r + dr) * cols + (c + dc)
                            if (cell in occupied) {
                                fits = false
                                break
                            }
                        }
                        if (!fits) break
                    }
                    if (fits) {
                        return page to (r * cols + c)
                    }
                }
            }
        }
        return null
    }

    private fun findItemOccupyingCell(
        items: List<HomeItem>,
        page: Int,
        cell: Int,
        cols: Int
    ): HomeItem? {
        val targetRow = cell / cols
        val targetCol = cell % cols
        return items.filter { it.page == page }.firstOrNull { item ->
            when (item) {
                is HomeAppItem, is HomeFolderItem -> item.cellIndex == cell
                is HomeWidgetItem -> {
                    val sr = item.cellIndex / cols
                    val sc = item.cellIndex % cols
                    targetRow in sr until (sr + item.spanRows) &&
                        targetCol in sc until (sc + item.spanCols)
                }
                is HomeExternalWidgetItem -> {
                    val sr = item.cellIndex / cols
                    val sc = item.cellIndex % cols
                    targetRow in sr until (sr + item.spanRows) &&
                        targetCol in sc until (sc + item.spanCols)
                }
            }
        }
    }

    private fun occupiedCellsOnPage(items: List<HomeItem>, page: Int, cols: Int): Set<Int> {
        val set = mutableSetOf<Int>()
        items.filter { it.page == page }.forEach { item ->
            when (item) {
                is HomeAppItem, is HomeFolderItem -> set.add(item.cellIndex)
                is HomeWidgetItem -> {
                    val startRow = item.cellIndex / cols
                    val startCol = item.cellIndex % cols
                    for (dr in 0 until item.spanRows) {
                        for (dc in 0 until item.spanCols) {
                            set.add((startRow + dr) * cols + (startCol + dc))
                        }
                    }
                }
                is HomeExternalWidgetItem -> {
                    val startRow = item.cellIndex / cols
                    val startCol = item.cellIndex % cols
                    for (dr in 0 until item.spanRows) {
                        for (dc in 0 until item.spanCols) {
                            set.add((startRow + dr) * cols + (startCol + dc))
                        }
                    }
                }
            }
        }
        return set
    }

    private fun readClockSnapshot(): ClockSnapshot {
        val now = Date()
        val dateText = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)
        val timeText = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
        val timeWithSecondsText = SimpleDateFormat("h:mm:ss", Locale.getDefault()).format(now)
        val hour = SimpleDateFormat("H", Locale.getDefault()).format(now).toIntOrNull() ?: 12
        val greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Wind down"
        }
        return ClockSnapshot(dateText, timeText, timeWithSecondsText, greeting)
    }
}

/**
 * Unwraps any folder containing exactly 1 unique app back into a standalone [HomeAppItem]
 * at the folder's page and cell, and drops empty folders.
 */
internal fun normalizeSingleAndEmptyFolders(items: List<HomeItem>): List<HomeItem> =
    items.mapNotNull { item ->
        if (item is HomeFolderItem) {
            val distinctKeys = item.appComponentKeys.distinct()
            when (distinctKeys.size) {
                0 -> null
                1 -> HomeAppItem(
                    id = item.id,
                    componentKey = distinctKeys.first(),
                    page = item.page,
                    cellIndex = item.cellIndex
                )
                else -> if (distinctKeys.size != item.appComponentKeys.size) {
                    item.copy(appComponentKeys = distinctKeys)
                } else {
                    item
                }
            }
        } else {
            item
        }
    }
