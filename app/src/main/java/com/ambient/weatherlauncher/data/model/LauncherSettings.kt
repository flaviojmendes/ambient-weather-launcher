package com.ambient.weatherlauncher.data.model

import com.ambient.weatherlauncher.ui.theme.isPortuguese
import kotlinx.serialization.Serializable
import java.util.Locale

enum class LocationMode {
    AUTO_GPS,
    MANUAL_CITY,
    MANUAL_COORDINATES
}

@Serializable
enum class HomeLayoutMode(val labelEn: String, val labelPtBr: String) {
    VERTICAL_SCROLL("Vertical Scroll", "Rolagem Vertical"),
    HORIZONTAL_PAGED("Horizontal Pages", "Páginas Horizontais");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
enum class AppExperienceMode(val labelEn: String, val labelPtBr: String) {
    AUTO("Auto (Wallpaper on Phone, Launcher on Tablet)", "Auto (Papel de Parede no Celular, Launcher no Tablet)"),
    LIVE_WALLPAPER_COMPANION("Live Wallpaper Studio", "Estúdio Papel de Parede"),
    LAUNCHER("Full Launcher", "Launcher Completo");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
enum class LiveWallpaperOverlayMode(val labelEn: String, val labelPtBr: String) {
    OFF("Off", "Desativado"),
    LOCK_SCREEN_ONLY("Lock Screen Only", "Só Bloqueio"),
    ALWAYS("Home & Lock", "Início e Bloqueio");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

fun resolveEffectiveWallpaperCompanionMode(
    mode: AppExperienceMode,
    smallestWidthDp: Int,
    isDefaultHomeLauncher: Boolean,
    launchedFromHomeIntent: Boolean,
    launchedFromWallpaperSettings: Boolean,
    isDesktopOrDexMode: Boolean = false
): Boolean {
    if (launchedFromWallpaperSettings) return true
    if (launchedFromHomeIntent || isDefaultHomeLauncher) return false
    if (isDesktopOrDexMode && mode != AppExperienceMode.LIVE_WALLPAPER_COMPANION) return false
    return when (mode) {
        AppExperienceMode.LIVE_WALLPAPER_COMPANION -> true
        AppExperienceMode.LAUNCHER -> false
        AppExperienceMode.AUTO -> smallestWidthDp < 600
    }
}

fun shouldShowLiveWallpaperOverlay(
    mode: LiveWallpaperOverlayMode,
    isKeyguardLocked: Boolean
): Boolean = when (mode) {
    LiveWallpaperOverlayMode.OFF -> false
    LiveWallpaperOverlayMode.LOCK_SCREEN_ONLY -> isKeyguardLocked
    LiveWallpaperOverlayMode.ALWAYS -> true
}

@Serializable
data class LauncherSettings(
    val customApiKey: String = "",
    val customOpenAiApiKey: String = "",
    val enableAiBackdrop: Boolean = true,
    val aiVisualStyle: AiVisualStyle = AiVisualStyle.CINEMATIC_PHOTO,
    val autoSyncLockScreenWallpaper: Boolean = true,
    val lockScreenShowWeatherOverlay: Boolean = true,
    val use24HourClock: Boolean = true,
    val autoNightDimming: Boolean = false,
    val showHomeDock: Boolean = true,
    val ecosystemTheme: EcosystemTheme = EcosystemTheme.IOS_LIQUID_GLASS,
    val allowAllNotificationApps: Boolean = false,
    val allowedNotificationPackages: Set<String> = DEFAULT_PRIORITY_NOTIFICATION_PACKAGES,
    val locationMode: LocationMode = LocationMode.AUTO_GPS,
    val manualCity: String = "",
    val manualLat: Double? = null,
    val manualLon: Double? = null,
    val lastKnownLat: Double? = null,
    val lastKnownLon: Double? = null,
    val dockConfig: HomeDockConfig = HomeDockConfig(),
    val homeLayoutMode: HomeLayoutMode = HomeLayoutMode.VERTICAL_SCROLL,
    val appExperienceMode: AppExperienceMode = AppExperienceMode.AUTO,
    val liveWallpaperParallaxEnabled: Boolean = true,
    val liveWallpaperOverlayMode: LiveWallpaperOverlayMode = LiveWallpaperOverlayMode.LOCK_SCREEN_ONLY,
    val liveWallpaperIconContrastScrim: Float = 0.16f,
    val liveWallpaperAnimationIntensity: Float = 1.0f
) {
    companion object {
        val PRIORITY_APP_SPECS: List<PriorityAppSpec> = listOf(
            PriorityAppSpec("com.whatsapp", "WhatsApp"),
            PriorityAppSpec("com.whatsapp.w4b", "WhatsApp Business"),
            PriorityAppSpec("com.google.android.gm", "Gmail"),
            PriorityAppSpec("org.telegram.messenger", "Telegram"),
            PriorityAppSpec("com.microsoft.office.outlook", "Outlook"),
            PriorityAppSpec("com.Slack", "Slack")
        )

        val DEFAULT_PRIORITY_NOTIFICATION_PACKAGES: Set<String> = setOf(
            "com.whatsapp",
            "com.whatsapp.w4b",
            "com.google.android.gm",
            "org.telegram.messenger",
            "org.telegram.messenger.web",
            "com.microsoft.office.outlook",
            "com.Slack"
        )
    }
}

data class PriorityAppSpec(
    val packageName: String,
    val displayName: String
)

@Serializable
data class HomeDockConfig(
    val iconSizeDp: Int = DEFAULT_ICON_SIZE_DP,
    val showRecentApps: Boolean = true,
    val recentAppsCount: Int = DEFAULT_RECENT_APPS_COUNT,
    val showRecentDownloads: Boolean = true,
    val recentDownloadsCount: Int = DEFAULT_RECENT_DOWNLOADS_COUNT
) {
    fun normalized(): HomeDockConfig = copy(
        iconSizeDp = iconSizeDp.coerceIn(MIN_ICON_SIZE_DP, MAX_ICON_SIZE_DP),
        recentAppsCount = recentAppsCount.coerceIn(MIN_RECENT_APPS, MAX_RECENT_APPS),
        recentDownloadsCount = recentDownloadsCount.coerceIn(MIN_RECENT_DOWNLOADS, MAX_RECENT_DOWNLOADS)
    )

    companion object {
        const val DEFAULT_ICON_SIZE_DP = 44
        const val MIN_ICON_SIZE_DP = 32
        const val MAX_ICON_SIZE_DP = 64
        const val DEFAULT_RECENT_APPS_COUNT = 3
        const val MIN_RECENT_APPS = 1
        const val MAX_RECENT_APPS = 8
        const val DEFAULT_RECENT_DOWNLOADS_COUNT = 5
        const val MIN_RECENT_DOWNLOADS = 2
        const val MAX_RECENT_DOWNLOADS = 12
    }
}

@Serializable
enum class WidgetFrameStyle(val labelPtBr: String, val labelEn: String) {
    GLASS_DARK("Vidro Escuro", "Dark Glass"),
    GLASS_LIGHT("Vidro Claro", "Light Glass"),
    BORDERLESS("Sem Moldura", "Borderless"),
    NEON_HUD("Neon HUD", "Neon HUD"),
    MIDNIGHT_SOLID("Meia-Noite", "Midnight");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
enum class WidgetContentTint(val labelPtBr: String, val labelEn: String) {
    ORIGINAL("Original", "Original"),
    AMBIENT_WHITE("Branco Ambiente", "Ambient White"),
    WARM_AMBER("Âmbar Dourado", "Warm Amber"),
    CYAN_HUD("Ciano HUD", "Cyan HUD"),
    MONOCHROME("Monocromático P&B", "Monochrome B&W");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
enum class MiniWidgetVisualStyle(val labelPtBr: String, val labelEn: String) {
    RING_GAUGE("Anel Radial", "Ring Gauge"),
    METRIC_PILL("Métrica Limpa", "Clean Metric"),
    BAR_METER("Barra & Nível", "Bar Meter"),
    TECH_HUD("HUD Técnico", "Tech HUD");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
enum class StatusBarVisualMode(val labelPtBr: String, val labelEn: String) {
    MODULAR_PILLS("Pílulas Modulares", "Modular Pills"),
    DYNAMIC_CAPSULE("Cápsula Dinâmica", "Dynamic Island"),
    SPLIT_DOCK("Barra Dividida", "Split Telemetry"),
    CYBER_STRIP("HUD Técnico", "Cyber Telemetry");

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

@Serializable
data class StatusBarConfig(
    val visualMode: StatusBarVisualMode = StatusBarVisualMode.MODULAR_PILLS,
    val showClock: Boolean = true,
    val showSeconds: Boolean = false,
    val showDate: Boolean = true,
    val showWeatherPill: Boolean = true,
    val showNotifications: Boolean = true,
    val showNotificationTicker: Boolean = true,
    val showAlarm: Boolean = true,
    val showAudioRinger: Boolean = true,
    val showNetwork: Boolean = true,
    val showVpnSaver: Boolean = true,
    val showBattery: Boolean = true
)

@Serializable
data class MobileWidgetLayout(
    val xFraction: Float = 0f,
    val yDp: Float = 0f,
    val widthDp: Int = 340,
    val heightDp: Int = 180,
    val pageIndex: Int = 0
) {
    fun normalized(): MobileWidgetLayout = copy(
        xFraction = xFraction.coerceIn(0f, 1f),
        yDp = yDp.coerceAtLeast(0f),
        widthDp = widthDp.coerceIn(BoundWidgetConfig.MIN_MOBILE_WIDTH_DP, BoundWidgetConfig.MAX_MOBILE_WIDTH_DP),
        heightDp = heightDp.coerceIn(BoundWidgetConfig.MIN_MOBILE_HEIGHT_DP, BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP),
        pageIndex = pageIndex.coerceAtLeast(0)
    )
}

@Serializable
data class HomeShortcutPoint(
    val xFraction: Float = 0f,
    val yDp: Float = 0f,
    val pageIndex: Int = 0
) {
    fun normalized(): HomeShortcutPoint = copy(
        xFraction = xFraction.coerceIn(0f, 1f),
        yDp = yDp.coerceAtLeast(0f),
        pageIndex = pageIndex.coerceAtLeast(0)
    )
}

@Serializable
data class HomeAppShortcut(
    val id: String,
    val packageName: String,
    val activityName: String,
    val xFraction: Float = 0.08f,
    val yFraction: Float = 0.86f,
    val mobilePortrait: HomeShortcutPoint? = null,
    val mobileLandscape: HomeShortcutPoint? = null,
    val pagedPortrait: HomeShortcutPoint? = null,
    val pagedLandscape: HomeShortcutPoint? = null
) {
    val stableAppKey: String
        get() = "$packageName/$activityName"
}

@Serializable
data class HomeAppFolder(
    val id: String,
    val name: String,
    val appKeys: List<String> = emptyList(),
    val accentHex: Long = 0xFF56CCF2L,
    val xFraction: Float = 0.08f,
    val yFraction: Float = 0.86f,
    val mobilePortrait: HomeShortcutPoint? = null,
    val mobileLandscape: HomeShortcutPoint? = null,
    val pagedPortrait: HomeShortcutPoint? = null,
    val pagedLandscape: HomeShortcutPoint? = null
)

@Serializable
data class BoundWidgetConfig(
    val appWidgetId: Int,
    val widthDp: Int = DEFAULT_WIDTH_DP,
    val heightDp: Int = DEFAULT_HEIGHT_DP,
    val xFraction: Float = 0.62f,
    val yFraction: Float = 0.48f,
    val label: String = "",
    val frameStyle: WidgetFrameStyle = WidgetFrameStyle.GLASS_DARK,
    val contentTint: WidgetContentTint = WidgetContentTint.ORIGINAL,
    val stripInternalBackground: Boolean = false,
    val backgroundOpacity: Float = 0.55f,
    val cornerRadiusDp: Int = 22,
    val contentScale: Float = 1.0f,
    val mobileHeightDp: Int? = null,
    val mobilePortrait: MobileWidgetLayout? = null,
    val mobileLandscape: MobileWidgetLayout? = null,
    val pagedPortrait: MobileWidgetLayout? = null,
    val pagedLandscape: MobileWidgetLayout? = null
) {
    companion object {
        const val MIN_WIDTH_DP = 76
        const val MAX_WIDTH_DP = 960
        const val DEFAULT_WIDTH_DP = 320
        const val MIN_HEIGHT_DP = 52
        const val MAX_HEIGHT_DP = 720
        const val DEFAULT_HEIGHT_DP = 220
        const val HEIGHT_STEP_DP = 20
        const val MIN_MOBILE_WIDTH_DP = 76
        const val MAX_MOBILE_WIDTH_DP = 1200
        const val MIN_MOBILE_HEIGHT_DP = 52
        const val MAX_MOBILE_HEIGHT_DP = 760
    }
}

@Serializable
enum class WeatherWidgetKind(
    val titleEn: String,
    val titlePtBr: String,
    val descriptionEn: String,
    val descriptionPtBr: String,
    val defaultEnabled: Boolean,
    val minWidthDp: Int,
    val maxWidthDp: Int,
    val minHeightDp: Int,
    val maxHeightDp: Int,
    val defaultWidthDp: Int,
    val defaultHeightDp: Int,
    val defaultXFraction: Float,
    val defaultYFraction: Float,
    val defaultFrameStyle: WidgetFrameStyle,
    val defaultOpacity: Float
) {
    CLOCK_DATE(
        titleEn = "Clock & Date",
        titlePtBr = "Relógio & Data",
        descriptionEn = "Digital clock and calendar date",
        descriptionPtBr = "Relógio digital e data completa",
        defaultEnabled = true,
        minWidthDp = 120,
        maxWidthDp = 960,
        minHeightDp = 58,
        maxHeightDp = 480,
        defaultWidthDp = 475,
        defaultHeightDp = 175,
        defaultXFraction = 0.01f,
        defaultYFraction = 0.00f,
        defaultFrameStyle = WidgetFrameStyle.BORDERLESS,
        defaultOpacity = 0f
    ),
    CURRENT_WEATHER(
        titleEn = "Current Weather Hero",
        titlePtBr = "Clima Atual (Principal)",
        descriptionEn = "Condition icon, temperature, feels like, high/low and summary",
        descriptionPtBr = "Ícone de condição, temperatura, sensação térmica, máx/mín",
        defaultEnabled = true,
        minWidthDp = 140,
        maxWidthDp = 960,
        minHeightDp = 78,
        maxHeightDp = 520,
        defaultWidthDp = 475,
        defaultHeightDp = 210,
        defaultXFraction = 0.01f,
        defaultYFraction = 0.30f,
        defaultFrameStyle = WidgetFrameStyle.BORDERLESS,
        defaultOpacity = 0f
    ),
    HOURLY_FORECAST(
        titleEn = "Upcoming Hours Strip",
        titlePtBr = "Próximas Horas",
        descriptionEn = "3-hourly forecast cards with temperature trend and precip chance",
        descriptionPtBr = "Previsão horária de 3h em 3h com tendência e chance de chuva",
        defaultEnabled = true,
        minWidthDp = 145,
        maxWidthDp = 960,
        minHeightDp = 90,
        maxHeightDp = 520,
        defaultWidthDp = 490,
        defaultHeightDp = 220,
        defaultXFraction = 0.01f,
        defaultYFraction = 0.99f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.34f
    ),
    RAIN_PER_MINUTE(
        titleEn = "Rain Per Minute (60m)",
        titlePtBr = "Chuva por Minuto (60m)",
        descriptionEn = "Live 60-minute rain rate curve (mm/min & mm/h), showers and totals",
        descriptionPtBr = "Curva minuto a minuto (mm/min e mm/h), pancadas e acumulados",
        defaultEnabled = false,
        minWidthDp = 155,
        maxWidthDp = 960,
        minHeightDp = 100,
        maxHeightDp = 560,
        defaultWidthDp = 470,
        defaultHeightDp = 235,
        defaultXFraction = 0.99f,
        defaultYFraction = 0.00f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.48f
    ),
    SNOW_FROST(
        titleEn = "Snow, Depth & Freezing",
        titlePtBr = "Neve, Camada & Congelamento",
        descriptionEn = "Snowfall cm/h, ground snow depth, freezing altitude and frost risk",
        descriptionPtBr = "Taxa de neve cm/h, camada no solo, altitude de congelamento e geada",
        defaultEnabled = false,
        minWidthDp = 150,
        maxWidthDp = 960,
        minHeightDp = 90,
        maxHeightDp = 520,
        defaultWidthDp = 470,
        defaultHeightDp = 190,
        defaultXFraction = 0.99f,
        defaultYFraction = 0.37f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.48f
    ),
    WIND_COMPASS(
        titleEn = "Wind, Gusts & Compass",
        titlePtBr = "Vento, Rajadas & Bússola",
        descriptionEn = "Live compass dial, wind speed, gusts, Beaufort scale and peak wind",
        descriptionPtBr = "Bússola ao vivo, velocidade, rajadas, escala Beaufort e pico diário",
        defaultEnabled = false,
        minWidthDp = 150,
        maxWidthDp = 960,
        minHeightDp = 96,
        maxHeightDp = 540,
        defaultWidthDp = 470,
        defaultHeightDp = 195,
        defaultXFraction = 0.99f,
        defaultYFraction = 0.68f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.48f
    ),
    AIR_QUALITY_POLLEN(
        titleEn = "Air Quality & Pollen",
        titlePtBr = "Qualidade do Ar & Pólen",
        descriptionEn = "AQI index, PM2.5, PM10, O3, NO2, SO2, CO, dust and pollen grains",
        descriptionPtBr = "Índice IQA, PM2.5, PM10, O3, NO2, SO2, CO, poeira e pólen",
        defaultEnabled = false,
        minWidthDp = 160,
        maxWidthDp = 960,
        minHeightDp = 100,
        maxHeightDp = 600,
        defaultWidthDp = 470,
        defaultHeightDp = 195,
        defaultXFraction = 0.99f,
        defaultYFraction = 0.99f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.48f
    ),
    ATMOSPHERE_PRESSURE(
        titleEn = "Humidity, Dew Point & Pressure",
        titlePtBr = "Umidade, Ponto de Orvalho & Pressão",
        descriptionEn = "Dew point, sea/surface pressure hPa, visibility and cloud layers",
        descriptionPtBr = "Ponto de orvalho, pressão hPa, visibilidade e camadas de nuvens",
        defaultEnabled = false,
        minWidthDp = 160,
        maxWidthDp = 960,
        minHeightDp = 100,
        maxHeightDp = 560,
        defaultWidthDp = 465,
        defaultHeightDp = 235,
        defaultXFraction = 0.50f,
        defaultYFraction = 0.55f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.48f
    ),
    SUN_MOON_UV(
        titleEn = "Sun, Moon Phase & UV",
        titlePtBr = "Sol, Fase da Lua & Índice UV",
        descriptionEn = "Solar arc, daylight/sunshine duration, UV max, W/m² and lunar phase",
        descriptionPtBr = "Arco solar, duração do dia, UV máx, radiação solar e fase da lua",
        defaultEnabled = false,
        minWidthDp = 160,
        maxWidthDp = 960,
        minHeightDp = 105,
        maxHeightDp = 560,
        defaultWidthDp = 465,
        defaultHeightDp = 255,
        defaultXFraction = 0.50f,
        defaultYFraction = 0.99f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.48f
    ),
    DAILY_FORECAST(
        titleEn = "7-Day Extended Forecast",
        titlePtBr = "Previsão Estendida 7 Dias",
        descriptionEn = "Multi-day temperature range bars, rain/snow sums and precip %",
        descriptionPtBr = "Previsão semanal com barras térmicas, chuva/neve e probabilidade",
        defaultEnabled = false,
        minWidthDp = 165,
        maxWidthDp = 960,
        minHeightDp = 115,
        maxHeightDp = 680,
        defaultWidthDp = 465,
        defaultHeightDp = 325,
        defaultXFraction = 0.50f,
        defaultYFraction = 0.00f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.48f
    ),
    STORM_INSTABILITY(
        titleEn = "Storm Energy & Elevation",
        titlePtBr = "Instabilidade & Altitude",
        descriptionEn = "Convective CAPE J/kg, precip hours today, max gusts and elevation",
        descriptionPtBr = "Energia convectiva CAPE, horas de chuva hoje, rajada máx e altitude",
        defaultEnabled = false,
        minWidthDp = 150,
        maxWidthDp = 960,
        minHeightDp = 90,
        maxHeightDp = 520,
        defaultWidthDp = 470,
        defaultHeightDp = 185,
        defaultXFraction = 0.01f,
        defaultYFraction = 0.63f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.48f
    ),
    GMAIL_INBOX(
        titleEn = "Gmail Inbox",
        titlePtBr = "Gmail Caixa de Entrada",
        descriptionEn = "Native Gmail inbox with live notifications, OAuth/IMAP sync, filters & reader",
        descriptionPtBr = "Caixa de entrada Gmail nativa com filtros, não lidos, OAuth/IMAP e leitor completo",
        defaultEnabled = true,
        minWidthDp = 175,
        maxWidthDp = 960,
        minHeightDp = 120,
        maxHeightDp = 720,
        defaultWidthDp = 460,
        defaultHeightDp = 330,
        defaultXFraction = 0.36f,
        defaultYFraction = 0.52f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.68f
    ),
    MINI_BATTERY(
        titleEn = "Mini · Battery",
        titlePtBr = "Mini · Bateria",
        descriptionEn = "Compact battery level, charging state and temperature",
        descriptionPtBr = "Nível de bateria compacto, carregamento e temperatura",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 175,
        defaultHeightDp = 108,
        defaultXFraction = 0.01f,
        defaultYFraction = 0.84f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.56f
    ),
    MINI_NETWORK_SIGNAL(
        titleEn = "Mini · Network Signal",
        titlePtBr = "Mini · Sinal de Rede",
        descriptionEn = "Wi-Fi or cellular signal bars, quality and link speed",
        descriptionPtBr = "Barras de sinal Wi-Fi / celular, qualidade e velocidade",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 175,
        defaultHeightDp = 108,
        defaultXFraction = 0.22f,
        defaultYFraction = 0.84f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.56f
    ),
    MINI_STORAGE(
        titleEn = "Mini · Storage",
        titlePtBr = "Mini · Armazenamento",
        descriptionEn = "Available storage GB and usage meter",
        descriptionPtBr = "Espaço livre em GB e medidor de uso",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 175,
        defaultHeightDp = 108,
        defaultXFraction = 0.43f,
        defaultYFraction = 0.84f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.56f
    ),
    MINI_MEMORY_RAM(
        titleEn = "Mini · Memory (RAM)",
        titlePtBr = "Mini · Memória (RAM)",
        descriptionEn = "Live RAM utilization and available memory",
        descriptionPtBr = "Uso ao vivo de memória RAM e disponível",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 175,
        defaultHeightDp = 108,
        defaultXFraction = 0.64f,
        defaultYFraction = 0.84f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.56f
    ),
    MINI_MEDIA_AUDIO(
        titleEn = "Mini · Audio & Bluetooth",
        titlePtBr = "Mini · Áudio & Bluetooth",
        descriptionEn = "Media volume level and Bluetooth / speaker route",
        descriptionPtBr = "Nível de volume de mídia e saída Bluetooth / alto-falante",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 175,
        defaultHeightDp = 108,
        defaultXFraction = 0.85f,
        defaultYFraction = 0.84f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.56f
    ),
    MINI_ALTITUDE_FREEZE(
        titleEn = "Mini · Altimeter & Freeze Line",
        titlePtBr = "Mini · Altímetro & Linha de Gelo",
        descriptionEn = "QNH-calibrated barometric altitude fused with weather 0°C freezing level & snow line",
        descriptionPtBr = "Altitude barométrica calibrada (QNH) combinada com cota de congelamento 0°C e neve",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 185,
        defaultHeightDp = 112,
        defaultXFraction = 0.01f,
        defaultYFraction = 0.72f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.58f
    ),
    MINI_BARO_PRESSURE(
        titleEn = "Mini · Live Barometer & Front",
        titlePtBr = "Mini · Barômetro & Frente",
        descriptionEn = "Live phone barometer hPa compared with weather sea-level pressure & storm instability",
        descriptionPtBr = "Barômetro ao vivo em hPa comparado com pressão do clima e tendência de frente/tempestade",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 185,
        defaultHeightDp = 112,
        defaultXFraction = 0.22f,
        defaultYFraction = 0.72f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.58f
    ),
    MINI_COMPASS_WIND(
        titleEn = "Mini · Compass & Wind Vector",
        titlePtBr = "Mini · Bússola & Vento Relativo",
        descriptionEn = "Live magnetometer heading fused with wind direction to show headwind, tailwind & crosswind",
        descriptionPtBr = "Bússola ao vivo combinada com direção do vento mostrando vento de proa, cauda ou lateral",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 185,
        defaultHeightDp = 112,
        defaultXFraction = 0.43f,
        defaultYFraction = 0.72f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.58f
    ),
    MINI_LUX_SOLAR(
        titleEn = "Mini · Light Sensor & UV",
        titlePtBr = "Mini · Luz Ambiente & UV",
        descriptionEn = "Ambient lux sensor fused with outdoor UV index & solar irradiance (indoor vs sun exposure)",
        descriptionPtBr = "Sensor de lux combinado com índice UV e radiação solar externa (ambiente interno vs sol)",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 185,
        defaultHeightDp = 112,
        defaultXFraction = 0.64f,
        defaultYFraction = 0.72f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.58f
    ),
    MINI_THERMAL_COMFORT(
        titleEn = "Mini · Thermal & Dew Point",
        titlePtBr = "Mini · Térmica & Ponto de Orvalho",
        descriptionEn = "Ambient/device thermal sensor fused with outdoor feels-like temperature and dew point",
        descriptionPtBr = "Sensor térmico do aparelho combinado com sensação externa e conforto do ponto de orvalho",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 185,
        defaultHeightDp = 112,
        defaultXFraction = 0.85f,
        defaultYFraction = 0.72f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.58f
    ),
    MINI_AIR_DENSITY(
        titleEn = "Mini · Density Altitude & Air",
        titlePtBr = "Mini · Altitude Densidade & Ar",
        descriptionEn = "Barometer + temp + humidity fused into aviation density altitude, air density (kg/m³) & speed of sound",
        descriptionPtBr = "Barômetro + temp + umidade combinados em altitude densidade, densidade do ar e velocidade do som",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 185,
        defaultHeightDp = 112,
        defaultXFraction = 0.01f,
        defaultYFraction = 0.60f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.58f
    ),
    MINI_INCLINOMETER(
        titleEn = "Mini · Spirit Level & Tilt",
        titlePtBr = "Mini · Nível de Bolha & Inclinação",
        descriptionEn = "Live 2D bubble spirit level with pitch and roll angles from orientation sensors",
        descriptionPtBr = "Nível de bolha 2D ao vivo com ângulos de inclinação (pitch e roll) dos sensores",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 175,
        defaultHeightDp = 108,
        defaultXFraction = 0.22f,
        defaultYFraction = 0.60f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.58f
    ),
    MINI_MAGNETOMETER(
        titleEn = "Mini · Magnetic Field (µT)",
        titlePtBr = "Mini · Campo Magnético (µT)",
        descriptionEn = "Live 3-axis magnetometer flux in microtesla with magnet & EMF anomaly detection",
        descriptionPtBr = "Fluxo magnético ao vivo em microtesla (µT) com detecção de imãs e campos EMF",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 175,
        defaultHeightDp = 108,
        defaultXFraction = 0.43f,
        defaultYFraction = 0.60f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.58f
    ),
    MINI_MOTION_GFORCE(
        titleEn = "Mini · Motion & G-Force",
        titlePtBr = "Mini · Movimento & Força G",
        descriptionEn = "Live accelerometer G-force, linear vibration and session peak-G monitor",
        descriptionPtBr = "Força G ao vivo pelo acelerômetro, vibração linear e pico de aceleração da sessão",
        defaultEnabled = false,
        minWidthDp = 76,
        maxWidthDp = 760,
        minHeightDp = 52,
        maxHeightDp = 420,
        defaultWidthDp = 175,
        defaultHeightDp = 108,
        defaultXFraction = 0.64f,
        defaultYFraction = 0.60f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.58f
    ),
    ANDROID_STATUS_BAR(
        titleEn = "Status Bar · Reimagined",
        titlePtBr = "Barra de Status · Reimaginada",
        descriptionEn = "Fixed, notch-aware Android status bar at the very top with configurable clock, notifications, alarm, audio/DND, signal, VPN & battery",
        descriptionPtBr = "Barra de status fixa no topo (respeita entalhes/câmera), configurável com relógio, notificações, alarme, áudio/DND, sinal, VPN e bateria",
        defaultEnabled = false,
        minWidthDp = 130,
        maxWidthDp = 1100,
        minHeightDp = 46,
        maxHeightDp = 320,
        defaultWidthDp = 560,
        defaultHeightDp = 72,
        defaultXFraction = 0.02f,
        defaultYFraction = 0.02f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.62f
    ),
    CALENDAR(
        titleEn = "Calendar · Agenda & Views",
        titlePtBr = "Calendário · Agenda & Estilos",
        descriptionEn = "Live Android calendar in 5 adaptive variations: Next Up hero, Agenda feed, Day timeline, Month grid & Week + Weather",
        descriptionPtBr = "Calendário real do aparelho em 5 variações: Próximo evento, Agenda, Linha do tempo, Grade mensal e Semana + Clima",
        defaultEnabled = false,
        minWidthDp = 160,
        maxWidthDp = 960,
        minHeightDp = 92,
        maxHeightDp = 720,
        defaultWidthDp = 420,
        defaultHeightDp = 246,
        defaultXFraction = 0.27f,
        defaultYFraction = 0.54f,
        defaultFrameStyle = WidgetFrameStyle.GLASS_DARK,
        defaultOpacity = 0.64f
    );

    val isMiniDeviceInfoWidget: Boolean
        get() = this == MINI_BATTERY ||
            this == MINI_NETWORK_SIGNAL ||
            this == MINI_STORAGE ||
            this == MINI_MEMORY_RAM ||
            this == MINI_MEDIA_AUDIO

    val isMiniSensorFusionWidget: Boolean
        get() = this == MINI_ALTITUDE_FREEZE ||
            this == MINI_BARO_PRESSURE ||
            this == MINI_COMPASS_WIND ||
            this == MINI_LUX_SOLAR ||
            this == MINI_THERMAL_COMFORT ||
            this == MINI_AIR_DENSITY

    val isMiniHardwareSensorWidget: Boolean
        get() = this == MINI_INCLINOMETER ||
            this == MINI_MAGNETOMETER ||
            this == MINI_MOTION_GFORCE

    val isMiniSystemWidget: Boolean
        get() = isMiniDeviceInfoWidget || isMiniSensorFusionWidget || isMiniHardwareSensorWidget

    fun title(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) titlePtBr else titleEn

    fun description(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) descriptionPtBr else descriptionEn

    fun toDefaultConfig(): WeatherWidgetConfig = WeatherWidgetConfig(
        kind = this,
        enabled = defaultEnabled,
        widthDp = defaultWidthDp,
        heightDp = defaultHeightDp,
        xFraction = defaultXFraction,
        yFraction = defaultYFraction,
        frameStyle = defaultFrameStyle,
        contentTint = WidgetContentTint.ORIGINAL,
        backgroundOpacity = defaultOpacity,
        cornerRadiusDp = if (this == ANDROID_STATUS_BAR) 26 else 22,
        contentScale = 1.0f
    )
}

@Serializable
data class WeatherWidgetConfig(
    val kind: WeatherWidgetKind,
    val enabled: Boolean = true,
    val widthDp: Int = kind.defaultWidthDp,
    val heightDp: Int = kind.defaultHeightDp,
    val xFraction: Float = kind.defaultXFraction,
    val yFraction: Float = kind.defaultYFraction,
    val frameStyle: WidgetFrameStyle = kind.defaultFrameStyle,
    val contentTint: WidgetContentTint = WidgetContentTint.ORIGINAL,
    val backgroundOpacity: Float = kind.defaultOpacity,
    val cornerRadiusDp: Int = 22,
    val contentScale: Float = 1.0f,
    val miniVisualStyle: MiniWidgetVisualStyle = MiniWidgetVisualStyle.RING_GAUGE,
    val calendarVisualStyle: CalendarVisualStyle = CalendarVisualStyle.MONTH_GRID,
    val statusBarConfig: StatusBarConfig = StatusBarConfig(),
    val tapAppKey: String? = null,
    val mobileHeightDp: Int? = null,
    val mobilePortrait: MobileWidgetLayout? = null,
    val mobileLandscape: MobileWidgetLayout? = null,
    val pagedPortrait: MobileWidgetLayout? = null,
    val pagedLandscape: MobileWidgetLayout? = null
)

object WeatherWidgetDefaults {
    fun defaultWidgets(): List<WeatherWidgetConfig> =
        WeatherWidgetKind.entries.map { it.toDefaultConfig() }

