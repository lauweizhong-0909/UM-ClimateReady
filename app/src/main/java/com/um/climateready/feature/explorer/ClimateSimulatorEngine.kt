package com.um.climateready.feature.explorer

import java.util.Locale
import kotlin.math.ln

data class DynamicRegionImpacts(
    val temperatureText: String,
    val weatherText: String,
    val animalText: String,
    val plantText: String,
    val humanText: String,
    val adaptationText: String
)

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
        globalTempRiseC >= 3.0 -> "Critical Tipping-Point Regime"
        globalTempRiseC >= 1.8 -> "High Escalation Regime"
        else -> "Paris Limit / Stabilizing Regime"
    }

    /**
     * Generates logical, dynamically changing 6-dimension impact descriptions
     * for any selected region based on the user's current climate factor sliders
     * (CO2, CH4, Deforestation, Clean Energy) and resulting global/local warming.
     */
    fun generateDynamicRegionImpacts(
        region: EarthRegionImpact,
        factors: ClimateFactors,
        sim: ClimateSimulationResult
    ): DynamicRegionImpacts {
        val localTemp = regionalTempRise(sim.globalTempRiseC, region.amplificationFactor)
        val tempStr = String.format(Locale.US, "+%.1f°C", localTemp)
        val globalStr = String.format(Locale.US, "+%.1f°C", sim.globalTempRiseC)
        val seaStr = String.format(Locale.US, "+%.2fm", sim.seaLevelRiseMeters)
        val ch4Str = String.format(Locale.US, "%.1f ppm", factors.methanePpm)
        val isOcean = region.group == RegionGroup.OCEANS

        val driverNote = buildList {
            if (factors.co2Ppm >= 500) add("very high CO₂ (${factors.co2Ppm} ppm)")
            else if (factors.co2Ppm >= 410) add("elevated CO₂ (${factors.co2Ppm} ppm)")
            if (factors.methanePpm >= 2.3) add("high methane ($ch4Str)")
            if (factors.deforestationPercent >= 65) add("heavy deforestation (${factors.deforestationPercent}%)")
            if (factors.cleanEnergyPercent >= 70) add("strong clean energy (${factors.cleanEnergyPercent}%)")
        }.joinToString(", ").ifEmpty {
            "CO₂ ${factors.co2Ppm} ppm & ${factors.cleanEnergyPercent}% clean energy"
        }

        return when {
            // ==================== TIER 1: PARIS LIMIT (< 1.8°C) ====================
            sim.globalTempRiseC < 1.8 -> DynamicRegionImpacts(
                temperatureText = "Controlled warming ($tempStr locally, $globalStr globally) with $driverNote. " +
                    "Extreme heat spikes remain largely manageable, avoiding runaway thermal stress in ${region.name}.",
                weatherText = "With warming contained near $globalStr, severe weather remains close to manageable baselines. " +
                    "However, ${region.name} still needs preparedness for periodic events: ${region.weatherImpact}",
                animalText = "Most wildlife and habitats in ${region.name} can adapt if protected. " +
                    if (isOcean) {
                        "Lower CO₂ (${factors.co2Ppm} ppm) slows ocean acidification and preserves partial coral/marine refuges."
                    } else {
                        "Lower deforestation (${factors.deforestationPercent}%) keeps migration corridors intact for local species."
                    },
                plantText = if (isOcean) {
                    "Marine ecosystems (kelp, seagrass, phytoplankton) retain resilience under slower warming ($tempStr) and moderate CO₂ (${factors.co2Ppm} ppm)."
                } else {
                    "Forests, crops, and natural vegetation in ${region.name} stay largely productive with lower land clearing (${factors.deforestationPercent}%)."
                },
                humanText = "Sea-level rise stays limited ($seaStr) and outdoor health/water risks remain manageable with standard early warnings. " +
                    "Routine campus/city adaptation works effectively.",
                adaptationText = "Maintain high clean energy (${factors.cleanEnergyPercent}%) and low deforestation (${factors.deforestationPercent}%). " +
                    region.adaptationAction
            )

            // ==================== TIER 2: HIGH ESCALATION (1.8°C – 2.9°C) ====================
            sim.globalTempRiseC < 3.0 -> DynamicRegionImpacts(
                temperatureText = "Significant warming of $tempStr locally ($globalStr globally) driven by $driverNote. " +
                    region.temperatureImpact,
                weatherText = "At $globalStr global warming, extreme events intensify markedly: ${region.weatherImpact}",
                animalText = "Escalating habitat and thermal stress across ${region.name}: ${region.animalImpact}",
                plantText = "Higher heat ($tempStr) and ${factors.deforestationPercent}% land clearing strain ecosystems: ${region.plantImpact}",
                humanText = "Rising sea levels ($seaStr) and stronger extremes increase infrastructure, health, and food pressures: ${region.humanImpact}",
                adaptationText = "Cut CO₂ from ${factors.co2Ppm} ppm and raise clean energy above ${factors.cleanEnergyPercent}% immediately. " +
                    region.adaptationAction
            )

            // ==================== TIER 3: CRITICAL TIPPING POINT (>= 3.0°C) ====================
            else -> DynamicRegionImpacts(
                temperatureText = "CRITICAL: $tempStr local warming ($globalStr globally) fueled by $driverNote! " +
                    if (isOcean) {
                        "Severe, persistent marine heatwaves push ${region.name} past ecological thermal tolerances. ${region.temperatureImpact}"
                    } else {
                        "Dangerous wet-bulb heatwaves frequently exceed safe outdoor human limits in ${region.name}. ${region.temperatureImpact}"
                    },
                weatherText = "CRITICAL: With only ${sim.arcticIceRemainingPercent}% Arctic sea ice left, jet streams and monsoons destabilize. " +
                    "Compound mega-storms, flash floods, and prolonged droughts overwhelm defences. ${region.weatherImpact}",
                animalText = "CRITICAL: High risk of mass biodiversity loss and ecosystem collapse in ${region.name}. " +
                    if (isOcean) {
                        "At ${factors.co2Ppm} ppm CO₂, severe ocean acidification and >99% coral loss collapse marine food webs. ${region.animalImpact}"
                    } else {
                        "Rapid warming ($tempStr) and ${factors.deforestationPercent}% deforestation destroy refuges faster than species can migrate. ${region.animalImpact}"
                    },
                plantText = "CRITICAL: Widespread vegetation dieback, megafires, and crop failures threaten ${region.name}. " +
                    "${region.plantImpact}",
                humanText = "CRITICAL: Severe coastal inundation ($seaStr sea-level rise), acute water/food shocks, and unsafe outdoor conditions. " +
                    "${region.humanImpact}",
                adaptationText = "URGENT EMERGENCY ACTION: Rapidly slash CO₂ (${factors.co2Ppm} → <380 ppm), cut CH₄ ($ch4Str), halt deforestation (${factors.deforestationPercent}%), and scale clean energy (${factors.cleanEnergyPercent}% → 85%+). " +
                    region.adaptationAction
            )
        }
    }
}
