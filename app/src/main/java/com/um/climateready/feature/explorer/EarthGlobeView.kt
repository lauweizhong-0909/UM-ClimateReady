package com.um.climateready.feature.explorer

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Choreographer
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.animation.DecelerateInterpolator
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * High-precision 3D Earth Spheroid (oblate globe) rendered natively on Android Canvas.
 * Projects real geographic (lat, lon) coastlines, 3D graticule, dynamic polar ice caps,
 * atmospheric thermal halo, and interactive markers for UM, Malaysia, 7 continents, and 5 oceans.
 */
class EarthGlobeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density

    private fun scaledSp(spValue: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, spValue, resources.displayMetrics)
            .coerceAtMost(spValue * density * 1.45f)

    // Current view center in degrees (starts focused on UM / Malaysia)
    private var centerLat: Float = 3.12f
    private var centerLon: Float = 101.65f
    private var zoomScale: Float = 1.0f
    private var selectedRegionId: String = "um"

    // Live simulation parameters affecting visual state of the Earth
    private var globalTempRiseC: Double = 1.9
    private var arcticIcePercent: Int = 68

    private var autoSpinEnabled: Boolean = false
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var downTouchX = 0f
    private var downTouchY = 0f
    private var isDragging = false
    private var isScaling = false
    private var hadMultiTouchInGesture = false
    private var wasDoubleTap = false

    private var focusAnimator: ValueAnimator? = null
    private var onRegionTapped: ((EarthRegionImpact) -> Unit)? = null
    private val pinIds = Array(32) { "" }
    private val pinXs = FloatArray(32)
    private val pinYs = FloatArray(32)
    private var visiblePinCount = 0

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (hadMultiTouchInGesture) return false
                val tapped = findNearestPin(e.x, e.y)
                if (tapped != null) {
                    val region = EarthRegionsData.byId(tapped)
                    selectedRegionId = region.id
                    onRegionTapped?.invoke(region)
                    focusRegion(region, animate = true)
                    performClick()
                    return true
                }
                return false
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (hadMultiTouchInGesture) return false
                wasDoubleTap = true
                val target = if (zoomScale < 1.8f) 2.3f else MIN_ZOOM
                animateZoomTo(target)
                return true
            }
        }
    )

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                focusAnimator?.cancel()
                isScaling = true
                hadMultiTouchInGesture = true
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val clampedFactor = detector.scaleFactor.coerceIn(0.85f, 1.18f)
                zoomScale = (zoomScale * clampedFactor).coerceIn(MIN_ZOOM, MAX_ZOOM)
                refreshGlobeShaders()
                invalidate()
                return true
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                isScaling = false
            }
        }
    ).apply {
        isQuickScaleEnabled = false
    }

    private var lastFrameTimeNanos: Long = 0L

    private val autoSpinFrameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!autoSpinEnabled || isDragging) {
                lastFrameTimeNanos = 0L
                return
            }
            if (lastFrameTimeNanos > 0L) {
                val dtSec = ((frameTimeNanos - lastFrameTimeNanos) / 1_000_000_000.0)
                    .toFloat()
                    .coerceIn(0f, 0.05f)
                centerLon = normalizeLon(centerLon + AUTO_SPIN_DEG_PER_SEC * dtSec)
                invalidate()
            }
            lastFrameTimeNanos = frameTimeNanos
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    // Paints
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(150, 255, 255, 255)
        style = Paint.Style.FILL
    }
    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val oceanPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val graticulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(46, 200, 232, 255)
        style = Paint.Style.STROKE
        strokeWidth = 0.85f * density
    }
    private val equatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(85, 255, 238, 150)
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * density
    }
    private val landFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val landStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(135, 220, 255, 220)
        style = Paint.Style.STROKE
        strokeWidth = 0.9f * density
    }
    private val iceFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(185, 220, 242, 255)
        style = Paint.Style.FILL
    }
    private val iceEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(220, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * density
    }
    private val labelPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(185, 10, 22, 46)
        style = Paint.Style.FILL
    }
    private val thermalOverlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val sphereRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }
    private val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val pinHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val pinRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        color = Color.WHITE
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = scaledSp(10f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        setShadowLayer(3f * density, 0f, 1f * density, Color.argb(210, 0, 0, 0))
    }
    private val selectedLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 238, 88)
        textSize = scaledSp(11.5f)
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        setShadowLayer(4f * density, 0f, 1f * density, Color.argb(230, 0, 0, 0))
    }
    private val hudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(235, 255, 255, 255)
        textSize = scaledSp(10.5f)
        isFakeBoldText = true
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(195, 230, 240, 255)
        textSize = scaledSp(9.5f)
        textAlign = Paint.Align.CENTER
    }

    private val bgRect = RectF()
    private val sphereRect = RectF()
    private val viewportClipPath = Path()
    private val clipPath = Path()
    private val polyPath = Path()
    private val linePath = Path()
    private val limbShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val parallels = floatArrayOf(-60f, -30f, 0f, 30f, 60f)
    private val arcticLobeOffsets = floatArrayOf(
        1.2f, -1.5f, 0.8f, -2.2f, 1.6f, -0.9f, 2.0f, -1.8f,
        0.5f, -2.4f, 1.4f, -1.1f, 1.9f, -1.6f, 0.7f, -2.0f,
        1.3f, -0.8f, 2.1f, -1.4f, 0.9f, -1.9f, 1.5f, -1.0f
    )
    private val arcticLatsBuffer = FloatArray(24)
    private val arcticLonsBuffer = FloatArray(24) { i -> -180f + i * 15f }
    private var projXsBuffer = FloatArray(256)
    private var projYsBuffer = FloatArray(256)
    private var projZsBuffer = FloatArray(256)
    private val pointOut = FloatArray(3)

    // Deterministic decorative stars (normalized 0..1)
    private val stars = listOf(
        0.08f to 0.14f, 0.15f to 0.28f, 0.22f to 0.10f, 0.85f to 0.15f,
        0.91f to 0.26f, 0.78f to 0.08f, 0.11f to 0.76f, 0.88f to 0.72f,
        0.06f to 0.52f, 0.94f to 0.48f, 0.26f to 0.86f, 0.74f to 0.84f
    )

    // High-precision stylized geographic coastlines (lat, lon pairs)
    private val continentPolygons: List<Pair<Boolean, List<Pair<Float, Float>>>> = listOf(
        // Eurasia + Mainland SE Asia + Malay Peninsula
        false to listOf(
            36f to -9f, 43f to -9f, 48f to -4f, 51f to 2f, 55f to 8f, 60f to 5f,
            68f to 16f, 70f to 28f, 68f to 42f, 71f to 68f, 73f to 105f, 70f to 140f,
            66f to 172f, 60f to 164f, 52f to 141f, 42f to 132f, 38f to 126f, 31f to 122f,
            22f to 114f, 16f to 108f, 10f to 105f, 13f to 100f,
            // Malay Peninsula (Malaysia!)
            7f to 100f, 1.3f to 103.8f, 3.2f to 101.2f, 8f to 98.5f,
            16f to 97f, 22f to 90f, 16f to 81f, 8f to 77f, 20f to 72f, 25f to 66f,
            26f to 56f, 22f to 59f, 13f to 44f, 28f to 34f, 36f to 36f, 41f to 29f,
            38f to 23f, 42f to 15f, 44f to 8f, 37f to -1f
        ),
        // Borneo (East Malaysia: Sabah & Sarawak)
        false to listOf(
            7f to 117f, 4f to 118.5f, -3f to 116f, -3f to 110f, 2f to 109.5f, 5f to 115f
        ),
        // Sumatra & Java
        false to listOf(
            5.5f to 95.3f, 1f to 101f, -5.8f to 105.5f, -7.8f to 114f, -6.5f to 106f, 0f to 99f
        ),
        // Japan
        false to listOf(
            44f to 144f, 39f to 141f, 34f to 136f, 31f to 131f, 35f to 133f, 41f to 140f
        ),
        // UK & Ireland
        false to listOf(
            58f to -5f, 55f to -1f, 50.5f to -1f, 51.5f to -5f, 55f to -6f
        ),
        // Africa
        false to listOf(
            35f to -6f, 37f to 10f, 32f to 15f, 31f to 32f, 22f to 37f, 12f to 44f,
            11f to 51f, 2f to 45f, -10f to 40f, -25f to 33f, -34f to 20f, -29f to 16f,
            -17f to 12f, -5f to 12f, 4f to 9f, 5f to -4f, 10f to -15f, 15f to -17f,
            24f to -16f, 31f to -10f
        ),
        // Madagascar
        false to listOf(
            -12f to 49f, -16f to 50f, -25f to 47f, -24f to 44f, -16f to 45f
        ),
        // North America
        false to listOf(
            70f to -160f, 70f to -130f, 68f to -95f, 60f to -78f, 52f to -56f, 44f to -64f,
            40f to -74f, 30f to -81f, 25f to -81f, 29f to -85f, 28f to -96f, 21f to -97f,
            16f to -88f, 9f to -79f, 15f to -93f, 23f to -106f, 32f to -117f, 40f to -124f,
            49f to -125f, 58f to -136f, 60f to -150f, 64f to -165f
        ),
        // Greenland
        true to listOf(
            82f to -35f, 76f to -18f, 66f to -36f, 60f to -44f, 68f to -53f, 77f to -68f, 82f to -52f
        ),
        // South America
        false to listOf(
            11f to -75f, 10f to -62f, 4f to -52f, -5f to -35f, -15f to -39f, -23f to -43f,
            -34f to -53f, -45f to -65f, -55f to -68f, -52f to -75f, -38f to -73f, -20f to -70f,
            -5f to -81f, 4f to -77f
        ),
        // Australia
        false to listOf(
            -12f to 131f, -12f to 136f, -16f to 137f, -11f to 142f, -19f to 147f, -28f to 153f,
            -38f to 149f, -38f to 141f, -32f to 133f, -34f to 115f, -22f to 114f, -16f to 123f
        ),
        // New Zealand
        false to listOf(
            -35f to 173f, -40f to 177f, -46f to 168f, -43f to 170f
        ),
        // Antarctica
        true to listOf(
            -68f to -60f, -72f to -10f, -70f to 30f, -68f to 75f, -66f to 120f,
            -71f to 165f, -77f to -160f, -74f to -110f
        )
    )

    fun setOnRegionTappedListener(listener: (EarthRegionImpact) -> Unit) {
        onRegionTapped = listener
    }

    fun setClimateSimulation(result: ClimateSimulationResult) {
        globalTempRiseC = result.globalTempRiseC
        arcticIcePercent = result.arcticIceRemainingPercent
        updateAccessibilitySummary()
        refreshGlobeShaders()
        invalidate()
    }

    private fun updateAccessibilitySummary() {
        val regionName = EarthRegionsData.byId(selectedRegionId).name
        contentDescription = String.format(
            Locale.US,
            "Interactive 3D Earth globe focused on %s. Projected global warming +%.1f°C, Arctic sea ice %d%%. Drag to rotate or pinch to zoom.",
            regionName,
            globalTempRiseC,
            arcticIcePercent
        )
    }

    fun setAutoSpin(enabled: Boolean) {
        autoSpinEnabled = enabled
        Choreographer.getInstance().removeFrameCallback(autoSpinFrameCallback)
        lastFrameTimeNanos = 0L
        if (enabled) {
            Choreographer.getInstance().postFrameCallback(autoSpinFrameCallback)
        }
    }

    fun isAutoSpinEnabled(): Boolean = autoSpinEnabled

    private fun animateZoomTo(targetZoom: Float) {
        focusAnimator?.cancel()
        val startZoom = zoomScale
        val endZoom = targetZoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        focusAnimator = ValueAnimator.ofFloat(startZoom, endZoom).apply {
            duration = 260L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                zoomScale = it.animatedValue as Float
                refreshGlobeShaders()
                invalidate()
            }
            start()
        }
    }

    fun focusRegion(region: EarthRegionImpact, animate: Boolean = true) {
        selectedRegionId = region.id
        updateAccessibilitySummary()
        focusAnimator?.cancel()

        val targetZoom = when (region.id) {
            "um" -> 2.4f
            "malaysia" -> 1.75f
            else -> 1.0f
        }

        if (!animate) {
            centerLat = region.lat.coerceIn(-80f, 80f)
            centerLon = normalizeLon(region.lon)
            zoomScale = targetZoom
            refreshGlobeShaders()
            invalidate()
            return
        }

        val startLat = centerLat
        val startLon = centerLon
        val startZoom = zoomScale
        val endLat = region.lat.coerceIn(-80f, 80f)
        val deltaLon = shortestLonDelta(startLon, region.lon)

        focusAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 520L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                centerLat = startLat + (endLat - startLat) * f
                centerLon = normalizeLon(startLon + deltaLon * f)
                zoomScale = startZoom + (targetZoom - startZoom) * f
                refreshGlobeShaders()
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        Choreographer.getInstance().removeFrameCallback(autoSpinFrameCallback)
        lastFrameTimeNanos = 0L
        focusAnimator?.cancel()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeight = (276 * density).toInt()
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            wasDoubleTap = false
            hadMultiTouchInGesture = false
            isDragging = false
            lastTouchX = event.x
            lastTouchY = event.y
            downTouchX = event.x
            downTouchY = event.y
            parent?.requestDisallowInterceptTouchEvent(true)
        } else if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN || event.pointerCount > 1) {
            hadMultiTouchInGesture = true
            isDragging = true
            parent?.requestDisallowInterceptTouchEvent(true)
        }

        scaleDetector.onTouchEvent(event)
        if (!hadMultiTouchInGesture) {
            gestureDetector.onTouchEvent(event)
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // Only cancel an in-flight focus animation if this tap didn't just trigger double-tap zoom
                if (!wasDoubleTap) {
                    focusAnimator?.cancel()
                }
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> {
                // Prevent any sudden jump when one finger lifts before the other during pinch-to-zoom
                hadMultiTouchInGesture = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (hadMultiTouchInGesture || isScaling || wasDoubleTap || event.pointerCount > 1) {
                    return true
                }
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                if (!isDragging && hypot((event.x - downTouchX).toDouble(), (event.y - downTouchY).toDouble()) > 8f * density) {
                    isDragging = true
                }
                if (isDragging) {
                    val dragSpeed = 0.42f / zoomScale.coerceAtLeast(1f)
                    centerLon = normalizeLon(centerLon - dx * dragSpeed)
                    centerLat = (centerLat + dy * dragSpeed).coerceIn(-82f, 82f)
                    invalidate()
                }
                lastTouchX = event.x
                lastTouchY = event.y
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                isDragging = false
                isScaling = false
                hadMultiTouchInGesture = false
                wasDoubleTap = false
                if (autoSpinEnabled) {
                    Choreographer.getInstance().removeFrameCallback(autoSpinFrameCallback)
                    lastFrameTimeNanos = 0L
                    Choreographer.getInstance().postFrameCallback(autoSpinFrameCallback)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        bgRect.set(0f, 0f, w.toFloat(), h.toFloat())
        viewportClipPath.reset()
        viewportClipPath.addRoundRect(bgRect, 14f * density, 14f * density, Path.Direction.CW)
        refreshGlobeShaders()
    }

    private fun refreshGlobeShaders() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val topSpace = Color.rgb(7, 15, 34)
        val botSpace = when {
            globalTempRiseC >= 3.0 -> Color.rgb(58, 18, 26)
            globalTempRiseC >= 2.0 -> Color.rgb(34, 24, 52)
            else -> Color.rgb(12, 32, 62)
        }
        bgPaint.shader = LinearGradient(0f, 0f, 0f, h, topSpace, botSpace, Shader.TileMode.CLAMP)

        val cx = w * 0.5f
        val cy = h * 0.49f
        val baseRx = minOf(w * 0.42f, h * 0.39f)
        val rx = baseRx * zoomScale
        val ry = rx * 0.985f

        val heatFactor = ((globalTempRiseC - 1.2) / 2.6).toFloat().coerceIn(0f, 1f)
        val haloColor = blendColor(Color.rgb(66, 165, 245), Color.rgb(255, 87, 34), heatFactor)
        haloPaint.shader = RadialGradient(
            cx,
            cy,
            rx * 1.18f,
            intArrayOf(
                Color.argb(125, Color.red(haloColor), Color.green(haloColor), Color.blue(haloColor)),
                Color.argb(45, Color.red(haloColor), Color.green(haloColor), Color.blue(haloColor)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0.76f, 0.90f, 1.0f),
            Shader.TileMode.CLAMP
        )

        oceanPaint.shader = RadialGradient(
            cx - rx * 0.30f,
            cy - ry * 0.30f,
            rx * 1.38f,
            intArrayOf(
                Color.rgb(41, 148, 224),
                Color.rgb(18, 92, 168),
                Color.rgb(8, 40, 84)
            ),
            floatArrayOf(0.0f, 0.58f, 1.0f),
            Shader.TileMode.CLAMP
        )

        limbShadowPaint.shader = RadialGradient(
            cx - rx * 0.22f,
            cy - ry * 0.22f,
            rx * 1.06f,
            intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(115, 0, 8, 24)),
            floatArrayOf(0f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun performClick(): Boolean = super.performClick()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // 1. Deep space backdrop
        canvas.drawRoundRect(bgRect, 14f * density, 14f * density, bgPaint)

        for ((sx, sy) in stars) {
            canvas.drawCircle(sx * w, sy * h, 1.3f * density, starPaint)
        }

        // Clip everything inside the rounded space viewport so zoomed globe stays neatly framed
        canvas.save()
        canvas.clipPath(viewportClipPath)

        // Spheroid geometry (slightly oblate polar axis: 0.985) scaled by zoomScale
        val cx = w * 0.5f
        val cy = h * 0.49f
        val baseRx = minOf(w * 0.42f, h * 0.39f)
        val rx = baseRx * zoomScale
        val ry = rx * 0.985f

        // 2. Atmospheric limb glow
        val heatFactor = ((globalTempRiseC - 1.2) / 2.6).toFloat().coerceIn(0f, 1f)
        val haloColor = blendColor(Color.rgb(66, 165, 245), Color.rgb(255, 87, 34), heatFactor)
        canvas.drawCircle(cx, cy, rx * 1.18f, haloPaint)

        // 3. Clip inside the 3D spheroid
        sphereRect.set(cx - rx, cy - ry, cx + rx, cy + ry)
        clipPath.reset()
        clipPath.addOval(sphereRect, Path.Direction.CW)

        canvas.save()
        canvas.clipPath(clipPath)

        // 3D sunlit ocean radial gradient
        canvas.drawOval(sphereRect, oceanPaint)

        // 4. High-precision 3D latitude/longitude graticule
        drawGraticule(canvas, cx, cy, rx, ry)

        // 5. Detailed 3D projected continents (with subtle warming tint on land)
        val warmLandColor = blendColor(Color.rgb(67, 160, 71), Color.rgb(168, 126, 62), heatFactor * 0.65f)
        for ((isIceLand, coords) in continentPolygons) {
            landFillPaint.color = if (isIceLand) Color.rgb(232, 244, 252) else warmLandColor
            drawSphericalPolygon(canvas, coords, cx, cy, rx, ry, landFillPaint, landStrokePaint)
        }

        // 6. Dynamic Arctic Sea-Ice Pack (zero-allocation preallocated buffers)
        val baseIceLat = (87.5f - (arcticIcePercent / 100f) * 11.5f).coerceIn(74f, 88f)
        if (arcticIcePercent > 8) {
            for (i in 0 until 24) {
                arcticLatsBuffer[i] = (baseIceLat + arcticLobeOffsets[i]).coerceIn(71f, 88.5f)
            }
            drawSphericalArrays(canvas, arcticLatsBuffer, arcticLonsBuffer, 24, cx, cy, rx, ry, iceFillPaint, iceEdgePaint)
        }

        // 7. Dynamic global warming thermal veil over the spheroid
        if (heatFactor > 0.1f) {
            thermalOverlayPaint.color = Color.argb((heatFactor * 62f).toInt(), 255, 82, 34)
            canvas.drawOval(sphereRect, thermalOverlayPaint)
        }

        // 8. 3D limb shading overlay for spherical depth
        canvas.drawOval(sphereRect, limbShadowPaint)

        canvas.restore()

        // Crisp atmospheric rim
        sphereRimPaint.color = Color.argb(165, Color.red(haloColor), Color.green(haloColor), Color.blue(haloColor))
        canvas.drawOval(sphereRect, sphereRimPaint)

        // 9. Interactive 3D Region Pins (two-pass draw without sorting allocation)
        visiblePinCount = 0
        val regions = EarthRegionsData.allRegions
        var selectedRegionRef: EarthRegionImpact? = null
        for (i in regions.indices) {
            val region = regions[i]
            if (region.id == selectedRegionId) {
                selectedRegionRef = region
                continue
            }
            drawRegionPin(canvas, region, isSelected = false, cx = cx, cy = cy, rx = rx, ry = ry)
        }
        if (selectedRegionRef != null) {
            drawRegionPin(canvas, selectedRegionRef, isSelected = true, cx = cx, cy = cy, rx = rx, ry = ry)
        }

        // 10. Top-left live temperature & zoom HUD
        canvas.restore()

        val hudText = String.format(
            Locale.US,
            "Global +%.1f°C • Arctic Ice %d%% • %.1f×",
            globalTempRiseC,
            arcticIcePercent,
            zoomScale
        )
        canvas.drawText(hudText, 12f * density, 20f * density, hudPaint)

        // Bottom hint
        canvas.drawText(
            "Drag to spin • Pinch or double-tap to zoom • Tap any pin",
            w * 0.5f,
            h - 9f * density,
            hintPaint
        )
    }

    private fun drawRegionPin(
        canvas: Canvas,
        region: EarthRegionImpact,
        isSelected: Boolean,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float
    ) {
        projectInto(region.lat, region.lon, cx, cy, rx, ry, pointOut)
        val px = pointOut[0]
        val py = pointOut[1]
        val pz = pointOut[2]
        if (pz <= 0.12f) return

        if (visiblePinCount < pinIds.size) {
            pinIds[visiblePinCount] = region.id
            pinXs[visiblePinCount] = px
            pinYs[visiblePinCount] = py
            visiblePinCount++
        }

        val isLocal = region.group == RegionGroup.LOCAL
        val pinColor = when {
            isSelected -> Color.rgb(255, 213, 79)
            isLocal -> Color.rgb(255, 193, 7)
            region.group == RegionGroup.OCEANS -> Color.rgb(129, 212, 250)
            else -> Color.rgb(165, 214, 167)
        }

        if (isSelected) {
            pinHaloPaint.color = Color.argb(115, 255, 213, 79)
            canvas.drawCircle(px, py, 12f * density, pinHaloPaint)
            pinPaint.color = pinColor
            canvas.drawCircle(px, py, 5.5f * density, pinPaint)
            canvas.drawCircle(px, py, 5.5f * density, pinRingPaint)

            val text = shortPinName(region)
            val textW = selectedLabelPaint.measureText(text)
            val pillPadH = 7f * density
            val pillH = 17f * density
            val pillBottom = py - 8f * density
            val pillTop = pillBottom - pillH
            canvas.drawRoundRect(
                px - textW / 2f - pillPadH,
                pillTop,
                px + textW / 2f + pillPadH,
                pillBottom,
                8f * density,
                8f * density,
                labelPillPaint
            )
            canvas.drawText(text, px, pillBottom - 4.5f * density, selectedLabelPaint)
        } else {
            pinPaint.color = pinColor
            val r = if (isLocal) 4.2f * density else 3.2f * density
            canvas.drawCircle(px, py, r, pinPaint)
            if (pz > 0.45f) {
                canvas.drawText(shortPinName(region), px, py - 6f * density, labelPaint)
            }
        }
    }

    private fun drawGraticule(canvas: Canvas, cx: Float, cy: Float, rx: Float, ry: Float) {
        for (i in parallels.indices) {
            val lat = parallels[i]
            linePath.reset()
            var started = false
            var lon = -180f
            while (lon <= 180f) {
                projectInto(lat, lon, cx, cy, rx, ry, pointOut)
                if (pointOut[2] > 0f) {
                    if (!started) {
                        linePath.moveTo(pointOut[0], pointOut[1])
                        started = true
                    } else {
                        linePath.lineTo(pointOut[0], pointOut[1])
                    }
                } else {
                    started = false
                }
                lon += 8f
            }
            canvas.drawPath(linePath, if (lat == 0f) equatorPaint else graticulePaint)
        }

        var lon = -180f
        while (lon < 180f) {
            linePath.reset()
            var started = false
            var lat = -84f
            while (lat <= 84f) {
                projectInto(lat, lon, cx, cy, rx, ry, pointOut)
                if (pointOut[2] > 0f) {
                    if (!started) {
                        linePath.moveTo(pointOut[0], pointOut[1])
                        started = true
                    } else {
                        linePath.lineTo(pointOut[0], pointOut[1])
                    }
                } else {
                    started = false
                }
                lat += 8f
            }
            canvas.drawPath(linePath, graticulePaint)
            lon += 30f
        }
    }

    private fun ensureProjCapacity(size: Int) {
        if (size > projXsBuffer.size) {
            projXsBuffer = FloatArray(size)
            projYsBuffer = FloatArray(size)
            projZsBuffer = FloatArray(size)
        }
    }

    private fun drawSphericalPolygon(
        canvas: Canvas,
        coords: List<Pair<Float, Float>>,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        fillPaint: Paint,
        strokePaint: Paint?
    ) {
        val count = coords.size
        if (count < 3) return
        ensureProjCapacity(count)
        var anyFront = false
        for (i in 0 until count) {
            val pair = coords[i]
            projectInto(pair.first, pair.second, cx, cy, rx, ry, pointOut)
            projXsBuffer[i] = pointOut[0]
            projYsBuffer[i] = pointOut[1]
            projZsBuffer[i] = pointOut[2]
            if (pointOut[2] > 0f) anyFront = true
        }
        if (!anyFront) return
        renderProjectedPolygon(canvas, count, cx, cy, rx, ry, fillPaint, strokePaint)
    }

    private fun drawSphericalArrays(
        canvas: Canvas,
        lats: FloatArray,
        lons: FloatArray,
        count: Int,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        fillPaint: Paint,
        strokePaint: Paint?
    ) {
        if (count < 3) return
        ensureProjCapacity(count)
        var anyFront = false
        for (i in 0 until count) {
            projectInto(lats[i], lons[i], cx, cy, rx, ry, pointOut)
            projXsBuffer[i] = pointOut[0]
            projYsBuffer[i] = pointOut[1]
            projZsBuffer[i] = pointOut[2]
            if (pointOut[2] > 0f) anyFront = true
        }
        if (!anyFront) return
        renderProjectedPolygon(canvas, count, cx, cy, rx, ry, fillPaint, strokePaint)
    }

    private fun renderProjectedPolygon(
        canvas: Canvas,
        count: Int,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        fillPaint: Paint,
        strokePaint: Paint?
    ) {
        polyPath.reset()
        for (idx in 0 until count) {
            val px = projXsBuffer[idx]
            val py = projYsBuffer[idx]
            val pz = projZsBuffer[idx]
            val clampedX: Float
            val clampedY: Float
            if (pz >= 0f) {
                clampedX = px
                clampedY = py
            } else {
                val dx = px - cx
                val dy = py - cy
                val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(0.001f)
                clampedX = cx + (dx / dist) * rx
                clampedY = cy + (dy / dist) * ry
            }
            if (idx == 0) polyPath.moveTo(clampedX, clampedY) else polyPath.lineTo(clampedX, clampedY)
        }
        polyPath.close()
        canvas.drawPath(polyPath, fillPaint)
        if (strokePaint != null) {
            canvas.drawPath(polyPath, strokePaint)
        }
    }

    private fun projectInto(
        latDeg: Float,
        lonDeg: Float,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        out: FloatArray
    ) {
        val lat = Math.toRadians(latDeg.toDouble())
        val lon = Math.toRadians(lonDeg.toDouble())
        val cLat = Math.toRadians(centerLat.toDouble())
        val cLon = Math.toRadians(centerLon.toDouble())
        val dLon = lon - cLon

        val cosLat = cos(lat)
        val sinLat = sin(lat)
        val cosCLat = cos(cLat)
        val sinCLat = sin(cLat)
        val cosDLon = cos(dLon)
        val sinDLon = sin(dLon)

        val x = (cosLat * sinDLon).toFloat()
        val y = (cosCLat * sinLat - sinCLat * cosLat * cosDLon).toFloat()
        val z = (sinCLat * sinLat + cosCLat * cosLat * cosDLon).toFloat()

        out[0] = cx + x * rx
        out[1] = cy - y * ry
        out[2] = z
    }

    private fun findNearestPin(x: Float, y: Float): String? {
        val hitRadius = 26f * density
        var bestId: String? = null
        var bestDist = hitRadius
        for (i in 0 until visiblePinCount) {
            val d = hypot((x - pinXs[i]).toDouble(), (y - pinYs[i]).toDouble()).toFloat()
            if (d < bestDist) {
                bestDist = d
                bestId = pinIds[i]
            }
        }
        return bestId
    }

    private fun shortPinName(region: EarthRegionImpact): String = when (region.id) {
        "um" -> "UM Campus"
        "malaysia" -> "Malaysia"
        "north_america" -> "N. America"
        "south_america" -> "S. America"
        "pacific" -> "Pacific"
        "atlantic" -> "Atlantic"
        "indian" -> "Indian Ocean"
        "southern" -> "Southern"
        "arctic" -> "Arctic"
        else -> region.name
    }

    companion object {
        private const val MIN_ZOOM = 1.0f
        private const val MAX_ZOOM = 3.2f
        private const val AUTO_SPIN_DEG_PER_SEC = 32f
    }

    private fun normalizeLon(lon: Float): Float {
        var res = ((lon + 180f) % 360f + 360f) % 360f - 180f
        if (res < -180f) res += 360f
        return res
    }

    private fun shortestLonDelta(from: Float, to: Float): Float {
        var diff = ((to - from + 540f) % 360f) - 180f
        if (diff < -180f) diff += 360f
        return diff
    }

    private fun blendColor(c1: Int, c2: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * t).toInt()
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * t).toInt()
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * t).toInt()
        return Color.rgb(r, g, b)
    }
}
