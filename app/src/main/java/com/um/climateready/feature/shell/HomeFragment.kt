package com.um.climateready.feature.shell

import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Resources
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.um.climateready.MainActivity
import com.um.climateready.R
import com.um.climateready.core.model.DataSourceStatus
import com.um.climateready.core.model.EnvironmentalStatus
import com.um.climateready.core.notification.WeatherAlertScheduler
import com.um.climateready.core.notification.WeatherNotificationHelper
import com.um.climateready.core.util.AiApiPreferences
import com.um.climateready.core.util.DeviceAreaLocation
import com.um.climateready.core.util.DeviceLocationProvider
import com.um.climateready.core.util.FontScalePreferences
import com.um.climateready.core.util.ResultColorMapper
import com.um.climateready.core.util.ThemePreferences
import com.um.climateready.databinding.DialogHomeSettingsBinding
import com.um.climateready.databinding.FragmentHomeBinding
import com.um.climateready.feature.assessment.AssessmentActivity
import com.um.climateready.feature.quiz.AiQuestionClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnViewLessons.setOnClickListener {
            (activity as? MainActivity)?.switchTab(R.id.navigation_learning)
        }
        binding.cardActionQuiz.setOnClickListener {
            (activity as? MainActivity)?.switchTab(R.id.navigation_quiz)
        }
        binding.cardActionExplorer.setOnClickListener {
            (activity as? MainActivity)?.switchTab(R.id.navigation_explorer)
        }
        binding.cardActionResources.setOnClickListener {
            (activity as? MainActivity)?.switchTab(R.id.navigation_resources)
        }
        binding.cardEnvStatus.setOnClickListener {
            (activity as? MainActivity)?.switchTab(R.id.navigation_quiz)
        }
        binding.cardAssessment.setOnClickListener {
            openAssessmentHub()
        }
        binding.btnHomeSettings.setOnClickListener {
            showThemeSettingsDialog()
        }

        viewModel.dashboardState.observe(viewLifecycleOwner) { state ->
            renderDashboardState(state)
        }
        viewModel.refreshDashboard()
    }

    private fun formatAreaStatus(area: DeviceAreaLocation): String {
        val sourceLabel = if (area.isFromDevice) {
            getString(R.string.settings_location_source_device)
        } else {
            getString(R.string.settings_location_source_default)
        }
        return getString(R.string.settings_location_area_format, area.areaLabel, sourceLabel)
    }

    private fun showThemeSettingsDialog() {
        val ctx = requireContext()
        val dialogBinding = DialogHomeSettingsBinding.inflate(layoutInflater)

        when (ThemePreferences.getSavedMode(ctx)) {
            ThemePreferences.MODE_LIGHT -> dialogBinding.toggleSettingsTheme.check(dialogBinding.btnThemeLight.id)
            ThemePreferences.MODE_DARK -> dialogBinding.toggleSettingsTheme.check(dialogBinding.btnThemeDark.id)
            else -> dialogBinding.toggleSettingsTheme.check(dialogBinding.btnThemeSystem.id)
        }

        val previousFontMode = FontScalePreferences.getSavedMode(ctx)
        val osSystemFontScale = Resources.getSystem().configuration.fontScale.coerceAtLeast(0.85f)
        fun updateFontSliderLabels(index: Int) {
            val activeColor = ContextCompat.getColor(ctx, R.color.text_primary)
            val inactiveColor = ContextCompat.getColor(ctx, R.color.text_secondary)
            dialogBinding.tvSettingsFontSizeValue.text = when (index) {
                1 -> getString(R.string.settings_font_normal)
                2 -> getString(R.string.settings_font_large)
                3 -> getString(R.string.settings_font_extra_large)
                else -> getString(R.string.settings_font_system)
            }
            dialogBinding.tvFontStopSystem.setTextColor(if (index == 0) activeColor else inactiveColor)
            dialogBinding.tvFontStopNormal.setTextColor(if (index == 1) activeColor else inactiveColor)
            dialogBinding.tvFontStopLarge.setTextColor(if (index == 2) activeColor else inactiveColor)
            dialogBinding.tvFontStopExtraLarge.setTextColor(if (index == 3) activeColor else inactiveColor)

            val previewMode = FontScalePreferences.sliderIndexToMode(index)
            val previewScale = FontScalePreferences.resolveFontScale(previewMode, osSystemFontScale)
            dialogBinding.tvFontLivePreview.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f * previewScale)
        }

        val initialFontIdx = FontScalePreferences.modeToSliderIndex(previousFontMode)
        dialogBinding.sliderSettingsFontSize.value = initialFontIdx.toFloat()
        updateFontSliderLabels(initialFontIdx)
        dialogBinding.sliderSettingsFontSize.addOnChangeListener { _, value, _ ->
            updateFontSliderLabels(value.roundToInt())
        }
        dialogBinding.tvFontStopSystem.setOnClickListener { dialogBinding.sliderSettingsFontSize.value = 0f }
        dialogBinding.tvFontStopNormal.setOnClickListener { dialogBinding.sliderSettingsFontSize.value = 1f }
        dialogBinding.tvFontStopLarge.setOnClickListener { dialogBinding.sliderSettingsFontSize.value = 2f }
        dialogBinding.tvFontStopExtraLarge.setOnClickListener { dialogBinding.sliderSettingsFontSize.value = 3f }

        val savedUserKey = AiApiPreferences.getUserEnteredKey(ctx)
        dialogBinding.etSettingsApiKey.setText(savedUserKey)
        dialogBinding.tvApiKeyStatus.text = when {
            savedUserKey.isNotBlank() -> getString(R.string.settings_api_status_custom)
            AiApiPreferences.hasApiKey(ctx) -> getString(R.string.settings_api_status_buildconfig)
            else -> getString(R.string.settings_api_status_none)
        }

        dialogBinding.tvSettingsLocationStatus.text =
            formatAreaStatus(DeviceLocationProvider.getSavedOrDefaultLocation(ctx))
        dialogBinding.switchWeatherAlerts.isChecked = WeatherNotificationHelper.isAlertsEnabled(ctx)

        dialogBinding.btnRefreshLocation.setOnClickListener {
            dialogBinding.btnRefreshLocation.isEnabled = false
            dialogBinding.tvSettingsLocationStatus.text = getString(R.string.settings_location_refreshing)
            viewLifecycleOwner.lifecycleScope.launch {
                val updated = viewModel.refreshSavedLocation()
                if (!isAdded || _binding == null) return@launch
                dialogBinding.tvSettingsLocationStatus.text = formatAreaStatus(updated)
                dialogBinding.btnRefreshLocation.isEnabled = true
                viewModel.refreshDashboard()
            }
        }

        dialogBinding.btnTestApiKey.setOnClickListener {
            val entered = dialogBinding.etSettingsApiKey.text?.toString()?.trim().orEmpty()
            val candidateKey = entered.ifBlank { AiApiPreferences.getEffectiveApiKey(ctx) }
            if (candidateKey.isBlank()) {
                dialogBinding.tvApiKeyStatus.text = getString(R.string.settings_api_enter_first)
                dialogBinding.tvApiKeyStatus.setTextColor(ContextCompat.getColor(ctx, R.color.score_red))
                return@setOnClickListener
            }

            dialogBinding.btnTestApiKey.isEnabled = false
            dialogBinding.tvApiKeyStatus.text = getString(R.string.settings_api_testing)
            dialogBinding.tvApiKeyStatus.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))

            viewLifecycleOwner.lifecycleScope.launch {
                val (ok, msg) = withContext(Dispatchers.IO) {
                    AiQuestionClient(candidateKey).testConnection(AiApiPreferences.DEFAULT_MODEL)
                }
                if (!isAdded || _binding == null) return@launch
                dialogBinding.btnTestApiKey.isEnabled = true
                dialogBinding.tvApiKeyStatus.text = if (ok) "✓ $msg" else "✕ $msg"
                dialogBinding.tvApiKeyStatus.setTextColor(
                    ContextCompat.getColor(ctx, if (ok) R.color.score_green else R.color.score_red)
                )
            }
        }

        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.settings_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.settings_cancel, null)
            .setPositiveButton(R.string.settings_save) { _, _ ->
                val enteredKey = dialogBinding.etSettingsApiKey.text?.toString()?.trim().orEmpty()
                AiApiPreferences.saveUserApiKey(ctx, enteredKey)

                val alertsEnabled = dialogBinding.switchWeatherAlerts.isChecked
                WeatherNotificationHelper.setAlertsEnabled(ctx, alertsEnabled)
                WeatherAlertScheduler.scheduleAll(ctx)

                val selectedMode = when (dialogBinding.toggleSettingsTheme.checkedButtonId) {
                    dialogBinding.btnThemeLight.id -> ThemePreferences.MODE_LIGHT
                    dialogBinding.btnThemeDark.id -> ThemePreferences.MODE_DARK
                    else -> ThemePreferences.MODE_SYSTEM
                }
                ThemePreferences.saveAndApply(ctx, selectedMode)

                val selectedFontMode = FontScalePreferences.sliderIndexToMode(
                    dialogBinding.sliderSettingsFontSize.value.roundToInt()
                )
                if (selectedFontMode != previousFontMode) {
                    FontScalePreferences.saveMode(ctx, selectedFontMode)
                    activity?.recreate()
                }
            }
            .show()
    }

    private fun openAssessmentHub() {
        val intent = Intent(requireContext(), AssessmentActivity::class.java).apply {
            putExtra(AssessmentActivity.EXTRA_INITIAL_MODE, AssessmentActivity.MODE_HUB)
        }
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDashboard()
    }

    private fun renderDashboardState(state: HomeDashboardState) {
        if (_binding == null) return

        bindEnvironmentalBanner(state.envStatus)

        val totalCount = state.totalUnits
        val completedCount = state.completedUnits
        binding.progressLearning.max = totalCount
        binding.progressLearning.progress = completedCount
        binding.tvLearningProgressText.text = getString(
            R.string.home_learning_progress_format,
            completedCount,
            totalCount
        )
        binding.btnViewLessons.text = when {
            completedCount <= 0 -> getString(R.string.home_btn_start_learning)
            completedCount >= totalCount -> getString(R.string.home_btn_review_lessons)
            else -> getString(R.string.home_btn_resume_learning)
        }

        val preAttempt = state.preAttempt
        val postAttempt = state.postAttempt
        val unlockStatus = state.unlockStatus

        when {
            preAttempt != null && postAttempt != null -> {
                val score = postAttempt.totalScore
                binding.tvAssessmentScoreBadge.text = getString(R.string.home_assessment_post_badge_format, score)
                applyScoreBadgeColor(score)

                binding.tvAssessmentDesc.text = getString(
                    R.string.home_assessment_both_done_desc,
                    score
                )
                binding.tvAssessmentUnlockHint.visibility = View.GONE
                binding.btnTakeAssessment.text = getString(R.string.home_btn_open_assessment)
                binding.btnTakeAssessment.setOnClickListener { openAssessmentHub() }
            }

            preAttempt != null && unlockStatus.isUnlocked -> {
                val score = preAttempt.totalScore
                binding.tvAssessmentScoreBadge.text = getString(R.string.home_assessment_pre_badge_format, score)
                applyScoreBadgeColor(score)

                binding.tvAssessmentDesc.text = getString(R.string.home_assessment_unlocked_desc, score)
                binding.tvAssessmentUnlockHint.visibility = View.VISIBLE
                binding.tvAssessmentUnlockHint.text = getString(R.string.home_assessment_unlocked_hint)
                binding.btnTakeAssessment.text = getString(R.string.home_btn_open_assessment)
                binding.btnTakeAssessment.setOnClickListener { openAssessmentHub() }
            }

            preAttempt != null -> {
                val score = preAttempt.totalScore
                binding.tvAssessmentScoreBadge.text = getString(R.string.home_assessment_pre_badge_format, score)
                applyScoreBadgeColor(score)

                binding.tvAssessmentDesc.text = getString(R.string.home_assessment_locked_desc, score)
                binding.tvAssessmentUnlockHint.visibility = View.VISIBLE
                val needed = maxOf(0, unlockStatus.requiredTotal - unlockStatus.completedTotal)
                binding.tvAssessmentUnlockHint.text = getString(R.string.home_assessment_locked_hint, needed)
                binding.btnTakeAssessment.text = getString(R.string.home_btn_open_assessment)
                binding.btnTakeAssessment.setOnClickListener { openAssessmentHub() }
            }

            else -> {
                binding.tvAssessmentScoreBadge.text = getString(R.string.home_assessment_not_assessed)
                binding.tvAssessmentScoreBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                binding.tvAssessmentScoreBadge.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(requireContext(), R.color.divider_line)
                )

                binding.tvAssessmentDesc.text = getString(R.string.home_assessment_card_desc)
                binding.tvAssessmentUnlockHint.visibility = View.GONE
                binding.btnTakeAssessment.text = getString(R.string.home_btn_start_assessment)
                binding.btnTakeAssessment.setOnClickListener { openAssessmentHub() }
            }
        }
    }

    private fun bindEnvironmentalBanner(envStatus: EnvironmentalStatus) {
        val prefix = when (envStatus.statusBadge) {
            DataSourceStatus.LIVE -> "LIVE"
            DataSourceStatus.CACHED -> "CACHED"
            DataSourceStatus.UNAVAILABLE -> "UNAVAILABLE"
        }
        binding.tvStatusBadge.text = getString(R.string.home_status_badge_format, prefix, envStatus.locationLabel)
        binding.tvStatusDesc.text = envStatus.readingValue
    }

    private fun applyScoreBadgeColor(score: Int) {
        val band = ResultColorMapper.mapTotalScore(score)
        val context = requireContext()

        binding.tvAssessmentScoreBadge.setTextColor(ContextCompat.getColor(context, band.textColorRes))
        binding.tvAssessmentScoreBadge.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(context, band.containerColorRes)
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
