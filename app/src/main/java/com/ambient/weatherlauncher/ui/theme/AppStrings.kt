package com.ambient.weatherlauncher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

fun currentDeviceLocale(): Locale = Locale.getDefault()

fun isPortuguese(locale: Locale = currentDeviceLocale()): Boolean =
    locale.language.equals("pt", ignoreCase = true)

fun openWeatherLangCode(locale: Locale = currentDeviceLocale()): String {
    return when (locale.language.lowercase()) {
        "pt" -> "pt_br"
        "zh" -> if (locale.country.equals("TW", ignoreCase = true) ||
            locale.country.equals("HK", ignoreCase = true)
        ) "zh_tw" else "zh_cn"
        "es" -> "es"
        "fr" -> "fr"
        "de" -> "de"
        "it" -> "it"
        "ja" -> "ja"
        "ko" -> "kr"
        "" -> "en"
        else -> locale.language.lowercase()
    }
}

data class AppStrings(
    val isPtLocale: Boolean,
    // Top bar & Dashboard
    val settingsContentDesc: String,
    val appsContentDesc: String,
    val addWidgetChip: String,
    val addAppShortcutChip: String,
    val addAppShortcutAction: String,
    val addFolderChip: String,
    val addFolderAction: String,
    val defaultHomeFolderName: String,
    val pullDownNotificationsHint: String,
    val editWidgetsChip: String,
    val editWidgetsAction: String,
    val styleAllWidgetsChip: String,
    val styleAllWidgetsAction: String,
    val finishEditingChip: String,
    val moreActionsContentDesc: String,
    val homeShortcutsTitle: String,
    val homeShortcutsSubtitle: String,
    val addToHomeButton: String,
    val removeFromHomeButton: String,
    val moveUpContentDesc: String,
    val moveDownContentDesc: String,
    val toggleFullWidthContentDesc: String,
    val decreaseHeightContentDesc: String,
    val increaseHeightContentDesc: String,
    val aiSceneChip: String,
    val generatingAiScene: String,
    val locationPending: String,
    val refreshWeatherContentDesc: String,
    val upcomingHoursHeader: String,
    val notificationsHeader: String,
    val noRecentNotifications: String,
    val currentLocationFallback: String,
    val clearSkyFallback: String,

    // Weather placeholders & warnings
    val configureOpenWeatherTitle: String,
    val configureOpenWeatherSubtitle: String,
    val openSettingsButton: String,
    val locationPermissionRequiredTitle: String,
    val locationPermissionRequiredSubtitle: String,
    val allowGpsButton: String,
    val setCityButton: String,
    val checkSettingsButton: String,
    val syncingWeatherMessage: String,
    val missingApiKeyBanner: String,
    val locationPendingBanner: String,

    // Notifications
    val newNotificationFallback: String,
    val dismissNotificationContentDesc: String,
    val notificationAccessDisabledTitle: String,
    val notificationAccessDisabledSubtitle: String,
    val enableAccessButton: String,
    val notificationOpenFailedToast: String,

    // App Drawer
    val appsTitle: String,
    val searchAppsPlaceholder: String,
    val clearSearchContentDesc: String,
    val reloadAppsContentDesc: String,
    val closeAppDrawerContentDesc: String,
    val noAppsFound: String,

    // Settings Dialog
    val settingsTitle: String,
    val closeSettingsContentDesc: String,
    val sectionOpenWeatherApi: String,
    val openWeatherKeyLabel: String,
    val openWeatherKeyLocalPlaceholder: String,
    val openWeatherKeyManualPlaceholder: String,
    val hideKeyContentDesc: String,
    val showKeyContentDesc: String,
    val sectionAiBackdrop: String,
    val enableAiBackdropTitle: String,
    val enableAiBackdropSubtitle: String,
    val openAiKeyLabel: String,
    val openAiKeyLocalPlaceholder: String,
    val openAiKeyManualPlaceholder: String,
    val sceneArtStyleLabel: String,
    val generateNewAiSceneButton: String,
    val sectionLockScreen: String,
    val lockScreenLiveActiveBadge: String,
    val lockScreenStaticSyncBadge: String,
    val autoSyncLockScreenTitle: String,
    val autoSyncLockScreenSubtitle: String,
    val lockScreenShowWeatherTitle: String,
    val lockScreenShowWeatherSubtitle: String,
    val setLiveLockWallpaperButton: String,
    val liveWallpaperActiveButton: String,
    val syncLockScreenNowButton: String,
    val lockScreenSyncedToast: String,
    val lockScreenLiveAlreadyToast: String,
    val lockScreenNeedAiOrWeatherToast: String,
    val lockScreenUnsupportedToast: String,
    val lockScreenSyncFailedToast: String,
    val sectionWeatherLocation: String,
    val autoGpsOption: String,
    val manualCityOption: String,
    val manualCoordinatesOption: String,
    val requestLocationPermissionButton: String,
    val locationPermissionActiveLabel: String,
    val cityNameLabel: String,
    val cityNamePlaceholder: String,
    val latitudeLabel: String,
    val longitudeLabel: String,
    val sectionScreenAndClock: String,
    val use24HourClockTitle: String,
    val use24HourClockSubtitle: String,
    val autoNightDimmingTitle: String,
    val autoNightDimmingSubtitle: String,
    val sectionNotificationsPanel: String,
    val allowAllAppsTitle: String,
    val allowAllAppsSubtitle: String,
    val notificationPermissionActiveButton: String,
    val enableNotificationAccessButton: String,
    val setAsDefaultLauncherButton: String,
    val defaultLauncherActiveButton: String,
    val setHomeChip: String,
    val refreshWeatherNowButton: String,
    val cancelButton: String,
    val saveButton: String,

    // Widgets & Widget Style Dialog
    val unavailableWidget: String,
    val removeButton: String,
    val dragContentDesc: String,
    val styleWidgetContentDesc: String,
    val removeWidgetContentDesc: String,
    val resizeWidgetContentDesc: String,
    val outerFrameLabel: String,
    val innerContentColorsLabel: String,
    val stripWidgetBgTitle: String,
    val stripWidgetBgSubtitle: String,
    val resetDefaultButton: String,
    val doneButton: String,
    val closeContentDesc: String,
    val allWidgetsStyleTitle: String,
    val themePresetsLabel: String,
    val includeStudioWidgetsTitle: String,
    val includeStudioWidgetsSubtitle: String,
    val applyToAllWidgetsButton: String,
    val revertChangesButton: String,

    val rainPeakFmt: (Int, Double) -> String,
    val aqiLevelLabel: (Int?) -> String,
    val uvRiskLabel: (Double) -> String,
    val capeRiskLabel: (Double) -> String,
    val illuminationFmt: (Int) -> String,
    val widgetStudioTitle: String,
    val widgetStudioSubtitle: String,
    val weatherWidgetsSection: String,
    val systemWidgetsSection: String,
    val addSystemWidgetButton: String,
    val systemWidgetSubtitle: String,
    val enableAllPreset: String,
    val classicTrioPreset: String,
    val hideAllPreset: String,
    val resetLayoutPreset: String,
    val activeTag: String,
    val pressureLabel: String,
    val seaLevelLabel: String,
    val surfaceLabel: String,
    val dewPointLabel: String,
    val visibilityLabel: String,
    val cloudLayersLabel: String,
    val cloudLowLabel: String,
    val cloudMidLabel: String,
    val cloudHighLabel: String,
    val windSpeedLabel: String,
    val windGustsLabel: String,
    val dailyPeakWindLabel: String,
    val rainRatePerMinLabel: String,
    val rainRatePerHourLabel: String,
    val rain1hLabel: String,
    val rain3hLabel: String,
    val showersLabel: String,
    val dryNextHour: String,
    val next15mStepsLabel: String,
    val snowfallRateLabel: String,
    val snowDepthLabel: String,
    val snow1h3hLabel: String,
    val snow24hLabel: String,
    val freezingLevelLabel: String,
    val frostRiskLabel: String,
    val frostHigh: String,
    val frostModerate: String,
    val frostNone: String,
    val airQualityLabel: String,
    val pollenLabel: String,
    val dustLabel: String,
    val grassPollenLabel: String,
    val birchPollenLabel: String,
    val alderPollenLabel: String,
    val olivePollenLabel: String,
    val mugwortPollenLabel: String,
    val ragweedPollenLabel: String,
    val noSignificantPollen: String,
    val uvIndexLabel: String,
    val uvMaxLabel: String,
    val solarRadiationLabel: String,
    val sunriseLabel: String,
    val sunsetLabel: String,
    val daylightLabel: String,
    val sunshineLabel: String,
    val moonPhaseLabel: String,
    val weeklyOutlookHeader: String,
    val todayLabel: String,
    val stormEnergyCapeLabel: String,
    val precipHoursTodayLabel: String,
    val precipTodayLabel: String,
    val elevationLabel: String,
    val awaitingWeatherData: String,

    // Errors & toasts
    val enterCityError: String,
    val enterValidCoordinatesError: String,
    val locationUnavailableReason: String,
    val invalidOpenWeatherKeyError: String,
    val openWeatherNotFoundError: String,
    val openWeatherRateLimitError: String,
    val noInternetCachedError: String,
    val unexpectedWeatherError: String,
    val waitingWeatherForAiError: String,
    val openAiNoImageDataError: String,
    val openAiEmptyImageError: String,
    val invalidOpenAiKeyError: String,
    val openAiQuotaError: String,
    val noInternetAiError: String,
    val unexpectedAiError: String,
    val aiDailyLimitBannerFmt: (Int, Int) -> String,
    val aiDailyUsageSummaryFmt: (Int, Int) -> String,
    val widgetConfigOpenErrorToast: String,
    val widgetPickerUnavailableToast: String,
    val notificationSettingsUnavailableToast: String,

    // Formatters
    val feelsLikeFmt: (Int) -> String,
    val highLowFmt: (Int, Int) -> String,
    val humidityFmt: (Int) -> String,
    val windFmt: (Int, String) -> String,
    val widgetStyleTitleFmt: (String) -> String,
    val frameOpacityFmt: (Int) -> String,
    val cornerRoundingFmt: (Int) -> String,
    val contentScaleFmt: (Int) -> String,
    val configureCityFallbackFmt: (String) -> String,
    val openWeatherServerErrorFmt: (Int) -> String,
    val openAiRejectedFmt: (String) -> String,
    val openAiServerErrorFmt: (Int, String) -> String,
    val relativeTimeNow: String,
    val relativeTimeMinutesFmt: (Long) -> String,
    val relativeTimeHoursFmt: (Long) -> String,
    val relativeTimeYesterday: String,
    val relativeTimeDaysFmt: (Long) -> String
) {
    val addHomeDockAction: String
        get() = if (isPtLocale) "Adicionar Dock na Tela" else "Add Home Dock"
    val removeHomeDockAction: String
        get() = if (isPtLocale) "Remover Dock da Tela" else "Remove Home Dock"
    val homeDockChip: String
        get() = "Dock"
    val homeDockPickerTitle: String
        get() = if (isPtLocale) "Apps Fixos no Dock" else "Dock Fixed Apps"
    val homeDockEmptyHint: String
        get() = if (isPtLocale) "Segure o Dock para configurar" else "Hold Dock to configure"
    val unpinFromDockAction: String
        get() = if (isPtLocale) "Desafixar do Dock" else "Unpin from Dock"
    val pinToDockAction: String
        get() = if (isPtLocale) "Fixar no Dock" else "Pin to Dock"
    val dockSettingsAction: String
        get() = if (isPtLocale) "Configurar Dock" else "Dock Settings"
    val uninstallAppAction: String
        get() = if (isPtLocale) "Desinstalar" else "Uninstall"
    val editLayoutAction: String
        get() = if (isPtLocale) "Editar Layout" else "Edit Layout"
    val removeFromHomeShortcutAction: String
        get() = if (isPtLocale) "Remover da Home" else "Remove from Home"
    val homeScreensChip: String
        get() = if (isPtLocale) "Telas" else "Screens"
}

