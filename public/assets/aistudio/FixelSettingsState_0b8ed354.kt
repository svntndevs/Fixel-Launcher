package com.example.model

object FixelRoute {
    const val MAIN_SETTINGS = "main_settings"
    const val HOME_SCREEN = "home_screen"
    const val DESKTOP_GRID = "desktop_grid"
    const val APPEARANCE = "appearance"
    const val ICON_PACKS = "icon_packs"
    const val APP_DRAWER = "app_drawer"
    const val GESTURES = "gestures"
    const val FOLDERS = "folders"
    const val WIDGETS = "widgets"
    const val SEARCH = "search"
    const val DISCOVER = "discover"
    const val BACKUP_RESTORE = "backup_restore"
    const val ABOUT = "about"
}

enum class ThemeMode(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System default")
}

enum class IconShape(val displayName: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded square"),
    TEARDROP("Teardrop"),
    HEXAGON("Hexagon")
}

enum class DrawerLayout(val displayName: String) {
    VERTICAL("Vertical list"),
    HORIZONTAL("Paged horizontal")
}

enum class DrawerSort(val displayName: String) {
    ALPHABETICAL("Alphabetical"),
    MOST_USED("Most used"),
    RECENTLY_INSTALLED("Recently installed")
}

enum class SearchBarPosition(val displayName: String) {
    BOTTOM_DOCK("Bottom dock"),
    TOP_HEADER("Top header"),
    HIDDEN("Hidden")
}

