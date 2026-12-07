package com.ambient.weatherlauncher.data.repository

import com.ambient.weatherlauncher.BuildConfig
import com.ambient.weatherlauncher.data.api.OpenMeteoApiService
import com.ambient.weatherlauncher.data.api.OpenWeatherApiService
import com.ambient.weatherlauncher.data.model.AirPollutionResponse
import com.ambient.weatherlauncher.data.model.AirQualitySnapshot
import com.ambient.weatherlauncher.data.model.CurrentWeatherResponse
import com.ambient.weatherlauncher.data.model.DailyForecastPoint
import com.ambient.weatherlauncher.data.model.ExtendedWeatherMetrics
import com.ambient.weatherlauncher.data.model.ForecastResponse
import com.ambient.weatherlauncher.data.model.HourlyForecastPoint
import com.ambient.weatherlauncher.data.model.LauncherSettings
import com.ambient.weatherlauncher.data.model.LocationMode
import com.ambient.weatherlauncher.data.model.Minutely15Point
import com.ambient.weatherlauncher.data.model.OpenMeteoAirQualityResponse
import com.ambient.weatherlauncher.data.model.OpenMeteoForecastResponse
import com.ambient.weatherlauncher.data.model.WeatherSnapshot
import com.ambient.weatherlauncher.data.model.interpolateMinutelyCurve
import com.ambient.weatherlauncher.data.model.wmoCodeToOpenWeatherId
import com.ambient.weatherlauncher.ui.theme.appStrings
import com.ambient.weatherlauncher.ui.theme.openWeatherLangCode
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import java.io.IOException

sealed interface WeatherSyncResult {
    data class Success(val snapshot: WeatherSnapshot) : WeatherSyncResult
    data object MissingApiKey : WeatherSyncResult
    data object LocationPermissionRequired : WeatherSyncResult
    data class Error(val message: String) : WeatherSyncResult
}

