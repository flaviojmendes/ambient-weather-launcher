package com.ambient.weatherlauncher.data.api

import com.ambient.weatherlauncher.BuildConfig
import com.ambient.weatherlauncher.data.model.OpenMeteoAirQualityResponse
import com.ambient.weatherlauncher.data.model.OpenMeteoForecastResponse
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface OpenMeteoApiService {

    @GET("v1/forecast")
    suspend fun getExtendedForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = CURRENT_FIELDS,
        @Query("minutely_15") minutely15: String = MINUTELY_15_FIELDS,
        @Query("daily") daily: String = DAILY_FIELDS,
        @Query("forecast_minutely_15") forecastMinutely15: Int = 16,
        @Query("forecast_days") forecastDays: Int = 7,
        @Query("timezone") timezone: String = "auto",
        @Query("timeformat") timeFormat: String = "unixtime"
    ): OpenMeteoForecastResponse

    @GET
    suspend fun getAirQuality(
        @Url url: String = AIR_QUALITY_URL,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = AIR_QUALITY_FIELDS,
        @Query("timeformat") timeFormat: String = "unixtime"
    ): OpenMeteoAirQualityResponse

    companion object {
        private const val CURRENT_FIELDS =
            "dew_point_2m,pressure_msl,surface_pressure,rain,showers,snowfall,snow_depth," +
                "uv_index,visibility,wind_speed_10m,wind_gusts_10m,wind_direction_10m," +
                "cloud_cover_low,cloud_cover_mid,cloud_cover_high,cape,shortwave_radiation"

        private const val MINUTELY_15_FIELDS =
            "precipitation,rain,showers,snowfall,wind_speed_10m,wind_gusts_10m,visibility,freezing_level_height"

        private const val DAILY_FIELDS =
            "weather_code,temperature_2m_max,temperature_2m_min,apparent_temperature_max," +
                "apparent_temperature_min,sunrise,sunset,daylight_duration,sunshine_duration," +
                "uv_index_max,precipitation_sum,rain_sum,showers_sum,snowfall_sum," +
                "precipitation_hours,precipitation_probability_max,wind_speed_10m_max," +
                "wind_gusts_10m_max,wind_direction_10m_dominant"

        private const val AIR_QUALITY_URL = "https://air-quality-api.open-meteo.com/v1/air-quality"
        private const val AIR_QUALITY_FIELDS =
            "european_aqi,us_aqi,pm10,pm2_5,carbon_monoxide,nitrogen_dioxide," +
                "sulphur_dioxide,ozone,dust,uv_index,alder_pollen,birch_pollen," +
                "grass_pollen,mugwort_pollen,olive_pollen,ragweed_pollen"
    }
}

object OpenMeteoClientFactory {
    private const val BASE_URL = "https://api.open-meteo.com/"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun create(): OpenMeteoApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json; charset=UTF-8".toMediaType()))
            .build()
            .create(OpenMeteoApiService::class.java)
    }
}
