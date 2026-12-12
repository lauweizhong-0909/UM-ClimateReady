package com.um.climateready.core.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemePreferences {

    const val MODE_SYSTEM = 0
    const val MODE_LIGHT = 1
    const val MODE_DARK = 2

    private const val PREFS_NAME = "um_climate_theme_prefs"
    private const val KEY_THEME_MODE = "selected_theme_mode"

    fun getSavedMode(context: Context): Int {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_THEME_MODE, MODE_SYSTEM)
    }

    fun saveAndApply(context: Context, mode: Int) {
        val clamped = mode.coerceIn(MODE_SYSTEM, MODE_DARK)
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_THEME_MODE, clamped)
            .apply()
        applyMode(clamped)
    }

    fun applySavedTheme(context: Context) {
        applyMode(getSavedMode(context))
    }

    private fun applyMode(mode: Int) {
        val nightMode = when (mode) {
            MODE_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            MODE_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }
}
