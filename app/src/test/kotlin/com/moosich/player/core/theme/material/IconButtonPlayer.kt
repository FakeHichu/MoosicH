package com.moosich.player.core.theme.material

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moosich.player.core.theme.*
import com.moosich.player.core.theme.material.IconButtonSize.*
import com.moosich.player.core.theme.material.IconEmphasis.*

private enum class StudyLayout { BALANCED, FLOATING, MINIMAL, PLAYER }

// Static comparison only. No callbacks are connected to a session or library.
@Composable
private fun TransportStudy(scene: Scene, layout: StudyLayout) {
    val floating = layout == StudyLayout.FLOATING
    val player = layout == StudyLayout.PLAYER
    val field = if (floating) scene.field else scene.field.uniform
    val side = scene.control(if (floating) GLASS else GHOST, area = field)
    val utility = if (layout == StudyLayout.BALANCED) scene.control(TONAL) else side
    val skip = if (player || floating) LARGE else REGULAR
    val center = if (player || floating) HERO else LARGE
    val minimal = layout == StudyLayout.MINIMAL
    Row(Modifier.fillMaxWidth().height(if (player) 88.dp else 128.dp)
        .clip(RoundedCornerShape(28.dp)).resonanceBackground(field),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
        if (!minimal) ResonanceIconToggleButton(Icons.Rounded.Shuffle, Icons.Rounded.ShuffleOn,
            "Shuffle", false, {}, style = utility, size = COMPACT)
        ResonanceIconButton(Icons.Rounded.SkipPrevious, "Previous", {}, style = side, size = skip)
        ResonanceIconButton(Icons.Rounded.PlayArrow, "Play", {}, style = scene.control(PRIMARY, area = field), size = center)
        ResonanceIconButton(Icons.Rounded.SkipNext, "Next", {}, style = side, size = skip)
        if (!minimal) ResonanceIconButton(Icons.Rounded.Repeat, "Change repeat mode", {}, style = utility, size = COMPACT)
    }
}

@Composable
internal fun TransportGallery(scene: Scene) = Study(scene, "Transport studies") {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(requireNotNull(scene.art), null, Modifier.size(68.dp).clip(RoundedCornerShape(14.dp)))
        Column(Modifier.padding(start = 16.dp)) {
            Text("Soft Meridian", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("Mira Solen", color = scene.theme.onSurfaceVariant)
        }
    }
    Spacer(Modifier.height(18.dp))
    for ((label, layout) in listOf("A     Balanced" to StudyLayout.BALANCED,
        "B     Floating" to StudyLayout.FLOATING, "C     Minimal" to StudyLayout.MINIMAL)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.SpaceEvenly) {
            HorizontalDivider()
            Text(label, style = MaterialTheme.typography.titleMedium)
            TransportStudy(scene, layout)
        }
    }
}

@Composable
internal fun ControlsPlayer(
    scene: Scene,
    artwork: @Composable (Scene, Modifier) -> Unit = { item, modifier -> Sleeve(item, modifier) },
    timeline: @Composable (accent: Color, muted: Color) -> Unit = { accent, muted ->
        Timeline(accent, muted)
    }
) {
    val base = scene.field.base
    val ink = base.ink()
    val muted = adjust(scene.theme.onSurfaceVariant, ink) { contrast(it, base) >= 4.5f }
    val accent = adjust(scene.palette.accentCandidate, ink) { contrast(it, base) >= 4.5f }
    val ghost = scene.control(GHOST)
    val tonal = scene.control(TONAL)
    MaterialTheme(colorScheme = scene.theme) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            Column(Modifier.fillMaxSize().resonanceBackground(scene.field.uniform)) {
                Row(Modifier.fillMaxWidth().height(76.dp).padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    ResonanceIconButton(Icons.Rounded.KeyboardArrowDown, "Collapse", {}, style = ghost)
                    Text("NOW PLAYING", color = muted, fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.6.sp, fontSize = 11.sp)
                    ResonanceIconButton(Icons.Rounded.MoreHoriz, "More options", {}, style = ghost)
                }
                artwork(scene, Modifier.fillMaxWidth().weight(1.28f))
                Column(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 24.dp).padding(bottom = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween) {
                    Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Soft Meridian", fontSize = 30.sp, lineHeight = 35.sp,
                                letterSpacing = (-.8).sp, fontWeight = FontWeight.Bold)
                            Text("Mira Solen", Modifier.padding(top = 3.dp), color = muted, fontSize = 18.sp)
                        }
                        ResonanceIconToggleButton(Icons.Rounded.FavoriteBorder, Icons.Rounded.Favorite,
                            "Favorite", false, {}, style = tonal)
                    }
                    Box(Modifier.padding(horizontal = 4.dp)) { timeline(accent, muted) }
                    TransportStudy(scene, StudyLayout.PLAYER)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        ResonanceIconButton(Icons.AutoMirrored.Rounded.Notes, "Lyrics", {}, style = ghost)
                        ResonanceIconButton(Icons.Rounded.Tune, "Audio settings", {}, style = ghost)
                        ResonanceIconButton(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", {}, style = ghost)
                    }
                }
            }
        }
    }
}
