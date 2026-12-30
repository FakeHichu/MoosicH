package com.moosich.player.core.theme.material

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moosich.player.core.Dimensions
import com.moosich.player.core.theme.*

internal data class Record(val title: String, val artist: String, val cover: Scene, val duration: String)

internal fun browsingRecords(covers: List<Scene>) = listOf(
    Record("Blue Hours", "Noor Iven", covers[2], "3:48"),
    Record("Wild Fern", "Sera Vale", covers[3], "4:11"),
    Record("Apricot Skies", "Lio March", covers[1], "3:27"),
    Record("Paper Signals", "Asha Vel", covers[5], "5:06"),
    Record("A Room for Echoes", "The Field Tapes", covers[4], "4:32"),
    Record("After the Sunset", "Ira North", covers[0], "3:56"),
    Record("Night Bus Home", "Kavi Ell", covers[6], "4:03"),
    Record("Off the Air", "Open Window Session", covers[7], "3:10")
)

internal fun Scene.card(treatment: CardTreatment, area: Atmosphere = field.uniform): CardStyle {
    val material = control(IconEmphasis.GLASS, area = area)
    return CardStyle(treatment, material.variant, material.decision, material.backing, material.ambient)
}

internal fun Scene.coverSlot(): (@Composable () -> Unit)? = art?.let { bitmap ->
    { Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
}

internal fun ResolvedFrost.controls(kind: IconEmphasis, scene: Scene) =
    scene.control(kind).copy(backing = predictedSurface)

@Composable
private fun BrowseFrame(scene: Scene, content: @Composable () -> Unit) {
    MaterialTheme(scene.theme) {
        CompositionLocalProvider(LocalContentColor provides scene.field.base.ink()) {
            Box(Modifier.fillMaxSize().resonanceBackground(scene.field.uniform), contentAlignment = Alignment.TopCenter) {
                content()
            }
        }
    }
}

@Composable
private fun BrowseHeader(title: String, scene: Scene, settings: Boolean) {
    Row(Modifier.fillMaxWidth().padding(start = CardGeometry.standard, end = Dimensions.small),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold)
        val glass = scene.control(IconEmphasis.GLASS)
        ResonanceIconButton(Icons.Rounded.Search, "Search", {}, style = glass)
        if (settings) ResonanceIconButton(Icons.Rounded.Settings, "Settings", {}, style = scene.control(IconEmphasis.GHOST))
    }
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun FeaturedRecord(scene: Scene, modifier: Modifier = Modifier) {
    // The atmosphere belongs to this artwork region only. The card resolves a solid face above it.
    Box(modifier.fillMaxWidth().resonanceBackground(scene.field).padding(horizontal = Dimensions.edge)) {
        ResonanceHeroCard("Soft Meridian", "Mira Solen",
            style = scene.card(CardTreatment.GLASS, scene.field), progress = 102f / 258,
            onClick = {}, artwork = scene.coverSlot(), action = { surface ->
                ResonanceButton("Resume", {}, style = surface.controls(IconEmphasis.PRIMARY, scene),
                    leadingIcon = Icons.Rounded.PlayArrow)
            })
    }
}

@Composable
private fun AlbumShelf(scene: Scene, albums: List<Record>) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 550.dp) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(Dimensions.inset)) {
            for (row in albums.chunked(columns)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimensions.inset)) {
                    for (album in row) {
                        key(album.title) {
                            ResonanceAlbumCard(album.title, album.artist, Modifier.weight(1f),
                                scene.card(CardTreatment.UNCONTAINED), onClick = {}, artwork = album.cover.coverSlot())
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
internal fun Shortcut(
    title: String, icon: ImageVector, scene: Scene, modifier: Modifier = Modifier
) {
    ResonanceCard(modifier, scene.card(CardTreatment.TONAL), onClick = {}) { surface ->
        Row(Modifier.fillMaxWidth().padding(CardGeometry.compact),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimensions.gap)) {
            Icon(icon, null, Modifier.size(20.dp), tint = surface.primaryText)
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = surface.primaryText)
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(16.dp), tint = surface.secondaryText)
        }
    }
}

@Composable
internal fun RecordRow(record: Record, scene: Scene, playing: Boolean = false, favorite: Boolean = false) {
    ResonanceTrackRow(record.title, record.artist,
        style = scene.card(if (playing) CardTreatment.TONAL else CardTreatment.UNCONTAINED),
        duration = record.duration, playingLabel = if (playing) "Playing" else null, onClick = {},
        artwork = record.cover.coverSlot(), action = { surface ->
            val style = surface.controls(IconEmphasis.GHOST, scene)
            if (favorite) {
                var checked by remember { mutableStateOf(true) }
                ResonanceIconToggleButton(Icons.Rounded.FavoriteBorder, Icons.Rounded.Favorite, "Favorite",
                    checked, { checked = it }, style = style, size = IconButtonSize.COMPACT)
            } else {
                ResonanceIconButton(Icons.Rounded.MoreHoriz, "More", {}, style = style, size = IconButtonSize.COMPACT)
            }
        })
}

