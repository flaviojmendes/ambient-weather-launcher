package com.ambient.weatherlauncher.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ambient.weatherlauncher.data.model.AiBackdropMetadata
import com.ambient.weatherlauncher.data.model.AiDailyGenerationUsage
import com.ambient.weatherlauncher.data.model.AiDailyQuotaPolicy
import com.ambient.weatherlauncher.data.model.AiVisualStyle
import com.ambient.weatherlauncher.data.model.AppExperienceMode
import com.ambient.weatherlauncher.data.model.AppUsageStat
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceConfig
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceDefaults
import com.ambient.weatherlauncher.data.model.EcosystemTheme
import com.ambient.weatherlauncher.data.model.GmailMessageItem
import com.ambient.weatherlauncher.data.model.GmailSyncPreferences
import com.ambient.weatherlauncher.data.model.HomeAppFolder
import com.ambient.weatherlauncher.data.model.HomeAppShortcut
import com.ambient.weatherlauncher.data.model.HomeDockConfig
import com.ambient.weatherlauncher.data.model.HomeLayoutMode
import com.ambient.weatherlauncher.data.model.HomeScreenIcon
import com.ambient.weatherlauncher.data.model.HomeScreenPage
import com.ambient.weatherlauncher.data.model.HomeScreenTemplate
import com.ambient.weatherlauncher.data.model.HomeShortcutPoint
import com.ambient.weatherlauncher.data.model.HomeWorkspaceConfig
import com.ambient.weatherlauncher.data.model.HomeWorkspaceDefaults
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.LiveWallpaperOverlayMode
import com.ambient.weatherlauncher.data.model.LocationMode
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.WeatherWidgetDefaults
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetGlobalStyleMapper
import com.ambient.weatherlauncher.data.model.WidgetThemeStyleSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.IOException

private val VALID_WEATHER_WIDGET_KIND_NAMES: Set<String> by lazy {
    WeatherWidgetKind.entries.mapTo(HashSet()) { it.name }
}

/**
 * Strips persisted widget entries whose `WeatherWidgetKind` was removed (such as legacy Health
 * widgets) before deserializing saved home/drawer workspace JSON so upgrades preserve all
 * remaining widgets and user layouts intact.
 */
internal fun stripRemovedWeatherWidgetKindsFromJson(
    rawJson: String,
    validKindNames: Set<String> = VALID_WEATHER_WIDGET_KIND_NAMES
): String {
    val parsed = runCatching { Json.parseToJsonElement(rawJson) }.getOrNull() ?: return rawJson
    val sanitized = sanitizeWidgetKindsElement(parsed, validKindNames)
    return sanitized.toString()
}

private fun sanitizeWidgetKindsElement(
    element: JsonElement,
    validKindNames: Set<String>
): JsonElement = when (element) {
    is JsonArray -> JsonArray(
        element.mapNotNull { item ->
            if (isRemovedWeatherWidgetEntry(item, validKindNames)) {
                null
            } else {
                sanitizeWidgetKindsElement(item, validKindNames)
            }
        }
    )
    is JsonObject -> JsonObject(
        element.mapValues { (_, value) -> sanitizeWidgetKindsElement(value, validKindNames) }
    )
    else -> element
}

private fun isRemovedWeatherWidgetEntry(
    element: JsonElement,
    validKindNames: Set<String>
): Boolean {
    val obj = element as? JsonObject ?: return false
    val directKind = (obj["kind"] as? JsonPrimitive)?.takeIf { it.isString }?.content
    if (directKind != null && directKind !in validKindNames) return true
    val nestedConfigKind = ((obj["config"] as? JsonObject)?.get("kind") as? JsonPrimitive)
        ?.takeIf { it.isString }
        ?.content
    if (nestedConfigKind != null && nestedConfigKind !in validKindNames) return true
    return false
}

private val Context.ambientDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ambient_weather_launcher_prefs"
)

class PreferencesStore(context: Context) {

