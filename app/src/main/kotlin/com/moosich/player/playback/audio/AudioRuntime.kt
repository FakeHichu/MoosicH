package com.moosich.player.playback.audio

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.moosich.player.model.Track
import com.moosich.player.MoosicHApplication
import com.moosich.player.playback.widget.*
import com.moosich.player.repository.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicInteger

private val Context.audioStorage by preferencesDataStore("audio_v1")
// Keep the large timeline out of periodic position checkpoints.
private val Context.queueStorage by preferencesDataStore("queue_v1")

@Serializable
internal data class SavedPlayback(
    val index: Int = 0,
    val position: Long = 0,
    val shuffle: Boolean = false,
    val repeat: Int = 0,
    val speed: Float = 1f,
    val uri: String? = null,
)

internal data class SessionSnapshot(val tracks: List<Track>, val state: SavedPlayback) {
    fun restored(available: (Track) -> Boolean): SessionSnapshot {
        val retained = tracks.filter(available)
        val selected = retained.getOrNull(state.index)?.takeIf { it.mediaUri == state.uri }
        val index = if (selected != null) state.index else retained.indexOfFirst { it.mediaUri == state.uri }
        return SessionSnapshot(retained, state.copy(
            index = index.coerceAtLeast(0),
            position = if (index < 0) 0 else state.position.coerceAtLeast(0)
        ))
    }
}

/** Process-scoped storage serializes writes so service teardown cannot lose a final checkpoint. */
class AudioRuntime(context: Context) {
    private val storage = context.applicationContext.audioStorage
    private val timelines = context.applicationContext.queueStorage
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queueKey = stringPreferencesKey("queue")
    private val stateKey = stringPreferencesKey("position")
    private val audioKey = stringPreferencesKey("effects")
    private val json = Json { ignoreUnknownKeys = true }
    private val saves = Channel<SessionSnapshot>(Channel.CONFLATED)
    private val updates = Channel<AudioPreferences>(Channel.CONFLATED)
    internal val preferences = MutableStateFlow(AudioPreferences())
    internal val effects = MutableStateFlow(AudioEffectsState())
    internal val sessionId = MutableStateFlow(0)
    internal val error = MutableStateFlow<String?>(null)
    internal val waveform = MutableStateFlow<List<Float>>(emptyList())
    internal val spectrum = MutableStateFlow<List<Float>>(emptyList())
    internal val analyzers = AtomicInteger()
    internal val remaining = MutableStateFlow(0)
    internal val stopAfter = MutableStateFlow(false)
    internal val widget = MutableStateFlow<WidgetState?>(null)
    internal fun withWidget(block: suspend CoroutineScope.() -> Unit) = io.launch(block = block)
    internal val ready = MutableStateFlow(false)
    private val current = MutableStateFlow(SessionSnapshot(emptyList(), SavedPlayback()))
    private val initialized = io.async {
        runCatching {
            val data = storage.data.first()
            data[audioKey]?.let { preferences.value = json.decodeFromString(it) }
            val state = data[stateKey]?.let { json.decodeFromString<SavedPlayback>(it) } ?: SavedPlayback()
            val tracks = timelines.data.first()[queueKey]?.let { json.decodeFromString<List<Track>>(it) }.orEmpty()
            current.value = SessionSnapshot(tracks, state)
        }.onFailure { error.value = "Could not restore playback settings." }
    }

    init {
        io.launch {
            widget.filterNotNull().collectLatest { state ->
                runCatching { PlaybackWidget.render(context.applicationContext as MoosicHApplication, state) }
                    .onFailure { if (it !is CancellationException) error.value = "Home screen player unavailable." }
            }
        }
        io.launch {
            initialized.await()
            var saved: List<Track>? = null
            for (snapshot in saves) {
                runCatching {
                    if (saved !== snapshot.tracks) {
                        timelines.edit { it[queueKey] = json.encodeToString(snapshot.tracks) }
                        saved = snapshot.tracks
                    }
                    storage.edit { it[stateKey] = json.encodeToString(snapshot.state) }
                }.onFailure { error.value = "Could not save the queue." }
            }
        }
        io.launch {
            initialized.await()
            for (update in updates) {
                runCatching { storage.edit { it[audioKey] = json.encodeToString(update) } }
                    .onFailure { error.value = "Could not save audio settings." }
                delay(200)
            }
        }
    }

    internal suspend fun load(): SessionSnapshot {
        initialized.await()
        return current.value
    }

    internal fun save(snapshot: SessionSnapshot) {
        current.value = snapshot
        saves.trySend(snapshot)
    }

    internal fun configure(change: AudioPreferences.() -> AudioPreferences) {
        if (initialized.isCompleted) {
            updates.trySend(preferences.updateAndGet { it.change() })
        } else io.launch(Dispatchers.Main.immediate) {
            initialized.await()
            updates.trySend(preferences.updateAndGet { it.change() })
        }
    }
}
