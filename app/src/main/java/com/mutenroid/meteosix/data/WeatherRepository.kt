package com.mutenroid.meteosix.data

import com.mutenroid.meteosix.domain.Forecast
import com.mutenroid.meteosix.domain.SolarDay
import com.mutenroid.meteosix.location.SavedLocation
import com.mutenroid.meteosix.location.locationKey

data class WeatherData(
    val forecast: Forecast,
    val solar: Map<String, SolarDay>,
    val updatedAt: Long,
    val demo: Boolean,
    val fromCache: Boolean = false,
    val cities: List<SavedLocation> = emptyList(),
    val activeIndex: Int = -1,
    val activeName: String? = null,
    val notice: String? = null,
)

class WeatherRepository(
    private val client: MeteoSixClient = MeteoSixClient(),
    private val cache: WeatherCacheRepository? = null,
) {
    suspend fun cached(
        latitude: Double,
        longitude: Double,
        days: Int = 4,
    ): WeatherData? {
        val cached = cache?.get(locationKey(latitude, longitude)) ?: return null
        return runCatching {
            val forecast = MeteoSixParser.parseForecast(cached.forecast, days)
            val solar = cached.solar?.let {
                runCatching { MeteoSixParser.parseSolarInfo(it) }.getOrNull()
            }.orEmpty()
            WeatherData(
                forecast = forecast,
                solar = solar,
                updatedAt = cached.updatedAt,
                demo = false,
                fromCache = true,
            )
        }.getOrNull()
    }

    suspend fun load(
        apiKey: String? = null,
        latitude: Double = 43.3623,
        longitude: Double = -8.4115,
        days: Int = 4,
        demo: Boolean = true,
    ): WeatherData {
        if (demo || apiKey.isNullOrBlank()) {
            return WeatherData(
                forecast = MeteoSixParser.parseForecast(MockData.forecast(), days),
                solar = MockData.solar(),
                updatedAt = System.currentTimeMillis(),
                demo = true,
            )
        }

        val key = requireNotNull(apiKey)
        val locationKey = locationKey(latitude, longitude)

        return try {
            val forecastResponse = client.fetchForecast(key, latitude, longitude, days)
            val solarResponse = runCatching {
                client.fetchSolarInfo(key, latitude, longitude, days)
            }.getOrNull()
            val forecast = MeteoSixParser.parseForecast(forecastResponse, days)
            val solar = solarResponse?.let {
                runCatching { MeteoSixParser.parseSolarInfo(it) }.getOrNull()
            }.orEmpty()
            val updatedAt = System.currentTimeMillis()

            cache?.put(locationKey, forecastResponse, solarResponse, updatedAt)

            WeatherData(
                forecast = forecast,
                solar = solar,
                updatedAt = updatedAt,
                demo = false,
            )
        } catch (error: Exception) {
            val cached = cache?.get(locationKey)
            if (cached != null) {
                val forecast = MeteoSixParser.parseForecast(cached.forecast, days)
                val solar = cached.solar?.let {
                    runCatching { MeteoSixParser.parseSolarInfo(it) }.getOrNull()
                }.orEmpty()
                WeatherData(
                    forecast = forecast,
                    solar = solar,
                    updatedAt = cached.updatedAt,
                    demo = false,
                    fromCache = true,
                )
            } else {
                throw error
            }
        }
    }
}
