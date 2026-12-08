package com.mutenroid.meteosix.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mutenroid.meteosix.R
import com.mutenroid.meteosix.data.MeteoSixException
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

    private val _notice = MutableStateFlow<Notice?>(null)
    val notice: StateFlow<Notice?> = _notice.asStateFlow()

    private val _validating = MutableStateFlow(false)
    val validating: StateFlow<Boolean> = _validating.asStateFlow()

    fun saveApiKey(value: String) {
        val trimmed = value.trim()
        if (trimmed.isBlank()) return

        viewModelScope.launch {
            _validating.value = true
            _notice.value = null
            try {
                container.client.fetchForecast(
                    apiKey = trimmed,
                    latitude = 43.3623,
                    longitude = -8.4115,
                    days = 1,
                )
                container.settings.setApiKey(trimmed)
                container.settings.setDemoMode(false)
                _notice.value = Notice(
                    container.context.getString(R.string.settings_key_valid),
                    isError = false,
                )
            } catch (error: MeteoSixException) {
                _notice.value = when (error.code) {
                    "005", "006" -> Notice(
                        container.context.getString(R.string.settings_key_invalid),
                        isError = true,
                    )

                    "217" -> Notice(
                        container.context.getString(R.string.settings_key_outside),
                        isError = true,
                    )

                    else -> Notice(
                        error.message
                            ?: container.context.getString(R.string.settings_key_check_failed),
                        isError = true,
                    )
                }
            } catch (_: Exception) {
                _notice.value = Notice(
                    container.context.getString(R.string.settings_key_check_failed),
                    isError = true,
                )
            } finally {
                _validating.value = false
            }
        }
    }

    fun clearApiKey() {
        viewModelScope.launch {
            container.settings.setApiKey(null)
            container.settings.setDemoMode(true)
            _notice.value = Notice(
                container.context.getString(R.string.settings_key_deleted),
            )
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

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            container.settings.setThemeMode(mode)
        }
    }

    fun hasLocationPermission(): Boolean = container.location.hasPermission()

    fun clearNotice() {
        _notice.value = null
    }
}
