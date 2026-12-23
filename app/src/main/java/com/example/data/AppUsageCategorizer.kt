package com.example.data

import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.model.AppInfo
import com.example.model.HomeFolderItem
import java.util.UUID

enum class StarterAppCategory(val title: String) {
    SOCIAL("Social"),
    MEDIA("Media"),
    TOOLS("Tools"),
    LIFESTYLE("Lifestyle")
}

data class AppUsageMetrics(
    val totalTimeInForegroundMs: Long = 0L,
    val lastTimeUsedMs: Long = 0L,
    val androidLaunchCount: Int = 0
)

object AppUsageCategorizer {
    private const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L
    const val MAX_APPS_PER_STARTER_FOLDER = 9

    private val CORE_POPULAR_HINTS = listOf(
        "whatsapp", "instagram", "facebook", "tiktok", "telegram", "discord",
        "youtube", "spotify", "netflix", "chrome", "gmail", "maps",
        "messaging", "messages", "dialer", "phone", "camera", "photos",
        "gallery", "calendar", "play", "vending"
    )

    private val SOCIAL_KEYWORDS = listOf(
        "whatsapp", "telegram", "messenger", "discord", "instagram", "tiktok",
        "musically", "facebook", "katana", "twitter", "x.com", "reddit", "threads",
        "snapchat", "wechat", "tencent.mm", "line", "viber", "signal", "skype",
        "slack", "teams", "zoom", "meet", "messaging", "messages", "mms", "sms",
        "dialer", "phone", "contacts", "telecom", "gmail", "outlook", "email",
        "mail", "yahoo", "spark", "qq", "weibo", "xiaohongshu", "linkedin", "pinterest"
    )

    private val MEDIA_KEYWORDS = listOf(
        "youtube", "newpipe", "spotify", "netflix", "disney", "primevideo", "hulu",
        "twitch", "bilibili", "iqiyi", "music", "audio", "podcast", "soundcloud",
        "gallery", "photos", "camera", "opencamera", "video", "vlc", "mxtech",
        "plex", "game", "roblox", "minecraft", "genshin", "steam", "pubg",
        "mobilelegends", "clash", "mihoyo", "supercell", "taptap", "album", "quickpic"
    )

    private val TOOLS_KEYWORDS = listOf(
        "chrome", "browser", "webview", "internet", "firefox", "edge", "brave",
        "opera", "duckduckgo", "drive", "docs", "sheets", "slides", "office",
        "word", "excel", "notion", "obsidian", "keep", "notes", "calendar",
        "clock", "alarm", "calculator", "files", "explorer", "filemanager",
        "translate", "maps", "waze", "navigation", "settings", "assistant",
        "gemini", "chatgpt", "openai", "claude", "vending", "recorder",
        "scanner", "authenticator", "1password", "bitwarden"
    )

    private val LIFESTYLE_KEYWORDS = listOf(
        "news", "weather", "amazon", "shopee", "lazada", "ebay", "shein", "temu",
        "uber", "grab", "lyft", "airbnb", "booking", "trip", "food", "doordash",
        "ubereats", "starbucks", "health", "fitness", "strava", "nike", "kindle",
        "audible", "duolingo", "bank", "wallet", "paypal", "gcash", "alipay",
        "finance", "trading", "coinbase", "shop", "store"
    )

