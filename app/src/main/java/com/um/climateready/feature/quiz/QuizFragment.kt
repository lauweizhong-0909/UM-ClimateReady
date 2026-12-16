package com.um.climateready.feature.quiz

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.CompoundButton
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.um.climateready.R
import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.data.repository.EnvironmentRepository
import com.um.climateready.databinding.FragmentQuizBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Dual-Mode Module 3 Hub backed by [QuizHubViewModel]:
 * - Mode 1: AI Real-Time Weather Quiz (3 AI Generated + 5 Bank = 8 Questions, 1-hour cooldown)
 * - Mode 2: Custom Extra Practice (100% Offline Bank with Quantity & Theme validation)
 */
class QuizFragment : Fragment() {

    private var _binding: FragmentQuizBinding? = null
    private val binding get() = _binding!!

    private val viewModel: QuizHubViewModel by viewModels()
    private var cooldownTickerJob: Job? = null
    private var isUpdatingQuantityInput = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuizBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel.envStatus.observe(viewLifecycleOwner) { status ->
            renderEnvironmentalStatus(status)
        }
        viewModel.historyCount.observe(viewLifecycleOwner) { count ->
            binding.btnViewQuizHistory.text = if (count > 0) {
                getString(R.string.quiz_btn_history_count, count)
            } else {
                getString(R.string.quiz_btn_history_empty)
            }
        }

        refreshLiveWeather()
        startCooldownTicker()

        binding.btnRefreshLiveWeather.setOnClickListener {
            refreshLiveWeather(showToast = true)
        }
        binding.btnStartAiQuiz.setOnClickListener {
            launchAiWeatherQuiz()
        }
        setupCustomPracticeControls()

        binding.btnViewQuizHistory.setOnClickListener {
            startActivity(Intent(requireContext(), QuizHistoryActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshHistoryCount()
        updateCooldownStatusUi()
    }

    private fun setupCustomPracticeControls() {
        val initialQty = viewModel.selectedPracticeQuantity.coerceIn(
            ScenarioQuizViewModel.MIN_PRACTICE_QUESTIONS,
            ScenarioQuizViewModel.MAX_PRACTICE_QUESTIONS
        )
        viewModel.selectedPracticeQuantity = initialQty
        setQuantityTextSilently(initialQty)

        binding.btnQtyMinus.setOnClickListener {
            val current = viewModel.selectedPracticeQuantity.coerceIn(
                ScenarioQuizViewModel.MIN_PRACTICE_QUESTIONS,
                ScenarioQuizViewModel.MAX_PRACTICE_QUESTIONS
            )
            val next = (current - 1).coerceAtLeast(ScenarioQuizViewModel.MIN_PRACTICE_QUESTIONS)
            viewModel.selectedPracticeQuantity = next
            setQuantityTextSilently(next)
            validateCustomPracticeUI()
        }

        binding.btnQtyPlus.setOnClickListener {
            val current = viewModel.selectedPracticeQuantity.coerceAtLeast(ScenarioQuizViewModel.MIN_PRACTICE_QUESTIONS)
            val next = (current + 1).coerceAtMost(ScenarioQuizViewModel.MAX_PRACTICE_QUESTIONS)
            viewModel.selectedPracticeQuantity = next
            setQuantityTextSilently(next)
            validateCustomPracticeUI()
        }

        binding.etPracticeQuantity.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                if (isUpdatingQuantityInput) return
                val raw = s?.toString()?.trim().orEmpty()
                val parsed = raw.toIntOrNull() ?: 0
                if (parsed > ScenarioQuizViewModel.MAX_PRACTICE_QUESTIONS) {
                    viewModel.selectedPracticeQuantity = ScenarioQuizViewModel.MAX_PRACTICE_QUESTIONS
                    setQuantityTextSilently(ScenarioQuizViewModel.MAX_PRACTICE_QUESTIONS)
                } else {
                    viewModel.selectedPracticeQuantity = parsed
                }
                validateCustomPracticeUI()
            }
        })

        fun clampMinimumIfNeeded() {
            if (viewModel.selectedPracticeQuantity < ScenarioQuizViewModel.MIN_PRACTICE_QUESTIONS) {
                viewModel.selectedPracticeQuantity = ScenarioQuizViewModel.MIN_PRACTICE_QUESTIONS
                setQuantityTextSilently(ScenarioQuizViewModel.MIN_PRACTICE_QUESTIONS)
                validateCustomPracticeUI()
            }
        }

