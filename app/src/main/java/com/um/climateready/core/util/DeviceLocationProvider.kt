package com.um.climateready.core.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

data class DeviceAreaLocation(
    val latitude: Double,
    val longitude: Double,
    val areaLabel: String,
    val isFromDevice: Boolean
)

/**
 * Resolves the user's current area using native Android LocationManager + Geocoder,
 * with clean persistence and safe fallback to Universiti Malaya / Petaling Jaya.
 */
object DeviceLocationProvider {

    const val DEFAULT_LAT = 3.1209
    const val DEFAULT_LON = 101.6538
    const val DEFAULT_AREA = "Petaling Jaya / UM"

    private const val PREFS_NAME = "device_location_prefs"
    private const val KEY_LAT = "loc_lat"
    private const val KEY_LON = "loc_lon"
    private const val KEY_AREA = "loc_area"
    private const val KEY_FROM_DEVICE = "loc_from_device"
    private const val STALE_FIX_MS = 15L * 60L * 1000L

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun getSavedOrDefaultLocation(context: Context): DeviceAreaLocation {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LON)) {
            return DeviceAreaLocation(DEFAULT_LAT, DEFAULT_LON, DEFAULT_AREA, isFromDevice = false)
        }
        val lat = Double.fromBits(prefs.getLong(KEY_LAT, DEFAULT_LAT.toRawBits()))
        val lon = Double.fromBits(prefs.getLong(KEY_LON, DEFAULT_LON.toRawBits()))
        val area = prefs.getString(KEY_AREA, DEFAULT_AREA)?.takeIf { it.isNotBlank() } ?: DEFAULT_AREA
        val fromDevice = prefs.getBoolean(KEY_FROM_DEVICE, false)
        return DeviceAreaLocation(lat, lon, area, fromDevice)
    }

    /**
     * Resolves the phone's current coordinates and human-readable area name on a background thread.
     * Falls back to saved/default campus location if permission is missing or location services are off.
     */
    fun resolveCurrentOrSavedLocation(context: Context): DeviceAreaLocation {
        val appContext = context.applicationContext
        if (!hasLocationPermission(appContext)) {
            return getSavedOrDefaultLocation(appContext)
        }

        val location = fetchDeviceLocation(appContext) ?: return getSavedOrDefaultLocation(appContext)
        val areaLabel = reverseGeocodeArea(appContext, location.latitude, location.longitude)
        val resolved = DeviceAreaLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            areaLabel = areaLabel,
            isFromDevice = true
        )
        saveLocation(appContext, resolved)
        return resolved
    }

    private fun saveLocation(context: Context, loc: DeviceAreaLocation) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_LAT, loc.latitude.toRawBits())
            .putLong(KEY_LON, loc.longitude.toRawBits())
            .putString(KEY_AREA, loc.areaLabel)
            .putBoolean(KEY_FROM_DEVICE, loc.isFromDevice)
            .apply()
    }

    @SuppressLint("MissingPermission")
    private fun fetchDeviceLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )

        var bestLast: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null && (bestLast == null || loc.time > bestLast.time)) {
                bestLast = loc
            }
        }

        val now = System.currentTimeMillis()
        if (bestLast != null && (now - bestLast.time) <= STALE_FIX_MS) {
            return bestLast
        }

        val activeProvider = providers.firstOrNull { provider ->
            provider != LocationManager.PASSIVE_PROVIDER &&
                runCatching { lm.isProviderEnabled(provider) }.getOrDefault(false)
        } ?: return bestLast

        val freshLoc = requestSingleFix(lm, activeProvider)
        return freshLoc ?: bestLast
    }

    @SuppressLint("MissingPermission")
    private fun requestSingleFix(lm: LocationManager, provider: String): Location? {
        var result: Location? = null
        val latch = CountDownLatch(1)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val executor = Executors.newSingleThreadExecutor()
                val cancelSignal = CancellationSignal()
                lm.getCurrentLocation(provider, cancelSignal, executor) { loc ->
                    result = loc
                    latch.countDown()
                }
                if (!latch.await(4, TimeUnit.SECONDS)) {
                    cancelSignal.cancel()
                }
                executor.shutdown()
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        result = location
                        latch.countDown()
                    }
                }
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                latch.await(4, TimeUnit.SECONDS)
                runCatching { lm.removeUpdates(listener) }
            }
        } catch (e: Exception) {
            SafeLog.w("DeviceLocationProvider", "Single location fix failed for $provider", e)
        }
        return result
    }

    private fun reverseGeocodeArea(context: Context, lat: Double, lon: Double): String {
        if (!Geocoder.isPresent()) {
            return formatAreaLabel(null, null, null, null, lat, lon)
        }
        val geocoder = Geocoder(context, Locale.getDefault())
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                var formatted: String? = null
                val latch = CountDownLatch(1)
                geocoder.getFromLocation(lat, lon, 1) { addresses ->
                    val addr = addresses.firstOrNull()
                    if (addr != null) {
                        formatted = formatAreaLabel(
                            subLocality = addr.subLocality,
                            locality = addr.locality,
                            subAdminArea = addr.subAdminArea,
                            adminArea = addr.adminArea,
                            lat = lat,
                            lon = lon
                        )
                    }
                    latch.countDown()
                }
                latch.await(3, TimeUnit.SECONDS)
                formatted ?: formatAreaLabel(null, null, null, null, lat, lon)
            } else {
                @Suppress("DEPRECATION")
                val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                if (addr != null) {
                    formatAreaLabel(
                        subLocality = addr.subLocality,
                        locality = addr.locality,
                        subAdminArea = addr.subAdminArea,
                        adminArea = addr.adminArea,
                        lat = lat,
                        lon = lon
                    )
                } else {
                    formatAreaLabel(null, null, null, null, lat, lon)
                }
            }
        } catch (e: Exception) {
            SafeLog.w("DeviceLocationProvider", "Reverse geocoding failed; using coordinate label", e)
            formatAreaLabel(null, null, null, null, lat, lon)
        }
    }

    fun formatAreaLabel(
        subLocality: String?,
        locality: String?,
        subAdminArea: String?,
        adminArea: String?,
        lat: Double,
        lon: Double
    ): String {
        val sub = subLocality?.trim()?.takeIf { it.isNotEmpty() }
        val loc = locality?.trim()?.takeIf { it.isNotEmpty() }
        val subAdmin = subAdminArea?.trim()?.takeIf { it.isNotEmpty() }
        val admin = adminArea?.trim()?.takeIf { it.isNotEmpty() }

        return when {
            sub != null && loc != null && !sub.equals(loc, ignoreCase = true) -> "$sub, $loc"
            loc != null && admin != null && !loc.equals(admin, ignoreCase = true) -> "$loc, $admin"
            loc != null -> loc
            sub != null -> sub
            subAdmin != null && admin != null && !subAdmin.equals(admin, ignoreCase = true) -> "$subAdmin, $admin"
            subAdmin != null -> subAdmin
            admin != null -> admin
            else -> String.format(Locale.US, "Area (%.2f°, %.2f°)", lat, lon)
        }
    }
}
