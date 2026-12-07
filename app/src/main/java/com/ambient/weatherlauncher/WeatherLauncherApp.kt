package com.ambient.weatherlauncher

import android.app.Application
import com.ambient.weatherlauncher.data.api.OpenAiImageService
import com.ambient.weatherlauncher.data.api.OpenMeteoApiService
import com.ambient.weatherlauncher.data.api.OpenMeteoClientFactory
import com.ambient.weatherlauncher.data.api.OpenWeatherApiService
import com.ambient.weatherlauncher.data.api.OpenWeatherClientFactory
import com.ambient.weatherlauncher.data.repository.AiBackdropRepository
import com.ambient.weatherlauncher.data.repository.CalendarRepository
import com.ambient.weatherlauncher.data.repository.GmailRepository
import com.ambient.weatherlauncher.data.repository.LocalPlaceGroundingService
import com.ambient.weatherlauncher.data.repository.LocationRepository
import com.ambient.weatherlauncher.data.repository.PreferencesStore
import com.ambient.weatherlauncher.data.repository.RecentDownloadsRepository
import com.ambient.weatherlauncher.data.repository.StudioAiOrganizerService
import com.ambient.weatherlauncher.data.repository.WeatherRepository
import com.ambient.weatherlauncher.service.HomeUnlockGuard
import com.ambient.weatherlauncher.service.LiveWallpaperSyncCoordinator
import com.ambient.weatherlauncher.service.LockScreenWallpaperSyncManager
import com.ambient.weatherlauncher.ui.widgets.WidgetHostManager

class WeatherLauncherApp : Application() {

    lateinit var preferencesStore: PreferencesStore
        private set

    lateinit var locationRepository: LocationRepository
        private set

    lateinit var apiService: OpenWeatherApiService
        private set

    lateinit var openMeteoApiService: OpenMeteoApiService
        private set

    lateinit var weatherRepository: WeatherRepository
        private set

    lateinit var openAiImageService: OpenAiImageService
        private set

    lateinit var localPlaceGroundingService: LocalPlaceGroundingService
        private set

    lateinit var aiBackdropRepository: AiBackdropRepository
        private set

    lateinit var widgetHostManager: WidgetHostManager
        private set

    lateinit var gmailRepository: GmailRepository
        private set

    lateinit var calendarRepository: CalendarRepository
        private set

    lateinit var lockScreenWallpaperSyncManager: LockScreenWallpaperSyncManager
        private set

    lateinit var liveWallpaperSyncCoordinator: LiveWallpaperSyncCoordinator
        private set

    lateinit var studioAiOrganizerService: StudioAiOrganizerService
        private set

    lateinit var homeUnlockGuard: HomeUnlockGuard
        private set

    lateinit var recentDownloadsRepository: RecentDownloadsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesStore = PreferencesStore(this)
        locationRepository = LocationRepository(this)
        apiService = OpenWeatherClientFactory.create()
        openMeteoApiService = OpenMeteoClientFactory.create()
        weatherRepository = WeatherRepository(
            apiService = apiService,
            openMeteoApiService = openMeteoApiService,
            preferencesStore = preferencesStore,
            locationRepository = locationRepository
        )
        openAiImageService = OpenAiImageService()
        localPlaceGroundingService = LocalPlaceGroundingService(
            context = this,
            openAiImageService = openAiImageService
        )
        aiBackdropRepository = AiBackdropRepository(
            context = this,
            openAiImageService = openAiImageService,
            localPlaceGroundingService = localPlaceGroundingService,
            preferencesStore = preferencesStore
        )
        widgetHostManager = WidgetHostManager(this)
        gmailRepository = GmailRepository(
            context = this,
            preferencesStore = preferencesStore
        )
        calendarRepository = CalendarRepository(this)
        lockScreenWallpaperSyncManager = LockScreenWallpaperSyncManager(
            context = this,
            preferencesStore = preferencesStore
        )
        liveWallpaperSyncCoordinator = LiveWallpaperSyncCoordinator(
            preferencesStore = preferencesStore,
            weatherRepository = weatherRepository,
            aiBackdropRepository = aiBackdropRepository
        )
        studioAiOrganizerService = StudioAiOrganizerService()
        homeUnlockGuard = HomeUnlockGuard(this).also { it.register() }
        recentDownloadsRepository = RecentDownloadsRepository(this)
    }
}
