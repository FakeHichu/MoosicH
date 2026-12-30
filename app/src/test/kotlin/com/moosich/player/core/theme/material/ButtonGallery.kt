package com.moosich.player.core.theme.material

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.*
import com.moosich.player.core.theme.material.IconEmphasis.*

private val kinds = listOf(PRIMARY, GLASS, TONAL, GHOST)
private val Enum<*>.title get() = name.lowercase().replaceFirstChar { it.uppercaseChar() }

@Composable
private fun ColumnScope.Comparison(label: String, cells: Int, content: @Composable (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(86.dp), style = MaterialTheme.typography.titleSmall)
        repeat(cells) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { content(it) }
        }
    }
}

@Composable
internal fun ButtonFamily(scene: Scene) = Study(scene, "Labeled actions") {
    Comparison("", 3) { Text(ButtonSize.entries[it].title) }
    kinds.forEach { kind ->
        Comparison(kind.title, 3) {
            val size = ButtonSize.entries[it]
            val style = scene.control(kind)
            when (kind) {
                PRIMARY -> ResonanceButton("Play album", {}, style = style, size = size, leadingIcon = Icons.Rounded.PlayArrow)
                GLASS -> ResonanceButton("Customize", {}, style = style, size = size,
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward)
                TONAL -> ResonanceButton("Shuffle", {}, style = style, size = size, leadingIcon = Icons.Rounded.Shuffle)
                GHOST -> ResonanceButton("Cancel", {}, style = style, size = size)
            }
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 20.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        ResonanceButton("Delete playlist", {}, style = scene.control(TONAL).copy(accent = scene.theme.error),
            leadingIcon = Icons.Rounded.DeleteOutline)
        ResonanceButton("My collection", {}, Modifier.weight(1f), scene.control(GLASS),
            leadingIcon = Icons.Rounded.LibraryMusic, trailingIcon = Icons.Rounded.ExpandMore)
    }
    Spacer(Modifier.height(16.dp))
    ResonanceButton("Save changes", {}, Modifier.fillMaxWidth(), scene.control(PRIMARY))
}

@Composable
internal fun ButtonStates(scene: Scene, sources: List<MutableInteractionSource>) = Study(scene, "Interaction states") {
    val labels = listOf("Resting", "Pressed", "Focused", "Disabled", "Loading")
    Comparison("", 5) { Text(labels[it], style = MaterialTheme.typography.titleSmall) }
    kinds.forEachIndexed { row, kind ->
        Comparison(kind.title, 5) { column ->
            ResonanceButton(if (kind == GHOST) "Save" else "Play", {}, style = scene.control(kind),
                leadingIcon = if (kind == GHOST) null else Icons.Rounded.PlayArrow,
                enabled = column != 3, loading = column == 4, interactionSource = sources[row * 5 + column])
        }
    }
}

@Composable
internal fun ButtonTypography(scene: Scene) = Study(scene, "Adaptive typography") {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        for (scale in listOf(1f, 1.4f, 2f)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text("${(scale * 100).toInt()}%    /    260 dp", style = MaterialTheme.typography.titleMedium)
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale)) {
                    val width = Modifier.fillMaxWidth()
                    ResonanceButton("Play album", {}, width, scene.control(PRIMARY), leadingIcon = Icons.Rounded.PlayArrow)
                    ResonanceButton("Restore original appearance", {}, width, scene.control(GLASS))
                    ResonanceButton("இசையை இயக்கு", {}, width, scene.control(TONAL), leadingIcon = Icons.Rounded.PlayArrow)
                    ResonanceButton("புதிய பட்டியல்", {}, width, scene.control(GLASS))
                    ResonanceButton("My பாடல்கள்", {}, width, scene.control(TONAL))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        ResonanceButton("Details", {}, width, scene.control(GLASS),
                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward)
                    }
                }
            }
        }
    }
}
