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
        explanation = "Offline explanation",
        category = "HEAVY_RAIN",
        relatedLearningUnitId = "RAIN_01"
    )

    private val validJson = """
        {
            "status": "ok",
            "category": "HEAVY_RAIN",
            "scenario": "What should students do during heavy rain on campus?",
            "options": {
                "A": "AI Option A",
                "B": "AI Option B",
                "C": "AI Option C",
                "D": "AI Option D"
            },
            "correctOptionId": "C",
            "explanation": "AI explanation",
            "relatedLearningUnitId": "RAIN_02"
        }
    """.trimIndent()

    @Test
    fun testValidAiResponse_usesAiQuestion() {
        val provider = QuizQuestionProvider { validJson }

        val result = provider.getQuestion(
            "Climate scenario", fallback
        )

        assertEquals(
            "What should students do during heavy rain on campus?",
            result.question
        )
        assertEquals("C", result.correctAnswer)
        assertEquals("AI explanation", result.explanation)
        assertEquals("AI Option A", result.options["A"])
        assertEquals(4, result.options.size)
        assertEquals("HEAVY_RAIN", result.category)
        assertEquals("RAIN_02", result.relatedLearningUnitId)
    }

    @Test
    fun testInvalidJson_usesFallback() {
        val provider = QuizQuestionProvider {
            "Invalid JSON"
        }

        assertEquals(
            fallback,
            provider.getQuestion("Climate scenario", fallback)
        )
    }

    @Test
    fun testNullResponse_usesFallback() {
        val provider = QuizQuestionProvider { null }

        assertEquals(
            fallback,
            provider.getQuestion("Climate scenario", fallback)
        )
    }

    @Test
    fun testNetworkException_usesFallback() {
        val provider = QuizQuestionProvider {
            throw java.io.IOException("Network unavailable")
        }

        assertEquals(
            fallback,
            provider.getQuestion("Climate scenario", fallback)
        )
    }

    @Test
    fun testTimeout_usesFallback() {
        val provider = QuizQuestionProvider {
            throw java.net.SocketTimeoutException("Timeout")
        }

        assertEquals(
            fallback,
            provider.getQuestion("Climate scenario", fallback)
        )
    }

    @Test
    fun testIncompleteJson_usesFallback() {
        val provider = QuizQuestionProvider {
            """{"status":"ok"}"""
        }

        assertEquals(
            fallback,
            provider.getQuestion("Climate scenario", fallback)
        )
    }

    @Test
    fun testInvalidLearningUnit_usesFallback() {
        val provider = QuizQuestionProvider {
            validJson.replace("RAIN_02", "HEAT_01")
        }

        assertEquals(
            fallback,
            provider.getQuestion("Climate scenario", fallback)
        )
    }
}