package com.ambient.weatherlauncher.data.model

import com.ambient.weatherlauncher.ui.theme.isPortuguese
import kotlinx.serialization.Serializable
import java.util.Locale
import kotlin.math.abs

@Serializable
enum class DrawerViewMode(val labelEn: String, val labelPtBr: String) {
    SMART_CATALOG("All Apps", "Todos"),
    SPATIAL_CANVAS("Studio", "Estúdio"),
    SPLIT_STUDIO("Split", "Dividido");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
enum class DrawerCatalogLayout(val labelEn: String, val labelPtBr: String) {
    NIAGARA_LIST("List", "Lista"),
    GRID("Grid", "Grade");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
enum class AppSortOrder(val labelEn: String, val labelPtBr: String) {
    A_Z("A–Z", "A–Z"),
    MOST_USED("Most Launched", "Mais Usados"),
    RECENTLY_LAUNCHED("Recently Used", "Recentes"),
    RECENTLY_UPDATED("Recently Updated", "Atualizados"),
    APP_SIZE("Largest Size", "Maior Tamanho");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
enum class DrawerIconStyle(val labelEn: String, val labelPtBr: String) {
    GLASS_SQUIRCLE("Glass Squircle", "Vidro Squircle"),
    ORBITAL_CIRCLE("Orbital Circle", "Círculo Orbital"),
    FROSTED_PILL("Frosted Pill", "Pílula Fosca"),
    PURE_MINIMAL("Pure Minimal", "Puro Minimal"),
    TELEMETRY_CARD("Detail Card", "Cartão Detalhado"),
    NEON_WIRE("Neon HUD", "Neon HUD");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
enum class DrawerBuiltInWidgetType(
    val titleEn: String,
    val titlePtBr: String,
    val descriptionEn: String,
    val descriptionPtBr: String,
    val minWidthDp: Int,
    val maxWidthDp: Int,
    val minHeightDp: Int,
    val maxHeightDp: Int,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int
) {
    DEVICE_TELEMETRY(
        titleEn = "Device Telemetry & Battery",
        titlePtBr = "Telemetria & Bateria",
        descriptionEn = "Live CPU RAM, internal storage free/used, battery %/temp, network link & volume",
        descriptionPtBr = "RAM livre, armazenamento, bateria %/temp, rede e volume ao vivo",
        minWidthDp = 250,
        maxWidthDp = 760,
        minHeightDp = 150,
        maxHeightDp = 360,
        defaultWidthDp = 420,
        defaultHeightDp = 185
    ),
    RECENT_FREQUENT(
        titleEn = "Quick Launch & Frequent",
        titlePtBr = "Acesso Rápido & Frequentes",
        descriptionEn = "Adaptive bar of your most launched and recently opened apps",
        descriptionPtBr = "Barra adaptativa dos aplicativos mais usados e recentes",
        minWidthDp = 260,
        maxWidthDp = 780,
        minHeightDp = 150,
        maxHeightDp = 360,
        defaultWidthDp = 420,
        defaultHeightDp = 200
    );

    fun title(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) titlePtBr else titleEn

    fun description(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) descriptionPtBr else descriptionEn
}

@Serializable
data class AppUsageStat(
    val launchCount: Int = 0,
    val lastLaunchedMillis: Long = 0L
)

@Serializable
data class DrawerAppItem(
    val id: String,
    val packageName: String,
    val activityName: String,
    val xFraction: Float,
    val yFraction: Float,
    val customLabel: String? = null,
    val iconScale: Float = 1.0f,
    val styleOverride: DrawerIconStyle? = null
) {
    val stableAppKey: String get() = "$packageName/$activityName"
}

@Serializable
data class DrawerFolderItem(
    val id: String,
    val name: String,
    val xFraction: Float,
    val yFraction: Float,
    val appKeys: List<String> = emptyList(),
    val accentHex: Long = 0xFF56CCF2L
)

@Serializable
data class DrawerWeatherWidgetItem(
    val id: String,
    val config: WeatherWidgetConfig
)

@Serializable
data class DrawerCommandWidgetItem(
    val id: String,
    val type: DrawerBuiltInWidgetType,
    val xFraction: Float,
    val yFraction: Float,
    val widthDp: Int = type.defaultWidthDp,
    val heightDp: Int = type.defaultHeightDp,
    val frameStyle: WidgetFrameStyle = WidgetFrameStyle.GLASS_DARK,
    val contentTint: WidgetContentTint = WidgetContentTint.ORIGINAL,
    val backgroundOpacity: Float = 0.56f,
    val cornerRadiusDp: Int = 22,
    val contentScale: Float = 1.0f
)

@Serializable
data class DrawerPageConfig(
    val id: String,
    val name: String,
    val apps: List<DrawerAppItem> = emptyList(),
    val folders: List<DrawerFolderItem> = emptyList(),
    val weatherWidgets: List<DrawerWeatherWidgetItem> = emptyList(),
    val commandWidgets: List<DrawerCommandWidgetItem> = emptyList(),
    val androidWidgets: List<BoundWidgetConfig> = emptyList()
)

@Serializable
data class DrawerAppearanceConfig(
    val viewMode: DrawerViewMode = DrawerViewMode.SMART_CATALOG,
    val catalogLayout: DrawerCatalogLayout = DrawerCatalogLayout.NIAGARA_LIST,
    val iconStyle: DrawerIconStyle = DrawerIconStyle.PURE_MINIMAL,
    val globalIconScale: Float = 1.0f,
    val snapToGrid: Boolean = true,
    val showAlignmentGuides: Boolean = true,
    val showTelemetryBadges: Boolean = true,
    val showFavoritesDock: Boolean = true,
    val backdropDimOpacity: Float = 0.88f
)

@Serializable
data class DrawerWorkspaceConfig(
    val pages: List<DrawerPageConfig> = emptyList(),
    val activePageId: String = "studio_main",
    val pinnedFavorites: List<String> = emptyList(),
    val appearance: DrawerAppearanceConfig = DrawerAppearanceConfig(),
    val schemaVersion: Int = 1
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 3
    }
}

data class SnapGuideResult(
    val xFraction: Float,
    val yFraction: Float,
    val guideXFraction: Float? = null,
    val guideYFraction: Float? = null
)

object DrawerWorkspaceDefaults {

