package com.moosich.player.model

/**
 * Shared playback state model representing the current state of music playback.
 */
data class PlaybackState(
    val currentTrack: Track?,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val shuffleEnabled: Boolean,
    val smartShuffleEnabled: Boolean,
    val repeatMode: RepeatMode,
    val queue: List<Track>,
    val currentQueueIndex: Int,
    val playbackSpeed: Float,
    val stopAfterCurrent: Boolean,
    val audioSessionId: Int = 0,
    val hasNext: Boolean = false,
    val buffering: Boolean = false,
)

enum class RepeatMode { OFF, ONE, ALL }
