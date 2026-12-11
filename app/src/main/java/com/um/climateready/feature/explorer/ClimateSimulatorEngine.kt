package com.um.climateready.feature.explorer

import kotlin.math.ln

data class ClimateFactors(
    val co2Ppm: Int = 420,               // 280..650 ppm
    val methanePpm: Double = 1.9,        // 0.7..3.5 ppm
    val deforestationPercent: Int = 50,  // 0..100 %
    val cleanEnergyPercent: Int = 35     // 0..100 %
)

data class ClimateSimulationResult(
    val globalTempRiseC: Double,         // e.g. +1.2°C .. +4.5°C
    val seaLevelRiseMeters: Double,      // e.g. 0.25m .. 1.60m
    val arcticIceRemainingPercent: Int,  // 0..100 %
    val riskLabel: String,               // "Controlled", "Elevated", "Severe", "Critical"
    val riskLevel: Int                   // 1..3
)

/**
 * Simplified educational radiative-forcing climate model (IPCC AR6-inspired)
 * mapping user-controlled human factors (CO2, CH4, deforestation, clean energy)
 * to projected global warming (+°C), sea-level rise, and polar ice loss.
 */
object ClimateSimulatorEngine {

    fun simulate(factors: ClimateFactors): ClimateSimulationResult {
        val co2 = factors.co2Ppm.coerceIn(280, 650).toDouble()
        val ch4 = factors.methanePpm.coerceIn(0.7, 3.5)
        val deforest = factors.deforestationPercent.coerceIn(0, 100) / 100.0
        val clean = factors.cleanEnergyPercent.coerceIn(0, 100) / 100.0

        // Logarithmic CO2 radiative forcing + methane + land-use albedo/carbon - clean energy mitigation
        val co2Delta = 3.1 * (ln(co2 / 280.0) / ln(2.0))
        val ch4Delta = (ch4 - 0.7) * 0.34
        val deforestDelta = deforest * 0.55
        val cleanOffset = clean * 0.85

        val rawTemp = (0.35 + co2Delta + ch4Delta + deforestDelta - cleanOffset)
            .coerceIn(0.8, 4.5)
        val roundedTemp = Math.round(rawTemp * 10.0) / 10.0

        val seaLevel = (0.18 + (roundedTemp - 0.8) * 0.36).coerceIn(0.2, 1.8)
        val roundedSea = Math.round(seaLevel * 100.0) / 100.0

        val arcticIce = (100.0 - (roundedTemp - 0.8) * 28.0).toInt().coerceIn(5, 100)

        val (riskLabel, riskLevel) = when {
            roundedTemp >= 3.0 -> "Critical (+${roundedTemp}°C)" to 3
            roundedTemp >= 2.0 -> "Severe (+${roundedTemp}°C)" to 2
            roundedTemp >= 1.5 -> "Elevated (+${roundedTemp}°C)" to 2
            else -> "Paris Limit (+${roundedTemp}°C)" to 1
        }

        return ClimateSimulationResult(
            globalTempRiseC = roundedTemp,
            seaLevelRiseMeters = roundedSea,
            arcticIceRemainingPercent = arcticIce,
            riskLabel = riskLabel,
            riskLevel = riskLevel
        )
    }

    /**
     * Scales a region's projected local warming and risk based on regional amplification
     * (e.g. Arctic amplifies ~3x, land/continents ~1.3x, oceans ~0.85x, urban UM ~1.4x).
     */
    fun regionalTempRise(globalTempRiseC: Double, amplificationFactor: Double): Double {
        return Math.round(globalTempRiseC * amplificationFactor * 10.0) / 10.0
    }

    fun adjustedRegionRisk(baseRisk: Int, globalTempRiseC: Double): Int {
        val delta = ((globalTempRiseC - 1.5) * 14.0).toInt()
        return (baseRisk + delta).coerceIn(20, 100)
    }

    fun severityTag(globalTempRiseC: Double): String = when {
        globalTempRiseC >= 3.0 -> "Extreme Impact Regime"
        globalTempRiseC >= 2.0 -> "High Escalation Regime"
        else -> "Manageable Adaptation Regime"
    }
}
