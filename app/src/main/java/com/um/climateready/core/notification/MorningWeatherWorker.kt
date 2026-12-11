package com.um.climateready.core.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.um.climateready.data.repository.EnvironmentRepository

/**
 * Morning 7:30 AM briefing worker.
 * Summarizes today's weather, temperature, and haze ONLY when rain is expected today
 * or when temperature/haze exceed normal Malaysian baselines.
 */
class MorningWeatherWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!WeatherNotificationHelper.isAlertsEnabled(applicationContext)) {
            return Result.success()
        }

        val snapshot = EnvironmentRepository(applicationContext).fetchWeatherNotificationSnapshot()
            ?: return Result.retry()

        WeatherAlertEvaluator.evaluateMorningAlert(snapshot)?.let { payload ->
            WeatherNotificationHelper.postMorningIfAllowed(applicationContext, payload)
        }
        return Result.success()
    }
}
