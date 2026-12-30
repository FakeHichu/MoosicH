package com.moosich.player.core.theme.material

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moosich.player.core.theme.*

private val Enum<*>.title get() = name.lowercase().replaceFirstChar { it.uppercaseChar() }

@Composable
internal fun SliderFamily(scene: Scene) = Study(scene, "Slider family") {
    val values = listOf(0f, .25f, .5f, .75f, 1f)
    Row(Modifier.fillMaxWidth().padding(start = 100.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        values.forEach { Text("${(it * 100).toInt()}%", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge) }
    }
    for (style in SliderStyle.entries) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Text(style.title, Modifier.width(80.dp), style = MaterialTheme.typography.titleSmall)
            values.forEach {
                ResonanceSlider(it, {}, Modifier.weight(1f), style = style, appearance = scene.control(IconEmphasis.GLASS))
            }
        }
    }
}

@Composable
internal fun SliderEnvironments(scenes: List<Scene>, monochrome: Scene) =
    Study(scenes.first(), "Environmental appearances") {
        val samples = listOf("Dark violet" to scenes.first(), "Warm amber" to scenes.last(),
            "Light" to scenes[1], "OLED" to scenes[2], "Monochrome" to monochrome, "Opaque fallback" to scenes.last())
        for (row in samples.chunked(3)) {
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for ((label, sample) in row) {
                    val fallback = label == "Opaque fallback"
                    val area = if (fallback) sample.field else sample.field.uniform
                    MaterialTheme(sample.theme) {
                        Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(22.dp))
                            .resonanceBackground(area).padding(16.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                            Text(label, color = sample.field.base.ink(), style = MaterialTheme.typography.titleMedium)
                            for (style in listOf(SliderStyle.CAPSULE, SliderStyle.SEGMENTED, SliderStyle.MINIMAL)) {
                                ResonanceSlider(.63f, {}, style = style,
                                    appearance = sample.control(IconEmphasis.GLASS, area = area, opaque = fallback))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

@Composable
internal fun SliderStates(scene: Scene) = Study(scene, "Slider states") {
    val captions = listOf("Resting", "Dragging", "Keyboard focus", "Disabled", "Minimum", "Maximum", "+3 dB · 1 dB steps")
    for ((index, caption) in captions.withIndex()) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(caption, Modifier.width(162.dp), style = MaterialTheme.typography.titleSmall)
            var value by remember { mutableFloatStateOf(when (index) { 4 -> 0f; 5 -> 1f; 6 -> 3f; else -> .39f }) }
            ResonanceSlider(value, { value = it }, Modifier.testTag("state-$index"),
                enabled = index != 3, style = if (index == 6) SliderStyle.PRECISION else SliderStyle.CAPSULE,
                steps = if (index == 6) 23 else 0, valueRange = if (index == 6) -12f..12f else 0f..1f,
                appearance = scene.control(IconEmphasis.GLASS))
        }
    }
}

@Composable
internal fun SliderComparison(scene: Scene) = Study(scene, "Soft Meridian timelines") {
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        for (style in listOf(SliderStyle.CLASSIC, SliderStyle.CAPSULE, SliderStyle.SEGMENTED)) {
            val foreground = scene.field.base.ink()
            Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(20.dp))
                .resonanceBackground(scene.field.uniform).padding(16.dp)) {
                Text(style.title, style = MaterialTheme.typography.titleSmall)
                Box(Modifier.fillMaxWidth().aspectRatio(1f).resonanceBackground(scene.field).padding(10.dp)) {
                    Image(requireNotNull(scene.art), null, Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)))
                }
                Text("Soft Meridian", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Mira Solen", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                DemoTimeline(remember { DemoScrub() }, style, scene.control(IconEmphasis.GLASS), foreground)
                Spacer(Modifier.height(12.dp))
                val ghost = scene.control(IconEmphasis.GHOST)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically) {
                    ResonanceIconButton(Icons.Rounded.SkipPrevious, "Previous", {}, style = ghost)
                    ResonanceIconButton(Icons.Rounded.PlayArrow, "Play", {}, size = IconButtonSize.LARGE,
                        style = scene.control(IconEmphasis.PRIMARY))
                    ResonanceIconButton(Icons.Rounded.SkipNext, "Next", {}, style = ghost)
                }
            }
        }
    }
}

@Composable
internal fun SliderSettings(scene: Scene) = Study(scene, "Appearance settings") {
    val labels = listOf("Surface opacity", "Ambient intensity", "Artwork size", "Edge intensity", "Animation speed")
    val initial = listOf(.84f, .32f, .63f, .24f, 1f)
    for ((index, label) in labels.withIndex()) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            var value by remember { mutableFloatStateOf(initial[index]) }
            val speed = index == 4
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                val display = if (speed) "${value}×" else "${kotlin.math.round(value * 100).toInt()}%"
                Text(display, style = MaterialTheme.typography.labelLarge)
            }
            ResonanceSlider(value, { value = it }, style = if (speed) SliderStyle.PRECISION else SliderStyle.CAPSULE,
                valueRange = if (speed) .5f..2f else 0f..1f, steps = if (speed) 5 else 0,
                appearance = scene.control(IconEmphasis.GLASS))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
        ResonanceButton("Cancel", {}, style = scene.control(IconEmphasis.GHOST))
        ResonanceButton("Apply", {}, style = scene.control(IconEmphasis.PRIMARY))
    }
}
