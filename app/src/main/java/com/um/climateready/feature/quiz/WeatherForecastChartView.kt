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
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import com.um.climateready.R
import com.um.climateready.core.model.HourlyWeatherForecast
import java.util.Locale

/**
 * Custom lightweight Android Canvas chart visualizing a 12-hour predicted
 * temperature curve, rain probability bars, weather condition icons, and timestamps.
 * All Paint, Path, RectF, Shader, and coordinate buffers are preallocated outside onDraw.
 */
class WeatherForecastChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var forecastPoints: List<HourlyWeatherForecast> = emptyList()
    private var xsBuffer = FloatArray(12)
    private var ysBuffer = FloatArray(12)

    private val density = resources.displayMetrics.density
    private val fontScale = resources.configuration.fontScale.coerceIn(1f, 2f)
    private val topChartPad = (20f + 10f * fontScale) * density
    private val bottomLabelBand = (62f * fontScale) * density

    private fun sp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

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
        textSize = sp(11.5f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val iconTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sp(14f)
        textAlign = Paint.Align.CENTER
    }

    private val rainTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = rainTextColor
        textSize = sp(9.5f)
        textAlign = Paint.Align.CENTER
    }

    private val timeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textSecondaryColor
        textSize = sp(10.5f)
        textAlign = Paint.Align.CENTER
    }

    private val linePath = Path()
    private val fillPath = Path()
    private val barRect = RectF()

    fun setForecast(points: List<HourlyWeatherForecast>) {
        forecastPoints = points
        if (points.size > xsBuffer.size) {
            xsBuffer = FloatArray(points.size)
            ysBuffer = FloatArray(points.size)
        }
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
        val desiredHeight = ((106f + 62f * fontScale + 10f * (fontScale - 1f)) * density).toInt()
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (h > 0) {
            val topChartY = topChartPad
            val bottomChartY = (h.toFloat() - bottomLabelBand).coerceAtLeast(topChartY + 24f * density)
            fillPaint.shader = LinearGradient(
                0f,
                topChartY,
                0f,
                bottomChartY,
                Color.argb(64, Color.red(lineColor), Color.green(lineColor), Color.blue(lineColor)),
                Color.argb(6, Color.red(lineColor), Color.green(lineColor), Color.blue(lineColor)),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (forecastPoints.isEmpty()) return

        val w = width.toFloat()
        val h = height.toFloat()
        val sidePad = (24f * fontScale.coerceAtMost(1.35f)) * density
        val topChartY = topChartPad
        val bottomChartY = (h - bottomLabelBand).coerceAtLeast(topChartY + 24f * density)
        val chartHeight = (bottomChartY - topChartY).coerceAtLeast(24f * density)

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

        for (i in 0 until count) {
            val point = forecastPoints[i]
            val x = if (count > 1) sidePad + i * stepX else w / 2f
            val normalized = ((point.temperatureC - paddedMin) / paddedSpan).toFloat().coerceIn(0f, 1f)
            val y = bottomChartY - normalized * chartHeight
            xsBuffer[i] = x
            ysBuffer[i] = y

            val barH = (point.rainProbability / 100f) * maxBarHeight
            if (barH > 1f) {
                barRect.set(x - barHalfWidth, bottomChartY - barH, x + barHalfWidth, bottomChartY)
                canvas.drawRoundRect(barRect, 4f * density, 4f * density, rainBarPaint)
            }
        }

        linePath.reset()
        fillPath.reset()
        linePath.moveTo(xsBuffer[0], ysBuffer[0])
        fillPath.moveTo(xsBuffer[0], bottomChartY)
        fillPath.lineTo(xsBuffer[0], ysBuffer[0])

        for (i in 1 until count) {
            val midX = (xsBuffer[i - 1] + xsBuffer[i]) / 2f
            linePath.cubicTo(midX, ysBuffer[i - 1], midX, ysBuffer[i], xsBuffer[i], ysBuffer[i])
            fillPath.cubicTo(midX, ysBuffer[i - 1], midX, ysBuffer[i], xsBuffer[i], ysBuffer[i])
        }
        fillPath.lineTo(xsBuffer[count - 1], bottomChartY)
        fillPath.close()

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)

        val iconY = bottomChartY + 18f * fontScale * density
        val rainTextY = bottomChartY + 35f * fontScale * density
        val timeY = bottomChartY + 52f * fontScale * density

        for (i in 0 until count) {
            val point = forecastPoints[i]
            val x = xsBuffer[i]
            val y = ysBuffer[i]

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
