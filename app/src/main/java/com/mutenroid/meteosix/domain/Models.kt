package com.mutenroid.meteosix.domain

data class Place(
    val id: String?,
    val name: String?,
    val municipality: String?,
    val province: String?,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

data class ForecastPoint(
    val timeInstant: String,
    val epochSeconds: Long,
    val sky: String?,
    val temperature: Double?,
    val windSpeed: Double?,
    val windDirection: Double?,
    val precipitation: Double?,
    val humidity: Double?,
    val pressure: Double?,
    val cloudCover: Double?,
)

data class DayForecast(
    val dateKey: String,
    val epochSeconds: Long,
    val temperatureMin: Double?,
    val temperatureMax: Double?,
    val precipitation: Double,
    val sky: String?,
)

data class Forecast(
    val place: Place,
    val current: ForecastPoint,
    val hours: List<ForecastPoint>,
    val days: List<DayForecast>,
    val points: List<ForecastPoint>,
)

data class SolarDay(
    val sunrise: Long,
    val sunset: Long,
)
