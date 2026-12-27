package com.moosich.player.feature.skins

import android.widget.Toast
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.theme.*
import com.moosich.player.model.*
import com.moosich.player.repository.SkinRepository

@Composable
fun SkinsScreen(repository: SkinRepository) {
    val vm = viewModel<SkinsViewModel> { SkinsViewModel(repository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val custom by vm.custom.collectAsStateWithLifecycle()
    val builtIns = remember(repository) { repository.getBuiltInPresets() }
    val context = LocalContext.current
    val active = LocalSkin.current
    val importPicker = rememberLauncherForActivityResult(OpenDocument()) { uri -> uri?.let { vm.importFile(it.toString()) } }
    val export = rememberLauncherForActivityResult(CreateDocument("application/octet-stream")) { uri ->
        uri?.let { vm.export(it.toString()) }
    }
    val font = rememberLauncherForActivityResult(OpenDocument()) { uri -> uri?.let { vm.font(it.toString()) } }
    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            vm.dismissMessage()
        }
    }
    BackHandler(state.draft != null) { if (!state.busy) vm.close() }
    val draft = state.draft
    if (draft != null) {
        SkinEditorScreen(vm, state, draft) { font.launch(arrayOf("*/*")) }
        return
    }
    var deleting by remember { mutableStateOf<SkinConfig?>(null) }
    deleting?.let { skin ->
        AlertDialog(onDismissRequest = { deleting = null },
            title = { Text("Delete ${skin.name}?") },
            text = { Text("This removes the saved skin from this device.") },
            confirmButton = { TextButton(onClick = { vm.delete(skin); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } })
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = D.readingWidth).fillMaxSize(),
            contentPadding = PaddingValues(D.inset), verticalArrangement = Arrangement.spacedBy(D.inset)) {
            item {
                Text("Skin Studio", style = MaterialTheme.typography.headlineLarge)
                Text("Using ${active.name}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    TextButton(onClick = { importPicker.launch(arrayOf("*/*")) }, enabled = !state.busy) {
                        Icon(Icons.Rounded.FileOpen, null)
                        Text("  Import .mooskin")
                    }
                    if (active.id != builtIns.first().id) {
                        TextButton(onClick = { vm.applySkin(builtIns.first()) }) { Text("Restore Obsidian") }
                    }
                }
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            items(custom + builtIns, key = { it.id }) { skin ->
                var menu by remember { mutableStateOf(false) }
                Column {
                    SkinPreview(skin, Modifier.fillMaxWidth().clickable(enabled = !state.busy,
                        onClickLabel = "Apply ${skin.name}") { vm.applySkin(skin) })
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(skin.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (skin.id == active.id) {
                            Icon(Icons.Rounded.Check, "Active skin", tint = MaterialTheme.colorScheme.primary)
                        } else TextButton(onClick = { vm.applySkin(skin) }, enabled = !state.busy) { Text("Apply") }
                        TextButton(onClick = { vm.edit(skin) }, enabled = !state.busy) { Text("Edit") }
                        Box {
                            IconButton(onClick = { menu = true }, enabled = !state.busy) {
                                Icon(Icons.Rounded.MoreVert, "Options for ${skin.name}")
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Duplicate") }, onClick = {
                                    menu = false
                                    vm.edit(skin, duplicate = true)
                                })
                                DropdownMenuItem(text = { Text("Export .mooskin") }, onClick = {
                                    menu = false
                                    vm.exporting = skin
                                    export.launch(skin.name.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".mooskin")
                                })
                                if (!skin.isBuiltIn) DropdownMenuItem(text = { Text("Delete") }, onClick = {
                                    menu = false
                                    deleting = skin
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SkinPreview(skin: SkinConfig, modifier: Modifier) {
    MoosicHTheme(skin) {
        val c = MaterialTheme.colorScheme
        val spacing = skin.spacingDp.dp / 2
        val background = if (skin.gradient) Brush.horizontalGradient(listOf(c.background, c.surface))
            else Brush.horizontalGradient(listOf(c.background, c.background))
        Row(modifier.clip(MaterialTheme.shapes.medium).background(background)
            .border(if (skin.border) D.fine else D.fine / 2, if (skin.border) c.tertiary else c.outlineVariant,
                MaterialTheme.shapes.medium)
            .padding(spacing), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing)) {
            val graphic: @Composable () -> Unit = {
                Box(Modifier.size(if (skin.layout == PlayerLayout.COMPACT) D.thumbnail else D.thumbnail + D.margin)
                    .clip(skin.artShape).background(c.surface), contentAlignment = Alignment.Center) {
                    Icon(when (skin.layout) {
                        PlayerLayout.MINIMAL -> Icons.Rounded.Album
                        PlayerLayout.SPECTRUM -> Icons.Rounded.GraphicEq
                        PlayerLayout.COMPACT -> Icons.Rounded.Equalizer
                        PlayerLayout.ASYMMETRIC -> Icons.Rounded.LibraryMusic
                        PlayerLayout.IMMERSIVE -> Icons.Rounded.Waves
                        PlayerLayout.HARDWARE -> Icons.Rounded.Radio
                    }, null, Modifier.fillMaxSize(.72f), tint = c.primary)
                }
            }
            val flip = skin.layout == PlayerLayout.ASYMMETRIC || skin.layout == PlayerLayout.SPECTRUM
            if (!flip) graphic()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(D.small)) {
                Text(skin.layout.name.lowercase().replaceFirstChar { it.uppercase() }, color = c.onSurface,
                    style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(D.gap)) {
                    Box(Modifier.size(D.margin).clip(skin.controlShape).background(c.tertiary)) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = c.onTertiary)
                    }
                    Canvas(Modifier.weight(1f).height(D.inset)) {
                        val segments = skin.progress == ProgressStyle.SEGMENTS
                        val count = if (segments) 24 else if (skin.progress == ProgressStyle.NEEDLE) 40 else 1
                        repeat(count) { i ->
                            val height = if (count == 1) D.fine.toPx() else if (segments || i % 5 == 0) size.height else center.y
                            val step = size.width / count
                            drawRect(if (i < count * .6f) c.secondary else c.outlineVariant,
                                androidx.compose.ui.geometry.Offset(i * step, center.y - height / 2),
                                androidx.compose.ui.geometry.Size(if (count == 1) step else step * .62f, height))
                        }
                    }
                }
            }
            if (flip) graphic()
        }
    }
}
