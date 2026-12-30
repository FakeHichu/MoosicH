package com.moosich.player.core.theme.material

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moosich.player.core.theme.*
import com.moosich.player.core.theme.material.IconEmphasis.*

// Fictional album only. No navigation, library updates or player.
@Composable
internal fun AlbumActions(scene: Scene) {
    val base = scene.field.base
    val ink = base.ink()
    val muted = adjust(scene.theme.onSurfaceVariant, ink) { contrast(it, base) >= 4.5f }
    val ghost = scene.control(GHOST)
    MaterialTheme(colorScheme = scene.theme) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            val type = MaterialTheme.typography
            Column(Modifier.fillMaxSize().resonanceBackground(scene.field.uniform).verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    ResonanceIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", {}, style = ghost)
                    Text("ALBUM", style = type.labelMedium, letterSpacing = 3.sp, color = muted)
                    ResonanceIconButton(Icons.Rounded.MoreHoriz, "More options", {}, style = ghost)
                }
                // A square field makes the atmosphere fade vertically into the title backing.
                Sleeve(scene, Modifier.fillMaxWidth().aspectRatio(1f))
                Column(Modifier.padding(horizontal = 24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Soft Meridian", style = type.headlineLarge, fontWeight = FontWeight.Bold,
                                letterSpacing = (-.8).sp)
                            Text("Mira Solen", style = type.titleLarge)
                        }
                        ResonanceIconToggleButton(Icons.Rounded.FavoriteBorder, Icons.Rounded.Favorite, "Favorite",
                            false, {}, style = scene.control(GLASS))
                    }
                    Text("2026    ·    4 tracks    ·    16 min", Modifier.padding(top = 8.dp),
                        style = type.bodyMedium, color = muted)
                    PlaybackActions(scene)
                    HorizontalDivider(color = muted.copy(alpha = .18f))
                    Spacer(Modifier.height(10.dp))
                    val tracks = listOf("First Light" to "3:42", "Soft Meridian" to "4:18",
                        "Quiet Satellites" to "3:56", "The Long Way Home" to "4:04")
                    tracks.forEachIndexed { index, (title, length) ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 54.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("0${index + 1}", Modifier.width(40.dp), style = type.labelMedium, color = muted)
                            Text(title, Modifier.weight(1f), style = type.titleMedium)
                            Text(length, style = type.bodyMedium, color = muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackActions(scene: Scene) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 24.dp)) {
        val play: @Composable (Modifier) -> Unit = {
            ResonanceButton("Play album", {}, it, scene.control(PRIMARY), ButtonSize.LARGE,
                leadingIcon = Icons.Rounded.PlayArrow)
        }
        val shuffle: @Composable (Modifier) -> Unit = {
            ResonanceButton("Shuffle", {}, it, scene.control(TONAL), ButtonSize.LARGE,
                leadingIcon = Icons.Rounded.Shuffle)
        }
        val gap = Arrangement.spacedBy(12.dp)
        if (maxWidth < 350.dp || LocalDensity.current.fontScale > 1.1f) {
            Column(verticalArrangement = gap) {
                play(Modifier.fillMaxWidth())
                shuffle(Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = gap) {
                play(Modifier.weight(1.14f))
                shuffle(Modifier.weight(1f))
            }
        }
    }
}
