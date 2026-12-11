package com.um.climateready.feature.explorer

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.tabs.TabLayoutMediator
import com.um.climateready.R
import com.um.climateready.databinding.FragmentExplorerBinding
import com.um.climateready.databinding.ItemExplorerImpactBinding
import java.util.Locale

class ExplorerFragment : Fragment() {

    private var _binding: FragmentExplorerBinding? = null
    private val binding get() = _binding!!

    private var selectedScenario = "1.5"
    private var currentStep = 1
    private var selectedGroup = RegionGroup.LOCAL
    private var selectedRegionId = "um"

    private var currentFactors = ClimateFactors()
    private var currentSimulation = ClimateSimulatorEngine.simulate(currentFactors)
    private var currentRiskBadgeBgColor: Int = Color.parseColor("#FFF8E1")
    private var riskBadgeAnimator: ValueAnimator? = null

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
            currentFactors = ClimateFactors(
                co2Ppm = savedInstanceState.getInt(KEY_CO2, 420),
                methanePpm = savedInstanceState.getDouble(KEY_CH4, 1.9),
                deforestationPercent = savedInstanceState.getInt(KEY_DEFOREST, 50),
                cleanEnergyPercent = savedInstanceState.getInt(KEY_CLEAN, 35)
            )
            currentSimulation = ClimateSimulatorEngine.simulate(currentFactors)
        }

        // 1. 3D Earth Spheroid interactions
        binding.earthGlobeView.setOnRegionTappedListener { region ->
            selectRegion(region, animateGlobe = true)
        }

        binding.btnToggleAutoSpin.setOnClickListener {
            val next = !binding.earthGlobeView.isAutoSpinEnabled()
            binding.earthGlobeView.setAutoSpin(next)
            binding.btnToggleAutoSpin.text = if (next) "Auto-Spin: On" else "Auto-Spin: Off"
        }

        // 2. Climate Factor Sliders & Presets
        setupClimateFactorControls()

        // 3. Region Group & Area Chips
        binding.chipGroupLocal.setOnClickListener {
            selectedGroup = RegionGroup.LOCAL
            populateRegionChips(EarthRegionsData.byGroup(selectedGroup).first().id, animateGlobe = true)
        }
        binding.chipGroupContinents.setOnClickListener {
            selectedGroup = RegionGroup.CONTINENTS
            populateRegionChips(EarthRegionsData.byGroup(selectedGroup).first().id, animateGlobe = true)
        }
        binding.chipGroupOceans.setOnClickListener {
            selectedGroup = RegionGroup.OCEANS
            populateRegionChips(EarthRegionsData.byGroup(selectedGroup).first().id, animateGlobe = true)
        }

        // 4. Interactive 6-Step Greenhouse Horizontal ViewPager2 Carousel
        setupGreenhouseCarousel()

        // 5. Interactive Warming Scenario Temperature Slider (+1.5°C, +2.0°C, +3.0°C)
        setupWarmingScenarioSlider()

        syncSlidersToFactors()
        applyClimateSimulation()
        syncGroupChip()
        populateRegionChips(selectedRegionId, animateGlobe = false)
        showScenario(selectedScenario, animateBadge = false)
    }

    private fun setupGreenhouseCarousel() {
        val adapter = GreenhouseStepAdapter(ExplorerScenarios.greenhouseSteps)
        binding.pagerGreenhouseSteps.adapter = adapter
        TabLayoutMediator(binding.tabGreenhouseDots, binding.pagerGreenhouseSteps) { tab, _ ->
            tab.text = "●"
        }.attach()

        binding.pagerGreenhouseSteps.setCurrentItem((currentStep - 1).coerceIn(0, 5), false)
        binding.pagerGreenhouseSteps.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                currentStep = position + 1
            }
        })
    }

    private fun setupWarmingScenarioSlider() {
        val initialIndex = when (selectedScenario) {
            "2.0" -> 1f
            "3.0" -> 2f
            else -> 0f
        }
        binding.sliderWarmingScenario.value = initialIndex

        binding.sliderWarmingScenario.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val key = when (value.toInt()) {
                1 -> "2.0"
                2 -> "3.0"
                else -> "1.5"
            }
            showScenario(key, animateBadge = true)
        }

        binding.tvLabelScenario15.setOnClickListener {
            binding.sliderWarmingScenario.value = 0f
            showScenario("1.5", animateBadge = true)
        }
        binding.tvLabelScenario20.setOnClickListener {
            binding.sliderWarmingScenario.value = 1f
            showScenario("2.0", animateBadge = true)
        }
        binding.tvLabelScenario30.setOnClickListener {
            binding.sliderWarmingScenario.value = 2f
            showScenario("3.0", animateBadge = true)
        }
    }

    private fun setupClimateFactorControls() {
        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                currentFactors = ClimateFactors(
                    co2Ppm = 280 + binding.seekCo2.progress,
                    methanePpm = 0.7 + (binding.seekCh4.progress / 10.0),
                    deforestationPercent = binding.seekDeforestation.progress,
                    cleanEnergyPercent = binding.seekCleanEnergy.progress
                )
                applyClimateSimulation()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        }

        binding.seekCo2.setOnSeekBarChangeListener(listener)
        binding.seekCh4.setOnSeekBarChangeListener(listener)
        binding.seekDeforestation.setOnSeekBarChangeListener(listener)
        binding.seekCleanEnergy.setOnSeekBarChangeListener(listener)

        binding.btnPresetNetZero.setOnClickListener {
            currentFactors = ClimateFactors(co2Ppm = 350, methanePpm = 1.2, deforestationPercent = 10, cleanEnergyPercent = 90)
            syncSlidersToFactors()
            applyClimateSimulation()
        }
        binding.btnPresetCurrent.setOnClickListener {
            currentFactors = ClimateFactors(co2Ppm = 420, methanePpm = 1.9, deforestationPercent = 50, cleanEnergyPercent = 35)
            syncSlidersToFactors()
            applyClimateSimulation()
        }
        binding.btnPresetHighFossil.setOnClickListener {
            currentFactors = ClimateFactors(co2Ppm = 610, methanePpm = 3.2, deforestationPercent = 88, cleanEnergyPercent = 10)
            syncSlidersToFactors()
            applyClimateSimulation()
        }
    }

    private fun syncSlidersToFactors() {
        binding.seekCo2.progress = (currentFactors.co2Ppm - 280).coerceIn(0, 370)
        binding.seekCh4.progress = Math.round((currentFactors.methanePpm - 0.7) * 10.0).toInt().coerceIn(0, 28)
        binding.seekDeforestation.progress = currentFactors.deforestationPercent.coerceIn(0, 100)
        binding.seekCleanEnergy.progress = currentFactors.cleanEnergyPercent.coerceIn(0, 100)
    }

    private fun applyClimateSimulation() {
        currentSimulation = ClimateSimulatorEngine.simulate(currentFactors)
        val ctx = requireContext()

        binding.tvSliderCo2.text = "CO₂ Concentration: ${currentFactors.co2Ppm} ppm"
        binding.tvSliderCh4.text = String.format(Locale.US, "CH₄ (Methane): %.1f ppm", currentFactors.methanePpm)
        binding.tvSliderDeforestation.text = "Deforestation & Land Clearing: ${currentFactors.deforestationPercent}%"
        binding.tvSliderCleanEnergy.text = "Clean Energy Adoption: ${currentFactors.cleanEnergyPercent}%"

        binding.tvSimGlobalTemp.text = String.format(
            Locale.US,
            "Projected Global Warming: +%.1f°C",
            currentSimulation.globalTempRiseC
        )
        binding.tvSimConsequences.text = String.format(
            Locale.US,
            "Sea-Level Rise: +%.2fm • Arctic Sea Ice Remaining: %d%%",
            currentSimulation.seaLevelRiseMeters,
            currentSimulation.arcticIceRemainingPercent
        )

        val (textRes, bgRes) = when (currentSimulation.riskLevel) {
            3 -> R.color.score_red to R.color.score_red_container
            2 -> R.color.score_yellow to R.color.score_yellow_container
            else -> R.color.score_green to R.color.score_green_container
        }
        binding.tvSimRiskBadge.text = currentSimulation.riskLabel
        binding.tvSimRiskBadge.setTextColor(ContextCompat.getColor(ctx, textRes))
        ViewCompat.setBackgroundTintList(
            binding.tvSimRiskBadge,
            ColorStateList.valueOf(ContextCompat.getColor(ctx, bgRes))
        )

        // Update 3D Earth Spheroid thermal halo & polar ice cap live
        binding.earthGlobeView.setClimateSimulation(currentSimulation)

        // Refresh active region's projected warming & impacts live
        renderSelectedRegionDetails(EarthRegionsData.byId(selectedRegionId))
    }

    private fun syncGroupChip() {
        when (selectedGroup) {
            RegionGroup.LOCAL -> binding.chipGroupLocal.isChecked = true
            RegionGroup.CONTINENTS -> binding.chipGroupContinents.isChecked = true
            RegionGroup.OCEANS -> binding.chipGroupOceans.isChecked = true
        }
    }

    private fun populateRegionChips(selectId: String, animateGlobe: Boolean) {
        val regions = EarthRegionsData.byGroup(selectedGroup)
        val group = binding.chipGroupRegions
        group.removeAllViews()

        val ctx = requireContext()
        var targetRegion = regions.first()
        regions.forEach { region ->
            val chip = Chip(ctx).apply {
                id = View.generateViewId()
                tag = region.id
                text = region.name
                isCheckable = true
                isChecked = region.id == selectId
                setOnClickListener {
                    selectRegion(region, animateGlobe = true)
                }
            }
            if (region.id == selectId) {
                targetRegion = region
            }
            group.addView(chip)
        }

        selectRegion(targetRegion, animateGlobe = animateGlobe, rebuildChipsIfGroupChanged = false)
    }

    private fun selectRegion(
        region: EarthRegionImpact,
        animateGlobe: Boolean,
        rebuildChipsIfGroupChanged: Boolean = true
    ) {
        val groupChanged = selectedGroup != region.group
        selectedGroup = region.group
        selectedRegionId = region.id

        if (groupChanged && rebuildChipsIfGroupChanged) {
            syncGroupChip()
            populateRegionChips(region.id, animateGlobe = animateGlobe)
            return
        }

        // Sync checked state on the matching region chip
        for (i in 0 until binding.chipGroupRegions.childCount) {
            val child = binding.chipGroupRegions.getChildAt(i) as? Chip ?: continue
            child.isChecked = (child.tag == region.id)
        }

        binding.earthGlobeView.focusRegion(region, animate = animateGlobe)
        renderSelectedRegionDetails(region)
    }

    private fun renderSelectedRegionDetails(region: EarthRegionImpact) {
        val localTemp = ClimateSimulatorEngine.regionalTempRise(
            currentSimulation.globalTempRiseC,
            region.amplificationFactor
        )
        val adjustedRisk = ClimateSimulatorEngine.adjustedRegionRisk(
            region.riskScore,
            currentSimulation.globalTempRiseC
        )
        val regime = ClimateSimulatorEngine.severityTag(currentSimulation.globalTempRiseC)

        binding.tvSelectedRegionName.text = region.name
        binding.tvSelectedRegionBadge.text = "${region.badge} • Risk $adjustedRisk%"
        binding.tvSelectedRegionForecast.text = String.format(
            Locale.US,
            "Simulated Local Warming: +%.1f°C (%.1f× global) • %s",
            localTemp,
            region.amplificationFactor,
            regime
        )

        val dynamicImpacts = ClimateSimulatorEngine.generateDynamicRegionImpacts(
            region = region,
            factors = currentFactors,
            sim = currentSimulation
        )

        val container = binding.containerRegionImpacts
        container.removeAllViews()

        val ctx = requireContext()
        val density = resources.displayMetrics.density
        val items = listOf(
            Triple("🌡️", "Temperature (+${localTemp}°C local)", dynamicImpacts.temperatureText),
            Triple("🌦️", "Weather & Extremes", dynamicImpacts.weatherText),
            Triple("🐾", "Animals & Wildlife", dynamicImpacts.animalText),
            Triple("🌿", "Plants & Ecosystems", dynamicImpacts.plantText),
            Triple("🏙️", "Humans & Society", dynamicImpacts.humanText),
            Triple("🛡️", "Adaptation & Action", dynamicImpacts.adaptationText)
        )

        val (regimeCardBg, regimeStroke) = when (currentSimulation.riskLevel) {
            3 -> R.color.score_red_container to R.color.score_red
            2 -> R.color.bg_light to R.color.divider_line
            else -> R.color.bg_light to R.color.climate_green_primary
        }

        items.forEachIndexed { idx, (icon, label, detail) ->
            val isActionCard = idx == items.lastIndex
            val card = MaterialCardView(ctx).apply {
                radius = 10f * density
                cardElevation = 0f
                strokeWidth = (1 * density).toInt()
                strokeColor = ContextCompat.getColor(
                    ctx,
                    if (isActionCard) R.color.climate_green_primary else regimeStroke
                )
                setCardBackgroundColor(
                    ContextCompat.getColor(
                        ctx,
                        if (isActionCard) R.color.climate_green_container else regimeCardBg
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

    private fun showScenario(scenario: String, animateBadge: Boolean = true) {
        selectedScenario = scenario
        val details = ExplorerScenarios.detailsFor(scenario)
        val ctx = requireContext()

        // Animate Risk Level Badge colors: Yellow (+1.5°C), Orange (+2.0°C), Red (+3.0°C)
        val (targetTextColor, targetBgColor) = when (details.riskLevel) {
            3 -> Color.parseColor("#B71C1C") to Color.parseColor("#FFEBEE")
            2 -> Color.parseColor("#E65100") to Color.parseColor("#FFF3E0")
            else -> Color.parseColor("#F57F17") to Color.parseColor("#FFF8E1")
        }

        binding.tvScenarioRiskBadge.text = details.riskBadge
        binding.tvScenarioRiskBadge.setTextColor(targetTextColor)

        riskBadgeAnimator?.cancel()
        if (animateBadge) {
            val startBg = currentRiskBadgeBgColor
            riskBadgeAnimator = ValueAnimator.ofObject(ArgbEvaluator(), startBg, targetBgColor).apply {
                duration = 280L
                addUpdateListener { anim ->
                    val color = anim.animatedValue as Int
                    currentRiskBadgeBgColor = color
                    _binding?.tvScenarioRiskBadge?.let { pill ->
                        ViewCompat.setBackgroundTintList(pill, ColorStateList.valueOf(color))
                    }
                }
                start()
            }
        } else {
            currentRiskBadgeBgColor = targetBgColor
            ViewCompat.setBackgroundTintList(
                binding.tvScenarioRiskBadge,
                ColorStateList.valueOf(targetBgColor)
            )
        }

        val activeLabelColor = ContextCompat.getColor(ctx, R.color.text_primary)
        val inactiveLabelColor = ContextCompat.getColor(ctx, R.color.text_secondary)
        binding.tvLabelScenario15.setTextColor(if (scenario == "1.5") activeLabelColor else inactiveLabelColor)
        binding.tvLabelScenario20.setTextColor(if (scenario == "2.0") activeLabelColor else inactiveLabelColor)
        binding.tvLabelScenario30.setTextColor(if (scenario == "3.0") activeLabelColor else inactiveLabelColor)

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
        outState.putInt(KEY_CO2, currentFactors.co2Ppm)
        outState.putDouble(KEY_CH4, currentFactors.methanePpm)
        outState.putInt(KEY_DEFOREST, currentFactors.deforestationPercent)
        outState.putInt(KEY_CLEAN, currentFactors.cleanEnergyPercent)
    }

    override fun onDestroyView() {
        riskBadgeAnimator?.cancel()
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_SCENARIO = "selected_scenario"
        private const val KEY_STEP = "greenhouse_step"
        private const val KEY_REGION_ID = "earth_region_id"
        private const val KEY_CO2 = "sim_co2"
        private const val KEY_CH4 = "sim_ch4"
        private const val KEY_DEFOREST = "sim_deforest"
        private const val KEY_CLEAN = "sim_clean"
    }
}
