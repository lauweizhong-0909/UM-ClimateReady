package com.um.climateready.feature.explorer

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.um.climateready.databinding.FragmentExplorerBinding

class ExplorerFragment : Fragment() {

    private var _binding: FragmentExplorerBinding? = null
    private val binding get() = _binding!!

    // Remembers which scenario the user picked, so rotation doesn't reset it
    private var selectedScenario = "1.5"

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

        // Restore the previous selection after rotation / recreation
        if (savedInstanceState != null) {
            selectedScenario = savedInstanceState.getString(KEY_SCENARIO, "1.5") ?: "1.5"
        }

        binding.chipScenario15.setOnClickListener { showScenario("1.5") }
        binding.chipScenario20.setOnClickListener { showScenario("2.0") }
        binding.chipScenario30.setOnClickListener { showScenario("3.0") }

        // Show the restored (or default) scenario and re-check its chip
        when (selectedScenario) {
            "2.0" -> binding.chipScenario20.isChecked = true
            "3.0" -> binding.chipScenario30.isChecked = true
            else -> binding.chipScenario15.isChecked = true
        }
        showScenario(selectedScenario)
    }

    private fun showScenario(scenario: String) {
        selectedScenario = scenario
        binding.tvScenarioSummary.text = when (scenario) {
            "2.0" -> """
                At +2.0°C above pre-industrial levels:
                • Extreme Heat: Extreme heatwaves become ~5.6x more frequent; the urban heat island effect intensifies across tropical cities
                • Sea-Level Rise: Higher sea levels threaten coastal lowlands and overwhelm urban drainage more often
                • Heavy Downpours: Heavy rainfall events become ~1.7x more frequent and more intense, raising urban flash-flood risk
                • Ecosystem Impact: Over 99% of coral reefs are lost irreversibly
                (IPCC AR6)
            """.trimIndent()
            "3.0" -> """
                At +3.0°C above pre-industrial levels:
                • Extreme Heat: Heat stress at times exceeds the physiological limit for safe outdoor human activity
                • Sea-Level Rise: Much faster sea-level rise causes severe coastal flooding and erosion; some low-lying areas flood regularly
                • Heavy Downpours: Severe compound events — intense monsoon deluges alternating with prolonged severe droughts
                • Ecosystem Impact: Many species lose large parts of their habitat; catastrophic harm to regional agriculture and urban infrastructure
                (IPCC AR6)
            """.trimIndent()
            else -> """
                At +1.5°C above pre-industrial levels:
                • Extreme Heat: Tropical extreme heat events become ~2.8x more frequent; outdoor heat stress rises across Southeast Asia
                • Sea-Level Rise: Sea level keeps rising, increasing how often low-lying coastal areas flood
                • Heavy Downpours: Extreme heavy precipitation events become ~1.5x more frequent, raising flash-flood risk
                • Ecosystem Impact: Coral reefs decline by 70–90%
                Substantial adaptation is needed for Southeast Asian urban centres. (IPCC AR6)
            """.trimIndent()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SCENARIO, selectedScenario)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val KEY_SCENARIO = "selected_scenario"
    }
}