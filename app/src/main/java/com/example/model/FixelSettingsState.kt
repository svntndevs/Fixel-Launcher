package com.example.model

object FixelRoute {
    const val MAIN_SETTINGS = "main_settings"
    const val HOME_SCREEN = "home_screen"
    const val DOCK_SETTINGS = "dock_settings"
    const val ICON_SETTINGS = "icon_settings"
    const val TEXT_SETTINGS = "text_settings"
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
    const val PERMISSIONS = "permissions"
    const val ABOUT = "about"
}

enum class TemperatureUnit(val displayName: String, val symbol: String) {
    CELSIUS("Celsius (°C)", "°C"),
    FAHRENHEIT("Fahrenheit (°F)", "°F")
}

fun convertTemperatureFromFahrenheit(tempF: Int, unit: TemperatureUnit): Int = when (unit) {
    TemperatureUnit.CELSIUS -> kotlin.math.round((tempF - 32) * 5.0 / 9.0).toInt()
    TemperatureUnit.FAHRENHEIT -> tempF
}

fun formatTemperature(
    tempF: Int,
    unit: TemperatureUnit,
    includeScaleLetter: Boolean = true
): String {
    val converted = convertTemperatureFromFahrenheit(tempF, unit)
    return if (includeScaleLetter) "$converted${unit.symbol}" else "$converted°"
}

enum class ThemeMode(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System default")
}

enum class IconShape(val displayName: String) {
    SYSTEM("System"),
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded square"),
    TEARDROP("Teardrop"),
    HEXAGON("Hexagon")
}