private val EnAppStrings = AppStrings(
    isPtLocale = false,
    settingsContentDesc = "Settings",
    appsContentDesc = "Apps",
    addWidgetChip = "+ Widget",
    addAppShortcutChip = "+ App",
    addAppShortcutAction = "Add App Shortcut",
    addFolderChip = "+ Folder",
    addFolderAction = "Create Home Folder",
    defaultHomeFolderName = "Folder",
    pullDownNotificationsHint = "Release for notifications",
    editWidgetsChip = "Edit Widgets",
    editWidgetsAction = "Edit & Resize Widgets",
    styleAllWidgetsChip = "Themes",
    styleAllWidgetsAction = "Launcher Themes",
    finishEditingChip = "Done",
    moreActionsContentDesc = "Quick actions",
    homeShortcutsTitle = "Home App Shortcuts",
    homeShortcutsSubtitle = "Tap apps to add or remove shortcuts on your home screen",
    addToHomeButton = "Add to Home",
    removeFromHomeButton = "Remove from Home",
    moveUpContentDesc = "Move up",
    moveDownContentDesc = "Move down",
    toggleFullWidthContentDesc = "Toggle full width",
    decreaseHeightContentDesc = "Decrease height",
    increaseHeightContentDesc = "Increase height",
    aiSceneChip = "AI Scene",
    generatingAiScene = "Generating AI scene...",
    locationPending = "Location pending",
    refreshWeatherContentDesc = "Refresh weather",
    upcomingHoursHeader = "UPCOMING HOURS",
    notificationsHeader = "Notifications",
    noRecentNotifications = "No recent notifications",
    currentLocationFallback = "Current location",
    clearSkyFallback = "Clear sky",

    configureOpenWeatherTitle = "Set up your OpenWeather API key",
    configureOpenWeatherSubtitle = "Set OPENWEATHER_API_KEY in local.properties or enter your key in Settings.",
    openSettingsButton = "Open Settings",
    locationPermissionRequiredTitle = "Location permission required",
    locationPermissionRequiredSubtitle = "Grant GPS access or configure a manual city in Settings.",
    allowGpsButton = "Allow GPS",
    setCityButton = "Set City",
    checkSettingsButton = "Check Settings",
    syncingWeatherMessage = "Syncing weather data...",
    missingApiKeyBanner = "OpenWeather API key is not configured.",
    locationPendingBanner = "Location permission pending (showing cache).",

    newNotificationFallback = "New notification",
    dismissNotificationContentDesc = "Dismiss notification",
    notificationAccessDisabledTitle = "Notification access disabled",
    notificationAccessDisabledSubtitle = "Enable permission to display messages from WhatsApp, Gmail, Telegram and other apps here.",
    enableAccessButton = "Enable Access",
    notificationOpenFailedToast = "Unable to open this notification",

    appsTitle = "Apps",
    searchAppsPlaceholder = "Search apps...",
    clearSearchContentDesc = "Clear search",
    reloadAppsContentDesc = "Reload apps",
    closeAppDrawerContentDesc = "Close app drawer",
    noAppsFound = "No apps found",

    settingsTitle = "Settings",
    closeSettingsContentDesc = "Close settings",
    sectionOpenWeatherApi = "OpenWeather API",
    openWeatherKeyLabel = "OpenWeather API Key (optional if set at build time)",
    openWeatherKeyLocalPlaceholder = "Using key configured in local.properties",
    openWeatherKeyManualPlaceholder = "Paste your OpenWeather API key",
    hideKeyContentDesc = "Hide key",
    showKeyContentDesc = "Show key",
    sectionAiBackdrop = "AI-Generated Backdrop (OpenAI)",
    enableAiBackdropTitle = "Enable AI dynamic backdrop (OpenAI)",
    enableAiBackdropSubtitle = "Generates a landscape of your city matching weather, season, and time of day",
    openAiKeyLabel = "OpenAI API Key (sk-...)",
    openAiKeyLocalPlaceholder = "Using key configured in local.properties",
    openAiKeyManualPlaceholder = "Paste your OpenAI API key",
    sceneArtStyleLabel = "Scene art style",
    generateNewAiSceneButton = "✨ Generate New AI Scene Now",
    sectionLockScreen = "Lock Screen",
    lockScreenLiveActiveBadge = "Live Weather Wallpaper is active on Lock Screen",
    lockScreenStaticSyncBadge = "Auto-syncing AI backdrop directly to Lock Screen",
    autoSyncLockScreenTitle = "Auto-sync AI scenes to Lock Screen",
    autoSyncLockScreenSubtitle = "Updates Android's lock screen wallpaper automatically without changing your home wallpaper (defers while Live Wallpaper is active)",
    lockScreenShowWeatherTitle = "Show weather summary pill on Lock Screen",
    lockScreenShowWeatherSubtitle = "Displays current temperature, condition, and city cleanly above the fingerprint zone",
    setLiveLockWallpaperButton = "Set Live Weather Wallpaper",
    liveWallpaperActiveButton = "Live Weather Wallpaper (Active)",
    syncLockScreenNowButton = "Apply to Lock Screen Now",
    lockScreenSyncedToast = "Lock screen wallpaper updated",
    lockScreenLiveAlreadyToast = "Live weather wallpaper already keeps your lock screen synced",
    lockScreenNeedAiOrWeatherToast = "Waiting for weather data to render lock screen wallpaper",
    lockScreenUnsupportedToast = "Live wallpaper picker unavailable on this device",
    lockScreenSyncFailedToast = "Could not update lock screen wallpaper",
    sectionWeatherLocation = "Weather Location",
    autoGpsOption = "Automatic device GPS",
    manualCityOption = "Manual city (e.g., Dublin, IE)",
    manualCoordinatesOption = "Manual coordinates (Latitude / Longitude)",
    requestLocationPermissionButton = "Request Location Permission",
    locationPermissionActiveLabel = "Location permission active.",
    cityNameLabel = "City name",
    cityNamePlaceholder = "e.g., Dublin, IE",
    latitudeLabel = "Latitude",
    longitudeLabel = "Longitude",
    sectionScreenAndClock = "Display & Clock",
    use24HourClockTitle = "24-hour clock format",
    use24HourClockSubtitle = "Disable to use 12-hour format (AM/PM)",
    autoNightDimmingTitle = "Auto night dimming",
    autoNightDimmingSubtitle = "Dims screen from sunset to sunrise (tap anywhere to restore for 15s)",
    sectionNotificationsPanel = "Panel Notifications",
    allowAllAppsTitle = "Allow all apps",
    allowAllAppsSubtitle = "When disabled, only shows the selected priority apps below",
    notificationPermissionActiveButton = "Notification Permission (Active)",
    enableNotificationAccessButton = "Enable Notification Access",
    setAsDefaultLauncherButton = "Set as Default Launcher",
    defaultLauncherActiveButton = "Default Launcher (Active)",
    setHomeChip = "Set as Home",
    refreshWeatherNowButton = "Refresh Weather Now",
    cancelButton = "Cancel",
    saveButton = "Save",

    unavailableWidget = "Widget unavailable",
    removeButton = "Remove",
    dragContentDesc = "Drag",
    styleWidgetContentDesc = "Style widget",
    removeWidgetContentDesc = "Remove widget",
    resizeWidgetContentDesc = "Resize widget",
    outerFrameLabel = "Outer Frame",
    innerContentColorsLabel = "Inner Content Colors",
    stripWidgetBgTitle = "Remove widget's original background",
    stripWidgetBgSubtitle = "Makes solid third-party widget backgrounds transparent",
    resetDefaultButton = "Reset Default",
    doneButton = "Done",
    closeContentDesc = "Close",
    allWidgetsStyleTitle = "All Widgets · Look & Feel",
    themePresetsLabel = "Look & Feel Presets",
    includeStudioWidgetsTitle = "Include Studio Canvas widgets",
    includeStudioWidgetsSubtitle = "Also sync widgets placed inside App Studio pages",
    applyToAllWidgetsButton = "Apply to All",
    revertChangesButton = "Revert",

    widgetStudioTitle = "Widgets & Weather Studio",
    widgetStudioSubtitle = "Enable or hide any weather widget, drag anywhere, resize, and customize its frame",
    weatherWidgetsSection = "Optional Weather & Telemetry Widgets",
    systemWidgetsSection = "Android System Widgets",
    addSystemWidgetButton = "+ Pick Android Widget",
    systemWidgetSubtitle = "Add calendar, music, notes or any third-party app widget onto the freeform canvas",
    enableAllPreset = "Enable All",
    classicTrioPreset = "Classic Trio",
    hideAllPreset = "Hide All",
    resetLayoutPreset = "Reset Layout",
    activeTag = "Active",
    pressureLabel = "Pressure",
    seaLevelLabel = "Sea level",
    surfaceLabel = "Surface",
    dewPointLabel = "Dew point",
    visibilityLabel = "Visibility",
    cloudLayersLabel = "Cloud layers",
    cloudLowLabel = "Low",
    cloudMidLabel = "Mid",
    cloudHighLabel = "High",
    windSpeedLabel = "Speed",
    windGustsLabel = "Gusts",
    dailyPeakWindLabel = "Peak today",
    rainRatePerMinLabel = "Rate / min",
    rainRatePerHourLabel = "Rate / hr",
    rain1hLabel = "Rain 1h",
    rain3hLabel = "Rain 3h",
    showersLabel = "Showers",
    dryNextHour = "Dry for the next 60 minutes",
    next15mStepsLabel = "Next 15m steps",
    snowfallRateLabel = "Snowfall",
    snowDepthLabel = "Snow depth",
    snow1h3hLabel = "Snow 1h / 3h",
    snow24hLabel = "24h snow",
    freezingLevelLabel = "Freezing alt.",
    frostRiskLabel = "Frost / Ice",
    frostHigh = "Freezing",
    frostModerate = "Near 0°C",
    frostNone = "Low risk",
    airQualityLabel = "Air Quality",
    pollenLabel = "Pollen",
    dustLabel = "Dust",
    grassPollenLabel = "Grass",
    birchPollenLabel = "Birch",
    alderPollenLabel = "Alder",
    olivePollenLabel = "Olive",
    mugwortPollenLabel = "Mugwort",
    ragweedPollenLabel = "Ragweed",
    noSignificantPollen = "Low airborne pollen",
    uvIndexLabel = "UV Index",
    uvMaxLabel = "UV Max",
    solarRadiationLabel = "Solar rad.",
    sunriseLabel = "Sunrise",
    sunsetLabel = "Sunset",
    daylightLabel = "Daylight",
    sunshineLabel = "Sunshine",
    moonPhaseLabel = "Moon",
    weeklyOutlookHeader = "7-Day Outlook",
    todayLabel = "Today",
    stormEnergyCapeLabel = "Storm CAPE",
    precipHoursTodayLabel = "Precip hrs",
    precipTodayLabel = "Precip 24h",
    elevationLabel = "Elevation",
    awaitingWeatherData = "Waiting for weather telemetry...",

    enterCityError = "Enter a city name in Settings.",
    enterValidCoordinatesError = "Enter valid latitude and longitude in Settings.",
    locationUnavailableReason = "Location unavailable on device",
    invalidOpenWeatherKeyError = "Invalid or unauthorized OpenWeather API key.",
    openWeatherNotFoundError = "Location not found on OpenWeather.",
    openWeatherRateLimitError = "OpenWeather API rate limit reached.",
    noInternetCachedError = "No internet connection. Showing cached data.",
    unexpectedWeatherError = "Unexpected failure while updating weather.",
    waitingWeatherForAiError = "Waiting for weather data to generate AI scene.",
    openAiNoImageDataError = "OpenAI returned no image data.",
    openAiEmptyImageError = "Image returned by OpenAI is empty.",
    invalidOpenAiKeyError = "Invalid OpenAI API key.",
    openAiQuotaError = "OpenAI API rate limit or quota reached.",
    noInternetAiError = "No connection to generate AI scene.",
    unexpectedAiError = "Unexpected failure while generating AI scene.",
    aiDailyLimitBannerFmt = { used, limit ->
        "Daily auto-AI cap reached ($used/$limit today). Tap AI Scene to generate manually."
    },
    aiDailyUsageSummaryFmt = { used, limit ->
        "Auto limit: $limit/day • Generated today: $used/$limit (manual anytime)"
    },
    widgetConfigOpenErrorToast = "Could not open configuration for this widget.",
    widgetPickerUnavailableToast = "Widget picker unavailable on this device.",
    notificationSettingsUnavailableToast = "Notification settings unavailable.",

    feelsLikeFmt = { "Feels like $it°" },
    highLowFmt = { max, min -> "H $max°  •  L $min°" },
    humidityFmt = { "Humidity $it%" },
    windFmt = { kmh, compass -> "Wind $kmh km/h $compass" },
    widgetStyleTitleFmt = { "Widget Style: $it" },
    frameOpacityFmt = { "Frame opacity: $it%" },
    cornerRoundingFmt = { "Corner rounding: $it dp" },
    contentScaleFmt = { "Content scale: $it%" },
    configureCityFallbackFmt = { "$it. Set a manual city in Settings." },
    openWeatherServerErrorFmt = { "OpenWeather server error ($it)." },
    openAiRejectedFmt = { "OpenAI rejected request: $it" },
    openAiServerErrorFmt = { code, msg -> "OpenAI API error ($code): $msg" },
    relativeTimeNow = "now",
    relativeTimeMinutesFmt = { "${it}m ago" },
    relativeTimeHoursFmt = { "${it}h ago" },
    relativeTimeYesterday = "yesterday",
    relativeTimeDaysFmt = { "${it}d ago" },
    rainPeakFmt = { min, mmMin -> "Peak in ${min}m • %.3f mm/min".format(mmMin) },
    aqiLevelLabel = { aqi ->
        when {
            aqi == null -> "N/A"
            aqi <= 20 -> "Good"
            aqi <= 40 -> "Fair"
            aqi <= 60 -> "Moderate"
            aqi <= 80 -> "Poor"
            else -> "Very Poor"
        }
    },
    uvRiskLabel = { uv ->
        when {
            uv < 3.0 -> "Low"
            uv < 6.0 -> "Moderate"
            uv < 8.0 -> "High"
            uv < 11.0 -> "Very High"
            else -> "Extreme"
        }
    },
    capeRiskLabel = { cape ->
        when {
            cape < 300.0 -> "Stable"
            cape < 1000.0 -> "Marginal"
            cape < 2000.0 -> "Moderate"
            else -> "Strong Storm"
        }
    },
    illuminationFmt = { "$it% lit" }
)

