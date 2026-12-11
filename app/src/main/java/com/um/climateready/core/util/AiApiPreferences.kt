package com.um.climateready.core.util

import android.content.Context
import com.um.climateready.BuildConfig

object AiApiPreferences {

    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

    private const val PREFS_NAME = "um_climate_ai_api_prefs"
    private const val KEY_USER_API_KEY = "user_gemini_api_key"

    fun getUserEnteredKey(context: Context): String {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USER_API_KEY, "")
            .orEmpty()
            .trim()
    }

    /**
     * Returns the user-entered API key from Settings if set,
     * otherwise falls back to BuildConfig.AI_API_KEY from gitignored local.properties.
     */
    fun getEffectiveApiKey(context: Context): String {
        val userKey = getUserEnteredKey(context)
        return userKey.ifBlank { BuildConfig.AI_API_KEY.trim() }
    }

    fun saveUserApiKey(context: Context, apiKey: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_API_KEY, apiKey.trim())
            .apply()
    }

    fun hasApiKey(context: Context): Boolean = getEffectiveApiKey(context).isNotBlank()
}
