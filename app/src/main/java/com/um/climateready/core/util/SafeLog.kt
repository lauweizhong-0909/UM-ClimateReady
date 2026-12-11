package com.um.climateready.core.util

import android.util.Log

/**
 * Logs non-fatal exceptions cleanly on Android while remaining safe inside pure JVM unit tests
 * where android.util.Log stubs are unmocked.
 */
object SafeLog {
    fun w(tag: String, message: String, throwable: Throwable? = null) {
        try {
            if (throwable != null) {
                Log.w(tag, message, throwable)
            } else {
                Log.w(tag, message)
            }
        } catch (_: Throwable) {
            // Unmocked android.util.Log in pure JVM unit tests
        }
    }
}
