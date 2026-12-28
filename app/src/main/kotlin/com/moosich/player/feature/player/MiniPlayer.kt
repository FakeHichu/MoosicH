package com.moosich.player.feature.player

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.core.Artwork
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.theme.*
import com.moosich.player.model.MiniStyle
import com.moosich.player.model.PlayerLayout
import com.moosich.player.repository.PlaybackRepository

@Composable
fun MiniPlayer(player: PlaybackRepository, openPlayer: () -> Unit, modifier: Modifier = Modifier) {
    val state by player.state.collectAsStateWithLifecycle()
    val track = state.currentTrack ?: return
    val c = MaterialTheme.colorScheme
    val skin = LocalSkin.current
    val compact = skin.miniStyle == MiniStyle.COMPACT ||
        (skin.miniStyle == MiniStyle.AUTO && skin.layout == PlayerLayout.COMPACT)
    val expanded = skin.miniStyle == MiniStyle.EXPANDED
    val frame = if (skin.miniStyle == MiniStyle.FLOATING)
        Modifier.padding(horizontal = D.inset, vertical = D.gap).clip(MaterialTheme.shapes.medium)
    else Modifier
    Column(frame.fillMaxWidth().background(c.surface).then(
        if (skin.border) Modifier.border(D.fine / 2, c.outlineVariant) else Modifier
    )) {
        Row(
            Modifier.padding(horizontal = skin.spacingDp.dp / 2, vertical = if (compact) D.small else D.gap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f).heightIn(min = D.target).clickable(onClickLabel = "Open player", onClick = openPlayer),
                verticalAlignment = Alignment.CenterVertically) {
                Artwork(track, Modifier.size(if (expanded) D.target + D.margin else D.target).then(modifier).clip(skin.artShape))
                Column(Modifier.weight(1f).padding(horizontal = D.gap)) {
                    Text(track.title, fontFamily = skinFont(skin.titleType),
                        style = if (expanded) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        color = c.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist ?: "Unknown artist", fontFamily = skinFont(skin.artistType),
                        style = if (expanded) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                        color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (compact && skin.miniStyle == MiniStyle.AUTO) Text(clock(state.positionMs),
                    fontFamily = skinFont(skin.timeType), color = c.tertiary,
                    modifier = Modifier.padding(end = D.gap))
            }
            PlayButton(player, state.isPlaying, mini = true)
            Key("Next", Icons.Rounded.SkipNext, action = player::skipToNext)
        }
        LinearProgressIndicator(
            progress = { (state.positionMs.toFloat() / state.durationMs.coerceAtLeast(1)).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(D.fine), color = c.tertiary, trackColor = c.outlineVariant
        )
    }
}