    fun queryAndroidUsageMetrics(context: Context): Map<String, AppUsageMetrics> {
        if (!FixelPermissionsHelper.hasUsageStatsPermission(context)) {
            return emptyMap()
        }
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return@runCatching emptyMap()
            val end = System.currentTimeMillis()
            val start = (end - THIRTY_DAYS_MS).coerceAtLeast(0L)
            val rawStats = usm.queryUsageStats(UsageStatsManager.INTERVAL_MONTHLY, start, end)
                .orEmpty()
                .ifEmpty {
                    usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, start, end).orEmpty()
                }
            val aggregated = linkedMapOf<String, AppUsageMetrics>()
            rawStats.forEach { stat ->
                val pkg = stat.packageName ?: return@forEach
                val fgTime = stat.totalTimeInForeground.coerceAtLeast(0L)
                val lastUsed = stat.lastTimeUsed.coerceAtLeast(0L)
                val launchCount = readAndroidUsageLaunchCount(stat)
                if (fgTime == 0L && lastUsed == 0L && launchCount == 0) return@forEach
                val prev = aggregated[pkg]
                aggregated[pkg] = if (prev == null) {
                    AppUsageMetrics(
                        totalTimeInForegroundMs = fgTime,
                        lastTimeUsedMs = lastUsed,
                        androidLaunchCount = launchCount
                    )
                } else {
                    AppUsageMetrics(
                        totalTimeInForegroundMs = prev.totalTimeInForegroundMs + fgTime,
                        lastTimeUsedMs = maxOf(prev.lastTimeUsedMs, lastUsed),
                        androidLaunchCount = prev.androidLaunchCount + launchCount
                    )
                }
            }
            aggregated
        }.getOrDefault(emptyMap())
    }

    private fun readAndroidUsageLaunchCount(stat: UsageStats): Int {
        return runCatching {
            val field = UsageStats::class.java.getDeclaredField("mLaunchCount")
            field.isAccessible = true
            (field.getInt(stat)).coerceAtLeast(0)
        }.getOrDefault(0)
    }

    fun resolveAppCategory(
        context: Context,
        app: AppInfo
    ): StarterAppCategory {
        val pkg = app.packageName.lowercase()
        val label = app.label.lowercase()

        fun matchesAny(keywords: List<String>): Boolean =
            keywords.any { kw -> pkg.contains(kw) || label.contains(kw) }

        val androidCategory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                context.packageManager.getApplicationInfo(app.packageName, 0).category
            }.getOrDefault(ApplicationInfo.CATEGORY_UNDEFINED)
        } else {
            ApplicationInfo.CATEGORY_UNDEFINED
        }

        // Prefer explicit Android O+ category when defined cleanly
        when (androidCategory) {
            ApplicationInfo.CATEGORY_SOCIAL -> return StarterAppCategory.SOCIAL
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_IMAGE,
            ApplicationInfo.CATEGORY_GAME -> return StarterAppCategory.MEDIA
            ApplicationInfo.CATEGORY_PRODUCTIVITY,
            ApplicationInfo.CATEGORY_MAPS -> return StarterAppCategory.TOOLS
            ApplicationInfo.CATEGORY_NEWS -> return StarterAppCategory.LIFESTYLE
        }

        // Fallback keyword matching when Android category is CATEGORY_UNDEFINED
        return when {
            matchesAny(SOCIAL_KEYWORDS) -> StarterAppCategory.SOCIAL
            matchesAny(MEDIA_KEYWORDS) -> StarterAppCategory.MEDIA
            matchesAny(TOOLS_KEYWORDS) -> StarterAppCategory.TOOLS
            matchesAny(LIFESTYLE_KEYWORDS) -> StarterAppCategory.LIFESTYLE
            else -> StarterAppCategory.LIFESTYLE
        }
    }

    fun rankAppsByUsage(
        installedApps: List<AppInfo>,
        launchCounts: Map<String, Int>,
        androidUsageByPackage: Map<String, AppUsageMetrics>
    ): List<AppInfo> {
        fun corePopularityScore(app: AppInfo): Int {
            val pkg = app.packageName.lowercase()
            val lbl = app.label.lowercase()
            return if (CORE_POPULAR_HINTS.any { pkg.contains(it) || lbl.contains(it) }) 1 else 0
        }

        fun usageScoreMs(app: AppInfo): Long {
            val metrics = androidUsageByPackage[app.packageName]
            val launcherLaunches = (launchCounts[app.componentKey] ?: 0).coerceAtLeast(0).toLong()
            val androidLaunches = (metrics?.androidLaunchCount ?: 0).coerceAtLeast(0).toLong()
            val fgMs = (metrics?.totalTimeInForegroundMs ?: 0L).coerceAtLeast(0L)
            return fgMs + (launcherLaunches * 120_000L) + (androidLaunches * 60_000L)
        }

        fun lastUsedScoreMs(app: AppInfo): Long {
            val metrics = androidUsageByPackage[app.packageName]
            return metrics?.lastTimeUsedMs ?: 0L
        }

        return installedApps.sortedWith(
            compareByDescending<AppInfo> { usageScoreMs(it) }
                .thenByDescending { lastUsedScoreMs(it) }
                .thenByDescending { if (it.isSystemApp) 0 else 1 }
                .thenByDescending { corePopularityScore(it) }
                .thenByDescending { it.lastUpdateTimeMillis }
                .thenBy { it.label.lowercase() }
        )
    }

    fun buildStarterCategoryFolders(
        context: Context,
        installedApps: List<AppInfo>,
        launchCounts: Map<String, Int>,
        androidUsageByPackage: Map<String, AppUsageMetrics>,
        startCellIndex: Int,
        page: Int = 0,
        maxAppsPerFolder: Int = MAX_APPS_PER_STARTER_FOLDER
    ): List<HomeFolderItem> {
        if (installedApps.isEmpty()) return emptyList()

        val rankedApps = rankAppsByUsage(
            installedApps = installedApps,
            launchCounts = launchCounts,
            androidUsageByPackage = androidUsageByPackage
        )

        val buckets = StarterAppCategory.entries.associateWith { mutableListOf<AppInfo>() }
        val overflowPool = mutableListOf<AppInfo>()

        rankedApps.forEach { app ->
            val category = resolveAppCategory(context, app)
            val bucket = buckets.getValue(category)
            if (bucket.size < maxAppsPerFolder) {
                bucket.add(app)
            } else {
                overflowPool.add(app)
            }
        }

        // Guarantee all 4 category folders are populated whenever at least 4 apps exist
        if (rankedApps.size >= StarterAppCategory.entries.size) {
            for (category in StarterAppCategory.entries) {
                val targetBucket = buckets.getValue(category)
                if (targetBucket.isEmpty()) {
                    val spare = overflowPool.firstOrNull()
                    if (spare != null) {
                        overflowPool.remove(spare)
                        targetBucket.add(spare)
                    } else {
                        val donor = StarterAppCategory.entries
                            .map { buckets.getValue(it) }
                            .filter { it.size > 1 }
                            .maxByOrNull { it.size }
                        if (donor != null && donor.isNotEmpty()) {
                            targetBucket.add(donor.removeAt(donor.lastIndex))
                        }
                    }
                }
            }
        }

        val nonEmptyCategories = StarterAppCategory.entries.filter { buckets.getValue(it).isNotEmpty() }
        return nonEmptyCategories.mapIndexed { idx, category ->
            HomeFolderItem(
                id = UUID.randomUUID().toString(),
                title = category.title,
                appComponentKeys = buckets.getValue(category).map { it.componentKey },
                page = page,
                cellIndex = startCellIndex + idx
            )
        }
    }
}