    fun normalizeAndMerge(existing: List<WeatherWidgetConfig>?): List<WeatherWidgetConfig> {
        if (existing == null) return defaultWidgets()
        val byKind = existing.associateBy { it.kind }
        return WeatherWidgetKind.entries.map { kind ->
            val current = byKind[kind] ?: kind.toDefaultConfig()
            current.copy(
                widthDp = current.widthDp.coerceIn(kind.minWidthDp, kind.maxWidthDp),
                heightDp = current.heightDp.coerceIn(kind.minHeightDp, kind.maxHeightDp),
                xFraction = current.xFraction.coerceIn(0f, 1f),
                yFraction = current.yFraction.coerceIn(0f, 1f),
                backgroundOpacity = current.backgroundOpacity.coerceIn(0f, 1f),
                cornerRadiusDp = current.cornerRadiusDp.coerceIn(0, 44),
                contentScale = current.contentScale.coerceIn(0.7f, 1.4f),
                mobileHeightDp = current.mobileHeightDp?.coerceIn(
                    BoundWidgetConfig.MIN_MOBILE_HEIGHT_DP,
                    BoundWidgetConfig.MAX_MOBILE_HEIGHT_DP
                ),
                mobilePortrait = current.mobilePortrait?.normalized(),
                mobileLandscape = current.mobileLandscape?.normalized(),
                pagedPortrait = current.pagedPortrait?.normalized(),
                pagedLandscape = current.pagedLandscape?.normalized()
            )
        }
    }
}

/**
 * Shared visual style specification synchronized across widgets when configuring look and feel globally.
 */
@Serializable
data class WidgetThemeStyleSpec(
    val frameStyle: WidgetFrameStyle = WidgetFrameStyle.GLASS_DARK,
    val contentTint: WidgetContentTint = WidgetContentTint.ORIGINAL,
    val stripInternalBackground: Boolean = false,
    val backgroundOpacity: Float = 0.56f,
    val cornerRadiusDp: Int = 22,
    val contentScale: Float = 1.0f
) {
    fun normalized(): WidgetThemeStyleSpec = copy(
        backgroundOpacity = backgroundOpacity.coerceIn(0f, 1f),
        cornerRadiusDp = cornerRadiusDp.coerceIn(0, 44),
        contentScale = contentScale.coerceIn(0.7f, 1.4f)
    )
}

/**
 * Curated 1-tap theme presets for synchronizing widget look and feel across the launcher.
 */
enum class GlobalWidgetThemePreset(
    val labelEn: String,
    val labelPtBr: String,
    val spec: WidgetThemeStyleSpec
) {
    DARK_GLASS(
        labelEn = "Dark Glass",
        labelPtBr = "Vidro Escuro",
        spec = WidgetThemeStyleSpec(
            frameStyle = WidgetFrameStyle.GLASS_DARK,
            contentTint = WidgetContentTint.ORIGINAL,
            stripInternalBackground = false,
            backgroundOpacity = 0.56f,
            cornerRadiusDp = 22,
            contentScale = 1.0f
        )
    ),
    LIGHT_GLASS(
        labelEn = "Light Glass",
        labelPtBr = "Vidro Claro",
        spec = WidgetThemeStyleSpec(
            frameStyle = WidgetFrameStyle.GLASS_LIGHT,
            contentTint = WidgetContentTint.ORIGINAL,
            stripInternalBackground = false,
            backgroundOpacity = 0.62f,
            cornerRadiusDp = 22,
            contentScale = 1.0f
        )
    ),
    MINIMAL_BORDERLESS(
        labelEn = "Minimal Clear",
        labelPtBr = "Minimalista",
        spec = WidgetThemeStyleSpec(
            frameStyle = WidgetFrameStyle.BORDERLESS,
            contentTint = WidgetContentTint.AMBIENT_WHITE,
            stripInternalBackground = true,
            backgroundOpacity = 0.16f,
            cornerRadiusDp = 18,
            contentScale = 1.0f
        )
    ),
    NEON_HUD(
        labelEn = "Neon HUD",
        labelPtBr = "Neon HUD",
        spec = WidgetThemeStyleSpec(
            frameStyle = WidgetFrameStyle.NEON_HUD,
            contentTint = WidgetContentTint.CYAN_HUD,
            stripInternalBackground = true,
            backgroundOpacity = 0.64f,
            cornerRadiusDp = 16,
            contentScale = 1.0f
        )
    ),
    WARM_MIDNIGHT(
        labelEn = "Warm Midnight",
        labelPtBr = "Meia-Noite Âmbar",
        spec = WidgetThemeStyleSpec(
            frameStyle = WidgetFrameStyle.MIDNIGHT_SOLID,
            contentTint = WidgetContentTint.WARM_AMBER,
            stripInternalBackground = false,
            backgroundOpacity = 0.78f,
            cornerRadiusDp = 24,
            contentScale = 1.0f
        )
    ),
    MONOCHROME(
        labelEn = "Monochrome",
        labelPtBr = "Monocromático",
        spec = WidgetThemeStyleSpec(
            frameStyle = WidgetFrameStyle.GLASS_DARK,
            contentTint = WidgetContentTint.MONOCHROME,
            stripInternalBackground = true,
            backgroundOpacity = 0.52f,
            cornerRadiusDp = 20,
            contentScale = 1.0f
        )
    );

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn
}

/**
 * Pure mappers for resolving and applying global widget visual styling without mutating geometry.
 */
object WidgetGlobalStyleMapper {
    fun resolveRepresentativeStyle(
        weatherWidgets: List<WeatherWidgetConfig>,
        boundWidgets: List<BoundWidgetConfig>
    ): WidgetThemeStyleSpec {
        val activeWeather = weatherWidgets.filter { it.enabled }.ifEmpty { weatherWidgets }
        val specs = buildList {
            activeWeather.forEach { widget ->
                add(
                    WidgetThemeStyleSpec(
                        frameStyle = widget.frameStyle,
                        contentTint = widget.contentTint,
                        stripInternalBackground = false,
                        backgroundOpacity = widget.backgroundOpacity,
                        cornerRadiusDp = widget.cornerRadiusDp,
                        contentScale = widget.contentScale
                    )
                )
            }
            boundWidgets.forEach { widget ->
                add(
                    WidgetThemeStyleSpec(
                        frameStyle = widget.frameStyle,
                        contentTint = widget.contentTint,
                        stripInternalBackground = widget.stripInternalBackground,
                        backgroundOpacity = widget.backgroundOpacity,
                        cornerRadiusDp = widget.cornerRadiusDp,
                        contentScale = widget.contentScale
                    )
                )
            }
        }
        if (specs.isEmpty()) return WidgetThemeStyleSpec()

        val dominantFrame = specs.groupingBy { it.frameStyle }.eachCount()
            .maxByOrNull { it.value }?.key ?: WidgetFrameStyle.GLASS_DARK
        val dominantTint = specs.groupingBy { it.contentTint }.eachCount()
            .maxByOrNull { it.value }?.key ?: WidgetContentTint.ORIGINAL
        val stripVotes = boundWidgets.count { it.stripInternalBackground }
        val stripBackground = boundWidgets.isNotEmpty() && stripVotes * 2 >= boundWidgets.size

        return WidgetThemeStyleSpec(
            frameStyle = dominantFrame,
            contentTint = dominantTint,
            stripInternalBackground = stripBackground,
            backgroundOpacity = specs.map { it.backgroundOpacity }.average().toFloat(),
            cornerRadiusDp = specs.map { it.cornerRadiusDp }.average().toInt(),
            contentScale = specs.map { it.contentScale }.average().toFloat()
        ).normalized()
    }

