package com.um.climateready.feature.quiz

import androidx.lifecycle.ViewModel
import com.um.climateready.core.model.QuestionType
import com.um.climateready.core.model.ScenarioQuestion
import com.um.climateready.data.repository.QuizQuestionReview

data class QuizUiQuestion(
    val question: String,
    val options: Map<String, String>,
    val correctAnswer: String,
    val explanation: String,
    val category: String = "",
    val relatedLearningUnitId: String = "",
    val questionType: QuestionType = QuestionType.SITUATION,
    val imageAsset: String = "",
    val isAiGenerated: Boolean = false
)

data class CustomPracticeValidation(
    val isValid: Boolean,
    val errorMessage: String? = null
)

class ScenarioQuizViewModel : ViewModel() {

    private val questions = mutableListOf<QuizUiQuestion>()
    private val seenSeedIds = mutableSetOf<String>()
    private val roundReviews = mutableListOf<QuizQuestionReview>()

    var currentQuestionIndex = 0
        private set

    var selectedAnswer: String? = null
        private set

    var score = 0
        private set

    var isCompleted = false
        private set

    var roundsCompleted = 0
        private set

    var totalQuestions = 3
        private set

    fun configureSession(targetCount: Int) {
        totalQuestions = targetCount.coerceIn(1, MAX_PRACTICE_QUESTIONS)
        resetQuiz()
    }

    fun getSeenSeedIds(): Set<String> = seenSeedIds.toSet()

    fun markSeedIdsUsed(ids: Collection<String>) {
        seenSeedIds.addAll(ids)
    }

    fun clearSeenSeedIds() {
        seenSeedIds.clear()
    }

    fun addQuestion(question: QuizUiQuestion): Boolean {
        if (questions.size >= totalQuestions) return false
        questions.add(question)
        return true
    }

    fun getCurrentQuestion(): QuizUiQuestion? {
        return questions.getOrNull(currentQuestionIndex)
    }

    fun selectAnswer(answer: String): Boolean {
        val question = getCurrentQuestion() ?: return false

        if (selectedAnswer != null) return false
        if (answer !in listOf("A", "B", "C", "D")) return false

        selectedAnswer = answer

        val isCorrect = answer == question.correctAnswer

        if (isCorrect) {
            score++
        }

        roundReviews.add(
            QuizQuestionReview(
                question = question.question,
                selectedAnswer = answer,
                selectedOptionText = question.options[answer].orEmpty(),
                correctAnswer = question.correctAnswer,
                correctOptionText = question.options[question.correctAnswer].orEmpty(),
                isCorrect = isCorrect,
                explanation = question.explanation,
                category = question.category
            )
        )

        return isCorrect
    }

    fun getRoundReviews(): List<QuizQuestionReview> = roundReviews.toList()

    fun getExplanation(): String? {
        if (selectedAnswer == null) return null
        return getCurrentQuestion()?.explanation
    }

    fun nextQuestion(): Boolean {
        if (selectedAnswer == null) return false
        if (currentQuestionIndex + 1 >= questions.size) return false

        currentQuestionIndex++
        selectedAnswer = null
        return true
    }

    fun isFinished(): Boolean {
        return selectedAnswer != null &&
            currentQuestionIndex == questions.size - 1 &&
            questions.isNotEmpty()
    }

    fun markCompleted() {
        if (!isCompleted) {
            roundsCompleted++
        }
        isCompleted = true
    }

    fun resetQuiz() {
        questions.clear()
        roundReviews.clear()
        currentQuestionIndex = 0
        selectedAnswer = null
        score = 0
        isCompleted = false
    }

