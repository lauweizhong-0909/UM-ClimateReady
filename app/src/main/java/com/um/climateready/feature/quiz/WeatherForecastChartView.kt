package com.um.climateready.feature.quiz

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.um.climateready.R
import com.um.climateready.core.model.HourlyWeatherForecast
import java.util.Locale

/**
 * Custom lightweight Android Canvas chart visualizing a 12-hour predicted
 * temperature curve, rain probability bars, weather condition icons, and timestamps.
 */
class WeatherForecastChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var forecastPoints: List<HourlyWeatherForecast> = emptyList()

    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity

    private val lineColor = ContextCompat.getColor(context, R.color.climate_green_primary)
    private val textPrimaryColor = ContextCompat.getColor(context, R.color.text_primary)
    private val textSecondaryColor = ContextCompat.getColor(context, R.color.text_secondary)
    private val dividerColor = ContextCompat.getColor(context, R.color.divider_line)
    private val rainBarColor = Color.argb(72, 33, 150, 243)
    private val rainTextColor = Color.rgb(25, 118, 210)

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = lineColor
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = lineColor
        style = Paint.Style.FILL
    }

    private val dotHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val rainBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = rainBarColor
        style = Paint.Style.FILL
    }

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = dividerColor
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }

    private val tempTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimaryColor
        textSize = 11.5f * scaledDensity
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val iconTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 14f * scaledDensity
        textAlign = Paint.Align.CENTER
    }

    private val rainTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = rainTextColor
        textSize = 9.5f * scaledDensity
        textAlign = Paint.Align.CENTER
    }

    private val timeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textSecondaryColor
        textSize = 10.5f * scaledDensity
        textAlign = Paint.Align.CENTER
    }

    private val linePath = Path()
    private val fillPath = Path()
    private val barRect = RectF()

    fun setForecast(points: List<HourlyWeatherForecast>) {
        forecastPoints = points
        contentDescription = if (points.isEmpty()) {
            "Weather forecast chart unavailable"
        } else {
            val summary = points.joinToString(", ") {
                "${it.timeLabel} ${String.format(Locale.US, "%.0f°C", it.temperatureC)} ${it.weatherCondition} ${it.rainProbability}% rain"
            }
            "Predicted weather forecast: $summary"
        }
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeight = (168 * density).toInt()
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (forecastPoints.isEmpty()) return

        val w = width.toFloat()
        val h = height.toFloat()
        val sidePad = 24f * density
        val topChartY = 26f * density
        val bottomChartY = h - 62f * density
        val chartHeight = (bottomChartY - topChartY).coerceAtLeast(24f * density)

        // Subtle baseline
        canvas.drawLine(sidePad * 0.5f, bottomChartY, w - sidePad * 0.5f, bottomChartY, gridPaint)

        val minTemp = forecastPoints.minOf { it.temperatureC }
        val maxTemp = forecastPoints.maxOf { it.temperatureC }
        val tempSpan = (maxTemp - minTemp).coerceAtLeast(4.0)
        val paddedMin = minTemp - 0.8
        val paddedSpan = tempSpan + 1.6

        val count = forecastPoints.size
        val stepX = if (count > 1) (w - 2f * sidePad) / (count - 1) else 0f
        val barHalfWidth = 10f * density
        val maxBarHeight = chartHeight * 0.52f

        val xs = FloatArray(count)
        val ys = FloatArray(count)

        for (i in 0 until count) {
            val point = forecastPoints[i]
            val x = if (count > 1) sidePad + i * stepX else w / 2f
            val normalized = ((point.temperatureC - paddedMin) / paddedSpan).toFloat().coerceIn(0f, 1f)
            val y = bottomChartY - normalized * chartHeight
            xs[i] = x
            ys[i] = y

            // Rain probability bar behind temperature curve
            val barH = (point.rainProbability / 100f) * maxBarHeight
            if (barH > 1f) {
                barRect.set(x - barHalfWidth, bottomChartY - barH, x + barHalfWidth, bottomChartY)
                canvas.drawRoundRect(barRect, 4f * density, 4f * density, rainBarPaint)
            }
        }

        // Build smooth temperature curve + gradient area fill
        linePath.reset()
        fillPath.reset()
        linePath.moveTo(xs[0], ys[0])
        fillPath.moveTo(xs[0], bottomChartY)
        fillPath.lineTo(xs[0], ys[0])

        for (i in 1 until count) {
            val midX = (xs[i - 1] + xs[i]) / 2f
            linePath.cubicTo(midX, ys[i - 1], midX, ys[i], xs[i], ys[i])
            fillPath.cubicTo(midX, ys[i - 1], midX, ys[i], xs[i], ys[i])
        }
        fillPath.lineTo(xs[count - 1], bottomChartY)
        fillPath.close()

        fillPaint.shader = LinearGradient(
            0f,
            topChartY,
            0f,
            bottomChartY,
            Color.argb(64, Color.red(lineColor), Color.green(lineColor), Color.blue(lineColor)),
            Color.argb(6, Color.red(lineColor), Color.green(lineColor), Color.blue(lineColor)),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)

        // Draw points, temperature labels, icons, rain %, and time labels
        val iconY = bottomChartY + 18f * density
        val rainTextY = bottomChartY + 34f * density
        val timeY = bottomChartY + 50f * density

        for (i in 0 until count) {
            val point = forecastPoints[i]
            val x = xs[i]
            val y = ys[i]

            canvas.drawCircle(x, y, 5.5f * density, dotHaloPaint)
            canvas.drawCircle(x, y, 3.6f * density, dotPaint)

            val tempLabel = String.format(Locale.US, "%.0f°", point.temperatureC)
            canvas.drawText(tempLabel, x, y - 9f * density, tempTextPaint)
            canvas.drawText(point.weatherIcon, x, iconY, iconTextPaint)
            canvas.drawText("${point.rainProbability}%", x, rainTextY, rainTextPaint)
            canvas.drawText(point.timeLabel, x, timeY, timeTextPaint)
        }
    }
}
