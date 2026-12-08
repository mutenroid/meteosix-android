package com.mutenroid.meteosix.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mutenroid.meteosix.di.AppContainer
import com.mutenroid.meteosix.settings.AppSettings
import com.mutenroid.meteosix.work.RefreshScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val container: AppContainer,
) : ViewModel() {
    val settings: StateFlow<AppSettings?> = container.settings.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null,
    )

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    fun saveApiKey(value: String) {
        viewModelScope.launch {
            try {
                container.settings.setApiKey(value)
                _notice.value = "Clave guardada."
            } catch (_: Exception) {
                _notice.value = "No se pudo guardar la clave."
            }
        }
    }

    fun clearApiKey() {
        viewModelScope.launch {
            container.settings.setApiKey(null)
            _notice.value = "Clave borrada."
        }
    }

    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            container.settings.setDemoMode(enabled)
        }
    }

    fun setForecastDays(days: Int) {
        viewModelScope.launch {
            container.settings.setForecastDays(days)
        }
    }

    fun setRefreshMinutes(minutes: Int) {
        viewModelScope.launch {
            val clamped = minutes.coerceIn(15, 240)
            container.settings.setRefreshMinutes(clamped)
            RefreshScheduler.schedule(container.context, clamped)
        }
    }

    fun setFollowLocation(enabled: Boolean) {
        viewModelScope.launch {
            container.settings.setFollowLocation(enabled)
        }
    }

    fun hasLocationPermission(): Boolean = container.location.hasPermission()

    fun clearNotice() {
        _notice.value = null
    }
}
