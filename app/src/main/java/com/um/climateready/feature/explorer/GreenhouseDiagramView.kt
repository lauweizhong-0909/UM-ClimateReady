package com.um.climateready.feature.explorer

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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive 6-step Canvas illustration of the atmospheric greenhouse effect.
 * Preallocates all Paints, Paths, RectFs, and Shaders outside onDraw for zero draw allocations.
 */
class GreenhouseDiagramView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var currentStep: Int = 1
    private val density = resources.displayMetrics.density

    private fun scaledSp(spValue: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, spValue, resources.displayMetrics)
            .coerceAtMost(spValue * density * 1.4f)

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 202, 40)
        style = Paint.Style.FILL
    }
    private val sunGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(70, 255, 213, 79)
        style = Paint.Style.FILL
    }
    private val earthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val oceanPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(30, 136, 229)
        style = Paint.Style.FILL
    }
    private val atmospherePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val solarRayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 213, 79)
        style = Paint.Style.STROKE
        strokeWidth = 2.6f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val infraredPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(239, 83, 80)
        style = Paint.Style.STROKE
        strokeWidth = 2.6f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val trappedHeatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 112, 67)
        style = Paint.Style.STROKE
        strokeWidth = 2.8f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val gasCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val absorbGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(115, 255, 213, 79)
        style = Paint.Style.FILL
    }
    private val warmingPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(220, 211, 47, 47)
        style = Paint.Style.FILL
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = scaledSp(11f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val smallLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(225, 255, 255, 255)
        textSize = scaledSp(9.5f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val cardRect = RectF()
    private val earthOval = RectF()
    private val atmoOval = RectF()
    private val absorbRect = RectF()
    private val warmingPillRect = RectF()
    private val earthClipPath = Path()
    private val arrowPath = Path()

    fun setStep(step: Int) {
        currentStep = step.coerceIn(1, 6)
        contentDescription = "Greenhouse effect diagram, Step $currentStep of 6"
        updateBackdropShader(height.toFloat())
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeight = (196 * density).toInt()
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateBackdropShader(h.toFloat())
    }

    private fun updateBackdropShader(h: Float) {
        if (h <= 0f) return
        val topSky = if (currentStep == 6) Color.rgb(38, 32, 62) else Color.rgb(16, 36, 71)
        val bottomSky = if (currentStep >= 5) Color.rgb(72, 48, 70) else Color.rgb(33, 78, 128)
        bgPaint.shader = LinearGradient(0f, 0f, 0f, h, topSky, bottomSky, Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // 1. Rounded space-to-sky backdrop
        cardRect.set(0f, 0f, w, h)
        canvas.drawRoundRect(cardRect, 14f * density, 14f * density, bgPaint)

        // 2. Sun in top-left corner
        val sunX = 42f * density
        val sunY = 38f * density
        canvas.drawCircle(sunX, sunY, 24f * density, sunGlowPaint)
        canvas.drawCircle(sunX, sunY, 15f * density, sunPaint)
        smallLabelPaint.color = Color.rgb(90, 52, 0)
        canvas.drawText("SUN", sunX, sunY + 3.5f * density, smallLabelPaint)
        smallLabelPaint.color = Color.argb(225, 255, 255, 255)

        // 3. Curved Earth surface at bottom
        val earthTopY = h * 0.72f
        earthOval.set(-w * 0.15f, earthTopY, w * 1.15f, h * 1.55f)
        earthPaint.color = when (currentStep) {
            2 -> Color.rgb(76, 175, 80)
            6 -> Color.rgb(189, 108, 45)
            else -> Color.rgb(56, 142, 60)
        }
        canvas.drawOval(earthOval, earthPaint)

        // Ocean highlight on right half of Earth
        earthClipPath.reset()
        earthClipPath.addOval(earthOval, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(earthClipPath)
        canvas.drawRect(w * 0.56f, earthTopY, w, h, oceanPaint)
        canvas.restore()

        // 4. Curved Atmosphere / GHG layer
        val atmoTopY = h * 0.36f
        atmoOval.set(-w * 0.2f, atmoTopY, w * 1.2f, h * 1.35f)
        atmospherePaint.strokeWidth = when {
            currentStep >= 5 -> 18f * density
            currentStep == 4 -> 12f * density
            else -> 7f * density
        }
        atmospherePaint.color = when {
            currentStep >= 5 -> Color.argb(120, 255, 138, 101)
            currentStep == 4 -> Color.argb(100, 129, 212, 250)
            else -> Color.argb(65, 144, 202, 249)
        }
        canvas.drawArc(atmoOval, 200f, 140f, false, atmospherePaint)

        // 5. Step 1+: Incoming Solar Radiation arrows
        drawArrow(canvas, sunX + 18f * density, sunY + 12f * density, w * 0.28f, earthTopY + 6f * density, solarRayPaint)
        drawArrow(canvas, sunX + 24f * density, sunY + 6f * density, w * 0.44f, earthTopY + 3f * density, solarRayPaint)

        // 6. Step 2: Surface absorption warm glow
        if (currentStep == 2) {
            absorbRect.set(w * 0.22f, earthTopY - 4f * density, w * 0.54f, earthTopY + 18f * density)
            canvas.drawOval(absorbRect, absorbGlowPaint)
            canvas.drawText("Surface Absorbs Heat", w * 0.38f, earthTopY + 26f * density, smallLabelPaint)
        }

        // 7. Step 3+: Outgoing upward Infrared arrows
        if (currentStep >= 3) {
            val endY = if (currentStep >= 4) atmoTopY + 10f * density else 20f * density
            drawArrow(canvas, w * 0.54f, earthTopY + 2f * density, w * 0.56f, endY, infraredPaint)
            drawArrow(canvas, w * 0.72f, earthTopY + 8f * density, w * 0.76f, 22f * density, infraredPaint)
        }

        // 8. Step 4+: Greenhouse Gas Molecules (CO2, CH4) + re-emission downward
        if (currentStep >= 4) {
            gasCirclePaint.color = if (currentStep >= 5) Color.rgb(230, 81, 0) else Color.rgb(2, 136, 209)
            if (currentStep >= 5) {
                drawGasMolecule(canvas, w * 0.34f, atmoTopY + 18f * density, "CO₂")
                drawGasMolecule(canvas, w * 0.52f, atmoTopY + 10f * density, "CH₄")
                drawGasMolecule(canvas, w * 0.68f, atmoTopY + 14f * density, "CO₂")
                drawGasMolecule(canvas, w * 0.82f, atmoTopY + 26f * density, "CO₂")
            } else {
                drawGasMolecule(canvas, w * 0.50f, atmoTopY + 12f * density, "CO₂")
                drawGasMolecule(canvas, w * 0.68f, atmoTopY + 16f * density, "CH₄")
            }
            drawArrow(canvas, w * 0.52f, atmoTopY + 24f * density, w * 0.48f, earthTopY - 2f * density, trappedHeatPaint)
        }

        // 9. Step 5+: Extra trapped heat bouncing back down
        if (currentStep >= 5) {
            drawArrow(canvas, w * 0.68f, atmoTopY + 28f * density, w * 0.64f, earthTopY + 2f * density, trappedHeatPaint)
            drawArrow(canvas, w * 0.36f, atmoTopY + 30f * density, w * 0.40f, earthTopY + 2f * density, trappedHeatPaint)
        }

        // 10. Step 6: Warming imbalance pill in top-right
        if (currentStep == 6) {
            warmingPillRect.set(w - 134f * density, 14f * density, w - 12f * density, 40f * density)
            canvas.drawRoundRect(warmingPillRect, 12f * density, 12f * density, warmingPillPaint)
            canvas.drawText("🔥 +ΔT Warming", warmingPillRect.centerX(), warmingPillRect.centerY() + 4f * density, labelPaint)
        }

        // Footer label on Earth
        canvas.drawText(
            "Earth Surface & Tropical Ocean",
            w * 0.5f,
            h - 10f * density,
            smallLabelPaint
        )
    }

    private fun drawGasMolecule(canvas: Canvas, mx: Float, my: Float, text: String) {
        canvas.drawCircle(mx, my, 13f * density, gasCirclePaint)
        canvas.drawText(text, mx, my + 3.5f * density, smallLabelPaint)
    }

    private fun drawArrow(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        paint: Paint
    ) {
        canvas.drawLine(startX, startY, endX, endY, paint)
        val angle = atan2((endY - startY).toDouble(), (endX - startX).toDouble())
        val headLen = 8.5f * density
        val x1 = endX - headLen * cos(angle - Math.PI / 6).toFloat()
        val y1 = endY - headLen * sin(angle - Math.PI / 6).toFloat()
        val x2 = endX - headLen * cos(angle + Math.PI / 6).toFloat()
        val y2 = endY - headLen * sin(angle + Math.PI / 6).toFloat()

        arrowPath.reset()
        arrowPath.moveTo(x1, y1)
        arrowPath.lineTo(endX, endY)
        arrowPath.lineTo(x2, y2)
        canvas.drawPath(arrowPath, paint)
    }
}
