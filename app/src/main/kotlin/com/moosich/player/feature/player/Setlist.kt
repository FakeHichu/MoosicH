package com.moosich.player.feature.player

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.theme.LocalSkin
import com.moosich.player.core.theme.skinFont
import com.moosich.player.model.PlaybackState
import com.moosich.player.repository.PlaybackRepository
import kotlin.math.abs

@Composable
internal fun Setlist(player: PlaybackRepository, state: PlaybackState) {
    val skin = LocalSkin.current
    val colors = MaterialTheme.colorScheme
    val queue = state.queue
    val current = state.currentQueueIndex
    val list = rememberLazyListState()
    LaunchedEffect(current, state.currentTrack?.mediaUri) {
        if (current in queue.indices) list.scrollToItem(current)
    }
    var target by remember(queue, current) { mutableIntStateOf(-1) }
    Column(Modifier.fillMaxSize()) {
        val label = when {
            queue.isEmpty() -> "Empty queue"
            current !in queue.indices -> "Playlist order"
            state.shuffleEnabled -> "Playlist order · Shuffle on"
            current == queue.lastIndex -> "Last in queue"
            else -> "Queue"
        }
        Text(if (current in queue.indices) "$label  ·  ${current + 1} / ${queue.size}" else label,
            Modifier.padding(vertical = D.gap), style = MaterialTheme.typography.labelLarge, color = colors.tertiary)
        LazyColumn(Modifier.weight(1f), state = list) {
            // Media can occur more than once. The index, not the URI, identifies each row.
            itemsIndexed(queue) { index, track ->
                val selectedTrack = index == current
                var dragging by remember(queue, current) { mutableStateOf(false) }
                var offset by remember(queue, current) { mutableFloatStateOf(0f) }
                fun move(to: Int): Boolean {
                    val live = player.state.value
                    if (to !in queue.indices || to == index || live.queue != queue ||
                        live.currentQueueIndex != current) return false
                    player.moveQueueItem(index, to)
                    return true
                }
                Row(Modifier.fillMaxWidth().zIndex(if (dragging) 1f else 0f)
                    .graphicsLayer { translationY = offset }
                    .background(when {
                        dragging -> colors.surface
                        target == index -> colors.secondaryContainer
                        selectedTrack -> colors.primaryContainer
                        else -> androidx.compose.ui.graphics.Color.Transparent
                    }), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).semantics { selected = selectedTrack }
                        .clickable(onClickLabel = "Play track ${index + 1}") {
                            if (player.state.value.queue == queue) player.playIndex(index)
                        }.heightIn(min = D.target).padding(D.gap),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(D.inset)) {
                        Text((index + 1).toString().padStart(2, '0'), fontFamily = skinFont(skin.timeType),
                            color = if (selectedTrack) colors.primary else colors.onSurfaceVariant)
                        Column(Modifier.weight(1f)) {
                            Text(track.title.ifBlank { "Unknown title" }, fontFamily = skinFont(skin.titleType),
                                maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                            Text(track.artist ?: "Unknown artist", fontFamily = skinFont(skin.artistType),
                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (queue.size > 1) Box(Modifier.size(D.target).semantics {
                        contentDescription = "Move track ${index + 1}, ${track.title}"
                        customActions = buildList {
                            if (index > 0) add(CustomAccessibilityAction("Move up") { move(index - 1) })
                            if (index < queue.lastIndex) add(CustomAccessibilityAction("Move down") { move(index + 1) })
                        }
                    }.pointerInput(index, queue, current) {
                        fun reset() { dragging = false; offset = 0f; target = -1 }
                        detectDragGestures(
                            onDragStart = { dragging = true; target = index },
                            onDragCancel = ::reset,
                            onDragEnd = { move(target); reset() }
                        ) { change, amount ->
                            change.consume()
                            offset += amount.y
                            val rows = list.layoutInfo.visibleItemsInfo
                            val from = rows.firstOrNull { it.index == index } ?: return@detectDragGestures
                            val y = from.offset + from.size / 2 + offset
                            target = rows.minByOrNull { abs(y - it.offset - it.size / 2) }?.index ?: index
                        }
                    }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DragHandle, null, tint = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
