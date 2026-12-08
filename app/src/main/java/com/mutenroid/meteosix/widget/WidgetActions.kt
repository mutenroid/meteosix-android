package com.mutenroid.meteosix.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.mutenroid.meteosix.MainActivity
import com.mutenroid.meteosix.MeteoSixApplication
import com.mutenroid.meteosix.work.RefreshScheduler
import kotlinx.coroutines.flow.first

class PreviousCityAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        switchCity(context, glanceId, -1)
    }
}

class NextCityAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        switchCity(context, glanceId, 1)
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

class OpenAppAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        WidgetHourResetScheduler.schedule(context)
        context.startActivity(
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        RefreshScheduler.refreshNow(context)
        WidgetHourResetScheduler.schedule(context)
        WeatherWidget().updateAll(context)
    }
}

private suspend fun switchCity(
    context: Context,
    glanceId: GlanceId,
    delta: Int,
) {
    val app = context.applicationContext as? MeteoSixApplication ?: return
    val settings = app.container.settings.settings.first()
    val cities = settings.cities
    if (cities.size < 2) return

    val preferences = getAppWidgetState(
        context,
        PreferencesGlanceStateDefinition,
        glanceId,
    )
    val current = preferences[WIDGET_CITY_KEY]
        ?: settings.activeIndex.takeIf { it in cities.indices }
        ?: 0
    val next = Math.floorMod(current + delta, cities.size)

    updateAppWidgetState(context, glanceId) {
        it[WIDGET_CITY_KEY] = next
    }
    app.container.settings.setFollowLocation(false)
    app.container.settings.setActiveCity(next)
    WidgetHourResetScheduler.schedule(context)
    WeatherWidget().update(context, glanceId)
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
    WidgetHourResetScheduler.schedule(context)
    WeatherWidget().update(context, glanceId)
}
