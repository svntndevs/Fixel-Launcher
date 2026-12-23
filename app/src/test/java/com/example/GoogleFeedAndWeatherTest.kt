package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.FixelSettingsPrefsCodec
import com.example.data.GoogleCalendarSyncHelper
import com.example.data.GoogleFeedRepository
import com.example.data.LauncherPreferencesRepository
import com.example.data.WeatherRepository
import com.example.model.AppInfo
import com.example.model.FeedArticle
import com.example.model.FeedTopic
import com.example.model.FixelSettingsState
import com.example.model.HomeAppItem
import com.example.model.HomeFolderItem
import com.example.model.HomeWidgetItem
import com.example.model.LauncherSettings
import com.example.model.TemperatureUnit
import com.example.model.WidgetType
import com.example.model.convertTemperatureFromFahrenheit
import com.example.model.formatTemperature
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GoogleFeedAndWeatherTest {

    @Test
    fun `parseOpenMeteoForecastJson parses 7 daily forecasts with today label and WMO condition`() {
        val sampleJson = """
            {
              "current": {
                "temperature_2m": 71.6,
                "weather_code": 2
              },
              "daily": {
                "time": [
                  "2026-12-08",
                  "2026-12-09",
                  "2026-12-10",
                  "2026-12-11",
                  "2026-12-12",
                  "2026-12-13",
                  "2026-12-14"
                ],
                "weather_code": [2, 0, 61, 3, 1, 95, 45],
                "temperature_2m_max": [73.4, 75.1, 66.2, 68.8, 70.0, 64.3, 67.9],
                "temperature_2m_min": [55.2, 57.6, 52.1, 54.0, 56.4, 51.2, 53.3]
              }
            }
        """.trimIndent()

        val state = WeatherRepository.parseOpenMeteoForecastJson(sampleJson, "San Francisco, CA")

        assertEquals("San Francisco, CA", state.locationName)
        assertEquals(72, state.currentTempF)
        assertEquals(2, state.currentWeatherCode)
        assertEquals("Partly cloudy", state.conditionLabel)
        assertEquals(7, state.dailyForecasts.size)

        val today = state.dailyForecasts.first()
        assertEquals("Today", today.dayLabel)
        assertEquals(73, today.tempMaxF)
        assertEquals(55, today.tempMinF)
        assertEquals("Partly cloudy", today.conditionLabel)

        assertEquals("Clear", state.dailyForecasts[1].conditionLabel)
        assertEquals("Rain", state.dailyForecasts[2].conditionLabel)
        assertEquals("Thunderstorm", state.dailyForecasts[5].conditionLabel)
        assertEquals("Foggy", state.dailyForecasts[6].conditionLabel)
    }

    @Test
    fun `selectRotatedFeedBatch prioritizes unseen articles and rotates order across refreshes`() {
        val repo = GoogleFeedRepository()
        val articles = (1..12).map { index ->
            FeedArticle(
                id = "id_$index",
                title = "Headline story $index",
                source = "Publisher $index",
                publishedAt = "Dec 8",
                link = "https://example.com/news/$index",
                topic = FeedTopic.TECHNOLOGY
            )
        }

        val initialBatch = repo.selectRotatedFeedBatch(
            articles = articles,
            previouslySeenUrls = emptySet(),
            refreshGeneration = 0,
            accountEmail = null
        )
        assertEquals(12, initialBatch.size)
        assertEquals("https://example.com/news/1", initialBatch.first().link)

        val seenUrls = initialBatch.take(8).map { it.link }.toSet()
        val refreshedBatch = repo.selectRotatedFeedBatch(
            articles = articles,
            previouslySeenUrls = seenUrls,
            refreshGeneration = 1,
            accountEmail = null
        )

        val firstFourLinks = refreshedBatch.take(4).map { it.link }.toSet()
        val unseenExpected = articles.drop(8).map { it.link }.toSet()
        assertEquals(unseenExpected, firstFourLinks)
        assertTrue(refreshedBatch.take(4).none { it.link in seenUrls })
        assertNotEquals(initialBatch.map { it.link }, refreshedBatch.map { it.link })
    }

    @Test
    fun `selectRotatedFeedBatch surfaces custom topics and priority topics at top of feed`() {
        val repo = GoogleFeedRepository()
        val topStories = (1..26).map { idx ->
            FeedArticle(
                id = "top_$idx",
                title = "Top story $idx",
                source = "World Wire",
                publishedAt = "Dec 16",
                link = "https://example.com/top/$idx",
                topic = FeedTopic.TOP_STORIES
            )
        }
        val animeStories = (1..4).map { idx ->
            FeedArticle(
                id = "anime_$idx",
                title = "Anime premiere $idx",
                source = "Anime News",
                publishedAt = "Dec 16",
                link = "https://example.com/anime/$idx",
                topic = FeedTopic.TOP_STORIES,
                customTopicLabel = "Anime"
            )
        }
        val sportsStories = (1..4).map { idx ->
            FeedArticle(
                id = "sports_$idx",
                title = "Sports highlight $idx",
                source = "Sports Net",
                publishedAt = "Dec 16",
                link = "https://example.com/sports/$idx",
                topic = FeedTopic.SPORTS
            )
        }

        val combined = topStories + animeStories + sportsStories
        val batch = repo.selectRotatedFeedBatch(
            articles = combined,
            previouslySeenUrls = emptySet(),
            refreshGeneration = 0,
            accountEmail = null,
            priorityTopic = FeedTopic.SPORTS,
            priorityCustomTopic = "Anime"
        )

        assertEquals(24, batch.size)
        assertEquals("Anime", batch.first().customTopicLabel)
        assertTrue("Expected Anime articles in top batch", batch.count { it.customTopicLabel == "Anime" } == 4)
        assertTrue("Expected Sports priority topic in top 3 slots", batch.take(3).any { it.topic == FeedTopic.SPORTS })
    }

    @Test
    fun `temperature conversion and formatting defaults to celsius and supports fahrenheit`() {
        assertEquals(20, convertTemperatureFromFahrenheit(68, TemperatureUnit.CELSIUS))
        assertEquals(0, convertTemperatureFromFahrenheit(32, TemperatureUnit.CELSIUS))
        assertEquals("20°C", formatTemperature(68, TemperatureUnit.CELSIUS))
        assertEquals("20°", formatTemperature(68, TemperatureUnit.CELSIUS, includeScaleLetter = false))

        assertEquals(68, convertTemperatureFromFahrenheit(68, TemperatureUnit.FAHRENHEIT))
        assertEquals("68°F", formatTemperature(68, TemperatureUnit.FAHRENHEIT))
        assertEquals("68°", formatTemperature(68, TemperatureUnit.FAHRENHEIT, includeScaleLetter = false))
    }

    @Test
    fun `parseOpenMeteoGeocodingJson parses US and international cities and deduplicates`() {
        val sampleGeo = """
            {
              "results": [
                {
                  "name": "San Jose",
                  "latitude": 37.33939,
                  "longitude": -121.89496,
                  "country_code": "US",
                  "admin1": "California",
                  "country": "United States"
                },
                {
                  "name": "San Jose",
                  "latitude": 37.33939,
                  "longitude": -121.89496,
                  "country_code": "US",
                  "admin1": "California",
                  "country": "United States"
                },
                {
                  "name": "Tokyo",
                  "latitude": 35.6895,
                  "longitude": 139.69171,
                  "country_code": "JP",
                  "admin1": "Tokyo",
                  "country": "Japan"
                }
              ]
            }
        """.trimIndent()

        val results = WeatherRepository.parseOpenMeteoGeocodingJson(sampleGeo)
        assertEquals(2, results.size)
        assertEquals("San Jose, CA", results[0].displayLabel)
        assertEquals(37.33939, results[0].latitude, 0.0001)
        assertEquals("Tokyo, JP", results[1].displayLabel)
    }

    @Test
    fun `initial default home layout provisions digital clock, 4 category folders, 6 dock slots, and hides At a Glance`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val repo = LauncherPreferencesRepository(context)
        repo.updateSettings { LauncherSettings() }
        repo.updateFixelSettings { FixelSettingsState() }
        val sampleApps = listOf(
            AppInfo("com.google.android.apps.photos", "com.google.android.apps.photos.Gallery", "Gallery"),
            AppInfo("com.android.camera2", "com.android.camera2.CameraActivity", "Camera"),
            AppInfo("com.google.android.youtube", "com.google.android.youtube.HomeActivity", "YouTube"),
            AppInfo("com.android.chrome", "com.google.android.apps.chrome.Main", "Chrome"),
            AppInfo("com.google.android.apps.messaging", "com.google.android.apps.messaging.Main", "Messages"),
            AppInfo("com.google.android.dialer", "com.google.android.dialer.DialerActivity", "Phone"),
            AppInfo("com.google.android.gm", "com.google.android.gm.Main", "Gmail"),
            AppInfo("com.google.android.apps.maps", "com.google.android.apps.maps.Maps", "Maps"),
            AppInfo("com.amazon.mShop.android.shopping", "com.amazon.mShop.HomeActivity", "Amazon Shopping")
        )
        repo.resetLayout(sampleApps)
        val stored = repo.workspaceFlow.first()

        assertFalse(stored.settings.showAtAGlance)
        assertEquals(6, stored.fixelSettings.dockIconCount)
        assertEquals("wallpaper_fixel_default", stored.settings.selectedWallpaperId)
        assertEquals(
            listOf(
                "com.google.android.apps.photos/com.google.android.apps.photos.Gallery",
                "com.android.camera2/com.android.camera2.CameraActivity",
                "com.google.android.youtube/com.google.android.youtube.HomeActivity",
                "com.android.chrome/com.google.android.apps.chrome.Main",
                "com.google.android.apps.messaging/com.google.android.apps.messaging.Main",
                "com.google.android.dialer/com.google.android.dialer.DialerActivity"
            ),
            stored.dockComponentKeys
        )

        val clockWidget = stored.homeItems.filterIsInstance<HomeWidgetItem>().firstOrNull()
        assertNotNull(clockWidget)
        assertEquals(WidgetType.DIGITAL_CLOCK, clockWidget!!.widgetType)
        assertEquals(0, clockWidget.page)
        assertEquals(0, clockWidget.cellIndex)
        assertEquals(6, clockWidget.spanCols)
        assertEquals(2, clockWidget.spanRows)

        val folders = stored.homeItems.filterIsInstance<HomeFolderItem>().sortedBy { it.cellIndex }
        assertEquals(4, folders.size)
        assertEquals(listOf("Social", "Media", "Tools", "Lifestyle"), folders.map { it.title })
        assertEquals(listOf(12, 13, 14, 15), folders.map { it.cellIndex })
        assertTrue(folders.all { it.page == 0 && it.appComponentKeys.isNotEmpty() })

        val homeApps = stored.homeItems.filterIsInstance<HomeAppItem>()
        assertTrue(homeApps.isEmpty())
    }

    @Test
    fun `google calendar sync requires runtime permission and settings flag persists`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        assertEquals(false, GoogleCalendarSyncHelper.hasReadCalendarPermission(context))
        assertTrue(GoogleCalendarSyncHelper.queryGoogleCalendarEvents(context).isEmpty())

        val repo = LauncherPreferencesRepository(context)
        repo.updateSettings { it.copy(googleCalendarSyncEnabled = true) }
        val stored = repo.workspaceFlow.first()
        assertTrue(stored.settings.googleCalendarSyncEnabled)

        val folderLabelHidden = FixelSettingsState(showFolderLabels = false)
        val json = FixelSettingsPrefsCodec.encodeFixelBackupJson(folderLabelHidden, LauncherSettings(), emptyList())
        val decoded = FixelSettingsPrefsCodec.decodeFixelBackupJson(json, FixelSettingsState()).getOrThrow()
        assertEquals(false, decoded.showFolderLabels)
    }
}