    companion object {
        const val AI_QUIZ_TOTAL = 8
        const val AI_GENERATED_COUNT = 3
        const val AI_BANK_COUNT = 5
        const val MIN_PRACTICE_QUESTIONS = 5
        const val MAX_PRACTICE_QUESTIONS = 20

        /**
         * Enforces Custom Extra Practice validation rules:
         * 1. At least 1 theme must be selected.
         * 2. Quantity must be within [MIN_PRACTICE_QUESTIONS]..[maxAvailable] (5..20).
         * 3. Selected themes count must be <= selected question quantity.
         */
        fun validateCustomPractice(
            selectedThemes: Set<String>,
            quantity: Int,
            maxAvailable: Int = MAX_PRACTICE_QUESTIONS
        ): CustomPracticeValidation {
            if (selectedThemes.isEmpty()) {
                return CustomPracticeValidation(
                    isValid = false,
                    errorMessage = "Please select at least 1 focus theme."
                )
            }
            if (quantity < MIN_PRACTICE_QUESTIONS) {
                return CustomPracticeValidation(
                    isValid = false,
                    errorMessage = "Minimum question quantity is $MIN_PRACTICE_QUESTIONS."
                )
            }
            if (quantity > maxAvailable) {
                return CustomPracticeValidation(
                    isValid = false,
                    errorMessage = "Maximum question quantity is $maxAvailable."
                )
            }
            if (selectedThemes.size > quantity) {
                return CustomPracticeValidation(
                    isValid = false,
                    errorMessage = "Selected themes (${selectedThemes.size}) cannot exceed question quantity ($quantity)."
                )
            }
            return CustomPracticeValidation(isValid = true, errorMessage = null)
        }

        /**
         * Selects 100% offline question bank items for Custom Extra Practice,
         * guaranteeing at least 1 question from each selected theme when possible.
         */
        fun selectCustomPracticeQuestions(
            bank: List<ScenarioQuestion>,
            selectedThemes: Set<String>,
            quantity: Int
        ): List<ScenarioQuestion> {
            val filtered = bank.filter { it.category in selectedThemes }
            if (filtered.isEmpty() || quantity <= 0) return emptyList()

            val chosen = mutableListOf<ScenarioQuestion>()
            val usedIds = mutableSetOf<String>()

            // First pick 1 from each selected theme for balanced coverage
            for (theme in selectedThemes.shuffled()) {
                val pick = filtered.filter { it.category == theme && it.id !in usedIds }.randomOrNull()
                if (pick != null && chosen.size < quantity) {
                    chosen.add(pick)
                    usedIds.add(pick.id)
                }
            }

            // Fill remaining slots from the filtered pool
            val remaining = filtered.filter { it.id !in usedIds }.shuffled()
            for (item in remaining) {
                if (chosen.size >= quantity) break
                chosen.add(item)
                usedIds.add(item.id)
            }

            return chosen.shuffled()
        }

        /**
         * Splits 8 unique questions for Standard AI Quiz:
         * - When [dominantHazard] is a specific active hazard, all 3 AI seeds + 5 Bank items strictly follow it.
         * - When conditions are normal ([dominantHazard] == "ALL" or blank), draws balanced seeds across all themes.
         */
        fun selectAiQuizBankSplit(
            bank: List<ScenarioQuestion>,
            dominantHazard: String
        ): Pair<List<ScenarioQuestion>, List<ScenarioQuestion>> {
            if (dominantHazard.isBlank() || dominantHazard == "ALL") {
                val themes = listOf("HEAVY_RAIN", "EXTREME_HEAT", "HAZE_AIR_QUALITY")
                val aiSeeds = mutableListOf<ScenarioQuestion>()
                val pickedIds = mutableSetOf<String>()
                for (theme in themes) {
                    val candidate = bank.filter { it.category == theme && it.id !in pickedIds }.shuffled().firstOrNull()
                    if (candidate != null) {
                        aiSeeds.add(candidate)
                        pickedIds.add(candidate.id)
                    }
                }
                if (aiSeeds.size < AI_GENERATED_COUNT) {
                    val extra = bank.filter { it.id !in pickedIds }.shuffled().take(AI_GENERATED_COUNT - aiSeeds.size)
                    aiSeeds.addAll(extra)
                    pickedIds.addAll(extra.map { it.id })
                }
                val bankItems = bank.filter { it.id !in pickedIds }.shuffled().take(AI_BANK_COUNT)
                return aiSeeds to bankItems
            }

            val matching = bank.filter { it.category == dominantHazard }.shuffled()
            val fallbackOthers = bank.filter { it.category != dominantHazard }.shuffled()
            val orderedPool = matching + fallbackOthers

            val aiSeeds = orderedPool.take(AI_GENERATED_COUNT)
            val bankItems = orderedPool.drop(AI_GENERATED_COUNT).take(AI_BANK_COUNT)
            return aiSeeds to bankItems
        }

        /**
         * Selects [count] offline bank questions strictly matching [focusCategory] when specific,
         * or across all themes when [focusCategory] is "ALL"/blank, prioritizing unseen IDs.
         */
        fun selectFreshBankQuestions(
            bank: List<ScenarioQuestion>,
            focusCategory: String,
            recentlyUsedIds: Set<String>,
            count: Int = AI_BANK_COUNT
        ): List<ScenarioQuestion> {
            if (focusCategory.isBlank() || focusCategory == "ALL") {
                val unseen = bank.filter { it.id !in recentlyUsedIds }.shuffled()
                val seen = bank.filter { it.id in recentlyUsedIds }.shuffled()
                return (unseen + seen).take(count)
            }

            val matching = bank.filter { it.category == focusCategory }
            val unseenMatching = matching.filter { it.id !in recentlyUsedIds }.shuffled()
            val seenMatching = matching.filter { it.id in recentlyUsedIds }.shuffled()
            val selectedMatching = (unseenMatching + seenMatching).take(count)

            if (selectedMatching.size >= count) {
                return selectedMatching
            }

            val pickedIds = selectedMatching.map { it.id }.toSet()
            val remainingNeed = count - selectedMatching.size
            val otherPool = bank.filter { it.category != focusCategory && it.id !in pickedIds }
            val unseenOther = otherPool.filter { it.id !in recentlyUsedIds }.shuffled()
            val seenOther = otherPool.filter { it.id in recentlyUsedIds }.shuffled()
            return selectedMatching + (unseenOther + seenOther).take(remainingNeed)
        }

        fun toUiQuestion(source: ScenarioQuestion, isAiGenerated: Boolean = false): QuizUiQuestion {
            return QuizUiQuestion(
                question = source.scenario,
                options = source.options.associate { it.id to it.text },
                correctAnswer = source.correctOptionId,
                explanation = source.explanation,
                category = source.category,
                relatedLearningUnitId = source.relatedLearningUnitId,
                questionType = source.questionType,
                imageAsset = source.imageAsset,
                isAiGenerated = isAiGenerated
            )
        }
    }
}
