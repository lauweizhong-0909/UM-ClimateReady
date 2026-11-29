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
}