    fun applyStyleToWeatherWidgets(
        widgets: List<WeatherWidgetConfig>,
        spec: WidgetThemeStyleSpec
    ): List<WeatherWidgetConfig> {
        val safe = spec.normalized()
        return widgets.map { widget ->
            widget.copy(
                frameStyle = safe.frameStyle,
                contentTint = safe.contentTint,
                backgroundOpacity = safe.backgroundOpacity,
                cornerRadiusDp = safe.cornerRadiusDp,
                contentScale = safe.contentScale
            )
        }
    }

    fun applyStyleToBoundWidgets(
        widgets: List<BoundWidgetConfig>,
        spec: WidgetThemeStyleSpec
    ): List<BoundWidgetConfig> {
        val safe = spec.normalized()
        return widgets.map { widget ->
            widget.copy(
                frameStyle = safe.frameStyle,
                contentTint = safe.contentTint,
                stripInternalBackground = safe.stripInternalBackground,
                backgroundOpacity = safe.backgroundOpacity,
                cornerRadiusDp = safe.cornerRadiusDp,
                contentScale = safe.contentScale
            )
        }
    }

    fun resetWeatherWidgetStyles(widgets: List<WeatherWidgetConfig>): List<WeatherWidgetConfig> {
        return widgets.map { widget ->
            val defaults = widget.kind.toDefaultConfig()
            widget.copy(
                frameStyle = defaults.frameStyle,
                contentTint = defaults.contentTint,
                backgroundOpacity = defaults.backgroundOpacity,
                cornerRadiusDp = defaults.cornerRadiusDp,
                contentScale = defaults.contentScale
            )
        }
    }

