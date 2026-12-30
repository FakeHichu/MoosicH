package com.moosich.player.core.theme.material

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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

internal fun Scene.control(
    kind: IconEmphasis,
    variant: MaterialVariant = MaterialVariant.FROST,
    area: Atmosphere = field.uniform,
    opaque: Boolean = false
): IconButtonStyle {
    val policy = RenderEnvironment(34, true, requireOpaque = opaque, background = area.reliability)
    return IconButtonStyle(kind, policy.decide(RenderQuality.AUTO),
        if (area.reliability == BackgroundReliability.KNOWN_UNIFORM) area.base else Color.Unspecified,
        palette.accentCandidate, variant, area.materialTint)
}

private val Enum<*>.label get() = name.lowercase().replaceFirstChar { it.uppercaseChar() }

@Composable
internal fun Study(scene: Scene, title: String, content: @Composable ColumnScope.() -> Unit) {
    MaterialTheme(colorScheme = scene.theme) {
        CompositionLocalProvider(LocalContentColor provides scene.field.base.ink()) {
            Column(Modifier.fillMaxSize().resonanceBackground(scene.field.uniform).padding(28.dp)) {
                Text("MOOSICH     /     RESONANCE GLASS", letterSpacing = 2.sp,
                    style = MaterialTheme.typography.labelMedium)
                Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(20.dp))
                content()
            }
        }
    }
}

@Composable
private fun ColumnScope.GridRow(label: String, cells: Int, cell: @Composable (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(90.dp), fontWeight = FontWeight.Medium)
        repeat(cells) { Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { cell(it) } }
    }
}

@Composable
internal fun StyleGallery(scene: Scene) = Study(scene, "Control styles") {
    val icons = with(Icons.Rounded) {
        listOf(PlayArrow, Pause, SkipPrevious, SkipNext, Favorite, Shuffle, Repeat,
            Icons.AutoMirrored.Rounded.QueueMusic, MoreHoriz)
    }
    val labels = listOf("Play", "Pause", "Previous", "Next", "Favorite", "Shuffle", "Repeat", "Queue", "More")
    for (style in IconEmphasis.entries) {
        GridRow(style.label, icons.size) {
            ResonanceIconButton(icons[it], labels[it], {}, style = scene.control(style))
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 18.dp))
    Text("Face and glyph sizes", style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth().height(142.dp)) {
        for (size in IconButtonSize.entries) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.height(92.dp), contentAlignment = Alignment.Center) {
                    ResonanceIconButton(Icons.Rounded.PlayArrow, size.label, {}, style = scene.control(PRIMARY), size = size)
                }
                Text(size.label, fontWeight = FontWeight.Medium)
                Text("${size.face.value.toInt()} / ${size.icon.value.toInt()} dp", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    GridRow("Rounded", 4) {
        ResonanceIconButton(Icons.Rounded.GraphicEq, "Audio", {}, style = scene.control(IconEmphasis.entries[it]),
            size = LARGE, shape = RoundedCornerShape(16.dp))
    }
}

@Composable
internal fun ButtonMaterials(
    scenes: List<Scene>,
    sample: @Composable (ControlStyle) -> Unit = { style ->
        ResonanceIconButton(Icons.Rounded.GraphicEq, style.variant.label, {}, style = style, size = HERO)
    }
) = Study(scenes.first(), "Glass across surfaces") {
    val dark = scenes.first()
    val light = scenes[1]
    val amber = scenes.last()
    val columns = listOf("Dark" to dark, "Light" to light, "Gradient" to amber, "Forced solid" to dark)
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.width(94.dp)) {
            Spacer(Modifier.height(40.dp))
            for (variant in MaterialVariant.entries) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { Text(variant.label) }
            }
        }
        for ((index, entry) in columns.withIndex()) {
            val (title, scene) = entry
            val area = if (index == 2) scene.field else scene.field.uniform
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, Modifier.height(40.dp), style = MaterialTheme.typography.titleSmall)
                MaterialTheme(colorScheme = scene.theme) {
                    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).resonanceBackground(area)) {
                        for (variant in MaterialVariant.entries) {
                            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                                sample(scene.control(GLASS, variant, area, index == 3))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StateGallery(scene: Scene, sources: List<MutableInteractionSource>) = Study(scene, "Interaction states") {
    GridRow("", 4) { Text(listOf("Resting", "Pressed", "Focused", "Disabled")[it]) }
    for (style in IconEmphasis.entries) {
        GridRow(style.label, 4) {
            ResonanceIconButton(Icons.Rounded.PlayArrow, style.label, {}, style = scene.control(style),
                size = LARGE, enabled = it != 3, interactionSource = sources[style.ordinal * 4 + it])
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 16.dp))
    GridRow("Favorite", 4) { i ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val checked = i % 2 == 1
            ResonanceIconToggleButton(Icons.Rounded.FavoriteBorder, Icons.Rounded.Favorite, "Favorite",
                checked, {}, style = scene.control(TONAL), size = LARGE, enabled = i < 2)
            Text(listOf("Off", "On", "Off · disabled", "On · disabled")[i],
                Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelMedium)
        }
    }
}
