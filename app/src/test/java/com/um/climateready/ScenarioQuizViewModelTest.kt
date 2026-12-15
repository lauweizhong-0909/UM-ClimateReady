package com.um.climateready

import com.um.climateready.core.model.Option
import com.um.climateready.core.model.ScenarioQuestion
import com.um.climateready.data.repository.AiQuizCacheRepository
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

        // quantity < 5 -> invalid (minimum is 5)
        val belowMin = ScenarioQuizViewModel.validateCustomPractice(
            setOf("HEAVY_RAIN", "EXTREME_HEAT"),
            4
        )
        assertFalse(belowMin.isValid)

        // quantity > 20 -> invalid (maximum is 20)
        val aboveMax = ScenarioQuizViewModel.validateCustomPractice(
            setOf("HEAVY_RAIN", "EXTREME_HEAT"),
            21
        )
        assertFalse(aboveMax.isValid)

        // minimum boundary (5) -> valid
        val minValid = ScenarioQuizViewModel.validateCustomPractice(
            setOf("HEAVY_RAIN", "EXTREME_HEAT", "HAZE_AIR_QUALITY"),
            5
        )
        assertTrue(minValid.isValid)

        // maximum boundary (20) -> valid
        val maxValid = ScenarioQuizViewModel.validateCustomPractice(
            setOf("HEAVY_RAIN", "HAZE_AIR_QUALITY"),
            20
        )
        assertTrue(maxValid.isValid)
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

    @Test
    fun testAiQuizBankSplitStrictlyFollowsDominantFocusTheme() {
        val dummyOptions = listOf(
            Option("A", "Opt A"),
            Option("B", "Opt B"),
            Option("C", "Opt C"),
            Option("D", "Opt D")
        )
        val bank = listOf("HEAVY_RAIN", "EXTREME_HEAT", "HAZE_AIR_QUALITY").flatMap { cat ->
            (1..10).map { idx ->
                ScenarioQuestion(
                    id = "${cat}_$idx",
                    category = cat,
                    categoryOrder = idx,
                    isCampusSpecific = false,
                    scenario = "Scenario $cat #$idx",
                    options = dummyOptions,
                    correctOptionId = "A",
                    explanation = "Explanation $cat #$idx",
                    relatedLearningUnitId = "RAIN_01"
                )
            }
        }

        val (aiSeeds, bankItems) = ScenarioQuizViewModel.selectAiQuizBankSplit(bank, "HEAVY_RAIN")
        assertEquals(3, aiSeeds.size)
        assertEquals(5, bankItems.size)

        val allIds = (aiSeeds + bankItems).map { it.id }.toSet()
        assertEquals(8, allIds.size)
        assertTrue((aiSeeds + bankItems).all { it.category == "HEAVY_RAIN" })
    }

    @Test
    fun testSelectFreshBankQuestionsAvoidsRepeatsWithinFocusTheme() {
        val dummyOptions = listOf(
            Option("A", "Opt A"),
            Option("B", "Opt B"),
            Option("C", "Opt C"),
            Option("D", "Opt D")
        )
        val bank = listOf("HEAVY_RAIN", "EXTREME_HEAT", "HAZE_AIR_QUALITY").flatMap { cat ->
            (1..15).map { idx ->
                ScenarioQuestion(
                    id = "${cat}_$idx",
                    category = cat,
                    categoryOrder = idx,
                    isCampusSpecific = false,
                    scenario = "Scenario $cat #$idx",
                    options = dummyOptions,
                    correctOptionId = "A",
                    explanation = "Explanation $cat #$idx",
                    relatedLearningUnitId = "HEAT_01"
                )
            }
        }

        val usedIds = mutableSetOf<String>()
        val round1 = ScenarioQuizViewModel.selectFreshBankQuestions(bank, "EXTREME_HEAT", usedIds, count = 5)
        assertEquals(5, round1.size)
        assertTrue(round1.all { it.category == "EXTREME_HEAT" })
        usedIds.addAll(round1.map { it.id })

        val round2 = ScenarioQuizViewModel.selectFreshBankQuestions(bank, "EXTREME_HEAT", usedIds, count = 5)
        assertEquals(5, round2.size)
        assertTrue(round2.all { it.category == "EXTREME_HEAT" })
        assertTrue(round2.none { it.id in usedIds })
        usedIds.addAll(round2.map { it.id })

        val round3 = ScenarioQuizViewModel.selectFreshBankQuestions(bank, "EXTREME_HEAT", usedIds, count = 5)
        assertEquals(5, round3.size)
        assertTrue(round3.all { it.category == "EXTREME_HEAT" })
        assertTrue(round3.none { it.id in usedIds })
        usedIds.addAll(round3.map { it.id })
        assertEquals(15, usedIds.size)

        // Wrap-around still yields 5 unique items from EXTREME_HEAT
        val round4 = ScenarioQuizViewModel.selectFreshBankQuestions(bank, "EXTREME_HEAT", usedIds, count = 5)
        assertEquals(5, round4.size)
        assertEquals(5, round4.map { it.id }.toSet().size)
        assertTrue(round4.all { it.category == "EXTREME_HEAT" })
    }

    @Test
    fun testAiQuizCooldownCalculationsAndFormatting() {
        val t0 = 1_000_000_000L
        assertEquals(AiQuizCacheRepository.COOLDOWN_MILLIS, AiQuizCacheRepository.remainingCooldownMillis(t0, t0))
        assertTrue(AiQuizCacheRepository.isCooldownActive(t0, t0 + 1_000L))

        val halfHourLater = t0 + 30L * 60L * 1000L
        assertEquals(30L * 60L * 1000L, AiQuizCacheRepository.remainingCooldownMillis(t0, halfHourLater))
        assertTrue(AiQuizCacheRepository.isCooldownActive(t0, halfHourLater))

        val oneHourLater = t0 + AiQuizCacheRepository.COOLDOWN_MILLIS
        assertEquals(0L, AiQuizCacheRepository.remainingCooldownMillis(t0, oneHourLater))
        assertFalse(AiQuizCacheRepository.isCooldownActive(t0, oneHourLater))

        assertEquals(0L, AiQuizCacheRepository.remainingCooldownMillis(0L, t0))
        assertFalse(AiQuizCacheRepository.isCooldownActive(0L, t0))

        assertEquals("Ready", AiQuizCacheRepository.formatCooldownRemaining(0L))
        assertEquals("Ready", AiQuizCacheRepository.formatCooldownRemaining(-500L))
        assertEquals("1m 05s", AiQuizCacheRepository.formatCooldownRemaining(65_000L))
        assertEquals("60m 00s", AiQuizCacheRepository.formatCooldownRemaining(3_600_000L))
    }

    @Test
    fun testNormalConditionsSelectAllThemesBalancedQuiz() {
        val dummyOptions = listOf(
            Option("A", "Opt A"),
            Option("B", "Opt B"),
            Option("C", "Opt C"),
            Option("D", "Opt D")
        )
        val bank = listOf("HEAVY_RAIN", "EXTREME_HEAT", "HAZE_AIR_QUALITY").flatMap { cat ->
            (1..10).map { idx ->
                ScenarioQuestion(
                    id = "${cat}_$idx",
                    category = cat,
                    categoryOrder = idx,
                    isCampusSpecific = false,
                    scenario = "Scenario $cat #$idx",
                    options = dummyOptions,
                    correctOptionId = "A",
                    explanation = "Explanation $cat #$idx",
                    relatedLearningUnitId = "RAIN_01"
                )
            }
        }

        val (aiSeeds, bankItems) = ScenarioQuizViewModel.selectAiQuizBankSplit(bank, "ALL")
        assertEquals(3, aiSeeds.size)
        assertEquals(5, bankItems.size)
        assertEquals(setOf("HEAVY_RAIN", "EXTREME_HEAT", "HAZE_AIR_QUALITY"), aiSeeds.map { it.category }.toSet())

        val freshRound1 = ScenarioQuizViewModel.selectFreshBankQuestions(bank, "ALL", emptySet(), count = 5)
        assertEquals(5, freshRound1.size)
        val freshRound2 = ScenarioQuizViewModel.selectFreshBankQuestions(bank, "ALL", freshRound1.map { it.id }.toSet(), count = 5)
        assertEquals(5, freshRound2.size)
        assertTrue(freshRound2.none { it.id in freshRound1.map { q -> q.id }.toSet() })
    }
}
