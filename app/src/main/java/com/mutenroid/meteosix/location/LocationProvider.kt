package com.mutenroid.meteosix.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat

data class LatLon(
    val latitude: Double,
    val longitude: Double,
)

val DEFAULT_LOCATION = SavedLocation(
    name = "A Coruña",
    municipality = "A Coruña",
    latitude = 43.3623,
    longitude = -8.4115,
)

fun isInGalicia(latitude: Double, longitude: Double): Boolean =
    latitude in 41.7..43.9 && longitude in -9.4..-6.6

class LocationProvider(private val context: Context) {
    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

    fun lastKnownInGalicia(): LatLon? {
        if (!hasPermission()) return null

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )

        for (provider in providers) {
            val location = try {
                manager.getLastKnownLocation(provider)
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }

            if (location != null && isInGalicia(location.latitude, location.longitude)) {
                return LatLon(location.latitude, location.longitude)
            }
        }

        return null
    }
}
