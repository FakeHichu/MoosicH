package com.moosich.player.feature.library

import com.moosich.player.core.Dimensions as Rhythm
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import com.moosich.player.repository.HomeSection
import com.moosich.player.repository.LibraryOptions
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

private val HomeSection.collection get() = when (this) {
    HomeSection.Recent -> Smart.Recent
    HomeSection.Added -> Smart.Added
    HomeSection.Favorites -> Smart.Favorites
    HomeSection.Frequent -> Smart.Frequent
    HomeSection.Lead, HomeSection.Playlists -> null
}

@Composable
private fun HomeEditor(options: LibraryOptions, vm: LibraryViewModel) {
    var editing by rememberSaveable { mutableStateOf(false) }
    TextButton({ editing = !editing }) { Text(if (editing) "Done" else "Edit Home") }
    if (!editing) return
    options.homeOrder.forEachIndexed { index, section ->
        key(section) {
            val label = when (section) {
                HomeSection.Lead -> "Featured song"
                HomeSection.Playlists -> "Your playlists"
                else -> requireNotNull(section.collection).label
            }
            val shown = section !in options.hiddenHome
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).toggleable(shown, role = Role.Checkbox) {
                    vm.options { it.toggleHome(section) }
                }.padding(vertical = Rhythm.space), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(shown, null)
                    Text(label, Modifier.padding(start = Rhythm.space))
                }
                IconButton({ vm.options { it.moveHome(section, -1) } }, enabled = index > 0) {
                    Icon(Icons.Rounded.ArrowUpward, "Move $label up")
                }
                IconButton({ vm.options { it.moveHome(section, 1) } }, enabled = index < options.homeOrder.lastIndex) {
                    Icon(Icons.Rounded.ArrowDownward, "Move $label down")
                }
            }
        }
    }
    TextButton({ vm.options { it.resetHome() } }) { Text("Restore default sections") }
}

internal fun LazyListScope.home(
    state: LibraryUiState, player: PlaybackRepository, openPlayer: () -> Unit,
    openLibrary: () -> Unit, select: (BrowseQuery) -> Unit, vm: LibraryViewModel
) {
    item {
        Row(Modifier.fillMaxWidth().padding(horizontal = Rhythm.edge, vertical = Rhythm.space),
            verticalAlignment = Alignment.CenterVertically) {
            Text("MoosicH", Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
            Action(Icons.Rounded.LibraryMusic, "Open library", action = openLibrary)
        }
    }
    item {
        Column(Modifier.fillMaxWidth().padding(horizontal = Rhythm.edge)) {
            HomeEditor(state.options, vm)
        }
    }
    for (section in state.options.homeOrder) {
        if (section in state.options.hiddenHome) continue
        when (section) {
            HomeSection.Lead -> if (state.tracks.isNotEmpty()) item {
                val latest = state.collections[Smart.Added].orEmpty()
                LeadRecord(player, latest.ifEmpty { state.tracks }, openPlayer)
            }
            HomeSection.Playlists -> {
                if (state.playlists.isNotEmpty()) item { SectionHeading("Your playlists") }
                items(state.playlists.take(4)) { list ->
                    LibraryRow(list.name, count(list.trackUris.size), list.trackUris.firstNotNullOfOrNull(state.byUri::get),
                        { select(BrowseQuery(playlist = list.id)) })
                }
            }
            else -> {
                val key = requireNotNull(section.collection)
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
        }
    }
    item {
        TextButton(openLibrary, Modifier.fillMaxWidth().padding(vertical = Rhythm.space)) { Text("Browse library") }
    }
}
