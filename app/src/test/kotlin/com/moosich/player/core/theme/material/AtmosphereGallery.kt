package com.moosich.player.core.theme.material

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moosich.player.core.ArtworkCache
import com.moosich.player.core.ArtworkFixtures
import com.moosich.player.core.theme.*
import com.moosich.player.model.ColorMode
import com.moosich.player.repository.SkinPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.math.roundToInt

// Inject the Balanced capability snapshot for static comparisons on the native raster host.
private val environment = RenderEnvironment(34, true)

internal data class Scene(
    val name: String,
    val art: ImageBitmap?,
    val theme: ColorScheme,
    val field: Atmosphere,
    val palette: ChromaticPalette
) {
    fun surface(variant: MaterialVariant, area: Atmosphere): ResolvedFrost {
        val decision = environment.copy(background = area.reliability).decide(RenderQuality.AUTO)
        return area.material(variant, theme, decision)
    }
}

internal fun scene(name: String, image: Bitmap?, preset: String = "aurora"): Scene {
    val skin = SkinPresets.all.first { it.id == preset }.copy(colorMode = ColorMode.ARTWORK)
    val palette = chromaticPalette(skin) { ArtworkCache.Cover(image, null).colorProfile() }
    val field = palette.atmosphere(environment.decide(RenderQuality.AUTO).tier)
    return Scene(name, image?.asImageBitmap(), scheme(skin), field, palette)
}

internal fun identityScenes() = runBlocking(Dispatchers.Default) {
    val art = ArtworkFixtures
    listOf(art.sunset, art.amber, art.ocean, art.botanical, art.pastel, art.mono, art.neon, art.missing)
        .map { source ->
            val bitmap = source?.let { Bitmap.createBitmap(it.pixels(), it.size, it.size, Bitmap.Config.ARGB_8888) }
            scene(source?.name ?: "Missing", bitmap)
        }
}

@Composable
private fun Heading(title: String) {
    Text("MOOSICH     /     CHROMATIC RESONANCE", letterSpacing = 2.sp,
        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun IdentityGallery(samples: List<Scene>) {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Heading("Atmospheric identities")
                for (row in samples.chunked(4)) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        for (sample in row) {
                            Column(Modifier.weight(1f)) {
                                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp))
                                    .resonanceBackground(sample.field), contentAlignment = Alignment.BottomCenter) {
                                    val cover = Modifier.padding(bottom = 24.dp).size(64.dp).clip(RoundedCornerShape(10.dp))
                                    if (sample.art != null) Image(sample.art, null, cover)
                                    else Icon(Icons.Rounded.Album, null, cover, tint = sample.field.base.ink())
                                }
                                Text(sample.name, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun InteractionGallery(sample: Scene) {
    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.padding(24.dp)) {
                Heading("Material response   /   ${sample.name}")
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    val plain = sample.field.uniform.copy(materialTint = null)
                    for ((label, area) in listOf("Uniform · no tint" to plain,
                        "Uniform · ambient tint" to sample.field.uniform, "Gradient · opaque" to sample.field)) {
                        Column(Modifier.weight(1f)) {
                            Text(label, Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.titleMedium)
                            Column(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp))
                                .resonanceBackground(area).padding(16.dp),
                                verticalArrangement = Arrangement.SpaceEvenly) {
                                for (variant in MaterialVariant.entries) {
                                    val surface = sample.surface(variant, area)
                                    ResonanceSurface(surface, Modifier.fillMaxWidth(), RoundedCornerShape(20.dp)) {
                                        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(variant.name.lowercase().replaceFirstChar { it.uppercaseChar() },
                                                    style = MaterialTheme.typography.titleMedium)
                                                Text("${(surface.fill.alpha * 100).roundToInt()}% fill",
                                                    style = MaterialTheme.typography.bodySmall, color = surface.secondaryText)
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
    }
}
