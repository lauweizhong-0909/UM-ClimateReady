package com.um.climateready.feature.learning

import androidx.annotation.DrawableRes
import com.um.climateready.R

/**
 * Deterministic compile-time mapper from Module 2 JSON `imageResName` keys
 * to bundled offline `@DrawableRes` resources.
 *
 * Avoids `Resources.getIdentifier()` lint warnings and guarantees R8 keeps
 * every referenced drawable asset in release builds.
 */
object LearningVisualMapper {

    private val DRAWABLE_MAP: Map<String, Int> = mapOf(
        // RAIN_01
        "img_rain_01_unit" to R.drawable.img_rain_01_unit,
        "img_rain_01_summary" to R.drawable.img_rain_01_summary,
        "img_rain_01_example" to R.drawable.img_rain_01_example,
        "img_rain_01_tip" to R.drawable.img_rain_01_tip,
        "img_kc_rain_01" to R.drawable.img_kc_rain_01,
        "img_takeaway_rain_01" to R.drawable.img_takeaway_rain_01,

        // RAIN_02
        "img_rain_02_unit" to R.drawable.img_rain_02_unit,
        "img_rain_02_summary" to R.drawable.img_rain_02_summary,
        "img_rain_02_example" to R.drawable.img_rain_02_example,
        "img_rain_02_tip" to R.drawable.img_rain_02_tip,
        "img_kc_rain_02" to R.drawable.img_kc_rain_02,
        "img_takeaway_rain_02" to R.drawable.img_takeaway_rain_02,

        // RAIN_03
        "img_rain_03_unit" to R.drawable.img_rain_03_unit,
        "img_rain_03_summary" to R.drawable.img_rain_03_summary,
        "img_rain_03_example" to R.drawable.img_rain_03_example,
        "img_rain_03_tip" to R.drawable.img_rain_03_tip,
        "img_kc_rain_03" to R.drawable.img_kc_rain_03,
        "img_takeaway_rain_03" to R.drawable.img_takeaway_rain_03,

        // RAIN_04
        "img_rain_04_unit" to R.drawable.img_rain_04_unit,
        "img_rain_04_summary" to R.drawable.img_rain_04_summary,
        "img_rain_04_example" to R.drawable.img_rain_04_example,
        "img_rain_04_tip" to R.drawable.img_rain_04_tip,
        "img_kc_rain_04" to R.drawable.img_kc_rain_04,
        "img_takeaway_rain_04" to R.drawable.img_takeaway_rain_04,

        // HEAT_01
        "img_heat_01_unit" to R.drawable.img_heat_01_unit,
        "img_heat_01_summary" to R.drawable.img_heat_01_summary,
        "img_heat_01_example" to R.drawable.img_heat_01_example,
        "img_heat_01_tip" to R.drawable.img_heat_01_tip,
        "img_kc_heat_01" to R.drawable.img_kc_heat_01,
        "img_takeaway_heat_01" to R.drawable.img_takeaway_heat_01,

        // HEAT_02
        "img_heat_02_unit" to R.drawable.img_heat_02_unit,
        "img_heat_02_summary" to R.drawable.img_heat_02_summary,
        "img_heat_02_example" to R.drawable.img_heat_02_example,
        "img_heat_02_tip" to R.drawable.img_heat_02_tip,
        "img_kc_heat_02" to R.drawable.img_kc_heat_02,
        "img_takeaway_heat_02" to R.drawable.img_takeaway_heat_02,

        // HEAT_03
        "img_heat_03_unit" to R.drawable.img_heat_03_unit,
        "img_heat_03_summary" to R.drawable.img_heat_03_summary,
        "img_heat_03_example" to R.drawable.img_heat_03_example,
        "img_heat_03_tip" to R.drawable.img_heat_03_tip,
        "img_kc_heat_03" to R.drawable.img_kc_heat_03,
        "img_takeaway_heat_03" to R.drawable.img_takeaway_heat_03,

        // HEAT_04
        "img_heat_04_unit" to R.drawable.img_heat_04_unit,
        "img_heat_04_summary" to R.drawable.img_heat_04_summary,
        "img_heat_04_example" to R.drawable.img_heat_04_example,
        "img_heat_04_tip" to R.drawable.img_heat_04_tip,
        "img_kc_heat_04" to R.drawable.img_kc_heat_04,
        "img_takeaway_heat_04" to R.drawable.img_takeaway_heat_04,

        // HAZE_01
        "img_haze_01_unit" to R.drawable.img_haze_01_unit,
        "img_haze_01_summary" to R.drawable.img_haze_01_summary,
        "img_haze_01_example" to R.drawable.img_haze_01_example,
        "img_haze_01_tip" to R.drawable.img_haze_01_tip,
        "img_kc_haze_01" to R.drawable.img_kc_haze_01,
        "img_takeaway_haze_01" to R.drawable.img_takeaway_haze_01,

        // HAZE_02
        "img_haze_02_unit" to R.drawable.img_haze_02_unit,
        "img_haze_02_summary" to R.drawable.img_haze_02_summary,
        "img_haze_02_example" to R.drawable.img_haze_02_example,
        "img_haze_02_tip" to R.drawable.img_haze_02_tip,
        "img_kc_haze_02" to R.drawable.img_kc_haze_02,
        "img_takeaway_haze_02" to R.drawable.img_takeaway_haze_02,

        // HAZE_03
        "img_haze_03_unit" to R.drawable.img_haze_03_unit,
        "img_haze_03_summary" to R.drawable.img_haze_03_summary,
        "img_haze_03_example" to R.drawable.img_haze_03_example,
        "img_haze_03_tip" to R.drawable.img_haze_03_tip,
        "img_kc_haze_03" to R.drawable.img_kc_haze_03,
        "img_takeaway_haze_03" to R.drawable.img_takeaway_haze_03,

        // HAZE_04
        "img_haze_04_unit" to R.drawable.img_haze_04_unit,
        "img_haze_04_summary" to R.drawable.img_haze_04_summary,
        "img_haze_04_example" to R.drawable.img_haze_04_example,
        "img_haze_04_tip" to R.drawable.img_haze_04_tip,
        "img_kc_haze_04" to R.drawable.img_kc_haze_04,
        "img_takeaway_haze_04" to R.drawable.img_takeaway_haze_04
    )

    val registeredResourceNames: Set<String> get() = DRAWABLE_MAP.keys

    /**
     * Resolves an [imageResName] to a bundled `@DrawableRes` ID, falling back to
     * [R.drawable.ic_learning_placeholder] if the name is blank or unrecognized.
     */
    @DrawableRes
    fun resolveDrawableRes(imageResName: String?): Int {
        val key = imageResName?.trim()?.lowercase().orEmpty()
        return DRAWABLE_MAP[key] ?: R.drawable.ic_learning_placeholder
    }
}