    private val PRIORITY_CANDIDATE_TOKENS = listOf(
        "chrome", "whatsapp", "youtube", "gmail", "spotify",
        "camera", "gallery", "photos", "settings", "vending", "maps", "calendar"
    )

    private val CENTER_BENTO_COLUMNS = floatArrayOf(0.325f, 0.434f, 0.543f, 0.651f)

    fun seedInitialWorkspace(apps: List<LaunchableApp>): DrawerWorkspaceConfig {
        val rankedApps = rankCuratedApps(apps)
        val studioApps = rankedApps.take(8).mapIndexed { index, app ->
            val col = index % 4
            val row = index / 4
            DrawerAppItem(
                id = "app_${index}_${app.packageName.hashCode()}",
                packageName = app.packageName,
                activityName = app.activityName,
                xFraction = CENTER_BENTO_COLUMNS[col],
                yFraction = (0.03f + row * 0.27f).coerceIn(0f, 1f)
            )
        }

        val mediaKeys = apps
            .filter { it.category == AppCategory.MEDIA || it.category == AppCategory.GAMES }
            .take(8)
            .map { it.stableKey }
        val productivityKeys = apps
            .filter { it.category == AppCategory.PRODUCTIVITY || it.category == AppCategory.COMMUNICATION }
            .take(8)
            .map { it.stableKey }
        val utilityKeys = apps
            .filter { it.category == AppCategory.SYSTEM || it.category == AppCategory.UTILITIES }
            .take(8)
            .map { it.stableKey }

        val folders = buildList {
            if (mediaKeys.isNotEmpty()) {
                add(
                    DrawerFolderItem(
                        id = "folder_media_hub",
                        name = "Media & Play",
                        xFraction = 0.345f,
                        yFraction = 0.60f,
                        appKeys = mediaKeys,
                        accentHex = 0xFFF472B6L
                    )
                )
            }
            if (productivityKeys.isNotEmpty()) {
                add(
                    DrawerFolderItem(
                        id = "folder_productivity",
                        name = "Workspace",
                        xFraction = 0.485f,
                        yFraction = 0.60f,
                        appKeys = productivityKeys,
                        accentHex = 0xFF56CCF2L
                    )
                )
            }
            if (utilityKeys.isNotEmpty()) {
                add(
                    DrawerFolderItem(
                        id = "folder_system_tools",
                        name = "System & Tools",
                        xFraction = 0.625f,
                        yFraction = 0.60f,
                        appKeys = utilityKeys,
                        accentHex = 0xFF4ADE80L
                    )
                )
            }
        }

        val telemetryWidget = DrawerCommandWidgetItem(
            id = "cmd_device_telemetry",
            type = DrawerBuiltInWidgetType.DEVICE_TELEMETRY,
            xFraction = 0.008f,
            yFraction = 0.02f,
            widthDp = 395,
            heightDp = 225
        )
        val recentWidget = DrawerCommandWidgetItem(
            id = "cmd_recent_frequent",
            type = DrawerBuiltInWidgetType.RECENT_FREQUENT,
            xFraction = 0.008f,
            yFraction = 0.56f,
            widthDp = 395,
            heightDp = 240
        )
        val sunMoonWidget = DrawerWeatherWidgetItem(
            id = "w_weather_sun_moon",
            config = WeatherWidgetKind.SUN_MOON_UV.toDefaultConfig().copy(
                enabled = true,
                xFraction = 0.992f,
                yFraction = 0.02f,
                widthDp = 380,
                heightDp = 225
            )
        )
        val miniWeatherWidget = DrawerWeatherWidgetItem(
            id = "w_weather_wind",
            config = WeatherWidgetKind.WIND_COMPASS.toDefaultConfig().copy(
                enabled = true,
                xFraction = 0.992f,
                yFraction = 0.56f,
                widthDp = 380,
                heightDp = 240
            )
        )

        val studioPage = DrawerPageConfig(
            id = "studio_main",
            name = "Studio",
            apps = studioApps,
            folders = folders,
            weatherWidgets = listOf(sunMoonWidget, miniWeatherWidget),
            commandWidgets = listOf(telemetryWidget, recentWidget)
        )

        val weatherLabPage = DrawerPageConfig(
            id = "weather_lab",
            name = "Atmosphere",
            weatherWidgets = listOf(
                DrawerWeatherWidgetItem(
                    id = "lab_rain",
                    config = WeatherWidgetKind.RAIN_PER_MINUTE.toDefaultConfig().copy(
                        enabled = true,
                        xFraction = 0.01f,
                        yFraction = 0.03f,
                        widthDp = 445,
                        heightDp = 240
                    )
                ),
                DrawerWeatherWidgetItem(
                    id = "lab_aqi",
                    config = WeatherWidgetKind.AIR_QUALITY_POLLEN.toDefaultConfig().copy(
                        enabled = true,
                        xFraction = 0.50f,
                        yFraction = 0.03f,
                        widthDp = 445,
                        heightDp = 240
                    )
                ),
                DrawerWeatherWidgetItem(
                    id = "lab_hourly",
                    config = WeatherWidgetKind.HOURLY_FORECAST.toDefaultConfig().copy(
                        enabled = true,
                        xFraction = 0.99f,
                        yFraction = 0.03f,
                        widthDp = 445,
                        heightDp = 240
                    )
                ),
                DrawerWeatherWidgetItem(
                    id = "lab_sun",
                    config = WeatherWidgetKind.SUN_MOON_UV.toDefaultConfig().copy(
                        enabled = true,
                        xFraction = 0.01f,
                        yFraction = 0.58f,
                        widthDp = 445,
                        heightDp = 240
                    )
                ),
                DrawerWeatherWidgetItem(
                    id = "lab_wind",
                    config = WeatherWidgetKind.WIND_COMPASS.toDefaultConfig().copy(
                        enabled = true,
                        xFraction = 0.50f,
                        yFraction = 0.58f,
                        widthDp = 445,
                        heightDp = 240
                    )
                ),
                DrawerWeatherWidgetItem(
                    id = "lab_7day",
                    config = WeatherWidgetKind.DAILY_FORECAST.toDefaultConfig().copy(
                        enabled = true,
                        xFraction = 0.99f,
                        yFraction = 0.58f,
                        widthDp = 445,
                        heightDp = 250
                    )
                )
            )
        )

        val favorites = rankedApps.take(6).map { it.stableKey }

        return DrawerWorkspaceConfig(
            pages = listOf(studioPage, weatherLabPage),
            activePageId = studioPage.id,
            pinnedFavorites = favorites,
            appearance = DrawerAppearanceConfig(),
            schemaVersion = DrawerWorkspaceConfig.CURRENT_SCHEMA_VERSION
        )
    }

