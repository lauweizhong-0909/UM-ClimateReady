package com.um.climateready.feature.quiz

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import com.um.climateready.MainActivity
import com.um.climateready.R
import com.um.climateready.core.util.DisplayRefreshHelper
import com.um.climateready.core.util.FontScalePreferences
import com.um.climateready.data.repository.QuizHistoryEntry
import com.um.climateready.data.repository.QuizHistoryRepository
import com.um.climateready.databinding.ActivityQuizHistoryBinding
import com.um.climateready.databinding.BottomSheetQuizReviewBinding
import com.um.climateready.databinding.ItemQuizReviewCardBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QuizHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQuizHistoryBinding
    private lateinit var quizHistoryRepository: QuizHistoryRepository

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(FontScalePreferences.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityQuizHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.setBackgroundDrawableResource(R.color.bg_light)
        DisplayRefreshHelper.enableHighRefreshRate(this)

        val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNightMode
            isAppearanceLightNavigationBars = !isNightMode
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.quizHistoryRoot) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val displayCutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            val topPadding = maxOf(systemBars.top, displayCutout.top)
            binding.toolbarQuizHistory.setPadding(0, topPadding, 0, 0)
            binding.scrollQuizHistory.setPadding(
                systemBars.left,
                0,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        binding.toolbarQuizHistory.setNavigationOnClickListener { finish() }
        binding.btnHistoryStartQuiz.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(MainActivity.EXTRA_TARGET_TAB, R.id.navigation_quiz)
            }
            startActivity(intent)
            finish()
        }
        quizHistoryRepository = QuizHistoryRepository(this)

        renderHistoryList()
    }

    private fun renderHistoryList() {
        val history = quizHistoryRepository.getHistory()
        val container = binding.containerHistoryList
        container.removeAllViews()

        if (history.isEmpty()) {
            binding.tvHistorySummaryTitle.text = "Completed Quizzes: 0"
            binding.cardHistoryEmpty.visibility = View.VISIBLE
            return
        }

        binding.cardHistoryEmpty.visibility = View.GONE
        val bestPct = history.maxOf { if (it.totalQuestions > 0) (it.score * 100) / it.totalQuestions else 0 }
        binding.tvHistorySummaryTitle.text =
            "Completed Quizzes: ${history.size} • Best Accuracy: $bestPct%"

        val density = resources.displayMetrics.density
        val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

        // Display oldest-to-newest numbering (Quiz 1, Quiz 2, ..., Quiz N) with newest on top
        history.forEachIndexed { idx, entry ->
            val quizNumber = history.size - idx
            val card = MaterialCardView(this).apply {
                radius = 12f * density
                cardElevation = 1f * density
                strokeWidth = (1 * density).toInt()
                strokeColor = ContextCompat.getColor(this@QuizHistoryActivity, R.color.divider_line)
                setCardBackgroundColor(ContextCompat.getColor(this@QuizHistoryActivity, R.color.card_surface))
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (idx > 0) topMargin = (10 * density).toInt()
                }
                setOnClickListener { showQuizReviewBottomSheet(quizNumber, entry) }
            }

            val content = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                val pad = (14 * density).toInt()
                setPadding(pad, pad, pad, pad)
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val tvQuizTitle = TextView(this).apply {
                text = "Quiz $quizNumber"
                setTextColor(ContextCompat.getColor(this@QuizHistoryActivity, R.color.text_primary))
                textSize = 16f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val (scoreTextRes, scoreBgRes) = scoreColors(entry.score, entry.totalQuestions)
            val tvScorePill = TextView(this).apply {
                text = "${entry.score} / ${entry.totalQuestions}"
                setTextColor(ContextCompat.getColor(this@QuizHistoryActivity, scoreTextRes))
                textSize = 12f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setBackgroundResource(R.drawable.bg_pill_rounded)
                ViewCompat.setBackgroundTintList(
                    this,
                    ColorStateList.valueOf(ContextCompat.getColor(this@QuizHistoryActivity, scoreBgRes))
                )
                val hPad = (10 * density).toInt()
                val vPad = (4 * density).toInt()
                setPadding(hPad, vPad, hPad, vPad)
            }

            topRow.addView(tvQuizTitle)
            topRow.addView(tvScorePill)

            val tvDate = TextView(this).apply {
                text = dateFormat.format(Date(entry.completedAt))
                setTextColor(ContextCompat.getColor(this@QuizHistoryActivity, R.color.text_secondary))
                textSize = 12f
                setPadding(0, (4 * density).toInt(), 0, 0)
            }

            val tvMeta = TextView(this).apply {
                text = "${entry.hazardFocus} • ${entry.weatherSnapshot}"
                setTextColor(ContextCompat.getColor(this@QuizHistoryActivity, R.color.text_secondary))
                textSize = 12.5f
                maxLines = 2
                setPadding(0, (6 * density).toInt(), 0, 0)
            }

            val tvTapHint = TextView(this).apply {
                text = "Tap to view all ${entry.questions.size.coerceAtLeast(entry.totalQuestions)} questions →"
                setTextColor(ContextCompat.getColor(this@QuizHistoryActivity, R.color.learning_accent_text))
                textSize = 12f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setPadding(0, (8 * density).toInt(), 0, 0)
            }

            content.addView(topRow)
            content.addView(tvDate)
            content.addView(tvMeta)
            content.addView(tvTapHint)
            card.addView(content)
            container.addView(card)
        }
    }

    private fun showQuizReviewBottomSheet(quizNumber: Int, entry: QuizHistoryEntry) {
        val dialog = BottomSheetDialog(this)
        val sheetBinding = BottomSheetQuizReviewBinding.inflate(layoutInflater)
        val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

        val (scoreTextRes, scoreBgRes) = scoreColors(entry.score, entry.totalQuestions)
        sheetBinding.tvReviewScorePill.text = "Quiz $quizNumber • ${entry.score} / ${entry.totalQuestions}"
        sheetBinding.tvReviewScorePill.setTextColor(ContextCompat.getColor(this, scoreTextRes))
        ViewCompat.setBackgroundTintList(
            sheetBinding.tvReviewScorePill,
            ColorStateList.valueOf(ContextCompat.getColor(this, scoreBgRes))
        )

        sheetBinding.tvReviewFocus.text = "Focus: ${entry.hazardFocus}"
        sheetBinding.tvReviewWeather.text = entry.weatherSnapshot
        sheetBinding.tvReviewTimestamp.text = "Completed: ${dateFormat.format(Date(entry.completedAt))}"

        sheetBinding.containerReviewQuestions.removeAllViews()
        entry.questions.forEachIndexed { idx, q ->
            val cardBinding = ItemQuizReviewCardBinding.inflate(
                layoutInflater,
                sheetBinding.containerReviewQuestions,
                false
            )
            cardBinding.tvReviewQuestionNum.text = "Question ${idx + 1}"
            cardBinding.tvReviewQuestionText.text = q.question

            val (statusLabel, statusTextRes, statusBgRes) = if (q.isCorrect) {
                Triple("✓ Correct", R.color.score_green, R.color.score_green_container)
            } else {
                Triple("✕ Incorrect", R.color.score_red, R.color.score_red_container)
            }
            cardBinding.cardQuizReviewItem.strokeColor = ContextCompat.getColor(this, statusTextRes)
            cardBinding.tvReviewStatusBadge.text = statusLabel
            cardBinding.tvReviewStatusBadge.setTextColor(ContextCompat.getColor(this, statusTextRes))
            ViewCompat.setBackgroundTintList(
                cardBinding.tvReviewStatusBadge,
                ColorStateList.valueOf(ContextCompat.getColor(this, statusBgRes))
            )

            cardBinding.tvYourAnswerLabel.setTextColor(ContextCompat.getColor(this, statusTextRes))
            cardBinding.tvYourAnswerText.text = "${q.selectedAnswer}. ${q.selectedOptionText}"
            ViewCompat.setBackgroundTintList(
                cardBinding.boxYourAnswer,
                ColorStateList.valueOf(ContextCompat.getColor(this, statusBgRes))
            )

            if (!q.isCorrect) {
                cardBinding.boxCorrectAnswer.visibility = View.VISIBLE
                cardBinding.tvCorrectAnswerText.text = "${q.correctAnswer}. ${q.correctOptionText}"
                ViewCompat.setBackgroundTintList(
                    cardBinding.boxCorrectAnswer,
                    ColorStateList.valueOf(ContextCompat.getColor(this, R.color.score_green_container))
                )
            } else {
                cardBinding.boxCorrectAnswer.visibility = View.GONE
            }

            if (q.explanation.isNotBlank()) {
                cardBinding.tvReviewExplanationLabel.visibility = View.VISIBLE
                cardBinding.tvReviewExplanation.visibility = View.VISIBLE
                cardBinding.tvReviewExplanation.text = q.explanation
            } else {
                cardBinding.tvReviewExplanationLabel.visibility = View.GONE
                cardBinding.tvReviewExplanation.visibility = View.GONE
            }

            sheetBinding.containerReviewQuestions.addView(cardBinding.root)
        }

        sheetBinding.btnCloseReview.setOnClickListener { dialog.dismiss() }
        dialog.setContentView(sheetBinding.root)
        dialog.behavior.skipCollapsed = true
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        dialog.show()
    }

    private fun scoreColors(score: Int, total: Int = 3): Pair<Int, Int> {
        val pct = if (total > 0) (score * 100) / total else 0
        return when {
            pct >= 75 -> R.color.score_green to R.color.score_green_container
            pct >= 50 -> R.color.score_yellow to R.color.score_yellow_container
            else -> R.color.score_red to R.color.score_red_container
        }
    }
}
