package com.moosich.player.feature.player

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.core.Artwork
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.Spectrum
import com.moosich.player.core.theme.*
import com.moosich.player.core.theme.material.*
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.moosich.player.model.*
import com.moosich.player.repository.LyricsRepository
import com.moosich.player.repository.PlaybackRepository

@Composable
fun PlayerScreen(
    player: PlaybackRepository,
    favorite: Boolean,
    toggleFavorite: () -> Unit,
    open: (String) -> Unit,
    more: () -> Unit,
    modifier: Modifier = Modifier,
    lyrics: LyricsRepository? = null
) {
    val state by player.state.collectAsStateWithLifecycle()
    val track = state.currentTrack
    val skin = LocalSkin.current
    var artworkTint by remember(track?.mediaUri, track?.artworkUri) { mutableStateOf<Color?>(null) }
    PlayerPalette(skin, artworkTint) {
        val c = MaterialTheme.colorScheme
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = D.gap), verticalAlignment = Alignment.CenterVertically) {
                Key("Close player", Icons.Rounded.KeyboardArrowDown) { open("Back") }
                Text(skin.name, Modifier.weight(1f).padding(horizontal = D.gap), style = MaterialTheme.typography.labelLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Key("Skin Studio", Icons.Rounded.Palette) { open("Skins") }
                if (track != null) {
                    Key(if (favorite) "Remove from favourites" else "Add to favourites",
                        if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, favorite, action = toggleFavorite)
                    Key("Track options", Icons.Rounded.MoreHoriz, action = more)
                }
            }
            if (track == null) {
                Text("The queue is empty", Modifier.padding(D.margin))
                ResonanceButton("Open queue", { open("Queue") }, leadingIcon = Icons.AutoMirrored.Rounded.QueueMusic)
                return@Column
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                val split = maxWidth > maxHeight * 1.28f && maxWidth >= D.readingWidth
                val gap = skin.spacingDp.dp
                val full = skin.layout == PlayerLayout.IMMERSIVE
                val scale = skin.artScale.coerceIn(65, 100) / 100f
                val low = skin.arrangement == ArrangementStyle.LOW_CONTROLS
                val controlsFirst = skin.arrangement == ArrangementStyle.CONTROLS_FIRST
                val titleFirst = skin.arrangement == ArrangementStyle.TITLE_FIRST
                val listLayout = skin.layout == PlayerLayout.SETLIST || skin.layout == PlayerLayout.VERSE
                val record = skin.layout == PlayerLayout.SPINDLE
                val edge = if (full) gap * 0 else gap
                val art: @Composable (Modifier) -> Unit = { artModifier ->
                    val shape = if (record) androidx.compose.foundation.shape.CircleShape else skin.artShape
                    Artwork(track, artModifier.shadow(if (skin.shadow) D.gap else D.gap * 0, shape)
                        .then(modifier).clip(shape)) { artworkTint = it }
                }
                val controls: @Composable () -> Unit = {
                    Column(Modifier.fillMaxWidth().padding(horizontal = D.gap),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(D.gap)) {
                        if (low) Tools(player, state, open)
                        if (!low && (skin.layout == PlayerLayout.HARDWARE || skin.layout == PlayerLayout.ASYMMETRIC)) {
                            Transport(player, state)
                            Timeline(player, state)
                        } else {
                            Timeline(player, state)
                            Transport(player, state)
                        }
                        if (!low) Tools(player, state, open)
                    }
                }
                val panel: @Composable (Modifier) -> Unit = { bounds ->
                    Box(bounds.padding(horizontal = D.inset), contentAlignment = Alignment.Center) {
                        if (skin.layout == PlayerLayout.SETLIST) Setlist(player, state)
                        else Verse(player, state, lyrics, open)
                    }
                }
                val strip: @Composable () -> Unit = {
                    Row(Modifier.fillMaxWidth().padding(horizontal = D.inset),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(D.inset)) {
                        art(Modifier.size((D.target + D.margin) * scale))
                        Box(Modifier.weight(1f)) { Title(track, compact = true) }
                    }
                }
                if (split) {
                    val withStrip = listLayout || (skin.layout == PlayerLayout.SPECTRUM &&
                        skin.visualizerStyle != VisualizerStyle.NONE)
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        BoxWithConstraints(Modifier.weight(1f).padding(edge), contentAlignment = Alignment.Center) {
                            val square = Modifier.size(minOf(maxWidth, maxHeight) * scale)
                            when {
                                listLayout -> panel(Modifier.fillMaxSize())
                                record -> Spindle(player, state, square, art)
                                withStrip -> Spectrum(player, Modifier.fillMaxSize(), skin.visualizerStyle)
                                else -> art(square)
                            }
                        }
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(D.gap),
                            verticalArrangement = Arrangement.spacedBy(D.gap)) {
                            if (controlsFirst) controls()
                            if (withStrip) strip() else Title(track)
                            if (!controlsFirst) controls()
                        }
                    }
                } else if (listLayout) {
                    // Keep the live list bounded even if the player itself must scroll in a short window.
                    val short = maxHeight < D.target * 11 || LocalDensity.current.fontScale > 1.35f
                    val bounds = if (short) Modifier.verticalScroll(rememberScrollState()) else Modifier.fillMaxHeight()
                    Column(Modifier.widthIn(max = D.readingWidth).fillMaxWidth().then(bounds).padding(vertical = D.gap),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(D.gap)) {
                        if (controlsFirst) controls()
                        strip()
                        panel(if (short) Modifier.fillMaxWidth().height(D.target * 5) else Modifier.fillMaxWidth().weight(1f))
                        if (!controlsFirst) controls()
                    }
                } else {
                    val limit = (maxHeight * if (full) .65f else .48f).coerceAtLeast(D.target * 3)
                    val title: @Composable () -> Unit = {
                        Box(Modifier.fillMaxWidth().padding(horizontal = gap)) { Title(track) }
                    }
                    val separateTitle = titleFirst && (record || full || skin.layout == PlayerLayout.MINIMAL)
                    val content: @Composable () -> Unit = {
                        if (separateTitle) title()
                        when (skin.layout) {
                            PlayerLayout.MINIMAL, PlayerLayout.SPINDLE -> {
                                val side = minOf(limit, minOf(maxWidth, D.readingWidth) - gap * 2) * scale
                                if (record) Spindle(player, state, Modifier.size(side.coerceAtLeast(D.target)), art)
                                else art(Modifier.size(side.coerceAtLeast(D.target)))
                                if (!separateTitle) title()
                            }
                            PlayerLayout.IMMERSIVE -> {
                                Box(Modifier.fillMaxWidth(scale), contentAlignment = Alignment.BottomStart) {
                                    art(Modifier.fillMaxWidth().height(minOf(this@BoxWithConstraints.maxWidth, limit) * scale))
                                    if (!separateTitle) Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(
                                        c.background.copy(alpha = .0f), c.background, c.background
                                    ))).padding(start = gap, end = gap, top = D.target)) { Title(track) }
                                }
                            }
                            PlayerLayout.SETLIST, PlayerLayout.VERSE -> Unit // Bounded lists above.
                            PlayerLayout.COMPACT -> {
                                Row(Modifier.padding(gap).fillMaxWidth().border(D.fine / 2, c.outline, skin.controlShape)
                                    .background(c.surface).padding(D.gap), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(D.gap)) {
                                    art(Modifier.fillMaxWidth(.28f * scale).aspectRatio(1f))
                                    Column(Modifier.weight(1f)) {
                                        Text(clock(state.positionMs), style = MaterialTheme.typography.headlineLarge,
                                            color = c.tertiary, fontFamily = skinFont(skin.timeType))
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
                                    art(Modifier.fillMaxWidth((if (enabled) .2f else .4f) * scale).aspectRatio(1f))
                                    Box(Modifier.weight(1f)) { Title(track) }
                                }
                            }
                            PlayerLayout.HARDWARE -> {
                                Row(Modifier.fillMaxWidth().padding(gap), horizontalArrangement = Arrangement.spacedBy(D.inset),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    art(Modifier.fillMaxWidth(.42f * scale).aspectRatio(1f))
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
                                    art(Modifier.fillMaxWidth(.7f * scale).aspectRatio(1f))
                                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                        Text((state.currentQueueIndex + 1).toString().padStart(2, '0'),
                                            style = MaterialTheme.typography.displaySmall, color = c.tertiary)
                                        Text("of ${state.queue.size}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                        if (skin.layout == PlayerLayout.COMPACT) {
                            state.queue.asSequence().drop((state.currentQueueIndex + 1).coerceAtLeast(0)).take(4).toList()
                                .forEachIndexed { index, item ->
                                    val i = state.currentQueueIndex + 1 + index
                                    Row(Modifier.fillMaxWidth().clickable { player.playIndex(i) }.heightIn(min = D.target)
                                        .padding(horizontal = D.inset), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${i + 1}  ", color = c.tertiary)
                                        Text(item.title, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(clock(item.durationMs), fontFamily = skinFont(skin.timeType), color = c.onSurfaceVariant)
                                    }
                                }
                        }
                    }
                    val dock = low && maxHeight >= D.target * 9 && LocalDensity.current.fontScale <= 1.35f
                    val bounds = if (dock) Modifier.fillMaxHeight() else Modifier.verticalScroll(rememberScrollState())
                    Column(Modifier.widthIn(max = D.readingWidth).fillMaxWidth().then(bounds)
                        .padding(bottom = gap), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(gap)) {
                        if (controlsFirst) controls()
                        if (dock) {
                            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(gap)) { content() }
                        } else content()
                        if (!controlsFirst) controls()
                    }
                }
            }
        }
    }
}

