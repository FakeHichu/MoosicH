package com.moosich.player.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.app.AppViewModel
import com.moosich.player.repository.SkinRule

@Composable
internal fun SkinSwitchingControls(vm: AppViewModel) {
    val selection by vm.skins.skinSelection.collectAsStateWithLifecycle(null)
    val current = selection ?: return
    var expanded by remember { mutableStateOf(false) }
    val status = when {
        current.paused -> "Paused"
        current.applied != null -> current.applied.name
        current.targets.isEmpty() -> "Off"
        else -> "Manual"
    }
    Action("Automatic skins", "$status · ${current.skin.name}") { expanded = !expanded }
    if (!expanded) return
    val custom by remember(vm) { vm.skins.observeCustomSkins() }.collectAsStateWithLifecycle(emptyList())
    val options = vm.skins.getBuiltInPresets() + custom
    Column {
        Text("Headphones take priority over local time. Bluetooth speakers may also count. " +
            "Applying a skin manually pauses all rules until you resume them here.",
            style = MaterialTheme.typography.bodySmall)
        if (current.targets.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Enable rules", Modifier.weight(1f))
                Switch(!current.paused, { enabled -> vm.perform { vm.skins.pauseSkinRules(!enabled) } })
            }
        }
        SkinRule.entries.forEach { rule ->
            val label = when (rule) {
                SkinRule.Day -> "Day · 07:00–19:00"
                SkinRule.Night -> "Night · 19:00–07:00"
                SkinRule.Headphones -> "Headphones connected"
            }
            var open by remember { mutableStateOf(false) }
            fun choose(id: String?) {
                open = false
                vm.perform { vm.skins.setSkinTarget(rule, id) }
            }
            Box {
                Action(label, options.find { it.id == current.targets[rule] }?.name ?: "Off") { open = true }
                DropdownMenu(open, { open = false }) {
                    DropdownMenuItem(text = { Text("Off") }, onClick = { choose(null) })
                    options.forEach { skin ->
                        DropdownMenuItem(text = { Text(skin.name) }, onClick = { choose(skin.id) })
                    }
                }
            }
        }
    }
}
