package com.mangoscam.wemwem.camera

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import kotlin.math.roundToInt

object YuvFrameConverter {
    fun convert(imageProxy: ImageProxy, targetWidth: Int = 320): Bitmap? {
        val image = imageProxy.image ?: return null
        if (image.planes.size < 3) return null

        val crop = imageProxy.cropRect
        val sourceWidth = crop.width()
        val sourceHeight = crop.height()
        if (sourceWidth <= 0 || sourceHeight <= 0) return null

        val outputWidth = targetWidth.coerceAtMost(sourceWidth)
        val outputHeight = (sourceHeight * (outputWidth / sourceWidth.toFloat()))
            .roundToInt()
            .coerceAtLeast(1)

        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]
        val yBuffer = yPlane.buffer.duplicate()
        val uBuffer = uPlane.buffer.duplicate()
        val vBuffer = vPlane.buffer.duplicate()
        val pixels = IntArray(outputWidth * outputHeight)

        for (outY in 0 until outputHeight) {
            val srcY = crop.top + (outY * sourceHeight / outputHeight)
            val uvY = srcY / 2
            for (outX in 0 until outputWidth) {
                val srcX = crop.left + (outX * sourceWidth / outputWidth)
                val uvX = srcX / 2

                val yIndex = srcY * yPlane.rowStride + srcX * yPlane.pixelStride
                val uIndex = uvY * uPlane.rowStride + uvX * uPlane.pixelStride
                val vIndex = uvY * vPlane.rowStride + uvX * vPlane.pixelStride

                val yValue = yBuffer.get(yIndex).toInt() and 0xFF
                val uValue = (uBuffer.get(uIndex).toInt() and 0xFF) - 128
                val vValue = (vBuffer.get(vIndex).toInt() and 0xFF) - 128

                val luminance = (yValue - 16).coerceAtLeast(0)
                val red = (1.164f * luminance + 1.596f * vValue).roundToInt().coerceIn(0, 255)
                val green = (1.164f * luminance - 0.813f * vValue - 0.391f * uValue)
                    .roundToInt().coerceIn(0, 255)
                val blue = (1.164f * luminance + 2.018f * uValue).roundToInt().coerceIn(0, 255)

                pixels[outY * outputWidth + outX] =
                    (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
            }
        }

        val bitmap = Bitmap.createBitmap(pixels, outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
        val rotation = imageProxy.imageInfo.rotationDegrees
        if (rotation == 0) return bitmap

        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }
}
