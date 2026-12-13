package com.mutenroid.meteosix.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.mutenroid.meteosix.MeteoSixApplication
import com.mutenroid.meteosix.R
import com.mutenroid.meteosix.data.MeteoSixParser
import com.mutenroid.meteosix.data.MockData
import com.mutenroid.meteosix.domain.Forecast
import com.mutenroid.meteosix.domain.ForecastFormat
import com.mutenroid.meteosix.domain.MADRID
import com.mutenroid.meteosix.domain.SkyCatalog
import com.mutenroid.meteosix.domain.SolarDay
import com.mutenroid.meteosix.location.DEFAULT_LOCATION
import com.mutenroid.meteosix.location.SavedLocation
import com.mutenroid.meteosix.location.formatPlace
import com.mutenroid.meteosix.location.locationKey
import com.mutenroid.meteosix.ui.skyLabelRes
import com.mutenroid.meteosix.ui.weatherIcon
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.format.DateTimeFormatter
import kotlin.math.ceil

class WeatherWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val bundle = loadAll(context)
        val noData = context.getString(R.string.widget_no_data)
        val demo = context.getString(R.string.widget_demo)
        val labels = WidgetLabels(
            wind = context.getString(R.string.weather_wind),
            rain = context.getString(R.string.weather_precipitation),
            humidity = context.getString(R.string.weather_humidity),
            pressure = context.getString(R.string.weather_pressure),
            tomorrow = context.getString(R.string.weather_tomorrow),
        )
        val defaultIndex = bundle?.defaultIndex ?: 0
        val preferences = getAppWidgetState(
            context,
            PreferencesGlanceStateDefinition,
            id,
        )
        if (bundle != null && preferences[WIDGET_CITY_KEY] != defaultIndex) {
            updateAppWidgetState(context, id) {
                it[WIDGET_CITY_KEY] = defaultIndex
            }
        }
        val hourPages = bundle?.cities
            ?.maxOfOrNull { ceil(it.hours.size / HOURS_PER_PAGE.toDouble()).toInt() }
            ?.coerceAtLeast(1) ?: 1
        if (bundle != null && preferences[HOUR_PAGES_KEY] != hourPages) {
            updateAppWidgetState(context, id) {
                it[HOUR_PAGES_KEY] = hourPages
            }
        }

        provideContent {
            val state = currentState<Preferences>()
            val cityIndex = (state[WIDGET_CITY_KEY] ?: defaultIndex)
                .coerceIn(0, (bundle?.cities?.lastIndex ?: 0).coerceAtLeast(0))
            val page = state[HOUR_PAGE_KEY] ?: 0
            WeatherWidgetContent(
                data = bundle?.cities?.getOrNull(cityIndex),
                hourPage = page,
                noDataText = noData,
                demoText = demo,
                labels = labels,
            )
        }
    }

    private suspend fun loadAll(context: Context): WidgetBundle? {
        val app = context.applicationContext as? MeteoSixApplication
            ?: return null
        val container = app.container
        val settings = container.settings.settings.first()
        val demo = settings.demoMode || settings.apiKey.isNullOrBlank()
        val skyLabel: (String?) -> String = { context.getString(skyLabelRes(it)) }
        val cities = settings.cities.ifEmpty { listOf(DEFAULT_LOCATION) }
        val defaultIndex = if (settings.activeIndex in cities.indices) {
            settings.activeIndex
        } else {
            0
        }
        val mockForecast = if (demo) {
            MeteoSixParser.parseForecast(MockData.forecast(), settings.forecastDays)
        } else {
            null
        }
        val mockSolar = if (demo) MockData.solar() else emptyMap()
        val now = System.currentTimeMillis()

        val data = cities.map { city ->
            val preferredName = formatPlace(city.name, city.municipality)
            if (mockForecast != null) {
                mockForecast.toWidgetData(
                    solar = mockSolar,
                    demo = true,
                    skyLabel = skyLabel,
                    preferredName = preferredName,
                    cityCount = cities.size,
                    updatedAt = now,
                )
            } else {
                cachedData(context, container, city, settings.forecastDays, skyLabel, cities.size)
                    ?: emptyData(context, city, skyLabel, cities.size)
            }
        }

        return WidgetBundle(data, defaultIndex)
    }

    private suspend fun cachedData(
        context: Context,
        container: com.mutenroid.meteosix.di.AppContainer,
        city: SavedLocation,
        days: Int,
        skyLabel: (String?) -> String,
        cityCount: Int,
    ): WidgetData? {
        val cached = container.cache.get(locationKey(city.latitude, city.longitude))
            ?: return null
        return runCatching {
            val forecast = MeteoSixParser.parseForecast(cached.forecast, days)
            val solar = cached.solar?.let {
                runCatching { MeteoSixParser.parseSolarInfo(it) }.getOrNull()
            }.orEmpty()
            forecast.toWidgetData(
                solar = solar,
                demo = false,
                skyLabel = skyLabel,
                preferredName = formatPlace(city.name, city.municipality),
                cityCount = cityCount,
                updatedAt = cached.updatedAt,
            )
        }.getOrNull()
    }

    private fun emptyData(
        context: Context,
        city: SavedLocation,
        skyLabel: (String?) -> String,
        cityCount: Int,
    ): WidgetData = WidgetData(
        place = formatPlace(city.name, city.municipality),
        temperature = "—",
        sky = skyLabel(null),
        iconRes = weatherIcon(""),
        hours = emptyList(),
        demo = false,
        cityCount = cityCount,
        wind = "—",
        rain = "—",
        humidity = "—",
        pressure = "—",
        updated = "—",
    )
}

