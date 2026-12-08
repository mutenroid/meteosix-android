package com.mutenroid.meteosix.di

import android.content.Context
import com.mutenroid.meteosix.data.MeteoSixClient
import com.mutenroid.meteosix.data.WeatherCacheRepository
import com.mutenroid.meteosix.data.WeatherRepository
import com.mutenroid.meteosix.location.LocationProvider
import com.mutenroid.meteosix.settings.SettingsRepository

class AppContainer(context: Context) {
    val context: Context = context.applicationContext
    val settings = SettingsRepository(this.context)
    val cache = WeatherCacheRepository(this.context)
    val client = MeteoSixClient()
    val weather = WeatherRepository(client = client, cache = cache)
    val location = LocationProvider(this.context)
}
