package com.um.climateready.feature.quiz

/**
 * In-memory handoff between the Dual-Mode Quiz Hub (QuizFragment)
 * and the JPJ-style Quiz Session screen (ScenarioQuizActivity).
 */
object QuizSessionStore {
    var sessionTitle: String = "AI Real-Time Weather Quiz"
    var weatherSnapshot: String = ""
    var hazardFocus: String = ""
    var questions: List<QuizUiQuestion> = emptyList()
    val usedAiQuizBankIds = mutableSetOf<String>()
}
