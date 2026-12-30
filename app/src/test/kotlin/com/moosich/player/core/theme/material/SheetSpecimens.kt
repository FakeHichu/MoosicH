package com.moosich.player.core.theme.material

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.moosich.player.core.Dimensions
import com.moosich.player.core.theme.resonanceBackground
import kotlin.math.roundToInt

internal val trackSheetLabels = SheetLabels("Track actions", "Close track actions")
internal val playlistSheetLabels = SheetLabels("Add to playlist", "Close playlist picker")
internal val studioSheetLabels = SheetLabels("Artwork options", "Close artwork options")
internal val playlistNames = listOf("After Hours", "Blue Room", "Slow Mornings", "Open Roads",
    "Paper Lanterns", "Quiet Weather", "First Light", "Sunday Records", "Last Train", "Night Garden",
    "North Window", "Small Hours", "Deep Water", "Side B", "Long Weekends", "Soft Focus", "Sunroom", "Field Notes")

internal fun Scene.sheetStyle(
    variant: MaterialVariant = MaterialVariant.FROST, opaque: Boolean = false
): SheetStyle {
    val control = control(IconEmphasis.GLASS, variant, field.uniform, opaque)
    return SheetStyle(variant, control.decision, control.backing, control.ambient)
}

@Composable
internal fun TrackSheetHeader(scene: Scene, surface: ResolvedFrost) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MusicCardArtwork(Modifier.size(52.dp), CardGeometry.trackArt, scene.coverSlot())
        Column {
            ResonanceSheetTitle("Soft Meridian")
            Text("Mira Solen", style = MaterialTheme.typography.bodyMedium, color = surface.secondaryText)
        }
    }
}

@Composable
internal fun TrackSheetBody(surface: ResolvedFrost, onAction: (String) -> Unit = {}) {
    val actions = listOf("Add to favorites" to Icons.Rounded.FavoriteBorder, "Play next" to Icons.Rounded.SkipNext,
        "Add to queue" to Icons.AutoMirrored.Rounded.QueueMusic, "Add to playlist" to Icons.AutoMirrored.Rounded.PlaylistAdd,
        "Go to album" to Icons.Rounded.Album, "Track information" to Icons.Rounded.Info)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(top = Dimensions.gap)) {
        for ((label, icon) in actions) ResonanceSheetAction(label, icon, surface, { onAction(label) })
    }
}

@Composable
internal fun PlaylistSheetBody(
    surface: ResolvedFrost, covers: List<Record>, query: String, onQuery: (String) -> Unit,
    onSelect: (String) -> Unit, onCreate: () -> Unit, accent: Color
) {
    val filtered = remember(query) { playlistNames.withIndex().filter { it.value.contains(query.trim(), ignoreCase = true) } }
    LazyColumn(Modifier.fillMaxWidth().testTag("playlist-results"),
        contentPadding = PaddingValues(bottom = Dimensions.gap)) {
        item("search") {
            OutlinedTextField(query, onQuery, Modifier.fillMaxWidth().padding(vertical = Dimensions.gap),
                singleLine = true, label = { Text("Search playlists") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = surface.secondaryText) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = surface.primaryText, unfocusedTextColor = surface.primaryText,
                    focusedLabelColor = surface.primaryText, unfocusedLabelColor = surface.secondaryText,
                    focusedBorderColor = surface.primaryText,
                    unfocusedBorderColor = surface.secondaryText.copy(alpha = .65f),
                    cursorColor = surface.primaryText
                ))
        }
        item("create") {
            ResonanceButton("Create new playlist", onCreate, Modifier.fillMaxWidth().padding(bottom = Dimensions.gap),
                style = surface.sheetControl(IconEmphasis.PRIMARY, accent), leadingIcon = Icons.Rounded.Add)
        }
        if (filtered.isEmpty()) item("empty") {
            Text("No matching playlists", Modifier.padding(vertical = 16.dp), color = surface.secondaryText)
        }
        itemsIndexed(filtered, key = { _, item -> item.value }) { _, item ->
            val style = CardStyle(CardTreatment.UNCONTAINED, backing = surface.predictedSurface,
                decision = RenderDecision(RenderTier.LITE, forceOpaque = false))
            ResonanceTrackRow(item.value, "${8 + item.index * 3} tracks", style = style,
                onClick = { onSelect(item.value) }, artwork = covers[item.index % covers.size].cover.coverSlot())
        }
    }
}

internal class ArtworkDraft {
    var size by mutableFloatStateOf(.8f)
    var corner by mutableFloatStateOf(.5f)
    var tinted by mutableStateOf(false)
    val dirty get() = size != .8f || corner != .5f || tinted
    fun reset() {
        size = .8f
        corner = .5f
        tinted = false
    }
}

@Composable
internal fun DraftPlayer(scene: Scene, draft: ArtworkDraft) {
    ControlsPlayer(scene, artwork = { sample, modifier ->
        Box(modifier.resonanceBackground(if (draft.tinted) sample.field else sample.field.uniform),
            contentAlignment = Alignment.Center) {
            Image(requireNotNull(sample.art), "Meridian sleeve",
                Modifier.fillMaxWidth(.47f + draft.size * .44f).aspectRatio(1f)
                    .clip(RoundedCornerShape((8 + draft.corner * 40).dp)), contentScale = ContentScale.Crop)
        }
    })
}

@Composable
internal fun StudioSheetHeader(surface: ResolvedFrost, draft: ArtworkDraft) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ResonanceSheetTitle("Artwork", Modifier.weight(1f))
        ResonanceButton("Reset", draft::reset, style = surface.sheetControl(IconEmphasis.GHOST),
            size = ButtonSize.COMPACT)
    }
}

@Composable
internal fun StudioSheetBody(surface: ResolvedFrost, draft: ArtworkDraft) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.gap)) {
            val scheme = MaterialTheme.colorScheme
            val colors = FilterChipDefaults.filterChipColors(
                labelColor = surface.primaryText,
                selectedContainerColor = surface.sheetControl(IconEmphasis.TONAL).resolve(scheme).fill,
                selectedLabelColor = surface.primaryText
            )
            FilterChip(!draft.tinted, { draft.tinted = false }, { Text("Original") }, colors = colors)
            FilterChip(draft.tinted, { draft.tinted = true }, { Text("Ambient") }, colors = colors)
        }
        EditArtworkSlider("Artwork size", draft.size, { draft.size = it }, surface)
        EditArtworkSlider("Corner radius", draft.corner, { draft.corner = it }, surface)
    }
}

@Composable
private fun EditArtworkSlider(label: String, value: Float, change: (Float) -> Unit, surface: ResolvedFrost) {
    val description = "${(value * 100).roundToInt()}%"
    Row(Modifier.fillMaxWidth().padding(top = Dimensions.gap), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Text(description, color = surface.secondaryText)
    }
    ResonanceSlider(value, change,
        Modifier.semantics { contentDescription = label }, appearance = surface.sheetControl(IconEmphasis.PRIMARY),
        valueDescription = description)
}

@Composable
internal fun SheetStill(
    scene: Scene,
    inset: WindowInsets = WindowInsets(0),
    backdrop: @Composable () -> Unit = { ControlsPlayer(scene) },
    sheet: @Composable () -> Unit
) {
    MaterialTheme(scene.theme) {
        Box(Modifier.fillMaxSize().background(scene.field.base)) {
            backdrop()
            Box(Modifier.fillMaxSize().background(SheetGeometry.scrim))
            Box(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(inset), contentAlignment = Alignment.BottomCenter) {
                sheet()
            }
        }
    }
}
