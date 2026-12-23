package com.example.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.model.AppLaunchAnimation
import com.example.model.BackupFrequency
import com.example.model.BuiltInWidgetStyleConfig
import com.example.model.ClockTextAccentColor
import com.example.model.DoubleTapScreenOffMode
import com.example.model.DrawerLayout
import com.example.model.DrawerSort
import com.example.model.FixelSettingsState
import com.example.model.FolderBackgroundMode
import com.example.model.FolderShape
import com.example.model.GridSize
import com.example.model.HomeAppItem
import com.example.model.HomeFolderItem
import com.example.model.HomeItem
import com.example.model.HomePageTransition
import com.example.model.IconShape
import com.example.model.LauncherSettings
import com.example.model.SearchBarPosition
import com.example.model.SearchProvider
import com.example.model.SwipeDownAction
import com.example.model.TemperatureUnit
import com.example.model.ThemeMode
import com.example.model.TwoFingerSwipeAction
import com.example.model.WidgetAccentColor
import com.example.model.WidgetType
import com.example.model.normalizeAnimationSpeed
import com.example.model.toFixelShape
import com.example.model.toLegacyShapeOption
import com.example.ui.components.defaultCornerRadiusForFolderShape
import org.json.JSONArray
import org.json.JSONObject

object FixelSettingsPrefsCodec {

    private val KEY_HOME_ICON_SIZE_DP = floatPreferencesKey("fixel_home_icon_size_dp")
    private val KEY_DOCK_ICON_COUNT = intPreferencesKey("fixel_dock_icon_count")
    private val KEY_DOCK_ICON_SIZE_DP = floatPreferencesKey("fixel_dock_icon_size_dp")
    private val KEY_SHOW_DOCK_LABELS = booleanPreferencesKey("fixel_show_dock_labels")
    private val KEY_DOCK_SPACING_DP = floatPreferencesKey("fixel_dock_spacing_dp")
    private val KEY_DOCK_H_PADDING_DP = floatPreferencesKey("fixel_dock_horizontal_padding_dp")
    private val KEY_DOCK_V_PADDING_DP = floatPreferencesKey("fixel_dock_vertical_padding_dp")
    private val KEY_SEARCH_BAR_POSITION = stringPreferencesKey("fixel_search_bar_position")
    private val KEY_H_PADDING_DP = floatPreferencesKey("fixel_horizontal_padding_dp")
    private val KEY_V_PADDING_DP = floatPreferencesKey("fixel_vertical_padding_dp")
    private val KEY_INFINITE_SCROLLING = booleanPreferencesKey("fixel_infinite_scrolling")

    private val KEY_THEME_MODE = stringPreferencesKey("fixel_theme_mode")
    private val KEY_ACCENT_HEX = longPreferencesKey("fixel_accent_hex")
    private val KEY_DYNAMIC_COLORS = booleanPreferencesKey("fixel_dynamic_colors")
    private val KEY_ADAPTIVE_ICONS = booleanPreferencesKey("fixel_adaptive_icons")
    private val KEY_PER_APP_OVERRIDES = stringPreferencesKey("fixel_per_app_overrides_json")
    private val KEY_FONT_FAMILY = stringPreferencesKey("fixel_font_family")
    private val KEY_TEXT_SCALE = floatPreferencesKey("fixel_text_scale")
    private val KEY_ANIMATION_SCALE = floatPreferencesKey("fixel_animation_scale")
    private val KEY_HOME_PAGE_TRANSITION = stringPreferencesKey("fixel_home_page_transition")
    private val KEY_APP_LAUNCH_ANIMATION = stringPreferencesKey("fixel_app_launch_animation")
    private val KEY_WALLPAPER_ZOOM_ENABLED = booleanPreferencesKey("fixel_wallpaper_zoom_enabled")
    private val KEY_WALLPAPER_DARKEN_ENABLED = booleanPreferencesKey("fixel_wallpaper_darken_enabled")
    private val KEY_WALLPAPER_DARK_TRANSPARENCY = floatPreferencesKey("fixel_wallpaper_dark_transparency")
    private val KEY_CARD_TRANSPARENCY = floatPreferencesKey("fixel_card_transparency")

    private val KEY_DRAWER_LAYOUT = stringPreferencesKey("fixel_drawer_layout")
    private val KEY_DRAWER_ROWS = intPreferencesKey("fixel_drawer_rows")
    private val KEY_DRAWER_ICON_SIZE_DP = floatPreferencesKey("fixel_drawer_icon_size_dp")
    private val KEY_DRAWER_TRANSPARENCY = floatPreferencesKey("fixel_drawer_transparency")
    private val KEY_DRAWER_SEARCH_ENABLED = booleanPreferencesKey("fixel_drawer_search_enabled")
    private val KEY_DRAWER_CATEGORIES_ENABLED = booleanPreferencesKey("fixel_drawer_categories_enabled")
    private val KEY_FAST_SCROLL_INDEX = booleanPreferencesKey("fixel_fast_scroll_index")
    private val KEY_DRAWER_SORT = stringPreferencesKey("fixel_drawer_sort")

    private val KEY_SWIPE_UP_ACTION = stringPreferencesKey("fixel_swipe_up_action")
    private val KEY_SWIPE_DOWN_STR = stringPreferencesKey("fixel_swipe_down_action_str")
    private val KEY_DOUBLE_TAP_ACTION = stringPreferencesKey("fixel_double_tap_action")
    private val KEY_DOUBLE_TAP_SCREEN_OFF_MODE = stringPreferencesKey("fixel_double_tap_screen_off_mode")
    private val KEY_TWO_FINGER_STR = stringPreferencesKey("fixel_two_finger_action_str")
    private val KEY_PINCH_IN_ACTION = stringPreferencesKey("fixel_pinch_in_action")
    private val KEY_PINCH_OUT_ACTION = stringPreferencesKey("fixel_pinch_out_action")
    private val KEY_LONG_PRESS_ACTION = stringPreferencesKey("fixel_long_press_action")
    private val KEY_HOME_BUTTON_ACTION = stringPreferencesKey("fixel_home_button_action")
    private val KEY_GESTURE_SENSITIVITY = floatPreferencesKey("fixel_gesture_sensitivity")
    private val KEY_HAPTIC_FEEDBACK = booleanPreferencesKey("fixel_haptic_feedback")
    private val KEY_HYPEROS_GESTURE_NAV_ASSIST = booleanPreferencesKey("fixel_hyperos_gesture_nav_assist")
    private val KEY_SHOW_BOTTOM_NAV_PILL = booleanPreferencesKey("fixel_show_bottom_nav_pill")

    private val KEY_FOLDER_STYLE = stringPreferencesKey("fixel_folder_style")
    private val KEY_FOLDER_BG_MODE = stringPreferencesKey("fixel_folder_bg_mode")
    private val KEY_FOLDER_SHAPE = stringPreferencesKey("fixel_folder_shape")
    private val KEY_FOLDER_CORNER_RADIUS_DP = floatPreferencesKey("fixel_folder_corner_radius_dp")
    private val KEY_FOLDER_BG_HEX = longPreferencesKey("fixel_folder_bg_hex")
    private val KEY_FOLDER_TRANSPARENCY = floatPreferencesKey("fixel_folder_transparency")
    private val KEY_FOLDER_COLS = intPreferencesKey("fixel_folder_columns")
    private val KEY_FOLDER_ROWS = intPreferencesKey("fixel_folder_rows")
    private val KEY_FOLDER_ICON_SIZE_DP = floatPreferencesKey("fixel_folder_icon_size_dp")
    private val KEY_SHOW_FOLDER_LABELS = booleanPreferencesKey("fixel_show_folder_labels")
    private val KEY_FOLDER_PREVIEW_COUNT = intPreferencesKey("fixel_folder_preview_count")
    private val KEY_FOLDER_FULL_SCREEN = booleanPreferencesKey("fixel_folder_full_screen")
    private val KEY_FOLDER_OPEN_ANIM = stringPreferencesKey("fixel_folder_open_anim")
    private val KEY_FOLDER_CUSTOM_TITLE = stringPreferencesKey("fixel_folder_custom_title")

