package com.example

import com.example.data.BackupSourceLauncher
import com.example.data.ExternalLauncherBackupImporter
import com.example.model.AppInfo
import com.example.model.FixelSettingsState
import com.example.model.IconShape
import com.example.model.SearchBarPosition
import com.example.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExternalLauncherBackupImporterTest {

    private val sampleApps = listOf(
        AppInfo("com.google.android.dialer", "com.google.android.dialer.Dialer", "Phone"),
        AppInfo("com.android.chrome", "com.google.android.apps.chrome.Main", "Chrome")
    )

    @Test
    fun `restores Lawnchair backup json with grid, icon pack, dock count, and dock apps`() {
        val lawnchairJson = """
            {
              "launcher": "Lawnchair",
              "schemaVersion": 2,
              "preferences": {
                "pref_workspace_columns": 5,
                "pref_workspace_rows": 6,
                "pref_icon_size_scale": 1.15,
                "pref_icon_pack_id": "lawnicons",
                "pref_icon_shape": "circle",
                "pref_themed_icons": true,
                "pref_dock_enabled": true,
                "pref_dock_columns": 4,
                "pref_show_desktop_labels": false,
                "pref_dock_apps": ["com.google.android.dialer", "com.android.chrome"]
              }
            }
        """.trimIndent()

        val result = ExternalLauncherBackupImporter.importFromText(
            rawText = lawnchairJson,
            currentSettings = FixelSettingsState(),
            installedApps = sampleApps
        ).getOrThrow()

        assertEquals(BackupSourceLauncher.LAWNCHAIR, result.sourceLauncher)
        assertEquals(5, result.restoredSettings.gridColumns)
        assertEquals(6, result.restoredSettings.gridRows)
        assertEquals("lawnicons", result.restoredSettings.activeIconPackId)
        assertEquals(IconShape.CIRCLE, result.restoredSettings.iconShape)
        assertTrue(result.restoredSettings.monochromeThemedIcons)
        assertTrue(result.restoredSettings.dockEnabled)
        assertEquals(4, result.restoredSettings.dockIconCount)
        assertFalse(result.restoredSettings.showHomeLabels)
        assertEquals(listOf(sampleApps[0].componentKey, sampleApps[1].componentKey), result.restoredDockKeys)
    }

    @Test
    fun `restores Smart Launcher backup archive slbk`() {
        val slJson = """
            {
              "smart_launcher": true,
              "home_grid_columns": 5,
              "home_grid_rows": 7,
              "sl_icon_size": 60,
              "hide_labels": true,
              "ambient_theme": true,
              "dock_enabled": true,
              "sl_dock_count": 6,
              "sl_dock_icon_size": 46,
              "show_dock_labels": true,
              "folder_corner_radius": 14,
              "theme_mode": "dark"
            }
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("preferences.json"))
            zos.write(slJson.toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()
        }

        val result = ExternalLauncherBackupImporter.importFromBytes(
            bytes = baos.toByteArray(),
            fileName = "my_home.slbk",
            currentSettings = FixelSettingsState(),
            installedApps = sampleApps
        ).getOrThrow()

        assertEquals(BackupSourceLauncher.SMART_LAUNCHER, result.sourceLauncher)
        assertEquals(5, result.restoredSettings.gridColumns)
        assertEquals(7, result.restoredSettings.gridRows)
        assertEquals(60f, result.restoredSettings.homeIconSizeDp, 0.01f)
        assertFalse(result.restoredSettings.showHomeLabels)
        assertTrue(result.restoredSettings.dynamicColors)
        assertEquals(6, result.restoredSettings.dockIconCount)
        assertEquals(46f, result.restoredSettings.dockIconSizeDp, 0.01f)
        assertTrue(result.restoredSettings.showDockLabels)
        assertEquals(14f, result.restoredSettings.folderCornerRadiusDp, 0.01f)
        assertEquals(ThemeMode.DARK, result.restoredSettings.themeMode)
    }

    @Test
    fun `restores Nova Launcher novabackup zip containing shared_prefs xml`() {
        val novaXml = """
            <?xml version='1.0' encoding='utf-8' standalone='yes' ?>
            <map>
                <int name="desktop_grid_columns" value="6" />
                <int name="desktop_grid_rows" value="7" />
                <int name="desktop_icon_size" value="110" />
                <boolean name="desktop_show_labels" value="false" />
                <boolean name="dock_enable" value="true" />
                <int name="dock_icons_per_page" value="5" />
                <int name="dock_icon_size" value="85" />
                <boolean name="dock_show_labels" value="true" />
                <int name="dock_width_padding" value="24" />
                <int name="dock_height_padding" value="10" />
                <int name="folder_corner_radius" value="30" />
                <string name="adaptive_icon_shape">TEARDROP</string>
                <string name="search_bar_placement">top</string>
                <string name="night_mode">light</string>
            </map>
        """.trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("com.teslacoilsw.launcher_preferences.xml"))
            zos.write(novaXml.toByteArray(StandardCharsets.UTF_8))
            zos.closeEntry()
        }

        val result = ExternalLauncherBackupImporter.importFromBytes(
            bytes = baos.toByteArray(),
            fileName = "backup_2026.novabackup",
            currentSettings = FixelSettingsState(),
            installedApps = sampleApps
        ).getOrThrow()

        assertEquals(BackupSourceLauncher.NOVA_LAUNCHER, result.sourceLauncher)
        assertEquals(6, result.restoredSettings.gridColumns)
        assertEquals(7, result.restoredSettings.gridRows)
        assertEquals(56f * 1.10f, result.restoredSettings.homeIconSizeDp, 0.5f)
        assertFalse(result.restoredSettings.showHomeLabels)
        assertTrue(result.restoredSettings.dockEnabled)
        assertEquals(5, result.restoredSettings.dockIconCount)
        assertEquals(56f * 0.85f, result.restoredSettings.dockIconSizeDp, 0.5f)
        assertTrue(result.restoredSettings.showDockLabels)
        assertEquals(24f, result.restoredSettings.dockHorizontalPaddingDp, 0.01f)
        assertEquals(10f, result.restoredSettings.dockVerticalPaddingDp, 0.01f)
        assertEquals(30f, result.restoredSettings.folderCornerRadiusDp, 0.01f)
        assertEquals(IconShape.TEARDROP, result.restoredSettings.iconShape)
        assertEquals(SearchBarPosition.TOP_HEADER, result.restoredSettings.searchBarPosition)
        assertEquals(ThemeMode.LIGHT, result.restoredSettings.themeMode)
    }

    @Test
    fun `rejects unrecognized empty or invalid backup payloads`() {
        assertTrue(
            ExternalLauncherBackupImporter.importFromText(
                rawText = "not valid backup data",
                currentSettings = FixelSettingsState()
            ).isFailure
        )
    }
}