@Composable
internal fun HomeSpecimen(
    scene: Scene, records: List<Record>, state: LazyListState, editorial: Boolean = false,
    bottomContentPadding: Dp = 76.dp
) =
    BrowseFrame(scene) {
        Column(Modifier.widthIn(max = 780.dp).fillMaxWidth()) {
            BrowseHeader("MoosicH", scene, settings = true)
            LazyColumn(Modifier.widthIn(max = 780.dp).fillMaxWidth().testTag("home-scroll"), state = state,
                contentPadding = PaddingValues(top = Dimensions.gap, bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(Dimensions.inset)) {
                item("hero") {
                    Column(verticalArrangement = Arrangement.spacedBy(CardGeometry.compact)) {
                        SectionTitle("Continue listening", Modifier.padding(horizontal = Dimensions.edge))
                        if (editorial) {
                            ResonanceHeroCard("Soft Meridian", "Mira Solen",
                                Modifier.padding(horizontal = Dimensions.edge), scene.card(CardTreatment.UNCONTAINED),
                                onClick = {}, artwork = scene.coverSlot(), action = { surface ->
                                    ResonanceButton("Resume", {}, style = surface.controls(IconEmphasis.PRIMARY, scene),
                                        leadingIcon = Icons.Rounded.PlayArrow)
                                })
                        } else FeaturedRecord(scene)
                    }
                }
                item("history") {
                    Column(Modifier.padding(horizontal = Dimensions.edge), verticalArrangement = Arrangement.spacedBy(Dimensions.gap)) {
                        SectionTitle("Recently played")
                        AlbumShelf(scene, records.take(2))
                    }
                }
                item("collections") {
                    Row(Modifier.padding(horizontal = Dimensions.edge), horizontalArrangement = Arrangement.spacedBy(Dimensions.gap)) {
                        Shortcut("Favorites", Icons.Rounded.FavoriteBorder, scene, Modifier.weight(1f))
                        Shortcut("Playlists", Icons.AutoMirrored.Rounded.QueueMusic, scene, Modifier.weight(1f))
                    }
                }
                item("added-heading") {
                    SectionTitle("Recently added", Modifier.padding(horizontal = Dimensions.edge))
                }
                items(records.drop(2), key = { it.title }) { track ->
                    Box(Modifier.padding(horizontal = Dimensions.edge)) { RecordRow(track, scene) }
                }
            }
        }
    }

@Composable
internal fun LibrarySpecimen(
    scene: Scene, records: List<Record>, state: LazyListState = rememberLazyListState(),
    bottomContentPadding: Dp = 70.dp
) =
    BrowseFrame(scene) {
        LazyColumn(Modifier.widthIn(max = 780.dp).fillMaxWidth().testTag("library-scroll"), state = state,
            contentPadding = PaddingValues(top = Dimensions.gap, bottom = bottomContentPadding)) {
            item("header") { BrowseHeader("Library", scene, settings = false) }
            item("categories") {
                Row(Modifier.padding(start = Dimensions.edge, top = Dimensions.small, bottom = Dimensions.inset),
                    horizontalArrangement = Arrangement.spacedBy(Dimensions.gap)) {
                    FilterChip(true, {}, { Text("Tracks") })
                    FilterChip(false, {}, { Text("Albums") })
                    FilterChip(false, {}, { Text("Artists") })
                }
            }
            items(records.take(6), key = { it.title }) { track ->
                Column(Modifier.padding(horizontal = Dimensions.edge)) {
                    RecordRow(track, scene, playing = track == records[0], favorite = track == records[1])
                    HorizontalDivider(color = scene.field.base.ink().copy(alpha = .11f))
                }
            }
            item("albums") {
                Column(Modifier.padding(horizontal = Dimensions.edge).padding(top = CardGeometry.section),
                    verticalArrangement = Arrangement.spacedBy(Dimensions.gap)) {
                    SectionTitle("Albums")
                    AlbumShelf(scene, records.take(2))
                }
            }
        }
    }

@Composable
internal fun PlaylistTile(record: Record, scene: Scene, modifier: Modifier = Modifier) {
    ResonanceAlbumCard("After Hours", "12 tracks", modifier, scene.card(CardTreatment.TONAL),
        metadata = "Playlist", onClick = {}, artwork = record.cover.coverSlot(), action = { surface ->
            ResonanceIconButton(Icons.Rounded.MoreHoriz, "Playlist options", {},
                style = surface.controls(IconEmphasis.GHOST, scene))
        })
}

@Composable
internal fun ArtistTile(record: Record, scene: Scene, modifier: Modifier = Modifier) {
    ResonanceCard(modifier, scene.card(CardTreatment.UNCONTAINED), onClick = {}) { surface ->
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimensions.gap)) {
            val crop = Modifier.fillMaxWidth(.78f).aspectRatio(1f).clip(CircleShape)
            val portrait = requireNotNull(record.cover.art)
            Image(portrait, null, crop, contentScale = ContentScale.Crop)
            Text(record.artist, style = MaterialTheme.typography.titleMedium, color = surface.primaryText)
            Text("Artist", style = MaterialTheme.typography.bodyMedium, color = surface.secondaryText)
        }
    }
}