    private val KEY_WIDGET_RESIZE_ENABLED = booleanPreferencesKey("fixel_widget_resize_enabled")
    private val KEY_WIDGET_H_MARGIN_DP = floatPreferencesKey("fixel_widget_h_margin_dp")
    private val KEY_WIDGET_V_MARGIN_DP = floatPreferencesKey("fixel_widget_v_margin_dp")
    private val KEY_WIDGET_CORNER_RADIUS_DP = floatPreferencesKey("fixel_widget_corner_radius_dp")
    private val KEY_WIDGET_BG_OPACITY = floatPreferencesKey("fixel_widget_bg_opacity")
    private val KEY_WIDGET_ACCENT_COLOR = stringPreferencesKey("fixel_widget_accent_color")
    private val KEY_WIDGET_STYLES_JSON = stringPreferencesKey("fixel_widget_styles_json")
    private val KEY_CALENDAR_DATES_ONLY = booleanPreferencesKey("fixel_calendar_dates_only")
    private val KEY_CLOCK_PRESET = stringPreferencesKey("fixel_clock_preset")
    private val KEY_CLOCK_FONT_FAMILY = stringPreferencesKey("fixel_clock_font_family")
    private val KEY_CLOCK_SIZE_SCALE = floatPreferencesKey("fixel_clock_size_scale")
    private val KEY_CLOCK_SUBHEADER_SIZE_SCALE = floatPreferencesKey("fixel_clock_subheader_size_scale")
    private val KEY_CLOCK_HEADER_COLOR = stringPreferencesKey("fixel_clock_header_color")
    private val KEY_CLOCK_SUBHEADER_COLOR = stringPreferencesKey("fixel_clock_subheader_color")
    private val KEY_CLOCK_USE_24H = booleanPreferencesKey("fixel_clock_use_24h")
    private val KEY_CLOCK_SHOW_CLOCK = booleanPreferencesKey("fixel_clock_show_clock")
    private val KEY_CLOCK_SHOW_STATUS_DOT = booleanPreferencesKey("fixel_clock_show_status_dot")
    private val KEY_CLOCK_SHOW_SLIM_BAR = booleanPreferencesKey("fixel_clock_show_slim_bar")
    private val KEY_CLOCK_SHOW_TIMER = booleanPreferencesKey("fixel_clock_show_timer")
    private val KEY_CLOCK_TIMER_DURATION_SEC = intPreferencesKey("fixel_clock_timer_duration_sec")
    private val KEY_CLOCK_TIMER_END_EPOCH_MS = longPreferencesKey("fixel_clock_timer_end_epoch_ms")
    private val KEY_CLOCK_TIMER_PAUSED_SEC = intPreferencesKey("fixel_clock_timer_paused_sec")
    private val KEY_ALLOW_WIDGET_OVERLAP = booleanPreferencesKey("fixel_allow_widget_overlap")
    private val KEY_SNAP_TO_GRID = booleanPreferencesKey("fixel_snap_to_grid")
    private val KEY_TEMPERATURE_UNIT = stringPreferencesKey("fixel_temperature_unit")
    private val KEY_WEATHER_USE_CUSTOM = booleanPreferencesKey("fixel_weather_use_custom")
    private val KEY_WEATHER_CUSTOM_CITY = stringPreferencesKey("fixel_weather_custom_city")
    private val KEY_WEATHER_CUSTOM_LAT = doublePreferencesKey("fixel_weather_custom_lat")
    private val KEY_WEATHER_CUSTOM_LON = doublePreferencesKey("fixel_weather_custom_lon")

    private val KEY_SEARCH_PROVIDER = stringPreferencesKey("fixel_search_provider")
    private val KEY_SEARCH_APPS = booleanPreferencesKey("fixel_search_apps")
    private val KEY_SEARCH_CONTACTS = booleanPreferencesKey("fixel_search_contacts")
    private val KEY_SEARCH_SHORTCUTS = booleanPreferencesKey("fixel_search_shortcuts")
    private val KEY_SEARCH_SUGGESTIONS = booleanPreferencesKey("fixel_search_suggestions")
    private val KEY_SEARCH_HISTORY = booleanPreferencesKey("fixel_search_history")
    private val KEY_VOICE_SEARCH_ENABLED = booleanPreferencesKey("fixel_voice_search_enabled")
    private val KEY_LENS_SHORTCUT_ENABLED = booleanPreferencesKey("fixel_lens_shortcut_enabled")

    private val KEY_LEFT_SWIPE_BEHAVIOR = stringPreferencesKey("fixel_left_swipe_behavior")
    private val KEY_DISCOVER_COMPACT_CARDS = booleanPreferencesKey("fixel_discover_compact_cards")
    private val KEY_AUTO_REFRESH_FEED = booleanPreferencesKey("fixel_auto_refresh_feed")

    private val KEY_BACKUP_FREQUENCY = stringPreferencesKey("fixel_backup_frequency")
    private val KEY_AUTO_BACKUP_ENABLED = booleanPreferencesKey("fixel_auto_backup_enabled")
    private val KEY_INCLUDE_WALLPAPER_BACKUP = booleanPreferencesKey("fixel_include_wallpaper_backup")
    private val KEY_LAST_BACKUP_LABEL = stringPreferencesKey("fixel_last_backup_label")

