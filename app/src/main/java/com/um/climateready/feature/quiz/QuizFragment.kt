package com.um.climateready.feature.quiz

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.um.climateready.core.database.AssetDataManager
import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.core.util.AiApiPreferences
import com.um.climateready.data.repository.EnvironmentRepository
import com.um.climateready.data.repository.QuizHistoryRepository
import com.um.climateready.databinding.FragmentQuizBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Dual-Mode Module 3 Hub:
 * - Mode 1: AI Real-Time Weather Quiz (3 AI Generated + 5 Bank = 8 Questions, safe fallback)
 * - Mode 2: Custom Extra Practice (100% Offline Bank with Quantity & Theme validation)
 */
class QuizFragment : Fragment() {

    private var _binding: FragmentQuizBinding? = null
    private val binding get() = _binding!!

    private lateinit var environmentRepository: EnvironmentRepository
    private lateinit var quizHistoryRepository: QuizHistoryRepository
    private var currentEnvStatus: EnvironmentalStatus? = null
    private var selectedPracticeQuantity: Int = 5

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuizBinding.inflate(inflater, container, false)
        environmentRepository = EnvironmentRepository(requireContext())
        quizHistoryRepository = QuizHistoryRepository(requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        renderEnvironmentalStatus(environmentRepository.fetchEnvironmentalStatus())
        refreshLiveWeather()
        updateHistoryButtonLabel()

        binding.btnRefreshLiveWeather.setOnClickListener {
            refreshLiveWeather(showToast = true)
        }

        // Mode 1: Standard AI Quiz (3 Live AI + 5 Question Bank = 8 Questions)
        binding.btnStartAiQuiz.setOnClickListener {
            launchAiWeatherQuiz()
        }

        // Mode 2: Custom Extra Practice (100% Offline Bank)
        setupCustomPracticeControls()

        binding.btnViewQuizHistory.setOnClickListener {
            startActivity(Intent(requireContext(), QuizHistoryActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        updateHistoryButtonLabel()
    }

    private fun setupCustomPracticeControls() {
        binding.chipQty1.setOnClickListener { onQuantitySelected(1) }
        binding.chipQty3.setOnClickListener { onQuantitySelected(3) }
        binding.chipQty5.setOnClickListener { onQuantitySelected(5) }
        binding.chipQty8.setOnClickListener { onQuantitySelected(8) }
        binding.chipQty10.setOnClickListener { onQuantitySelected(10) }

        val checkListener = android.widget.CompoundButton.OnCheckedChangeListener { _, _ ->
            validateCustomPracticeUI()
        }
        binding.cbThemeRain.setOnCheckedChangeListener(checkListener)
        binding.cbThemeHeat.setOnCheckedChangeListener(checkListener)
        binding.cbThemeHaze.setOnCheckedChangeListener(checkListener)

        binding.btnStartCustomPractice.setOnClickListener {
            launchCustomPractice()
        }

        validateCustomPracticeUI()
    }

    private fun onQuantitySelected(qty: Int) {
        selectedPracticeQuantity = qty
        validateCustomPracticeUI()
    }

    private fun getSelectedThemes(): Set<String> {
        val themes = mutableSetOf<String>()
        if (binding.cbThemeRain.isChecked) themes.add(EnvironmentRepository.CATEGORY_HEAVY_RAIN)
        if (binding.cbThemeHeat.isChecked) themes.add(EnvironmentRepository.CATEGORY_EXTREME_HEAT)
        if (binding.cbThemeHaze.isChecked) themes.add(EnvironmentRepository.CATEGORY_HAZE)
        return themes
    }

    private fun validateCustomPracticeUI(): Boolean {
        val validation = ScenarioQuizViewModel.validateCustomPractice(
            selectedThemes = getSelectedThemes(),
            quantity = selectedPracticeQuantity
        )
        binding.btnStartCustomPractice.isEnabled = validation.isValid
        binding.btnStartCustomPractice.text = "Start Practice ($selectedPracticeQuantity Question${if (selectedPracticeQuantity == 1) "" else "s"})"

        if (!validation.isValid) {
            binding.tvValidationError.visibility = View.VISIBLE
            binding.tvValidationError.text = validation.errorMessage
        } else {
            binding.tvValidationError.visibility = View.GONE
        }
        return validation.isValid
    }

    private fun launchAiWeatherQuiz() {
        val bank = AssetDataManager.getInstance(requireContext()).scenarioQuestions
        if (bank.size < ScenarioQuizViewModel.AI_QUIZ_TOTAL) {
            Toast.makeText(requireContext(), "Not enough scenario questions.", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnStartAiQuiz.isEnabled = false
        val originalText = binding.btnStartAiQuiz.text
        binding.btnStartAiQuiz.text = "Generating 3 AI + 5 Bank questions..."

        val effectiveKey = AiApiPreferences.getEffectiveApiKey(requireContext())
        val aiClient = AiQuestionClient(effectiveKey)
        val questionProvider = QuizQuestionProvider { scenario ->
            aiClient.generateQuestion(scenario, AiApiPreferences.DEFAULT_MODEL)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val (mergedQuestions, latestEnv) = withContext(Dispatchers.IO) {
                    val env = environmentRepository.fetchLiveFromNetwork()
                    val (aiSeeds, bankItems) = ScenarioQuizViewModel.selectAiQuizBankSplit(
                        bank = bank,
                        dominantHazard = env.dominantHazardCategory
                    )

                    val liveSummary = env.readingValue
                    val liveHazard = env.dominantHazardCategory

                    val aiQuestions = aiSeeds.map { seed ->
                        async(Dispatchers.IO) {
                            val fallback = ScenarioQuizViewModel.toUiQuestion(seed, isAiGenerated = false)
                            val prompt =
                                "Current UM / Petaling Jaya live weather: ${env.weatherCondition}, $liveSummary. " +
                                    "12h prediction: ${env.forecastSummary}. " +
                                    "STRICTLY use category=\"${seed.category}\" and a matching relatedLearningUnitId. " +
                                    "Reference campus scenario: ${seed.scenario}"

                            val generated = questionProvider.getQuestion(
                                scenario = prompt,
                                fallback = fallback
                            )
                            if (generated.category == seed.category) {
                                generated.copy(
                                    questionType = seed.questionType,
                                    imageAsset = "",
                                    isAiGenerated = (generated.question != fallback.question)
                                )
                            } else {
                                fallback
                            }
                        }
                    }.awaitAll()

                    val offlineQuestions = bankItems.map {
                        ScenarioQuizViewModel.toUiQuestion(it, isAiGenerated = false)
                    }

                    (aiQuestions + offlineQuestions) to env
                }

                if (_binding != null) {
                    renderEnvironmentalStatus(latestEnv)
                    val aiCount = mergedQuestions.count { it.isAiGenerated }
                    val bankCount = mergedQuestions.size - aiCount
                    val statusToast = if (aiCount > 0) {
                        "✓ Live AI active (${AiApiPreferences.DEFAULT_MODEL}): $aiCount AI + $bankCount Bank"
                    } else {
                        val reason = aiClient.lastError ?: "Offline fallback"
                        "⚠️ AI unavailable ($reason) — loaded $bankCount offline Bank questions"
                    }
                    Toast.makeText(requireContext(), statusToast, Toast.LENGTH_LONG).show()

                    QuizSessionStore.sessionTitle = "AI Real-Time Weather Quiz"
                    QuizSessionStore.weatherSnapshot = "${latestEnv.weatherIcon} ${latestEnv.weatherCondition} • ${latestEnv.readingValue}"
                    QuizSessionStore.hazardFocus = EnvironmentRepository.hazardDisplayName(latestEnv.dominantHazardCategory)
                    QuizSessionStore.questions = mergedQuestions

                    startActivity(Intent(requireContext(), ScenarioQuizActivity::class.java))
                }
            } finally {
                _binding?.btnStartAiQuiz?.apply {
                    isEnabled = true
                    text = originalText
                }
            }
        }
    }

    private fun launchCustomPractice() {
        if (!validateCustomPracticeUI()) return

        val themes = getSelectedThemes()
        val bank = AssetDataManager.getInstance(requireContext()).scenarioQuestions
        val selected = ScenarioQuizViewModel.selectCustomPracticeQuestions(
            bank = bank,
            selectedThemes = themes,
            quantity = selectedPracticeQuantity
        )

        if (selected.isEmpty()) {
            Toast.makeText(requireContext(), "No matching offline questions found.", Toast.LENGTH_SHORT).show()
            return
        }

        val env = currentEnvStatus ?: environmentRepository.fetchEnvironmentalStatus()
        QuizSessionStore.sessionTitle = "Custom Practice (${selected.size} Qs)"
        QuizSessionStore.weatherSnapshot = "Offline Question Bank • ${env.weatherIcon} ${env.weatherCondition}"
        QuizSessionStore.hazardFocus = themes.joinToString(", ") { EnvironmentRepository.hazardDisplayName(it) }
        QuizSessionStore.questions = selected.map { ScenarioQuizViewModel.toUiQuestion(it, isAiGenerated = false) }

        startActivity(Intent(requireContext(), ScenarioQuizActivity::class.java))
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
        binding.tvQuizFocus.text = "Live Focus: $focusLabel"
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
