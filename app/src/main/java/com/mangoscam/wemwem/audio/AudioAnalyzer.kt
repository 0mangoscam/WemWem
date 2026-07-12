package com.mangoscam.wemwem.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt

class AudioAnalyzer(private val context: Context) {
    private val running = AtomicBoolean(false)
    private val latest = AtomicReference(AudioFeatures())
    private var worker: Thread? = null
    private var recorder: AudioRecord? = null

    fun current(): AudioFeatures = latest.get()

    fun start() {
        if (running.getAndSet(true)) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            running.set(false)
            return
        }

        worker = Thread(::audioLoop, "WemWem-Audio").apply { start() }
    }

    fun stop() {
        running.set(false)
        runCatching { recorder?.stop() }
        worker?.interrupt()
        worker = null
        recorder?.release()
        recorder = null
    }

    private fun audioLoop() {
        val sampleRate = 44_100
        val fftSize = 1_024
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val bufferSize = max(minBuffer, fftSize * 4)

        val audioRecord = AudioRecord(
            MediaRecorder.AudioSource.UNPROCESSED,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )
        recorder = audioRecord

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            running.set(false)
            audioRecord.release()
            return
        }

        val samples = ShortArray(fftSize)
        var previousRms = 0f
        var silenceStarted = System.nanoTime()
        audioRecord.startRecording()

        while (running.get() && !Thread.currentThread().isInterrupted) {
            val read = audioRecord.read(samples, 0, samples.size, AudioRecord.READ_BLOCKING)
            if (read <= 0) continue

            var sumSquares = 0.0
            for (i in 0 until read) {
                val normalized = samples[i] / 32768.0
                sumSquares += normalized * normalized
            }
            val rms = sqrt(sumSquares / read).toFloat().coerceIn(0f, 1f)
            val attack = (rms - previousRms).coerceAtLeast(0f)
            previousRms = rms

            val spectrum = fft(samples, read)
            val bass = bandEnergy(spectrum, sampleRate, fftSize, 35, 250)
            val mids = bandEnergy(spectrum, sampleRate, fftSize, 250, 2_000)
            val treble = bandEnergy(spectrum, sampleRate, fftSize, 2_000, 10_000)
            val energy = (rms * 0.52f + bass * 0.22f + mids * 0.16f + treble * 0.10f)
                .coerceIn(0f, 1f)
            val beat = attack > 0.045f && rms > 0.055f

            val now = System.nanoTime()
            if (rms > 0.018f) silenceStarted = now
            val silenceSeconds = ((now - silenceStarted) / 1_000_000_000.0).toFloat()

            latest.set(
                AudioFeatures(
                    rms = rms,
                    bass = bass,
                    mids = mids,
                    treble = treble,
                    attack = attack,
                    energy = energy,
                    beat = beat,
                    silenceSeconds = silenceSeconds,
                    timestampNanos = now
                )
            )
        }
    }

    private fun fft(samples: ShortArray, read: Int): FloatArray {
        val n = 1_024
        val real = DoubleArray(n)
        val imag = DoubleArray(n)

        for (i in 0 until n) {
            val sample = if (i < read) samples[i] / 32768.0 else 0.0
            val window = 0.5 - 0.5 * cos(2.0 * PI * i / (n - 1))
            real[i] = sample * window
        }

        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
            }
        }

        var length = 2
        while (length <= n) {
            val angle = -2.0 * PI / length
            val wLenCos = cos(angle)
            val wLenSin = kotlin.math.sin(angle)
            var start = 0
            while (start < n) {
                var wCos = 1.0
                var wSin = 0.0
                for (offset in 0 until length / 2) {
                    val even = start + offset
                    val odd = even + length / 2
                    val oddReal = real[odd] * wCos - imag[odd] * wSin
                    val oddImag = real[odd] * wSin + imag[odd] * wCos
                    val evenReal = real[even]
                    val evenImag = imag[even]
                    real[even] = evenReal + oddReal
                    imag[even] = evenImag + oddImag
                    real[odd] = evenReal - oddReal
                    imag[odd] = evenImag - oddImag
                    val nextCos = wCos * wLenCos - wSin * wLenSin
                    wSin = wCos * wLenSin + wSin * wLenCos
                    wCos = nextCos
                }
                start += length
            }
            length = length shl 1
        }

        return FloatArray(n / 2) { index ->
            val magnitude = sqrt(real[index] * real[index] + imag[index] * imag[index]) / n
            val compressed = ln(1.0 + magnitude * 28.0) / ln(29.0)
            compressed.toFloat().coerceIn(0f, 1f)
        }
    }

    private fun bandEnergy(
        spectrum: FloatArray,
        sampleRate: Int,
        fftSize: Int,
        minHz: Int,
        maxHz: Int
    ): Float {
        val binHz = sampleRate.toFloat() / fftSize
        val start = (minHz / binHz).toInt().coerceIn(0, spectrum.lastIndex)
        val end = (maxHz / binHz).toInt().coerceIn(start + 1, spectrum.size)
        var sum = 0f
        for (i in start until end) sum += spectrum[i]
        return (sum / (end - start) * 2.6f).coerceIn(0f, 1f)
    }
}
