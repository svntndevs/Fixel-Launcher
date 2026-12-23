package com.example.model

import androidx.annotation.DrawableRes

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isSystemApp: Boolean = false,
    val lastUpdateTimeMillis: Long = 0L
) {
    val componentKey: String get() = "$packageName/$activityName"
}

data class AppShortcutItem(
    val id: String,
    val shortLabel: String,
    val longLabel: String,
    val packageName: String
)

sealed interface HomeItem {
    val id: String
    val page: Int
    val cellIndex: Int
}

data class HomeAppItem(
    override val id: String,
    val componentKey: String,
    override val page: Int,
    override val cellIndex: Int
) : HomeItem

data class HomeFolderItem(
    override val id: String,
    val title: String,
    val appComponentKeys: List<String>,
    override val page: Int,
    override val cellIndex: Int
) : HomeItem

data class HomeWidgetItem(
    override val id: String,
    val widgetType: WidgetType,
    override val page: Int,
    override val cellIndex: Int,
    val spanCols: Int = 2,
    val spanRows: Int = 2
) : HomeItem

data class HomeExternalWidgetItem(
    override val id: String,
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    override val page: Int,
    override val cellIndex: Int,
    val spanCols: Int = 2,
    val spanRows: Int = 2
) : HomeItem

data class ExternalWidgetProviderInfo(
    val providerPackage: String,
    val providerClass: String,
    val appLabel: String,
    val widgetLabel: String,
    val description: String,
    val spanCols: Int,
    val spanRows: Int,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val needsConfigure: Boolean,
    val reconfigurable: Boolean
) {
    val providerKey: String get() = "$providerPackage/$providerClass"
}

data class ExternalWidgetGroup(
    val packageName: String,
    val appLabel: String,
    val widgets: List<ExternalWidgetProviderInfo>
)

enum class WidgetType(
    val displayName: String,
    val description: String,
    val defaultSpanCols: Int,
    val defaultSpanRows: Int
) {
    WEATHER(
        displayName = "Weather",
        description = "Current conditions, high/low, wind, humidity & forecast strip",
        defaultSpanCols = 4,
        defaultSpanRows = 3
    ),
    CALENDAR(
        displayName = "Calendar",
        description = "Interactive monthly calendar with Google Calendar sync & events",
        defaultSpanCols = 4,
        defaultSpanRows = 3
    ),
    DIGITAL_CLOCK(
        displayName = "Digital Clock",
        description = "Minimalist digital clock with 5 presets, live weather & timer",
        defaultSpanCols = 4,
        defaultSpanRows = 2
    ),
    WALLPAPER_CHANGER(
        displayName = "Wallpaper Changer",
        description = "Tap to apply a random home wallpaper from your folder",
        defaultSpanCols = 1,
        defaultSpanRows = 1
    )
}

data class GridSize(
    val columns: Int = 6,
    val rows: Int = 6
) {
    val displayName: String get() = "${columns}×${rows}"

    companion object {
        const val MIN_COLS = 3
        const val MAX_COLS = 7
        const val MIN_ROWS = 3
        const val MAX_ROWS = 8

        val GRID_4X4 = GridSize(4, 4)
        val GRID_4X5 = GridSize(4, 5)
        val GRID_4X6 = GridSize(4, 6)
        val GRID_5X5 = GridSize(5, 5)
        val GRID_5X6 = GridSize(5, 6)
        val GRID_6X6 = GridSize(6, 6)
        val GRID_6X7 = GridSize(6, 7)

        val PRESETS = listOf(
            GRID_4X4,
            GRID_4X5,
            GRID_4X6,
            GRID_5X5,
            GRID_5X6,
            GRID_6X6,
            GRID_6X7
        )

        fun clamped(columns: Int, rows: Int): GridSize = GridSize(
            columns = columns.coerceIn(MIN_COLS, MAX_COLS),
            rows = rows.coerceIn(MIN_ROWS, MAX_ROWS)
        )

        fun parse(raw: String?): GridSize? {
            if (raw.isNullOrBlank()) return null
            val normalized = raw.trim().uppercase()
                .removePrefix("GRID_")
                .replace("×", "X")
            val parts = normalized.split("X")
            if (parts.size == 2) {
                val c = parts[0].toIntOrNull()
                val r = parts[1].toIntOrNull()
                if (c != null && r != null) {
                    return clamped(c, r)
                }
            }
            return null
        }
    }
}

enum class IconShapeOption(val displayName: String) {
    SYSTEM("System"),
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded"),
    TEARDROP("Teardrop"),
    PEBBLE("Pebble"),
    HEXAGON("Hexagon")
}

enum class BuiltInIconPack(
    val id: String,
    val displayName: String,
    val description: String
) {
    SYSTEM("builtin:system", "System Default", "Original app icons"),
    PIXEL_CLASSIC("builtin:pixel_classic", "Pixel Classic", "Clean Pixel adaptive framing"),
    MONOCHROME_INK("builtin:monochrome_ink", "Monochrome Ink", "High-contrast ink glyphs"),
    PASTEL_PILLOW("builtin:pastel_pillow", "Soft Pastel", "Airy pastel-tinted backdrop"),
    OBSIDIAN_GLASS("builtin:obsidian_glass", "Obsidian Glass", "Dark frosted icon surface")
}

data class IconPackInfo(
    val id: String,
    val label: String,
    val description: String = "",
    val packageName: String? = null,
    val builtIn: BuiltInIconPack? = null
)

enum class AdaptiveIconColorStyle(val displayName: String) {
    WALLPAPER_TONAL("Match wallpaper"),
    VIBRANT_PIXEL("Vibrant Pixel"),
    MONOCHROME("Monochrome")
}

