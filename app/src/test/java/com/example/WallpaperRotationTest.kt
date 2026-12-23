package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.data.LauncherPreferencesRepository
import com.example.data.WallpaperRotationPlanner
import com.example.data.WallpaperRotationScheduler
import com.example.model.WidgetType
import com.example.widget.WallpaperWidgetProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WallpaperRotationTest {

    @Test
    fun `interval options are strictly 1h 2h 3h and normalize safely`() {
        assertEquals(listOf(1, 2, 3), WallpaperRotationPlanner.ALLOWED_INTERVAL_HOURS)
        assertEquals(1, WallpaperRotationPlanner.normalizeIntervalHours(0))
        assertEquals(1, WallpaperRotationPlanner.normalizeIntervalHours(1))
        assertEquals(2, WallpaperRotationPlanner.normalizeIntervalHours(2))
        assertEquals(3, WallpaperRotationPlanner.normalizeIntervalHours(3))
        assertEquals(3, WallpaperRotationPlanner.normalizeIntervalHours(12))
    }

    @Test
    fun `supported document filtering accepts images and rejects directories or non-images`() {
        assertTrue(WallpaperRotationPlanner.isSupportedWallpaperDocument("sunset.jpg", "image/jpeg"))
        assertTrue(WallpaperRotationPlanner.isSupportedWallpaperDocument("bg.png", "image/png"))
        assertTrue(WallpaperRotationPlanner.isSupportedWallpaperDocument("art.webp", "application/octet-stream"))
        assertTrue(WallpaperRotationPlanner.isSupportedWallpaperDocument("loop.gif", null))
        assertFalse(WallpaperRotationPlanner.isSupportedWallpaperDocument("Photos", "vnd.android.document/directory"))
        assertFalse(WallpaperRotationPlanner.isSupportedWallpaperDocument("notes.txt", "text/plain"))
        assertFalse(WallpaperRotationPlanner.isSupportedWallpaperDocument("clip.mp4", "video/mp4"))
    }

    @Test
    fun `random wallpaper selector avoids immediate repeat when multiple wallpapers exist`() {
        assertEquals(-1, WallpaperRotationPlanner.pickNextRandomWallpaperIndex(emptyList(), null, -1))
        assertEquals(0, WallpaperRotationPlanner.pickNextRandomWallpaperIndex(listOf("u1"), "u1", 0))

        val uris = listOf("content://img/0", "content://img/1", "content://img/2")
        val rng = Random(42L)
        var prevIdx = 0
        var prevUri: String? = uris[0]
        repeat(50) {
            val next = WallpaperRotationPlanner.pickNextRandomWallpaper(
                uris = uris,
                previousUri = prevUri,
                previousIndex = prevIdx,
                random = rng
            )!!
            assertNotEquals(prevIdx, next.first)
            assertNotEquals(prevUri, next.second)
            prevIdx = next.first
            prevUri = next.second
        }
    }

    @Test
    fun `workmanager scheduler enqueues and cancels unique periodic work cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = Configuration.Builder()
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        val wm = WorkManager.getInstance(context)

        WallpaperRotationScheduler.syncSchedule(
            workManager = wm,
            enabled = true,
            intervalHours = 2,
            hasFolderImages = true
        )
        val scheduled = wm.getWorkInfosForUniqueWork(WallpaperRotationScheduler.UNIQUE_WORK_NAME).get()
        assertEquals(1, scheduled.size)
        val workInfo = scheduled.first()
        assertTrue(
            "Expected active work state, was ${workInfo.state}",
            workInfo.state == WorkInfo.State.ENQUEUED || workInfo.state == WorkInfo.State.RUNNING
        )
        assertEquals(2L * 60L * 60L * 1000L, workInfo.periodicityInfo?.repeatIntervalMillis)

        WallpaperRotationScheduler.syncSchedule(
            workManager = wm,
            enabled = false,
            intervalHours = 2,
            hasFolderImages = true
        )
        val afterCancel = wm.getWorkInfosForUniqueWork(WallpaperRotationScheduler.UNIQUE_WORK_NAME).get()
        assertTrue(afterCancel.isEmpty() || afterCancel.all { it.state == WorkInfo.State.CANCELLED })
        org.robolectric.shadows.ShadowLooper.shadowMainLooper().idle()
    }

    @Test
    fun `repository persists wallpaper folder fields alongside presets and widget provider config exists`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherPreferencesRepository(context)
        assertTrue(LauncherPreferencesRepository.WALLPAPER_PRESETS.isNotEmpty())
        assertEquals(1, WidgetType.WALLPAPER_CHANGER.defaultSpanCols)
        assertEquals(1, WidgetType.WALLPAPER_CHANGER.defaultSpanRows)

        val shuffleIntent = Intent(context, WallpaperWidgetProvider::class.java).apply {
            action = WallpaperWidgetProvider.ACTION_SHUFFLE_WALLPAPER
        }
        val receivers = context.packageManager.queryBroadcastReceivers(shuffleIntent, 0)
        assertTrue(receivers.isNotEmpty())

        repo.updateSettings {
            it.copy(
                wallpaperFolderTreeUri = "content://com.android.externalstorage.documents/tree/primary%3AWallpapers",
                wallpaperFolderName = "Wallpapers",
                wallpaperFolderImageUris = listOf("u1", "u2"),
                wallpaperAutoRotateEnabled = true,
                wallpaperRotationIntervalHours = 3
            )
        }
        val stored = repo.readCurrentSettingsSnapshot()
        assertEquals("Wallpapers", stored.wallpaperFolderName)
        assertEquals(listOf("u1", "u2"), stored.wallpaperFolderImageUris)
        assertTrue(stored.wallpaperAutoRotateEnabled)
        assertEquals(3, stored.wallpaperRotationIntervalHours)

        val presetIds = LauncherPreferencesRepository.WALLPAPER_PRESETS.map { it.id }
        val presetNames = LauncherPreferencesRepository.WALLPAPER_PRESETS.map { it.name }
        assertFalse("wallpaper_bloom" in presetIds)
        assertFalse("wallpaper_mineral" in presetIds)
        assertFalse("wallpaper_eclipse" in presetIds)
        assertFalse("Silk Bloom" in presetNames)
        assertFalse("Mineral Craft" in presetNames)
        assertFalse("Obsidian Orbit" in presetNames)

        repo.updateSettings { it.copy(selectedWallpaperId = "wallpaper_bloom") }
        assertEquals("wallpaper_fixel_default", repo.readCurrentSettingsSnapshot().selectedWallpaperId)

        repo.updateSettings {
            it.copy(
                wallpaperFolderTreeUri = null,
                wallpaperFolderName = null,
                wallpaperFolderImageUris = emptyList(),
                wallpaperAutoRotateEnabled = false,
                selectedWallpaperId = LauncherPreferencesRepository.WALLPAPER_PRESETS.first().id
            )
        }
        val cleared = repo.workspaceFlow.first().settings
        assertFalse(cleared.wallpaperAutoRotateEnabled)
        assertTrue(cleared.wallpaperFolderImageUris.isEmpty())
    }
}
