package com.mutenroid.meteosix.data

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherCacheTest {
    @Test
    fun `la cache serializa y recupera la respuesta`() {
        val json = Json { ignoreUnknownKeys = true }
        val fixture = checkNotNull(javaClass.getResource("/forecast.json"))
            .readText()
        val response = json.decodeFromString(MeteoSixResponse.serializer(), fixture)
        val cached = CachedWeather(
            forecast = response,
            solar = null,
            updatedAt = 123L,
        )

        val encoded = json.encodeToString(CachedWeather.serializer(), cached)
        val decoded = json.decodeFromString(CachedWeather.serializer(), encoded)

        assertEquals(1, decoded.forecast.features?.size)
        assertEquals(123L, decoded.updatedAt)
    }
}
