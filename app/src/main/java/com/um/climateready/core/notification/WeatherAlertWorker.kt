package com.um.climateready.core.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.um.climateready.data.repository.EnvironmentRepository

/**
 * Periodic worker checking current location's weather for:
 * - Next-hour rain forecast
 * - Current high temperature warning (>= 34.0°C)
 */
class WeatherAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!WeatherNotificationHelper.isAlertsEnabled(applicationContext)) {
            return Result.success()
        }

        val snapshot = EnvironmentRepository(applicationContext).fetchWeatherNotificationSnapshot()
            ?: return Result.retry()

        WeatherAlertEvaluator.evaluateNextHourRainAlert(snapshot)?.let { payload ->
            WeatherNotificationHelper.postNextHourRainIfAllowed(applicationContext, payload)
        }
        WeatherAlertEvaluator.evaluateHighTempAlert(snapshot)?.let { payload ->
            WeatherNotificationHelper.postHighTempIfAllowed(applicationContext, payload)
        }
        return Result.success()
    }
}
