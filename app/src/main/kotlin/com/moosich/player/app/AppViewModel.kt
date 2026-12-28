package com.moosich.player.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moosich.player.MoosicHApplication
import com.moosich.player.model.Track
import com.moosich.player.playback.app.PlaybackRepositoryImpl
import com.moosich.player.repository.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val graph = application as MoosicHApplication
    val player: PlaybackRepository = PlaybackRepositoryImpl(graph)
    val library: LibraryRepository = graph.library
    val collection: PlaylistRepository = graph.collection
    val skins: SkinRepository = graph.skins
    val lyrics = graph.lyrics
    val backup = com.moosich.player.data.backup.BackupManager(graph.contentResolver, graph.collection, library, skins)
    val skin = skins.observeActiveSkin().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), skins.getBuiltInPresets().first())
    val favorites = collection.observeFavorites().map { tracks -> tracks.mapTo(hashSetOf()) { it.mediaUri }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    private val messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val errors = messages.asSharedFlow()
    private val requests = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
    val playerRequests = requests.receiveAsFlow()
    fun showPlayer() { requests.trySend(Unit) }
    private var scan: Job? = null

    init { player.connect() }

    fun refresh() {
        scan?.cancel()
        scan = perform { library.scan() }
    }

    fun toggleFavorite(track: Track) = perform {
        if (collection.isFavorite(track.mediaUri)) collection.removeFavorite(track.mediaUri)
        else collection.addFavorite(track)
    }

    fun perform(block: suspend () -> Unit) = viewModelScope.launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            messages.emit("Couldn’t save or load this item. Check access and try again.")
        }
    }

    override fun onCleared() = player.release()
}
