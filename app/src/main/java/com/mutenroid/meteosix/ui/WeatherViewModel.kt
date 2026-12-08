package com.mutenroid.meteosix.ui

import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mutenroid.meteosix.data.MeteoSixException
import com.mutenroid.meteosix.data.WeatherData
import com.mutenroid.meteosix.di.AppContainer
import com.mutenroid.meteosix.location.DEFAULT_LOCATION
import com.mutenroid.meteosix.location.SavedLocation
import com.mutenroid.meteosix.location.formatPlace
import com.mutenroid.meteosix.location.locationKey
import com.mutenroid.meteosix.settings.AppSettings
import com.mutenroid.meteosix.widget.WeatherWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val data: WeatherData) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
    data object Empty : WeatherUiState
}

class WeatherViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private data class Target(
        val key: String,
        val latitude: Double,
        val longitude: Double,
        val city: SavedLocation?,
        val isLocation: Boolean,
    )

    private val _state = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    private val _refreshing = MutableStateFlow(false)
    private val cityData = mutableMapOf<String, WeatherData>()
    private var lastSettings: AppSettings? = null

    val state: StateFlow<WeatherUiState> = _state.asStateFlow()
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            loadAll(showLoading = _state.value !is WeatherUiState.Success)
        }
    }

    fun selectCity(index: Int) {
        viewModelScope.launch { selectCityNow(index) }
    }

    fun refreshIfSettingsChanged() {
        viewModelScope.launch {
            val settings = container.settings.settings.first()
            val previous = lastSettings

            if (previous == null) {
                loadAll()
                return@launch
            }

            val configChanged = settings.apiKey != previous.apiKey ||
                settings.demoMode != previous.demoMode ||
                settings.forecastDays != previous.forecastDays ||
                settings.refreshMinutes != previous.refreshMinutes ||
                settings.followLocation != previous.followLocation

            when {
                configChanged -> loadAll()
                settings.activeIndex != previous.activeIndex ->
                    selectCityNow(settings.activeIndex)

                else -> lastSettings = settings
            }
        }
    }

    fun onReturnFromCities() {
        viewModelScope.launch {
            val settings = container.settings.settings.first()
            val previous = lastSettings

            if (previous == null) {
                loadAll()
                return@launch
            }

            when {
                settings.cities != previous.cities -> loadAll()
                settings.activeIndex != previous.activeIndex ->
                    selectCityNow(settings.activeIndex)

                else -> lastSettings = settings
            }
        }
    }

    private suspend fun selectCityNow(index: Int) {
        val settings = container.settings.settings.first()
        val city = settings.cities.getOrNull(index) ?: return

        container.settings.setFollowLocation(false)
        container.settings.setActiveCity(index)
        val updated = settings.copy(followLocation = false, activeIndex = index)
        val key = locationKey(city.latitude, city.longitude)
        val data = container.weather.cached(
            city.latitude,
            city.longitude,
            settings.forecastDays,
        ) ?: cityData[key]

        if (data == null) {
            lastSettings = updated
            _state.value = WeatherUiState.Error(
                "Sin datos para esta ciudad. Pulsa Actualizar para cargarla.",
            )
            return
        }

        cityData[key] = data
        lastSettings = updated
        display(
            Target(key, city.latitude, city.longitude, city, isLocation = false),
            updated,
        )
        runCatching { WeatherWidget().updateAll(container.context) }
    }

    private suspend fun loadAll(
        showLoading: Boolean = false,
        showRefreshing: Boolean = true,
    ) {
        if (showLoading) {
            _state.value = WeatherUiState.Loading
        }
        if (showRefreshing) {
            _refreshing.value = true
        }

        try {
            val settings = container.settings.settings.first()
            val location = if (settings.followLocation) {
                container.location.lastKnownInGalicia()
            } else {
                null
            }
            val targets = buildTargets(settings, location)
            val activeTarget = activeTarget(settings, location, targets)
            val loaded = LinkedHashMap<String, WeatherData>()

            for (target in targets.values) {
                loaded[target.key] = container.weather.load(
                    apiKey = settings.apiKey,
                    latitude = target.latitude,
                    longitude = target.longitude,
                    days = settings.forecastDays,
                    demo = settings.demoMode || settings.apiKey.isNullOrBlank(),
                )
            }

            cityData.clear()
            cityData.putAll(loaded)
            lastSettings = settings
            if (activeTarget != null) {
                display(activeTarget, settings)
            }
            runCatching { WeatherWidget().updateAll(container.context) }
        } catch (error: MeteoSixException) {
            if (error.code == "005" || error.code == "006") {
                activateDemo()
            } else {
                _state.value = WeatherUiState.Error(
                    error.message ?: "No se pudo cargar la previsión.",
                )
            }
        } catch (_: Exception) {
            _state.value = WeatherUiState.Error(
                "No se pudo cargar la previsión.",
            )
        } finally {
            if (showRefreshing) {
                _refreshing.value = false
            }
        }
    }

    private suspend fun activateDemo() {
        val settings = container.settings.settings.first()
        container.settings.setDemoMode(true)
        val demo = container.weather.load(
            apiKey = null,
            days = settings.forecastDays,
            demo = true,
        )
        val cities = settings.cities.ifEmpty { listOf(DEFAULT_LOCATION) }.toMutableList()
        if (settings.activeIndex !in settings.cities.indices) {
            val defaultKey = locationKey(DEFAULT_LOCATION.latitude, DEFAULT_LOCATION.longitude)
            if (cities.none {
                    locationKey(it.latitude, it.longitude) == defaultKey
                }
            ) {
                cities.add(DEFAULT_LOCATION)
            }
        }
        val notice = "La clave API no es válida. Modo demostración activado; " +
            "revísala en Ajustes."
        cityData.clear()
        cities.forEach { city ->
            cityData[locationKey(city.latitude, city.longitude)] = demo.copy(
                cities = settings.cities,
                activeIndex = settings.activeIndex,
                activeName = formatPlace(city.name, city.municipality),
                notice = notice,
            )
        }
        val activeCity = settings.cities.getOrNull(settings.activeIndex) ?: DEFAULT_LOCATION
        val activeKey = locationKey(activeCity.latitude, activeCity.longitude)
        val data = cityData[activeKey] ?: return
        lastSettings = settings.copy(demoMode = true)
        _state.value = if (data.forecast.points.isEmpty()) {
            WeatherUiState.Empty
        } else {
            WeatherUiState.Success(data)
        }
        runCatching { WeatherWidget().updateAll(container.context) }
    }

    private fun buildTargets(
        settings: AppSettings,
        location: com.mutenroid.meteosix.location.LatLon?,
    ): Map<String, Target> {
        val targets = LinkedHashMap<String, Target>()

        settings.cities.forEach { city ->
            val key = locationKey(city.latitude, city.longitude)
            targets[key] = Target(
                key = key,
                latitude = city.latitude,
                longitude = city.longitude,
                city = city,
                isLocation = false,
            )
        }

        if (targets.isEmpty() || settings.activeIndex !in settings.cities.indices) {
            val key = locationKey(DEFAULT_LOCATION.latitude, DEFAULT_LOCATION.longitude)
            targets.putIfAbsent(
                key,
                Target(
                    key = key,
                    latitude = DEFAULT_LOCATION.latitude,
                    longitude = DEFAULT_LOCATION.longitude,
                    city = DEFAULT_LOCATION,
                    isLocation = false,
                ),
            )
        }

        if (location != null) {
            val key = locationKey(location.latitude, location.longitude)
            targets[key] = Target(
                key = key,
                latitude = location.latitude,
                longitude = location.longitude,
                city = null,
                isLocation = true,
            )
        }

        return targets
    }

    private fun activeTarget(
        settings: AppSettings,
        location: com.mutenroid.meteosix.location.LatLon?,
        targets: Map<String, Target>,
    ): Target? {
        if (location != null) {
            return targets[locationKey(location.latitude, location.longitude)]
        }

        val city = settings.cities.getOrNull(settings.activeIndex) ?: DEFAULT_LOCATION
        return targets[locationKey(city.latitude, city.longitude)]
            ?: targets.values.firstOrNull()
    }

    private fun display(target: Target, settings: AppSettings) {
        val data = cityData[target.key] ?: return
        val activeName = if (!target.isLocation && target.city != null) {
            formatPlace(target.city.name, target.city.municipality)
        } else {
            null
        }
        val displayData = data.copy(
            cities = settings.cities,
            activeIndex = settings.activeIndex,
            activeName = activeName,
        )
        _state.value = if (displayData.forecast.points.isEmpty()) {
            WeatherUiState.Empty
        } else {
            WeatherUiState.Success(displayData)
        }
    }
}
