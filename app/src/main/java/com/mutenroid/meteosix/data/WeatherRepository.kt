package com.mutenroid.meteosix.data

import com.mutenroid.meteosix.domain.Forecast
import com.mutenroid.meteosix.domain.SolarDay

data class WeatherData(
    val forecast: Forecast,
    val solar: Map<String, SolarDay>,
    val updatedAt: Long,
    val demo: Boolean,
)

class WeatherRepository(
    private val client: MeteoSixClient = MeteoSixClient(),
) {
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
        val forecast = MeteoSixParser.parseForecast(
            client.fetchForecast(key, latitude, longitude, days),
            days,
        )
        val solar = try {
            MeteoSixParser.parseSolarInfo(
                client.fetchSolarInfo(key, latitude, longitude, days),
            )
        } catch (_: Exception) {
            emptyMap()
        }

        return WeatherData(
            forecast = forecast,
            solar = solar,
            updatedAt = System.currentTimeMillis(),
            demo = false,
        )
    }
}
