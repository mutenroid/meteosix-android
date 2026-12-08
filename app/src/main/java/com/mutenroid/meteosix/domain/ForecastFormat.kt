package com.mutenroid.meteosix.domain

import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

object ForecastFormat {
    private val cardinals = arrayOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
    private val hourFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun temperature(value: Double?): String {
        if (value == null || !value.isFinite()) return "—"
        return "${value.roundToInt()}°"
    }

    fun wind(speed: Double?, direction: Double?): String {
        if (speed == null || !speed.isFinite()) return "—"

        val speedText = "${speed.roundToInt()} km/h"
        if (direction == null || !direction.isFinite()) return speedText

        val normalized = ((direction % 360) + 360) % 360
        val index = (normalized / 45.0).roundToInt() % cardinals.size
        return "$speedText ${cardinals[index]}"
    }

    fun precipitation(value: Double?): String {
        if (value == null || !value.isFinite()) return "—"
        return String.format(Locale.ROOT, "%.1f l/m²", value)
    }

    fun humidity(value: Double?): String {
        if (value == null || !value.isFinite()) return "—"
        return "${value.roundToInt()} %"
    }

    fun pressure(value: Double?): String {
        if (value == null || !value.isFinite()) return "—"
        return "${value.roundToInt()} hPa"
    }

    fun hour(epochSeconds: Long): String =
        Instant.ofEpochSecond(epochSeconds).atZone(MADRID).format(hourFormatter)

    fun isTomorrow(epochSeconds: Long, now: ZonedDateTime = nowInMadrid()): Boolean {
        val date = Instant.ofEpochSecond(epochSeconds).atZone(MADRID).toLocalDate()
        return date == now.withZoneSameInstant(MADRID).toLocalDate().plusDays(1)
    }

    fun isNight(epochSeconds: Long, solar: Map<String, SolarDay>?): Boolean {
        if (solar == null) return false

        val dateKey = Instant.ofEpochSecond(epochSeconds)
            .atZone(MADRID)
            .toLocalDate()
            .toString()
        val day = solar[dateKey] ?: return false

        return epochSeconds < day.sunrise || epochSeconds >= day.sunset
    }

    fun dayLabel(
        epochSeconds: Long,
        now: ZonedDateTime = nowInMadrid(),
        todayLabel: String = "Hoy",
        tomorrowLabel: String = "Mañana",
        locale: Locale = Locale.getDefault(),
    ): String {
        val date = Instant.ofEpochSecond(epochSeconds).atZone(MADRID).toLocalDate()
        val today = now.withZoneSameInstant(MADRID).toLocalDate()

        if (date == today) return todayLabel
        if (date == today.plusDays(1)) return tomorrowLabel

        val weekday = date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
        return weekday.replaceFirstChar { it.titlecase(locale) }
    }

    fun updated(
        epochMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
        nowLabel: String = "Ahora mismo",
        minutesLabel: (Int) -> String = { "Hace $it min" },
        hoursLabel: (Int) -> String = { "Hace $it h" },
        moreThanDayLabel: String = "Hace más de un día",
        neverLabel: String = "Sin actualizar",
    ): String {
        if (epochMillis == null) return neverLabel

        val minutes = floor((nowMillis - epochMillis).toDouble() / 60_000.0).toInt()
        if (minutes < 1) return nowLabel
        if (minutes < 60) return minutesLabel(minutes)
        if (minutes < 1_440) return hoursLabel(minutes / 60)

        return moreThanDayLabel
    }
}
