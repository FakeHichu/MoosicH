package com.moosich.player.core.theme.material

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moosich.player.core.Dimensions
import com.moosich.player.core.theme.adjust
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.ink

// Browsing rows and tiles use a plain matte fallback until a caller supplies the backing.
private val PlainMusicCard = CardStyle(CardTreatment.UNCONTAINED, MaterialVariant.MATTE)

@Composable
internal fun ResonanceAlbumCard(
    title: String,
    artist: String?,
    modifier: Modifier = Modifier,
    style: CardStyle = PlainMusicCard,
    metadata: String? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    artwork: @Composable (() -> Unit)? = null,
    action: @Composable ((ResolvedFrost) -> Unit)? = null
) {
    ResonanceCard(modifier, style, CardGeometry.albumArt, onClick, enabled) { surface ->
        val inset = if (surface.fill.alpha == 0f) 0.dp else CardGeometry.compact
        Column(Modifier.fillMaxWidth().padding(inset)) {
            MusicCardArtwork(Modifier.fillMaxWidth().aspectRatio(1f), CardGeometry.albumArt, artwork)
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = Dimensions.gap, bottom = Dimensions.small)) {
                val stack = action != null && maxWidth < 150.dp * LocalDensity.current.fontScale
                val labels: @Composable (Modifier) -> Unit = {
                    Column(it, verticalArrangement = Arrangement.spacedBy(Dimensions.fine)) {
                        MusicCardMetadata(title, artist, surface)
                        if (!metadata.isNullOrBlank()) SupportingText(metadata, surface)
                    }
                }
                if (stack) {
                    Column {
                        labels(Modifier.fillMaxWidth())
                        Box(Modifier.align(Alignment.End)) { action?.invoke(surface) }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        labels(Modifier.weight(1f))
                        action?.invoke(surface)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ResonanceTrackRow(
    title: String,
    artist: String?,
    modifier: Modifier = Modifier,
    style: CardStyle = PlainMusicCard,
    duration: String? = null,
    playingLabel: String? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    artwork: @Composable (() -> Unit)? = null,
    action: @Composable ((ResolvedFrost) -> Unit)? = null
) {
    ResonanceCard(modifier, style, CardGeometry.trackArt, onClick, enabled) { surface ->
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Dimensions.fine, vertical = Dimensions.gap)) {
            val stack = action != null && maxWidth < 200.dp
            val inlineDuration = maxWidth >= 340.dp && LocalDensity.current.fontScale < 1.5f
            val details: @Composable (Modifier) -> Unit = {
                Row(it, verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CardGeometry.compact)) {
                    MusicCardArtwork(Modifier.size(Dimensions.thumb), CardGeometry.trackArt, artwork)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimensions.fine)) {
                        if (!playingLabel.isNullOrBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Dimensions.small)) {
                                Icon(Icons.Rounded.GraphicEq, null, Modifier.size(14.dp), tint = surface.primaryText)
                                Text(playingLabel, Modifier.weight(1f, fill = false),
                                    style = MaterialTheme.typography.labelMedium, color = surface.primaryText)
                            }
                        }
                        MusicCardMetadata(title, artist, surface)
                        if (!inlineDuration && !duration.isNullOrBlank()) SupportingText(duration, surface)
                    }
                    if (inlineDuration && !duration.isNullOrBlank()) SupportingText(duration, surface)
                }
            }
            if (stack) {
                Column {
                    details(Modifier.fillMaxWidth())
                    Box(Modifier.align(Alignment.End)) { action?.invoke(surface) }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    details(Modifier.weight(1f))
                    action?.invoke(surface)
                }
            }
        }
    }
}

@Composable
internal fun ResonanceHeroCard(
    title: String,
    artist: String?,
    modifier: Modifier = Modifier,
    style: CardStyle = CardStyle(),
    progress: Float? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    artwork: @Composable (() -> Unit)? = null,
    action: @Composable ((ResolvedFrost) -> Unit)? = null
) {
    ResonanceCard(modifier, style, CardGeometry.hero, onClick, enabled) { surface ->
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val details: @Composable (Modifier) -> Unit = {
                Column(it.padding(CardGeometry.standard), verticalArrangement = Arrangement.spacedBy(Dimensions.gap)) {
                    MusicCardMetadata(title, artist, surface, featured = true)
                    if (progress != null && progress.isFinite()) {
                        val ink = surface.predictedSurface.ink()
                        val rail = ink.copy(alpha = .16f).compositeOver(surface.predictedSurface)
                        val accent = adjust(MaterialTheme.colorScheme.tertiary, ink) {
                            contrast(it, rail) >= 3f && contrast(it, surface.predictedSurface) >= 3f
                        }
                        LinearProgressIndicator({ progress.coerceIn(0f, 1f) },
                            Modifier.fillMaxWidth().height(3.dp).clip(CardGeometry.trackArt),
                            color = accent, trackColor = rail)
                    }
                    action?.invoke(surface)
                }
            }
            if (maxWidth >= 500.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MusicCardArtwork(Modifier.weight(1f).aspectRatio(1f), CardGeometry.hero, artwork)
                    details(Modifier.weight(1.15f))
                }
            } else {
                Column {
                    MusicCardArtwork(Modifier.fillMaxWidth().aspectRatio(1.48f), CardGeometry.hero, artwork)
                    details(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun MusicCardMetadata(title: String, artist: String?, surface: ResolvedFrost, featured: Boolean = false) {
    val type = MaterialTheme.typography
    Text(title, style = if (featured) type.headlineSmall else type.titleMedium,
        fontWeight = FontWeight.SemiBold, color = surface.primaryText,
        maxLines = if (featured) 3 else 2, overflow = TextOverflow.Ellipsis)
    if (!artist.isNullOrBlank()) SupportingText(artist, surface)
}

@Composable
private fun SupportingText(text: String, surface: ResolvedFrost) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = surface.secondaryText,
        maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun MusicCardArtwork(modifier: Modifier, shape: Shape, content: @Composable (() -> Unit)?) {
    val theme = MaterialTheme.colorScheme
    Box(modifier.clip(shape).background(theme.surfaceVariant),
        contentAlignment = Alignment.Center, propagateMinConstraints = content != null) {
        if (content == null) {
            val tint = adjust(theme.onSurfaceVariant, theme.surfaceVariant.ink()) {
                contrast(it, theme.surfaceVariant) >= 3f
            }
            Icon(Icons.Rounded.Album, null, Modifier.fillMaxSize(.45f), tint = tint)
        } else content()
    }
}
