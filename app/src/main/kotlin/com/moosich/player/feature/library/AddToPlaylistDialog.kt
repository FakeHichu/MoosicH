package com.moosich.player.feature.library

import com.moosich.player.core.Dimensions as Rhythm
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.model.Track
import com.moosich.player.repository.PlaylistRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun AddToPlaylistDialog(tracks: List<Track>, collection: PlaylistRepository, dismiss: () -> Unit) {
    val lists by remember(collection) { collection.observePlaylists() }
        .collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    fun save(id: Long?) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                if (id == null) collection.saveQueueAsPlaylist(name, tracks) else collection.addTracks(id, tracks)
                dismiss()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                failed = true
            } finally {
                busy = false
            }
        }
    }
    if (tracks.isEmpty()) {
        androidx.activity.compose.BackHandler { if (!busy) dismiss() }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(Rhythm.edge),
            verticalArrangement = Arrangement.spacedBy(Rhythm.space)) {
            item { Text("Create playlist", style = MaterialTheme.typography.headlineMedium) }
            item {
                OutlinedTextField(name, { name = it.take(128) }, Modifier.fillMaxWidth(),
                    singleLine = true, label = { Text("New playlist name") }, enabled = !busy)
            }
            if (failed) item { Text("Could not save playlist", color = MaterialTheme.colorScheme.error) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(Rhythm.gap)) {
                    Button({ save(null) }, enabled = !busy && name.isNotBlank()) { Text("Create") }
                    TextButton(dismiss, enabled = !busy) { Text("Cancel") }
                }
            }
        }
        return
    }
    AlertDialog(
        onDismissRequest = { if (!busy) dismiss() },
        title = { Text("Add to playlist") },
        text = {
            Column {
                OutlinedTextField(name, { name = it.take(128) }, singleLine = true,
                    label = { Text("New playlist name") }, enabled = !busy)
                if (failed) Text("Could not save playlist", color = MaterialTheme.colorScheme.error)
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(lists, key = { it.id }) { list ->
                        Text(list.name, Modifier.fillMaxWidth().clickable(enabled = !busy) { save(list.id) }
                            .padding(vertical = Rhythm.space))
                    }
                }
            }
        },
        confirmButton = {
            TextButton({ save(null) }, enabled = !busy && name.isNotBlank()) { Text("Create") }
        },
        dismissButton = { TextButton(dismiss, enabled = !busy) { Text("Cancel") } }
    )
}
