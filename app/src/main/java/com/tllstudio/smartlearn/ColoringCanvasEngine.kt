package com.tllstudio.smartlearn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hardware-friendly high-FPS offscreen Bitmap Coloring & Mandala Engine:
 * - Supports razor-sharp Scanline Flood-Fill that respects black line-art boundaries cleanly
 * - Supports 6 realistic tools: Paint Bucket, Wax Crayon, Colored Pencil, Glossy Brush, Magic Rainbow Glitter, Clean Eraser
 * - Line-art stays on a separate transparent alpha overlay so strokes NEVER overwrite outlines
 * - Supports 20-step compressed Undo snapshots and instant full composite PNG export
 */
class ColoringCanvasEngine(
    val width: Int = 760,
    val height: Int = 1040
) {
    // Mutable paint layer (white background + user colors)
    val paintBitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val paintCanvas = AndroidCanvas(paintBitmap)

    // Crisp transparent line-art overlay (only dark outlines have alpha > 0)
    val lineArtOverlay: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

    // Boolean barrier mask: true = black outline pixel (flood fill stops here)
    private val barrierMask = BooleanArray(width * height)
    private var hasLineArt: Boolean = false

    private val undoStack = ArrayDeque<ByteArray>()
    private val maxUndoSteps = 20

    private var rainbowHue = 0f

    init {
        paintCanvas.drawColor(AndroidColor.WHITE)
    }

    fun loadAssetLineArt(context: Context, assetPath: String) {
        clearPaint(pushUndo = false)
        undoStack.clear()
        lineArtOverlay.eraseColor(AndroidColor.TRANSPARENT)
        barrierMask.fill(false)
        hasLineArt = false

        if (assetPath.isBlank()) return
        try {
            val raw = context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) } ?: return
            installLineArtFromBitmap(raw)
            raw.recycle()
        } catch (_: Exception) {
        }
    }

    fun loadProceduralMandala(mandalaId: String) {
        clearPaint(pushUndo = false)
        undoStack.clear()
        lineArtOverlay.eraseColor(AndroidColor.TRANSPARENT)
        barrierMask.fill(false)

        val temp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(temp)
        c.drawColor(AndroidColor.WHITE)

        val cx = width / 2f
        val cy = height / 2f
        val maxR = minOf(width, height) * 0.44f

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val petals = when (mandalaId) {
            "lotus" -> 12
            "sunburst" -> 16
            "compass" -> 8
            "butterfly_wheel" -> 10
            "royal_crown" -> 12
            else -> 6 // snowflake
        }

        // Outer concentric rings
        c.drawCircle(cx, cy, maxR, strokePaint)
        c.drawCircle(cx, cy, maxR * 0.82f, strokePaint)
        c.drawCircle(cx, cy, maxR * 0.56f, strokePaint)
        c.drawCircle(cx, cy, maxR * 0.30f, strokePaint)
        c.drawCircle(cx, cy, maxR * 0.12f, strokePaint)

        // Radial spokes & geometric petals
        for (i in 0 until petals) {
            val angle = (2.0 * PI * i) / petals
            val nextAngle = (2.0 * PI * (i + 1)) / petals
            val midAngle = (angle + nextAngle) / 2.0

            val xOuter = cx + (maxR * cos(angle)).toFloat()
            val yOuter = cy + (maxR * sin(angle)).toFloat()
            val xInner = cx + (maxR * 0.12f * cos(angle)).toFloat()
            val yInner = cy + (maxR * 0.12f * sin(angle)).toFloat()
            c.drawLine(xInner, yInner, xOuter, yOuter, strokePaint)

            // Outer scalloped petal arch
            val p1x = cx + (maxR * 0.56f * cos(angle)).toFloat()
            val p1y = cy + (maxR * 0.56f * sin(angle)).toFloat()
            val p2x = cx + (maxR * 0.56f * cos(nextAngle)).toFloat()
            val p2y = cy + (maxR * 0.56f * sin(nextAngle)).toFloat()
            val tipX = cx + (maxR * 0.99f * cos(midAngle)).toFloat()
            val tipY = cy + (maxR * 0.99f * sin(midAngle)).toFloat()

            val petalPath = Path().apply {
                moveTo(p1x, p1y)
                quadTo(
                    cx + (maxR * 0.80f * cos(angle + (nextAngle - angle) * 0.25)).toFloat(),
                    cy + (maxR * 0.80f * sin(angle + (nextAngle - angle) * 0.25)).toFloat(),
                    tipX, tipY
                )
                quadTo(
                    cx + (maxR * 0.80f * cos(angle + (nextAngle - angle) * 0.75)).toFloat(),
                    cy + (maxR * 0.80f * sin(angle + (nextAngle - angle) * 0.75)).toFloat(),
                    p2x, p2y
                )
            }
            c.drawPath(petalPath, strokePaint)

            // Inner diamond/petal ornament
            val midR = maxR * 0.43f
            val dotX = cx + (midR * cos(midAngle)).toFloat()
            val dotY = cy + (midR * sin(midAngle)).toFloat()
            when (mandalaId) {
                "sunburst", "royal_crown" -> {
                    val dPath = Path().apply {
                        moveTo(cx + (maxR * 0.30f * cos(midAngle)).toFloat(), cy + (maxR * 0.30f * sin(midAngle)).toFloat())
                        lineTo(cx + (maxR * 0.44f * cos(angle)).toFloat(), cy + (maxR * 0.44f * sin(angle)).toFloat())
                        lineTo(cx + (maxR * 0.56f * cos(midAngle)).toFloat(), cy + (maxR * 0.56f * sin(midAngle)).toFloat())
                        lineTo(cx + (maxR * 0.44f * cos(nextAngle)).toFloat(), cy + (maxR * 0.44f * sin(nextAngle)).toFloat())
                        close()
                    }
                    c.drawPath(dPath, strokePaint)
                }
                else -> {
                    c.drawCircle(dotX, dotY, maxR * 0.085f, strokePaint)
                }
            }

            // Outer ring decorative gem circles
            val gemX = cx + (maxR * 0.70f * cos(midAngle)).toFloat()
            val gemY = cy + (maxR * 0.70f * sin(midAngle)).toFloat()
            c.drawCircle(gemX, gemY, maxR * 0.07f, strokePaint)
        }

        installLineArtFromBitmap(temp)
        temp.recycle()
    }

    private fun installLineArtFromBitmap(source: Bitmap) {
        val scaled = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val sc = AndroidCanvas(scaled)
        sc.drawColor(AndroidColor.WHITE)

        // Aspect-fit with 24px margin inside the canvas
        val margin = 24f
        val availW = width - margin * 2
        val availH = height - margin * 2
        val scale = minOf(availW / source.width.toFloat(), availH / source.height.toFloat())
        val drawW = source.width * scale
        val drawH = source.height * scale
        val left = (width - drawW) / 2f
        val top = (height - drawH) / 2f

        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        sc.drawBitmap(source, null, RectF(left, top, left + drawW, top + drawH), p)

        val pixels = IntArray(width * height)
        scaled.getPixels(pixels, 0, width, 0, 0, width, height)
        scaled.recycle()

        val overlayPixels = IntArray(width * height)
        for (i in pixels.indices) {
            val px = pixels[i]
            val r = AndroidColor.red(px)
            val g = AndroidColor.green(px)
            val b = AndroidColor.blue(px)
            val lum = (r * 299 + g * 587 + b * 114) / 1000
            if (lum < 185) {
                // Dark line-art pixel -> barrier + crisp dark outline on overlay
                barrierMask[i] = true
                val alpha = ((205 - lum) * 255 / 150).coerceIn(140, 255)
                overlayPixels[i] = AndroidColor.argb(alpha, 18, 22, 30)
            } else {
                barrierMask[i] = false
                overlayPixels[i] = AndroidColor.TRANSPARENT
            }
        }
        lineArtOverlay.setPixels(overlayPixels, 0, width, 0, 0, width, height)
        hasLineArt = true
    }

    fun pushUndoSnapshot() {
        try {
            val baos = ByteArrayOutputStream()
            paintBitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
            if (undoStack.size >= maxUndoSteps) {
                undoStack.removeFirst()
            }
            undoStack.addLast(baos.toByteArray())
        } catch (_: Exception) {
        }
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()

    fun undo(): Boolean {
        val snap = undoStack.removeLastOrNull() ?: return false
        return try {
            val restored = BitmapFactory.decodeByteArray(snap, 0, snap.size) ?: return false
            paintCanvas.drawBitmap(restored, 0f, 0f, null)
            restored.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun clearPaint(pushUndo: Boolean = true) {
        if (pushUndo) pushUndoSnapshot()
        paintCanvas.drawColor(AndroidColor.WHITE)
    }

    /**
     * Ultra-fast Non-Recursive Scanline Flood Fill (Bucket Tool).
     * Respects crisp black outlines cleanly and handles anti-aliased edge dilation by 1px so zero white halo appears!
     */
    fun floodFillAt(nx: Float, ny: Float, fillColorArgb: Int): Boolean {
        val sx = (nx * width).toInt().coerceIn(0, width - 1)
        val sy = (ny * height).toInt().coerceIn(0, height - 1)
        val startIdx = sy * width + sx
        if (hasLineArt && barrierMask[startIdx]) return false

        val pixels = IntArray(width * height)
        paintBitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val targetColor = pixels[startIdx]
        if (targetColor == fillColorArgb) return false

        pushUndoSnapshot()

        val visited = BooleanArray(width * height)
        val stackX = IntArray(width * height)
        val stackY = IntArray(width * height)
        var sp = 0
        stackX[sp] = sx
        stackY[sp] = sy
        sp++

        fun matches(idx: Int): Boolean {
            if (visited[idx]) return false
            if (hasLineArt && barrierMask[idx]) return false
            return colorClose(pixels[idx], targetColor)
        }

        while (sp > 0) {
            sp--
            val cx = stackX[sp]
            val cy = stackY[sp]
            var lx = cx
            val rowOffset = cy * width
            while (lx >= 0 && matches(rowOffset + lx)) {
                lx--
            }
            lx++
            var rx = cx
            while (rx < width && matches(rowOffset + rx)) {
                rx++
            }
            rx--

            var spanAbove = false
            var spanBelow = false
            for (x in lx..rx) {
                val idx = rowOffset + x
                pixels[idx] = fillColorArgb
                visited[idx] = true

                if (cy > 0) {
                    val upIdx = idx - width
                    val upMatch = matches(upIdx)
                    if (!spanAbove && upMatch) {
                        if (sp < stackX.size) {
                            stackX[sp] = x
                            stackY[sp] = cy - 1
                            sp++
                        }
                        spanAbove = true
                    } else if (spanAbove && !upMatch) {
                        spanAbove = false
                    }
                }
                if (cy < height - 1) {
                    val downIdx = idx + width
                    val downMatch = matches(downIdx)
                    if (!spanBelow && downMatch) {
                        if (sp < stackX.size) {
                            stackX[sp] = x
                            stackY[sp] = cy + 1
                            sp++
                        }
                        spanBelow = true
                    } else if (spanBelow && !downMatch) {
                        spanBelow = false
                    }
                }
            }
        }

        // 1px halo-sealer: fill immediate barrier-adjacent pixels under the line-art overlay so fills look studio-clean!
        if (hasLineArt) {
            for (y in 1 until height - 1) {
                val rOff = y * width
                for (x in 1 until width - 1) {
                    val i = rOff + x
                    if (barrierMask[i] && (visited[i - 1] || visited[i + 1] || visited[i - width] || visited[i + width])) {
                        pixels[i] = fillColorArgb
                    }
                }
            }
        }

        paintBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return true
    }

    private fun colorClose(c1: Int, c2: Int): Boolean {
        val dr = kotlin.math.abs(AndroidColor.red(c1) - AndroidColor.red(c2))
        val dg = kotlin.math.abs(AndroidColor.green(c1) - AndroidColor.green(c2))
        val db = kotlin.math.abs(AndroidColor.blue(c1) - AndroidColor.blue(c2))
        return dr + dg + db < 42
    }

    fun drawStrokeSegment(
        nx1: Float,
        ny1: Float,
        nx2: Float,
        ny2: Float,
        tool: ArtBrushTool,
        colorArgb: Int,
        isRainbow: Boolean,
        brushRadiusPx: Float
    ) {
        val x1 = nx1 * width
        val y1 = ny1 * height
        val x2 = nx2 * width
        val y2 = ny2 * height

        val activeColor = when {
            tool == ArtBrushTool.ERASER -> AndroidColor.WHITE
            isRainbow || tool == ArtBrushTool.MAGIC_GLITTER -> {
                rainbowHue = (rainbowHue + 4.5f) % 360f
                AndroidColor.HSVToColor(floatArrayOf(rainbowHue, 0.92f, 0.98f))
            }
            else -> colorArgb
        }

        when (tool) {
            ArtBrushTool.PENCIL -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = activeColor
                    style = Paint.Style.STROKE
                    strokeWidth = brushRadiusPx * 0.95f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    alpha = 235
                }
                paintCanvas.drawLine(x1, y1, x2, y2, p)
            }

            ArtBrushTool.CRAYON -> {
                // Organic grainy wax crayon texture along the segment
                val dist = hypot((x2 - x1).toDouble(), (y2 - y1).toDouble()).toFloat().coerceAtLeast(1f)
                val steps = (dist / 2.2f).toInt().coerceAtLeast(1)
                val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = activeColor
                    style = Paint.Style.FILL
                }
                val r = brushRadiusPx * 0.72f
                for (s in 0..steps) {
                    val t = s.toFloat() / steps
                    val cx = x1 + (x2 - x1) * t
                    val cy = y1 + (y2 - y1) * t
                    basePaint.alpha = 115
                    paintCanvas.drawCircle(cx, cy, r * 0.78f, basePaint)
                    // Wax grain speckles
                    basePaint.alpha = 210
                    for (g in 0 until 7) {
                        val ox = (Random.nextFloat() * 2f - 1f) * r
                        val oy = (Random.nextFloat() * 2f - 1f) * r
                        if (ox * ox + oy * oy <= r * r) {
                            paintCanvas.drawCircle(cx + ox, cy + oy, Random.nextFloat() * 2.8f + 1.2f, basePaint)
                        }
                    }
                }
            }

            ArtBrushTool.BRUSH -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = activeColor
                    style = Paint.Style.STROKE
                    strokeWidth = brushRadiusPx * 1.65f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    alpha = 245
                }
                paintCanvas.drawLine(x1, y1, x2, y2, p)
            }

            ArtBrushTool.MAGIC_GLITTER -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = activeColor
                    style = Paint.Style.STROKE
                    strokeWidth = brushRadiusPx * 1.45f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                paintCanvas.drawLine(x1, y1, x2, y2, p)
                // Sparkling golden/white glitter dots
                val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                }
                for (i in 0 until 5) {
                    val ox = (Random.nextFloat() * 2f - 1f) * brushRadiusPx * 1.15f
                    val oy = (Random.nextFloat() * 2f - 1f) * brushRadiusPx * 1.15f
                    sparklePaint.color = if (i % 2 == 0) AndroidColor.WHITE else AndroidColor.rgb(255, 240, 120)
                    paintCanvas.drawCircle(x2 + ox, y2 + oy, Random.nextFloat() * 3.5f + 1.5f, sparklePaint)
                }
            }

            ArtBrushTool.ERASER -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = brushRadiusPx * 1.9f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                paintCanvas.drawLine(x1, y1, x2, y2, p)
            }

            ArtBrushTool.BUCKET -> Unit
        }
    }

    fun stampEmojiSticker(nx: Float, ny: Float, emoji: String, sizePx: Float = 86f) {
        pushUndoSnapshot()
        val cx = nx * width
        val cy = ny * height
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = sizePx
            textAlign = Paint.Align.CENTER
        }
        val fm = p.fontMetrics
        val baseline = cy - (fm.ascent + fm.descent) / 2f
        paintCanvas.drawText(emoji, cx, baseline, p)
    }

    /**
     * Composites paint layer + crisp line-art overlay into a final clean PNG bitmap for saving/sharing!
     */
    fun exportFinalComposite(): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(out)
        c.drawBitmap(paintBitmap, 0f, 0f, null)
        if (hasLineArt) {
            c.drawBitmap(lineArtOverlay, 0f, 0f, null)
        }
        return out
    }
}

