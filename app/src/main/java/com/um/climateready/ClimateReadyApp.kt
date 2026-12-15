package com.um.climateready

import android.app.Application
import com.um.climateready.core.util.ThemePreferences

class ClimateReadyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemePreferences.applySavedTheme(this)
    }
}
