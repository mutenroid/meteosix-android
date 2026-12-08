package com.mutenroid.meteosix.settings

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

val Context.settingsDataStore by preferencesDataStore(name = "meteosix_settings")
val Context.weatherCacheDataStore by preferencesDataStore(name = "meteosix_cache")
