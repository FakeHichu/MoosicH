package com.moosich.player.repository

import com.moosich.player.model.PlaybackState
import com.moosich.player.model.RepeatMode
import com.moosich.player.model.Track
import kotlinx.coroutines.flow.StateFlow

interface PlaybackRepository : EqRepository {
    val error: StateFlow<String?>
    val waveform: StateFlow<List<Float>>
    val spectrum: StateFlow<List<Float>>
    val remainingSeconds: StateFlow<Int>
    fun setTimer(minutes: Int)
    fun clearError()
    fun connect()
    fun release()
    fun playIndex(index: Int)
    fun clearQueue()
    fun enqueue(tracks: List<Track>, next: Boolean = false)
    fun setAnalyzing(enabled: Boolean)
    val state: StateFlow<PlaybackState>

    fun play(track: Track)
    fun playQueue(tracks: List<Track>, startIndex: Int)
    fun pause()
    fun resume()
    fun seekTo(positionMs: Long)
    fun skipToNext()
    fun skipToPrevious()
    fun setShuffleEnabled(enabled: Boolean)
    fun setSmartShuffleEnabled(enabled: Boolean)
    fun setRepeatMode(mode: RepeatMode)
    fun setPlaybackSpeed(speed: Float)
    fun setStopAfterCurrent(stop: Boolean)
    fun addToQueue(track: Track)
    fun removeFromQueue(index: Int)
    fun moveQueueItem(from: Int, to: Int)
    fun saveCurrentQueueState()
    suspend fun restoreQueueState(): Boolean
}