    private val dataStore = context.applicationContext.ambientDataStore

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val CUSTOM_API_KEY = stringPreferencesKey("custom_api_key")
        val CUSTOM_OPENAI_API_KEY = stringPreferencesKey("custom_openai_api_key")
        val ENABLE_AI_BACKDROP = booleanPreferencesKey("enable_ai_backdrop")
        val AI_VISUAL_STYLE = stringPreferencesKey("ai_visual_style")
        val AUTO_SYNC_LOCK_SCREEN_WALLPAPER = booleanPreferencesKey("auto_sync_lock_screen_wallpaper")
        val LOCK_SCREEN_SHOW_WEATHER_OVERLAY = booleanPreferencesKey("lock_screen_show_weather_overlay")
        val LAST_LOCK_WALLPAPER_SIGNATURE = stringPreferencesKey("last_lock_wallpaper_signature")
        val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock")
        val AUTO_NIGHT_DIMMING_OPT_IN = booleanPreferencesKey("auto_night_dimming_opt_in")
        val SHOW_HOME_DOCK = booleanPreferencesKey("show_home_dock")
        val HOME_DOCK_CONFIG_JSON = stringPreferencesKey("home_dock_config_json")
        val HOME_LAYOUT_MODE = stringPreferencesKey("home_layout_mode")
        val APP_EXPERIENCE_MODE = stringPreferencesKey("app_experience_mode")
        val LIVE_WALLPAPER_PARALLAX = booleanPreferencesKey("live_wallpaper_parallax")
        val LIVE_WALLPAPER_OVERLAY_MODE = stringPreferencesKey("live_wallpaper_overlay_mode")
        val LIVE_WALLPAPER_ICON_SCRIM = floatPreferencesKey("live_wallpaper_icon_scrim")
        val LIVE_WALLPAPER_ANIM_INTENSITY = floatPreferencesKey("live_wallpaper_anim_intensity")
        val ECOSYSTEM_THEME = stringPreferencesKey("ecosystem_theme")
        val ALLOW_ALL_NOTIFICATION_APPS = booleanPreferencesKey("allow_all_notification_apps")
        val ALLOWED_NOTIFICATION_PACKAGES = stringSetPreferencesKey("allowed_notification_packages")
        val LOCATION_MODE = stringPreferencesKey("location_mode")
        val MANUAL_CITY = stringPreferencesKey("manual_city")
        val MANUAL_LAT = doublePreferencesKey("manual_lat")
        val MANUAL_LON = doublePreferencesKey("manual_lon")
        val LAST_KNOWN_LAT = doublePreferencesKey("last_known_lat")
        val LAST_KNOWN_LON = doublePreferencesKey("last_known_lon")
        val CACHED_WEATHER_JSON = stringPreferencesKey("cached_weather_json")
        val CACHED_AI_BACKDROP_JSON = stringPreferencesKey("cached_ai_backdrop_json")
        val CACHED_AI_BACKDROP_CACHE_JSON = stringPreferencesKey("cached_ai_backdrop_cache_json")
        val AI_DAILY_USAGE_JSON = stringPreferencesKey("ai_daily_usage_json")
        val BOUND_WIDGETS_JSON = stringPreferencesKey("bound_widgets_json")
        val WEATHER_WIDGETS_JSON = stringPreferencesKey("weather_widgets_json")
        val HOME_APP_SHORTCUTS_JSON = stringPreferencesKey("home_app_shortcuts_json")
        val HOME_APP_FOLDERS_JSON = stringPreferencesKey("home_app_folders_json")
        val HOME_WORKSPACE_JSON = stringPreferencesKey("home_workspace_json")
        val DRAWER_WORKSPACE_JSON = stringPreferencesKey("drawer_workspace_json")
        val APP_USAGE_STATS_JSON = stringPreferencesKey("app_usage_stats_json")
        val GMAIL_SYNC_PREFS_JSON = stringPreferencesKey("gmail_sync_prefs_json")
        val GMAIL_REMOTE_CACHE_JSON = stringPreferencesKey("gmail_remote_cache_json")
        val GMAIL_NOTIF_CACHE_JSON = stringPreferencesKey("gmail_notif_cache_json")
    }

    private val safeData: Flow<Preferences> = dataStore.data.catch { exception ->
        if (exception is IOException) {
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }

    val settingsFlow: Flow<LauncherSettings> = safeData.map { prefs ->
        val modeName = prefs[Keys.LOCATION_MODE]
        val locationMode = modeName?.let {
            runCatching { LocationMode.valueOf(it) }.getOrNull()
        } ?: LocationMode.AUTO_GPS

        val styleName = prefs[Keys.AI_VISUAL_STYLE]
        val aiVisualStyle = styleName?.let {
            runCatching { AiVisualStyle.valueOf(it) }.getOrNull()
        } ?: AiVisualStyle.CINEMATIC_PHOTO

        val ecosystemTheme = prefs[Keys.ECOSYSTEM_THEME]?.let {
            runCatching { EcosystemTheme.valueOf(it) }.getOrNull()
        } ?: EcosystemTheme.IOS_LIQUID_GLASS

        val dockConfig = prefs[Keys.HOME_DOCK_CONFIG_JSON]?.let { raw ->
            runCatching { json.decodeFromString<HomeDockConfig>(raw) }.getOrNull()?.normalized()
        } ?: HomeDockConfig()

        val homeLayoutMode = prefs[Keys.HOME_LAYOUT_MODE]?.let {
            runCatching { HomeLayoutMode.valueOf(it) }.getOrNull()
        } ?: HomeLayoutMode.VERTICAL_SCROLL

        val lockShowWeather = prefs[Keys.LOCK_SCREEN_SHOW_WEATHER_OVERLAY] ?: true
        val appExperienceMode = prefs[Keys.APP_EXPERIENCE_MODE]?.let {
            runCatching { AppExperienceMode.valueOf(it) }.getOrNull()
        } ?: AppExperienceMode.AUTO
        val liveWallpaperOverlayMode = prefs[Keys.LIVE_WALLPAPER_OVERLAY_MODE]?.let {
            runCatching { LiveWallpaperOverlayMode.valueOf(it) }.getOrNull()
        } ?: if (lockShowWeather) {
            LiveWallpaperOverlayMode.LOCK_SCREEN_ONLY
        } else {
            LiveWallpaperOverlayMode.OFF
        }

        LauncherSettings(
            customApiKey = prefs[Keys.CUSTOM_API_KEY] ?: "",
            customOpenAiApiKey = prefs[Keys.CUSTOM_OPENAI_API_KEY] ?: "",
            enableAiBackdrop = prefs[Keys.ENABLE_AI_BACKDROP] ?: true,
            aiVisualStyle = aiVisualStyle,
            autoSyncLockScreenWallpaper = prefs[Keys.AUTO_SYNC_LOCK_SCREEN_WALLPAPER] ?: true,
            lockScreenShowWeatherOverlay = lockShowWeather,
            use24HourClock = prefs[Keys.USE_24_HOUR_CLOCK] ?: true,
            autoNightDimming = prefs[Keys.AUTO_NIGHT_DIMMING_OPT_IN] ?: false,
            showHomeDock = prefs[Keys.SHOW_HOME_DOCK] ?: true,
            ecosystemTheme = ecosystemTheme,
            allowAllNotificationApps = prefs[Keys.ALLOW_ALL_NOTIFICATION_APPS] ?: false,
            allowedNotificationPackages = prefs[Keys.ALLOWED_NOTIFICATION_PACKAGES]
                ?: LauncherSettings.DEFAULT_PRIORITY_NOTIFICATION_PACKAGES,
            locationMode = locationMode,
            manualCity = prefs[Keys.MANUAL_CITY] ?: "",
            manualLat = prefs[Keys.MANUAL_LAT],
            manualLon = prefs[Keys.MANUAL_LON],
            lastKnownLat = prefs[Keys.LAST_KNOWN_LAT],
            lastKnownLon = prefs[Keys.LAST_KNOWN_LON],
            dockConfig = dockConfig,
            homeLayoutMode = homeLayoutMode,
            appExperienceMode = appExperienceMode,
            liveWallpaperParallaxEnabled = prefs[Keys.LIVE_WALLPAPER_PARALLAX] ?: true,
            liveWallpaperOverlayMode = liveWallpaperOverlayMode,
            liveWallpaperIconContrastScrim = (prefs[Keys.LIVE_WALLPAPER_ICON_SCRIM] ?: 0.16f).coerceIn(0f, 0.45f),
            liveWallpaperAnimationIntensity = (prefs[Keys.LIVE_WALLPAPER_ANIM_INTENSITY] ?: 1.0f).coerceIn(0.5f, 1.35f)
        )
    }

    val cachedWeatherFlow: Flow<WeatherSnapshot?> = safeData.map { prefs ->
        val raw = prefs[Keys.CACHED_WEATHER_JSON] ?: return@map null
        runCatching { json.decodeFromString<WeatherSnapshot>(raw) }.getOrNull()
    }

    val cachedAiBackdropFlow: Flow<AiBackdropMetadata?> = safeData.map { prefs ->
        val raw = prefs[Keys.CACHED_AI_BACKDROP_JSON] ?: return@map null
        runCatching { json.decodeFromString<AiBackdropMetadata>(raw) }.getOrNull()
    }

    val cachedAiBackdropArchiveFlow: Flow<List<AiBackdropMetadata>> = safeData.map { prefs ->
        val rawArchive = prefs[Keys.CACHED_AI_BACKDROP_CACHE_JSON]
        if (!rawArchive.isNullOrBlank()) {
            runCatching { json.decodeFromString<List<AiBackdropMetadata>>(rawArchive) }
                .getOrDefault(emptyList())
        } else {
            val legacy = prefs[Keys.CACHED_AI_BACKDROP_JSON]?.let { raw ->
                runCatching { json.decodeFromString<AiBackdropMetadata>(raw) }.getOrNull()
            }
            listOfNotNull(legacy)
        }
    }

    val aiDailyUsageFlow: Flow<AiDailyGenerationUsage> = safeData.map { prefs ->
        val raw = prefs[Keys.AI_DAILY_USAGE_JSON] ?: return@map AiDailyGenerationUsage()
        runCatching { json.decodeFromString<AiDailyGenerationUsage>(raw) }
            .getOrDefault(AiDailyGenerationUsage())
    }

    val homeWorkspaceFlow: Flow<HomeWorkspaceConfig> = safeData.map(::resolveHomeWorkspace)

    val boundWidgetsFlow: Flow<List<BoundWidgetConfig>> = homeWorkspaceFlow.map {
        it.activeScreen.boundWidgets
    }

    val weatherWidgetsFlow: Flow<List<WeatherWidgetConfig>> = homeWorkspaceFlow.map {
        it.activeScreen.weatherWidgets
    }

    val homeShortcutsFlow: Flow<List<HomeAppShortcut>> = homeWorkspaceFlow.map {
        it.activeScreen.homeShortcuts
    }

    val homeFoldersFlow: Flow<List<HomeAppFolder>> = homeWorkspaceFlow.map {
        it.activeScreen.homeFolders
    }

    private fun resolveHomeWorkspace(prefs: Preferences): HomeWorkspaceConfig {
        val rawWorkspace = prefs[Keys.HOME_WORKSPACE_JSON]
        if (!rawWorkspace.isNullOrBlank()) {
            val sanitized = stripRemovedWeatherWidgetKindsFromJson(rawWorkspace)
            val decoded = runCatching {
                json.decodeFromString<HomeWorkspaceConfig>(sanitized)
            }.getOrNull()
            if (decoded != null) {
                return HomeWorkspaceDefaults.normalize(decoded)
            }
        }
        return HomeWorkspaceDefaults.migrateLegacy(
            weatherWidgets = decodeWeatherWidgets(prefs[Keys.WEATHER_WIDGETS_JSON]),
            boundWidgets = decodeWidgets(prefs[Keys.BOUND_WIDGETS_JSON]),
            homeShortcuts = decodeHomeShortcuts(prefs[Keys.HOME_APP_SHORTCUTS_JSON]),
            homeFolders = decodeHomeFolders(prefs[Keys.HOME_APP_FOLDERS_JSON])
        )
    }

    private suspend fun editActiveHomeScreen(
        transform: (HomeScreenPage, Preferences) -> HomeScreenPage
    ) {
        dataStore.edit { prefs ->
            val workspace = resolveHomeWorkspace(prefs)
            val activeId = workspace.activeScreen.id
            val updatedWorkspace = HomeWorkspaceDefaults.normalize(
                workspace.copy(
                    screens = workspace.screens.map { screen ->
                        if (screen.id == activeId) transform(screen, prefs) else screen
                    }
                )
            )
            prefs[Keys.HOME_WORKSPACE_JSON] = json.encodeToString(updatedWorkspace)
        }
    }

    val drawerWorkspaceFlow: Flow<DrawerWorkspaceConfig?> = safeData.map { prefs ->
        val raw = prefs[Keys.DRAWER_WORKSPACE_JSON] ?: return@map null
        val sanitized = stripRemovedWeatherWidgetKindsFromJson(raw)
        runCatching { json.decodeFromString<DrawerWorkspaceConfig>(sanitized) }.getOrNull()
    }

    val appUsageStatsFlow: Flow<Map<String, AppUsageStat>> = safeData.map { prefs ->
        val raw = prefs[Keys.APP_USAGE_STATS_JSON] ?: return@map emptyMap()
        runCatching { json.decodeFromString<Map<String, AppUsageStat>>(raw) }.getOrDefault(emptyMap())
    }

    val gmailSyncPreferencesFlow: Flow<GmailSyncPreferences> = safeData.map { prefs ->
        val raw = prefs[Keys.GMAIL_SYNC_PREFS_JSON] ?: return@map GmailSyncPreferences()
        runCatching { json.decodeFromString<GmailSyncPreferences>(raw) }
            .getOrDefault(GmailSyncPreferences())
    }

    val cachedGmailRemoteMessagesFlow: Flow<List<GmailMessageItem>> = safeData.map { prefs ->
        val raw = prefs[Keys.GMAIL_REMOTE_CACHE_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<GmailMessageItem>>(raw) }
            .getOrDefault(emptyList())
    }

    val cachedGmailNotifMessagesFlow: Flow<List<GmailMessageItem>> = safeData.map { prefs ->
        val raw = prefs[Keys.GMAIL_NOTIF_CACHE_JSON] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<GmailMessageItem>>(raw) }
            .getOrDefault(emptyList())
    }

    suspend fun saveSettings(settings: LauncherSettings) {
        dataStore.edit { prefs ->
            prefs[Keys.CUSTOM_API_KEY] = settings.customApiKey.trim()
            prefs[Keys.CUSTOM_OPENAI_API_KEY] = settings.customOpenAiApiKey.trim()
            prefs[Keys.ENABLE_AI_BACKDROP] = settings.enableAiBackdrop
            prefs[Keys.AI_VISUAL_STYLE] = settings.aiVisualStyle.name
            prefs[Keys.AUTO_SYNC_LOCK_SCREEN_WALLPAPER] = settings.autoSyncLockScreenWallpaper
            prefs[Keys.LOCK_SCREEN_SHOW_WEATHER_OVERLAY] = settings.lockScreenShowWeatherOverlay
            prefs[Keys.USE_24_HOUR_CLOCK] = settings.use24HourClock
            prefs[Keys.AUTO_NIGHT_DIMMING_OPT_IN] = settings.autoNightDimming
            prefs[Keys.SHOW_HOME_DOCK] = settings.showHomeDock
            prefs[Keys.HOME_DOCK_CONFIG_JSON] = json.encodeToString(settings.dockConfig.normalized())
            prefs[Keys.HOME_LAYOUT_MODE] = settings.homeLayoutMode.name
            prefs[Keys.APP_EXPERIENCE_MODE] = settings.appExperienceMode.name
            prefs[Keys.LIVE_WALLPAPER_PARALLAX] = settings.liveWallpaperParallaxEnabled
            prefs[Keys.LIVE_WALLPAPER_OVERLAY_MODE] = settings.liveWallpaperOverlayMode.name
            prefs[Keys.LIVE_WALLPAPER_ICON_SCRIM] = settings.liveWallpaperIconContrastScrim.coerceIn(0f, 0.45f)
            prefs[Keys.LIVE_WALLPAPER_ANIM_INTENSITY] = settings.liveWallpaperAnimationIntensity.coerceIn(0.5f, 1.35f)
            prefs[Keys.ECOSYSTEM_THEME] = settings.ecosystemTheme.name
            prefs[Keys.ALLOW_ALL_NOTIFICATION_APPS] = settings.allowAllNotificationApps
            prefs[Keys.ALLOWED_NOTIFICATION_PACKAGES] = settings.allowedNotificationPackages
            prefs[Keys.LOCATION_MODE] = settings.locationMode.name
            prefs[Keys.MANUAL_CITY] = settings.manualCity.trim()

            if (settings.manualLat != null) {
                prefs[Keys.MANUAL_LAT] = settings.manualLat
            } else {
                prefs.remove(Keys.MANUAL_LAT)
            }

            if (settings.manualLon != null) {
                prefs[Keys.MANUAL_LON] = settings.manualLon
            } else {
                prefs.remove(Keys.MANUAL_LON)
            }
        }
    }

    suspend fun saveDockConfig(config: HomeDockConfig) {
        dataStore.edit { prefs ->
            prefs[Keys.HOME_DOCK_CONFIG_JSON] = json.encodeToString(config.normalized())
        }
    }

    suspend fun setHomeLayoutMode(mode: HomeLayoutMode) {
        dataStore.edit { prefs ->
            prefs[Keys.HOME_LAYOUT_MODE] = mode.name
        }
    }

    suspend fun setAppExperienceMode(mode: AppExperienceMode) {
        dataStore.edit { prefs ->
            prefs[Keys.APP_EXPERIENCE_MODE] = mode.name
        }
    }

    suspend fun setActiveHomeScreen(screenId: String) {
        dataStore.edit { prefs ->
            val current = resolveHomeWorkspace(prefs)
            if (current.screens.any { it.id == screenId } && current.activeScreenId != screenId) {
                val updated = HomeWorkspaceDefaults.normalize(current.copy(activeScreenId = screenId))
                prefs[Keys.HOME_WORKSPACE_JSON] = json.encodeToString(updated)
            }
        }
    }

    suspend fun addHomeScreen(
        name: String,
        icon: HomeScreenIcon,
        template: HomeScreenTemplate
    ): HomeScreenPage {
        var createdPage = HomeWorkspaceDefaults.defaultHomeScreen()
        dataStore.edit { prefs ->
            val current = resolveHomeWorkspace(prefs)
            val activeTheme = prefs[Keys.ECOSYSTEM_THEME]?.let {
                runCatching { EcosystemTheme.valueOf(it) }.getOrNull()
            } ?: EcosystemTheme.IOS_LIQUID_GLASS
            val newId = "screen_${System.currentTimeMillis()}_${current.screens.size + 1}"
            createdPage = HomeWorkspaceDefaults.createScreenFromTemplate(
                id = newId,
                name = name,
                icon = icon,
                template = template,
                activeTheme = activeTheme,
                sourceScreen = current.activeScreen
            )
            val updated = HomeWorkspaceDefaults.normalize(
                current.copy(
                    activeScreenId = createdPage.id,
                    screens = current.screens + createdPage
                )
            )
            createdPage = updated.screens.firstOrNull { it.id == createdPage.id } ?: createdPage
            prefs[Keys.HOME_WORKSPACE_JSON] = json.encodeToString(updated)
        }
        return createdPage
    }

    suspend fun updateHomeScreenMeta(
        screenId: String,
        name: String,
        icon: HomeScreenIcon
    ) {
        dataStore.edit { prefs ->
            val current = resolveHomeWorkspace(prefs)
            val updated = HomeWorkspaceDefaults.normalize(
                current.copy(
                    screens = current.screens.map { screen ->
                        if (screen.id == screenId) {
                            screen.copy(
                                name = name.trim().ifBlank { icon.label() },
                                icon = icon
                            )
                        } else screen
                    }
                )
            )
            prefs[Keys.HOME_WORKSPACE_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun reorderHomeScreen(screenId: String, delta: Int) {
        dataStore.edit { prefs ->
            val current = resolveHomeWorkspace(prefs)
            val list = current.screens.toMutableList()
            val idx = list.indexOfFirst { it.id == screenId }
            if (idx >= 0) {
                val targetIdx = (idx + delta).coerceIn(0, list.lastIndex)
                if (targetIdx != idx) {
                    val moved = list.removeAt(idx)
                    list.add(targetIdx, moved)
                    val updated = HomeWorkspaceDefaults.normalize(current.copy(screens = list))
                    prefs[Keys.HOME_WORKSPACE_JSON] = json.encodeToString(updated)
                }
            }
        }
    }

    suspend fun deleteHomeScreen(screenId: String): List<Int> {
        var orphanedWidgetIds = emptyList<Int>()
        dataStore.edit { prefs ->
            val current = resolveHomeWorkspace(prefs)
            if (current.screens.size <= 1) return@edit
            val removedIdx = current.screens.indexOfFirst { it.id == screenId }
            if (removedIdx < 0) return@edit
            val doomed = current.screens[removedIdx]
            val remaining = current.screens.filterNot { it.id == screenId }
            if (remaining.isEmpty()) return@edit

            val remainingWidgetIds = remaining.flatMap { s -> s.boundWidgets.map { it.appWidgetId } }.toSet()
            orphanedWidgetIds = doomed.boundWidgets
                .map { it.appWidgetId }
                .filterNot { remainingWidgetIds.contains(it) }

            val nextActiveId = if (current.activeScreenId == screenId) {
                remaining[removedIdx.coerceAtMost(remaining.lastIndex)].id
            } else {
                current.activeScreenId
            }
            val updated = HomeWorkspaceDefaults.normalize(
                current.copy(activeScreenId = nextActiveId, screens = remaining)
            )
            prefs[Keys.HOME_WORKSPACE_JSON] = json.encodeToString(updated)
        }
        return orphanedWidgetIds
    }

    suspend fun saveLastKnownLocation(lat: Double, lon: Double) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_KNOWN_LAT] = lat
            prefs[Keys.LAST_KNOWN_LON] = lon
        }
    }

    suspend fun getLastLockWallpaperSignature(): String? =
        safeData.first()[Keys.LAST_LOCK_WALLPAPER_SIGNATURE]

    suspend fun saveLastLockWallpaperSignature(signature: String) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_LOCK_WALLPAPER_SIGNATURE] = signature
        }
    }

    suspend fun saveWeatherSnapshot(snapshot: WeatherSnapshot) {
        dataStore.edit { prefs ->
            prefs[Keys.CACHED_WEATHER_JSON] = json.encodeToString(snapshot)
        }
    }

    suspend fun saveAiBackdropMetadata(metadata: AiBackdropMetadata) {
        dataStore.edit { prefs ->
            prefs[Keys.CACHED_AI_BACKDROP_JSON] = json.encodeToString(metadata)
        }
    }

    suspend fun saveAiBackdropCacheState(
        active: AiBackdropMetadata?,
        archive: List<AiBackdropMetadata>
    ) {
        dataStore.edit { prefs ->
            if (active != null) {
                prefs[Keys.CACHED_AI_BACKDROP_JSON] = json.encodeToString(active)
            } else {
                prefs.remove(Keys.CACHED_AI_BACKDROP_JSON)
            }
            prefs[Keys.CACHED_AI_BACKDROP_CACHE_JSON] = json.encodeToString(archive)
        }
    }

    suspend fun recordAiImageGenerated(
        nowMillis: Long = System.currentTimeMillis()
    ): AiDailyGenerationUsage {
        val todayKey = AiDailyQuotaPolicy.localDateKey(nowMillis)
        var updatedUsage = AiDailyGenerationUsage(dateKey = todayKey, count = 1)
        dataStore.edit { prefs ->
            val current = prefs[Keys.AI_DAILY_USAGE_JSON]?.let { raw ->
                runCatching { json.decodeFromString<AiDailyGenerationUsage>(raw) }.getOrNull()
            } ?: AiDailyGenerationUsage()
            updatedUsage = AiDailyQuotaPolicy.recordGeneration(current, todayDateKey = todayKey)
            prefs[Keys.AI_DAILY_USAGE_JSON] = json.encodeToString(updatedUsage)
        }
        return updatedUsage
    }

    suspend fun addBoundWidget(config: BoundWidgetConfig) {
        editActiveHomeScreen { screen, prefs ->
            val current = screen.boundWidgets.filterNot { it.appWidgetId == config.appWidgetId }
            val index = current.size
            val activeTheme = prefs[Keys.ECOSYSTEM_THEME]?.let {
                runCatching { EcosystemTheme.valueOf(it) }.getOrNull()
            } ?: EcosystemTheme.IOS_LIQUID_GLASS
            val spec = activeTheme.dataPreset.widgetSpec
            val cascaded = clampWidgetConfig(
                config.copy(
                    xFraction = (0.58f + (index % 3) * 0.04f).coerceIn(0f, 1f),
                    yFraction = (0.42f + (index % 3) * 0.06f).coerceIn(0f, 1f),
                    frameStyle = spec.frameStyle,
                    contentTint = spec.contentTint,
                    stripInternalBackground = spec.stripInternalBackground,
                    backgroundOpacity = spec.backgroundOpacity,
                    cornerRadiusDp = spec.cornerRadiusDp,
                    contentScale = spec.contentScale
                )
            )
            screen.copy(boundWidgets = current + cascaded)
        }
    }

    suspend fun updateBoundWidget(updatedConfig: BoundWidgetConfig) {
        val clamped = clampWidgetConfig(updatedConfig)
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                boundWidgets = screen.boundWidgets.map { widget ->
                    if (widget.appWidgetId == clamped.appWidgetId) clamped else widget
                }
            )
        }
    }

    suspend fun updateBoundWidgetHeight(appWidgetId: Int, heightDp: Int) {
        val clampedHeight = heightDp.coerceIn(
            BoundWidgetConfig.MIN_HEIGHT_DP,
            BoundWidgetConfig.MAX_HEIGHT_DP
        )
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                boundWidgets = screen.boundWidgets.map { widget ->
                    if (widget.appWidgetId == appWidgetId) widget.copy(heightDp = clampedHeight) else widget
                }
            )
        }
    }

    private fun clampWidgetConfig(config: BoundWidgetConfig): BoundWidgetConfig {
        return config.copy(
            widthDp = config.widthDp.coerceIn(
                BoundWidgetConfig.MIN_WIDTH_DP,
                BoundWidgetConfig.MAX_WIDTH_DP
            ),
            heightDp = config.heightDp.coerceIn(
                BoundWidgetConfig.MIN_HEIGHT_DP,
                BoundWidgetConfig.MAX_HEIGHT_DP
            ),
            xFraction = config.xFraction.coerceIn(0f, 1f),
            yFraction = config.yFraction.coerceIn(0f, 1f),
            backgroundOpacity = config.backgroundOpacity.coerceIn(0f, 1f),
            cornerRadiusDp = config.cornerRadiusDp.coerceIn(0, 44),
            contentScale = config.contentScale.coerceIn(0.7f, 1.4f),
            mobileHeightDp = config.mobileHeightDp?.coerceIn(
                BoundWidgetConfig.MIN_MOBILE_HEIGHT_DP,
                BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP
            ),
            mobilePortrait = config.mobilePortrait?.normalized(),
            mobileLandscape = config.mobileLandscape?.normalized(),
            pagedPortrait = config.pagedPortrait?.normalized(),
            pagedLandscape = config.pagedLandscape?.normalized()
        )
    }

    suspend fun removeBoundWidget(appWidgetId: Int) {
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                boundWidgets = screen.boundWidgets.filterNot { it.appWidgetId == appWidgetId }
            )
        }
    }

    private fun decodeWidgets(raw: String?): List<BoundWidgetConfig> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<BoundWidgetConfig>>(raw) }
            .getOrDefault(emptyList())
    }

    suspend fun toggleWeatherWidget(kind: WeatherWidgetKind, enabled: Boolean) {
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                weatherWidgets = screen.weatherWidgets.map { widget ->
                    if (widget.kind == kind) widget.copy(enabled = enabled) else widget
                }
            )
        }
    }

    suspend fun setWeatherWidgetsEnabledPreset(enabledKinds: Set<WeatherWidgetKind>) {
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                weatherWidgets = screen.weatherWidgets.map { widget ->
                    widget.copy(enabled = enabledKinds.contains(widget.kind))
                }
            )
        }
    }

    suspend fun updateWeatherWidget(updatedConfig: WeatherWidgetConfig) {
        editActiveHomeScreen { screen, _ ->
            val merged = screen.weatherWidgets.map { widget ->
                if (widget.kind == updatedConfig.kind) updatedConfig else widget
            }
            screen.copy(weatherWidgets = WeatherWidgetDefaults.normalizeAndMerge(merged))
        }
    }

    suspend fun resetWeatherWidgetsToDefaults() {
        editActiveHomeScreen { screen, prefs ->
            val activeTheme = prefs[Keys.ECOSYSTEM_THEME]?.let {
                runCatching { EcosystemTheme.valueOf(it) }.getOrNull()
            } ?: EcosystemTheme.IOS_LIQUID_GLASS
            val preset = activeTheme.dataPreset
            val defaults = WidgetGlobalStyleMapper
                .applyStyleToWeatherWidgets(WeatherWidgetDefaults.defaultWidgets(), preset.widgetSpec)
                .map { w ->
                    w.copy(
                        miniVisualStyle = preset.miniVisualStyle,
                        statusBarConfig = w.statusBarConfig.copy(visualMode = preset.statusBarVisualMode)
                    )
                }
            screen.copy(
                weatherWidgets = defaults,
                boundWidgets = screen.boundWidgets.map {
                    it.copy(
                        mobileHeightDp = null,
                        mobilePortrait = null,
                        mobileLandscape = null,
                        pagedPortrait = null,
                        pagedLandscape = null
                    )
                },
                homeShortcuts = screen.homeShortcuts.map {
                    it.copy(
                        mobilePortrait = null,
                        mobileLandscape = null,
                        pagedPortrait = null,
                        pagedLandscape = null
                    )
                },
                homeFolders = screen.homeFolders.map {
                    it.copy(
                        mobilePortrait = null,
                        mobileLandscape = null,
                        pagedPortrait = null,
                        pagedLandscape = null
                    )
                }
            )
        }
    }

    suspend fun applyEcosystemTheme(
        theme: EcosystemTheme,
        fallbackDrawerWorkspace: DrawerWorkspaceConfig? = null
    ) {
        val preset = theme.dataPreset
        dataStore.edit { prefs ->
            prefs[Keys.ECOSYSTEM_THEME] = theme.name

            val updatedHome = HomeWorkspaceDefaults.applyEcosystemTheme(
                resolveHomeWorkspace(prefs),
                theme
            ).let { ws ->
                ws.copy(
                    screens = ws.screens.map { screen ->
                        screen.copy(boundWidgets = screen.boundWidgets.map(::clampWidgetConfig))
                    }
                )
            }
            prefs[Keys.HOME_WORKSPACE_JSON] = json.encodeToString(
                HomeWorkspaceDefaults.normalize(updatedHome)
            )

            val targetWorkspace = decodeDrawerWorkspace(prefs[Keys.DRAWER_WORKSPACE_JSON])
                ?: fallbackDrawerWorkspace
            if (targetWorkspace != null) {
                prefs[Keys.DRAWER_WORKSPACE_JSON] = json.encodeToString(
                    DrawerWorkspaceDefaults.applyEcosystemTheme(targetWorkspace, theme)
                )
            }
        }
    }

    suspend fun applyGlobalWidgetStyle(
        spec: WidgetThemeStyleSpec,
        includeDrawerWorkspace: Boolean = true,
        fallbackDrawerWorkspace: DrawerWorkspaceConfig? = null
    ) {
        dataStore.edit { prefs ->
            val updatedHome = HomeWorkspaceDefaults.applyGlobalWidgetStyle(
                resolveHomeWorkspace(prefs),
                spec
            ).let { ws ->
                ws.copy(
                    screens = ws.screens.map { screen ->
                        screen.copy(boundWidgets = screen.boundWidgets.map(::clampWidgetConfig))
                    }
                )
            }
            prefs[Keys.HOME_WORKSPACE_JSON] = json.encodeToString(
                HomeWorkspaceDefaults.normalize(updatedHome)
            )

            if (includeDrawerWorkspace) {
                val targetWorkspace = decodeDrawerWorkspace(prefs[Keys.DRAWER_WORKSPACE_JSON])
                    ?: fallbackDrawerWorkspace
                if (targetWorkspace != null) {
                    prefs[Keys.DRAWER_WORKSPACE_JSON] = json.encodeToString(
                        DrawerWorkspaceDefaults.applyGlobalWidgetStyle(targetWorkspace, spec)
                    )
                }
            }
        }
    }

    suspend fun resetAllWidgetStyles(
        includeDrawerWorkspace: Boolean = true,
        fallbackDrawerWorkspace: DrawerWorkspaceConfig? = null
    ) {
        dataStore.edit { prefs ->
            val updatedHome = HomeWorkspaceDefaults.resetAllWidgetStyles(
                resolveHomeWorkspace(prefs)
            ).let { ws ->
                ws.copy(
                    screens = ws.screens.map { screen ->
                        screen.copy(boundWidgets = screen.boundWidgets.map(::clampWidgetConfig))
                    }
                )
            }
            prefs[Keys.HOME_WORKSPACE_JSON] = json.encodeToString(
                HomeWorkspaceDefaults.normalize(updatedHome)
            )

            if (includeDrawerWorkspace) {
                val targetWorkspace = decodeDrawerWorkspace(prefs[Keys.DRAWER_WORKSPACE_JSON])
                    ?: fallbackDrawerWorkspace
                if (targetWorkspace != null) {
                    prefs[Keys.DRAWER_WORKSPACE_JSON] = json.encodeToString(
                        DrawerWorkspaceDefaults.resetGlobalWidgetStyles(targetWorkspace)
                    )
                }
            }
        }
    }

    suspend fun restoreWidgetStylesSnapshot(
        weatherWidgets: List<WeatherWidgetConfig>,
        boundWidgets: List<BoundWidgetConfig>,
        drawerWorkspace: DrawerWorkspaceConfig?
    ) {
        dataStore.edit { prefs ->
            val currentHome = resolveHomeWorkspace(prefs)
            val activeId = currentHome.activeScreen.id
            val restoredHome = HomeWorkspaceDefaults.normalize(
                currentHome.copy(
                    screens = currentHome.screens.map { screen ->
                        if (screen.id == activeId) {
                            screen.copy(
                                weatherWidgets = WeatherWidgetDefaults.normalizeAndMerge(weatherWidgets),
                                boundWidgets = boundWidgets.map(::clampWidgetConfig)
                            )
                        } else screen
                    }
                )
            )
            prefs[Keys.HOME_WORKSPACE_JSON] = json.encodeToString(restoredHome)
            if (drawerWorkspace != null && prefs.contains(Keys.DRAWER_WORKSPACE_JSON)) {
                prefs[Keys.DRAWER_WORKSPACE_JSON] = json.encodeToString(drawerWorkspace)
            }
        }
    }

    private fun decodeDrawerWorkspace(raw: String?): DrawerWorkspaceConfig? {
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<DrawerWorkspaceConfig>(raw) }.getOrNull()
    }

    suspend fun toggleHomeShortcut(app: LaunchableApp) {
        editActiveHomeScreen { screen, _ ->
            val current = screen.homeShortcuts
            val exists = current.any { it.stableAppKey == app.stableKey }
            val updated = if (exists) {
                current.filterNot { it.stableAppKey == app.stableKey }
            } else {
                val index = current.size
                current + HomeAppShortcut(
                    id = "home_app_${System.currentTimeMillis()}_${app.packageName.hashCode()}",
                    packageName = app.packageName,
                    activityName = app.activityName,
                    xFraction = (0.04f + (index % 6) * 0.09f).coerceIn(0f, 1f),
                    yFraction = (0.84f - (index / 6) * 0.14f).coerceIn(0f, 1f)
                )
            }
            screen.copy(homeShortcuts = updated)
        }
    }

    suspend fun addOrMoveHomeShortcut(
        app: LaunchableApp,
        xFraction: Float,
        yFraction: Float,
        mobilePoint: HomeShortcutPoint?,
        isLandscape: Boolean,
        isPagedMode: Boolean = false
    ) {
        val safeX = xFraction.coerceIn(0f, 1f)
        val safeY = yFraction.coerceIn(0f, 1f)
        val normalizedMobile = mobilePoint?.normalized()
        val unpagedPoint = normalizedMobile?.copy(pageIndex = 0)
        editActiveHomeScreen { screen, _ ->
            val current = screen.homeShortcuts
            val existing = current.firstOrNull { it.stableAppKey == app.stableKey }
            val updated = if (existing != null) {
                current.map { item ->
                    if (item.id == existing.id) {
                        when {
                            normalizedMobile != null && isPagedMode && isLandscape ->
                                item.copy(pagedLandscape = normalizedMobile)
                            normalizedMobile != null && isPagedMode ->
                                item.copy(pagedPortrait = normalizedMobile)
                            normalizedMobile != null && isLandscape ->
                                item.copy(mobileLandscape = unpagedPoint)
                            normalizedMobile != null ->
                                item.copy(mobilePortrait = unpagedPoint)
                            else ->
                                item.copy(xFraction = safeX, yFraction = safeY)
                        }
                    } else item
                }
            } else {
                current + HomeAppShortcut(
                    id = "home_app_${System.currentTimeMillis()}_${app.packageName.hashCode()}",
                    packageName = app.packageName,
                    activityName = app.activityName,
                    xFraction = safeX,
                    yFraction = safeY,
                    mobilePortrait = if (unpagedPoint != null && !isLandscape) unpagedPoint else null,
                    mobileLandscape = if (unpagedPoint != null && isLandscape) unpagedPoint else null,
                    pagedPortrait = if (normalizedMobile != null && isPagedMode && !isLandscape) normalizedMobile else null,
                    pagedLandscape = if (normalizedMobile != null && isPagedMode && isLandscape) normalizedMobile else null
                )
            }
            screen.copy(homeShortcuts = updated)
        }
    }

    suspend fun removeHomeShortcut(stableAppKey: String) {
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                homeShortcuts = screen.homeShortcuts.filterNot { it.stableAppKey == stableAppKey }
            )
        }
    }

    suspend fun moveHomeShortcut(stableAppKey: String, delta: Int) {
        editActiveHomeScreen { screen, _ ->
            val current = screen.homeShortcuts.toMutableList()
            val idx = current.indexOfFirst { it.stableAppKey == stableAppKey }
            if (idx >= 0) {
                val target = (idx + delta).coerceIn(0, current.lastIndex)
                if (target != idx) {
                    val moved = current.removeAt(idx)
                    current.add(target, moved)
                    screen.copy(homeShortcuts = current)
                } else screen
            } else screen
        }
    }

    suspend fun updateHomeShortcutPosition(shortcutId: String, xFraction: Float, yFraction: Float) {
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                homeShortcuts = screen.homeShortcuts.map { item ->
                    if (item.id == shortcutId) {
                        item.copy(
                            xFraction = xFraction.coerceIn(0f, 1f),
                            yFraction = yFraction.coerceIn(0f, 1f)
                        )
                    } else item
                }
            )
        }
    }

    suspend fun updateHomeShortcutMobilePosition(
        shortcutId: String,
        isLandscape: Boolean,
        xFraction: Float,
        yDp: Float
    ) {
        val point = HomeShortcutPoint(xFraction = xFraction, yDp = yDp).normalized()
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                homeShortcuts = screen.homeShortcuts.map { item ->
                    if (item.id == shortcutId) {
                        if (isLandscape) item.copy(mobileLandscape = point) else item.copy(mobilePortrait = point)
                    } else item
                }
            )
        }
    }

    suspend fun updateHomeShortcutPagedPosition(
        shortcutId: String,
        isLandscape: Boolean,
        xFraction: Float,
        yDp: Float,
        pageIndex: Int
    ) {
        val point = HomeShortcutPoint(xFraction = xFraction, yDp = yDp, pageIndex = pageIndex).normalized()
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                homeShortcuts = screen.homeShortcuts.map { item ->
                    if (item.id == shortcutId) {
                        if (isLandscape) item.copy(pagedLandscape = point) else item.copy(pagedPortrait = point)
                    } else item
                }
            )
        }
    }

    private fun decodeHomeShortcuts(raw: String?): List<HomeAppShortcut> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<HomeAppShortcut>>(raw) }
            .getOrDefault(emptyList())
    }

    suspend fun saveHomeFolder(folder: HomeAppFolder) {
        editActiveHomeScreen { screen, _ ->
            val current = screen.homeFolders
            val exists = current.any { it.id == folder.id }
            val updated = if (exists) {
                current.map { item ->
                    if (item.id == folder.id) {
                        item.copy(
                            name = folder.name,
                            appKeys = folder.appKeys,
                            accentHex = folder.accentHex
                        )
                    } else item
                }
            } else {
                val idx = current.size
                current + folder.copy(
                    xFraction = (0.08f + (idx % 5) * 0.10f).coerceIn(0f, 1f),
                    yFraction = (0.84f - (idx / 5) * 0.14f).coerceIn(0f, 1f)
                )
            }
            screen.copy(homeFolders = updated)
        }
    }

    suspend fun removeHomeFolder(folderId: String) {
        editActiveHomeScreen { screen, _ ->
            screen.copy(homeFolders = screen.homeFolders.filterNot { it.id == folderId })
        }
    }

    suspend fun updateHomeFolderPosition(folderId: String, xFraction: Float, yFraction: Float) {
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                homeFolders = screen.homeFolders.map { item ->
                    if (item.id == folderId) {
                        item.copy(
                            xFraction = xFraction.coerceIn(0f, 1f),
                            yFraction = yFraction.coerceIn(0f, 1f)
                        )
                    } else item
                }
            )
        }
    }

    suspend fun updateHomeFolderMobilePosition(
        folderId: String,
        isLandscape: Boolean,
        xFraction: Float,
        yDp: Float
    ) {
        val point = HomeShortcutPoint(xFraction = xFraction, yDp = yDp).normalized()
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                homeFolders = screen.homeFolders.map { item ->
                    if (item.id == folderId) {
                        if (isLandscape) item.copy(mobileLandscape = point) else item.copy(mobilePortrait = point)
                    } else item
                }
            )
        }
    }

    suspend fun updateHomeFolderPagedPosition(
        folderId: String,
        isLandscape: Boolean,
        xFraction: Float,
        yDp: Float,
        pageIndex: Int
    ) {
        val point = HomeShortcutPoint(xFraction = xFraction, yDp = yDp, pageIndex = pageIndex).normalized()
        editActiveHomeScreen { screen, _ ->
            screen.copy(
                homeFolders = screen.homeFolders.map { item ->
                    if (item.id == folderId) {
                        if (isLandscape) item.copy(pagedLandscape = point) else item.copy(pagedPortrait = point)
                    } else item
                }
            )
        }
    }

    suspend fun mergeShortcutsIntoHomeFolder(
        draggedShortcutId: String,
        targetShortcutId: String,
        defaultName: String,
        xFraction: Float,
        yFraction: Float,
        mobilePoint: HomeShortcutPoint?,
        isLandscape: Boolean,
        isPagedMode: Boolean = false
    ) {
        if (draggedShortcutId == targetShortcutId) return
        editActiveHomeScreen { screen, _ ->
            val shortcuts = screen.homeShortcuts
            val dragged = shortcuts.firstOrNull { it.id == draggedShortcutId } ?: return@editActiveHomeScreen screen
            val target = shortcuts.firstOrNull { it.id == targetShortcutId } ?: return@editActiveHomeScreen screen

            val mergedKeys = listOf(target.stableAppKey, dragged.stableAppKey).distinct()
            val normPoint = mobilePoint?.normalized()
            val unpaged = normPoint?.copy(pageIndex = 0)
            val newFolder = HomeAppFolder(
                id = "home_folder_${System.currentTimeMillis()}",
                name = defaultName,
                appKeys = mergedKeys,
                accentHex = 0xFF56CCF2L,
                xFraction = xFraction.coerceIn(0f, 1f),
                yFraction = yFraction.coerceIn(0f, 1f),
                mobilePortrait = if (!isLandscape) unpaged else null,
                mobileLandscape = if (isLandscape) unpaged else null,
                pagedPortrait = if (isPagedMode && !isLandscape) normPoint else null,
                pagedLandscape = if (isPagedMode && isLandscape) normPoint else null
            )

            screen.copy(
                homeShortcuts = shortcuts.filterNot {
                    it.id == draggedShortcutId || it.id == targetShortcutId
                },
                homeFolders = screen.homeFolders + newFolder
            )
        }
    }

    suspend fun moveShortcutIntoHomeFolder(
        draggedShortcutId: String,
        targetFolderId: String
    ) {
        editActiveHomeScreen { screen, _ ->
            val shortcuts = screen.homeShortcuts
            val dragged = shortcuts.firstOrNull { it.id == draggedShortcutId } ?: return@editActiveHomeScreen screen
            val folders = screen.homeFolders
            if (folders.none { it.id == targetFolderId }) return@editActiveHomeScreen screen

            val updatedFolders = folders.map { folder ->
                if (folder.id == targetFolderId) {
                    folder.copy(appKeys = (folder.appKeys + dragged.stableAppKey).distinct())
                } else folder
            }
            screen.copy(
                homeShortcuts = shortcuts.filterNot { it.id == draggedShortcutId },
                homeFolders = updatedFolders
            )
        }
    }

    private fun decodeHomeFolders(raw: String?): List<HomeAppFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<HomeAppFolder>>(raw) }
            .getOrDefault(emptyList())
    }

    private fun decodeWeatherWidgets(raw: String?): List<WeatherWidgetConfig> {
        if (raw.isNullOrBlank()) return WeatherWidgetDefaults.defaultWidgets()
        val sanitized = stripRemovedWeatherWidgetKindsFromJson(raw)
        val parsed = runCatching { json.decodeFromString<List<WeatherWidgetConfig>>(sanitized) }.getOrNull()
        return WeatherWidgetDefaults.normalizeAndMerge(parsed)
    }

    suspend fun saveDrawerWorkspace(workspace: DrawerWorkspaceConfig) {
        dataStore.edit { prefs ->
            prefs[Keys.DRAWER_WORKSPACE_JSON] = json.encodeToString(workspace)
        }
    }

    suspend fun clearDrawerWorkspace() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.DRAWER_WORKSPACE_JSON)
        }
    }

    suspend fun recordAppLaunch(appKey: String, nowMillis: Long) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.APP_USAGE_STATS_JSON]?.let {
                runCatching { json.decodeFromString<Map<String, AppUsageStat>>(it) }.getOrNull()
            } ?: emptyMap()
            val prev = current[appKey] ?: AppUsageStat()
            val updated = current.toMutableMap().apply {
                put(
                    appKey,
                    AppUsageStat(
                        launchCount = prev.launchCount + 1,
                        lastLaunchedMillis = nowMillis
                    )
                )
            }
            prefs[Keys.APP_USAGE_STATS_JSON] = json.encodeToString(updated)
        }
    }

    suspend fun saveGmailSyncPreferences(gmailPrefs: GmailSyncPreferences) {
        dataStore.edit { prefs ->
            prefs[Keys.GMAIL_SYNC_PREFS_JSON] = json.encodeToString(gmailPrefs)
        }
    }

    suspend fun saveCachedGmailRemoteMessages(messages: List<GmailMessageItem>) {
        dataStore.edit { prefs ->
            prefs[Keys.GMAIL_REMOTE_CACHE_JSON] = json.encodeToString(messages)
        }
    }

    suspend fun saveCachedGmailNotifMessages(messages: List<GmailMessageItem>) {
        dataStore.edit { prefs ->
            prefs[Keys.GMAIL_NOTIF_CACHE_JSON] = json.encodeToString(messages)
        }
    }
}
