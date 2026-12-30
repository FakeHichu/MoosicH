package com.moosich.player.core.theme.material

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moosich.player.core.theme.ink
import com.moosich.player.core.theme.material.MaterialVariant.*
import kotlin.math.roundToInt

internal enum class MaterialGallery(val file: String, val title: String) {
    MATERIALS("materials", "Six materials"),
    DARK("materials-dark", "Dark"),
    LIGHT("materials-light", "Light"),
    OLED("materials-oled", "OLED black"),
    RELIABILITY("materials-reliability", "Backing safety"),
    COMPONENTS("materials-components", "Surface shapes"),
    OPACITY("frost-opacity", "Frost opacity")
}

private val ambient = Color(0xFFAA9DFA)
private val dusk = Color(0xFF574A77)
private val dark = darkColorScheme()
private val uniform = RenderEnvironment(34, false, background = BackgroundReliability.KNOWN_UNIFORM)
private val normal = uniform.decide(RenderQuality.AUTO)
private val solid = uniform.copy(requireOpaque = true).decide(RenderQuality.AUTO)
private val card = RoundedCornerShape(22.dp)
private val MaterialVariant.label get() = name.lowercase().replaceFirstChar { it.uppercaseChar() }

@Composable
internal fun MaterialGallery(page: MaterialGallery) {
    val scheme = when (page) {
        MaterialGallery.LIGHT -> lightColorScheme()
        MaterialGallery.OLED -> dark.copy(background = Color.Black)
        MaterialGallery.MATERIALS, MaterialGallery.COMPONENTS -> dark.copy(background = dusk)
        else -> dark
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalContentColor provides scheme.background.ink()) {
            Column(Modifier.fillMaxSize().background(scheme.background).padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(page.title, Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold)
                    Caption("MOOSICH   /   01D")
                }
                Spacer(Modifier.height(12.dp))
                when (page) {
                    MaterialGallery.MATERIALS -> Comparison(scheme, paired = false)
                    MaterialGallery.DARK, MaterialGallery.LIGHT, MaterialGallery.OLED ->
                        Comparison(scheme, paired = true)
                    MaterialGallery.RELIABILITY -> Reliability()
                    MaterialGallery.COMPONENTS -> ShapeSamples(scheme)
                    MaterialGallery.OPACITY -> Opacity()
                }
            }
        }
    }
}

@Composable
private fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, letterSpacing = 1.sp)
}

@Composable
private fun Comparison(scheme: ColorScheme, paired: Boolean) {
    val bg = scheme.background
    if (paired) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Uniform backing", Modifier.weight(1f))
            Text("Opaque fallback", Modifier.weight(1f))
        }
    } else Text("Uniform backing   /   Lavender ambient tint")
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
        for (variant in MaterialVariant.entries) {
            val material = variant.resolve(scheme, normal, bg, ambient)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(variant.label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    val alpha = (material.fill.alpha * 100).roundToInt()
                    Caption(if (paired) "$alpha%   /   100%" else "$alpha% FILL")
                }
                if (paired) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Track(material, Modifier.weight(1f), compact = true)
                        Track(variant.resolve(scheme, solid, bg, ambient), Modifier.weight(1f), compact = true)
                    }
                } else Track(material)
            }
        }
    }
}

@Composable
private fun Track(material: ResolvedFrost, modifier: Modifier = Modifier, compact: Boolean = false) {
    ResonanceSurface(material, modifier, card) {
        Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            if (!compact) Cover()
            Column(Modifier.weight(1f)) {
                Text("Moonlit Pass", style = MaterialTheme.typography.titleMedium)
                Text("Mira Vale", color = material.secondaryText, style = MaterialTheme.typography.bodyMedium)
            }
            if (!compact) Icon(Icons.Rounded.GraphicEq, null)
        }
    }
}

@Composable
private fun Cover() {
    Canvas(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF8273EB), Color(0xFFFFB298))))
        drawCircle(Color(0xFFFFEDD3), size.width * .17f, Offset(size.width * .62f, size.height * .38f))
        for (i in 0..2) {
            val w = size.width
            val y = w * (.46f + i * .14f)
            val ridge = Path().apply {
                moveTo(0f, y)
                cubicTo(w * .35f, y - w * .36f, w * .56f, y + w * .43f, w, y - w * .08f)
                lineTo(w, w)
                lineTo(0f, w)
                close()
            }
            drawPath(ridge, Color(0xFF21164E).copy(alpha = .48f))
        }
    }
}

