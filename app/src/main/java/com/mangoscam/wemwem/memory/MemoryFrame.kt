package com.mangoscam.wemwem.memory

import android.graphics.Bitmap
import com.mangoscam.wemwem.audio.AudioFeatures

data class MemoryFrame(
    val bitmap: Bitmap,
    val timestampNanos: Long,
    val audio: AudioFeatures
)
