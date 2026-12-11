package com.um.climateready.core.notification

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.um.climateready.data.repository.EnvironmentRepository
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object WeatherAlertScheduler {

    private const val WORK_PERIODIC_WEATHER_ALERT = "weather_alert_periodic"
    private const val WORK_MORNING_BRIEFING = "morning_weather_briefing"

    fun computeInitialDelayToTime(
        nowMillis: Long,
        targetHour: Int = 7,
        targetMinute: Int = 30,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val next = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, targetMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (next.timeInMillis <= nowMillis) {
            next.add(Calendar.DAY_OF_YEAR, 1)
        }
        return (next.timeInMillis - nowMillis).coerceAtLeast(0L)
    }

    fun scheduleAll(context: Context) {
        val appContext = context.applicationContext
        WeatherNotificationHelper.ensureChannels(appContext)
        val wm = WorkManager.getInstance(appContext)

        if (!WeatherNotificationHelper.isAlertsEnabled(appContext)) {
            wm.cancelUniqueWork(WORK_PERIODIC_WEATHER_ALERT)
            wm.cancelUniqueWork(WORK_MORNING_BRIEFING)
            return
        }

        val networkConstraint = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<WeatherAlertWorker>(30, TimeUnit.MINUTES)
            .setConstraints(networkConstraint)
            .build()

        wm.enqueueUniquePeriodicWork(
            WORK_PERIODIC_WEATHER_ALERT,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )

        val morningDelay = computeInitialDelayToTime(System.currentTimeMillis())
        val morningRequest = PeriodicWorkRequestBuilder<MorningWeatherWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(morningDelay, TimeUnit.MILLISECONDS)
            .setConstraints(networkConstraint)
            .build()

        wm.enqueueUniquePeriodicWork(
            WORK_MORNING_BRIEFING,
            ExistingPeriodicWorkPolicy.KEEP,
            morningRequest
        )
    }

    /**
     * Evaluates next-hour rain and current high temperature immediately on a background thread
     * (respecting alert cooldowns so duplicate notifications aren't spammed).
     */
    fun runImmediateCheck(context: Context) {
        val appContext = context.applicationContext
        if (!WeatherNotificationHelper.isAlertsEnabled(appContext)) return
        val snapshot = EnvironmentRepository(appContext).fetchWeatherNotificationSnapshot() ?: return

        WeatherAlertEvaluator.evaluateNextHourRainAlert(snapshot)?.let { payload ->
            WeatherNotificationHelper.postNextHourRainIfAllowed(appContext, payload)
        }
        WeatherAlertEvaluator.evaluateHighTempAlert(snapshot)?.let { payload ->
            WeatherNotificationHelper.postHighTempIfAllowed(appContext, payload)
        }
    }
}