    fun readFixelSettings(
        prefs: Preferences,
        legacy: LauncherSettings,
        installedPackIds: List<String> = listOf(
            "system_default",
            "fixel_adaptive",
            "lawnicons",
            "delta_minimal",
            "borealis",
            "pix_material"
        )
    ): FixelSettingsState {
        val searchPos = prefs[KEY_SEARCH_BAR_POSITION]?.let { n ->
            SearchBarPosition.entries.find { it.name == n }
        } ?: if (legacy.showDockSearchBar) SearchBarPosition.BOTTOM_DOCK else SearchBarPosition.HIDDEN

        val swipeDownLabel = prefs[KEY_SWIPE_DOWN_STR] ?: when (legacy.swipeDownAction) {
            SwipeDownAction.NOTIFICATIONS -> "Expand Quick Settings"
            SwipeDownAction.SEARCH -> "Open App Search"
            SwipeDownAction.NONE -> "Do Nothing"
        }

        val twoFingerLabel = prefs[KEY_TWO_FINGER_STR] ?: when (legacy.twoFingerSwipeAction) {
            TwoFingerSwipeAction.CIRCLE_TO_SEARCH -> "Circle to Search"
            TwoFingerSwipeAction.GOOGLE_LENS -> "Google Lens"
            TwoFingerSwipeAction.TRANSLATE -> "Translate Screen"
            TwoFingerSwipeAction.NONE -> "Toggle Search"
        }

        val drawerCols = if (legacy.drawerColumns > 0) legacy.drawerColumns else 6

        return FixelSettingsState(
            gridColumns = legacy.gridSize.columns,
            gridRows = legacy.gridSize.rows,
            homeIconSizeDp = (prefs[KEY_HOME_ICON_SIZE_DP] ?: (56f * legacy.iconScale)).coerceIn(36f, 72f),
            showHomeLabels = legacy.showHomeLabels,
            dockEnabled = legacy.showDock,
            dockIconCount = (prefs[KEY_DOCK_ICON_COUNT] ?: 6).coerceIn(3, 7),
            dockIconSizeDp = (prefs[KEY_DOCK_ICON_SIZE_DP] ?: 54f).coerceIn(36f, 68f),
            showDockLabels = prefs[KEY_SHOW_DOCK_LABELS] ?: false,
            dockSpacingDp = (prefs[KEY_DOCK_SPACING_DP] ?: 6f).coerceIn(0f, 24f),
            dockHorizontalPaddingDp = (prefs[KEY_DOCK_H_PADDING_DP] ?: 14f).coerceIn(0f, 36f),
            dockVerticalPaddingDp = (prefs[KEY_DOCK_V_PADDING_DP] ?: 4f).coerceIn(0f, 24f),
            searchBarPosition = searchPos,
            horizontalPaddingDp = (prefs[KEY_H_PADDING_DP] ?: 14f).coerceIn(0f, 36f),
            verticalPaddingDp = (prefs[KEY_V_PADDING_DP] ?: 10f).coerceIn(0f, 32f),
            infiniteScrolling = prefs[KEY_INFINITE_SCROLLING] ?: false,
            lockHomeScreen = legacy.lockHomeLayout,
            editMode = false,

            themeMode = prefs[KEY_THEME_MODE]?.let { n ->
                ThemeMode.entries.find { it.name == n }
            } ?: ThemeMode.SYSTEM,
            accentHex = prefs[KEY_ACCENT_HEX] ?: 0xFF16A34AL,
            dynamicColors = prefs[KEY_DYNAMIC_COLORS] ?: true,
            activeIconPackId = normalizePackId(legacy.selectedIconPackId),
            installedIconPackIds = installedPackIds,
            iconShape = legacy.iconShape.toFixelShape(),
            adaptiveIcons = prefs[KEY_ADAPTIVE_ICONS] ?: true,
            monochromeThemedIcons = legacy.themedIconsEnabled,
            perAppIconPackOverrides = decodeStringMap(prefs[KEY_PER_APP_OVERRIDES]),
            fontFamilyName = prefs[KEY_FONT_FAMILY] ?: "Inter",
            textScale = (prefs[KEY_TEXT_SCALE] ?: legacy.labelTextScale).coerceIn(0.85f, 2.00f),
            animationScale = normalizeAnimationSpeed(prefs[KEY_ANIMATION_SCALE] ?: 1.0f),
            homePageTransition = prefs[KEY_HOME_PAGE_TRANSITION]?.let { n ->
                HomePageTransition.entries.find { it.name == n }
            } ?: HomePageTransition.PIXEL_GLIDE,
            appLaunchAnimation = prefs[KEY_APP_LAUNCH_ANIMATION]?.let { n ->
                AppLaunchAnimation.entries.find { it.name == n }
            } ?: AppLaunchAnimation.ICON_MORPH,
            wallpaperZoomEnabled = prefs[KEY_WALLPAPER_ZOOM_ENABLED] ?: true,
            wallpaperDarkenEnabled = prefs[KEY_WALLPAPER_DARKEN_ENABLED] ?: false,
            wallpaperDarkTransparency = (prefs[KEY_WALLPAPER_DARK_TRANSPARENCY] ?: 0.35f).coerceIn(0f, 0.90f),
            cardTransparency = (prefs[KEY_CARD_TRANSPARENCY] ?: 0.96f).coerceIn(0.6f, 1.0f),

            drawerLayout = prefs[KEY_DRAWER_LAYOUT]?.let { n ->
                DrawerLayout.entries.find { it.name == n }
            } ?: DrawerLayout.VERTICAL,
            drawerColumns = drawerCols.coerceIn(3, 7),
            drawerRows = (prefs[KEY_DRAWER_ROWS] ?: 6).coerceIn(4, 9),
            drawerIconSizeDp = (prefs[KEY_DRAWER_ICON_SIZE_DP] ?: 54f).coerceIn(36f, 72f),
            showDrawerLabels = legacy.showDrawerLabels,
            drawerTransparency = (prefs[KEY_DRAWER_TRANSPARENCY] ?: 0.94f).coerceIn(0.6f, 1.0f),
            drawerSearchEnabled = prefs[KEY_DRAWER_SEARCH_ENABLED] ?: true,
            appSuggestionsEnabled = legacy.showSuggestions,
            drawerCategoriesEnabled = prefs[KEY_DRAWER_CATEGORIES_ENABLED] ?: true,
            fastScrollIndex = prefs[KEY_FAST_SCROLL_INDEX] ?: true,
            hiddenPackages = legacy.hiddenApps,
            drawerSort = prefs[KEY_DRAWER_SORT]?.let { n ->
                DrawerSort.entries.find { it.name == n }
            } ?: DrawerSort.ALPHABETICAL,

            swipeUpAction = prefs[KEY_SWIPE_UP_ACTION] ?: "Open App Drawer",
            swipeDownAction = swipeDownLabel,
            doubleTapAction = (prefs[KEY_DOUBLE_TAP_ACTION] ?: "Toggle Search").let { raw ->
                if (raw.equals("Lock Screen", ignoreCase = true)) "Toggle Search" else raw
            },
            doubleTapScreenOffMode = prefs[KEY_DOUBLE_TAP_SCREEN_OFF_MODE]?.let { raw ->
                DoubleTapScreenOffMode.entries.find { it.name == raw }
            } ?: DoubleTapScreenOffMode.AUTO_SLEEP,
            twoFingerSwipeAction = twoFingerLabel,
            pinchInAction = prefs[KEY_PINCH_IN_ACTION] ?: "Open Overview",
            pinchOutAction = prefs[KEY_PINCH_OUT_ACTION] ?: "Toggle Labels",
            longPressAction = prefs[KEY_LONG_PRESS_ACTION] ?: "Edit Home Screen",
            homeButtonAction = prefs[KEY_HOME_BUTTON_ACTION] ?: "Go to Default Home",
            gestureSensitivity = (prefs[KEY_GESTURE_SENSITIVITY] ?: 0.75f).coerceIn(0.25f, 1.0f),
            hapticFeedback = prefs[KEY_HAPTIC_FEEDBACK] ?: true,
            hyperOsGestureNavAssist = prefs[KEY_HYPEROS_GESTURE_NAV_ASSIST] ?: false,
            showBottomNavigationPill = prefs[KEY_SHOW_BOTTOM_NAV_PILL] ?: false,

            folderStyle = prefs[KEY_FOLDER_STYLE] ?: "Material Card",
            folderBackgroundMode = migrateFolderBackgroundMode(
                rawMode = prefs[KEY_FOLDER_BG_MODE],
                legacyBackgroundHex = prefs[KEY_FOLDER_BG_HEX]
            ),
            folderShape = migrateFolderShape(
                rawShape = prefs[KEY_FOLDER_SHAPE],
                legacyFolderStyle = prefs[KEY_FOLDER_STYLE],
                fallback = FolderShape.CIRCLE
            ),
            folderCornerRadiusDp = (
                prefs[KEY_FOLDER_CORNER_RADIUS_DP] ?: defaultCornerRadiusForFolderShape(
                    migrateFolderShape(
                        rawShape = prefs[KEY_FOLDER_SHAPE],
                        legacyFolderStyle = prefs[KEY_FOLDER_STYLE],
                        fallback = FolderShape.CIRCLE
                    )
                )
            ).coerceIn(0f, 44f),
            folderBackgroundHex = prefs[KEY_FOLDER_BG_HEX] ?: 0xFFEFF5F0L,
            folderTransparency = (prefs[KEY_FOLDER_TRANSPARENCY] ?: 0.92f).coerceIn(0.5f, 1.0f),
            folderColumns = (prefs[KEY_FOLDER_COLS] ?: 4).coerceIn(2, 5),
            folderRows = (prefs[KEY_FOLDER_ROWS] ?: 4).coerceIn(2, 5),
            folderIconSizeDp = (prefs[KEY_FOLDER_ICON_SIZE_DP] ?: 44f).coerceIn(34f, 64f),
            showFolderLabels = prefs[KEY_SHOW_FOLDER_LABELS] ?: true,
            folderPreviewCount = (prefs[KEY_FOLDER_PREVIEW_COUNT] ?: 4).coerceIn(1, 9),
            folderFullScreen = prefs[KEY_FOLDER_FULL_SCREEN] ?: true,
            folderOpenAnimation = prefs[KEY_FOLDER_OPEN_ANIM] ?: "Scale & Fade",
            folderCustomTitle = prefs[KEY_FOLDER_CUSTOM_TITLE] ?: "Essentials",

            widgetResizeEnabled = prefs[KEY_WIDGET_RESIZE_ENABLED] ?: true,
            widgetHorizontalMarginDp = (prefs[KEY_WIDGET_H_MARGIN_DP] ?: 8f).coerceIn(0f, 24f),
            widgetVerticalMarginDp = (prefs[KEY_WIDGET_V_MARGIN_DP] ?: 8f).coerceIn(0f, 24f),
            widgetCornerRadiusDp = (prefs[KEY_WIDGET_CORNER_RADIUS_DP] ?: 24f).coerceIn(0f, 36f),
            widgetBackgroundOpacity = (prefs[KEY_WIDGET_BG_OPACITY] ?: 0.0f).coerceIn(0.0f, 1.0f),
            widgetAccentColor = prefs[KEY_WIDGET_ACCENT_COLOR]?.let { n ->
                WidgetAccentColor.entries.find { it.name == n }
            } ?: WidgetAccentColor.THEME_ICONS,
            widgetStylesByType = decodeWidgetStylesMap(prefs[KEY_WIDGET_STYLES_JSON]),
            calendarDatesOnly = prefs[KEY_CALENDAR_DATES_ONLY] ?: true,
            clockPreset = com.example.ui.components.SemifinalistClockPreset.fromRaw(prefs[KEY_CLOCK_PRESET]).id,
            clockFontFamily = com.example.ui.theme.normalizeClockWidgetFontId(prefs[KEY_CLOCK_FONT_FAMILY]),
            clockSizeScale = (prefs[KEY_CLOCK_SIZE_SCALE] ?: 1.0f).coerceIn(0.70f, 2.00f),
            clockSubheaderSizeScale = (prefs[KEY_CLOCK_SUBHEADER_SIZE_SCALE] ?: 1.0f).coerceIn(0.70f, 2.00f),
            clockHeaderColor = prefs[KEY_CLOCK_HEADER_COLOR]?.let { n ->
                ClockTextAccentColor.entries.find { it.name == n }
            } ?: ClockTextAccentColor.AUTO,
            clockSubheaderColor = prefs[KEY_CLOCK_SUBHEADER_COLOR]?.let { n ->
                ClockTextAccentColor.entries.find { it.name == n }
            } ?: ClockTextAccentColor.AUTO,
            clockUse24Hour = prefs[KEY_CLOCK_USE_24H] ?: false,
            clockShowClock = prefs[KEY_CLOCK_SHOW_CLOCK] ?: true,
            clockShowStatusDot = prefs[KEY_CLOCK_SHOW_STATUS_DOT] ?: true,
            clockShowSlimBar = prefs[KEY_CLOCK_SHOW_SLIM_BAR] ?: true,
            clockShowTimer = prefs[KEY_CLOCK_SHOW_TIMER] ?: true,
            clockTimerDurationSec = (prefs[KEY_CLOCK_TIMER_DURATION_SEC] ?: 300).coerceIn(5, 43_200),
            clockTimerEndEpochMs = prefs[KEY_CLOCK_TIMER_END_EPOCH_MS] ?: 0L,
            clockTimerPausedRemainingSec = prefs[KEY_CLOCK_TIMER_PAUSED_SEC] ?: -1,
            allowWidgetOverlap = prefs[KEY_ALLOW_WIDGET_OVERLAP] ?: false,
            snapToGrid = prefs[KEY_SNAP_TO_GRID] ?: true,
            temperatureUnit = prefs[KEY_TEMPERATURE_UNIT]?.let { n ->
                TemperatureUnit.entries.find { it.name == n }
            } ?: TemperatureUnit.CELSIUS,
            weatherUseCustomLocation = prefs[KEY_WEATHER_USE_CUSTOM] ?: false,
            weatherCustomCityName = prefs[KEY_WEATHER_CUSTOM_CITY] ?: "",
            weatherCustomLatitude = prefs[KEY_WEATHER_CUSTOM_LAT] ?: 0.0,
            weatherCustomLongitude = prefs[KEY_WEATHER_CUSTOM_LON] ?: 0.0,

            searchProvider = prefs[KEY_SEARCH_PROVIDER]?.let { n ->
                SearchProvider.entries.find { it.name == n }
            } ?: SearchProvider.GOOGLE,
            searchApps = prefs[KEY_SEARCH_APPS] ?: true,
            searchContacts = prefs[KEY_SEARCH_CONTACTS] ?: false,
            searchShortcuts = prefs[KEY_SEARCH_SHORTCUTS] ?: true,
            searchSuggestions = prefs[KEY_SEARCH_SUGGESTIONS] ?: true,
            searchHistory = prefs[KEY_SEARCH_HISTORY] ?: true,
            voiceSearchEnabled = prefs[KEY_VOICE_SEARCH_ENABLED] ?: true,
            lensShortcutEnabled = prefs[KEY_LENS_SHORTCUT_ENABLED] ?: legacy.showBottomLensShortcut,

            discoverEnabled = legacy.showGoogleFeed,
            leftSwipeBehavior = prefs[KEY_LEFT_SWIPE_BEHAVIOR] ?: "Smooth Slide",
            discoverCompactCards = prefs[KEY_DISCOVER_COMPACT_CARDS] ?: false,
            autoRefreshFeed = prefs[KEY_AUTO_REFRESH_FEED] ?: true,

            backupFrequency = prefs[KEY_BACKUP_FREQUENCY]?.let { n ->
                BackupFrequency.entries.find { it.name == n }
            } ?: BackupFrequency.MANUAL,
            autoBackupEnabled = prefs[KEY_AUTO_BACKUP_ENABLED] ?: false,
            includeWallpaperInBackup = prefs[KEY_INCLUDE_WALLPAPER_BACKUP] ?: true,
            lastBackupLabel = prefs[KEY_LAST_BACKUP_LABEL] ?: "Never"
        )
    }

