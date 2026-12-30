package com.moosich.player.core.theme.material

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moosich.player.core.Dimensions
import com.moosich.player.core.theme.adjust
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.ink

@Immutable
internal data class DockTrack(val title: String, val artist: String?, val playing: Boolean, val loading: Boolean = false,
    val statusDescription: String? = null)

@Immutable
internal data class DockPlaybackLabels(
    val expand: String, val play: String, val pause: String, val next: String, val loading: String
)

@Immutable
internal data class DockProgress(val positionMs: Long?, val durationMs: Long?) {
    fun fraction(): Float? {
        val duration = durationMs?.takeIf { it > 0 } ?: return null
        val position = positionMs?.takeIf { it >= 0 } ?: return null
        return (position.coerceAtMost(duration).toDouble() / duration).toFloat()
    }
}

@Composable
internal fun ResonanceMiniPlayer(
    track: DockTrack,
    labels: DockPlaybackLabels,
    appearance: DockAppearance,
    onExpand: () -> Unit,
    onTogglePlayback: () -> Unit,
    modifier: Modifier = Modifier,
    onNext: (() -> Unit)? = null,
    playbackEnabled: Boolean = true,
    nextEnabled: Boolean = true,
    compact: Boolean = false,
    progress: (() -> DockProgress?)? = null,
    artwork: @Composable (() -> Unit)? = null,
    expandedArtwork: Boolean = false
) {
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = Dimensions.gap, vertical = Dimensions.small)) {
        val hasNext = onNext != null
        val stack = maxWidth < if (hasNext) 230.dp else 168.dp
        val summary: @Composable (Modifier) -> Unit = {
            TrackSummary(track, labels.expand, appearance, onExpand, it, compact, artwork, expandedArtwork)
        }
        val actions: @Composable () -> Unit = {
            val icon = when {
                track.loading -> Icons.Rounded.HourglassEmpty
                track.playing -> Icons.Rounded.Pause
                else -> Icons.Rounded.PlayArrow
            }
            val label = when {
                track.loading -> labels.loading
                track.playing -> labels.pause
                else -> labels.play
            }
            ResonanceIconButton(icon, label, onTogglePlayback,
                style = appearance.control(IconEmphasis.PRIMARY), enabled = playbackEnabled && !track.loading,
                size = if (compact) IconButtonSize.COMPACT else IconButtonSize.REGULAR)
            if (onNext != null) {
                ResonanceIconButton(Icons.Rounded.SkipNext, labels.next, onNext,
                    style = appearance.control(IconEmphasis.GHOST), enabled = nextEnabled, size = IconButtonSize.COMPACT)
            }
        }
        Column {
            if (stack) {
                summary(Modifier.fillMaxWidth())
                Row(Modifier.align(Alignment.End)) { actions() }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    summary(Modifier.weight(1f))
                    actions()
                }
            }
            if (progress != null) DockProgressRail(progress, appearance)
        }
    }
}

@Composable
private fun TrackSummary(
    track: DockTrack, label: String, appearance: DockAppearance, onExpand: () -> Unit, modifier: Modifier,
    compact: Boolean, artwork: @Composable (() -> Unit)?, expandedArtwork: Boolean
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val ink = appearance.surface.primaryText
    val feedback = if (focused || pressed) {
        Modifier.border(Dimensions.fine, ink.copy(alpha = if (focused) 1f else .55f), DockGeometry.section)
    } else Modifier
    Row(modifier.sizeIn(minWidth = Dimensions.target, minHeight = Dimensions.target)
        .clickable(source, indication = null, onClickLabel = label, role = Role.Button, onClick = onExpand)
        .semantics { track.statusDescription?.let { stateDescription = it } }
        .then(feedback).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        MusicCardArtwork(Modifier.size(if (compact) 36.dp else if (expandedArtwork) 54.dp else 42.dp), CardGeometry.trackArt, artwork)
        Column(Modifier.weight(1f).padding(start = Dimensions.gap, end = Dimensions.small)) {
            Text(track.title, style = MaterialTheme.typography.titleSmall, color = ink,
                fontWeight = FontWeight.SemiBold, maxLines = if (compact) 1 else 2, overflow = TextOverflow.Ellipsis)
            if (!track.artist.isNullOrBlank()) {
                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = appearance.surface.secondaryText,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (!compact) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(16.dp),
            tint = appearance.surface.secondaryText)
    }
}

@Composable
private fun DockProgressRail(progress: () -> DockProgress?, appearance: DockAppearance) {
    val fraction = progress()?.fraction() ?: return
    val interior = appearance.surface.predictedSurface
    val ink = interior.ink()
    val rail = ink.copy(alpha = .15f).compositeOver(interior)
    val pigment = if (appearance.accent.isSpecified) appearance.accent.compositeOver(interior)
        else MaterialTheme.colorScheme.tertiary
    val active = remember(pigment, interior, rail) {
        adjust(pigment, ink) { contrast(it, interior) >= 3f && contrast(it, rail) >= 3f }
    }
    LinearProgressIndicator({ fraction }, Modifier.fillMaxWidth().padding(horizontal = Dimensions.gap)
        .padding(top = Dimensions.small, bottom = Dimensions.fine).height(2.dp).clip(DockGeometry.section),
        color = active, trackColor = rail)
}
