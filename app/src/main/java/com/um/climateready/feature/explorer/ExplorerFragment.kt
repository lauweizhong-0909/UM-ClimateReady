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
        binding.tvScenarioSummary.text = ExplorerScenarios.summaryFor(scenario)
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