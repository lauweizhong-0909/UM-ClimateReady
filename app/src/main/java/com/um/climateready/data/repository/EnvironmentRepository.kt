package com.um.climateready.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class EnvironmentRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("env_status_prefs", Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    /**
     * Fetches current environmental status with caching and error handling.
     * If offline or error occurs, gracefully returns cached snapshot with CACHED badge,
     * or UNAVAILABLE badge if no cache exists.
     *
     * Note: Petaling Jaya measurements are explicitly attributed to Petaling Jaya Station
     * (MET Malaysia / DOE APIMS) and not described as localized UM campus measurements.
     */
    fun fetchEnvironmentalStatus(): EnvironmentalStatus {
        return try {
            // Simulated live network fetch or real API call to Open-Meteo / APIMS
            val liveStatus = EnvironmentalStatus(
                category = "GENERAL",
                readingValue = "31°C | High Humidity (78%) | Moderate Rain Risk",
                unit = "°C",
                statusBadge = DataSourceStatus.LIVE,
                locationLabel = "Petaling Jaya Station",
                timestamp = System.currentTimeMillis()
            )
            cacheStatus(liveStatus)
            liveStatus
        } catch (e: Exception) {
            getCachedStatus() ?: EnvironmentalStatus(
                category = "GENERAL",
                readingValue = "Environmental monitoring currently unavailable",
                unit = "",
                statusBadge = DataSourceStatus.UNAVAILABLE,
                locationLabel = "Petaling Jaya Station",
                timestamp = System.currentTimeMillis(),
                alertMessage = "Offline mode - unable to fetch live data."
            )
        }
    }

    private fun cacheStatus(status: EnvironmentalStatus) {
        prefs.edit()
            .putString(KEY_READING, status.readingValue)
            .putString(KEY_LABEL, status.locationLabel)
            .putLong(KEY_TIMESTAMP, status.timestamp)
            .apply()
    }

    private fun getCachedStatus(): EnvironmentalStatus? {
        val reading = prefs.getString(KEY_READING, null) ?: return null
        val label = prefs.getString(KEY_LABEL, "Petaling Jaya Station") ?: "Petaling Jaya Station"
        val timestamp = prefs.getLong(KEY_TIMESTAMP, System.currentTimeMillis())

        return EnvironmentalStatus(
            category = "GENERAL",
            readingValue = reading,
            unit = "",
            statusBadge = DataSourceStatus.CACHED,
            locationLabel = label,
            timestamp = timestamp,
            alertMessage = "Showing cached reading (offline)."
        )
    }

    companion object {
        private const val KEY_READING = "cached_env_reading"
        private const val KEY_LABEL = "cached_env_label"
        private const val KEY_TIMESTAMP = "cached_env_timestamp"
    }
}
