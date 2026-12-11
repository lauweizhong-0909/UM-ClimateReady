package com.um.climateready.feature.quiz

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.um.climateready.MainActivity
import com.um.climateready.R
import com.um.climateready.core.database.AssetDataManager
import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.data.repository.EnvironmentRepository
import com.um.climateready.data.repository.QuizHistoryEntry
import com.um.climateready.data.repository.QuizHistoryRepository
import com.um.climateready.databinding.DialogExplanationBottomSheetBinding
import com.um.climateready.databinding.FragmentQuizBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
        updateHistoryButtonLabel()

        binding.btnRefreshLiveWeather.setOnClickListener {
            refreshLiveWeather(showToast = true)
        }

        binding.btnViewQuizHistory.setOnClickListener {
            startActivity(Intent(requireContext(), QuizHistoryActivity::class.java))
        }

        binding.btnStartScenarioQuiz.setOnClickListener {
            startQuiz(isNextRound = false)
        }

        binding.btnAskMoreQuestions.setOnClickListener {
            startQuiz(isNextRound = true)
        }

        binding.cardChoiceA.setOnClickListener { onChoiceSelected("A") }
        binding.cardChoiceB.setOnClickListener { onChoiceSelected("B") }
        binding.cardChoiceC.setOnClickListener { onChoiceSelected("C") }
        binding.cardChoiceD.setOnClickListener { onChoiceSelected("D") }

        binding.btnNextQuestion.setOnClickListener {
            advanceAfterAnswer()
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
            styleChoiceCardsAfterAnswer(savedAnswer, currentQuestion.correctAnswer)
            binding.btnNextQuestion.visibility = View.VISIBLE
            binding.btnNextQuestion.text = if (viewModel.isFinished()) "View Results →" else "Next Question →"
        }
    }

    private fun startQuiz(isNextRound: Boolean = false) {
        val dataManager = AssetDataManager.getInstance(requireContext())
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
                            options = source.options.associate { it.id to it.text },
                            correctAnswer = source.correctOptionId,
                            explanation = source.explanation,
                            category = source.category,
                            relatedLearningUnitId = source.relatedLearningUnitId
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

                        if (generated.category == source.category) generated else fallback
                    }
                }

                viewModel.markSeedIdsUsed(selectedQuestions.map { it.id })
                viewModel.resetQuiz()
                questions.forEach { viewModel.addQuestion(it) }

                if (_binding != null) {
                    binding.introCard.visibility = View.GONE
                    binding.quizContainer.visibility = View.VISIBLE
                    binding.layoutChoiceCards.visibility = View.VISIBLE
                    binding.chipGroupScenarioBadges.visibility = View.VISIBLE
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
        val question = viewModel.getCurrentQuestion() ?: return

        binding.tvProgress.text = "Question ${viewModel.currentQuestionIndex + 1} of 3"
        binding.tvQuestion.text = question.question

        // Extract and bind scannable Scenario Badges
        val badges = ScenarioBadgeExtractor.extract(question.question, question.category)
        binding.chipGroupScenarioBadges.visibility = View.VISIBLE
        binding.chipBadgeLocation.text = badges.location
        binding.chipBadgeTime.text = badges.timeWindow
        binding.chipBadgeHazard.text = badges.hazardLabel

        binding.tvChoiceTextA.text = question.options["A"].orEmpty()
        binding.tvChoiceTextB.text = question.options["B"].orEmpty()
        binding.tvChoiceTextC.text = question.options["C"].orEmpty()
        binding.tvChoiceTextD.text = question.options["D"].orEmpty()

        resetChoiceCardStyles()

        binding.layoutChoiceCards.visibility = View.VISIBLE
        binding.btnNextQuestion.visibility = View.GONE
        binding.btnAskMoreQuestions.visibility = View.GONE
    }

    private fun onChoiceSelected(answer: String) {
        val question = viewModel.getCurrentQuestion() ?: return
        if (viewModel.selectedAnswer != null) return

        val isCorrect = viewModel.selectAnswer(answer)
        styleChoiceCardsAfterAnswer(answer, question.correctAnswer)

        binding.btnNextQuestion.visibility = View.VISIBLE
        binding.btnNextQuestion.text = if (viewModel.isFinished()) "View Results →" else "Next Question →"

        showExplanationBottomSheet(
            isCorrect = isCorrect,
            question = question
        )
    }

    private fun choiceCardTriples(): List<Triple<String, MaterialCardView, TextView>> = listOf(
        Triple("A", binding.cardChoiceA, binding.tvChoiceBadgeA),
        Triple("B", binding.cardChoiceB, binding.tvChoiceBadgeB),
        Triple("C", binding.cardChoiceC, binding.tvChoiceBadgeC),
        Triple("D", binding.cardChoiceD, binding.tvChoiceBadgeD)
    )

    private fun resetChoiceCardStyles() {
        val ctx = requireContext()
        val defaultStroke = ContextCompat.getColor(ctx, R.color.divider_line)
        val defaultBg = ContextCompat.getColor(ctx, R.color.card_surface)
        val primary = ContextCompat.getColor(ctx, R.color.climate_green_primary)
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
        val ctx = requireContext()
        val green = ContextCompat.getColor(ctx, R.color.score_green)
        val greenBg = ContextCompat.getColor(ctx, R.color.score_green_container)
        val red = ContextCompat.getColor(ctx, R.color.score_red)
        val redBg = ContextCompat.getColor(ctx, R.color.score_red_container)
        val stroke2dp = (2 * resources.displayMetrics.density).toInt()

        for ((id, card, badge) in choiceCardTriples()) {
            card.isEnabled = false
            when {
                id == correctAnswer -> {
                    card.strokeWidth = stroke2dp
                    card.strokeColor = green
                    card.setCardBackgroundColor(greenBg)
                    ViewCompat.setBackgroundTintList(badge, ColorStateList.valueOf(green))
                }
                id == selectedAnswer -> {
                    card.strokeWidth = stroke2dp
                    card.strokeColor = red
                    card.setCardBackgroundColor(redBg)
                    ViewCompat.setBackgroundTintList(badge, ColorStateList.valueOf(red))
                }
            }
        }
    }

    private fun showExplanationBottomSheet(isCorrect: Boolean, question: QuizUiQuestion) {
        val ctx = requireContext()
        val dialog = BottomSheetDialog(ctx)
        val sheetBinding = DialogExplanationBottomSheetBinding.inflate(layoutInflater)

        val (statusText, statusColorRes, statusBgRes) = if (isCorrect) {
            Triple("✓ Correct!", R.color.score_green, R.color.score_green_container)
        } else {
            Triple("✕ Incorrect", R.color.score_red, R.color.score_red_container)
        }
        sheetBinding.tvExplanationStatus.text = statusText
        sheetBinding.tvExplanationStatus.setTextColor(ContextCompat.getColor(ctx, statusColorRes))
        ViewCompat.setBackgroundTintList(
            sheetBinding.tvExplanationStatus,
            ColorStateList.valueOf(ContextCompat.getColor(ctx, statusBgRes))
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
                val intent = Intent(ctx, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(MainActivity.EXTRA_TARGET_TAB, R.id.navigation_learning)
                    putExtra(MainActivity.EXTRA_RECOMMENDED_UNIT_ID, linkedUnitId)
                }
                startActivity(intent)
            }
        } else {
            sheetBinding.btnExplanationReadLesson.visibility = View.GONE
        }

        dialog.setContentView(sheetBinding.root)
        dialog.show()
    }

    private fun advanceAfterAnswer() {
        if (viewModel.isFinished()) {
            finishQuiz(showToast = true)
        } else if (viewModel.nextQuestion()) {
            displayQuestion()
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
            updateHistoryButtonLabel()
        }

        binding.tvProgress.text = "Quiz Completed!"
        binding.tvQuestion.text = "Your Score: ${viewModel.score} / 3"

        binding.chipGroupScenarioBadges.visibility = View.GONE
        binding.layoutChoiceCards.visibility = View.GONE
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

    private fun updateHistoryButtonLabel() {
        if (_binding == null) return
        val count = quizHistoryRepository.getHistory().size
        binding.btnViewQuizHistory.text = if (count > 0) {
            "View Quiz History ($count)"
        } else {
            "View Quiz History"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
