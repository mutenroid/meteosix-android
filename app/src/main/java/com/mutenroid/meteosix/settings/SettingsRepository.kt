package com.mutenroid.meteosix.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mutenroid.meteosix.location.MAIN_LOCATION
import com.mutenroid.meteosix.location.SavedLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

data class AppSettings(
    val apiKey: String? = null,
    val demoMode: Boolean = true,
    val forecastDays: Int = 4,
    val refreshMinutes: Int = 30,
    val followLocation: Boolean = false,
    val themeMode: String = "system",
    val activeIndex: Int = MAIN_LOCATION,
    val cities: List<SavedLocation> = emptyList(),
)

class SettingsRepository(
    context: Context,
    private val cipher: ApiKeyCipher = ApiKeyCipher(),
) {
    private val dataStore = context.settingsDataStore
    private val json = Json { ignoreUnknownKeys = true }

    val settings: Flow<AppSettings> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { preferences ->
            val cipherText = preferences[KEY_CIPHER]
            val iv = preferences[KEY_IV]
            AppSettings(
                apiKey = if (cipherText != null && iv != null) {
                    cipher.decrypt(cipherText, iv)
                } else {
                    null
                },
                demoMode = preferences[KEY_DEMO] ?: true,
                forecastDays = (preferences[KEY_DAYS] ?: 4).coerceIn(1, 7),
                refreshMinutes = (preferences[KEY_REFRESH] ?: 30).coerceIn(15, 240),
                followLocation = preferences[KEY_FOLLOW] ?: false,
                themeMode = preferences[KEY_THEME] ?: "system",
                activeIndex = preferences[KEY_ACTIVE] ?: MAIN_LOCATION,
                cities = decodeCities(preferences[KEY_CITIES]),
            )
        }

    suspend fun setApiKey(value: String?) {
        val trimmed = value?.trim()
        dataStore.edit { preferences ->
            if (trimmed.isNullOrBlank()) {
                preferences.remove(KEY_CIPHER)
                preferences.remove(KEY_IV)
            } else {
                val (cipherText, iv) = cipher.encrypt(trimmed)
                preferences[KEY_CIPHER] = cipherText
                preferences[KEY_IV] = iv
            }
        }
    }

    suspend fun setDemoMode(enabled: Boolean) {
        dataStore.edit { it[KEY_DEMO] = enabled }
    }

    suspend fun setForecastDays(days: Int) {
        dataStore.edit { it[KEY_DAYS] = days.coerceIn(1, 7) }
    }

    suspend fun setRefreshMinutes(minutes: Int) {
        dataStore.edit { it[KEY_REFRESH] = minutes.coerceIn(15, 240) }
    }

    suspend fun setFollowLocation(enabled: Boolean) {
        dataStore.edit { it[KEY_FOLLOW] = enabled }
    }

    suspend fun setThemeMode(mode: String) {
        val normalized = when (mode) {
            "light", "dark" -> mode
            else -> "system"
        }
        dataStore.edit { it[KEY_THEME] = normalized }
    }

    suspend fun setActiveCity(index: Int) {
        dataStore.edit { it[KEY_ACTIVE] = index }
    }

    suspend fun addCity(city: SavedLocation): Int {
        var index = -1
        dataStore.edit { preferences ->
            val cities = decodeCities(preferences[KEY_CITIES]).toMutableList()
            val existing = cities.indexOfFirst {
                it.latitude == city.latitude && it.longitude == city.longitude
            }
            if (existing >= 0) {
                index = existing
            } else {
                cities.add(city)
                index = cities.lastIndex
                preferences[KEY_CITIES] = encodeCities(cities)
            }
        }
        return index
    }

    suspend fun removeCity(index: Int) {
        dataStore.edit { preferences ->
            val cities = decodeCities(preferences[KEY_CITIES]).toMutableList()
            if (index !in cities.indices) return@edit

            cities.removeAt(index)
            preferences[KEY_CITIES] = encodeCities(cities)

            val active = preferences[KEY_ACTIVE] ?: MAIN_LOCATION
            preferences[KEY_ACTIVE] = when {
                active == index -> MAIN_LOCATION
                active > index -> active - 1
                else -> active
            }
        }
    }

    private fun decodeCities(raw: String?): List<SavedLocation> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString(
                ListSerializer(SavedLocation.serializer()),
                raw,
            )
        } catch (_: SerializationException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }

    private fun encodeCities(cities: List<SavedLocation>): String =
        json.encodeToString(ListSerializer(SavedLocation.serializer()), cities)

    private companion object {
        val KEY_CIPHER = stringPreferencesKey("api_key_cipher")
        val KEY_IV = stringPreferencesKey("api_key_iv")
        val KEY_DEMO = booleanPreferencesKey("demo_mode")
        val KEY_DAYS = intPreferencesKey("forecast_days")
        val KEY_REFRESH = intPreferencesKey("refresh_minutes")
        val KEY_FOLLOW = booleanPreferencesKey("follow_location")
        val KEY_THEME = stringPreferencesKey("theme_mode")
        val KEY_ACTIVE = intPreferencesKey("active_city")
        val KEY_CITIES = stringPreferencesKey("saved_cities")
    }
}
