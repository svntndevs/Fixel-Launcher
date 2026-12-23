package com.example.data

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.model.BackupFrequency
import com.example.model.DrawerLayout
import com.example.model.DrawerSort
import com.example.model.FixelSettingsState
import com.example.model.GridSize
import com.example.model.IconShape
import com.example.model.LauncherSettings
import com.example.model.SearchBarPosition
import com.example.model.SearchProvider
import com.example.model.SwipeDownAction
import com.example.model.ThemeMode
import com.example.model.TwoFingerSwipeAction
import com.example.model.toFixelShape
import com.example.model.toLegacyShapeOption
import org.json.JSONArray
import org.json.JSONObject

object FixelSettingsPrefsCodec {

    private val KEY_HOME_ICON_SIZE_DP = floatPreferencesKey("fixel_home_icon_size_dp")
    private val KEY_DOCK_ICON_COUNT = intPreferencesKey("fixel_dock_icon_count")
    private val KEY_DOCK_SPACING_DP = floatPreferencesKey("fixel_dock_spacing_dp")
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
    private val KEY_ANIMATION_SCALE = floatPreferencesKey("fixel_animation_scale")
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
    private val KEY_TWO_FINGER_STR = stringPreferencesKey("fixel_two_finger_action_str")
    private val KEY_PINCH_IN_ACTION = stringPreferencesKey("fixel_pinch_in_action")
    private val KEY_PINCH_OUT_ACTION = stringPreferencesKey("fixel_pinch_out_action")
    private val KEY_LONG_PRESS_ACTION = stringPreferencesKey("fixel_long_press_action")
    private val KEY_HOME_BUTTON_ACTION = stringPreferencesKey("fixel_home_button_action")
    private val KEY_GESTURE_SENSITIVITY = floatPreferencesKey("fixel_gesture_sensitivity")
    private val KEY_HAPTIC_FEEDBACK = booleanPreferencesKey("fixel_haptic_feedback")

    private val KEY_FOLDER_STYLE = stringPreferencesKey("fixel_folder_style")
    private val KEY_FOLDER_BG_HEX = longPreferencesKey("fixel_folder_bg_hex")
    private val KEY_FOLDER_TRANSPARENCY = floatPreferencesKey("fixel_folder_transparency")
    private val KEY_FOLDER_COLS = intPreferencesKey("fixel_folder_columns")
    private val KEY_FOLDER_ROWS = intPreferencesKey("fixel_folder_rows")
    private val KEY_FOLDER_ICON_SIZE_DP = floatPreferencesKey("fixel_folder_icon_size_dp")
    private val KEY_SHOW_FOLDER_LABELS = booleanPreferencesKey("fixel_show_folder_labels")
    private val KEY_FOLDER_PREVIEW_COUNT = intPreferencesKey("fixel_folder_preview_count")
    private val KEY_FOLDER_OPEN_ANIM = stringPreferencesKey("fixel_folder_open_anim")
    private val KEY_FOLDER_CUSTOM_TITLE = stringPreferencesKey("fixel_folder_custom_title")

    private val KEY_WIDGET_RESIZE_ENABLED = booleanPreferencesKey("fixel_widget_resize_enabled")
    private val KEY_WIDGET_H_MARGIN_DP = floatPreferencesKey("fixel_widget_h_margin_dp")
    private val KEY_WIDGET_V_MARGIN_DP = floatPreferencesKey("fixel_widget_v_margin_dp")
    private val KEY_WIDGET_CORNER_RADIUS_DP = floatPreferencesKey("fixel_widget_corner_radius_dp")
    private val KEY_WIDGET_BG_OPACITY = floatPreferencesKey("fixel_widget_bg_opacity")
    private val KEY_ALLOW_WIDGET_OVERLAP = booleanPreferencesKey("fixel_allow_widget_overlap")
    private val KEY_SNAP_TO_GRID = booleanPreferencesKey("fixel_snap_to_grid")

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

        val drawerCols = if (legacy.drawerColumns > 0) legacy.drawerColumns else legacy.gridSize.columns