    /**
     * Automatically organizes all items on [page] into a clean, non-overlapping architectural Bento layout.
     */
    fun tidyPageLayout(page: DrawerPageConfig): DrawerPageConfig =
        tidyPageLayout(page, emptyMap())

    fun tidyPageLayout(
        page: DrawerPageConfig,
        usageStats: Map<String, AppUsageStat>
    ): DrawerPageConfig {
        val hasLeftWidgets = page.commandWidgets.isNotEmpty()
        val hasRightWidgets = page.weatherWidgets.isNotEmpty() || page.androidWidgets.isNotEmpty()

        val tidiedCommands = page.commandWidgets.mapIndexed { idx, cmd ->
            cmd.copy(
                xFraction = 0.008f,
                yFraction = (0.02f + idx * 0.52f).coerceIn(0.02f, 0.92f)
            )
        }

        val tidiedWeather = if (!hasLeftWidgets && page.apps.isEmpty() && page.folders.isEmpty()) {
            // Pure widget dashboard page (3x2 grid)
            val cols = floatArrayOf(0.01f, 0.50f, 0.99f)
            page.weatherWidgets.mapIndexed { idx, w ->
                val c = idx % 3
                val r = idx / 3
                w.copy(
                    config = w.config.copy(
                        xFraction = cols[c],
                        yFraction = (0.03f + r * 0.54f).coerceIn(0.02f, 0.94f)
                    )
                )
            }
        } else {
            page.weatherWidgets.mapIndexed { idx, w ->
                val colX = if (idx < 2) 0.992f else 0.008f
                val rowY = (0.02f + (idx % 2) * 0.52f).coerceIn(0.02f, 0.92f)
                w.copy(
                    config = w.config.copy(
                        xFraction = colX,
                        yFraction = rowY
                    )
                )
            }
        }

        val tidiedAndroid = page.androidWidgets.mapIndexed { idx, aw ->
            aw.copy(
                xFraction = 0.992f,
                yFraction = (0.04f + idx * 0.48f).coerceIn(0.02f, 0.92f)
            )
        }

        val appColumns = when {
            hasLeftWidgets && hasRightWidgets -> CENTER_BENTO_COLUMNS
            hasLeftWidgets -> floatArrayOf(0.34f, 0.46f, 0.58f, 0.70f, 0.82f, 0.94f)
            hasRightWidgets -> floatArrayOf(0.03f, 0.15f, 0.27f, 0.39f, 0.51f, 0.63f)
            else -> floatArrayOf(0.04f, 0.18f, 0.32f, 0.46f, 0.60f, 0.74f, 0.88f)
        }

        val orderedApps = page.apps
            .distinctBy { it.stableAppKey }
            .sortedWith(
                compareByDescending<DrawerAppItem> { usageStats[it.stableAppKey]?.launchCount ?: 0 }
                    .thenBy { (it.yFraction * 6f).toInt() }
                    .thenBy { it.xFraction }
            )

        val orderedFolders = page.folders
            .distinctBy { it.id }
            .sortedWith(
                compareByDescending<DrawerFolderItem> { it.appKeys.size }
                    .thenBy { it.name.lowercase(Locale.ROOT) }
            )

        val appRowsUsed = if (orderedApps.isEmpty()) 0 else ((orderedApps.size - 1) / appColumns.size) + 1
        val folderRows = if (orderedFolders.isEmpty()) 0 else ((orderedFolders.size - 1) / 4) + 1
        val appRowStep = if (folderRows >= 3) 0.17f else 0.25f

        val tidiedApps = orderedApps.mapIndexed { idx, app ->
            val col = idx % appColumns.size
            val row = idx / appColumns.size
            app.copy(
                xFraction = appColumns[col],
                yFraction = (0.02f + row * appRowStep).coerceIn(0.02f, 0.88f)
            )
        }

        val folderBaseY = if (folderRows <= 1) {
            (0.05f + appRowsUsed * 0.26f).coerceIn(0.05f, 0.86f)
        } else {
            (0.04f + appRowsUsed * (appRowStep + 0.02f))
                .coerceAtMost((0.97f - (folderRows - 1) * 0.24f).coerceAtLeast(0.04f))
                .coerceIn(0.04f, 0.86f)
        }
        val folderRowStep = if (folderRows <= 1) {
            0.26f
        } else {
            ((0.97f - folderBaseY) / (folderRows - 1)).coerceIn(0.22f, 0.27f)
        }
        val folderStartX = if (hasLeftWidgets) 0.345f else 0.04f
        val folderStepX = 0.14f

        val tidiedFolders = orderedFolders.mapIndexed { idx, folder ->
            val col = idx % 4
            val row = idx / 4
            folder.copy(
                xFraction = (folderStartX + col * folderStepX).coerceIn(0.02f, 0.92f),
                yFraction = (folderBaseY + row * folderRowStep).coerceIn(0.04f, 0.97f)
            )
        }

        return page.copy(
            apps = tidiedApps,
            folders = tidiedFolders,
            weatherWidgets = tidiedWeather,
            commandWidgets = tidiedCommands,
            androidWidgets = tidiedAndroid
        )
    }

