package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.AppCategory
import com.ambient.weatherlauncher.data.model.AppUsageStat
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.PredictionContext
import com.ambient.weatherlauncher.data.model.predictContextualApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class ContextualAppPredictorTest {

    private fun app(
        pkg: String,
        label: String,
        category: AppCategory = AppCategory.UTILITIES,
        activity: String = "MainActivity"
    ): LaunchableApp = LaunchableApp(
        packageName = pkg,
        activityName = activity,
        label = label,
        icon = null,
        category = category
    )

    private val sampleApps = listOf(
        app("com.spotify.music", "Spotify", AppCategory.MEDIA),
        app("com.google.android.apps.youtube.music", "YouTube Music", AppCategory.MEDIA),
        app("com.audible.application", "Audible", AppCategory.MEDIA),
        app("com.slack", "Slack", AppCategory.COMMUNICATION),
        app("com.google.android.gm", "Gmail", AppCategory.COMMUNICATION),
        app("com.google.android.calendar", "Calendar", AppCategory.PRODUCTIVITY),
        app("notion.id", "Notion", AppCategory.PRODUCTIVITY),
        app("com.google.android.youtube", "YouTube", AppCategory.MEDIA),
        app("com.netflix.mediaclient", "Netflix", AppCategory.MEDIA),
        app("com.amazon.kindle", "Kindle", AppCategory.UTILITIES),
        app("com.google.android.apps.maps", "Maps", AppCategory.INTERNET),
        app("com.weather.forecast", "Weather News", AppCategory.INTERNET),
        app("com.android.calculator2", "Calculator", AppCategory.UTILITIES),
        app("com.android.camera2", "Camera", AppCategory.MEDIA)
    )

    @Test
    fun audioOutputConnectedBoostsSpotifyAndMusicAppsToTop() {
        val context = PredictionContext(
            hourOfDay = 15,
            isWeekend = true,
            isAudioOutputConnected = true,
            isWifiConnected = true
        )

        val results = predictContextualApps(
            apps = sampleApps,
            usageStats = emptyMap(),
            context = context,
            maxCount = 5
        )

        val topThreePackages = results.take(3).map { it.app.packageName }.toSet()
        assertTrue("Spotify should be in top 3 when audio connected", "com.spotify.music" in topThreePackages)
        assertTrue("YouTube Music should be in top 3 when audio connected", "com.google.android.apps.youtube.music" in topThreePackages)
        assertTrue("Audible should be in top 3 when audio connected", "com.audible.application" in topThreePackages)

        val spotify = results.first { it.app.packageName == "com.spotify.music" }
        assertEquals("Audio", spotify.reasonEn)
        assertEquals("Áudio", spotify.reasonPtBr)
        assertEquals("Áudio", spotify.reason(Locale("pt", "BR")))
        assertEquals("Audio", spotify.reason(Locale.US))

        // Camera (despite AppCategory.MEDIA) must NOT get audio boost ahead of music apps
        assertTrue(results.take(3).none { it.app.packageName == "com.android.camera2" })
    }

    @Test
    fun workdayWindowBoostsSlackGmailCalendarAndNotion() {
        val workdayContext = PredictionContext(
            hourOfDay = 14,
            isWeekend = false,
            isAudioOutputConnected = false,
            isWifiConnected = true
        )

        val results = predictContextualApps(
            apps = sampleApps,
            usageStats = emptyMap(),
            context = workdayContext,
            maxCount = 5
        )

        val topPackages = results.map { it.app.packageName }.toSet()
        assertTrue("Slack should be suggested during workday", "com.slack" in topPackages)
        assertTrue("Gmail should be suggested during workday", "com.google.android.gm" in topPackages)
        assertTrue("Calendar should be suggested during workday", "com.google.android.calendar" in topPackages)
        assertTrue("Notion should be suggested during workday", "notion.id" in topPackages)

        val slack = results.first { it.app.packageName == "com.slack" }
        assertEquals("Workday", slack.reasonEn)
        assertEquals("Trabalho", slack.reasonPtBr)

        // Same hour on weekend must NOT assign Workday boost
        val weekendResults = predictContextualApps(
            apps = sampleApps,
            usageStats = emptyMap(),
            context = workdayContext.copy(isWeekend = true),
            maxCount = 5
        )
        assertTrue(weekendResults.none { it.reasonEn == "Workday" })
    }

    @Test
    fun morningWindowBoostsWeatherMapsCalendarAndMail() {
        val morningContext = PredictionContext(
            hourOfDay = 7,
            isWeekend = false,
            isAudioOutputConnected = false,
            isWifiConnected = true
        )

        val results = predictContextualApps(
            apps = sampleApps,
            usageStats = emptyMap(),
            context = morningContext,
            maxCount = 5
        )

        val topPackages = results.map { it.app.packageName }.toSet()
        assertTrue("Weather News should be boosted in morning", "com.weather.forecast" in topPackages)
        assertTrue("Maps should be boosted in morning", "com.google.android.apps.maps" in topPackages)
        assertTrue("Gmail should be boosted in morning", "com.google.android.gm" in topPackages)
        assertTrue("Calendar should be boosted in morning", "com.google.android.calendar" in topPackages)

        val weatherApp = results.first { it.app.packageName == "com.weather.forecast" }
        assertEquals("Morning", weatherApp.reasonEn)
        assertEquals("Manhã", weatherApp.reasonPtBr)
    }

    @Test
    fun eveningWindowBoostsYouTubeNetflixAndKindle() {
        val eveningContext = PredictionContext(
            hourOfDay = 21,
            isWeekend = false,
            isAudioOutputConnected = false,
            isWifiConnected = true
        )

        val results = predictContextualApps(
            apps = sampleApps,
            usageStats = emptyMap(),
            context = eveningContext,
            maxCount = 5
        )

        val topPackages = results.map { it.app.packageName }.toSet()
        assertTrue("YouTube should be suggested in evening", "com.google.android.youtube" in topPackages)
        assertTrue("Netflix should be suggested in evening", "com.netflix.mediaclient" in topPackages)
        assertTrue("Kindle should be suggested in evening", "com.amazon.kindle" in topPackages)

        val youtube = results.first { it.app.packageName == "com.google.android.youtube" }
        assertEquals("Evening", youtube.reasonEn)
        assertEquals("Noite", youtube.reasonPtBr)
    }

    @Test
    fun usageFrequencyAndRecencyBoostFrequentlyAndRecentlyOpenedApps() {
        val neutralContext = PredictionContext(
            hourOfDay = 14,
            isWeekend = true,
            isAudioOutputConnected = false,
            isWifiConnected = true
        )
        val calc = app("com.android.calculator2", "Calculator", AppCategory.UTILITIES)
        val notes = app("com.example.toolA", "Tool Alpha", AppCategory.UTILITIES)
        val other = app("com.example.toolB", "Tool Beta", AppCategory.UTILITIES)
        val fresh = app("com.example.toolC", "Tool Gamma", AppCategory.UTILITIES)

        val now = 1_700_000_000_000L
        val usage = mapOf(
            calc.stableKey to AppUsageStat(launchCount = 40, lastLaunchedMillis = now - 60_000L),
            notes.stableKey to AppUsageStat(launchCount = 4, lastLaunchedMillis = now),
            other.stableKey to AppUsageStat(launchCount = 4, lastLaunchedMillis = now - 86_400_000L)
        )

        val results = predictContextualApps(
            apps = listOf(fresh, other, notes, calc),
            usageStats = usage,
            context = neutralContext,
            maxCount = 4
        )

        assertEquals(calc.packageName, results[0].app.packageName)
        assertEquals(notes.packageName, results[1].app.packageName)
        assertEquals(other.packageName, results[2].app.packageName)
        assertEquals(fresh.packageName, results[3].app.packageName)
        assertTrue(results[0].score > results[1].score)
        assertTrue(results[1].score > results[2].score)
        assertTrue(results[2].score > results[3].score)
    }

    @Test
    fun respectsMaxCountAndDeduplicatesRepeatedApps() {
        val spotify = app("com.spotify.music", "Spotify", AppCategory.MEDIA, activity = "Main")
        val spotifyDupKey = app("com.spotify.music", "Spotify", AppCategory.MEDIA, activity = "Main")
        val spotifySecondActivity = app("com.spotify.music", "Spotify Alt", AppCategory.MEDIA, activity = "Alt")
        val gmail = app("com.google.android.gm", "Gmail", AppCategory.COMMUNICATION)
        val slack = app("com.slack", "Slack", AppCategory.COMMUNICATION)
        val maps = app("com.google.android.apps.maps", "Maps", AppCategory.INTERNET)

        val context = PredictionContext(
            hourOfDay = 12,
            isWeekend = false,
            isAudioOutputConnected = true,
            isWifiConnected = true
        )

        val limited = predictContextualApps(
            apps = listOf(spotify, spotifyDupKey, spotifySecondActivity, gmail, slack, maps),
            usageStats = emptyMap(),
            context = context,
            maxCount = 3
        )

        assertEquals(3, limited.size)
        assertEquals(3, limited.map { it.app.packageName }.distinct().size)
        assertEquals(1, limited.count { it.app.packageName == "com.spotify.music" })

        val empty = predictContextualApps(
            apps = sampleApps,
            usageStats = emptyMap(),
            context = context,
            maxCount = 0
        )
        assertTrue(empty.isEmpty())
    }

    @Test
    fun pinnedFavoritesProvideGentleTieBreakWithoutOverridingStrongContext() {
        val calc = app("com.android.calculator2", "Calculator", AppCategory.UTILITIES)
        val spotify = app("com.spotify.music", "Spotify", AppCategory.MEDIA)
        val utilB = app("com.example.util", "Utility B", AppCategory.UTILITIES)

        // Neutral context: pinned favorite beats unpinned peer
        val neutral = PredictionContext(
            hourOfDay = 15,
            isWeekend = true,
            isAudioOutputConnected = false,
            isWifiConnected = true
        )
        val neutralRanked = predictContextualApps(
            apps = listOf(utilB, calc),
            usageStats = emptyMap(),
            context = neutral,
            pinnedFavorites = setOf(calc.stableKey),
            maxCount = 2
        )
        assertEquals(calc.packageName, neutralRanked.first().app.packageName)
        assertEquals("Favorite", neutralRanked.first().reasonEn)
        assertEquals("Favorito", neutralRanked.first().reasonPtBr)

        // Audio connected: Spotify still outranks pinned Calculator
        val audioContext = neutral.copy(isAudioOutputConnected = true)
        val audioRanked = predictContextualApps(
            apps = listOf(calc, spotify),
            usageStats = emptyMap(),
            context = audioContext,
            pinnedFavorites = setOf(calc.stableKey),
            maxCount = 2
        )
        assertEquals(spotify.packageName, audioRanked.first().app.packageName)
    }
}
