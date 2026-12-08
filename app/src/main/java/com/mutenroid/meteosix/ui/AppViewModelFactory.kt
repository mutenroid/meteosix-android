package com.mutenroid.meteosix.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.mutenroid.meteosix.di.AppContainer

class AppViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val viewModel: ViewModel = when {
            modelClass.isAssignableFrom(WeatherViewModel::class.java) ->
                WeatherViewModel(container)

            modelClass.isAssignableFrom(CitiesViewModel::class.java) ->
                CitiesViewModel(container)

            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(container)

            else -> throw IllegalArgumentException(
                "ViewModel desconocido: ${modelClass.name}",
            )
        }

        @Suppress("UNCHECKED_CAST")
        return viewModel as T
    }
}