        binding.etPracticeQuantity.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) clampMinimumIfNeeded()
        }
        binding.etPracticeQuantity.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                clampMinimumIfNeeded()
                binding.etPracticeQuantity.clearFocus()
            }
            false
        }

        val checkListener = CompoundButton.OnCheckedChangeListener { _, _ ->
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

    private fun setQuantityTextSilently(value: Int) {
        isUpdatingQuantityInput = true
        val text = value.toString()
        binding.etPracticeQuantity.setText(text)
        binding.etPracticeQuantity.setSelection(text.length)
        isUpdatingQuantityInput = false
    }

    private fun getSelectedThemes(): Set<String> {
        val themes = mutableSetOf<String>()
        if (binding.cbThemeRain.isChecked) themes.add(EnvironmentRepository.CATEGORY_HEAVY_RAIN)
        if (binding.cbThemeHeat.isChecked) themes.add(EnvironmentRepository.CATEGORY_EXTREME_HEAT)
        if (binding.cbThemeHaze.isChecked) themes.add(EnvironmentRepository.CATEGORY_HAZE)
        return themes
    }

    private fun validateCustomPracticeUI(): Boolean {
        val themes = getSelectedThemes()
        val qty = viewModel.selectedPracticeQuantity
        val minQty = ScenarioQuizViewModel.MIN_PRACTICE_QUESTIONS
        val maxQty = ScenarioQuizViewModel.MAX_PRACTICE_QUESTIONS

        binding.tvPracticeMaxHint.text = "$minQty–$maxQty questions"
        binding.btnQtyMinus.isEnabled = qty > minQty
        binding.btnQtyPlus.isEnabled = themes.isNotEmpty() && qty < maxQty

        val validation = ScenarioQuizViewModel.validateCustomPractice(
            selectedThemes = themes,
            quantity = qty,
            maxAvailable = maxQty
        )
        binding.btnStartCustomPractice.isEnabled = validation.isValid
        binding.btnStartCustomPractice.text = getString(
            R.string.quiz_btn_start_practice_plural,
            qty.coerceAtLeast(0)
        )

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
        b.tvAiCooldownStatus.text = when (val state = viewModel.getCooldownUiState()) {
            is AiCooldownUiState.Generating -> getString(R.string.quiz_ai_cooldown_generating)
            is AiCooldownUiState.Active -> getString(
                R.string.quiz_ai_cooldown_active_format,
                state.countdownText,
                state.themeLabel
            )
            is AiCooldownUiState.Ready -> getString(R.string.quiz_ai_cooldown_ready)
        }
    }

    private fun launchAiWeatherQuiz() {
        val bank = viewModel.getQuestionBank()
        if (bank.size < ScenarioQuizViewModel.AI_QUIZ_TOTAL) {
            Snackbar.make(binding.root, "Not enough scenario questions.", Snackbar.LENGTH_SHORT).show()
            return
        }

        binding.btnStartAiQuiz.isEnabled = false
        val originalText = binding.btnStartAiQuiz.text
        binding.btnStartAiQuiz.text = if (viewModel.isCooldownActive()) {
            getString(R.string.quiz_btn_preparing_cached)
        } else {
            getString(R.string.quiz_btn_preparing_live)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val prepared = viewModel.prepareAiQuizSession()
                val aiResult = prepared.aiResult
                val mergedQuestions = prepared.mergedQuestions

                if (_binding != null) {
                    updateCooldownStatusUi()
                    val aiCount = mergedQuestions.count { it.isAiGenerated }
                    val bankCount = mergedQuestions.size - aiCount
                    val statusBanner = when {
                        aiResult.fromCache -> {
                            val remaining = viewModel.getFormattedRemainingCooldown()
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

                    QuizSessionStore.sessionTitle = "AI Real-Time Weather Quiz"
                    QuizSessionStore.weatherSnapshot = aiResult.weatherSnapshot
                    QuizSessionStore.hazardFocus = if (prepared.focusCategory == EnvironmentRepository.CATEGORY_ALL) {
                        "All Themes"
                    } else {
                        EnvironmentRepository.hazardDisplayName(prepared.focusCategory)
                    }
                    QuizSessionStore.questions = mergedQuestions

                    val sessionIntent = Intent(requireContext(), ScenarioQuizActivity::class.java).apply {
                        putExtra(ScenarioQuizActivity.EXTRA_SESSION_STATUS_BANNER, statusBanner)
                    }
                    startActivity(sessionIntent)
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
        val selected = ScenarioQuizViewModel.selectCustomPracticeQuestions(
            bank = viewModel.getQuestionBank(),
            selectedThemes = themes,
            quantity = viewModel.selectedPracticeQuantity
        )

        if (selected.isEmpty()) {
            Snackbar.make(binding.root, "No matching offline questions found.", Snackbar.LENGTH_SHORT).show()
            return
        }

        val env = viewModel.envStatus.value
        val weatherLabel = if (env != null) "${env.weatherIcon} ${env.weatherCondition}" else "Offline"
        QuizSessionStore.sessionTitle = "Custom Practice (${selected.size} Qs)"
        QuizSessionStore.weatherSnapshot = "Offline Question Bank • $weatherLabel"
        QuizSessionStore.hazardFocus = themes.joinToString(", ") { EnvironmentRepository.hazardDisplayName(it) }
        QuizSessionStore.questions = selected.map { ScenarioQuizViewModel.toUiQuestion(it, isAiGenerated = false) }

        startActivity(Intent(requireContext(), ScenarioQuizActivity::class.java))
    }

    private fun refreshLiveWeather(showToast: Boolean = false) {
        binding.btnRefreshLiveWeather.isEnabled = false
        viewModel.refreshLiveWeather { liveStatus ->
            val b = _binding ?: return@refreshLiveWeather
            if (!isAdded) return@refreshLiveWeather
            b.btnRefreshLiveWeather.isEnabled = true
            if (showToast) {
                val msg = if (liveStatus.statusBadge == DataSourceStatus.LIVE) {
                    "Updated live weather for ${liveStatus.locationLabel}."
                } else {
                    "Offline: using cached weather for ${liveStatus.locationLabel}."
                }
                Snackbar.make(b.root, msg, Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    private fun renderEnvironmentalStatus(status: EnvironmentalStatus) {
        val badgePrefix = when (status.statusBadge) {
            DataSourceStatus.LIVE -> "LIVE"
            DataSourceStatus.CACHED -> "CACHED"
            DataSourceStatus.UNAVAILABLE -> "UNAVAILABLE"
        }
        binding.tvQuizEnvBadge.text = getString(R.string.home_status_badge_format, badgePrefix, status.locationLabel)
        binding.tvQuizEnvSummary.text = "${status.weatherIcon} ${status.weatherCondition} • ${status.readingValue}"

        binding.tvQuizTemp.text = status.temperatureC?.let {
            getString(R.string.quiz_temp_format, it)
        } ?: getString(R.string.quiz_temp_na)
        binding.tvQuizHumidity.text = status.humidityPercent?.let {
            getString(R.string.quiz_humidity_format, it)
        } ?: getString(R.string.quiz_humidity_na)
        binding.tvQuizRain.text = status.rainMm?.let {
            getString(R.string.quiz_rain_format, it)
        } ?: getString(R.string.quiz_rain_na)
        binding.tvQuizAirQuality.text = status.pm25?.let {
            getString(R.string.quiz_pm25_format, it)
        } ?: status.windKmh?.let {
            getString(R.string.quiz_wind_format, it)
        } ?: getString(R.string.quiz_pm25_na)

        val forecast = status.hourlyForecast.ifEmpty { EnvironmentRepository.buildDefaultForecast() }
        binding.tvQuizForecastSummary.text = status.forecastSummary.ifBlank {
            EnvironmentRepository.buildForecastSummary(forecast)
        }
        binding.weatherForecastChart.setForecast(forecast)

        val focusLabel = EnvironmentRepository.hazardDisplayName(status.dominantHazardCategory)
        binding.tvQuizFocus.text = getString(R.string.quiz_focus_format, focusLabel)
    }

    override fun onDestroyView() {
        cooldownTickerJob?.cancel()
        cooldownTickerJob = null
        super.onDestroyView()
        _binding = null
    }
}
