package com.adam.android

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object CityLocator {

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun nearestCity(context: Context, onResult: (PrayerCity?) -> Unit) {
        if (!hasPermission(context)) {
            onResult(null)
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            onResult(null)
            return
        }
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
        val lastKnown = providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }

        if (lastKnown != null && System.currentTimeMillis() - lastKnown.time < 10 * 60 * 1000) {
            onResult(closest(lastKnown.latitude, lastKnown.longitude))
            return
        }
        if (providers.isEmpty()) {
            onResult(lastKnown?.let { closest(it.latitude, it.longitude) })
            return
        }

        var finished = false
        var listener: LocationListener? = null
        val handler = Handler(Looper.getMainLooper())
        val finish: (Location?) -> Unit = { location ->
            if (!finished) {
                finished = true
                listener?.let { runCatching { manager.removeUpdates(it) } }
                val result = location ?: lastKnown
                onResult(result?.let { closest(it.latitude, it.longitude) })
            }
        }
        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                finish(location)
            }

            override fun onProviderEnabled(provider: String) {}

            override fun onProviderDisabled(provider: String) {}

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        listener = locationListener
        runCatching {
            manager.requestLocationUpdates(
                providers.first(),
                0L,
                0f,
                locationListener,
                Looper.getMainLooper()
            )
        }.onFailure { finish(null) }
        handler.postDelayed({ finish(null) }, 10_000L)
    }

    private fun closest(latitude: Double, longitude: Double): PrayerCity? =
        PrayerCities.all.minByOrNull { city ->
            distanceKm(latitude, longitude, city.latitude, city.longitude)
        }

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}
