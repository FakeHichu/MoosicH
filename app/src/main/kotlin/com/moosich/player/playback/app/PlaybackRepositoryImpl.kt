package com.moosich.player.playback.app

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.moosich.player.MoosicHApplication
import com.moosich.player.model.*
import com.moosich.player.playback.audio.*
import com.moosich.player.playback.controller.PlaybackController
import com.moosich.player.playback.service.AudioService
import com.moosich.player.repository.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackRepositoryImpl(context: Context) : PlaybackController {
    private val app = context.applicationContext as MoosicHApplication
    private val audio = app.audio
    private val main = ContextCompat.getMainExecutor(app)
    private var connection: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var scope: CoroutineScope? = null
    private var progress: Job? = null
    private var analyzers = 0
    private var commands = Channel<suspend MediaController.() -> Unit>(Channel.UNLIMITED)
    private val snapshot = MutableStateFlow(
        PlaybackState(null, false, 0, 0, false, true, RepeatMode.OFF, emptyList(), -1, 1f, false)
    )
    override val state = snapshot.asStateFlow()
    override val error = audio.error.asStateFlow()
    override val preferences = audio.preferences.asStateFlow()
    override val remainingSeconds = audio.remaining.asStateFlow()
    override val effects = audio.effects.asStateFlow()
    override val waveform = audio.waveform.asStateFlow()
    override val spectrum = audio.spectrum.asStateFlow()
    override fun clearError() { audio.error.value = null }
    override fun setAnalyzing(enabled: Boolean) {
        if (!enabled && analyzers == 0) return
        val change = if (enabled) 1 else -1
        analyzers += change
        if (audio.analyzers.addAndGet(change) == 0) {
            audio.spectrum.value = emptyList()
            audio.waveform.value = emptyList()
        }
    }

    private val listener = object : Player.Listener {
        private var timelineChanged = false
        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            // Controller updates may arrive as source updates after initial connection.
            if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED ||
                timeline.windowCount != snapshot.value.queue.size) timelineChanged = true
        }
        override fun onEvents(player: Player, events: Player.Events) {
            refresh(timelineChanged)
            timelineChanged = false
        }
    }

    override fun connect() {
        if (connection != null) return
        val session = SessionToken(app, ComponentName(app, AudioService::class.java))
        val future = MediaController.Builder(app, session).setListener(object : MediaController.Listener {
            override fun onDisconnected(controller: MediaController) {
                if (controller !== this@PlaybackRepositoryImpl.controller) return
                release()
                audio.error.value = "Playback disconnected. Tap play to reconnect."
            }
        }).buildAsync()
        connection = future
        val jobs = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = jobs
        future.addListener({
            if (connection !== future) return@addListener
            val connected = runCatching { future.get() }.getOrElse {
                release()
                audio.error.value = "Unable to connect to the player. Try again."
                return@addListener
            }
            controller = connected
            connected.addListener(listener)
            refresh(true)
            jobs.launch {
                combine(audio.sessionId, audio.stopAfter, preferences) { id, stop, settings ->
                    snapshot.value.copy(audioSessionId = id, stopAfterCurrent = stop, smartShuffleEnabled = settings.smart)
                }.collect { snapshot.value = it }
            }
            jobs.launch {
                audio.ready.first { it }
                for (action in commands) {
                    try {
                        connected.action()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        audio.error.value = "Couldn’t apply this playback action."
                    }
                }
            }
        }, main)
    }

    private fun refresh(timelineChanged: Boolean) {
        val c = controller ?: return
        val previous = snapshot.value
        val changed = timelineChanged || c.mediaItemCount != previous.queue.size ||
            c.currentMediaItem?.mediaId != previous.queue.getOrNull(c.currentMediaItemIndex)?.mediaUri
        val queue = if (changed) c.tracks() else previous.queue
        val index = if (queue.isEmpty()) -1 else c.currentMediaItemIndex
        val track = queue.getOrNull(index)
        snapshot.value = snapshot.value.copy(
            queue = queue, currentQueueIndex = index, currentTrack = track,
            positionMs = c.currentPosition.coerceAtLeast(0),
            durationMs = c.duration.takeIf { it > 0 } ?: track?.durationMs ?: 0,
            shuffleEnabled = c.shuffleModeEnabled, repeatMode = c.repeatMode.repeatMode(),
            playbackSpeed = c.playbackParameters.speed, isPlaying = c.isPlaying,
            hasNext = c.hasNextMediaItem() && c.isCommandAvailable(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM),
            buffering = c.playbackState == Player.STATE_BUFFERING && c.playWhenReady
        )
        if (!c.isPlaying) {
            progress?.cancel()
            progress = null
        } else if (progress == null) {
            progress = scope?.launch {
                snapshot.subscriptionCount.map { it > 0 }.distinctUntilChanged().collectLatest { visible ->
                    while (visible && isActive) {
                        snapshot.value = snapshot.value.copy(positionMs = c.currentPosition.coerceAtLeast(0))
                        delay(250)
                    }
                }
            }
        }
    }

    // Serial dispatch preserves command order even when a large album is mapped off-main.
    private fun dispatch(action: suspend MediaController.() -> Unit) {
        commands.trySend(action)
        connect()
    }

    private suspend fun mapItems(tracks: List<Track>, next: Boolean = false) =
        withContext(Dispatchers.Default) {
            tracks.map { ensureActive(); it.mediaItem(playNext = next) }
        }

    private fun MediaController.start() {
        if (mediaItemCount == 0) return
        if (playbackState == Player.STATE_ENDED) seekToDefaultPosition()
        if (playbackState == Player.STATE_IDLE) prepare()
        play()
    }

    override fun play(track: Track) = playQueue(listOf(track), 0)
    override fun playQueue(tracks: List<Track>, startIndex: Int) {
        if (startIndex !in tracks.indices) return
        dispatch {
            setMediaItems(mapItems(tracks), startIndex, 0L)
            prepare()
            play()
        }
    }

    override fun playIndex(index: Int) = dispatch {
        if (index in 0 until mediaItemCount) {
            seekToDefaultPosition(index)
            start()
        }
    }

    override fun pause() = dispatch { this.pause() }
    override fun resume() = dispatch { start() }
    override fun seekTo(positionMs: Long) = dispatch { seekTo(positionMs.coerceAtLeast(0)) }
    override fun skipToNext() = dispatch { seekToNextMediaItem() }
    override fun skipToPrevious() = dispatch { seekToPrevious() }
    override fun setShuffleEnabled(enabled: Boolean) = dispatch { shuffleModeEnabled = enabled }
    override fun setSmartShuffleEnabled(enabled: Boolean) = configure { copy(smart = enabled) }
    override fun setRepeatMode(mode: RepeatMode) = dispatch {
        repeatMode = when (mode) {
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        }
    }
    override fun setPlaybackSpeed(speed: Float) = dispatch {
        if (speed.isFinite()) this.setPlaybackSpeed(speed.coerceIn(0.25f, 2f))
    }

    private fun command(name: String, value: Int = 0) = dispatch {
        sendCustomCommand(SessionCommand(name, Bundle.EMPTY), Bundle().apply { putInt("value", value) })
    }
    override fun setStopAfterCurrent(stop: Boolean) = command(AudioService.STOP_AFTER, if (stop) 1 else 0)
    override fun setTimer(minutes: Int) = command(AudioService.TIMER, minutes.coerceIn(0, 1440))
    override fun addToQueue(track: Track) = enqueue(listOf(track))
    override fun enqueue(tracks: List<Track>, next: Boolean) = dispatch {
        val items = mapItems(tracks, next)
        if (next && mediaItemCount > 0) addMediaItems(currentMediaItemIndex + 1, items) else addMediaItems(items)
    }
    override fun removeFromQueue(index: Int) = dispatch {
        if (index in 0 until mediaItemCount) removeMediaItem(index)
    }
    override fun moveQueueItem(from: Int, to: Int) = dispatch {
        if (from in 0 until mediaItemCount && to in 0 until mediaItemCount) moveMediaItem(from, to)
    }
    override fun clearQueue() = dispatch { pause(); clearMediaItems() }
    override fun saveCurrentQueueState() = command(AudioService.SAVE)
    override suspend fun restoreQueueState(): Boolean {
        connect()
        return withTimeoutOrNull(5000) { audio.ready.first { it } && state.value.currentTrack != null } ?: false
    }

    override fun configure(change: AudioPreferences.() -> AudioPreferences) = audio.configure(change)
    override fun gains() = Curves.gains(preferences.value, effects.value)
    override fun getBuiltInProfiles() = Curves.presets.keys.toList()
    override fun selectProfile(name: String) = configure {
        copy(preset = name, enabled = true, gains = Curves.gains(copy(preset = name), effects.value))
    }
    override fun saveProfile(name: String) = configure {
        if (name.isBlank() || name in Curves.presets || name == "Custom") this
        else copy(preset = name, profiles = profiles + (name to Curves.gains(this, effects.value)))
    }
    override fun deleteProfile(name: String) = configure {
        copy(preset = if (preset == name) "Custom" else preset, profiles = profiles - name)
    }
    override fun adjustBand(index: Int, value: Int) = configure {
        val levels = Curves.gains(this, effects.value).mapIndexed { i, level ->
            if (i == index) value.coerceIn(effects.value.limits) else level
        }
        copy(enabled = true, preset = "Custom", gains = levels)
    }
    override fun release() {
        while (analyzers > 0) setAnalyzing(false)
        scope?.cancel()
        scope = null
        progress = null
        commands.cancel()
        commands = Channel(Channel.UNLIMITED)
        controller?.removeListener(listener)
        controller = null
        val old = connection
        connection = null
        old?.let { MediaController.releaseFuture(it) }
        snapshot.value = snapshot.value.copy(isPlaying = false)
    }
}