    private fun rankCuratedApps(apps: List<LaunchableApp>): List<LaunchableApp> {
        return apps.sortedByDescending { app ->
            val lower = app.packageName.lowercase()
            val priorityIndex = PRIORITY_CANDIDATE_TOKENS.indexOfFirst { lower.contains(it) }
            if (priorityIndex >= 0) 100 - priorityIndex else 0
        }
    }

    fun normalizeWorkspace(
        config: DrawerWorkspaceConfig?,
        installedApps: List<LaunchableApp>
    ): DrawerWorkspaceConfig {
        if (config == null || config.pages.isEmpty() || config.schemaVersion < 2) {
            val fresh = seedInitialWorkspace(installedApps)
            return if (config != null) {
                val normalizedAppearance = config.appearance.copy(
                    globalIconScale = config.appearance.globalIconScale.coerceIn(0.75f, 1.35f),
                    backdropDimOpacity = config.appearance.backdropDimOpacity.coerceIn(0.35f, 0.96f)
                )
                fresh.copy(appearance = normalizedAppearance)
            } else {
                fresh
            }
        }
        val activeExists = config.pages.any { it.id == config.activePageId }
        val resolvedActive = if (activeExists) config.activePageId else config.pages.first().id
        val migratedAppearance = if (config.schemaVersion < DrawerWorkspaceConfig.CURRENT_SCHEMA_VERSION) {
            config.appearance.copy(
                viewMode = DrawerViewMode.SMART_CATALOG,
                iconStyle = DrawerIconStyle.PURE_MINIMAL,
                globalIconScale = config.appearance.globalIconScale.coerceIn(0.75f, 1.35f),
                backdropDimOpacity = config.appearance.backdropDimOpacity.coerceIn(0.55f, 0.96f)
            )
        } else {
            config.appearance.copy(
                globalIconScale = config.appearance.globalIconScale.coerceIn(0.75f, 1.35f),
                backdropDimOpacity = config.appearance.backdropDimOpacity.coerceIn(0.35f, 0.96f)
            )
        }
        return config.copy(
            activePageId = resolvedActive,
            appearance = migratedAppearance,
            schemaVersion = DrawerWorkspaceConfig.CURRENT_SCHEMA_VERSION
        )
    }

