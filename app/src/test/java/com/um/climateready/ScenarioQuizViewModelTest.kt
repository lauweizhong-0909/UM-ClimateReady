package com.um.climateready

import com.um.climateready.feature.quiz.QuizUiQuestion
import com.um.climateready.feature.quiz.ScenarioQuizViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenarioQuizViewModelTest {

    private fun sampleQuestion(index: Int, correct: String = "B"): QuizUiQuestion {
        return QuizUiQuestion(
            question = "Sample climate scenario #$index?",
            options = mapOf(
                "A" to "Option A",
                "B" to "Option B",
                "C" to "Option C",
                "D" to "Option D"
            ),
            correctAnswer = correct,
            explanation = "Explanation for scenario #$index"
        )
    }

    @Test
    fun testThreeQuestionSessionAndDeterministicScoring() {
        val vm = ScenarioQuizViewModel()
        assertTrue(vm.addQuestion(sampleQuestion(1, "A")))
        assertTrue(vm.addQuestion(sampleQuestion(2, "B")))
        assertTrue(vm.addQuestion(sampleQuestion(3, "C")))
        assertFalse("Should not allow more than 3 questions", vm.addQuestion(sampleQuestion(4)))

        assertEquals(0, vm.currentQuestionIndex)
        assertTrue(vm.selectAnswer("A"))
        assertFalse("Cannot re-answer the same question", vm.selectAnswer("B"))
        assertEquals(1, vm.score)
        assertFalse(vm.isFinished())

        assertTrue(vm.nextQuestion())
        assertEquals(1, vm.currentQuestionIndex)
        assertNull(vm.selectedAnswer)
        assertFalse(vm.selectAnswer("D"))
        assertEquals(1, vm.score)

        assertTrue(vm.nextQuestion())
        assertEquals(2, vm.currentQuestionIndex)
        assertTrue(vm.selectAnswer("C"))
        assertEquals(2, vm.score)
        assertTrue(vm.isFinished())

        vm.markCompleted()
        assertTrue(vm.isCompleted)

        vm.resetQuiz()
        assertFalse(vm.isCompleted)
        assertEquals(0, vm.score)
        assertEquals(0, vm.currentQuestionIndex)
        assertNull(vm.getCurrentQuestion())
    }

    @Test
    fun testCustomPracticeValidationRules() {
        // 0 themes -> invalid
        val noThemes = ScenarioQuizViewModel.validateCustomPractice(emptySet(), 5)
        assertFalse(noThemes.isValid)

        // themes > quantity -> invalid
        val tooManyThemes = ScenarioQuizViewModel.validateCustomPractice(
            setOf("HEAVY_RAIN", "EXTREME_HEAT"),
            1
        )
        assertFalse(tooManyThemes.isValid)

        // themes == quantity -> valid
        val exactMatch = ScenarioQuizViewModel.validateCustomPractice(
            setOf("HEAVY_RAIN", "EXTREME_HEAT", "HAZE_AIR_QUALITY"),
            3
        )
        assertTrue(exactMatch.isValid)

        // themes < quantity -> valid
        val validLarge = ScenarioQuizViewModel.validateCustomPractice(
            setOf("HEAVY_RAIN", "HAZE_AIR_QUALITY"),
            8
        )
        assertTrue(validLarge.isValid)
    }

    @Test
    fun testEightQuestionSessionConfiguration() {
        val vm = ScenarioQuizViewModel()
        vm.configureSession(8)
        assertEquals(8, vm.totalQuestions)
        for (i in 1..8) {
            assertTrue(vm.addQuestion(sampleQuestion(i, "A")))
        }
        assertFalse(vm.addQuestion(sampleQuestion(9, "A")))
    }
}
