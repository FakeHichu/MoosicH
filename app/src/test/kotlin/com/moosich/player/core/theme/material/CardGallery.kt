package com.moosich.player.core.theme.material

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.*
import com.moosich.player.core.theme.ink
import com.moosich.player.core.theme.resonanceBackground

@Composable
internal fun CardFamily(scene: Scene, records: List<Record>) = Study(scene, "Music cards") {
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        Column(Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Featured", style = MaterialTheme.typography.titleMedium)
            ResonanceHeroCard("Soft Meridian", "Mira Solen", style = scene.card(CardTreatment.GLASS),
                progress = .39f, artwork = scene.coverSlot(), onClick = {}, action = { surface ->
                    ResonanceButton("Resume", {}, style = surface.controls(IconEmphasis.PRIMARY, scene),
                        leadingIcon = Icons.Rounded.PlayArrow)
                })
            Text("Track", style = MaterialTheme.typography.titleMedium)
            RecordRow(records[3], scene, playing = true)
            Text("Shortcut", style = MaterialTheme.typography.titleMedium)
            Shortcut("Favorites", Icons.Rounded.FavoriteBorder, scene)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Album", style = MaterialTheme.typography.titleMedium)
                    val album = records[0]
                    ResonanceAlbumCard(album.title, album.artist, style = scene.card(CardTreatment.UNCONTAINED),
                        onClick = {}, artwork = album.cover.coverSlot(), action = { surface ->
                            ResonanceIconToggleButton(Icons.Rounded.FavoriteBorder, Icons.Rounded.Favorite,
                                "Favorite", false, {}, style = surface.controls(IconEmphasis.GHOST, scene))
                        })
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Playlist", style = MaterialTheme.typography.titleMedium)
                    PlaylistTile(records[2], scene)
                }
            }
            Text("Artist", style = MaterialTheme.typography.titleMedium)
            ArtistTile(records[1], scene, Modifier.width(174.dp))
        }
    }
}

@Composable
internal fun CardEnvironments(
    dark: Scene, light: Scene, oled: Scene, amber: Scene, mono: Scene, missing: Scene
) = Study(dark, "Card appearances") {
    val scenes = listOf("Violet" to dark, "Amber" to amber, "Cream" to light,
        "OLED" to oled, "Monochrome" to mono, "Missing artwork" to missing)
    val titles = listOf("Soft Meridian", "Apricot Skies", "Soft Meridian", "Quiet Satellites",
        "Paper Signals", "Off the Air")
    val artists = listOf("Mira Solen", "Lio March", "Mira Solen", "Mira Solen", "Asha Vel", "Live session")
    for ((row, entries) in scenes.chunked(3).withIndex()) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            for ((column, entry) in entries.withIndex()) {
                val (label, scene) = entry
                MaterialTheme(scene.theme) {
                    Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(22.dp))
                        .resonanceBackground(scene.field.uniform).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val index = row * 3 + column
                        Text(label, style = MaterialTheme.typography.titleSmall, color = scene.field.base.ink())
                        Box(Modifier.fillMaxWidth().resonanceBackground(scene.field)) {
                            ResonanceAlbumCard(titles[index], artists[index],
                                Modifier.widthIn(max = 175.dp).align(Alignment.Center),
                                style = scene.card(if (row == 1) CardTreatment.OPAQUE else CardTreatment.GLASS, scene.field),
                                onClick = {}, artwork = scene.coverSlot())
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
internal fun CardTypography(scene: Scene, records: List<Record>) = Study(scene, "Responsive metadata") {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
        for ((index, scale) in listOf(1.4f, 2f).withIndex()) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(if (index == 0) "140% · 296 dp" else "200% · 296 dp · RTL", style = MaterialTheme.typography.titleMedium)
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale),
                    LocalLayoutDirection provides if (index == 0) LayoutDirection.Ltr else LayoutDirection.Rtl) {
                    val style = scene.card(CardTreatment.UNCONTAINED)
                    ResonanceTrackRow(
                        "Far Beyond the Blue Horizon and Back Again",
                        "The Quiet Satellites Ensemble featuring Mira Solen",
                        style = scene.card(CardTreatment.TONAL), duration = "4:18", playingLabel = "Playing",
                        onClick = {}, artwork = records[0].cover.coverSlot(), action = { surface ->
                            ResonanceIconButton(Icons.Rounded.MoreHoriz, "More options", {},
                                style = surface.controls(IconEmphasis.GHOST, scene))
                        })
                    ResonanceTrackRow("நிலவொளி", "Mira Solen · இனிய இரவு", style = style,
                        duration = "3:17", onClick = {}, action = { surface ->
                            ResonanceIconButton(Icons.Rounded.MoreHoriz, "More options", {},
                                style = surface.controls(IconEmphasis.GHOST, scene))
                        })
                    ResonanceAlbumCard("என் பாடல்கள்", "Quiet songs · தமிழில்",
                        Modifier.width(182.dp), scene.card(CardTreatment.GLASS),
                        onClick = {}, artwork = records[4].cover.coverSlot())
                }
            }
        }
    }
}