    fun writeFixelSettings(prefs: MutablePreferences, state: FixelSettingsState) {
        prefs[KEY_HOME_ICON_SIZE_DP] = state.homeIconSizeDp
        prefs[KEY_DOCK_ICON_COUNT] = state.dockIconCount
        prefs[KEY_DOCK_ICON_SIZE_DP] = state.dockIconSizeDp
        prefs[KEY_SHOW_DOCK_LABELS] = state.showDockLabels
        prefs[KEY_DOCK_SPACING_DP] = state.dockSpacingDp
        prefs[KEY_DOCK_H_PADDING_DP] = state.dockHorizontalPaddingDp
        prefs[KEY_DOCK_V_PADDING_DP] = state.dockVerticalPaddingDp
        prefs[KEY_SEARCH_BAR_POSITION] = state.searchBarPosition.name
        prefs[KEY_H_PADDING_DP] = state.horizontalPaddingDp
        prefs[KEY_V_PADDING_DP] = state.verticalPaddingDp
        prefs[KEY_INFINITE_SCROLLING] = state.infiniteScrolling

        prefs[KEY_THEME_MODE] = state.themeMode.name
        prefs[KEY_ACCENT_HEX] = state.accentHex
        prefs[KEY_DYNAMIC_COLORS] = state.dynamicColors
        prefs[KEY_ADAPTIVE_ICONS] = state.adaptiveIcons
        prefs[KEY_PER_APP_OVERRIDES] = encodeStringMap(state.perAppIconPackOverrides)
        prefs[KEY_FONT_FAMILY] = state.fontFamilyName
        prefs[KEY_TEXT_SCALE] = state.textScale
        prefs[KEY_ANIMATION_SCALE] = normalizeAnimationSpeed(state.animationScale)
        prefs[KEY_HOME_PAGE_TRANSITION] = state.homePageTransition.name
        prefs[KEY_APP_LAUNCH_ANIMATION] = state.appLaunchAnimation.name
        prefs[KEY_WALLPAPER_ZOOM_ENABLED] = state.wallpaperZoomEnabled
        prefs[KEY_WALLPAPER_DARKEN_ENABLED] = state.wallpaperDarkenEnabled
        prefs[KEY_WALLPAPER_DARK_TRANSPARENCY] = state.wallpaperDarkTransparency.coerceIn(0f, 0.90f)
        prefs[KEY_CARD_TRANSPARENCY] = state.cardTransparency

        prefs[KEY_DRAWER_LAYOUT] = state.drawerLayout.name
        prefs[KEY_DRAWER_ROWS] = state.drawerRows
        prefs[KEY_DRAWER_ICON_SIZE_DP] = state.drawerIconSizeDp
        prefs[KEY_DRAWER_TRANSPARENCY] = state.drawerTransparency
        prefs[KEY_DRAWER_SEARCH_ENABLED] = state.drawerSearchEnabled
        prefs[KEY_DRAWER_CATEGORIES_ENABLED] = state.drawerCategoriesEnabled
        prefs[KEY_FAST_SCROLL_INDEX] = state.fastScrollIndex
        prefs[KEY_DRAWER_SORT] = state.drawerSort.name

        prefs[KEY_SWIPE_UP_ACTION] = state.swipeUpAction
        prefs[KEY_SWIPE_DOWN_STR] = state.swipeDownAction
        prefs[KEY_DOUBLE_TAP_ACTION] = state.doubleTapAction
        prefs[KEY_DOUBLE_TAP_SCREEN_OFF_MODE] = state.doubleTapScreenOffMode.name
        prefs[KEY_TWO_FINGER_STR] = state.twoFingerSwipeAction
        prefs[KEY_PINCH_IN_ACTION] = state.pinchInAction
        prefs[KEY_PINCH_OUT_ACTION] = state.pinchOutAction
        prefs[KEY_LONG_PRESS_ACTION] = state.longPressAction
        prefs[KEY_HOME_BUTTON_ACTION] = state.homeButtonAction
        prefs[KEY_GESTURE_SENSITIVITY] = state.gestureSensitivity
        prefs[KEY_HAPTIC_FEEDBACK] = state.hapticFeedback
        prefs[KEY_HYPEROS_GESTURE_NAV_ASSIST] = state.hyperOsGestureNavAssist
        prefs[KEY_SHOW_BOTTOM_NAV_PILL] = state.showBottomNavigationPill

        prefs[KEY_FOLDER_STYLE] = state.folderStyle
        prefs[KEY_FOLDER_BG_MODE] = state.folderBackgroundMode.name
        prefs[KEY_FOLDER_SHAPE] = state.folderShape.name
        prefs[KEY_FOLDER_CORNER_RADIUS_DP] = state.folderCornerRadiusDp
        prefs[KEY_FOLDER_BG_HEX] = state.folderBackgroundHex
        prefs[KEY_FOLDER_TRANSPARENCY] = state.folderTransparency
        prefs[KEY_FOLDER_COLS] = state.folderColumns
        prefs[KEY_FOLDER_ROWS] = state.folderRows
        prefs[KEY_FOLDER_ICON_SIZE_DP] = state.folderIconSizeDp
        prefs[KEY_SHOW_FOLDER_LABELS] = state.showFolderLabels
        prefs[KEY_FOLDER_PREVIEW_COUNT] = state.folderPreviewCount
        prefs[KEY_FOLDER_FULL_SCREEN] = state.folderFullScreen
        prefs[KEY_FOLDER_OPEN_ANIM] = state.folderOpenAnimation
        prefs[KEY_FOLDER_CUSTOM_TITLE] = state.folderCustomTitle

        prefs[KEY_WIDGET_RESIZE_ENABLED] = state.widgetResizeEnabled
        prefs[KEY_WIDGET_H_MARGIN_DP] = state.widgetHorizontalMarginDp
        prefs[KEY_WIDGET_V_MARGIN_DP] = state.widgetVerticalMarginDp
        prefs[KEY_WIDGET_CORNER_RADIUS_DP] = state.widgetCornerRadiusDp
        prefs[KEY_WIDGET_BG_OPACITY] = state.widgetBackgroundOpacity
        prefs[KEY_WIDGET_ACCENT_COLOR] = state.widgetAccentColor.name
        prefs[KEY_WIDGET_STYLES_JSON] = encodeWidgetStylesJson(state.widgetStylesByType).toString()
        prefs[KEY_CALENDAR_DATES_ONLY] = state.calendarDatesOnly
        prefs[KEY_CLOCK_PRESET] = com.example.ui.components.SemifinalistClockPreset.fromRaw(state.clockPreset).id
        prefs[KEY_CLOCK_FONT_FAMILY] = com.example.ui.theme.normalizeClockWidgetFontId(state.clockFontFamily)
        prefs[KEY_CLOCK_SIZE_SCALE] = state.clockSizeScale.coerceIn(0.70f, 2.00f)
        prefs[KEY_CLOCK_SUBHEADER_SIZE_SCALE] = state.clockSubheaderSizeScale.coerceIn(0.70f, 2.00f)
        prefs[KEY_CLOCK_HEADER_COLOR] = state.clockHeaderColor.name
        prefs[KEY_CLOCK_SUBHEADER_COLOR] = state.clockSubheaderColor.name
        prefs[KEY_CLOCK_USE_24H] = state.clockUse24Hour
        prefs[KEY_CLOCK_SHOW_CLOCK] = state.clockShowClock
        prefs[KEY_CLOCK_SHOW_STATUS_DOT] = state.clockShowStatusDot
        prefs[KEY_CLOCK_SHOW_SLIM_BAR] = state.clockShowSlimBar
        prefs[KEY_CLOCK_SHOW_TIMER] = state.clockShowTimer
        prefs[KEY_CLOCK_TIMER_DURATION_SEC] = state.clockTimerDurationSec.coerceIn(5, 43_200)
        prefs[KEY_CLOCK_TIMER_END_EPOCH_MS] = state.clockTimerEndEpochMs
        prefs[KEY_CLOCK_TIMER_PAUSED_SEC] = state.clockTimerPausedRemainingSec
        prefs[KEY_ALLOW_WIDGET_OVERLAP] = state.allowWidgetOverlap
        prefs[KEY_SNAP_TO_GRID] = state.snapToGrid
        prefs[KEY_TEMPERATURE_UNIT] = state.temperatureUnit.name
        prefs[KEY_WEATHER_USE_CUSTOM] = state.weatherUseCustomLocation
        prefs[KEY_WEATHER_CUSTOM_CITY] = state.weatherCustomCityName
        prefs[KEY_WEATHER_CUSTOM_LAT] = state.weatherCustomLatitude
        prefs[KEY_WEATHER_CUSTOM_LON] = state.weatherCustomLongitude

        prefs[KEY_SEARCH_PROVIDER] = state.searchProvider.name
        prefs[KEY_SEARCH_APPS] = state.searchApps
        prefs[KEY_SEARCH_CONTACTS] = state.searchContacts
        prefs[KEY_SEARCH_SHORTCUTS] = state.searchShortcuts
        prefs[KEY_SEARCH_SUGGESTIONS] = state.searchSuggestions
        prefs[KEY_SEARCH_HISTORY] = state.searchHistory
        prefs[KEY_VOICE_SEARCH_ENABLED] = state.voiceSearchEnabled
        prefs[KEY_LENS_SHORTCUT_ENABLED] = state.lensShortcutEnabled

        prefs[KEY_LEFT_SWIPE_BEHAVIOR] = state.leftSwipeBehavior
        prefs[KEY_DISCOVER_COMPACT_CARDS] = state.discoverCompactCards
        prefs[KEY_AUTO_REFRESH_FEED] = state.autoRefreshFeed

        prefs[KEY_BACKUP_FREQUENCY] = state.backupFrequency.name
        prefs[KEY_AUTO_BACKUP_ENABLED] = state.autoBackupEnabled
        prefs[KEY_INCLUDE_WALLPAPER_BACKUP] = state.includeWallpaperInBackup
        prefs[KEY_LAST_BACKUP_LABEL] = state.lastBackupLabel
    }