    fun resetBoundWidgetStyles(widgets: List<BoundWidgetConfig>): List<BoundWidgetConfig> {
        return widgets.map { widget ->
            widget.copy(
                frameStyle = WidgetFrameStyle.GLASS_DARK,
                contentTint = WidgetContentTint.ORIGINAL,
                stripInternalBackground = false,
                backgroundOpacity = 0.55f,
                cornerRadiusDp = 22,
                contentScale = 1.0f
            )
        }
    }

    fun createBoundWidgetForTheme(
        appWidgetId: Int,
        label: String,
        theme: EcosystemTheme,
        widthDp: Int = BoundWidgetConfig.DEFAULT_WIDTH_DP,
        heightDp: Int = BoundWidgetConfig.DEFAULT_HEIGHT_DP,
        xFraction: Float = 0.62f,
        yFraction: Float = 0.48f
    ): BoundWidgetConfig {
        val spec = theme.dataPreset.widgetSpec.normalized()
        return BoundWidgetConfig(
            appWidgetId = appWidgetId,
            widthDp = widthDp.coerceIn(BoundWidgetConfig.MIN_WIDTH_DP, BoundWidgetConfig.MAX_WIDTH_DP),
            heightDp = heightDp.coerceIn(BoundWidgetConfig.MIN_HEIGHT_DP, BoundWidgetConfig.MAX_HEIGHT_DP),
            xFraction = xFraction.coerceIn(0f, 1f),
            yFraction = yFraction.coerceIn(0f, 1f),
            label = label,
            frameStyle = spec.frameStyle,
            contentTint = spec.contentTint,
            stripInternalBackground = spec.stripInternalBackground,
            backgroundOpacity = spec.backgroundOpacity,
            cornerRadiusDp = spec.cornerRadiusDp,
            contentScale = spec.contentScale
        )
    }

