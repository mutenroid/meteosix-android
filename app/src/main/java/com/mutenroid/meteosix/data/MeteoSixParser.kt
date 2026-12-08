package com.mutenroid.meteosix.data

import com.mutenroid.meteosix.domain.DayForecast
import com.mutenroid.meteosix.domain.Forecast
import com.mutenroid.meteosix.domain.ForecastPoint
import com.mutenroid.meteosix.domain.MADRID
import com.mutenroid.meteosix.domain.Place
import com.mutenroid.meteosix.domain.SolarDay
import com.mutenroid.meteosix.domain.nowInMadrid
import kotlinx.serialization.json.JsonNull
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.abs

object MeteoSixParser {
    private const val MAX_FORECAST_DAYS = 7
    private const val HOURLY_POINTS = 24
    private val endTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

    fun parseForecast(
        response: MeteoSixResponse,
        days: Int = 5,
        now: Instant = Instant.now(),
    ): Forecast {
        val features = response.features
        if (features.isNullOrEmpty()) {
            throw MeteoSixException("empty", "MeteoSix no devolvió datos para esta ubicación.")
        }

        val properties = features.first().properties ?: Properties()
        val place = Place(
            id = properties.id?.asStringOrNull(),
            name = properties.name,
            municipality = properties.municipality,
            province = properties.province,
        )

        val pointsByTime = LinkedHashMap<String, MutablePoint>()
        for (day in properties.days.orEmpty()) {
            for (variable in day.variables.orEmpty()) {
                for (item in variable.values.orEmpty()) {
                    val hasValue = item.value != null && item.value !is JsonNull
                    val hasModule = item.moduleValue != null && item.moduleValue !is JsonNull
                    if (!hasValue && !hasModule) continue

                    val timeInstant = item.timeInstant ?: continue
                    val epoch = instantToEpoch(timeInstant) ?: continue
                    val point = pointsByTime.getOrPut(timeInstant) {
                        MutablePoint(timeInstant, epoch)
                    }

                    when (variable.name) {
                        "sky_state" -> point.sky = item.value.asStringOrNull()
                        "temperature" -> point.temperature = item.value.asDoubleOrNull()
                        "wind" -> {
                            point.windSpeed = item.moduleValue.asDoubleOrNull() ?: 0.0
                            point.windDirection = item.directionValue.asDoubleOrNull() ?: 0.0
                        }
                        "precipitation_amount" -> point.precipitation = item.value.asDoubleOrNull()
                        "relative_humidity" -> point.humidity = item.value.asDoubleOrNull()
                        "air_pressure_at_sea_level" -> point.pressure = item.value.asDoubleOrNull()
                        "cloud_area_fraction" -> point.cloudCover = item.value.asDoubleOrNull()
                    }
                }
            }
        }

        val points = pointsByTime.values
            .map { it.toForecastPoint() }
            .sortedBy { it.epochSeconds }

        if (points.isEmpty()) {
            throw MeteoSixException("empty", "MeteoSix no devolvió valores para esta ubicación.")
        }

        val nowSeconds = now.epochSecond
        val currentIndex = points.indices.minByOrNull {
            abs(points[it].epochSeconds - nowSeconds)
        } ?: 0

        val daysByDate = LinkedHashMap<String, MutableList<ForecastPoint>>()
        for (point in points) {
            val dateKey = Instant.ofEpochSecond(point.epochSeconds)
                .atZone(MADRID)
                .toLocalDate()
                .toString()
            daysByDate.getOrPut(dateKey) { mutableListOf() }.add(point)
        }

        val dailySummaries = daysByDate.map { (dateKey, dayPoints) ->
            val temperatures = dayPoints
                .mapNotNull { it.temperature }
                .filter { it.isFinite() }
            val precipitation = dayPoints
                .mapNotNull { it.precipitation }
                .filter { it.isFinite() }
                .sum()

            DayForecast(
                dateKey = dateKey,
                epochSeconds = dayPoints.first().epochSeconds,
                temperatureMin = temperatures.minOrNull(),
                temperatureMax = temperatures.maxOrNull(),
                precipitation = precipitation,
                sky = chooseSky(dayPoints.mapNotNull { it.sky }),
            )
        }.sortedBy { it.epochSeconds }

        return Forecast(
            place = place,
            current = points[currentIndex],
            hours = points.drop(currentIndex).take(HOURLY_POINTS),
            days = dailySummaries.take(days.coerceIn(0, MAX_FORECAST_DAYS)),
            points = points,
        )
    }

    fun parseSolarInfo(response: MeteoSixResponse): Map<String, SolarDay> {
        val solar = LinkedHashMap<String, SolarDay>()
        val properties = response.features?.firstOrNull()?.properties ?: return solar

        for (day in properties.days.orEmpty()) {
            val variable = day.variables?.firstOrNull() ?: continue
            val sunrise = instantToEpoch(variable.sunrise) ?: continue
            val sunset = instantToEpoch(variable.sunset) ?: continue
            val dateKey = Instant.ofEpochSecond(sunrise)
                .atZone(MADRID)
                .toLocalDate()
                .toString()
            solar[dateKey] = SolarDay(sunrise, sunset)
        }

        return solar
    }

    fun buildForecastEndTime(days: Int, now: ZonedDateTime = nowInMadrid()): String {
        val count = days.coerceIn(1, MAX_FORECAST_DAYS)
        val localNow = now.withZoneSameInstant(MADRID)
        val startOfToday = localNow.toLocalDate().atStartOfDay(MADRID)

        return startOfToday
            .plusDays(count.toLong())
            .minusSeconds(1)
            .format(endTimeFormatter)
    }

    fun normalizeInstant(value: String?): String? {
        if (value == null) return null
        return value.replace(Regex("([+-]\\d{2})$")) { match ->
            "${match.groupValues[1]}:00"
        }
    }

    fun instantToEpoch(value: String?): Long? {
        val normalized = normalizeInstant(value) ?: return null

        return try {
            OffsetDateTime.parse(normalized).toEpochSecond()
        } catch (_: DateTimeParseException) {
            try {
                LocalDateTime.parse(normalized).atZone(MADRID).toEpochSecond()
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }

    private fun chooseSky(states: List<String>): String? {
        if (states.isEmpty()) return null

        val counts = LinkedHashMap<String, Int>()
        for (state in states) {
            counts[state] = (counts[state] ?: 0) + 1
        }

        var best: String? = null
        var bestCount = 0
        for ((state, count) in counts) {
            if (count > bestCount) {
                best = state
                bestCount = count
            }
        }

        return best
    }

    private class MutablePoint(
        val timeInstant: String,
        val epochSeconds: Long,
    ) {
        var sky: String? = null
        var temperature: Double? = null
        var windSpeed: Double? = null
        var windDirection: Double? = null
        var precipitation: Double? = null
        var humidity: Double? = null
        var pressure: Double? = null
        var cloudCover: Double? = null

        fun toForecastPoint(): ForecastPoint = ForecastPoint(
            timeInstant = timeInstant,
            epochSeconds = epochSeconds,
            sky = sky,
            temperature = temperature,
            windSpeed = windSpeed,
            windDirection = windDirection,
            precipitation = precipitation,
            humidity = humidity,
            pressure = pressure,
            cloudCover = cloudCover,
        )
    }
}