enum class DoubleTapScreenOffMode(val displayName: String, val description: String) {
    INSTANT_LOCK("Instant Lock", "Lock screen immediately via Device Admin or Accessibility"),
    AUTO_SLEEP("Auto Sleep", "Let system display timeout turn off screen cleanly")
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

enum class FolderBackgroundMode(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

enum class FolderShape(val displayName: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded square"),
    SQUARE("Square"),
    ROUNDED_RECTANGLE("Rounded rectangle")
}

enum class HomePageTransition(val displayName: String) {
    PIXEL_GLIDE("Pixel Glide"),
    DEPTH_STACK("Depth Stack"),
    FADE("Fade"),
    NONE("None")
}

enum class AppLaunchAnimation(val displayName: String) {
    ICON_MORPH("Icon Morph"),
    SLIDE_UP("Slide Up"),
    FADE_SCALE("Fade Scale")
}

val ANIMATION_SPEED_OPTIONS: List<Float> = listOf(0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 0f)

fun normalizeAnimationSpeed(raw: Float): Float {
    if (raw <= 0.05f) return 0f
    return ANIMATION_SPEED_OPTIONS
        .filter { it > 0f }
        .minByOrNull { kotlin.math.abs(it - raw) }
        ?: 1.0f
}

fun formatAnimationSpeedLabel(speed: Float): String = when {
    speed <= 0.05f -> "Off"
    kotlin.math.abs(speed - 0.5f) < 0.05f -> "0.5x"
    kotlin.math.abs(speed - 1.0f) < 0.05f -> "1.0x"
    kotlin.math.abs(speed - 1.5f) < 0.05f -> "1.5x"
    kotlin.math.abs(speed - 2.0f) < 0.05f -> "2.0x"
    kotlin.math.abs(speed - 2.5f) < 0.05f -> "2.5x"
    else -> "${speed}x"
}

fun animationSpeedDescription(speed: Float): String = when {
    speed <= 0.05f -> "No animations"
    kotlin.math.abs(speed - 0.5f) < 0.05f -> "Slow / Cinematic"
    kotlin.math.abs(speed - 1.0f) < 0.05f -> "Normal (Default)"
    kotlin.math.abs(speed - 1.5f) < 0.05f -> "Fast"
    kotlin.math.abs(speed - 2.0f) < 0.05f -> "Ultra Fast"
    kotlin.math.abs(speed - 2.5f) < 0.05f -> "Instant Snap"
    else -> "Custom"
}

fun scaledDurationMillis(baseMs: Int, speed: Float): Int {
    if (speed <= 0.05f) return 0
    return (baseMs / speed).toInt().coerceAtLeast(1)
}

fun scaledStiffness(baseStiffness: Float, speed: Float): Float {
    if (speed <= 0.05f) return 100_000f
    return (baseStiffness * speed).coerceIn(180f, 10_000f)
}

enum class WidgetAccentColor(
    val displayName: String,
    val primaryHex: Long,
    val secondaryHex: Long
) {
    THEME_ICONS("ThemeIcons", 0xFF4ADE80L, 0xFF60A5FAL),
    FIXEL_DUO("Fixel Duo", 0xFF2979FFL, 0xFF22C55EL),
    COBALT("Cobalt", 0xFF3B82F6L, 0xFF93C5FDL),
    EMERALD("Emerald", 0xFF10B981L, 0xFF6EE7B7L),
    CORAL("Coral", 0xFFF43F5EL, 0xFFFDA4AFL),
    AMBER("Amber", 0xFFF59E0BL, 0xFFFCD34DL),
    VIOLET("Violet", 0xFF8B5CF6L, 0xFFC4B5FDL),
    CYAN("Cyan", 0xFF06B6D4L, 0xFF67E8F9L),
    WHITE("Monochrome", 0xFFF9FAFBL, 0xFFD1D5DBL)
}

enum class ClockTextAccentColor(
    val displayName: String,
    val colorHex: Long?
) {
    AUTO("Adaptive", null),
    THEME_ICONS("ThemeIcons", null),
    EMERALD("Emerald", 0xFF22C55EL),
    COBALT("Cobalt", 0xFF3B82F6L),
    CYAN("Cyan", 0xFF38BDF8L),
    CORAL("Coral", 0xFFF43F5EL),
    AMBER("Amber", 0xFFF59E0BL),
    VIOLET("Violet", 0xFF8B5CF6L),
    MINT("Mint", 0xFF34D399L),
    WHITE("White", 0xFFFFFFFFL),
    CHARCOAL("Charcoal", 0xFF1F2329L)
}

data class BuiltInWidgetStyleConfig(
    val backgroundOpacity: Float = 0.0f,
    val accentColor: WidgetAccentColor = WidgetAccentColor.THEME_ICONS,
    val tapAppComponentKey: String? = null
)

data class FixelSettingsState(
    // Home Screen & Desktop Grid
    val gridColumns: Int = 6,
    val gridRows: Int = 6,
    val homeIconSizeDp: Float = 56f,
    val showHomeLabels: Boolean = true,
    val dockEnabled: Boolean = true,
    val dockIconCount: Int = 6,
    val dockIconSizeDp: Float = 54f,
    val showDockLabels: Boolean = false,
    val dockSpacingDp: Float = 6f,
    val dockHorizontalPaddingDp: Float = 14f,
    val dockVerticalPaddingDp: Float = 4f,
    val searchBarPosition: SearchBarPosition = SearchBarPosition.BOTTOM_DOCK,
    val horizontalPaddingDp: Float = 14f,
    val verticalPaddingDp: Float = 10f,
    val infiniteScrolling: Boolean = false,
    val lockHomeScreen: Boolean = false,
    val editMode: Boolean = false,

    // Appearance, Text & Icon Packs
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
    val iconShape: IconShape = IconShape.CIRCLE,
    val adaptiveIcons: Boolean = true,
    val monochromeThemedIcons: Boolean = false,
    val perAppIconPackOverrides: Map<String, String> = emptyMap(),
    val fontFamilyName: String = "Inter",
    val textScale: Float = 1.0f,
    val animationScale: Float = 1.0f,
    val homePageTransition: HomePageTransition = HomePageTransition.PIXEL_GLIDE,
    val appLaunchAnimation: AppLaunchAnimation = AppLaunchAnimation.ICON_MORPH,
    val wallpaperZoomEnabled: Boolean = true,
    val wallpaperDarkenEnabled: Boolean = false,
    val wallpaperDarkTransparency: Float = 0.35f,
    val cardTransparency: Float = 0.96f,

    // App Drawer
    val drawerLayout: DrawerLayout = DrawerLayout.VERTICAL,
    val drawerColumns: Int = 6,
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
    val doubleTapAction: String = "Toggle Search",
    val doubleTapScreenOffMode: DoubleTapScreenOffMode = DoubleTapScreenOffMode.AUTO_SLEEP,
    val twoFingerSwipeAction: String = "Toggle Search",
    val pinchInAction: String = "Open Overview",
    val pinchOutAction: String = "Toggle Labels",
    val longPressAction: String = "Edit Home Screen",
    val homeButtonAction: String = "Go to Default Home",
    val gestureSensitivity: Float = 0.75f,
    val hapticFeedback: Boolean = true,
    val hyperOsGestureNavAssist: Boolean = false,
    val showBottomNavigationPill: Boolean = false,

    // Folders
    val folderStyle: String = "Material Card",
    val folderBackgroundMode: FolderBackgroundMode = FolderBackgroundMode.SYSTEM,
    val folderShape: FolderShape = FolderShape.CIRCLE,
    val folderCornerRadiusDp: Float = 44f,
    val folderBackgroundHex: Long = 0xFFEFF5F0L,
    val folderTransparency: Float = 0.92f,
    val folderColumns: Int = 4,
    val folderRows: Int = 4,
    val folderIconSizeDp: Float = 44f,
    val showFolderLabels: Boolean = true,
    val folderPreviewCount: Int = 4,
    val folderFullScreen: Boolean = true,
    val folderOpenAnimation: String = "Scale & Fade",
    val folderCustomTitle: String = "Essentials",

    // Widgets & Weather
    val widgetResizeEnabled: Boolean = true,
    val widgetHorizontalMarginDp: Float = 8f,
    val widgetVerticalMarginDp: Float = 8f,
    val widgetCornerRadiusDp: Float = 24f,
    val widgetBackgroundOpacity: Float = 0.0f,
    val widgetAccentColor: WidgetAccentColor = WidgetAccentColor.THEME_ICONS,
    val widgetStylesByType: Map<WidgetType, BuiltInWidgetStyleConfig> = emptyMap(),
    val calendarDatesOnly: Boolean = true,
    val clockPreset: String = "CONDENSED_DATE_SLIM_BAR",
    val clockFontFamily: String = "Big Shoulders",
    val clockSizeScale: Float = 1.0f,
    val clockSubheaderSizeScale: Float = 1.0f,
    val clockHeaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    val clockSubheaderColor: ClockTextAccentColor = ClockTextAccentColor.AUTO,
    val clockUse24Hour: Boolean = false,
    val clockShowClock: Boolean = true,
    val clockShowStatusDot: Boolean = true,
    val clockShowSlimBar: Boolean = true,
    val clockShowTimer: Boolean = true,
    val clockTimerDurationSec: Int = 300,
    val clockTimerEndEpochMs: Long = 0L,
    val clockTimerPausedRemainingSec: Int = -1,
    val allowWidgetOverlap: Boolean = false,
    val snapToGrid: Boolean = true,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val weatherUseCustomLocation: Boolean = false,
    val weatherCustomCityName: String = "",
    val weatherCustomLatitude: Double = 0.0,
    val weatherCustomLongitude: Double = 0.0,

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
) {
    fun defaultStyleForWidget(widgetType: WidgetType): BuiltInWidgetStyleConfig =
        when (widgetType) {
            WidgetType.CALENDAR -> BuiltInWidgetStyleConfig(
                backgroundOpacity = 0.70f,
                accentColor = widgetAccentColor
            )
            else -> BuiltInWidgetStyleConfig(
                backgroundOpacity = widgetBackgroundOpacity,
                accentColor = widgetAccentColor
            )
        }

    fun styleForWidget(widgetType: WidgetType): BuiltInWidgetStyleConfig =
        widgetStylesByType[widgetType] ?: defaultStyleForWidget(widgetType)

    fun withWidgetStyle(
        widgetType: WidgetType,
        transform: (BuiltInWidgetStyleConfig) -> BuiltInWidgetStyleConfig
    ): FixelSettingsState {
        val next = transform(styleForWidget(widgetType))
        val clamped = BuiltInWidgetStyleConfig(
            backgroundOpacity = next.backgroundOpacity.coerceIn(0f, 1f),
            accentColor = next.accentColor,
            tapAppComponentKey = next.tapAppComponentKey?.takeIf { it.isNotBlank() }
        )
        return copy(widgetStylesByType = widgetStylesByType + (widgetType to clamped))
    }
}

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

const val CUSTOM_ICON_DRAWABLE_PREFIX = "drawable:"

fun encodeCustomDrawableOverride(packPackage: String, drawableName: String): String =
    "$CUSTOM_ICON_DRAWABLE_PREFIX$packPackage:$drawableName"

fun parseCustomDrawableOverride(iconPackId: String?): Pair<String, String>? {
    if (iconPackId.isNullOrBlank() || !iconPackId.startsWith(CUSTOM_ICON_DRAWABLE_PREFIX)) return null
    val rest = iconPackId.removePrefix(CUSTOM_ICON_DRAWABLE_PREFIX)
    val sep = rest.indexOf(':')
    if (sep <= 0 || sep >= rest.lastIndex) return null
    val pkg = rest.substring(0, sep).trim()
    val drawable = rest.substring(sep + 1).trim()
    if (pkg.isEmpty() || drawable.isEmpty()) return null
    return pkg to drawable
}

fun iconPackDisplayName(packId: String, availableExternalPacks: List<IconPackInfo> = emptyList()): String {
    val customOverride = parseCustomDrawableOverride(packId)
    if (customOverride != null) {
        val packLabel = availableExternalPacks.find {
            it.id == customOverride.first || it.packageName == customOverride.first
        }?.label ?: customOverride.first
        val cleanIcon = customOverride.second.replace('_', ' ').trim()
        return "$packLabel ($cleanIcon)"
    }
    return FIXEL_BUILTIN_ICON_PACKS.find { it.id == packId }?.title
        ?: availableExternalPacks.find { it.id == packId }?.label
        ?: when (packId) {
            BuiltInIconPack.SYSTEM.id -> "System default"
            BuiltInIconPack.PIXEL_CLASSIC.id -> "Fixel Adaptive"
            BuiltInIconPack.MONOCHROME_INK.id -> "Lawnicons"
            BuiltInIconPack.PASTEL_PILLOW.id -> "Delta Minimal"
            BuiltInIconPack.OBSIDIAN_GLASS.id -> "Borealis"
            else -> packId
        }
}

fun IconShape.toLegacyShapeOption(): IconShapeOption = when (this) {
    IconShape.SYSTEM -> IconShapeOption.SYSTEM
    IconShape.CIRCLE -> IconShapeOption.CIRCLE
    IconShape.SQUIRCLE -> IconShapeOption.SQUIRCLE
    IconShape.ROUNDED_SQUARE -> IconShapeOption.ROUNDED_SQUARE
    IconShape.TEARDROP -> IconShapeOption.TEARDROP
    IconShape.HEXAGON -> IconShapeOption.HEXAGON
}

fun IconShapeOption.toFixelShape(): IconShape = when (this) {
    IconShapeOption.SYSTEM -> IconShape.SYSTEM
    IconShapeOption.CIRCLE -> IconShape.CIRCLE
    IconShapeOption.SQUIRCLE, IconShapeOption.PEBBLE -> IconShape.SQUIRCLE
    IconShapeOption.ROUNDED_SQUARE -> IconShape.ROUNDED_SQUARE
    IconShapeOption.TEARDROP -> IconShape.TEARDROP
    IconShapeOption.HEXAGON -> IconShape.HEXAGON
}
