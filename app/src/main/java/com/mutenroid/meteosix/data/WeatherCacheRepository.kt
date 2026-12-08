package com.mutenroid.meteosix.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mutenroid.meteosix.settings.weatherCacheDataStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class CachedWeather(
    val forecast: MeteoSixResponse,
    val solar: MeteoSixResponse? = null,
    val updatedAt: Long,
)

class WeatherCacheRepository(context: Context) {
    private val dataStore = context.weatherCacheDataStore
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun put(
        locationKey: String,
        forecast: MeteoSixResponse,
        solar: MeteoSixResponse?,
        updatedAt: Long,
    ) {
        val cached = CachedWeather(
            forecast = forecast,
            solar = solar,
            updatedAt = updatedAt,
        )
        dataStore.edit { preferences ->
            preferences[key(locationKey)] =
                json.encodeToString(CachedWeather.serializer(), cached)
        }
    }

    suspend fun get(locationKey: String): CachedWeather? {
        val raw = dataStore.data.first()[key(locationKey)] ?: return null
        return try {
            json.decodeFromString(CachedWeather.serializer(), raw)
        } catch (_: Exception) {
            null
        }
    }

    private fun key(locationKey: String) =
        stringPreferencesKey("cache_$locationKey")
}
