package com.um.climateready.feature.explorer

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import com.um.climateready.R
import com.um.climateready.databinding.FragmentExplorerBinding
import com.um.climateready.databinding.ItemExplorerImpactBinding

class ExplorerFragment : Fragment() {

    private var _binding: FragmentExplorerBinding? = null
    private val binding get() = _binding!!

    // Remembers selected scenario & greenhouse step across rotation
    private var selectedScenario = "1.5"
    private var currentStep = 1

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentExplorerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (savedInstanceState != null) {
            selectedScenario = savedInstanceState.getString(KEY_SCENARIO, "1.5") ?: "1.5"
            currentStep = savedInstanceState.getInt(KEY_STEP, 1).coerceIn(1, 6)
        }

        // Interactive 6-Step Greenhouse controls
        binding.btnPrevStep.setOnClickListener {
            if (currentStep > 1) {
                currentStep--
                renderGreenhouseStep()
            }
        }
        binding.btnNextStep.setOnClickListener {
            if (currentStep < ExplorerScenarios.greenhouseSteps.size) {
                currentStep++
            } else {
                currentStep = 1
            }
            renderGreenhouseStep()
        }

        // Warming Scenario chips
        binding.chipScenario15.setOnClickListener { showScenario("1.5") }
        binding.chipScenario20.setOnClickListener { showScenario("2.0") }
        binding.chipScenario30.setOnClickListener { showScenario("3.0") }

        when (selectedScenario) {
            "2.0" -> binding.chipScenario20.isChecked = true
            "3.0" -> binding.chipScenario30.isChecked = true
            else -> binding.chipScenario15.isChecked = true
        }

        renderGreenhouseStep()
        showScenario(selectedScenario)
    }

    private fun renderGreenhouseStep() {
        val steps = ExplorerScenarios.greenhouseSteps
        val step = steps.getOrElse(currentStep - 1) { steps.first() }

        binding.tvStepBadge.text = "Step ${step.stepNumber} / ${steps.size}"
        binding.progressGreenhouseSteps.max = steps.size
        binding.progressGreenhouseSteps.progress = step.stepNumber
        binding.greenhouseDiagram.setStep(step.stepNumber)

        binding.tvStepTitle.text = "${step.stepNumber}. ${step.title}"
        binding.tvStepDescription.text = step.description
        binding.tvStepHighlight.text = "Key Physics: ${step.physicsHighlight}"

        binding.btnPrevStep.isEnabled = currentStep > 1
        binding.btnPrevStep.alpha = if (currentStep > 1) 1f else 0.45f
        binding.btnNextStep.text = if (currentStep >= steps.size) "Restart (Step 1)" else "Next Step"
    }

    private fun showScenario(scenario: String) {
        selectedScenario = scenario
        val details = ExplorerScenarios.detailsFor(scenario)
        val ctx = requireContext()

        val (badgeTextRes, badgeBgRes) = when (details.riskLevel) {
            3 -> R.color.score_red to R.color.score_red_container
            2 -> R.color.score_yellow to R.color.score_yellow_container
            else -> R.color.score_green to R.color.score_green_container
        }

        binding.tvScenarioRiskBadge.text = details.riskBadge
        binding.tvScenarioRiskBadge.setTextColor(ContextCompat.getColor(ctx, badgeTextRes))
        ViewCompat.setBackgroundTintList(
            binding.tvScenarioRiskBadge,
            ColorStateList.valueOf(ContextCompat.getColor(ctx, badgeBgRes))
        )

        binding.tvScenarioHeadline.text = details.title
        binding.tvScenarioUmTakeaway.text = details.umTakeaway
        binding.tvScenarioCitation.text = details.citation

        binding.containerScenarioImpacts.removeAllViews()
        details.impacts.forEach { impact ->
            val cardBinding = ItemExplorerImpactBinding.inflate(
                layoutInflater,
                binding.containerScenarioImpacts,
                false
            )
            cardBinding.tvImpactIcon.text = impact.icon
            cardBinding.tvImpactLabel.text = impact.label
            cardBinding.tvImpactHeadline.text = impact.headline
            cardBinding.tvImpactDetail.text = impact.detail
            cardBinding.tvImpactSeverity.text = "${impact.severityPercent}%"

            val barColorRes = when {
                impact.severityPercent >= 80 -> R.color.score_red
                impact.severityPercent >= 60 -> R.color.score_yellow
                else -> R.color.climate_green_primary
            }
            val barColor = ContextCompat.getColor(ctx, barColorRes)
            cardBinding.tvImpactSeverity.setTextColor(barColor)
            cardBinding.progressImpactSeverity.progress = impact.severityPercent
            cardBinding.progressImpactSeverity.progressTintList = ColorStateList.valueOf(barColor)

            binding.containerScenarioImpacts.addView(cardBinding.root)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SCENARIO, selectedScenario)
        outState.putInt(KEY_STEP, currentStep)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_SCENARIO = "selected_scenario"
        private const val KEY_STEP = "greenhouse_step"
    }
}
