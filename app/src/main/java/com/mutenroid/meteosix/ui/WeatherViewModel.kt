package com.mutenroid.meteosix.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mutenroid.meteosix.data.MeteoSixException
import com.mutenroid.meteosix.data.WeatherData
import com.mutenroid.meteosix.data.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val data: WeatherData) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
    data object Empty : WeatherUiState
}

class WeatherViewModel : ViewModel() {
    private val repository = WeatherRepository()
    private val _state = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)

    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = WeatherUiState.Loading
            try {
                val data = repository.load(demo = true)
                _state.value = if (data.forecast.points.isEmpty()) {
                    WeatherUiState.Empty
                } else {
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
