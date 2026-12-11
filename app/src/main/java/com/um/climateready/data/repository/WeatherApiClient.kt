package com.um.climateready.data.repository

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * HTTP client for Open-Meteo Forecast and Air Quality endpoints.
 */
class WeatherApiClient(
    private val client: OkHttpClient = defaultClient
) {

    fun fetchJson(url: String): JSONObject? {
        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            return JSONObject(body)
        }
    }

    companion object {
        private val defaultClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .callTimeout(6, TimeUnit.SECONDS)
                .build()
        }

        fun buildWeatherUrl(lat: Double, lon: Double): String = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                "&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m,weather_code" +
                "&hourly=temperature_2m,precipitation_probability,precipitation,weather_code" +
                "&forecast_days=2&timezone=auto",
            lat,
            lon
        )

        fun buildAirQualityUrl(lat: Double, lon: Double): String = String.format(
            Locale.US,
            "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.4f&longitude=%.4f&current=pm2_5",
            lat,
            lon
        )
    }
}
