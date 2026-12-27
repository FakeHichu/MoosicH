package com.moosich.player.playback.service

internal class PlayHistoryRecorder(private val now: () -> Long) {
    private var start: Long? = null
    private var listened = 0L
    private var recorded = false

    fun begin(isPlaying: Boolean) {
        start = null
        listened = 0
        recorded = false
        playing(isPlaying)
    }

    fun playing(isPlaying: Boolean) {
        if (!isPlaying) {
            start?.let { listened += now() - it }
            start = null
        } else if (start == null) start = now()
    }

    fun shouldRecord(position: Long, duration: Long): Boolean {
        val elapsed = listened + (start?.let { now() - it } ?: 0)
        if (recorded || elapsed < 5000 || duration <= 0 || position < duration * 0.8) return false
        recorded = true
        return true
    }
}
