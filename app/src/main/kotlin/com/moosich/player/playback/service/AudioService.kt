package com.moosich.player.playback.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.*
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.ShuffleOrder
import androidx.media3.session.*
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.moosich.player.MainActivity
import com.moosich.player.MoosicHApplication
import com.moosich.player.model.Track
import com.moosich.player.playback.app.*
import com.moosich.player.playback.audio.*
import com.moosich.player.repository.AudioEffectsState
import com.moosich.player.playback.widget.WidgetState
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.random.Random

@UnstableApi
class AudioService : MediaSessionService() {
    companion object {
        const val STOP_AFTER = "com.moosich.player.STOP_AFTER"
        const val TIMER = "com.moosich.player.TIMER"
        const val SAVE = "com.moosich.player.SAVE"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val app get() = application as MoosicHApplication
    private val audio get() = app.audio
    private lateinit var player: ExoPlayer
    private lateinit var session: MediaSession
    private lateinit var processor: ReplayGainProcessor
    private lateinit var timer: SleepTimer
    private var timerTask: Job? = null
    private var clock: Job? = null
    private var stopTask: Job? = null
    private val shuffle = SmartShuffleManager(SystemClock::elapsedRealtime)
    private val history = PlayHistoryRecorder(SystemClock::elapsedRealtime)
    private var queue = emptyList<Track>()
    private var current: Track? = null
    private var started = false
    private var consecutiveErrors = 0

    override fun onCreate() {
        super.onCreate()
        audio.ready.value = false
        processor = ReplayGainProcessor(audio)
        val renderers = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean
            ): AudioSink = DefaultAudioSink.Builder(context).setAudioProcessors(arrayOf(processor)).build()
        }
        player = ExoPlayer.Builder(this, renderers)
            .setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        timer = SleepTimer(SystemClock::elapsedRealtime, { player.volume = it }, { player.pause() })
        val activity = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        session = MediaSession.Builder(this, player).setSessionActivity(activity).setCallback(callback).build()
        player.addListener(events)
        scope.launch {
            val saved = audio.load()
            val settings = audio.preferences.value
            if (player.mediaItemCount == 0 && settings.restore) {
                val (items, cursor) = withContext(Dispatchers.Default) {
                    val restored = saved.restored { it.mediaUri.startsWith("content://") }
                    restored.tracks.map { it.mediaItem() } to restored.state
                }
                if (items.isNotEmpty()) player.setMediaItems(items, cursor.index, cursor.position)
            }
            player.playbackParameters = PlaybackParameters(saved.state.speed.coerceIn(0.25f, 2f))
            player.repeatMode = saved.state.repeat.coerceIn(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL)
            player.shuffleModeEnabled = saved.state.shuffle
            audio.sessionId.value = player.audioSessionId
            started = true
            widget()
            audio.ready.value = true
            watchEffects()
            var restore = settings.restore
            var smart = settings.smart
            audio.preferences.collect {
                if (restore != it.restore) {
                    restore = it.restore
                    save()
                }
                player.setHandleAudioBecomingNoisy(it.pauseOnDisconnect)
                processor.updateGain(player.currentTracks, it.gainMode)
                if (smart != it.smart) {
                    smart = it.smart
                    if (player.shuffleModeEnabled) shuffleOrder()
                }
            }
        }
    }

    private fun watchEffects() {
        scope.launch(Dispatchers.IO) {
            val controller = EqualizerController()
            try {
                combine(audio.sessionId, audio.preferences) { id, settings -> id to settings }
                    .conflate().collect { (id, settings) ->
                        val effects = controller.apply(id, settings)
                        ensureActive()
                        audio.effects.value = effects
                    }
            } finally {
                controller.release()
            }
        }
    }

    private val callback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession, controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            if (controller.uid != applicationInfo.uid && controller.packageName != packageName) {
                // Only the app may provide URIs or change the timeline. Keep system transport controls.
                return MediaSession.ConnectionResult.accept(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS,
                    MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                        .remove(Player.COMMAND_SET_MEDIA_ITEM).remove(Player.COMMAND_CHANGE_MEDIA_ITEMS).build()
                )
            }
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
            for (name in listOf(STOP_AFTER, TIMER, SAVE)) commands.add(SessionCommand(name, Bundle.EMPTY))
            return MediaSession.ConnectionResult.accept(commands.build(), MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS)
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession, controller: MediaSession.ControllerInfo, mediaItems: List<MediaItem>
        ): ListenableFuture<List<MediaItem>> {
            val resolved = mediaItems.filter { it.mediaId.startsWith("content://") }.map {
                it.buildUpon().setUri(it.mediaId).build()
            }
            return Futures.immediateFuture(resolved)
        }

        override fun onCustomCommand(
            session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle
        ): ListenableFuture<SessionResult> {
            val value = args.getInt("value")
            when (customCommand.customAction) {
                STOP_AFTER -> pauseAfter(value == 1)
                TIMER -> setTimer(value.coerceIn(0, 1440))
                SAVE -> save()
                else -> return Futures.immediateFuture(SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED))
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    private fun pauseAfter(enabled: Boolean) {
        player.pauseAtEndOfMediaItems = enabled
        audio.stopAfter.value = enabled
    }

    private fun setTimer(minutes: Int) {
        timerTask?.cancel()
        if (minutes > 0) audio.configure { copy(minutes = minutes) }
        timer.start(minutes, audio.preferences.value.fade)
        timerTask = scope.launch {
            do {
                audio.remaining.value = timer.tick()
                if (audio.remaining.value == 0) break
                delay(if (audio.remaining.value <= 30) 200 else 1000)
            } while (isActive)
        }
    }

    private fun widget() {
        audio.widget.value = WidgetState(current, player.isPlaying, player.hasNextMediaItem())
    }

    private fun save() {
        if (!started) return
        audio.save(SessionSnapshot(
            if (audio.preferences.value.restore) queue else emptyList(),
            SavedPlayback(
                index = player.currentMediaItemIndex,
                position = player.currentPosition.coerceAtLeast(0),
                shuffle = player.shuffleModeEnabled,
                repeat = player.repeatMode,
                speed = player.playbackParameters.speed,
                uri = player.currentMediaItem?.mediaId
            )
        ))
    }

    private fun shuffleOrder(playNext: IntRange = IntRange.EMPTY) {
        val index = player.currentMediaItemIndex
        if (index !in queue.indices || queue.size != player.mediaItemCount) return
        val order = if (audio.preferences.value.smart) {
            shuffle.order(queue.map { it.mediaUri }, index)
        } else {
            (listOf(index) + queue.indices.filter { it != index }.shuffled()).toIntArray()
        }
        val prioritized = if (playNext.isEmpty()) order else {
            (listOf(index) + playNext + order.filterNot { it == index || it in playNext }).toIntArray()
        }
        player.setShuffleOrder(ShuffleOrder.DefaultShuffleOrder(prioritized, Random.nextLong()))
    }

    private fun record(position: Long, duration: Long) {
        val track = current ?: return
        if (!history.shouldRecord(position, duration.takeIf { it > 0 } ?: track.durationMs)) return
        scope.launch(Dispatchers.IO) {
            runCatching { app.collection.recordPlay(track) }
                .onFailure { audio.error.value = "Unable to save listening history." }
        }
    }

    private val events = object : Player.Listener {
        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (reason != Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) return
            val updated = player.tracks()
            if (updated == queue) return
            val added = updated.size - queue.size
            val next = player.currentMediaItemIndex + 1
            val inserted = added > 0 && next in 1..queue.size &&
                player.getMediaItemAt(next).mediaMetadata.extras?.getBoolean("playNext") == true &&
                updated.take(next) == queue.take(next) && updated.drop(next + added) == queue.drop(next)
            queue = updated
            if (!inserted) shuffle.clear()
            if (player.shuffleModeEnabled) {
                shuffleOrder(if (inserted) next until next + added else IntRange.EMPTY)
            }
            if (queue.isEmpty()) {
                player.pause()
                pauseAfter(false)
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            if (shuffleModeEnabled) shuffleOrder() else shuffle.clear()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            current = mediaItem?.track()
            history.begin(player.isPlaying)
            mediaItem?.let { shuffle.remember(it.mediaId) }
            processor.updateGain(player.currentTracks, audio.preferences.value.gainMode)
        }

        override fun onTracksChanged(tracks: Tracks) {
            processor.updateGain(tracks, audio.preferences.value.gainMode)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int
        ) {
            if (oldPosition.mediaItem?.mediaId == current?.mediaUri) {
                val duration = if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) oldPosition.positionMs
                    else current?.durationMs ?: 0
                record(oldPosition.positionMs, duration)
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM && audio.stopAfter.value) {
                pauseAfter(false)
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            history.playing(isPlaying)
            clock?.cancel()
            if (isPlaying) {
                consecutiveErrors = 0
                clock = scope.launch {
                    var ticks = 0
                    while (isActive) {
                        delay(1000)
                        record(player.currentPosition, player.duration)
                        if (++ticks % 5 == 0) save()
                    }
                }
            } else {
                audio.spectrum.value = emptyList()
                audio.waveform.value = emptyList()
                record(player.currentPosition, player.duration)
            }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            if (started) widget()
            if (events.containsAny(Player.EVENT_PLAY_WHEN_READY_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED)) {
                stopTask?.cancel()
                if (!player.playWhenReady || player.playbackState == Player.STATE_ENDED) {
                    stopTask = scope.launch {
                        // Let a paused notification resume promptly without retaining an idle service forever.
                        delay(5 * 60_000L)
                        stopSelf()
                    }
                }
            }
            if (events.containsAny(
                Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED, Player.EVENT_REPEAT_MODE_CHANGED, Player.EVENT_POSITION_DISCONTINUITY,
                Player.EVENT_PLAYBACK_PARAMETERS_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED
            )) save()
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            audio.sessionId.value = audioSessionId
        }

        override fun onPlayerError(error: PlaybackException) {
            audio.error.value = "This track is unavailable or unreadable."
            val item = player.currentMediaItem ?: return
            scope.launch {
                yield()
                if (player.currentMediaItem != item || player.playerError == null) return@launch
                val index = player.currentMediaItemIndex
                // Do not drain a saved queue on a revoked grant or disconnected SD card.
                if (++consecutiveErrors > 2 || error.errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION) {
                    player.pause()
                    return@launch
                }
                val resume = player.playWhenReady && player.hasNextMediaItem()
                player.removeMediaItem(index)
                if (resume && player.mediaItemCount > 0) player.prepare() else player.pause()
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) stopSelf()
    }

    override fun onDestroy() {
        save()
        scope.cancel()
        audio.widget.value = WidgetState(current.takeIf { audio.preferences.value.restore }, false, player.hasNextMediaItem())
        audio.ready.value = false
        audio.remaining.value = 0
        audio.stopAfter.value = false
        audio.effects.value = AudioEffectsState()
        audio.sessionId.value = 0
        audio.spectrum.value = emptyList()
        audio.waveform.value = emptyList()
        player.removeListener(events)
        session.release()
        player.release()
        super.onDestroy()
    }
}
