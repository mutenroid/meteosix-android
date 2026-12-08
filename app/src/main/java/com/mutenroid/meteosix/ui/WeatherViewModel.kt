package com.mutenroid.meteosix.ui

import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mutenroid.meteosix.data.MeteoSixException
import com.mutenroid.meteosix.data.WeatherData
import com.mutenroid.meteosix.di.AppContainer
import com.mutenroid.meteosix.location.DEFAULT_LOCATION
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

    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = WeatherUiState.Loading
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

                val data = container.weather.load(
                    apiKey = settings.apiKey,
                    latitude = latitude,
                    longitude = longitude,
                    days = settings.forecastDays,
                    demo = settings.demoMode || settings.apiKey.isNullOrBlank(),
                )
                _state.value = if (data.forecast.points.isEmpty()) {
                    WeatherUiState.Empty
                } else {
                    runCatching { WeatherWidget().updateAll(container.context) }
                    WeatherUiState.Success(data)
                }
            } catch (error: MeteoSixException) {
                _state.value = WeatherUiState.Error(
                    error.message ?: "No se pudo cargar la previsión.",
                )
            } catch (_: Exception) {
                _state.value = WeatherUiState.Error(
                    "No se pudo cargar la previsión.",
                )
            }
        }
    }
}
