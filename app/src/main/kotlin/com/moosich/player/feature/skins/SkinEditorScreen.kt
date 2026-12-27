package com.moosich.player.feature.skins

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.moosich.player.core.Dimensions as D
import com.moosich.player.model.*
import com.moosich.player.repository.SkinPackage
import kotlin.math.roundToInt

@Composable
internal fun SkinEditorScreen(vm: SkinsViewModel, state: SkinsUiState, skin: SkinConfig, chooseFont: () -> Unit) {
    val valid = remember(skin) { SkinPackage.legible(skin) }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val compact = maxHeight < D.target * 9
        Column(Modifier.widthIn(max = D.readingWidth).fillMaxWidth().padding(horizontal = D.inset)) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = vm::close, enabled = !state.busy) { Icon(Icons.Rounded.Close, "Discard changes") }
                IconButton(onClick = vm::undo, enabled = state.undo.isNotEmpty()) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
                TextButton(onClick = vm::reset) { Text("Reset") }
                Button(onClick = { vm.save(skin) }, enabled = !state.busy && valid && skin.name.isNotBlank()) {
                    Text("Save & apply")
                }
            }
            if (!compact) SkinPreview(skin, Modifier.fillMaxWidth())
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = D.inset),
                verticalArrangement = Arrangement.spacedBy(D.gap)) {
                if (compact) SkinPreview(skin, Modifier.fillMaxWidth())
                OutlinedTextField(skin.name, { vm.change(skin.copy(name = it.take(48))) },
                    label = { Text("Skin name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Choice("Layout", skin.layout, PlayerLayout.entries) { vm.change(skin.copy(layout = it)) }
                Choice("Type", skin.type, SkinType.entries) { vm.change(skin.copy(type = it, localFont = null)) }
                TextButton(onClick = chooseFont) { Text(if (skin.localFont == null) "Choose local font" else "Change local font") }
                if (skin.localFont != null) {
                    Text("The font stays on this device. Exports use the selected system type.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { vm.change(skin.copy(localFont = null)) }) { Text("Remove local font") }
                }
                Choice("Artwork", skin.artworkShape, ArtworkShape.entries) { vm.change(skin.copy(artworkShape = it)) }
                Choice("Buttons", skin.buttons, ButtonStyle.entries) { vm.change(skin.copy(buttons = it)) }
                Choice("Progress", skin.progress, ProgressStyle.entries) { vm.change(skin.copy(progress = it)) }
                Choice("Visualizer", skin.visualizerStyle, VisualizerStyle.entries) { vm.change(skin.copy(visualizerStyle = it)) }
                Text("Palette", style = MaterialTheme.typography.titleLarge)
                if (!valid) Text("Increase contrast against both surfaces to save. Text and accents need a ratio of 4.5 to 1.",
                    color = MaterialTheme.colorScheme.error)
                ColorField("Primary", skin.primaryColor) { vm.change(skin.copy(primaryColor = it)) }
                ColorField("Secondary", skin.secondaryColor) { vm.change(skin.copy(secondaryColor = it)) }
                ColorField("Accent", skin.accentColor) { vm.change(skin.copy(accentColor = it)) }
                ColorField("Background", skin.backgroundColor) { vm.change(skin.copy(backgroundColor = it)) }
                ColorField("Surface", skin.surfaceColor) { vm.change(skin.copy(surfaceColor = it)) }
                ColorField("Text", skin.primaryTextColor) { vm.change(skin.copy(primaryTextColor = it)) }
                ColorField("Supporting text", skin.secondaryTextColor) { vm.change(skin.copy(secondaryTextColor = it)) }
                Text("Corner radius  ${skin.cornerRadiusDp.roundToInt()} dp")
                Slider(skin.cornerRadiusDp, { vm.change(skin.copy(cornerRadiusDp = it.roundToInt().toFloat())) },
                    valueRange = 0f..32f, modifier = Modifier.semantics { contentDescription = "Corner radius" })
                Text("Spacing  ${skin.spacingDp} dp")
                Slider(skin.spacingDp.toFloat(), { vm.change(skin.copy(spacingDp = it.roundToInt())) },
                    valueRange = 8f..32f, steps = 2, modifier = Modifier.semantics { contentDescription = "Spacing" })
                Toggle("Motion", skin.motion) { vm.change(skin.copy(motion = it)) }
                Toggle("Gradient", skin.gradient) { vm.change(skin.copy(gradient = it)) }
                Toggle("Borders", skin.border) { vm.change(skin.copy(border = it)) }
                Toggle("Shadows", skin.shadow) { vm.change(skin.copy(shadow = it)) }
            }
        }
    }
}

@Composable
private fun <T : Enum<T>> Choice(title: String, value: T, options: List<T>, change: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Box {
            TextButton(onClick = { expanded = true }) {
                Text(value.name.lowercase().replaceFirstChar { it.uppercase() })
                Icon(Icons.Rounded.ArrowDropDown, null)
            }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                options.forEach { item ->
                    DropdownMenuItem(text = { Text(item.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        onClick = { expanded = false; change(item) })
                }
            }
        }
    }
}

@Composable
private fun Toggle(label: String, enabled: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(enabled, set, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun ColorField(label: String, color: Long, update: (Long) -> Unit) {
    var selecting by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = D.target).clickable { selecting = true },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(D.gap)) {
        Box(Modifier.size(D.margin).background(Color(color)).border(D.fine / 2, MaterialTheme.colorScheme.outline))
        Text(label, Modifier.weight(1f))
        Text("#" + color.toString(16).takeLast(6).uppercase())
    }
    if (selecting) {
        var hex by remember { mutableStateOf(color.toString(16).takeLast(6).uppercase()) }
        val parsed = hex.takeIf { it.length == 6 }?.toLongOrNull(16)?.or(0xFF000000L)
        AlertDialog(
            onDismissRequest = { selecting = false },
            title = { Text(label) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Box(Modifier.fillMaxWidth().height(D.target).background(Color(parsed ?: color)))
                    OutlinedTextField(hex, { input ->
                        hex = input.removePrefix("#").filter { it in "0123456789abcdefABCDEF" }.take(6).uppercase()
                    }, label = { Text("Hex colour") }, singleLine = true)
                    listOf("Red", "Green", "Blue").forEachIndexed { i, channel ->
                        val shift = (2 - i) * 8
                        val old = parsed ?: color
                        Text(channel)
                        Slider(((old shr shift) and 255).toFloat(), { v ->
                            val next = (old and (255L shl shift).inv()) or (v.roundToInt().toLong() shl shift)
                            hex = next.toString(16).takeLast(6).uppercase()
                        }, valueRange = 0f..255f, modifier = Modifier.semantics { contentDescription = channel })
                    }
                }
            },
            dismissButton = { TextButton(onClick = { selecting = false }) { Text("Cancel") } },
            confirmButton = { TextButton(onClick = { parsed?.let(update); selecting = false }, enabled = parsed != null) { Text("Set") } }
        )
    }
}
