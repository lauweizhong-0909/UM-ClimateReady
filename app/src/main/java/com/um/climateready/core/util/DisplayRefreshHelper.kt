package com.um.climateready.core.util

import android.app.Activity
import android.os.Build
import android.view.Display

/**
 * Configures the Activity window to prefer the device's highest native
 * display refresh rate (e.g. 90 Hz / 120 Hz / 144 Hz) at the current resolution.
 */
object DisplayRefreshHelper {

    @Suppress("DEPRECATION")
    fun enableHighRefreshRate(activity: Activity) {
        try {
            val activeDisplay: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display ?: return
            } else {
                activity.windowManager.defaultDisplay ?: return
            }

            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return

            if (bestMode.modeId != currentMode.modeId) {
                val params = activity.window.attributes
                params.preferredDisplayModeId = bestMode.modeId
                activity.window.attributes = params
            }
        } catch (e: Exception) {
            SafeLog.w("DisplayRefreshHelper", "Unable to select preferred high refresh mode", e)
        }
    }
}
