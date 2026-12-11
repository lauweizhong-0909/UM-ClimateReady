package com.um.climateready.core.model

enum class DataSourceStatus {
    LIVE,
    CACHED,
    UNAVAILABLE
}

data class EnvironmentalStatus(
    val category: String,          // e.g. "GENERAL", "HEAVY_RAIN", "EXTREME_HEAT", "HAZE_AIR_QUALITY"
    val readingValue: String,      // e.g. "31°C | High Humidity (78%) | Moderate Rain Risk"
    val unit: String,              // e.g. "°C"
    val statusBadge: DataSourceStatus,
    val locationLabel: String,     // e.g. "Petaling Jaya Station"
    val timestamp: Long,
    val alertMessage: String? = null,
    val temperatureC: Double? = null,
    val humidityPercent: Int? = null,
    val rainMm: Double? = null,
    val windKmh: Double? = null,
    val pm25: Double? = null,
    val dominantHazardCategory: String = "HEAVY_RAIN"
)