@Composable
private fun Title(track: Track, compact: Boolean = false, bold: Boolean = false) {
    val t = MaterialTheme.typography
    val skin = LocalSkin.current
    Column {
        Text(track.title, fontFamily = skinFont(skin.titleType), style = when { bold -> t.displaySmall; compact -> t.titleMedium; else -> t.headlineSmall },
            maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(listOfNotNull(track.artist ?: "Unknown artist", track.album).joinToString("  /  "),
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
            fontFamily = skinFont(skin.artistType), style = if (compact) t.bodySmall else t.bodyMedium)
    }
}

@Composable
private fun Tools(player: PlaybackRepository, state: PlaybackState, open: (String) -> Unit) {
    val selection = LocalSkin.current.shortcuts
    val pins = remember(selection) { pinnedTools(selection) }
    var speedMenu by remember { mutableStateOf(false) }
    var overflow by remember { mutableStateOf(false) }
    val stopLabel = if (state.stopAfterCurrent) "Cancel stop after track" else "Stop after this track"
    fun use(tool: Shortcut) {
        overflow = false
        when (tool) {
            Shortcut.LYRICS -> open("Lyrics")
            Shortcut.AUDIO -> open("Audio")
            Shortcut.VISUALIZER -> open("Visualizer")
            Shortcut.QUEUE -> open("Queue")
            Shortcut.STOP_AFTER -> player.setStopAfterCurrent(!state.stopAfterCurrent)
            Shortcut.SPEED -> speedMenu = true
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        for (tool in pins) {
            when (tool) {
                Shortcut.LYRICS -> Key("Lyrics", Icons.Rounded.Lyrics) { use(tool) }
                Shortcut.AUDIO -> Key("Equalizer and timer", Icons.Rounded.Tune) { use(tool) }
                Shortcut.VISUALIZER -> Key("Visualizer", Icons.Rounded.GraphicEq) { use(tool) }
                Shortcut.QUEUE -> ResonanceIconButton(
                    Icons.AutoMirrored.Rounded.QueueMusic, "Queue", { use(tool) },
                    modifier = Modifier.semantics {
                        if (state.currentQueueIndex in state.queue.indices) {
                            stateDescription = "Track ${state.currentQueueIndex + 1} of ${state.queue.size}"
                        }
                    },
                    style = ControlStyle(IconEmphasis.TONAL)
                )
                Shortcut.STOP_AFTER -> Key(stopLabel, Icons.Rounded.StopCircle, state.stopAfterCurrent) { use(tool) }
                Shortcut.SPEED -> TextButton(onClick = { use(tool) }) { Text("${state.playbackSpeed}×") }
            }
        }
        Box {
            if (selection.isNotEmpty()) {
                Key("More player tools", Icons.Rounded.MoreVert) { overflow = true }
                DropdownMenu(expanded = overflow, onDismissRequest = { overflow = false }) {
                    for (item in defaultTools - pins.toSet()) {
                        val label = when (item) {
                            Shortcut.LYRICS -> "Lyrics"
                            Shortcut.AUDIO -> "Equalizer and timer"
                            Shortcut.VISUALIZER -> "Visualizer"
                            Shortcut.QUEUE -> "Queue"
                            Shortcut.STOP_AFTER -> stopLabel
                            Shortcut.SPEED -> "Speed · ${state.playbackSpeed}×"
                        }
                        DropdownMenuItem(text = { Text(label) }, onClick = { use(item) })
                    }
                }
            }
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
