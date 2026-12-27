package com.moosich.player.feature.library

import com.moosich.player.core.Dimensions as Rhythm
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import com.moosich.player.core.Artwork
import com.moosich.player.model.Track
import com.moosich.player.repository.Category
import com.moosich.player.repository.group
import kotlin.math.roundToInt


@Composable
internal fun Action(icon: ImageVector, label: String, active: Boolean = false, action: () -> Unit) {
    IconButton(action) {
        Icon(icon, label, tint = if (active) MaterialTheme.colorScheme.primary else LocalContentColor.current)
    }
}

@Composable
internal fun Label(text: String, detail: String?, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(text, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!detail.isNullOrBlank()) Text(detail, style = MaterialTheme.typography.bodyMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun LibraryRow(
    title: String, detail: String?, track: Track?, click: (() -> Unit)?,
    icon: ImageVector? = null, drag: ((Int) -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}
) {
    var height by remember { mutableIntStateOf(1) }
    var offset by remember { mutableFloatStateOf(0f) }
    val latest by rememberUpdatedState(drag)
    Row(Modifier.fillMaxWidth().onSizeChanged { height = it.height }
        .zIndex(if (offset == 0f) 0f else 1f).graphicsLayer { translationY = offset }
        .then(if (offset != 0f) Modifier.background(MaterialTheme.colorScheme.surfaceVariant) else Modifier)
        .then(if (click == null) Modifier else Modifier.clickable(onClick = click)).padding(start = Rhythm.space, end = Rhythm.gap, top = Rhythm.gap, bottom = Rhythm.gap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (drag != null) Icon(Icons.Rounded.DragHandle, "Hold and drag to move $title",
            Modifier.size(Rhythm.target).pointerInput(title) {
                detectDragGesturesAfterLongPress(
                    onDragEnd = {
                        latest?.invoke((offset / height).roundToInt())
                        offset = 0f
                    },
                    onDragCancel = { offset = 0f }
                ) { change, amount -> change.consume(); offset += amount.y }
            }.padding(Rhythm.gap))
        if (icon == null) Artwork(track, Modifier.size(Rhythm.thumb).clip(MaterialTheme.shapes.small))
        else Icon(icon, null, Modifier.size(Rhythm.target).padding(Rhythm.gap), tint = MaterialTheme.colorScheme.primary)
        Label(title, detail, Modifier.weight(1f).padding(horizontal = Rhythm.space))
        actions()
    }
}

@Composable
internal fun CoverStrip(
    tracks: List<Track>, group: Boolean = false, select: (Int) -> Unit
) {
    LazyRow(contentPadding = PaddingValues(horizontal = Rhythm.edge),
        horizontalArrangement = Arrangement.spacedBy(Rhythm.space)) {
        itemsIndexed(tracks) { index, track ->
            Column(Modifier.width(Rhythm.tile).clickable { select(index) }) {
                Artwork(track, Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.small))
                Label(if (group) track.group(Category.Albums) else track.title, track.artist,
                    Modifier.padding(top = Rhythm.gap))
            }
        }
    }
}

internal fun count(size: Int) = if (size == 1) "1 song" else "$size songs"
internal fun duration(track: Track): String {
    val time = track.durationMs / 1000
    return if (time == 0L) "" else "${time / 60}:${(time % 60).toString().padStart(2, '0')}"
}