    /**
     * Applies a shared [WidgetThemeStyleSpec] across all Studio Canvas widgets while preserving positions & sizes.
     */
    fun applyGlobalWidgetStyle(
        workspace: DrawerWorkspaceConfig,
        spec: WidgetThemeStyleSpec
    ): DrawerWorkspaceConfig {
        val safe = spec.normalized()
        return workspace.copy(
            pages = workspace.pages.map { page ->
                val updatedWeatherConfigs = WidgetGlobalStyleMapper.applyStyleToWeatherWidgets(
                    page.weatherWidgets.map { it.config },
                    safe
                )
                page.copy(
                    weatherWidgets = page.weatherWidgets.zip(updatedWeatherConfigs) { item, cfg ->
                        item.copy(config = cfg)
                    },
                    commandWidgets = page.commandWidgets.map { cmd ->
                        cmd.copy(
                            frameStyle = safe.frameStyle,
                            contentTint = safe.contentTint,
                            backgroundOpacity = safe.backgroundOpacity,
                            cornerRadiusDp = safe.cornerRadiusDp,
                            contentScale = safe.contentScale
                        )
                    },
                    androidWidgets = WidgetGlobalStyleMapper.applyStyleToBoundWidgets(
                        page.androidWidgets,
                        safe
                    )
                )
            }
        )
    }

