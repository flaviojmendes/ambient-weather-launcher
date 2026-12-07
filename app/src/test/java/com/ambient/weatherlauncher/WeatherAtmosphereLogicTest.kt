package com.ambient.weatherlauncher

import com.ambient.weatherlauncher.data.model.AiBackdropMetadata
import com.ambient.weatherlauncher.data.model.AiDailyGenerationUsage
import com.ambient.weatherlauncher.data.model.AiDailyQuotaPolicy
import com.ambient.weatherlauncher.data.model.AiSceneCachePolicy
import com.ambient.weatherlauncher.data.model.AirPollutionResponse
import com.ambient.weatherlauncher.data.model.AiScenePromptBuilder
import com.ambient.weatherlauncher.data.model.AiVisualStyle
import com.ambient.weatherlauncher.data.model.AppCategory
import com.ambient.weatherlauncher.data.model.AppUsageStat
import com.ambient.weatherlauncher.data.model.BoundWidgetConfig
import com.ambient.weatherlauncher.data.model.CurrentWeatherResponse
import com.ambient.weatherlauncher.data.model.DrawerAppearanceConfig
import com.ambient.weatherlauncher.data.model.DrawerAppItem
import com.ambient.weatherlauncher.data.model.DrawerBuiltInWidgetType
import com.ambient.weatherlauncher.data.model.DrawerCommandWidgetItem
import com.ambient.weatherlauncher.data.model.DrawerFolderItem
import com.ambient.weatherlauncher.data.model.DrawerIconStyle
import com.ambient.weatherlauncher.data.model.DrawerPageConfig
import com.ambient.weatherlauncher.data.model.DrawerViewMode
import com.ambient.weatherlauncher.data.model.DrawerWeatherWidgetItem
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceConfig
import com.ambient.weatherlauncher.data.model.DrawerWorkspaceDefaults
import com.ambient.weatherlauncher.data.model.ForecastResponse
import com.ambient.weatherlauncher.data.model.GlobalWidgetThemePreset
import com.ambient.weatherlauncher.data.model.HomeAppFolder
import com.ambient.weatherlauncher.data.model.HomeAppShortcut
import com.ambient.weatherlauncher.data.model.HomeLayoutRectDp
import com.ambient.weatherlauncher.data.model.HomeMergeCandidateDp
import com.ambient.weatherlauncher.data.model.HomeShortcutPoint
import com.ambient.weatherlauncher.data.model.findHomeFolderMergeTarget
import com.ambient.weatherlauncher.data.model.updateOverscrollPullDownState
import com.ambient.weatherlauncher.data.model.updateOverscrollPullUpState
import com.ambient.weatherlauncher.data.model.HourlyForecastPoint
import com.ambient.weatherlauncher.data.model.LaunchableApp
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.LocalPlaceGrounding
import com.ambient.weatherlauncher.data.model.LocalPlaceReference
import com.ambient.weatherlauncher.data.model.MiniWidgetVisualStyle
import com.ambient.weatherlauncher.data.model.Minutely15Point
import com.ambient.weatherlauncher.data.model.MobileWidgetLayout
import com.ambient.weatherlauncher.data.model.StudioAiOrganizerEngine
import com.ambient.weatherlauncher.data.model.StudioBackendKind
import com.ambient.weatherlauncher.data.model.StudioFlightTargetKind
import com.ambient.weatherlauncher.data.model.StudioOrganizeMode
import com.ambient.weatherlauncher.data.model.StudioTransitionPlanner
import com.ambient.weatherlauncher.data.model.StudioTransitionTrigger
import com.ambient.weatherlauncher.data.model.snapWidgetMoveDp
import com.ambient.weatherlauncher.data.model.snapWidgetResizeDp
import com.ambient.weatherlauncher.data.repository.LocalPlaceGroundingService
import com.ambient.weatherlauncher.data.model.OpenMeteoForecastResponse
import com.ambient.weatherlauncher.data.model.SeasonPtBr
import com.ambient.weatherlauncher.data.model.StatusBarConfig
import com.ambient.weatherlauncher.data.model.StatusBarVisualMode
import com.ambient.weatherlauncher.data.model.DashboardNotification
import com.ambient.weatherlauncher.data.model.NotificationAppCategory
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.WeatherWidgetConfig
import com.ambient.weatherlauncher.data.model.classifyAppCategory
import com.ambient.weatherlauncher.data.model.computeEdgeAutoScrollVelocityDp
import com.ambient.weatherlauncher.data.model.evaluateQuickMathExpression
import com.ambient.weatherlauncher.data.model.snapWithAlignmentGuides
import com.ambient.weatherlauncher.data.model.WeatherWidgetDefaults
import com.ambient.weatherlauncher.data.model.WeatherWidgetKind
import com.ambient.weatherlauncher.data.model.WidgetContentTint
import com.ambient.weatherlauncher.data.model.WidgetFrameStyle
import com.ambient.weatherlauncher.data.model.WidgetGlobalStyleMapper
import com.ambient.weatherlauncher.data.model.WidgetThemeStyleSpec
import com.ambient.weatherlauncher.data.model.computeMoonPhaseInfo
import com.ambient.weatherlauncher.data.model.computeSeasonForLocation
import com.ambient.weatherlauncher.data.model.computeSolarLocalSeconds
import com.ambient.weatherlauncher.data.model.formatBeaufortLabel
import com.ambient.weatherlauncher.data.model.formatWindCompass
import com.ambient.weatherlauncher.data.model.formatWindCompassPtBr
import com.ambient.weatherlauncher.data.model.interpolateMinutelyCurve
import com.ambient.weatherlauncher.data.model.wmoCodeToOpenWeatherId
import com.ambient.weatherlauncher.service.buildLockWallpaperSyncSignature
import com.ambient.weatherlauncher.ui.canvas.AtmosphereSimulationState
import com.ambient.weatherlauncher.ui.canvas.SkyPhase
import com.ambient.weatherlauncher.ui.canvas.WeatherSkyPalettes
import com.ambient.weatherlauncher.ui.canvas.buildLockScreenWeatherSummary
import com.ambient.weatherlauncher.ui.canvas.computeCenterCropBounds
import com.ambient.weatherlauncher.ui.canvas.computeLockScreenOverlayLayout
import com.ambient.weatherlauncher.ui.canvas.hasContinuousWeatherAnimation
import com.ambient.weatherlauncher.ui.theme.appStrings
import com.ambient.weatherlauncher.ui.theme.openWeatherLangCode
import com.ambient.weatherlauncher.ui.widgets.MiniLayoutAspect
import com.ambient.weatherlauncher.ui.widgets.RainIntensityTier
import com.ambient.weatherlauncher.ui.widgets.StatusBarAspect
import com.ambient.weatherlauncher.ui.widgets.StatusBarCutoutMode
import com.ambient.weatherlauncher.ui.widgets.StatusBarCutoutRectDp
import com.ambient.weatherlauncher.ui.widgets.WeatherWidgetExpandedLogic
import com.ambient.weatherlauncher.ui.widgets.adaptiveCardHeightDp
import com.ambient.weatherlauncher.ui.widgets.adaptiveColumnCount
import com.ambient.weatherlauncher.ui.widgets.buildStatusBarTickerText
import com.ambient.weatherlauncher.ui.widgets.chooseAdaptiveTelemetryColumns
import com.ambient.weatherlauncher.ui.widgets.classifyMiniLayoutAspect
import com.ambient.weatherlauncher.ui.widgets.classifyStatusBarAspect
import com.ambient.weatherlauncher.ui.widgets.computeMiniAdaptiveScale
import com.ambient.weatherlauncher.ui.widgets.fitMaxClockFontSp
import com.ambient.weatherlauncher.ui.widgets.formatNextAlarmLabel
import com.ambient.weatherlauncher.ui.widgets.formatStatusBarClockText
import com.ambient.weatherlauncher.ui.widgets.mobileWeatherMinHeightDp
import com.ambient.weatherlauncher.ui.widgets.mobileWeatherMinWidthDp
import com.ambient.weatherlauncher.ui.widgets.resolveMobileFreeformPlan
import com.ambient.weatherlauncher.ui.widgets.resolveNotchAwareStatusBarGeometry
import com.ambient.weatherlauncher.viewmodel.DeviceTelemetrySnapshot
import com.ambient.weatherlauncher.viewmodel.AmbientLightZone
import com.ambient.weatherlauncher.viewmodel.BaroTrendState
import com.ambient.weatherlauncher.viewmodel.FreezingZone
import com.ambient.weatherlauncher.viewmodel.MagneticZone
import com.ambient.weatherlauncher.viewmodel.MotionLevel
import com.ambient.weatherlauncher.viewmodel.RelativeWindSector
import com.ambient.weatherlauncher.viewmodel.SensorFusionMath
import com.ambient.weatherlauncher.viewmodel.SensorNeed
import com.ambient.weatherlauncher.viewmodel.mapNetworkSignalReading
import com.ambient.weatherlauncher.viewmodel.sensorNeedsForWidgetKind
import com.ambient.weatherlauncher.ui.widgets.shouldUseFreeformDashboard
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class WeatherAtmosphereLogicTest {

    @Test
    fun `solar day night tracking remains accurate even on multi-day cached timestamps`() {
        // Sunrise 06:00 UTC, Sunset 18:00 UTC on day 1; evaluate 3 days later in UTC (-10800 offset = BRT)
        // Use timezoneOffsetSec = -10800 (-3h)
        // Sunrise 09:00 UTC -> 06:00 local; Sunset 21:00 UTC -> 18:00 local
        val sunriseDay1 = 1_700_038_800L // 2023-11-15T09:00:00Z -> 06:00 local (-3h)
        val sunsetDay1 = 1_700_082_000L  // 2023-11-15T21:00:00Z -> 18:00 local (-3h)
        val threeDaysLaterMiddayUtc = 1_700_038_800L + 3L * 86_400L + 6L * 3600L // 12:00 local
        val threeDaysLaterNightUtc = 1_700_038_800L + 3L * 86_400L + 16L * 3600L // 22:00 local

        val middaySolar = computeSolarLocalSeconds(
            nowEpochSec = threeDaysLaterMiddayUtc,
            sunriseTimestampSec = sunriseDay1,
            sunsetTimestampSec = sunsetDay1,
            timezoneOffsetSec = -10_800
        )
        assertFalse(middaySolar.isNight)

        val nightSolar = computeSolarLocalSeconds(
            nowEpochSec = threeDaysLaterNightUtc,
            sunriseTimestampSec = sunriseDay1,
            sunsetTimestampSec = sunsetDay1,
            timezoneOffsetSec = -10_800
        )
        assertTrue(nightSolar.isNight)
    }

    @Test
    fun `sky palette classifies dawn day sunset and night across twilight windows`() {
        val sunrise = 1_700_038_800L // 06:00 local
        val sunset = 1_700_082_000L  // 18:00 local
        val snapshot = WeatherSnapshot(
            cityName = "São Paulo",
            countryCode = "BR",
            latitude = -23.55,
            longitude = -46.63,
            weatherId = 800,
            weatherMain = "Clear",
            weatherDescription = "Céu limpo",
            iconCode = "01d",
            tempCelsius = 24.0,
            feelsLikeCelsius = 24.5,
            tempMinCelsius = 18.0,
            tempMaxCelsius = 27.0,
            humidityPercent = 60,
            windSpeedMs = 3.0,
            windDeg = 90,
            cloudCoveragePercent = 10,
            observationTimestampSec = sunrise + 3600L,
            sunriseTimestampSec = sunrise,
            sunsetTimestampSec = sunset,
            timezoneOffsetSec = -10_800,
            hourlyForecast = emptyList(),
            fetchedAtMillis = 0L
        )

        assertEquals(SkyPhase.DAWN, WeatherSkyPalettes.compute(snapshot, sunrise + 900L).phase)
        assertEquals(SkyPhase.DAY, WeatherSkyPalettes.compute(snapshot, sunrise + 7200L).phase)
        assertEquals(SkyPhase.SUNSET, WeatherSkyPalettes.compute(snapshot, sunset - 900L).phase)
        assertEquals(SkyPhase.NIGHT, WeatherSkyPalettes.compute(snapshot, sunset + 7200L).phase)
    }

    @Test
    fun `wind compass formatting returns Portuguese directions`() {
        assertEquals("N", formatWindCompassPtBr(0))
        assertEquals("NE", formatWindCompassPtBr(45))
        assertEquals("L", formatWindCompassPtBr(90))
        assertEquals("SO", formatWindCompassPtBr(225))
        assertEquals("O", formatWindCompassPtBr(270))
    }

    @Test
    fun `openweather DTO serialization handles real payload cleanly`() {
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
        val weatherPayload = """
            {
              "coord": {"lon": -46.63, "lat": -23.55},
              "weather": [{"id": 502, "main": "Rain", "description": "chuva forte", "icon": "10d"}],
              "main": {"temp": 21.4, "feels_like": 22.1, "temp_min": 19.0, "temp_max": 23.8, "humidity": 84},
              "wind": {"speed": 6.2, "deg": 135},
              "clouds": {"all": 90},
              "dt": 1700050000,
              "sys": {"country": "BR", "sunrise": 1700038800, "sunset": 1700082000},
              "timezone": -10800,
              "name": "São Paulo"
            }
        """.trimIndent()

        val parsed = json.decodeFromString<CurrentWeatherResponse>(weatherPayload)
        assertEquals("São Paulo", parsed.name)
        assertEquals(502, parsed.weather.first().id)
        assertEquals(90, parsed.clouds.all)

        val forecastPayload = """
            {
              "list": [
                {
                  "dt": 1700060800,
                  "main": {"temp": 20.5},
                  "weather": [{"id": 500, "main": "Rain", "description": "chuva leve", "icon": "10d"}],
                  "pop": 0.65
                }
              ],
              "city": {"name": "São Paulo", "country": "BR", "timezone": -10800}
            }
        """.trimIndent()
        val parsedForecast = json.decodeFromString<ForecastResponse>(forecastPayload)
        assertEquals(1, parsedForecast.list.size)
        assertEquals(0.65, parsedForecast.list.first().pop, 0.001)
    }

    @Test
    fun `thunderstorm simulation triggers lightning within 6 to 14 seconds and overcast desaturates day sky`() {
        val sim = AtmosphereSimulationState()
        var maxIntensityObserved = 0f
        repeat(450) { // 450 * 0.033s ~= 14.85s
            sim.step(
                dtSeconds = 0.033f,
                weatherId = 202,
                cloudCoveragePercent = 95,
                windSpeedMs = 11.0,
                windDeg = 270
            )
            if (sim.lightningIntensity > maxIntensityObserved) {
                maxIntensityObserved = sim.lightningIntensity
            }
        }
        assertTrue("Expected lightning flash within 15s", maxIntensityObserved > 0.5f)
        assertEquals(240, sim.rainCountFor(502))

        val sunrise = 1_700_038_800L
        val sunset = 1_700_082_000L
        val clearDay = WeatherSkyPalettes.compute(
            WeatherSnapshot(
                cityName = "SP",
                countryCode = "BR",
                latitude = 0.0,
                longitude = 0.0,
                weatherId = 800,
                weatherMain = "Clear",
                weatherDescription = "Céu limpo",
                iconCode = "01d",
                tempCelsius = 25.0,
                feelsLikeCelsius = 25.0,
                tempMinCelsius = 20.0,
                tempMaxCelsius = 28.0,
                humidityPercent = 50,
                windSpeedMs = 2.0,
                windDeg = 0,
                cloudCoveragePercent = 10,
                observationTimestampSec = sunrise + 7200L,
                sunriseTimestampSec = sunrise,
                sunsetTimestampSec = sunset,
                timezoneOffsetSec = -10_800,
                hourlyForecast = emptyList(),
                fetchedAtMillis = 0L
            ),
            sunrise + 7200L
        )
        val overcastDay = WeatherSkyPalettes.compute(
            WeatherSnapshot(
                cityName = "SP",
                countryCode = "BR",
                latitude = 0.0,
                longitude = 0.0,
                weatherId = 804,
                weatherMain = "Clouds",
                weatherDescription = "Nublado",
                iconCode = "04d",
                tempCelsius = 20.0,
                feelsLikeCelsius = 20.0,
                tempMinCelsius = 18.0,
                tempMaxCelsius = 22.0,
                humidityPercent = 80,
                windSpeedMs = 4.0,
                windDeg = 0,
                cloudCoveragePercent = 90,
                observationTimestampSec = sunrise + 7200L,
                sunriseTimestampSec = sunrise,
                sunsetTimestampSec = sunset,
                timezoneOffsetSec = -10_800,
                hourlyForecast = emptyList(),
                fetchedAtMillis = 0L
            ),
            sunrise + 7200L
        )
        assertTrue(clearDay.sunGlowFactor > 0.8f)
        assertEquals(0f, overcastDay.sunGlowFactor, 0.001f)
    }

    @Test
    fun `season calculation inverts properly between northern and southern hemispheres`() {
        // November 16, 2026 noon UTC
        val nov16EpochSec = 1_794_830_400L
        assertEquals(
            SeasonPtBr.AUTUMN,
            computeSeasonForLocation(nov16EpochSec, timezoneOffsetSec = 0, latitude = 40.71)
        )
        assertEquals(
            SeasonPtBr.SPRING,
            computeSeasonForLocation(nov16EpochSec, timezoneOffsetSec = -10_800, latitude = -23.55)
        )

        // July 15, 2026 noon UTC
        val jul15EpochSec = 1_784_116_800L
        assertEquals(
            SeasonPtBr.SUMMER,
            computeSeasonForLocation(jul15EpochSec, timezoneOffsetSec = 0, latitude = 48.85)
        )
        assertEquals(
            SeasonPtBr.WINTER,
            computeSeasonForLocation(jul15EpochSec, timezoneOffsetSec = -10_800, latitude = -34.60)
        )
    }

    @Test
    fun `ai scene prompt builder produces rich contextual prompt without text artifacts`() {
        val snapshot = WeatherSnapshot(
            cityName = "São Paulo",
            countryCode = "BR",
            latitude = -23.55,
            longitude = -46.63,
            weatherId = 201,
            weatherMain = "Thunderstorm",
            weatherDescription = "tempestade com chuva",
            iconCode = "11d",
            tempCelsius = 22.0,
            feelsLikeCelsius = 23.0,
            tempMinCelsius = 19.0,
            tempMaxCelsius = 25.0,
            humidityPercent = 88,
            windSpeedMs = 7.5,
            windDeg = 180,
            cloudCoveragePercent = 92,
            observationTimestampSec = 1_794_830_400L,
            sunriseTimestampSec = 1_794_810_000L,
            sunsetTimestampSec = 1_794_857_000L,
            timezoneOffsetSec = -10_800,
            hourlyForecast = emptyList(),
            fetchedAtMillis = 0L
        )

        val sceneKey = AiScenePromptBuilder.buildSceneKey(
            weather = snapshot,
            phase = SkyPhase.SUNSET,
            season = SeasonPtBr.SPRING,
            style = AiVisualStyle.CINEMATIC_PHOTO
        )
        assertEquals(
            "são paulo|br|SPRING|SUNSET|THUNDERSTORM|CINEMATIC_PHOTO|${AiScenePromptBuilder.SCENE_KEY_VERSION}",
            sceneKey
        )

        val prompt = AiScenePromptBuilder.buildPrompt(
            weather = snapshot,
            phase = SkyPhase.SUNSET,
            season = SeasonPtBr.SPRING,
            style = AiVisualStyle.CINEMATIC_PHOTO
        )
        assertTrue(prompt.startsWith(AiVisualStyle.CINEMATIC_PHOTO.promptDirective))
        assertTrue(prompt.contains("São Paulo, BR"))
        assertTrue(prompt.contains("spring"))
        assertTrue(prompt.contains("golden hour sunset"))
        assertTrue(prompt.contains("thunderstorm"))
        assertTrue(prompt.contains("Strictly NO text"))

        // Grounded reference photo prompt preserves authentic buildings & excludes signage
        val grounded = LocalPlaceGrounding(
            latitude = -23.55,
            longitude = -46.63,
            placeDisplayName = "Jardim Paulista, São Paulo, SP, Brazil",
            architecturalBrief = "Tree-lined residential avenues and modernist mid-rise facades along Paulista ridge.",
            referenceImagePath = "/tmp/paulista_ref.jpg"
        )
        val groundedPrompt = AiScenePromptBuilder.buildPrompt(
            weather = snapshot,
            phase = SkyPhase.SUNSET,
            season = SeasonPtBr.SPRING,
            style = AiVisualStyle.CINEMATIC_PHOTO,
            placeGrounding = grounded
        )
        assertTrue(groundedPrompt.contains("Jardim Paulista, São Paulo, SP, Brazil"))
        assertTrue(groundedPrompt.contains("Use the attached real photograph"))
        assertTrue(groundedPrompt.contains("Tree-lined residential avenues"))

        // Changing temperature, wind, humidity, or cloud % for the same weatherId must keep sceneKey stable
        val refreshedSameCondition = snapshot.copy(
            tempCelsius = 24.7,
            feelsLikeCelsius = 25.1,
            humidityPercent = 79,
            windSpeedMs = 4.2,
            cloudCoveragePercent = 70
        )
        val refreshedKey = AiScenePromptBuilder.buildSceneKey(
            weather = refreshedSameCondition,
            phase = SkyPhase.SUNSET,
            season = SeasonPtBr.SPRING,
            style = AiVisualStyle.CINEMATIC_PHOTO
        )
        assertEquals(sceneKey, refreshedKey)

        // Changing visual style must alter both sceneKey and leading medium directive
        val painterlyKey = AiScenePromptBuilder.buildSceneKey(
            weather = snapshot,
            phase = SkyPhase.SUNSET,
            season = SeasonPtBr.SPRING,
            style = AiVisualStyle.PAINTERLY_ATMOSPHERIC
        )
        assertFalse(sceneKey == painterlyKey)
        val painterlyPrompt = AiScenePromptBuilder.buildPrompt(
            weather = snapshot,
            phase = SkyPhase.SUNSET,
            season = SeasonPtBr.SPRING,
            style = AiVisualStyle.PAINTERLY_ATMOSPHERIC
        )
        assertTrue(painterlyPrompt.startsWith(AiVisualStyle.PAINTERLY_ATMOSPHERIC.promptDirective))
    }

    @Test
    fun `daily ai quota caps automatic generations at 30 per day while always allowing manual overrides and resetting next day`() {
        val dayOne = "2026-11-18"
        val dayTwo = "2026-11-19"
        var usage = AiDailyGenerationUsage(dateKey = dayOne, count = 0)

        repeat(29) {
            assertTrue(AiDailyQuotaPolicy.canGenerate(usage, isManualRequest = false, todayDateKey = dayOne))
            usage = AiDailyQuotaPolicy.recordGeneration(usage, todayDateKey = dayOne)
        }
        assertEquals(29, usage.count)
        assertTrue(AiDailyQuotaPolicy.canGenerate(usage, isManualRequest = false, todayDateKey = dayOne))

        // 30th generation hits daily auto cap
        usage = AiDailyQuotaPolicy.recordGeneration(usage, todayDateKey = dayOne)
        assertEquals(30, usage.count)
        assertFalse(AiDailyQuotaPolicy.canGenerate(usage, isManualRequest = false, todayDateKey = dayOne))

        // Manual requests still bypass the 30/day cap and increment today's total
        assertTrue(AiDailyQuotaPolicy.canGenerate(usage, isManualRequest = true, todayDateKey = dayOne))
        usage = AiDailyQuotaPolicy.recordGeneration(usage, todayDateKey = dayOne)
        assertEquals(31, usage.count)
        assertFalse(AiDailyQuotaPolicy.canGenerate(usage, isManualRequest = false, todayDateKey = dayOne))

        // Next calendar day automatically resets usage counter back to 0
        val normalizedNextDay = AiDailyQuotaPolicy.normalizedForDate(usage, todayDateKey = dayTwo)
        assertEquals(dayTwo, normalizedNextDay.dateKey)
        assertEquals(0, normalizedNextDay.count)
        assertTrue(AiDailyQuotaPolicy.canGenerate(usage, isManualRequest = false, todayDateKey = dayTwo))

        val nextDayRecorded = AiDailyQuotaPolicy.recordGeneration(usage, todayDateKey = dayTwo)
        assertEquals(dayTwo, nextDayRecorded.dateKey)
        assertEquals(1, nextDayRecorded.count)
    }

    @Test
    fun `bound widget config preserves defaults when deserializing legacy entries and supports custom styling`() {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
        val legacyJson = """[{"appWidgetId":42,"heightDp":240,"label":"Agenda"}]"""
        val decodedLegacy = json.decodeFromString<List<BoundWidgetConfig>>(legacyJson)
        assertEquals(1, decodedLegacy.size)
        val legacy = decodedLegacy.first()
        assertEquals(42, legacy.appWidgetId)
        assertEquals(240, legacy.heightDp)
        assertEquals(BoundWidgetConfig.DEFAULT_WIDTH_DP, legacy.widthDp)
        assertEquals(WidgetFrameStyle.GLASS_DARK, legacy.frameStyle)
        assertEquals(WidgetContentTint.ORIGINAL, legacy.contentTint)

        val custom = legacy.copy(
            xFraction = 0.25f,
            yFraction = 0.70f,
            widthDp = 420,
            frameStyle = WidgetFrameStyle.NEON_HUD,
            contentTint = WidgetContentTint.WARM_AMBER,
            stripInternalBackground = true,
            backgroundOpacity = 0.35f,
            cornerRadiusDp = 28,
            contentScale = 1.15f
        )
        val roundTripped = json.decodeFromString<BoundWidgetConfig>(
            json.encodeToString(BoundWidgetConfig.serializer(), custom)
        )
        assertEquals(custom, roundTripped)
    }

    @Test
    fun `localization switches cleanly between device English and Portuguese locales`() {
        val enIe = Locale("en", "IE")
        val ptBr = Locale("pt", "BR")

        assertEquals("en", openWeatherLangCode(enIe))
        assertEquals("pt_br", openWeatherLangCode(ptBr))

        assertEquals("W", formatWindCompass(270, enIe))
        assertEquals("O", formatWindCompass(270, ptBr))

        assertEquals("Settings", appStrings(enIe).settingsTitle)
        assertEquals("Configurações", appStrings(ptBr).settingsTitle)

        assertEquals("Spring", SeasonPtBr.SPRING.label(enIe))
        assertEquals("Primavera", SeasonPtBr.SPRING.label(ptBr))

        assertEquals("Cinematic Photography", AiVisualStyle.CINEMATIC_PHOTO.label(enIe))
        assertEquals("Fotografia Cinematográfica", AiVisualStyle.CINEMATIC_PHOTO.label(ptBr))

        assertEquals("Dark Glass", WidgetFrameStyle.GLASS_DARK.label(enIe))
        assertEquals("Vidro Escuro", WidgetFrameStyle.GLASS_DARK.label(ptBr))
    }

    @Test
    fun `rain per minute interpolation produces 60 accurate minute points from 15-min data and anchors 1h obs`() {
        val t0 = 1_794_845_700L
        val steps = listOf(
            Minutely15Point(timestampSec = t0, precipMm = 0.30, rainMm = 0.30, showersMm = 0.0, snowfallCm = 0.0),
            Minutely15Point(timestampSec = t0 + 900L, precipMm = 0.90, rainMm = 0.40, showersMm = 0.50, snowfallCm = 0.0),
            Minutely15Point(timestampSec = t0 + 1800L, precipMm = 1.50, rainMm = 1.50, showersMm = 0.0, snowfallCm = 0.60)
        )
        val curve = interpolateMinutelyCurve(steps = steps, nowEpochSec = t0, currentRain1hMm = 2.0)
        assertEquals(60, curve.size)
        // First minute is anchored against higher observed 1h rate (2.0 mm/h)
        assertEquals(2.0, curve[0].precipMmPerHour, 0.001)
        assertEquals(2.0 / 60.0, curve[0].mmPerMinute, 0.0005)
        // Halfway between t0 (0.30*4 = 1.2 mm/h) and t0+900s (0.90*4 = 3.6 mm/h) -> minute 7.5 (~2.4 mm/h)
        assertTrue(curve[15].precipMmPerHour > 3.5)
        assertTrue(curve[30].snowCmPerHour > 2.3)
    }

    @Test
    fun `moon phase, WMO mapping, Beaufort labels, and optional weather widget normalization behave accurately`() {
        // New moon reference epoch 947182440L
        val newMoon = computeMoonPhaseInfo(947_182_440L)
        assertEquals(0, newMoon.illuminationPercent)
        assertEquals("New Moon", newMoon.label(Locale.ENGLISH))

        // Full moon ~14.765 days later
        val fullMoon = computeMoonPhaseInfo(947_182_440L + (14.765 * 86_400.0).toLong())
        assertTrue(fullMoon.illuminationPercent >= 98)
        assertEquals("Full Moon", fullMoon.label(Locale.ENGLISH))
        assertEquals("Lua Cheia", fullMoon.label(Locale("pt", "BR")))

        assertEquals(800, wmoCodeToOpenWeatherId(0))
        assertEquals(602, wmoCodeToOpenWeatherId(75))
        assertEquals(201, wmoCodeToOpenWeatherId(95))
        assertEquals("Gale", formatBeaufortLabel(58.0, Locale.ENGLISH))
        assertEquals("Ventania", formatBeaufortLabel(58.0, Locale("pt", "BR")))

        // Normalization adds missing widget kinds & clamps out-of-range dimensions/coords
        val partial = listOf(
            WeatherWidgetConfig(
                kind = WeatherWidgetKind.RAIN_PER_MINUTE,
                enabled = true,
                widthDp = 9999,
                heightDp = 10,
                xFraction = 2.5f,
                yFraction = -1f
            )
        )
        val merged = WeatherWidgetDefaults.normalizeAndMerge(partial)
        assertEquals(WeatherWidgetKind.entries.size, merged.size)
        val rainCfg = merged.first { it.kind == WeatherWidgetKind.RAIN_PER_MINUTE }
        assertTrue(rainCfg.enabled)
        assertEquals(WeatherWidgetKind.RAIN_PER_MINUTE.maxWidthDp, rainCfg.widthDp)
        assertEquals(WeatherWidgetKind.RAIN_PER_MINUTE.minHeightDp, rainCfg.heightDp)
        assertEquals(1f, rainCfg.xFraction, 0.001f)
        assertEquals(0f, rainCfg.yFraction, 0.001f)
    }

    @Test
    fun `extended DTOs deserialize OpenWeather rain snow air pollution and OpenMeteo JSON cleanly`() {
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }
        val owWeatherWithSnowAndRain = """
            {
              "coord": {"lon": -6.26, "lat": 53.35},
              "weather": [{"id": 601, "main": "Snow", "description": "snow", "icon": "13d"}],
              "main": {"temp": -1.2, "feels_like": -5.0, "temp_min": -2.0, "temp_max": 0.5, "pressure": 998, "sea_level": 1002, "grnd_level": 995, "humidity": 90},
              "visibility": 4500,
              "wind": {"speed": 8.0, "deg": 310, "gust": 14.5},
              "clouds": {"all": 95},
              "rain": {"1h": 0.8},
              "snow": {"1h": 2.4, "3h": 5.2},
              "dt": 1794845671
            }
        """.trimIndent()
        val cw = json.decodeFromString<CurrentWeatherResponse>(owWeatherWithSnowAndRain)
        assertEquals(0.8, cw.rain?.oneHour ?: 0.0, 0.001)
        assertEquals(2.4, cw.snow?.oneHour ?: 0.0, 0.001)
        assertEquals(5.2, cw.snow?.threeHours ?: 0.0, 0.001)
        assertEquals(1002, cw.main.seaLevel)
        assertEquals(14.5, cw.wind.gust ?: 0.0, 0.001)

        val owAirPayload = """{"list":[{"main":{"aqi":2},"components":{"pm2_5":4.2,"pm10":8.9,"o3":61.0},"dt":1794845671}]}"""
        val owAir = json.decodeFromString<AirPollutionResponse>(owAirPayload)
        assertEquals(2, owAir.list.first().main.aqi)
        assertEquals(4.2, owAir.list.first().components.pm25 ?: 0.0, 0.001)

        val omPayload = """
            {
              "elevation": 11.0,
              "current": {"dew_point_2m": 0.8, "cape": 240.0, "uv_index": 3.4, "snow_depth": 0.12},
              "minutely_15": {"time": [1794845700], "precipitation": [0.4], "rain": [0.2], "showers": [0.2], "snowfall": [0.1], "freezing_level_height": [1250.0]}
            }
        """.trimIndent()
        val om = json.decodeFromString<OpenMeteoForecastResponse>(omPayload)
        assertEquals(11.0, om.elevation ?: 0.0, 0.001)
        assertEquals(0.12, om.current?.snowDepth ?: 0.0, 0.001)
        assertEquals(1250.0, om.minutely15?.freezingLevelHeight?.firstOrNull() ?: 0.0, 0.001)
    }

    @Test
    fun `local place grounding filters non-scenic Commons titles and formats Nominatim addresses`() {
        assertTrue(LocalPlaceGroundingService.isLikelyScenicCommonsTitle("File:The Step Inn, Stepaside.jpg"))
        assertFalse(LocalPlaceGroundingService.isLikelyScenicCommonsTitle("File:Historical Plaque on Wall.jpg"))
        assertFalse(LocalPlaceGroundingService.isLikelyScenicCommonsTitle("File:City Coat of Arms.png"))

        val grounding = LocalPlaceGrounding(
            latitude = 53.254,
            longitude = -6.208,
            placeDisplayName = "Stepaside, County Dublin, Ireland",
            architecturalBrief = "Irish village granite cottages"
        )
        assertTrue(grounding.coversLocation(53.2545, -6.2090))
        assertFalse(grounding.coversLocation(53.350, -6.260))

        val nomJson = Json.parseToJsonElement(
            """{"address":{"road":"Stepaside Park","village":"Stepaside","county":"County Dublin","country":"Ireland"}}"""
        ) as kotlinx.serialization.json.JsonObject
        assertEquals(
            "Stepaside Park, Stepaside, County Dublin, Ireland",
            LocalPlaceGroundingService.formatNominatimPlaceSummary(nomJson)
        )
    }

    @Test
    fun `drawer math evaluator, magnetic guide snapping, app categories, and workspace seeding work accurately`() {
        // Quick math evaluation (precedence, parentheses, negative numbers, non-math rejection)
        assertEquals("14", evaluateQuickMathExpression("2 + 3 * 4"))
        assertEquals("20", evaluateQuickMathExpression("(2 + 3) * 4"))
        assertEquals("3.5", evaluateQuickMathExpression("7 / 2"))
        assertEquals("-6", evaluateQuickMathExpression("-2 * 3"))
        assertNull(evaluateQuickMathExpression("1 / 0"))
        assertNull(evaluateQuickMathExpression("spotify"))
        assertNull(evaluateQuickMathExpression("123"))

        // Alignment guide snap takes precedence within tolerance; grid snap quantizes 0.025 steps otherwise
        val snappedToSibling = snapWithAlignmentGuides(
            rawX = 0.509f,
            rawY = 0.213f,
            siblingPoints = listOf(0.50f to 0.80f),
            enableGridSnap = true,
            enableGuides = true
        )
        assertEquals(0.50f, snappedToSibling.xFraction, 0.0001f)
        assertEquals(0.50f, snappedToSibling.guideXFraction ?: -1f, 0.0001f)
        assertNull(snappedToSibling.guideYFraction)
        assertEquals(0.20f, snappedToSibling.yFraction, 0.0001f)

        // Category classification
        assertEquals(AppCategory.COMMUNICATION, classifyAppCategory(-1, "com.whatsapp"))
        assertEquals(AppCategory.INTERNET, classifyAppCategory(-1, "com.android.chrome"))
        assertEquals(AppCategory.MEDIA, classifyAppCategory(-1, "com.spotify.music"))
        assertEquals(AppCategory.PRODUCTIVITY, classifyAppCategory(-1, "com.google.android.apps.docs"))
        assertEquals(AppCategory.SYSTEM, classifyAppCategory(-1, "com.android.settings"))
        assertEquals(AppCategory.UTILITIES, classifyAppCategory(-1, "com.example.customtool"))

        // Workspace seeding & normalization
        val sampleApps = listOf(
            LaunchableApp("com.android.chrome", "Main", "Chrome", null, AppCategory.INTERNET),
            LaunchableApp("com.spotify.music", "Main", "Spotify", null, AppCategory.MEDIA),
            LaunchableApp("com.whatsapp", "Main", "WhatsApp", null, AppCategory.COMMUNICATION),
            LaunchableApp("com.google.android.youtube", "Main", "YouTube", null, AppCategory.MEDIA),
            LaunchableApp("com.android.settings", "Main", "Settings", null, AppCategory.SYSTEM)
        )
        val seeded = DrawerWorkspaceDefaults.seedInitialWorkspace(sampleApps)
        assertEquals(2, seeded.pages.size)
        assertEquals("studio_main", seeded.activePageId)
        assertEquals(DrawerWorkspaceConfig.CURRENT_SCHEMA_VERSION, seeded.schemaVersion)
        assertEquals(5, seeded.pinnedFavorites.size)
        assertEquals(2, seeded.pages.first().commandWidgets.size)
        assertEquals(2, seeded.pages.first().weatherWidgets.size)
        assertEquals(6, seeded.pages[1].weatherWidgets.size)
        assertTrue(seeded.pages.first().apps.isNotEmpty())
        assertEquals(3, seeded.pages.first().folders.size)

        val tidiedStudio = DrawerWorkspaceDefaults.tidyPageLayout(seeded.pages.first())
        assertEquals(seeded.pages.first().apps.size, tidiedStudio.apps.size)
        assertEquals(0.325f, tidiedStudio.apps.first().xFraction, 0.001f)

        val invalidNormalized = DrawerWorkspaceDefaults.normalizeWorkspace(
            config = seeded.copy(
                activePageId = "non_existent",
                appearance = DrawerAppearanceConfig(
                    iconStyle = DrawerIconStyle.NEON_WIRE,
                    globalIconScale = 5.0f,
                    backdropDimOpacity = 0.05f
                )
            ),
            installedApps = sampleApps
        )
        assertEquals(seeded.pages.first().id, invalidNormalized.activePageId)
        assertEquals(1.35f, invalidNormalized.appearance.globalIconScale, 0.001f)
        assertEquals(0.35f, invalidNormalized.appearance.backdropDimOpacity, 0.001f)

        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val roundTrip = json.decodeFromString<DrawerWorkspaceConfig>(json.encodeToString(invalidNormalized))
        assertEquals(DrawerIconStyle.NEON_WIRE, roundTrip.appearance.iconStyle)
        assertEquals(invalidNormalized.pages.size, roundTrip.pages.size)

        // Legacy v2 workspace migrates non-destructively to clean v3 defaults without losing pages or pins
        val legacyV2 = seeded.copy(
            schemaVersion = 2,
            appearance = DrawerAppearanceConfig(
                viewMode = DrawerViewMode.SPATIAL_CANVAS,
                iconStyle = DrawerIconStyle.GLASS_SQUIRCLE
            )
        )
        val migratedV3 = DrawerWorkspaceDefaults.normalizeWorkspace(legacyV2, sampleApps)
        assertEquals(DrawerWorkspaceConfig.CURRENT_SCHEMA_VERSION, migratedV3.schemaVersion)
        assertEquals(DrawerViewMode.SMART_CATALOG, migratedV3.appearance.viewMode)
        assertEquals(DrawerIconStyle.PURE_MINIMAL, migratedV3.appearance.iconStyle)
        assertEquals(legacyV2.pages.size, migratedV3.pages.size)
        assertEquals(legacyV2.pinnedFavorites, migratedV3.pinnedFavorites)
    }

    @Test
    fun `ai backdrop cache reuses matching place and conditions for 15 days and evicts expired entries`() {
        val baseTime = 1_760_000_000_000L
        val fifteenDaysMs = 15L * 24L * 60L * 60L * 1000L
        assertEquals(fifteenDaysMs, AiSceneCachePolicy.CACHE_TTL_MILLIS)

        val clearDayEntry = AiBackdropMetadata(
            sceneKey = "stepaside|ie|AUTUMN|DAY|CLEAR|CINEMATIC_PHOTO|v3",
            promptUsed = "clear day prompt",
            contextSummaryPtBr = "Stepaside • Outono • Dia",
            filePath = "/cache/stepaside_day_clear.png",
            generatedAtMillis = baseTime,
            lastUsedAtMillis = baseTime,
            latitude = 53.254,
            longitude = -6.208
        )
        val rainNightEntry = AiBackdropMetadata(
            sceneKey = "stepaside|ie|AUTUMN|NIGHT|RAIN|CINEMATIC_PHOTO|v3",
            promptUsed = "rain night prompt",
            contextSummaryPtBr = "Stepaside • Outono • Noite",
            filePath = "/cache/stepaside_night_rain.png",
            generatedAtMillis = baseTime + 3_600_000L,
            lastUsedAtMillis = baseTime + 3_600_000L,
            latitude = 53.254,
            longitude = -6.208
        )
        val dublinDayClearEntry = AiBackdropMetadata(
            sceneKey = "dublin|ie|AUTUMN|DAY|CLEAR|CINEMATIC_PHOTO|v3",
            promptUsed = "dublin prompt",
            contextSummaryPtBr = "Dublin • Outono • Dia",
            filePath = "/cache/dublin_day_clear.png",
            generatedAtMillis = baseTime + 7_200_000L,
            lastUsedAtMillis = baseTime + 7_200_000L,
            latitude = 53.3498,
            longitude = -6.2603
        )

        val existingFiles = mutableSetOf(
            clearDayEntry.filePath,
            rainNightEntry.filePath,
            dublinDayClearEntry.filePath
        )

        // Adding a new weather/phase entry preserves prior distinct entries instead of deleting them
        val mergeResult = AiSceneCachePolicy.mergeAndPruneCache(
            entries = listOf(clearDayEntry, dublinDayClearEntry),
            incoming = rainNightEntry,
            nowMillis = baseTime + 10_800_000L,
            fileExists = { existingFiles.contains(it) }
        )
        assertEquals(3, mergeResult.retained.size)
        assertTrue(mergeResult.evictedFilePaths.isEmpty())

        // On day 14, returning to Stepaside Clear Day reuses the original cached image
        val day14 = baseTime + (14L * 24L * 60L * 60L * 1000L)
        val hitSamePlace = AiSceneCachePolicy.findReusableScene(
            entries = mergeResult.retained,
            targetSceneKey = clearDayEntry.sceneKey,
            latitude = 53.2542,
            longitude = -6.2078,
            nowMillis = day14,
            fileExists = { existingFiles.contains(it) }
        )
        assertEquals(clearDayEntry.filePath, hitSamePlace?.filePath)

        // Tight GPS station-name jitter (e.g. "sandyford|ie" at exact home coords) still hits Clear Day
        val hitStationJitter = AiSceneCachePolicy.findReusableScene(
            entries = mergeResult.retained,
            targetSceneKey = "sandyford|ie|AUTUMN|DAY|CLEAR|CINEMATIC_PHOTO|v3",
            latitude = 53.2545,
            longitude = -6.2082,
            nowMillis = day14,
            fileExists = { existingFiles.contains(it) }
        )
        assertEquals(clearDayEntry.filePath, hitStationJitter?.filePath)

        // Same city name far away (> 28 km, e.g. different Springfield) must NOT falsely hit
        val distantSpringfield = clearDayEntry.copy(
            sceneKey = "springfield|us|AUTUMN|DAY|CLEAR|CINEMATIC_PHOTO|v3",
            filePath = "/cache/springfield_il.png",
            latitude = 39.7817,
            longitude = -89.6501
        )
        existingFiles += distantSpringfield.filePath
        val noCrossStateHit = AiSceneCachePolicy.findReusableScene(
            entries = listOf(distantSpringfield),
            targetSceneKey = "springfield|us|AUTUMN|DAY|CLEAR|CINEMATIC_PHOTO|v3",
            latitude = 42.1015,
            longitude = -72.5898,
            nowMillis = day14,
            fileExists = { existingFiles.contains(it) }
        )
        assertNull(noCrossStateHit)

        // Just before 15 days expires: still valid; 1ms past 15 days: expired & evicted
        assertTrue(AiSceneCachePolicy.isWithinTtl(baseTime, baseTime + fifteenDaysMs))
        assertFalse(AiSceneCachePolicy.isWithinTtl(baseTime, baseTime + fifteenDaysMs + 1L))

        val after15DaysForFirst = baseTime + fifteenDaysMs + 10_000L
        val prunedAfterExpiry = AiSceneCachePolicy.pruneExpired(
            entries = mergeResult.retained,
            nowMillis = after15DaysForFirst,
            fileExists = { existingFiles.contains(it) }
        )
        assertFalse(prunedAfterExpiry.retained.any { it.filePath == clearDayEntry.filePath })
        assertTrue(prunedAfterExpiry.evictedFilePaths.contains(clearDayEntry.filePath))
        // Newer entries generated later remain valid until their own 15-day TTL expires
        assertTrue(prunedAfterExpiry.retained.any { it.filePath == rainNightEntry.filePath })
    }

    @Test
    fun `extended creative visual styles include rubber hose, tarsila, abstract art and generate unique prompts`() {
        assertEquals(15, AiVisualStyle.entries.size)

        val en = Locale.ENGLISH
        val pt = Locale("pt", "BR")
        AiVisualStyle.entries.forEach { style ->
            assertTrue(style.label(en).isNotBlank())
            assertTrue(style.label(pt).isNotBlank())
            assertTrue(style.tagline(en).isNotBlank())
            assertTrue(style.tagline(pt).isNotBlank())
            assertTrue(style.promptDirective.startsWith("Medium:"))
        }

        val rubberPrompt = AiVisualStyle.RUBBER_HOSE.promptDirective
        val tarsilaPrompt = AiVisualStyle.TARSILA_MODERNISM.promptDirective
        val cubistPrompt = AiVisualStyle.ABSTRACT_CUBISM.promptDirective
        val abstractExpPrompt = AiVisualStyle.ABSTRACT_EXPRESSIONISM.promptDirective
        val pixelPrompt = AiVisualStyle.PIXEL_ART.promptDirective

        assertTrue(rubberPrompt.contains("rubber-hose", ignoreCase = true))
        assertTrue(tarsilaPrompt.contains("Tarsila do Amaral"))
        assertTrue(cubistPrompt.contains("cubism", ignoreCase = true))
        assertTrue(abstractExpPrompt.contains("abstract expressionist", ignoreCase = true))
        assertTrue(pixelPrompt.contains("16-bit pixel art", ignoreCase = true))

        val weather = WeatherSnapshot(
            cityName = "Stepaside",
            countryCode = "IE",
            latitude = 53.254,
            longitude = -6.208,
            weatherId = 500,
            weatherMain = "Rain",
            weatherDescription = "light rain",
            iconCode = "10d",
            tempCelsius = 8.0,
            feelsLikeCelsius = 5.0,
            tempMinCelsius = 5.0,
            tempMaxCelsius = 10.0,
            humidityPercent = 85,
            pressureHpa = 1010,
            visibilityMeters = 9000,
            windSpeedMs = 4.0,
            windDeg = 180,
            cloudCoveragePercent = 60,
            observationTimestampSec = 1_760_020_000L,
            sunriseTimestampSec = 1_760_000_000L,
            sunsetTimestampSec = 1_760_040_000L,
            timezoneOffsetSec = 0,
            hourlyForecast = emptyList(),
            fetchedAtMillis = 0L
        )

        val keys = AiVisualStyle.entries.map { style ->
            AiScenePromptBuilder.buildSceneKey(
                weather = weather,
                phase = SkyPhase.DAY,
                season = SeasonPtBr.AUTUMN,
                style = style
            )
        }.toSet()
        assertEquals(AiVisualStyle.entries.size, keys.size)

        val sampleTarsilaPrompt = AiScenePromptBuilder.buildPrompt(
            weather = weather,
            phase = SkyPhase.DAY,
            season = SeasonPtBr.AUTUMN,
            style = AiVisualStyle.TARSILA_MODERNISM
        )
        assertTrue(sampleTarsilaPrompt.startsWith(tarsilaPrompt))
        assertTrue(sampleTarsilaPrompt.contains("Strictly NO text"))
    }

    @Test
    fun `multi-landmark grounding pool rotates across varied local views and deduplicates Commons subjects`() {
        assertEquals(
            LocalPlaceGroundingService.commonsSubjectKey("File:The Step Inn, Stepaside - geograph.org.uk - 541150.jpg"),
            LocalPlaceGroundingService.commonsSubjectKey("File:The Step Inn, Stepaside - geograph.org.uk - 999999.jpg")
        )
        assertFalse(
            LocalPlaceGroundingService.commonsSubjectKey("File:The Step Inn, Stepaside - geograph.org.uk - 541150.jpg") ==
                LocalPlaceGroundingService.commonsSubjectKey("File:Kilgobbin Cross, Stepaside - geograph.org.uk - 541155.jpg")
        )

        val ref0 = LocalPlaceReference("/pool/ref_0.jpg", "File:The Step Inn.jpg", "Stone village pub facade")
        val ref1 = LocalPlaceReference("/pool/ref_1.jpg", "File:Kilgobbin Cross.jpg", "Ancient granite high cross & church")
        val ref2 = LocalPlaceReference("/pool/ref_2.jpg", "File:Three Rock Mountain.jpg", "Dublin mountain heather trail")
        val existing = setOf(ref0.imagePath, ref1.imagePath, ref2.imagePath)

        val grounding = LocalPlaceGrounding(
            latitude = 53.254,
            longitude = -6.208,
            placeDisplayName = "Stepaside, Dublin, Ireland",
            architecturalBrief = "Default village brief",
            referenceImagePath = ref0.imagePath,
            referencePool = listOf(ref0, ref1, ref2),
            schemaVersion = LocalPlaceGrounding.CURRENT_SCHEMA_VERSION
        )
        assertEquals(3, grounding.effectivePool { existing.contains(it) }.size)

        // With ref0 already used twice, ref1 used once, and ref2 unused, ref2 is chosen
        val recentScenes = listOf(
            AiBackdropMetadata("k1", "p", "s", "/b/1.png", 100L, referenceImageUsed = ref0.imagePath),
            AiBackdropMetadata("k2", "p", "s", "/b/2.png", 200L, referenceImageUsed = ref1.imagePath),
            AiBackdropMetadata("k3", "p", "s", "/b/3.png", 300L, referenceImageUsed = ref0.imagePath)
        )
        val firstPick = AiSceneCachePolicy.selectNextLandmarkReference(
            pool = grounding.effectivePool { existing.contains(it) },
            recentScenes = recentScenes,
            avoidImagePath = ref0.imagePath
        )
        assertEquals(ref2.imagePath, firstPick?.imagePath)

        // Avoid repeating immediately previous landmark even if least-used tie occurs
        val secondPick = AiSceneCachePolicy.selectNextLandmarkReference(
            pool = listOf(ref0, ref1),
            recentScenes = emptyList(),
            avoidImagePath = ref0.imagePath
        )
        assertEquals(ref1.imagePath, secondPick?.imagePath)

        val hydrated = grounding.withSelectedReference(ref1)
        assertEquals(ref1.imagePath, hydrated.referenceImagePath)
        assertEquals(ref1.architecturalBrief, hydrated.architecturalBrief)
    }

    @Test
    fun `expanded rain per minute summary detects peaks, accumulation, easing windows, and tiers accurately`() {
        val sampleCurve = (0 until 60).map { minute ->
            val mmHr = when {
                minute == 18 -> 6.0
                minute < 30 -> 1.8
                else -> 0.0
            }
            com.ambient.weatherlauncher.data.model.MinutelyPrecipPoint(
                minuteOffset = minute,
                timestampSec = 1_760_000_000L + minute * 60L,
                precipMmPerHour = mmHr,
                mmPerMinute = mmHr / 60.0,
                snowCmPerHour = 0.0
            )
        }

        val summary = WeatherWidgetExpandedLogic.summarizeRainHour(sampleCurve, rain1hMm = 1.5)
        assertEquals(18, summary.peakMinuteOffset)
        assertEquals(6.0, summary.peakMmPerHour, 0.001)
        assertEquals(0.1, summary.peakMmPerMin, 0.0001)
        assertEquals(30, summary.wetMinutesCount)
        assertEquals(0, summary.firstWetMinuteOffset)
        assertEquals(29, summary.lastWetMinuteOffset)
        assertEquals(RainIntensityTier.MODERATE, summary.intensity)
        assertTrue(summary.windowSummary(Locale.ENGLISH).contains("tapers off around +30m"))
        assertTrue(summary.windowSummary(Locale("pt", "BR")).contains("+30 min"))
        assertEquals((29 * 1.8 + 6.0) / 60.0, summary.total60mMm, 0.001)

        // Dry hour falls back cleanly
        val drySummary = WeatherWidgetExpandedLogic.summarizeRainHour(emptyList(), rain1hMm = 0.0)
        assertEquals(RainIntensityTier.DRY, drySummary.intensity)
        assertEquals(0.0, drySummary.total60mMm, 0.001)

        // Barometric and dew-point comfort helpers
        assertTrue(WeatherWidgetExpandedLogic.classifyBarometricRegime(995, pt = false).contains("Low"))
        assertTrue(WeatherWidgetExpandedLogic.classifyDewPointComfort(22.0, pt = true).contains("Abafado"))
    }

    @Test
    fun `forced regeneration avoids repeated photo titles across cache rebuilds and excludes snapshots`() {
        assertFalse(LocalPlaceGroundingService.isLikelyScenicCommonsTitle("File:We drank a lot of Whiskey.jpg"))

        val rebuiltPool = listOf(
            LocalPlaceReference("/pool/new_ref_0.jpg", "Jameson's Offices in Bow Street", "Brick distillery offices"),
            LocalPlaceReference("/pool/new_ref_1.jpg", "Four Courts", "Grand classical riverfront facade"),
            LocalPlaceReference("/pool/new_ref_2.jpg", "Father Mathew Bridge", "Stone bridge over the Liffey")
        )
        val recentWithOldPaths = listOf(
            AiBackdropMetadata(
                sceneKey = "dublin|ie|AUTUMN|DAWN|CLEAR|CINEMATIC_PHOTO|v3",
                promptUsed = "p",
                contextSummaryPtBr = "s",
                filePath = "/b/old.png",
                generatedAtMillis = 500L,
                referenceImageUsed = "/pool/legacy_ref_0.jpg",
                referencePhotoTitleUsed = "Jameson's Offices in Bow Street"
            )
        )

        val picked = AiSceneCachePolicy.selectNextLandmarkReference(
            pool = rebuiltPool,
            recentScenes = recentWithOldPaths,
            avoidImagePath = "/pool/legacy_ref_0.jpg",
            avoidPhotoTitle = "Jameson's Offices in Bow Street"
        )
        assertEquals("Four Courts", picked?.photoTitle)
    }

    @Test
    fun `scene key stays stable across cloud and rain sub-tiers and suburban jitter, changing only on weather condition or period of day`() {
        val baseWeather = WeatherSnapshot(
            cityName = "Stepaside",
            countryCode = "IE",
            latitude = 53.2541,
            longitude = -6.2088,
            weatherId = 802,
            weatherMain = "Clouds",
            weatherDescription = "scattered clouds",
            iconCode = "03d",
            tempCelsius = 10.0,
            feelsLikeCelsius = 7.0,
            tempMinCelsius = 8.0,
            tempMaxCelsius = 11.0,
            humidityPercent = 84,
            windSpeedMs = 6.2,
            windDeg = 220,
            cloudCoveragePercent = 40,
            observationTimestampSec = 1_794_995_000L,
            sunriseTimestampSec = 1_794_988_620L,
            sunsetTimestampSec = 1_795_019_100L,
            timezoneOffsetSec = 0,
            hourlyForecast = emptyList(),
            fetchedAtMillis = 0L
        )

        val fewCloudsKey = AiScenePromptBuilder.buildSceneKey(
            baseWeather.copy(weatherId = 801, cloudCoveragePercent = 20),
            SkyPhase.DAY,
            SeasonPtBr.AUTUMN,
            AiVisualStyle.CINEMATIC_PHOTO
        )
        val scatteredKey = AiScenePromptBuilder.buildSceneKey(
            baseWeather.copy(weatherId = 802, cloudCoveragePercent = 45),
            SkyPhase.DAY,
            SeasonPtBr.AUTUMN,
            AiVisualStyle.CINEMATIC_PHOTO
        )
        val brokenKey = AiScenePromptBuilder.buildSceneKey(
            baseWeather.copy(weatherId = 803, cloudCoveragePercent = 75),
            SkyPhase.DAY,
            SeasonPtBr.AUTUMN,
            AiVisualStyle.CINEMATIC_PHOTO
        )
        val overcastKey = AiScenePromptBuilder.buildSceneKey(
            baseWeather.copy(weatherId = 804, cloudCoveragePercent = 95),
            SkyPhase.DAY,
            SeasonPtBr.AUTUMN,
            AiVisualStyle.CINEMATIC_PHOTO
        )
        assertEquals(fewCloudsKey, scatteredKey)
        assertEquals(scatteredKey, brokenKey)
        assertEquals(brokenKey, overcastKey)

        val drizzleKey = AiScenePromptBuilder.buildSceneKey(
            baseWeather.copy(weatherId = 300),
            SkyPhase.DAY,
            SeasonPtBr.AUTUMN,
            AiVisualStyle.CINEMATIC_PHOTO
        )
        val lightRainKey = AiScenePromptBuilder.buildSceneKey(
            baseWeather.copy(weatherId = 500),
            SkyPhase.DAY,
            SeasonPtBr.AUTUMN,
            AiVisualStyle.CINEMATIC_PHOTO
        )
        val heavyRainKey = AiScenePromptBuilder.buildSceneKey(
            baseWeather.copy(weatherId = 502),
            SkyPhase.DAY,
            SeasonPtBr.AUTUMN,
            AiVisualStyle.CINEMATIC_PHOTO
        )
        assertEquals(drizzleKey, lightRainKey)
        assertEquals(lightRainKey, heavyRainKey)

        val clearKey = AiScenePromptBuilder.buildSceneKey(
            baseWeather.copy(weatherId = 800, cloudCoveragePercent = 0),
            SkyPhase.DAY,
            SeasonPtBr.AUTUMN,
            AiVisualStyle.CINEMATIC_PHOTO
        )
        val sunsetKey = AiScenePromptBuilder.buildSceneKey(
            baseWeather.copy(weatherId = 803),
            SkyPhase.SUNSET,
            SeasonPtBr.AUTUMN,
            AiVisualStyle.CINEMATIC_PHOTO
        )
        assertFalse(brokenKey == clearKey)
        assertFalse(brokenKey == lightRainKey)
        assertFalse(brokenKey == sunsetKey)

        val now = 1_794_995_704_662L
        val legacyOvercastEntry = AiBackdropMetadata(
            sceneKey = "stepaside|ie|AUTUMN|DAY|OVERCAST|CINEMATIC_PHOTO|v3",
            promptUsed = "p",
            contextSummaryPtBr = "s",
            filePath = "/cache/step_inn.png",
            generatedAtMillis = now - 60_000L,
            latitude = 53.2541,
            longitude = -6.2088
        )
        assertTrue(
            AiSceneCachePolicy.matchesScene(
                entry = legacyOvercastEntry,
                targetSceneKey = scatteredKey,
                latitude = 53.2541,
                longitude = -6.2088,
                nowMillis = now
            )
        )
        assertTrue(
            AiSceneCachePolicy.matchesScene(
                entry = legacyOvercastEntry,
                targetSceneKey = "sandyford|ie|AUTUMN|DAY|CLOUDY|CINEMATIC_PHOTO|v3",
                latitude = 53.2750,
                longitude = -6.2240,
                nowMillis = now
            )
        )
        val reusable = AiSceneCachePolicy.findReusableScene(
            entries = listOf(legacyOvercastEntry),
            targetSceneKey = scatteredKey,
            latitude = 53.2541,
            longitude = -6.2088,
            nowMillis = now,
            fileExists = { it == "/cache/step_inn.png" }
        )
        assertEquals("/cache/step_inn.png", reusable?.filePath)
    }

    @Test
    fun `responsive breakpoints switch cleanly between tablet freeform, phone portrait, phone landscape and tablet portrait`() {
        // Tablet landscape keeps freeform desktop-style canvas
        assertTrue(shouldUseFreeformDashboard(widthDp = 1152f, heightDp = 720f))

        // Phone portrait & phone landscape & tablet portrait use adaptive scrollable feed
        assertFalse(shouldUseFreeformDashboard(widthDp = 390f, heightDp = 844f))
        assertFalse(shouldUseFreeformDashboard(widthDp = 844f, heightDp = 390f))
        assertFalse(shouldUseFreeformDashboard(widthDp = 768f, heightDp = 1024f))

        assertEquals(1, adaptiveColumnCount(390f))
        assertEquals(2, adaptiveColumnCount(844f))
        assertEquals(2, adaptiveColumnCount(768f))

        WeatherWidgetKind.entries.forEach { kind ->
            if (kind.isMiniSystemWidget) {
                assertTrue(adaptiveCardHeightDp(kind, singleColumn = true) in 76..120)
                assertTrue(adaptiveCardHeightDp(kind, singleColumn = false) in 76..120)
                assertTrue(mobileWeatherMinWidthDp(kind) in 76..175)
                assertTrue(mobileWeatherMinHeightDp(kind) in 52..120)
            } else if (kind == WeatherWidgetKind.ANDROID_STATUS_BAR) {
                assertTrue(adaptiveCardHeightDp(kind, singleColumn = true) in 46..120)
                assertTrue(adaptiveCardHeightDp(kind, singleColumn = false) in 46..120)
                assertEquals(130, mobileWeatherMinWidthDp(kind))
                assertEquals(46, mobileWeatherMinHeightDp(kind))
            } else {
                assertTrue(adaptiveCardHeightDp(kind, singleColumn = true) in 120..300)
                assertTrue(adaptiveCardHeightDp(kind, singleColumn = false) in 120..300)
                assertTrue(mobileWeatherMinWidthDp(kind) in 96..155)
                assertTrue(mobileWeatherMinHeightDp(kind) in 58..120)
            }
        }
    }

    @Test
    fun `mobile freeform plan supports portrait and landscape horizontal resizing, separate orientation layouts, and shortcut coordinates`() {
        val portraitWidgets = WeatherWidgetDefaults.defaultWidgets()
        val shortcuts = listOf(
            HomeAppShortcut(id = "s1", packageName = "com.whatsapp", activityName = ".Home"),
            HomeAppShortcut(id = "s2", packageName = "com.spotify.music", activityName = ".Main")
        )

        // Fresh Portrait defaults stack cleanly in 1 column with shortcuts placed right below hero cards
        val portraitPlan = resolveMobileFreeformPlan(
            weatherWidgets = portraitWidgets,
            boundWidgets = emptyList(),
            homeShortcuts = shortcuts,
            canvasWidthDp = 390f,
            viewportHeightDp = 760f,
            isLandscape = false,
            isEditMode = false
        )
        assertTrue(portraitPlan.weatherItems.isNotEmpty())
        assertEquals(390, portraitPlan.weatherItems.first().layout.widthDp)
        assertEquals(2, portraitPlan.shortcutItems.size)
        val clockPortrait = portraitPlan.weatherItems.first { it.config.kind == WeatherWidgetKind.CLOCK_DATE }.layout
        val currentPortrait = portraitPlan.weatherItems.first { it.config.kind == WeatherWidgetKind.CURRENT_WEATHER }.layout
        assertTrue(portraitPlan.shortcutItems.first().point.yDp >= currentPortrait.yDp + currentPortrait.heightDp)

        // Fresh Landscape defaults arrange widgets into 2 horizontal columns
        val landscapePlan = resolveMobileFreeformPlan(
            weatherWidgets = portraitWidgets,
            boundWidgets = emptyList(),
            homeShortcuts = shortcuts,
            canvasWidthDp = 820f,
            viewportHeightDp = 360f,
            isLandscape = true,
            isEditMode = false
        )
        val clockLand = landscapePlan.weatherItems.first { it.config.kind == WeatherWidgetKind.CLOCK_DATE }.layout
        val currentLand = landscapePlan.weatherItems.first { it.config.kind == WeatherWidgetKind.CURRENT_WEATHER }.layout
        assertEquals(0f, clockLand.xFraction, 0.01f)
        assertEquals(1f, currentLand.xFraction, 0.01f)
        assertTrue(clockLand.widthDp <= 410)

        // Custom portrait side-by-side horizontal resize stays separate from landscape & clamps bounds
        val customClock = WeatherWidgetKind.CLOCK_DATE.toDefaultConfig().copy(
            enabled = true,
            mobilePortrait = MobileWidgetLayout(xFraction = -0.2f, yDp = 0f, widthDp = 185, heightDp = 120),
            mobileLandscape = MobileWidgetLayout(xFraction = 0.5f, yDp = 16f, widthDp = 320, heightDp = 150)
        )
        val customWeather = WeatherWidgetKind.CURRENT_WEATHER.toDefaultConfig().copy(
            enabled = true,
            mobilePortrait = MobileWidgetLayout(xFraction = 1f, yDp = 0f, widthDp = 185, heightDp = 140)
        )
        val newBound = BoundWidgetConfig(appWidgetId = 9, heightDp = 210)
        val customPortraitShortcut = shortcuts.first().copy(
            mobilePortrait = HomeShortcutPoint(xFraction = 0.72f, yDp = 260f),
            mobileLandscape = HomeShortcutPoint(xFraction = 0.15f, yDp = 210f)
        )

        val resolvedCustomPortrait = resolveMobileFreeformPlan(
            weatherWidgets = listOf(customClock, customWeather),
            boundWidgets = listOf(newBound),
            homeShortcuts = listOf(customPortraitShortcut),
            canvasWidthDp = 390f,
            viewportHeightDp = 760f,
            isLandscape = false,
            isEditMode = true
        )
        val resolvedClockP = resolvedCustomPortrait.weatherItems.first { it.config.kind == WeatherWidgetKind.CLOCK_DATE }.layout
        assertEquals(0f, resolvedClockP.xFraction, 0.001f)
        assertEquals(185, resolvedClockP.widthDp)
        val resolvedBoundP = resolvedCustomPortrait.boundItems.single().layout
        assertTrue(resolvedBoundP.yDp >= 140f)
        assertEquals(0.72f, resolvedCustomPortrait.shortcutItems.single().point.xFraction, 0.001f)
        assertEquals(260f, resolvedCustomPortrait.shortcutItems.single().point.yDp, 0.001f)
        assertTrue(resolvedCustomPortrait.canvasHeightDp >= 760f)

        val resolvedCustomLandscape = resolveMobileFreeformPlan(
            weatherWidgets = listOf(customClock, customWeather),
            boundWidgets = listOf(newBound),
            homeShortcuts = listOf(customPortraitShortcut),
            canvasWidthDp = 820f,
            viewportHeightDp = 360f,
            isLandscape = true,
            isEditMode = false
        )
        val resolvedClockL = resolvedCustomLandscape.weatherItems.first { it.config.kind == WeatherWidgetKind.CLOCK_DATE }.layout
        assertEquals(0.5f, resolvedClockL.xFraction, 0.001f)
        assertEquals(320, resolvedClockL.widthDp)
        assertEquals(0.15f, resolvedCustomLandscape.shortcutItems.single().point.xFraction, 0.001f)

        // Serialization round-trip preserves portrait & landscape coordinates
        val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        val roundTrip = json.decodeFromString<HomeAppShortcut>(json.encodeToString(customPortraitShortcut))
        assertEquals(customPortraitShortcut, roundTrip)
        assertEquals("com.whatsapp/.Home", roundTrip.stableAppKey)
        assertEquals(
            adaptiveCardHeightDp(WeatherWidgetKind.CLOCK_DATE, singleColumn = true),
            clockPortrait.heightDp
        )
        assertEquals(WeatherWidgetKind.CLOCK_DATE.toDefaultConfig().heightDp, customClock.heightDp)
    }

    @Test
    fun `lock screen wallpaper cropping, overlay placement, sync signatures, and settings defaults behave accurately`() {
        // Landscape source image -> Portrait Pixel lock screen crops centered horizontally
        val portraitCrop = computeCenterCropBounds(srcW = 1536, srcH = 1024, dstW = 1080, dstH = 2410)
        assertEquals(0, portraitCrop.top)
        assertEquals(1024, portraitCrop.bottom)
        assertTrue(portraitCrop.left > 0)
        assertTrue(abs(portraitCrop.left - (1536 - portraitCrop.right)) <= 1)

        // Portrait source -> Landscape tablet crops vertically
        val landscapeCrop = computeCenterCropBounds(srcW = 1024, srcH = 1536, dstW = 2304, dstH = 1440)
        assertEquals(0, landscapeCrop.left)
        assertEquals(1024, landscapeCrop.right)
        assertTrue(landscapeCrop.top > 0)

        // Pixel portrait pill keeps clear of clock/notifications (<42%) and fingerprint sensor (~72%)
        val pixelPill = computeLockScreenOverlayLayout(widthPx = 1080, heightPx = 2410, density = 2.625f)
        assertTrue(pixelPill.top >= 2410f * 0.44f)
        assertTrue(pixelPill.bottom <= 2410f * 0.65f)
        assertEquals(pixelPill.left, 1080f - pixelPill.right, 1f)

        // Tablet landscape pill sits bottom-left comfortably clear of bottom shortcuts
        val tabletPill = computeLockScreenOverlayLayout(widthPx = 2304, heightPx = 1440, density = 1.5f)
        assertEquals(54f, tabletPill.left, 0.5f)
        assertEquals(1440f - 102f, tabletPill.bottom, 0.5f)

        val sunrise = 1_700_038_800L // 06:00 local (-3h)
        val sunset = 1_700_082_000L  // 18:00 local (-3h)
        val weather = WeatherSnapshot(
            cityName = "Stepaside",
            countryCode = "IE",
            latitude = 53.25,
            longitude = -6.21,
            weatherId = 500,
            weatherMain = "Rain",
            weatherDescription = "light rain",
            iconCode = "10d",
            tempCelsius = 11.2,
            feelsLikeCelsius = 9.4,
            tempMinCelsius = 6.1,
            tempMaxCelsius = 11.8,
            humidityPercent = 82,
            windSpeedMs = 4.0,
            windDeg = 210,
            cloudCoveragePercent = 85,
            observationTimestampSec = sunrise + 7200L,
            sunriseTimestampSec = sunrise,
            sunsetTimestampSec = sunset,
            timezoneOffsetSec = -10_800,
            hourlyForecast = listOf(
                HourlyForecastPoint(
                    timestampSec = sunrise + 10_800L,
                    tempCelsius = 10.0,
                    weatherId = 500,
                    iconCode = "10d",
                    description = "light rain",
                    precipitationProbability = 0.65
                )
            ),
            fetchedAtMillis = 0L
        )
        val summaryEn = buildLockScreenWeatherSummary(weather, Locale.US)
        assertEquals("11°", summaryEn.tempText)
        assertEquals("Light rain", summaryEn.conditionText)
        assertTrue(summaryEn.metaText.contains("Stepaside"))
        assertTrue(summaryEn.metaText.contains("65%"))

        val sig1 = buildLockWallpaperSyncSignature("/tmp/scene.png", 100L, weather, true, 1080, 2410, "en-US")
        val sigTinyTempShift = buildLockWallpaperSyncSignature(
            "/tmp/scene.png",
            100L,
            weather.copy(tempCelsius = 11.4),
            true,
            1080,
            2410,
            "en-US"
        )
        val sigWholeDegreeShift = buildLockWallpaperSyncSignature(
            "/tmp/scene.png",
            100L,
            weather.copy(tempCelsius = 12.1),
            true,
            1080,
            2410,
            "en-US"
        )
        val sigNoOverlay = buildLockWallpaperSyncSignature("/tmp/scene.png", 100L, weather, false, 1080, 2410, "en-US")
        val sigNoOverlayTempShift = buildLockWallpaperSyncSignature(
            "/tmp/scene.png",
            100L,
            weather.copy(tempCelsius = 18.0),
            false,
            1080,
            2410,
            "en-US"
        )
        assertEquals(sig1, sigTinyTempShift)
        assertFalse(sig1 == sigWholeDegreeShift)
        assertEquals(sigNoOverlay, sigNoOverlayTempShift)

        // Quiet overcast AI scene pauses live wallpaper loop; rainy scene keeps animating
        val overcastWeather = weather.copy(weatherId = 804, weatherMain = "Clouds", weatherDescription = "overcast", cloudCoveragePercent = 85)
        val dayOvercastPalette = WeatherSkyPalettes.compute(overcastWeather, sunrise + 10_800L)
        assertFalse(hasContinuousWeatherAnimation(overcastWeather, dayOvercastPalette, hasAiImage = true))
        assertTrue(hasContinuousWeatherAnimation(weather, dayOvercastPalette, hasAiImage = true))

        // Backward-compatible LauncherSettings defaults
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val legacy = json.decodeFromString<LauncherSettings>("""{"use24HourClock":false}""")
        assertTrue(legacy.autoSyncLockScreenWallpaper)
        assertTrue(legacy.lockScreenShowWeatherOverlay)
        assertFalse(legacy.use24HourClock)
    }

    @Test
    fun `clock font fitting preserves full size until horizontal bounds require scaling down`() {
        // Suppose measured clock width at fontSize S is ~2.55 * S (e.g. "14:00" thin tnum at density 1)
        val measureClockPx: (Float) -> Int = { sp -> (sp * 2.55f).roundToInt() }

        // Wide & half-width portrait cards keep full height-driven size unchanged (58sp * 2.55 = 148px <= 166px)
        assertEquals(58f, fitMaxClockFontSp(desiredSp = 58f, minSp = 24f, maxWidthPx = 368f, measureWidthPx = measureClockPx), 0.01f)
        assertEquals(58f, fitMaxClockFontSp(desiredSp = 58f, minSp = 24f, maxWidthPx = 166f, measureWidthPx = measureClockPx), 0.01f)

        // When resized narrower (e.g. 116px wide), maximizes font right up to width budget (~45.5sp) without clipping
        val narrowFit = fitMaxClockFontSp(desiredSp = 58f, minSp = 24f, maxWidthPx = 116f, measureWidthPx = measureClockPx)
        assertTrue(narrowFit in 44f..46f)
        assertTrue(measureClockPx(narrowFit) <= 116)

        // Respects minSp floor on tiny widths
        assertEquals(24f, fitMaxClockFontSp(desiredSp = 58f, minSp = 24f, maxWidthPx = 40f, measureWidthPx = measureClockPx), 0.01f)
    }

    @Test
    fun `home widget move and resize magnetic alignment guides snap to sibling edges, gaps, and matching dimensions`() {
        val topLeftSibling = HomeLayoutRectDp(
            key = "clock",
            leftDp = 0f,
            topDp = 0f,
            widthDp = 185f,
            heightDp = 132f
        )
        val rightSibling = HomeLayoutRectDp(
            key = "weather",
            leftDp = 195f,
            topDp = 0f,
            widthDp = 197f,
            heightDp = 156f
        )
        val siblings = listOf(topLeftSibling, rightSibling)

        // Move snaps side-by-side (10dp gutter right of clock = 195dp) and aligns top to 0dp
        val moveGapSnap = snapWidgetMoveDp(
            rawLeftDp = 191f,
            rawTopDp = 5f,
            widthDp = 185f,
            heightDp = 132f,
            containerWidthDp = 392f,
            containerHeightDp = 900f,
            siblings = siblings
        )
        assertEquals(195f, moveGapSnap.leftDp, 0.01f)
        assertEquals(0f, moveGapSnap.topDp, 0.01f)
        assertTrue(moveGapSnap.guides.any { it.isVertical && abs(it.coordDp - 195f) < 0.1f })
        assertTrue(moveGapSnap.guides.any { !it.isVertical && abs(it.coordDp - 0f) < 0.1f })

        // Outside snap tolerance (> 8dp), raw sub-dp coordinates flow smoothly with no sticky trap
        val moveFree = snapWidgetMoveDp(
            rawLeftDp = 73.4f,
            rawTopDp = 264.7f,
            widthDp = 185f,
            heightDp = 132f,
            containerWidthDp = 392f,
            containerHeightDp = 900f,
            siblings = siblings
        )
        assertEquals(73.4f, moveFree.leftDp, 0.01f)
        assertEquals(264.7f, moveFree.topDp, 0.01f)
        assertTrue(moveFree.guides.isEmpty())

        // Resize snaps horizontally to sibling width (185dp) and vertically to sibling height (132dp)
        val resizeMatchBoth = snapWidgetResizeDp(
            fixedLeftDp = 0f,
            fixedTopDp = 166f,
            rawWidthDp = 187.5f,
            rawHeightDp = 128.4f,
            minW = 140f,
            maxW = 392f,
            minH = 96f,
            maxH = 680f,
            containerWidthDp = 392f,
            siblings = siblings,
            resizeX = true,
            resizeY = true
        )
        assertEquals(185f, resizeMatchBoth.widthDp, 0.01f)
        assertEquals(132f, resizeMatchBoth.heightDp, 0.01f)
        assertEquals(185, resizeMatchBoth.matchedWidthDp)
        assertEquals(132, resizeMatchBoth.matchedHeightDp)
        assertTrue(resizeMatchBoth.guides.all { it.isEmphasized })

        // Resizing directly near symmetric 2-column split (191dp) snaps cleanly to 191dp
        val resizeHalfSplit = snapWidgetResizeDp(
            fixedLeftDp = 0f,
            fixedTopDp = 166f,
            rawWidthDp = 191.4f,
            rawHeightDp = 211.7f,
            minW = 140f,
            maxW = 392f,
            minH = 96f,
            maxH = 680f,
            containerWidthDp = 392f,
            siblings = siblings,
            resizeX = true,
            resizeY = true
        )
        assertEquals(191f, resizeHalfSplit.widthDp, 0.01f)

        // Unsnapped resize preserves sub-dp continuous Float deltas so slow drags never stall
        val resizeFree = snapWidgetResizeDp(
            fixedLeftDp = 0f,
            fixedTopDp = 166f,
            rawWidthDp = 243.4f,
            rawHeightDp = 211.7f,
            minW = 140f,
            maxW = 392f,
            minH = 96f,
            maxH = 680f,
            containerWidthDp = 392f,
            siblings = siblings,
            resizeX = true,
            resizeY = true
        )
        assertEquals(243.4f, resizeFree.widthDp, 0.01f)
        assertEquals(211.7f, resizeFree.heightDp, 0.01f)
        assertNull(resizeFree.matchedWidthDp)
        assertNull(resizeFree.matchedHeightDp)
    }

    @Test
    fun `studio organizer prompt indexing prioritizes usage counts and builds compact token-safe prompts`() {
        val apps = listOf(
            LaunchableApp("com.nu.production", "MainActivity", "Nubank", null, AppCategory.UTILITIES),
            LaunchableApp("com.google.android.gm", "MailActivity", "Gmail", null, AppCategory.COMMUNICATION),
            LaunchableApp("com.ubercab", "MainActivity", "Uber", null, AppCategory.INTERNET)
        )
        val usage = mapOf(
            apps[2].stableKey to AppUsageStat(launchCount = 24, lastLaunchedMillis = 1000L),
            apps[1].stableKey to AppUsageStat(launchCount = 9, lastLaunchedMillis = 900L)
        )

        val indexed = StudioAiOrganizerEngine.indexAppsForOrganizing(apps, usage)
        assertEquals("Uber", indexed[0].app.label)
        assertEquals("Gmail", indexed[1].app.label)
        assertEquals("Nubank", indexed[2].app.label)

        val prompt = StudioAiOrganizerEngine.buildStudioOrganizePrompt(
            chunk = indexed,
            mode = StudioOrganizeMode.CUSTOM_PROMPT,
            customInstruction = "Group travel and banks cleanly",
            ptBr = false,
            batchIndex = 0,
            batchCount = 1,
            existingFolderNames = listOf("Finance")
        )
        assertTrue(prompt.contains("0|Uber|INTE*24"))
        assertTrue(prompt.contains("1|Gmail|COMM*9"))
        assertTrue(prompt.contains("2|Nubank|UTIL"))
        assertTrue(prompt.contains("Prefer reusing these folder names"))
        assertFalse(prompt.contains("com.nu.production"))
    }

    @Test
    fun `gemini nano response parser validates indices, merges multi-batch folders, and strips hallucinated IDs`() {
        val apps = listOf(
            LaunchableApp("com.google.android.gm", "Main", "Gmail", null, AppCategory.COMMUNICATION),
            LaunchableApp("com.nu.production", "Main", "Nubank", null, AppCategory.UTILITIES),
            LaunchableApp("com.ubercab", "Main", "Uber", null, AppCategory.INTERNET),
            LaunchableApp("com.spotify.music", "Main", "Spotify", null, AppCategory.MEDIA)
        )
        val indexed = StudioAiOrganizerEngine.indexAppsForOrganizing(apps, emptyMap())

        val batch1 = """
            ```json
            {"summary":"Grouped daily essentials cleanly","pins":[0,999],"folders":[{"name":"Work & Mail","color":"sky","ids":[0,999]},{"name":"Travel","color":"cyan","ids":[3]}]}
            ```
        """.trimIndent()
        val batch2 = """
            {"pins":[1,3],"folders":[{"name":"work & mail","ids":[0,1]},{"name":"Media","color":"pink","ids":[2]}]}
        """.trimIndent()

        val parsed = StudioAiOrganizerEngine.parseGeminiStudioPlanResponses(
            rawResponses = listOf(batch1, batch2),
            indexedApps = indexed,
            mode = StudioOrganizeMode.SMART_FOLDERS,
            targetPageId = "studio_main",
            ptBr = false
        )

        assertNotNull(parsed)
        assertEquals(StudioBackendKind.GEMINI_NANO_ON_DEVICE, parsed!!.backendUsed)
        assertEquals("Grouped daily essentials cleanly", parsed.summary)
        // Hallucinated index 999 dropped; valid pins retained uniquely
        assertEquals(listOf(indexed[0].app.stableKey, indexed[1].app.stableKey, indexed[3].app.stableKey), parsed.canvasAppKeys)
        // Deduplicated across folders (0 belongs to Work & Mail once, 1 belongs to Work & Mail once)
        val workFolder = parsed.folders.first { it.name == "Work & Mail" }
        assertEquals(listOf(indexed[0].app.stableKey, indexed[1].app.stableKey), workFolder.appKeys)
    }

    @Test
    fun `local smart fallback organizer clusters domains accurately and preserves existing canvas widgets when applied`() {
        val apps = listOf(
            LaunchableApp("com.nu.production", "Main", "Nubank", null, AppCategory.UTILITIES),
            LaunchableApp("com.openai.chatgpt", "Main", "ChatGPT", null, AppCategory.PRODUCTIVITY),
            LaunchableApp("com.google.android.apps.maps", "Main", "Maps", null, AppCategory.INTERNET),
            LaunchableApp("com.ubercab", "Main", "Uber", null, AppCategory.INTERNET),
            LaunchableApp("com.spotify.music", "Main", "Spotify", null, AppCategory.MEDIA),
            LaunchableApp("com.google.android.gm", "Main", "Gmail", null, AppCategory.COMMUNICATION),
            LaunchableApp("org.mozilla.firefox", "Main", "Firefox", null, AppCategory.INTERNET),
            LaunchableApp("io.bubble.shooter", "Main", "Bubble", null, AppCategory.UTILITIES)
        )
        val appsByKey = apps.associateBy { it.stableKey }

        val plan = StudioAiOrganizerEngine.buildLocalSmartStudioPlan(
            apps = apps,
            usageStats = emptyMap(),
            mode = StudioOrganizeMode.CUSTOM_PROMPT,
            customInstruction = "Create travel and banks first",
            targetPageId = "page_studio",
            ptBr = false,
            fallbackReason = "AICore not installed"
        )

        assertEquals(StudioBackendKind.LOCAL_SMART_FALLBACK, plan.backendUsed)
        assertEquals("AICore not installed", plan.fallbackReason)
        assertTrue(plan.folders.any { it.name == "Travel & Maps" && it.appKeys.contains(apps[2].stableKey) && it.appKeys.contains(apps[3].stableKey) })
        assertTrue(plan.folders.any { it.name == "Finance & Banks" && it.appKeys.contains(apps[0].stableKey) && !it.appKeys.contains(apps[7].stableKey) })
        assertTrue(plan.folders.any { it.name == "System & Tools" && it.appKeys.contains(apps[6].stableKey) })
        assertTrue(plan.folders.any { it.name == "AI & Dev" && it.appKeys.contains(apps[1].stableKey) })
        // Custom prompt prioritizing Travel & Finance puts matching apps first in pinned canvas shortcuts
        assertEquals(apps[2].stableKey, plan.canvasAppKeys.first())

        val initialWs = DrawerWorkspaceDefaults.seedInitialWorkspace(apps)
        val targetPage = initialWs.pages.first().copy(
            weatherWidgets = listOf(
                DrawerWeatherWidgetItem(
                    id = "custom_weather_keep",
                    config = WeatherWidgetKind.WIND_COMPASS.toDefaultConfig()
                )
            ),
            androidWidgets = listOf(
                BoundWidgetConfig(appWidgetId = 42, widthDp = 240, heightDp = 160, xFraction = 0.8f, yFraction = 0.2f, label = "KeepMe")
            )
        )
        val wsWithWidgets = initialWs.copy(
            pages = listOf(targetPage) + initialWs.pages.drop(1),
            activePageId = targetPage.id
        )

        val applied = StudioAiOrganizerEngine.applyStudioOrganizePlan(
            workspace = wsWithWidgets,
            plan = plan.copy(targetPageId = targetPage.id),
            installedAppsByKey = appsByKey
        )

        val updatedPage = applied.pages.first { it.id == targetPage.id }
        assertEquals(1, updatedPage.weatherWidgets.size)
        assertEquals("custom_weather_keep", updatedPage.weatherWidgets.first().id)
        assertEquals(listOf(42), updatedPage.androidWidgets.map { it.appWidgetId })
        assertEquals(plan.folders.size, updatedPage.folders.size)
        assertEquals(plan.canvasAppKeys.size, updatedPage.apps.size)
    }

    @Test
    fun `studio transition planner builds flight arcs to canvas slots and suggested folders`() {
        val gmail = DrawerAppItem("a1", "com.google.android.gm", "Main", 0.25f, 0.25f)
        val nubank = DrawerAppItem("a2", "com.nu.production", "Main", 0.72f, 0.44f)
        val maps = DrawerAppItem("a3", "com.google.android.apps.maps", "Main", 0.41f, 0.12f)

        val beforePage = DrawerPageConfig(
            id = "studio_main",
            name = "Studio",
            apps = listOf(gmail, nubank, maps),
            folders = emptyList()
        )
        val afterPage = DrawerPageConfig(
            id = "studio_main",
            name = "Studio",
            apps = listOf(gmail.copy(xFraction = 0.04f, yFraction = 0.03f)),
            folders = listOf(
                DrawerFolderItem(
                    id = "folder_fin",
                    name = "Finance",
                    xFraction = 0.345f,
                    yFraction = 0.60f,
                    appKeys = listOf(nubank.stableAppKey),
                    accentHex = 0xFF4ADE80L
                ),
                DrawerFolderItem(
                    id = "folder_travel",
                    name = "Travel",
                    xFraction = 0.485f,
                    yFraction = 0.60f,
                    appKeys = listOf(maps.stableAppKey),
                    accentHex = 0xFF22D3EEL
                )
            )
        )

        val event = StudioTransitionPlanner.buildTransitionEvent(
            beforePage = beforePage,
            afterPage = afterPage,
            trigger = StudioTransitionTrigger.AI_ORGANIZE,
            eventId = 123L
        )

        val canvasFlight = event.flights.first { it.targetKind == StudioFlightTargetKind.CANVAS_SLOT }
        assertEquals("app:${gmail.stableAppKey}", canvasFlight.sourceNodeKey)
        assertEquals(0.04f, canvasFlight.toXFrac, 0.001f)

        val finFlight = event.flights.first { it.stableAppKey == nubank.stableAppKey }
        assertEquals(StudioFlightTargetKind.FOLDER_ABSORB, finFlight.targetKind)
        assertEquals("app:${nubank.stableAppKey}", finFlight.sourceNodeKey)
        assertEquals("folder:folder_fin", finFlight.targetNodeKey)
        assertEquals(0xFF4ADE80L, finFlight.accentHex)

        // Tidy usage stats puts most-launched app first so portrait grid & bento reflect tidying
        val usage = mapOf(maps.stableAppKey to AppUsageStat(launchCount = 50, lastLaunchedMillis = 100L))
        val tidied = DrawerWorkspaceDefaults.tidyPageLayout(beforePage, usage)
        assertEquals(maps.stableAppKey, tidied.apps.first().stableAppKey)

        // 10 folders across 3 rows keep minimum vertical separation without bottom-row overlap
        val crowdedPage = beforePage.copy(
            apps = (0 until 8).map { i -> DrawerAppItem("ca$i", "p$i", "Main", 0.5f, 0.5f) },
            folders = (0 until 10).map { i -> DrawerFolderItem("f$i", "Folder $i", 0.5f, 0.5f, listOf("p$i/Main")) }
        )
        val tidiedCrowded = DrawerWorkspaceDefaults.tidyPageLayout(crowdedPage, usage)
        val row0Y = tidiedCrowded.folders[0].yFraction
        val row1Y = tidiedCrowded.folders[4].yFraction
        val row2Y = tidiedCrowded.folders[8].yFraction
        assertTrue(row1Y - row0Y >= 0.21f)
        assertTrue(row2Y - row1Y >= 0.21f)

        // Already-tidied Auto-Tidy still emits gentle settle flights for unmistakable feedback
        val tidyNoOpEvent = StudioTransitionPlanner.buildTransitionEvent(
            beforePage = tidied,
            afterPage = tidied,
            trigger = StudioTransitionTrigger.AUTO_TIDY,
            eventId = 124L
        )
        assertTrue(tidyNoOpEvent.flights.isNotEmpty())
    }

    @Test
    fun `edge auto scroll ramps organically near top and bottom without accidental triggers`() {
        val viewportH = 720f

        // Deadzone center: zero scroll velocity and zero edge glow
        val center = computeEdgeAutoScrollVelocityDp(
            pointerViewportYDp = 360f,
            cardTopViewportYDp = 300f,
            cardBottomViewportYDp = 420f,
            viewportHeightDp = viewportH,
            startPointerViewportYDp = 320f
        )
        assertEquals(0f, center.velocityDpPerSec, 0.001f)
        assertEquals(0f, center.topEdgeIntensity, 0.001f)
        assertEquals(0f, center.bottomEdgeIntensity, 0.001f)

        // Progressive downward scroll as pointer enters bottom edge zone
        val gentleDown = computeEdgeAutoScrollVelocityDp(
            pointerViewportYDp = 640f,
            cardTopViewportYDp = 560f,
            cardBottomViewportYDp = 680f,
            viewportHeightDp = viewportH,
            startPointerViewportYDp = 320f,
            minPointerViewportYDp = 320f,
            maxPointerViewportYDp = 640f,
            lastMoveDeltaYDp = 6f
        )
        val fastDown = computeEdgeAutoScrollVelocityDp(
            pointerViewportYDp = 708f,
            cardTopViewportYDp = 620f,
            cardBottomViewportYDp = 750f,
            viewportHeightDp = viewportH,
            startPointerViewportYDp = 320f,
            minPointerViewportYDp = 320f,
            maxPointerViewportYDp = 708f,
            lastMoveDeltaYDp = 6f
        )
        assertTrue(gentleDown.velocityDpPerSec > 0f)
        assertTrue(fastDown.velocityDpPerSec > gentleDown.velocityDpPerSec * 2f)
        assertTrue(fastDown.bottomEdgeIntensity > gentleDown.bottomEdgeIntensity)

        // Upward drag back into top zone triggers upward scroll even after scrolling down earlier in the same gesture
        val upScrollAfterGoingDown = computeEdgeAutoScrollVelocityDp(
            pointerViewportYDp = 24f,
            cardTopViewportYDp = 8f,
            cardBottomViewportYDp = 120f,
            viewportHeightDp = viewportH,
            startPointerViewportYDp = 320f,
            minPointerViewportYDp = 24f,
            maxPointerViewportYDp = 708f,
            lastMoveDeltaYDp = -8f
        )
        assertTrue(upScrollAfterGoingDown.velocityDpPerSec < -150f)
        assertTrue(upScrollAfterGoingDown.topEdgeIntensity > 0.7f)
        assertEquals(0f, upScrollAfterGoingDown.bottomEdgeIntensity, 0.001f)

        // Intent guard: grabbing a top widget and dragging downward does not trigger upward scroll
        val accidentalUp = computeEdgeAutoScrollVelocityDp(
            pointerViewportYDp = 50f,
            cardTopViewportYDp = 10f,
            cardBottomViewportYDp = 150f,
            viewportHeightDp = viewportH,
            startPointerViewportYDp = 30f,
            minPointerViewportYDp = 30f,
            maxPointerViewportYDp = 50f,
            lastMoveDeltaYDp = 12f
        )
        assertEquals(0f, accidentalUp.velocityDpPerSec, 0.001f)

        // Magnetic Y snap yields cleanly when enableYSnap=false during active edge scroll, while keeping X align
        val sibling = HomeLayoutRectDp("clock", 0f, 100f, 185f, 120f)
        val movingSnapSuppressedY = snapWidgetMoveDp(
            rawLeftDp = 2f,
            rawTopDp = 104f,
            widthDp = 185f,
            heightDp = 120f,
            containerWidthDp = 392f,
            containerHeightDp = 900f,
            siblings = listOf(sibling),
            enableYSnap = false
        )
        assertEquals(0f, movingSnapSuppressedY.leftDp, 0.01f)
        assertEquals(104f, movingSnapSuppressedY.topDp, 0.01f)
    }

    @Test
    fun globalWidgetStyleMapperAppliesPresetAndResetsWithoutMutatingGeometry() {
        val weatherWidgets = listOf(
            WeatherWidgetKind.CLOCK_DATE.toDefaultConfig().copy(
                enabled = true,
                widthDp = 310,
                heightDp = 150,
                xFraction = 0.25f,
                yFraction = 0.15f
            ),
            WeatherWidgetKind.CURRENT_WEATHER.toDefaultConfig().copy(
                enabled = false,
                frameStyle = WidgetFrameStyle.GLASS_LIGHT,
                backgroundOpacity = 0.8f
            )
        )
        val boundWidgets = listOf(
            BoundWidgetConfig(
                appWidgetId = 42,
                widthDp = 280,
                heightDp = 200,
                xFraction = 0.7f,
                yFraction = 0.5f,
                label = "Calendar",
                mobilePortrait = MobileWidgetLayout(xFraction = 0.1f, yDp = 420f, widthDp = 360, heightDp = 180)
            )
        )

        val preset = GlobalWidgetThemePreset.NEON_HUD
        val styledWeather = WidgetGlobalStyleMapper.applyStyleToWeatherWidgets(weatherWidgets, preset.spec)
        val styledBound = WidgetGlobalStyleMapper.applyStyleToBoundWidgets(boundWidgets, preset.spec)

        styledWeather.forEach { cfg ->
            assertEquals(WidgetFrameStyle.NEON_HUD, cfg.frameStyle)
            assertEquals(WidgetContentTint.CYAN_HUD, cfg.contentTint)
            assertEquals(preset.spec.backgroundOpacity, cfg.backgroundOpacity, 0.001f)
            assertEquals(preset.spec.cornerRadiusDp, cfg.cornerRadiusDp)
            assertEquals(preset.spec.contentScale, cfg.contentScale, 0.001f)
        }
        // Geometry & enabled flags remain intact
        assertEquals(310, styledWeather[0].widthDp)
        assertEquals(0.25f, styledWeather[0].xFraction, 0.001f)
        assertTrue(styledWeather[0].enabled)
        assertFalse(styledWeather[1].enabled)

        val bound = styledBound.single()
        assertEquals(WidgetFrameStyle.NEON_HUD, bound.frameStyle)
        assertEquals(WidgetContentTint.CYAN_HUD, bound.contentTint)
        assertTrue(bound.stripInternalBackground)
        assertEquals(280, bound.widthDp)
        assertEquals(360, bound.mobilePortrait?.widthDp)

        val resolved = WidgetGlobalStyleMapper.resolveRepresentativeStyle(styledWeather, styledBound)
        assertTrue(WidgetGlobalStyleMapper.matchesPreset(resolved, GlobalWidgetThemePreset.NEON_HUD))
        assertFalse(WidgetGlobalStyleMapper.matchesPreset(resolved, GlobalWidgetThemePreset.LIGHT_GLASS))

        val resetWeather = WidgetGlobalStyleMapper.resetWeatherWidgetStyles(styledWeather)
        val resetBound = WidgetGlobalStyleMapper.resetBoundWidgetStyles(styledBound)
        assertEquals(WeatherWidgetKind.CLOCK_DATE.defaultFrameStyle, resetWeather[0].frameStyle)
        assertEquals(WidgetContentTint.ORIGINAL, resetWeather[0].contentTint)
        assertEquals(310, resetWeather[0].widthDp)
        assertEquals(WidgetFrameStyle.GLASS_DARK, resetBound.single().frameStyle)
        assertFalse(resetBound.single().stripInternalBackground)
        assertEquals(280, resetBound.single().widthDp)
    }

    @Test
    fun drawerWorkspaceGlobalStyleUpdatesAndResetsAllStudioCanvasWidgets() {
        val spec = WidgetThemeStyleSpec(
            frameStyle = WidgetFrameStyle.MIDNIGHT_SOLID,
            contentTint = WidgetContentTint.WARM_AMBER,
            stripInternalBackground = true,
            backgroundOpacity = 0.85f,
            cornerRadiusDp = 30,
            contentScale = 1.15f
        )
        val workspace = DrawerWorkspaceConfig(
            pages = listOf(
                DrawerPageConfig(
                    id = "studio_1",
                    name = "Main",
                    weatherWidgets = listOf(
                        DrawerWeatherWidgetItem(
                            id = "dw_1",
                            config = WeatherWidgetKind.CURRENT_WEATHER.toDefaultConfig().copy(widthDp = 333)
                        )
                    ),
                    commandWidgets = listOf(
                        DrawerCommandWidgetItem(
                            id = "dc_1",
                            type = DrawerBuiltInWidgetType.DEVICE_TELEMETRY,
                            xFraction = 0.4f,
                            yFraction = 0.6f,
                            widthDp = 420
                        )
                    ),
                    androidWidgets = listOf(
                        BoundWidgetConfig(appWidgetId = 99, widthDp = 300, heightDp = 190, label = "Notes")
                    )
                )
            ),
            activePageId = "studio_1"
        )

        val updated = DrawerWorkspaceDefaults.applyGlobalWidgetStyle(workspace, spec)
        val page = updated.pages.single()
        assertEquals(WidgetFrameStyle.MIDNIGHT_SOLID, page.weatherWidgets.single().config.frameStyle)
        assertEquals(WidgetContentTint.WARM_AMBER, page.weatherWidgets.single().config.contentTint)
        assertEquals(333, page.weatherWidgets.single().config.widthDp)
        assertEquals(WidgetFrameStyle.MIDNIGHT_SOLID, page.commandWidgets.single().frameStyle)
        assertEquals(30, page.commandWidgets.single().cornerRadiusDp)
        assertEquals(1.15f, page.commandWidgets.single().contentScale, 0.001f)
        assertEquals(420, page.commandWidgets.single().widthDp)
        assertTrue(page.androidWidgets.single().stripInternalBackground)
        assertEquals(0.85f, page.androidWidgets.single().backgroundOpacity, 0.001f)

        val reset = DrawerWorkspaceDefaults.resetGlobalWidgetStyles(updated)
        val resetPage = reset.pages.single()
        assertEquals(WidgetContentTint.ORIGINAL, resetPage.weatherWidgets.single().config.contentTint)
        assertEquals(WidgetFrameStyle.GLASS_DARK, resetPage.commandWidgets.single().frameStyle)
        assertEquals(22, resetPage.commandWidgets.single().cornerRadiusDp)
        assertFalse(resetPage.androidWidgets.single().stripInternalBackground)
        assertEquals(333, resetPage.weatherWidgets.single().config.widthDp)
    }

    @Test
    fun `auto night dimming defaults off, overscroll pull-down triggers only when unscrollable or at top, and home folders plan cleanly`() {
        // Default launcher settings no longer hijack device screen brightness at sunset
        assertFalse(LauncherSettings().autoNightDimming)

        // Pull-down overscroll ignores drags while scrolled down or editing
        assertEquals(0f to false, updateOverscrollPullDownState(0f, 80f, scrollValuePx = 120, isEditMode = false, triggerThresholdPx = 100f))
        assertEquals(0f to false, updateOverscrollPullDownState(0f, 80f, scrollValuePx = 0, isEditMode = true, triggerThresholdPx = 100f))

        // Accumulates cleanly at top / zero-scroll and fires once crossing threshold
        val partial = updateOverscrollPullDownState(0f, 45f, scrollValuePx = 0, isEditMode = false, triggerThresholdPx = 100f)
        assertEquals(45f, partial.first, 0.001f)
        assertFalse(partial.second)
        val triggered = updateOverscrollPullDownState(partial.first, 60f, scrollValuePx = 0, isEditMode = false, triggerThresholdPx = 100f)
        assertEquals(0f, triggered.first, 0.001f)
        assertTrue(triggered.second)

        // Pull-up overscroll ignores drags while not at bottom or in edit mode, and opens drawer at bottom
        assertEquals(0f to false, updateOverscrollPullUpState(0f, -80f, scrollValuePx = 100, maxScrollValuePx = 400, isEditMode = false, triggerThresholdPx = 100f))
        assertEquals(0f to false, updateOverscrollPullUpState(0f, -80f, scrollValuePx = 400, maxScrollValuePx = 400, isEditMode = true, triggerThresholdPx = 100f))
        val partialUp = updateOverscrollPullUpState(0f, -45f, scrollValuePx = 400, maxScrollValuePx = 400, isEditMode = false, triggerThresholdPx = 100f)
        assertEquals(45f, partialUp.first, 0.001f)
        assertFalse(partialUp.second)
        val triggeredUp = updateOverscrollPullUpState(partialUp.first, -60f, scrollValuePx = 400, maxScrollValuePx = 400, isEditMode = false, triggerThresholdPx = 100f)
        assertEquals(0f, triggeredUp.first, 0.001f)
        assertTrue(triggeredUp.second)

        // Home folder drag merge finds closest shortcut/folder within merge radius
        val candidates = listOf(
            HomeMergeCandidateDp("f1", isFolder = true, centerXDp = 150f, centerYDp = 240f),
            HomeMergeCandidateDp("s2", isFolder = false, centerXDp = 280f, centerYDp = 240f)
        )
        val mergedFolder = findHomeFolderMergeTarget(165f, 252f, candidates, mergeRadiusDp = 36f)
        assertEquals("f1", mergedFolder?.targetId)
        assertNull(findHomeFolderMergeTarget(220f, 240f, candidates, mergeRadiusDp = 36f))

        // Mobile freeform plan preserves saved home folder points alongside shortcuts
        val customFolder = HomeAppFolder(
            id = "folder_social",
            name = "Social",
            appKeys = listOf("com.whatsapp/Main", "com.instagram.android/Main"),
            mobilePortrait = HomeShortcutPoint(xFraction = 0.5f, yDp = 320f)
        )
        val autoFolder = HomeAppFolder(
            id = "folder_tools",
            name = "Tools",
            appKeys = listOf("com.android.settings/Main")
        )
        val plan = resolveMobileFreeformPlan(
            weatherWidgets = WeatherWidgetDefaults.defaultWidgets().filter { it.enabled },
            boundWidgets = emptyList(),
            homeShortcuts = listOf(HomeAppShortcut("sc1", "com.android.chrome", "Main")),
            homeFolders = listOf(customFolder, autoFolder),
            canvasWidthDp = 390f,
            viewportHeightDp = 760f,
            isLandscape = false,
            isEditMode = false
        )
        assertEquals(2, plan.folderItems.size)
        assertEquals(1, plan.shortcutItems.size)
        assertEquals(320f, plan.folderItems.first { it.folder.id == "folder_social" }.point.yDp, 0.01f)
        val autoPt = plan.folderItems.first { it.folder.id == "folder_tools" }.point
        assertTrue(autoPt.yDp != plan.shortcutItems.single().point.yDp || autoPt.xFraction != plan.shortcutItems.single().point.xFraction)
    }

    @Test
    fun `mini system widgets pack side by side on phone, support multiple visualization styles, and map signal quality`() {
        val miniKinds = listOf(
            WeatherWidgetKind.MINI_BATTERY,
            WeatherWidgetKind.MINI_NETWORK_SIGNAL,
            WeatherWidgetKind.MINI_STORAGE,
            WeatherWidgetKind.MINI_MEMORY_RAM,
            WeatherWidgetKind.MINI_MEDIA_AUDIO
        )
        assertTrue(miniKinds.all { it.isMiniSystemWidget })
        assertFalse(WeatherWidgetKind.CURRENT_WEATHER.isMiniSystemWidget)
        assertEquals(4, MiniWidgetVisualStyle.entries.size)

        // Default mini widget styles preserve visual selection when applying a global color theme
        val styledMini = WeatherWidgetKind.MINI_BATTERY.toDefaultConfig().copy(
            enabled = true,
            miniVisualStyle = MiniWidgetVisualStyle.TECH_HUD
        )
        val themed = WidgetGlobalStyleMapper.applyStyleToWeatherWidgets(
            listOf(styledMini),
            GlobalWidgetThemePreset.NEON_HUD.spec
        ).single()
        assertEquals(MiniWidgetVisualStyle.TECH_HUD, themed.miniVisualStyle)

        // Two unpositioned mini widgets pair side-by-side on the same row even on a 390dp portrait phone
        val mobilePlan = resolveMobileFreeformPlan(
            weatherWidgets = listOf(
                WeatherWidgetKind.CLOCK_DATE.toDefaultConfig().copy(enabled = true),
                WeatherWidgetKind.MINI_BATTERY.toDefaultConfig().copy(enabled = true),
                WeatherWidgetKind.MINI_NETWORK_SIGNAL.toDefaultConfig().copy(enabled = true)
            ),
            boundWidgets = emptyList(),
            homeShortcuts = emptyList(),
            canvasWidthDp = 390f,
            viewportHeightDp = 760f,
            isLandscape = false
        )
        val batteryItem = mobilePlan.weatherItems.first { it.config.kind == WeatherWidgetKind.MINI_BATTERY }
        val signalItem = mobilePlan.weatherItems.first { it.config.kind == WeatherWidgetKind.MINI_NETWORK_SIGNAL }
        assertEquals(batteryItem.layout.yDp, signalItem.layout.yDp, 0.01f)
        assertEquals(0f, batteryItem.layout.xFraction, 0.01f)
        assertEquals(1f, signalItem.layout.xFraction, 0.01f)
        assertTrue(batteryItem.layout.widthDp < 220)

        // Signal quality mapping accurately classifies Wi-Fi dBm, cellular dBm, and offline state
        val strongWifi = mapNetworkSignalReading(-52, isWifi = true, isCellular = false, isConnected = true, downMbps = 250)
        assertEquals(4, strongWifi.bars)
        assertTrue((strongWifi.percent ?: 0) >= 80)

        val weakCellular = mapNetworkSignalReading(-112, isWifi = false, isCellular = true, isConnected = true, downMbps = 3)
        assertEquals(1, weakCellular.bars)

        val offline = mapNetworkSignalReading(Int.MIN_VALUE, isWifi = false, isCellular = false, isConnected = false, downMbps = 0)
        assertEquals(0, offline.bars)
        assertEquals(0, offline.percent)

        // Ratio adaptability: mini widgets switch layouts by aspect ratio & widgets support extreme shapes
        assertEquals(MiniLayoutAspect.MICRO, classifyMiniLayoutAspect(availWidthDp = 82f, availHeightDp = 54f))
        assertEquals(MiniLayoutAspect.WIDE_STRIP, classifyMiniLayoutAspect(availWidthDp = 340f, availHeightDp = 74f))
        assertEquals(MiniLayoutAspect.WIDE_STRIP, classifyMiniLayoutAspect(availWidthDp = 440f, availHeightDp = 120f))
        assertEquals(MiniLayoutAspect.TALL_PORTRAIT, classifyMiniLayoutAspect(availWidthDp = 110f, availHeightDp = 190f))
        assertEquals(MiniLayoutAspect.TALL_PORTRAIT, classifyMiniLayoutAspect(availWidthDp = 103f, availHeightDp = 98f))
        assertEquals(MiniLayoutAspect.BALANCED, classifyMiniLayoutAspect(availWidthDp = 152f, availHeightDp = 68f))
        assertEquals(MiniLayoutAspect.BALANCED, classifyMiniLayoutAspect(availWidthDp = 175f, availHeightDp = 108f))

        // Geometric scaling grows monotonically when enlarged and stays proportional on wide strips
        val baseScale = computeMiniAdaptiveScale(availWidthDp = 160f, availHeightDp = 88f, userScale = 1f)
        val largeScale = computeMiniAdaptiveScale(availWidthDp = 320f, availHeightDp = 176f, userScale = 1f)
        val stripScale = computeMiniAdaptiveScale(availWidthDp = 360f, availHeightDp = 75f, userScale = 1f)
        assertEquals(1.0f, baseScale, 0.01f)
        assertEquals(2.0f, largeScale, 0.05f)
        assertTrue(stripScale > 1.25f)

        // Adaptive telemetry grid packs 4 across on wide banners, 2 on square cards, 1 on narrow columns
        assertEquals(4, chooseAdaptiveTelemetryColumns(availWidthDp = 420f, availHeightDp = 95f, itemCount = 4))
        assertEquals(2, chooseAdaptiveTelemetryColumns(availWidthDp = 210f, availHeightDp = 190f, itemCount = 4))
        assertEquals(1, chooseAdaptiveTelemetryColumns(availWidthDp = 140f, availHeightDp = 220f, itemCount = 4))

        // Mobile freeform plan preserves extreme resized shapes cleanly (slim wide bar & narrow tall card)
        val slimMini = WeatherWidgetKind.MINI_BATTERY.toDefaultConfig().copy(
            enabled = true,
            mobilePortrait = MobileWidgetLayout(xFraction = 0f, yDp = 0f, widthDp = 360, heightDp = 56)
        )
        val tallWeather = WeatherWidgetKind.CURRENT_WEATHER.toDefaultConfig().copy(
            enabled = true,
            mobilePortrait = MobileWidgetLayout(xFraction = 0f, yDp = 70f, widthDp = 135, heightDp = 260)
        )
        val extremePlan = resolveMobileFreeformPlan(
            weatherWidgets = listOf(slimMini, tallWeather),
            boundWidgets = emptyList(),
            homeShortcuts = emptyList(),
            canvasWidthDp = 390f,
            viewportHeightDp = 760f,
            isLandscape = false
        )
        assertEquals(56, extremePlan.weatherItems.first { it.config.kind == WeatherWidgetKind.MINI_BATTERY }.layout.heightDp)
        assertEquals(135, extremePlan.weatherItems.first { it.config.kind == WeatherWidgetKind.CURRENT_WEATHER }.layout.widthDp)
    }

    @Test
    fun `sensor fusion math computes QNH altitude, freezing margin, baro trend, heading wind, lux UV, air density and hardware instruments`() {
        // 1. All 14 mini widget kinds belong to disjoint categories & only sensor widgets register hardware sensors
        val allMinis = WeatherWidgetKind.entries.filter { it.isMiniSystemWidget }
        assertEquals(14, allMinis.size)
        assertEquals(5, allMinis.count { it.isMiniDeviceInfoWidget })
        assertEquals(6, allMinis.count { it.isMiniSensorFusionWidget })
        assertEquals(3, allMinis.count { it.isMiniHardwareSensorWidget })
        assertTrue(sensorNeedsForWidgetKind(WeatherWidgetKind.MINI_BATTERY).isEmpty())
        assertTrue(SensorNeed.BAROMETER in sensorNeedsForWidgetKind(WeatherWidgetKind.MINI_ALTITUDE_FREEZE))
        assertTrue(SensorNeed.ORIENTATION in sensorNeedsForWidgetKind(WeatherWidgetKind.MINI_COMPASS_WIND))
        assertTrue(SensorNeed.LIGHT in sensorNeedsForWidgetKind(WeatherWidgetKind.MINI_LUX_SOLAR))
        assertTrue(SensorNeed.MAGNETOMETER in sensorNeedsForWidgetKind(WeatherWidgetKind.MINI_MAGNETOMETER))
        assertTrue(SensorNeed.MOTION in sensorNeedsForWidgetKind(WeatherWidgetKind.MINI_MOTION_GFORCE))

        // 2. Barometric altitude with QNH calibration
        val seaLevelAlt = SensorFusionMath.computeBarometricAltitudeMeters(1013.25, 1013.25)
        assertEquals(0.0, seaLevelAlt, 0.5)
        val mountainAlt = SensorFusionMath.computeBarometricAltitudeMeters(900.0, 1013.25)
        assertTrue(mountainAlt in 970.0..1005.0)
        // Higher local sea-level QNH means same local barometer reading corresponds to higher true altitude
        val highQnhAlt = SensorFusionMath.computeBarometricAltitudeMeters(900.0, 1025.0)
        assertTrue(highQnhAlt > mountainAlt + 80.0)

        // 3. Altimeter + 0°C Freezing Level Fusion
        val safeFreeze = SensorFusionMath.computeFreezingAltitudeFusion(
            currentAltitudeMeters = 650.0,
            altitudeSourceEn = "Baro (QNH)",
            altitudeSourcePt = "Baro (QNH)",
            freezingLevelMeters = 2400.0,
            surfaceTempC = 14.0
        )
        assertEquals(FreezingZone.SAFE_MARGIN, safeFreeze.zone)
        assertEquals(1750.0, safeFreeze.marginToFreezingMeters ?: 0.0, 0.1)
        assertEquals(2100.0, safeFreeze.snowLineMeters ?: 0.0, 0.1)

        val aboveFreeze = SensorFusionMath.computeFreezingAltitudeFusion(
            currentAltitudeMeters = 2600.0,
            altitudeSourceEn = "Baro (QNH)",
            altitudeSourcePt = "Baro (QNH)",
            freezingLevelMeters = 2400.0,
            surfaceTempC = -1.5
        )
        assertEquals(FreezingZone.ABOVE_FREEZING, aboveFreeze.zone)
        assertEquals(-200.0, aboveFreeze.marginToFreezingMeters ?: 0.0, 0.1)
        assertTrue((aboveFreeze.estimatedTempAtAltC ?: 0.0) < 0.0)

        // 4. Barometer + Storm Front Trend Fusion
        val fallingFront = SensorFusionMath.computePressureAnomalyFusion(
            localBaroHpa = 1007.0,
            weatherSurfaceHpa = 1010.5,
            weatherMslHpa = 1014.0,
            sessionBaselineHpa = 1008.2,
            capeJoulesPerKg = 250.0
        )
        assertEquals(BaroTrendState.FALLING_FRONT, fallingFront.trend)
        assertTrue(fallingFront.isLiveHardwareBaro)

        val stormLow = SensorFusionMath.computePressureAnomalyFusion(
            localBaroHpa = 998.0,
            weatherSurfaceHpa = 1001.0,
            weatherMslHpa = 1002.0,
            sessionBaselineHpa = 998.5,
            capeJoulesPerKg = 1400.0
        )
        assertEquals(BaroTrendState.STORM_LOW, stormLow.trend)

        // 5. Compass Heading + Live Wind Vector Fusion (including 0°/360° wraparound)
        val headwind = SensorFusionMath.computeHeadingWindFusion(headingDeg = 355, windFromDeg = 5, windSpeedMs = 10.0)
        assertEquals(RelativeWindSector.HEADWIND, headwind.sector)
        assertTrue((headwind.headwindComponentKmh ?: 0.0) > 34.0)

        val tailwind = SensorFusionMath.computeHeadingWindFusion(headingDeg = 180, windFromDeg = 0, windSpeedMs = 8.0)
        assertEquals(RelativeWindSector.TAILWIND, tailwind.sector)
        assertTrue((tailwind.headwindComponentKmh ?: 0.0) < -27.0)

        val crossRight = SensorFusionMath.computeHeadingWindFusion(headingDeg = 0, windFromDeg = 90, windSpeedMs = 10.0)
        assertEquals(RelativeWindSector.CROSSWIND_RIGHT, crossRight.sector)
        assertTrue((crossRight.crosswindComponentKmh ?: 0.0) > 34.0)

        // 6. Ambient Lux + Outdoor UV Fusion
        val indoorWithHighUv = SensorFusionMath.computeLuxSolarFusion(ambientLux = 240f, solarWm2 = 720.0, uvIndex = 8.4, isNight = false)
        assertEquals(AmbientLightZone.INDOOR_NORMAL, indoorWithHighUv.zone)
        assertFalse(indoorWithHighUv.likelyOutdoors)

        val directSun = SensorFusionMath.computeLuxSolarFusion(ambientLux = 42_000f, solarWm2 = 850.0, uvIndex = 9.2, isNight = false)
        assertEquals(AmbientLightZone.DIRECT_SUN, directSun.zone)
        assertTrue(directSun.likelyOutdoors)

        // 7. Air Density & Aviation Density Altitude Fusion
        val isaSeaLevel = SensorFusionMath.computeAirDensityFusion(pressureHpa = 1013.25, tempCelsius = 15.0, humidityPercent = 0)
        assertEquals(1.225, isaSeaLevel.airDensityKgM3 ?: 0.0, 0.01)
        assertEquals(0.0, isaSeaLevel.densityAltitudeMeters ?: 999.0, 25.0)
        assertEquals(340.3, isaSeaLevel.speedOfSoundMs ?: 0.0, 1.5)

        val hotMountain = SensorFusionMath.computeAirDensityFusion(pressureHpa = 850.0, tempCelsius = 30.0, humidityPercent = 65)
        assertTrue(hotMountain.isThinAir)
        assertTrue((hotMountain.densityAltitudeMeters ?: 0.0) > 2000.0)

        // 8. Hardware Spirit Level, Magnetometer, and G-Force classifiers
        assertTrue(SensorFusionMath.computeLevelStatus(0.5f, -0.4f).isLevel)
        assertFalse(SensorFusionMath.computeLevelStatus(8.0f, 3.0f).isLevel)
        assertEquals(MagneticZone.EARTH_NORMAL, SensorFusionMath.classifyMagneticFieldUt(48f).zone)
        assertEquals(MagneticZone.MAGNET_NEAR, SensorFusionMath.classifyMagneticFieldUt(190f).zone)
        assertEquals(MotionLevel.STILL, SensorFusionMath.classifyMotionGForce(1.01f, 1.05f, 0.1f).level)
        assertEquals(MotionLevel.HIGH_G, SensorFusionMath.classifyMotionGForce(2.15f, 2.15f, 11.2f).level)
    }

    @Test
    fun `reimagined android status bar adapts geometry, preserves per-module config, and formats live ticker`() {
        // 1. All 4 visual modes exist and StatusBarConfig serializes/preserves cleanly across global style application
        assertEquals(4, StatusBarVisualMode.entries.size)
        val customBar = WeatherWidgetKind.ANDROID_STATUS_BAR.toDefaultConfig().copy(
            enabled = true,
            statusBarConfig = StatusBarConfig(
                visualMode = StatusBarVisualMode.DYNAMIC_CAPSULE,
                showSeconds = true,
                showDate = false,
                showVpnSaver = true
            )
        )
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val decoded = json.decodeFromString<WeatherWidgetConfig>(json.encodeToString(customBar))
        assertEquals(StatusBarVisualMode.DYNAMIC_CAPSULE, decoded.statusBarConfig.visualMode)
        assertTrue(decoded.statusBarConfig.showSeconds)
        assertFalse(decoded.statusBarConfig.showDate)

        val themed = WidgetGlobalStyleMapper.applyStyleToWeatherWidgets(
            listOf(customBar),
            GlobalWidgetThemePreset.NEON_HUD.spec
        ).single()
        assertEquals(StatusBarVisualMode.DYNAMIC_CAPSULE, themed.statusBarConfig.visualMode)
        assertTrue(themed.statusBarConfig.showSeconds)

        // 2. Responsive geometry classifies slim pill, wide bar, compact pill, and expanded 2-row hub
        assertEquals(StatusBarAspect.SLIM_BAR, classifyStatusBarAspect(availWidthDp = 360f, availHeightDp = 44f))
        assertEquals(StatusBarAspect.WIDE_BAR, classifyStatusBarAspect(availWidthDp = 360f, availHeightDp = 64f))
        assertEquals(StatusBarAspect.COMPACT_PILL, classifyStatusBarAspect(availWidthDp = 165f, availHeightDp = 60f))
        assertEquals(StatusBarAspect.TWO_ROW_HUB, classifyStatusBarAspect(availWidthDp = 360f, availHeightDp = 132f))

        // 3. Clock, alarm & live ticker formatting prioritize active notifications, then BT audio, then charging
        val clockWithSec = formatStatusBarClockText(
            nowMillis = 1_700_000_000_000L,
            use24Hour = true,
            showSeconds = true,
            zoneId = java.time.ZoneOffset.UTC,
            locale = java.util.Locale.US
        )
        assertEquals(8, clockWithSec.length) // HH:mm:ss

        val alarm = formatNextAlarmLabel(
            epochMs = 1_700_000_000_000L,
            use24Hour = true,
            zoneId = java.time.ZoneOffset.UTC,
            locale = java.util.Locale.US
        )
        assertTrue(!alarm.isNullOrBlank())

        val notif = DashboardNotification(
            key = "n1",
            packageName = "com.whatsapp",
            appName = "WhatsApp",
            category = NotificationAppCategory.WHATSAPP,
            title = "Alex",
            text = "On my way!",
            postTimeMillis = 1L,
            contentIntent = null,
            isClearable = true,
            priorityRank = 1
        )
        val notifTicker = buildStatusBarTickerText(
            telemetry = DeviceTelemetrySnapshot(audioOutputRoute = "Bluetooth", activeAudioDeviceName = "Pixel Buds"),
            notifications = listOf(notif),
            pt = false
        )
        assertTrue(notifTicker.second)
        assertTrue(notifTicker.first.contains("WhatsApp"))

        val btTicker = buildStatusBarTickerText(
            telemetry = DeviceTelemetrySnapshot(
                audioOutputRoute = "Bluetooth",
                activeAudioDeviceName = "Pixel Buds",
                mediaVolumePercent = 65
            ),
            notifications = emptyList(),
            pt = false
        )
        assertFalse(btTicker.second)
        assertTrue(btTicker.first.contains("Pixel Buds"))

        // 4. Pinned Status Bar is non-draggable (excluded from mobile freeform canvas plan) and respects all notch shapes
        val planWithStatusBar = resolveMobileFreeformPlan(
            weatherWidgets = listOf(
                WeatherWidgetKind.ANDROID_STATUS_BAR.toDefaultConfig().copy(enabled = true),
                WeatherWidgetKind.CLOCK_DATE.toDefaultConfig().copy(enabled = true)
            ),
            boundWidgets = emptyList(),
            homeShortcuts = emptyList(),
            canvasWidthDp = 390f,
            viewportHeightDp = 760f,
            isLandscape = false
        )
        assertFalse(planWithStatusBar.weatherItems.any { it.config.kind == WeatherWidgetKind.ANDROID_STATUS_BAR })
        assertTrue(planWithStatusBar.weatherItems.any { it.config.kind == WeatherWidgetKind.CLOCK_DATE })

        // Center punch-hole phone (e.g. Pixel) splits cleanly into left ear + camera gap + right ear at y=0
        val centerPunch = resolveNotchAwareStatusBarGeometry(
            screenWidthDp = 411f,
            safeInsetTopDp = 50f,
            safeInsetLeftDp = 0f,
            safeInsetRightDp = 0f,
            topCutoutRectsDp = listOf(StatusBarCutoutRectDp(leftDp = 189f, topDp = 0f, rightDp = 222f, bottomDp = 50f))
        )
        assertEquals(StatusBarCutoutMode.CENTER_NOTCH_SPLIT_EARS, centerPunch.mode)
        assertEquals(0f, centerPunch.topOffsetDp, 0.01f)
        assertTrue(centerPunch.leftEarWidthDp >= 165f)
        assertTrue(centerPunch.rightEarWidthDp >= 165f)
        assertTrue(centerPunch.centerGapDp >= 33f)

        // Left-corner punch hole pushes startPadding past camera cutout right edge
        val leftCorner = resolveNotchAwareStatusBarGeometry(
            screenWidthDp = 390f,
            safeInsetTopDp = 42f,
            safeInsetLeftDp = 0f,
            safeInsetRightDp = 0f,
            topCutoutRectsDp = listOf(StatusBarCutoutRectDp(leftDp = 14f, topDp = 0f, rightDp = 48f, bottomDp = 42f))
        )
        assertEquals(StatusBarCutoutMode.SIDE_OFFSET_BAND, leftCorner.mode)
        assertEquals(0f, leftCorner.topOffsetDp, 0.01f)
        assertTrue(leftCorner.startPaddingDp >= 56f)

        // Right-corner punch hole pushes endPadding clear of right camera
        val rightCorner = resolveNotchAwareStatusBarGeometry(
            screenWidthDp = 390f,
            safeInsetTopDp = 42f,
            safeInsetLeftDp = 0f,
            safeInsetRightDp = 0f,
            topCutoutRectsDp = listOf(StatusBarCutoutRectDp(leftDp = 342f, topDp = 0f, rightDp = 376f, bottomDp = 42f))
        )
        assertEquals(StatusBarCutoutMode.SIDE_OFFSET_BAND, rightCorner.mode)
        assertTrue(rightCorner.endPaddingDp >= 56f)

        // Wide notch drops status bar cleanly right below notch bottom
        val wideNotch = resolveNotchAwareStatusBarGeometry(
            screenWidthDp = 360f,
            safeInsetTopDp = 38f,
            safeInsetLeftDp = 0f,
            safeInsetRightDp = 0f,
            topCutoutRectsDp = listOf(StatusBarCutoutRectDp(leftDp = 95f, topDp = 0f, rightDp = 265f, bottomDp = 38f))
        )
        assertEquals(StatusBarCutoutMode.BELOW_WIDE_NOTCH, wideNotch.mode)
        assertTrue(wideNotch.topOffsetDp >= 38f)

        // Landscape side-notch device pads horizontal edges without wasting vertical height
        val landscapeSide = resolveNotchAwareStatusBarGeometry(
            screenWidthDp = 840f,
            safeInsetTopDp = 0f,
            safeInsetLeftDp = 42f,
            safeInsetRightDp = 0f,
            topCutoutRectsDp = emptyList()
        )
        assertEquals(StatusBarCutoutMode.NO_TOP_CUTOUT, landscapeSide.mode)
        assertTrue(landscapeSide.startPaddingDp >= 48f)
    }
}
