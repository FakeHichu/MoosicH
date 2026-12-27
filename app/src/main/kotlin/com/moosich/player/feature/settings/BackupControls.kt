package com.moosich.player.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.moosich.player.app.AppViewModel

@Composable
fun BackupControls(vm: AppViewModel) {
    var selected by rememberSaveable { mutableStateOf<Uri?>(null) }
    var replace by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    fun run(task: suspend () -> String) {
        busy = true
        vm.perform {
            try { result = task() } finally { busy = false }
        }
    }
    val save = rememberLauncherForActivityResult(CreateDocument("application/zip")) { uri ->
        uri?.let { run { vm.backup.export(it); "Backup saved" } }
    }
    val load = rememberLauncherForActivityResult(OpenDocument()) {
        selected = it
        replace = false
    }
    Text("Back up playlists, favourites, ratings, the last 1,000 plays, skins and library preferences. Audio and font files stay on this device.",
        style = MaterialTheme.typography.bodyMedium)
    Row {
        TextButton(onClick = { save.launch("Library.moosich-backup.zip") }, enabled = !busy) { Text("Back up") }
        TextButton(onClick = { load.launch(arrayOf("*/*")) }, enabled = !busy) { Text("Restore") }
    }
    if (busy) LinearProgressIndicator()
    result?.let { Text(it) }
    selected?.let { uri ->
        AlertDialog(onDismissRequest = { selected = null }, title = { Text(if (replace) "Replace existing data?" else "Restore backup?") },
            text = {
                Column {
                    Text(if (replace) "This removes existing playlists, favourites, ratings, history and custom skins before restoring the backup."
                        else "Merge collections, keep existing ratings and skins, and restore the saved appearance and sorting.")
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(replace, { replace = it })
                        Text("Replace all")
                    }
                }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    selected = null
                    run {
                        val skipped = vm.backup.restore(uri, replace)
                        if (skipped.isEmpty()) "Backup restored" else "Skipped damaged sections — ${skipped.joinToString()}"
                    }
                }) { Text(if (replace) "Replace" else "Merge") }
            })
    }
}
