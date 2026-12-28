package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.model.AdaptiveIconColorStyle
import com.example.model.AppInfo
import com.example.model.BuiltInIconPack
import com.example.model.CalendarEventItem
import com.example.model.FeedTopic
import com.example.model.GridSize
import com.example.model.HomeAppItem
import com.example.model.HomeExternalWidgetItem
import com.example.model.HomeFolderItem
import com.example.model.HomeItem
import com.example.model.HomeWidgetItem
import com.example.model.IconShapeOption
import com.example.model.LauncherSettings
import com.example.model.SwipeDownAction
import com.example.model.TwoFingerSwipeAction
import com.example.model.WallpaperPaletteSeed
import com.example.model.WallpaperPreset
import com.example.model.WidgetType
import com.example.model.FixelSettingsState
import com.example.model.toFixelShape
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "pixel_home_prefs")

data class StoredWorkspaceState(
    val settings: LauncherSettings,
    val fixelSettings: FixelSettingsState,
    val dockComponentKeys: List<String>,
    val homeItems: List<HomeItem>,
    val launchCounts: Map<String, Int>,
    val isInitialized: Boolean
)

class LauncherPreferencesRepository(private val context: Context) {

    companion object {
        val WALLPAPER_PRESETS = listOf(
            WallpaperPreset(
                id = "wallpaper_fixel_default",
                name = "Fixel Horizon",
                drawableRes = R.drawable.img_wallpaper_fixel_default,
                isDark = false,
                seed = WallpaperPaletteSeed.BLOOM_BLUE
            ),
            WallpaperPreset(
                id = "wallpaper_colosseum",
                name = "Roman Colosseum",
                drawableRes = R.drawable.img_wallpaper_colosseum,
                isDark = false,
                seed = WallpaperPaletteSeed.BLOOM_BLUE
            ),
            WallpaperPreset(
                id = "wallpaper_poly_peaks",
                name = "Twin Peaks",
                drawableRes = R.drawable.img_wallpaper_poly_peaks,
                isDark = false,
                seed = WallpaperPaletteSeed.MINERAL_SAGE
            ),
            WallpaperPreset(
                id = "wallpaper_pyramids",
                name = "Giza Dunes",
                drawableRes = R.drawable.img_wallpaper_pyramids,
                isDark = false,
                seed = WallpaperPaletteSeed.BLOOM_BLUE
            ),
            WallpaperPreset(
                id = "wallpaper_fixel_crest",
                name = "Fixel Crest",
                drawableRes = R.drawable.img_wallpaper_fixel_crest,
                isDark = false,
                seed = WallpaperPaletteSeed.BLOOM_BLUE
            ),
            WallpaperPreset(
                id = "wallpaper_alpine_waterfall",
                name = "Alpine Cascades",
                drawableRes = R.drawable.img_wallpaper_alpine_waterfall,
                isDark = false,
                seed = WallpaperPaletteSeed.MINERAL_SAGE
            ),
            WallpaperPreset(
                id = "wallpaper_torn_paper",
                name = "Origami Cut",
                drawableRes = R.drawable.img_wallpaper_torn_paper,
                isDark = false,
                seed = WallpaperPaletteSeed.MINERAL_SAGE
            )
        )

        private val KEY_INITIALIZED = booleanPreferencesKey("initialized")
        private val KEY_GRID_SIZE = stringPreferencesKey("grid_size")
        private val KEY_GRID_COLS = intPreferencesKey("grid_cols")
        private val KEY_GRID_ROWS = intPreferencesKey("grid_rows")
        private val KEY_DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
        private val KEY_ICON_SCALE = floatPreferencesKey("icon_scale")
        private val KEY_ICON_PACK_ID = stringPreferencesKey("icon_pack_id")
        private val KEY_ICON_SHAPE = stringPreferencesKey("icon_shape")
        private val KEY_THEMED_ICONS_ENABLED = booleanPreferencesKey("themed_icons_enabled")
        private val KEY_THEMED_ICONS_IN_DRAWER = booleanPreferencesKey("themed_icons_in_drawer")
        private val KEY_ADAPTIVE_COLOR_STYLE = stringPreferencesKey("adaptive_color_style")
        private val KEY_LABEL_TEXT_SCALE = floatPreferencesKey("label_text_scale")
        private val KEY_TWO_LINE_LABELS = booleanPreferencesKey("two_line_labels")
        private val KEY_SHOW_DOCK = booleanPreferencesKey("show_dock")
        private val KEY_SHOW_DOCK_SEARCH = booleanPreferencesKey("show_dock_search")
        private val KEY_SHOW_SUGGESTIONS = booleanPreferencesKey("show_suggestions")
        private val KEY_SHOW_AT_A_GLANCE = booleanPreferencesKey("show_at_a_glance")
        private val KEY_SHOW_GOOGLE_FEED = booleanPreferencesKey("show_google_feed")
        private val KEY_SHOW_HOME_LABELS = booleanPreferencesKey("show_home_labels")
        private val KEY_SHOW_DRAWER_LABELS = booleanPreferencesKey("show_drawer_labels")
        private val KEY_LOCK_HOME_LAYOUT = booleanPreferencesKey("lock_home_layout")
        private val KEY_SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
        private val KEY_MIGRATED_SWIPE_DOWN_NOTIFS = booleanPreferencesKey("migrated_swipe_down_notifs")
        private val KEY_TWO_FINGER_SWIPE_ACTION = stringPreferencesKey("two_finger_swipe_action")
        private val KEY_SHOW_BOTTOM_LENS_SHORTCUT = booleanPreferencesKey("show_bottom_lens_shortcut")
        private val KEY_WALLPAPER_ID = stringPreferencesKey("wallpaper_id")
        private val KEY_CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        private val KEY_QUICK_NOTE = stringPreferencesKey("quick_note_text")
        private val KEY_HIDDEN_APPS = stringSetPreferencesKey("hidden_apps")
        private val KEY_GOOGLE_EMAIL = stringPreferencesKey("google_email")
        private val KEY_GOOGLE_NAME = stringPreferencesKey("google_name")
        private val KEY_GOOGLE_PHOTO_URL = stringPreferencesKey("google_photo_url")
        private val KEY_FEED_TOPICS = stringSetPreferencesKey("feed_topics")
        private val KEY_CUSTOM_FEED_TOPICS = stringPreferencesKey("custom_feed_topics_json")
        private val KEY_SELECTED_CUSTOM_FEED_TOPICS = stringSetPreferencesKey("selected_custom_feed_topics")
        private val KEY_SAVED_ARTICLES = stringSetPreferencesKey("saved_articles")
        private val KEY_DOCK_JSON = stringPreferencesKey("dock_json")
        private val KEY_HOME_ITEMS_JSON = stringPreferencesKey("home_items_json")
        private val KEY_LAUNCH_COUNTS_JSON = stringPreferencesKey("launch_counts_json")
        private val KEY_CLOCK_SHOW_WEATHER = booleanPreferencesKey("clock_show_weather")
        private val KEY_CLOCK_SHOW_DATE = booleanPreferencesKey("clock_show_date")
        private val KEY_CLOCK_SHOW_SECONDS = booleanPreferencesKey("clock_show_seconds")
        private val KEY_WALLPAPER_FOLDER_TREE_URI = stringPreferencesKey("wallpaper_folder_tree_uri")
        private val KEY_WALLPAPER_FOLDER_NAME = stringPreferencesKey("wallpaper_folder_name")
        private val KEY_WALLPAPER_FOLDER_URIS_JSON = stringPreferencesKey("wallpaper_folder_uris_json")
        private val KEY_WALLPAPER_AUTO_ROTATE = booleanPreferencesKey("wallpaper_auto_rotate_enabled")
        private val KEY_WALLPAPER_INTERVAL_HOURS = intPreferencesKey("wallpaper_rotation_interval_hours")
        private val KEY_LAST_ROTATED_WALLPAPER_URI = stringPreferencesKey("last_rotated_wallpaper_uri")
        private val KEY_LAST_ROTATED_WALLPAPER_INDEX = intPreferencesKey("last_rotated_wallpaper_index")
        private val KEY_WALLPAPER_ROTATION_ERROR = stringPreferencesKey("wallpaper_rotation_error")
        private val KEY_CALENDAR_EVENTS_JSON = stringPreferencesKey("calendar_events_json")
        private val KEY_GOOGLE_CALENDAR_SYNC_ENABLED = booleanPreferencesKey("google_calendar_sync_enabled")

        private const val WEATHER_CACHE_PREFS = "fixel_weather_cache"
        private const val CACHE_KEY_TEMP_F = "last_temp_f"
        private const val CACHE_KEY_WEATHER_CODE = "last_weather_code"
        private const val CACHE_KEY_CONDITION = "last_condition"

        fun saveCachedWeatherSnapshot(
            context: Context,
            tempF: Int?,
            weatherCode: Int,
            conditionLabel: String
        ) {
            if (tempF == null) return
            context.getSharedPreferences(WEATHER_CACHE_PREFS, Context.MODE_PRIVATE).edit()
                .putInt(CACHE_KEY_TEMP_F, tempF)
                .putInt(CACHE_KEY_WEATHER_CODE, weatherCode)
                .putString(CACHE_KEY_CONDITION, conditionLabel)
                .apply()
        }

        fun readCachedWeatherSnapshot(context: Context): com.example.model.WeatherForecastState {
            val sp = context.getSharedPreferences(WEATHER_CACHE_PREFS, Context.MODE_PRIVATE)
            val hasTemp = sp.contains(CACHE_KEY_TEMP_F)
            return com.example.model.WeatherForecastState(
                currentTempF = if (hasTemp) sp.getInt(CACHE_KEY_TEMP_F, 68) else 68,
                currentWeatherCode = sp.getInt(CACHE_KEY_WEATHER_CODE, 0),
                conditionLabel = sp.getString(CACHE_KEY_CONDITION, "Clear").orEmpty().ifBlank { "Clear" },
                isLoading = false
            )
        }
    }

