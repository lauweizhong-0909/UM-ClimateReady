package com.um.climateready

import com.um.climateready.core.notification.WeatherAlertEvaluator
import com.um.climateready.core.notification.WeatherAlertScheduler
import com.um.climateready.core.notification.WeatherAlertSnapshot
import com.um.climateready.core.util.DeviceLocationProvider
import com.um.climateready.data.repository.EnvironmentRepository
import com.um.climateready.data.repository.WeatherApiClient
import com.um.climateready.data.repository.WeatherForecastParser
import com.um.climateready.feature.explorer.ClimateFactors
import com.um.climateready.feature.explorer.ExplorerViewModel
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class WeatherAlertEvaluatorTest {

    private fun baseSnapshot(
        currentTempC: Double = 30.0,
        currentPm25: Double? = 18.0,
        nextHourRainProb: Int = 10,
        nextHourRainMm: Double = 0.0,
        nextHourWeatherCode: Int = 2,
        todayMaxTempC: Double = 31.5,
        todayMaxRainProb: Int = 20,
        todayTotalRainMm: Double = 0.0,
        todayHasRainCode: Boolean = false
    ) = WeatherAlertSnapshot(
        areaLabel = "Bangsar, Kuala Lumpur",
        currentTempC = currentTempC,
        currentRainMm = 0.0,
        currentPm25 = currentPm25,
        currentCondition = "Partly Cloudy",
        nextHourRainProb = nextHourRainProb,
        nextHourRainMm = nextHourRainMm,
        nextHourWeatherCode = nextHourWeatherCode,
        todayMaxTempC = todayMaxTempC,
        todayMaxRainProb = todayMaxRainProb,
        todayTotalRainMm = todayTotalRainMm,
        todayHasRainCode = todayHasRainCode,
        todayConditionSummary = if (todayHasRainCode) "Rain Showers" else "Partly Cloudy"
    )

    @Test
    fun nextHourRainAlert_triggersOnProbOrMmOrWmoCode() {
        assertNull(WeatherAlertEvaluator.evaluateNextHourRainAlert(baseSnapshot()))

        val byProb = WeatherAlertEvaluator.evaluateNextHourRainAlert(
            baseSnapshot(nextHourRainProb = 65)
        )
        assertNotNull(byProb)
        assertTrue(byProb!!.title.contains("Bangsar, Kuala Lumpur"))
        assertTrue(byProb.message.contains("65%"))

        val byMm = WeatherAlertEvaluator.evaluateNextHourRainAlert(
            baseSnapshot(nextHourRainProb = 20, nextHourRainMm = 1.2)
        )
        assertNotNull(byMm)
        assertTrue(byMm!!.message.contains("1.2 mm/h"))

        val byCode = WeatherAlertEvaluator.evaluateNextHourRainAlert(
            baseSnapshot(nextHourRainProb = 20, nextHourRainMm = 0.0, nextHourWeatherCode = 95)
        )
        assertNotNull(byCode)
    }

    @Test
    fun highTempAlert_respectsThreshold34Celsius() {
        assertNull(WeatherAlertEvaluator.evaluateHighTempAlert(baseSnapshot(currentTempC = 33.9)))

        val atThreshold = WeatherAlertEvaluator.evaluateHighTempAlert(baseSnapshot(currentTempC = 34.0))
        assertNotNull(atThreshold)
        assertTrue(atThreshold!!.title.contains("34.0°C"))

        val extreme = WeatherAlertEvaluator.evaluateHighTempAlert(baseSnapshot(currentTempC = 36.4))
        assertNotNull(extreme)
        assertTrue(extreme!!.message.contains("Bangsar, Kuala Lumpur"))
    }

    @Test
    fun morningAlert_silentOnNormalDryDayAndTriggeredWhenOverBaselineOrRainy() {
        // Normal dry day: below heat & haze baselines and low rain risk -> null (do not notify)
        assertNull(WeatherAlertEvaluator.evaluateMorningAlert(baseSnapshot()))

        // Rainy day -> notify
        val rainyMorning = WeatherAlertEvaluator.evaluateMorningAlert(
            baseSnapshot(todayMaxRainProb = 75, todayHasRainCode = true)
        )
        assertNotNull(rainyMorning)
        assertTrue(rainyMorning!!.message.contains("Rain expected"))

        // High heat baseline exceeded -> notify
        val hotMorning = WeatherAlertEvaluator.evaluateMorningAlert(
            baseSnapshot(todayMaxTempC = 35.0)
        )
        assertNotNull(hotMorning)
        assertTrue(hotMorning!!.message.contains("35.0°C"))

        // Haze baseline exceeded -> notify
        val hazyMorning = WeatherAlertEvaluator.evaluateMorningAlert(
            baseSnapshot(currentPm25 = 52.0)
        )
        assertNotNull(hazyMorning)
        assertTrue(hazyMorning!!.message.contains("PM2.5 52"))
    }

    @Test
    fun deviceLocationProvider_formatsConciseAreaLabelWithFallback() {
        assertEquals(
            "Bangsar, Kuala Lumpur",
            DeviceLocationProvider.formatAreaLabel("Bangsar", "Kuala Lumpur", null, "WP Kuala Lumpur", 3.12, 101.65)
        )
        assertEquals(
            "Petaling Jaya, Selangor",
            DeviceLocationProvider.formatAreaLabel(null, "Petaling Jaya", "Petaling", "Selangor", 3.12, 101.65)
        )
        assertEquals(
            "Area (3.12°, 101.65°)",
            DeviceLocationProvider.formatAreaLabel(null, null, null, null, 3.1209, 101.6538)
        )
    }

    @Test
    fun scheduler_computesCorrectDelayBeforeAndAfterMorningHour() {
        val tz = TimeZone.getTimeZone("Asia/Kuala_Lumpur")
        val beforeMorning = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 11, 6, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val expectedOneHour = 60L * 60L * 1000L
        assertEquals(
            expectedOneHour,
            WeatherAlertScheduler.computeInitialDelayToTime(beforeMorning, 7, 30, tz)
        )

        val afterMorning = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 11, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val expectedTwentyTwoHours = 22L * 60L * 60L * 1000L
        assertEquals(
            expectedTwentyTwoHours,
            WeatherAlertScheduler.computeInitialDelayToTime(afterMorning, 7, 30, tz)
        )
    }

    @Test
    fun parseWeatherAlertSnapshot_extractsNextHourRainAndTodayTotals() {
        val json = JSONObject().apply {
            put("current", JSONObject().apply {
                put("time", "2026-12-11T14:00")
                put("temperature_2m", 34.5)
                put("precipitation", 0.0)
                put("weather_code", 2)
            })
            put("hourly", JSONObject().apply {
                put("time", JSONArray(listOf("2026-12-11T14:00", "2026-12-11T15:00", "2026-12-11T16:00", "2026-12-12T10:00")))
                put("temperature_2m", JSONArray(listOf(34.5, 33.0, 29.0, 39.0)))
                put("precipitation_probability", JSONArray(listOf(20, 80, 60, 10)))
                put("precipitation", JSONArray(listOf(0.0, 2.4, 1.1, 0.0)))
                put("weather_code", JSONArray(listOf(2, 63, 80, 0)))
            })
        }

        val snapshot = EnvironmentRepository.parseWeatherAlertSnapshot("Subang Jaya", json, pm25 = 41.0)
        assertNotNull(snapshot)
        assertEquals("Subang Jaya", snapshot!!.areaLabel)
        assertEquals(34.5, snapshot.currentTempC, 0.01)
        assertEquals(80, snapshot.nextHourRainProb)
        assertEquals(2.4, snapshot.nextHourRainMm, 0.01)
        assertEquals(63, snapshot.nextHourWeatherCode)
        // Today excludes tomorrow's 39.0°C
        assertEquals(34.5, snapshot.todayMaxTempC, 0.01)
        assertEquals(80, snapshot.todayMaxRainProb)
        assertEquals(3.5, snapshot.todayTotalRainMm, 0.01)
        assertTrue(snapshot.todayHasRainCode)
        assertFalse(EnvironmentRepository.buildWeatherUrl(3.1209, 101.6538).isBlank())
    }

    @Test
    fun splitWeatherComponentsAndExplorerViewModel_preserveExpectedBehavior() {
        val weatherUrl = WeatherApiClient.buildWeatherUrl(3.1209, 101.6538)
        val aqUrl = WeatherApiClient.buildAirQualityUrl(3.1209, 101.6538)
        assertTrue(weatherUrl.contains("latitude=3.1209"))
        assertTrue(aqUrl.contains("pm2_5"))

        assertEquals(
            WeatherForecastParser.CATEGORY_HAZE,
            WeatherForecastParser.classifyDominantHazard(32.0, 70, 0.0, 48.0)
        )
        assertEquals("Thunderstorm" to "⛈️", WeatherForecastParser.mapWmoWeatherCode(95))

        val explorerVm = ExplorerViewModel()
        val highEmissionSim = explorerVm.updateFactors(
            ClimateFactors(co2Ppm = 600, methanePpm = 3.0, deforestationPercent = 85, cleanEnergyPercent = 10)
        )
        assertTrue(highEmissionSim.globalTempRiseC > 2.5)
        val resetSim = explorerVm.resetToBaseline()
        assertTrue(resetSim.globalTempRiseC < highEmissionSim.globalTempRiseC)
    }
}
