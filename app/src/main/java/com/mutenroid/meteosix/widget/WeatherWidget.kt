package com.mutenroid.meteosix.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.mutenroid.meteosix.MeteoSixApplication
import com.mutenroid.meteosix.R
import com.mutenroid.meteosix.data.MeteoSixParser
import com.mutenroid.meteosix.data.MockData
import com.mutenroid.meteosix.domain.Forecast
import com.mutenroid.meteosix.domain.ForecastFormat
import com.mutenroid.meteosix.domain.SkyCatalog
import com.mutenroid.meteosix.domain.SolarDay
import com.mutenroid.meteosix.location.DEFAULT_LOCATION
import com.mutenroid.meteosix.location.formatPlace
import com.mutenroid.meteosix.location.locationKey
import com.mutenroid.meteosix.ui.skyLabelRes
import com.mutenroid.meteosix.ui.weatherIcon
import kotlinx.coroutines.flow.first

class WeatherWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = load(context)
        val noData = context.getString(R.string.widget_no_data)
        val demo = context.getString(R.string.widget_demo)
        provideContent {
            WeatherWidgetContent(data, noData, demo)
        }
    }

    private suspend fun load(context: Context): WidgetData? {
        val app = context.applicationContext as? MeteoSixApplication
            ?: return null
        val container = app.container
        val settings = container.settings.settings.first()
        val demo = settings.demoMode || settings.apiKey.isNullOrBlank()

        val skyLabel: (String?) -> String = { context.getString(skyLabelRes(it)) }

        if (demo) {
            val forecast = MeteoSixParser.parseForecast(
                MockData.forecast(),
                settings.forecastDays,
            )
            return forecast.toWidgetData(MockData.solar(), demo = true, skyLabel)
        }

        val city = settings.cities.getOrNull(settings.activeIndex) ?: DEFAULT_LOCATION
        val cached = container.cache.get(locationKey(city.latitude, city.longitude))
            ?: return null
        val forecast = MeteoSixParser.parseForecast(
            cached.forecast,
            settings.forecastDays,
        )
        val solar = cached.solar?.let {
            runCatching { MeteoSixParser.parseSolarInfo(it) }.getOrNull()
        }.orEmpty()

        return forecast.toWidgetData(solar, demo = false, skyLabel)
    }
}

private data class WidgetData(
    val place: String,
    val temperature: String,
    val sky: String,
    val iconRes: Int,
    val hours: List<WidgetHour>,
    val demo: Boolean,
)

private data class WidgetHour(
    val time: String,
    val temperature: String,
    val iconRes: Int,
)

private fun Forecast.toWidgetData(
    solar: Map<String, SolarDay>,
    demo: Boolean,
    skyLabel: (String?) -> String,
): WidgetData {
    val current = current
    val isNight = ForecastFormat.isNight(current.epochSeconds, solar)

    return WidgetData(
        place = formatPlace(place.name, place.municipality),
        temperature = ForecastFormat.temperature(current.temperature),
        sky = skyLabel(current.sky),
        iconRes = weatherIcon(SkyCatalog.iconName(current.sky, isNight)),
        hours = hours.take(4).map { point ->
            val night = ForecastFormat.isNight(point.epochSeconds, solar)
            WidgetHour(
                time = ForecastFormat.hour(point.epochSeconds),
                temperature = ForecastFormat.temperature(point.temperature),
                iconRes = weatherIcon(SkyCatalog.iconName(point.sky, night)),
            )
        },
        demo = demo,
    )
}

@Composable
private fun WeatherWidgetContent(
    data: WidgetData?,
    noDataText: String,
    demoText: String,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(BACKGROUND))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (data == null) {
            Text(
                text = noDataText,
                style = TextStyle(color = ColorProvider(FOREGROUND), fontSize = 14.sp),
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
                modifier = GlanceModifier.size(40.dp),
            )
            Column(modifier = GlanceModifier.padding(start = 8.dp)) {
                Text(
                    text = data.place,
                    style = TextStyle(
                        color = ColorProvider(FOREGROUND),
                        fontSize = 13.sp,
                    ),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = data.temperature,
                        style = TextStyle(
                            color = ColorProvider(FOREGROUND),
                            fontSize = 26.sp,
                        ),
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = if (data.demo) "${data.sky} · $demoText" else data.sky,
                        style = TextStyle(
                            color = ColorProvider(FOREGROUND_SECONDARY),
                            fontSize = 11.sp,
                        ),
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
        ) {
            data.hours.forEach { hour ->
                Column(
                    modifier = GlanceModifier.defaultWeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = hour.time,
                        style = TextStyle(
                            color = ColorProvider(FOREGROUND_SECONDARY),
                            fontSize = 10.sp,
                        ),
                    )
                    Image(
                        provider = ImageProvider(hour.iconRes),
                        contentDescription = null,
                        modifier = GlanceModifier.size(18.dp),
                    )
                    Text(
                        text = hour.temperature,
                        style = TextStyle(
                            color = ColorProvider(FOREGROUND),
                            fontSize = 11.sp,
                        ),
                    )
                }
            }
        }
    }
}

private val BACKGROUND = Color(0xFF0B4F6C)
private val FOREGROUND = Color(0xFFF8FAFC)
private val FOREGROUND_SECONDARY = Color(0xFFB9D9E6)
