package com.um.climateready.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

class EnvironmentRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("env_status_prefs", Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .build()

    /**
     * Fast non-blocking snapshot for immediate UI rendering (returns latest cached reading
     * if available, otherwise a default Petaling Jaya baseline snapshot).
     */
    fun fetchEnvironmentalStatus(): EnvironmentalStatus {
        return getCachedStatus() ?: EnvironmentalStatus(
            category = CATEGORY_HEAVY_RAIN,
            readingValue = "31°C • Humidity 78% • Rain 0.0 mm • PM2.5 18 µg/m³",
            unit = "°C",
            statusBadge = DataSourceStatus.CACHED,
            locationLabel = LOCATION_LABEL,
            timestamp = System.currentTimeMillis(),
            temperatureC = 31.0,
            humidityPercent = 78,
            rainMm = 0.0,
            windKmh = 9.0,
            pm25 = 18.0,
            dominantHazardCategory = CATEGORY_HEAVY_RAIN
        )
    }

    /**
     * Fetches live Petaling Jaya / UM weather and PM2.5 air quality from Open-Meteo.
     * Must be called on a background thread (e.g., Dispatchers.IO).
     * Gracefully falls back to cached snapshot (CACHED) or UNAVAILABLE if offline.
     */
    fun fetchLiveFromNetwork(): EnvironmentalStatus {
        return try {
            val weatherJson = fetchJson(OPEN_METEO_WEATHER_URL)
                ?: return fallbackStatus()
            val currentWeather = weatherJson.getJSONObject("current")
            val tempC = currentWeather.optDouble("temperature_2m", 31.0)
            val humidity = currentWeather.optInt("relative_humidity_2m", 75)
            val rainMm = currentWeather.optDouble("precipitation", 0.0)
            val windKmh = currentWeather.optDouble("wind_speed_10m", 8.0)

            val pm25 = try {
                val aqJson = fetchJson(OPEN_METEO_AIR_QUALITY_URL)
                aqJson?.optJSONObject("current")?.optDouble("pm2_5", Double.NaN)
                    ?.takeIf { !it.isNaN() }
            } catch (_: Exception) {
                null
            }

            val dominantHazard = classifyDominantHazard(
                temperatureC = tempC,
                humidityPercent = humidity,
                rainMm = rainMm,
                pm25 = pm25
            )

            val summary = formatSummary(tempC, humidity, rainMm, pm25)
            val liveStatus = EnvironmentalStatus(
                category = dominantHazard,
                readingValue = summary,
                unit = "°C",
                statusBadge = DataSourceStatus.LIVE,
                locationLabel = LOCATION_LABEL,
                timestamp = System.currentTimeMillis(),
                temperatureC = tempC,
                humidityPercent = humidity,
                rainMm = rainMm,
                windKmh = windKmh,
                pm25 = pm25,
                dominantHazardCategory = dominantHazard
            )
            cacheStatus(liveStatus)
            liveStatus
        } catch (_: Exception) {
            fallbackStatus()
        }
    }

    private fun fetchJson(url: String): JSONObject? {
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            return JSONObject(body)
        }
    }

    private fun fallbackStatus(): EnvironmentalStatus {
        return getCachedStatus() ?: EnvironmentalStatus(
            category = CATEGORY_HEAVY_RAIN,
            readingValue = "Environmental monitoring currently unavailable",
            unit = "",
            statusBadge = DataSourceStatus.UNAVAILABLE,
            locationLabel = LOCATION_LABEL,
            timestamp = System.currentTimeMillis(),
            alertMessage = "Offline mode - unable to fetch live data.",
            dominantHazardCategory = CATEGORY_HEAVY_RAIN
        )
    }

    private fun cacheStatus(status: EnvironmentalStatus) {
        prefs.edit().apply {
            putString(KEY_READING, status.readingValue)
            putString(KEY_LABEL, status.locationLabel)
            putLong(KEY_TIMESTAMP, status.timestamp)
            putString(KEY_HAZARD, status.dominantHazardCategory)
            status.temperatureC?.let { putFloat(KEY_TEMP, it.toFloat()) }
            status.humidityPercent?.let { putInt(KEY_HUMIDITY, it) }
            status.rainMm?.let { putFloat(KEY_RAIN, it.toFloat()) }
            status.windKmh?.let { putFloat(KEY_WIND, it.toFloat()) }
            if (status.pm25 != null) {
                putFloat(KEY_PM25, status.pm25.toFloat())
            } else {
                remove(KEY_PM25)
            }
            apply()
        }
    }

    private fun getCachedStatus(): EnvironmentalStatus? {
        val reading = prefs.getString(KEY_READING, null) ?: return null
        val label = prefs.getString(KEY_LABEL, LOCATION_LABEL) ?: LOCATION_LABEL
        val timestamp = prefs.getLong(KEY_TIMESTAMP, System.currentTimeMillis())
        val hazard = prefs.getString(KEY_HAZARD, CATEGORY_HEAVY_RAIN) ?: CATEGORY_HEAVY_RAIN

        val temp = if (prefs.contains(KEY_TEMP)) prefs.getFloat(KEY_TEMP, 31f).toDouble() else null
        val humidity = if (prefs.contains(KEY_HUMIDITY)) prefs.getInt(KEY_HUMIDITY, 75) else null
        val rain = if (prefs.contains(KEY_RAIN)) prefs.getFloat(KEY_RAIN, 0f).toDouble() else null
        val wind = if (prefs.contains(KEY_WIND)) prefs.getFloat(KEY_WIND, 8f).toDouble() else null
        val pm25 = if (prefs.contains(KEY_PM25)) prefs.getFloat(KEY_PM25, 0f).toDouble() else null

        return EnvironmentalStatus(
            category = hazard,
            readingValue = reading,
            unit = "°C",
            statusBadge = DataSourceStatus.CACHED,
            locationLabel = label,
            timestamp = timestamp,
            alertMessage = "Showing cached reading (offline).",
            temperatureC = temp,
            humidityPercent = humidity,
            rainMm = rain,
            windKmh = wind,
            pm25 = pm25,
            dominantHazardCategory = hazard
        )
    }

    companion object {
        const val CATEGORY_HEAVY_RAIN = "HEAVY_RAIN"
        const val CATEGORY_EXTREME_HEAT = "EXTREME_HEAT"
        const val CATEGORY_HAZE = "HAZE_AIR_QUALITY"

        private const val LOCATION_LABEL = "Petaling Jaya Station"

        // Universiti Malaya / Petaling Jaya coordinates (3.1209° N, 101.6538° E)
        private const val OPEN_METEO_WEATHER_URL =
            "https://api.open-meteo.com/v1/forecast?latitude=3.1209&longitude=101.6538&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m"
        private const val OPEN_METEO_AIR_QUALITY_URL =
            "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=3.1209&longitude=101.6538&current=pm2_5"

        private const val KEY_READING = "cached_env_reading"
        private const val KEY_LABEL = "cached_env_label"
        private const val KEY_TIMESTAMP = "cached_env_timestamp"
        private const val KEY_HAZARD = "cached_env_hazard"
        private const val KEY_TEMP = "cached_env_temp"
        private const val KEY_HUMIDITY = "cached_env_humidity"
        private const val KEY_RAIN = "cached_env_rain"
        private const val KEY_WIND = "cached_env_wind"
        private const val KEY_PM25 = "cached_env_pm25"

        /**
         * Deterministically selects the primary campus climate hazard focus
         * based on live environmental measurements.
         */
        fun classifyDominantHazard(
            temperatureC: Double?,
            humidityPercent: Int?,
            rainMm: Double?,
            pm25: Double?
        ): String {
            if (pm25 != null && pm25 >= 35.0) return CATEGORY_HAZE
            if (rainMm != null && rainMm >= 2.0) return CATEGORY_HEAVY_RAIN
            if (temperatureC != null && temperatureC >= 33.0) return CATEGORY_EXTREME_HEAT
            if (humidityPercent != null && humidityPercent >= 75) return CATEGORY_HEAVY_RAIN
            return CATEGORY_EXTREME_HEAT
        }

        fun hazardDisplayName(category: String): String = when (category) {
            CATEGORY_HEAVY_RAIN -> "Heavy Rain & Flooding"
            CATEGORY_EXTREME_HEAT -> "Extreme Heat Stress"
            CATEGORY_HAZE -> "Haze & Air Quality"
            else -> "Campus Climate Preparedness"
        }

        fun formatSummary(
            temperatureC: Double,
            humidityPercent: Int,
            rainMm: Double,
            pm25: Double?
        ): String {
            val tempStr = String.format(Locale.US, "%.1f°C", temperatureC)
            val rainStr = String.format(Locale.US, "%.1f mm", rainMm)
            val pmStr = if (pm25 != null) {
                String.format(Locale.US, " • PM2.5 %.0f µg/m³", pm25)
            } else {
                ""
            }
            return "$tempStr • Humidity $humidityPercent% • Rain $rainStr$pmStr"
        }
    }
}