    fun syncToLegacy(state: FixelSettingsState, current: LauncherSettings): LauncherSettings {
        val mappedSwipeDown = when {
            state.swipeDownAction.contains("Quick", ignoreCase = true) ||
                state.swipeDownAction.contains("Notification", ignoreCase = true) -> SwipeDownAction.NOTIFICATIONS
            state.swipeDownAction.contains("Search", ignoreCase = true) -> SwipeDownAction.SEARCH
            else -> SwipeDownAction.NONE
        }
        val mappedTwoFinger = when {
            state.twoFingerSwipeAction.contains("Lens", ignoreCase = true) -> TwoFingerSwipeAction.GOOGLE_LENS
            state.twoFingerSwipeAction.contains("Circle", ignoreCase = true) -> TwoFingerSwipeAction.CIRCLE_TO_SEARCH
            state.twoFingerSwipeAction.contains("Translate", ignoreCase = true) -> TwoFingerSwipeAction.TRANSLATE
            else -> TwoFingerSwipeAction.NONE
        }
        return current.copy(
            gridSize = GridSize.clamped(state.gridColumns, state.gridRows),
            drawerColumns = state.drawerColumns,
            iconScale = (state.homeIconSizeDp / 56f).coerceIn(0.64f, 1.30f),
            selectedIconPackId = state.activeIconPackId,
            iconShape = state.iconShape.toLegacyShapeOption(),
            themedIconsEnabled = state.monochromeThemedIcons,
            labelTextScale = state.textScale.coerceIn(0.85f, 2.00f),
            showDock = state.dockEnabled,
            showDockSearchBar = state.searchBarPosition != SearchBarPosition.HIDDEN,
            showSuggestions = state.appSuggestionsEnabled,
            showGoogleFeed = state.discoverEnabled,
            showHomeLabels = state.showHomeLabels,
            showDrawerLabels = state.showDrawerLabels,
            lockHomeLayout = state.lockHomeScreen,
            swipeDownAction = mappedSwipeDown,
            twoFingerSwipeAction = mappedTwoFinger,
            showBottomLensShortcut = state.lensShortcutEnabled,
            hiddenApps = state.hiddenPackages
        )
    }

    fun normalizePackId(rawId: String): String = when (rawId) {
        "builtin:system" -> "system_default"
        "builtin:pixel_classic" -> "fixel_adaptive"
        "builtin:monochrome_ink" -> "lawnicons"
        "builtin:pastel_pillow" -> "delta_minimal"
        "builtin:obsidian_glass" -> "borealis"
        else -> rawId
    }

