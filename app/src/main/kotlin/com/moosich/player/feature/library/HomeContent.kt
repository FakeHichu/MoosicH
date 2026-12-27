package com.moosich.player.feature.library

import com.moosich.player.core.Dimensions as Rhythm
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.core.Artwork
import com.moosich.player.model.Track
import com.moosich.player.repository.PlaybackRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
internal fun SectionHeading(title: String, count: Int? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Rhythm.edge).padding(top = Rhythm.edge, bottom = Rhythm.space),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        if (count != null) Text(count.toString(), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LeadRecord(player: PlaybackRepository, tracks: List<Track>, openPlayer: () -> Unit) {
    val current by remember(player) { player.state.map { it.currentTrack }.distinctUntilChanged() }
        .collectAsStateWithLifecycle(player.state.value.currentTrack)
    val record = current ?: tracks.firstOrNull() ?: return
    fun play() {
        if (current == null) player.playQueue(tracks, 0)
        else if (!player.state.value.isPlaying) player.resume()
        openPlayer()
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Rhythm.edge)) {
        val wide = maxWidth >= Rhythm.maxArt
        val cover: @Composable (Modifier) -> Unit = { modifier ->
            Artwork(record, modifier.aspectRatio(1f).clip(MaterialTheme.shapes.medium).clickable { play() })
        }
        val info: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier) {
                Text(if (current == null) "Latest in your library" else "Continue listening",
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Label(record.title, record.artist ?: "Unknown artist", Modifier.padding(vertical = Rhythm.gap))
                FilledIconButton(::play) { Icon(Icons.Rounded.PlayArrow, "Listen to ${record.title}") }
            }
        }
        if (wide) Row(verticalAlignment = Alignment.CenterVertically) {
            cover(Modifier.weight(1f))
            info(Modifier.weight(1f).padding(start = Rhythm.edge))
        } else Column {
            cover(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth().padding(top = Rhythm.space), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (current == null) "Latest in your library" else "Continue listening",
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    Label(record.title, record.artist ?: "Unknown artist")
                }
                FilledIconButton(::play) { Icon(Icons.Rounded.PlayArrow, "Listen to ${record.title}") }
            }
        }
    }
}

internal fun LazyListScope.home(
    state: LibraryUiState, player: PlaybackRepository, openPlayer: () -> Unit,
    openLibrary: () -> Unit, select: (BrowseQuery) -> Unit
) {
    item {
        Row(Modifier.fillMaxWidth().padding(horizontal = Rhythm.edge, vertical = Rhythm.space),
            verticalAlignment = Alignment.CenterVertically) {
            Text("MoosicH", Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
            Action(Icons.Rounded.LibraryMusic, "Open library", action = openLibrary)
        }
    }
    val latest = state.collections[Smart.Added].orEmpty()
    if (state.tracks.isNotEmpty()) item {
        LeadRecord(player, latest.ifEmpty { state.tracks }, openPlayer)
    }
    for (key in listOf(Smart.Recent, Smart.Added, Smart.Favorites, Smart.Frequent)) {
        val tracks = state.collections[key].orEmpty()
        if (tracks.isNotEmpty()) item {
            Box(Modifier.clickable { select(BrowseQuery(smart = key)) }) {
                SectionHeading(key.label, tracks.size)
            }
            CoverStrip(tracks.take(12)) {
                player.playQueue(tracks, it)
                openPlayer()
            }
        }
    }
    if (state.playlists.isNotEmpty()) item { SectionHeading("Your playlists") }
    items(state.playlists.take(4)) { list ->
        LibraryRow(list.name, count(list.trackUris.size), list.trackUris.firstNotNullOfOrNull(state.byUri::get),
            { select(BrowseQuery(playlist = list.id)) })
    }
    item {
        TextButton(openLibrary, Modifier.fillMaxWidth().padding(vertical = Rhythm.space)) { Text("Browse library") }
    }
}
