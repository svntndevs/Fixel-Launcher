package com.example

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.data.ExternalLauncherBackupImporter
import com.example.data.FixelPermissionsHelper
import com.example.data.FixelSettingsPrefsCodec
import com.example.data.LauncherPreferencesRepository
import com.example.model.ClockTextAccentColor
import com.example.model.DoubleTapScreenOffMode
import com.example.model.FeedTopic
import com.example.model.FixelRoute
import com.example.model.FixelSettingsState
import com.example.model.HomeWidgetItem
import com.example.model.IconShape
import com.example.model.IconShapeOption
import com.example.model.LauncherSettings
import com.example.model.WidgetAccentColor
import com.example.model.WidgetType
import com.example.model.toFixelShape
import com.example.model.toLegacyShapeOption
import com.example.service.FixelScreenLockAccessibilityService
import com.example.ui.ActiveModalSheet
import com.example.ui.LauncherViewModel
import android.provider.Settings
import com.example.ui.components.FixelGestureTimings
import com.example.ui.components.SemifinalistClockPreset
import com.example.ui.components.formatTimerMmSs
import com.example.ui.components.toHomeIconVisualStyle
import com.example.ui.screens.settings.fixelRouteDisplayTitle
import com.example.ui.theme.FixelDarkBackground
import com.example.ui.theme.FixelDarkPrimary
import com.example.ui.theme.FixelDarkSecondary
import com.example.ui.theme.WallpaperColorExtractor
import com.example.ui.theme.buildWallpaperMaterialYouScheme
import com.example.data.AppIconCache
import com.example.data.AppUsageCategorizer
import com.example.data.AppUsageMetrics
import com.example.model.AdaptiveIconColorStyle
import com.example.model.AppInfo
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.robolectric.Robolectric
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FixelBehaviorUpdatesTest {

    @Test
    fun `launcher entry activity resolves in app list and main activity resolves as home`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val pm = context.packageManager

        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(context.packageName)
        }
        val launcherMatches = pm.queryIntentActivities(launcherIntent, 0)
        assertTrue(
            "Expected LauncherEntryActivity to be exposed in device app list",
            launcherMatches.any { it.activityInfo.name == LauncherEntryActivity::class.java.name }
        )

        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            setPackage(context.packageName)
        }
        val homeMatches = pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        assertTrue(
            "Expected MainActivity to resolve as HOME launcher",
            homeMatches.any { it.activityInfo.name == MainActivity::class.java.name }
        )
    }

    @Test
    fun `settings route display titles include dedicated Icon settings while dock route stays removed`() {
        assertEquals("Main", fixelRouteDisplayTitle(FixelRoute.MAIN_SETTINGS))
        assertEquals("Home screen", fixelRouteDisplayTitle(FixelRoute.HOME_SCREEN))
        assertEquals("Appearance", fixelRouteDisplayTitle(FixelRoute.APPEARANCE))
        assertEquals("Icon settings", fixelRouteDisplayTitle(FixelRoute.ICON_SETTINGS))
        assertEquals("Icon packs", fixelRouteDisplayTitle(FixelRoute.ICON_PACKS))
        assertEquals("Permissions & system", fixelRouteDisplayTitle(FixelRoute.PERMISSIONS))
        assertEquals("Settings", fixelRouteDisplayTitle(null))

        val routeValues = listOf(
            FixelRoute.MAIN_SETTINGS,
            FixelRoute.HOME_SCREEN,
            FixelRoute.DESKTOP_GRID,
            FixelRoute.APPEARANCE,
            FixelRoute.ICON_SETTINGS,
            FixelRoute.TEXT_SETTINGS,
            FixelRoute.ICON_PACKS,
            FixelRoute.APP_DRAWER,
            FixelRoute.GESTURES,
            FixelRoute.FOLDERS,
            FixelRoute.WIDGETS,
            FixelRoute.SEARCH,
            FixelRoute.DISCOVER,
            FixelRoute.BACKUP_RESTORE,
            FixelRoute.PERMISSIONS,
            FixelRoute.ABOUT
        )
        assertFalse(routeValues.contains("dock_settings"))
        assertTrue(routeValues.contains(FixelRoute.ICON_SETTINGS))
    }

    @Test
    fun `icon shape system default maps across models and backup importer`() {
        assertEquals(IconShapeOption.SYSTEM, IconShape.SYSTEM.toLegacyShapeOption())
        assertEquals(IconShape.SYSTEM, IconShapeOption.SYSTEM.toFixelShape())
        assertEquals(IconShape.CIRCLE, IconShapeOption.CIRCLE.toFixelShape())

        assertEquals(IconShape.SYSTEM, ExternalLauncherBackupImporter.parseExternalIconShape("system"))
        assertEquals(IconShape.SYSTEM, ExternalLauncherBackupImporter.parseExternalIconShape("System Default"))
        assertEquals(IconShape.SYSTEM, ExternalLauncherBackupImporter.parseExternalIconShape("original"))
        assertEquals(IconShape.SQUIRCLE, ExternalLauncherBackupImporter.parseExternalIconShape("squircle"))
    }

    @Test
    fun `clock size scale, header and subheader colors, 200 percent text scale, and backup JSON round-trip accurately`() {
        val base = FixelSettingsState(
            clockPreset = SemifinalistClockPreset.CONDENSED_DATE_SLIM_BAR.id,
            clockFontFamily = "Big Shoulders",
            clockSizeScale = 2.00f,
            clockHeaderColor = ClockTextAccentColor.EMERALD,
            clockSubheaderColor = ClockTextAccentColor.COBALT,
            textScale = 2.00f,
            doubleTapAction = "Turn Off Display",
            doubleTapScreenOffMode = DoubleTapScreenOffMode.INSTANT_LOCK
        )

        val json = FixelSettingsPrefsCodec.encodeFixelBackupJson(base, LauncherSettings(), emptyList())
        val decoded = FixelSettingsPrefsCodec.decodeFixelBackupJson(json, FixelSettingsState()).getOrThrow()
        assertEquals(2.00f, decoded.clockSizeScale, 0.001f)
        assertEquals(ClockTextAccentColor.EMERALD, decoded.clockHeaderColor)
        assertEquals(ClockTextAccentColor.COBALT, decoded.clockSubheaderColor)
        assertEquals(2.00f, decoded.textScale, 0.001f)
        assertEquals("Turn Off Display", decoded.doubleTapAction)
        assertEquals(DoubleTapScreenOffMode.INSTANT_LOCK, decoded.doubleTapScreenOffMode)
        assertEquals(SemifinalistClockPreset.CONDENSED_DATE_SLIM_BAR.id, decoded.clockPreset)
        assertEquals("Big Shoulders", decoded.clockFontFamily)

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = LauncherPreferencesRepository(app)
        kotlinx.coroutines.runBlocking {
            repo.updateSettings {
                it.copy(
                    customFeedTopics = listOf("Anime", "Manga"),
                    selectedCustomFeedTopics = setOf("Anime"),
                    labelTextScale = 2.00f
                )
            }
            val savedSettings = repo.workspaceFlow.first().settings
            assertEquals(listOf("Anime", "Manga"), savedSettings.customFeedTopics)
            assertEquals(setOf("Anime"), savedSettings.selectedCustomFeedTopics)
            assertEquals(2.00f, savedSettings.labelTextScale, 0.001f)
        }
    }

    @Test
    fun `accessibility service component matcher and OS timeout resolver handle edge cases`() {
        val pkg = "com.aistudio.fixellauncher.test"
        val svc = FixelScreenLockAccessibilityService::class.java.name
        assertTrue(
            FixelScreenLockAccessibilityService.isAccessibilityComponentEnabled(
                enabledServicesRaw = "com.other/.Service:$pkg/$svc",
                packageName = pkg,
                serviceClassName = svc
            )
        )
        assertTrue(
            FixelScreenLockAccessibilityService.isAccessibilityComponentEnabled(
                enabledServicesRaw = "$pkg/.service.FixelScreenLockAccessibilityService",
                packageName = pkg,
                serviceClassName = svc
            )
        )
        assertFalse(
            FixelScreenLockAccessibilityService.isAccessibilityComponentEnabled(
                enabledServicesRaw = "com.other/.OtherService",
                packageName = pkg,
                serviceClassName = svc
            )
        )
        assertFalse(
            FixelScreenLockAccessibilityService.isAccessibilityComponentEnabled(
                enabledServicesRaw = null,
                packageName = pkg,
                serviceClassName = svc
            )
        )

        assertEquals(30_000L, FixelScreenLockAccessibilityService.resolveOsScreenOffTimeoutMs(null))
        assertEquals(30_000L, FixelScreenLockAccessibilityService.resolveOsScreenOffTimeoutMs(-1))
        assertEquals(5_000L, FixelScreenLockAccessibilityService.resolveOsScreenOffTimeoutMs(1_500))
        assertEquals(60_000L, FixelScreenLockAccessibilityService.resolveOsScreenOffTimeoutMs(60_000))
        assertEquals(600_000L, FixelScreenLockAccessibilityService.resolveOsScreenOffTimeoutMs(1_200_000))
    }

    @Test
    fun `fixel material you dark UI palette tokens match restored theme`() {
        assertEquals(0xFF111512.toInt(), FixelDarkBackground.toArgb())
        assertEquals(0xFF4ADE80.toInt(), FixelDarkPrimary.toArgb())
        assertEquals(0xFF60A5FA.toInt(), FixelDarkSecondary.toArgb())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `wake returnToMainHomeScreen clears overlays and double tap screen off prompts when unpermitted`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val store = ViewModelStore()
        try {
            val app = ApplicationProvider.getApplicationContext<android.app.Application>()
            val config = Configuration.Builder()
                .setExecutor(SynchronousExecutor())
                .build()
            WorkManagerTestInitHelper.initializeTestWorkManager(app, config)

            val permissionsSnapshot = FixelPermissionsHelper.readStatusSnapshot(app)
            assertFalse(permissionsSnapshot.accessibilityLockEnabled)

            val vm = ViewModelProvider(
                store,
                ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            )[LauncherViewModel::class.java]

            vm.openDrawer(focusSearch = true)
            vm.openModal(ActiveModalSheet.PERMISSIONS)
            val before = vm.uiState.first { it.isDrawerOpen && it.activeModal == ActiveModalSheet.PERMISSIONS }
            assertEquals(0L, before.returnToMainHomeSignal)

            vm.returnToMainHomeScreen()
            val afterWake = vm.uiState.first {
                !it.isDrawerOpen &&
                    it.activeModal == ActiveModalSheet.NONE &&
                    it.returnToMainHomeSignal == 1L
            }
            assertEquals(1L, afterWake.returnToMainHomeSignal)

            vm.performDoubleTapScreenOff(DoubleTapScreenOffMode.INSTANT_LOCK)
            val prompted = vm.uiState.first { it.showScreenOffPermissionPrompt }
            assertTrue(prompted.showScreenOffPermissionPrompt)

            vm.dismissScreenOffPermissionPrompt()
            val dismissed = vm.uiState.first { !it.showScreenOffPermissionPrompt }
            assertFalse(dismissed.showScreenOffPermissionPrompt)
        } finally {
            store.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `default widget settings use ThemeIcons accent across all widgets while keeping calendar defaults and customization`() {
        val defaults = FixelSettingsState()
        assertTrue(defaults.calendarDatesOnly)
        assertEquals(WidgetAccentColor.THEME_ICONS, defaults.widgetAccentColor)
        WidgetType.entries.forEach { widgetType ->
            assertEquals(WidgetAccentColor.THEME_ICONS, defaults.styleForWidget(widgetType).accentColor)
        }
        val calStyle = defaults.styleForWidget(WidgetType.CALENDAR)
        assertEquals(0.70f, calStyle.backgroundOpacity, 0.001f)
        assertEquals(WidgetAccentColor.THEME_ICONS, calStyle.accentColor)

        val customized = defaults.withWidgetStyle(WidgetType.WEATHER) {
            it.copy(accentColor = WidgetAccentColor.CORAL)
        }
        assertEquals(WidgetAccentColor.CORAL, customized.styleForWidget(WidgetType.WEATHER).accentColor)
        assertEquals(WidgetAccentColor.THEME_ICONS, customized.styleForWidget(WidgetType.DIGITAL_CLOCK).accentColor)

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = LauncherPreferencesRepository(app)
        val storedFixel = kotlinx.coroutines.runBlocking {
            repo.workspaceFlow.first().fixelSettings
        }
        assertTrue(storedFixel.calendarDatesOnly)
        assertEquals(0.70f, storedFixel.styleForWidget(WidgetType.CALENDAR).backgroundOpacity, 0.001f)
        assertEquals(WidgetAccentColor.THEME_ICONS, storedFixel.styleForWidget(WidgetType.CALENDAR).accentColor)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `creating widget adds it to current active home page instead of always page 0`() = kotlinx.coroutines.runBlocking {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val store = ViewModelStore()
        try {
            val app = ApplicationProvider.getApplicationContext<android.app.Application>()
            val config = Configuration.Builder()
                .setExecutor(SynchronousExecutor())
                .build()
            WorkManagerTestInitHelper.initializeTestWorkManager(app, config)

            val vm = ViewModelProvider(
                store,
                ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            )[LauncherViewModel::class.java]

            kotlinx.coroutines.withTimeout(10_000L) {
                vm.uiState.first()
                vm.updateCurrentHomePage(2)
                vm.addWidgetToHome(WidgetType.WEATHER)

                val updated = vm.uiState.first { state ->
                    state.homeItems.filterIsInstance<HomeWidgetItem>()
                        .any { it.widgetType == WidgetType.WEATHER && it.page == 2 }
                }
                val addedWidget = updated.homeItems
                    .filterIsInstance<HomeWidgetItem>()
                    .last { it.widgetType == WidgetType.WEATHER }
                assertEquals(2, addedWidget.page)

                // Back handling with no open overlay does nothing and does not emit return signal
                val signalBefore = updated.returnToMainHomeSignal
                assertFalse(vm.handleBackPressed())
                assertEquals(signalBefore, vm.uiState.value.returnToMainHomeSignal)
            }
        } finally {
            store.clear()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `main activity absorbs back press on bare home screen without finishing`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val config = Configuration.Builder()
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(app, config)

        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()

        assertTrue(activity.onBackPressedDispatcher.hasEnabledCallbacks())
        activity.onBackPressedDispatcher.onBackPressed()
        assertFalse("Bare Home back press must not finish MainActivity", activity.isFinishing)
    }

    @Test
    fun `gesture timings open option menu after 1000ms hold rather than on release`() {
        assertEquals(1000L, FixelGestureTimings.DEFAULT_HOLD_TO_MENU_MS)
        assertTrue(
            "Drag-ready threshold must precede 1s stationary option menu trigger",
            FixelGestureTimings.DEFAULT_HOLD_TO_DRAG_READY_MS in 250L until 1000L
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `adding and toggling Google Feed topics persists custom selection and forces reload`() =
        kotlinx.coroutines.runBlocking {
            Dispatchers.setMain(Dispatchers.Unconfined)
            val store = ViewModelStore()
            try {
                val app = ApplicationProvider.getApplicationContext<android.app.Application>()
                val config = Configuration.Builder()
                    .setExecutor(SynchronousExecutor())
                    .build()
                WorkManagerTestInitHelper.initializeTestWorkManager(app, config)

                val vm = ViewModelProvider(
                    store,
                    ViewModelProvider.AndroidViewModelFactory.getInstance(app)
                )[LauncherViewModel::class.java]
                vm.addCustomFeedTopic("Gaming")
                val withCustom = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first { state ->
                        "Gaming" in state.settings.customFeedTopics &&
                            "Gaming" in state.settings.selectedCustomFeedTopics
                    }
                }
                assertTrue("Gaming" in withCustom.settings.selectedCustomFeedTopics)

                vm.toggleFeedTopic(FeedTopic.SPORTS)
                val withSports = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first { state ->
                        FeedTopic.SPORTS in state.settings.feedTopics
                    }
                }
                assertTrue(FeedTopic.SPORTS in withSports.settings.feedTopics)
            } finally {
                store.clear()
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `material you wallpaper extraction produces distinct dynamic palettes for different wallpapers`() {
        val blueBitmap = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(0xFF1D4ED8.toInt())
        }
        val roseBitmap = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888).apply {
            eraseColor(0xFFE11D48.toInt())
        }
        try {
            val blueSeed = WallpaperColorExtractor.extractDominantSeedColor(blueBitmap, 0xFF16A34A.toInt())
            val roseSeed = WallpaperColorExtractor.extractDominantSeedColor(roseBitmap, 0xFF16A34A.toInt())
            assertNotEquals(blueSeed, roseSeed)

            val blueDark = buildWallpaperMaterialYouScheme(blueSeed, darkTheme = true)
            val roseDark = buildWallpaperMaterialYouScheme(roseSeed, darkTheme = true)
            val blueLight = buildWallpaperMaterialYouScheme(blueSeed, darkTheme = false)

            assertNotEquals(blueDark.primary.toArgb(), roseDark.primary.toArgb())
            assertNotEquals(blueDark.primaryContainer.toArgb(), roseDark.primaryContainer.toArgb())
            assertNotEquals(blueDark.background.toArgb(), roseDark.background.toArgb())
            assertNotEquals(blueDark.background.toArgb(), blueLight.background.toArgb())
        } finally {
            blueBitmap.recycle()
            roseBitmap.recycle()
        }
    }

    @Test
    fun `theme icons style maps monochromeThemedIcons and dynamicColors properly and synchronous cache lookup is safe`() {
        val themedAndDynamic = FixelSettingsState(
            monochromeThemedIcons = true,
            dynamicColors = true
        ).toHomeIconVisualStyle()
        assertTrue(themedAndDynamic.themedIconsEnabled)
        assertEquals(AdaptiveIconColorStyle.WALLPAPER_TONAL, themedAndDynamic.adaptiveColorStyle)

        val themedStaticAccent = FixelSettingsState(
            monochromeThemedIcons = true,
            dynamicColors = false
        ).toHomeIconVisualStyle()
        assertTrue(themedStaticAccent.themedIconsEnabled)
        assertEquals(AdaptiveIconColorStyle.VIBRANT_PIXEL, themedStaticAccent.adaptiveColorStyle)

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val cache = AppIconCache(app)
        assertNull(
            cache.getCachedAppIcon(
                componentKey = "com.example.missing/.Activity",
                iconPackId = "fixel_adaptive",
                monochromeForThemed = false,
                iconShape = IconShapeOption.CIRCLE
            )
        )
    }

    @Test
    fun `theme icons extraction carves inner symbol from solid circle and square badges instead of returning blank or solid shape`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val cache = AppIconCache(app)
        val size = 96

        // 1. Pre-clipped circle badge with transparent corners + white inner glyph (typical OEM/ColorOS icon)
        val circleSrc = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val circlePixels = IntArray(size * size)
        val center = size / 2f
        val radiusSq = (size * 0.44f) * (size * 0.44f)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val dx = x - center
                val dy = y - center
                val inGlyph = x in (size * 0.34f).toInt()..(size * 0.66f).toInt() &&
                    y in (size * 0.40f).toInt()..(size * 0.60f).toInt()
                circlePixels[y * size + x] = when {
                    inGlyph -> android.graphics.Color.WHITE
                    dx * dx + dy * dy <= radiusSq -> 0xFF1DB954.toInt()
                    else -> android.graphics.Color.TRANSPARENT
                }
            }
        }
        circleSrc.setPixels(circlePixels, 0, size, 0, 0, size, size)

        val circleOut = cache.renderPixelMonochromeBitmap(
            drawable = android.graphics.drawable.BitmapDrawable(app.resources, circleSrc),
            sizePx = size
        )

        // 2. AdaptiveIconDrawable whose foreground is a solid rounded-square badge with white glyph
        val squareSrc = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val squarePixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val inBadge = x in (size * 0.14f).toInt()..(size * 0.86f).toInt() &&
                    y in (size * 0.14f).toInt()..(size * 0.86f).toInt()
                val inGlyph = x in (size * 0.36f).toInt()..(size * 0.64f).toInt() &&
                    y in (size * 0.36f).toInt()..(size * 0.64f).toInt()
                squarePixels[y * size + x] = when {
                    inGlyph -> android.graphics.Color.WHITE
                    inBadge -> 0xFF2563EB.toInt()
                    else -> android.graphics.Color.TRANSPARENT
                }
            }
        }
        squareSrc.setPixels(squarePixels, 0, size, 0, 0, size, size)
        val adaptiveSquare = android.graphics.drawable.AdaptiveIconDrawable(
            android.graphics.drawable.ColorDrawable(0xFF1E3A8A.toInt()),
            android.graphics.drawable.BitmapDrawable(app.resources, squareSrc)
        )
        val squareOut = cache.renderPixelMonochromeBitmap(adaptiveSquare, size)

        try {
            val outPixels = IntArray(size * size)
            circleOut.getPixels(outPixels, 0, size, 0, 0, size, size)
            val visibleFraction = outPixels.count { android.graphics.Color.alpha(it) >= 64 }.toFloat() / outPixels.size
            // Inner glyph should be visible (>3%), and outer green circle must be stripped (<30%, NOT a 60% solid circle!)
            assertTrue("Expected carved glyph > 3%, was $visibleFraction", visibleFraction > 0.03f)
            assertTrue("Expected circle backdrop removed (< 30%), was $visibleFraction", visibleFraction < 0.30f)
            // Center pixel (inside white rect) must stay opaque; badge ring pixel must become transparent
            assertTrue(android.graphics.Color.alpha(circleOut.getPixel(size / 2, size / 2)) > 200)
            assertTrue(android.graphics.Color.alpha(circleOut.getPixel((size * 0.16f).toInt(), size / 2)) < 32)

            val sqOutPixels = IntArray(size * size)
            squareOut.getPixels(sqOutPixels, 0, size, 0, 0, size, size)
            val sqVisible = sqOutPixels.count { android.graphics.Color.alpha(it) >= 64 }.toFloat() / sqOutPixels.size
            assertTrue("Expected carved square glyph > 3%, was $sqVisible", sqVisible > 0.03f)
            assertTrue("Expected square badge removed (< 32%), was $sqVisible", sqVisible < 0.32f)
            assertTrue(android.graphics.Color.alpha(squareOut.getPixel(size / 2, size / 2)) > 200)
        } finally {
            circleSrc.recycle()
            circleOut.recycle()
            squareSrc.recycle()
            squareOut.recycle()
        }
    }

    @Test
    fun `theme icons extraction skips empty monochrome layer and handles low-contrast icons without going blank`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val cache = AppIconCache(app)

        // Low-contrast icon: subtle slate-blue square with muted teal symbol inside
        val size = 96
        val src = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val center = size / 2f
        val rSq = (size * 0.22f) * (size * 0.22f)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val dx = x - center
                val dy = y - center
                pixels[y * size + x] = if (dx * dx + dy * dy <= rSq) {
                    0xFF5A6B82.toInt()
                } else {
                    0xFF475569.toInt()
                }
            }
        }
        src.setPixels(pixels, 0, size, 0, 0, size, size)

        val emptyMono = android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
        val bgDrawable = android.graphics.drawable.ColorDrawable(0xFF475569.toInt())
        val fgDrawable = android.graphics.drawable.BitmapDrawable(app.resources, src)
        val adaptive = android.graphics.drawable.AdaptiveIconDrawable(bgDrawable, fgDrawable, emptyMono)

        val out = cache.renderPixelMonochromeBitmap(adaptive, size)
        try {
            val outPixels = IntArray(size * size)
            out.getPixels(outPixels, 0, size, 0, 0, size, size)
            val visibleFraction = outPixels.count { android.graphics.Color.alpha(it) >= 64 }.toFloat() / outPixels.size
            assertTrue("Low-contrast icon must not become blank ($visibleFraction)", visibleFraction in 0.03f..0.72f)
            assertTrue(android.graphics.Color.alpha(out.getPixel(size / 2, size / 2)) >= 120)
        } finally {
            src.recycle()
            out.recycle()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `custom timer durations format H_MM_SS, persist within 5s-12h bounds, and timer alarm triggers and stops cleanly`() =
        kotlinx.coroutines.runBlocking {
            assertEquals("00:15", formatTimerMmSs(15))
            assertEquals("02:30", formatTimerMmSs(150))
            assertEquals("1:05:00", formatTimerMmSs(3900))

            Dispatchers.setMain(Dispatchers.Unconfined)
            val store = ViewModelStore()
            try {
                val app = ApplicationProvider.getApplicationContext<android.app.Application>()
                val config = Configuration.Builder()
                    .setExecutor(SynchronousExecutor())
                    .build()
                WorkManagerTestInitHelper.initializeTestWorkManager(app, config)

                val vm = ViewModelProvider(
                    store,
                    ViewModelProvider.AndroidViewModelFactory.getInstance(app)
                )[LauncherViewModel::class.java]

                vm.setClockTimerDuration(150) // custom 2m 30s
                val withCustom = vm.uiState.first { it.fixelSettings.clockTimerDurationSec == 150 }
                assertEquals(150, withCustom.fixelSettings.clockTimerDurationSec)

                vm.setClockTimerDuration(1) // clamped to minimum 5s
                val clampedLow = vm.uiState.first { it.fixelSettings.clockTimerDurationSec == 5 }
                assertEquals(5, clampedLow.fixelSettings.clockTimerDurationSec)

                vm.setClockTimerDuration(99_999) // clamped to maximum 12h (43200s)
                val clampedHigh = vm.uiState.first { it.fixelSettings.clockTimerDurationSec == 43_200 }
                assertEquals(43_200, clampedHigh.fixelSettings.clockTimerDurationSec)

                // Simulate a countdown that expires right away and triggers alarm ringing
                val expiredEpoch = System.currentTimeMillis() - 50L
                vm.updateFixelSettings {
                    it.copy(
                        clockTimerDurationSec = 15,
                        clockTimerEndEpochMs = expiredEpoch,
                        clockTimerPausedRemainingSec = -1
                    )
                }
                val ringing = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first { it.isTimerRinging }
                }
                assertTrue(ringing.isTimerRinging)

                // "+1m" stops alarm and starts a ~60s countdown
                vm.addOneMinuteToTimer()
                val addedMinute = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first { !it.isTimerRinging && it.fixelSettings.clockTimerEndEpochMs > System.currentTimeMillis() }
                }
                assertFalse(addedMinute.isTimerRinging)
                assertTrue(addedMinute.fixelSettings.clockTimerEndEpochMs > System.currentTimeMillis() + 30_000L)

                vm.stopClockTimerAlarm(resetToFull = true)
                val stopped = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first { !it.isTimerRinging && it.fixelSettings.clockTimerEndEpochMs == 0L }
                }
                assertEquals(-1, stopped.fixelSettings.clockTimerPausedRemainingSec)
            } finally {
                store.clear()
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `auto sleep timeout save and restore preserves original timeout across repeated cycles`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val cr = app.contentResolver

        // Original user screen timeout: 60s
        Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 60_000)

        // First double-tap triggers auto-sleep (writes 1000ms and saves 60000ms)
        val first = FixelPermissionsHelper.triggerAutoSleepWithWriteSettings(app)
        assertTrue(first)
        assertEquals(1000, Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT))

        // Second double-tap even while still at 1000ms must NOT overwrite saved 60000ms with 1000ms
        val second = FixelPermissionsHelper.triggerAutoSleepWithWriteSettings(app)
        assertTrue(second)
        assertEquals(1000, Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT))

        // Restoring must recover original 60000ms
        FixelPermissionsHelper.restorePendingScreenTimeoutIfNeeded(app)
        assertEquals(60_000, Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT))

        // Even if prefs key is missing while timeout is stuck at 1000ms, restore recovers to 30s
        Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 1000)
        FixelPermissionsHelper.restorePendingScreenTimeoutIfNeeded(app)
        assertEquals(30_000, Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `auto sleep activates black dim overlay and restores screen timeout on cancel`() =
        kotlinx.coroutines.runBlocking {
            Dispatchers.setMain(Dispatchers.Unconfined)
            val store = ViewModelStore()
            try {
                val app = ApplicationProvider.getApplicationContext<android.app.Application>()
                val config = Configuration.Builder()
                    .setExecutor(SynchronousExecutor())
                    .build()
                WorkManagerTestInitHelper.initializeTestWorkManager(app, config)

                Settings.System.putInt(app.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 45_000)

                val vm = ViewModelProvider(
                    store,
                    ViewModelProvider.AndroidViewModelFactory.getInstance(app)
                )[LauncherViewModel::class.java]

                vm.performDoubleTapScreenOff(com.example.model.DoubleTapScreenOffMode.AUTO_SLEEP)
                val sleepingState = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first { it.isAutoSleepOverlayActive }
                }
                assertTrue(sleepingState.isAutoSleepOverlayActive)
                assertEquals(1000, Settings.System.getInt(app.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT))

                // Back press must NOT cancel screen off once double-tap triggered sleep
                assertTrue(vm.handleBackPressed())
                assertTrue(vm.uiState.value.isAutoSleepOverlayActive)

                // System screen-off transition must NOT drop the overlay prematurely
                vm.onSystemScreenOff()
                assertTrue(vm.uiState.value.isAutoSleepOverlayActive)

                // Actual wake restores overlay and original screen-off timeout
                vm.cancelAutoSleepDimOverlay()
                val restoredState = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first { !it.isAutoSleepOverlayActive }
                }
                assertFalse(restoredState.isAutoSleepOverlayActive)
                assertEquals(45_000, Settings.System.getInt(app.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT))
            } finally {
                store.clear()
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `usage categorizer ranks apps by Android usage stats plus launch counts and sorts into 4 category folders`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val whatsapp = AppInfo("com.whatsapp", "com.whatsapp.Home", "WhatsApp")
        val telegram = AppInfo("org.telegram.messenger", "org.telegram.messenger.Main", "Telegram")
        val youtube = AppInfo("com.google.android.youtube", "com.google.android.youtube.Home", "YouTube")
        val spotify = AppInfo("com.spotify.music", "com.spotify.music.Main", "Spotify")
        val chrome = AppInfo("com.android.chrome", "com.google.android.apps.chrome.Main", "Chrome")
        val maps = AppInfo("com.google.android.apps.maps", "com.google.android.apps.maps.Maps", "Maps")
        val amazon = AppInfo("com.amazon.mShop.android.shopping", "com.amazon.mShop.Main", "Amazon Shopping")
        val news = AppInfo("com.google.android.apps.magazines", "com.google.android.apps.magazines.News", "Google News")

        val usageByPkg = mapOf(
            "org.telegram.messenger" to AppUsageMetrics(totalTimeInForegroundMs = 900_000L, lastTimeUsedMs = 5_000L, androidLaunchCount = 12),
            "com.whatsapp" to AppUsageMetrics(totalTimeInForegroundMs = 150_000L, lastTimeUsedMs = 2_000L, androidLaunchCount = 3),
            "com.spotify.music" to AppUsageMetrics(totalTimeInForegroundMs = 700_000L, lastTimeUsedMs = 4_000L, androidLaunchCount = 8),
            "com.google.android.youtube" to AppUsageMetrics(totalTimeInForegroundMs = 200_000L, lastTimeUsedMs = 3_000L, androidLaunchCount = 2)
        )
        val launchCounts = mapOf(
            maps.componentKey to 10,
            chrome.componentKey to 1
        )

        val folders = AppUsageCategorizer.buildStarterCategoryFolders(
            context = context,
            installedApps = listOf(whatsapp, telegram, youtube, spotify, chrome, maps, amazon, news),
            launchCounts = launchCounts,
            androidUsageByPackage = usageByPkg,
            startCellIndex = 12,
            page = 0
        )

        assertEquals(4, folders.size)
        assertEquals(listOf("Social", "Media", "Tools", "Lifestyle"), folders.map { it.title })
        assertEquals(listOf(12, 13, 14, 15), folders.map { it.cellIndex })

        val social = folders[0]
        assertEquals(listOf(telegram.componentKey, whatsapp.componentKey), social.appComponentKeys)

        val media = folders[1]
        assertEquals(listOf(spotify.componentKey, youtube.componentKey), media.appComponentKeys)

        val tools = folders[2]
        assertEquals(listOf(maps.componentKey, chrome.componentKey), tools.appComponentKeys)

        val lifestyle = folders[3]
        assertTrue(lifestyle.appComponentKeys.contains(amazon.componentKey))
        assertTrue(lifestyle.appComponentKeys.contains(news.componentKey))
    }

    @Test
    fun `hyperos navigation settings persist in DataStore and backup json`() {
        kotlinx.coroutines.runBlocking {
            val context = ApplicationProvider.getApplicationContext<android.app.Application>()
            val repo = LauncherPreferencesRepository(context)

            repo.updateFixelSettings {
                it.copy(
                    hyperOsGestureNavAssist = true,
                    showBottomNavigationPill = true
                )
            }

            val persisted = repo.workspaceFlow.first().fixelSettings
            assertTrue(persisted.hyperOsGestureNavAssist)
            assertTrue(persisted.showBottomNavigationPill)

            val backupJson = FixelSettingsPrefsCodec.encodeFixelBackupJson(persisted, LauncherSettings(), emptyList())
            val restored = FixelSettingsPrefsCodec.decodeFixelBackupJson(backupJson, FixelSettingsState()).getOrThrow()
            assertTrue(restored.hyperOsGestureNavAssist)
            assertTrue(restored.showBottomNavigationPill)

            // Ensure permission check helpers & usage query run safely in JVM/Robolectric environment
            val snapshot = FixelPermissionsHelper.readStatusSnapshot(context)
            assertEquals(FixelPermissionsHelper.hasUsageStatsPermission(context), snapshot.usageAccessGranted)
            assertEquals(FixelPermissionsHelper.isXiaomiOrHyperOs(), snapshot.isHyperOsDevice)
            com.example.data.AppUsageCategorizer.queryAndroidUsageMetrics(context)
        }
    }

    @Test
    fun `wallpaper sync signature differentiates preset, custom uri, and darken state and persists`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val basePreset = com.example.data.WallpaperFolderManager.buildWallpaperSyncSignature(
            presetId = "wallpaper_fixel_default",
            customUri = null,
            darkenEnabled = false,
            darkTransparency = 0.35f
        )
        val darkenedPreset = com.example.data.WallpaperFolderManager.buildWallpaperSyncSignature(
            presetId = "wallpaper_fixel_default",
            customUri = null,
            darkenEnabled = true,
            darkTransparency = 0.35f
        )
        val darkerPreset = com.example.data.WallpaperFolderManager.buildWallpaperSyncSignature(
            presetId = "wallpaper_fixel_default",
            customUri = null,
            darkenEnabled = true,
            darkTransparency = 0.65f
        )
        val customUriSig = com.example.data.WallpaperFolderManager.buildWallpaperSyncSignature(
            presetId = "wallpaper_fixel_default",
            customUri = "content://media/picker/123",
            darkenEnabled = false,
            darkTransparency = 0.35f
        )

        assertNotEquals(basePreset, darkenedPreset)
        assertNotEquals(darkenedPreset, darkerPreset)
        assertNotEquals(basePreset, customUriSig)

        com.example.data.WallpaperFolderManager.saveLastAppliedSignature(context, darkenedPreset)
        assertEquals(darkenedPreset, com.example.data.WallpaperFolderManager.getLastAppliedSignature(context))
    }

    @Test
    fun `weather atmosphere contrast helper selects light ink for dark themes and storms`() {
        assertTrue(
            com.example.ui.screens.weatherAtmosphereUsesLightInk(
                com.example.ui.screens.FeedWeatherAtmosphere.RAIN,
                isDarkTheme = false
            )
        )
        assertTrue(
            com.example.ui.screens.weatherAtmosphereUsesLightInk(
                com.example.ui.screens.FeedWeatherAtmosphere.THUNDERSTORM,
                isDarkTheme = false
            )
        )
        assertTrue(
            com.example.ui.screens.weatherAtmosphereUsesLightInk(
                com.example.ui.screens.FeedWeatherAtmosphere.CLEAR,
                isDarkTheme = true
            )
        )
        assertFalse(
            com.example.ui.screens.weatherAtmosphereUsesLightInk(
                com.example.ui.screens.FeedWeatherAtmosphere.CLEAR,
                isDarkTheme = false
            )
        )
        assertFalse(
            com.example.ui.screens.weatherAtmosphereUsesLightInk(
                com.example.ui.screens.FeedWeatherAtmosphere.PARTLY_CLOUDY,
                isDarkTheme = false
            )
        )
        assertTrue(R.drawable.img_weather_clear_day != 0)
        assertTrue(R.drawable.img_weather_clouds_layer != 0)
        assertTrue(R.drawable.img_weather_storm_clouds != 0)
        assertTrue(R.drawable.img_weather_night_sky != 0)
    }

    @Test
    fun `external launcher backup importer handles Smart Launcher slbk, Lawnchair backup zip, and Nova backup zip`() {
        fun buildZip(entries: Map<String, String>): ByteArray {
            val out = java.io.ByteArrayOutputStream()
            java.util.zip.ZipOutputStream(out).use { zos ->
                entries.forEach { (name, content) ->
                    zos.putNextEntry(java.util.zip.ZipEntry(name))
                    zos.write(content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            }
            return out.toByteArray()
        }

        val installed = listOf(
            AppInfo("com.whatsapp", "com.whatsapp.Home", "WhatsApp"),
            AppInfo("com.android.chrome", "com.google.android.apps.chrome.Main", "Chrome")
        )
        val base = FixelSettingsState()

        // 1. Smart Launcher .slbk with extensionless JSON payload & key aliases
        val slBytes = buildZip(
            mapOf(
                "backup_data" to """
                    {
                        "source": "com.smartlauncher",
                        "home_grid_col": 5,
                        "home_grid_row": 6,
                        "hide_app_labels": true,
                        "dock": [
                            {"packageName": "com.whatsapp"}
                        ]
                    }
                """.trimIndent()
            )
        )
        val slRes = ExternalLauncherBackupImporter.importFromBytes(
            bytes = slBytes,
            fileName = "smart_backup.slbk",
            currentSettings = base,
            installedApps = installed
        ).getOrThrow()
        assertEquals(com.example.data.BackupSourceLauncher.SMART_LAUNCHER, slRes.sourceLauncher)
        assertEquals(5, slRes.restoredSettings.gridColumns)
        assertEquals(6, slRes.restoredSettings.gridRows)
        assertFalse(slRes.restoredSettings.showHomeLabels)
        assertEquals(listOf("com.whatsapp/com.whatsapp.Home"), slRes.restoredDockKeys)

        // 2. Lawnchair .lawnchairbackup with XML prefs
        val lcBytes = buildZip(
            mapOf(
                "lawnchair_prefs" to """
                    <map>
                        <int name="pref_workspace_cols" value="4" />
                        <int name="pref_allAppsColumns" value="5" />
                        <boolean name="pref_themedIcons" value="true" />
                    </map>
                """.trimIndent()
            )
        )
        val lcRes = ExternalLauncherBackupImporter.importFromBytes(
            bytes = lcBytes,
            fileName = "my_layout.lawnchairbackup",
            currentSettings = base,
            installedApps = installed
        ).getOrThrow()
        assertEquals(com.example.data.BackupSourceLauncher.LAWNCHAIR, lcRes.sourceLauncher)
        assertEquals(4, lcRes.restoredSettings.gridColumns)
        assertEquals(5, lcRes.restoredSettings.drawerColumns)
        assertTrue(lcRes.restoredSettings.monochromeThemedIcons)

        // 3. Nova Launcher .novabackup with XML prefs
        val novaBytes = buildZip(
            mapOf(
                "nova_prefs.xml" to """
                    <map>
                        <int name="desktop_grid_cols" value="5" />
                        <int name="drawer_grid_cols" value="4" />
                        <boolean name="desktop_hide_labels" value="true" />
                    </map>
                """.trimIndent()
            )
        )
        val novaRes = ExternalLauncherBackupImporter.importFromBytes(
            bytes = novaBytes,
            fileName = "setup.novabackup",
            currentSettings = base,
            installedApps = installed
        ).getOrThrow()
        assertEquals(com.example.data.BackupSourceLauncher.NOVA_LAUNCHER, novaRes.sourceLauncher)
        assertEquals(5, novaRes.restoredSettings.gridColumns)
        assertEquals(4, novaRes.restoredSettings.drawerColumns)
        assertFalse(novaRes.restoredSettings.showHomeLabels)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `minimized settings preserves route, minimizes on Home return, resumes, and dismisses cleanly`() =
        kotlinx.coroutines.runBlocking {
            Dispatchers.setMain(Dispatchers.Unconfined)
            val store = ViewModelStore()
            try {
                val app = ApplicationProvider.getApplicationContext<android.app.Application>()
                val config = Configuration.Builder()
                    .setExecutor(SynchronousExecutor())
                    .build()
                WorkManagerTestInitHelper.initializeTestWorkManager(app, config)

                val vm = ViewModelProvider(
                    store,
                    ViewModelProvider.AndroidViewModelFactory.getInstance(app)
                )[LauncherViewModel::class.java]

                vm.openModal(ActiveModalSheet.LAWNCHAIR_SETTINGS)
                val opened = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first { it.activeModal == ActiveModalSheet.LAWNCHAIR_SETTINGS }
                }
                assertFalse(opened.isSettingsMinimized)

                vm.minimizeSettings(FixelRoute.GESTURES)
                val minimized = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first {
                        it.isSettingsMinimized &&
                            it.activeModal == ActiveModalSheet.NONE &&
                            it.minimizedSettingsRoute == FixelRoute.GESTURES
                    }
                }
                assertEquals(ActiveModalSheet.LAWNCHAIR_SETTINGS, minimized.minimizedSettingsModal)

                vm.resumeMinimizedSettings()
                val resumed = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first {
                        !it.isSettingsMinimized &&
                            it.activeModal == ActiveModalSheet.LAWNCHAIR_SETTINGS &&
                            it.minimizedSettingsRoute == FixelRoute.GESTURES
                    }
                }
                assertEquals(FixelRoute.GESTURES, resumed.minimizedSettingsRoute)

                // Home button press should minimize Settings instead of discarding it
                vm.returnToMainHomeScreen()
                val homeMinimized = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first {
                        it.isSettingsMinimized &&
                            it.activeModal == ActiveModalSheet.NONE &&
                            it.minimizedSettingsRoute == FixelRoute.GESTURES
                    }
                }
                assertTrue(homeMinimized.isSettingsMinimized)

                vm.dismissMinimizedSettings()
                val dismissed = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first {
                        !it.isSettingsMinimized &&
                            it.minimizedSettingsRoute == null &&
                            it.minimizedSettingsModal == null
                    }
                }
                assertFalse(dismissed.isSettingsMinimized)
            } finally {
                store.clear()
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                Dispatchers.resetMain()
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `widget long tap enables both menu and resize overlay while edge activation hides only menu`() =
        kotlinx.coroutines.runBlocking {
            Dispatchers.setMain(Dispatchers.Unconfined)
            val store = ViewModelStore()
            try {
                val app = ApplicationProvider.getApplicationContext<android.app.Application>()
                val config = Configuration.Builder()
                    .setExecutor(SynchronousExecutor())
                    .build()
                WorkManagerTestInitHelper.initializeTestWorkManager(app, config)

                val vm = ViewModelProvider(
                    store,
                    ViewModelProvider.AndroidViewModelFactory.getInstance(app)
                )[LauncherViewModel::class.java]

                vm.toggleWidgetOverlay("widget_clock_1")
                val bothShown = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first {
                        it.widgetActionMenuId == "widget_clock_1" &&
                            it.selectedExternalWidgetOverlayId == "widget_clock_1"
                    }
                }
                assertEquals("widget_clock_1", bothShown.widgetActionMenuId)
                assertEquals("widget_clock_1", bothShown.selectedExternalWidgetOverlayId)

                // Tapping a resize edge dismisses only the menu, leaving resizing enabled
                vm.dismissWidgetActionMenu()
                val resizeOnly = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first {
                        it.widgetActionMenuId == null &&
                            it.selectedExternalWidgetOverlayId == "widget_clock_1"
                    }
                }
                assertNull(resizeOnly.widgetActionMenuId)
                assertEquals("widget_clock_1", resizeOnly.selectedExternalWidgetOverlayId)

                // Dismissing the overlay clears both
                vm.dismissExternalWidgetOverlay()
                val cleared = kotlinx.coroutines.withTimeout(5_000L) {
                    vm.uiState.first {
                        it.widgetActionMenuId == null &&
                            it.selectedExternalWidgetOverlayId == null
                    }
                }
                assertNull(cleared.widgetActionMenuId)
                assertNull(cleared.selectedExternalWidgetOverlayId)
            } finally {
                store.clear()
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `widget long press timings open menu and resize earlier than 1s app icon hold`() {
        assertTrue(
            "Widget drag-ready threshold should precede default icon threshold",
            FixelGestureTimings.WIDGET_HOLD_TO_DRAG_READY_MS < FixelGestureTimings.DEFAULT_HOLD_TO_DRAG_READY_MS
        )
        assertTrue(
            "Widget menu+resize threshold should appear noticeably earlier than 1000ms",
            FixelGestureTimings.WIDGET_HOLD_TO_MENU_MS in 350L until FixelGestureTimings.DEFAULT_HOLD_TO_MENU_MS
        )
    }

    @Test
    fun `external launcher backups restore folders and icons across pages from SQLite, JSON, XML, and Fixel backups`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val whatsapp = AppInfo("com.whatsapp", "com.whatsapp.Home", "WhatsApp")
        val telegram = AppInfo("org.telegram.messenger", "org.telegram.messenger.Main", "Telegram")
        val spotify = AppInfo("com.spotify.music", "com.spotify.music.Main", "Spotify")
        val chrome = AppInfo("com.android.chrome", "com.google.android.apps.chrome.Main", "Chrome")
        val maps = AppInfo("com.google.android.apps.maps", "com.google.android.apps.maps.Maps", "Maps")
        val installed = listOf(whatsapp, telegram, spotify, chrome, maps)
        val base = FixelSettingsState(gridColumns = 4, gridRows = 5)

        // 1. Nova / Lawnchair SQLite `favorites` DB inside a .novabackup ZIP
        val tempDb = java.io.File.createTempFile("nova_layout_test_", ".db", context.cacheDir)
        try {
            android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(tempDb, null).use { db ->
                db.execSQL(
                    """
                    CREATE TABLE favorites (
                        _id INTEGER PRIMARY KEY,
                        title TEXT,
                        intent TEXT,
                        container INTEGER,
                        screen INTEGER,
                        cellX INTEGER,
                        cellY INTEGER,
                        itemType INTEGER
                    )
                    """.trimIndent()
                )
                // Dock app (container = -101)
                db.execSQL("INSERT INTO favorites VALUES (1, 'Chrome', '#Intent;component=com.android.chrome/com.google.android.apps.chrome.Main;end', -101, 0, 0, 0, 0)")
                // Desktop folder on page 0 at (1, 2)
                db.execSQL("INSERT INTO favorites VALUES (10, 'Chat', NULL, -100, 0, 1, 2, 2)")
                // Folder children
                db.execSQL("INSERT INTO favorites VALUES (11, 'WhatsApp', '#Intent;component=com.whatsapp/com.whatsapp.Home;end', 10, 0, 0, 0, 0)")
                db.execSQL("INSERT INTO favorites VALUES (12, 'Telegram', '#Intent;component=org.telegram.messenger/org.telegram.messenger.Main;end', 10, 0, 1, 0, 0)")
                // Desktop icon on page 1 at (2, 0)
                db.execSQL("INSERT INTO favorites VALUES (20, 'Spotify', '#Intent;component=com.spotify.music/com.spotify.music.Main;end', -100, 1, 2, 0, 0)")
            }

            val zipOut = java.io.ByteArrayOutputStream()
            java.util.zip.ZipOutputStream(zipOut).use { zos ->
                zos.putNextEntry(java.util.zip.ZipEntry("nova.db"))
                zos.write(tempDb.readBytes())
                zos.closeEntry()
            }

            val dbRestore = ExternalLauncherBackupImporter.importFromBytes(
                bytes = zipOut.toByteArray(),
                fileName = "backup.novabackup",
                currentSettings = base,
                installedApps = installed,
                context = context
            ).getOrThrow()

            assertEquals(listOf(chrome.componentKey), dbRestore.restoredDockKeys)
            val items = dbRestore.restoredHomeItems.orEmpty()
            val chatFolder = items.filterIsInstance<com.example.model.HomeFolderItem>().firstOrNull { it.title == "Chat" }
            assertTrue("Expected Chat folder to be restored from SQLite", chatFolder != null)
            assertEquals(0, chatFolder!!.page)
            assertEquals(2 * 4 + 1, chatFolder.cellIndex)
            assertEquals(listOf(whatsapp.componentKey, telegram.componentKey), chatFolder.appComponentKeys)

            val spotifyIcon = items.filterIsInstance<com.example.model.HomeAppItem>().firstOrNull { it.componentKey == spotify.componentKey }
            assertTrue("Expected Spotify icon on page 1 to be restored from SQLite", spotifyIcon != null)
            assertEquals(1, spotifyIcon!!.page)
            assertEquals(2, spotifyIcon.cellIndex)
            assertTrue(dbRestore.summary.contains("1 folder"))
            assertTrue(dbRestore.summary.contains("1 icon"))
        } finally {
            tempDb.delete()
        }

        // 2. Smart Launcher JSON backup with multi-page folders & icons
        val slJson = """
            {
                "source": "com.smartlauncher",
                "home_grid_col": 4,
                "home_grid_row": 5,
                "pages": [
                    {
                        "page": 0,
                        "folders": [
                            {
                                "name": "Social",
                                "cellX": 0,
                                "cellY": 1,
                                "apps": [
                                    {"package": "com.whatsapp"},
                                    {"package": "org.telegram.messenger"}
                                ]
                            }
                        ],
                        "icons": [
                            {"package": "com.google.android.apps.maps", "cellX": 3, "cellY": 0}
                        ]
                    },
                    {
                        "page": 1,
                        "icons": [
                            {"package": "com.spotify.music", "cellX": 1, "cellY": 1}
                        ]
                    }
                ]
            }
        """.trimIndent()
        val slRestore = ExternalLauncherBackupImporter.importFromText(
            rawText = slJson,
            fileNameHint = "sl_export.slbk",
            currentSettings = base,
            installedApps = installed
        ).getOrThrow()
        val slItems = slRestore.restoredHomeItems.orEmpty()
        assertEquals(1, slItems.filterIsInstance<com.example.model.HomeFolderItem>().size)
        assertEquals(2, slItems.filterIsInstance<com.example.model.HomeAppItem>().size)
        assertEquals(1, slItems.filterIsInstance<com.example.model.HomeAppItem>().first { it.componentKey == spotify.componentKey }.page)

        // 3. XML backup with <folder> and <favorite> tags
        val xmlBackup = """
            <layout>
                <folder title="Travel" screen="0" cellX="2" cellY="1">
                    <app package="com.google.android.apps.maps" />
                    <app package="com.android.chrome" />
                </folder>
                <favorite package="com.spotify.music" screen="1" cellX="0" cellY="0" />
            </layout>
        """.trimIndent()
        val xmlRestore = ExternalLauncherBackupImporter.importFromText(
            rawText = xmlBackup,
            fileNameHint = "lawnchair_layout.xml",
            currentSettings = base,
            installedApps = installed
        ).getOrThrow()
        val xmlItems = xmlRestore.restoredHomeItems.orEmpty()
        assertEquals("Travel", xmlItems.filterIsInstance<com.example.model.HomeFolderItem>().single().title)
        assertEquals(spotify.componentKey, xmlItems.filterIsInstance<com.example.model.HomeAppItem>().single().componentKey)

        // 4. Native Fixel backup round-trip includes folders and icons
        val fixelJson = FixelSettingsPrefsCodec.encodeFixelBackupJson(
            state = base,
            legacy = LauncherSettings(),
            dockKeys = listOf(chrome.componentKey),
            homeItems = listOf(
                com.example.model.HomeFolderItem("f1", "Daily", listOf(whatsapp.componentKey, maps.componentKey), page = 0, cellIndex = 4),
                com.example.model.HomeAppItem("a1", spotify.componentKey, page = 1, cellIndex = 2)
            )
        )
        val fixelRestore = ExternalLauncherBackupImporter.importFromText(
            rawText = fixelJson,
            fileNameHint = "fixel_backup.json",
            currentSettings = base,
            installedApps = installed
        ).getOrThrow()
        assertEquals(2, fixelRestore.restoredHomeItems.orEmpty().size)
        assertEquals("Daily", fixelRestore.restoredHomeItems!!.filterIsInstance<com.example.model.HomeFolderItem>().single().title)
    }

    @Test
    fun `clockSubheaderSizeScale defaults, clamps, persists, and round-trips through backup JSON`() = runTest {
        assertEquals(1.0f, FixelSettingsState().clockSubheaderSizeScale, 0.0001f)

        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val prefsFile = java.io.File.createTempFile("subheader_scale_", ".preferences_pb", context.cacheDir)
        try {
            val dataStore = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(
                produceFile = { prefsFile }
            )
            dataStore.updateData { prefs ->
                prefs.toMutablePreferences().apply {
                    FixelSettingsPrefsCodec.writeFixelSettings(
                        this,
                        FixelSettingsState(clockSubheaderSizeScale = 1.45f)
                    )
                }.toPreferences()
            }
            val loaded = FixelSettingsPrefsCodec.readFixelSettings(dataStore.data.first(), LauncherSettings())
            assertEquals(1.45f, loaded.clockSubheaderSizeScale, 0.001f)

            dataStore.updateData { prefs ->
                prefs.toMutablePreferences().apply {
                    FixelSettingsPrefsCodec.writeFixelSettings(
                        this,
                        FixelSettingsState(clockSubheaderSizeScale = 3.5f)
                    )
                }.toPreferences()
            }
            val clampedHigh = FixelSettingsPrefsCodec.readFixelSettings(dataStore.data.first(), LauncherSettings())
            assertEquals(2.00f, clampedHigh.clockSubheaderSizeScale, 0.001f)

            val json = FixelSettingsPrefsCodec.encodeFixelBackupJson(
                state = FixelSettingsState(clockSubheaderSizeScale = 0.85f),
                legacy = LauncherSettings(),
                dockKeys = emptyList()
            )
            val decoded = FixelSettingsPrefsCodec.decodeFixelBackupJson(
                rawJson = json,
                fallback = FixelSettingsState()
            ).getOrThrow()
            assertEquals(0.85f, decoded.clockSubheaderSizeScale, 0.001f)
        } finally {
            prefsFile.delete()
        }
    }
}
