package com.um.climateready.feature.quiz

import androidx.annotation.DrawableRes
import com.um.climateready.R
import com.um.climateready.core.model.QuestionType

/**
 * Compile-time drawable resolver for JPJ-style Module 3 question visuals.
 */
object QuizVisualMapper {

    @DrawableRes
    fun resolveDrawableRes(
        imageAsset: String?,
        category: String = "",
        questionType: QuestionType = QuestionType.SITUATION
    ): Int {
        return when (imageAsset?.trim()) {
            "ic_quiz_sq_rain_01" -> R.drawable.ic_quiz_sq_rain_01
            "ic_quiz_sq_heat_01" -> R.drawable.ic_quiz_sq_heat_01
            "ic_quiz_sq_heat_11" -> R.drawable.ic_quiz_sq_heat_11
            "ic_quiz_sq_haze_01" -> R.drawable.ic_quiz_sq_haze_01
            "ic_quiz_sq_haze_11" -> R.drawable.ic_quiz_sq_haze_11
            "ic_quiz_rain_flood" -> R.drawable.ic_quiz_rain_flood
            "ic_quiz_rain_drain" -> R.drawable.ic_quiz_rain_drain
            "ic_quiz_rain_theory" -> R.drawable.ic_quiz_rain_theory
            "ic_quiz_heat_walkway" -> R.drawable.ic_quiz_heat_walkway
            "ic_quiz_heat_hydration" -> R.drawable.ic_quiz_heat_hydration
            "ic_quiz_heat_theory" -> R.drawable.ic_quiz_heat_theory
            "ic_quiz_haze_mask" -> R.drawable.ic_quiz_haze_mask
            "ic_quiz_haze_campus" -> R.drawable.ic_quiz_haze_campus
            "ic_quiz_haze_theory" -> R.drawable.ic_quiz_haze_theory
            else -> fallbackFor(category, questionType)
        }
    }

    @DrawableRes
    private fun fallbackFor(category: String, questionType: QuestionType): Int {
        return when (category.uppercase()) {
            "HEAVY_RAIN" -> if (questionType == QuestionType.THEORY) R.drawable.ic_quiz_rain_theory else R.drawable.ic_quiz_rain_flood
            "EXTREME_HEAT" -> if (questionType == QuestionType.THEORY) R.drawable.ic_quiz_heat_theory else R.drawable.ic_quiz_heat_walkway
            "HAZE_AIR_QUALITY" -> if (questionType == QuestionType.THEORY) R.drawable.ic_quiz_haze_theory else R.drawable.ic_quiz_haze_mask
            else -> R.drawable.ic_quiz_rain_flood
        }
    }
}
