package com.example.data

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Process
import android.os.UserManager
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.View
import androidx.core.content.FileProvider
import com.example.R
import com.example.model.AppInfo
import com.example.model.AppLaunchAnimation
import com.example.model.AppShortcutItem
import com.example.model.BatteryStatus
import com.example.model.BuiltInIconPack
import com.example.model.FIXEL_BUILTIN_ICON_PACKS
import com.example.model.IconPackInfo
import com.example.model.SearchProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import kotlin.math.roundToInt

class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    companion object {
        private val LAWNCHAIR_PACKAGES = listOf(
            "app.lawnchair",
            "app.lawnchair.play",
            "ch.deletescape.lawnchair"
        )
        private const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"
        private const val GOOGLE_LENS_PACKAGE = "com.google.ar.lens"
        private const val GOOGLE_TRANSLATE_PACKAGE = "com.google.android.apps.translate"
        private val ICON_PACK_ACTIONS = listOf(
            "org.adw.launcher.THEMES",
            "org.adw.launcher.icons.ACTION_PICK_ICON",
            "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.gau.go.launcherex.theme",
            "com.anddoes.launcher.THEME",
            "com.dlto.atom.launcher.THEME",
            "com.fede.launcher.THEME_ICONPACK",
            "app.lawnchair.icons.THEMED_ICON",
            "net.oneplus.launcher.icons.THEMED_ICON",
            "com.lge.launcher2.THEME",
            "ginlemon.smartlauncher.THEMES"
        )
    }

    suspend fun loadAvailableIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val fixelBuiltIns = FIXEL_BUILTIN_ICON_PACKS.map { meta ->
            IconPackInfo(
                id = meta.id,
                label = meta.title,
                description = meta.subtitle,
                builtIn = when (meta.id) {
                    "system_default" -> BuiltInIconPack.SYSTEM
                    "fixel_adaptive" -> BuiltInIconPack.PIXEL_CLASSIC
                    "lawnicons" -> BuiltInIconPack.MONOCHROME_INK
                    "delta_minimal" -> BuiltInIconPack.PASTEL_PILLOW
                    "borealis" -> BuiltInIconPack.OBSIDIAN_GLASS
                    else -> BuiltInIconPack.PIXEL_CLASSIC
                }
            )
        }
        val discovered = linkedMapOf<String, IconPackInfo>()

        fun registerExternalPack(pkg: String, fallbackLabel: CharSequence? = null) {
            if (pkg == context.packageName || discovered.containsKey(pkg)) return
            val appLabel = runCatching {
                val appInfo = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(appInfo).toString().trim()
            }.getOrElse {
                fallbackLabel?.toString()?.trim().orEmpty()
            }.ifEmpty { pkg }
            discovered[pkg] = IconPackInfo(
                id = pkg,
                label = appLabel,
                description = pkg,
                packageName = pkg,
                builtIn = null
            )
        }

        // 1. Query standard launcher theme intents WITHOUT MATCH_DEFAULT_ONLY
        // (most 3rd-party icon packs omit CATEGORY_DEFAULT on their theme intent filter).
        ICON_PACK_ACTIONS.forEach { action ->
            val intent = Intent(action)
            val resolvedActivities = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.queryIntentActivities(
                        intent,
                        PackageManager.ResolveInfoFlags.of(0L)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.queryIntentActivities(intent, 0)
                }
            }.getOrDefault(emptyList())
            resolvedActivities.forEach { info ->
                val pkg = info.activityInfo?.packageName ?: return@forEach
                registerExternalPack(pkg, runCatching { info.loadLabel(packageManager) }.getOrNull())
            }

            val resolvedServices = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.queryIntentServices(
                        intent,
                        PackageManager.ResolveInfoFlags.of(0L)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.queryIntentServices(intent, 0)
                }
            }.getOrDefault(emptyList())
            resolvedServices.forEach { info ->
                val pkg = info.serviceInfo?.packageName ?: return@forEach
                registerExternalPack(pkg, runCatching { info.loadLabel(packageManager) }.getOrNull())
            }
        }

        // 2. Fallback scan: launchable packages that bundle an appfilter resource (xml/raw/asset)
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val launcherInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(launcherIntent, 0)
            }
        }.getOrDefault(emptyList())
        launcherInfos
            .asSequence()
            .mapNotNull { it.activityInfo?.packageName }
            .distinct()
            .filter { it != context.packageName && !discovered.containsKey(it) }
            .forEach { pkg ->
                val hasAppFilter = runCatching {
                    val res = packageManager.getResourcesForApplication(pkg)
                    res.getIdentifier("appfilter", "xml", pkg) != 0 ||
                        res.getIdentifier("appfilter", "raw", pkg) != 0
                }.getOrDefault(false)
                if (hasAppFilter) {
                    registerExternalPack(pkg)
                }
            }

        fixelBuiltIns + discovered.values.sortedBy { it.label.lowercase() }
    }

    suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.queryIntentActivities(
                    mainIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(mainIntent, 0)
            }
        }.getOrDefault(emptyList())

        val selfPackage = context.packageName
        val merged = linkedMapOf<String, AppInfo>()

        resolveInfos
            .asSequence()
            .filter { it.activityInfo != null && it.activityInfo.packageName != selfPackage }
            .forEach { info ->
                val appInfo = info.activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val lastUpdate = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        packageManager.getPackageInfo(
                            info.activityInfo.packageName,
                            PackageManager.PackageInfoFlags.of(0)
                        ).lastUpdateTime
                    } else {
                        @Suppress("DEPRECATION")
                        packageManager.getPackageInfo(info.activityInfo.packageName, 0).lastUpdateTime
                    }
                }.getOrDefault(0L)
                val item = AppInfo(
                    packageName = info.activityInfo.packageName,
                    activityName = info.activityInfo.name,
                    label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                        .ifEmpty { info.activityInfo.packageName },
                    isSystemApp = isSystem,
                    lastUpdateTimeMillis = lastUpdate
                )
                merged[item.componentKey] = item
            }

        // Also query LauncherApps across user profiles (improves app discovery on ColorOS CN / parallel apps)
        runCatching {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
            val profiles = userManager?.userProfiles?.takeIf { it.isNotEmpty() }
                ?: listOf(Process.myUserHandle())
            profiles.forEach { profile ->
                launcherApps?.getActivityList(null, profile)?.forEach { activityInfo ->
                    val pkg = activityInfo.applicationInfo.packageName
                    if (pkg == selfPackage) return@forEach
                    val cls = activityInfo.componentName.className
                    val key = "$pkg/$cls"
                    if (!merged.containsKey(key)) {
                        val isSystem = (activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        val lastUpdate = runCatching {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                packageManager.getPackageInfo(
                                    pkg,
                                    PackageManager.PackageInfoFlags.of(0)
                                ).lastUpdateTime
                            } else {
                                @Suppress("DEPRECATION")
                                packageManager.getPackageInfo(pkg, 0).lastUpdateTime
                            }
                        }.getOrDefault(0L)
                        merged[key] = AppInfo(
                            packageName = pkg,
                            activityName = cls,
                            label = activityInfo.label?.toString()?.trim().orEmpty().ifEmpty { pkg },
                            isSystemApp = isSystem,
                            lastUpdateTimeMillis = lastUpdate
                        )
                    }
                }
            }
        }

        merged.values
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun observePackageChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    fun observeBatteryStatus(): Flow<BatteryStatus> = callbackFlow {
        fun readCurrent(): BatteryStatus {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
            val charging = bm?.isCharging ?: false
            return BatteryStatus(levelPercent = pct, isCharging = charging)
        }

        trySend(readCurrent())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent != null) {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    trySend(BatteryStatus(levelPercent = pct, isCharging = charging))
                } else {
                    trySend(readCurrent())
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    fun launchApp(
        app: AppInfo,
        sourceBounds: Rect? = null,
        hostView: View? = null,
        launchAnimation: AppLaunchAnimation = AppLaunchAnimation.ICON_MORPH,
        speedMultiplier: Float = 1.0f
    ): Boolean {
        val optionsBundle = buildLaunchOptionsBundle(
            sourceBounds = sourceBounds,
            hostView = hostView,
            launchAnimation = launchAnimation,
            speedMultiplier = speedMultiplier
        )
        return try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val component = ComponentName(app.packageName, app.activityName)
            if (launcherApps != null) {
                launcherApps.startMainActivity(component, Process.myUserHandle(), sourceBounds, optionsBundle)
                true
            } else {
                val intent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setComponent(component)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                context.startActivity(intent, optionsBundle)
                true
            }
        } catch (_: Exception) {
            try {
                val fallback = packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (fallback != null) {
                    context.startActivity(fallback, optionsBundle)
                    true
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun buildLaunchOptionsBundle(
        sourceBounds: Rect?,
        hostView: View?,
        launchAnimation: AppLaunchAnimation,
        speedMultiplier: Float
    ): android.os.Bundle? {
        if (speedMultiplier <= 0.05f) {
            return runCatching {
                ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
            }.getOrNull()
        }
        return runCatching {
            when (launchAnimation) {
                AppLaunchAnimation.ICON_MORPH -> {
                    if (hostView != null && sourceBounds != null && sourceBounds.width() > 0 && sourceBounds.height() > 0) {
                        val viewLocation = IntArray(2)
                        hostView.getLocationInWindow(viewLocation)
                        val startX = (sourceBounds.left - viewLocation[0]).coerceAtLeast(0)
                        val startY = (sourceBounds.top - viewLocation[1]).coerceAtLeast(0)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            ActivityOptions.makeClipRevealAnimation(
                                hostView,
                                startX,
                                startY,
                                sourceBounds.width().coerceAtLeast(1),
                                sourceBounds.height().coerceAtLeast(1)
                            ).toBundle()
                        } else {
                            ActivityOptions.makeScaleUpAnimation(
                                hostView,
                                startX,
                                startY,
                                sourceBounds.width().coerceAtLeast(1),
                                sourceBounds.height().coerceAtLeast(1)
                            ).toBundle()
                        }
                    } else {
                        ActivityOptions.makeCustomAnimation(
                            context,
                            R.anim.fixel_fade_scale_enter,
                            R.anim.fixel_stay_exit
                        ).toBundle()
                    }
                }
                AppLaunchAnimation.SLIDE_UP -> {
                    ActivityOptions.makeCustomAnimation(
                        context,
                        R.anim.fixel_slide_up_enter,
                        R.anim.fixel_stay_exit
                    ).toBundle()
                }
                AppLaunchAnimation.FADE_SCALE -> {
                    ActivityOptions.makeCustomAnimation(
                        context,
                        R.anim.fixel_fade_scale_enter,
                        R.anim.fixel_stay_exit
                    ).toBundle()
                }
            }
        }.getOrNull()
    }

    fun getAppShortcuts(packageName: String): List<AppShortcutItem> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        return try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                ?: return emptyList()
            if (!launcherApps.hasShortcutHostPermission()) return emptyList()
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            launcherApps.getShortcuts(query, Process.myUserHandle())
                ?.take(4)
                ?.mapNotNull { info ->
                    val shortLabel = info.shortLabel?.toString() ?: return@mapNotNull null
                    AppShortcutItem(
                        id = info.id,
                        shortLabel = shortLabel,
                        longLabel = info.longLabel?.toString() ?: shortLabel,
                        packageName = info.getPackage()
                    )
                } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                ?: return false
            launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, Process.myUserHandle())
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openUrl(url: String) {
        val cleaned = url.trim().let { raw ->
            when {
                raw.startsWith("https://", ignoreCase = true) ||
                    raw.startsWith("http://", ignoreCase = true) -> raw
                raw.startsWith("//") -> "https:$raw"
                raw.contains("://") -> raw
                else -> "https://$raw"
            }
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleaned)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestUninstall(packageName: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openWebSearch(query: String, provider: SearchProvider = SearchProvider.GOOGLE) {
        val trimmed = query.trim()
        runCatching {
            if (trimmed.isNotEmpty()) {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                openUrl(provider.searchUrlTemplate.replace("%s", encoded))
            } else {
                openUrl(provider.homeUrl)
            }
        }.onFailure {
            openUrl(provider.homeUrl)
        }
    }

    fun openVoiceSearch(): Boolean {
        return try {
            val intent = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun saveScreenBitmapAndGetUri(
        source: Bitmap,
        normalizedCrop: RectF? = null
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "lens_captures").apply { mkdirs() }
            val cutoff = System.currentTimeMillis() - 60_000L
            dir.listFiles()?.forEach { old ->
                if (old.lastModified() < cutoff) {
                    old.delete()
                }
            }

            val targetBitmap = if (normalizedCrop != null &&
                normalizedCrop.width() > 0.03f &&
                normalizedCrop.height() > 0.03f
            ) {
                val left = (normalizedCrop.left * source.width).roundToInt().coerceIn(0, source.width - 2)
                val top = (normalizedCrop.top * source.height).roundToInt().coerceIn(0, source.height - 2)
                val right = (normalizedCrop.right * source.width).roundToInt().coerceIn(left + 2, source.width)
                val bottom = (normalizedCrop.bottom * source.height).roundToInt().coerceIn(top + 2, source.height)
                Bitmap.createBitmap(source, left, top, right - left, bottom - top)
            } else {
                source
            }

            val outFile = File(dir, "capture_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { stream ->
                targetBitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
            }
            if (targetBitmap !== source) {
                targetBitmap.recycle()
            }

            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
    }

    fun openGoogleLensWithImage(imageUri: Uri?): Boolean {
        if (imageUri != null) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val candidates = queryImageSendTargets(sendIntent)
            val lensMatch = candidates.firstOrNull {
                it.packageName == GOOGLE_LENS_PACKAGE ||
                    (it.packageName == GOOGLE_APP_PACKAGE && it.className.contains("lens", ignoreCase = true))
            } ?: candidates.firstOrNull {
                it.packageName == GOOGLE_APP_PACKAGE
            }

            if (lensMatch != null) {
                val targeted = Intent(sendIntent).apply {
                    component = lensMatch
                }
                if (runCatching { context.startActivity(targeted) }.isSuccess) {
                    return true
                }
            }

            val chooser = Intent.createChooser(sendIntent, "Search screen with Google Lens").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (runCatching { context.startActivity(chooser) }.isSuccess) {
                return true
            }
        }

        return openGoogleLensAppOrWeb()
    }

    fun openGoogleLensAppOrWeb(): Boolean {
        val lensDeepLink = Intent(Intent.ACTION_VIEW, Uri.parse("google://lens")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(lensDeepLink) }.isSuccess) return true

        val lensLaunch = packageManager.getLaunchIntentForPackage(GOOGLE_LENS_PACKAGE)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (lensLaunch != null && runCatching { context.startActivity(lensLaunch) }.isSuccess) {
            return true
        }

        openUrl("https://lens.google.com/")
        return true
    }

    fun openScreenTranslate(imageUri: Uri?, textQuery: String? = null): Boolean {
        val trimmedText = textQuery?.trim().orEmpty()
        if (trimmedText.isNotEmpty()) {
            val url = "https://translate.google.com/?sl=auto&tl=en&text=${URLEncoder.encode(trimmedText, "UTF-8")}&op=translate"
            openUrl(url)
            return true
        }

        if (imageUri != null) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val candidates = queryImageSendTargets(sendIntent)
            val translateMatch = candidates.firstOrNull {
                it.packageName == GOOGLE_TRANSLATE_PACKAGE
            } ?: candidates.firstOrNull {
                it.packageName == GOOGLE_LENS_PACKAGE ||
                    (it.packageName == GOOGLE_APP_PACKAGE && it.className.contains("lens", ignoreCase = true))
            }

            if (translateMatch != null) {
                val targeted = Intent(sendIntent).apply {
                    component = translateMatch
                }
                if (runCatching { context.startActivity(targeted) }.isSuccess) {
                    return true
                }
            }

            val chooser = Intent.createChooser(sendIntent, "Translate screen region").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (runCatching { context.startActivity(chooser) }.isSuccess) {
                return true
            }
        }

        val translateLaunch = packageManager.getLaunchIntentForPackage(GOOGLE_TRANSLATE_PACKAGE)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (translateLaunch != null && runCatching { context.startActivity(translateLaunch) }.isSuccess) {
            return true
        }

        openUrl("https://translate.google.com/?op=images")
        return true
    }

    fun openSystemCircleToSearchOrAssist(): Boolean {
        val assistIntent = Intent(Intent.ACTION_ASSIST).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(assistIntent) }.isSuccess
    }

    private fun queryImageSendTargets(sendIntent: Intent): List<ComponentName> {
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                sendIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(sendIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved.mapNotNull { info ->
            val activityInfo = info.activityInfo ?: return@mapNotNull null
            ComponentName(activityInfo.packageName, activityInfo.name)
        }
    }

    fun openSettingsAction(action: String) {
        runCatching {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotificationsPanel(): Boolean {
        return runCatching {
            val statusBarService = context.getSystemService("statusbar") ?: return@runCatching false
            val statusBarManagerClass = Class.forName("android.app.StatusBarManager")
            val expandNotifications = runCatching {
                statusBarManagerClass.getMethod("expandNotificationsPanel")
            }.getOrNull()
            if (expandNotifications != null) {
                expandNotifications.invoke(statusBarService)
                true
            } else {
                val expandSettings = runCatching {
                    statusBarManagerClass.getMethod("expandSettingsPanel")
                }.getOrNull()
                if (expandSettings != null) {
                    expandSettings.invoke(statusBarService)
                    true
                } else {
                    false
                }
            }
        }.getOrDefault(false)
    }

    fun createDefaultHomeRoleIntent(): Intent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return runCatching {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                }.getOrNull()
            }
        }
        return null
    }

    fun openDefaultHomeSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            openAppInfo(context.packageName)
        }
    }

    fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolved = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun findInstalledLawnchairPackage(): String? {
        for (pkg in LAWNCHAIR_PACKAGES) {
            val found = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(pkg, 0)
                }
            }.isSuccess
            if (found) return pkg
        }
        return null
    }

    fun openLawnchairApp(pkg: String): Boolean {
        return runCatching {
            val intent = packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } ?: return false
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun sharePlainText(subject: String, text: String) {
        runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(sendIntent, subject).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
