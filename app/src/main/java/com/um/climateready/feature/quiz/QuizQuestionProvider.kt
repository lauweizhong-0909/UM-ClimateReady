package com.um.climateready.feature.quiz

import org.json.JSONObject

class QuizQuestionProvider(
    private val generateAiQuestion: (String) -> String? = { null }
) {

    fun getQuestion(
        scenario: String,
        fallback: QuizUiQuestion
    ): QuizUiQuestion {
        return try {
            val response = generateAiQuestion(scenario)
                ?: return fallback

            if (!AiJsonValidator.validate(response)) {
                return fallback
            }

            val json = JSONObject(response)
            val options = json.getJSONObject("options")

            QuizUiQuestion(
                question = json.getString("question"),
                options = listOf("A", "B", "C", "D")
                    .associateWith { options.getString(it) },
                correctAnswer = json.getString("correctAnswer"),
                explanation = json.getString("explanation")
            )

        } catch (e: Exception) {
            fallback
        }
    }
}