private data class WidgetBundle(
    val cities: List<WidgetData>,
    val defaultIndex: Int,
)

private data class WidgetLabels(
    val wind: String,
    val rain: String,
    val humidity: String,
    val pressure: String,
    val tomorrow: String,
)

private data class WidgetData(
    val place: String,
    val temperature: String,
    val sky: String,
    val iconRes: Int,
    val hours: List<WidgetHour>,
    val demo: Boolean,
    val cityCount: Int,
    val wind: String,
    val rain: String,
    val humidity: String,
    val pressure: String,
    val updated: String,
)

private data class WidgetHour(
    val time: String,
    val temperature: String,
    val iconRes: Int,
    val tomorrow: Boolean,
)

private fun Forecast.toWidgetData(
    solar: Map<String, SolarDay>,
    demo: Boolean,
    skyLabel: (String?) -> String,
    preferredName: String?,
    cityCount: Int,
    updatedAt: Long,
): WidgetData {
    val current = current
    val isNight = ForecastFormat.isNight(current.epochSeconds, solar)
    val hours = hours.map { point ->
        val night = ForecastFormat.isNight(point.epochSeconds, solar)
        WidgetHour(
            time = ForecastFormat.hour(point.epochSeconds),
            temperature = ForecastFormat.temperature(point.temperature),
            iconRes = weatherIcon(SkyCatalog.iconName(point.sky, night)),
            tomorrow = ForecastFormat.isTomorrow(point.epochSeconds),
        )
    }

    return WidgetData(
        place = preferredName?.takeIf { it.isNotBlank() }
            ?: formatPlace(place.name, place.municipality),
        temperature = ForecastFormat.temperature(current.temperature),
        sky = skyLabel(current.sky),
        iconRes = weatherIcon(SkyCatalog.iconName(current.sky, isNight)),
        hours = hours,
        demo = demo,
        cityCount = cityCount,
        wind = ForecastFormat.wind(current.windSpeed, current.windDirection),
        rain = ForecastFormat.precipitation(current.precipitation),
        humidity = ForecastFormat.humidity(current.humidity),
        pressure = ForecastFormat.pressure(current.pressure),
        updated = Instant.ofEpochMilli(updatedAt)
            .atZone(MADRID)
            .format(DateTimeFormatter.ofPattern("HH:mm'h'")),
    )
}

