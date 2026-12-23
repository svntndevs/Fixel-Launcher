package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.RectF
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppIconCache
import com.example.data.AppRepository
import com.example.data.ExternalWidgetHostManager
import com.example.data.FeedLoadResult
import com.example.data.GoogleFeedRepository
import com.example.data.LauncherPreferencesRepository
import com.example.data.FixelSettingsPrefsCodec
import com.example.model.AdaptiveIconColorStyle
import com.example.model.AppInfo
import com.example.model.AppShortcutItem
import com.example.model.BatteryStatus
import com.example.model.BuiltInIconPack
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
import com.example.model.WidgetType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class ActiveModalSheet {
    NONE,
    WALLPAPERS,
    LAWNCHAIR_SETTINGS,
    ICON_SETTINGS,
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
    val toastMessage: String? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appRepository = AppRepository(application)
    val appIconCache = AppIconCache(application)
    val widgetHostManager = ExternalWidgetHostManager(application)
    private val prefsRepository = LauncherPreferencesRepository(application)
    private val feedRepository = GoogleFeedRepository()

    private val installedAppsFlow = MutableStateFlow<List<AppInfo>>(emptyList())
    private val widgetGroupsFlow = MutableStateFlow<List<ExternalWidgetGroup>>(emptyList())
    private val iconPacksFlow = MutableStateFlow<List<IconPackInfo>>(emptyList())
    private val searchQueryFlow = MutableStateFlow("")
    private val isDrawerOpenFlow = MutableStateFlow(false)
    private val activeModalFlow = MutableStateFlow(ActiveModalSheet.NONE)
    private val openFolderIdFlow = MutableStateFlow<String?>(null)
    private val contextTargetFlow = MutableStateFlow<ContextMenuTarget?>(null)
    private val contextShortcutsFlow = MutableStateFlow<List<AppShortcutItem>>(emptyList())
    private val showHomeMenuFlow = MutableStateFlow(false)
    private val clockFlow = MutableStateFlow(readClockSnapshot())
    private val toastFlow = MutableStateFlow<String?>(null)
    private val feedStateFlow = MutableStateFlow<FeedUiState>(FeedUiState.Idle)
    private val pendingBindIntentFlow = MutableStateFlow<Intent?>(null)
    private val pendingConfigureIdFlow = MutableStateFlow<Int?>(null)
    private val selectedExternalWidgetOverlayIdFlow = MutableStateFlow<String?>(null)
    private val widgetActionMenuIdFlow = MutableStateFlow<String?>(null)
    private val replacingWidgetIdFlow = MutableStateFlow<String?>(null)
    private val editingClockWidgetIdFlow = MutableStateFlow<String?>(null)

    private var pendingWidgetPlacement: PendingExternalWidgetPlacement? = null

    private data class ClockSnapshot(
        val dateText: String,
        val timeText: String,
        val timeWithSecondsText: String,
        val greeting: String
    )

    private data class InteractionState(
        val query: String,
        val drawerOpen: Boolean,
        val modal: ActiveModalSheet,
        val folderId: String?,
        val homeMenu: Boolean
    )

    private data class MenuOverlayState(
        val target: ContextMenuTarget?,
        val shortcuts: List<AppShortcutItem>,
        val toast: String?,
        val feed: FeedUiState,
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
        searchQueryFlow,
        isDrawerOpenFlow,
        activeModalFlow,
        openFolderIdFlow,
        showHomeMenuFlow
    ) { query, drawerOpen, modal, folderId, homeMenu ->
        InteractionState(query, drawerOpen, modal, folderId, homeMenu)
    }

    private val overlayBaseFlow = combine(
        contextTargetFlow,
        contextShortcutsFlow,
        toastFlow,
        feedStateFlow,
        combine(widgetGroupsFlow, iconPacksFlow) { widgets, packs -> widgets to packs }
    ) { target, shortcuts, toast, feed, widgetAndPacks ->
        Triple(target to shortcuts, toast to feed, widgetAndPacks)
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
        MenuOverlayState(
            target = base.first.first,
            shortcuts = base.first.second,
            toast = base.second.first,
            feed = base.second.second,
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

    val uiState: StateFlow<LauncherUiState> = combine(
        installedAppsFlow,
        prefsRepository.workspaceFlow,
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
        val validHomeItems = stored.homeItems.mapNotNull { item ->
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
        val maxPage = (validHomeItems.maxOfOrNull { it.page } ?: 0).coerceAtLeast(1)
        val wallpaper = LauncherPreferencesRepository.WALLPAPER_PRESETS
            .find { it.id == stored.settings.selectedWallpaperId }
            ?: LauncherPreferencesRepository.WALLPAPER_PRESETS.first()

        val account = GoogleAccountState(
            email = stored.settings.connectedGoogleEmail,
            displayName = stored.settings.connectedGoogleName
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
            openFolderId = interaction.folderId,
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
                    Triple(
                        it.settings.showGoogleFeed,
                        it.settings.feedTopics,
                        it.settings.connectedGoogleEmail
                    )
                }
                .distinctUntilChanged()
                .collect { (showFeed, topics, email) ->
                    if (showFeed && feedStateFlow.value is FeedUiState.Idle) {
                        preloadGoogleFeed(topics = topics, accountEmail = email)
                    }
                }
        }
        viewModelScope.launch {
            appRepository.observePackageChanges().collect {
                refreshApps()
            }
        }
        viewModelScope.launch {
            while (true) {
                clockFlow.value = readClockSnapshot()
                delay(1_000L)
            }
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
            prefsRepository.updateSettings {
                it.copy(
                    connectedGoogleEmail = cleanEmail,
                    connectedGoogleName = display
                )
            }
            refreshGoogleFeed(force = true)
            showToast("Connected $cleanEmail")
        }
    }

    fun disconnectGoogleAccount() {
        viewModelScope.launch {
            prefsRepository.updateSettings {
                it.copy(connectedGoogleEmail = null, connectedGoogleName = null)
            }
            feedStateFlow.value = FeedUiState.Idle
            showToast("Disconnected Google account")
        }
    }

    fun toggleFeedTopic(topic: FeedTopic) {
        viewModelScope.launch {
            prefsRepository.updateSettings { current ->
                val next = current.feedTopics.toMutableSet()
                if (!next.add(topic)) {
                    if (next.size > 1) next.remove(topic)
                }
                current.copy(feedTopics = next)
            }
            refreshGoogleFeed(force = true)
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
    }

    private fun preloadGoogleFeed(
        topics: Set<FeedTopic>,
        accountEmail: String?
    ) {
        if (feedStateFlow.value is FeedUiState.Loaded || feedStateFlow.value is FeedUiState.Loading) {
            return
        }
        viewModelScope.launch {
            feedStateFlow.value = FeedUiState.Loading
            when (
                val result = feedRepository.fetchPersonalizedFeed(
                    topics = topics,
                    accountEmail = accountEmail
                )
            ) {
                is FeedLoadResult.Success -> {
                    feedStateFlow.value = FeedUiState.Loaded(result.articles)
                }
                is FeedLoadResult.Error -> {
                    feedStateFlow.value = FeedUiState.Error(result.message)
                }
            }
        }
    }

    fun refreshGoogleFeed(force: Boolean = true) {
        val state = uiState.value
        if (!force && (feedStateFlow.value is FeedUiState.Loaded || feedStateFlow.value is FeedUiState.Loading)) return
        viewModelScope.launch {
            feedStateFlow.value = FeedUiState.Loading
            when (
                val result = feedRepository.fetchPersonalizedFeed(
                    topics = state.settings.feedTopics,
                    accountEmail = state.googleAccount.email
                )
            ) {
                is FeedLoadResult.Success -> {
                    feedStateFlow.value = FeedUiState.Loaded(result.articles)
                }
                is FeedLoadResult.Error -> {
                    feedStateFlow.value = FeedUiState.Error(result.message)
                }
            }
        }
    }

    fun openArticleUrl(url: String) {
        appRepository.openUrl(url)
    }

    fun launchApp(app: AppInfo) {
        val launched = appRepository.launchApp(app)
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
        openFolderIdFlow.value = null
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

    fun setShowHomeActionMenu(show: Boolean) {
        selectedExternalWidgetOverlayIdFlow.value = null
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

    fun closeModal() {
        editingClockWidgetIdFlow.value = null
        replacingWidgetIdFlow.value = null
        activeModalFlow.value = ActiveModalSheet.NONE
    }

    fun openFolder(folderId: String?) {
        selectedExternalWidgetOverlayIdFlow.value = null
        widgetActionMenuIdFlow.value = null
        openFolderIdFlow.value = folderId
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
            selectedExternalWidgetOverlayIdFlow.value = null
            widgetActionMenuIdFlow.value = target.id
        }
    }

    fun toggleWidgetOverlay(itemId: String) {
        selectedExternalWidgetOverlayIdFlow.value = null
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

    fun openGoogleSearchPageExternal() {
        appRepository.openUrl(uiState.value.fixelSettings.searchProvider.homeUrl)
    }

    fun updateFixelSettings(transform: (FixelSettingsState) -> FixelSettingsState) {
        viewModelScope.launch {
            val prev = uiState.value.fixelSettings
            val next = transform(prev)
            if (next.gridColumns != prev.gridColumns || next.gridRows != prev.gridRows) {
                val clamped = GridSize.clamped(next.gridColumns, next.gridRows)
                val currentItems = uiState.value.homeItems
                if (currentItems.isNotEmpty()) {
                    val adjusted = reflowHomeItemsForGrid(
                        items = currentItems,
                        oldCols = prev.gridColumns,
                        newCols = clamped.columns,
                        newRows = clamped.rows
                    )
                    prefsRepository.saveHomeItems(adjusted)
                }
                prefsRepository.updateFixelSettings {
                    transform(it).copy(gridColumns = clamped.columns, gridRows = clamped.rows)
                }
                refreshInstalledWidgets()
            } else {
                prefsRepository.updateFixelSettings(transform)
            }
            if (!prev.discoverEnabled && next.discoverEnabled) {
                ensureFeedLoaded()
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
            dockKeys = state.dockApps.map { it.componentKey }
        )
    }

    fun createBackupSnapshot() {
        val stamp = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
        updateFixelSettings { it.copy(lastBackupLabel = stamp) }
        copyFixelBackupToClipboard()
        showToast("Backup snapshot saved & copied ($stamp)")
    }

    fun copyFixelBackupToClipboard() {
        val json = buildFixelBackupJson()
        val clipboard = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Fixel Launcher Backup", json))
        showToast("Fixel backup JSON copied to clipboard")
    }

    fun shareFixelBackup() {
        val json = buildFixelBackupJson()
        appRepository.sharePlainText("Fixel Launcher Settings Backup", json)
    }

    fun restoreFixelBackup(rawJson: String) {
        val parsed = FixelSettingsPrefsCodec.decodeFixelBackupJson(
            rawJson = rawJson,
            fallback = uiState.value.fixelSettings
        )
        parsed.onSuccess { restored ->
            updateFixelSettings { restored }
            showToast("Configuration restored")
        }.onFailure {
            showToast("Invalid backup JSON format")
        }
    }

    fun setIconScale(scale: Float) {
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(iconScale = scale.coerceIn(0.75f, 1.30f)) }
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
            prefsRepository.updateSettings { it.copy(selectedIconPackId = iconPackId) }
        }
    }

    fun selectIconShape(shape: IconShapeOption) {
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(iconShape = shape) }
        }
    }

    fun setThemedIconsEnabled(enabled: Boolean) {
        viewModelScope.launch {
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
            prefsRepository.updateSettings { it.copy(labelTextScale = scale.coerceIn(0.85f, 1.25f)) }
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
            showToast("Icon settings reset")
        }
    }

    fun selectGridSize(gridSize: GridSize) {
        val clamped = GridSize.clamped(gridSize.columns, gridSize.rows)
        viewModelScope.launch {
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
                prefsRepository.saveHomeItems(adjusted)
            }
            prefsRepository.updateSettings { it.copy(gridSize = clamped) }
            refreshInstalledWidgets()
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
        viewModelScope.launch {
            prefsRepository.updateSettings {
                it.copy(selectedWallpaperId = preset.id, customWallpaperUri = null)
            }
        }
    }

    fun selectCustomWallpaperUri(uriString: String) {
        viewModelScope.launch {
            prefsRepository.updateSettings {
                it.copy(customWallpaperUri = uriString)
            }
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

    fun moveLockScreenElement(elementId: String, xFraction: Float, yFraction: Float) {
        val clampedX = xFraction.coerceIn(0.08f, 0.92f)
        val clampedY = yFraction.coerceIn(0.08f, 0.92f)
        viewModelScope.launch {
            prefsRepository.updateSettings { current ->
                current.copy(
                    lockScreenElements = current.lockScreenElements.map { element ->
                        if (element.id == elementId) {
                            element.copy(xFraction = clampedX, yFraction = clampedY)
                        } else {
                            element
                        }
                    }
                )
            }
        }
    }

    fun toggleLockScreenElementEnabled(elementId: String) {
        viewModelScope.launch {
            prefsRepository.updateSettings { current ->
                current.copy(
                    lockScreenElements = current.lockScreenElements.map { element ->
                        if (element.id == elementId) {
                            element.copy(isEnabled = !element.isEnabled)
                        } else {
                            element
                        }
                    }
                )
            }
        }
    }

    fun resetLockScreenLayout() {
        viewModelScope.launch {
            prefsRepository.updateSettings { current ->
                current.copy(lockScreenElements = com.example.model.DEFAULT_LOCK_SCREEN_ELEMENTS)
            }
            showToast("Lock screen layout reset")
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
            prefsRepository.saveHomeItems(currentItems)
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
            val maxCell = (cols * rows - 1).coerceAtLeast(0)
            val safeTargetPage = targetPage.coerceAtLeast(0)
            val safeTargetCell = targetCell.coerceIn(0, maxCell)
            val items = applyCellOverrides(
                items = state.homeItems,
                targetPage = safeTargetPage,
                cellOverrides = cellOverrides,
                maxCell = maxCell
            ).toMutableList()

            val occupyingTarget = findItemOccupyingCell(
                items = items,
                page = safeTargetPage,
                cell = safeTargetCell,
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
                            page = safeTargetPage,
                            cellIndex = safeTargetCell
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
                            page = safeTargetPage,
                            cellIndex = safeTargetCell
                        )
                    )
                }
            }
            prefsRepository.saveHomeItems(items)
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
            prefsRepository.saveDockItems(currentDock)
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
            prefsRepository.saveDockItems(currentDock)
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
            prefsRepository.saveDockItems(next)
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
                prefsRepository.saveDockItems(current)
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
            prefsRepository.saveHomeItems(next)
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
                        prefsRepository.saveHomeItems(items)
                        showToast("Added ${app.label} to ${folder.title}")
                    }
                }
            } else {
                val cols = state.settings.gridSize.columns
                val maxCells = cols * state.settings.gridSize.rows
                val occupied = occupiedCellsOnPage(items, page, cols)
                val free = (0 until maxCells).firstOrNull { it !in occupied } ?: 0
                items.add(
                    HomeFolderItem(
                        id = UUID.randomUUID().toString(),
                        title = "Apps",
                        appComponentKeys = listOf(app.componentKey),
                        page = page,
                        cellIndex = free
                    )
                )
                prefsRepository.saveHomeItems(items)
                showToast("Created folder with ${app.label}")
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
            prefsRepository.saveHomeItems(items)
        }
    }

    fun removeAppFromFolder(folderId: String, componentKey: String) {
        viewModelScope.launch {
            val items = uiState.value.homeItems.mapNotNull { item ->
                if (item is HomeFolderItem && item.id == folderId) {
                    val remaining = item.appComponentKeys.filterNot { it == componentKey }
                    if (remaining.isEmpty()) null else item.copy(appComponentKeys = remaining)
                } else {
                    item
                }
            }
            prefsRepository.saveHomeItems(items)
            if (items.none { it.id == folderId }) {
                openFolderIdFlow.value = null
            }
            dismissContextMenu()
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
            val cols = state.settings.gridSize.columns
            val rows = state.settings.gridSize.rows
            val maxCell = (cols * rows - 1).coerceAtLeast(0)
            val safeTargetPage = targetPage.coerceAtLeast(0)
            val safeTargetCell = targetCell.coerceIn(0, maxCell)
            val items = applyCellOverrides(
                items = state.homeItems,
                targetPage = safeTargetPage,
                cellOverrides = cellOverrides,
                maxCell = maxCell
            ).toMutableList()
            val moving = items.find { it.id == itemId } ?: return@launch

            if (moving is HomeWidgetItem || moving is HomeExternalWidgetItem) {
                val spanCols = when (moving) {
                    is HomeWidgetItem -> moving.spanCols
                    is HomeExternalWidgetItem -> moving.spanCols
                    else -> 1
                }.coerceIn(1, cols)
                val spanRows = when (moving) {
                    is HomeWidgetItem -> moving.spanRows
                    is HomeExternalWidgetItem -> moving.spanRows
                    else -> 1
                }.coerceIn(1, rows)

                val targetRow = (safeTargetCell / cols).coerceIn(0, rows - spanRows)
                val targetCol = (safeTargetCell % cols).coerceIn(0, cols - spanCols)
                val adjustedCell = targetRow * cols + targetCol
                if (moving.page == safeTargetPage && moving.cellIndex == adjustedCell) {
                    return@launch
                }
                val otherOccupied = occupiedCellsOnPage(
                    items = items.filterNot { it.id == itemId },
                    page = safeTargetPage,
                    cols = cols
                )
                var canPlace = true
                for (dr in 0 until spanRows) {
                    for (dc in 0 until spanCols) {
                        if ((targetRow + dr) * cols + (targetCol + dc) in otherOccupied) {
                            canPlace = false
                            break
                        }
                    }
                    if (!canPlace) break
                }
                if (!canPlace) {
                    showToast("Not enough free space at that spot")
                    return@launch
                }
                val idx = items.indexOfFirst { it.id == itemId }
                if (idx >= 0) {
                    items[idx] = when (moving) {
                        is HomeWidgetItem -> moving.copy(page = safeTargetPage, cellIndex = adjustedCell)
                        is HomeExternalWidgetItem -> moving.copy(page = safeTargetPage, cellIndex = adjustedCell)
                        else -> moving
                    }
                    prefsRepository.saveHomeItems(items)
                }
                return@launch
            }

            if (moving.page == safeTargetPage && moving.cellIndex == safeTargetCell && cellOverrides.isEmpty()) {
                return@launch
            }

            val occupyingTarget = findItemOccupyingCell(
                items = items.filterNot { it.id == itemId },
                page = safeTargetPage,
                cell = safeTargetCell,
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
                            title = "Folder",
                            appComponentKeys = listOf(occupyingTarget.componentKey, moving.componentKey),
                            page = safeTargetPage,
                            cellIndex = safeTargetCell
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
                        items[movingIdx] = moving.copy(page = safeTargetPage, cellIndex = safeTargetCell)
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
                            is HomeAppItem -> moving.copy(page = safeTargetPage, cellIndex = safeTargetCell)
                            is HomeFolderItem -> moving.copy(page = safeTargetPage, cellIndex = safeTargetCell)
                            else -> moving
                        }
                    }
                }
            }
            prefsRepository.saveHomeItems(items)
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
            val cols = state.settings.gridSize.columns
            val rows = state.settings.gridSize.rows
            val maxCell = (cols * rows - 1).coerceAtLeast(0)
            val currentDock = state.dockApps.map { it.componentKey }.toMutableList()
            val componentKey = currentDock.getOrNull(dockIndex) ?: return@launch
            val safeTargetPage = targetPage.coerceAtLeast(0)
            val safeTargetCell = targetCell.coerceIn(0, maxCell)
            val items = applyCellOverrides(
                items = state.homeItems,
                targetPage = safeTargetPage,
                cellOverrides = cellOverrides,
                maxCell = maxCell
            ).toMutableList()

            val occupyingTarget = findItemOccupyingCell(
                items = items,
                page = safeTargetPage,
                cell = safeTargetCell,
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
                            title = "Folder",
                            appComponentKeys = listOf(occupyingTarget.componentKey, componentKey),
                            page = safeTargetPage,
                            cellIndex = safeTargetCell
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
                            page = safeTargetPage,
                            cellIndex = safeTargetCell
                        )
                    )
                }
            }
            prefsRepository.saveDockItems(currentDock)
            prefsRepository.saveHomeItems(items)
        }
    }

    private fun applyCellOverrides(
        items: List<HomeItem>,
        targetPage: Int,
        cellOverrides: Map<String, Int>,
        maxCell: Int
    ): List<HomeItem> {
        if (cellOverrides.isEmpty()) return items
        return items.map { item ->
            val newCell = if (item.page == targetPage) cellOverrides[item.id] else null
            if (newCell == null) {
                item
            } else {
                val clamped = newCell.coerceIn(0, maxCell)
                when (item) {
                    is HomeAppItem -> item.copy(cellIndex = clamped)
                    is HomeFolderItem -> item.copy(cellIndex = clamped)
                    else -> item
                }
            }
        }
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
            prefsRepository.saveDockItems(currentDock)
        }
    }

    fun moveHomeAppToDock(homeItemId: String, targetDockIndex: Int) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val maxDock = state.settings.gridSize.columns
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
            prefsRepository.saveDockItems(currentDock)
            prefsRepository.saveHomeItems(items)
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
            val cols = state.settings.gridSize.columns
            val rows = state.settings.gridSize.rows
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
            prefsRepository.saveHomeItems(items)
        }
    }

    fun addWidgetToHome(widgetType: WidgetType, preferredPage: Int = 0) {
        if (isHomeLocked()) {
            showToast("Home layout is locked in Fixel Settings")
            return
        }
        viewModelScope.launch {
            val state = uiState.value
            val cols = state.settings.gridSize.columns
            val rows = state.settings.gridSize.rows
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
            prefsRepository.saveHomeItems(items)
            replacingWidgetIdFlow.value = null
            activeModalFlow.value = ActiveModalSheet.NONE
            showToast(if (oldTarget != null) "Changed to ${widgetType.displayName}" else "Added ${widgetType.displayName} widget")
        }
    }

    fun requestAddExternalWidget(info: ExternalWidgetProviderInfo, preferredPage: Int = 0) {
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

        val options = widgetHostManager.buildWidgetSizeOptions(
            widthDp = (spanCols * 76).coerceAtLeast(16),
            heightDp = (spanRows * 86).coerceAtLeast(16)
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
            prefsRepository.saveHomeItems(items)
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
            prefsRepository.resetLayout(uiState.value.installedApps)
            activeModalFlow.value = ActiveModalSheet.NONE
            showToast("Home layout reset to defaults")
        }
    }

    fun handleBackPressed(): Boolean {
        return when {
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
            openFolderIdFlow.value != null -> {
                openFolderIdFlow.value = null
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
        openFolderIdFlow.value = null
        contextTargetFlow.value = null
        showHomeMenuFlow.value = false
        selectedExternalWidgetOverlayIdFlow.value = null
        widgetActionMenuIdFlow.value = null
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
        for (page in preferredPage..4) {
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
