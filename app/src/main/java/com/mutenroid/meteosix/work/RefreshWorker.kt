package com.mutenroid.meteosix.work

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mutenroid.meteosix.MeteoSixApplication
import com.mutenroid.meteosix.location.DEFAULT_LOCATION
import com.mutenroid.meteosix.location.SavedLocation
import com.mutenroid.meteosix.widget.WeatherWidget
import kotlinx.coroutines.flow.first

class RefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? MeteoSixApplication ?: return Result.success()
        val container = app.container
        val settings = container.settings.settings.first()

        if (settings.demoMode) {
            return Result.success()
        }
        val key = settings.apiKey ?: return Result.success()
        if (key.isBlank()) {
            return Result.success()
        }

        val targets = buildList {
            if (settings.followLocation) {
                container.location.lastKnownInGalicia()?.let {
                    add(
                        SavedLocation(
                            name = "Ubicación actual",
                            municipality = "",
                            latitude = it.latitude,
                            longitude = it.longitude,
                        ),
                    )
                }
            }
            addAll(settings.cities)
            if (isEmpty()) add(DEFAULT_LOCATION)
        }

        return try {
            for (city in targets) {
                container.weather.load(
                    apiKey = key,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    days = settings.forecastDays,
                    demo = false,
                )
            }
            WeatherWidget().updateAll(applicationContext)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