/**
 * Dedicated Neon Glow & Kaleidoscope Bitmap Canvas Engine (jet-black night sky + multi-pass luminous neon strokes).
 */
class NeonGlowCanvasEngine(
    val width: Int = 760,
    val height: Int = 1040
) {
    val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = AndroidCanvas(bitmap)
    private val undoStack = ArrayDeque<ByteArray>()
    private var rainbowHue = 0f

    init {
        canvas.drawColor(AndroidColor.rgb(9, 10, 22))
    }

    fun pushUndo() {
        try {
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
            if (undoStack.size >= 18) undoStack.removeFirst()
            undoStack.addLast(baos.toByteArray())
        } catch (_: Exception) {
        }
    }

    fun undo(): Boolean {
        val snap = undoStack.removeLastOrNull() ?: return false
        return try {
            val b = BitmapFactory.decodeByteArray(snap, 0, snap.size) ?: return false
            canvas.drawBitmap(b, 0f, 0f, null)
            b.recycle()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun clear(pushUndo: Boolean = true) {
        if (pushUndo) pushUndo()
        canvas.drawColor(AndroidColor.rgb(9, 10, 22))
    }

    fun drawNeonSegment(
        nx1: Float,
        ny1: Float,
        nx2: Float,
        ny2: Float,
        colorArgb: Int,
        isRainbow: Boolean,
        strokePx: Float,
        symmetryFolds: Int // 1 = Normal, 2 = Mirror X, 4 = 4x Radial, 6 = 6x Kaleidoscope
    ) {
        val activeColor = if (isRainbow) {
            rainbowHue = (rainbowHue + 5f) % 360f
            AndroidColor.HSVToColor(floatArrayOf(rainbowHue, 0.95f, 1.0f))
        } else colorArgb

        val outerGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            style = Paint.Style.STROKE
            strokeWidth = strokePx * 2.8f
            strokeCap = Paint.Cap.ROUND
            alpha = 95
            maskFilter = BlurMaskFilter(strokePx * 1.4f, BlurMaskFilter.Blur.NORMAL)
        }
        val midGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = activeColor
            style = Paint.Style.STROKE
            strokeWidth = strokePx * 1.45f
            strokeCap = Paint.Cap.ROUND
            alpha = 215
        }
        val whiteCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            style = Paint.Style.STROKE
            strokeWidth = (strokePx * 0.56f).coerceAtLeast(3.5f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            alpha = 255
        }

        val cx = width / 2f
        val cy = height / 2f
        val x1 = nx1 * width
        val y1 = ny1 * height
        val x2 = nx2 * width
        val y2 = ny2 * height

        fun drawPair(ax: Float, ay: Float, bx: Float, by: Float) {
            canvas.drawLine(ax, ay, bx, by, outerGlow)
            canvas.drawLine(ax, ay, bx, by, midGlow)
            canvas.drawLine(ax, ay, bx, by, whiteCore)
        }

        when (symmetryFolds) {
            1 -> drawPair(x1, y1, x2, y2)
            2 -> {
                drawPair(x1, y1, x2, y2)
                drawPair(width - x1, y1, width - x2, y2)
            }
            else -> {
                val dx1 = x1 - cx
                val dy1 = y1 - cy
                val dx2 = x2 - cx
                val dy2 = y2 - cy
                for (k in 0 until symmetryFolds) {
                    val angle = (2.0 * PI * k) / symmetryFolds
                    val ca = cos(angle).toFloat()
                    val sa = sin(angle).toFloat()
                    val rx1 = cx + dx1 * ca - dy1 * sa
                    val ry1 = cy + dx1 * sa + dy1 * ca
                    val rx2 = cx + dx2 * ca - dy2 * sa
                    val ry2 = cy + dx2 * sa + dy2 * ca
                    drawPair(rx1, ry1, rx2, ry2)
                }
            }
        }
    }

    fun drawNeonStarStamp(nx: Float, ny: Float, colorArgb: Int) {
        pushUndo()
        val cx = nx * width
        val cy = ny * height
        val rOuter = 38f
        val rInner = 16f
        val path = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) rOuter else rInner
            val angle = Math.toRadians((i * 36 - 90).toDouble())
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorArgb
            style = Paint.Style.STROKE
            strokeWidth = 14f
            alpha = 120
            maskFilter = BlurMaskFilter(12f, BlurMaskFilter.Blur.NORMAL)
        }
        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawPath(path, glow)
        canvas.drawPath(path, core)
    }
}

