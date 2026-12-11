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
import com.um.climateready.data.repository.AiQuizCacheRepository
import com.um.climateready.data.repository.EnvironmentRepository
import com.um.climateready.data.repository.QuizHistoryRepository
import com.um.climateready.databinding.FragmentQuizBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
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
    private var cooldownTickerJob: Job? = null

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
        startCooldownTicker()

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
        updateCooldownStatusUi()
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

    private fun startCooldownTicker() {
        cooldownTickerJob?.cancel()
        cooldownTickerJob = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                updateCooldownStatusUi()
                delay(1000L)
            }
        }
    }

    private fun updateCooldownStatusUi() {
        val b = _binding ?: return
        val ctx = context ?: return
        val cached = AiQuizCacheRepository.getCachedBatch(ctx)
        val remainingMs = AiQuizCacheRepository.getRemainingCooldownMillis(ctx)
        when {
            AiQuizCacheRepository.isCurrentlyGenerating() && remainingMs <= 0L -> {
                b.tvAiCooldownStatus.text = "✨ Auto-generating 3 live AI questions for this hour..."
            }
            remainingMs > 0L && cached != null -> {
                val themeLabel = EnvironmentRepository.hazardDisplayName(cached.hazardCategory)
                val countdown = AiQuizCacheRepository.formatCooldownRemaining(remainingMs)
                b.tvAiCooldownStatus.text =
                    "⏱️ Next AI regeneration in $countdown • Reusing 3 $themeLabel AI + 5 fresh Bank"
            }
            else -> {
                b.tvAiCooldownStatus.text =
                    "✨ Ready to generate 3 live AI questions (1-hour cooldown applies)"
            }
        }
    }

    private fun launchAiWeatherQuiz() {
        val bank = AssetDataManager.getInstance(requireContext()).scenarioQuestions
        if (bank.size < ScenarioQuizViewModel.AI_QUIZ_TOTAL) {
            Toast.makeText(requireContext(), "Not enough scenario questions.", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnStartAiQuiz.isEnabled = false
        val originalText = binding.btnStartAiQuiz.text
        val isCooldownActive = AiQuizCacheRepository.getRemainingCooldownMillis(requireContext()) > 0L
        binding.btnStartAiQuiz.text = if (isCooldownActive) {
            "Preparing 3 cached AI + 5 fresh Bank..."
        } else {
            "Preparing 3 AI + 5 fresh Bank..."
        }

        val usedSnapshot = QuizSessionStore.usedAiQuizBankIds.toSet()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val aiResult = AiQuizCacheRepository.getOrGenerateAiThree(requireContext())
                val focusCategory = aiResult.hazardCategory
                val freshBank = withContext(Dispatchers.Default) {
                    ScenarioQuizViewModel.selectFreshBankQuestions(
                        bank = bank,
                        focusCategory = focusCategory,
                        recentlyUsedIds = usedSnapshot,
                        count = ScenarioQuizViewModel.AI_BANK_COUNT
                    )
                }

                // Reset wrap-around tracking for this category when all category items have been seen
                if (freshBank.any { it.id in QuizSessionStore.usedAiQuizBankIds }) {
                    val categoryIds = bank.filter { it.category == focusCategory }.map { it.id }.toSet()
                    QuizSessionStore.usedAiQuizBankIds.removeAll(categoryIds)
                }
                QuizSessionStore.usedAiQuizBankIds.addAll(freshBank.map { it.id })

                val offlineQuestions = freshBank.map {
                    ScenarioQuizViewModel.toUiQuestion(it, isAiGenerated = false)
                }
                val mergedQuestions = aiResult.questions + offlineQuestions

                if (_binding != null) {
                    updateCooldownStatusUi()
                    val aiCount = mergedQuestions.count { it.isAiGenerated }
                    val bankCount = mergedQuestions.size - aiCount
                    val statusToast = when {
                        aiResult.fromCache -> {
                            val remaining = AiQuizCacheRepository.formatCooldownRemaining(
                                AiQuizCacheRepository.getRemainingCooldownMillis(requireContext())
                            )
                            "⏱️ Reusing this hour's $aiCount AI + $bankCount fresh Bank (regenerate in $remaining)"
                        }
                        aiResult.generatedNow -> {
                            "✓ Live AI active: $aiCount AI + $bankCount fresh Bank (1-hour cooldown started)"
                        }
                        else -> {
                            val reason = aiResult.failureReason ?: "Offline fallback"
                            "⚠️ AI unavailable ($reason) — loaded $bankCount offline Bank questions"
                        }
                    }
                    Toast.makeText(requireContext(), statusToast, Toast.LENGTH_LONG).show()

                    QuizSessionStore.sessionTitle = "AI Real-Time Weather Quiz"
                    QuizSessionStore.weatherSnapshot = aiResult.weatherSnapshot
                    QuizSessionStore.hazardFocus = EnvironmentRepository.hazardDisplayName(focusCategory)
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
        cooldownTickerJob?.cancel()
        cooldownTickerJob = null
        super.onDestroyView()
        _binding = null
    }
}