    /**
     * Applies a full [EcosystemTheme] across drawer appearance, app tiles, and all Studio widgets.
     */
    fun applyEcosystemTheme(
        workspace: DrawerWorkspaceConfig,
        theme: EcosystemTheme
    ): DrawerWorkspaceConfig {
        val preset = theme.dataPreset
        val styled = applyGlobalWidgetStyle(workspace, preset.widgetSpec)
        return styled.copy(
            appearance = styled.appearance.copy(
                iconStyle = preset.drawerIconStyle,
                backdropDimOpacity = preset.drawerBackdropDimOpacity
            ),
            pages = styled.pages.map { page ->
                page.copy(
                    apps = page.apps.map { it.copy(styleOverride = null) },
                    weatherWidgets = page.weatherWidgets.map { item ->
                        item.copy(
                            config = item.config.copy(
                                miniVisualStyle = preset.miniVisualStyle,
                                statusBarConfig = item.config.statusBarConfig.copy(
                                    visualMode = preset.statusBarVisualMode
                                )
                            )
                        )
                    }
                )
            }
        )
    }

    /**
     * Resets styling across all Studio Canvas widgets back to their default frame, tint, opacity, corner radius & scale.
     */
    fun resetGlobalWidgetStyles(workspace: DrawerWorkspaceConfig): DrawerWorkspaceConfig {
        return workspace.copy(
            pages = workspace.pages.map { page ->
                val resetWeatherConfigs = WidgetGlobalStyleMapper.resetWeatherWidgetStyles(
                    page.weatherWidgets.map { it.config }
                )
                page.copy(
                    weatherWidgets = page.weatherWidgets.zip(resetWeatherConfigs) { item, cfg ->
                        item.copy(config = cfg)
                    },
                    commandWidgets = page.commandWidgets.map { cmd ->
                        cmd.copy(
                            frameStyle = WidgetFrameStyle.GLASS_DARK,
                            contentTint = WidgetContentTint.ORIGINAL,
                            backgroundOpacity = 0.56f,
                            cornerRadiusDp = 22,
                            contentScale = 1.0f
                        )
                    },
                    androidWidgets = WidgetGlobalStyleMapper.resetBoundWidgetStyles(
                        page.androidWidgets
                    )
                )
            }
        )
    }
}

fun snapWithAlignmentGuides(
    rawX: Float,
    rawY: Float,
    siblingPoints: List<Pair<Float, Float>>,
    enableGridSnap: Boolean,
    enableGuides: Boolean,
    guideTolerance: Float = 0.018f
): SnapGuideResult {
    var x = rawX.coerceIn(0f, 1f)
    var y = rawY.coerceIn(0f, 1f)
    var guideX: Float? = null
    var guideY: Float? = null

    if (enableGuides) {
        val closestX = siblingPoints.minByOrNull { abs(it.first - x) }
        if (closestX != null && abs(closestX.first - x) <= guideTolerance) {
            x = closestX.first
            guideX = closestX.first
        }
        val closestY = siblingPoints.minByOrNull { abs(it.second - y) }
        if (closestY != null && abs(closestY.second - y) <= guideTolerance) {
            y = closestY.second
            guideY = closestY.second
        }
    }

    if (enableGridSnap) {
        val gridStep = 0.025f // 40 logical alignment slots cleanly
        if (guideX == null) x = ((x / gridStep).toInt() * gridStep).coerceIn(0f, 1f)
        if (guideY == null) y = ((y / gridStep).toInt() * gridStep).coerceIn(0f, 1f)
    }

    return SnapGuideResult(
        xFraction = x.coerceIn(0f, 1f),
        yFraction = y.coerceIn(0f, 1f),
        guideXFraction = guideX,
        guideYFraction = guideY
    )
}

/**
 * Pure Kotlin arithmetic evaluator for quick math in the drawer command search bar.
 * Returns null unless the query contains an arithmetic operator and parses cleanly.
 */
fun evaluateQuickMathExpression(rawQuery: String): String? {
    val expr = rawQuery.trim().replace(" ", "")
    if (expr.length < 3 || !expr.any { it in charArrayOf('+', '-', '*', '/') }) {
        return null
    }
    if (!expr.all { it.isDigit() || it in charArrayOf('.', '+', '-', '*', '/', '(', ')') }) {
        return null
    }

    val value = runCatching {
        val parser = QuickMathParser(expr)
        val v = parser.parseExpression()
        if (parser.pos != expr.length || v.isNaN() || v.isInfinite()) null else v
    }.getOrNull() ?: return null

    return if (abs(value - value.toLong().toDouble()) < 1e-9) {
        value.toLong().toString()
    } else {
        "%.4f".format(Locale.US, value).trimEnd('0').trimEnd('.')
    }
}

private class QuickMathParser(private val expr: String) {
    var pos: Int = 0
        private set

    private fun peek(): Char? = expr.getOrNull(pos)

    fun parseExpression(): Double {
        var result = parseTerm()
        while (pos < expr.length) {
            when (peek()) {
                '+' -> {
                    pos++
                    result += parseTerm()
                }
                '-' -> {
                    pos++
                    result -= parseTerm()
                }
                else -> break
            }
        }
        return result
    }

    private fun parseTerm(): Double {
        var result = parseFactor()
        while (pos < expr.length) {
            when (peek()) {
                '*' -> {
                    pos++
                    result *= parseFactor()
                }
                '/' -> {
                    pos++
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw IllegalArgumentException("div0")
                    result /= divisor
                }
                else -> break
            }
        }
        return result
    }

    private fun parseFactor(): Double {
        if (peek() == '+') {
            pos++
            return parseFactor()
        }
        if (peek() == '-') {
            pos++
            return -parseFactor()
        }
        if (peek() == '(') {
            pos++
            val inner = parseExpression()
            if (peek() != ')') throw IllegalArgumentException("unclosed")
            pos++
            return inner
        }
        val start = pos
        while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.')) {
            pos++
        }
        if (pos == start) throw IllegalArgumentException("nan")
        return expr.substring(start, pos).toDouble()
    }
}