@Composable
private fun WeatherWidgetContent(
    data: WidgetData?,
    hourPage: Int,
    noDataText: String,
    demoText: String,
    labels: WidgetLabels,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(BACKGROUND))
            .clickable(actionRunCallback<OpenAppAction>())
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (data == null) {
            Text(
                text = noDataText,
                style = TextStyle(color = ColorProvider(FOREGROUND), fontSize = 13.sp),
            )
            return@Column
        }

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                provider = ImageProvider(data.iconRes),
                contentDescription = data.sky,
                modifier = GlanceModifier.size(48.dp),
            )
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .padding(start = 5.dp),
            ) {
                Text(
                    text = data.place,
                    style = TextStyle(
                        color = ColorProvider(FOREGROUND),
                        fontSize = 15.sp,
                    ),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = data.temperature,
                        style = TextStyle(
                            color = ColorProvider(FOREGROUND),
                            fontSize = 32.sp,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.width(5.dp))
                    Text(
                        text = data.sky,
                        style = TextStyle(
                            color = ColorProvider(FOREGROUND_SECONDARY),
                            fontSize = 12.sp,
                        ),
                    )
                }
                if (data.demo) {
                    Text(
                        text = demoText,
                        style = TextStyle(
                            color = ColorProvider(FOREGROUND_SECONDARY),
                            fontSize = 8.sp,
                        ),
                    )
                }
            }

            if (data.cityCount > 1) {
                WidgetArrow(
                    text = "‹",
                    size = 36.dp,
                    background = false,
                    fontSize = 22.sp,
                    color = FOREGROUND,
                ) {
                    actionRunCallback<PreviousCityAction>()
                }
                WidgetArrow(
                    text = "›",
                    size = 36.dp,
                    background = false,
                    fontSize = 22.sp,
                    color = FOREGROUND,
                ) {
                    actionRunCallback<NextCityAction>()
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WidgetArrow("↻", size = 28.dp, background = false) {
                    actionRunCallback<RefreshWidgetAction>()
                }
                Text(
                    text = data.updated,
                    style = TextStyle(
                        color = ColorProvider(FOREGROUND_SECONDARY),
                        fontSize = 8.sp,
                    ),
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetDetail(data.wind, labels.wind, GlanceModifier.defaultWeight())
            WidgetDetail(data.rain, labels.rain, GlanceModifier.defaultWeight())
            WidgetDetail(data.humidity, labels.humidity, GlanceModifier.defaultWeight())
            WidgetDetail(data.pressure, labels.pressure, GlanceModifier.defaultWeight())
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        val hourPages = ceil(data.hours.size / HOURS_PER_PAGE.toDouble())
            .toInt()
            .coerceAtLeast(1)
        val safeHourPage = hourPage.coerceIn(0, hourPages - 1)
        val visibleHours = data.hours
            .drop(safeHourPage * HOURS_PER_PAGE)
            .take(HOURS_PER_PAGE)

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                // Los widgets no admiten swipe horizontal: al tocar la franja
                // se pasa a la siguiente página de horas.
                .clickable(actionRunCallback<NextHourPageAction>()),
            verticalAlignment = Alignment.Top,
        ) {
            visibleHours.forEach { hour ->
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = hour.time,
                        style = TextStyle(
                            color = ColorProvider(FOREGROUND_SECONDARY),
                            fontSize = 12.sp,
                        ),
                    )
                    Image(
                        provider = ImageProvider(hour.iconRes),
                        contentDescription = null,
                        modifier = GlanceModifier.size(24.dp),
                    )
                    Text(
                        text = hour.temperature,
                        style = TextStyle(
                            color = ColorProvider(FOREGROUND),
                            fontSize = 12.sp,
                        ),
                    )
                    // Reserva la misma altura en todas las columnas para que
                    // las horas queden alineadas aunque solo algunas lleven +1d.
                    Box(
                        modifier = GlanceModifier.height(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (hour.tomorrow) {
                            Text(
                                text = labels.tomorrow,
                                style = TextStyle(
                                    color = ColorProvider(FOREGROUND_SECONDARY),
                                    fontSize = 7.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetDetail(value: String, label: String, modifier: GlanceModifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = TextStyle(
                color = ColorProvider(FOREGROUND),
                fontSize = 12.sp,
            ),
        )
        Text(
            text = label,
            style = TextStyle(
                color = ColorProvider(FOREGROUND_SECONDARY),
                fontSize = 8.sp,
            ),
        )
    }
}

@Composable
private fun WidgetArrow(
    text: String,
    size: Dp = 24.dp,
    background: Boolean = true,
    fontSize: TextUnit = 18.sp,
    color: Color = FOREGROUND_SECONDARY,
    action: () -> androidx.glance.action.Action,
) {
    val modifier = GlanceModifier
        .size(size)
        .let { if (background) it.background(ColorProvider(ARROW_BACKGROUND)) else it }
        .cornerRadius(8.dp)
        .clickable(action())
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = ColorProvider(color),
                fontSize = fontSize,
            ),
        )
    }
}

private val BACKGROUND = Color(0xFF0B4F6C)
private val FOREGROUND = Color(0xFFF8FAFC)
private val FOREGROUND_SECONDARY = Color(0xFFB9D9E6)
private val ARROW_BACKGROUND = Color(0x33FFFFFF)