    val workspaceFlow: Flow<StoredWorkspaceState> = context.launcherDataStore.data.map { prefs ->
        val settings = readSettingsFromPrefs(prefs)
        val fixelSettings = FixelSettingsPrefsCodec.readFixelSettings(prefs, settings)
        StoredWorkspaceState(
            settings = settings,
            fixelSettings = fixelSettings,
            dockComponentKeys = decodeStringList(prefs[KEY_DOCK_JSON]),
            homeItems = decodeHomeItems(prefs[KEY_HOME_ITEMS_JSON]),
            launchCounts = decodeLaunchCounts(prefs[KEY_LAUNCH_COUNTS_JSON]),
            isInitialized = prefs[KEY_INITIALIZED] ?: false
        )
    }

    private fun readSettingsFromPrefs(prefs: Preferences): LauncherSettings {
        val topics = prefs[KEY_FEED_TOPICS]?.mapNotNull { name ->
            FeedTopic.entries.find { it.name == name }
        }?.toSet()?.ifEmpty { setOf(FeedTopic.TOP_STORIES, FeedTopic.TECHNOLOGY) }
            ?: setOf(FeedTopic.TOP_STORIES, FeedTopic.TECHNOLOGY)

        val storedCols = prefs[KEY_GRID_COLS]
        val storedRows = prefs[KEY_GRID_ROWS]
        val resolvedGridSize = if (storedCols != null && storedRows != null) {
            GridSize.clamped(storedCols, storedRows)
        } else {
            GridSize.parse(prefs[KEY_GRID_SIZE]) ?: GridSize.GRID_6X6
        }

        val migratedNotifs = prefs[KEY_MIGRATED_SWIPE_DOWN_NOTIFS] ?: false
        val rawSwipeAction = prefs[KEY_SWIPE_DOWN_ACTION]?.let { name ->
            SwipeDownAction.entries.find { it.name == name }
        }
        val swipeDownAction = if (!migratedNotifs && (rawSwipeAction == null || rawSwipeAction == SwipeDownAction.SEARCH)) {
            SwipeDownAction.NOTIFICATIONS
        } else {
            rawSwipeAction ?: SwipeDownAction.NOTIFICATIONS
        }

        return LauncherSettings(
            gridSize = resolvedGridSize,
            drawerColumns = (prefs[KEY_DRAWER_COLUMNS] ?: 6).let { if (it <= 0) 6 else it.coerceIn(GridSize.MIN_COLS, GridSize.MAX_COLS) },
            iconScale = (prefs[KEY_ICON_SCALE] ?: 1.0f).coerceIn(0.64f, 1.30f),
            selectedIconPackId = prefs[KEY_ICON_PACK_ID]?.let { FixelSettingsPrefsCodec.normalizePackId(it) } ?: "fixel_adaptive",
            iconShape = prefs[KEY_ICON_SHAPE]?.let { name ->
                IconShapeOption.entries.find { it.name == name }
            } ?: IconShapeOption.CIRCLE,
            themedIconsEnabled = prefs[KEY_THEMED_ICONS_ENABLED] ?: false,
            themedIconsInDrawer = prefs[KEY_THEMED_ICONS_IN_DRAWER] ?: true,
            adaptiveColorStyle = prefs[KEY_ADAPTIVE_COLOR_STYLE]?.let { name ->
                AdaptiveIconColorStyle.entries.find { it.name == name }
            } ?: AdaptiveIconColorStyle.WALLPAPER_TONAL,
            labelTextScale = (prefs[KEY_LABEL_TEXT_SCALE] ?: 1.0f).coerceIn(0.85f, 2.00f),
            twoLineLabels = prefs[KEY_TWO_LINE_LABELS] ?: false,
            showDock = prefs[KEY_SHOW_DOCK] ?: true,
            showDockSearchBar = prefs[KEY_SHOW_DOCK_SEARCH] ?: true,
            showSuggestions = prefs[KEY_SHOW_SUGGESTIONS] ?: true,
            showAtAGlance = prefs[KEY_SHOW_AT_A_GLANCE] ?: false,
            showGoogleFeed = prefs[KEY_SHOW_GOOGLE_FEED] ?: true,
            showHomeLabels = prefs[KEY_SHOW_HOME_LABELS] ?: true,
            showDrawerLabels = prefs[KEY_SHOW_DRAWER_LABELS] ?: true,
            lockHomeLayout = prefs[KEY_LOCK_HOME_LAYOUT] ?: false,
            swipeDownAction = swipeDownAction,
            twoFingerSwipeAction = prefs[KEY_TWO_FINGER_SWIPE_ACTION]?.let { name ->
                TwoFingerSwipeAction.entries.find { it.name == name }
            } ?: TwoFingerSwipeAction.NONE,
            showBottomLensShortcut = prefs[KEY_SHOW_BOTTOM_LENS_SHORTCUT] ?: true,
            selectedWallpaperId = prefs[KEY_WALLPAPER_ID]
                ?.takeIf { storedId -> WALLPAPER_PRESETS.any { it.id == storedId } }
                ?: "wallpaper_fixel_default",
            customWallpaperUri = prefs[KEY_CUSTOM_WALLPAPER_URI],
            wallpaperFolderTreeUri = prefs[KEY_WALLPAPER_FOLDER_TREE_URI],
            wallpaperFolderName = prefs[KEY_WALLPAPER_FOLDER_NAME],
            wallpaperFolderImageUris = decodeStringList(prefs[KEY_WALLPAPER_FOLDER_URIS_JSON]),
            wallpaperAutoRotateEnabled = prefs[KEY_WALLPAPER_AUTO_ROTATE] ?: false,
            wallpaperRotationIntervalHours = WallpaperRotationPlanner.normalizeIntervalHours(
                prefs[KEY_WALLPAPER_INTERVAL_HOURS] ?: 1
            ),
            lastRotatedWallpaperUri = prefs[KEY_LAST_ROTATED_WALLPAPER_URI],
            lastRotatedWallpaperIndex = prefs[KEY_LAST_ROTATED_WALLPAPER_INDEX] ?: -1,
            wallpaperRotationError = prefs[KEY_WALLPAPER_ROTATION_ERROR],
            quickNoteText = prefs[KEY_QUICK_NOTE]
                ?: "Tap to jot a quick note on your Fixel Home...",
            hiddenApps = prefs[KEY_HIDDEN_APPS] ?: emptySet(),
            connectedGoogleEmail = prefs[KEY_GOOGLE_EMAIL],
            connectedGoogleName = prefs[KEY_GOOGLE_NAME],
            connectedGooglePhotoUrl = prefs[KEY_GOOGLE_PHOTO_URL],
            feedTopics = topics,
            customFeedTopics = prefs[KEY_CUSTOM_FEED_TOPICS]?.let { decodeStringList(it) } ?: listOf("Anime"),
            selectedCustomFeedTopics = prefs[KEY_SELECTED_CUSTOM_FEED_TOPICS] ?: emptySet(),
            savedArticleLinks = prefs[KEY_SAVED_ARTICLES] ?: emptySet(),
            clockShowWeather = prefs[KEY_CLOCK_SHOW_WEATHER] ?: true,
            clockShowDate = prefs[KEY_CLOCK_SHOW_DATE] ?: true,
            clockShowSeconds = prefs[KEY_CLOCK_SHOW_SECONDS] ?: false,
            calendarEvents = decodeCalendarEvents(prefs[KEY_CALENDAR_EVENTS_JSON]),
            googleCalendarSyncEnabled = prefs[KEY_GOOGLE_CALENDAR_SYNC_ENABLED] ?: false
        )
    }

