package com.moosich.player.feature.skins

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import com.moosich.player.core.Dimensions as D
import com.moosich.player.model.*
import com.moosich.player.repository.SkinPackage

@Composable
internal fun SkinEditorScreen(
    vm: SkinsViewModel, state: SkinsUiState, skin: SkinConfig, sources: List<SkinConfig>,
    preview: @Composable (SkinConfig, String) -> Unit, chooseFont: () -> Unit
) {
    val original = requireNotNull(state.original)
    val legible = remember(skin) { SkinPackage.legible(skin) }
    val nameValid = skin.name.isNotBlank() && skin.name.none {
        it.isISOControl() || it.category == CharCategory.FORMAT || it == '\uFFFD'
    }
    val canSave = !state.busy && nameValid && legible
    var section by rememberSaveable { mutableStateOf(StudioSection.LAYOUT) }
    var fullScreen by rememberSaveable { mutableStateOf(false) }
    var mixing by rememberSaveable { mutableStateOf(false) }
    var discard by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val close = {
        if (skin == original) vm.close() else discard = true
    }
    BackHandler { if (!state.busy) close() }
    if (discard) AlertDialog(
        onDismissRequest = { discard = false },
        title = { Text("Discard changes?") },
        text = { Text("Your saved skins will stay as they are.") },
        dismissButton = { TextButton(onClick = { discard = false }) { Text("Keep editing") } },
        confirmButton = { TextButton(onClick = vm::close) { Text("Discard") } }
    )
    if (mixing) AlertDialog(
        onDismissRequest = { mixing = false },
        title = { Text("Copy ${section.label.lowercase()} from") },
        text = {
            LazyColumn {
                if (section == StudioSection.TYPE) item { Text("Only system fonts are copied. This removes the draft’s local font.") }
                items(sources, key = { it.id }) { source ->
                    Column(Modifier.fillMaxWidth().clickable {
                        vm.change(section.transfer(skin, source))
                        mixing = false
                    }.padding(vertical = D.gap)) {
                        Text(source.name, style = MaterialTheme.typography.titleMedium)
                        Text((if (source.isBuiltIn) "Built-in" else "Saved") +
                            " · ${source.layout.displayName()} · ${source.type.displayName()}",
                            style = MaterialTheme.typography.bodySmall)
                        PaletteStrip(source)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { mixing = false }) { Text("Cancel") } }
    )
    BoxWithConstraints(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        val compact = maxHeight < D.target * 9
        Column(Modifier.widthIn(max = D.readingWidth).fillMaxSize().padding(horizontal = D.inset)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = close, enabled = !state.busy) { Icon(Icons.Rounded.Close, "Discard changes") }
                IconButton(onClick = vm::undo, enabled = !state.busy && state.undo.isNotEmpty()) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, "Undo")
                }
                IconButton(onClick = vm::redo, enabled = !state.busy && state.redo.isNotEmpty()) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, "Redo")
                }
                Button(onClick = { vm.save(skin) }, enabled = canSave, modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(D.gap)) { Text("Save & apply") }
                Box {
                    var open by remember { mutableStateOf(false) }
                    IconButton(onClick = { open = true }, enabled = !state.busy) {
                        Icon(Icons.Rounded.MoreVert, "Editor options")
                    }
                    DropdownMenu(open, { open = false }) {
                        DropdownMenuItem(text = { Text("Preview") }, onClick = { open = false; fullScreen = true })
                        if (sources.any { it.id == skin.id }) {
                            DropdownMenuItem(text = { Text("Save as copy & apply") }, enabled = canSave,
                                onClick = { open = false; vm.save(skin, asCopy = true) })
                        }
                        DropdownMenuItem(text = { Text("Reset all") }, enabled = original != skin,
                            onClick = { open = false; vm.reset() })
                    }
                }
            }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (fullScreen) {
                StudioPreview(skin, original, preview, onClose = { fullScreen = false })
            }
            if (!compact) {
                Row(Modifier.fillMaxWidth().height(minOf(this@BoxWithConstraints.maxHeight * .29f, D.tile + D.target)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(D.inset)) {
                    Box(Modifier.weight(.38f).fillMaxHeight()) {
                        if (!fullScreen) PlayerThumbnail(skin, preview) { fullScreen = true }
                    }
                    Column(Modifier.weight(.62f).verticalScroll(rememberScrollState())) {
                        Text(skin.layout.displayName(), style = MaterialTheme.typography.titleLarge)
                        PaletteStrip(skin)
                        TextButton(onClick = { fullScreen = true }) {
                            Icon(Icons.Rounded.Fullscreen, null)
                            Text("Preview & compare")
                        }
                    }
                }
            }
            if (!compact) SectionTabs(section) { focus.clearFocus(); section = it }
            key(section) {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(vertical = D.gap),
                    verticalArrangement = Arrangement.spacedBy(D.gap)) {
                    if (compact) {
                        TextButton(onClick = { fullScreen = true }) { Text("Preview & compare") }
                        SectionTabs(section) { focus.clearFocus(); section = it }
                    }
                    if (section == StudioSection.LAYOUT || !nameValid) {
                        OutlinedTextField(skin.name, { vm.change(skin.copy(name = it.take(48)), "name") },
                            label = { Text("Skin name") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                            isError = !nameValid)
                        if (!nameValid) Text("Enter a name without control characters.", color = MaterialTheme.colorScheme.error)
                    }
                    if (!legible) {
                        Text("Text and accent colours need 4.5 to 1 contrast on both surfaces. Adjust the palette or reset it to save.",
                            color = MaterialTheme.colorScheme.error)
                        if (section != StudioSection.PALETTE) {
                            TextButton(onClick = { section = StudioSection.PALETTE }) { Text("Edit palette") }
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        OutlinedButton(onClick = { mixing = true }) { Text("Mix from…") }
                        TextButton(onClick = { vm.reset(section) },
                            enabled = section.transfer(skin, original, reset = true) != skin) {
                            Text("Reset ${section.label.lowercase()}")
                        }
                    }
                    SectionControls(section, vm, skin, chooseFont)
                }
            }
        }
    }
}

@Composable
private fun SectionTabs(current: StudioSection, select: (StudioSection) -> Unit) {
    ScrollableTabRow(current.ordinal, edgePadding = D.small, containerColor = MaterialTheme.colorScheme.background) {
        StudioSection.entries.forEach { item ->
            Tab(item == current, onClick = { select(item) }, text = { Text(item.label) })
        }
    }
}
