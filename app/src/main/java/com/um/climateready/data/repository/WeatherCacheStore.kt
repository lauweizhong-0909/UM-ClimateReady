package com.um.climateready.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.core.model.HourlyWeatherForecast
import com.um.climateready.core.util.DeviceLocationProvider
import com.um.climateready.core.util.SafeLog

/**
 * Local SharedPreferences cache for the latest [EnvironmentalStatus] snapshot.
 */
class WeatherCacheStore(context: Context) {

    private val appContext = context.applicationContext
    private val gson = Gson()
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(status: EnvironmentalStatus) {
        prefs.edit().apply {
            putString(KEY_READING, status.readingValue)
            putString(KEY_LABEL, status.locationLabel)
            putLong(KEY_TIMESTAMP, status.timestamp)
            putString(KEY_HAZARD, status.dominantHazardCategory)
            putString(KEY_CONDITION, status.weatherCondition)
            putString(KEY_ICON, status.weatherIcon)
            putString(KEY_FORECAST_SUMMARY, status.forecastSummary)
            putString(KEY_HOURLY_FORECAST, gson.toJson(status.hourlyForecast))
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

    fun load(): EnvironmentalStatus? {
        val reading = prefs.getString(KEY_READING, null) ?: return null
        val defaultArea = DeviceLocationProvider.DEFAULT_AREA
        val label = prefs.getString(KEY_LABEL, defaultArea) ?: defaultArea
        val timestamp = prefs.getLong(KEY_TIMESTAMP, System.currentTimeMillis())
        val hazard = prefs.getString(KEY_HAZARD, WeatherForecastParser.CATEGORY_HEAVY_RAIN)
            ?: WeatherForecastParser.CATEGORY_HEAVY_RAIN
        val condition = prefs.getString(KEY_CONDITION, "Partly Cloudy") ?: "Partly Cloudy"
        val icon = prefs.getString(KEY_ICON, "⛅") ?: "⛅"

        val temp = if (prefs.contains(KEY_TEMP)) prefs.getFloat(KEY_TEMP, 31f).toDouble() else null
        val humidity = if (prefs.contains(KEY_HUMIDITY)) prefs.getInt(KEY_HUMIDITY, 75) else null
        val rain = if (prefs.contains(KEY_RAIN)) prefs.getFloat(KEY_RAIN, 0f).toDouble() else null
        val wind = if (prefs.contains(KEY_WIND)) prefs.getFloat(KEY_WIND, 8f).toDouble() else null
        val pm25 = if (prefs.contains(KEY_PM25)) prefs.getFloat(KEY_PM25, 0f).toDouble() else null

        val forecast: List<HourlyWeatherForecast> = try {
            val raw = prefs.getString(KEY_HOURLY_FORECAST, null)
            if (raw.isNullOrBlank()) {
                WeatherForecastParser.buildDefaultForecast()
            } else {
                val type = object : TypeToken<List<HourlyWeatherForecast>>() {}.type
                gson.fromJson<List<HourlyWeatherForecast>>(raw, type).orEmpty()
                    .ifEmpty { WeatherForecastParser.buildDefaultForecast() }
            }
        } catch (e: Exception) {
            SafeLog.w(TAG, "Failed to deserialize cached hourly forecast", e)
            WeatherForecastParser.buildDefaultForecast()
        }

        val forecastSummary = prefs.getString(KEY_FORECAST_SUMMARY, null)
            ?.takeIf { it.isNotBlank() }
            ?: WeatherForecastParser.buildForecastSummary(forecast)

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
            dominantHazardCategory = hazard,
            weatherCondition = condition,
            weatherIcon = icon,
            forecastSummary = forecastSummary,
            hourlyForecast = forecast
        )
    }

    companion object {
        private const val TAG = "WeatherCacheStore"
        private const val PREFS_NAME = "env_status_prefs"
        private const val KEY_READING = "cached_env_reading"
        private const val KEY_LABEL = "cached_env_label"
        private const val KEY_TIMESTAMP = "cached_env_timestamp"
        private const val KEY_HAZARD = "cached_env_hazard"
        private const val KEY_CONDITION = "cached_env_condition"
        private const val KEY_ICON = "cached_env_icon"
        private const val KEY_FORECAST_SUMMARY = "cached_env_forecast_summary"
        private const val KEY_HOURLY_FORECAST = "cached_env_hourly_forecast_json"
        private const val KEY_TEMP = "cached_env_temp"
        private const val KEY_HUMIDITY = "cached_env_humidity"
        private const val KEY_RAIN = "cached_env_rain"
        private const val KEY_WIND = "cached_env_wind"
        private const val KEY_PM25 = "cached_env_pm25"
    }
}