    fun encodeFixelBackupJson(
        state: FixelSettingsState,
        legacy: LauncherSettings,
        dockKeys: List<String>,
        homeItems: List<HomeItem> = emptyList()
    ): String {
        val fixelObj = JSONObject().apply {
            put("gridColumns", state.gridColumns)
            put("gridRows", state.gridRows)
            put("homeIconSizeDp", state.homeIconSizeDp.toDouble())
            put("showHomeLabels", state.showHomeLabels)
            put("dockEnabled", state.dockEnabled)
            put("dockIconCount", state.dockIconCount)
            put("dockIconSizeDp", state.dockIconSizeDp.toDouble())
            put("showDockLabels", state.showDockLabels)
            put("dockSpacingDp", state.dockSpacingDp.toDouble())
            put("dockHorizontalPaddingDp", state.dockHorizontalPaddingDp.toDouble())
            put("dockVerticalPaddingDp", state.dockVerticalPaddingDp.toDouble())
            put("searchBarPosition", state.searchBarPosition.name)
            put("horizontalPaddingDp", state.horizontalPaddingDp.toDouble())
            put("verticalPaddingDp", state.verticalPaddingDp.toDouble())
            put("infiniteScrolling", state.infiniteScrolling)
            put("lockHomeScreen", state.lockHomeScreen)

            put("themeMode", state.themeMode.name)
            put("accentHex", state.accentHex)
            put("dynamicColors", state.dynamicColors)
            put("activeIconPackId", state.activeIconPackId)
            put("iconShape", state.iconShape.name)
            put("adaptiveIcons", state.adaptiveIcons)
            put("monochromeThemedIcons", state.monochromeThemedIcons)
            put("perAppIconPackOverrides", JSONObject(state.perAppIconPackOverrides))
            put("fontFamilyName", state.fontFamilyName)
            put("textScale", state.textScale.toDouble())
            put("animationScale", normalizeAnimationSpeed(state.animationScale).toDouble())
            put("homePageTransition", state.homePageTransition.name)
            put("appLaunchAnimation", state.appLaunchAnimation.name)
            put("wallpaperZoomEnabled", state.wallpaperZoomEnabled)
            put("wallpaperDarkenEnabled", state.wallpaperDarkenEnabled)
            put("wallpaperDarkTransparency", state.wallpaperDarkTransparency.coerceIn(0f, 0.90f).toDouble())
            put("cardTransparency", state.cardTransparency.toDouble())

            put("drawerLayout", state.drawerLayout.name)
            put("drawerColumns", state.drawerColumns)
            put("drawerRows", state.drawerRows)
            put("drawerIconSizeDp", state.drawerIconSizeDp.toDouble())
            put("showDrawerLabels", state.showDrawerLabels)
            put("drawerTransparency", state.drawerTransparency.toDouble())
            put("drawerSearchEnabled", state.drawerSearchEnabled)
            put("appSuggestionsEnabled", state.appSuggestionsEnabled)
            put("drawerCategoriesEnabled", state.drawerCategoriesEnabled)
            put("fastScrollIndex", state.fastScrollIndex)
            put("hiddenPackages", JSONArray(state.hiddenPackages.toList()))
            put("drawerSort", state.drawerSort.name)

            put("swipeUpAction", state.swipeUpAction)
            put("swipeDownAction", state.swipeDownAction)
            put("doubleTapAction", state.doubleTapAction)
            put("doubleTapScreenOffMode", state.doubleTapScreenOffMode.name)
            put("twoFingerSwipeAction", state.twoFingerSwipeAction)
            put("pinchInAction", state.pinchInAction)
            put("pinchOutAction", state.pinchOutAction)
            put("longPressAction", state.longPressAction)
            put("homeButtonAction", state.homeButtonAction)
            put("gestureSensitivity", state.gestureSensitivity.toDouble())
            put("hapticFeedback", state.hapticFeedback)
            put("hyperOsGestureNavAssist", state.hyperOsGestureNavAssist)
            put("showBottomNavigationPill", state.showBottomNavigationPill)

            put("folderStyle", state.folderStyle)
            put("folderBackgroundMode", state.folderBackgroundMode.name)
            put("folderShape", state.folderShape.name)
            put("folderCornerRadiusDp", state.folderCornerRadiusDp.toDouble())
            put("folderBackgroundHex", state.folderBackgroundHex)
            put("folderTransparency", state.folderTransparency.toDouble())
            put("folderColumns", state.folderColumns)
            put("folderRows", state.folderRows)
            put("folderIconSizeDp", state.folderIconSizeDp.toDouble())
            put("showFolderLabels", state.showFolderLabels)
            put("folderPreviewCount", state.folderPreviewCount)
            put("folderFullScreen", state.folderFullScreen)
            put("folderOpenAnimation", state.folderOpenAnimation)
            put("folderCustomTitle", state.folderCustomTitle)

            put("widgetResizeEnabled", state.widgetResizeEnabled)
            put("widgetHorizontalMarginDp", state.widgetHorizontalMarginDp.toDouble())
            put("widgetVerticalMarginDp", state.widgetVerticalMarginDp.toDouble())
            put("widgetCornerRadiusDp", state.widgetCornerRadiusDp.toDouble())
            put("widgetBackgroundOpacity", state.widgetBackgroundOpacity.toDouble())
            put("widgetAccentColor", state.widgetAccentColor.name)
            put("widgetStylesByType", encodeWidgetStylesJson(state.widgetStylesByType))
            put("calendarDatesOnly", state.calendarDatesOnly)
            put("clockPreset", state.clockPreset)
            put("clockFontFamily", state.clockFontFamily)
            put("clockSizeScale", state.clockSizeScale.coerceIn(0.70f, 2.00f).toDouble())
            put("clockSubheaderSizeScale", state.clockSubheaderSizeScale.coerceIn(0.70f, 2.00f).toDouble())
            put("clockHeaderColor", state.clockHeaderColor.name)
            put("clockSubheaderColor", state.clockSubheaderColor.name)
            put("clockUse24Hour", state.clockUse24Hour)
            put("clockShowClock", state.clockShowClock)
            put("clockShowStatusDot", state.clockShowStatusDot)
            put("clockShowSlimBar", state.clockShowSlimBar)
            put("clockShowTimer", state.clockShowTimer)
            put("clockTimerDurationSec", state.clockTimerDurationSec)
            put("allowWidgetOverlap", state.allowWidgetOverlap)
            put("snapToGrid", state.snapToGrid)
            put("temperatureUnit", state.temperatureUnit.name)
            put("weatherUseCustomLocation", state.weatherUseCustomLocation)
            put("weatherCustomCityName", state.weatherCustomCityName)
            put("weatherCustomLatitude", state.weatherCustomLatitude)
            put("weatherCustomLongitude", state.weatherCustomLongitude)

            put("searchProvider", state.searchProvider.name)
            put("searchApps", state.searchApps)
            put("searchContacts", state.searchContacts)
            put("searchShortcuts", state.searchShortcuts)
            put("searchSuggestions", state.searchSuggestions)
            put("searchHistory", state.searchHistory)
            put("voiceSearchEnabled", state.voiceSearchEnabled)
            put("lensShortcutEnabled", state.lensShortcutEnabled)

            put("discoverEnabled", state.discoverEnabled)
            put("leftSwipeBehavior", state.leftSwipeBehavior)
            put("discoverCompactCards", state.discoverCompactCards)
            put("autoRefreshFeed", state.autoRefreshFeed)

            put("backupFrequency", state.backupFrequency.name)
            put("autoBackupEnabled", state.autoBackupEnabled)
            put("includeWallpaperInBackup", state.includeWallpaperInBackup)
            put("lastBackupLabel", state.lastBackupLabel)
        }
        val homeItemsArr = JSONArray().apply {
            homeItems.forEach { item ->
                when (item) {
                    is HomeAppItem -> put(
                        JSONObject().apply {
                            put("type", "app")
                            put("componentKey", item.componentKey)
                            put("page", item.page)
                            put("cellIndex", item.cellIndex)
                        }
                    )
                    is HomeFolderItem -> put(
                        JSONObject().apply {
                            put("type", "folder")
                            put("title", item.title)
                            put("page", item.page)
                            put("cellIndex", item.cellIndex)
                            put("appComponentKeys", JSONArray(item.appComponentKeys))
                        }
                    )
                    else -> Unit
                }
            }
        }
        return JSONObject().apply {
            put("launcher", "Fixel Launcher")
            put("schemaVersion", 4)
            if (state.includeWallpaperInBackup) {
                put("selectedWallpaperId", legacy.selectedWallpaperId)
            }
            put("dockApps", JSONArray(dockKeys))
            if (homeItemsArr.length() > 0) {
                put("homeItems", homeItemsArr)
            }
            put("fixelSettings", fixelObj)
        }.toString(2)
    }