    suspend fun readCurrentSettingsSnapshot(): LauncherSettings {
        val prefs = context.launcherDataStore.data.first()
        return readSettingsFromPrefs(prefs)
    }

    suspend fun performRandomWallpaperRotation(rescanFolder: Boolean = false): WallpaperRotationOutcome {
        val snapshot = readCurrentSettingsSnapshot()
        val treeUri = snapshot.wallpaperFolderTreeUri
        if (treeUri.isNullOrBlank()) {
            return WallpaperRotationOutcome(
                success = false,
                errorMessage = "No wallpaper folder selected"
            )
        }

        val scan = if (rescanFolder || snapshot.wallpaperFolderImageUris.isEmpty()) {
            WallpaperFolderManager.scanFolderImages(context, treeUri)
        } else {
            WallpaperFolderScanResult(
                folderName = snapshot.wallpaperFolderName,
                imageUris = snapshot.wallpaperFolderImageUris,
                permissionValid = true
            )
        }

        if (!scan.permissionValid) {
            val msg = scan.errorMessage ?: "Folder permission expired. Select the folder again."
            updateSettings {
                it.copy(
                    wallpaperAutoRotateEnabled = false,
                    wallpaperRotationError = msg
                )
            }
            return WallpaperRotationOutcome(
                success = false,
                permissionValid = false,
                errorMessage = msg
            )
        }

        if (!scan.scanSucceeded) {
            val msg = scan.errorMessage ?: "Failed to read wallpaper folder"
            updateSettings { it.copy(wallpaperRotationError = msg) }
            return WallpaperRotationOutcome(
                success = false,
                refreshedUris = snapshot.wallpaperFolderImageUris,
                folderName = scan.folderName ?: snapshot.wallpaperFolderName,
                errorMessage = msg
            )
        }

        val candidateUris = scan.imageUris
        if (candidateUris.isEmpty()) {
            val msg = scan.errorMessage ?: "Selected folder has no supported readable images"
            updateSettings {
                it.copy(
                    wallpaperFolderName = scan.folderName ?: it.wallpaperFolderName,
                    wallpaperFolderImageUris = emptyList(),
                    wallpaperAutoRotateEnabled = false,
                    lastRotatedWallpaperUri = null,
                    lastRotatedWallpaperIndex = -1,
                    wallpaperRotationError = msg
                )
            }
            return WallpaperRotationOutcome(
                success = false,
                refreshedUris = emptyList(),
                folderName = scan.folderName ?: snapshot.wallpaperFolderName,
                errorMessage = msg
            )
        }

        val nextPair = WallpaperRotationPlanner.pickNextRandomWallpaper(
            uris = candidateUris,
            previousUri = snapshot.lastRotatedWallpaperUri ?: snapshot.customWallpaperUri,
            previousIndex = snapshot.lastRotatedWallpaperIndex
        ) ?: return WallpaperRotationOutcome(
            success = false,
            refreshedUris = candidateUris,
            errorMessage = "No wallpaper could be selected"
        )

        var chosenIndex = nextPair.first
        var chosenUri = nextPair.second

        // Update DataStore immediately so UI and previews swap without waiting for WallpaperManager IPC.
        updateSettings {
            it.copy(
                customWallpaperUri = chosenUri,
                wallpaperFolderName = scan.folderName ?: it.wallpaperFolderName,
                wallpaperFolderImageUris = candidateUris,
                lastRotatedWallpaperUri = chosenUri,
                lastRotatedWallpaperIndex = chosenIndex,
                wallpaperRotationError = null
            )
        }

        val fixelSnap = workspaceFlow.first().fixelSettings
        val chosenSig = WallpaperFolderManager.buildWallpaperSyncSignature(
            presetId = snapshot.selectedWallpaperId,
            customUri = chosenUri,
            darkenEnabled = fixelSnap.wallpaperDarkenEnabled,
            darkTransparency = fixelSnap.wallpaperDarkTransparency
        )
        var applyResult = WallpaperFolderManager.applyHomeWallpaper(
            context = context,
            uriString = chosenUri,
            darkenEnabled = fixelSnap.wallpaperDarkenEnabled,
            darkTransparency = fixelSnap.wallpaperDarkTransparency,
            signature = chosenSig
        )

        // If the chosen file vanished or became unreadable mid-flight, prune it and try remaining candidates
        val validUris = candidateUris.toMutableList()
        if (applyResult.isFailure) {
            validUris.remove(chosenUri)
            val remaining = candidateUris.filterIndexed { idx, _ -> idx != chosenIndex }
            for (fallbackUri in remaining) {
                val fallbackSig = WallpaperFolderManager.buildWallpaperSyncSignature(
                    presetId = snapshot.selectedWallpaperId,
                    customUri = fallbackUri,
                    darkenEnabled = fixelSnap.wallpaperDarkenEnabled,
                    darkTransparency = fixelSnap.wallpaperDarkTransparency
                )
                val attempt = WallpaperFolderManager.applyHomeWallpaper(
                    context = context,
                    uriString = fallbackUri,
                    darkenEnabled = fixelSnap.wallpaperDarkenEnabled,
                    darkTransparency = fixelSnap.wallpaperDarkTransparency,
                    signature = fallbackSig
                )
                if (attempt.isSuccess) {
                    chosenUri = fallbackUri
                    chosenIndex = validUris.indexOf(fallbackUri)
                    applyResult = attempt
                    updateSettings {
                        it.copy(
                            customWallpaperUri = chosenUri,
                            wallpaperFolderImageUris = validUris,
                            lastRotatedWallpaperUri = chosenUri,
                            lastRotatedWallpaperIndex = chosenIndex,
                            wallpaperRotationError = null
                        )
                    }
                    break
                } else {
                    validUris.remove(fallbackUri)
                }
            }
        }

        if (applyResult.isFailure) {
            val errMsg = if (validUris.isEmpty()) {
                "Selected folder has no supported readable images"
            } else {
                applyResult.exceptionOrNull()?.localizedMessage
                    ?: "Could not set Home wallpaper from selected folder"
            }
            updateSettings {
                it.copy(
                    wallpaperFolderName = scan.folderName ?: it.wallpaperFolderName,
                    wallpaperFolderImageUris = validUris,
                    wallpaperAutoRotateEnabled = it.wallpaperAutoRotateEnabled && validUris.isNotEmpty(),
                    lastRotatedWallpaperUri = if (validUris.isEmpty()) null else it.lastRotatedWallpaperUri,
                    lastRotatedWallpaperIndex = if (validUris.isEmpty()) -1 else it.lastRotatedWallpaperIndex,
                    wallpaperRotationError = errMsg
                )
            }
            return WallpaperRotationOutcome(
                success = false,
                refreshedUris = validUris,
                folderName = scan.folderName ?: snapshot.wallpaperFolderName,
                errorMessage = errMsg
            )
        }

        return WallpaperRotationOutcome(
            success = true,
            appliedUri = chosenUri,
            appliedIndex = chosenIndex,
            refreshedUris = validUris,
            folderName = scan.folderName ?: snapshot.wallpaperFolderName,
            permissionValid = true
        )
    }

