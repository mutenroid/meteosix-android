package com.mutenroid.meteosix.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import com.mutenroid.meteosix.MeteoSixApplication
import com.mutenroid.meteosix.work.RefreshScheduler
import kotlinx.coroutines.flow.first

class PreviousCityAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        switchCity(context, -1)
    }
}

class NextCityAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        switchCity(context, 1)
    }
}

class PreviousHourPageAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        updateHourPage(context, glanceId, -1)
    }
}

class NextHourPageAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        updateHourPage(context, glanceId, 1)
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        RefreshScheduler.refreshNow(context)
        WeatherWidget().updateAll(context)
    }
}

private suspend fun switchCity(context: Context, delta: Int) {
    val app = context.applicationContext as? MeteoSixApplication ?: return
    val settings = app.container.settings.settings.first()
    val cities = settings.cities
    if (cities.size < 2) return

    val current = settings.activeIndex
    val base = if (current in cities.indices) current else if (delta > 0) -1 else cities.size
    val next = Math.floorMod(base + delta, cities.size)

    app.container.settings.setFollowLocation(false)
    app.container.settings.setActiveCity(next)
    RefreshScheduler.refreshNow(context)
    WeatherWidget().updateAll(context)
}

private suspend fun updateHourPage(
    context: Context,
    glanceId: GlanceId,
    delta: Int,
) {
    updateAppWidgetState(context, glanceId) { preferences ->
        val current = preferences[HOUR_PAGE_KEY] ?: 0
        preferences[HOUR_PAGE_KEY] =
            (current + delta).coerceIn(0, MAX_HOUR_PAGES - 1)
    }
    WeatherWidget().update(context, glanceId)
}
