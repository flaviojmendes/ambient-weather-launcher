package com.ambient.weatherlauncher.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CurrentWeatherResponse(
    val coord: CoordDto = CoordDto(),
    val weather: List<WeatherConditionDto> = emptyList(),
    val main: MainMetricsDto = MainMetricsDto(),
    val visibility: Int? = null,
    val wind: WindDto = WindDto(),
    val clouds: CloudsDto = CloudsDto(),
    val rain: PrecipVolumeDto? = null,
    val snow: PrecipVolumeDto? = null,
    val dt: Long = 0L,
    val sys: SysDto = SysDto(),
    val timezone: Int = 0,
    val name: String = ""
)

@Serializable
data class ForecastResponse(
    val list: List<ForecastItemDto> = emptyList(),
    val city: ForecastCityDto? = null
)

@Serializable
data class ForecastItemDto(
    val dt: Long = 0L,
    val main: MainMetricsDto = MainMetricsDto(),
    val weather: List<WeatherConditionDto> = emptyList(),
    val clouds: CloudsDto = CloudsDto(),
    val wind: WindDto = WindDto(),
    val visibility: Int? = null,
    val pop: Double = 0.0,
    val rain: PrecipVolumeDto? = null,
    val snow: PrecipVolumeDto? = null,
    @SerialName("dt_txt")
    val dtTxt: String? = null
)

@Serializable
data class PrecipVolumeDto(
    @SerialName("1h")
    val oneHour: Double? = null,
    @SerialName("3h")
    val threeHours: Double? = null
)

@Serializable
data class CoordDto(
    val lon: Double = 0.0,
    val lat: Double = 0.0
)

@Serializable
data class WeatherConditionDto(
    val id: Int = 800,
    val main: String = "Clear",
    val description: String = "céu limpo",
    val icon: String = "01d"
)

@Serializable
data class MainMetricsDto(
    val temp: Double = 0.0,
    @SerialName("feels_like")
    val feelsLike: Double = 0.0,
    @SerialName("temp_min")
    val tempMin: Double = 0.0,
    @SerialName("temp_max")
    val tempMax: Double = 0.0,
    val pressure: Int = 1013,
    @SerialName("sea_level")
    val seaLevel: Int? = null,
    @SerialName("grnd_level")
    val grndLevel: Int? = null,
    val humidity: Int = 50
)

@Serializable
data class WindDto(
    val speed: Double = 0.0,
    val deg: Int = 0,
    val gust: Double? = null
)

@Serializable
data class CloudsDto(
    val all: Int = 0
)

@Serializable
data class SysDto(
    val country: String = "",
    val sunrise: Long = 0L,
    val sunset: Long = 0L
)

@Serializable
data class ForecastCityDto(
    val name: String = "",
    val country: String = "",
    val timezone: Int = 0,
    val sunrise: Long = 0L,
    val sunset: Long = 0L
)

@Serializable
data class AirPollutionResponse(
    val list: List<AirPollutionItemDto> = emptyList()
)

@Serializable
data class AirPollutionItemDto(
    val main: AirPollutionMainDto = AirPollutionMainDto(),
    val components: AirPollutionComponentsDto = AirPollutionComponentsDto(),
    val dt: Long = 0L
)

@Serializable
data class AirPollutionMainDto(
    val aqi: Int = 1
)

@Serializable
data class AirPollutionComponentsDto(
    val co: Double? = null,
    val no: Double? = null,
    val no2: Double? = null,
    val o3: Double? = null,
    val so2: Double? = null,
    @SerialName("pm2_5")
    val pm25: Double? = null,
    val pm10: Double? = null,
    val nh3: Double? = null
)
