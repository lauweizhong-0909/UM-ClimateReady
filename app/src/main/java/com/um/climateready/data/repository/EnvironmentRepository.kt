package com.um.climateready.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.core.model.HourlyWeatherForecast
import com.um.climateready.core.notification.WeatherAlertEvaluator
import com.um.climateready.core.notification.WeatherAlertSnapshot
import com.um.climateready.core.util.DeviceLocationProvider
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class EnvironmentRepository(context: Context) {

    private val appContext = context.applicationContext
    private val gson = Gson()
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("env_status_prefs", Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .build()

    /**
     * Fast non-blocking snapshot for immediate UI rendering (returns latest cached reading
     * if available, otherwise a default Petaling Jaya baseline snapshot with forecast).
     */
    fun fetchEnvironmentalStatus(): EnvironmentalStatus {
        return getCachedStatus() ?: run {
            val defaultForecast = buildDefaultForecast()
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
                forecastSummary = buildForecastSummary(defaultForecast),
                hourlyForecast = defaultForecast
            )
        }
    }

    /**
     * Fetches live weather, hourly temperature/weather predictions, and PM2.5 air quality
     * for the phone's current detected area (falling back to UM / Petaling Jaya if unavailable).
     * Must be called on a background thread (e.g., Dispatchers.IO).
     */
    fun fetchLiveFromNetwork(): EnvironmentalStatus {
        return try {
            val areaLocation = DeviceLocationProvider.resolveCurrentOrSavedLocation(appContext)
            val weatherJson = fetchJson(buildWeatherUrl(areaLocation.latitude, areaLocation.longitude))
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

            val pm25 = try {
                val aqJson = fetchJson(buildAirQualityUrl(areaLocation.latitude, areaLocation.longitude))
                aqJson?.optJSONObject("current")?.optDouble("pm2_5", Double.NaN)
                    ?.takeIf { !it.isNaN() }
            } catch (_: Exception) {
                null
            }

            val peakRainProb = hourlyForecast.maxOfOrNull { it.rainProbability } ?: 0
            val peakForecastTemp = hourlyForecast.maxOfOrNull { it.temperatureC } ?: tempC

            val dominantHazard = classifyDominantHazard(
                temperatureC = maxOf(tempC, peakForecastTemp),
                humidityPercent = humidity,
                rainMm = if (peakRainProb >= 65) maxOf(rainMm, 2.5) else rainMm,
                pm25 = pm25
            )

            val summary = formatSummary(tempC, humidity, rainMm, pm25)
            val forecastSummary = buildForecastSummary(hourlyForecast)

            val liveStatus = EnvironmentalStatus(
                category = dominantHazard,
                readingValue = summary,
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
                forecastSummary = forecastSummary,
                hourlyForecast = hourlyForecast
            )
            cacheStatus(liveStatus)
            liveStatus
        } catch (_: Exception) {
            fallbackStatus()
        }
    }

    /**
     * Fetches current conditions, next-hour precipitation outlook, and today's aggregate weather
     * for background alert evaluation at the user's detected area.
     */
    fun fetchWeatherNotificationSnapshot(): WeatherAlertSnapshot? {
        return try {
            val areaLocation = DeviceLocationProvider.resolveCurrentOrSavedLocation(appContext)
            val weatherJson = fetchJson(buildWeatherUrl(areaLocation.latitude, areaLocation.longitude))
                ?: return null
            val pm25 = try {
                val aqJson = fetchJson(buildAirQualityUrl(areaLocation.latitude, areaLocation.longitude))
                aqJson?.optJSONObject("current")?.optDouble("pm2_5", Double.NaN)
                    ?.takeIf { !it.isNaN() }
            } catch (_: Exception) {
                null
            }
            parseWeatherAlertSnapshot(
                areaLabel = areaLocation.areaLabel,
                weatherJson = weatherJson,
                pm25 = pm25
            )
        } catch (_: Exception) {
            null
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
        return getCachedStatus() ?: run {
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

    private fun cacheStatus(status: EnvironmentalStatus) {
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

    private fun getCachedStatus(): EnvironmentalStatus? {
        val reading = prefs.getString(KEY_READING, null) ?: return null
        val label = prefs.getString(KEY_LABEL, LOCATION_LABEL) ?: LOCATION_LABEL
        val timestamp = prefs.getLong(KEY_TIMESTAMP, System.currentTimeMillis())
        val hazard = prefs.getString(KEY_HAZARD, CATEGORY_HEAVY_RAIN) ?: CATEGORY_HEAVY_RAIN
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
                buildDefaultForecast()
            } else {
                val type = object : TypeToken<List<HourlyWeatherForecast>>() {}.type
                gson.fromJson<List<HourlyWeatherForecast>>(raw, type).orEmpty()
                    .ifEmpty { buildDefaultForecast() }
            }
        } catch (_: Exception) {
            buildDefaultForecast()
        }

        val forecastSummary = prefs.getString(KEY_FORECAST_SUMMARY, null)
            ?.takeIf { it.isNotBlank() }
            ?: buildForecastSummary(forecast)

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
        const val CATEGORY_HEAVY_RAIN = "HEAVY_RAIN"
        const val CATEGORY_EXTREME_HEAT = "EXTREME_HEAT"
        const val CATEGORY_HAZE = "HAZE_AIR_QUALITY"

        private const val LOCATION_LABEL = DeviceLocationProvider.DEFAULT_AREA

        fun buildWeatherUrl(lat: Double, lon: Double): String = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                "&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m,weather_code" +
                "&hourly=temperature_2m,precipitation_probability,precipitation,weather_code" +
                "&forecast_days=2&timezone=auto",
            lat,
            lon
        )

        fun buildAirQualityUrl(lat: Double, lon: Double): String = String.format(
            Locale.US,
            "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.4f&longitude=%.4f&current=pm2_5",
            lat,
            lon
        )

        fun parseWeatherAlertSnapshot(
            areaLabel: String,
            weatherJson: JSONObject,
            pm25: Double?
        ): WeatherAlertSnapshot? {
            val currentWeather = weatherJson.optJSONObject("current") ?: return null
            val tempC = currentWeather.optDouble("temperature_2m", 31.0)
            val rainMm = currentWeather.optDouble("precipitation", 0.0)
            val currentCode = currentWeather.optInt("weather_code", 2)
            val (currentCondition, _) = mapWmoWeatherCode(currentCode)
            val currentIsoTime = currentWeather.optString("time", "")

            val hourly = weatherJson.optJSONObject("hourly")
            val times = hourly?.optJSONArray("time")
            val temps = hourly?.optJSONArray("temperature_2m")
            val rainProbs = hourly?.optJSONArray("precipitation_probability")
            val rainMms = hourly?.optJSONArray("precipitation")
            val codes = hourly?.optJSONArray("weather_code")

            val count = minOf(times?.length() ?: 0, temps?.length() ?: 0)
            if (count == 0 || times == null || temps == null) {
                return WeatherAlertSnapshot(
                    areaLabel = areaLabel,
                    currentTempC = tempC,
                    currentRainMm = rainMm,
                    currentPm25 = pm25,
                    currentCondition = currentCondition,
                    nextHourRainProb = 0,
                    nextHourRainMm = 0.0,
                    nextHourWeatherCode = currentCode,
                    todayMaxTempC = tempC,
                    todayMaxRainProb = 0,
                    todayTotalRainMm = rainMm,
                    todayHasRainCode = WeatherAlertEvaluator.isRainWeatherCode(currentCode),
                    todayConditionSummary = currentCondition
                )
            }

            val currentHourPrefix = if (currentIsoTime.length >= 13) {
                currentIsoTime.substring(0, 13)
            } else {
                SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).apply {
                    timeZone = TimeZone.getDefault()
                }.format(Date())
            }
            val todayPrefix = currentHourPrefix.take(10)

            var startIdx = 0
            for (i in 0 until count) {
                val t = times.optString(i, "")
                if (t.length >= 13 && t.substring(0, 13) >= currentHourPrefix) {
                    startIdx = i
                    break
                }
            }

            val nextIdx = (startIdx + 1).coerceAtMost(count - 1)
            val nextHourRainProb = (rainProbs?.optInt(nextIdx, 0) ?: 0).coerceIn(0, 100)
            val nextHourRainMm = (rainMms?.optDouble(nextIdx, 0.0) ?: 0.0).coerceAtLeast(0.0)
            val nextHourWeatherCode = codes?.optInt(nextIdx, currentCode) ?: currentCode

            var todayMaxTempC = tempC
            var todayMaxRainProb = 0
            var todayTotalRainMm = 0.0
            var todayHasRainCode = WeatherAlertEvaluator.isRainWeatherCode(currentCode)
            var representativeRainCode = currentCode

            for (i in 0 until count) {
                val t = times.optString(i, "")
                if (!t.startsWith(todayPrefix)) continue

                val hTemp = temps.optDouble(i, tempC)
                if (hTemp > todayMaxTempC) todayMaxTempC = hTemp

                val hProb = (rainProbs?.optInt(i, 0) ?: 0).coerceIn(0, 100)
                if (hProb > todayMaxRainProb) todayMaxRainProb = hProb

                val hMm = (rainMms?.optDouble(i, 0.0) ?: 0.0).coerceAtLeast(0.0)
                todayTotalRainMm += hMm

                val hCode = codes?.optInt(i, currentCode) ?: currentCode
                if (WeatherAlertEvaluator.isRainWeatherCode(hCode)) {
                    todayHasRainCode = true
                    if (!WeatherAlertEvaluator.isRainWeatherCode(representativeRainCode) || hCode > representativeRainCode) {
                        representativeRainCode = hCode
                    }
                }
            }

            val todayConditionSummary = if (todayHasRainCode) {
                mapWmoWeatherCode(representativeRainCode).first
            } else {
                currentCondition
            }

            return WeatherAlertSnapshot(
                areaLabel = areaLabel,
                currentTempC = tempC,
                currentRainMm = rainMm,
                currentPm25 = pm25,
                currentCondition = currentCondition,
                nextHourRainProb = nextHourRainProb,
                nextHourRainMm = nextHourRainMm,
                nextHourWeatherCode = nextHourWeatherCode,
                todayMaxTempC = todayMaxTempC,
                todayMaxRainProb = todayMaxRainProb,
                todayTotalRainMm = todayTotalRainMm,
                todayHasRainCode = todayHasRainCode,
                todayConditionSummary = todayConditionSummary
            )
        }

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

        /**
         * Maps WMO weather interpretation codes to human-readable labels and icons.
         */
        fun mapWmoWeatherCode(code: Int): Pair<String, String> = when (code) {
            0 -> "Clear Sky" to "☀️"
            1, 2 -> "Partly Cloudy" to "⛅"
            3 -> "Overcast" to "☁️"
            45, 48 -> "Hazy / Fog" to "🌫️"
            51, 53, 55, 56, 57 -> "Light Drizzle" to "🌦️"
            61, 63, 80, 81 -> "Rain Showers" to "🌧️"
            65, 66, 67, 82 -> "Heavy Rain" to "🌧️"
            95, 96, 99 -> "Thunderstorm" to "⛈️"
            else -> "Partly Cloudy" to "⛅"
        }

        /**
         * Parses up to 6 upcoming hourly forecast points (every 2 hours for a 12-hour outlook).
         */
        fun parseHourlyForecast(
            weatherJson: JSONObject,
            currentIsoTime: String
        ): List<HourlyWeatherForecast> {
            val hourly = weatherJson.optJSONObject("hourly") ?: return emptyList()
            val times = hourly.optJSONArray("time") ?: return emptyList()
            val temps = hourly.optJSONArray("temperature_2m") ?: return emptyList()
            val rainProbs = hourly.optJSONArray("precipitation_probability")
            val codes = hourly.optJSONArray("weather_code")

            val count = minOf(times.length(), temps.length())
            if (count == 0) return emptyList()

            val currentPrefix = if (currentIsoTime.length >= 13) {
                currentIsoTime.substring(0, 13)
            } else {
                val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("Asia/Kuala_Lumpur")
                }
                fmt.format(Date())
            }

            var startIdx = 0
            for (i in 0 until count) {
                val t = times.optString(i, "")
                if (t.length >= 13 && t.substring(0, 13) >= currentPrefix) {
                    startIdx = i
                    break
                }
            }

            val result = mutableListOf<HourlyWeatherForecast>()
            var idx = startIdx
            while (idx < count && result.size < 6) {
                val rawTime = times.optString(idx, "")
                val timeLabel = if (rawTime.length >= 16) rawTime.substring(11, 16) else rawTime
                val temp = temps.optDouble(idx, 30.0)
                val rainProb = rainProbs?.optInt(idx, 0) ?: 0
                val code = codes?.optInt(idx, 2) ?: 2
                val (label, icon) = mapWmoWeatherCode(code)

                result.add(
                    HourlyWeatherForecast(
                        timeLabel = timeLabel,
                        temperatureC = temp,
                        rainProbability = rainProb.coerceIn(0, 100),
                        weatherCondition = label,
                        weatherIcon = icon
                    )
                )
                idx += 2
            }
            return result
        }

        fun buildForecastSummary(forecast: List<HourlyWeatherForecast>): String {
            if (forecast.isEmpty()) return "Forecast unavailable offline."
            val minTemp = forecast.minOf { it.temperatureC }
            val maxTemp = forecast.maxOf { it.temperatureC }
            val peakRainItem = forecast.maxByOrNull { it.rainProbability }
            val peakRain = peakRainItem?.rainProbability ?: 0
            val peakCond = peakRainItem?.weatherCondition ?: forecast.first().weatherCondition
            return String.format(
                Locale.US,
                "12h Prediction: %.0f°C–%.0f°C • Peak rain %d%% (%s)",
                minTemp,
                maxTemp,
                peakRain,
                peakCond
            )
        }

        fun buildDefaultForecast(): List<HourlyWeatherForecast> = listOf(
            HourlyWeatherForecast("Now", 31.0, 30, "Partly Cloudy", "⛅"),
            HourlyWeatherForecast("+2h", 32.5, 45, "Partly Cloudy", "⛅"),
            HourlyWeatherForecast("+4h", 30.0, 75, "Thunderstorm", "⛈️"),
            HourlyWeatherForecast("+6h", 28.0, 60, "Rain Showers", "🌧️"),
            HourlyWeatherForecast("+8h", 27.0, 35, "Overcast", "☁️"),
            HourlyWeatherForecast("+10h", 26.5, 20, "Partly Cloudy", "⛅")
        )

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
