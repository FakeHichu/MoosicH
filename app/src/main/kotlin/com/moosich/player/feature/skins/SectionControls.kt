package com.moosich.player.feature.skins

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import com.moosich.player.core.Dimensions as D
import com.moosich.player.model.*
import kotlin.math.roundToInt

@Composable
internal fun SectionControls(section: StudioSection, vm: SkinsViewModel, skin: SkinConfig, chooseFont: () -> Unit) {
    fun update(value: SkinConfig) = vm.change(value)
    when (section) {
        StudioSection.LAYOUT -> {
            Choice("Layout", skin.layout, PlayerLayout.entries) { update(skin.copy(layout = it)) }
            Choice("Order", skin.arrangement, ArrangementStyle.entries) { update(skin.copy(arrangement = it)) }
            Hint("Order applies where the layout has separate artwork, title and controls. Wide screens may use two columns.")
            Choice("Mini-player", skin.miniStyle, MiniStyle.entries) { update(skin.copy(miniStyle = it)) }
            Tune(vm, "Spacing", skin.spacingDp, 8..32, " dp", steps = 2) { skin.copy(spacingDp = it) }
        }
        StudioSection.PALETTE -> {
            Choice("Player colours", skin.colorMode, ColorMode.entries) { update(skin.copy(colorMode = it)) }
            if (skin.colorMode == ColorMode.BLEND) {
                Tune(vm, "Artwork mix", skin.blendPercent, 0..100, "%") { skin.copy(blendPercent = it) }
            }
            Hint("Locks keep colours when mixing palettes. Lock the accent or background to keep it independent of artwork.")
            PaletteRole.entries.forEach { role ->
                val locked = role in skin.lockedColors
                ColorField(role.displayName(), skin.color(role), locked, {
                    update(skin.copy(lockedColors = if (locked) skin.lockedColors - role else skin.lockedColors + role))
                }) { update(skin.withColor(role, it)) }
            }
        }
        StudioSection.TYPE -> {
            Choice("Shared font", skin.type, SkinType.entries) { update(skin.copy(type = it)) }
            TextButton(onClick = chooseFont) {
                Text(if (skin.localFont == null) "Choose local font" else "Change local font")
            }
            if (skin.localFont != null) {
                Hint("The local font replaces the shared font on this device. Exports and missing files use the shared font.")
                TextButton(onClick = { update(skin.copy(localFont = null)) }) { Text("Remove local font") }
            }
            val fonts = listOf(null) + SkinType.entries
            Choice("Title", skin.titleType, fonts) { update(skin.copy(titleType = it)) }
            Choice("Artist", skin.artistType, fonts) { update(skin.copy(artistType = it)) }
            Choice("Time", skin.timeType, fonts) { update(skin.copy(timeType = it)) }
            Choice("Lyrics", skin.lyricType, fonts) { update(skin.copy(lyricType = it)) }
        }
        StudioSection.CONTROLS -> {
            Choice("Buttons", skin.buttons, ButtonStyle.entries) { update(skin.copy(buttons = it)) }
            Choice("Progress", skin.progress, ProgressStyle.entries) { update(skin.copy(progress = it)) }
            Toggle("Large controls", skin.largeControls) { update(skin.copy(largeControls = it)) }
            Shortcuts(skin, vm)
        }
        StudioSection.ARTWORK -> {
            Choice("Artwork", skin.artworkShape, ArtworkShape.entries) { update(skin.copy(artworkShape = it)) }
            Choice("Backdrop", skin.backdrop, Backdrop.entries) { update(skin.copy(backdrop = it)) }
            Tune(vm, "Artwork size", skin.artScale, 65..100, "%") { skin.copy(artScale = it) }
            Tune(vm, "Corner radius", skin.cornerRadiusDp.roundToInt(), 0..32, " dp") {
                skin.copy(cornerRadiusDp = it.toFloat())
            }
            Toggle("Gradient", skin.gradient) { update(skin.copy(gradient = it)) }
            Toggle("Borders", skin.border) { update(skin.copy(border = it)) }
            Toggle("Shadows", skin.shadow) { update(skin.copy(shadow = it)) }
        }
        StudioSection.VISUALIZER -> {
            Toggle("Motion", skin.motion) { update(skin.copy(motion = it)) }
            Hint("Reduce motion in device or app settings takes priority.")
            Choice("Visualizer", skin.visualizerStyle, VisualizerStyle.entries) { update(skin.copy(visualizerStyle = it)) }
            if (skin.visualizerStyle != VisualizerStyle.NONE) {
                Tune(vm, "Density", skin.density, 8..24, "") { skin.copy(density = it) }
                Tune(vm, "Sensitivity", skin.sensitivity, 25..200, "%") { skin.copy(sensitivity = it) }
                Tune(vm, "Stroke", skin.stroke, 50..200, "%") { skin.copy(stroke = it) }
                Hint("Sensitivity only changes the display. Adjust visualizer colours in Palette.")
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun <T : Enum<*>?> Choice(title: String, value: T, options: List<T>, change: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(Modifier.fillMaxWidth().heightIn(min = D.target).clickable { expanded = true },
            verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f))
            Text(value?.displayName() ?: "Shared", color = MaterialTheme.colorScheme.primary)
            Icon(Icons.Rounded.ArrowDropDown, null)
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            options.forEach { item ->
                DropdownMenuItem(text = { Text(item?.displayName() ?: "Shared") },
                    trailingIcon = { if (item == value) Icon(Icons.Rounded.Check, "Selected") },
                    onClick = { expanded = false; change(item) })
            }
        }
    }
}

@Composable
private fun Tune(vm: SkinsViewModel, title: String, value: Int, range: IntRange, unit: String,
                 steps: Int = 0, set: (Int) -> SkinConfig) {
    Text("$title  $value$unit")
    Slider(value.toFloat(), { vm.change(set(it.roundToInt().coerceIn(range)), title) },
        valueRange = range.first.toFloat()..range.last.toFloat(), steps = steps, onValueChangeFinished = vm::finishGesture,
        modifier = Modifier.semantics { contentDescription = title; stateDescription = "$value$unit" })
}

@Composable
private fun Toggle(label: String, enabled: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(enabled, set, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun Shortcuts(skin: SkinConfig, vm: SkinsViewModel) {
    Text("Shortcuts · ${skin.shortcuts.size}/3", style = MaterialTheme.typography.titleMedium)
    Hint(if (skin.shortcuts.isEmpty()) "The standard tools are shown. Pin up to three shortcuts to replace them."
        else "Drag to reorder or use the arrows. Other tools remain in the menu.")
    val latest by rememberUpdatedState(skin)
    (skin.shortcuts + Shortcut.entries.filterNot { it in skin.shortcuts }).forEach { item ->
        key(item) {
            val index = skin.shortcuts.indexOf(item)
            val title = item.displayName()
            Row(Modifier.fillMaxWidth().heightIn(min = D.target), verticalAlignment = Alignment.CenterVertically) {
                if (index >= 0) {
                    Box(Modifier.size(D.target).pointerInput(item) {
                        var distance = 0f
                        detectVerticalDragGestures(onDragStart = { distance = 0f },
                            onDragEnd = vm::finishGesture, onDragCancel = vm::finishGesture) { change, delta ->
                            change.consume()
                            distance += delta
                            val step = size.height.toFloat()
                            val offset = (distance / step).roundToInt()
                            val current = latest.shortcuts.indexOf(item)
                            val dest = (current + offset).coerceIn(0, latest.shortcuts.lastIndex)
                            if (current != dest) {
                                vm.change(latest.moveShortcut(current, dest), "pin")
                                distance -= (dest - current) * step
                            }
                        }
                    }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.DragHandle, null) }
                }
                Text(title, Modifier.weight(1f))
                if (index >= 0) {
                    IconButton(onClick = { vm.change(skin.moveShortcut(index, index - 1)) }, enabled = index > 0) {
                        Icon(Icons.Rounded.KeyboardArrowUp, "Move $title up")
                    }
                    IconButton(onClick = { vm.change(skin.moveShortcut(index, index + 1)) },
                        enabled = index < skin.shortcuts.lastIndex) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Move $title down")
                    }
                }
                IconButton(onClick = { vm.change(skin.pin(item)) }, enabled = index >= 0 || skin.shortcuts.size < 3) {
                    if (index >= 0) Icon(Icons.Rounded.Remove, "Unpin $title") else Icon(Icons.Rounded.Add, "Pin $title")
                }
            }
        }
    }
}
