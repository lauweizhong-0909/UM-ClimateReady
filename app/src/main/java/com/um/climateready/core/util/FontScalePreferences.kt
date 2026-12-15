package com.um.climateready.core.util

import android.content.Context
import android.content.res.Configuration

/**
 * Manages in-app text-only font scaling (WCAG 2.1 inclusive typography).
 * Adjusts Configuration.fontScale only — leaves display density, icons, and images unscaled.
 */
object FontScalePreferences {

    const val MODE_SYSTEM = "system"
    const val MODE_NORMAL = "normal"
    const val MODE_LARGE = "large"
    const val MODE_EXTRA_LARGE = "extra_large"

    const val SCALE_NORMAL = 1.0f
    const val SCALE_LARGE = 1.2f
    const val SCALE_EXTRA_LARGE = 1.4f

    private const val PREFS_NAME = "um_climate_font_scale_prefs"
    private const val KEY_FONT_SCALE_MODE = "font_scale_mode"

    fun getSavedMode(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_FONT_SCALE_MODE, MODE_SYSTEM) ?: MODE_SYSTEM
    }

    fun saveMode(context: Context, mode: String) {
        val normalized = when (mode) {
            MODE_NORMAL, MODE_LARGE, MODE_EXTRA_LARGE -> mode
            else -> MODE_SYSTEM
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FONT_SCALE_MODE, normalized)
            .apply()
    }

    fun resolveFontScale(mode: String, systemFontScale: Float): Float = when (mode) {
        MODE_NORMAL -> SCALE_NORMAL
        MODE_LARGE -> SCALE_LARGE
        MODE_EXTRA_LARGE -> SCALE_EXTRA_LARGE
        else -> systemFontScale
    }

    /**
     * Wraps an Activity's base context with the user's chosen fontScale only.
     * Returns [base] unchanged when MODE_SYSTEM is active.
     */
    fun wrapContext(base: Context): Context {
        val mode = getSavedMode(base)
        if (mode == MODE_SYSTEM) return base

        val currentConfig = base.resources.configuration
        val targetScale = resolveFontScale(mode, currentConfig.fontScale)
        if (currentConfig.fontScale == targetScale) return base

        val updatedConfig = Configuration(currentConfig).apply {
            fontScale = targetScale
        }
        return base.createConfigurationContext(updatedConfig)
    }
}
