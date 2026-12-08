package com.mutenroid.meteosix.domain

object SkyCatalog {
    private const val FALLBACK_ICON = "dialog-question-symbolic"
    private const val FALLBACK_LABEL = "Sin datos"

    private val icons = mapOf(
        "SUNNY" to "weather-clear-symbolic",
        "HIGH_CLOUDS" to "weather-few-clouds-symbolic",
        "PARTLY_CLOUDY" to "weather-few-clouds-symbolic",
        "MID_CLOUDS" to "weather-overcast-symbolic",
        "CLOUDY" to "weather-overcast-symbolic",
        "MOSTLY_CLOUDY" to "weather-overcast-symbolic",
        "OVERCAST" to "weather-overcast-symbolic",
        "FOG" to "weather-fog-symbolic",
        "FOG_BANK" to "weather-fog-symbolic",
        "MIST" to "weather-fog-symbolic",
        "HAZE" to "weather-fog-symbolic",
        "DRIZZLE" to "weather-showers-symbolic",
        "RAIN" to "weather-showers-symbolic",
        "WEAK_RAIN" to "weather-showers-scattered-symbolic",
        "SHOWERS" to "weather-showers-symbolic",
        "WEAK_SHOWERS" to "weather-showers-scattered-symbolic",
        "CLOUDY_AND_WEAK_SHOWERS" to "weather-showers-scattered-symbolic",
        "OVERCAST_AND_SHOWERS" to "weather-showers-symbolic",
        "INTERMITENT_SNOW" to "weather-snow-symbolic",
        "INTERMITTENT_SNOW" to "weather-snow-symbolic",
        "SNOW" to "weather-snow-symbolic",
        "CLOUDY_AND_SNOW" to "weather-snow-symbolic",
        "MELTED_SNOW" to "weather-snow-symbolic",
        "STORMS" to "weather-storm-symbolic",
        "STORM_THEN_CLOUDY" to "weather-storm-symbolic",
        "RAIN_HAIL" to "weather-showers-symbolic",
    )

    private val labels = mapOf(
        "SUNNY" to "Despejado",
        "HIGH_CLOUDS" to "Nubes altas",
        "PARTLY_CLOUDY" to "Poco nuboso",
        "MID_CLOUDS" to "Nubes medias",
        "CLOUDY" to "Nuboso",
        "MOSTLY_CLOUDY" to "Muy nuboso",
        "OVERCAST" to "Cubierto",
        "FOG" to "Niebla",
        "FOG_BANK" to "Banco de niebla",
        "MIST" to "Bruma",
        "HAZE" to "Calima",
        "DRIZZLE" to "Llovizna",
        "RAIN" to "Lluvia",
        "WEAK_RAIN" to "Lluvia débil",
        "SHOWERS" to "Chubascos",
        "WEAK_SHOWERS" to "Chubascos débiles",
        "CLOUDY_AND_WEAK_SHOWERS" to "Nuboso con chubascos débiles",
        "OVERCAST_AND_SHOWERS" to "Cubierto con chubascos",
        "INTERMITENT_SNOW" to "Nieve intermitente",
        "INTERMITTENT_SNOW" to "Nieve intermitente",
        "SNOW" to "Nieve",
        "CLOUDY_AND_SNOW" to "Nuboso con nieve",
        "MELTED_SNOW" to "Aguanieve",
        "STORMS" to "Tormenta",
        "STORM_THEN_CLOUDY" to "Tormenta y luego nuboso",
        "RAIN_HAIL" to "Lluvia con granizo",
    )

    private val nightIcons = mapOf(
        "SUNNY" to "weather-clear-night-symbolic",
        "HIGH_CLOUDS" to "weather-few-clouds-night-symbolic",
        "PARTLY_CLOUDY" to "weather-few-clouds-night-symbolic",
    )

    fun iconName(state: String?, isNight: Boolean = false): String {
        if (isNight && state != null) {
            nightIcons[state]?.let { return it }
        }
        return state?.let { icons[it] } ?: FALLBACK_ICON
    }

    fun label(state: String?): String = state?.let { labels[it] } ?: FALLBACK_LABEL
}