private data class Backing(
    val name: String,
    val paint: Modifier,
    val reliability: BackgroundReliability = BackgroundReliability.UNRELIABLE
)

@Composable
private fun Reliability() {
    Text("Crystal   /   Background reliability")
    val colors = listOf(Color(0xFF087C82), Color(0xFF683EAB), Color(0xFFFFAA6F))
    val samples = listOf(
        Backing("Uniform", Modifier.background(dusk), BackgroundReliability.KNOWN_UNIFORM),
        Backing("Gradient", Modifier.background(Brush.horizontalGradient(colors))),
        Backing("Abstract", Modifier.drawBehind {
            drawRect(colors.first())
            drawCircle(colors[1], size.width * .36f, Offset(size.width * .4f, size.height))
            drawCircle(colors.last(), size.height, Offset(size.width * .94f, 0f))
        }),
        Backing("Fine lines", Modifier.drawBehind {
            drawRect(dusk)
            for (i in 1..85) drawCircle(colors[i % 3], i * 4.dp.toPx(), style = Stroke(1.dp.toPx()))
        }),
        Backing("Unknown", Modifier.background(Color(0xFF475361)), BackgroundReliability.UNKNOWN)
    )
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
        for ((name, paint, reliability) in samples) {
            val decision = uniform.copy(background = reliability).decide(RenderQuality.AUTO)
            val backing = if (reliability == BackgroundReliability.KNOWN_UNIFORM) dusk else Color.Unspecified
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Caption(if (decision.forceOpaque) "OPAQUE FALLBACK" else "TRANSLUCENT")
                }
                Box(Modifier.clip(card).then(paint).padding(16.dp)) {
                    Track(CRYSTAL.resolve(dark, decision, backing, ambient))
                }
            }
        }
    }
}

@Composable
private fun ShapeSamples(scheme: ColorScheme) {
    fun sample(variant: MaterialVariant) = variant.resolve(scheme, normal, scheme.background, ambient)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
        Caption("ROUNDED CARD   /   CRYSTAL")
        Track(sample(CRYSTAL))
        Caption("COMPACT PLAYER   /   OBSIDIAN")
        ResonanceSurface(sample(OBSIDIAN), shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Icon(Icons.Rounded.GraphicEq, null)
                Text("Moonlit Pass", Modifier.weight(1f))
                Icon(Icons.Rounded.Pause, null)
                Icon(Icons.Rounded.SkipNext, null)
            }
        }
        Caption("PILL   /   PRISM      +      CIRCLE   /   PEARL")
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ResonanceSurface(sample(PRISM), shape = CircleShape) {
                Row(Modifier.padding(horizontal = 24.dp, vertical = 14.dp), Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Shuffle, null)
                    Text("Shuffle")
                }
            }
            ResonanceSurface(sample(PEARL), shape = CircleShape) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.padding(14.dp).size(28.dp))
            }
        }
        Caption("CONTEXT PANEL   /   MATTE")
        ResonanceSurface(sample(MATTE), shape = card) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Track options", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, null)
                    Text("Add to queue")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.FavoriteBorder, null)
                    Text("Save to favorites")
                }
            }
        }
        Caption("LARGE TYPE   /   FROST AT 160%")
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.6f)) {
            Track(sample(FROST))
        }
    }
}

@Composable
private fun Opacity() {
    Text("Uniform backings   /   84% default")
    val samples = listOf(.84f, .72f, .60f, 1f)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
        for (bg in listOf(dusk, Color(0xFF145B61), Color(0xFFF9CBA3))) {
            Column(Modifier.fillMaxWidth().clip(card).background(bg).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (pair in samples.chunked(2)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (opacity in pair) {
                            val fallback = opacity == 1f
                            val decision = if (fallback) solid else normal
                            val frost = if (fallback) Frost() else Frost(opacity = opacity)
                            val material = frost.resolve(dark, bg, ambient, decision.forceOpaque)
                            ResonanceSurface(material, Modifier.weight(1f), RoundedCornerShape(16.dp)) {
                                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                    Text(if (fallback) "Opaque" else "${(100 * opacity).roundToInt()}%",
                                        style = MaterialTheme.typography.titleLarge)
                                    Text(if (fallback) "Fallback" else "Moonlit Pass",
                                        style = MaterialTheme.typography.bodyMedium, color = material.secondaryText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
