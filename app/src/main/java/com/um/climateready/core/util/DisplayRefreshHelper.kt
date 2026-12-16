package com.um.climateready.core.util

import android.app.Activity

/**
 * Ensures the Activity window follows the phone's current system display refresh rate
 * (60 Hz / 90 Hz / 120 Hz / adaptive LTPO) without forcing a hardcoded display mode override.
 */
object DisplayRefreshHelper {

    @Suppress("DEPRECATION")
    fun enableHighRefreshRate(activity: Activity) {
        try {
            val params = activity.window.attributes
            if (params.preferredDisplayModeId != 0 || params.preferredRefreshRate != 0f) {
                params.preferredDisplayModeId = 0
                params.preferredRefreshRate = 0f
                activity.window.attributes = params
            }
        } catch (e: Exception) {
            SafeLog.w("DisplayRefreshHelper", "Unable to reset display refresh rate preference", e)
        }
    }
}
