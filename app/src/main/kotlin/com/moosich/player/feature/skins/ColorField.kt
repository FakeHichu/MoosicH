package com.moosich.player.feature.skins

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.moosich.player.core.Dimensions as D
import kotlin.math.roundToInt

@Composable
internal fun ColorField(label: String, color: Long, locked: Boolean, toggleLock: () -> Unit,
                        update: (Long) -> Unit) {
    var selecting by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = D.target).clickable { selecting = true },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(D.gap)) {
        Box(Modifier.size(D.margin).background(Color(color)).border(D.fine / 2, MaterialTheme.colorScheme.outline))
        Text(label, Modifier.weight(1f))
        Text("#" + color.toString(16).takeLast(6).uppercase())
        IconToggleButton(checked = locked, onCheckedChange = { toggleLock() }) {
            Icon(if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                if (locked) "Unlock $label" else "Lock $label")
        }
    }
    if (selecting) {
        var hex by rememberSaveable { mutableStateOf(color.toString(16).takeLast(6).uppercase()) }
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
                        Text("$channel  ${(old shr shift) and 255}")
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
