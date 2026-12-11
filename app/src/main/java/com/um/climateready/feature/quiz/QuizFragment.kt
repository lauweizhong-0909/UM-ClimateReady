
package com.um.climateready.feature.quiz

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import com.um.climateready.BuildConfig
import com.um.climateready.R
import com.um.climateready.core.database.AssetDataManager
import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.data.repository.EnvironmentRepository
import com.um.climateready.data.repository.QuizHistoryEntry
import com.um.climateready.data.repository.QuizHistoryRepository
import com.um.climateready.databinding.BottomSheetQuizReviewBinding
import com.um.climateready.databinding.FragmentQuizBinding
import com.um.climateready.databinding.ItemQuizReviewCardBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class QuizFragment : Fragment() {

    private var _binding: FragmentQuizBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ScenarioQuizViewModel by activityViewModels()
    private lateinit var environmentRepository: EnvironmentRepository
    private lateinit var quizHistoryRepository: QuizHistoryRepository
    private var currentEnvStatus: EnvironmentalStatus? = null

    private val aiClient = AiQuestionClient(
        BuildConfig.AI_API_KEY
    )

    private val questionProvider = QuizQuestionProvider { scenario ->
        aiClient.generateQuestion(scenario)
    }
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuizBinding.inflate(
            inflater, container, false
        )
        environmentRepository = EnvironmentRepository(requireContext())
        quizHistoryRepository = QuizHistoryRepository(requireContext())
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        renderEnvironmentalStatus(environmentRepository.fetchEnvironmentalStatus())
        refreshLiveWeather()
        renderQuizHistory()

        binding.btnRefreshLiveWeather.setOnClickListener {
            refreshLiveWeather(showToast = true)
        }

        binding.btnStartScenarioQuiz.setOnClickListener {
            startQuiz(isNextRound = false)
        }

        binding.btnAskMoreQuestions.setOnClickListener {
            startQuiz(isNextRound = true)
        }

        binding.btnSubmitAnswer.setOnClickListener {
            submitAnswer()
        }

        binding.btnNextQuestion.setOnClickListener {
            if (viewModel.isFinished()) {
                finishQuiz(showToast = true)
            } else if (viewModel.nextQuestion()) {
                displayQuestion()
            }
        }

        restoreQuizState()
    }

    private fun refreshLiveWeather(showToast: Boolean = false) {
        binding.btnRefreshLiveWeather.isEnabled = false
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val liveStatus = withContext(Dispatchers.IO) {
                    environmentRepository.fetchLiveFromNetwork()
                }
                if (_binding != null) {
                    renderEnvironmentalStatus(liveStatus)
                    if (showToast) {
                        val msg = if (liveStatus.statusBadge == DataSourceStatus.LIVE) {
                            "Updated live Petaling Jaya weather."
                        } else {
                            "Offline: using cached campus weather."
                        }
                        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                    }
                }
            } finally {
                _binding?.btnRefreshLiveWeather?.isEnabled = true
            }
        }
    }

    private fun renderEnvironmentalStatus(status: EnvironmentalStatus) {
        currentEnvStatus = status
        val badgePrefix = when (status.statusBadge) {
            DataSourceStatus.LIVE -> "LIVE"
            DataSourceStatus.CACHED -> "CACHED"
            DataSourceStatus.UNAVAILABLE -> "UNAVAILABLE"
        }
        binding.tvQuizEnvBadge.text = "$badgePrefix • ${status.locationLabel}"
        binding.tvQuizEnvSummary.text = "${status.weatherIcon} ${status.weatherCondition} • ${status.readingValue}"

        binding.tvQuizTemp.text = status.temperatureC?.let {
            String.format(Locale.US, "Temp: %.1f°C", it)
        } ?: "Temp: N/A"
        binding.tvQuizHumidity.text = status.humidityPercent?.let {
            "Humidity: $it%"
        } ?: "Humidity: N/A"
        binding.tvQuizRain.text = status.rainMm?.let {
            String.format(Locale.US, "Rain: %.1f mm", it)
        } ?: "Rain: N/A"
        binding.tvQuizAirQuality.text = status.pm25?.let {
            String.format(Locale.US, "PM2.5: %.0f µg/m³", it)
        } ?: status.windKmh?.let {
            String.format(Locale.US, "Wind: %.0f km/h", it)
        } ?: "PM2.5: N/A"

        val forecast = status.hourlyForecast.ifEmpty { EnvironmentRepository.buildDefaultForecast() }
        binding.tvQuizForecastSummary.text = status.forecastSummary.ifBlank {
            EnvironmentRepository.buildForecastSummary(forecast)
        }
        binding.weatherForecastChart.setForecast(forecast)

        val focusLabel = EnvironmentRepository.hazardDisplayName(status.dominantHazardCategory)
        binding.tvQuizFocus.text = "Quiz Focus: $focusLabel (based on live & predicted weather)"
    }

    private fun restoreQuizState() {
        if (viewModel.isCompleted) {
            binding.introCard.visibility = View.GONE
            binding.quizContainer.visibility = View.VISIBLE
            finishQuiz(showToast = false)
            return
        }

        val currentQuestion = viewModel.getCurrentQuestion() ?: return
        binding.introCard.visibility = View.GONE
        binding.quizContainer.visibility = View.VISIBLE
        displayQuestion()

        val savedAnswer = viewModel.selectedAnswer
        if (savedAnswer != null) {
            when (savedAnswer) {
                "A" -> binding.rbA.isChecked = true
                "B" -> binding.rbB.isChecked = true
                "C" -> binding.rbC.isChecked = true
                "D" -> binding.rbD.isChecked = true
            }
            val isCorrect = savedAnswer == currentQuestion.correctAnswer
            showAnswerFeedback(isCorrect)
        }
    }

    private fun startQuiz(isNextRound: Boolean = false) {
        val dataManager =
            AssetDataManager.getInstance(requireContext())

        val scenarios = dataManager.scenarioQuestions
        val env = currentEnvStatus ?: environmentRepository.fetchEnvironmentalStatus()
        val dominantHazard = env.dominantHazardCategory

        val seenIds = viewModel.getSeenSeedIds()
        var unseenScenarios = scenarios.filter { it.id !in seenIds }
        if (unseenScenarios.size < 3) {
            viewModel.clearSeenSeedIds()
            unseenScenarios = scenarios
        }

        val primaryPool = unseenScenarios.filter { it.category == dominantHazard }.shuffled()
        val otherPool = unseenScenarios.filter { it.category != dominantHazard }.shuffled()

        val selectedQuestions = (primaryPool.take(2) + otherPool.take(1)).let { picked ->
            if (picked.size >= 3) picked.take(3)
            else (picked + unseenScenarios.filterNot { it in picked }.shuffled()).take(3)
        }

        if (selectedQuestions.size < 3) {
            Toast.makeText(
                requireContext(),
                "Not enough scenario questions available.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val activeButton = if (isNextRound) binding.btnAskMoreQuestions else binding.btnStartScenarioQuiz
        activeButton.isEnabled = false
        val originalText = activeButton.text
        activeButton.text = if (isNextRound) "Loading 3 more questions..." else "Generating situation quiz..."

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val questions = withContext(Dispatchers.IO) {
                    val latestEnv = environmentRepository.fetchLiveFromNetwork()
                    val liveSummary = latestEnv.readingValue
                    val liveHazard = latestEnv.dominantHazardCategory

                    selectedQuestions.map { source ->
                        val fallback = QuizUiQuestion(
                            question = source.scenario,
                            options = source.options.associate {
                                it.id to it.text
                            },
                            correctAnswer = source.correctOptionId,
                            explanation = source.explanation,
                            category = source.category,
                            relatedLearningUnitId =
                                source.relatedLearningUnitId
                        )

                        val situationPrompt =
                            "Current UM / Petaling Jaya live weather situation: ${latestEnv.weatherCondition}, $liveSummary. " +
                                "Upcoming 12h prediction: ${latestEnv.forecastSummary}. " +
                                "Active campus hazard focus: $liveHazard. " +
                                "Required question category: ${source.category}. " +
                                "Reference campus scenario: ${source.scenario}"

                        val generated = questionProvider.getQuestion(
                            scenario = situationPrompt,
                            fallback = fallback
                        )

                        if (generated.category == source.category) {
                            generated
                        } else {
                            fallback
                        }
                    }
                }

                viewModel.markSeedIdsUsed(selectedQuestions.map { it.id })
                viewModel.resetQuiz()

                questions.forEach {
                    viewModel.addQuestion(it)
                }

                if (_binding != null) {
                    binding.introCard.visibility = View.GONE
                    binding.quizContainer.visibility = View.VISIBLE
                    binding.rgAnswers.visibility = View.VISIBLE
                    binding.btnAskMoreQuestions.visibility = View.GONE

                    displayQuestion()
                }
            } finally {
                _binding?.let { b ->
                    val btn = if (isNextRound) b.btnAskMoreQuestions else b.btnStartScenarioQuiz
                    btn.isEnabled = true
                    btn.text = originalText
                }
            }
        }
    }


    private fun displayQuestion() {
        val question =
            viewModel.getCurrentQuestion() ?: return

        binding.tvProgress.text =
            "Question ${viewModel.currentQuestionIndex + 1} of 3"

        binding.tvQuestion.text = question.question

        binding.rbA.text = "A. ${question.options["A"].orEmpty()}"
        binding.rbB.text = "B. ${question.options["B"].orEmpty()}"
        binding.rbC.text = "C. ${question.options["C"].orEmpty()}"
        binding.rbD.text = "D. ${question.options["D"].orEmpty()}"

        binding.rgAnswers.clearCheck()

        listOf(
            binding.rbA,
            binding.rbB,
            binding.rbC,
            binding.rbD
        ).forEach {
            it.isEnabled = true
        }

        binding.rgAnswers.visibility = View.VISIBLE
        binding.btnSubmitAnswer.visibility = View.VISIBLE
        binding.tvExplanation.visibility = View.GONE
        binding.btnNextQuestion.visibility = View.GONE
        binding.btnAskMoreQuestions.visibility = View.GONE
    }

    private fun submitAnswer() {
        val selectedId = binding.rgAnswers.checkedRadioButtonId

        if (selectedId == -1) {
            Toast.makeText(
                requireContext(),
                "Please select an answer.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val answer = when (selectedId) {
            binding.rbA.id -> "A"
            binding.rbB.id -> "B"
            binding.rbC.id -> "C"
            binding.rbD.id -> "D"
            else -> return
        }

        val isCorrect = viewModel.selectAnswer(answer)
        showAnswerFeedback(isCorrect)
    }

    private fun showAnswerFeedback(isCorrect: Boolean) {
        val result = if (isCorrect) {
            "Correct!"
        } else {
            "Incorrect."
        }

        binding.tvExplanation.text =
            "$result\n\n${viewModel.getExplanation().orEmpty()}"

        binding.tvExplanation.visibility = View.VISIBLE
        binding.btnSubmitAnswer.visibility = View.GONE
        binding.btnNextQuestion.visibility = View.VISIBLE

        listOf(
            binding.rbA,
            binding.rbB,
            binding.rbC,
            binding.rbD
        ).forEach {
            it.isEnabled = false
        }

        binding.btnNextQuestion.text =
            if (viewModel.isFinished()) {
                "View Results"
            } else {
                "Next Question"
            }
    }

    private fun finishQuiz(showToast: Boolean = true) {
        val wasAlreadyCompleted = viewModel.isCompleted
        viewModel.markCompleted()

        if (!wasAlreadyCompleted) {
            val env = currentEnvStatus ?: environmentRepository.fetchEnvironmentalStatus()
            val entry = QuizHistoryEntry(
                id = UUID.randomUUID().toString(),
                completedAt = System.currentTimeMillis(),
                score = viewModel.score,
                totalQuestions = viewModel.totalQuestions,
                weatherSnapshot = "${env.weatherIcon} ${env.weatherCondition} • ${env.readingValue}",
                hazardFocus = EnvironmentRepository.hazardDisplayName(env.dominantHazardCategory),
                questions = viewModel.getRoundReviews()
            )
            quizHistoryRepository.saveEntry(entry)
            renderQuizHistory()
        }

        binding.tvProgress.text = "Quiz Completed!"
        binding.tvQuestion.text =
            "Your Score: ${viewModel.score} / 3"

        binding.rgAnswers.visibility = View.GONE
        binding.tvExplanation.visibility = View.GONE
        binding.btnSubmitAnswer.visibility = View.GONE
        binding.btnNextQuestion.visibility = View.GONE
        binding.btnAskMoreQuestions.visibility = View.VISIBLE

        if (showToast) {
            Toast.makeText(
                requireContext(),
                "Quiz completed! Saved to history.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun renderQuizHistory() {
        if (_binding == null) return
        val history = quizHistoryRepository.getHistory()
        if (history.isEmpty()) {
            binding.cardQuizHistory.visibility = View.GONE
            return
        }

        binding.cardQuizHistory.visibility = View.VISIBLE
        val bestScore = history.maxOf { it.score }
        binding.tvQuizHistoryHeader.text =
            "Past Quizzes (${history.size}) • Best: $bestScore / 3"

        val container = binding.containerQuizHistory
        container.removeAllViews()

        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val dateFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())

        history.forEachIndexed { idx, entry ->
            val card = MaterialCardView(ctx).apply {
                radius = 10f * density
                cardElevation = 0f
                strokeWidth = (1 * density).toInt()
                strokeColor = ContextCompat.getColor(ctx, R.color.divider_line)
                setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.bg_light))
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (idx > 0) topMargin = (8 * density).toInt()
                }
                setOnClickListener { showHistoryReviewDialog(entry) }
            }

            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                val pad = (12 * density).toInt()
                setPadding(pad, pad, pad, pad)
            }

            val topLine = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val tvTitle = TextView(ctx).apply {
                text = "Round #${history.size - idx} • ${dateFormat.format(Date(entry.completedAt))}"
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val scoreColorRes = when {
                entry.score >= 3 -> R.color.score_green
                entry.score == 2 -> R.color.score_yellow
                else -> R.color.score_red
            }
            val tvScore = TextView(ctx).apply {
                text = "${entry.score} / ${entry.totalQuestions}"
                setTextColor(ContextCompat.getColor(ctx, scoreColorRes))
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }

            topLine.addView(tvTitle)
            topLine.addView(tvScore)

            val tvMeta = TextView(ctx).apply {
                text = "${entry.hazardFocus} • ${entry.weatherSnapshot}"
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                textSize = 12f
                maxLines = 2
                setPadding(0, (4 * density).toInt(), 0, 0)
            }

            row.addView(topLine)
            row.addView(tvMeta)
            card.addView(row)
            container.addView(card)
        }
    }

    private fun showHistoryReviewDialog(entry: QuizHistoryEntry) {
        val ctx = requireContext()
        val dialog = BottomSheetDialog(ctx)
        val sheetBinding = BottomSheetQuizReviewBinding.inflate(layoutInflater)
        val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

        val (scoreTextRes, scoreBgRes) = when {
            entry.score >= 3 -> R.color.score_green to R.color.score_green_container
            entry.score == 2 -> R.color.score_yellow to R.color.score_yellow_container
            else -> R.color.score_red to R.color.score_red_container
        }
        sheetBinding.tvReviewScorePill.text = "Score: ${entry.score} / ${entry.totalQuestions}"
        sheetBinding.tvReviewScorePill.setTextColor(ContextCompat.getColor(ctx, scoreTextRes))
        ViewCompat.setBackgroundTintList(
            sheetBinding.tvReviewScorePill,
            ColorStateList.valueOf(ContextCompat.getColor(ctx, scoreBgRes))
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
            cardBinding.tvReviewStatusBadge.text = statusLabel
            cardBinding.tvReviewStatusBadge.setTextColor(ContextCompat.getColor(ctx, statusTextRes))
            ViewCompat.setBackgroundTintList(
                cardBinding.tvReviewStatusBadge,
                ColorStateList.valueOf(ContextCompat.getColor(ctx, statusBgRes))
            )

            cardBinding.tvYourAnswerLabel.setTextColor(ContextCompat.getColor(ctx, statusTextRes))
            cardBinding.tvYourAnswerText.text = "${q.selectedAnswer}. ${q.selectedOptionText}"
            ViewCompat.setBackgroundTintList(
                cardBinding.boxYourAnswer,
                ColorStateList.valueOf(ContextCompat.getColor(ctx, statusBgRes))
            )

            if (!q.isCorrect) {
                cardBinding.boxCorrectAnswer.visibility = View.VISIBLE
                cardBinding.tvCorrectAnswerText.text = "${q.correctAnswer}. ${q.correctOptionText}"
                ViewCompat.setBackgroundTintList(
                    cardBinding.boxCorrectAnswer,
                    ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.score_green_container))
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
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
