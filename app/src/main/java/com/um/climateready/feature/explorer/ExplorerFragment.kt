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
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.card.MaterialCardView
import com.google.android.material.slider.Slider
import com.google.android.material.tabs.TabLayoutMediator
import com.um.climateready.R
import com.um.climateready.databinding.FragmentExplorerBinding
import com.um.climateready.databinding.ItemExplorerImpactBinding
import kotlin.math.roundToInt

class ExplorerFragment : Fragment() {

    private var _binding: FragmentExplorerBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ExplorerViewModel by viewModels()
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
            viewModel.selectedScenario = savedInstanceState.getString(KEY_SCENARIO, viewModel.selectedScenario) ?: "1.5"
            viewModel.currentStep = savedInstanceState.getInt(KEY_STEP, viewModel.currentStep).coerceIn(1, 6)
            viewModel.selectedRegionId = savedInstanceState.getString(KEY_REGION_ID, viewModel.selectedRegionId) ?: "um"
            viewModel.activeSectionTab = savedInstanceState.getInt(KEY_SECTION_TAB, viewModel.activeSectionTab).coerceIn(0, 1)
            viewModel.updateFactors(
                ClimateFactors(
                    co2Ppm = savedInstanceState.getInt(KEY_CO2, viewModel.currentFactors.co2Ppm),
                    methanePpm = savedInstanceState.getDouble(KEY_CH4, viewModel.currentFactors.methanePpm),
                    deforestationPercent = savedInstanceState.getInt(KEY_DEFOREST, viewModel.currentFactors.deforestationPercent),
                    cleanEnergyPercent = savedInstanceState.getInt(KEY_CLEAN, viewModel.currentFactors.cleanEnergyPercent)
                )
            )
        }

        // 0. Top Segmented Section Toggle (3D Earth Simulator vs Mechanism & Scenarios)
        setupSectionToggle()

        // 1. 3D Earth Spheroid interactions
        binding.earthGlobeView.setOnRegionTappedListener { region ->
            selectRegion(region, animateGlobe = true)
        }

        binding.earthGlobeView.setAutoSpin(viewModel.autoSpinEnabled)
        binding.btnToggleAutoSpin.text = getString(
            if (viewModel.autoSpinEnabled) R.string.explorer_autospin_on else R.string.explorer_autospin_off
        )
        binding.btnToggleAutoSpin.setOnClickListener {
            val next = !binding.earthGlobeView.isAutoSpinEnabled()
            viewModel.autoSpinEnabled = next
            binding.earthGlobeView.setAutoSpin(next)
            binding.btnToggleAutoSpin.text = getString(
                if (next) R.string.explorer_autospin_on else R.string.explorer_autospin_off
            )
        }

        // 2. Climate Factor Sliders & Presets
        setupClimateFactorControls()

        // 3. Interactive 6-Step Greenhouse Horizontal ViewPager2 Carousel
        setupGreenhouseCarousel()

        // 4. Interactive Warming Scenario Temperature Slider (+1.5°C, +2.0°C, +3.0°C)
        setupWarmingScenarioSlider()

        syncSlidersToFactors()
        applyClimateSimulation()
        selectRegion(EarthRegionsData.byId(viewModel.selectedRegionId), animateGlobe = false)
        showScenario(viewModel.selectedScenario, animateBadge = false)
    }

    private fun setupSectionToggle() {
        val initialBtnId = if (viewModel.activeSectionTab == 1) {
            binding.btnExplorerTabMechanism.id
        } else {
            binding.btnExplorerTabGlobe.id
        }
        binding.toggleExplorerSection.check(initialBtnId)
        applySectionVisibility(viewModel.activeSectionTab)

        binding.toggleExplorerSection.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val tabIdx = if (checkedId == binding.btnExplorerTabMechanism.id) 1 else 0
            viewModel.activeSectionTab = tabIdx
            applySectionVisibility(tabIdx)
            binding.scrollExplorer.scrollTo(0, 0)
        }
    }

    private fun applySectionVisibility(tabIdx: Int) {
        val showGlobe = tabIdx == 0
        binding.sectionExplorerGlobe.visibility = if (showGlobe) View.VISIBLE else View.GONE
        binding.sectionExplorerMechanism.visibility = if (showGlobe) View.GONE else View.VISIBLE
        if (!showGlobe) {
            binding.earthGlobeView.setAutoSpin(false)
        } else {
            binding.earthGlobeView.setAutoSpin(viewModel.autoSpinEnabled)
        }
    }

    private fun setupGreenhouseCarousel() {
        val density = resources.displayMetrics.density
        val fontScale = resources.configuration.fontScale.coerceIn(1f, 2f)
        val dynamicHeightPx = ((404f + 140f * (fontScale - 1f)) * density).toInt()
        binding.pagerGreenhouseSteps.layoutParams = binding.pagerGreenhouseSteps.layoutParams.apply {
            height = dynamicHeightPx
        }

        val adapter = GreenhouseStepAdapter(ExplorerScenarios.greenhouseSteps)
        binding.pagerGreenhouseSteps.adapter = adapter
        TabLayoutMediator(binding.tabGreenhouseDots, binding.pagerGreenhouseSteps) { tab, _ ->
            tab.text = "●"
        }.attach()

        binding.pagerGreenhouseSteps.setCurrentItem((viewModel.currentStep - 1).coerceIn(0, 5), false)
        binding.pagerGreenhouseSteps.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                viewModel.currentStep = position + 1
            }
        })
    }

    private fun setupWarmingScenarioSlider() {
        val initialIndex = when (viewModel.selectedScenario) {
            "2.0" -> 1f
            "3.0" -> 2f
            else -> 0f
        }
        binding.sliderWarmingScenario.value = initialIndex

        binding.sliderWarmingScenario.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val key = when (value.roundToInt()) {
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
        val changeListener = Slider.OnChangeListener { _, _, fromUser ->
            if (!fromUser) return@OnChangeListener
            viewModel.updateFactors(
                ClimateFactors(
                    co2Ppm = binding.sliderCo2.value.roundToInt(),
                    methanePpm = binding.sliderCh4.value.roundToInt() / 10.0,
                    deforestationPercent = binding.sliderDeforestation.value.roundToInt(),
                    cleanEnergyPercent = binding.sliderCleanEnergy.value.roundToInt()
                )
            )
            applyClimateSimulation()
        }

        binding.sliderCo2.addOnChangeListener(changeListener)
        binding.sliderCh4.addOnChangeListener(changeListener)
        binding.sliderDeforestation.addOnChangeListener(changeListener)
        binding.sliderCleanEnergy.addOnChangeListener(changeListener)

        binding.btnPresetNetZero.setOnClickListener {
            viewModel.updateFactors(ClimateFactors(co2Ppm = 350, methanePpm = 1.2, deforestationPercent = 10, cleanEnergyPercent = 90))
            syncSlidersToFactors()
            applyClimateSimulation()
        }
        binding.btnPresetCurrent.setOnClickListener {
            viewModel.resetToBaseline()
            syncSlidersToFactors()
            applyClimateSimulation()
        }
        binding.btnPresetHighFossil.setOnClickListener {
            viewModel.updateFactors(ClimateFactors(co2Ppm = 610, methanePpm = 3.2, deforestationPercent = 88, cleanEnergyPercent = 10))
            syncSlidersToFactors()
            applyClimateSimulation()
        }
    }

    private fun syncSlidersToFactors() {
        val factors = viewModel.currentFactors
        binding.sliderCo2.value = factors.co2Ppm.coerceIn(280, 650).toFloat()
        binding.sliderCh4.value = (factors.methanePpm * 10.0).roundToInt().coerceIn(7, 35).toFloat()
        binding.sliderDeforestation.value = factors.deforestationPercent.coerceIn(0, 100).toFloat()
        binding.sliderCleanEnergy.value = factors.cleanEnergyPercent.coerceIn(0, 100).toFloat()
    }

    private fun applyClimateSimulation() {
        val factors = viewModel.currentFactors
        val sim = viewModel.currentSimulation
        val ctx = requireContext()

        binding.tvSliderCo2.text = getString(R.string.explorer_slider_co2_format, factors.co2Ppm)
        binding.tvSliderCh4.text = getString(R.string.explorer_slider_ch4_format, factors.methanePpm)
        binding.tvSliderDeforestation.text = getString(R.string.explorer_slider_deforest_format, factors.deforestationPercent)
        binding.tvSliderCleanEnergy.text = getString(R.string.explorer_slider_clean_format, factors.cleanEnergyPercent)

        binding.tvSimGlobalTemp.text = getString(
            R.string.explorer_sim_temp_format,
            sim.globalTempRiseC
        )
        binding.tvSimConsequences.text = getString(
            R.string.explorer_sim_consequences_format,
            sim.seaLevelRiseMeters,
            sim.arcticIceRemainingPercent
        )

        val (textRes, bgRes) = when (sim.riskLevel) {
            3 -> R.color.score_red to R.color.score_red_container
            2 -> R.color.score_yellow to R.color.score_yellow_container
            else -> R.color.score_green to R.color.score_green_container
        }
        binding.tvSimRiskBadge.text = sim.riskLabel
        binding.tvSimRiskBadge.setTextColor(ContextCompat.getColor(ctx, textRes))
        ViewCompat.setBackgroundTintList(
            binding.tvSimRiskBadge,
            ColorStateList.valueOf(ContextCompat.getColor(ctx, bgRes))
        )

        // Update 3D Earth Spheroid thermal halo & polar ice cap live
        binding.earthGlobeView.setClimateSimulation(sim)

        // Refresh active region's projected warming & impacts live
        renderSelectedRegionDetails(EarthRegionsData.byId(viewModel.selectedRegionId))
    }

    private fun selectRegion(
        region: EarthRegionImpact,
        animateGlobe: Boolean
    ) {
        viewModel.selectedRegionId = region.id
        binding.earthGlobeView.focusRegion(region, animate = animateGlobe)
        renderSelectedRegionDetails(region)
    }

    private fun renderSelectedRegionDetails(region: EarthRegionImpact) {
        val sim = viewModel.currentSimulation
        val localTemp = ClimateSimulatorEngine.regionalTempRise(
            sim.globalTempRiseC,
            region.amplificationFactor
        )
        val adjustedRisk = ClimateSimulatorEngine.adjustedRegionRisk(
            region.riskScore,
            sim.globalTempRiseC
        )
        val regime = ClimateSimulatorEngine.severityTag(sim.globalTempRiseC)

        binding.tvSelectedRegionName.text = region.name
        binding.tvSelectedRegionBadge.text = getString(R.string.explorer_region_badge_format, region.badge, adjustedRisk)
        binding.tvSelectedRegionForecast.text = getString(
            R.string.explorer_region_forecast_format,
            localTemp,
            region.amplificationFactor,
            regime
        )

        val dynamicImpacts = ClimateSimulatorEngine.generateDynamicRegionImpacts(
            region = region,
            factors = viewModel.currentFactors,
            sim = sim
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

        val (regimeCardBg, regimeStroke) = when (sim.riskLevel) {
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
        viewModel.selectedScenario = scenario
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
        val factors = viewModel.currentFactors
        outState.putString(KEY_SCENARIO, viewModel.selectedScenario)
        outState.putInt(KEY_STEP, viewModel.currentStep)
        outState.putString(KEY_REGION_ID, viewModel.selectedRegionId)
        outState.putInt(KEY_SECTION_TAB, viewModel.activeSectionTab)
        outState.putInt(KEY_CO2, factors.co2Ppm)
        outState.putDouble(KEY_CH4, factors.methanePpm)
        outState.putInt(KEY_DEFOREST, factors.deforestationPercent)
        outState.putInt(KEY_CLEAN, factors.cleanEnergyPercent)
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
        private const val KEY_SECTION_TAB = "explorer_section_tab"
        private const val KEY_CO2 = "sim_co2"
        private const val KEY_CH4 = "sim_ch4"
        private const val KEY_DEFOREST = "sim_deforest"
        private const val KEY_CLEAN = "sim_clean"
    }
}
