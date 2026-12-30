package com.moosich.player.core.theme.material

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.theme.MoosicHTheme
import com.moosich.player.core.theme.ink
import com.moosich.player.repository.SkinPresets

private val lavender = Color(0xFFBEADE8)
private val amber = Color(0xFFFFB951)
private val teal = Color(0xFF73D7C8)
private val dusk = Color(0xFF443857)
private val frost = Frost()

/** Controlled backgrounds only. Rendered by ResonanceSurfaceTest.renderFrostGallery. */
@Composable
internal fun FrostGallery() {
    MoosicHTheme(SkinPresets.obsidian) {
        val dark = MaterialTheme.colorScheme
        val type = MaterialTheme.typography
        Column(Modifier.fillMaxSize().background(dark.surface)) {
            Row(
                Modifier.fillMaxWidth().padding(D.inset),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Frost", Modifier.weight(1f), color = dark.onSurface, style = type.headlineLarge)
                Text("MOOSICH   /   01B", color = lavender, style = type.labelMedium, letterSpacing = 2.sp)
            }
            val band = Modifier.fillMaxWidth().weight(1f)
            TrackSample(band, "DARK   /   LAVENDER", "Slow Orbit", "Vela Lane", dusk, lavender, dark)
            TrackSample(band, "LIGHT   /   AMBER", "Daybreak", "Sol March", Color(0xFFEBD7B5),
                amber, lightColorScheme(surface = Color(0xFFFFFCF5)))
            TrackSample(band, "OLED   /   TEAL", "Night Current", "Mira Bay", Color.Black, teal, dark)
            TrackSample(band, "OPAQUE   /   UNKNOWN BACKING", "Clear Signal", "North Parade",
                Color(0xFF414958), lavender, dark.copy(background = dusk), opaque = true)
            TrackSample(Modifier.fillMaxWidth().weight(1.25f), "LARGE TYPE   /   160%", "In Bloom",
                "Low Tide", Color(0xFF173D40), teal, dark, fontScale = 1.6f)
            val backing = Color(0xFF8673A9)
            Column(Modifier.fillMaxWidth().background(backing).padding(D.inset)) {
                Label("OPACITY   /   SAME BACKING", backing)
                Row(horizontalArrangement = Arrangement.spacedBy(D.gap)) {
                    for (sample in listOf(frost, Frost(opacity = .72f), Frost(opacity = .60f))) {
                        val material = sample.resolve(dark, backing, lavender)
                        ResonanceSurface(material, Modifier.weight(1f), CircleShape) {
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = D.gap),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("${(sample.opacity * 100).toInt()}%", style = type.titleMedium)
                                Text(if (sample == frost) "Default" else "Trial",
                                    color = material.secondaryText, style = type.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Label(label: String, backing: Color) {
    Text(label, Modifier.padding(bottom = D.gap), color = backing.ink(),
        style = MaterialTheme.typography.labelMedium, letterSpacing = 1.5.sp)
}

@Composable
private fun TrackSample(
    modifier: Modifier,
    label: String,
    title: String,
    artist: String,
    backing: Color,
    ambient: Color,
    scheme: ColorScheme,
    opaque: Boolean = false,
    fontScale: Float = 1f
) {
    val material = frost.resolve(scheme, if (opaque) Color.Unspecified else backing, ambient)
    Column(modifier.background(backing).padding(horizontal = D.inset), verticalArrangement = Arrangement.Center) {
        Label(label, backing)
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            ResonanceSurface(material, shape = RoundedCornerShape(22.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(D.inset),
                    horizontalArrangement = Arrangement.spacedBy(D.inset),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(D.target).background(ambient, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MusicNote, null, tint = ambient.ink())
                    }
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(artist, color = material.secondaryText, style = MaterialTheme.typography.bodyMedium)
                    }
                    Icon(Icons.Rounded.GraphicEq, null)
                }
            }
        }
    }
}
