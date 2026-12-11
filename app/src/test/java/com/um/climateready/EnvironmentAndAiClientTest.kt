package com.um.climateready

import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.feature.quiz.AiQuestionClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
