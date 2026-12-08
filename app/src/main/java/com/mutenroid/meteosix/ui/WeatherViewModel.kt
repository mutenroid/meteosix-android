package com.mutenroid.meteosix.ui

import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mutenroid.meteosix.data.MeteoSixException
import com.mutenroid.meteosix.data.WeatherData
import com.mutenroid.meteosix.di.AppContainer
import com.mutenroid.meteosix.location.DEFAULT_LOCATION
import com.mutenroid.meteosix.location.formatPlace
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
    private val _state = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    private val _refreshing = MutableStateFlow(false)

    val state: StateFlow<WeatherUiState> = _state.asStateFlow()
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            load(showLoading = _state.value !is WeatherUiState.Success)
        }
    }

    fun selectCity(index: Int) {
        viewModelScope.launch {
            container.settings.setFollowLocation(false)
            container.settings.setActiveCity(index)
            load(showLoading = false, showRefreshing = false)
        }
    }

    private suspend fun load(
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
            val city = settings.cities.getOrNull(settings.activeIndex)
            val latitude = location?.latitude ?: city?.latitude ?: DEFAULT_LOCATION.latitude
            val longitude = location?.longitude ?: city?.longitude ?: DEFAULT_LOCATION.longitude

            val loaded = container.weather.load(
                apiKey = settings.apiKey,
                latitude = latitude,
                longitude = longitude,
                days = settings.forecastDays,
                demo = settings.demoMode || settings.apiKey.isNullOrBlank(),
            )
            val activeName = if (!loaded.demo && !settings.followLocation && city != null) {
                formatPlace(city.name, city.municipality)
            } else {
                null
            }
            val data = loaded.copy(
                cities = settings.cities,
                activeIndex = settings.activeIndex,
                activeName = activeName,
            )

            _state.value = if (data.forecast.points.isEmpty()) {
                WeatherUiState.Empty
            } else {
                runCatching { WeatherWidget().updateAll(container.context) }
                WeatherUiState.Success(data)
            }
        } catch (error: MeteoSixException) {
            if (error.code == "005" || error.code == "006") {
                val settings = container.settings.settings.first()
                container.settings.setDemoMode(true)
                val demo = container.weather.load(
                    apiKey = null,
                    days = settings.forecastDays,
                    demo = true,
                ).copy(
                    cities = settings.cities,
                    activeIndex = settings.activeIndex,
                    notice = "La clave API no es válida. Modo demostración activado; " +
                        "revísala en Ajustes.",
                )
                runCatching { WeatherWidget().updateAll(container.context) }
                _state.value = if (demo.forecast.points.isEmpty()) {
                    WeatherUiState.Empty
                } else {
                    WeatherUiState.Success(demo)
                }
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
}
