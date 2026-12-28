package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.FixelSettingsPrefsCodec
import com.example.model.ANIMATION_SPEED_OPTIONS
import com.example.model.AppLaunchAnimation
import com.example.model.BuiltInWidgetStyleConfig
import com.example.model.FixelSettingsState
import com.example.model.FolderBackgroundMode
import com.example.model.FolderShape
import com.example.model.GridSize
import com.example.model.HomePageTransition
import com.example.model.IconPackInfo
import com.example.model.IconShape
import com.example.data.LauncherPreferencesRepository
import com.example.model.LauncherSettings
import com.example.model.TemperatureUnit
import com.example.model.ThemeMode
import com.example.model.WidgetAccentColor
import com.example.model.WidgetType
import com.example.model.animationSpeedDescription
import com.example.model.encodeCustomDrawableOverride
import com.example.model.formatAnimationSpeedLabel
import com.example.model.iconPackDisplayName
import com.example.model.normalizeAnimationSpeed
import com.example.model.parseCustomDrawableOverride
import com.example.model.resolveIconPackId
import com.example.model.scaledDurationMillis
import com.example.model.scaledStiffness
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import com.example.ui.components.ClockWidgetConfig
import com.example.ui.components.FolderAnchorBounds
import com.example.ui.components.FolderHorizontalAnchor
import com.example.ui.components.FolderScreenCorner
import com.example.ui.components.SemifinalistClockPreset
import com.example.ui.components.computeAnchoredFolderPlacement
import com.example.ui.components.computeFolderGridLayoutSpec
import com.example.ui.components.computeFullScreenFolderCorner
import com.example.ui.components.computeTimerRemainingSeconds
import com.example.ui.components.formatTimerMmSs
import com.example.ui.components.isPointerOutsideFolderBounds
import com.example.ui.components.resolveFolderPalette
import com.example.ui.screens.FeedWeatherAtmosphere
import com.example.ui.screens.classifyWeatherAtmosphere
import com.example.ui.theme.CLOCK_WIDGET_FONT_OPTIONS
import com.example.ui.theme.FIXEL_FONT_OPTIONS
import com.example.ui.theme.normalizeClockWidgetFontId
import com.example.ui.theme.resolveFixelFontRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FolderPreferencesAndPlacementTest {

    @Test
    fun `anchored folder placement clamps safely inside left, center, right, and short containers`() {
        val leftPlacement = computeAnchoredFolderPlacement(
            containerWidthPx = 1080f,
            containerHeightPx = 2200f,
            safeLeftPx = 24f,
            safeTopPx = 120f,
            safeRightPx = 1056f,
            safeBottomPx = 1750f,
            cardWidthPx = 760f,
            cardHeightPx = 680f,
            anchorBounds = FolderAnchorBounds(left = 36f, top = 1100f, right = 260f, bottom = 1320f)
        )
        assertTrue(leftPlacement.xPx >= 24)
        assertTrue(leftPlacement.xPx + 760 <= 1056)
        assertTrue(leftPlacement.yPx >= 120)
        assertTrue(leftPlacement.yPx + 680 <= 1750)

        val rightPlacement = computeAnchoredFolderPlacement(
            containerWidthPx = 1080f,
            containerHeightPx = 2200f,
            safeLeftPx = 24f,
            safeTopPx = 120f,
            safeRightPx = 1056f,
            safeBottomPx = 1750f,
            cardWidthPx = 760f,
            cardHeightPx = 680f,
            anchorBounds = FolderAnchorBounds(left = 820f, top = 1520f, right = 1040f, bottom = 1740f)
        )
        assertTrue(rightPlacement.xPx >= 24)
        assertTrue(rightPlacement.xPx + 760 <= 1056)
        assertTrue(rightPlacement.yPx + 680 <= 1750)

        val shortLandscapePlacement = computeAnchoredFolderPlacement(
            containerWidthPx = 2200f,
            containerHeightPx = 900f,
            safeLeftPx = 32f,
            safeTopPx = 64f,
            safeRightPx = 2168f,
            safeBottomPx = 760f,
            cardWidthPx = 760f,
            cardHeightPx = 800f,
            anchorBounds = FolderAnchorBounds(left = 1000f, top = 500f, right = 1180f, bottom = 680f)
        )
        assertTrue(shortLandscapePlacement.yPx >= 64)
        assertEquals(696, shortLandscapePlacement.maxHeightPx)

        // Centered anchor should not push popup 70% downward below the anchor
        val centeredPlacement = computeAnchoredFolderPlacement(
            containerWidthPx = 1080f,
            containerHeightPx = 2200f,
            safeLeftPx = 24f,
            safeTopPx = 120f,
            safeRightPx = 1056f,
            safeBottomPx = 1750f,
            cardWidthPx = 760f,
            cardHeightPx = 680f,
            anchorBounds = FolderAnchorBounds(left = 440f, top = 900f, right = 640f, bottom = 1100f)
        )
        val anchorMidY = 1000
        assertTrue(
            "Expected folder popup top (${centeredPlacement.yPx}) to sit above anchor midpoint ($anchorMidY)",
            centeredPlacement.yPx + 680 / 2 <= anchorMidY
        )

        val unanchoredPlacement = computeAnchoredFolderPlacement(
            containerWidthPx = 1080f,
            containerHeightPx = 2200f,
            safeLeftPx = 24f,
            safeTopPx = 120f,
            safeRightPx = 1056f,
            safeBottomPx = 1750f,
            cardWidthPx = 760f,
            cardHeightPx = 680f,
            anchorBounds = null
        )
        assertTrue(unanchoredPlacement.yPx < 600)
        assertEquals(FolderHorizontalAnchor.CENTER, unanchoredPlacement.horizontalAnchor)
    }

    @Test
    fun `anchored folder keeps X axis aligned with tapped folder across left, almost-left, center, almost-right, and right zones`() {
        val cardWidth = 520f
        val left = computeAnchoredFolderPlacement(1080f, 2200f, 24f, 100f, 1056f, 1800f, cardWidth, 400f, FolderAnchorBounds(40f, 900f, 200f, 1060f))
        assertEquals(FolderHorizontalAnchor.START, left.horizontalAnchor)
        assertEquals(40, left.xPx)

        val almostLeft = computeAnchoredFolderPlacement(1080f, 2200f, 24f, 100f, 1056f, 1800f, cardWidth, 400f, FolderAnchorBounds(220f, 900f, 380f, 1060f))
        assertEquals(FolderHorizontalAnchor.START, almostLeft.horizontalAnchor)
        assertEquals(220, almostLeft.xPx)

        val center = computeAnchoredFolderPlacement(1080f, 2200f, 24f, 100f, 1056f, 1800f, cardWidth, 400f, FolderAnchorBounds(460f, 900f, 620f, 1060f))
        assertEquals(FolderHorizontalAnchor.CENTER, center.horizontalAnchor)
        assertEquals(280, center.xPx)

        val almostRight = computeAnchoredFolderPlacement(1080f, 2200f, 24f, 100f, 1056f, 1800f, cardWidth, 400f, FolderAnchorBounds(690f, 900f, 850f, 1060f))
        assertEquals(FolderHorizontalAnchor.END, almostRight.horizontalAnchor)
        assertEquals(850 - cardWidth.toInt(), almostRight.xPx)

        val right = computeAnchoredFolderPlacement(1080f, 2200f, 24f, 100f, 1056f, 1800f, cardWidth, 400f, FolderAnchorBounds(880f, 900f, 1040f, 1060f))
        assertEquals(FolderHorizontalAnchor.END, right.horizontalAnchor)
        assertEquals(1040 - cardWidth.toInt(), right.xPx)
    }

    @Test
    fun `folder palette resolves light, dark, and system modes accurately`() {
        val forcedLight = resolveFolderPalette(
            mode = FolderBackgroundMode.LIGHT,
            themeMode = ThemeMode.DARK,
            systemInDarkTheme = true,
            transparency = 0.9f,
            folderStyle = "Glass Pill"
        )
        assertFalse(forcedLight.isDark)

        val forcedDark = resolveFolderPalette(
            mode = FolderBackgroundMode.DARK,
            themeMode = ThemeMode.LIGHT,
            systemInDarkTheme = false,
            transparency = 0.9f,
            folderStyle = "Glass Pill"
        )
        assertTrue(forcedDark.isDark)

        val systemFollowingSysDark = resolveFolderPalette(
            mode = FolderBackgroundMode.SYSTEM,
            themeMode = ThemeMode.SYSTEM,
            systemInDarkTheme = true,
            transparency = 0.9f,
            folderStyle = "Glass Pill"
        )
        assertTrue(systemFollowingSysDark.isDark)

        val systemFollowingAppLight = resolveFolderPalette(
            mode = FolderBackgroundMode.SYSTEM,
            themeMode = ThemeMode.LIGHT,
            systemInDarkTheme = true,
            transparency = 0.9f,
            folderStyle = "Glass Pill"
        )
        assertFalse(systemFollowingAppLight.isDark)
    }

    @Test
    fun `all folder shapes, corner radius, and background modes round-trip and legacy values migrate cleanly`() {
        assertEquals(5, FolderShape.entries.size)
        FolderShape.entries.forEach { shape ->
            FolderBackgroundMode.entries.forEach { bgMode ->
                val state = FixelSettingsState(
                    folderShape = shape,
                    folderBackgroundMode = bgMode,
                    folderCornerRadiusDp = 16f,
                    folderFullScreen = shape == FolderShape.CIRCLE
                )
                val json = FixelSettingsPrefsCodec.encodeFixelBackupJson(state, LauncherSettings(), emptyList())
                val decoded = FixelSettingsPrefsCodec.decodeFixelBackupJson(json, FixelSettingsState()).getOrThrow()
                assertEquals(shape, decoded.folderShape)
                assertEquals(bgMode, decoded.folderBackgroundMode)
                assertEquals(16f, decoded.folderCornerRadiusDp, 0.01f)
                assertEquals(shape == FolderShape.CIRCLE, decoded.folderFullScreen)
            }
        }

        assertEquals(
            FolderBackgroundMode.DARK,
            FixelSettingsPrefsCodec.migrateFolderBackgroundMode(null, 0xFF232723L)
        )
        assertEquals(
            FolderShape.ROUNDED_RECTANGLE,
            FixelSettingsPrefsCodec.migrateFolderShape(null, "Glass Pill")
        )
        assertEquals(
            FolderShape.ROUNDED_SQUARE,
            FixelSettingsPrefsCodec.migrateFolderShape(null, "Solid Surface")
        )
    }

    @Test
    fun `full screen folder corner maps tapped anchor to nearest screen corner`() {
        assertEquals(
            FolderScreenCorner.TOP_START,
            computeFullScreenFolderCorner(1080f, 2200f, FolderAnchorBounds(40f, 200f, 240f, 400f))
        )
        assertEquals(
            FolderScreenCorner.TOP_END,
            computeFullScreenFolderCorner(1080f, 2200f, FolderAnchorBounds(800f, 200f, 1020f, 400f))
        )
        assertEquals(
            FolderScreenCorner.BOTTOM_START,
            computeFullScreenFolderCorner(1080f, 2200f, FolderAnchorBounds(40f, 1500f, 240f, 1700f))
        )
        assertEquals(
            FolderScreenCorner.BOTTOM_END,
            computeFullScreenFolderCorner(1080f, 2200f, FolderAnchorBounds(800f, 1500f, 1020f, 1700f))
        )
        assertEquals(
            FolderScreenCorner.BOTTOM_START,
            computeFullScreenFolderCorner(1080f, 2200f, null)
        )
    }

    @Test
    fun `folder grid layout spec enforces compact icon sizing and tight non-overlapping spacing`() {
        val fullScreenSpec = computeFolderGridLayoutSpec(
            appCount = 7,
            configuredColumns = 3,
            configuredMaxRows = 4,
            folderIconSizeDp = 52f,
            showLabels = true,
            shape = FolderShape.ROUNDED_SQUARE,
            isFullScreen = true
        )
        assertEquals(3, fullScreenSpec.effectiveColumns)
        assertEquals(3, fullScreenSpec.rowCount)
        assertEquals(1.5f, fullScreenSpec.gridSpacingDp, 0.01f)
        assertEquals(52f, fullScreenSpec.compactIconDp, 0.01f)
        assertEquals(8f, fullScreenSpec.innerPadHDp, 0.01f)
        assertEquals(6f, fullScreenSpec.innerPadVDp, 0.01f)
        assertEquals(fullScreenSpec.compactIconDp + 3f, fullScreenSpec.cellWidthDp, 0.01f)
        assertTrue(fullScreenSpec.cellWidthDp > fullScreenSpec.compactIconDp)
        assertEquals(70f, fullScreenSpec.headerChromeDp, 0.01f)

        val largeFullScreenSpec = computeFolderGridLayoutSpec(
            appCount = 12,
            configuredColumns = 4,
            configuredMaxRows = 4,
            folderIconSizeDp = 64f,
            showLabels = true,
            shape = FolderShape.CIRCLE,
            isFullScreen = true
        )
        assertEquals(4, largeFullScreenSpec.effectiveColumns)
        assertEquals(3, largeFullScreenSpec.rowCount)
        assertEquals(56f, largeFullScreenSpec.compactIconDp, 0.01f)
        assertEquals(1.5f, largeFullScreenSpec.gridSpacingDp, 0.01f)
        assertEquals(59f, largeFullScreenSpec.cellWidthDp, 0.01f)

        val circlePopupSpec = computeFolderGridLayoutSpec(
            appCount = 2,
            configuredColumns = 4,
            configuredMaxRows = 3,
            folderIconSizeDp = 40f,
            showLabels = false,
            shape = FolderShape.CIRCLE,
            isFullScreen = false
        )
        assertEquals(2, circlePopupSpec.effectiveColumns)
        assertEquals(1, circlePopupSpec.rowCount)
        assertEquals(1f, circlePopupSpec.gridSpacingDp, 0.01f)
        assertEquals(34f, circlePopupSpec.compactIconDp, 0.01f)
        assertEquals(12f, circlePopupSpec.innerPadHDp, 0.01f)
        assertEquals(12f, circlePopupSpec.innerPadVDp, 0.01f)
    }

    @Test
    fun `default settings use 6x6 grid, circle icons, 4x4 full-screen circle folders, 6-col drawer, celsius weather, and round-trip text settings`() {
        val defaults = FixelSettingsState()
        assertEquals(6, defaults.gridColumns)
        assertEquals(6, defaults.gridRows)
        assertEquals(IconShape.CIRCLE, defaults.iconShape)
        assertEquals(6, defaults.drawerColumns)
        assertEquals(4, defaults.folderColumns)
        assertEquals(4, defaults.folderRows)
        assertTrue(defaults.folderFullScreen)
        assertEquals(FolderShape.CIRCLE, defaults.folderShape)
        assertEquals(44f, defaults.folderCornerRadiusDp, 0.01f)
        assertEquals(TemperatureUnit.CELSIUS, defaults.temperatureUnit)
        assertEquals(1.0f, defaults.textScale, 0.01f)
        assertEquals("Inter", defaults.fontFamilyName)
        assertEquals(0.0f, defaults.widgetBackgroundOpacity, 0.01f)
        assertEquals(WidgetAccentColor.THEME_ICONS, defaults.widgetAccentColor)
        assertEquals(FolderShape.CIRCLE, FixelSettingsPrefsCodec.migrateFolderShape(null, null))

        val customized = FixelSettingsState(
            temperatureUnit = TemperatureUnit.FAHRENHEIT,
            textScale = 1.25f,
            fontFamilyName = "Merriweather",
            widgetBackgroundOpacity = 0.55f,
            widgetAccentColor = WidgetAccentColor.CORAL
        )
        val json = FixelSettingsPrefsCodec.encodeFixelBackupJson(customized, LauncherSettings(), emptyList())
        val decoded = FixelSettingsPrefsCodec.decodeFixelBackupJson(json, FixelSettingsState()).getOrThrow()
        assertEquals(TemperatureUnit.FAHRENHEIT, decoded.temperatureUnit)
        assertEquals(1.25f, decoded.textScale, 0.01f)
        assertEquals("Merriweather", decoded.fontFamilyName)
        assertEquals(0.55f, decoded.widgetBackgroundOpacity, 0.01f)
        assertEquals(WidgetAccentColor.CORAL, decoded.widgetAccentColor)
    }

    @Test
    fun `per-widget styles isolate opacity and accent across widget types and round-trip with calendar and clock options`() {
        val base = FixelSettingsState(
            widgetBackgroundOpacity = 0.15f,
            widgetAccentColor = WidgetAccentColor.COBALT
        )

        // Uncustomized widgets fall back to baseline opacity & accent
        assertEquals(
            BuiltInWidgetStyleConfig(0.15f, WidgetAccentColor.COBALT),
            base.styleForWidget(WidgetType.WEATHER)
        )

        val updated = base
            .withWidgetStyle(WidgetType.CALENDAR) {
                it.copy(
                    backgroundOpacity = 0.72f,
                    accentColor = WidgetAccentColor.EMERALD,
                    tapAppComponentKey = "com.google.android.calendar/com.android.calendar.AllInOneActivity"
                )
            }
            .withWidgetStyle(WidgetType.DIGITAL_CLOCK) {
                it.copy(
                    backgroundOpacity = 1.4f,
                    accentColor = WidgetAccentColor.CORAL,
                    tapAppComponentKey = "com.google.android.deskclock/com.android.deskclock.DeskClock"
                )
            }
            .copy(
                calendarDatesOnly = true,
                clockPreset = SemifinalistClockPreset.DATE_FIRST_HEADER.id,
                clockUse24Hour = true,
                clockShowClock = false,
                clockShowStatusDot = false,
                clockShowSlimBar = false,
                clockShowTimer = false,
                clockTimerDurationSec = 600,
                clockFontFamily = "Six Caps"
            )

        // Updating Calendar & Digital Clock leaves Weather & Wallpaper untouched
        assertEquals(0.72f, updated.styleForWidget(WidgetType.CALENDAR).backgroundOpacity, 0.01f)
        assertEquals(WidgetAccentColor.EMERALD, updated.styleForWidget(WidgetType.CALENDAR).accentColor)
        assertEquals(
            "com.google.android.calendar/com.android.calendar.AllInOneActivity",
            updated.styleForWidget(WidgetType.CALENDAR).tapAppComponentKey
        )
        assertEquals(1.0f, updated.styleForWidget(WidgetType.DIGITAL_CLOCK).backgroundOpacity, 0.01f)
        assertEquals(WidgetAccentColor.CORAL, updated.styleForWidget(WidgetType.DIGITAL_CLOCK).accentColor)
        assertEquals(
            "com.google.android.deskclock/com.android.deskclock.DeskClock",
            updated.styleForWidget(WidgetType.DIGITAL_CLOCK).tapAppComponentKey
        )
        assertEquals(0.15f, updated.styleForWidget(WidgetType.WEATHER).backgroundOpacity, 0.01f)
        assertEquals(null, updated.styleForWidget(WidgetType.WEATHER).tapAppComponentKey)
        assertEquals(WidgetAccentColor.COBALT, updated.styleForWidget(WidgetType.WALLPAPER_CHANGER).accentColor)

        val json = FixelSettingsPrefsCodec.encodeFixelBackupJson(updated, LauncherSettings(), emptyList())
        val decoded = FixelSettingsPrefsCodec.decodeFixelBackupJson(json, FixelSettingsState()).getOrThrow()
        assertTrue(decoded.calendarDatesOnly)
        assertEquals(SemifinalistClockPreset.DATE_FIRST_HEADER.id, decoded.clockPreset)
        assertTrue(decoded.clockUse24Hour)
        assertFalse(decoded.clockShowClock)
        assertFalse(decoded.clockShowStatusDot)
        assertFalse(decoded.clockShowSlimBar)
        assertFalse(decoded.clockShowTimer)
        assertEquals(600, decoded.clockTimerDurationSec)
        assertEquals("Six Caps", decoded.clockFontFamily)
        assertEquals(0.72f, decoded.styleForWidget(WidgetType.CALENDAR).backgroundOpacity, 0.01f)
        assertEquals(WidgetAccentColor.EMERALD, decoded.styleForWidget(WidgetType.CALENDAR).accentColor)
        assertEquals(
            "com.google.android.calendar/com.android.calendar.AllInOneActivity",
            decoded.styleForWidget(WidgetType.CALENDAR).tapAppComponentKey
        )
        assertEquals(1.0f, decoded.styleForWidget(WidgetType.DIGITAL_CLOCK).backgroundOpacity, 0.01f)
        assertEquals(WidgetAccentColor.CORAL, decoded.styleForWidget(WidgetType.DIGITAL_CLOCK).accentColor)
        assertEquals(
            "com.google.android.deskclock/com.android.deskclock.DeskClock",
            decoded.styleForWidget(WidgetType.DIGITAL_CLOCK).tapAppComponentKey
        )
        assertEquals(0.15f, decoded.styleForWidget(WidgetType.WEATHER).backgroundOpacity, 0.01f)
        assertEquals(null, decoded.styleForWidget(WidgetType.WEATHER).tapAppComponentKey)

        FIXEL_FONT_OPTIONS.forEach { fontOption ->
            assertNotEquals(0, resolveFixelFontRes(fontOption.id))
        }
    }

    @Test
    fun `rectangular horizontal and vertical grid sizes, default FixelHorizon wallpaper, and major defaults round-trip accurately`() {
        val rectState = FixelSettingsState(gridColumns = 5, gridRows = 7)
        val backupJson = FixelSettingsPrefsCodec.encodeFixelBackupJson(rectState, LauncherSettings(), emptyList())
        val restored = FixelSettingsPrefsCodec.decodeFixelBackupJson(backupJson, FixelSettingsState()).getOrThrow()
        assertEquals(5, restored.gridColumns)
        assertEquals(7, restored.gridRows)

        val defaultSettings = LauncherSettings()
        assertEquals("wallpaper_fixel_default", defaultSettings.selectedWallpaperId)
        assertEquals("wallpaper_fixel_default", LauncherPreferencesRepository.WALLPAPER_PRESETS.first().id)
        assertEquals("Fixel Horizon", LauncherPreferencesRepository.WALLPAPER_PRESETS.first().name)
        assertFalse(LauncherPreferencesRepository.WALLPAPER_PRESETS.first().isDark)
        assertFalse(defaultSettings.showAtAGlance)

        val defaultFixel = FixelSettingsState()
        assertEquals(6, defaultFixel.dockIconCount)
        assertEquals(SemifinalistClockPreset.CONDENSED_DATE_SLIM_BAR.id, defaultFixel.clockPreset)

        val presetIds = LauncherPreferencesRepository.WALLPAPER_PRESETS.map { it.id }
        listOf(
            "wallpaper_colosseum",
            "wallpaper_poly_peaks",
            "wallpaper_pyramids",
            "wallpaper_fixel_crest",
            "wallpaper_alpine_waterfall",
            "wallpaper_torn_paper"
        ).forEach { expectedId ->
            assertTrue("Expected built-in wallpaper $expectedId", expectedId in presetIds)
        }
    }

    @Test
    fun `clock widget fonts include all 13 curated options and normalize legacy aliases`() {
        assertEquals(
            listOf(
                "Big Shoulders",
                "Six Caps",
                "Bagel Fat One",
                "Special Gothic Expanded One",
                "Stacked Pixel",
                "Classic Bold",
                "Serif Display",
                "Minimalist",
                "Barlow Condensed",
                "Oswald",
                "Anton",
                "Bebas Neue",
                "Teko"
            ),
            CLOCK_WIDGET_FONT_OPTIONS.map { it.id }
        )
        assertEquals("Six Caps", normalizeClockWidgetFontId("six caps"))
        assertEquals("Bagel Fat One", normalizeClockWidgetFontId("Bagel Fat One"))
        assertEquals("Special Gothic Expanded One", normalizeClockWidgetFontId("Special Gothic Expanded One"))
        assertEquals("Stacked Pixel", normalizeClockWidgetFontId("Roboto Mono"))
        assertEquals("Classic Bold", normalizeClockWidgetFontId("Montserrat"))
        assertEquals("Serif Display", normalizeClockWidgetFontId("Merriweather"))
        assertEquals("Minimalist", normalizeClockWidgetFontId("Inter"))
        assertEquals("Big Shoulders", normalizeClockWidgetFontId(null))
        assertEquals("Big Shoulders", normalizeClockWidgetFontId("Unknown Font"))
    }

    @Test
    fun `5 semifinalist clock presets, config JSON, and countdown timer math work accurately`() {
        assertEquals(5, SemifinalistClockPreset.entries.size)
        SemifinalistClockPreset.entries.forEach { preset ->
            val cfg = ClockWidgetConfig(
                preset = preset,
                fontId = "Serif Display",
                use24Hour = true,
                showTime = false,
                showDate = true,
                showWeather = true,
                showSeconds = true,
                showStatusDot = false,
                showSlimBar = false,
                showTimer = true,
                timerDurationSeconds = 900
            )
            val roundTripped = ClockWidgetConfig.fromConfigJson(cfg.toConfigJson())
            assertEquals(preset, roundTripped.preset)
            assertEquals("Serif Display", roundTripped.fontId)
            assertTrue(roundTripped.use24Hour)
            assertFalse(roundTripped.showTime)
            assertTrue(roundTripped.showSeconds)
            assertFalse(roundTripped.showStatusDot)
            assertFalse(roundTripped.showSlimBar)
            assertEquals(900, roundTripped.timerDurationSeconds)
        }

        // Countdown timer calculation & formatting
        assertEquals("05:00", formatTimerMmSs(computeTimerRemainingSeconds(300, 0L, -1, 10_000L)))
        assertEquals(45, computeTimerRemainingSeconds(300, 0L, 45, 10_000L))
        assertEquals("00:45", formatTimerMmSs(45))
        assertEquals(12, computeTimerRemainingSeconds(300, 21_500L, -1, 10_000L))
    }

    @Test
    fun `per-app custom drawable and pack overrides resolve and format cleanly`() {
        val encoded = encodeCustomDrawableOverride("com.example.iconpack", "camera_alt_24")
        assertEquals("drawable:com.example.iconpack:camera_alt_24", encoded)
        assertEquals("com.example.iconpack" to "camera_alt_24", parseCustomDrawableOverride(encoded))
        assertNull(parseCustomDrawableOverride("com.example.iconpack"))

        val state = FixelSettingsState(
            activeIconPackId = "system_default",
            perAppIconPackOverrides = mapOf(
                "com.android.camera2" to encoded,
                "com.android.dialer" to "com.example.iconpack"
            )
        )
        assertEquals(encoded, resolveIconPackId("com.android.camera2", state))
        assertEquals("com.example.iconpack", resolveIconPackId("com.android.dialer", state))
        assertEquals("system_default", resolveIconPackId("com.android.settings", state))

        val externalPacks = listOf(
            IconPackInfo(
                id = "com.example.iconpack",
                label = "Studio Pack",
                packageName = "com.example.iconpack"
            )
        )
        assertEquals("Studio Pack (camera alt 24)", iconPackDisplayName(encoded, externalPacks))
        assertEquals("Studio Pack", iconPackDisplayName("com.example.iconpack", externalPacks))
    }

    @Test
    fun `animation settings defaults, speed scaling helpers, and backup JSON round-trip accurately`() {
        val defaults = FixelSettingsState()
        assertEquals(HomePageTransition.PIXEL_GLIDE, defaults.homePageTransition)
        assertEquals(AppLaunchAnimation.ICON_MORPH, defaults.appLaunchAnimation)
        assertEquals(1.0f, defaults.animationScale, 0.001f)
        assertTrue(defaults.wallpaperZoomEnabled)

        assertEquals(listOf(0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 0f), ANIMATION_SPEED_OPTIONS)
        assertEquals(0f, normalizeAnimationSpeed(0f), 0.001f)
        assertEquals(0f, normalizeAnimationSpeed(0.03f), 0.001f)
        assertEquals(0.5f, normalizeAnimationSpeed(0.5f), 0.001f)
        assertEquals(1.0f, normalizeAnimationSpeed(1.0f), 0.001f)
        assertEquals(1.5f, normalizeAnimationSpeed(1.48f), 0.001f)
        assertEquals(2.0f, normalizeAnimationSpeed(2.0f), 0.001f)
        assertEquals(2.5f, normalizeAnimationSpeed(3.2f), 0.001f)

        assertEquals("Off", formatAnimationSpeedLabel(0f))
        assertEquals("0.5x", formatAnimationSpeedLabel(0.5f))
        assertEquals("1.0x", formatAnimationSpeedLabel(1.0f))
        assertEquals("1.5x", formatAnimationSpeedLabel(1.5f))
        assertEquals("2.0x", formatAnimationSpeedLabel(2.0f))
        assertEquals("2.5x", formatAnimationSpeedLabel(2.5f))

        assertEquals("No animations", animationSpeedDescription(0f))
        assertEquals("Slow / Cinematic", animationSpeedDescription(0.5f))
        assertEquals("Normal (Default)", animationSpeedDescription(1.0f))
        assertEquals("Fast", animationSpeedDescription(1.5f))
        assertEquals("Ultra Fast", animationSpeedDescription(2.0f))
        assertEquals("Instant Snap", animationSpeedDescription(2.5f))

        assertEquals(0, scaledDurationMillis(200, 0f))
        assertEquals(400, scaledDurationMillis(200, 0.5f))
        assertEquals(200, scaledDurationMillis(200, 1.0f))
        assertEquals(100, scaledDurationMillis(200, 2.0f))
        assertEquals(80, scaledDurationMillis(200, 2.5f))

        assertTrue(scaledStiffness(1000f, 0f) >= 50_000f)
        assertEquals(500f, scaledStiffness(1000f, 0.5f), 0.1f)
        assertEquals(1000f, scaledStiffness(1000f, 1.0f), 0.1f)
        assertEquals(2500f, scaledStiffness(1000f, 2.5f), 0.1f)

        HomePageTransition.entries.forEach { transition ->
            AppLaunchAnimation.entries.forEach { launchAnim ->
                val modified = FixelSettingsState(
                    homePageTransition = transition,
                    appLaunchAnimation = launchAnim,
                    animationScale = 0f,
                    wallpaperZoomEnabled = false
                )
                val json = FixelSettingsPrefsCodec.encodeFixelBackupJson(modified, LauncherSettings(), emptyList())
                val decoded = FixelSettingsPrefsCodec.decodeFixelBackupJson(json, FixelSettingsState()).getOrThrow()
                assertEquals(transition, decoded.homePageTransition)
                assertEquals(launchAnim, decoded.appLaunchAnimation)
                assertEquals(0f, decoded.animationScale, 0.001f)
                assertFalse(decoded.wallpaperZoomEnabled)
            }
        }
    }

    @Test
    fun `custom weather location and animations persist across LauncherPreferencesRepository`() {
        val repo = LauncherPreferencesRepository(ApplicationProvider.getApplicationContext())
        runBlocking {
            repo.updateFixelSettings { current ->
                current.copy(
                    homePageTransition = HomePageTransition.DEPTH_STACK,
                    appLaunchAnimation = AppLaunchAnimation.SLIDE_UP,
                    animationScale = 1.5f,
                    wallpaperZoomEnabled = false,
                    weatherUseCustomLocation = true,
                    weatherCustomCityName = "Tokyo, JP",
                    weatherCustomLatitude = 35.6762,
                    weatherCustomLongitude = 139.6503,
                    clockPreset = SemifinalistClockPreset.VERTICAL_STACKED.id,
                    clockTimerDurationSec = 600
                )
            }
            val workspace = repo.workspaceFlow.first()
            val savedFixel = workspace.fixelSettings
            assertEquals(HomePageTransition.DEPTH_STACK, savedFixel.homePageTransition)
            assertEquals(AppLaunchAnimation.SLIDE_UP, savedFixel.appLaunchAnimation)
            assertEquals(1.5f, savedFixel.animationScale, 0.001f)
            assertFalse(savedFixel.wallpaperZoomEnabled)
            assertTrue(savedFixel.weatherUseCustomLocation)
            assertEquals("Tokyo, JP", savedFixel.weatherCustomCityName)
            assertEquals(35.6762, savedFixel.weatherCustomLatitude, 0.0001)
            assertEquals(139.6503, savedFixel.weatherCustomLongitude, 0.0001)
            assertEquals(SemifinalistClockPreset.VERTICAL_STACKED.id, savedFixel.clockPreset)
            assertEquals(600, savedFixel.clockTimerDurationSec)
        }
    }

    @Test
    fun `weather atmosphere classifier maps WMO codes to matching Feed backgrounds`() {
        assertEquals(FeedWeatherAtmosphere.CLEAR, classifyWeatherAtmosphere(0))
        assertEquals(FeedWeatherAtmosphere.CLEAR, classifyWeatherAtmosphere(1))
        assertEquals(FeedWeatherAtmosphere.PARTLY_CLOUDY, classifyWeatherAtmosphere(2))
        assertEquals(FeedWeatherAtmosphere.OVERCAST, classifyWeatherAtmosphere(3))
        assertEquals(FeedWeatherAtmosphere.FOG, classifyWeatherAtmosphere(45))
        assertEquals(FeedWeatherAtmosphere.FOG, classifyWeatherAtmosphere(48))
        assertEquals(FeedWeatherAtmosphere.RAIN, classifyWeatherAtmosphere(61))
        assertEquals(FeedWeatherAtmosphere.RAIN, classifyWeatherAtmosphere(80))
        assertEquals(FeedWeatherAtmosphere.SNOW, classifyWeatherAtmosphere(73))
        assertEquals(FeedWeatherAtmosphere.SNOW, classifyWeatherAtmosphere(85))
        assertEquals(FeedWeatherAtmosphere.THUNDERSTORM, classifyWeatherAtmosphere(95))
        assertEquals(FeedWeatherAtmosphere.THUNDERSTORM, classifyWeatherAtmosphere(99))
    }

    @Test
    fun `custom grid columns and rows remain preserved across unrelated preference updates`() {
        val clamped = GridSize.clamped(7, 8)
        assertEquals(7, clamped.columns)
        assertEquals(8, clamped.rows)

        val repo = LauncherPreferencesRepository(ApplicationProvider.getApplicationContext())
        runBlocking {
            repo.updateFixelSettings { current ->
                current.copy(gridColumns = 5, gridRows = 7)
            }
            repo.updateFixelSettings { current ->
                current.copy(discoverEnabled = false, animationScale = 2.0f)
            }
            repo.updateSettings { current ->
                current.copy(clockShowWeather = false)
            }
            val workspace = repo.workspaceFlow.first()
            assertEquals(5, workspace.fixelSettings.gridColumns)
            assertEquals(7, workspace.fixelSettings.gridRows)
            assertEquals(5, workspace.settings.gridSize.columns)
            assertEquals(7, workspace.settings.gridSize.rows)
        }
    }

    @Test
    fun `digital clock text size scale defaults, clamps, and persists through backup and repository`() {
        val defaults = FixelSettingsState()
        assertEquals(1.0f, defaults.clockSizeScale, 0.001f)

        val highScaled = FixelSettingsState(clockSizeScale = 1.85f)
        val highJson = FixelSettingsPrefsCodec.encodeFixelBackupJson(highScaled, LauncherSettings(), emptyList())
        val decodedHigh = FixelSettingsPrefsCodec.decodeFixelBackupJson(highJson, FixelSettingsState()).getOrThrow()
        assertEquals(1.85f, decodedHigh.clockSizeScale, 0.001f)

        val overScaled = FixelSettingsState(clockSizeScale = 2.50f)
        val overJson = FixelSettingsPrefsCodec.encodeFixelBackupJson(overScaled, LauncherSettings(), emptyList())
        val decodedOver = FixelSettingsPrefsCodec.decodeFixelBackupJson(overJson, FixelSettingsState()).getOrThrow()
        assertEquals(2.00f, decodedOver.clockSizeScale, 0.001f)

        val lowScaled = FixelSettingsState(clockSizeScale = 0.25f)
        val lowJson = FixelSettingsPrefsCodec.encodeFixelBackupJson(lowScaled, LauncherSettings(), emptyList())
        val decodedLow = FixelSettingsPrefsCodec.decodeFixelBackupJson(lowJson, FixelSettingsState()).getOrThrow()
        assertEquals(0.70f, decodedLow.clockSizeScale, 0.001f)

        val cfg = ClockWidgetConfig(textScale = 1.25f)
        val decodedCfg = ClockWidgetConfig.fromConfigJson(cfg.toConfigJson())
        assertEquals(1.25f, decodedCfg.textScale, 0.001f)

        val repo = LauncherPreferencesRepository(ApplicationProvider.getApplicationContext())
        runBlocking {
            repo.updateFixelSettings { it.copy(clockSizeScale = 1.30f) }
            val saved = repo.workspaceFlow.first().fixelSettings
            assertEquals(1.30f, saved.clockSizeScale, 0.001f)
        }
    }

    @Test
    fun `folder drag-out bounds check detects pointer leaving folder card with slop`() {
        val bounds = FolderAnchorBounds(left = 100f, top = 400f, right = 900f, bottom = 1100f)
        assertFalse(isPointerOutsideFolderBounds(500f, 700f, bounds, slopPx = 24f))
        assertFalse(isPointerOutsideFolderBounds(88f, 700f, bounds, slopPx = 24f))
        assertTrue(isPointerOutsideFolderBounds(70f, 700f, bounds, slopPx = 24f))
        assertTrue(isPointerOutsideFolderBounds(930f, 700f, bounds, slopPx = 24f))
        assertTrue(isPointerOutsideFolderBounds(500f, 360f, bounds, slopPx = 24f))
        assertTrue(isPointerOutsideFolderBounds(500f, 1140f, bounds, slopPx = 24f))
        assertFalse(isPointerOutsideFolderBounds(10f, 10f, null, slopPx = 24f))
    }

    @Test
    fun `3-row folder grid spec provides full vertical clearance with scaled or two-line labels and circle popup chrome`() {
        val defaultThreeRows = computeFolderGridLayoutSpec(
            appCount = 12,
            configuredColumns = 4,
            configuredMaxRows = 4,
            folderIconSizeDp = 44f,
            showLabels = true,
            shape = FolderShape.CIRCLE,
            isFullScreen = true,
            labelTextScale = 0.90f,
            twoLineLabels = false
        )
        assertEquals(3, defaultThreeRows.rowCount)
        assertTrue(defaultThreeRows.rowHeightDp >= 44f + 4f + 2f + 13.5f * 0.90f)
        assertTrue(
            defaultThreeRows.estimatedGridHeightDp >=
                defaultThreeRows.rowHeightDp * 3 + defaultThreeRows.gridSpacingDp * 2
        )

        val scaledTwoLineThreeRows = computeFolderGridLayoutSpec(
            appCount = 11,
            configuredColumns = 4,
            configuredMaxRows = 4,
            folderIconSizeDp = 48f,
            showLabels = true,
            shape = FolderShape.CIRCLE,
            isFullScreen = false,
            labelTextScale = 1.40f,
            twoLineLabels = true
        )
        assertEquals(3, scaledTwoLineThreeRows.rowCount)
        assertEquals(80f, scaledTwoLineThreeRows.headerChromeDp, 0.01f)
        assertTrue(scaledTwoLineThreeRows.rowHeightDp > 40.8f + 42f)
        assertTrue(
            scaledTwoLineThreeRows.estimatedCardHeightDp >=
                scaledTwoLineThreeRows.headerChromeDp + scaledTwoLineThreeRows.rowHeightDp * 3
        )
    }

    @Test
    fun `wallpaper darken toggle and transparency clamp and round-trip across backup and repository`() {
        val defaults = FixelSettingsState()
        assertFalse(defaults.wallpaperDarkenEnabled)
        assertEquals(0.35f, defaults.wallpaperDarkTransparency, 0.001f)

        val modified = FixelSettingsState(
            wallpaperDarkenEnabled = true,
            wallpaperDarkTransparency = 1.5f
        )
        val json = FixelSettingsPrefsCodec.encodeFixelBackupJson(modified, LauncherSettings(), emptyList())
        val decoded = FixelSettingsPrefsCodec.decodeFixelBackupJson(json, FixelSettingsState()).getOrThrow()
        assertTrue(decoded.wallpaperDarkenEnabled)
        assertEquals(0.90f, decoded.wallpaperDarkTransparency, 0.001f)

        val repo = LauncherPreferencesRepository(ApplicationProvider.getApplicationContext())
        runBlocking {
            repo.updateFixelSettings {
                it.copy(wallpaperDarkenEnabled = true, wallpaperDarkTransparency = 0.62f)
            }
            val saved = repo.workspaceFlow.first().fixelSettings
            assertTrue(saved.wallpaperDarkenEnabled)
            assertEquals(0.62f, saved.wallpaperDarkTransparency, 0.001f)
        }
    }
}
