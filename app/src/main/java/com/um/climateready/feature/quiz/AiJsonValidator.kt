package com.um.climateready.feature.quiz

import org.json.JSONObject
import org.json.JSONTokener

object AiJsonValidator {

    private val choices = setOf("A", "B", "C", "D")

    fun validate(json: String): Boolean {
        return try {
            val tokener = JSONTokener(json)
            val question = tokener.nextValue() as? JSONObject
                ?: return false

            if (tokener.nextClean() != '\u0000') {
                return false
            }

            val questionText = question.opt("question") as? String
                ?: return false

            val explanation = question.opt("explanation") as? String
                ?: return false

            val correctAnswer = question.opt("correctAnswer") as? String
                ?: return false

            val options = question.optJSONObject("options")
                ?: return false

            if (questionText.isBlank() || explanation.isBlank()) {
                return false
            }

            if (options.length() != 4) {
                return false
            }

            if (!choices.all { key ->
                    val value = options.opt(key)
                    value is String && value.isNotBlank()
                }) {
                return false
            }

            correctAnswer in choices

        } catch (e: Exception) {
            false
        }
    }
}