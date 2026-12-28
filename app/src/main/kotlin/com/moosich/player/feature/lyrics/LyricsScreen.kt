package com.moosich.player.feature.lyrics

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.theme.LocalSkin
import com.moosich.player.core.theme.skinFont
import com.moosich.player.lyrics.LrcDocument
import com.moosich.player.repository.*
import kotlinx.coroutines.*

@Composable
fun LyricsScreen(player: PlaybackRepository, repository: LyricsRepository) {
    val state by player.state.collectAsStateWithLifecycle()
    val track = state.currentTrack
    if (track == null) {
        Text("Play a track to view lyrics.", Modifier.padding(D.margin))
        return
    }
    key(track.mediaUri) {
        val scope = rememberCoroutineScope()
        val list = rememberLazyListState()
        var doc by remember { mutableStateOf(LrcDocument(emptyList())) }
        var error by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(true) }
        var following by remember { mutableStateOf(true) }
        val dragging by list.interactionSource.collectIsDraggedAsState()
        suspend fun read(action: suspend () -> LrcDocument) {
            busy = true
            error = null
            try {
                doc = action()
                following = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "Couldn’t read lyrics. Choose a text or LRC file up to 512 KiB."
            } finally {
                busy = false
            }
        }
        LaunchedEffect(track.mediaUri) { read { repository.load(track) } }
        val pick = rememberLauncherForActivityResult(OpenDocument()) { uri ->
            if (uri != null) scope.launch { read { repository.attach(track, uri) } }
        }
        val index = doc.active(state.positionMs)
        val motion = LocalSkin.current.motion
        LaunchedEffect(dragging) { if (dragging) following = false }
        LaunchedEffect(index, following, doc) {
            if (index >= 0 && following) {
                val offset = -list.layoutInfo.viewportSize.height / 3
                if (motion) list.animateScrollToItem(index, offset) else list.scrollToItem(index, offset)
            }
        }
        Column(Modifier.padding(horizontal = D.margin).fillMaxSize()) {
            Text(track.title, fontFamily = skinFont(LocalSkin.current.titleType), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleLarge)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (doc.lines.isEmpty()) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (!busy) Text("No lyrics found. Attach a local file for this track.", style = MaterialTheme.typography.headlineSmall)
                }
            } else {
                Text(if (doc.timed) "Synced lyrics" else "Plain text", color = MaterialTheme.colorScheme.primary)
                LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(vertical = D.margin)) {
                    itemsIndexed(doc.lines) { i, line ->
                        Text(line.text, Modifier.fillMaxWidth().then(
                            if (line.timeMs != null) Modifier.clickable(onClickLabel = "Seek to line") {
                                player.seekTo(line.timeMs)
                                following = true
                            } else Modifier
                        ).padding(vertical = D.gap), fontFamily = skinFont(LocalSkin.current.lyricType), style = MaterialTheme.typography.headlineSmall,
                            color = when {
                                !doc.timed -> MaterialTheme.colorScheme.onBackground
                                i == index -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            })
                    }
                }
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                if (!following && doc.timed) Button(onClick = { following = true }) { Text("Follow") }
                TextButton(onClick = { pick.launch(arrayOf("*/*")) }, enabled = !busy) { Text("Choose lyrics") }
                if (doc.lines.isNotEmpty()) TextButton(onClick = {
                    scope.launch { read { repository.detach(track); repository.load(track) } }
                }, enabled = !busy) { Text("Use embedded") }
                TextButton(onClick = { if (state.isPlaying) player.pause() else player.resume() }) {
                    Text(if (state.isPlaying) "Pause" else "Play")
                }
            }
        }
    }
}
