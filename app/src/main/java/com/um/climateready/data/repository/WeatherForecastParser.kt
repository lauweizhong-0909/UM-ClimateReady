package com.um.climateready.data.repository

import com.um.climateready.core.model.HourlyWeatherForecast
import com.um.climateready.core.notification.WeatherAlertEvaluator
import com.um.climateready.core.notification.WeatherAlertSnapshot
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Pure stateless parser and climate hazard classifier for Open-Meteo telemetry.
 */
object WeatherForecastParser {

    const val CATEGORY_HEAVY_RAIN = "HEAVY_RAIN"
    const val CATEGORY_EXTREME_HEAT = "EXTREME_HEAT"
    const val CATEGORY_HAZE = "HAZE_AIR_QUALITY"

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
            SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Kuala_Lumpur")
            }.format(Date())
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
