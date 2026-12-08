package com.mutenroid.meteosix.ui

import androidx.annotation.StringRes
import com.mutenroid.meteosix.R

@StringRes
fun skyLabelRes(state: String?): Int = when (state) {
    "SUNNY" -> R.string.sky_sunny
    "HIGH_CLOUDS" -> R.string.sky_high_clouds
    "PARTLY_CLOUDY" -> R.string.sky_partly_cloudy
    "MID_CLOUDS" -> R.string.sky_mid_clouds
    "CLOUDY" -> R.string.sky_cloudy
    "MOSTLY_CLOUDY" -> R.string.sky_mostly_cloudy
    "OVERCAST" -> R.string.sky_overcast
    "FOG" -> R.string.sky_fog
    "FOG_BANK" -> R.string.sky_fog_bank
    "MIST" -> R.string.sky_mist
    "HAZE" -> R.string.sky_haze
    "DRIZZLE" -> R.string.sky_drizzle
    "RAIN" -> R.string.sky_rain
    "WEAK_RAIN" -> R.string.sky_weak_rain
    "SHOWERS" -> R.string.sky_showers
    "WEAK_SHOWERS" -> R.string.sky_weak_showers
    "CLOUDY_AND_WEAK_SHOWERS" -> R.string.sky_cloudy_and_weak_showers
    "OVERCAST_AND_SHOWERS" -> R.string.sky_overcast_and_showers
    "INTERMITENT_SNOW" -> R.string.sky_intermitent_snow
    "INTERMITTENT_SNOW" -> R.string.sky_intermittent_snow
    "SNOW" -> R.string.sky_snow
    "CLOUDY_AND_SNOW" -> R.string.sky_cloudy_and_snow
    "MELTED_SNOW" -> R.string.sky_melted_snow
    "STORMS" -> R.string.sky_storms
    "STORM_THEN_CLOUDY" -> R.string.sky_storm_then_cloudy
    "RAIN_HAIL" -> R.string.sky_rain_hail
    else -> R.string.sky_unknown
}