enum class SearchProvider(
    val displayName: String,
    val searchUrlTemplate: String,
    val homeUrl: String
) {
    GOOGLE("Google", "https://www.google.com/search?q=%s", "https://www.google.com/"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s", "https://duckduckgo.com/"),
    BRAVE("Brave Search", "https://search.brave.com/search?q=%s", "https://search.brave.com/"),
    BING("Bing", "https://www.bing.com/search?q=%s", "https://www.bing.com/")
}

enum class BackupFrequency(val displayName: String) {
    MANUAL("Manual only"),
    DAILY("Daily"),
    WEEKLY("Weekly")
}

data class FixelSettingsState(
    // Home Screen & Desktop Grid
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val homeIconSizeDp: Float = 56f,
    val showHomeLabels: Boolean = true,
    val dockEnabled: Boolean = true,
    val dockIconCount: Int = 5,
    val dockSpacingDp: Float = 8f,
    val searchBarPosition: SearchBarPosition = SearchBarPosition.BOTTOM_DOCK,
    val horizontalPaddingDp: Float = 16f,
    val verticalPaddingDp: Float = 12f,
    val infiniteScrolling: Boolean = false,
    val lockHomeScreen: Boolean = false,
    val editMode: Boolean = false,

    // Appearance & Icon Packs
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentHex: Long = 0xFF16A34AL,
    val dynamicColors: Boolean = true,
    val activeIconPackId: String = "fixel_adaptive",
    val installedIconPackIds: List<String> = listOf(
        "system_default",
        "fixel_adaptive",
        "lawnicons",
        "delta_minimal",
        "borealis",
        "pix_material"
    ),
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val adaptiveIcons: Boolean = true,
    val monochromeThemedIcons: Boolean = false,
    val perAppIconPackOverrides: Map<String, String> = emptyMap(),
    val fontFamilyName: String = "Roboto",
    val animationScale: Float = 1.0f,
    val cardTransparency: Float = 0.96f,

    // App Drawer
    val drawerLayout: DrawerLayout = DrawerLayout.VERTICAL,
    val drawerColumns: Int = 4,
    val drawerRows: Int = 6,
    val drawerIconSizeDp: Float = 54f,
    val showDrawerLabels: Boolean = true,
    val drawerTransparency: Float = 0.94f,
    val drawerSearchEnabled: Boolean = true,
    val appSuggestionsEnabled: Boolean = true,
    val drawerCategoriesEnabled: Boolean = true,
    val fastScrollIndex: Boolean = true,
    val hiddenPackages: Set<String> = emptySet(),
    val drawerSort: DrawerSort = DrawerSort.ALPHABETICAL,

    // Gestures
    val swipeUpAction: String = "Open App Drawer",
    val swipeDownAction: String = "Expand Quick Settings",
    val doubleTapAction: String = "Lock Screen",
    val twoFingerSwipeAction: String = "Toggle Search",
    val pinchInAction: String = "Open Overview",
    val pinchOutAction: String = "Toggle Labels",
    val longPressAction: String = "Edit Home Screen",
    val homeButtonAction: String = "Go to Default Home",
    val gestureSensitivity: Float = 0.75f,
    val hapticFeedback: Boolean = true,

    // Folders
    val folderStyle: String = "Material Card",
    val folderBackgroundHex: Long = 0xFFEFF5F0L,
    val folderTransparency: Float = 0.92f,
    val folderColumns: Int = 3,
    val folderRows: Int = 3,
    val folderIconSizeDp: Float = 44f,
    val showFolderLabels: Boolean = true,
    val folderPreviewCount: Int = 4,
    val folderOpenAnimation: String = "Scale & Fade",
    val folderCustomTitle: String = "Essentials",

    // Widgets
    val widgetResizeEnabled: Boolean = true,
    val widgetHorizontalMarginDp: Float = 8f,
    val widgetVerticalMarginDp: Float = 8f,
    val widgetCornerRadiusDp: Float = 24f,
    val widgetBackgroundOpacity: Float = 1.0f,
    val allowWidgetOverlap: Boolean = false,
    val snapToGrid: Boolean = true,

    // Search
    val searchProvider: SearchProvider = SearchProvider.GOOGLE,
    val searchApps: Boolean = true,
    val searchContacts: Boolean = false,
    val searchShortcuts: Boolean = true,
    val searchSuggestions: Boolean = true,
    val searchHistory: Boolean = true,
    val voiceSearchEnabled: Boolean = true,
    val lensShortcutEnabled: Boolean = true,

    // Google Discover
    val discoverEnabled: Boolean = true,
    val leftSwipeBehavior: String = "Smooth Slide",
    val discoverCompactCards: Boolean = false,
    val autoRefreshFeed: Boolean = true,

    // Backup & Restore
    val backupFrequency: BackupFrequency = BackupFrequency.MANUAL,
    val autoBackupEnabled: Boolean = false,
    val includeWallpaperInBackup: Boolean = true,
    val lastBackupLabel: String = "Never"
)

fun resolveIconPackId(packageName: String, state: FixelSettingsState): String =
    state.perAppIconPackOverrides[packageName] ?: state.activeIconPackId

data class FixelBuiltInIconPackMeta(
    val id: String,
    val title: String,
    val subtitle: String,
    val previewColorHex: Long
)

val FIXEL_BUILTIN_ICON_PACKS = listOf(
    FixelBuiltInIconPackMeta(
        id = "system_default",
        title = "System default",
        subtitle = "Original manufacturer adaptive icons",
        previewColorHex = 0xFF64748BL
    ),
    FixelBuiltInIconPackMeta(
        id = "fixel_adaptive",
        title = "Fixel Adaptive",
        subtitle = "Crisp Material You framing with soft tonal depth",
        previewColorHex = 0xFF16A34AL
    ),
    FixelBuiltInIconPackMeta(
        id = "lawnicons",
        title = "Lawnicons",
        subtitle = "Minimal monochrome line-art glyphs",
        previewColorHex = 0xFF2563EBL
    ),
    FixelBuiltInIconPackMeta(
        id = "delta_minimal",
        title = "Delta Minimal",
        subtitle = "Muted pastel backdrop with clean geometry",
        previewColorHex = 0xFF0D9488L
    ),
    FixelBuiltInIconPackMeta(
        id = "borealis",
        title = "Borealis",
        subtitle = "Vivid rounded tiles with crisp contrast",
        previewColorHex = 0xFF7C3AEDL
    ),
    FixelBuiltInIconPackMeta(
        id = "pix_material",
        title = "Pix Material",
        subtitle = "Pixel-inspired dynamic surface & vibrant badges",
        previewColorHex = 0xFFD97706L
    )
)

fun iconPackDisplayName(packId: String, availableExternalPacks: List<IconPackInfo> = emptyList()): String =
    FIXEL_BUILTIN_ICON_PACKS.find { it.id == packId }?.title
        ?: availableExternalPacks.find { it.id == packId }?.label
        ?: when (packId) {
            BuiltInIconPack.SYSTEM.id -> "System default"
            BuiltInIconPack.PIXEL_CLASSIC.id -> "Fixel Adaptive"
            BuiltInIconPack.MONOCHROME_INK.id -> "Lawnicons"
            BuiltInIconPack.PASTEL_PILLOW.id -> "Delta Minimal"
            BuiltInIconPack.OBSIDIAN_GLASS.id -> "Borealis"
            else -> packId
        }

fun IconShape.toLegacyShapeOption(): IconShapeOption = when (this) {
    IconShape.CIRCLE -> IconShapeOption.CIRCLE
    IconShape.SQUIRCLE -> IconShapeOption.SQUIRCLE
    IconShape.ROUNDED_SQUARE -> IconShapeOption.ROUNDED_SQUARE
    IconShape.TEARDROP -> IconShapeOption.TEARDROP
    IconShape.HEXAGON -> IconShapeOption.HEXAGON
}

fun IconShapeOption.toFixelShape(): IconShape = when (this) {
    IconShapeOption.CIRCLE -> IconShape.CIRCLE
    IconShapeOption.SQUIRCLE, IconShapeOption.PEBBLE -> IconShape.SQUIRCLE
    IconShapeOption.ROUNDED_SQUARE -> IconShape.ROUNDED_SQUARE
    IconShapeOption.TEARDROP -> IconShape.TEARDROP
    IconShapeOption.HEXAGON -> IconShape.HEXAGON
}
