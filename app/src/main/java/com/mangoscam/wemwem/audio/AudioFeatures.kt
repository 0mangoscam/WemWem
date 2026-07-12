package com.mangoscam.wemwem.audio

data class AudioFeatures(
    val rms: Float = 0f,
    val bass: Float = 0f,
    val mids: Float = 0f,
    val treble: Float = 0f,
    val attack: Float = 0f,
    val energy: Float = 0f,
    val beat: Boolean = false,
    val silenceSeconds: Float = 0f,
    val timestampNanos: Long = 0L
)
