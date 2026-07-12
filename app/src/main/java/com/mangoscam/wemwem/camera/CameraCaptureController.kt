package com.mangoscam.wemwem.camera

import android.content.Context
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.mangoscam.wemwem.audio.AudioAnalyzer
import com.mangoscam.wemwem.memory.TemporalMemory
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class CameraCaptureController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val memory: TemporalMemory,
    private val audioAnalyzer: AudioAnalyzer
) {
    private val executor = Executors.newSingleThreadExecutor()
    private val started = AtomicBoolean(false)
    private var provider: ProcessCameraProvider? = null
    private var lastFrameNanos = 0L

    fun start() {
        if (started.getAndSet(true)) return
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            runCatching {
                val cameraProvider = future.get()
                provider = cameraProvider
                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(640, 480))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                analysis.setAnalyzer(executor) { imageProxy ->
                    val now = System.nanoTime()
                    if (now - lastFrameNanos < 115_000_000L) {
                        imageProxy.close()
                        return@setAnalyzer
                    }
                    lastFrameNanos = now
                    try {
                        val bitmap = YuvFrameConverter.convert(imageProxy)
                        if (bitmap != null) memory.add(bitmap, audioAnalyzer.current())
                    } finally {
                        imageProxy.close()
                    }
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    analysis
                )
            }.onFailure {
                started.set(false)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun stop() {
        started.set(false)
        provider?.unbindAll()
        provider = null
    }

    fun release() {
        stop()
        executor.shutdownNow()
    }
}
