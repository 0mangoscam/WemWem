package com.mangoscam.wemwem.model

enum class ArtMode(val label: String) {
    TEMPORAL_SLICE("TEMPORAL SLICE"),
    MEMORY_SCULPTURE("MEMORY SCULPTURE"),
    MEMORY_DECAY("MEMORY DECAY");

    fun next(): ArtMode = entries[(ordinal + 1) % entries.size]
    fun previous(): ArtMode = entries[(ordinal - 1 + entries.size) % entries.size]
}
