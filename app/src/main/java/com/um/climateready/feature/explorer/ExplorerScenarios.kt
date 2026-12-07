package com.um.climateready.feature.explorer

/**
 * Warming scenario content for Module 4, kept outside the Fragment
 * so it can be verified by unit tests (same pattern as ResourceFilter).
 */
object ExplorerScenarios {

    val availableScenarios = listOf("1.5", "2.0", "3.0")

    fun summaryFor(scenario: String): String = when (scenario) {
        "2.0" -> """
            At +2.0°C above pre-industrial levels:
            • Extreme Heat: Extreme heatwaves become ~5.6x more frequent; the urban heat island effect intensifies across tropical cities
            • Sea-Level Rise: Higher sea levels threaten coastal lowlands and overwhelm urban drainage more often
            • Heavy Downpours: Heavy rainfall events become ~1.7x more frequent and more intense, raising urban flash-flood risk
            • Ecosystem Impact: Over 99% of coral reefs are lost irreversibly
            (IPCC AR6)
        """.trimIndent()
        "3.0" -> """
            At +3.0°C above pre-industrial levels:
            • Extreme Heat: Heat stress at times exceeds the physiological limit for safe outdoor human activity
            • Sea-Level Rise: Much faster sea-level rise causes severe coastal flooding and erosion; some low-lying areas flood regularly
            • Heavy Downpours: Severe compound events — intense monsoon deluges alternating with prolonged severe droughts
            • Ecosystem Impact: Many species lose large parts of their habitat; catastrophic harm to regional agriculture and urban infrastructure
            (IPCC AR6)
        """.trimIndent()
        else -> """
            At +1.5°C above pre-industrial levels:
            • Extreme Heat: Tropical extreme heat events become ~2.8x more frequent; outdoor heat stress rises across Southeast Asia
            • Sea-Level Rise: Sea level keeps rising, increasing how often low-lying coastal areas flood
            • Heavy Downpours: Extreme heavy precipitation events become ~1.5x more frequent, raising flash-flood risk
            • Ecosystem Impact: Coral reefs decline by 70–90%
            Substantial adaptation is needed for Southeast Asian urban centres. (IPCC AR6)
        """.trimIndent()
    }
}