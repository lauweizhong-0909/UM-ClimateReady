package com.um.climateready.feature.explorer

data class GreenhouseStep(
    val stepNumber: Int,
    val title: String,
    val description: String,
    val physicsHighlight: String
)

data class ScenarioImpactItem(
    val icon: String,
    val label: String,
    val headline: String,
    val detail: String,
    val severityPercent: Int // 0..100
)

data class WarmingScenarioDetails(
    val scenarioKey: String,
    val title: String,
    val riskBadge: String,
    val riskLevel: Int, // 1 = Yellow/Moderate-High, 2 = Orange/Severe, 3 = Red/Critical
    val impacts: List<ScenarioImpactItem>,
    val umTakeaway: String,
    val citation: String = "Source: IPCC Sixth Assessment Report (AR6)"
)

/**
 * Greenhouse physics steps and warming scenario content for Module 4,
 * kept outside the Fragment so it can be verified by unit tests.
 */
object ExplorerScenarios {

    val availableScenarios = listOf("1.5", "2.0", "3.0")

    val greenhouseSteps: List<GreenhouseStep> = listOf(
        GreenhouseStep(
            stepNumber = 1,
            title = "Solar Radiation Enters Atmosphere",
            description = "Shortwave sunlight travels through space and passes mostly unobstructed through Earth's atmosphere.",
            physicsHighlight = "Incoming shortwave energy (~340 W/m² average)"
        ),
        GreenhouseStep(
            stepNumber = 2,
            title = "Land & Oceans Absorb Energy",
            description = "Earth's land surfaces, urban asphalt, and tropical oceans absorb solar radiation and warm up.",
            physicsHighlight = "Dark urban surfaces (like campus roads) absorb even more heat"
        ),
        GreenhouseStep(
            stepNumber = 3,
            title = "Warm Earth Emits Infrared Heat",
            description = "Warmed ground and oceans radiate energy back upward as longwave thermal infrared radiation.",
            physicsHighlight = "Outgoing longwave infrared radiation"
        ),
        GreenhouseStep(
            stepNumber = 4,
            title = "Greenhouse Gases Absorb & Re-emit",
            description = "Atmospheric greenhouse gases (CO₂, CH₄, H₂O vapor) absorb infrared radiation and re-emit it in all directions — including back toward Earth.",
            physicsHighlight = "Natural greenhouse effect keeps Earth habitable"
        ),
        GreenhouseStep(
            stepNumber = 5,
            title = "Rising Emissions Trap Excess Heat",
            description = "Human fossil-fuel burning increases CO₂ and CH₄ concentrations, thickening the thermal blanket and trapping extra heat in the lower atmosphere.",
            physicsHighlight = "Enhanced greenhouse effect amplifies heat retention"
        ),
        GreenhouseStep(
            stepNumber = 6,
            title = "Energy Imbalance Drives Warming",
            description = "Because more energy enters than escapes to space, Earth's average temperature rises — intensifying tropical heatwaves, convective downpours, and sea-level rise.",
            physicsHighlight = "Net positive radiative forcing → Global warming"
        )
    )

