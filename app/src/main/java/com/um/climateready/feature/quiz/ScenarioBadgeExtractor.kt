package com.um.climateready.feature.quiz

data class ScenarioBadges(
    val location: String,
    val timeWindow: String,
    val hazardLabel: String
)

/**
 * Extracts scannable Location, Risk Window, and Hazard Level badges
 * from a scenario narrative without altering underlying data models.
 */
object ScenarioBadgeExtractor {

    private val knownLocations = listOf(
        "PJ Gate",
        "KL Gate",
        "Examination Building",
        "Exam Building",
        "KK12",
        "KK10",
        "KK8",
        "KK2",
        "KK1",
        "FSKTM",
        "Faculty of Engineering",
        "Faculty of Science",
        "Faculty of Arts",
        "Main Library",
        "Rimba Ilmu",
        "PKU UM",
        "Varsity Lake",
        "DTC",
        "Dewan Tunku Canselor",
        "UM Central",
        "Petaling Jaya"
    )

    private val timeRegex = Regex(
        """\b\d{1,2}(?::\d{2})?\s?(?:AM|PM|am|pm)(?:\s?[-–to]+\s?\d{1,2}(?::\d{2})?\s?(?:AM|PM|am|pm))?\b"""
    )

    fun extract(scenarioText: String, category: String): ScenarioBadges {
        val location = knownLocations.firstOrNull {
            scenarioText.contains(it, ignoreCase = true)
        } ?: "UM Campus"

        val matchedTime = timeRegex.find(scenarioText)?.value?.trim()
        val timeWindow = when {
            !matchedTime.isNullOrBlank() -> matchedTime
            scenarioText.contains("morning", ignoreCase = true) -> "Morning"
            scenarioText.contains("midday", ignoreCase = true) ||
                scenarioText.contains("noon", ignoreCase = true) -> "12:00 PM – 3:00 PM"
            scenarioText.contains("evening", ignoreCase = true) ||
                scenarioText.contains("rush hour", ignoreCase = true) -> "3:30 PM – 6:00 PM"
            scenarioText.contains("afternoon", ignoreCase = true) -> "Afternoon"
            scenarioText.contains("night", ignoreCase = true) -> "Night"
            else -> when (category.uppercase()) {
                "HEAVY_RAIN" -> "3:30 PM – 6:00 PM"
                "EXTREME_HEAT" -> "12:00 PM – 3:30 PM"
                else -> "Active Advisory"
            }
        }

        val hazardLabel = when (category.uppercase()) {
            "HEAVY_RAIN" -> "Heavy Rain / Waterlogging"
            "EXTREME_HEAT" -> "Extreme Heat Stress"
            "HAZE_AIR_QUALITY" -> "Haze / PM2.5 Air Quality"
            else -> "Campus Climate Hazard"
        }

        return ScenarioBadges(
            location = "📍 $location",
            timeWindow = "⏰ $timeWindow",
            hazardLabel = "⚠️ $hazardLabel"
        )
    }
}
