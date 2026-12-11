package com.um.climateready.feature.explorer

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.um.climateready.R
import com.um.climateready.databinding.FragmentExplorerBinding
import com.um.climateready.databinding.ItemExplorerImpactBinding

class ExplorerFragment : Fragment() {

    private var _binding: FragmentExplorerBinding? = null
    private val binding get() = _binding!!

    // Remembers selected scenario, greenhouse step, and Earth Cube region across rotation
    private var selectedScenario = "1.5"
    private var currentStep = 1
    private var selectedGroup = RegionGroup.LOCAL
    private var selectedRegionId = "um"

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
            selectedRegionId = savedInstanceState.getString(KEY_REGION_ID, "um") ?: "um"
            selectedGroup = EarthRegionsData.byId(selectedRegionId).group
        }

        // 3D Earth Cube interactions
        binding.earthCubeView.setOnFaceTappedListener { faceIndex ->
            val region = EarthRegionsData.primaryRegionForFace(faceIndex)
            selectRegion(region, animateCube = true)
        }

        binding.btnToggleAutoSpin.setOnClickListener {
            val next = !binding.earthCubeView.isAutoSpinEnabled()
            binding.earthCubeView.setAutoSpin(next)
            binding.btnToggleAutoSpin.text = if (next) "Auto-Spin: On" else "Auto-Spin: Off"
        }

        binding.chipGroupLocal.setOnClickListener {
            selectedGroup = RegionGroup.LOCAL
            populateRegionChips(EarthRegionsData.byGroup(selectedGroup).first().id, animateCube = true)
        }
        binding.chipGroupContinents.setOnClickListener {
            selectedGroup = RegionGroup.CONTINENTS
            populateRegionChips(EarthRegionsData.byGroup(selectedGroup).first().id, animateCube = true)
        }
        binding.chipGroupOceans.setOnClickListener {
            selectedGroup = RegionGroup.OCEANS
            populateRegionChips(EarthRegionsData.byGroup(selectedGroup).first().id, animateCube = true)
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

        syncGroupChip()
        populateRegionChips(selectedRegionId, animateCube = false)
        renderGreenhouseStep()
        showScenario(selectedScenario)
    }

    private fun syncGroupChip() {
        when (selectedGroup) {
            RegionGroup.LOCAL -> binding.chipGroupLocal.isChecked = true
            RegionGroup.CONTINENTS -> binding.chipGroupContinents.isChecked = true
            RegionGroup.OCEANS -> binding.chipGroupOceans.isChecked = true
        }
    }

    private fun populateRegionChips(selectId: String, animateCube: Boolean) {
        val regions = EarthRegionsData.byGroup(selectedGroup)
        val group = binding.chipGroupRegions
        group.removeAllViews()

        val ctx = requireContext()
        var targetRegion = regions.first()
        regions.forEach { region ->
            val chip = Chip(ctx).apply {
                id = View.generateViewId()
                text = region.name
                isCheckable = true
                isChecked = region.id == selectId
                setOnClickListener {
                    selectRegion(region, animateCube = true)
                }
            }
            if (region.id == selectId) {
                targetRegion = region
            }
            group.addView(chip)
        }

        selectRegion(targetRegion, animateCube = animateCube, rebuildChipsIfGroupChanged = false)
    }

    private fun selectRegion(
        region: EarthRegionImpact,
        animateCube: Boolean,
        rebuildChipsIfGroupChanged: Boolean = true
    ) {
        val groupChanged = selectedGroup != region.group
        selectedGroup = region.group
        selectedRegionId = region.id

        if (groupChanged && rebuildChipsIfGroupChanged) {
            syncGroupChip()
            populateRegionChips(region.id, animateCube = animateCube)
            return
        }

        binding.earthCubeView.rotateToRegion(region, animate = animateCube)
        binding.tvSelectedRegionName.text = region.name
        binding.tvSelectedRegionBadge.text = "${region.badge} • Risk ${region.riskScore}%"

        renderRegionMultiImpacts(region)
    }

    private fun renderRegionMultiImpacts(region: EarthRegionImpact) {
        val container = binding.containerRegionImpacts
        container.removeAllViews()

        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val items = listOf(
            Triple("🌡️", "Temperature", region.temperatureImpact),
            Triple("🌦️", "Weather & Extremes", region.weatherImpact),
            Triple("🐾", "Animals & Wildlife", region.animalImpact),
            Triple("🌿", "Plants & Ecosystems", region.plantImpact),
            Triple("🏙️", "Humans & Society", region.humanImpact),
            Triple("🛡️", "Adaptation & Action", region.adaptationAction)
        )

        items.forEachIndexed { idx, (icon, label, detail) ->
            val card = MaterialCardView(ctx).apply {
                radius = 10f * density
                cardElevation = 0f
                strokeWidth = (1 * density).toInt()
                strokeColor = ContextCompat.getColor(ctx, R.color.divider_line)
                setCardBackgroundColor(
                    ContextCompat.getColor(
                        ctx,
                        if (idx == items.lastIndex) R.color.climate_green_container else R.color.bg_light
                    )
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (idx > 0) topMargin = (8 * density).toInt()
                }
            }

            val box = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                val pad = (11 * density).toInt()
                setPadding(pad, pad, pad, pad)
            }

            val tvHeading = TextView(ctx).apply {
                text = "$icon  $label"
                setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                textSize = 13f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }

            val tvBody = TextView(ctx).apply {
                text = detail
                setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                textSize = 12.5f
                setPadding(0, (3 * density).toInt(), 0, 0)
            }

            box.addView(tvHeading)
            box.addView(tvBody)
            card.addView(box)
            container.addView(card)
        }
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
        binding.earthCubeView.setWarmingLevel(details.riskLevel)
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
        outState.putString(KEY_REGION_ID, selectedRegionId)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_SCENARIO = "selected_scenario"
        private const val KEY_STEP = "greenhouse_step"
        private const val KEY_REGION_ID = "earth_region_id"
    }
}
