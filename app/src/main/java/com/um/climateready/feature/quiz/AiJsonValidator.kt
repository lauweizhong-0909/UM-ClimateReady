package com.um.climateready.feature.quiz

import org.json.JSONObject
import org.json.JSONTokener

object AiJsonValidator {

    private val choices = setOf("A", "B", "C", "D")

    private val validUnits = mapOf(
        "HEAVY_RAIN" to (1..4).map { "RAIN_0$it" },
        "EXTREME_HEAT" to (1..4).map { "HEAT_0$it" },
        "HAZE_AIR_QUALITY" to (1..4).map { "HAZE_0$it" }
    )

    fun validate(json: String): Boolean {
        return try {
            val tokener = JSONTokener(json)
            val question = tokener.nextValue() as? JSONObject
                ?: return false

            if (tokener.nextClean() != '\u0000') return false

            if (question.opt("status") != "ok") return false

            val category = question.opt("category") as? String
                ?: return false

            val units = validUnits[category] ?: return false

            val scenario = question.opt("scenario") as? String
                ?: return false

            if (scenario.trim().length < 20) return false

            val explanation = question.opt("explanation") as? String
                ?: return false

            if (explanation.isBlank()) return false

            val unitId = question.opt("relatedLearningUnitId") as? String
                ?: return false

            if (unitId !in units) return false

            val correctAnswer = question.opt("correctOptionId") as? String
                ?: return false

            val options = question.optJSONObject("options")
                ?: return false

            if (options.length() != 4) return false

            val optionTexts = mutableSetOf<String>()

            for (key in choices) {
                val value = options.opt(key) as? String
                    ?: return false

                if (value.isBlank()) return false

                if (!optionTexts.add(value.trim().lowercase())) {
                    return false
                }
            }

            correctAnswer in choices

        } catch (e: Exception) {
            false
        }
    }
}