enum class SwipeDownAction(val displayName: String, val lawnchairKey: String) {
    NONE("Do nothing", "none"),
    SEARCH("Open App Search", "search"),
    NOTIFICATIONS("Open Notifications & Quick Settings", "notifications")
}

enum class TwoFingerSwipeAction(val displayName: String, val shortLabel: String) {
    CIRCLE_TO_SEARCH("Circle to Search", "Circle to Search"),
    GOOGLE_LENS("Google Lens over screen", "Lens"),
    TRANSLATE("Translate screen", "Translate"),
    NONE("Do nothing", "Off")
}

enum class FeedTopic(val displayName: String, val rssTopicCode: String?) {
    TOP_STORIES("For you", null),
    TECHNOLOGY("Technology", "TECHNOLOGY"),
    SCIENCE("Science", "SCIENCE"),
    BUSINESS("Business", "BUSINESS"),
    ENTERTAINMENT("Entertainment", "ENTERTAINMENT"),
    SPORTS("Sports", "SPORTS")
}

data class FeedArticle(
    val id: String,
    val title: String,
    val source: String,
    val publishedAt: String,
    val link: String,
    val topic: FeedTopic,
    val snippet: String = "",
    val imageUrl: String? = null,
    val sourceDomain: String? = null,
    val customTopicLabel: String? = null
)

data class DailyWeatherForecast(
    val dateIso: String,
    val dayLabel: String,
    val weatherCode: Int,
    val conditionLabel: String,
    val tempMaxF: Int,
    val tempMinF: Int
)

data class HourlyWeatherSlot(
    val label: String,
    val weatherCode: Int,
    val tempF: Int,
    val precipitationChancePercent: Int = 0
)

data class WeatherForecastState(
    val locationName: String = "Local Weather",
    val currentTempF: Int? = null,
    val currentWeatherCode: Int = 0,
    val conditionLabel: String = "",
    val humidityPercent: Int? = null,
    val windSpeedKmh: Int? = null,
    val precipitationChancePercent: Int? = null,
    val hourlyForecasts: List<HourlyWeatherSlot> = emptyList(),
    val dailyForecasts: List<DailyWeatherForecast> = emptyList(),
    val isLoading: Boolean = false
)

data class CalendarEventItem(
    val id: String,
    val dateIso: String,
    val timeLabel: String,
    val title: String,
    val accentIsGreen: Boolean = false,
    val isSynced: Boolean = false
)

data class GoogleAccountState(
    val email: String? = null,
    val displayName: String? = null,
    val photoUrl: String? = null
) {
    val isConnected: Boolean get() = !email.isNullOrBlank()
    val accountKey: String get() = email?.lowercase()?.trim().orEmpty().ifEmpty { "guest" }
}

enum class WallpaperPaletteSeed {
    BLOOM_BLUE,
    MINERAL_SAGE,
    ECLIPSE_VIOLET,
    DYNAMIC_SYSTEM
}

data class WallpaperPreset(
    val id: String,
    val name: String,
    @DrawableRes val drawableRes: Int,
    val isDark: Boolean,
    val seed: WallpaperPaletteSeed
)

data class LauncherSettings(
    val gridSize: GridSize = GridSize.GRID_6X6,
    val drawerColumns: Int = 6,
    val iconScale: Float = 1.0f,
    val selectedIconPackId: String = BuiltInIconPack.SYSTEM.id,
    val iconShape: IconShapeOption = IconShapeOption.CIRCLE,
    val themedIconsEnabled: Boolean = false,
    val themedIconsInDrawer: Boolean = true,
    val adaptiveColorStyle: AdaptiveIconColorStyle = AdaptiveIconColorStyle.WALLPAPER_TONAL,
    val labelTextScale: Float = 1.0f,
    val twoLineLabels: Boolean = false,
    val showDock: Boolean = true,
    val showDockSearchBar: Boolean = true,
    val showSuggestions: Boolean = true,
    val showAtAGlance: Boolean = false,
    val showGoogleFeed: Boolean = true,
    val showHomeLabels: Boolean = true,
    val showDrawerLabels: Boolean = true,
    val lockHomeLayout: Boolean = false,
    val swipeDownAction: SwipeDownAction = SwipeDownAction.NOTIFICATIONS,
    val twoFingerSwipeAction: TwoFingerSwipeAction = TwoFingerSwipeAction.NONE,
    val showBottomLensShortcut: Boolean = true,
    val selectedWallpaperId: String = "wallpaper_fixel_default",
    val customWallpaperUri: String? = null,
    val wallpaperFolderTreeUri: String? = null,
    val wallpaperFolderName: String? = null,
    val wallpaperFolderImageUris: List<String> = emptyList(),
    val wallpaperAutoRotateEnabled: Boolean = false,
    val wallpaperRotationIntervalHours: Int = 1,
    val lastRotatedWallpaperUri: String? = null,
    val lastRotatedWallpaperIndex: Int = -1,
    val wallpaperRotationError: String? = null,
    val quickNoteText: String = "Tap to jot a quick note on your Fixel Home...",
    val hiddenApps: Set<String> = emptySet(),
    val connectedGoogleEmail: String? = null,
    val connectedGoogleName: String? = null,
    val connectedGooglePhotoUrl: String? = null,
    val feedTopics: Set<FeedTopic> = setOf(FeedTopic.TOP_STORIES, FeedTopic.TECHNOLOGY),
    val customFeedTopics: List<String> = listOf("Anime"),
    val selectedCustomFeedTopics: Set<String> = emptySet(),
    val savedArticleLinks: Set<String> = emptySet(),
    val clockShowWeather: Boolean = true,
    val clockShowDate: Boolean = true,
    val clockShowSeconds: Boolean = false,
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val googleCalendarSyncEnabled: Boolean = false
)

data class BatteryStatus(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false
)
