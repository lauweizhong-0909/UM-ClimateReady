package com.um.climateready.core.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.um.climateready.MainActivity
import com.um.climateready.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WeatherNotificationHelper {

    private const val PREFS_NAME = "weather_alert_prefs"
    private const val KEY_ALERTS_ENABLED = "alerts_enabled"
    private const val KEY_LAST_RAIN_ALERT_MS = "last_rain_alert_ms"
    private const val KEY_LAST_HEAT_ALERT_MS = "last_heat_alert_ms"
    private const val KEY_LAST_MORNING_DATE = "last_morning_date"

    const val COOLDOWN_RAIN_MS = 2L * 60L * 60L * 1000L
    const val COOLDOWN_HEAT_MS = 3L * 60L * 60L * 1000L

    fun isAlertsEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ALERTS_ENABLED, true)
    }

    fun setAlertsEnabled(context: Context, enabled: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ALERTS_ENABLED, enabled).apply()
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val alertChannel = NotificationChannel(
            WeatherAlertEvaluator.CHANNEL_WEATHER_ALERTS,
            "Weather & Heat Warnings",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts for next-hour rain and high temperature (>= 34°C) in your area."
        }

        val morningChannel = NotificationChannel(
            WeatherAlertEvaluator.CHANNEL_MORNING_BRIEFING,
            "Morning Climate Briefing",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Morning weather, temperature, and haze summary on rainy or above-baseline days."
        }

        manager.createNotificationChannel(alertChannel)
        manager.createNotificationChannel(morningChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun postNextHourRainIfAllowed(context: Context, payload: WeatherNotificationPayload) {
        notifyWithCooldown(context, payload, KEY_LAST_RAIN_ALERT_MS, COOLDOWN_RAIN_MS)
    }

    fun postHighTempIfAllowed(context: Context, payload: WeatherNotificationPayload) {
        notifyWithCooldown(context, payload, KEY_LAST_HEAT_ALERT_MS, COOLDOWN_HEAT_MS)
    }

    fun postMorningIfAllowed(context: Context, payload: WeatherNotificationPayload) {
        val appContext = context.applicationContext
        if (!isAlertsEnabled(appContext) || !hasNotificationPermission(appContext)) return
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (prefs.getString(KEY_LAST_MORNING_DATE, null) == today) return

        dispatchNotification(appContext, payload)
        prefs.edit().putString(KEY_LAST_MORNING_DATE, today).apply()
    }

    private fun notifyWithCooldown(
        context: Context,
        payload: WeatherNotificationPayload,
        cooldownKey: String,
        cooldownMillis: Long
    ) {
        val appContext = context.applicationContext
        if (!isAlertsEnabled(appContext) || !hasNotificationPermission(appContext)) return
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastSent = prefs.getLong(cooldownKey, 0L)
        if (lastSent > 0L && (now - lastSent) < cooldownMillis) return

        dispatchNotification(appContext, payload)
        prefs.edit().putLong(cooldownKey, now).apply()
    }

    @SuppressLint("MissingPermission")
    private fun dispatchNotification(context: Context, payload: WeatherNotificationPayload) {
        ensureChannels(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getActivity(context, payload.id, launchIntent, pendingFlags)

        val notification = NotificationCompat.Builder(context, payload.channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(payload.title)
            .setContentText(payload.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(payload.message))
            .setPriority(
                if (payload.channelId == WeatherAlertEvaluator.CHANNEL_WEATHER_ALERTS) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(payload.id, notification)
        }
    }
}