    fun decodeFixelBackupJson(rawJson: String, fallback: FixelSettingsState): Result<FixelSettingsState> = runCatching {
        val root = JSONObject(rawJson)
        val obj = root.optJSONObject("fixelSettings") ?: root.optJSONObject("preferences") ?: root
        val overridesObj = obj.optJSONObject("perAppIconPackOverrides")
        val overrides = mutableMapOf<String, String>()
        overridesObj?.keys()?.forEach { k ->
            overrides[k] = overridesObj.optString(k, fallback.activeIconPackId)
        }
        val hiddenArr = obj.optJSONArray("hiddenPackages")
        val hiddenSet = if (hiddenArr != null) {
            List(hiddenArr.length()) { hiddenArr.getString(it) }.toSet()
        } else {
            fallback.hiddenPackages
        }
        fallback.copy(
            gridColumns = obj.optInt("gridColumns", obj.optInt("pref_workspace_columns", fallback.gridColumns)).coerceIn(3, 7),
            gridRows = obj.optInt("gridRows", obj.optInt("pref_workspace_rows", fallback.gridRows)).coerceIn(3, 8),
            homeIconSizeDp = obj.optDouble("homeIconSizeDp", fallback.homeIconSizeDp.toDouble()).toFloat().coerceIn(36f, 72f),
            showHomeLabels = obj.optBoolean("showHomeLabels", fallback.showHomeLabels),
            dockEnabled = obj.optBoolean("dockEnabled", fallback.dockEnabled),
            dockIconCount = obj.optInt("dockIconCount", fallback.dockIconCount).coerceIn(3, 7),
            dockIconSizeDp = obj.optDouble("dockIconSizeDp", fallback.dockIconSizeDp.toDouble()).toFloat().coerceIn(36f, 68f),
            showDockLabels = obj.optBoolean("showDockLabels", fallback.showDockLabels),
            dockSpacingDp = obj.optDouble("dockSpacingDp", fallback.dockSpacingDp.toDouble()).toFloat().coerceIn(0f, 24f),
            dockHorizontalPaddingDp = obj.optDouble("dockHorizontalPaddingDp", fallback.dockHorizontalPaddingDp.toDouble()).toFloat().coerceIn(0f, 36f),
            dockVerticalPaddingDp = obj.optDouble("dockVerticalPaddingDp", fallback.dockVerticalPaddingDp.toDouble()).toFloat().coerceIn(0f, 24f),
            searchBarPosition = SearchBarPosition.entries.find {
                it.name == obj.optString("searchBarPosition", fallback.searchBarPosition.name)
            } ?: fallback.searchBarPosition,
            horizontalPaddingDp = obj.optDouble("horizontalPaddingDp", fallback.horizontalPaddingDp.toDouble()).toFloat().coerceIn(0f, 36f),
            verticalPaddingDp = obj.optDouble("verticalPaddingDp", fallback.verticalPaddingDp.toDouble()).toFloat().coerceIn(0f, 32f),
            infiniteScrolling = obj.optBoolean("infiniteScrolling", fallback.infiniteScrolling),
            lockHomeScreen = obj.optBoolean("lockHomeScreen", fallback.lockHomeScreen),
            themeMode = ThemeMode.entries.find {
                it.name == obj.optString("themeMode", fallback.themeMode.name)
            } ?: fallback.themeMode,
            accentHex = obj.optLong("accentHex", fallback.accentHex),
            dynamicColors = obj.optBoolean("dynamicColors", fallback.dynamicColors),
            activeIconPackId = obj.optString("activeIconPackId", fallback.activeIconPackId),
            iconShape = IconShape.entries.find {
                it.name == obj.optString("iconShape", fallback.iconShape.name)
            } ?: fallback.iconShape,
            adaptiveIcons = obj.optBoolean("adaptiveIcons", fallback.adaptiveIcons),
            monochromeThemedIcons = obj.optBoolean("monochromeThemedIcons", fallback.monochromeThemedIcons),
            perAppIconPackOverrides = if (overridesObj != null) overrides else fallback.perAppIconPackOverrides,
            fontFamilyName = obj.optString("fontFamilyName", fallback.fontFamilyName),
            textScale = obj.optDouble("textScale", fallback.textScale.toDouble()).toFloat().coerceIn(0.85f, 2.00f),
            animationScale = normalizeAnimationSpeed(
                obj.optDouble("animationScale", fallback.animationScale.toDouble()).toFloat()
            ),
            homePageTransition = HomePageTransition.entries.find {
                it.name == obj.optString("homePageTransition", fallback.homePageTransition.name)
            } ?: fallback.homePageTransition,
            appLaunchAnimation = AppLaunchAnimation.entries.find {
                it.name == obj.optString("appLaunchAnimation", fallback.appLaunchAnimation.name)
            } ?: fallback.appLaunchAnimation,
            wallpaperZoomEnabled = obj.optBoolean("wallpaperZoomEnabled", fallback.wallpaperZoomEnabled),
            wallpaperDarkenEnabled = obj.optBoolean("wallpaperDarkenEnabled", fallback.wallpaperDarkenEnabled),
            wallpaperDarkTransparency = obj.optDouble(
                "wallpaperDarkTransparency",
                fallback.wallpaperDarkTransparency.toDouble()
            ).toFloat().coerceIn(0f, 0.90f),
            cardTransparency = obj.optDouble("cardTransparency", fallback.cardTransparency.toDouble()).toFloat().coerceIn(0.6f, 1.0f),
            drawerLayout = DrawerLayout.entries.find {
                it.name == obj.optString("drawerLayout", fallback.drawerLayout.name)
            } ?: fallback.drawerLayout,
            drawerColumns = obj.optInt("drawerColumns", fallback.drawerColumns).coerceIn(3, 7),
            drawerRows = obj.optInt("drawerRows", fallback.drawerRows).coerceIn(4, 9),
            drawerIconSizeDp = obj.optDouble("drawerIconSizeDp", fallback.drawerIconSizeDp.toDouble()).toFloat().coerceIn(36f, 72f),
            showDrawerLabels = obj.optBoolean("showDrawerLabels", fallback.showDrawerLabels),
            drawerTransparency = obj.optDouble("drawerTransparency", fallback.drawerTransparency.toDouble()).toFloat().coerceIn(0.6f, 1.0f),
            drawerSearchEnabled = obj.optBoolean("drawerSearchEnabled", fallback.drawerSearchEnabled),
            appSuggestionsEnabled = obj.optBoolean("appSuggestionsEnabled", fallback.appSuggestionsEnabled),
            drawerCategoriesEnabled = obj.optBoolean("drawerCategoriesEnabled", fallback.drawerCategoriesEnabled),
            fastScrollIndex = obj.optBoolean("fastScrollIndex", fallback.fastScrollIndex),
            hiddenPackages = hiddenSet,
            drawerSort = DrawerSort.entries.find {
                it.name == obj.optString("drawerSort", fallback.drawerSort.name)
            } ?: fallback.drawerSort,
            swipeUpAction = obj.optString("swipeUpAction", fallback.swipeUpAction),
            swipeDownAction = obj.optString("swipeDownAction", fallback.swipeDownAction),
            doubleTapAction = obj.optString("doubleTapAction", fallback.doubleTapAction).let { raw ->
                if (raw.equals("Lock Screen", ignoreCase = true)) "Toggle Search" else raw
            },
            doubleTapScreenOffMode = DoubleTapScreenOffMode.entries.find {
                it.name == obj.optString("doubleTapScreenOffMode", fallback.doubleTapScreenOffMode.name)
            } ?: fallback.doubleTapScreenOffMode,
            twoFingerSwipeAction = obj.optString("twoFingerSwipeAction", fallback.twoFingerSwipeAction),
            pinchInAction = obj.optString("pinchInAction", fallback.pinchInAction),
            pinchOutAction = obj.optString("pinchOutAction", fallback.pinchOutAction),
            longPressAction = obj.optString("longPressAction", fallback.longPressAction),
            homeButtonAction = obj.optString("homeButtonAction", fallback.homeButtonAction),
            gestureSensitivity = obj.optDouble("gestureSensitivity", fallback.gestureSensitivity.toDouble()).toFloat().coerceIn(0.25f, 1.0f),
            hapticFeedback = obj.optBoolean("hapticFeedback", fallback.hapticFeedback),
            hyperOsGestureNavAssist = obj.optBoolean("hyperOsGestureNavAssist", fallback.hyperOsGestureNavAssist),
            showBottomNavigationPill = obj.optBoolean("showBottomNavigationPill", fallback.showBottomNavigationPill),
            folderStyle = obj.optString("folderStyle", fallback.folderStyle),
            folderBackgroundMode = migrateFolderBackgroundMode(
                rawMode = obj.optString("folderBackgroundMode", "").takeIf { it.isNotBlank() },
                legacyBackgroundHex = if (obj.has("folderBackgroundHex")) obj.optLong("folderBackgroundHex") else null,
                fallback = fallback.folderBackgroundMode
            ),
            folderShape = migrateFolderShape(
                rawShape = obj.optString("folderShape", "").takeIf { it.isNotBlank() },
                legacyFolderStyle = obj.optString("folderStyle", "").takeIf { it.isNotBlank() },
                fallback = fallback.folderShape
            ),
            folderCornerRadiusDp = obj.optDouble("folderCornerRadiusDp", fallback.folderCornerRadiusDp.toDouble()).toFloat().coerceIn(0f, 44f),
            folderBackgroundHex = obj.optLong("folderBackgroundHex", fallback.folderBackgroundHex),
            folderTransparency = obj.optDouble("folderTransparency", fallback.folderTransparency.toDouble()).toFloat().coerceIn(0.5f, 1.0f),
            folderColumns = obj.optInt("folderColumns", fallback.folderColumns).coerceIn(2, 5),
            folderRows = obj.optInt("folderRows", fallback.folderRows).coerceIn(2, 5),
            folderIconSizeDp = obj.optDouble("folderIconSizeDp", fallback.folderIconSizeDp.toDouble()).toFloat().coerceIn(34f, 64f),
            showFolderLabels = obj.optBoolean("showFolderLabels", fallback.showFolderLabels),
            folderPreviewCount = obj.optInt("folderPreviewCount", fallback.folderPreviewCount).coerceIn(1, 9),
            folderFullScreen = obj.optBoolean("folderFullScreen", fallback.folderFullScreen),
            folderOpenAnimation = obj.optString("folderOpenAnimation", fallback.folderOpenAnimation),
            folderCustomTitle = obj.optString("folderCustomTitle", fallback.folderCustomTitle),
            widgetResizeEnabled = obj.optBoolean("widgetResizeEnabled", fallback.widgetResizeEnabled),
            widgetHorizontalMarginDp = obj.optDouble("widgetHorizontalMarginDp", fallback.widgetHorizontalMarginDp.toDouble()).toFloat().coerceIn(0f, 24f),
            widgetVerticalMarginDp = obj.optDouble("widgetVerticalMarginDp", fallback.widgetVerticalMarginDp.toDouble()).toFloat().coerceIn(0f, 24f),
            widgetCornerRadiusDp = obj.optDouble("widgetCornerRadiusDp", fallback.widgetCornerRadiusDp.toDouble()).toFloat().coerceIn(0f, 36f),
            widgetBackgroundOpacity = obj.optDouble("widgetBackgroundOpacity", fallback.widgetBackgroundOpacity.toDouble()).toFloat().coerceIn(0.0f, 1.0f),
            widgetAccentColor = WidgetAccentColor.entries.find {
                it.name == obj.optString("widgetAccentColor", fallback.widgetAccentColor.name)
            } ?: fallback.widgetAccentColor,
            widgetStylesByType = decodeWidgetStylesFromJsonObject(obj.optJSONObject("widgetStylesByType"))
                ?: fallback.widgetStylesByType,
            calendarDatesOnly = obj.optBoolean("calendarDatesOnly", fallback.calendarDatesOnly),
            clockPreset = com.example.ui.components.SemifinalistClockPreset.fromRaw(
                obj.optString("clockPreset", fallback.clockPreset)
            ).id,
            clockFontFamily = com.example.ui.theme.normalizeClockWidgetFontId(
                obj.optString("clockFontFamily", fallback.clockFontFamily)
            ),
            clockSizeScale = obj.optDouble("clockSizeScale", fallback.clockSizeScale.toDouble())
                .toFloat()
                .coerceIn(0.70f, 2.00f),
            clockSubheaderSizeScale = obj.optDouble("clockSubheaderSizeScale", fallback.clockSubheaderSizeScale.toDouble())
                .toFloat()
                .coerceIn(0.70f, 2.00f),
            clockHeaderColor = ClockTextAccentColor.entries.find {
                it.name == obj.optString("clockHeaderColor", fallback.clockHeaderColor.name)
            } ?: fallback.clockHeaderColor,
            clockSubheaderColor = ClockTextAccentColor.entries.find {
                it.name == obj.optString("clockSubheaderColor", fallback.clockSubheaderColor.name)
            } ?: fallback.clockSubheaderColor,
            clockUse24Hour = obj.optBoolean("clockUse24Hour", fallback.clockUse24Hour),
            clockShowClock = obj.optBoolean("clockShowClock", fallback.clockShowClock),
            clockShowStatusDot = obj.optBoolean("clockShowStatusDot", fallback.clockShowStatusDot),
            clockShowSlimBar = obj.optBoolean("clockShowSlimBar", fallback.clockShowSlimBar),
            clockShowTimer = obj.optBoolean("clockShowTimer", fallback.clockShowTimer),
            clockTimerDurationSec = obj.optInt("clockTimerDurationSec", fallback.clockTimerDurationSec).coerceIn(5, 43_200),
            allowWidgetOverlap = obj.optBoolean("allowWidgetOverlap", fallback.allowWidgetOverlap),
            snapToGrid = obj.optBoolean("snapToGrid", fallback.snapToGrid),
            temperatureUnit = TemperatureUnit.entries.find {
                it.name == obj.optString("temperatureUnit", fallback.temperatureUnit.name)
            } ?: fallback.temperatureUnit,
            weatherUseCustomLocation = obj.optBoolean("weatherUseCustomLocation", fallback.weatherUseCustomLocation),
            weatherCustomCityName = obj.optString("weatherCustomCityName", fallback.weatherCustomCityName),
            weatherCustomLatitude = obj.optDouble("weatherCustomLatitude", fallback.weatherCustomLatitude),
            weatherCustomLongitude = obj.optDouble("weatherCustomLongitude", fallback.weatherCustomLongitude),
            searchProvider = SearchProvider.entries.find {
                it.name == obj.optString("searchProvider", fallback.searchProvider.name)
            } ?: fallback.searchProvider,
            searchApps = obj.optBoolean("searchApps", fallback.searchApps),
            searchContacts = obj.optBoolean("searchContacts", fallback.searchContacts),
            searchShortcuts = obj.optBoolean("searchShortcuts", fallback.searchShortcuts),
            searchSuggestions = obj.optBoolean("searchSuggestions", fallback.searchSuggestions),
            searchHistory = obj.optBoolean("searchHistory", fallback.searchHistory),
            voiceSearchEnabled = obj.optBoolean("voiceSearchEnabled", fallback.voiceSearchEnabled),
            lensShortcutEnabled = obj.optBoolean("lensShortcutEnabled", fallback.lensShortcutEnabled),
            discoverEnabled = obj.optBoolean("discoverEnabled", fallback.discoverEnabled),
            leftSwipeBehavior = obj.optString("leftSwipeBehavior", fallback.leftSwipeBehavior),
            discoverCompactCards = obj.optBoolean("discoverCompactCards", fallback.discoverCompactCards),
            autoRefreshFeed = obj.optBoolean("autoRefreshFeed", fallback.autoRefreshFeed),
            backupFrequency = BackupFrequency.entries.find {
                it.name == obj.optString("backupFrequency", fallback.backupFrequency.name)
            } ?: fallback.backupFrequency,
            autoBackupEnabled = obj.optBoolean("autoBackupEnabled", fallback.autoBackupEnabled),
            includeWallpaperInBackup = obj.optBoolean("includeWallpaperInBackup", fallback.includeWallpaperInBackup)
        )
    }

