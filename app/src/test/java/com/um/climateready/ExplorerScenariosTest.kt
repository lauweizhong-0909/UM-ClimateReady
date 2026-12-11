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

    @Test
    fun `greenhouse walkthrough has exactly six ordered steps`() {
        val steps = ExplorerScenarios.greenhouseSteps
        assertEquals(6, steps.size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), steps.map { it.stepNumber })
        steps.forEach { step ->
            assertTrue(step.title.isNotBlank())
            assertTrue(step.description.isNotBlank())
            assertTrue(step.physicsHighlight.isNotBlank())
        }
    }

    @Test
    fun `structured warming details escalate severity from 1_5 to 2_0 to 3_0`() {
        val d15 = ExplorerScenarios.detailsFor("1.5")
        val d20 = ExplorerScenarios.detailsFor("2.0")
        val d30 = ExplorerScenarios.detailsFor("3.0")

        assertEquals(4, d15.impacts.size)
        assertEquals(4, d20.impacts.size)
        assertEquals(4, d30.impacts.size)
        assertTrue(d15.riskLevel < d20.riskLevel && d20.riskLevel < d30.riskLevel)
        assertTrue(d15.impacts.first().severityPercent < d20.impacts.first().severityPercent)
        assertTrue(d20.impacts.first().severityPercent < d30.impacts.first().severityPercent)
    }
}