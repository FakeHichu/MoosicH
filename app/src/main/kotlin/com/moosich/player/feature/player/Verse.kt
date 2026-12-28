package com.moosich.player.feature.player

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.theme.LocalSkin
import com.moosich.player.core.theme.skinFont
import com.moosich.player.lyrics.LrcDocument
import com.moosich.player.model.PlaybackState
import com.moosich.player.repository.LyricsRepository
import com.moosich.player.repository.PlaybackRepository
import kotlinx.coroutines.CancellationException

@Composable
internal fun Verse(player: PlaybackRepository, state: PlaybackState, lyrics: LyricsRepository?, open: (String) -> Unit) {
    val track = state.currentTrack ?: return
    val skin = LocalSkin.current
    val colors = MaterialTheme.colorScheme
    key(track.mediaUri, lyrics) {
        var failed by remember { mutableStateOf(false) }
        val document by produceState<LrcDocument?>(null) {
            value = try {
                lyrics?.load(track) ?: LrcDocument(emptyList())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed = true
                LrcDocument(emptyList())
            }
        }
        val doc = document
        if (doc == null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        } else if (doc.lines.isEmpty()) {
            Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (failed) "Couldn’t read lyrics" else "No lyrics for this track",
                    style = MaterialTheme.typography.titleLarge, fontFamily = skinFont(skin.lyricType))
                TextButton(onClick = { open("Lyrics") }) { Text("Choose local lyrics") }
            }
        } else {
            val list = rememberLazyListState()
            val active = doc.active(state.positionMs)
            val dragging by list.interactionSource.collectIsDraggedAsState()
            var follow by remember { mutableStateOf(true) }
            LaunchedEffect(dragging) { if (dragging) follow = false }
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.fillMaxWidth().heightIn(min = D.target).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (!follow && doc.timed) {
                        Button(onClick = { follow = true }) { Text("Follow") }
                    }
                    TextButton(onClick = { open("Lyrics") }) {
                        Text(if (doc.timed) "Synced lyrics" else "Plain lyrics")
                    }
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val inset = if (doc.timed) maxHeight / 3 else D.gap
                    LaunchedEffect(active, follow, inset, skin.motion) {
                        if (doc.timed && follow && !dragging) {
                            val target = active.coerceAtLeast(0)
                            if (skin.motion) list.animateScrollToItem(target) else list.scrollToItem(target)
                        }
                    }
                    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(vertical = inset)) {
                        itemsIndexed(doc.lines) { index, line ->
                            val current = index == active
                            val stamp = line.timeMs
                            Box(Modifier.fillMaxWidth().then(
                                if (stamp == null) Modifier else Modifier
                                    .semantics { selected = current }
                                    .clickable(onClickLabel = "Seek to line") {
                                        if (player.state.value.currentTrack?.mediaUri == track.mediaUri) {
                                            player.seekTo(stamp)
                                            follow = true
                                        }
                                    }
                            ).heightIn(min = D.target).padding(horizontal = D.gap, vertical = D.small),
                                contentAlignment = Alignment.CenterStart) {
                                Text(line.text, style = when {
                                    current -> MaterialTheme.typography.headlineMedium
                                    doc.timed -> MaterialTheme.typography.titleMedium
                                    else -> MaterialTheme.typography.titleLarge
                                }, color = when {
                                    current -> colors.tertiary
                                    doc.timed -> colors.onSurfaceVariant
                                    else -> colors.onBackground
                                }, fontFamily = skinFont(skin.lyricType))
                            }
                        }
                    }
                }
            }
        }
    }
}
