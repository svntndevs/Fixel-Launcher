package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.FixelSettingsPrefsCodec
import com.example.data.LauncherPreferencesRepository
import com.example.model.FixelSettingsState
import com.example.ui.components.computeDockIconSizeDp
import com.example.ui.components.computeDrawerIconSizeDp
import com.example.ui.components.computeHomeCellIconMetrics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IconSizingAndPersistenceTest {

    @Test
    fun `home cell metrics preserve full configured icon size when cell permits and switch to compact before shrinking`() {
        val standard = computeHomeCellIconMetrics(
            requestedIconDp = 64f,
            cellWidthDp = 92f,
            cellHeightDp = 104f,
            showLabels = true,
            twoLineLabels = false,
            labelTextScale = 1.0f
        )
        assertEquals(64f, standard.iconSizeDp, 0.01f)
        assertFalse(standard.useCompactPadding)

        // Tighter height where compact padding avoids unnecessary shrinkage
        val tight = computeHomeCellIconMetrics(
            requestedIconDp = 64f,
            cellWidthDp = 88f,
            cellHeightDp = 86f,
            showLabels = true,
            twoLineLabels = false,
            labelTextScale = 1.0f
        )
        assertTrue(tight.useCompactPadding)
        assertTrue(tight.iconSizeDp >= 60f)

        // Floor guarantee even on extreme grids
        val tiny = computeHomeCellIconMetrics(
            requestedIconDp = 68f,
            cellWidthDp = 42f,
            cellHeightDp = 44f,
            showLabels = true,
            twoLineLabels = true,
            labelTextScale = 1.25f
        )
        assertTrue(tiny.iconSizeDp >= 28f)
    }

    @Test
    fun `dock and drawer icon sizing respect caps for 6-column layouts`() {
        assertEquals(66f, computeDockIconSizeDp(requestedHomeIconDp = 66f, dockSlots = 5), 0.01f)
        assertEquals(54f, computeDockIconSizeDp(requestedHomeIconDp = 66f, dockSlots = 6), 0.01f)

        assertEquals(64f, computeDrawerIconSizeDp(requestedDrawerIconDp = 64f, drawerCols = 4), 0.01f)
        assertEquals(52f, computeDrawerIconSizeDp(requestedDrawerIconDp = 64f, drawerCols = 6), 0.01f)
    }

    @Test
    fun `repository persists home and drawer icon sizes across unrelated settings updates`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LauncherPreferencesRepository(context)

        repo.updateFixelSettings {
            it.copy(
                homeIconSizeDp = 66f,
                drawerIconSizeDp = 60f,
                dockIconSizeDp = 58f,
                showDockLabels = true,
                dockHorizontalPaddingDp = 20f,
                dockVerticalPaddingDp = 12f
            )
        }
        repo.updateSettings {
            it.copy(showAtAGlance = false)
        }

        val stored = repo.workspaceFlow.first()
        assertEquals(66f, stored.fixelSettings.homeIconSizeDp, 0.01f)
        assertEquals(60f, stored.fixelSettings.drawerIconSizeDp, 0.01f)
        assertEquals(58f, stored.fixelSettings.dockIconSizeDp, 0.01f)
        assertTrue(stored.fixelSettings.showDockLabels)
        assertEquals(20f, stored.fixelSettings.dockHorizontalPaddingDp, 0.01f)
        assertEquals(12f, stored.fixelSettings.dockVerticalPaddingDp, 0.01f)
    }

    @Test
    fun `backup json codec round-trips home, dock, and drawer icon sizes`() {
        val original = FixelSettingsState(
            homeIconSizeDp = 66f,
            drawerIconSizeDp = 62f,
            dockIconSizeDp = 48f,
            showDockLabels = true,
            dockHorizontalPaddingDp = 22f,
            dockVerticalPaddingDp = 10f
        )
        val json = FixelSettingsPrefsCodec.encodeFixelBackupJson(
            state = original,
            legacy = com.example.model.LauncherSettings(),
            dockKeys = emptyList()
        )
        val decoded = FixelSettingsPrefsCodec.decodeFixelBackupJson(json, FixelSettingsState()).getOrThrow()
        assertEquals(66f, decoded.homeIconSizeDp, 0.01f)
        assertEquals(62f, decoded.drawerIconSizeDp, 0.01f)
        assertEquals(48f, decoded.dockIconSizeDp, 0.01f)
        assertTrue(decoded.showDockLabels)
        assertEquals(22f, decoded.dockHorizontalPaddingDp, 0.01f)
        assertEquals(10f, decoded.dockVerticalPaddingDp, 0.01f)
    }
}
