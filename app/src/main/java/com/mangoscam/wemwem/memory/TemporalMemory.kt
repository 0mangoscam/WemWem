package com.mangoscam.wemwem.memory

import android.graphics.Bitmap
import com.mangoscam.wemwem.audio.AudioFeatures
import java.util.ArrayDeque

class TemporalMemory(private val capacity: Int = 36) {
    private val frames = ArrayDeque<MemoryFrame>(capacity)

    @Synchronized
    fun add(bitmap: Bitmap, audio: AudioFeatures) {
        if (frames.size >= capacity) frames.removeFirst()
        frames.addLast(
            MemoryFrame(
                bitmap = bitmap,
                timestampNanos = System.nanoTime(),
                audio = audio
            )
        )
    }

    @Synchronized
    fun snapshot(): List<MemoryFrame> = frames.toList()

    @Synchronized
    fun clear() {
        frames.clear()
    }

    @Synchronized
    fun size(): Int = frames.size
}
