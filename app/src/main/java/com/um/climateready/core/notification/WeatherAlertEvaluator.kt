package com.um.climateready.core.notification

import java.util.Locale

data class WeatherAlertSnapshot(
    val areaLabel: String,
    val currentTempC: Double,
    val currentRainMm: Double,
    val currentPm25: Double?,
    val currentCondition: String,
    val nextHourRainProb: Int,
    val nextHourRainMm: Double,
    val nextHourWeatherCode: Int,
    val todayMaxTempC: Double,
    val todayMaxRainProb: Int,
    val todayTotalRainMm: Double,
    val todayHasRainCode: Boolean,
    val todayConditionSummary: String
)

data class WeatherNotificationPayload(
    val id: Int,
    val channelId: String,
    val title: String,
    val message: String
)

/**
 * Pure decision rules for climate safety notifications:
 * 1. Next-hour rain alert (nextHourRainProb >= 50% or >= 0.5 mm or rain WMO code)
 * 2. Current high temperature warning (>= 34.0°C)
 * 3. Conditional morning briefing (only notifies if today will rain, peak temp >= 33.5°C, or PM2.5 >= 35 µg/m³)
 */
object WeatherAlertEvaluator {

    const val HIGH_TEMP_THRESHOLD_C = 34.0
    const val NEXT_HOUR_RAIN_PROB_THRESHOLD = 50
    const val NEXT_HOUR_RAIN_MM_THRESHOLD = 0.5

    const val MORNING_HIGH_TEMP_BASELINE_C = 33.5
    const val MORNING_HAZE_PM25_BASELINE = 35.0
    const val MORNING_RAIN_PROB_THRESHOLD = 50
    const val MORNING_RAIN_MM_THRESHOLD = 1.0

    const val NOTIFICATION_ID_RAIN_NEXT_HOUR = 3001
    const val NOTIFICATION_ID_HIGH_TEMP = 3002
    const val NOTIFICATION_ID_MORNING_BRIEF = 3003

    const val CHANNEL_WEATHER_ALERTS = "climate_weather_alerts"
    const val CHANNEL_MORNING_BRIEFING = "climate_morning_briefing"

    fun isRainWeatherCode(code: Int): Boolean =
        code in 51..67 || code in 80..82 || code in 95..99

    fun evaluateNextHourRainAlert(snapshot: WeatherAlertSnapshot): WeatherNotificationPayload? {
        val willRainNextHour =
            snapshot.nextHourRainProb >= NEXT_HOUR_RAIN_PROB_THRESHOLD ||
                snapshot.nextHourRainMm >= NEXT_HOUR_RAIN_MM_THRESHOLD ||
                isRainWeatherCode(snapshot.nextHourWeatherCode)

        if (!willRainNextHour) return null

        val rainDetail = if (snapshot.nextHourRainMm >= NEXT_HOUR_RAIN_MM_THRESHOLD) {
            String.format(Locale.US, "%.1f mm/h", snapshot.nextHourRainMm)
        } else {
            "${snapshot.nextHourRainProb}% chance"
        }

        return WeatherNotificationPayload(
            id = NOTIFICATION_ID_RAIN_NEXT_HOUR,
            channelId = CHANNEL_WEATHER_ALERTS,
            title = "🌧️ Rain Expected Next Hour (${snapshot.areaLabel})",
            message = "Rain forecast in the next hour ($rainDetail). Carry an umbrella and avoid low-lying flood roads."
        )
    }

    fun evaluateHighTempAlert(snapshot: WeatherAlertSnapshot): WeatherNotificationPayload? {
        if (snapshot.currentTempC < HIGH_TEMP_THRESHOLD_C) return null

        val formattedTemp = String.format(Locale.US, "%.1f°C", snapshot.currentTempC)
        return WeatherNotificationPayload(
            id = NOTIFICATION_ID_HIGH_TEMP,
            channelId = CHANNEL_WEATHER_ALERTS,
            title = "🌡️ High Temperature Warning ($formattedTemp)",
            message = "${snapshot.areaLabel} is currently $formattedTemp. Stay hydrated, seek shade, and limit strenuous sun exposure."
        )
    }

    /**
     * Evaluates morning summary alert.
     * Returns null on normal dry days (no expected rain and temp/haze within normal Malaysian baselines).
     */
    fun evaluateMorningAlert(snapshot: WeatherAlertSnapshot): WeatherNotificationPayload? {
        val todayWillRain =
            snapshot.todayMaxRainProb >= MORNING_RAIN_PROB_THRESHOLD ||
                snapshot.todayTotalRainMm >= MORNING_RAIN_MM_THRESHOLD ||
                snapshot.todayHasRainCode
        val pm25 = snapshot.currentPm25
        val highHeat = snapshot.todayMaxTempC >= MORNING_HIGH_TEMP_BASELINE_C
        val highHaze = pm25 != null && pm25 >= MORNING_HAZE_PM25_BASELINE

        if (!todayWillRain && !highHeat && !highHaze) {
            return null
        }

        val flags = mutableListOf<String>()
        if (todayWillRain) {
            flags.add("Rain expected (${snapshot.todayMaxRainProb}% max prob)")
        }
        if (highHeat) {
            flags.add(String.format(Locale.US, "High heat up to %.1f°C", snapshot.todayMaxTempC))
        }
        if (pm25 != null && pm25 >= MORNING_HAZE_PM25_BASELINE) {
            flags.add(String.format(Locale.US, "Elevated haze PM2.5 %.0f µg/m³", pm25))
        }

        val hazeText = if (pm25 != null) {
            String.format(Locale.US, "PM2.5 %.0f µg/m³", pm25)
        } else {
            "PM2.5 N/A"
        }
        val summaryLine = String.format(
            Locale.US,
            "%s • High %.1f°C • %s. Alerts: %s.",
            snapshot.todayConditionSummary,
            snapshot.todayMaxTempC,
            hazeText,
            flags.joinToString("; ")
        )

        return WeatherNotificationPayload(
            id = NOTIFICATION_ID_MORNING_BRIEF,
            channelId = CHANNEL_MORNING_BRIEFING,
            title = "🌤️ Morning Climate Alert — ${snapshot.areaLabel}",
            message = summaryLine
        )
    }
}
