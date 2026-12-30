package com.moosich.player.app

import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.core.Dimensions
import com.moosich.player.core.theme.LocalSkin
import com.moosich.player.core.theme.material.*
import com.moosich.player.model.MiniStyle
import com.moosich.player.model.PlaybackState
import com.moosich.player.model.Track
import com.moosich.player.repository.PlaybackRepository
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged

private val destinations = AppDestination.entries.mapNotNull { page ->
    page.icon?.let { DockDestination(page.name, page.name, it) }
}
private val playbackLabels = DockPlaybackLabels("Open player", "Play", "Pause", "Next", "Buffering")

private data class DockSession(val track: Track, val playing: Boolean, val hasNext: Boolean, val buffering: Boolean)

private fun PlaybackState.dockSession() =
    currentTrack?.let { DockSession(it, isPlaying, hasNext, buffering) }

@Composable
internal fun ProductionDock(
    selected: AppDestination, onSelect: (AppDestination) -> Unit, player: PlaybackRepository,
    style: DockStyle, onExpand: (Track) -> Unit, artwork: @Composable (Track) -> Unit
) {
    val skin = LocalSkin.current
    val session by remember(player) { player.state.mapDockSession() }
        .collectAsStateWithLifecycle(player.state.value.dockSession())
    Box(Modifier.fillMaxWidth().padding(start = DockGeometry.margin, end = DockGeometry.margin, bottom = Dimensions.gap),
        contentAlignment = androidx.compose.ui.Alignment.Center) {
        ResonanceDock(Modifier.widthIn(max = if (skin.miniStyle == MiniStyle.FLOATING) 500.dp else 592.dp)
            .fillMaxWidth(), style) { appearance ->
            Column(Modifier.padding(vertical = Dimensions.small)) {
                // Keep each progress tick inside the existing rail's composition.
                val summary = session
                val snapshot = player.state.collectAsStateWithLifecycle()
                val mini: @Composable (DockSession) -> Unit = { current ->
                    val playing = current.playing || current.buffering
                    ResonanceMiniPlayer(
                        DockTrack(current.track.title, current.track.artist ?: "Unknown artist", playing,
                            statusDescription = if (current.buffering) "Buffering" else null),
                        playbackLabels, appearance, onExpand = { onExpand(current.track) },
                        onTogglePlayback = {
                            val state = player.state.value
                            if (state.isPlaying || state.buffering) player.pause() else player.resume()
                        },
                        onNext = if (current.hasNext) player::skipToNext else null,
                        compact = skin.miniStyle == MiniStyle.COMPACT,
                        expandedArtwork = skin.miniStyle == MiniStyle.EXPANDED,
                        progress = {
                            val state = snapshot.value
                            state.takeIf { it.currentTrack?.mediaUri == current.track.mediaUri }
                                ?.let { DockProgress(it.positionMs, it.durationMs) }
                        },
                        artwork = { artwork(current.track) }
                    )
                    HorizontalDivider(Modifier.padding(horizontal = Dimensions.inset),
                        color = appearance.surface.primaryText.copy(alpha = .12f))
                }
                if (skin.motion) {
                    AnimatedVisibility(summary != null, enter = fadeIn() + expandVertically(),
                        exit = ExitTransition.None) {
                        if (summary != null) Column { mini(summary) }
                    }
                } else if (summary != null) mini(summary)
                ResonanceNavigationDock(destinations, selected.name, { onSelect(AppDestination.valueOf(it)) }, appearance)
            }
        }
    }
}

private fun kotlinx.coroutines.flow.StateFlow<PlaybackState>.mapDockSession() =
    this.map { it.dockSession() }.distinctUntilChanged()
