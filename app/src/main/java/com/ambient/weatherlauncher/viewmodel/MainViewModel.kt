package com.ambient.weatherlauncher.viewmodel

import android.app.Application
import android.app.PendingIntent
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ambient.weatherlauncher.WeatherLauncherApp
import com.ambient.weatherlauncher.data.model.AiBackdropMetadata
import com.ambient.weatherlauncher.data.model.AiDailyGenerationUsage
import com.ambient.weatherlauncher.data.model.AiDailyQuotaPolicy
import com.ambient.weatherlauncher.data.model.AiGenerationStatus
import com.ambient.weatherlauncher.data.model.AiSceneCachePolicy
import com.ambient.weatherlauncher.data.model.AiScenePromptBuilder
import com.ambient.weatherlauncher.data.model.AiVisualStyle
import com.ambient.weatherlauncher.data.model.AppExperienceMode
import com.ambient.weatherlauncher.data.model.AppUsageStat
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.CalendarUiState
import com.ambient.weatherlauncher.data.model.DashboardNotification
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceConfig
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceDefaults
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.WidgetGlobalStyleMapper
import com.ambient.weatherlauncher.data.model.GmailAccountConfig
import com.ambient.weatherlauncher.data.model.GmailFilterTab
import com.ambient.weatherlauncher.data.model.GmailLogic
import com.ambient.weatherlauncher.data.model.GmailMessageItem
import com.ambient.weatherlauncher.data.model.GmailSyncStatus
import com.ambient.weatherlauncher.data.model.GmailUiState
import com.ambient.weatherlauncher.data.model.HomeAppFolder
import com.ambient.weatherlauncher.data.model.HomeAppShortcut
import com.ambient.weatherlauncher.data.model.HomeDockConfig
import com.ambient.weatherlauncher.data.model.HomeLayoutMode
import com.ambient.weatherlauncher.data.model.HomeScreenIcon
import com.ambient.weatherlauncher.data.model.HomeScreenTemplate
import com.ambient.weatherlauncher.data.model.HomeShortcutPoint
import com.ambient.weatherlauncher.data.model.HomeWorkspaceConfig
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.RecentDownloadItem
import com.ambient.weatherlauncher.data.model.RecentDownloadsUiState
import com.ambient.weatherlauncher.data.model.StudioAiOrganizerEngine
import com.ambient.weatherlauncher.data.model.StudioNanoAvailabilityState
import com.ambient.weatherlauncher.data.model.StudioNanoDownloadState
import com.ambient.weatherlauncher.data.model.StudioOrganizeMode
import com.ambient.weatherlauncher.data.model.StudioOrganizerUiState
import com.ambient.weatherlauncher.data.model.StudioTransitionPlanner
import com.ambient.weatherlauncher.data.model.StudioTransitionTrigger
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetDefaults
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetThemeStyleSpec
import com.ambient.weatherlauncher.data.model.classifyAppCategory
import com.ambient.weatherlauncher.data.model.computeSeasonForLocation
import com.ambient.weatherlauncher.data.repository.AiBackdropResult
import com.ambient.weatherlauncher.data.repository.WeatherSyncResult
import com.ambient.weatherlauncher.service.DashboardNotificationListener
import com.ambient.weatherlauncher.service.LockWallpaperSyncOutcome
import com.ambient.weatherlauncher.ui.canvas.WeatherSkyPalettes
import com.ambient.weatherlauncher.ui.theme.appStrings
import com.ambient.weatherlauncher.ui.theme.isPortuguese
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.Collator
import java.util.Locale

sealed interface WeatherSyncStatus {
    data object Idle : WeatherSyncStatus
    data object Syncing : WeatherSyncStatus
    data object Synced : WeatherSyncStatus
    data object MissingApiKey : WeatherSyncStatus
    data object LocationPermissionRequired : WeatherSyncStatus
    data class Error(val message: String) : WeatherSyncStatus
}

data class DashboardUiState(
    val settings: LauncherSettings = LauncherSettings(),
    val weather: WeatherSnapshot? = null,
    val syncStatus: WeatherSyncStatus = WeatherSyncStatus.Idle,
    val aiBackdrop: AiBackdropMetadata? = null,
    val aiStatus: AiGenerationStatus = AiGenerationStatus.Idle,
    val aiDailyUsageCount: Int = 0,
    val aiDailyAutoLimit: Int = AiDailyQuotaPolicy.DEFAULT_DAILY_AUTO_LIMIT,
    val hasEffectiveOpenAiKey: Boolean = false,
    val notifications: List<DashboardNotification> = emptyList(),
    val isNotificationAccessEnabled: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val isDefaultHomeLauncher: Boolean = false,
    val isLiveWallpaperActiveOnLockScreen: Boolean = false,
    val isLiveWallpaperActiveOnHomeScreen: Boolean = false,
    val hasEffectiveApiKey: Boolean = false,
    val boundWidgets: List<BoundWidgetConfig> = emptyList(),
    val weatherWidgets: List<WeatherWidgetConfig> = WeatherWidgetDefaults.defaultWidgets(),
    val homeShortcuts: List<HomeAppShortcut> = emptyList(),
    val homeFolders: List<HomeAppFolder> = emptyList(),
    val isWidgetEditMode: Boolean = false,
    val launchableApps: List<LaunchableApp> = emptyList(),
    val isLoadingApps: Boolean = false,
    val drawerWorkspace: DrawerWorkspaceConfig = DrawerWorkspaceDefaults.seedInitialWorkspace(emptyList()),
    val appUsageStats: Map<String, AppUsageStat> = emptyMap(),
    val gmailState: GmailUiState = GmailUiState(),
    val calendarState: CalendarUiState = CalendarUiState(),
    val studioOrganizer: StudioOrganizerUiState = StudioOrganizerUiState(),
    val homeWorkspace: HomeWorkspaceConfig = HomeWorkspaceConfig(),
    val recentDownloads: RecentDownloadsUiState = RecentDownloadsUiState()
)

