package com.ambient.weatherlauncher.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenMeteoForecastResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @SerialName("utc_offset_seconds")
    val utcOffsetSeconds: Int = 0,
    val elevation: Double? = null,
    val current: OpenMeteoCurrentDto? = null,
    @SerialName("minutely_15")
    val minutely15: OpenMeteoMinutely15Dto? = null,
    val daily: OpenMeteoDailyDto? = null
)

@Serializable
data class OpenMeteoCurrentDto(
    val time: Long = 0L,
    @SerialName("dew_point_2m")
    val dewPoint2m: Double? = null,
    @SerialName("pressure_msl")
    val pressureMsl: Double? = null,
    @SerialName("surface_pressure")
    val surfacePressure: Double? = null,
    val rain: Double? = null,
    val showers: Double? = null,
    val snowfall: Double? = null,
    @SerialName("snow_depth")
    val snowDepth: Double? = null,
    @SerialName("uv_index")
    val uvIndex: Double? = null,
    val visibility: Double? = null,
    @SerialName("wind_speed_10m")
    val windSpeed10m: Double? = null,
    @SerialName("wind_gusts_10m")
    val windGusts10m: Double? = null,
    @SerialName("wind_direction_10m")
    val windDirection10m: Int? = null,
    @SerialName("cloud_cover_low")
    val cloudCoverLow: Int? = null,
    @SerialName("cloud_cover_mid")
    val cloudCoverMid: Int? = null,
    @SerialName("cloud_cover_high")
    val cloudCoverHigh: Int? = null,
    val cape: Double? = null,
    @SerialName("shortwave_radiation")
    val shortwaveRadiation: Double? = null
)

@Serializable
data class OpenMeteoMinutely15Dto(
    val time: List<Long> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    val rain: List<Double?> = emptyList(),
    val showers: List<Double?> = emptyList(),
    val snowfall: List<Double?> = emptyList(),
    @SerialName("wind_speed_10m")
    val windSpeed10m: List<Double?> = emptyList(),
    @SerialName("wind_gusts_10m")
    val windGusts10m: List<Double?> = emptyList(),
    val visibility: List<Double?> = emptyList(),
    @SerialName("freezing_level_height")
    val freezingLevelHeight: List<Double?> = emptyList()
)

@Serializable
data class OpenMeteoDailyDto(
    val time: List<Long> = emptyList(),
    @SerialName("weather_code")
    val weatherCode: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max")
    val temperature2mMax: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min")
    val temperature2mMin: List<Double?> = emptyList(),
    @SerialName("apparent_temperature_max")
    val apparentTemperatureMax: List<Double?> = emptyList(),
    @SerialName("apparent_temperature_min")
    val apparentTemperatureMin: List<Double?> = emptyList(),
    val sunrise: List<Long?> = emptyList(),
    val sunset: List<Long?> = emptyList(),
    @SerialName("daylight_duration")
    val daylightDuration: List<Double?> = emptyList(),
    @SerialName("sunshine_duration")
    val sunshineDuration: List<Double?> = emptyList(),
    @SerialName("uv_index_max")
    val uvIndexMax: List<Double?> = emptyList(),
    @SerialName("precipitation_sum")
    val precipitationSum: List<Double?> = emptyList(),
    @SerialName("rain_sum")
    val rainSum: List<Double?> = emptyList(),
    @SerialName("showers_sum")
    val showersSum: List<Double?> = emptyList(),
    @SerialName("snowfall_sum")
    val snowfallSum: List<Double?> = emptyList(),
    @SerialName("precipitation_hours")
    val precipitationHours: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max")
    val precipitationProbabilityMax: List<Int?> = emptyList(),
    @SerialName("wind_speed_10m_max")
    val windSpeed10mMax: List<Double?> = emptyList(),
    @SerialName("wind_gusts_10m_max")
    val windGusts10mMax: List<Double?> = emptyList(),
    @SerialName("wind_direction_10m_dominant")
    val windDirection10mDominant: List<Int?> = emptyList()
)

@Serializable
data class OpenMeteoAirQualityResponse(
    val current: OpenMeteoAirQualityCurrentDto? = null
)

@Serializable
data class OpenMeteoAirQualityCurrentDto(
    @SerialName("european_aqi")
    val europeanAqi: Int? = null,
    @SerialName("us_aqi")
    val usAqi: Int? = null,
    val pm10: Double? = null,
    @SerialName("pm2_5")
    val pm25: Double? = null,
    @SerialName("carbon_monoxide")
    val carbonMonoxide: Double? = null,
    @SerialName("nitrogen_dioxide")
    val nitrogenDioxide: Double? = null,
    @SerialName("sulphur_dioxide")
    val sulphurDioxide: Double? = null,
    val ozone: Double? = null,
    val dust: Double? = null,
    @SerialName("uv_index")
    val uvIndex: Double? = null,
    @SerialName("alder_pollen")
    val alderPollen: Double? = null,
    @SerialName("birch_pollen")
    val birchPollen: Double? = null,
    @SerialName("grass_pollen")
    val grassPollen: Double? = null,
    @SerialName("mugwort_pollen")
    val mugwortPollen: Double? = null,
    @SerialName("olive_pollen")
    val olivePollen: Double? = null,
    @SerialName("ragweed_pollen")
    val ragweedPollen: Double? = null
)
