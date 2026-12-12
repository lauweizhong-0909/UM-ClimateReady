package com.um.climateready.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.um.climateready.core.util.SafeLog

data class QuizQuestionReview(
    val question: String,
    val selectedAnswer: String,
    val selectedOptionText: String,
    val correctAnswer: String,
    val correctOptionText: String,
    val isCorrect: Boolean,
    val explanation: String,
    val category: String
)

data class QuizHistoryEntry(
    val id: String,
    val completedAt: Long,
    val score: Int,
    val totalQuestions: Int,
    val weatherSnapshot: String,
    val hazardFocus: String,
    val questions: List<QuizQuestionReview>
)

class QuizHistoryRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getHistory(): List<QuizHistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY_JSON, null) ?: return emptyList()
        return parseHistoryJson(raw, gson)
    }

    fun saveEntry(entry: QuizHistoryEntry): List<QuizHistoryEntry> {
        val updated = (listOf(entry) + getHistory().filterNot { it.id == entry.id })
            .take(MAX_HISTORY_ENTRIES)
        prefs.edit().putString(KEY_HISTORY_JSON, gson.toJson(updated)).apply()
        return updated
    }

    companion object {
        private const val PREFS_NAME = "um_climate_ai_quiz_history_prefs"
        private const val KEY_HISTORY_JSON = "ai_quiz_history_json"
        private const val MAX_HISTORY_ENTRIES = 20

        fun parseHistoryJson(raw: String, gson: Gson = Gson()): List<QuizHistoryEntry> {
            return try {
                val type = object : TypeToken<List<QuizHistoryEntry>>() {}.type
                gson.fromJson<List<QuizHistoryEntry>>(raw, type).orEmpty()
            } catch (e: Exception) {
                SafeLog.w("QuizHistoryRepository", "Failed to parse quiz history JSON", e)
                emptyList()
            }
        }
    }
}
