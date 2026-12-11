package com.um.climateready

import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.data.repository.EnvironmentRepository
import com.um.climateready.feature.quiz.AiQuestionClient
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EnvironmentAndAiClientTest {

    @Test
    fun dataSourceStatus_containsExpectedBadges() {
        val values = DataSourceStatus.values().map { it.name }
        assertEquals(listOf("LIVE", "CACHED", "UNAVAILABLE"), values)
    }

    @Test
    fun environmentalStatus_preservesStationAttributionAndDefaults() {
        val status = EnvironmentalStatus(
            category = "GENERAL",
            readingValue = "31°C | High Humidity (78%) | Moderate Rain Risk",
            unit = "°C",
            statusBadge = DataSourceStatus.LIVE,
            locationLabel = "Petaling Jaya Station",
            timestamp = 1_700_000_000_000L
        )

        assertEquals("Petaling Jaya Station", status.locationLabel)
        assertEquals(DataSourceStatus.LIVE, status.statusBadge)
        assertNull(status.alertMessage)
    }

    @Test
    fun environmentalStatus_supportsCachedAndUnavailableFallbackMessages() {
        val cached = EnvironmentalStatus(
            category = "GENERAL",
            readingValue = "31°C",
            unit = "",
            statusBadge = DataSourceStatus.CACHED,
            locationLabel = "Petaling Jaya Station",
            timestamp = 1_700_000_000_000L,
            alertMessage = "Showing cached reading (offline)."
        )
        val unavailable = EnvironmentalStatus(
            category = "GENERAL",
            readingValue = "Environmental monitoring currently unavailable",
            unit = "",
            statusBadge = DataSourceStatus.UNAVAILABLE,
            locationLabel = "Petaling Jaya Station",
            timestamp = 1_700_000_000_000L,
            alertMessage = "Offline mode - unable to fetch live data."
        )

        assertEquals(DataSourceStatus.CACHED, cached.statusBadge)
        assertEquals("Showing cached reading (offline).", cached.alertMessage)
        assertEquals(DataSourceStatus.UNAVAILABLE, unavailable.statusBadge)
        assertEquals("Offline mode - unable to fetch live data.", unavailable.alertMessage)
    }

    @Test
    fun aiQuestionClient_returnsNullImmediatelyWhenApiKeyIsBlank() {
        val emptyClient = AiQuestionClient("")
        val whitespaceClient = AiQuestionClient("   \t\n  ")

        assertNull(emptyClient.generateQuestion("Heavy rain at PJ Gate during evening rush hour."))
        assertNull(whitespaceClient.generateQuestion("Extreme heat between KK12 and FSKTM."))
    }

    @Test
    fun classifyDominantHazard_selectsCorrectCampusHazardFromLiveReadings() {
        // Elevated PM2.5 -> HAZE_AIR_QUALITY takes top priority
        assertEquals(
            EnvironmentRepository.CATEGORY_HAZE,
            EnvironmentRepository.classifyDominantHazard(34.0, 80, 5.0, 42.0)
        )
        // Active rain -> HEAVY_RAIN
        assertEquals(
            EnvironmentRepository.CATEGORY_HEAVY_RAIN,
            EnvironmentRepository.classifyDominantHazard(29.0, 88, 4.5, 12.0)
        )
        // High temperature -> EXTREME_HEAT
        assertEquals(
            EnvironmentRepository.CATEGORY_EXTREME_HEAT,
            EnvironmentRepository.classifyDominantHazard(35.2, 60, 0.0, 15.0)
        )
        // Normal Malaysian weather (below rain/heat/haze thresholds) -> ALL themes with "-" focus display
        assertEquals(
            EnvironmentRepository.CATEGORY_ALL,
            EnvironmentRepository.classifyDominantHazard(31.0, 82, 0.2, 14.0)
        )
        assertEquals("-", EnvironmentRepository.hazardDisplayName(EnvironmentRepository.CATEGORY_ALL))
    }

    @Test
    fun formatSummary_includesTemperatureHumidityRainAndPm25() {
        val summary = EnvironmentRepository.formatSummary(32.5, 76, 1.2, 19.4)
        assertTrue(summary.contains("32.5°C"))
        assertTrue(summary.contains("Humidity 76%"))
        assertTrue(summary.contains("Rain 1.2 mm"))
        assertTrue(summary.contains("PM2.5 19 µg/m³"))
    }

    @Test
    fun mapWmoWeatherCode_mapsExpectedConditionsAndIcons() {
        assertEquals("Clear Sky" to "☀️", EnvironmentRepository.mapWmoWeatherCode(0))
        assertEquals("Partly Cloudy" to "⛅", EnvironmentRepository.mapWmoWeatherCode(2))
        assertEquals("Rain Showers" to "🌧️", EnvironmentRepository.mapWmoWeatherCode(61))
        assertEquals("Thunderstorm" to "⛈️", EnvironmentRepository.mapWmoWeatherCode(95))
    }

    @Test
    fun parseHourlyForecast_extractsUpcomingSixSlotsAndBuildsSummary() {
        val times = JSONArray()
        val temps = JSONArray()
        val rainProbs = JSONArray()
        val codes = JSONArray()
        for (h in 10..23) {
            times.put(String.format("2026-12-11T%02d:00", h))
            temps.put(28.0 + (h % 5))
            rainProbs.put(if (h >= 16) 80 else 25)
            codes.put(if (h >= 16) 95 else 2)
        }

        val json = JSONObject().put(
            "hourly",
            JSONObject()
                .put("time", times)
                .put("temperature_2m", temps)
                .put("precipitation_probability", rainProbs)
                .put("weather_code", codes)
        )

        val forecast = EnvironmentRepository.parseHourlyForecast(json, "2026-12-11T12:15")
        assertEquals(6, forecast.size)
        assertEquals("12:00", forecast.first().timeLabel)
        assertEquals("22:00", forecast.last().timeLabel)
        assertEquals("Thunderstorm", forecast[2].weatherCondition)
        assertEquals(80, forecast[2].rainProbability)

        val summary = EnvironmentRepository.buildForecastSummary(forecast)
        assertTrue(summary.contains("12h Prediction:"))
        assertTrue(summary.contains("Peak rain 80%"))
        assertTrue(summary.contains("Thunderstorm"))
    }
}
