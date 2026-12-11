package com.um.climateready.data.repository

import android.content.Context
import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.core.model.HourlyWeatherForecast
import com.um.climateready.core.notification.WeatherAlertSnapshot
import com.um.climateready.core.util.DeviceLocationProvider
import com.um.climateready.core.util.SafeLog
import org.json.JSONObject

/**
 * Coordinates live weather retrieval ([WeatherApiClient]), telemetry parsing ([WeatherForecastParser]),
 * offline caching ([WeatherCacheStore]), and phone area resolution ([DeviceLocationProvider]).
 */
class EnvironmentRepository(
    context: Context,
    private val apiClient: WeatherApiClient = WeatherApiClient(),
    private val cacheStore: WeatherCacheStore = WeatherCacheStore(context)
) {

    private val appContext = context.applicationContext

    fun fetchEnvironmentalStatus(): EnvironmentalStatus {
        return cacheStore.load() ?: run {
            val defaultForecast = WeatherForecastParser.buildDefaultForecast()
            val savedArea = DeviceLocationProvider.getSavedOrDefaultLocation(appContext)
            EnvironmentalStatus(
                category = CATEGORY_HEAVY_RAIN,
                readingValue = "31.0°C • Humidity 78% • Rain 0.0 mm • PM2.5 18 µg/m³",
                unit = "°C",
                statusBadge = DataSourceStatus.CACHED,
                locationLabel = savedArea.areaLabel,
                timestamp = System.currentTimeMillis(),
                temperatureC = 31.0,
                humidityPercent = 78,
                rainMm = 0.0,
                windKmh = 9.0,
                pm25 = 18.0,
                dominantHazardCategory = CATEGORY_HEAVY_RAIN,
                weatherCondition = "Partly Cloudy",
                weatherIcon = "⛅",
                forecastSummary = WeatherForecastParser.buildForecastSummary(defaultForecast),
                hourlyForecast = defaultForecast
            )
        }
    }

    fun fetchLiveFromNetwork(): EnvironmentalStatus {
        return try {
            val areaLocation = DeviceLocationProvider.resolveCurrentOrSavedLocation(appContext)
            val weatherJson = apiClient.fetchJson(buildWeatherUrl(areaLocation.latitude, areaLocation.longitude))
                ?: return fallbackStatus()
            val currentWeather = weatherJson.getJSONObject("current")
            val tempC = currentWeather.optDouble("temperature_2m", 31.0)
            val humidity = currentWeather.optInt("relative_humidity_2m", 75)
            val rainMm = currentWeather.optDouble("precipitation", 0.0)
            val windKmh = currentWeather.optDouble("wind_speed_10m", 8.0)
            val currentCode = currentWeather.optInt("weather_code", 2)
            val (conditionLabel, conditionIcon) = mapWmoWeatherCode(currentCode)

            val hourlyForecast = parseHourlyForecast(
                weatherJson = weatherJson,
                currentIsoTime = currentWeather.optString("time", "")
            ).ifEmpty { buildDefaultForecast() }

            val pm25 = fetchCurrentPm25(areaLocation.latitude, areaLocation.longitude)
            val peakRainProb = hourlyForecast.maxOfOrNull { it.rainProbability } ?: 0
            val peakForecastTemp = hourlyForecast.maxOfOrNull { it.temperatureC } ?: tempC

            val dominantHazard = classifyDominantHazard(
                temperatureC = maxOf(tempC, peakForecastTemp),
                humidityPercent = humidity,
                rainMm = if (peakRainProb >= 65) maxOf(rainMm, 2.5) else rainMm,
                pm25 = pm25
            )

            val liveStatus = EnvironmentalStatus(
                category = dominantHazard,
                readingValue = formatSummary(tempC, humidity, rainMm, pm25),
                unit = "°C",
                statusBadge = DataSourceStatus.LIVE,
                locationLabel = areaLocation.areaLabel,
                timestamp = System.currentTimeMillis(),
                temperatureC = tempC,
                humidityPercent = humidity,
                rainMm = rainMm,
                windKmh = windKmh,
                pm25 = pm25,
                dominantHazardCategory = dominantHazard,
                weatherCondition = conditionLabel,
                weatherIcon = conditionIcon,
                forecastSummary = buildForecastSummary(hourlyForecast),
                hourlyForecast = hourlyForecast
            )
            cacheStore.save(liveStatus)
            liveStatus
        } catch (e: Exception) {
            SafeLog.w(TAG, "Failed to fetch live weather from network; using fallback", e)
            fallbackStatus()
        }
    }

    fun fetchWeatherNotificationSnapshot(): WeatherAlertSnapshot? {
        return try {
            val areaLocation = DeviceLocationProvider.resolveCurrentOrSavedLocation(appContext)
            val weatherJson = apiClient.fetchJson(buildWeatherUrl(areaLocation.latitude, areaLocation.longitude))
                ?: return null
            val pm25 = fetchCurrentPm25(areaLocation.latitude, areaLocation.longitude)
            parseWeatherAlertSnapshot(
                areaLabel = areaLocation.areaLabel,
                weatherJson = weatherJson,
                pm25 = pm25
            )
        } catch (e: Exception) {
            SafeLog.w(TAG, "Failed to fetch weather notification snapshot", e)
            null
        }
    }

    private fun fetchCurrentPm25(lat: Double, lon: Double): Double? {
        return try {
            val aqJson = apiClient.fetchJson(buildAirQualityUrl(lat, lon))
            aqJson?.optJSONObject("current")?.optDouble("pm2_5", Double.NaN)
                ?.takeIf { !it.isNaN() }
        } catch (e: Exception) {
            SafeLog.w(TAG, "Air quality PM2.5 fetch failed", e)
            null
        }
    }

    private fun fallbackStatus(): EnvironmentalStatus {
        return cacheStore.load() ?: run {
            val defaultForecast = buildDefaultForecast()
            val savedArea = DeviceLocationProvider.getSavedOrDefaultLocation(appContext)
            EnvironmentalStatus(
                category = CATEGORY_HEAVY_RAIN,
                readingValue = "Environmental monitoring currently unavailable",
                unit = "",
                statusBadge = DataSourceStatus.UNAVAILABLE,
                locationLabel = savedArea.areaLabel,
                timestamp = System.currentTimeMillis(),
                alertMessage = "Offline mode - unable to fetch live data.",
                dominantHazardCategory = CATEGORY_HEAVY_RAIN,
                weatherCondition = "Offline",
                weatherIcon = "⛅",
                forecastSummary = buildForecastSummary(defaultForecast),
                hourlyForecast = defaultForecast
            )
        }
    }

    companion object {
        private const val TAG = "EnvironmentRepository"

        const val CATEGORY_HEAVY_RAIN = WeatherForecastParser.CATEGORY_HEAVY_RAIN
        const val CATEGORY_EXTREME_HEAT = WeatherForecastParser.CATEGORY_EXTREME_HEAT
        const val CATEGORY_HAZE = WeatherForecastParser.CATEGORY_HAZE
        const val CATEGORY_ALL = WeatherForecastParser.CATEGORY_ALL

        fun buildWeatherUrl(lat: Double, lon: Double): String =
            WeatherApiClient.buildWeatherUrl(lat, lon)

        fun buildAirQualityUrl(lat: Double, lon: Double): String =
            WeatherApiClient.buildAirQualityUrl(lat, lon)

        fun mapWmoWeatherCode(code: Int): Pair<String, String> =
            WeatherForecastParser.mapWmoWeatherCode(code)

        fun parseHourlyForecast(weatherJson: JSONObject, currentIsoTime: String): List<HourlyWeatherForecast> =
            WeatherForecastParser.parseHourlyForecast(weatherJson, currentIsoTime)

        fun parseWeatherAlertSnapshot(areaLabel: String, weatherJson: JSONObject, pm25: Double?): WeatherAlertSnapshot? =
            WeatherForecastParser.parseWeatherAlertSnapshot(areaLabel, weatherJson, pm25)

        fun buildForecastSummary(forecast: List<HourlyWeatherForecast>): String =
            WeatherForecastParser.buildForecastSummary(forecast)

        fun buildDefaultForecast(): List<HourlyWeatherForecast> =
            WeatherForecastParser.buildDefaultForecast()

        fun classifyDominantHazard(
            temperatureC: Double?,
            humidityPercent: Int?,
            rainMm: Double?,
            pm25: Double?
        ): String = WeatherForecastParser.classifyDominantHazard(temperatureC, humidityPercent, rainMm, pm25)

        fun hazardDisplayName(category: String): String =
            WeatherForecastParser.hazardDisplayName(category)

        fun formatSummary(
            temperatureC: Double,
            humidityPercent: Int,
            rainMm: Double,
            pm25: Double?
        ): String = WeatherForecastParser.formatSummary(temperatureC, humidityPercent, rainMm, pm25)
    }
}
