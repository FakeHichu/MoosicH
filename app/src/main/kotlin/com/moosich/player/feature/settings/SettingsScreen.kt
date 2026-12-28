package com.moosich.player.feature.settings

import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.BuildConfig
import com.moosich.player.repository.LibraryOptions
import com.moosich.player.repository.Sort
import com.moosich.player.MoosicHApplication
import com.moosich.player.app.AppViewModel
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.theme.LocalSkin

@Composable
fun SettingsScreen(vm: AppViewModel, open: (String) -> Unit, allowed: Boolean, ask: () -> Unit, folder: () -> Unit) {
    val cache = (LocalContext.current.applicationContext as MoosicHApplication).artwork
    var bytes by remember { mutableIntStateOf(cache.bytes) }
    val sources by vm.library.observeFolders.collectAsStateWithLifecycle(emptyList())
    val excluded by vm.library.observeExcludedFolders.collectAsStateWithLifecycle(emptyList())
    val reduceMotion by vm.skins.reduceMotion.collectAsStateWithLifecycle(false)
    val options by vm.library.options.collectAsStateWithLifecycle(LibraryOptions())
    var showSort by remember { mutableStateOf(false) }
    val busy by vm.library.loading.collectAsStateWithLifecycle()
    val error by vm.library.error.collectAsStateWithLifecycle()
    var notices by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = D.margin)) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(vertical = D.margin))
        Action("Audio and playback", "Equalizer, speed, shuffle, sleep timer") { open("Audio") }
        Action("Skin Studio", LocalSkin.current.name) { open("Skins") }
        SkinSwitchingControls(vm)
        Action("Restore AMOLED", "Use Obsidian and keep saved skins") {
            vm.perform { vm.skins.setActiveSkin(vm.skins.getBuiltInPresets().first().id) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Reduce motion", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(reduceMotion, { vm.perform { vm.skins.setReduceMotion(it) } })
        }
        Heading("Music sources")
        Box {
            Action("Sort songs by", if (options.sort == Sort.Added) "Date added" else options.sort.name) { showSort = true }
            DropdownMenu(showSort, { showSort = false }) {
                Sort.entries.forEach { order ->
                    DropdownMenuItem(text = { Text(if (order == Sort.Added) "Date added" else order.name) },
                        onClick = {
                            showSort = false
                            vm.perform { vm.library.updateOptions { it.copy(sort = order) } }
                        })
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Descending order", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(options.descending, { descending ->
                vm.perform { vm.library.updateOptions { it.copy(descending = descending) } }
            })
        }
        if (!allowed) Action("Allow audio access", "Scan the device music library", ask)
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        else Action("Refresh library", "Scan device audio and selected folders", vm::refresh)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Action("Add a folder", "Choose a location on this device", folder)
        sources.forEach { uri ->
            Action("Remove folder", Uri.parse(uri).lastPathSegment ?: uri) { vm.perform { vm.library.removeFolder(uri) } }
        }
        excluded.forEach { path ->
            Action("Show hidden folder", path) { vm.perform { vm.library.removeExcludedFolder(path) } }
        }
        Heading("Storage")
        BackupControls(vm)
        Action("Clear artwork cache", "%.1f MiB in memory".format(bytes / 1048576.0)) {
            cache.clear()
            bytes = cache.bytes
        }
        Heading("MoosicH ${BuildConfig.VERSION_NAME}")
        Text("An offline player for music on your device. No account or network access required.")
        TextButton(onClick = { notices = true }) { Text("Open-source notices") }
        Spacer(Modifier.height(D.margin))
    }
    if (notices) AlertDialog(onDismissRequest = { notices = false }, title = { Text("Open-source notices") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("AndroidX, Media3, Jetpack Compose, Material icons and DataStore • Android Open Source Project and Google")
                Text("Kotlin, kotlinx.coroutines and kotlinx.serialization • JetBrains")
                Text("Guava • Google")
                Text("Apache License 2.0", Modifier.padding(vertical = D.gap), style = MaterialTheme.typography.titleMedium)
                val context = LocalContext.current
                val license by produceState("") {
                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        context.assets.open("Apache-2.0.txt").bufferedReader().use { it.readText() }
                    }
                }
                Text(license, style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(onClick = { notices = false }) { Text("Done") } })
}

@Composable
private fun Heading(title: String) {
    Text(title, Modifier.padding(top = D.margin, bottom = D.gap), style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary)
}

@Composable
internal fun Action(label: String, hint: String, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = action).padding(vertical = D.inset),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(hint, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.Rounded.ChevronRight, null)
    }
}