    suspend fun initializeDefaultLayoutIfNeeded(installedApps: List<AppInfo>) {
        if (installedApps.isEmpty()) return
        val androidUsageMetrics = AppUsageCategorizer.queryAndroidUsageMetrics(context)
        context.launcherDataStore.edit { prefs ->
            if (prefs[KEY_MIGRATED_SWIPE_DOWN_NOTIFS] != true) {
                prefs[KEY_SWIPE_DOWN_ACTION] = SwipeDownAction.NOTIFICATIONS.name
                prefs[KEY_MIGRATED_SWIPE_DOWN_NOTIFS] = true
            }
            if (prefs[KEY_INITIALIZED] == true) return@edit

            val usedInDock = mutableSetOf<String>()
            val launchCounts = decodeLaunchCounts(prefs[KEY_LAUNCH_COUNTS_JSON])

            fun findMatchingApp(
                exclude: Set<String>,
                hints: List<String>
            ): AppInfo? {
                for (hint in hints) {
                    val match = installedApps.firstOrNull { app ->
                        app.componentKey !in exclude &&
                            (app.packageName.contains(hint, ignoreCase = true) ||
                                app.label.contains(hint, ignoreCase = true))
                    }
                    if (match != null) return match
                }
                return null
            }

            // Two-pass dock matching in exact left-to-right order:
            // [Gallery, Camera, YouTube, Chrome, Messages, Phone]
            val dockHintSpecs = listOf(
                listOf("gallery", "photos", "album", "quickpic"),
                listOf("camera", "opencamera"),
                listOf("youtube", "newpipe", "video"),
                listOf("chrome", "browser", "webview", "internet"),
                listOf("messaging", "messages", "mms", "sms"),
                listOf("dialer", "phone", "telecom")
            )
            val matchedDock = Array<AppInfo?>(dockHintSpecs.size) { null }
            dockHintSpecs.forEachIndexed { idx, hints ->
                val hit = findMatchingApp(usedInDock, hints)
                if (hit != null) {
                    matchedDock[idx] = hit
                    usedInDock.add(hit.componentKey)
                }
            }
            for (idx in matchedDock.indices) {
                if (matchedDock[idx] == null) {
                    val fallback = installedApps.firstOrNull { it.componentKey !in usedInDock }
                    if (fallback != null) {
                        matchedDock[idx] = fallback
                        usedInDock.add(fallback.componentKey)
                    }
                }
            }
            val dockApps = matchedDock.filterNotNull()
            prefs[KEY_DOCK_JSON] = encodeStringList(dockApps.map { it.componentKey })

            val cols = (prefs[KEY_GRID_COLS] ?: GridSize.parse(prefs[KEY_GRID_SIZE])?.columns ?: 6)
                .coerceIn(GridSize.MIN_COLS, GridSize.MAX_COLS)
            val homeItems = mutableListOf<HomeItem>()

            // Top full-width quiet-minimalist digital clock widget on Page 1
            homeItems.add(
                HomeWidgetItem(
                    id = UUID.randomUUID().toString(),
                    widgetType = WidgetType.DIGITAL_CLOCK,
                    page = 0,
                    cellIndex = 0,
                    spanCols = cols.coerceAtLeast(4),
                    spanRows = 2
                )
            )

            // Row below clock (row 2): 4 folders sorted by category with most-used apps from Android data
            val row2Start = 2 * cols
            val starterFolders = AppUsageCategorizer.buildStarterCategoryFolders(
                context = context,
                installedApps = installedApps,
                launchCounts = launchCounts,
                androidUsageByPackage = androidUsageMetrics,
                startCellIndex = row2Start,
                page = 0
            )
            homeItems.addAll(starterFolders)

            prefs[KEY_SHOW_AT_A_GLANCE] = false
            prefs[KEY_HOME_ITEMS_JSON] = encodeHomeItems(homeItems)
            prefs[KEY_INITIALIZED] = true
        }
    }