/**
 * Dedicated Beach Sand Drawing Engine (warm speckled beach sand with carved dark-groove 3D strokes & seashell stamps).
 */
class BeachSandCanvasEngine(
    val width: Int = 760,
    val height: Int = 1040
) {
    val bitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = AndroidCanvas(bitmap)
    private val baseSand: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

    init {
        generateBaseSandTexture()
        resetSand()
    }

    private fun generateBaseSandTexture() {
        val c = AndroidCanvas(baseSand)
        c.drawColor(AndroidColor.rgb(236, 206, 149))
        val rng = Random(2026)
        val dotPaint = Paint()
        for (i in 0 until 14000) {
            val x = rng.nextFloat() * width
            val y = rng.nextFloat() * height
            val shade = rng.nextInt(3)
            dotPaint.color = when (shade) {
                0 -> AndroidColor.argb(55, 195, 152, 92)
                1 -> AndroidColor.argb(60, 255, 240, 205)
                else -> AndroidColor.argb(40, 165, 124, 70)
            }
            c.drawRect(x, y, x + 2.5f, y + 2.5f, dotPaint)
        }
    }

    fun resetSand() {
        canvas.drawBitmap(baseSand, 0f, 0f, null)
    }

    fun carveSandStroke(nx1: Float, ny1: Float, nx2: Float, ny2: Float, sizePx: Float = 24f) {
        val x1 = nx1 * width
        val y1 = ny1 * height
        val x2 = nx2 * width
        val y2 = ny2 * height

        // Sunlit raised sand rim (bottom-right highlight)
        val rimHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(175, 253, 236, 198)
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 1.28f
            strokeCap = Paint.Cap.ROUND
        }
        // Deep wet-sand shadow groove (top-left shadow)
        val grooveShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(195, 158, 114, 62)
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.96f
            strokeCap = Paint.Cap.ROUND
        }
        // Inner carved sand floor
        val grooveCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(215, 186, 141, 84)
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.68f
            strokeCap = Paint.Cap.ROUND
        }

        canvas.drawLine(x1 + 3f, y1 + 3f, x2 + 3f, y2 + 3f, rimHighlight)
        canvas.drawLine(x1 - 2f, y1 - 2f, x2 - 2f, y2 - 2f, grooveShadow)
        canvas.drawLine(x1, y1, x2, y2, grooveCore)
    }

    fun stampBeachItem(nx: Float, ny: Float, emoji: String) {
        val cx = nx * width
        val cy = ny * height
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(70, 120, 82, 38)
            style = Paint.Style.FILL
        }
        canvas.drawOval(RectF(cx - 32f, cy + 16f, cx + 32f, cy + 36f), shadow)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 72f
            textAlign = Paint.Align.CENTER
        }
        val fm = p.fontMetrics
        canvas.drawText(emoji, cx, cy - (fm.ascent + fm.descent) / 2f, p)
    }
}
