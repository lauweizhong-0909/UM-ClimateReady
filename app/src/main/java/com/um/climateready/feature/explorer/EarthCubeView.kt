package com.um.climateready.feature.explorer

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Interactive 3D Earth Cube rendered natively on Android Canvas.
 * Supports 360-degree touch-drag rotation, smooth animated rotation to any
 * selected region (UM, Malaysia, 7 continents, 5 oceans), face tap selection,
 * and optional gentle auto-spin.
 */
class EarthCubeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class Vec3(val x: Float, val y: Float, val z: Float)
    private data class Point2D(val x: Float, val y: Float)

    private data class CubeFace(
        val index: Int,
        val vertexIndices: IntArray,
        val title: String,
        val subtitle: String,
        val baseColor: Int,
        val landColor: Int,
        val landPolygons: List<List<Pair<Float, Float>>>,
        val pinUv: Pair<Float, Float>? = null,
        val pinLabel: String? = null
    )

    private val density = resources.displayMetrics.density

    private var rotX: Float = -14f
    private var rotY: Float = -12f
    private var highlightedFaceIndex: Int = 0
    private var warmingLevel: Int = 1 // 1 = +1.5C, 2 = +2.0C, 3 = +3.0C
    private var autoSpinEnabled: Boolean = false

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var downTouchX = 0f
    private var downTouchY = 0f
    private var isDragging = false

    private var focusAnimator: ValueAnimator? = null
    private var onFaceTapped: ((Int) -> Unit)? = null

    private val autoSpinRunnable = object : Runnable {
        override fun run() {
            if (autoSpinEnabled && !isDragging) {
                rotY = (rotY + 0.55f) % 360f
                invalidate()
                postDelayed(this, 16L)
            }
        }
    }

    // 8 corners of a unit cube (-1..1)
    private val vertices = arrayOf(
        Vec3(-1f, -1f, 1f),  // 0: front-top-left
        Vec3(1f, -1f, 1f),   // 1: front-top-right
        Vec3(1f, 1f, 1f),    // 2: front-bottom-right
        Vec3(-1f, 1f, 1f),   // 3: front-bottom-left
        Vec3(-1f, -1f, -1f), // 4: back-top-left
        Vec3(1f, -1f, -1f),  // 5: back-top-right
        Vec3(1f, 1f, -1f),   // 6: back-bottom-right
        Vec3(-1f, 1f, -1f)   // 7: back-bottom-left
    )

    // 6 Earth Cube faces with stylized landmass polygons in normalized (u, v) face space
    private val faces = listOf(
        // 0: Front — Asia, Malaysia, UM & Indian Ocean
        CubeFace(
            index = 0,
            vertexIndices = intArrayOf(0, 1, 2, 3),
            title = "Asia • MY • UM",
            subtitle = "Indian Ocean",
            baseColor = Color.rgb(21, 101, 192),
            landColor = Color.rgb(67, 160, 71),
            landPolygons = listOf(
                // Stylized Asia + Southeast Asia peninsula
                listOf(0.14f to 0.14f, 0.84f to 0.12f, 0.86f to 0.44f, 0.66f to 0.54f, 0.54f to 0.72f, 0.44f to 0.68f, 0.46f to 0.50f, 0.24f to 0.52f, 0.12f to 0.34f),
                // Borneo / Maritime SE Asia
                listOf(0.58f to 0.64f, 0.72f to 0.62f, 0.74f to 0.76f, 0.60f to 0.76f)
            ),
            pinUv = 0.52f to 0.65f,
            pinLabel = "UM"
        ),
        // 1: Right — Pacific Ocean & Oceania
        CubeFace(
            index = 1,
            vertexIndices = intArrayOf(1, 5, 6, 2),
            title = "Pacific & Oceania",
            subtitle = "Australia & Islands",
            baseColor = Color.rgb(13, 71, 161),
            landColor = Color.rgb(102, 187, 106),
            landPolygons = listOf(
                // Stylized Australia
                listOf(0.24f to 0.56f, 0.56f to 0.52f, 0.62f to 0.74f, 0.42f to 0.80f, 0.22f to 0.72f),
                // New Zealand / Pacific Isles
                listOf(0.70f to 0.72f, 0.78f to 0.68f, 0.76f to 0.82f, 0.68f to 0.80f)
            )
        ),
        // 2: Back — North & South America + Atlantic
        CubeFace(
            index = 2,
            vertexIndices = intArrayOf(5, 4, 7, 6),
            title = "Americas",
            subtitle = "N & S America • Atlantic",
            baseColor = Color.rgb(25, 118, 210),
            landColor = Color.rgb(56, 142, 60),
            landPolygons = listOf(
                // North America
                listOf(0.18f to 0.14f, 0.62f to 0.14f, 0.54f to 0.44f, 0.38f to 0.48f, 0.22f to 0.36f),
                // South America
                listOf(0.46f to 0.50f, 0.74f to 0.56f, 0.64f to 0.86f, 0.50f to 0.88f, 0.44f to 0.64f)
            )
        ),
        // 3: Left — Europe & Africa
        CubeFace(
            index = 3,
            vertexIndices = intArrayOf(4, 0, 3, 7),
            title = "Europe & Africa",
            subtitle = "Atlantic & Indian",
            baseColor = Color.rgb(21, 101, 192),
            landColor = Color.rgb(76, 175, 80),
            landPolygons = listOf(
                // Europe
                listOf(0.28f to 0.14f, 0.72f to 0.14f, 0.70f to 0.34f, 0.32f to 0.36f),
                // Africa
                listOf(0.28f to 0.40f, 0.70f to 0.42f, 0.64f to 0.68f, 0.50f to 0.86f, 0.38f to 0.70f, 0.26f to 0.52f)
            )
        ),
        // 4: Top — Arctic Ocean
        CubeFace(
            index = 4,
            vertexIndices = intArrayOf(4, 5, 1, 0),
            title = "Arctic Ocean",
            subtitle = "North Pole Sea Ice",
            baseColor = Color.rgb(2, 119, 189),
            landColor = Color.rgb(225, 245, 254),
            landPolygons = listOf(
                listOf(0.26f to 0.26f, 0.74f to 0.28f, 0.78f to 0.68f, 0.48f to 0.78f, 0.22f to 0.58f)
            )
        ),
        // 5: Bottom — Antarctica & Southern Ocean
        CubeFace(
            index = 5,
            vertexIndices = intArrayOf(3, 2, 6, 7),
            title = "Antarctica",
            subtitle = "Southern Ocean",
            baseColor = Color.rgb(1, 87, 155),
            landColor = Color.rgb(236, 239, 241),
            landPolygons = listOf(
                listOf(0.22f to 0.28f, 0.72f to 0.22f, 0.80f to 0.60f, 0.58f to 0.80f, 0.24f to 0.72f)
            )
        )
    )

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val landPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        color = Color.argb(150, 255, 255, 255)
    }
    private val highlightEdgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
        color = Color.rgb(255, 213, 79)
    }
    private val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.rgb(255, 193, 7)
    }
    private val pinHaloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(110, 255, 213, 79)
    }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 12f * density
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        setShadowLayer(3f * density, 0f, 1f * density, Color.argb(170, 0, 0, 0))
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(235, 232, 245, 255)
        textSize = 9.5f * density
        textAlign = Paint.Align.CENTER
        setShadowLayer(2f * density, 0f, 1f * density, Color.argb(170, 0, 0, 0))
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(200, 255, 255, 255)
        textSize = 10f * density
        textAlign = Paint.Align.CENTER
    }
    private val bgRect = RectF()
    private val facePath = Path()
    private val landPath = Path()

    // Cached projected visible faces for tap hit-testing
    private val renderedFaces = mutableListOf<Pair<Int, List<Point2D>>>()

    fun setOnFaceTappedListener(listener: (Int) -> Unit) {
        onFaceTapped = listener
    }

    fun setWarmingLevel(level: Int) {
        warmingLevel = level.coerceIn(1, 3)
        invalidate()
    }

    fun setAutoSpin(enabled: Boolean) {
        autoSpinEnabled = enabled
        removeCallbacks(autoSpinRunnable)
        if (enabled) {
            post(autoSpinRunnable)
        }
    }

    fun isAutoSpinEnabled(): Boolean = autoSpinEnabled

    fun rotateToRegion(region: EarthRegionImpact, animate: Boolean = true) {
        highlightedFaceIndex = region.cubeFaceIndex
        focusAnimator?.cancel()

        if (!animate) {
            rotX = region.targetRotX
            rotY = region.targetRotY
            invalidate()
            return
        }

        val startX = rotX
        val startY = rotY
        val deltaY = shortestAngleDelta(startY, region.targetRotY)
        val endX = region.targetRotX

        focusAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 480L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                rotX = startX + (endX - startX) * f
                rotY = startY + deltaY * f
                invalidate()
            }
            start()
        }
    }

    fun getRotationState(): Pair<Float, Float> = rotX to rotY

    fun restoreRotationState(x: Float, y: Float, faceIndex: Int) {
        rotX = x
        rotY = y
        highlightedFaceIndex = faceIndex
        invalidate()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(autoSpinRunnable)
        focusAnimator?.cancel()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeight = (250 * density).toInt()
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = resolveSize(desiredHeight, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                focusAnimator?.cancel()
                lastTouchX = event.x
                lastTouchY = event.y
                downTouchX = event.x
                downTouchY = event.y
                isDragging = false
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                if (hypot((event.x - downTouchX).toDouble(), (event.y - downTouchY).toDouble()) > 6f * density) {
                    isDragging = true
                }
                rotY = (rotY + dx * 0.45f) % 360f
                rotX = (rotX - dy * 0.45f).coerceIn(-85f, 85f)
                lastTouchX = event.x
                lastTouchY = event.y
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (!isDragging && event.actionMasked == MotionEvent.ACTION_UP) {
                    val tappedFace = findFaceAt(event.x, event.y)
                    if (tappedFace != null) {
                        highlightedFaceIndex = tappedFace
                        onFaceTapped?.invoke(tappedFace)
                        invalidate()
                    }
                    performClick()
                }
                isDragging = false
                if (autoSpinEnabled) {
                    removeCallbacks(autoSpinRunnable)
                    post(autoSpinRunnable)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        return super.performClick()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // Space backdrop with subtle warming-level glow
        bgRect.set(0f, 0f, w, h)
        val topSpace = Color.rgb(10, 22, 46)
        val bottomSpace = when (warmingLevel) {
            3 -> Color.rgb(74, 28, 36)
            2 -> Color.rgb(48, 38, 62)
            else -> Color.rgb(18, 46, 82)
        }
        bgPaint.shader = LinearGradient(0f, 0f, 0f, h, topSpace, bottomSpace, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(bgRect, 14f * density, 14f * density, bgPaint)

        // Transform all 8 vertices
        val radX = Math.toRadians(rotX.toDouble())
        val radY = Math.toRadians(rotY.toDouble())
        val cosX = cos(radX).toFloat()
        val sinX = sin(radX).toFloat()
        val cosY = cos(radY).toFloat()
        val sinY = sin(radY).toFloat()

        val transformed = Array(vertices.size) { i ->
            val v = vertices[i]
            // Rotate around Y first, then X
            val x1 = v.x * cosY + v.z * sinY
            val z1 = -v.x * sinY + v.z * cosY
            val y2 = v.y * cosX - z1 * sinX
            val z2 = v.y * sinX + z1 * cosX
            Vec3(x1, y2, z2)
        }

        val cx = w * 0.5f
        val cy = h * 0.47f
        val cubeScale = minOf(w, h) * 0.29f
        val cameraDist = 4.2f

        val projected = Array(vertices.size) { i ->
            val v = transformed[i]
            val perspective = cameraDist / (cameraDist - v.z)
            Point2D(cx + v.x * cubeScale * perspective, cy + v.y * cubeScale * perspective)
        }

        // Back-face culling & Z-sort
        val visibleFaces = faces.mapNotNull { face ->
            val p0 = projected[face.vertexIndices[0]]
            val p1 = projected[face.vertexIndices[1]]
            val p2 = projected[face.vertexIndices[2]]
            // Screen-space 2D cross product (clockwise/counter-clockwise visibility)
            val cross = (p1.x - p0.x) * (p2.y - p0.y) - (p1.y - p0.y) * (p2.x - p0.x)
            if (cross <= 0f) return@mapNotNull null

            val avgZ = face.vertexIndices.map { transformed[it].z }.average().toFloat()
            Triple(face, avgZ, face.vertexIndices.map { projected[it] })
        }.sortedBy { it.second }

        renderedFaces.clear()

        for ((face, avgZ, pts) in visibleFaces) {
            renderedFaces.add(face.index to pts)

            // Subtle directional shading based on face depth
            val shade = (0.74f + ((avgZ + 1f) * 0.16f)).coerceIn(0.68f, 1.08f)
            facePaint.color = shadeColor(face.baseColor, shade)

            facePath.reset()
            facePath.moveTo(pts[0].x, pts[0].y)
            facePath.lineTo(pts[1].x, pts[1].y)
            facePath.lineTo(pts[2].x, pts[2].y)
            facePath.lineTo(pts[3].x, pts[3].y)
            facePath.close()
            canvas.drawPath(facePath, facePaint)

            // Draw stylized landmass polygons projected onto this face
            landPaint.color = shadeColor(face.landColor, shade)
            for (poly in face.landPolygons) {
                if (poly.size < 3) continue
                landPath.reset()
                poly.forEachIndexed { idx, (u, v) ->
                    val pt = bilinearPoint(pts, u, v)
                    if (idx == 0) landPath.moveTo(pt.x, pt.y) else landPath.lineTo(pt.x, pt.y)
                }
                landPath.close()
                canvas.drawPath(landPath, landPaint)
            }

            // Optional UM / Malaysia gold pin on Asia face
            face.pinUv?.let { (u, v) ->
                val pinPt = bilinearPoint(pts, u, v)
                canvas.drawCircle(pinPt.x, pinPt.y, 9f * density, pinHaloPaint)
                canvas.drawCircle(pinPt.x, pinPt.y, 4.5f * density, pinPaint)
                face.pinLabel?.let { label ->
                    canvas.drawText(label, pinPt.x, pinPt.y - 8f * density, subPaint)
                }
            }

            // Draw face border (highlighted gold if active region's face)
            val border = if (face.index == highlightedFaceIndex) highlightEdgePaint else edgePaint
            canvas.drawPath(facePath, border)

            // Face labels if face is sufficiently facing the viewer
            if (avgZ > 0.15f) {
                val center = bilinearPoint(pts, 0.5f, 0.45f)
                val subCenter = bilinearPoint(pts, 0.5f, 0.62f)
                canvas.drawText(face.title, center.x, center.y, titlePaint)
                canvas.drawText(face.subtitle, subCenter.x, subCenter.y, subPaint)
            }
        }

        // Bottom interaction hint
        canvas.drawText(
            "Drag to spin 3D Earth Cube • Tap any face or region below",
            w * 0.5f,
            h - 10f * density,
            hintPaint
        )
    }

    private fun bilinearPoint(pts: List<Point2D>, u: Float, v: Float): Point2D {
        val topX = pts[0].x + (pts[1].x - pts[0].x) * u
        val topY = pts[0].y + (pts[1].y - pts[0].y) * u
        val botX = pts[3].x + (pts[2].x - pts[3].x) * u
        val botY = pts[3].y + (pts[2].y - pts[3].y) * u
        return Point2D(topX + (botX - topX) * v, topY + (botY - topY) * v)
    }

    private fun shadeColor(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun shortestAngleDelta(from: Float, to: Float): Float {
        var diff = ((to - from + 540f) % 360f) - 180f
        if (diff < -180f) diff += 360f
        return diff
    }

    private fun findFaceAt(x: Float, y: Float): Int? {
        // Check front-most faces first
        for (i in renderedFaces.indices.reversed()) {
            val (faceIdx, pts) = renderedFaces[i]
            if (isPointInQuad(x, y, pts)) return faceIdx
        }
        return null
    }

    private fun isPointInQuad(x: Float, y: Float, pts: List<Point2D>): Boolean {
        var inside = false
        var j = pts.size - 1
        for (i in pts.indices) {
            val xi = pts[i].x
            val yi = pts[i].y
            val xj = pts[j].x
            val yj = pts[j].y
            val intersect = ((yi > y) != (yj > y)) &&
                (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { abs(it) > 0.0001f } ?: 0.0001f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }
}
