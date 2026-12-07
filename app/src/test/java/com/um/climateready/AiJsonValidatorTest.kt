package com.um.climateready

import com.um.climateready.feature.quiz.AiJsonValidator
import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiJsonValidatorTest {

    private val validJson = """
        {
            "status": "ok",
            "category": "HEAVY_RAIN",
            "scenario": "What should you do during flash flood warnings around UM?",
            "options": {
                "A": "Option A",
                "B": "Option B",
                "C": "Option C",
                "D": "Option D"
            },
            "correctOptionId": "B",
            "explanation": "Move to higher ground.",
            "relatedLearningUnitId": "RAIN_01"
        }
    """.trimIndent()

    @Test
    fun testValidJson() {
        assertTrue(AiJsonValidator.validate(validJson))
    }

    @Test
    fun testMalformedJson() {
        assertFalse(AiJsonValidator.validate("{invalid"))
    }

    @Test
    fun testEmptyJson() {
        assertFalse(AiJsonValidator.validate(""))
        assertFalse(AiJsonValidator.validate("   "))
    }

    @Test
    fun testInvalidStatus() {
        rejectField("status", "error")
    }

    @Test
    fun testInvalidCategory() {
        rejectField("category", "UNKNOWN")
    }

    @Test
    fun testShortScenario() {
        rejectField("scenario", "Too short")
    }

    @Test
    fun testInvalidCorrectAnswer() {
        rejectField("correctOptionId", "E")
        rejectField("correctOptionId", "b")
        rejectField("correctOptionId", "")
    }

    @Test
    fun testInvalidLearningUnit() {
        rejectField("relatedLearningUnitId", "RAIN_99")
    }

    @Test
    fun testMismatchedLearningUnit() {
        rejectField("relatedLearningUnitId", "HEAT_01")
    }

    @Test
    fun testBlankExplanation() {
        rejectField("explanation", "   ")
    }

    @Test
    fun testMissingFields() {
        val fields = listOf(
            "status", "category", "scenario",
            "options", "correctOptionId",
            "explanation", "relatedLearningUnitId"
        )

        for (field in fields) {
            val json = JSONObject(validJson)
            json.remove(field)
            assertFalse(AiJsonValidator.validate(json.toString()))
        }
    }

    @Test
    fun testThreeOptions() {
        val json = JSONObject(validJson)
        json.getJSONObject("options").remove("D")
        assertFalse(AiJsonValidator.validate(json.toString()))
    }

    @Test
    fun testExtraOption() {
        val json = JSONObject(validJson)
        json.getJSONObject("options").put("E", "Option E")
        assertFalse(AiJsonValidator.validate(json.toString()))
    }

    @Test
    fun testDuplicateOptions() {
        val json = JSONObject(validJson)
        json.getJSONObject("options").put("C", "Option A")
        assertFalse(AiJsonValidator.validate(json.toString()))
    }

    @Test
    fun testBlankOption() {
        val json = JSONObject(validJson)
        json.getJSONObject("options").put("A", " ")
        assertFalse(AiJsonValidator.validate(json.toString()))
    }

    @Test
    fun testNonStringOption() {
        val json = JSONObject(validJson)
        json.getJSONObject("options").put("A", true)
        assertFalse(AiJsonValidator.validate(json.toString()))
    }

    @Test
    fun testNonStringScenario() {
        rejectField("scenario", 123)
    }

    @Test
    fun testNullExplanation() {
        rejectField("explanation", JSONObject.NULL)
    }

    @Test
    fun testTrailingContent() {
        assertFalse(
            AiJsonValidator.validate(validJson + " extra text")
        )
    }

    @Test
    fun testAllValidAnswerChoices() {
        for (choice in listOf("A", "B", "C", "D")) {
            val json = JSONObject(validJson)
            json.put("correctOptionId", choice)
            assertTrue(AiJsonValidator.validate(json.toString()))
        }
    }

    @Test
    fun testAllValidLearningUnits() {
        val categories = mapOf(
            "HEAVY_RAIN" to "RAIN",
            "EXTREME_HEAT" to "HEAT",
            "HAZE_AIR_QUALITY" to "HAZE"
        )

        for ((category, prefix) in categories) {
            for (number in 1..4) {
                val json = JSONObject(validJson)
                json.put("category", category)
                json.put("relatedLearningUnitId", "${prefix}_0$number")
                assertTrue(AiJsonValidator.validate(json.toString()))
            }
        }
    }

    private fun rejectField(field: String, value: Any) {
        val json = JSONObject(validJson)
        json.put(field, value)
        assertFalse(AiJsonValidator.validate(json.toString()))
    }
}