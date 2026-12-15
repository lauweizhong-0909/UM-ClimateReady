package com.um.climateready.core.util

import android.content.Context
import android.content.res.Configuration

/**
 * Manages in-app text-only font scaling (WCAG 2.1 inclusive typography).
 * Adjusts Configuration.fontScale only — leaves display density, icons, and images unscaled,
 * while preserving the user's selected Light/Dark night mode.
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

    fun modeToSliderIndex(mode: String): Int = when (mode) {
        MODE_NORMAL -> 1
        MODE_LARGE -> 2
        MODE_EXTRA_LARGE -> 3
        else -> 0
    }

    fun sliderIndexToMode(index: Int): String = when (index) {
        1 -> MODE_NORMAL
        2 -> MODE_LARGE
        3 -> MODE_EXTRA_LARGE
        else -> MODE_SYSTEM
    }

    fun resolveFontScale(mode: String, systemFontScale: Float): Float = when (mode) {
        MODE_NORMAL -> SCALE_NORMAL
        MODE_LARGE -> SCALE_LARGE
        MODE_EXTRA_LARGE -> SCALE_EXTRA_LARGE
        else -> systemFontScale
    }

    /**
     * Wraps an Activity's base context with the user's chosen fontScale only,
     * while syncing uiMode with [ThemePreferences] so Dark Mode is never overridden by a light base config.
     */
    fun wrapContext(base: Context): Context {
        val mode = getSavedMode(base)
        if (mode == MODE_SYSTEM) return base

        val currentConfig = base.resources.configuration
        val targetScale = resolveFontScale(mode, currentConfig.fontScale)
        if (currentConfig.fontScale == targetScale) return base

        val updatedConfig = Configuration(currentConfig).apply {
            fontScale = targetScale
            val savedTheme = base.getSharedPreferences("um_climate_theme_prefs", Context.MODE_PRIVATE)
                .getInt("selected_theme_mode", ThemePreferences.MODE_SYSTEM)
            when (savedTheme) {
                ThemePreferences.MODE_DARK -> {
                    uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
                }
                ThemePreferences.MODE_LIGHT -> {
                    uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
                }
            }
        }
        return base.createConfigurationContext(updatedConfig)
    }
}
