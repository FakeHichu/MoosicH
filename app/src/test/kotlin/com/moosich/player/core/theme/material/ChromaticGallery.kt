package com.moosich.player.core.theme.material

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moosich.player.core.ArtworkCache
import com.moosich.player.core.ArtworkColorProfile
import com.moosich.player.core.ArtworkFixtures
import com.moosich.player.core.theme.ChromaticPalette
import com.moosich.player.core.theme.chromaticPalette
import com.moosich.player.core.theme.scheme
import com.moosich.player.model.ColorMode
import com.moosich.player.repository.SkinPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

internal data class PaletteSample(
    val name: String,
    val artwork: ImageBitmap,
    val profile: ArtworkColorProfile,
    val palette: ChromaticPalette,
    val frost: ResolvedFrost
)

// Test-only. Resolve the same bitmap we display, before entering composition.
internal fun paletteSamples() = runBlocking(Dispatchers.Default) {
    val skin = SkinPresets.all.first { it.id == "aurora" }.copy(colorMode = ColorMode.ARTWORK)
    val theme = scheme(skin)
    val decision = RenderEnvironment(34, false, background = BackgroundReliability.KNOWN_UNIFORM)
        .decide(RenderQuality.AUTO)
    ArtworkFixtures.gallery.map { source ->
        val bitmap = Bitmap.createBitmap(source.pixels(), source.size, source.size, Bitmap.Config.ARGB_8888)
        val profile = requireNotNull(ArtworkCache.Cover(bitmap, null).colorProfile())
        val palette = chromaticPalette(skin) { profile }
        val frost = MaterialVariant.FROST.resolve(theme, decision, palette.backgroundBase, palette.materialTint)
        PaletteSample(source.name, bitmap.asImageBitmap(), profile, palette, frost)
    }
}

private val swatch = Modifier.width(74.dp)
private val corner = RoundedCornerShape(12.dp)

@Composable
private fun Swatch(color: Color?) {
    Box(swatch, contentAlignment = Alignment.Center) {
        if (color == null) Text("—")
        else Spacer(Modifier.size(58.dp).background(color, corner))
    }
}

@Composable
internal fun ChromaticGallery(samples: List<PaletteSample>) {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.padding(24.dp)) {
                Text("Chromatic Resonance", style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.SemiBold)
                Text("Aurora   /   Artwork mode   /   Frost on a uniform environmental base",
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(24.dp))
                Row {
                    Text("SOURCE", Modifier.width(74.dp * 3), letterSpacing = 1.sp)
                    Spacer(Modifier.width(16.dp))
                    Text("ENVIRONMENT", Modifier.width(74.dp * 4), letterSpacing = 1.sp)
                    Spacer(Modifier.width(16.dp))
                    Text("MATERIAL", letterSpacing = 1.sp)
                }
                Row(Modifier.padding(vertical = 8.dp)) {
                    for (name in listOf("Artwork", "Dominant", "Second", "Base", "Primary", "Secondary", "Accent")) {
                        if (name == "Base") Spacer(Modifier.width(16.dp))
                        Box(swatch, contentAlignment = Alignment.Center) {
                            Text(name, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text("Resolved Frost", Modifier.padding(start = 16.dp), style = MaterialTheme.typography.labelMedium)
                }
                for (sample in samples) {
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Box(swatch, contentAlignment = Alignment.Center) {
                            Image(sample.artwork, sample.name, Modifier.size(58.dp).clip(corner))
                        }
                        Swatch(sample.profile.dominant)
                        Swatch(sample.profile.secondary)
                        Spacer(Modifier.width(16.dp))
                        val palette = sample.palette
                        Swatch(palette.backgroundBase)
                        Swatch(palette.ambientPrimary)
                        Swatch(palette.ambientSecondary)
                        Swatch(palette.accentCandidate)
                        Spacer(Modifier.width(16.dp))
                        Box(Modifier.weight(1f).background(palette.backgroundBase, corner).padding(8.dp)) {
                            ResonanceSurface(sample.frost, shape = corner) {
                                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(sample.name, style = MaterialTheme.typography.titleMedium)
                                        Text("84% fill", style = MaterialTheme.typography.bodySmall,
                                            color = sample.frost.secondaryText)
                                    }
                                    Icon(Icons.Rounded.GraphicEq, null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