class WeatherRepository(
    private val apiService: OpenWeatherApiService,
    private val openMeteoApiService: OpenMeteoApiService,
    private val preferencesStore: PreferencesStore,
    private val locationRepository: LocationRepository
) {
    val cachedWeatherFlow: Flow<WeatherSnapshot?> = preferencesStore.cachedWeatherFlow

    fun resolveEffectiveApiKey(settings: LauncherSettings): String {
        return settings.customApiKey.trim().ifBlank {
            BuildConfig.OPENWEATHER_API_KEY.trim()
        }
    }

    suspend fun refreshWeather(settings: LauncherSettings): WeatherSyncResult {
        val apiKey = resolveEffectiveApiKey(settings)
        if (apiKey.isBlank()) {
            return WeatherSyncResult.MissingApiKey
        }
        val strings = appStrings()
        val lang = openWeatherLangCode()

        return try {
            val (current, forecast) = when (settings.locationMode) {
                LocationMode.MANUAL_CITY -> {
                    val city = settings.manualCity.trim()
                    if (city.isBlank()) {
                        return WeatherSyncResult.Error(strings.enterCityError)
                    }
                    fetchByCity(city, apiKey, lang)
                }

                LocationMode.MANUAL_COORDINATES -> {
                    val lat = settings.manualLat
                    val lon = settings.manualLon
                    if (lat == null || lon == null) {
                        return WeatherSyncResult.Error(strings.enterValidCoordinatesError)
                    }
                    fetchByCoordinates(lat, lon, apiKey, lang)
                }

                LocationMode.AUTO_GPS -> {
                    when (val loc = locationRepository.fetchDeviceCoordinates()) {
                        is LocationFetchResult.Success -> {
                            preferencesStore.saveLastKnownLocation(loc.latitude, loc.longitude)
                            fetchByCoordinates(loc.latitude, loc.longitude, apiKey, lang)
                        }

                        LocationFetchResult.PermissionDenied -> {
                            val fallbackLat = settings.lastKnownLat
                            val fallbackLon = settings.lastKnownLon
                            val fallbackCity = settings.manualCity.trim()
                            when {
                                fallbackLat != null && fallbackLon != null -> {
                                    fetchByCoordinates(fallbackLat, fallbackLon, apiKey, lang)
                                }
                                fallbackCity.isNotBlank() -> {
                                    fetchByCity(fallbackCity, apiKey, lang)
                                }
                                else -> return WeatherSyncResult.LocationPermissionRequired
                            }
                        }

                        is LocationFetchResult.Unavailable -> {
                            val fallbackLat = settings.lastKnownLat
                            val fallbackLon = settings.lastKnownLon
                            val fallbackCity = settings.manualCity.trim()
                            when {
                                fallbackLat != null && fallbackLon != null -> {
                                    fetchByCoordinates(fallbackLat, fallbackLon, apiKey, lang)
                                }
                                fallbackCity.isNotBlank() -> {
                                    fetchByCity(fallbackCity, apiKey, lang)
                                }
                                else -> return WeatherSyncResult.Error(
                                    strings.configureCityFallbackFmt(loc.reason)
                                )
                            }
                        }
                    }
                }
            }

            val (airPollution, openMeteoForecast, openMeteoAir) = fetchSupplementalTelemetry(
                lat = current.coord.lat,
                lon = current.coord.lon,
                apiKey = apiKey
            )

            val snapshot = mapToSnapshot(
                current = current,
                forecast = forecast,
                airPollution = airPollution,
                openMeteoForecast = openMeteoForecast,
                openMeteoAir = openMeteoAir
            )
            preferencesStore.saveWeatherSnapshot(snapshot)
            WeatherSyncResult.Success(snapshot)
        } catch (http: HttpException) {
            val message = when (http.code()) {
                401 -> strings.invalidOpenWeatherKeyError
                404 -> strings.openWeatherNotFoundError
                429 -> strings.openWeatherRateLimitError
                else -> strings.openWeatherServerErrorFmt(http.code())
            }
            WeatherSyncResult.Error(message)
        } catch (_: IOException) {
            WeatherSyncResult.Error(strings.noInternetCachedError)
        } catch (e: Exception) {
            WeatherSyncResult.Error(e.localizedMessage ?: strings.unexpectedWeatherError)
        }
    }

    private suspend fun fetchByCoordinates(
        lat: Double,
        lon: Double,
        apiKey: String,
        lang: String
    ): Pair<CurrentWeatherResponse, ForecastResponse> = coroutineScope {
        val currentDeferred = async {
            apiService.getCurrentWeather(lat = lat, lon = lon, apiKey = apiKey, lang = lang)
        }
        val forecastDeferred = async {
            apiService.getForecast(lat = lat, lon = lon, apiKey = apiKey, lang = lang)
        }
        currentDeferred.await() to forecastDeferred.await()
    }

    private suspend fun fetchByCity(
        cityQuery: String,
        apiKey: String,
        lang: String
    ): Pair<CurrentWeatherResponse, ForecastResponse> = coroutineScope {
        val currentDeferred = async {
            apiService.getCurrentWeatherByCity(cityQuery = cityQuery, apiKey = apiKey, lang = lang)
        }
        val forecastDeferred = async {
            apiService.getForecastByCity(cityQuery = cityQuery, apiKey = apiKey, lang = lang)
        }
        currentDeferred.await() to forecastDeferred.await()
    }

    private suspend fun fetchSupplementalTelemetry(
        lat: Double,
        lon: Double,
        apiKey: String
    ): Triple<AirPollutionResponse?, OpenMeteoForecastResponse?, OpenMeteoAirQualityResponse?> = coroutineScope {
        val owAirDeferred = async {
            runCatching { apiService.getAirPollution(lat = lat, lon = lon, apiKey = apiKey) }.getOrNull()
        }
        val meteoDeferred = async {
            runCatching { openMeteoApiService.getExtendedForecast(latitude = lat, longitude = lon) }.getOrNull()
        }
        val meteoAirDeferred = async {
            runCatching { openMeteoApiService.getAirQuality(latitude = lat, longitude = lon) }.getOrNull()
        }
        Triple(owAirDeferred.await(), meteoDeferred.await(), meteoAirDeferred.await())
    }

    private fun mapToSnapshot(
        current: CurrentWeatherResponse,
        forecast: ForecastResponse,
        airPollution: AirPollutionResponse?,
        openMeteoForecast: OpenMeteoForecastResponse?,
        openMeteoAir: OpenMeteoAirQualityResponse?
    ): WeatherSnapshot {
        val condition = current.weather.firstOrNull()
        val nowSec = System.currentTimeMillis() / 1000L

        val upcoming = forecast.list
            .filter { it.dt > nowSec - 1800L }
            .ifEmpty { forecast.list }
            .take(8)
            .map { item ->
                val itemCond = item.weather.firstOrNull()
                HourlyForecastPoint(
                    timestampSec = item.dt,
                    tempCelsius = item.main.temp,
                    weatherId = itemCond?.id ?: 800,
                    iconCode = itemCond?.icon ?: "01d",
                    description = itemCond?.description.orEmpty(),
                    precipitationProbability = item.pop,
                    rainMm = item.rain?.threeHours ?: item.rain?.oneHour ?: 0.0,
                    snowMm = item.snow?.threeHours ?: item.snow?.oneHour ?: 0.0,
                    windSpeedMs = item.wind.speed,
                    windDeg = item.wind.deg,
                    humidityPercent = item.main.humidity
                )
            }

        val minutely15Steps = mapMinutely15(openMeteoForecast)
        val minutelyCurve = interpolateMinutelyCurve(
            steps = minutely15Steps,
            nowEpochSec = nowSec,
            currentRain1hMm = current.rain?.oneHour,
            currentSnow1hMm = current.snow?.oneHour
        )
        val dailyForecast = mapDailyForecast(openMeteoForecast)
        val extendedMetrics = mapExtendedMetrics(openMeteoForecast, minutely15Steps)
        val airQuality = mapAirQuality(airPollution, openMeteoAir)

        val sunrise = current.sys.sunrise.takeIf { it > 0L }
            ?: forecast.city?.sunrise?.takeIf { it > 0L }
            ?: dailyForecast.firstOrNull()?.sunriseSec
            ?: 0L
        val sunset = current.sys.sunset.takeIf { it > 0L }
            ?: forecast.city?.sunset?.takeIf { it > 0L }
            ?: dailyForecast.firstOrNull()?.sunsetSec
            ?: 0L

        val resolvedTempMin = listOfNotNull(
            current.main.tempMin.takeIf { it < current.main.tempMax },
            dailyForecast.firstOrNull()?.tempMinCelsius
        ).firstOrNull() ?: current.main.tempMin
        val resolvedTempMax = listOfNotNull(
            current.main.tempMax.takeIf { it > current.main.tempMin },
            dailyForecast.firstOrNull()?.tempMaxCelsius
        ).firstOrNull() ?: current.main.tempMax

        val strings = appStrings()
        return WeatherSnapshot(
            cityName = current.name.ifBlank { forecast.city?.name ?: strings.currentLocationFallback },
            countryCode = current.sys.country.ifBlank { forecast.city?.country ?: "" },
            latitude = current.coord.lat,
            longitude = current.coord.lon,
            weatherId = condition?.id ?: 800,
            weatherMain = condition?.main ?: "Clear",
            weatherDescription = condition?.description?.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase() else it.toString()
            } ?: strings.clearSkyFallback,
            iconCode = condition?.icon ?: "01d",
            tempCelsius = current.main.temp,
            feelsLikeCelsius = current.main.feelsLike,
            tempMinCelsius = resolvedTempMin,
            tempMaxCelsius = resolvedTempMax,
            humidityPercent = current.main.humidity,
            windSpeedMs = current.wind.speed,
            windDeg = current.wind.deg,
            cloudCoveragePercent = current.clouds.all,
            observationTimestampSec = current.dt,
            sunriseTimestampSec = sunrise,
            sunsetTimestampSec = sunset,
            timezoneOffsetSec = current.timezone,
            hourlyForecast = upcoming,
            fetchedAtMillis = System.currentTimeMillis(),
            pressureHpa = current.main.pressure,
            seaLevelPressureHpa = current.main.seaLevel,
            groundLevelPressureHpa = current.main.grndLevel,
            visibilityMeters = current.visibility ?: openMeteoForecast?.current?.visibility?.toInt(),
            windGustMs = current.wind.gust ?: openMeteoForecast?.current?.windGusts10m?.div(3.6),
            rain1hMm = current.rain?.oneHour,
            rain3hMm = current.rain?.threeHours,
            snow1hMm = current.snow?.oneHour,
            snow3hMm = current.snow?.threeHours,
            extendedMetrics = extendedMetrics,
            minutelyRain = minutelyCurve,
            minutely15Steps = minutely15Steps,
            dailyForecast = dailyForecast,
            airQuality = airQuality
        )
    }

    private fun mapMinutely15(response: OpenMeteoForecastResponse?): List<Minutely15Point> {
        val m = response?.minutely15 ?: return emptyList()
        return m.time.indices.map { i ->
            Minutely15Point(
                timestampSec = m.time[i],
                precipMm = m.precipitation.getOrNull(i) ?: 0.0,
                rainMm = m.rain.getOrNull(i) ?: 0.0,
                showersMm = m.showers.getOrNull(i) ?: 0.0,
                snowfallCm = m.snowfall.getOrNull(i) ?: 0.0,
                windSpeedKmh = m.windSpeed10m.getOrNull(i),
                windGustsKmh = m.windGusts10m.getOrNull(i),
                visibilityMeters = m.visibility.getOrNull(i),
                freezingLevelMeters = m.freezingLevelHeight.getOrNull(i)
            )
        }
    }

    private fun mapDailyForecast(response: OpenMeteoForecastResponse?): List<DailyForecastPoint> {
        val d = response?.daily ?: return emptyList()
        return d.time.indices.map { i ->
            val wmo = d.weatherCode.getOrNull(i) ?: 3
            DailyForecastPoint(
                timestampSec = d.time[i],
                weatherId = wmoCodeToOpenWeatherId(wmo),
                wmoCode = wmo,
                tempMinCelsius = d.temperature2mMin.getOrNull(i) ?: 0.0,
                tempMaxCelsius = d.temperature2mMax.getOrNull(i) ?: 0.0,
                apparentMinCelsius = d.apparentTemperatureMin.getOrNull(i),
                apparentMaxCelsius = d.apparentTemperatureMax.getOrNull(i),
                precipProbabilityMax = d.precipitationProbabilityMax.getOrNull(i) ?: 0,
                precipSumMm = d.precipitationSum.getOrNull(i) ?: 0.0,
                snowfallSumCm = d.snowfallSum.getOrNull(i) ?: 0.0,
                uvIndexMax = d.uvIndexMax.getOrNull(i),
                windMaxKmh = d.windSpeed10mMax.getOrNull(i),
                windGustsMaxKmh = d.windGusts10mMax.getOrNull(i),
                sunriseSec = d.sunrise.getOrNull(i),
                sunsetSec = d.sunset.getOrNull(i)
            )
        }
    }

    private fun mapExtendedMetrics(
        response: OpenMeteoForecastResponse?,
        minutely15Steps: List<Minutely15Point>
    ): ExtendedWeatherMetrics? {
        if (response == null) return null
        val cur = response.current
        val daily = response.daily
        val snowDepthCm = cur?.snowDepth?.let { it * 100.0 }
        return ExtendedWeatherMetrics(
            dewPointCelsius = cur?.dewPoint2m,
            uvIndex = cur?.uvIndex,
            surfacePressureHpa = cur?.surfacePressure,
            pressureMslHpa = cur?.pressureMsl,
            currentRainMm = cur?.rain,
            currentShowersMm = cur?.showers,
            currentSnowfallCm = cur?.snowfall,
            snowDepthCm = snowDepthCm,
            cloudLowPercent = cur?.cloudCoverLow,
            cloudMidPercent = cur?.cloudCoverMid,
            cloudHighPercent = cur?.cloudCoverHigh,
            capeJoulesPerKg = cur?.cape,
            shortwaveRadiationWm2 = cur?.shortwaveRadiation,
            freezingLevelMeters = minutely15Steps.firstOrNull()?.freezingLevelMeters,
            elevationMeters = response.elevation,
            todayDaylightSeconds = daily?.daylightDuration?.firstOrNull(),
            todaySunshineSeconds = daily?.sunshineDuration?.firstOrNull(),
            todayPrecipHours = daily?.precipitationHours?.firstOrNull(),
            todayPrecipSumMm = daily?.precipitationSum?.firstOrNull(),
            todayRainSumMm = daily?.rainSum?.firstOrNull(),
            todaySnowfallSumCm = daily?.snowfallSum?.firstOrNull(),
            todayUvMax = daily?.uvIndexMax?.firstOrNull(),
            todayWindMaxKmh = daily?.windSpeed10mMax?.firstOrNull(),
            todayWindGustMaxKmh = daily?.windGusts10mMax?.firstOrNull(),
            todayDominantWindDeg = daily?.windDirection10mDominant?.firstOrNull()
        )
    }

    private fun mapAirQuality(
        owAir: AirPollutionResponse?,
        meteoAir: OpenMeteoAirQualityResponse?
    ): AirQualitySnapshot? {
        val owItem = owAir?.list?.firstOrNull()
        val om = meteoAir?.current
        if (owItem == null && om == null) return null
        return AirQualitySnapshot(
            openWeatherAqi = owItem?.main?.aqi,
            europeanAqi = om?.europeanAqi,
            usAqi = om?.usAqi,
            pm25 = om?.pm25 ?: owItem?.components?.pm25,
            pm10 = om?.pm10 ?: owItem?.components?.pm10,
            ozone = om?.ozone ?: owItem?.components?.o3,
            no2 = om?.nitrogenDioxide ?: owItem?.components?.no2,
            so2 = om?.sulphurDioxide ?: owItem?.components?.so2,
            co = om?.carbonMonoxide ?: owItem?.components?.co,
            nh3 = owItem?.components?.nh3,
            dust = om?.dust,
            alderPollen = om?.alderPollen,
            birchPollen = om?.birchPollen,
            grassPollen = om?.grassPollen,
            mugwortPollen = om?.mugwortPollen,
            olivePollen = om?.olivePollen,
            ragweedPollen = om?.ragweedPollen
        )
    }
}
