package com.um.climateready.feature.explorer

import androidx.lifecycle.ViewModel

/**
 * Preserves Module 4 Global Warming Explorer simulation parameters, selected 3D globe region,
 * greenhouse step index, and trajectory scenario across configuration changes.
 */
class ExplorerViewModel : ViewModel() {

    var selectedScenario: String = "1.5"
    var currentStep: Int = 1
    var selectedRegionId: String = "um"
    var autoSpinEnabled: Boolean = false
    var activeSectionTab: Int = 0

    var currentFactors: ClimateFactors = ClimateFactors()
        private set

    var currentSimulation: ClimateSimulationResult = ClimateSimulatorEngine.simulate(currentFactors)
        private set

    fun updateFactors(factors: ClimateFactors): ClimateSimulationResult {
        currentFactors = factors
        currentSimulation = ClimateSimulatorEngine.simulate(factors)
        return currentSimulation
    }

    fun resetToBaseline(): ClimateSimulationResult {
        return updateFactors(ClimateFactors())
    }
}