        return FixelSettingsState(
            gridColumns = legacy.gridSize.columns,
            gridRows = legacy.gridSize.rows,
            homeIconSizeDp = (prefs[KEY_HOME_ICON_SIZE_DP] ?: (56f * legacy.iconScale)).coerceIn(40f, 76f),
            showHomeLabels = legacy.showHomeLabels,
            dockEnabled = legacy.showDock,
            dockIconCount = (prefs[KEY_DOCK_ICON_COUNT] ?: 5).coerceIn(3, 7),
            dockSpacingDp = (prefs[KEY_DOCK_SPACING_DP] ?: 8f).coerceIn(0f, 24f),
            searchBarPosition = searchPos,
            horizontalPaddingDp = (prefs[KEY_H_PADDING_DP] ?: 16f).coerceIn(0f, 36f),
            verticalPaddingDp = (prefs[KEY_V_PADDING_DP] ?: 12f).coerceIn(0f, 32f),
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
            fontFamilyName = prefs[KEY_FONT_FAMILY] ?: "Roboto",
            animationScale = (prefs[KEY_ANIMATION_SCALE] ?: 1.0f).coerceIn(0.5f, 1.5f),
            cardTransparency = (prefs[KEY_CARD_TRANSPARENCY] ?: 0.96f).coerceIn(0.6f, 1.0f),

            drawerLayout = prefs[KEY_DRAWER_LAYOUT]?.let { n ->
                DrawerLayout.entries.find { it.name == n }
            } ?: DrawerLayout.VERTICAL,
            drawerColumns = drawerCols.coerceIn(3, 7),
            drawerRows = (prefs[KEY_DRAWER_ROWS] ?: 6).coerceIn(4, 9),
            drawerIconSizeDp = (prefs[KEY_DRAWER_ICON_SIZE_DP] ?: 54f).coerceIn(38f, 74f),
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
            doubleTapAction = prefs[KEY_DOUBLE_TAP_ACTION] ?: "Lock Screen",
            twoFingerSwipeAction = twoFingerLabel,
            pinchInAction = prefs[KEY_PINCH_IN_ACTION] ?: "Open Overview",
            pinchOutAction = prefs[KEY_PINCH_OUT_ACTION] ?: "Toggle Labels",
            longPressAction = prefs[KEY_LONG_PRESS_ACTION] ?: "Edit Home Screen",
            homeButtonAction = prefs[KEY_HOME_BUTTON_ACTION] ?: "Go to Default Home",
            gestureSensitivity = (prefs[KEY_GESTURE_SENSITIVITY] ?: 0.75f).coerceIn(0.25f, 1.0f),
            hapticFeedback = prefs[KEY_HAPTIC_FEEDBACK] ?: true,

            folderStyle = prefs[KEY_FOLDER_STYLE] ?: "Material Card",
            folderBackgroundHex = prefs[KEY_FOLDER_BG_HEX] ?: 0xFFEFF5F0L,
            folderTransparency = (prefs[KEY_FOLDER_TRANSPARENCY] ?: 0.92f).coerceIn(0.5f, 1.0f),
            folderColumns = (prefs[KEY_FOLDER_COLS] ?: 3).coerceIn(2, 5),
            folderRows = (prefs[KEY_FOLDER_ROWS] ?: 3).coerceIn(2, 5),
            folderIconSizeDp = (prefs[KEY_FOLDER_ICON_SIZE_DP] ?: 44f).coerceIn(34f, 64f),
            showFolderLabels = prefs[KEY_SHOW_FOLDER_LABELS] ?: true,
            folderPreviewCount = (prefs[KEY_FOLDER_PREVIEW_COUNT] ?: 4).coerceIn(1, 9),
            folderOpenAnimation = prefs[KEY_FOLDER_OPEN_ANIM] ?: "Scale & Fade",
            folderCustomTitle = prefs[KEY_FOLDER_CUSTOM_TITLE] ?: "Essentials",

            widgetResizeEnabled = prefs[KEY_WIDGET_RESIZE_ENABLED] ?: true,
            widgetHorizontalMarginDp = (prefs[KEY_WIDGET_H_MARGIN_DP] ?: 8f).coerceIn(0f, 24f),
            widgetVerticalMarginDp = (prefs[KEY_WIDGET_V_MARGIN_DP] ?: 8f).coerceIn(0f, 24f),
            widgetCornerRadiusDp = (prefs[KEY_WIDGET_CORNER_RADIUS_DP] ?: 24f).coerceIn(0f, 36f),
            widgetBackgroundOpacity = (prefs[KEY_WIDGET_BG_OPACITY] ?: 1.0f).coerceIn(0.4f, 1.0f),
            allowWidgetOverlap = prefs[KEY_ALLOW_WIDGET_OVERLAP] ?: false,
            snapToGrid = prefs[KEY_SNAP_TO_GRID] ?: true,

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
        prefs[KEY_DOCK_SPACING_DP] = state.dockSpacingDp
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
        prefs[KEY_ANIMATION_SCALE] = state.animationScale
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
        prefs[KEY_TWO_FINGER_STR] = state.twoFingerSwipeAction
        prefs[KEY_PINCH_IN_ACTION] = state.pinchInAction
        prefs[KEY_PINCH_OUT_ACTION] = state.pinchOutAction
        prefs[KEY_LONG_PRESS_ACTION] = state.longPressAction
        prefs[KEY_HOME_BUTTON_ACTION] = state.homeButtonAction
        prefs[KEY_GESTURE_SENSITIVITY] = state.gestureSensitivity
        prefs[KEY_HAPTIC_FEEDBACK] = state.hapticFeedback

        prefs[KEY_FOLDER_STYLE] = state.folderStyle
        prefs[KEY_FOLDER_BG_HEX] = state.folderBackgroundHex
        prefs[KEY_FOLDER_TRANSPARENCY] = state.folderTransparency
        prefs[KEY_FOLDER_COLS] = state.folderColumns
        prefs[KEY_FOLDER_ROWS] = state.folderRows
        prefs[KEY_FOLDER_ICON_SIZE_DP] = state.folderIconSizeDp
        prefs[KEY_SHOW_FOLDER_LABELS] = state.showFolderLabels
        prefs[KEY_FOLDER_PREVIEW_COUNT] = state.folderPreviewCount
        prefs[KEY_FOLDER_OPEN_ANIM] = state.folderOpenAnimation
        prefs[KEY_FOLDER_CUSTOM_TITLE] = state.folderCustomTitle

        prefs[KEY_WIDGET_RESIZE_ENABLED] = state.widgetResizeEnabled
        prefs[KEY_WIDGET_H_MARGIN_DP] = state.widgetHorizontalMarginDp
        prefs[KEY_WIDGET_V_MARGIN_DP] = state.widgetVerticalMarginDp
        prefs[KEY_WIDGET_CORNER_RADIUS_DP] = state.widgetCornerRadiusDp
        prefs[KEY_WIDGET_BG_OPACITY] = state.widgetBackgroundOpacity
        prefs[KEY_ALLOW_WIDGET_OVERLAP] = state.allowWidgetOverlap
        prefs[KEY_SNAP_TO_GRID] = state.snapToGrid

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
            iconScale = (state.homeIconSizeDp / 56f).coerceIn(0.75f, 1.30f),
            selectedIconPackId = state.activeIconPackId,
            iconShape = state.iconShape.toLegacyShapeOption(),
            themedIconsEnabled = state.monochromeThemedIcons,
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
        dockKeys: List<String>
    ): String {
        val fixelObj = JSONObject().apply {
            put("gridColumns", state.gridColumns)
            put("gridRows", state.gridRows)
            put("homeIconSizeDp", state.homeIconSizeDp.toDouble())
            put("showHomeLabels", state.showHomeLabels)
            put("dockEnabled", state.dockEnabled)
            put("dockIconCount", state.dockIconCount)
            put("dockSpacingDp", state.dockSpacingDp.toDouble())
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
            put("animationScale", state.animationScale.toDouble())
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
            put("twoFingerSwipeAction", state.twoFingerSwipeAction)
            put("pinchInAction", state.pinchInAction)
            put("pinchOutAction", state.pinchOutAction)
            put("longPressAction", state.longPressAction)
            put("homeButtonAction", state.homeButtonAction)
            put("gestureSensitivity", state.gestureSensitivity.toDouble())
            put("hapticFeedback", state.hapticFeedback)

            put("folderStyle", state.folderStyle)
            put("folderBackgroundHex", state.folderBackgroundHex)
            put("folderTransparency", state.folderTransparency.toDouble())
            put("folderColumns", state.folderColumns)
            put("folderRows", state.folderRows)
            put("folderIconSizeDp", state.folderIconSizeDp.toDouble())
            put("showFolderLabels", state.showFolderLabels)
            put("folderPreviewCount", state.folderPreviewCount)
            put("folderOpenAnimation", state.folderOpenAnimation)
            put("folderCustomTitle", state.folderCustomTitle)

            put("widgetResizeEnabled", state.widgetResizeEnabled)
            put("widgetHorizontalMarginDp", state.widgetHorizontalMarginDp.toDouble())
            put("widgetVerticalMarginDp", state.widgetVerticalMarginDp.toDouble())
            put("widgetCornerRadiusDp", state.widgetCornerRadiusDp.toDouble())
            put("widgetBackgroundOpacity", state.widgetBackgroundOpacity.toDouble())
            put("allowWidgetOverlap", state.allowWidgetOverlap)
            put("snapToGrid", state.snapToGrid)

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
        return JSONObject().apply {
            put("launcher", "Fixel Launcher")
            put("schemaVersion", 3)
            if (state.includeWallpaperInBackup) {
                put("selectedWallpaperId", legacy.selectedWallpaperId)
            }
            put("dockApps", JSONArray(dockKeys))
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
            homeIconSizeDp = obj.optDouble("homeIconSizeDp", fallback.homeIconSizeDp.toDouble()).toFloat().coerceIn(40f, 76f),
            showHomeLabels = obj.optBoolean("showHomeLabels", fallback.showHomeLabels),
            dockEnabled = obj.optBoolean("dockEnabled", fallback.dockEnabled),
            dockIconCount = obj.optInt("dockIconCount", fallback.dockIconCount).coerceIn(3, 7),
            dockSpacingDp = obj.optDouble("dockSpacingDp", fallback.dockSpacingDp.toDouble()).toFloat().coerceIn(0f, 24f),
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
            animationScale = obj.optDouble("animationScale", fallback.animationScale.toDouble()).toFloat().coerceIn(0.5f, 1.5f),
            cardTransparency = obj.optDouble("cardTransparency", fallback.cardTransparency.toDouble()).toFloat().coerceIn(0.6f, 1.0f),
            drawerLayout = DrawerLayout.entries.find {
                it.name == obj.optString("drawerLayout", fallback.drawerLayout.name)
            } ?: fallback.drawerLayout,
            drawerColumns = obj.optInt("drawerColumns", fallback.drawerColumns).coerceIn(3, 7),
            drawerRows = obj.optInt("drawerRows", fallback.drawerRows).coerceIn(4, 9),
            drawerIconSizeDp = obj.optDouble("drawerIconSizeDp", fallback.drawerIconSizeDp.toDouble()).toFloat().coerceIn(38f, 74f),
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
            doubleTapAction = obj.optString("doubleTapAction", fallback.doubleTapAction),
            twoFingerSwipeAction = obj.optString("twoFingerSwipeAction", fallback.twoFingerSwipeAction),
            pinchInAction = obj.optString("pinchInAction", fallback.pinchInAction),
            pinchOutAction = obj.optString("pinchOutAction", fallback.pinchOutAction),
            longPressAction = obj.optString("longPressAction", fallback.longPressAction),
            homeButtonAction = obj.optString("homeButtonAction", fallback.homeButtonAction),
            gestureSensitivity = obj.optDouble("gestureSensitivity", fallback.gestureSensitivity.toDouble()).toFloat().coerceIn(0.25f, 1.0f),
            hapticFeedback = obj.optBoolean("hapticFeedback", fallback.hapticFeedback),
            folderStyle = obj.optString("folderStyle", fallback.folderStyle),
            folderBackgroundHex = obj.optLong("folderBackgroundHex", fallback.folderBackgroundHex),
            folderTransparency = obj.optDouble("folderTransparency", fallback.folderTransparency.toDouble()).toFloat().coerceIn(0.5f, 1.0f),
            folderColumns = obj.optInt("folderColumns", fallback.folderColumns).coerceIn(2, 5),
            folderRows = obj.optInt("folderRows", fallback.folderRows).coerceIn(2, 5),
            folderIconSizeDp = obj.optDouble("folderIconSizeDp", fallback.folderIconSizeDp.toDouble()).toFloat().coerceIn(34f, 64f),
            showFolderLabels = obj.optBoolean("showFolderLabels", fallback.showFolderLabels),
            folderPreviewCount = obj.optInt("folderPreviewCount", fallback.folderPreviewCount).coerceIn(1, 9),
            folderOpenAnimation = obj.optString("folderOpenAnimation", fallback.folderOpenAnimation),
            folderCustomTitle = obj.optString("folderCustomTitle", fallback.folderCustomTitle),
            widgetResizeEnabled = obj.optBoolean("widgetResizeEnabled", fallback.widgetResizeEnabled),
            widgetHorizontalMarginDp = obj.optDouble("widgetHorizontalMarginDp", fallback.widgetHorizontalMarginDp.toDouble()).toFloat().coerceIn(0f, 24f),
            widgetVerticalMarginDp = obj.optDouble("widgetVerticalMarginDp", fallback.widgetVerticalMarginDp.toDouble()).toFloat().coerceIn(0f, 24f),
            widgetCornerRadiusDp = obj.optDouble("widgetCornerRadiusDp", fallback.widgetCornerRadiusDp.toDouble()).toFloat().coerceIn(0f, 36f),
            widgetBackgroundOpacity = obj.optDouble("widgetBackgroundOpacity", fallback.widgetBackgroundOpacity.toDouble()).toFloat().coerceIn(0.4f, 1.0f),
            allowWidgetOverlap = obj.optBoolean("allowWidgetOverlap", fallback.allowWidgetOverlap),
            snapToGrid = obj.optBoolean("snapToGrid", fallback.snapToGrid),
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
}