    suspend fun updateFixelSettings(transform: (FixelSettingsState) -> FixelSettingsState) {
        context.launcherDataStore.edit { prefs ->
            val legacy = readSettingsFromPrefs(prefs)
            val currentFixel = FixelSettingsPrefsCodec.readFixelSettings(prefs, legacy)
            val updatedFixel = transform(currentFixel)
            val updatedLegacy = FixelSettingsPrefsCodec.syncToLegacy(updatedFixel, legacy)
            writeLegacySettings(prefs, updatedLegacy)
            FixelSettingsPrefsCodec.writeFixelSettings(prefs, updatedFixel)
        }
    }

    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        context.launcherDataStore.edit { prefs ->
            val current = readSettingsFromPrefs(prefs)
            val updated = transform(current)
            writeLegacySettings(prefs, updated)
            val currentFixel = FixelSettingsPrefsCodec.readFixelSettings(prefs, current)
            FixelSettingsPrefsCodec.writeFixelSettings(
                prefs,
                currentFixel.copy(
                    gridColumns = updated.gridSize.columns,
                    gridRows = updated.gridSize.rows,
                    homeIconSizeDp = if (kotlin.math.abs(updated.iconScale - current.iconScale) > 0.001f) {
                        (updated.iconScale * 56f).coerceIn(36f, 72f)
                    } else {
                        currentFixel.homeIconSizeDp
                    },
                    showHomeLabels = updated.showHomeLabels,
                    dockEnabled = updated.showDock,
                    searchBarPosition = if (updated.showDockSearchBar) {
                        if (currentFixel.searchBarPosition == com.example.model.SearchBarPosition.HIDDEN) {
                            com.example.model.SearchBarPosition.BOTTOM_DOCK
                        } else {
                            currentFixel.searchBarPosition
                        }
                    } else {
                        com.example.model.SearchBarPosition.HIDDEN
                    },
                    lockHomeScreen = updated.lockHomeLayout,
                    activeIconPackId = FixelSettingsPrefsCodec.normalizePackId(updated.selectedIconPackId),
                    iconShape = updated.iconShape.toFixelShape(),
                    monochromeThemedIcons = updated.themedIconsEnabled,
                    drawerColumns = if (updated.drawerColumns <= 0) 6 else updated.drawerColumns,
                    showDrawerLabels = updated.showDrawerLabels,
                    appSuggestionsEnabled = updated.showSuggestions,
                    hiddenPackages = updated.hiddenApps,
                    discoverEnabled = updated.showGoogleFeed,
                    lensShortcutEnabled = updated.showBottomLensShortcut,
                    textScale = if (kotlin.math.abs(updated.labelTextScale - current.labelTextScale) > 0.001f) {
                        updated.labelTextScale.coerceIn(0.85f, 2.00f)
                    } else {
                        currentFixel.textScale
                    }
                )
            )
        }
    }

    private fun writeLegacySettings(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        updated: LauncherSettings
    ) {
        prefs[KEY_GRID_SIZE] = "${updated.gridSize.columns}x${updated.gridSize.rows}"
        prefs[KEY_GRID_COLS] = updated.gridSize.columns
        prefs[KEY_GRID_ROWS] = updated.gridSize.rows
        prefs[KEY_DRAWER_COLUMNS] = updated.drawerColumns
        prefs[KEY_ICON_SCALE] = updated.iconScale
        prefs[KEY_ICON_PACK_ID] = updated.selectedIconPackId
        prefs[KEY_ICON_SHAPE] = updated.iconShape.name
        prefs[KEY_THEMED_ICONS_ENABLED] = updated.themedIconsEnabled
        prefs[KEY_THEMED_ICONS_IN_DRAWER] = updated.themedIconsInDrawer
        prefs[KEY_ADAPTIVE_COLOR_STYLE] = updated.adaptiveColorStyle.name
        prefs[KEY_LABEL_TEXT_SCALE] = updated.labelTextScale
        prefs[KEY_TWO_LINE_LABELS] = updated.twoLineLabels
        prefs[KEY_SHOW_DOCK] = updated.showDock
        prefs[KEY_SHOW_DOCK_SEARCH] = updated.showDockSearchBar
        prefs[KEY_SHOW_SUGGESTIONS] = updated.showSuggestions
        prefs[KEY_SHOW_AT_A_GLANCE] = updated.showAtAGlance
        prefs[KEY_SHOW_GOOGLE_FEED] = updated.showGoogleFeed
        prefs[KEY_SHOW_HOME_LABELS] = updated.showHomeLabels
        prefs[KEY_SHOW_DRAWER_LABELS] = updated.showDrawerLabels
        prefs[KEY_LOCK_HOME_LAYOUT] = updated.lockHomeLayout
        prefs[KEY_SWIPE_DOWN_ACTION] = updated.swipeDownAction.name
        prefs[KEY_MIGRATED_SWIPE_DOWN_NOTIFS] = true
        prefs[KEY_TWO_FINGER_SWIPE_ACTION] = updated.twoFingerSwipeAction.name
        prefs[KEY_SHOW_BOTTOM_LENS_SHORTCUT] = updated.showBottomLensShortcut
        prefs[KEY_WALLPAPER_ID] = updated.selectedWallpaperId
        if (updated.customWallpaperUri != null) {
            prefs[KEY_CUSTOM_WALLPAPER_URI] = updated.customWallpaperUri
        } else {
            prefs.remove(KEY_CUSTOM_WALLPAPER_URI)
        }
        if (updated.wallpaperFolderTreeUri != null) {
            prefs[KEY_WALLPAPER_FOLDER_TREE_URI] = updated.wallpaperFolderTreeUri
        } else {
            prefs.remove(KEY_WALLPAPER_FOLDER_TREE_URI)
        }
        if (updated.wallpaperFolderName != null) {
            prefs[KEY_WALLPAPER_FOLDER_NAME] = updated.wallpaperFolderName
        } else {
            prefs.remove(KEY_WALLPAPER_FOLDER_NAME)
        }
        prefs[KEY_WALLPAPER_FOLDER_URIS_JSON] = encodeStringList(updated.wallpaperFolderImageUris)
        prefs[KEY_WALLPAPER_AUTO_ROTATE] = updated.wallpaperAutoRotateEnabled
        prefs[KEY_WALLPAPER_INTERVAL_HOURS] = WallpaperRotationPlanner.normalizeIntervalHours(
            updated.wallpaperRotationIntervalHours
        )
        if (updated.lastRotatedWallpaperUri != null) {
            prefs[KEY_LAST_ROTATED_WALLPAPER_URI] = updated.lastRotatedWallpaperUri
        } else {
            prefs.remove(KEY_LAST_ROTATED_WALLPAPER_URI)
        }
        prefs[KEY_LAST_ROTATED_WALLPAPER_INDEX] = updated.lastRotatedWallpaperIndex
        if (updated.wallpaperRotationError != null) {
            prefs[KEY_WALLPAPER_ROTATION_ERROR] = updated.wallpaperRotationError
        } else {
            prefs.remove(KEY_WALLPAPER_ROTATION_ERROR)
        }
        prefs[KEY_QUICK_NOTE] = updated.quickNoteText
        prefs[KEY_HIDDEN_APPS] = updated.hiddenApps
        if (updated.connectedGoogleEmail != null) {
            prefs[KEY_GOOGLE_EMAIL] = updated.connectedGoogleEmail
        } else {
            prefs.remove(KEY_GOOGLE_EMAIL)
        }
        if (updated.connectedGoogleName != null) {
            prefs[KEY_GOOGLE_NAME] = updated.connectedGoogleName
        } else {
            prefs.remove(KEY_GOOGLE_NAME)
        }
        if (updated.connectedGooglePhotoUrl != null) {
            prefs[KEY_GOOGLE_PHOTO_URL] = updated.connectedGooglePhotoUrl
        } else {
            prefs.remove(KEY_GOOGLE_PHOTO_URL)
        }
        prefs[KEY_FEED_TOPICS] = updated.feedTopics.map { it.name }.toSet()
        prefs[KEY_CUSTOM_FEED_TOPICS] = encodeStringList(updated.customFeedTopics)
        prefs[KEY_SELECTED_CUSTOM_FEED_TOPICS] = updated.selectedCustomFeedTopics
        prefs[KEY_SAVED_ARTICLES] = updated.savedArticleLinks
        prefs[KEY_CLOCK_SHOW_WEATHER] = updated.clockShowWeather
        prefs[KEY_CLOCK_SHOW_DATE] = updated.clockShowDate
        prefs[KEY_CLOCK_SHOW_SECONDS] = updated.clockShowSeconds
        prefs[KEY_CALENDAR_EVENTS_JSON] = encodeCalendarEvents(updated.calendarEvents)
        prefs[KEY_GOOGLE_CALENDAR_SYNC_ENABLED] = updated.googleCalendarSyncEnabled
    }

    suspend fun saveHomeItems(items: List<HomeItem>) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_HOME_ITEMS_JSON] = encodeHomeItems(items)
        }
    }

    suspend fun saveDockItems(componentKeys: List<String>) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DOCK_JSON] = encodeStringList(componentKeys)
        }
    }

    suspend fun saveDockAndHomeItems(componentKeys: List<String>, items: List<HomeItem>) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_DOCK_JSON] = encodeStringList(componentKeys)
            prefs[KEY_HOME_ITEMS_JSON] = encodeHomeItems(items)
        }
    }

    suspend fun recordAppLaunch(componentKey: String) {
        context.launcherDataStore.edit { prefs ->
            val current = decodeLaunchCounts(prefs[KEY_LAUNCH_COUNTS_JSON]).toMutableMap()
            current[componentKey] = (current[componentKey] ?: 0) + 1
            prefs[KEY_LAUNCH_COUNTS_JSON] = encodeLaunchCounts(current)
        }
    }

    suspend fun resetLayout(installedApps: List<AppInfo>) {
        context.launcherDataStore.edit { prefs ->
            prefs[KEY_INITIALIZED] = false
            prefs[KEY_SHOW_AT_A_GLANCE] = false
            prefs.remove(KEY_HOME_ITEMS_JSON)
            prefs.remove(KEY_DOCK_JSON)
        }
        initializeDefaultLayoutIfNeeded(installedApps)
    }

    fun exportLawnchairSettingsJson(
        settings: LauncherSettings,
        dockKeys: List<String>
    ): String {
        val prefsObj = JSONObject().apply {
            put("pref_workspace_columns", settings.gridSize.columns)
            put("pref_workspace_rows", settings.gridSize.rows)
            put("pref_drawer_columns", if (settings.drawerColumns <= 0) 6 else settings.drawerColumns)
            put("pref_icon_size_scale", settings.iconScale.toDouble())
            put("pref_icon_pack_id", settings.selectedIconPackId)
            put("pref_icon_shape", settings.iconShape.name.lowercase())
            put("pref_themed_icons", settings.themedIconsEnabled)
            put("pref_themed_icons_drawer", settings.themedIconsInDrawer)
            put("pref_adaptive_color_style", settings.adaptiveColorStyle.name.lowercase())
            put("pref_label_scale", settings.labelTextScale.toDouble())
            put("pref_two_line_labels", settings.twoLineLabels)
            put("pref_dock_enabled", settings.showDock)
            put("pref_show_search_bar", settings.showDockSearchBar)
            put("pref_enable_feed", settings.showGoogleFeed)
            put("pref_smartspace", settings.showAtAGlance)
            put("pref_drawer_suggestions", settings.showSuggestions)
            put("pref_show_desktop_labels", settings.showHomeLabels)
            put("pref_show_drawer_labels", settings.showDrawerLabels)
            put("pref_lock_desktop", settings.lockHomeLayout)
            put("pref_swipe_down_action", settings.swipeDownAction.lawnchairKey)
            put("pref_two_finger_swipe_action", settings.twoFingerSwipeAction.name.lowercase())
            put("pref_hidden_apps", JSONArray(settings.hiddenApps.toList()))
            put("pref_dock_apps", JSONArray(dockKeys))
            put("pref_google_feed_topics", JSONArray(settings.feedTopics.map { it.name }))
        }
        return JSONObject().apply {
            put("launcher", "Lawnchair")
            put("schemaVersion", 2)
            put("sourceAccount", settings.connectedGoogleEmail ?: "device_local")
            put("preferences", prefsObj)
        }.toString(2)
    }

    private fun encodeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    private fun encodeLaunchCounts(map: Map<String, Int>): String {
        val root = JSONObject()
        map.forEach { (k, v) -> root.put(k, v) }
        return root.toString()
    }

    private fun decodeLaunchCounts(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val map = mutableMapOf<String, Int>()
            root.keys().forEach { k -> map[k] = root.optInt(k, 0) }
            map
        }.getOrDefault(emptyMap())
    }

    private fun encodeHomeItems(items: List<HomeItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("page", item.page)
                put("cellIndex", item.cellIndex)
                when (item) {
                    is HomeAppItem -> {
                        put("type", "app")
                        put("componentKey", item.componentKey)
                    }
                    is HomeFolderItem -> {
                        put("type", "folder")
                        put("title", item.title)
                        put("apps", JSONArray(item.appComponentKeys))
                    }
                    is HomeWidgetItem -> {
                        put("type", "widget")
                        put("widgetType", item.widgetType.name)
                        put("spanCols", item.spanCols)
                        put("spanRows", item.spanRows)
                    }
                    is HomeExternalWidgetItem -> {
                        put("type", "external_widget")
                        put("appWidgetId", item.appWidgetId)
                        put("providerPackage", item.providerPackage)
                        put("providerClass", item.providerClass)
                        put("label", item.label)
                        put("spanCols", item.spanCols)
                        put("spanRows", item.spanRows)
                    }
                }
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeHomeItems(raw: String?): List<HomeItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<HomeItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.getString("id")
                val page = obj.getInt("page")
                val cellIndex = obj.getInt("cellIndex")
                when (obj.optString("type")) {
                    "app" -> list.add(
                        HomeAppItem(
                            id = id,
                            componentKey = obj.getString("componentKey"),
                            page = page,
                            cellIndex = cellIndex
                        )
                    )
                    "folder" -> {
                        val appsArr = obj.getJSONArray("apps")
                        val keys = List(appsArr.length()) { appsArr.getString(it) }
                        list.add(
                            HomeFolderItem(
                                id = id,
                                title = obj.optString("title", "Folder"),
                                appComponentKeys = keys,
                                page = page,
                                cellIndex = cellIndex
                            )
                        )
                    }
                    "widget" -> {
                        val wtName = obj.getString("widgetType")
                        val wt = when (wtName) {
                            "QUICK_CONTROLS" -> WidgetType.WEATHER
                            "QUICK_NOTE" -> WidgetType.CALENDAR
                            "ANALOG_CLOCK", "DIGITAL_CLOCK_BATTERY" -> WidgetType.DIGITAL_CLOCK
                            else -> WidgetType.entries.find { it.name == wtName } ?: WidgetType.DIGITAL_CLOCK
                        }
                        list.add(
                            HomeWidgetItem(
                                id = id,
                                widgetType = wt,
                                page = page,
                                cellIndex = cellIndex,
                                spanCols = obj.optInt("spanCols", wt.defaultSpanCols),
                                spanRows = obj.optInt("spanRows", wt.defaultSpanRows)
                            )
                        )
                    }
                    "external_widget" -> {
                        val appWidgetId = obj.optInt("appWidgetId", -1)
                        val pkg = obj.optString("providerPackage", "")
                        val cls = obj.optString("providerClass", "")
                        if (appWidgetId >= 0 && pkg.isNotBlank() && cls.isNotBlank()) {
                            list.add(
                                HomeExternalWidgetItem(
                                    id = id,
                                    appWidgetId = appWidgetId,
                                    providerPackage = pkg,
                                    providerClass = cls,
                                    label = obj.optString("label", "Widget"),
                                    page = page,
                                    cellIndex = cellIndex,
                                    spanCols = obj.optInt("spanCols", 2).coerceAtLeast(1),
                                    spanRows = obj.optInt("spanRows", 2).coerceAtLeast(1)
                                )
                            )
                        }
                    }
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun encodeCalendarEvents(events: List<CalendarEventItem>): String {
        val arr = JSONArray()
        events.forEach { ev ->
            arr.put(
                JSONObject().apply {
                    put("id", ev.id)
                    put("dateIso", ev.dateIso)
                    put("timeLabel", ev.timeLabel)
                    put("title", ev.title)
                    put("accentIsGreen", ev.accentIsGreen)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeCalendarEvents(raw: String?): List<CalendarEventItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<CalendarEventItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    CalendarEventItem(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        dateIso = obj.getString("dateIso"),
                        timeLabel = obj.optString("timeLabel", ""),
                        title = obj.getString("title"),
                        accentIsGreen = obj.optBoolean("accentIsGreen", false)
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }
}
