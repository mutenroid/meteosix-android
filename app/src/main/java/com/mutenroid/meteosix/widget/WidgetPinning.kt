package com.mutenroid.meteosix.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

fun requestPinWeatherWidget(context: Context): Boolean {
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) return false

    return manager.requestPinAppWidget(
        ComponentName(context, WeatherWidgetReceiver::class.java),
        null,
        null,
    )
}
