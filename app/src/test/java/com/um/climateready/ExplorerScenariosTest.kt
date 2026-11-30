package com.um.climateready

import com.um.climateready.feature.explorer.ExplorerScenarios
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplorerScenariosTest {

    private val impactLabels = listOf(
        "Extreme Heat", "Sea-Level Rise", "Heavy Downpours", "Ecosystem Impact"
    )

    @Test
    fun `all three scenarios exist`() {
        assertEquals(listOf("1.5", "2.0", "3.0"), ExplorerScenarios.availableScenarios)
    }

    @Test
    fun `every scenario covers all four impacts`() {
        for (scenario in ExplorerScenarios.availableScenarios) {
            val summary = ExplorerScenarios.summaryFor(scenario)
            for (label in impactLabels) {
                assertTrue("Scenario $scenario is missing '$label'", summary.contains(label))
            }
        }
    }

    @Test
    fun `every scenario cites IPCC AR6`() {
        for (scenario in ExplorerScenarios.availableScenarios) {
            assertTrue(ExplorerScenarios.summaryFor(scenario).contains("IPCC AR6"))
        }
    }

    @Test
    fun `unknown scenario falls back to 1_5 summary`() {
        assertEquals(
            ExplorerScenarios.summaryFor("1.5"),
            ExplorerScenarios.summaryFor("5.0")
        )
    }
}