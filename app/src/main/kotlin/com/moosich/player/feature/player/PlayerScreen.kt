package com.moosich.player.feature.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.core.Artwork
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.Spectrum
import com.moosich.player.core.theme.*
import com.moosich.player.model.*
import com.moosich.player.repository.PlaybackRepository

@Composable
fun PlayerScreen(
    player: PlaybackRepository,
    favorite: Boolean,
    toggleFavorite: () -> Unit,
    open: (String) -> Unit,
    more: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by player.state.collectAsStateWithLifecycle()
    val track = state.currentTrack
    val skin = LocalSkin.current
    val c = MaterialTheme.colorScheme
    var artworkTint by remember(track?.mediaUri) { mutableStateOf<Color?>(null) }
    val tint by animateColorAsState(
        artworkTint ?: c.tertiary, tween(if (skin.motion) 380 else 0), label = "Album tint"
    )
    val accent = if (skin.layout == PlayerLayout.IMMERSIVE || skin.layout == PlayerLayout.MINIMAL) {
        lerp(tint, c.onBackground, .35f).takeIf { artworkTint != null } ?: c.tertiary
    } else c.tertiary
    val background = if (skin.gradient || artworkTint != null) {
        val opacity = if (skin.gradient) .32f else .1f
        Modifier.background(Brush.verticalGradient(listOf(lerp(c.background, tint, opacity), c.background)))
    } else Modifier.background(c.background)
    MaterialTheme(colorScheme = c.copy(tertiary = accent, onTertiary = accent.ink())) {
        Column(Modifier.fillMaxSize().then(background), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = D.gap), verticalAlignment = Alignment.CenterVertically) {
                Key("Close player", Icons.Rounded.KeyboardArrowDown) { open("Back") }
                Text(skin.name, Modifier.weight(1f).padding(horizontal = D.gap), style = MaterialTheme.typography.labelLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Key("Skin Studio", Icons.Rounded.Palette) { open("Skins") }
                if (track != null) {
                    Key(if (favorite) "Remove from favourites" else "Add to favourites",
                        if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, favorite, toggleFavorite)
                    Key("Track options", Icons.Rounded.MoreHoriz, action = more)
                }
            }
            if (track == null) {
                Text("The queue is empty", Modifier.padding(D.margin))
                TextButton(onClick = { open("Queue") }) { Text("Open queue") }
                return@Column
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                val split = maxWidth > maxHeight * 1.28f && maxWidth >= D.readingWidth
                val gap = skin.spacingDp.dp
                val full = skin.layout == PlayerLayout.IMMERSIVE
                val edge = if (full) gap * 0 else gap
                val art: @Composable (Modifier) -> Unit = { artModifier ->
                    Artwork(track, artModifier.shadow(if (skin.shadow) D.gap else D.gap * 0, skin.artShape)
                        .then(modifier).clip(skin.artShape)) { artworkTint = it }
                }
                val controls: @Composable () -> Unit = {
                    Column(Modifier.fillMaxWidth().padding(horizontal = D.gap),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(D.gap)) {
                        if (skin.layout == PlayerLayout.HARDWARE || skin.layout == PlayerLayout.ASYMMETRIC) {
                            Transport(player, state)
                            Timeline(player, state)
                        } else {
                            Timeline(player, state)
                            Transport(player, state)
                        }
                        Tools(player, state, open)
                    }
                }
                if (split) {
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).padding(edge), contentAlignment = Alignment.Center) {
                            if (skin.layout == PlayerLayout.SPECTRUM && skin.visualizerStyle != VisualizerStyle.NONE)
                                Spectrum(player, Modifier.fillMaxSize(), skin.visualizerStyle)
                            else art(Modifier.aspectRatio(1f, matchHeightConstraintsFirst = true))
                        }
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(D.gap),
                            verticalArrangement = Arrangement.spacedBy(D.gap)) {
                            Title(track)
                            controls()
                        }
                    }
                } else {
                    val limit = (maxHeight * if (full) .65f else .48f).coerceAtLeast(D.target * 3)
                    Column(Modifier.widthIn(max = D.readingWidth).fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(bottom = gap), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(gap)) {
                        when (skin.layout) {
                            PlayerLayout.MINIMAL -> {
                                art(Modifier.padding(horizontal = gap).widthIn(max = limit).fillMaxWidth().aspectRatio(1f))
                                Box(Modifier.fillMaxWidth().padding(horizontal = gap)) { Title(track) }
                            }
                            PlayerLayout.IMMERSIVE -> {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
                                    art(Modifier.fillMaxWidth().height(minOf(this@BoxWithConstraints.maxWidth, limit)))
                                    Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(
                                        c.background.copy(alpha = .0f), c.background.copy(alpha = .94f), c.background
                                    ))).padding(start = gap, end = gap, top = D.target)) { Title(track) }
                                }
                            }
                            PlayerLayout.COMPACT -> {
                                Row(Modifier.padding(gap).fillMaxWidth().border(D.fine / 2, c.outline, skin.controlShape)
                                    .background(c.surface).padding(D.gap), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(D.gap)) {
                                    art(Modifier.fillMaxWidth(.28f).aspectRatio(1f))
                                    Column(Modifier.weight(1f)) {
                                        Text(clock(state.positionMs), style = MaterialTheme.typography.headlineLarge,
                                            color = c.tertiary, fontFamily = FontFamily.Monospace)
                                        Title(track, compact = true)
                                    }
                                }
                                Spectrum(player, Modifier.fillMaxWidth().height(D.target * 2).padding(horizontal = gap),
                                    skin.visualizerStyle)
                            }
                            PlayerLayout.SPECTRUM -> {
                                val enabled = skin.visualizerStyle != VisualizerStyle.NONE
                                if (enabled) Spectrum(player, Modifier.fillMaxWidth().height(limit), skin.visualizerStyle)
                                Row(Modifier.fillMaxWidth().padding(horizontal = gap), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(D.inset)) {
                                    art(Modifier.fillMaxWidth(if (enabled) .2f else .4f).aspectRatio(1f))
                                    Box(Modifier.weight(1f)) { Title(track) }
                                }
                            }
                            PlayerLayout.HARDWARE -> {
                                Row(Modifier.fillMaxWidth().padding(gap), horizontalArrangement = Arrangement.spacedBy(D.inset),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    art(Modifier.fillMaxWidth(.42f).aspectRatio(1f))
                                    Column(Modifier.weight(1f)) {
                                        Title(track, compact = true)
                                        SpeedDial(player, state.playbackSpeed)
                                    }
                                }
                                Meters(player)
                            }
                            PlayerLayout.ASYMMETRIC -> {
                                Box(Modifier.fillMaxWidth().padding(horizontal = gap)) { Title(track, bold = true) }
                                Row(Modifier.fillMaxWidth().padding(end = gap), verticalAlignment = Alignment.Bottom) {
                                    art(Modifier.fillMaxWidth(.7f).aspectRatio(1f))
                                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                        Text((state.currentQueueIndex + 1).toString().padStart(2, '0'),
                                            style = MaterialTheme.typography.displaySmall, color = c.tertiary)
                                        Text("of ${state.queue.size}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        controls()
                        if (skin.layout == PlayerLayout.COMPACT) {
                            state.queue.asSequence().drop((state.currentQueueIndex + 1).coerceAtLeast(0)).take(4).toList()
                                .forEachIndexed { index, item ->
                                    val i = state.currentQueueIndex + 1 + index
                                    Row(Modifier.fillMaxWidth().clickable { player.playIndex(i) }.heightIn(min = D.target)
                                        .padding(horizontal = D.inset), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${i + 1}  ", color = c.tertiary)
                                        Text(item.title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(clock(item.durationMs), color = c.onSurfaceVariant)
                                    }
                                }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Title(track: Track, compact: Boolean = false, bold: Boolean = false) {
    val t = MaterialTheme.typography
    Column {
        Text(track.title, style = when { bold -> t.displaySmall; compact -> t.titleMedium; else -> t.headlineSmall },
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(listOfNotNull(track.artist ?: "Unknown artist", track.album).joinToString("  /  "),
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = if (compact) t.bodySmall else t.bodyMedium)
    }
}

@Composable
private fun Tools(player: PlaybackRepository, state: PlaybackState, open: (String) -> Unit) {
    var speedMenu by remember { mutableStateOf(false) }
    Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        Key("Lyrics", Icons.Rounded.Lyrics) { open("Lyrics") }
        Key("Equalizer and timer", Icons.Rounded.Tune) { open("Audio") }
        Key("Visualizer", Icons.Rounded.GraphicEq) { open("Visualizer") }
        Key("Queue", Icons.AutoMirrored.Rounded.QueueMusic) { open("Queue") }
        Key(if (state.stopAfterCurrent) "Cancel stop after track" else "Stop after this track",
            Icons.Rounded.StopCircle, state.stopAfterCurrent) { player.setStopAfterCurrent(!state.stopAfterCurrent) }
        Box {
            TextButton(onClick = { speedMenu = true }) { Text("${state.playbackSpeed}×") }
            DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                for (quarter in 1..8) {
                    val speed = quarter * .25f
                    DropdownMenuItem(text = { Text("$speed×") }, onClick = {
                        player.setPlaybackSpeed(speed)
                        speedMenu = false
                    })
                }
            }
        }
    }
    if (state.stopAfterCurrent) Text("Stopping after this track", style = MaterialTheme.typography.labelMedium)
}
