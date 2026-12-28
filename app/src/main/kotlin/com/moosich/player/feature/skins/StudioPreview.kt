package com.moosich.player.feature.skins

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moosich.player.core.Dimensions as D
import com.moosich.player.model.*

@Composable
internal fun StudioPreview(
    skin: SkinConfig, original: SkinConfig?,
    preview: @Composable (SkinConfig, String) -> Unit, onClose: () -> Unit
) {
    var comparing by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf("Player") }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back from preview") }
                    Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically) {
                        listOf("Player", "Mini", "Queue").forEach { target ->
                            TextButton(onClick = { page = target }, modifier = Modifier.semantics { selected = page == target }) {
                                Text(target, color = if (page == target) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (original != null) {
                        FilterChip(comparing, { comparing = !comparing },
                            label = { Text(if (comparing) "Original ✓" else "Compare") })
                    }
                }
                Box(Modifier.fillMaxWidth().weight(1f)) {
                    preview(if (comparing && original != null) original else skin, page)
                }
            }
        }
    }
}

@Composable
internal fun PlayerThumbnail(skin: SkinConfig, preview: @Composable (SkinConfig, String) -> Unit, open: () -> Unit) {
    // Measure at phone size to preserve player breakpoints before scaling the rendered layer.
    Layout(content = { Box { preview(skin, "Player") } },
        modifier = Modifier.fillMaxSize().clipToBounds().clearAndSetSemantics {}) { children, constraints ->
        val w = (D.readingWidth / 2 + D.target).roundToPx()
        val h = (D.readingWidth + D.target).roundToPx()
        val factor = minOf(constraints.maxWidth.toFloat() / w, constraints.maxHeight.toFloat() / h)
        val child = children.single().measure(Constraints.fixed(w, h))
        layout(constraints.maxWidth, constraints.maxHeight) {
            child.placeWithLayer(((constraints.maxWidth - w * factor) / 2).toInt(), 0) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = factor
                scaleY = factor
            }
        }
    }
    Box(Modifier.fillMaxSize().clickable(onClickLabel = "Open player preview", onClick = open)
        .semantics { contentDescription = "Player preview" })
}

@Composable
internal fun PaletteStrip(skin: SkinConfig) {
    Row(Modifier.fillMaxWidth().padding(vertical = D.gap).height(D.gap)) {
        PaletteRole.entries.forEach { role ->
            Box(Modifier.weight(1f).fillMaxHeight().background(Color(skin.color(role))))
        }
    }
}
