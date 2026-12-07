package com.ambient.weatherlauncher.data.model

import com.ambient.weatherlauncher.ui.theme.isPortuguese
import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class HomeScreenIcon(val labelEn: String, val labelPtBr: String) {
    HOME("Home", "Casa"),
    OUTSIDE("Outside", "Rua / Externo"),
    WORK("Work", "Trabalho"),
    FOCUS("Focus", "Foco"),
    TRAVEL("Travel", "Viagem"),
    NIGHT("Night", "Noite"),
    FITNESS("Fitness", "Treino"),
    MEDIA("Media", "Mídia");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
enum class HomeScreenTemplate(
    val labelEn: String,
    val labelPtBr: String,
    val descriptionEn: String,
    val descriptionPtBr: String
) {
    HOME_FULL(
        labelEn = "Home Full",
        labelPtBr = "Casa Completo",
        descriptionEn = "Clock, hero weather & upcoming forecast strip",
        descriptionPtBr = "Relógio, clima principal e previsão das próximas horas"
    ),
    OUTSIDE(
        labelEn = "Outside / Commute",
        labelPtBr = "Rua / Externo",
        descriptionEn = "Live 60m rain radar, battery & signal telemetry for outdoors",
        descriptionPtBr = "Chuva minuto a minuto (60m), bateria e sinal para sair de casa"
    ),
    WORK(
        labelEn = "Work / Focus",
        labelPtBr = "Trabalho / Foco",
        descriptionEn = "Calendar agenda, Gmail inbox & compact weather header",
        descriptionPtBr = "Agenda do calendário, caixa do Gmail e clima compacto"
    ),
    MINIMAL(
        labelEn = "Minimal Clean",
        labelPtBr = "Minimalista",
        descriptionEn = "Clean clock & weather hero with space for shortcuts",
        descriptionPtBr = "Relógio e clima limpos com espaço livre para atalhos"
    ),
    BLANK(
        labelEn = "Blank Canvas",
        labelPtBr = "Tela em Branco",
        descriptionEn = "Empty screen ready for your own shortcuts and widgets",
        descriptionPtBr = "Tela vazia pronta para seus atalhos e widgets"
    ),
    DUPLICATE_CURRENT(
        labelEn = "Duplicate Current",
        labelPtBr = "Duplicar Atual",
        descriptionEn = "Copies widgets, shortcuts and folders from your active screen",
        descriptionPtBr = "Copia widgets, atalhos e pastas da tela ativa atual"
    );

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn

    fun description(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) descriptionPtBr else descriptionEn
}

@Serializable
data class HomeScreenPage(
    val id: String,
    val name: String,
    val icon: HomeScreenIcon = HomeScreenIcon.HOME,
    val weatherWidgets: List<WeatherWidgetConfig> = WeatherWidgetDefaults.defaultWidgets(),
    val boundWidgets: List<BoundWidgetConfig> = emptyList(),
    val homeShortcuts: List<HomeAppShortcut> = emptyList(),
    val homeFolders: List<HomeAppFolder> = emptyList()
)

@Serializable
data class HomeWorkspaceConfig(
    val activeScreenId: String = DEFAULT_HOME_SCREEN_ID,
    val screens: List<HomeScreenPage> = listOf(HomeWorkspaceDefaults.defaultHomeScreen())
) {
    val activeScreen: HomeScreenPage
        get() = screens.firstOrNull { it.id == activeScreenId } ?: screens.first()

    companion object {
        const val DEFAULT_HOME_SCREEN_ID = "screen_home"
    }
}

object HomeWorkspaceDefaults {

    fun defaultHomeScreen(locale: Locale = Locale.getDefault()): HomeScreenPage = HomeScreenPage(
        id = HomeWorkspaceConfig.DEFAULT_HOME_SCREEN_ID,
        name = if (isPortuguese(locale)) "Casa" else "Home",
        icon = HomeScreenIcon.HOME,
        weatherWidgets = WeatherWidgetDefaults.defaultWidgets()
    )

    fun migrateLegacy(
        weatherWidgets: List<WeatherWidgetConfig>,
        boundWidgets: List<BoundWidgetConfig>,
        homeShortcuts: List<HomeAppShortcut>,
        homeFolders: List<HomeAppFolder>,
        locale: Locale = Locale.getDefault()
    ): HomeWorkspaceConfig {
        val primaryScreen = HomeScreenPage(
            id = HomeWorkspaceConfig.DEFAULT_HOME_SCREEN_ID,
            name = if (isPortuguese(locale)) "Casa" else "Home",
            icon = HomeScreenIcon.HOME,
            weatherWidgets = WeatherWidgetDefaults.normalizeAndMerge(weatherWidgets),
            boundWidgets = boundWidgets,
            homeShortcuts = homeShortcuts,
            homeFolders = homeFolders
        )
        return HomeWorkspaceConfig(
            activeScreenId = primaryScreen.id,
            screens = listOf(primaryScreen)
        )
    }

    fun normalize(
        workspace: HomeWorkspaceConfig?,
        locale: Locale = Locale.getDefault()
    ): HomeWorkspaceConfig {
        if (workspace == null || workspace.screens.isEmpty()) {
            return HomeWorkspaceConfig(
                activeScreenId = HomeWorkspaceConfig.DEFAULT_HOME_SCREEN_ID,
                screens = listOf(defaultHomeScreen(locale))
            )
        }
        val seenIds = mutableSetOf<String>()
        val normalizedScreens = workspace.screens.mapIndexed { idx, screen ->
            val rawId = screen.id.ifBlank { "screen_${idx + 1}" }
            var uniqueId = rawId
            var suffix = 2
            while (!seenIds.add(uniqueId)) {
                uniqueId = "${rawId}_$suffix"
                suffix++
            }
            screen.copy(
                id = uniqueId,
                name = screen.name.trim().ifBlank { screen.icon.label(locale) },
                weatherWidgets = WeatherWidgetDefaults.normalizeAndMerge(screen.weatherWidgets)
            )
        }
        val activeId = normalizedScreens.firstOrNull { it.id == workspace.activeScreenId }?.id
            ?: normalizedScreens.first().id
        return HomeWorkspaceConfig(
            activeScreenId = activeId,
            screens = normalizedScreens
        )
    }

    fun createScreenFromTemplate(
        id: String,
        name: String,
        icon: HomeScreenIcon,
        template: HomeScreenTemplate,
        activeTheme: EcosystemTheme,
        sourceScreen: HomeScreenPage? = null,
        locale: Locale = Locale.getDefault()
    ): HomeScreenPage {
        val cleanName = name.trim().ifBlank { icon.label(locale) }
        val preset = activeTheme.dataPreset

        if (template == HomeScreenTemplate.DUPLICATE_CURRENT && sourceScreen != null) {
            // Do not clone boundWidgets because AppWidgetHost IDs are unique to a single host instance.
            return HomeScreenPage(
                id = id,
                name = cleanName,
                icon = icon,
                weatherWidgets = WeatherWidgetDefaults.normalizeAndMerge(sourceScreen.weatherWidgets),
                boundWidgets = emptyList(),
                homeShortcuts = sourceScreen.homeShortcuts.mapIndexed { idx, shortcut ->
                    shortcut.copy(id = "${id}_sc_${idx}_${System.currentTimeMillis()}")
                },
                homeFolders = sourceScreen.homeFolders.mapIndexed { idx, folder ->
                    folder.copy(id = "${id}_fld_${idx}_${System.currentTimeMillis()}")
                }
            )
        }

        val enabledKinds: Set<WeatherWidgetKind> = when (template) {
            HomeScreenTemplate.HOME_FULL -> setOf(
                WeatherWidgetKind.CLOCK_DATE,
                WeatherWidgetKind.CURRENT_WEATHER,
                WeatherWidgetKind.HOURLY_FORECAST
            )
            HomeScreenTemplate.OUTSIDE -> setOf(
                WeatherWidgetKind.CLOCK_DATE,
                WeatherWidgetKind.CURRENT_WEATHER,
                WeatherWidgetKind.RAIN_PER_MINUTE,
                WeatherWidgetKind.MINI_BATTERY,
                WeatherWidgetKind.MINI_NETWORK_SIGNAL
            )
            HomeScreenTemplate.WORK -> setOf(
                WeatherWidgetKind.CLOCK_DATE,
                WeatherWidgetKind.CURRENT_WEATHER,
                WeatherWidgetKind.CALENDAR,
                WeatherWidgetKind.GMAIL_INBOX
            )
            HomeScreenTemplate.MINIMAL -> setOf(
                WeatherWidgetKind.CLOCK_DATE,
                WeatherWidgetKind.CURRENT_WEATHER
            )
            HomeScreenTemplate.BLANK,
            HomeScreenTemplate.DUPLICATE_CURRENT -> emptySet()
        }

        val baseWidgets = WeatherWidgetDefaults.defaultWidgets().map { widget ->
            widget.copy(
                enabled = enabledKinds.contains(widget.kind),
                miniVisualStyle = preset.miniVisualStyle,
                statusBarConfig = widget.statusBarConfig.copy(visualMode = preset.statusBarVisualMode)
            )
        }
        val themedWidgets = WidgetGlobalStyleMapper.applyStyleToWeatherWidgets(baseWidgets, preset.widgetSpec)

        return HomeScreenPage(
            id = id,
            name = cleanName,
            icon = icon,
            weatherWidgets = WeatherWidgetDefaults.normalizeAndMerge(themedWidgets),
            boundWidgets = emptyList(),
            homeShortcuts = emptyList(),
            homeFolders = emptyList()
        )
    }

    fun applyEcosystemTheme(
        workspace: HomeWorkspaceConfig,
        theme: EcosystemTheme
    ): HomeWorkspaceConfig {
        val preset = theme.dataPreset
        return workspace.copy(
            screens = workspace.screens.map { screen ->
                val styledWeather = WidgetGlobalStyleMapper
                    .applyStyleToWeatherWidgets(screen.weatherWidgets, preset.widgetSpec)
                    .map { widget ->
                        widget.copy(
                            miniVisualStyle = preset.miniVisualStyle,
                            statusBarConfig = widget.statusBarConfig.copy(visualMode = preset.statusBarVisualMode)
                        )
                    }
                val styledBound = WidgetGlobalStyleMapper.applyStyleToBoundWidgets(
                    screen.boundWidgets,
                    preset.widgetSpec
                )
                screen.copy(
                    weatherWidgets = WeatherWidgetDefaults.normalizeAndMerge(styledWeather),
                    boundWidgets = styledBound
                )
            }
        )
    }

    fun applyGlobalWidgetStyle(
        workspace: HomeWorkspaceConfig,
        spec: WidgetThemeStyleSpec
    ): HomeWorkspaceConfig {
        return workspace.copy(
            screens = workspace.screens.map { screen ->
                screen.copy(
                    weatherWidgets = WeatherWidgetDefaults.normalizeAndMerge(
                        WidgetGlobalStyleMapper.applyStyleToWeatherWidgets(screen.weatherWidgets, spec)
                    ),
                    boundWidgets = WidgetGlobalStyleMapper.applyStyleToBoundWidgets(
                        screen.boundWidgets,
                        spec
                    )
                )
            }
        )
    }

    fun resetAllWidgetStyles(workspace: HomeWorkspaceConfig): HomeWorkspaceConfig {
        return workspace.copy(
            screens = workspace.screens.map { screen ->
                screen.copy(
                    weatherWidgets = WeatherWidgetDefaults.normalizeAndMerge(
                        WidgetGlobalStyleMapper.resetWeatherWidgetStyles(screen.weatherWidgets)
                    ),
                    boundWidgets = WidgetGlobalStyleMapper.resetBoundWidgetStyles(screen.boundWidgets)
                )
            }
        )
    }
}
