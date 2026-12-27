package com.moosich.player.feature.queue

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.core.Artwork
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.theme.*
import com.moosich.player.model.*
import com.moosich.player.repository.PlaybackRepository
import kotlin.math.roundToInt

@Composable
fun QueueScreen(player: PlaybackRepository, library: () -> Unit, save: (List<Track>) -> Unit) {
    val state by player.state.collectAsStateWithLifecycle()
    val queue = state.queue
    val skin = LocalSkin.current
    val colors = MaterialTheme.colorScheme
    val list = rememberLazyListState(initialFirstVisibleItemIndex = state.currentQueueIndex.coerceAtLeast(0))
    var confirm by remember { mutableStateOf(false) }
    var dragged by remember { mutableIntStateOf(-1) }
    var offset by remember { mutableFloatStateOf(0f) }
    var target by remember { mutableIntStateOf(-1) }
    val compact = skin.layout == PlayerLayout.COMPACT
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Clear the queue?") },
        text = { Text("Playback will stop. Your playlists and audio files will stay on this device.") },
        confirmButton = { TextButton(onClick = { player.clearQueue(); confirm = false }) { Text("Clear") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = D.gap), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = library) { Text("Add songs") }
        if (queue.isNotEmpty()) {
            TextButton(onClick = { save(queue) }) { Text("Save playlist") }
            FilterChip(state.shuffleEnabled, { player.setShuffleEnabled(!state.shuffleEnabled) }, { Text("Shuffle") })
            TextButton(onClick = { confirm = true }) { Text("Clear") }
        }
    }
    if (queue.isEmpty()) {
        Text("The queue is empty", Modifier.padding(D.margin), style = MaterialTheme.typography.headlineSmall)
        return
    }
    Text("Track ${state.currentQueueIndex + 1} of ${queue.size}" + if (state.shuffleEnabled) " • Shuffle on, showing playlist order" else "",
        Modifier.padding(horizontal = D.inset, vertical = D.gap), style = MaterialTheme.typography.labelLarge)
    LazyColumn(state = list) {
        itemsIndexed(queue) { index, track ->
            val current = index == state.currentQueueIndex
            val moving = dragged == index
            val background = when {
                moving -> colors.surface
                target == index -> colors.secondaryContainer
                current -> colors.primaryContainer
                else -> colors.background
            }
            Row(Modifier.fillMaxWidth().zIndex(if (moving) 1f else 0f)
                .graphicsLayer { translationY = if (moving) offset else 0f }
                .background(background).padding(vertical = if (compact) D.fine else D.gap),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(D.target).semantics {
                    contentDescription = "Move ${track.title}"
                    customActions = buildList {
                        if (index > 0) add(CustomAccessibilityAction("Move up") { player.moveQueueItem(index, index - 1); true })
                        if (index < queue.lastIndex) add(CustomAccessibilityAction("Move down") { player.moveQueueItem(index, index + 1); true })
                    }
                }.pointerInput(index, queue) {
                    fun reset() { dragged = -1; offset = 0f; target = -1 }
                    detectDragGestures(
                        onDragStart = { dragged = index; target = index },
                        onDragCancel = ::reset,
                        onDragEnd = {
                            if (target in queue.indices && target != index) player.moveQueueItem(index, target)
                            reset()
                        }
                    ) { change, amount ->
                        change.consume()
                        offset += amount.y
                        val info = list.layoutInfo.visibleItemsInfo
                        val row = info.firstOrNull { it.index == index } ?: return@detectDragGestures
                        val y = row.offset + row.size / 2 + offset.roundToInt()
                        target = info.minByOrNull { kotlin.math.abs(it.offset + it.size / 2 - y) }?.index ?: index
                    }
                }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.DragHandle, null, tint = colors.onSurfaceVariant)
                }
                Row(Modifier.weight(1f).clickable { player.playIndex(index) }.semantics { selected = current },
                    verticalAlignment = Alignment.CenterVertically) {
                    Artwork(track, Modifier.size(if (compact) D.target else D.thumbnail).clip(skin.artShape))
                    Column(Modifier.weight(1f).padding(horizontal = skin.spacingDp.dp / 2)) {
                        Text(track.title, style = MaterialTheme.typography.titleMedium,
                            color = if (current) colors.primary else colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist ?: "Unknown artist", color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (current) Icon(Icons.Rounded.GraphicEq, "Current track", tint = colors.primary)
                }
                IconButton(onClick = { player.removeFromQueue(index) }) { Icon(Icons.Rounded.Close, "Remove ${track.title}") }
            }
        }
    }
}
