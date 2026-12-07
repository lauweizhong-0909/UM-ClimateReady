package com.um.climateready

import com.um.climateready.feature.quiz.QuizQuestionProvider
import com.um.climateready.feature.quiz.QuizUiQuestion
import org.junit.Assert.assertEquals
import org.junit.Test

class QuizQuestionProviderTest {

    private val fallback = QuizUiQuestion(
        question = "Offline climate question",
        options = mapOf(
            "A" to "Option A",
            "B" to "Option B",
            "C" to "Option C",
            "D" to "Option D"
        ),
        correctAnswer = "B",
        explanation = "Offline explanation"
    )

    private val validJson = """
        {
            "question": "AI climate question",
            "options": {
                "A": "AI Option A",
                "B": "AI Option B",
                "C": "AI Option C",
                "D": "AI Option D"
            },
            "correctAnswer": "C",
            "explanation": "AI explanation"
        }
    """.trimIndent()

    @Test
    fun testValidAiResponse_usesAiQuestion() {
        val provider = QuizQuestionProvider { validJson }

        val result = provider.getQuestion(
            "Climate scenario", fallback
        )

        assertEquals("AI climate question", result.question)
        assertEquals("C", result.correctAnswer)
        assertEquals("AI explanation", result.explanation)
        assertEquals("AI Option A", result.options["A"])
        assertEquals(4, result.options.size)
    }

    @Test
    fun testInvalidJson_usesFallback() {
        val provider = QuizQuestionProvider {
            "Invalid JSON"
        }

        val result = provider.getQuestion(
            "Climate scenario", fallback
        )

        assertEquals(fallback, result)
    }

    @Test
    fun testNullResponse_usesFallback() {
        val provider = QuizQuestionProvider { null }

        val result = provider.getQuestion(
            "Climate scenario", fallback
        )

        assertEquals(fallback, result)
    }

    @Test
    fun testException_usesFallback() {
        val provider = QuizQuestionProvider {
            throw java.io.IOException("Network unavailable")
        }

        val result = provider.getQuestion(
            "Climate scenario", fallback
        )

        assertEquals(fallback, result)
    }

    @Test
    fun testIncompleteJson_usesFallback() {
        val provider = QuizQuestionProvider {
            """{"question":"Incomplete question"}"""
        }

        val result = provider.getQuestion(
            "Climate scenario", fallback
        )

        assertEquals(fallback, result)
    }
}