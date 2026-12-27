package com.moosich.player.feature.library

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.moosich.player.model.Track
import com.moosich.player.repository.PlaybackRepository

internal class MenuEntries(private val close: () -> Unit) {
    @Composable
    fun entry(label: String, action: () -> Unit) {
        DropdownMenuItem({ Text(label) }, {
            close()
            action()
        })
    }
}

@Composable
internal fun Menu(label: String, items: @Composable MenuEntries.() -> Unit) {
    var opened by remember { mutableStateOf(false) }
    Box {
        Action(Icons.Rounded.MoreVert, label) { opened = true }
        DropdownMenu(opened, { opened = false }) { MenuEntries { opened = false }.items() }
    }
}

internal fun LazyListScope.listSongs(
    results: Results, state: LibraryUiState, vm: LibraryViewModel, player: PlaybackRepository,
    play: (Int) -> Unit, add: (Track) -> Unit
) {
    val list = results.playlist
    val collection = vm.collection
    if (list == null) {
        itemsIndexed(results.tracks, key = { _, track -> track.mediaUri }) { index, track ->
            Song(track, state, vm, player, { play(index) }, { add(track) })
        }
        return
    }
    itemsIndexed(list.trackUris, key = { _, uri -> uri }) { index, uri ->
        fun remove() = vm.perform { collection.removeTrackFromPlaylist(list.id, uri) }
        val track = state.byUri[uri]
        if (track == null) {
            LibraryRow("Unavailable song", "Reconnect storage or remove this entry", null,
                null, Icons.Rounded.MusicOff) {
                Action(Icons.Rounded.RemoveCircleOutline, "Remove unavailable song", action = ::remove)
            }
        } else {
            val last = list.trackUris.lastIndex
            fun move(delta: Int) {
                val target = (index + delta).coerceIn(0, last)
                if (target != index) vm.perform { collection.reorderTrack(list.id, index, target) }
            }
            Song(track, state, vm, player,
                { play(results.tracks.indexOfFirst { it.mediaUri == uri }) }, { add(track) }, ::move) {
                if (index > 0) entry("Move up") { move(-1) }
                if (index < last) entry("Move down") { move(1) }
                entry("Remove from playlist") { remove() }
            }
        }
    }
}

@Composable
private fun Song(
    track: Track, state: LibraryUiState, vm: LibraryViewModel, player: PlaybackRepository,
    play: () -> Unit, add: () -> Unit, move: ((Int) -> Unit)? = null,
    extra: @Composable MenuEntries.() -> Unit = {}
) {
    val detail = listOfNotNull(track.artist ?: "Unknown artist", track.album).joinToString(" / ")
    val title = track.trackNumber?.let { "$it   ${track.title}" } ?: track.title
    val favorite = track.mediaUri in state.favorites
    LibraryRow(title, detail, track, play, drag = move) {
        if (move == null) Text(duration(track), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Menu("Options for ${track.title}") {
            entry(if (favorite) "Remove from favourites" else "Add to favourites") {
                vm.perform {
                    if (favorite) vm.collection.removeFavorite(track.mediaUri)
                    else vm.collection.addFavorite(track)
                }
            }
            entry("Play next") { player.enqueue(listOf(track), true) }
            entry("Add to queue") { player.addToQueue(track) }
            entry("Add to playlist", add)
            extra()
        }
    }
}