    fun matchesPreset(spec: WidgetThemeStyleSpec, preset: GlobalWidgetThemePreset): Boolean {
        val normalized = spec.normalized()
        val p = preset.spec
        return normalized.frameStyle == p.frameStyle &&
            normalized.contentTint == p.contentTint &&
            normalized.stripInternalBackground == p.stripInternalBackground &&
            kotlin.math.abs(normalized.backgroundOpacity - p.backgroundOpacity) <= 0.04f &&
            kotlin.math.abs(normalized.cornerRadiusDp - p.cornerRadiusDp) <= 2 &&
            kotlin.math.abs(normalized.contentScale - p.contentScale) <= 0.03f
    }
}

data class EcosystemThemeDataPreset(
    val widgetSpec: WidgetThemeStyleSpec,
    val drawerIconStyle: DrawerIconStyle,
    val drawerBackdropDimOpacity: Float,
    val miniVisualStyle: MiniWidgetVisualStyle,
    val statusBarVisualMode: StatusBarVisualMode
)

@Serializable
enum class EcosystemTheme(
    val labelEn: String,
    val labelPtBr: String,
    val taglineEn: String,
    val taglinePtBr: String,
    val dataPreset: EcosystemThemeDataPreset
) {
    IOS_LIQUID_GLASS(
        labelEn = "iOS Liquid Glass",
        labelPtBr = "Liquid Glass iOS",
        taglineEn = "Refractive frost & specular glass",
        taglinePtBr = "Vidro refrativo & brilho especular",
        dataPreset = EcosystemThemeDataPreset(
            widgetSpec = WidgetThemeStyleSpec(
                frameStyle = WidgetFrameStyle.GLASS_LIGHT,
                contentTint = WidgetContentTint.ORIGINAL,
                stripInternalBackground = false,
                backgroundOpacity = 0.38f,
                cornerRadiusDp = 24,
                contentScale = 1.0f
            ),
            drawerIconStyle = DrawerIconStyle.GLASS_SQUIRCLE,
            drawerBackdropDimOpacity = 0.62f,
            miniVisualStyle = MiniWidgetVisualStyle.RING_GAUGE,
            statusBarVisualMode = StatusBarVisualMode.DYNAMIC_CAPSULE
        )
    ),
    MINIMALIST(
        labelEn = "Minimalist Zen",
        labelPtBr = "Minimalista",
        taglineEn = "Borderless floating typography",
        taglinePtBr = "Tipografia flutuante sem molduras",
        dataPreset = EcosystemThemeDataPreset(
            widgetSpec = WidgetThemeStyleSpec(
                frameStyle = WidgetFrameStyle.BORDERLESS,
                contentTint = WidgetContentTint.AMBIENT_WHITE,
                stripInternalBackground = true,
                backgroundOpacity = 0.08f,
                cornerRadiusDp = 18,
                contentScale = 1.0f
            ),
            drawerIconStyle = DrawerIconStyle.PURE_MINIMAL,
            drawerBackdropDimOpacity = 0.45f,
            miniVisualStyle = MiniWidgetVisualStyle.METRIC_PILL,
            statusBarVisualMode = StatusBarVisualMode.MODULAR_PILLS
        )
    ),
    SWISS_MODERNIST(
        labelEn = "Swiss Modernist",
        labelPtBr = "Modernista Suíço",
        taglineEn = "Sharp matte geometry & signal accent",
        taglinePtBr = "Geometria fosca & sinal vibrante",
        dataPreset = EcosystemThemeDataPreset(
            widgetSpec = WidgetThemeStyleSpec(
                frameStyle = WidgetFrameStyle.MIDNIGHT_SOLID,
                contentTint = WidgetContentTint.ORIGINAL,
                stripInternalBackground = true,
                backgroundOpacity = 0.88f,
                cornerRadiusDp = 8,
                contentScale = 1.0f
            ),
            drawerIconStyle = DrawerIconStyle.TELEMETRY_CARD,
            drawerBackdropDimOpacity = 0.86f,
            miniVisualStyle = MiniWidgetVisualStyle.BAR_METER,
            statusBarVisualMode = StatusBarVisualMode.SPLIT_DOCK
        )
    ),
    CYBER_HUD(
        labelEn = "Cyber Telemetry",
        labelPtBr = "Cyber HUD",
        taglineEn = "Tactical neon grid & cyan HUD",
        taglinePtBr = "Grade tática neon & telemetria",
        dataPreset = EcosystemThemeDataPreset(
            widgetSpec = WidgetThemeStyleSpec(
                frameStyle = WidgetFrameStyle.NEON_HUD,
                contentTint = WidgetContentTint.CYAN_HUD,
                stripInternalBackground = true,
                backgroundOpacity = 0.64f,
                cornerRadiusDp = 12,
                contentScale = 1.0f
            ),
            drawerIconStyle = DrawerIconStyle.NEON_WIRE,
            drawerBackdropDimOpacity = 0.78f,
            miniVisualStyle = MiniWidgetVisualStyle.TECH_HUD,
            statusBarVisualMode = StatusBarVisualMode.CYBER_STRIP
        )
    ),
    NORDIC_FROST(
        labelEn = "Nordic Frost",
        labelPtBr = "Aurora Nórdica",
        taglineEn = "Glacial ice glass & aurora mint",
        taglinePtBr = "Gelo glacial & menta aurora",
        dataPreset = EcosystemThemeDataPreset(
            widgetSpec = WidgetThemeStyleSpec(
                frameStyle = WidgetFrameStyle.GLASS_LIGHT,
                contentTint = WidgetContentTint.ORIGINAL,
                stripInternalBackground = false,
                backgroundOpacity = 0.56f,
                cornerRadiusDp = 24,
                contentScale = 1.0f
            ),
            drawerIconStyle = DrawerIconStyle.FROSTED_PILL,
            drawerBackdropDimOpacity = 0.64f,
            miniVisualStyle = MiniWidgetVisualStyle.METRIC_PILL,
            statusBarVisualMode = StatusBarVisualMode.MODULAR_PILLS
        )
    ),
    WARM_EDITORIAL(
        labelEn = "Warm Editorial",
        labelPtBr = "Editorial Âmbar",
        taglineEn = "Espresso slate & champagne gold",
        taglinePtBr = "Ardósia café & ouro champanhe",
        dataPreset = EcosystemThemeDataPreset(
            widgetSpec = WidgetThemeStyleSpec(
                frameStyle = WidgetFrameStyle.MIDNIGHT_SOLID,
                contentTint = WidgetContentTint.WARM_AMBER,
                stripInternalBackground = false,
                backgroundOpacity = 0.84f,
                cornerRadiusDp = 20,
                contentScale = 1.0f
            ),
            drawerIconStyle = DrawerIconStyle.GLASS_SQUIRCLE,
            drawerBackdropDimOpacity = 0.80f,
            miniVisualStyle = MiniWidgetVisualStyle.RING_GAUGE,
            statusBarVisualMode = StatusBarVisualMode.DYNAMIC_CAPSULE
        )
    ),
    BOTANICAL_AURORA(
        labelEn = "Botanical Emerald",
        labelPtBr = "Botânico Aurora",
        taglineEn = "Deep forest glass & orbital icons",
        taglinePtBr = "Floresta profunda & ícones orbitais",
        dataPreset = EcosystemThemeDataPreset(
            widgetSpec = WidgetThemeStyleSpec(
                frameStyle = WidgetFrameStyle.GLASS_DARK,
                contentTint = WidgetContentTint.ORIGINAL,
                stripInternalBackground = false,
                backgroundOpacity = 0.54f,
                cornerRadiusDp = 26,
                contentScale = 1.0f
            ),
            drawerIconStyle = DrawerIconStyle.ORBITAL_CIRCLE,
            drawerBackdropDimOpacity = 0.68f,
            miniVisualStyle = MiniWidgetVisualStyle.RING_GAUGE,
            statusBarVisualMode = StatusBarVisualMode.DYNAMIC_CAPSULE
        )
    ),
    NOIR_MONOCHROME(
        labelEn = "Noir Monochrome",
        labelPtBr = "Noir Monocromático",
        taglineEn = "Pure ink, silver & crisp contrast",
        taglinePtBr = "Tinta pura, prata & alto contraste",
        dataPreset = EcosystemThemeDataPreset(
            widgetSpec = WidgetThemeStyleSpec(
                frameStyle = WidgetFrameStyle.GLASS_DARK,
                contentTint = WidgetContentTint.MONOCHROME,
                stripInternalBackground = true,
                backgroundOpacity = 0.68f,
                cornerRadiusDp = 16,
                contentScale = 1.0f
            ),
            drawerIconStyle = DrawerIconStyle.PURE_MINIMAL,
            drawerBackdropDimOpacity = 0.76f,
            miniVisualStyle = MiniWidgetVisualStyle.BAR_METER,
            statusBarVisualMode = StatusBarVisualMode.SPLIT_DOCK
        )
    );

    fun label(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) labelPtBr else labelEn

    fun tagline(locale: Locale = Locale.getDefault()): String =
        if (isPortuguese(locale)) taglinePtBr else taglineEn
}
