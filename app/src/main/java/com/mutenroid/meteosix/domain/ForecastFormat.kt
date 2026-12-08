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
    private val spanish = Locale.forLanguageTag("es-ES")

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

    fun dayLabel(epochSeconds: Long, now: ZonedDateTime = nowInMadrid()): String {
        val date = Instant.ofEpochSecond(epochSeconds).atZone(MADRID).toLocalDate()
        val today = now.withZoneSameInstant(MADRID).toLocalDate()

        if (date == today) return "Hoy"
        if (date == today.plusDays(1)) return "Mañana"

        val weekday = date.dayOfWeek.getDisplayName(TextStyle.FULL, spanish)
        return weekday.replaceFirstChar { it.titlecase(spanish) }
    }

    fun updated(epochMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis == null) return "Sin actualizar"

        val minutes = floor((nowMillis - epochMillis).toDouble() / 60_000.0).toInt()
        if (minutes < 1) return "Ahora mismo"
        if (minutes < 60) return "Hace $minutes min"
        if (minutes < 1_440) return "Hace ${minutes / 60} h"

        return "Hace más de un día"
    }
}
