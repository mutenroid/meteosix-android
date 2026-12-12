package com.mutenroid.meteosix.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.mutenroid.meteosix.MeteoSixApplication
import com.mutenroid.meteosix.ui.theme.MeteoSixTheme

@Composable
fun MeteoSixApp() {
    val context = LocalContext.current
    val app = context.applicationContext as MeteoSixApplication
    val factory = remember(app.container) {
        AppViewModelFactory(app.container)
    }
    val weatherViewModel: WeatherViewModel = viewModel(factory = factory)
    val settings by app.container.settings.settings.collectAsStateWithLifecycle(
        initialValue = null,
    )
    val darkTheme = when (settings?.themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                weatherViewModel.syncFromSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    MeteoSixTheme(darkTheme = darkTheme) {
        val navController = rememberNavController()

        NavHost(
            navController = navController,
            startDestination = "weather",
        ) {
            composable("weather") {
                WeatherScreen(
                    viewModel = weatherViewModel,
                    locations = settings?.cities.orEmpty(),
                    activeIndex = settings?.activeIndex ?: -1,
                    followLocation = settings?.followLocation == true,
                    onOpenCities = { navController.navigate("cities") },
                    onOpenSettings = { navController.navigate("settings") },
                )
            }
            composable("cities") {
                CitiesScreen(
                    factory = factory,
                    onBack = {
                        weatherViewModel.onReturnFromCities()
                        navController.popBackStack()
                    },
                    onCitySelected = {
                        weatherViewModel.onReturnFromCities()
                        navController.popBackStack()
                    },
                )
            }
            composable("settings") {
                SettingsScreen(
                    factory = factory,
                    onBack = {
                        weatherViewModel.refreshIfSettingsChanged()
                        navController.popBackStack()
                    },
                    onFirstSteps = { navController.navigate("first-steps") },
                )
            }
            composable("first-steps") {
                FirstStepsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