    private fun encodeStringMap(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, String>()
            obj.keys().forEach { key ->
                val value = obj.optString(key, "")
                if (value.isNotBlank()) result[key] = value
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeWidgetStylesJson(map: Map<WidgetType, BuiltInWidgetStyleConfig>): JSONObject {
        val root = JSONObject()
        map.forEach { (type, style) ->
            root.put(
                type.name,
                JSONObject().apply {
                    put("backgroundOpacity", style.backgroundOpacity.coerceIn(0f, 1f).toDouble())
                    put("accentColor", style.accentColor.name)
                    if (!style.tapAppComponentKey.isNullOrBlank()) {
                        put("tapAppComponentKey", style.tapAppComponentKey)
                    }
                }
            )
        }
        return root
    }

    private fun decodeWidgetStylesMap(raw: String?): Map<WidgetType, BuiltInWidgetStyleConfig> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            decodeWidgetStylesFromJsonObject(JSONObject(raw)) ?: emptyMap()
        }.getOrDefault(emptyMap())
    }

    private fun decodeWidgetStylesFromJsonObject(obj: JSONObject?): Map<WidgetType, BuiltInWidgetStyleConfig>? {
        if (obj == null) return null
        val result = mutableMapOf<WidgetType, BuiltInWidgetStyleConfig>()
        val keys = mutableListOf<String>()
        obj.keys().forEach { keys.add(it) }
        // Process legacy ANALOG_CLOCK first, then DIGITAL_CLOCK_BATTERY, then DIGITAL_CLOCK so newer clock settings win
        val sortedKeys = keys.sortedBy { k ->
            when (k) {
                "ANALOG_CLOCK" -> 0
                "DIGITAL_CLOCK_BATTERY" -> 1
                else -> 2
            }
        }
        sortedKeys.forEach { key ->
            val widgetType = when (key) {
                "ANALOG_CLOCK", "DIGITAL_CLOCK_BATTERY" -> WidgetType.DIGITAL_CLOCK
                else -> WidgetType.entries.find { it.name == key }
            } ?: return@forEach
            val entry = obj.optJSONObject(key) ?: return@forEach
            val defaultOpacity = if (widgetType == WidgetType.CALENDAR) 0.70 else 0.0
            val opacity = entry.optDouble("backgroundOpacity", defaultOpacity).toFloat().coerceIn(0f, 1f)
            val accent = WidgetAccentColor.entries.find {
                it.name == entry.optString("accentColor", WidgetAccentColor.THEME_ICONS.name)
            } ?: WidgetAccentColor.THEME_ICONS
            val tapAppKey = entry.optString("tapAppComponentKey", "").takeIf { it.isNotBlank() }
            result[widgetType] = BuiltInWidgetStyleConfig(
                backgroundOpacity = opacity,
                accentColor = accent,
                tapAppComponentKey = tapAppKey
            )
        }
        return result
    }

    fun migrateFolderBackgroundMode(
        rawMode: String?,
        legacyBackgroundHex: Long?,
        fallback: FolderBackgroundMode = FolderBackgroundMode.SYSTEM
    ): FolderBackgroundMode {
        val explicit = rawMode?.let { name -> FolderBackgroundMode.entries.find { it.name == name } }
        if (explicit != null) return explicit
        return when (legacyBackgroundHex) {
            0xFF232723L -> FolderBackgroundMode.DARK
            else -> fallback
        }
    }

    fun migrateFolderShape(
        rawShape: String?,
        legacyFolderStyle: String?,
        fallback: FolderShape = FolderShape.CIRCLE
    ): FolderShape {
        val explicit = rawShape?.let { name -> FolderShape.entries.find { it.name == name } }
        if (explicit != null) return explicit
        return when (legacyFolderStyle) {
            "Glass Pill" -> FolderShape.ROUNDED_RECTANGLE
            "Minimal Outline", "Solid Surface", "Material Card" -> FolderShape.ROUNDED_SQUARE
            else -> fallback
        }
    }
}