private data class WeatherSourceConfigKey(
    val customApiKey: String,
    val locationModeName: String,
    val manualCity: String,
    val manualLat: Double?,
    val manualLon: Double?
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as WeatherLauncherApp
    private val preferencesStore = app.preferencesStore
    private val weatherRepository = app.weatherRepository
    private val aiBackdropRepository = app.aiBackdropRepository
    private val locationRepository = app.locationRepository
    private val gmailRepository = app.gmailRepository
    private val calendarRepository = app.calendarRepository
    private val lockScreenWallpaperSyncManager = app.lockScreenWallpaperSyncManager
    private val studioAiOrganizerService = app.studioAiOrganizerService
    private val recentDownloadsRepository = app.recentDownloadsRepository
    val widgetHostManager = app.widgetHostManager

    private val syncStatusFlow = MutableStateFlow<WeatherSyncStatus>(WeatherSyncStatus.Idle)
    private val aiStatusFlow = MutableStateFlow<AiGenerationStatus>(AiGenerationStatus.Idle)
    private val isNotificationAccessFlow = MutableStateFlow(
        DashboardNotificationListener.isNotificationAccessEnabled(application)
    )
    private val hasLocationPermissionFlow = MutableStateFlow(
        locationRepository.hasLocationPermission()
    )
    private val isDefaultHomeLauncherFlow = MutableStateFlow(
        checkIsDefaultHomeLauncher(application)
    )
    private val isLiveWallpaperActiveOnLockScreenFlow = MutableStateFlow(
        lockScreenWallpaperSyncManager.isLiveWallpaperActiveOnLockScreen()
    )
    private val isLiveWallpaperActiveOnHomeScreenFlow = MutableStateFlow(
        lockScreenWallpaperSyncManager.isLiveWallpaperActiveOnHomeScreen()
    )
    private val isWidgetEditModeFlow = MutableStateFlow(false)
    private val launchableAppsFlow = MutableStateFlow<List<LaunchableApp>>(emptyList())
    private val isLoadingAppsFlow = MutableStateFlow(false)
    private val selectedGmailFilterFlow = MutableStateFlow(GmailFilterTab.ALL)
    private val selectedGmailAccountFlow = MutableStateFlow<String?>(null)
    private val studioOrganizerFlow = MutableStateFlow(StudioOrganizerUiState())
    private val recentDownloadsFlow = MutableStateFlow(
        RecentDownloadsUiState(hasAccess = recentDownloadsRepository.hasDownloadsAccess())
    )
    private val calendarUiStateFlow = MutableStateFlow(
        CalendarUiState(hasPermission = calendarRepository.hasCalendarPermission())
    )
    private var isCalendarObserverRegistered: Boolean = false
    private var calendarSyncJob: Job? = null
    private var calendarPollingJob: Job? = null
    private val calendarObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refreshCalendarEvents()
        }
    }

    private val isForegroundFlow = MutableStateFlow(true)
    private var pollingJob: Job? = null
    private var gmailPollingJob: Job? = null
    private var gmailOAuthJob: Job? = null
    private var aiGenerationJob: Job? = null
    private var studioOrganizeJob: Job? = null
    private var studioDownloadJob: Job? = null
    private var previousWorkspaceBeforeAiOrganize: DrawerWorkspaceConfig? = null
    private var inFlightSceneKey: String? = null
    private var lastAutoFailedSceneKey: String? = null
    private var lastAutoFailedAtMillis: Long = 0L
    private var lastAutoFailedOpenAiKey: String = ""

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadInstalledApps()
        }
    }

    private val gmailUiStateFlow: StateFlow<GmailUiState> = combine(
        gmailRepository.syncPreferencesFlow,
        gmailRepository.cachedRemoteMessagesFlow,
        gmailRepository.cachedNotifMessagesFlow,
        DashboardNotificationListener.gmailNotificationFeed,
        gmailRepository.syncStatus,
        isNotificationAccessFlow,
        gmailRepository.isOAuthPending,
        gmailRepository.loadedBodies,
        gmailRepository.loadingBodyIds,
        selectedGmailFilterFlow,
        selectedGmailAccountFlow
    ) { values ->
        val prefs = values[0] as com.ambient.weatherlauncher.data.model.GmailSyncPreferences
        @Suppress("UNCHECKED_CAST")
        val remoteMessages = values[1] as List<GmailMessageItem>
        @Suppress("UNCHECKED_CAST")
        val persistedNotifMessages = values[2] as List<GmailMessageItem>
        @Suppress("UNCHECKED_CAST")
        val liveNotifs = values[3] as List<com.ambient.weatherlauncher.data.model.LiveGmailNotificationItem>
        val gStatus = values[4] as GmailSyncStatus
        val notifAccess = values[5] as Boolean
        val oauthPending = values[6] as Boolean
        @Suppress("UNCHECKED_CAST")
        val loadedBodies = values[7] as Map<String, String>
        @Suppress("UNCHECKED_CAST")
        val loadingBodyIds = values[8] as Set<String>
        val selectedFilter = values[9] as GmailFilterTab
        val selectedAccount = values[10] as String?

        val (visibleNotifMessages, _) = GmailLogic.mergeNotificationFeedWithArchive(
            liveFeed = liveNotifs,
            persistedNotificationMessages = persistedNotifMessages,
            syncedRemoteAccounts = prefs.accounts,
            includeNotificationStream = prefs.includeNotificationStream
        )

        val mergedAll = (remoteMessages + visibleNotifMessages)
            .distinctBy { it.id }
            .sortedByDescending { it.timestampMillis }

        val availableAccounts = (prefs.accounts.map { it.email } + mergedAll.map { it.accountEmail })
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("Gmail", ignoreCase = true) }
            .distinctBy { it.lowercase(Locale.ROOT) }

        val activeAccountFilter = selectedAccount?.takeIf { sel ->
            availableAccounts.any { it.equals(sel, ignoreCase = true) } ||
                mergedAll.any { it.accountEmail.equals(sel, ignoreCase = true) }
        }

        val accountScoped = if (activeAccountFilter == null) {
            mergedAll
        } else {
            mergedAll.filter { it.accountEmail.equals(activeAccountFilter, ignoreCase = true) }
        }

        val filtered = GmailLogic.filterAndSortMessages(
            messages = mergedAll,
            filter = selectedFilter,
            selectedAccountEmail = activeAccountFilter
        )

        val reportedUnread = if (activeAccountFilter != null) {
            prefs.accounts
                .filter { it.enabled && it.email.equals(activeAccountFilter, ignoreCase = true) }
                .sumOf { it.lastReportedUnreadCount ?: 0 }
        } else {
            prefs.accounts
                .filter { it.enabled }
                .sumOf { it.lastReportedUnreadCount ?: 0 }
        }
        val localUnread = accountScoped.count { it.isUnread }

        GmailUiState(
            messages = mergedAll,
            filteredMessages = filtered,
            preferences = prefs,
            selectedFilter = selectedFilter,
            selectedAccountEmail = activeAccountFilter,
            availableAccountEmails = availableAccounts,
            unreadCount = maxOf(localUnread, reportedUnread),
            starredCount = accountScoped.count { it.isStarred },
            syncStatus = gStatus,
            isNotificationAccessEnabled = notifAccess,
            isOAuthSignInPending = oauthPending,
            loadingBodyMessageIds = loadingBodyIds,
            loadedBodiesById = loadedBodies
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = GmailUiState(isNotificationAccessEnabled = isNotificationAccessFlow.value)
    )

    val uiState: StateFlow<DashboardUiState> = combine(
        preferencesStore.settingsFlow,
        weatherRepository.cachedWeatherFlow,
        syncStatusFlow,
        aiBackdropRepository.cachedBackdropFlow,
        aiStatusFlow,
        DashboardNotificationListener.notifications,
        isNotificationAccessFlow,
        hasLocationPermissionFlow,
        isWidgetEditModeFlow,
        launchableAppsFlow,
        isLoadingAppsFlow,
        isDefaultHomeLauncherFlow,
        preferencesStore.drawerWorkspaceFlow,
        preferencesStore.appUsageStatsFlow,
        gmailUiStateFlow,
        aiBackdropRepository.dailyUsageFlow,
        isLiveWallpaperActiveOnLockScreenFlow,
        studioOrganizerFlow,
        calendarUiStateFlow,
        preferencesStore.homeWorkspaceFlow,
        recentDownloadsFlow,
        isLiveWallpaperActiveOnHomeScreenFlow
    ) { values ->
        val settings = values[0] as LauncherSettings
        val weather = values[1] as WeatherSnapshot?
        val syncStatus = values[2] as WeatherSyncStatus
        val nowMillisForUi = System.currentTimeMillis()
        val cachedBackdrop = (values[3] as AiBackdropMetadata?)?.takeIf { meta ->
            meta.filePath.isNotBlank() &&
                File(meta.filePath).exists() &&
                AiSceneCachePolicy.isWithinTtl(meta.generatedAtMillis, nowMillisForUi)
        }
        val aiStatus = values[4] as AiGenerationStatus
        @Suppress("UNCHECKED_CAST")
        val rawNotifications = values[5] as List<DashboardNotification>
        val notificationAccess = values[6] as Boolean
        val locationPermission = values[7] as Boolean
        val editMode = values[8] as Boolean
        @Suppress("UNCHECKED_CAST")
        val apps = values[9] as List<LaunchableApp>
        val loadingApps = values[10] as Boolean
        val isDefaultHome = values[11] as Boolean
        val rawDrawerWorkspace = values[12] as DrawerWorkspaceConfig?
        @Suppress("UNCHECKED_CAST")
        val usageStats = values[13] as Map<String, AppUsageStat>
        val gmailState = values[14] as GmailUiState
        val rawDailyUsage = values[15] as AiDailyGenerationUsage
        val isLiveWallpaperActiveOnLock = values[16] as Boolean
        val studioOrganizer = values[17] as StudioOrganizerUiState
        val calendarState = values[18] as CalendarUiState
        val homeWorkspace = values[19] as HomeWorkspaceConfig
        val recentDownloads = values[20] as RecentDownloadsUiState
        val isLiveWallpaperActiveOnHome = values[21] as Boolean
        val activeScreen = homeWorkspace.activeScreen
        val normalizedDailyUsage = AiDailyQuotaPolicy.normalizedForDate(
            usage = rawDailyUsage,
            todayDateKey = AiDailyQuotaPolicy.localDateKey(nowMillisForUi)
        )

        val resolvedWorkspace = DrawerWorkspaceDefaults.normalizeWorkspace(rawDrawerWorkspace, apps)

        val filteredNotifications = if (settings.allowAllNotificationApps) {
            rawNotifications
        } else {
            rawNotifications.filter { notification ->
                settings.allowedNotificationPackages.contains(notification.packageName)
            }
        }

        DashboardUiState(
            settings = settings,
            weather = weather,
            syncStatus = syncStatus,
            aiBackdrop = cachedBackdrop,
            aiStatus = aiStatus,
            aiDailyUsageCount = normalizedDailyUsage.count,
            aiDailyAutoLimit = AiDailyQuotaPolicy.DEFAULT_DAILY_AUTO_LIMIT,
            hasEffectiveOpenAiKey = aiBackdropRepository.resolveEffectiveOpenAiKey(settings).isNotBlank(),
            notifications = filteredNotifications,
            isNotificationAccessEnabled = notificationAccess,
            hasLocationPermission = locationPermission,
            isDefaultHomeLauncher = isDefaultHome,
            isLiveWallpaperActiveOnLockScreen = isLiveWallpaperActiveOnLock,
            isLiveWallpaperActiveOnHomeScreen = isLiveWallpaperActiveOnHome,
            hasEffectiveApiKey = weatherRepository.resolveEffectiveApiKey(settings).isNotBlank(),
            boundWidgets = activeScreen.boundWidgets,
            weatherWidgets = activeScreen.weatherWidgets,
            homeShortcuts = activeScreen.homeShortcuts,
            homeFolders = activeScreen.homeFolders,
            isWidgetEditMode = editMode,
            launchableApps = apps,
            isLoadingApps = loadingApps,
            drawerWorkspace = resolvedWorkspace,
            appUsageStats = usageStats,
            gmailState = gmailState,
            calendarState = calendarState,
            studioOrganizer = studioOrganizer,
            homeWorkspace = homeWorkspace,
            recentDownloads = recentDownloads
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState(
            isNotificationAccessEnabled = isNotificationAccessFlow.value,
            hasLocationPermission = hasLocationPermissionFlow.value,
            isDefaultHomeLauncher = isDefaultHomeLauncherFlow.value,
            isLiveWallpaperActiveOnLockScreen = isLiveWallpaperActiveOnLockScreenFlow.value,
            isLiveWallpaperActiveOnHomeScreen = isLiveWallpaperActiveOnHomeScreenFlow.value
        )
    )

    init {
        registerPackageUpdates()
        observeWeatherSourceChanges()
        observeAiBackdropContext()
        observeLockScreenWallpaperSync()
        observeGmailFeedAndPolling()
        observeCalendarPolling()
        loadInstalledApps()
        refreshStudioAiAvailability()
        refreshRecentDownloads()
    }

    override fun onCleared() {
        super.onCleared()
        gmailRepository.cancelOAuthPkce()
        studioAiOrganizerService.close()
        if (isCalendarObserverRegistered) {
            runCatching { getApplication<Application>().contentResolver.unregisterContentObserver(calendarObserver) }
            isCalendarObserverRegistered = false
        }
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
    }

    private fun registerPackageUpdates() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            getApplication(),
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    private fun checkIsDefaultHomeLauncher(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun setForegroundActive(active: Boolean) {
        isForegroundFlow.value = active
    }

    private fun observeAiBackdropContext() {
        viewModelScope.launch {
            val phaseTickFlow = flow {
                emit(System.currentTimeMillis())
                while (true) {
                    delay(AI_PHASE_CHECK_INTERVAL_MS)
                    isForegroundFlow.first { it }
                    emit(System.currentTimeMillis())
                }
            }
            combine(
                preferencesStore.settingsFlow,
                weatherRepository.cachedWeatherFlow,
                aiBackdropRepository.cachedBackdropFlow,
                phaseTickFlow
            ) { settings, weather, cached, _ ->
                Triple(settings, weather, cached)
            }.collect { (settings, weather, cached) ->
                if (!settings.enableAiBackdrop) {
                    if (aiStatusFlow.value !is AiGenerationStatus.Generating) {
                        aiStatusFlow.value = AiGenerationStatus.Idle
                    }
                    return@collect
                }
                if (weather == null) {
                    return@collect
                }
                if (aiBackdropRepository.resolveEffectiveOpenAiKey(settings).isBlank()) {
                    aiStatusFlow.value = AiGenerationStatus.MissingApiKey
                    return@collect
                }
                val nowMillis = System.currentTimeMillis()
                val nowEpochSec = nowMillis / 1000L
                val phase = WeatherSkyPalettes.compute(weather, nowEpochSec).phase
                val season = computeSeasonForLocation(
                    epochSec = nowEpochSec,
                    timezoneOffsetSec = weather.timezoneOffsetSec,
                    latitude = weather.latitude
                )
                val targetSceneKey = AiScenePromptBuilder.buildSceneKey(
                    weather = weather,
                    phase = phase,
                    season = season,
                    style = settings.aiVisualStyle
                )

                val cachedValid = cached != null &&
                    cached.filePath.isNotBlank() &&
                    File(cached.filePath).exists() &&
                    AiSceneCachePolicy.matchesScene(
                        entry = cached,
                        targetSceneKey = targetSceneKey,
                        latitude = weather.latitude,
                        longitude = weather.longitude,
                        nowMillis = nowMillis
                    )

                if (cachedValid) {
                    if (aiGenerationJob?.isActive == true && inFlightSceneKey != targetSceneKey) {
                        aiGenerationJob?.cancel()
                        inFlightSceneKey = null
                    }
                    if (aiGenerationJob?.isActive != true) {
                        aiStatusFlow.value = AiGenerationStatus.Ready(cached!!)
                    }
                    return@collect
                }

                // Look up the 15-day multi-scene cache before hitting OpenAI
                val reusable = aiBackdropRepository.findAndActivateCachedBackdrop(
                    weather = weather,
                    phase = phase,
                    settings = settings,
                    nowMillis = nowMillis
                )
                if (reusable != null) {
                    if (aiGenerationJob?.isActive == true && inFlightSceneKey != targetSceneKey) {
                        aiGenerationJob?.cancel()
                        inFlightSceneKey = null
                    }
                    aiStatusFlow.value = AiGenerationStatus.Ready(reusable)
                } else if (aiGenerationJob?.isActive != true || inFlightSceneKey != targetSceneKey) {
                    val effectiveKey = aiBackdropRepository.resolveEffectiveOpenAiKey(settings)
                    val inCooldown = lastAutoFailedSceneKey == targetSceneKey &&
                        lastAutoFailedOpenAiKey == effectiveKey &&
                        (nowMillis - lastAutoFailedAtMillis) < AUTO_RETRY_COOLDOWN_MS
                    if (inCooldown) {
                        return@collect
                    }
                    aiGenerationJob?.cancel()
                    launchAiGeneration(
                        weather = weather,
                        settings = settings,
                        explicitSceneKey = targetSceneKey,
                        forceRefresh = false,
                        isManual = false
                    )
                }
            }
        }
    }

    fun regenerateAiBackdropNow() {
        viewModelScope.launch {
            val settings = preferencesStore.settingsFlow.first()
            val weather = weatherRepository.cachedWeatherFlow.first()
            if (weather == null) {
                aiStatusFlow.value = AiGenerationStatus.Error(appStrings().waitingWeatherForAiError)
                return@launch
            }
            if (aiBackdropRepository.resolveEffectiveOpenAiKey(settings).isBlank()) {
                aiStatusFlow.value = AiGenerationStatus.MissingApiKey
                return@launch
            }
            lastAutoFailedSceneKey = null
            lastAutoFailedAtMillis = 0L
            aiGenerationJob?.cancel()
            launchAiGeneration(weather = weather, settings = settings, forceRefresh = true, isManual = true)
        }
    }

    fun selectAiVisualStyle(style: AiVisualStyle) {
        viewModelScope.launch {
            val current = preferencesStore.settingsFlow.first()
            val updated = current.copy(aiVisualStyle = style)
            preferencesStore.saveSettings(updated)
            if (!updated.enableAiBackdrop) {
                return@launch
            }
            val weather = weatherRepository.cachedWeatherFlow.first() ?: return@launch
            if (aiBackdropRepository.resolveEffectiveOpenAiKey(updated).isBlank()) {
                aiStatusFlow.value = AiGenerationStatus.MissingApiKey
                return@launch
            }

            val nowMillis = System.currentTimeMillis()
            val nowEpochSec = nowMillis / 1000L
            val phase = WeatherSkyPalettes.compute(weather, nowEpochSec).phase
            val season = computeSeasonForLocation(
                epochSec = nowEpochSec,
                timezoneOffsetSec = weather.timezoneOffsetSec,
                latitude = weather.latitude
            )
            val targetSceneKey = AiScenePromptBuilder.buildSceneKey(
                weather = weather,
                phase = phase,
                season = season,
                style = style
            )

            lastAutoFailedSceneKey = null
            lastAutoFailedAtMillis = 0L

            val cachedScene = aiBackdropRepository.findAndActivateCachedBackdrop(
                weather = weather,
                phase = phase,
                settings = updated,
                nowMillis = nowMillis
            )
            if (cachedScene != null) {
                aiGenerationJob?.cancel()
                inFlightSceneKey = null
                aiStatusFlow.value = AiGenerationStatus.Ready(cachedScene)
                return@launch
            }

            aiGenerationJob?.cancel()
            launchAiGeneration(
                weather = weather,
                settings = updated,
                explicitSceneKey = targetSceneKey,
                forceRefresh = false,
                isManual = true
            )
        }
    }

    fun saveSettingsAndRegenerateAi(updated: LauncherSettings) {
        viewModelScope.launch {
            val previous = preferencesStore.settingsFlow.first()
            preferencesStore.saveSettings(updated)
            if (hasWeatherSourceChanged(previous, updated)) {
                refreshWeatherNow()
            }
            val weather = weatherRepository.cachedWeatherFlow.first()
            if (weather == null) {
                aiStatusFlow.value = AiGenerationStatus.Error(appStrings().waitingWeatherForAiError)
                return@launch
            }
            if (aiBackdropRepository.resolveEffectiveOpenAiKey(updated).isBlank()) {
                aiStatusFlow.value = AiGenerationStatus.MissingApiKey
                return@launch
            }
            lastAutoFailedSceneKey = null
            lastAutoFailedAtMillis = 0L
            aiGenerationJob?.cancel()
            launchAiGeneration(weather = weather, settings = updated, forceRefresh = true, isManual = true)
        }
    }

    private fun launchAiGeneration(
        weather: WeatherSnapshot,
        settings: LauncherSettings,
        explicitSceneKey: String? = null,
        forceRefresh: Boolean = false,
        isManual: Boolean = false
    ) {
        val nowEpochSec = System.currentTimeMillis() / 1000L
        val phase = WeatherSkyPalettes.compute(weather, nowEpochSec).phase
        val season = computeSeasonForLocation(
            epochSec = nowEpochSec,
            timezoneOffsetSec = weather.timezoneOffsetSec,
            latitude = weather.latitude
        )
        val sceneKey = explicitSceneKey ?: AiScenePromptBuilder.buildSceneKey(
            weather = weather,
            phase = phase,
            season = season,
            style = settings.aiVisualStyle
        )
        val summary = AiScenePromptBuilder.buildContextSummaryPtBr(weather, phase, season)
        val effectiveOpenAiKey = aiBackdropRepository.resolveEffectiveOpenAiKey(settings)

        inFlightSceneKey = sceneKey
        aiGenerationJob = viewModelScope.launch {
            try {
                aiStatusFlow.value = AiGenerationStatus.Generating(summary)
                aiStatusFlow.value = when (
                    val result = aiBackdropRepository.generateBackdrop(
                        weather = weather,
                        phase = phase,
                        settings = settings,
                        forceRefresh = forceRefresh,
                        isManual = isManual
                    )
                ) {
                    is AiBackdropResult.Success -> {
                        lastAutoFailedSceneKey = null
                        lastAutoFailedAtMillis = 0L
                        AiGenerationStatus.Ready(result.metadata)
                    }
                    AiBackdropResult.MissingApiKey -> AiGenerationStatus.MissingApiKey
                    is AiBackdropResult.DailyAutoLimitReached -> {
                        AiGenerationStatus.DailyAutoLimitReached(
                            usedCount = result.usedCount,
                            limit = result.limit
                        )
                    }
                    is AiBackdropResult.Error -> {
                        if (!isManual) {
                            lastAutoFailedSceneKey = sceneKey
                            lastAutoFailedAtMillis = System.currentTimeMillis()
                            lastAutoFailedOpenAiKey = effectiveOpenAiKey
                        }
                        AiGenerationStatus.Error(result.message)
                    }
                }
            } finally {
                if (inFlightSceneKey == sceneKey) {
                    inFlightSceneKey = null
                }
            }
        }
    }

    private fun observeWeatherSourceChanges() {
        viewModelScope.launch {
            preferencesStore.settingsFlow
                .map { s ->
                    WeatherSourceConfigKey(
                        customApiKey = s.customApiKey,
                        locationModeName = s.locationMode.name,
                        manualCity = s.manualCity,
                        manualLat = s.manualLat,
                        manualLon = s.manualLon
                    )
                }
                .distinctUntilChanged()
                .collect {
                    restartWeatherPolling()
                }
        }
    }

    private fun restartWeatherPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                isForegroundFlow.first { it }
                refreshWeatherNow()
                delay(WEATHER_REFRESH_INTERVAL_MS)
            }
        }
    }

    fun refreshWeatherNow() {
        viewModelScope.launch {
            if (syncStatusFlow.value is WeatherSyncStatus.Syncing) return@launch
            syncStatusFlow.value = WeatherSyncStatus.Syncing

            val currentSettings = preferencesStore.settingsFlow.first()
            hasLocationPermissionFlow.value = locationRepository.hasLocationPermission()

            syncStatusFlow.value = when (val result = weatherRepository.refreshWeather(currentSettings)) {
                is WeatherSyncResult.Success -> WeatherSyncStatus.Synced
                WeatherSyncResult.MissingApiKey -> WeatherSyncStatus.MissingApiKey
                WeatherSyncResult.LocationPermissionRequired -> WeatherSyncStatus.LocationPermissionRequired
                is WeatherSyncResult.Error -> WeatherSyncStatus.Error(result.message)
            }
        }
    }

    fun refreshPermissionStates() {
        val hadLocation = hasLocationPermissionFlow.value
        val hasLocationNow = locationRepository.hasLocationPermission()
        hasLocationPermissionFlow.value = hasLocationNow
        isDefaultHomeLauncherFlow.value = checkIsDefaultHomeLauncher(getApplication())
        isLiveWallpaperActiveOnLockScreenFlow.value =
            lockScreenWallpaperSyncManager.isLiveWallpaperActiveOnLockScreen()
        isLiveWallpaperActiveOnHomeScreenFlow.value =
            lockScreenWallpaperSyncManager.isLiveWallpaperActiveOnHomeScreen()
        isNotificationAccessFlow.value =
            DashboardNotificationListener.isNotificationAccessEnabled(getApplication())

        val hasCalendarNow = calendarRepository.hasCalendarPermission()
        if (hasCalendarNow != calendarUiStateFlow.value.hasPermission || hasCalendarNow) {
            calendarUiStateFlow.value = calendarUiStateFlow.value.copy(hasPermission = hasCalendarNow)
            if (hasCalendarNow) {
                ensureCalendarObserverRegistered()
                refreshCalendarEvents()
            } else {
                calendarUiStateFlow.value = calendarUiStateFlow.value.copy(
                    events = emptyList(),
                    calendars = emptyList(),
                    errorMessage = null
                )
            }
        }

        if (isNotificationAccessFlow.value) {
            DashboardNotificationListener.refreshActiveNotifications()
        }

        if (!hadLocation && hasLocationNow) {
            refreshWeatherNow()
        }
        refreshRecentDownloads()
    }

    private fun observeLockScreenWallpaperSync() {
        viewModelScope.launch {
            combine(
                preferencesStore.settingsFlow,
                weatherRepository.cachedWeatherFlow,
                aiBackdropRepository.cachedBackdropFlow
            ) { settings, weather, backdrop ->
                Triple(settings, weather, backdrop)
            }
                .distinctUntilChanged()
                .collectLatest { (settings, weather, backdrop) ->
                    delay(700L)
                    if (settings.autoSyncLockScreenWallpaper) {
                        lockScreenWallpaperSyncManager.syncStaticLockScreenIfNeeded(
                            settings = settings,
                            weather = weather,
                            backdrop = backdrop,
                            force = false
                        )
                    }
                    isLiveWallpaperActiveOnLockScreenFlow.value =
                        lockScreenWallpaperSyncManager.isLiveWallpaperActiveOnLockScreen()
                    isLiveWallpaperActiveOnHomeScreenFlow.value =
                        lockScreenWallpaperSyncManager.isLiveWallpaperActiveOnHomeScreen()
                }
        }
    }

    fun syncLockScreenWallpaperNow(
        overrideSettings: LauncherSettings? = null,
        onResult: (LockWallpaperSyncOutcome) -> Unit = {}
    ) {
        viewModelScope.launch {
            val settings = if (overrideSettings != null) {
                preferencesStore.saveSettings(overrideSettings)
                overrideSettings
            } else {
                preferencesStore.settingsFlow.first()
            }
            val weather = weatherRepository.cachedWeatherFlow.first()
            val backdrop = aiBackdropRepository.cachedBackdropFlow.first()
            val outcome = lockScreenWallpaperSyncManager.syncStaticLockScreenIfNeeded(
                settings = settings,
                weather = weather,
                backdrop = backdrop,
                force = true
            )
            isLiveWallpaperActiveOnLockScreenFlow.value =
                lockScreenWallpaperSyncManager.isLiveWallpaperActiveOnLockScreen()
            isLiveWallpaperActiveOnHomeScreenFlow.value =
                lockScreenWallpaperSyncManager.isLiveWallpaperActiveOnHomeScreen()
            onResult(outcome)
        }
    }

    fun buildLiveWallpaperChooserIntent(): Intent =
        lockScreenWallpaperSyncManager.buildLiveWallpaperChooserIntent()

    fun saveSettings(updated: LauncherSettings) {
        viewModelScope.launch {
            val previous = preferencesStore.settingsFlow.first()
            if (previous.customOpenAiApiKey != updated.customOpenAiApiKey ||
                (!previous.enableAiBackdrop && updated.enableAiBackdrop)
            ) {
                lastAutoFailedSceneKey = null
                lastAutoFailedAtMillis = 0L
            }
            preferencesStore.saveSettings(updated)
            if (hasWeatherSourceChanged(previous, updated)) {
                refreshWeatherNow()
            }
        }
    }

    private fun hasWeatherSourceChanged(
        previous: LauncherSettings,
        updated: LauncherSettings
    ): Boolean {
        return previous.customApiKey != updated.customApiKey ||
            previous.locationMode != updated.locationMode ||
            previous.manualCity != updated.manualCity ||
            previous.manualLat != updated.manualLat ||
            previous.manualLon != updated.manualLon
    }

    private fun observeGmailFeedAndPolling() {
        viewModelScope.launch {
            DashboardNotificationListener.gmailNotificationFeed.collect {
                gmailRepository.ingestLiveNotifications()
            }
        }
        gmailPollingJob?.cancel()
        gmailPollingJob = viewModelScope.launch {
            while (isActive) {
                isForegroundFlow.first { it }
                gmailRepository.syncAllAccounts()
                delay(GMAIL_REFRESH_INTERVAL_MS)
            }
        }
    }

    fun refreshGmailNow() {
        viewModelScope.launch {
            DashboardNotificationListener.refreshActiveNotifications()
            gmailRepository.ingestLiveNotifications()
            gmailRepository.syncAllAccounts()
        }
    }

    fun selectGmailFilter(filter: GmailFilterTab) {
        selectedGmailFilterFlow.value = filter
    }

    fun selectGmailAccount(email: String?) {
        selectedGmailAccountFlow.value = email
    }

    fun toggleGmailRead(item: GmailMessageItem) {
        viewModelScope.launch {
            gmailRepository.toggleReadState(item)
        }
    }

    fun markAllGmailRead(items: List<GmailMessageItem>) {
        viewModelScope.launch {
            gmailRepository.markAllAsRead(items)
        }
    }

    fun toggleGmailStar(item: GmailMessageItem) {
        viewModelScope.launch {
            gmailRepository.toggleStarState(item)
        }
    }

    fun archiveGmailMessage(item: GmailMessageItem) {
        viewModelScope.launch {
            gmailRepository.archiveMessage(item)
        }
    }

    fun loadGmailFullBody(item: GmailMessageItem) {
        viewModelScope.launch {
            gmailRepository.loadFullBody(item)
        }
    }

    fun openGmailInApp(item: GmailMessageItem? = null): Boolean =
        gmailRepository.openInGmailApp(item)

    fun composeGmailEmail(to: String = "", subject: String = ""): Boolean =
        gmailRepository.composeEmail(toEmail = to, subject = subject)

    fun connectImapGmailAccount(
        email: String,
        password: String,
        onResult: (Result<GmailAccountConfig>) -> Unit
    ) {
        viewModelScope.launch {
            val result = gmailRepository.connectImapAccount(email = email, appPassword = password)
            onResult(result)
        }
    }

    fun connectOAuthTokenAccount(
        accessToken: String,
        clientId: String,
        clientSecret: String,
        refreshToken: String,
        onResult: (Result<GmailAccountConfig>) -> Unit
    ) {
        viewModelScope.launch {
            val result = gmailRepository.connectOAuthTokenAccount(
                accessToken = accessToken,
                clientId = clientId,
                clientSecret = clientSecret,
                refreshToken = refreshToken
            )
            onResult(result)
        }
    }

    fun startOAuthPkceSignIn(
        clientId: String,
        clientSecret: String,
        onResult: (Result<GmailAccountConfig>) -> Unit
    ) {
        gmailOAuthJob?.cancel()
        gmailOAuthJob = viewModelScope.launch {
            val result = gmailRepository.launchAndAwaitOAuthPkce(
                clientId = clientId,
                clientSecret = clientSecret
            )
            onResult(result)
        }
    }

    fun cancelOAuthPkceSignIn() {
        gmailOAuthJob?.cancel()
        gmailOAuthJob = null
        gmailRepository.cancelOAuthPkce()
    }

    fun removeGmailAccount(accountId: String) {
        viewModelScope.launch {
            gmailRepository.removeAccount(accountId)
        }
    }

    fun setIncludeGmailNotifications(enabled: Boolean) {
        viewModelScope.launch {
            gmailRepository.setIncludeNotificationStream(enabled)
        }
    }

    fun clearGmailNotificationArchive() {
        viewModelScope.launch {
            gmailRepository.clearNotificationArchive()
        }
    }

    fun dismissNotification(key: String) {
        DashboardNotificationListener.dismissNotification(key)
    }

    fun openNotification(notification: DashboardNotification): Boolean {
        val pendingIntent = notification.contentIntent ?: return false
        return try {
            pendingIntent.send()
            true
        } catch (_: PendingIntent.CanceledException) {
            DashboardNotificationListener.dismissNotification(notification.key)
            false
        } catch (_: Exception) {
            false
        }
    }

    fun onWidgetBound(
        appWidgetId: Int,
        label: String,
        initialWidthDp: Int = BoundWidgetConfig.DEFAULT_WIDTH_DP,
        initialHeightDp: Int = BoundWidgetConfig.DEFAULT_HEIGHT_DP
    ) {
        viewModelScope.launch {
            val activeTheme = uiState.value.settings.ecosystemTheme
            preferencesStore.addBoundWidget(
                WidgetGlobalStyleMapper.createBoundWidgetForTheme(
                    appWidgetId = appWidgetId,
                    label = label,
                    theme = activeTheme,
                    widthDp = initialWidthDp,
                    heightDp = initialHeightDp
                )
            )
            isWidgetEditModeFlow.value = true
        }
    }

    fun updateWidgetConfig(updated: BoundWidgetConfig) {
        viewModelScope.launch {
            preferencesStore.updateBoundWidget(updated)
        }
    }

    fun adjustWidgetHeight(appWidgetId: Int, deltaDp: Int) {
        viewModelScope.launch {
            val current = uiState.value.boundWidgets.firstOrNull { it.appWidgetId == appWidgetId }
                ?: return@launch
            preferencesStore.updateBoundWidgetHeight(appWidgetId, current.heightDp + deltaDp)
        }
    }

    fun removeWidget(appWidgetId: Int) {
        viewModelScope.launch {
            widgetHostManager.deleteAppWidgetId(appWidgetId)
            preferencesStore.removeBoundWidget(appWidgetId)
        }
    }

    fun toggleWeatherWidget(kind: WeatherWidgetKind, enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.toggleWeatherWidget(kind, enabled)
            if (enabled && uiState.value.weather?.extendedMetrics == null) {
                refreshWeatherNow()
            }
        }
    }

    fun setWeatherWidgetsEnabledPreset(enabledKinds: Set<WeatherWidgetKind>) {
        viewModelScope.launch {
            preferencesStore.setWeatherWidgetsEnabledPreset(enabledKinds)
            if (enabledKinds.isNotEmpty() && uiState.value.weather?.extendedMetrics == null) {
                refreshWeatherNow()
            }
        }
    }

    fun updateWeatherWidget(updated: WeatherWidgetConfig) {
        viewModelScope.launch {
            preferencesStore.updateWeatherWidget(updated)
        }
    }

    fun resetWeatherWidgetsLayout() {
        viewModelScope.launch {
            preferencesStore.resetWeatherWidgetsToDefaults()
        }
    }

    private fun observeCalendarPolling() {
        val hasPerm = calendarRepository.hasCalendarPermission()
        calendarUiStateFlow.value = calendarUiStateFlow.value.copy(hasPermission = hasPerm)
        if (hasPerm) {
            ensureCalendarObserverRegistered()
            refreshCalendarEvents()
        }
        calendarPollingJob?.cancel()
        calendarPollingJob = viewModelScope.launch {
            while (isActive) {
                delay(CALENDAR_FALLBACK_POLL_INTERVAL_MS)
                isForegroundFlow.first { it }
                val nowPerm = calendarRepository.hasCalendarPermission()
                if (nowPerm) {
                    ensureCalendarObserverRegistered()
                    refreshCalendarEvents()
                } else if (calendarUiStateFlow.value.hasPermission) {
                    calendarUiStateFlow.value = calendarUiStateFlow.value.copy(
                        hasPermission = false,
                        events = emptyList(),
                        calendars = emptyList()
                    )
                }
            }
        }
    }

    private fun ensureCalendarObserverRegistered() {
        if (isCalendarObserverRegistered || !calendarRepository.hasCalendarPermission()) return
        val registered = runCatching {
            getApplication<Application>().contentResolver.registerContentObserver(
                CalendarContract.Events.CONTENT_URI,
                true,
                calendarObserver
            )
        }.isSuccess
        if (registered) {
            isCalendarObserverRegistered = true
        }
    }

    fun refreshCalendarEvents() {
        val hasPerm = calendarRepository.hasCalendarPermission()
        if (!hasPerm) {
            calendarUiStateFlow.value = calendarUiStateFlow.value.copy(
                hasPermission = false,
                isLoading = false
            )
            return
        }
        calendarSyncJob?.cancel()
        calendarSyncJob = viewModelScope.launch {
            calendarUiStateFlow.value = calendarUiStateFlow.value.copy(
                hasPermission = true,
                isLoading = true,
                errorMessage = null
            )
            calendarRepository.loadCalendarData().onSuccess { payload ->
                calendarUiStateFlow.value = calendarUiStateFlow.value.copy(
                    hasPermission = true,
                    isLoading = false,
                    calendars = payload.calendars,
                    events = payload.events,
                    lastSyncedMillis = System.currentTimeMillis(),
                    errorMessage = null
                )
            }.onFailure { err ->
                calendarUiStateFlow.value = calendarUiStateFlow.value.copy(
                    hasPermission = true,
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "Failed to read calendar"
                )
            }
        }
    }

    fun toggleCalendarAccountVisibility(calendarId: Long) {
        val currentHidden = calendarUiStateFlow.value.hiddenCalendarIds
        val updated = if (calendarId in currentHidden) {
            currentHidden - calendarId
        } else {
            currentHidden + calendarId
        }
        calendarUiStateFlow.value = calendarUiStateFlow.value.copy(hiddenCalendarIds = updated)
    }

    fun openCalendarApp(epochMillis: Long? = null): Boolean {
        val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        if (epochMillis != null) {
            android.content.ContentUris.appendId(builder, epochMillis)
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = builder.build()
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            getApplication<Application>().startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openCalendarEvent(eventId: Long): Boolean {
        val uri = android.content.ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = uri
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            getApplication<Application>().startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun insertCalendarEvent(startMillis: Long? = null): Boolean {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            if (startMillis != null) {
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 3_600_000L)
            }
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return runCatching {
            getApplication<Application>().startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun applyEcosystemTheme(theme: EcosystemTheme) {
        viewModelScope.launch {
            preferencesStore.applyEcosystemTheme(
                theme = theme,
                fallbackDrawerWorkspace = uiState.value.drawerWorkspace
            )
        }
    }

    fun applyGlobalWidgetStyle(
        spec: WidgetThemeStyleSpec,
        includeStudioWidgets: Boolean = true
    ) {
        viewModelScope.launch {
            preferencesStore.applyGlobalWidgetStyle(
                spec = spec,
                includeDrawerWorkspace = includeStudioWidgets,
                fallbackDrawerWorkspace = uiState.value.drawerWorkspace
            )
        }
    }

    fun resetAllWidgetStyles(includeStudioWidgets: Boolean = true) {
        viewModelScope.launch {
            preferencesStore.resetAllWidgetStyles(
                includeDrawerWorkspace = includeStudioWidgets,
                fallbackDrawerWorkspace = uiState.value.drawerWorkspace
            )
        }
    }

    fun restoreWidgetStylesSnapshot(
        weatherWidgets: List<WeatherWidgetConfig>,
        boundWidgets: List<BoundWidgetConfig>,
        drawerWorkspace: DrawerWorkspaceConfig?
    ) {
        viewModelScope.launch {
            preferencesStore.restoreWidgetStylesSnapshot(
                weatherWidgets = weatherWidgets,
                boundWidgets = boundWidgets,
                drawerWorkspace = drawerWorkspace
            )
        }
    }

    fun toggleWidgetEditMode() {
        isWidgetEditModeFlow.value = !isWidgetEditModeFlow.value
    }

    fun setWidgetEditMode(enabled: Boolean) {
        isWidgetEditModeFlow.value = enabled
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            isLoadingAppsFlow.value = true
            val apps = withContext(Dispatchers.IO) {
                queryLaunchableApps()
            }
            launchableAppsFlow.value = apps
            isLoadingAppsFlow.value = false
        }
    }

    fun launchApp(appItem: LaunchableApp) {
        val launchIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(appItem.packageName, appItem.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        runCatching {
            app.homeUnlockGuard.onExternalAppLaunched()
            getApplication<Application>().startActivity(launchIntent)
            viewModelScope.launch {
                preferencesStore.recordAppLaunch(appItem.stableKey, System.currentTimeMillis())
            }
        }
    }

    fun updateDrawerWorkspace(transform: (DrawerWorkspaceConfig) -> DrawerWorkspaceConfig) {
        viewModelScope.launch {
            val base = preferencesStore.drawerWorkspaceFlow.first()
                ?: DrawerWorkspaceDefaults.seedInitialWorkspace(launchableAppsFlow.value)
            val updated = DrawerWorkspaceDefaults.normalizeWorkspace(
                transform(base),
                launchableAppsFlow.value
            )
            preferencesStore.saveDrawerWorkspace(updated)
        }
    }

    fun onDrawerAndroidWidgetBound(
        pageId: String,
        appWidgetId: Int,
        label: String,
        initialWidthDp: Int = BoundWidgetConfig.DEFAULT_WIDTH_DP,
        initialHeightDp: Int = BoundWidgetConfig.DEFAULT_HEIGHT_DP
    ) {
        val activeTheme = uiState.value.settings.ecosystemTheme
        updateDrawerWorkspace { workspace ->
            val newWidget = WidgetGlobalStyleMapper.createBoundWidgetForTheme(
                appWidgetId = appWidgetId,
                label = label,
                theme = activeTheme,
                widthDp = initialWidthDp,
                heightDp = initialHeightDp,
                xFraction = 0.55f,
                yFraction = 0.35f
            )
            workspace.copy(
                pages = workspace.pages.map { page ->
                    if (page.id == pageId) {
                        page.copy(androidWidgets = page.androidWidgets + newWidget)
                    } else {
                        page
                    }
                }
            )
        }
    }

    fun removeDrawerAndroidWidget(pageId: String, appWidgetId: Int) {
        viewModelScope.launch {
            widgetHostManager.deleteAppWidgetId(appWidgetId)
            updateDrawerWorkspace { workspace ->
                workspace.copy(
                    pages = workspace.pages.map { page ->
                        if (page.id == pageId) {
                            page.copy(androidWidgets = page.androidWidgets.filterNot { it.appWidgetId == appWidgetId })
                        } else {
                            page
                        }
                    }
                )
            }
        }
    }

    fun deleteDrawerPage(pageId: String) {
        viewModelScope.launch {
            val current = uiState.value.drawerWorkspace
            if (current.pages.size <= 1) return@launch
            val doomed = current.pages.firstOrNull { it.id == pageId }
            doomed?.androidWidgets?.forEach { widgetHostManager.deleteAppWidgetId(it.appWidgetId) }
            updateDrawerWorkspace { ws ->
                val remaining = ws.pages.filterNot { it.id == pageId }
                if (remaining.isEmpty()) ws else {
                    ws.copy(
                        pages = remaining,
                        activePageId = if (ws.activePageId == pageId) remaining.first().id else ws.activePageId
                    )
                }
            }
        }
    }

    fun resetDrawerWorkspace() {
        viewModelScope.launch {
            uiState.value.drawerWorkspace.pages
                .flatMap { it.androidWidgets }
                .forEach { widgetHostManager.deleteAppWidgetId(it.appWidgetId) }
            preferencesStore.clearDrawerWorkspace()
        }
    }

    fun refreshStudioAiAvailability() {
        viewModelScope.launch {
            val snap = studioAiOrganizerService.checkAvailability()
            studioOrganizerFlow.value = studioOrganizerFlow.value.copy(
                availability = snap.availability,
                modelName = snap.modelName,
                errorMessage = null
            )
        }
    }

    fun downloadGeminiNanoForStudio() {
        if (studioDownloadJob?.isActive == true) return
        studioDownloadJob = viewModelScope.launch {
            studioOrganizerFlow.value = studioOrganizerFlow.value.copy(
                availability = StudioNanoAvailabilityState.DOWNLOADING,
                errorMessage = null
            )
            studioAiOrganizerService.downloadModel().collectLatest { state ->
                studioOrganizerFlow.value = studioOrganizerFlow.value.copy(
                    downloadState = state,
                    availability = when (state) {
                        StudioNanoDownloadState.Completed -> StudioNanoAvailabilityState.AVAILABLE
                        is StudioNanoDownloadState.Failed -> StudioNanoAvailabilityState.DOWNLOADABLE
                        else -> StudioNanoAvailabilityState.DOWNLOADING
                    },
                    errorMessage = (state as? StudioNanoDownloadState.Failed)?.message
                )
            }
            refreshStudioAiAvailability()
        }
    }

    fun generateStudioOrganizePlan(
        mode: StudioOrganizeMode,
        customInstruction: String,
        targetPageId: String
    ) {
        studioOrganizeJob?.cancel()
        studioOrganizeJob = viewModelScope.launch {
            studioOrganizerFlow.value = studioOrganizerFlow.value.copy(
                isGenerating = true,
                errorMessage = null
            )
            val snap = uiState.value
            val ptBr = isPortuguese(Locale.getDefault())
            val plan = studioAiOrganizerService.generateOrganizePlan(
                apps = snap.launchableApps,
                usageStats = snap.appUsageStats,
                mode = mode,
                customInstruction = customInstruction,
                targetPageId = targetPageId,
                ptBr = ptBr
            )
            studioOrganizerFlow.value = studioOrganizerFlow.value.copy(
                isGenerating = false,
                pendingPlan = plan,
                errorMessage = null
            )
        }
    }

    fun applyPendingStudioPlan() {
        val plan = studioOrganizerFlow.value.pendingPlan ?: return
        viewModelScope.launch {
            val base = preferencesStore.drawerWorkspaceFlow.first()
                ?: DrawerWorkspaceDefaults.seedInitialWorkspace(launchableAppsFlow.value)
            previousWorkspaceBeforeAiOrganize = base
            val appsByKey = launchableAppsFlow.value.associateBy { it.stableKey }
            val updated = StudioAiOrganizerEngine.applyStudioOrganizePlan(
                workspace = base,
                plan = plan,
                installedAppsByKey = appsByKey
            )
            val normalized = DrawerWorkspaceDefaults.normalizeWorkspace(
                updated,
                launchableAppsFlow.value
            )
            val beforePage = base.pages.firstOrNull { it.id == plan.targetPageId } ?: base.pages.first()
            val afterPage = normalized.pages.firstOrNull { it.id == beforePage.id } ?: normalized.pages.first()
            val transitionEvent = StudioTransitionPlanner.buildTransitionEvent(
                beforePage = beforePage,
                afterPage = afterPage,
                trigger = StudioTransitionTrigger.AI_ORGANIZE
            )
            preferencesStore.saveDrawerWorkspace(normalized)
            studioOrganizerFlow.value = studioOrganizerFlow.value.copy(
                pendingPlan = null,
                canUndo = true,
                errorMessage = null,
                lastTransition = transitionEvent
            )
        }
    }

    fun tidyDrawerPage(pageId: String) {
        viewModelScope.launch {
            val base = preferencesStore.drawerWorkspaceFlow.first()
                ?: DrawerWorkspaceDefaults.seedInitialWorkspace(launchableAppsFlow.value)
            val usage = preferencesStore.appUsageStatsFlow.first()
            val targetId = if (base.pages.any { it.id == pageId }) pageId else base.activePageId
            val beforePage = base.pages.firstOrNull { it.id == targetId } ?: return@launch
            val tidiedPage = DrawerWorkspaceDefaults.tidyPageLayout(beforePage, usage)
            val updated = base.copy(
                pages = base.pages.map { p -> if (p.id == targetId) tidiedPage else p }
            )
            val normalized = DrawerWorkspaceDefaults.normalizeWorkspace(
                updated,
                launchableAppsFlow.value
            )
            val afterPage = normalized.pages.firstOrNull { it.id == targetId } ?: tidiedPage
            val transitionEvent = StudioTransitionPlanner.buildTransitionEvent(
                beforePage = beforePage,
                afterPage = afterPage,
                trigger = StudioTransitionTrigger.AUTO_TIDY
            )
            preferencesStore.saveDrawerWorkspace(normalized)
            studioOrganizerFlow.value = studioOrganizerFlow.value.copy(
                errorMessage = null,
                lastTransition = transitionEvent
            )
        }
    }

    fun undoLastStudioOrganize() {
        val snapshot = previousWorkspaceBeforeAiOrganize ?: return
        viewModelScope.launch {
            val current = preferencesStore.drawerWorkspaceFlow.first() ?: snapshot
            val restored = DrawerWorkspaceDefaults.normalizeWorkspace(snapshot, launchableAppsFlow.value)
            val targetId = restored.activePageId
            val beforePage = current.pages.firstOrNull { it.id == targetId } ?: current.pages.first()
            val afterPage = restored.pages.firstOrNull { it.id == targetId } ?: restored.pages.first()
            val transitionEvent = StudioTransitionPlanner.buildTransitionEvent(
                beforePage = beforePage,
                afterPage = afterPage,
                trigger = StudioTransitionTrigger.AI_UNDO
            )
            preferencesStore.saveDrawerWorkspace(restored)
            previousWorkspaceBeforeAiOrganize = null
            studioOrganizerFlow.value = studioOrganizerFlow.value.copy(
                canUndo = false,
                errorMessage = null,
                lastTransition = transitionEvent
            )
        }
    }

    fun clearStudioOrganizePlan() {
        studioOrganizerFlow.value = studioOrganizerFlow.value.copy(
            pendingPlan = null,
            errorMessage = null
        )
    }

    fun toggleHomeShortcut(appItem: LaunchableApp) {
        viewModelScope.launch {
            preferencesStore.toggleHomeShortcut(appItem)
        }
    }

    fun placeAppOnHomeFromDrawer(
        appItem: LaunchableApp,
        xFraction: Float,
        yFraction: Float,
        mobilePoint: HomeShortcutPoint?,
        isLandscape: Boolean,
        isPagedMode: Boolean = false
    ) {
        viewModelScope.launch {
            preferencesStore.addOrMoveHomeShortcut(
                app = appItem,
                xFraction = xFraction,
                yFraction = yFraction,
                mobilePoint = mobilePoint,
                isLandscape = isLandscape,
                isPagedMode = isPagedMode
            )
        }
    }

    fun pinAppToDock(appItem: LaunchableApp) {
        updateDrawerWorkspace { ws ->
            val key = appItem.stableKey
            if (ws.pinnedFavorites.contains(key)) ws
            else ws.copy(pinnedFavorites = ws.pinnedFavorites + key)
        }
    }

    fun setShowHomeDock(enabled: Boolean) {
        viewModelScope.launch {
            val current = preferencesStore.settingsFlow.first()
            if (current.showHomeDock != enabled) {
                preferencesStore.saveSettings(current.copy(showHomeDock = enabled))
            }
        }
    }

    fun toggleDockFavoriteApp(appItem: LaunchableApp) {
        updateDrawerWorkspace { ws ->
            val key = appItem.stableKey
            val nextFavs = if (ws.pinnedFavorites.contains(key)) {
                ws.pinnedFavorites - key
            } else {
                ws.pinnedFavorites + key
            }
            ws.copy(pinnedFavorites = nextFavs)
        }
    }

    fun removeHomeShortcut(stableAppKey: String) {
        viewModelScope.launch {
            preferencesStore.removeHomeShortcut(stableAppKey)
        }
    }

    fun updateHomeShortcutPosition(shortcutId: String, xFraction: Float, yFraction: Float) {
        viewModelScope.launch {
            preferencesStore.updateHomeShortcutPosition(shortcutId, xFraction, yFraction)
        }
    }

    fun setHomeLayoutMode(mode: HomeLayoutMode) {
        viewModelScope.launch {
            preferencesStore.setHomeLayoutMode(mode)
        }
    }

    fun setAppExperienceMode(mode: AppExperienceMode) {
        viewModelScope.launch {
            preferencesStore.setAppExperienceMode(mode)
        }
    }

    fun updateLiveWallpaperSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch {
            val current = preferencesStore.settingsFlow.first()
            preferencesStore.saveSettings(transform(current))
        }
    }

    fun updateHomeShortcutMobilePosition(
        shortcutId: String,
        isLandscape: Boolean,
        xFraction: Float,
        yDp: Float
    ) {
        viewModelScope.launch {
            preferencesStore.updateHomeShortcutMobilePosition(shortcutId, isLandscape, xFraction, yDp)
        }
    }

    fun updateHomeShortcutPagedPosition(
        shortcutId: String,
        isLandscape: Boolean,
        xFraction: Float,
        yDp: Float,
        pageIndex: Int
    ) {
        viewModelScope.launch {
            preferencesStore.updateHomeShortcutPagedPosition(shortcutId, isLandscape, xFraction, yDp, pageIndex)
        }
    }

    fun saveHomeFolder(folder: HomeAppFolder) {
        viewModelScope.launch {
            preferencesStore.saveHomeFolder(folder)
        }
    }

    fun removeHomeFolder(folderId: String) {
        viewModelScope.launch {
            preferencesStore.removeHomeFolder(folderId)
        }
    }

    fun updateHomeFolderPosition(folderId: String, xFraction: Float, yFraction: Float) {
        viewModelScope.launch {
            preferencesStore.updateHomeFolderPosition(folderId, xFraction, yFraction)
        }
    }

    fun updateHomeFolderMobilePosition(
        folderId: String,
        isLandscape: Boolean,
        xFraction: Float,
        yDp: Float
    ) {
        viewModelScope.launch {
            preferencesStore.updateHomeFolderMobilePosition(folderId, isLandscape, xFraction, yDp)
        }
    }

    fun updateHomeFolderPagedPosition(
        folderId: String,
        isLandscape: Boolean,
        xFraction: Float,
        yDp: Float,
        pageIndex: Int
    ) {
        viewModelScope.launch {
            preferencesStore.updateHomeFolderPagedPosition(folderId, isLandscape, xFraction, yDp, pageIndex)
        }
    }

    fun mergeShortcutsIntoHomeFolder(
        draggedShortcutId: String,
        targetShortcutId: String,
        defaultName: String,
        xFraction: Float,
        yFraction: Float,
        mobilePoint: HomeShortcutPoint?,
        isLandscape: Boolean,
        isPagedMode: Boolean = false
    ) {
        viewModelScope.launch {
            preferencesStore.mergeShortcutsIntoHomeFolder(
                draggedShortcutId = draggedShortcutId,
                targetShortcutId = targetShortcutId,
                defaultName = defaultName,
                xFraction = xFraction,
                yFraction = yFraction,
                mobilePoint = mobilePoint,
                isLandscape = isLandscape,
                isPagedMode = isPagedMode
            )
        }
    }

    fun moveShortcutIntoHomeFolder(draggedShortcutId: String, targetFolderId: String) {
        viewModelScope.launch {
            preferencesStore.moveShortcutIntoHomeFolder(draggedShortcutId, targetFolderId)
        }
    }

    fun openAppInfo(appItem: LaunchableApp) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", appItem.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching {
            getApplication<Application>().startActivity(intent)
        }
    }

    fun uninstallApp(appItem: LaunchableApp) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", appItem.packageName, null)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching {
            app.homeUnlockGuard.onExternalAppLaunched()
            getApplication<Application>().startActivity(intent)
        }
    }

    fun selectHomeScreen(screenId: String) {
        viewModelScope.launch {
            preferencesStore.setActiveHomeScreen(screenId)
        }
    }

    fun addHomeScreen(
        name: String,
        icon: HomeScreenIcon,
        template: HomeScreenTemplate
    ) {
        viewModelScope.launch {
            preferencesStore.addHomeScreen(name, icon, template)
        }
    }

    fun updateHomeScreenMeta(
        screenId: String,
        name: String,
        icon: HomeScreenIcon
    ) {
        viewModelScope.launch {
            preferencesStore.updateHomeScreenMeta(screenId, name, icon)
        }
    }

    fun reorderHomeScreen(screenId: String, delta: Int) {
        viewModelScope.launch {
            preferencesStore.reorderHomeScreen(screenId, delta)
        }
    }

    fun deleteHomeScreen(screenId: String) {
        viewModelScope.launch {
            val orphanedIds = preferencesStore.deleteHomeScreen(screenId)
            orphanedIds.forEach { widgetHostManager.deleteAppWidgetId(it) }
        }
    }

    fun updateDockConfig(transform: (HomeDockConfig) -> HomeDockConfig) {
        viewModelScope.launch {
            val current = preferencesStore.settingsFlow.first()
            val updatedDock = transform(current.dockConfig).normalized()
            preferencesStore.saveDockConfig(updatedDock)
        }
    }

    fun refreshRecentDownloads() {
        val hasAccess = recentDownloadsRepository.hasDownloadsAccess()
        recentDownloadsFlow.value = recentDownloadsFlow.value.copy(
            hasAccess = hasAccess,
            isLoading = true
        )
        viewModelScope.launch {
            val items = recentDownloadsRepository.loadRecentDownloads(
                limit = HomeDockConfig.MAX_RECENT_DOWNLOADS
            )
            recentDownloadsFlow.value = RecentDownloadsUiState(
                hasAccess = recentDownloadsRepository.hasDownloadsAccess(),
                items = items,
                isLoading = false
            )
        }
    }

    fun openRecentDownload(item: RecentDownloadItem): Boolean {
        app.homeUnlockGuard.onExternalAppLaunched()
        return recentDownloadsRepository.openDownloadItem(item)
    }

    fun openSystemDownloadsFolder(): Boolean {
        app.homeUnlockGuard.onExternalAppLaunched()
        return recentDownloadsRepository.openSystemDownloadsFolder()
    }

    fun buildGrantDownloadsAccessIntent(): Intent? =
        recentDownloadsRepository.buildGrantDownloadsAccessIntent()

    private fun queryLaunchableApps(): List<LaunchableApp> {
        val context = getApplication<Application>()
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }

        return resolveInfos
            .asSequence()
            .filter { it.activityInfo != null }
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val appInfo = info.activityInfo.applicationInfo
                val pkgInfo = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, 0)
                    }
                }.getOrNull()
                val androidCategory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
                    appInfo.category
                } else {
                    -1
                }
                val apkSize = runCatching {
                    appInfo?.publicSourceDir?.let { File(it).length() } ?: 0L
                }.getOrDefault(0L)
                val flags = appInfo?.flags ?: 0
                val isSystemApp = (flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystemApp = (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

                LaunchableApp(
                    packageName = pkg,
                    activityName = info.activityInfo.name,
                    label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg },
                    icon = runCatching { info.loadIcon(pm) }.getOrNull(),
                    category = classifyAppCategory(androidCategory, pkg),
                    versionName = pkgInfo?.versionName.orEmpty(),
                    apkSizeBytes = apkSize,
                    firstInstallMillis = pkgInfo?.firstInstallTime ?: 0L,
                    lastUpdateMillis = pkgInfo?.lastUpdateTime ?: 0L,
                    isSystemApp = isSystemApp,
                    isUpdatedSystemApp = isUpdatedSystemApp
                )
            }
            .distinctBy { "${it.packageName}/${it.activityName}" }
            .sortedWith { a, b -> collator.compare(a.label, b.label) }
            .toList()
    }

    companion object {
        private const val WEATHER_REFRESH_INTERVAL_MS = 15L * 60L * 1000L
        private const val GMAIL_REFRESH_INTERVAL_MS = 5L * 60L * 1000L
        private const val AI_PHASE_CHECK_INTERVAL_MS = 5L * 60L * 1000L
        private const val CALENDAR_FALLBACK_POLL_INTERVAL_MS = 10L * 60L * 1000L
        private const val AUTO_RETRY_COOLDOWN_MS = 10L * 60L * 1000L
    }
}
