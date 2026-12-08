package com.mutenroid.meteosix.ui

import androidx.annotation.DrawableRes
import com.mutenroid.meteosix.R

@DrawableRes
fun weatherIcon(iconName: String): Int = when (iconName) {
    "weather-clear-symbolic" -> R.drawable.ic_weather_sunny
    "weather-clear-night-symbolic" -> R.drawable.ic_weather_night
    "weather-few-clouds-symbolic" -> R.drawable.ic_weather_partly_cloudy
    "weather-few-clouds-night-symbolic" -> R.drawable.ic_weather_partly_cloudy_night
    "weather-overcast-symbolic" -> R.drawable.ic_weather_cloudy
    "weather-fog-symbolic" -> R.drawable.ic_weather_fog
    "weather-showers-symbolic" -> R.drawable.ic_weather_rain
    "weather-showers-scattered-symbolic" -> R.drawable.ic_weather_showers
    "weather-snow-symbolic" -> R.drawable.ic_weather_snow
    "weather-storm-symbolic" -> R.drawable.ic_weather_storm
    else -> R.drawable.ic_weather_unknown
}
