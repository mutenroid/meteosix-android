package com.mutenroid.meteosix.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mutenroid.meteosix.data.MeteoSixException
import com.mutenroid.meteosix.di.AppContainer
import com.mutenroid.meteosix.domain.Place
import com.mutenroid.meteosix.location.DEFAULT_LOCATION
import com.mutenroid.meteosix.location.SavedLocation
import com.mutenroid.meteosix.location.matchesLocationName
import com.mutenroid.meteosix.location.normalizeSearchText
import com.mutenroid.meteosix.location.placeQueryVariants
import com.mutenroid.meteosix.settings.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class Notice(
    val text: String,
    val isError: Boolean = false,
)

data class CitiesUiState(
    val cities: List<SavedLocation> = emptyList(),
    val activeIndex: Int = -1,
    val apiKeyConfigured: Boolean = false,
    val demoMode: Boolean = true,
    val query: String = "",
    val results: List<Place> = emptyList(),
    val searching: Boolean = false,
    val notice: Notice? = null,
)

class CitiesViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val settings = container.settings.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null,
    )
    private val query = MutableStateFlow("")
    private val results = MutableStateFlow<List<Place>>(emptyList())
    private val searching = MutableStateFlow(false)
    private val notice = MutableStateFlow<Notice?>(null)

    val state: StateFlow<CitiesUiState> = combine(
        settings,
        query,
        results,
        searching,
        notice,
    ) { settings, query, results, searching, notice ->
        CitiesUiState(
            cities = settings?.cities.orEmpty(),
            activeIndex = settings?.activeIndex ?: -1,
            apiKeyConfigured = !settings?.apiKey.isNullOrBlank(),
            demoMode = settings?.demoMode ?: true,
            query = query,
            results = results,
            searching = searching,
            notice = notice,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CitiesUiState(),
    )

    fun onQueryChange(value: String) {
        query.value = value
        notice.value = null
    }

    fun search() {
        val current = settings.value ?: AppSettings()
        val queryText = query.value.trim()
        if (queryText.isBlank()) return
        val key = current.apiKey

        // Sin clave no hay API, pero A Coruña siempre se puede añadir porque es
        // la ubicación por defecto y no necesita búsqueda remota.
        if (key.isNullOrBlank()) {
            val fallback = defaultPlace(queryText)
            if (fallback != null) {
                results.value = listOf(fallback)
                notice.value = Notice("Modo demostración: puedes añadir A Coruña.")
            } else {
                results.value = emptyList()
                notice.value = Notice(
                    "Configura la clave API en Ajustes para buscar ubicaciones.",
                    isError = true,
                )
            }
            return
        }

        viewModelScope.launch {
            searching.value = true
            results.value = emptyList()
            notice.value = null
            try {
                val found = findPlaces(queryText, key).toMutableList()
                val defaultName = normalizeSearchText(DEFAULT_LOCATION.name)
                if (matchesLocationName(DEFAULT_LOCATION, queryText) &&
                    found.none { normalizeSearchText(it.name.orEmpty()) == defaultName }
                ) {
                    found.add(0, defaultPlace())
                }
                results.value = found
                notice.value = if (found.isEmpty()) {
                    Notice("No se encontraron ubicaciones.")
                } else {
                    null
                }
            } catch (error: MeteoSixException) {
                val fallback = defaultPlace(queryText)
                if (fallback != null) {
                    results.value = listOf(fallback)
                    notice.value = Notice(
                        "No se pudo buscar con la API. Puedes añadir A Coruña.",
                    )
                } else {
                    notice.value = Notice(messageFor(error), isError = true)
                }
            } catch (_: Exception) {
                val fallback = defaultPlace(queryText)
                if (fallback != null) {
                    results.value = listOf(fallback)
                    notice.value = Notice(
                        "No se pudo buscar con la API. Puedes añadir A Coruña.",
                    )
                } else {
                    notice.value = Notice(
                        "No se pudo buscar. Revisa la conexión.",
                        isError = true,
                    )
                }
            } finally {
                searching.value = false
            }
        }
    }

    fun add(place: Place) {
        val latitude = place.latitude
        val longitude = place.longitude
        if (latitude == null || longitude == null) {
            notice.value = Notice(
                "La ubicación no tiene coordenadas.",
                isError = true,
            )
            return
        }

        val city = SavedLocation(
            name = place.name ?: place.municipality ?: "Ubicación",
            municipality = place.municipality ?: "",
            latitude = latitude,
            longitude = longitude,
        )

        viewModelScope.launch {
            val index = container.settings.addCity(city)
            container.settings.setActiveCity(index)
            notice.value = Notice("Ubicación añadida.")
        }
    }

    fun select(index: Int, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            container.settings.setActiveCity(index)
            onDone()
        }
    }

    fun remove(index: Int) {
        viewModelScope.launch {
            container.settings.removeCity(index)
        }
    }

    private suspend fun findPlaces(query: String, key: String): List<Place> {
        for (variant in placeQueryVariants(query)) {
            val results = container.client.findPlaces(variant, key)
            if (results.isNotEmpty()) return results
        }
        return emptyList()
    }

    private fun defaultPlace(query: String): Place? =
        if (matchesLocationName(DEFAULT_LOCATION, query)) defaultPlace() else null

    private fun defaultPlace(): Place = Place(
        id = null,
        name = DEFAULT_LOCATION.name,
        municipality = DEFAULT_LOCATION.municipality,
        province = null,
        latitude = DEFAULT_LOCATION.latitude,
        longitude = DEFAULT_LOCATION.longitude,
    )

    private fun messageFor(error: MeteoSixException): String = when (error.code) {
        "005", "006" -> "La clave API no es válida."
        "217" -> "MeteoSix solo cubre Galicia."
        else -> error.message ?: "Error de MeteoSix."
    }
}