private val PtAppStrings = AppStrings(
    isPtLocale = true,
    settingsContentDesc = "Configurações",
    appsContentDesc = "Aplicativos",
    addWidgetChip = "+ Widget",
    addAppShortcutChip = "+ Atalho",
    addAppShortcutAction = "Adicionar Atalho de App",
    addFolderChip = "+ Pasta",
    addFolderAction = "Criar Pasta na Tela Inicial",
    defaultHomeFolderName = "Pasta",
    pullDownNotificationsHint = "Solte para ver notificações",
    editWidgetsChip = "Editar Widgets",
    editWidgetsAction = "Editar & Redimensionar Widgets",
    styleAllWidgetsChip = "Temas",
    styleAllWidgetsAction = "Temas do Launcher",
    finishEditingChip = "Concluir Edição",
    moreActionsContentDesc = "Ações rápidas",
    homeShortcutsTitle = "Atalhos na Tela Inicial",
    homeShortcutsSubtitle = "Toque nos apps para fixar ou remover da tela inicial",
    addToHomeButton = "Adicionar na Tela Inicial",
    removeFromHomeButton = "Remover da Tela Inicial",
    moveUpContentDesc = "Mover para cima",
    moveDownContentDesc = "Mover para baixo",
    toggleFullWidthContentDesc = "Alternar largura total",
    decreaseHeightContentDesc = "Diminuir altura",
    increaseHeightContentDesc = "Aumentar altura",
    aiSceneChip = "Cenário IA",
    generatingAiScene = "Gerando cenário IA...",
    locationPending = "Localização pendente",
    refreshWeatherContentDesc = "Atualizar clima",
    upcomingHoursHeader = "PRÓXIMAS HORAS",
    notificationsHeader = "Notificações",
    noRecentNotifications = "Nenhuma notificação recente",
    currentLocationFallback = "Localização atual",
    clearSkyFallback = "Céu limpo",

    configureOpenWeatherTitle = "Configure sua chave da API OpenWeather",
    configureOpenWeatherSubtitle = "Defina OPENWEATHER_API_KEY em local.properties ou adicione sua chave nas Configurações.",
    openSettingsButton = "Abrir Configurações",
    locationPermissionRequiredTitle = "Permissão de localização necessária",
    locationPermissionRequiredSubtitle = "Conceda acesso ao GPS ou defina uma cidade manual nas Configurações.",
    allowGpsButton = "Permitir GPS",
    setCityButton = "Definir Cidade",
    checkSettingsButton = "Verificar Configurações",
    syncingWeatherMessage = "Sincronizando dados meteorológicos...",
    missingApiKeyBanner = "Chave da API OpenWeather não configurada.",
    locationPendingBanner = "Permissão de localização pendente (exibindo cache).",

    newNotificationFallback = "Nova notificação",
    dismissNotificationContentDesc = "Dispensar notificação",
    notificationAccessDisabledTitle = "Acesso às notificações desativado",
    notificationAccessDisabledSubtitle = "Ative a permissão para exibir mensagens do WhatsApp, Gmail, Telegram e outros aplicativos aqui.",
    enableAccessButton = "Ativar Acesso",
    notificationOpenFailedToast = "Não foi possível abrir esta notificação",

    appsTitle = "Aplicativos",
    searchAppsPlaceholder = "Buscar aplicativo...",
    clearSearchContentDesc = "Limpar busca",
    reloadAppsContentDesc = "Recarregar aplicativos",
    closeAppDrawerContentDesc = "Fechar gaveta de aplicativos",
    noAppsFound = "Nenhum aplicativo encontrado",

    settingsTitle = "Configurações",
    closeSettingsContentDesc = "Fechar configurações",
    sectionOpenWeatherApi = "API OpenWeather",
    openWeatherKeyLabel = "Chave da API OpenWeather (opcional se definida no build)",
    openWeatherKeyLocalPlaceholder = "Usando chave configurada em local.properties",
    openWeatherKeyManualPlaceholder = "Cole sua API Key da OpenWeather",
    hideKeyContentDesc = "Ocultar chave",
    showKeyContentDesc = "Mostrar chave",
    sectionAiBackdrop = "Cenário Gerado por IA (OpenAI)",
    enableAiBackdropTitle = "Ativar fundo dinâmico com IA (OpenAI)",
    enableAiBackdropSubtitle = "Gera uma paisagem da sua cidade de acordo com clima, estação do ano e hora do dia",
    openAiKeyLabel = "Chave da API OpenAI (sk-...)",
    openAiKeyLocalPlaceholder = "Usando chave configurada em local.properties",
    openAiKeyManualPlaceholder = "Cole sua OpenAI API Key",
    sceneArtStyleLabel = "Estilo artístico do cenário",
    generateNewAiSceneButton = "✨ Gerar Novo Cenário IA Agora",
    sectionLockScreen = "Tela de Bloqueio",
    lockScreenLiveActiveBadge = "Papel de Parede Animado ativo na Tela de Bloqueio",
    lockScreenStaticSyncBadge = "Sincronizando cenário IA direto na Tela de Bloqueio",
    autoSyncLockScreenTitle = "Sincronizar cenários IA na Tela de Bloqueio",
    autoSyncLockScreenSubtitle = "Atualiza o papel de parede da tela de bloqueio automaticamente sem alterar a tela inicial (cede espaço ao Papel de Parede Animado ativo)",
    lockScreenShowWeatherTitle = "Mostrar resumo do clima na Tela de Bloqueio",
    lockScreenShowWeatherSubtitle = "Exibe temperatura, condição e cidade acima da área da biometria",
    setLiveLockWallpaperButton = "Definir Papel de Parede Animado",
    liveWallpaperActiveButton = "Papel de Parede Animado (Ativo)",
    syncLockScreenNowButton = "Aplicar na Tela de Bloqueio Agora",
    lockScreenSyncedToast = "Papel de parede da tela de bloqueio atualizado",
    lockScreenLiveAlreadyToast = "O papel de parede animado já mantém sua tela de bloqueio sincronizada",
    lockScreenNeedAiOrWeatherToast = "Aguardando dados do clima para gerar a tela de bloqueio",
    lockScreenUnsupportedToast = "Seletor de papel de parede animado indisponível",
    lockScreenSyncFailedToast = "Não foi possível atualizar o papel de parede da tela de bloqueio",
    sectionWeatherLocation = "Localização do Clima",
    autoGpsOption = "GPS Automático do dispositivo",
    manualCityOption = "Cidade manual (ex: São Paulo, BR)",
    manualCoordinatesOption = "Coordenadas manuais (Latitude / Longitude)",
    requestLocationPermissionButton = "Solicitar Permissão de Localização",
    locationPermissionActiveLabel = "Permissão de localização ativa.",
    cityNameLabel = "Nome da cidade",
    cityNamePlaceholder = "Ex: São Paulo, BR",
    latitudeLabel = "Latitude",
    longitudeLabel = "Longitude",
    sectionScreenAndClock = "Tela e Relógio",
    use24HourClockTitle = "Formato de relógio 24 horas",
    use24HourClockSubtitle = "Desative para usar formato 12 horas (AM/PM)",
    autoNightDimmingTitle = "Brilho noturno automático",
    autoNightDimmingSubtitle = "Reduz o brilho entre o pôr e o nascer do sol (toque na tela restaura por 15s)",
    sectionNotificationsPanel = "Notificações no Painel",
    allowAllAppsTitle = "Permitir todos os aplicativos",
    allowAllAppsSubtitle = "Quando desativado, exibe apenas os aplicativos prioritários selecionados abaixo",
    notificationPermissionActiveButton = "Permissão de Notificações (Ativa)",
    enableNotificationAccessButton = "Ativar Acesso às Notificações",
    setAsDefaultLauncherButton = "Definir como Launcher Padrão",
    defaultLauncherActiveButton = "Launcher Padrão (Ativo)",
    setHomeChip = "Definir como Home",
    refreshWeatherNowButton = "Atualizar Clima Agora",
    cancelButton = "Cancelar",
    saveButton = "Salvar",

    unavailableWidget = "Widget indisponível",
    removeButton = "Remover",
    dragContentDesc = "Arrastar",
    styleWidgetContentDesc = "Estilizar widget",
    removeWidgetContentDesc = "Remover widget",
    resizeWidgetContentDesc = "Redimensionar widget",
    outerFrameLabel = "Moldura externa",
    innerContentColorsLabel = "Cores do conteúdo interno",
    stripWidgetBgTitle = "Remover fundo original do widget",
    stripWidgetBgSubtitle = "Torna transparente o fundo sólido de widgets de terceiros",
    resetDefaultButton = "Restaurar Padrão",
    doneButton = "Concluir",
    closeContentDesc = "Fechar",
    allWidgetsStyleTitle = "Todos os Widgets · Visual",
    themePresetsLabel = "Estilos Prontos",
    includeStudioWidgetsTitle = "Incluir widgets do Estúdio de Apps",
    includeStudioWidgetsSubtitle = "Sincroniza também os widgets das páginas do Estúdio",
    applyToAllWidgetsButton = "Aplicar a Todos",
    revertChangesButton = "Reverter",

    widgetStudioTitle = "Estúdio de Widgets & Clima",
    widgetStudioSubtitle = "Ative ou oculte qualquer widget climático, arraste pela tela, redimensione e personalize a moldura",
    weatherWidgetsSection = "Widgets Climáticos Opcionais & Detalhes",
    systemWidgetsSection = "Widgets de Aplicativos Android",
    addSystemWidgetButton = "+ Adicionar Widget Android",
    systemWidgetSubtitle = "Adicione calendário, música, notas ou qualquer widget de terceiros na tela livre",
    enableAllPreset = "Ativar Todos",
    classicTrioPreset = "Trio Clássico",
    hideAllPreset = "Ocultar Todos",
    resetLayoutPreset = "Restaurar Layout",
    activeTag = "Ativo",
    pressureLabel = "Pressão",
    seaLevelLabel = "Nível do mar",
    surfaceLabel = "Superfície",
    dewPointLabel = "Orvalho",
    visibilityLabel = "Visibilidade",
    cloudLayersLabel = "Camadas de nuvens",
    cloudLowLabel = "Baixas",
    cloudMidLabel = "Médias",
    cloudHighLabel = "Altas",
    windSpeedLabel = "Vento",
    windGustsLabel = "Rajadas",
    dailyPeakWindLabel = "Pico hoje",
    rainRatePerMinLabel = "Taxa / min",
    rainRatePerHourLabel = "Taxa / h",
    rain1hLabel = "Chuva 1h",
    rain3hLabel = "Chuva 3h",
    showersLabel = "Pancadas",
    dryNextHour = "Sem chuva prevista nos próximos 60 min",
    next15mStepsLabel = "Próximos 15 min",
    snowfallRateLabel = "Neve / h",
    snowDepthLabel = "Camada",
    snow1h3hLabel = "Neve 1h / 3h",
    snow24hLabel = "Neve 24h",
    freezingLevelLabel = "Nível 0°C",
    frostRiskLabel = "Geada / Gelo",
    frostHigh = "Congelante",
    frostModerate = "Perto de 0°C",
    frostNone = "Sem risco",
    airQualityLabel = "Qualidade do Ar",
    pollenLabel = "Pólen",
    dustLabel = "Poeira",
    grassPollenLabel = "Gramíneas",
    birchPollenLabel = "Bétula",
    alderPollenLabel = "Amieiro",
    olivePollenLabel = "Oliveira",
    mugwortPollenLabel = "Artemísia",
    ragweedPollenLabel = "Ambrósia",
    noSignificantPollen = "Baixo pólen no ar",
    uvIndexLabel = "Índice UV",
    uvMaxLabel = "UV Máx",
    solarRadiationLabel = "Rad. solar",
    sunriseLabel = "Nascer",
    sunsetLabel = "Pôr",
    daylightLabel = "Luz do dia",
    sunshineLabel = "Sol efetivo",
    moonPhaseLabel = "Lua",
    weeklyOutlookHeader = "Previsão 7 Dias",
    todayLabel = "Hoje",
    stormEnergyCapeLabel = "CAPE Temp.",
    precipHoursTodayLabel = "Horas chuva",
    precipTodayLabel = "Chuva 24h",
    elevationLabel = "Altitude",
    awaitingWeatherData = "Aguardando telemetria climática...",

    enterCityError = "Informe o nome da cidade nas Configurações.",
    enterValidCoordinatesError = "Informe latitude e longitude válidas nas Configurações.",
    locationUnavailableReason = "Localização indisponível no dispositivo",
    invalidOpenWeatherKeyError = "Chave da API OpenWeather inválida ou não autorizada.",
    openWeatherNotFoundError = "Localidade não encontrada na OpenWeather.",
    openWeatherRateLimitError = "Limite de requisições da API OpenWeather atingido.",
    noInternetCachedError = "Sem conexão com a internet. Exibindo dados em cache.",
    unexpectedWeatherError = "Falha inesperada ao atualizar o clima.",
    waitingWeatherForAiError = "Aguardando dados climáticos para gerar cenário.",
    openAiNoImageDataError = "OpenAI não retornou dados de imagem.",
    openAiEmptyImageError = "Imagem retornada pela OpenAI está vazia.",
    invalidOpenAiKeyError = "Chave da API OpenAI inválida.",
    openAiQuotaError = "Limite ou saldo da API OpenAI atingido.",
    noInternetAiError = "Sem conexão para gerar cenário IA.",
    unexpectedAiError = "Falha inesperada ao gerar cenário IA.",
    aiDailyLimitBannerFmt = { used, limit ->
        "Limite automático diário atingido ($used/$limit hoje). Toque em Cenário IA para gerar manualmente."
    },
    aiDailyUsageSummaryFmt = { used, limit ->
        "Limite auto: $limit/dia • Geradas hoje: $used/$limit (manual sempre liberado)"
    },
    widgetConfigOpenErrorToast = "Não foi possível abrir a configuração deste widget.",
    widgetPickerUnavailableToast = "Seletor de widgets indisponível neste dispositivo.",
    notificationSettingsUnavailableToast = "Configurações de notificação indisponíveis.",

    feelsLikeFmt = { "Sensação térmica $it°" },
    highLowFmt = { max, min -> "Máx $max°  •  Mín $min°" },
    humidityFmt = { "Umidade $it%" },
    windFmt = { kmh, compass -> "Vento $kmh km/h $compass" },
    widgetStyleTitleFmt = { "Estilo do Widget: $it" },
    frameOpacityFmt = { "Opacidade da moldura: $it%" },
    cornerRoundingFmt = { "Arredondamento dos cantos: $it dp" },
    contentScaleFmt = { "Escala do conteúdo: $it%" },
    configureCityFallbackFmt = { "$it. Configure uma cidade manual nas Configurações." },
    openWeatherServerErrorFmt = { "Erro do servidor OpenWeather ($it)." },
    openAiRejectedFmt = { "Solicitação rejeitada pela OpenAI: $it" },
    openAiServerErrorFmt = { code, msg -> "Erro da API OpenAI ($code): $msg" },
    relativeTimeNow = "agora",
    relativeTimeMinutesFmt = { "há $it min" },
    relativeTimeHoursFmt = { "há $it h" },
    relativeTimeYesterday = "ontem",
    relativeTimeDaysFmt = { "há $it d" },
    rainPeakFmt = { min, mmMin -> "Pico em ${min}m • %.3f mm/min".format(mmMin) },
    aqiLevelLabel = { aqi ->
        when {
            aqi == null -> "N/D"
            aqi <= 20 -> "Boa"
            aqi <= 40 -> "Razoável"
            aqi <= 60 -> "Moderada"
            aqi <= 80 -> "Ruim"
            else -> "Muito Ruim"
        }
    },
    uvRiskLabel = { uv ->
        when {
            uv < 3.0 -> "Baixo"
            uv < 6.0 -> "Moderado"
            uv < 8.0 -> "Alto"
            uv < 11.0 -> "Muito Alto"
            else -> "Extremo"
        }
    },
    capeRiskLabel = { cape ->
        when {
            cape < 300.0 -> "Estável"
            cape < 1000.0 -> "Marginal"
            cape < 2000.0 -> "Moderada"
            else -> "Forte"
        }
    },
    illuminationFmt = { "$it% ilum." }
)

fun appStrings(locale: Locale = currentDeviceLocale()): AppStrings =
    if (isPortuguese(locale)) PtAppStrings else EnAppStrings

@Composable
fun currentComposeLocale(): Locale {
    val config = LocalConfiguration.current
    return if (!config.locales.isEmpty) config.locales.get(0) else Locale.getDefault()
}

@Composable
fun rememberAppStrings(): AppStrings = appStrings(currentComposeLocale())

fun formatRelativeTime(
    postTimeMillis: Long,
    nowMillis: Long,
    locale: Locale = currentDeviceLocale()
): String {
    val strings = appStrings(locale)
    val diffSec = ((nowMillis - postTimeMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> strings.relativeTimeNow
        diffSec < 3600L -> strings.relativeTimeMinutesFmt(diffSec / 60L)
        diffSec < 86_400L -> strings.relativeTimeHoursFmt(diffSec / 3600L)
        else -> {
            val days = diffSec / 86_400L
            if (days == 1L) strings.relativeTimeYesterday else strings.relativeTimeDaysFmt(days)
        }
    }
}