    fun detailsFor(scenario: String): WarmingScenarioDetails = when (scenario) {
        "2.0" -> WarmingScenarioDetails(
            scenarioKey = "2.0",
            title = "+2.0°C Above Pre-Industrial",
            riskBadge = "High Risk",
            riskLevel = 2,
            impacts = listOf(
                ScenarioImpactItem(
                    icon = "🌡️",
                    label = "Extreme Heat",
                    headline = "~5.6× more frequent heatwaves",
                    detail = "Urban heat island effect intensifies sharply across tropical cities like Kuala Lumpur.",
                    severityPercent = 76
                ),
                ScenarioImpactItem(
                    icon = "🌊",
                    label = "Sea-Level Rise",
                    headline = "Higher coastal surge & drainage overload",
                    detail = "Higher sea levels threaten coastal lowlands and overwhelm urban stormwater drainage more often.",
                    severityPercent = 70
                ),
                ScenarioImpactItem(
                    icon = "🌧️",
                    label = "Heavy Downpours",
                    headline = "~1.7× more frequent heavy rainfall",
                    detail = "Stronger afternoon convective storms significantly raise urban flash-flood risk.",
                    severityPercent = 74
                ),
                ScenarioImpactItem(
                    icon = "🪸",
                    label = "Ecosystem Impact",
                    headline = ">99% coral reef loss",
                    detail = "Over 99% of tropical coral reefs are lost irreversibly with severe biodiversity impacts.",
                    severityPercent = 92
                )
            ),
            umTakeaway = "Campus Impact: Longer heat-stress afternoons between residential colleges and frequent flash-flood disruptions at low-lying gates."
        )
        "3.0" -> WarmingScenarioDetails(
            scenarioKey = "3.0",
            title = "+3.0°C Above Pre-Industrial",
            riskBadge = "Critical Risk",
            riskLevel = 3,
            impacts = listOf(
                ScenarioImpactItem(
                    icon = "🌡️",
                    label = "Extreme Heat",
                    headline = "Approaches human physiological limits",
                    detail = "Heat stress at times exceeds safe thresholds for outdoor human activity in the tropics.",
                    severityPercent = 98
                ),
                ScenarioImpactItem(
                    icon = "🌊",
                    label = "Sea-Level Rise",
                    headline = "Severe coastal flooding & erosion",
                    detail = "Much faster sea-level rise causes regular flooding of low-lying coastal communities.",
                    severityPercent = 94
                ),
                ScenarioImpactItem(
                    icon = "🌧️",
                    label = "Heavy Downpours",
                    headline = "Severe compound deluges & droughts",
                    detail = "Intense monsoon deluges alternate with prolonged severe dry spells and smoke haze.",
                    severityPercent = 95
                ),
                ScenarioImpactItem(
                    icon = "🪸",
                    label = "Ecosystem Impact",
                    headline = "Catastrophic habitat & food-system harm",
                    detail = "Widespread species habitat loss and major damage to regional agriculture and infrastructure.",
                    severityPercent = 100
                )
            ),
            umTakeaway = "Campus Impact: Outdoor sports and walking commutes become routinely unsafe during peak afternoons; major infrastructure strain."
        )
        else -> WarmingScenarioDetails(
            scenarioKey = "1.5",
            title = "+1.5°C Above Pre-Industrial",
            riskBadge = "Elevated Risk",
            riskLevel = 1,
            impacts = listOf(
                ScenarioImpactItem(
                    icon = "🌡️",
                    label = "Extreme Heat",
                    headline = "~2.8× more frequent heat extremes",
                    detail = "Outdoor heat stress rises noticeably across Southeast Asia during dry monsoon periods.",
                    severityPercent = 48
                ),
                ScenarioImpactItem(
                    icon = "🌊",
                    label = "Sea-Level Rise",
                    headline = "Rising coastal flood frequency",
                    detail = "Continued sea-level rise increases how often low-lying coastal areas flood during high tides.",
                    severityPercent = 45
                ),
                ScenarioImpactItem(
                    icon = "🌧️",
                    label = "Heavy Downpours",
                    headline = "~1.5× more frequent heavy rainfall",
                    detail = "Heavier tropical cloudbursts elevate localized flash-flooding in urban catchments.",
                    severityPercent = 52
                ),
                ScenarioImpactItem(
                    icon = "🪸",
                    label = "Ecosystem Impact",
                    headline = "70–90% coral reef decline",
                    detail = "Substantial marine and terrestrial adaptation is still required across Southeast Asia.",
                    severityPercent = 72
                )
            ),
            umTakeaway = "Campus Impact: Manageable with proactive UM Eco-Campus shaded walkways, drainage upgrades, and student heat/rain preparedness."
        )
    }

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
