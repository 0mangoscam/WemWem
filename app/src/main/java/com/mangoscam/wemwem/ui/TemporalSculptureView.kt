package com.mangoscam.wemwem.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.view.View
import com.mangoscam.wemwem.audio.AudioAnalyzer
import com.mangoscam.wemwem.memory.MemoryFrame
import com.mangoscam.wemwem.memory.TemporalMemory
import com.mangoscam.wemwem.model.ArtMode
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.sin

class TemporalSculptureView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val overlayPaint = Paint()
    private var memory: TemporalMemory? = null
    private var audio: AudioAnalyzer? = null
    private var mode: ArtMode = ArtMode.TEMPORAL_SLICE
    private var frozen = false
    private var intensity = 0.55f
    private var persistence = 0.55f
    private var memoryDepth = 0.72f
    private var frozenClock = 0L
    private val sessionSeed = System.nanoTime()

    fun bind(memory: TemporalMemory, audio: AudioAnalyzer) {
        this.memory = memory
        this.audio = audio
    }

    fun setParameters(
        mode: ArtMode,
        frozen: Boolean,
        intensity: Float,
        persistence: Float,
        memoryDepth: Float
    ) {
        if (this.frozen != frozen && frozen) frozenClock = System.nanoTime()
        this.mode = mode
        this.frozen = frozen
        this.intensity = intensity.coerceIn(0f, 1f)
        this.persistence = persistence.coerceIn(0f, 1f)
        this.memoryDepth = memoryDepth.coerceIn(0.08f, 1f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)
        val frames = memory?.snapshot().orEmpty()
        if (frames.isEmpty()) {
            drawWaitingField(canvas)
            postInvalidateOnAnimation()
            return
        }

        when (mode) {
            ArtMode.TEMPORAL_SLICE -> drawTemporalSlice(canvas, frames)
            ArtMode.MEMORY_SCULPTURE -> drawMemorySculpture(canvas, frames)
            ArtMode.MEMORY_DECAY -> drawMemoryDecay(canvas, frames)
        }
        drawScanlines(canvas)
        postInvalidateOnAnimation()
    }

    private fun drawTemporalSlice(canvas: Canvas, allFrames: List<MemoryFrame>) {
        val frames = depthFrames(allFrames)
        val features = audio?.current()
        val clock = renderClock()
        val bandCount = 26 + (intensity * 38).toInt()
        val bandHeight = height.toFloat() / bandCount
        val audioShift = ((features?.bass ?: 0f) * frames.size * 3f).toInt()
        val motion = ((features?.energy ?: 0f) * 70f + intensity * 34f)

        for (band in 0 until bandCount) {
            val temporalWave = sin((band * 0.49) + clock / 420_000_000.0).toFloat()
            val index = positiveMod(band * 3 + audioShift + (temporalWave * frames.size).toInt(), frames.size)
            val bitmap = frames[index].bitmap
            val top = band * bandHeight
            val bottom = top + bandHeight + 1f
            val srcTop = ((top / height) * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
            val srcBottom = max(srcTop + 1, ((bottom / height) * bitmap.height).toInt())
                .coerceAtMost(bitmap.height)
            val shift = temporalWave * motion
            paint.alpha = (150 + persistence * 105).toInt().coerceIn(0, 255)
            canvas.drawBitmap(
                bitmap,
                Rect(0, srcTop, bitmap.width, srcBottom),
                RectF(shift, top, width + shift, bottom),
                paint
            )
        }
    }

    private fun drawMemorySculpture(canvas: Canvas, allFrames: List<MemoryFrame>) {
        val frames = depthFrames(allFrames)
        val features = audio?.current()
        val clock = renderClock()
        val columns = 5 + (intensity * 7).toInt()
        val rows = 8 + (persistence * 8).toInt()
        val cellW = width.toFloat() / columns
        val cellH = height.toFloat() / rows
        val pulse = if (features?.beat == true) 2.2f else 1f

        for (row in 0 until rows) {
            for (column in 0 until columns) {
                val hash = hash(column, row, clock / 95_000_000L)
                val index = positiveMod(hash, frames.size)
                val bitmap = frames[index].bitmap
                val sourceX = positiveMod(hash * 37, max(1, bitmap.width - bitmap.width / columns))
                val sourceY = positiveMod(hash * 17, max(1, bitmap.height - bitmap.height / rows))
                val sourceW = max(1, bitmap.width / columns)
                val sourceH = max(1, bitmap.height / rows)
                val wobbleX = sin((row + clock / 300_000_000.0) * 0.8).toFloat() * 12f * intensity * pulse
                val wobbleY = sin((column + clock / 510_000_000.0) * 0.9).toFloat() * 8f * intensity
                paint.alpha = (125 + 130 * persistence).toInt().coerceIn(0, 255)
                canvas.drawBitmap(
                    bitmap,
                    Rect(
                        sourceX,
                        sourceY,
                        (sourceX + sourceW).coerceAtMost(bitmap.width),
                        (sourceY + sourceH).coerceAtMost(bitmap.height)
                    ),
                    RectF(
                        column * cellW + wobbleX,
                        row * cellH + wobbleY,
                        (column + 1) * cellW + wobbleX + 1f,
                        (row + 1) * cellH + wobbleY + 1f
                    ),
                    paint
                )
            }
        }
    }

    private fun drawMemoryDecay(canvas: Canvas, allFrames: List<MemoryFrame>) {
        val frames = depthFrames(allFrames)
        val features = audio?.current()
        val latest = frames.last().bitmap
        val silence = (features?.silenceSeconds ?: 0f).coerceAtMost(8f) / 8f
        val decay = (silence * (0.35f + intensity * 0.65f)).coerceIn(0f, 1f)

        paint.alpha = (255 * (1f - decay * 0.48f)).toInt()
        canvas.drawBitmap(latest, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), paint)

        val blocks = 12 + (decay * 70).toInt()
        val clock = renderClock()
        for (i in 0 until blocks) {
            val hash = hash(i, blocks, clock / 180_000_000L)
            val oldFrame = frames[positiveMod(hash, frames.size)].bitmap
            val y = positiveMod(hash * 29, max(1, height))
            val h = (4 + positiveMod(hash, max(5, (height * 0.08f).toInt()))).toFloat()
            val stretch = (positiveMod(hash * 11, max(1, width / 3))).toFloat() * decay
            val sourceY = ((y / height.toFloat()) * oldFrame.height).toInt().coerceIn(0, oldFrame.height - 1)
            val sourceBottom = (sourceY + max(1, (h / height * oldFrame.height).toInt())).coerceAtMost(oldFrame.height)
            paint.alpha = (60 + 155 * decay).toInt().coerceIn(0, 255)
            canvas.drawBitmap(
                oldFrame,
                Rect(0, sourceY, oldFrame.width, sourceBottom),
                RectF(-stretch, y.toFloat(), width + stretch, y + h),
                paint
            )
        }

        overlayPaint.color = Color.BLACK
        overlayPaint.alpha = (decay * 205).toInt().coerceIn(0, 255)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
    }

    private fun drawScanlines(canvas: Canvas) {
        overlayPaint.color = Color.BLACK
        overlayPaint.alpha = 38
        var y = 0
        while (y < height) {
            canvas.drawRect(0f, y.toFloat(), width.toFloat(), (y + 1).toFloat(), overlayPaint)
            y += 4
        }
    }

    private fun drawWaitingField(canvas: Canvas) {
        val clock = System.nanoTime()
        overlayPaint.color = Color.rgb(24, 24, 24)
        for (i in 0 until 36) {
            val x = positiveMod((sessionSeed + i * 7919L + clock / 30_000_000L).toInt(), max(1, width))
            val y = positiveMod((sessionSeed + i * 3571L + clock / 44_000_000L).toInt(), max(1, height))
            canvas.drawRect(x.toFloat(), y.toFloat(), x + 2f, y + 2f, overlayPaint)
        }
    }

    private fun depthFrames(allFrames: List<MemoryFrame>): List<MemoryFrame> {
        val count = max(1, (allFrames.size * memoryDepth).toInt())
        return allFrames.takeLast(count)
    }

    private fun renderClock(): Long = if (frozen) frozenClock else System.nanoTime()

    private fun hash(x: Int, y: Int, t: Long): Int {
        var value = x * 73856093 xor y * 19349663 xor t.toInt() * 83492791 xor sessionSeed.toInt()
        value = value xor (value ushr 13)
        return value.absoluteValue
    }

    private fun positiveMod(value: Int, divisor: Int): Int {
        if (divisor <= 0) return 0
        val mod = value % divisor
        return if (mod < 0) mod + divisor else mod
    }
}
