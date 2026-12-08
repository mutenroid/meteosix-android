package com.mutenroid.meteosix.data

import com.mutenroid.meteosix.domain.MADRID
import com.mutenroid.meteosix.domain.SolarDay
import com.mutenroid.meteosix.domain.nowInMadrid
import kotlinx.serialization.json.JsonPrimitive
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object MockData {
    private val instantFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX")

    fun forecast(now: ZonedDateTime = nowInMadrid()): MeteoSixResponse {
        val startOfDay = now.withZoneSameInstant(MADRID)
            .toLocalDate()
            .atStartOfDay(MADRID)

        val days = (0 until 4).map { dayIndex ->
            val dayStart = startOfDay.plusDays(dayIndex.toLong())
            val values = (0 until 24).map { hour ->
                val dateTime = dayStart.plusHours(hour.toLong())
                dateTime to valueAt(hour, dayIndex)
            }

            Day(
                variables = listOf(
                    variable("sky_state", values) { JsonPrimitive(it.sky) },
                    variable("temperature", values) { JsonPrimitive(it.temperature) },
                    windVariable(values),
                    variable("precipitation_amount", values) {
                        JsonPrimitive(it.precipitation)
                    },
                    variable("relative_humidity", values) { JsonPrimitive(it.humidity) },
                    variable("air_pressure_at_sea_level", values) {
                        JsonPrimitive(it.pressure)
                    },
                    variable("cloud_area_fraction", values) { JsonPrimitive(it.cloudCover) },
                ),
            )
        }

        val properties = Properties(
            id = JsonPrimitive("mock"),
            name = "A Coruña",
            municipality = "A Coruña",
            province = "A Coruña",
            days = days,
        )

        return MeteoSixResponse(features = listOf(Feature(properties = properties)))
    }

    fun solar(now: ZonedDateTime = nowInMadrid(), days: Int = 4): Map<String, SolarDay> {
        val startOfDay = now.withZoneSameInstant(MADRID)
            .toLocalDate()
            .atStartOfDay(MADRID)
        val solar = LinkedHashMap<String, SolarDay>()

        for (index in 0 until days) {
            val date = startOfDay.plusDays(index.toLong())
            solar[date.toLocalDate().toString()] = SolarDay(
                sunrise = date.plusHours(8).toEpochSecond(),
                sunset = date.plusHours(18).toEpochSecond(),
            )
        }

        return solar
    }

    private fun variable(
        name: String,
        values: List<Pair<ZonedDateTime, HourData>>,
        value: (HourData) -> JsonPrimitive,
    ): Variable = Variable(
        name = name,
        values = values.map { (dateTime, data) ->
            Value(
                timeInstant = dateTime.format(instantFormatter),
                value = value(data),
            )
        },
    )

    private fun windVariable(values: List<Pair<ZonedDateTime, HourData>>): Variable = Variable(
        name = "wind",
        values = values.map { (dateTime, data) ->
            Value(
                timeInstant = dateTime.format(instantFormatter),
                moduleValue = JsonPrimitive(data.windSpeed),
                directionValue = JsonPrimitive(data.windDirection),
            )
        },
    )

    private fun valueAt(hour: Int, dayIndex: Int): HourData = HourData(
        sky = when {
            hour in 7..10 -> "PARTLY_CLOUDY"
            hour in 11..15 -> "SUNNY"
            hour in 16..18 -> "HIGH_CLOUDS"
            hour in 19..21 -> "CLOUDY"
            hour >= 22 || hour < 3 -> "MIST"
            else -> "SHOWERS"
        },
        temperature = (15 + 5 * sin((hour - 6) / 24.0 * 2 * PI) + dayIndex).roundToInt(),
        windSpeed = ((9 + 4 * sin(hour / 6.0)) * 10).roundToInt() / 10.0,
        windDirection = 225.0,
        precipitation = if (hour in 3..5) 0.4 + dayIndex * 0.2 else 0.0,
        humidity = (72 + 10 * cos(hour / 24.0 * 2 * PI)).roundToInt(),
        pressure = 1016,
        cloudCover = if (hour in 11..15) 20 + dayIndex * 10 else 65,
    )

    private data class HourData(
        val sky: String,
        val temperature: Int,
        val windSpeed: Double,
        val windDirection: Double,
        val precipitation: Double,
        val humidity: Int,
        val pressure: Int,
        val cloudCover: Int,
    )
}
