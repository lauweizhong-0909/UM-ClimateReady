package com.um.climateready.feature.quiz

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.um.climateready.MainActivity
import com.um.climateready.R
import com.um.climateready.core.model.QuestionType
import com.um.climateready.core.util.DisplayRefreshHelper
import com.um.climateready.core.util.FontScalePreferences
import com.um.climateready.data.repository.QuizHistoryEntry
import com.um.climateready.data.repository.QuizHistoryRepository
import com.um.climateready.databinding.ActivityScenarioQuizSessionBinding
import com.um.climateready.databinding.DialogExplanationBottomSheetBinding
import java.util.UUID

/**
 * JPJ Undang-Undang Style Quiz Session Activity.
 * Strictly NO TIMERS. Displays [THEORY] (Blue) / [SITUATION] (Purple) badges,
 * centered illustration per question, MD3 Choice Cards with green/red feedback,
 * and a slide-up explanation BottomSheet.
 */
class ScenarioQuizActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScenarioQuizSessionBinding
    private val viewModel: ScenarioQuizViewModel by viewModels()
    private lateinit var quizHistoryRepository: QuizHistoryRepository

    companion object {
        const val EXTRA_SESSION_STATUS_BANNER = "extra_session_status_banner"
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(FontScalePreferences.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityScenarioQuizSessionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        window.setBackgroundDrawableResource(R.color.bg_light)
        DisplayRefreshHelper.enableHighRefreshRate(this)

        val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isNightMode
            isAppearanceLightNavigationBars = !isNightMode
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.quizSessionRoot) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val displayCutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
            val topPadding = maxOf(systemBars.top, displayCutout.top)
            binding.toolbarQuizSession.setPadding(0, topPadding, 0, 0)
            binding.scrollQuizSession.setPadding(
                systemBars.left,
                0,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        quizHistoryRepository = QuizHistoryRepository(this)
        binding.toolbarQuizSession.title = QuizSessionStore.sessionTitle
        binding.toolbarQuizSession.setNavigationOnClickListener { confirmExitIfInProgress() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                confirmExitIfInProgress()
            }
        })

        if (viewModel.getCurrentQuestion() == null && !viewModel.isCompleted) {
            val loaded = QuizSessionStore.questions
            if (loaded.isEmpty()) {
                Toast.makeText(this, "No quiz questions loaded.", Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            viewModel.configureSession(loaded.size)
            loaded.forEach { viewModel.addQuestion(it) }
        }

        if (savedInstanceState == null) {
            val statusBanner = intent.getStringExtra(EXTRA_SESSION_STATUS_BANNER)
            if (!statusBanner.isNullOrBlank()) {
                Snackbar.make(binding.quizSessionRoot, statusBanner, Snackbar.LENGTH_LONG).show()
            }
        }

        binding.cardSessionOptA.setOnClickListener { onChoiceSelected("A") }
        binding.cardSessionOptB.setOnClickListener { onChoiceSelected("B") }
        binding.cardSessionOptC.setOnClickListener { onChoiceSelected("C") }
        binding.cardSessionOptD.setOnClickListener { onChoiceSelected("D") }

        binding.btnSessionNext.setOnClickListener { advanceAfterAnswer() }
        binding.btnCompletedDone.setOnClickListener { finish() }
        binding.btnCompletedViewHistory.setOnClickListener {
            startActivity(Intent(this, QuizHistoryActivity::class.java))
            finish()
        }

        restoreOrRender()
    }

    private fun confirmExitIfInProgress() {
        if (viewModel.isCompleted || viewModel.totalQuestions <= 0) {
            finish()
            return
        }
        val currentNum = (viewModel.currentQuestionIndex + 1).coerceAtMost(viewModel.totalQuestions)
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.quiz_exit_dialog_title)
            .setMessage(getString(R.string.quiz_exit_dialog_message, currentNum, viewModel.totalQuestions))
            .setNegativeButton(R.string.quiz_exit_dialog_stay, null)
            .setPositiveButton(R.string.quiz_exit_dialog_leave) { _, _ ->
                finish()
            }
            .show()
    }

    private fun restoreOrRender() {
        if (viewModel.isCompleted) {
            showCompletedSummary(saveToHistory = false)
            return
        }
        val current = viewModel.getCurrentQuestion() ?: return
        renderQuestion(current)

        val saved = viewModel.selectedAnswer
        if (saved != null) {
            styleChoiceCardsAfterAnswer(saved, current.correctAnswer)
            binding.btnSessionNext.visibility = View.VISIBLE
            binding.btnSessionNext.text = if (viewModel.isFinished()) "View Results →" else "Next Question →"
        }
    }

    private fun renderQuestion(question: QuizUiQuestion) {
        binding.layoutActiveQuestion.visibility = View.VISIBLE
        binding.cardSessionCompleted.visibility = View.GONE
        binding.progressSession.visibility = View.VISIBLE
        binding.scrollQuizSession.scrollTo(0, 0)

        val total = viewModel.totalQuestions
        val currentNum = viewModel.currentQuestionIndex + 1
        binding.tvSessionProgress.text = "Question $currentNum of $total"
        binding.progressSession.max = total
        binding.progressSession.setProgressCompat(currentNum, true)

        // Category badge
        binding.tvSessionCategoryBadge.text = when (question.category.uppercase()) {
            "HEAVY_RAIN" -> "HEAVY RAIN"
            "EXTREME_HEAT" -> "EXTREME HEAT"
            "HAZE_AIR_QUALITY" -> "HAZE & AQI"
            else -> question.category.uppercase()
        }

        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        // Question Type Tag: [THEORY] in Blue vs [SITUATION] in Purple (high-contrast in Light & Dark modes)
        val (typeLabel, typeTextColor, typeBgColor) = if (question.questionType == QuestionType.THEORY) {
            if (isNight) {
                Triple("[THEORY]", Color.parseColor("#90CAF9"), Color.parseColor("#14293D"))
            } else {
                Triple("[THEORY]", Color.parseColor("#1565C0"), Color.parseColor("#E3F2FD"))
            }
        } else {
            if (isNight) {
                Triple("[SITUATION]", Color.parseColor("#CE93D8"), Color.parseColor("#2A1836"))
            } else {
                Triple("[SITUATION]", Color.parseColor("#6A1B9A"), Color.parseColor("#F3E5F5"))
            }
        }
        binding.tvSessionTypeBadge.text = typeLabel
        binding.tvSessionTypeBadge.setTextColor(typeTextColor)
        ViewCompat.setBackgroundTintList(
            binding.tvSessionTypeBadge,
            ColorStateList.valueOf(typeBgColor)
        )

        // Live AI vs Offline Bank origin badge
        val (originLabel, originTextColor, originBgColor) = if (question.isAiGenerated) {
            if (isNight) {
                Triple("✨ AI LIVE", Color.parseColor("#80CBC4"), Color.parseColor("#12302D"))
            } else {
                Triple("✨ AI LIVE", Color.parseColor("#00695C"), Color.parseColor("#E0F2F1"))
            }
        } else {
            if (isNight) {
                Triple("📚 BANK", Color.parseColor("#CFD8DC"), Color.parseColor("#263238"))
            } else {
                Triple("📚 BANK", Color.parseColor("#455A64"), Color.parseColor("#ECEFF1"))
            }
        }
        binding.tvSessionOriginBadge.text = originLabel
        binding.tvSessionOriginBadge.setTextColor(originTextColor)
        ViewCompat.setBackgroundTintList(
            binding.tvSessionOriginBadge,
            ColorStateList.valueOf(originBgColor)
        )

        val illustrationResId = if (!question.isAiGenerated && question.imageAsset.isNotBlank()) {
            resources.getIdentifier(question.imageAsset, "drawable", packageName)
        } else {
            0
        }
        if (illustrationResId != 0) {
            binding.ivSessionIllustration.setImageResource(illustrationResId)
            binding.cardSessionIllustration.visibility = View.VISIBLE
        } else {
            binding.ivSessionIllustration.setImageDrawable(null)
            binding.cardSessionIllustration.visibility = View.GONE
        }

        binding.tvSessionQuestionBody.text = question.question
        binding.tvSessionTextA.text = question.options["A"].orEmpty()
        binding.tvSessionTextB.text = question.options["B"].orEmpty()
        binding.tvSessionTextC.text = question.options["C"].orEmpty()
        binding.tvSessionTextD.text = question.options["D"].orEmpty()

        resetChoiceCardStyles()
        binding.btnSessionNext.visibility = View.GONE
    }

    private fun onChoiceSelected(answer: String) {
        val question = viewModel.getCurrentQuestion() ?: return
        if (viewModel.selectedAnswer != null) return

        val isCorrect = viewModel.selectAnswer(answer)
        styleChoiceCardsAfterAnswer(answer, question.correctAnswer)

        binding.btnSessionNext.visibility = View.VISIBLE
        binding.btnSessionNext.text = if (viewModel.isFinished()) "View Results →" else "Next Question →"

        showExplanationBottomSheet(isCorrect, question)
    }

    private fun choiceCardTriples(): List<Triple<String, MaterialCardView, TextView>> = listOf(
        Triple("A", binding.cardSessionOptA, binding.tvSessionBadgeA),
        Triple("B", binding.cardSessionOptB, binding.tvSessionBadgeB),
        Triple("C", binding.cardSessionOptC, binding.tvSessionBadgeC),
        Triple("D", binding.cardSessionOptD, binding.tvSessionBadgeD)
    )

    private fun resetChoiceCardStyles() {
        val defaultStroke = ContextCompat.getColor(this, R.color.divider_line)
        val defaultBg = ContextCompat.getColor(this, R.color.card_surface)
        val primary = ContextCompat.getColor(this, R.color.climate_green_primary)
        val stroke1dp = (1 * resources.displayMetrics.density).toInt()

        for ((_, card, badge) in choiceCardTriples()) {
            card.isEnabled = true
            card.strokeWidth = stroke1dp
            card.strokeColor = defaultStroke
            card.setCardBackgroundColor(defaultBg)
            ViewCompat.setBackgroundTintList(badge, ColorStateList.valueOf(primary))
        }
    }

    private fun styleChoiceCardsAfterAnswer(selectedAnswer: String, correctAnswer: String) {
        val greenStroke = ContextCompat.getColor(this, R.color.score_green)
        val greenBadgeFill = Color.parseColor("#2E7D32")
        val greenBg = ContextCompat.getColor(this, R.color.score_green_container)
        val redStroke = ContextCompat.getColor(this, R.color.score_red)
        val redBadgeFill = Color.parseColor("#C62828")
        val redBg = ContextCompat.getColor(this, R.color.score_red_container)
        val stroke2dp = (2 * resources.displayMetrics.density).toInt()

        for ((id, card, badge) in choiceCardTriples()) {
            card.isEnabled = false
            when {
                id == correctAnswer -> {
                    card.strokeWidth = stroke2dp
                    card.strokeColor = greenStroke
                    card.setCardBackgroundColor(greenBg)
                    ViewCompat.setBackgroundTintList(badge, ColorStateList.valueOf(greenBadgeFill))
                }
                id == selectedAnswer -> {
                    card.strokeWidth = stroke2dp
                    card.strokeColor = redStroke
                    card.setCardBackgroundColor(redBg)
                    ViewCompat.setBackgroundTintList(badge, ColorStateList.valueOf(redBadgeFill))
                }
            }
        }
    }

    private fun showExplanationBottomSheet(isCorrect: Boolean, question: QuizUiQuestion) {
        val dialog = BottomSheetDialog(this)
        val sheetBinding = DialogExplanationBottomSheetBinding.inflate(layoutInflater)

        val (statusText, statusColorRes, statusBgRes) = if (isCorrect) {
            Triple("✓ Correct!", R.color.score_green, R.color.score_green_container)
        } else {
            Triple("✕ Incorrect", R.color.score_red, R.color.score_red_container)
        }
        sheetBinding.tvExplanationStatus.text = statusText
        sheetBinding.tvExplanationStatus.setTextColor(ContextCompat.getColor(this, statusColorRes))
        ViewCompat.setBackgroundTintList(
            sheetBinding.tvExplanationStatus,
            ColorStateList.valueOf(ContextCompat.getColor(this, statusBgRes))
        )

        if (!isCorrect) {
            val correctText = question.options[question.correctAnswer].orEmpty()
            sheetBinding.tvExplanationCorrectAnswer.visibility = View.VISIBLE
            sheetBinding.tvExplanationCorrectAnswer.text =
                "Correct Answer: ${question.correctAnswer}. $correctText"
        } else {
            sheetBinding.tvExplanationCorrectAnswer.visibility = View.GONE
        }

        sheetBinding.tvExplanationBody.text = viewModel.getExplanation().orEmpty()
        sheetBinding.btnExplanationNext.text =
            if (viewModel.isFinished()) "View Results →" else "Next Question →"

        sheetBinding.btnExplanationNext.setOnClickListener {
            dialog.dismiss()
            advanceAfterAnswer()
        }

        val linkedUnitId = question.relatedLearningUnitId
        if (linkedUnitId.isNotBlank()) {
            sheetBinding.btnExplanationReadLesson.visibility = View.VISIBLE
            sheetBinding.btnExplanationReadLesson.setOnClickListener {
                dialog.dismiss()
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(MainActivity.EXTRA_TARGET_TAB, R.id.navigation_learning)
                    putExtra(MainActivity.EXTRA_RECOMMENDED_UNIT_ID, linkedUnitId)
                }
                startActivity(intent)
                finish()
            }
        } else {
            sheetBinding.btnExplanationReadLesson.visibility = View.GONE
        }

        dialog.setContentView(sheetBinding.root)
        dialog.show()
    }

    private fun advanceAfterAnswer() {
        if (viewModel.isFinished()) {
            showCompletedSummary(saveToHistory = true)
        } else if (viewModel.nextQuestion()) {
            viewModel.getCurrentQuestion()?.let { renderQuestion(it) }
        }
    }

    private fun showCompletedSummary(saveToHistory: Boolean) {
        val wasAlreadyCompleted = viewModel.isCompleted
        viewModel.markCompleted()

        if (saveToHistory && !wasAlreadyCompleted) {
            val entry = QuizHistoryEntry(
                id = UUID.randomUUID().toString(),
                completedAt = System.currentTimeMillis(),
                score = viewModel.score,
                totalQuestions = viewModel.totalQuestions,
                weatherSnapshot = QuizSessionStore.weatherSnapshot,
                hazardFocus = QuizSessionStore.hazardFocus,
                questions = viewModel.getRoundReviews()
            )
            quizHistoryRepository.saveEntry(entry)
        }

        binding.layoutActiveQuestion.visibility = View.GONE
        binding.progressSession.visibility = View.GONE
        binding.cardSessionCompleted.visibility = View.VISIBLE
        binding.tvCompletedScore.text = "Score: ${viewModel.score} / ${viewModel.totalQuestions}"
        val pct = if (viewModel.totalQuestions > 0) (viewModel.score * 100) / viewModel.totalQuestions else 0
        binding.tvCompletedSummary.text =
            "${QuizSessionStore.sessionTitle} finished ($pct% accuracy). Your results and full question review have been saved to Quiz History."
    }
}
