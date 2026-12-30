package com.moosich.player.feature.library

import com.moosich.player.core.Dimensions as Rhythm
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import com.moosich.player.core.theme.*
import com.moosich.player.core.theme.material.*
import com.moosich.player.repository.Category
import com.moosich.player.repository.group
import com.moosich.player.repository.groupKey
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import com.moosich.player.repository.HomeSection
import com.moosich.player.repository.LibraryOptions
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.core.Artwork
import com.moosich.player.model.Track
import com.moosich.player.repository.PlaybackRepository

@Composable
internal fun SectionHeading(title: String, count: Int? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = Rhythm.edge).padding(top = Rhythm.edge, bottom = Rhythm.space),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
        if (count != null) Text(count.toString(), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LeadRecord(
    player: PlaybackRepository, tracks: List<Track>, openPlayer: () -> Unit,
    field: Atmosphere, style: DockStyle
) {
    val playback = player.state.collectAsStateWithLifecycle()
    val current by remember(playback) { derivedStateOf { playback.value.currentTrack } }
    val playingOrBuffering by remember(playback) {
        derivedStateOf { playback.value.isPlaying || playback.value.buffering }
    }
    val record = current ?: tracks.firstOrNull() ?: return
    val actionLabel = when {
        current == null -> "Listen"
        playingOrBuffering -> "Now playing"
        else -> "Resume"
    }
    fun resumeOrStart() {
        val active = player.state.value
        if (active.currentTrack?.mediaUri != record.mediaUri) {
            val index = tracks.indexOfFirst { it.mediaUri == record.mediaUri }
            if (index >= 0) player.playQueue(tracks, index)
            else player.playQueue(listOf(record), 0)
        } else if (!active.isPlaying && !active.buffering) player.resume()
        openPlayer()
    }
    val geometry = LocalSkin.current.artShape
    Column(verticalArrangement = Arrangement.spacedBy(Rhythm.gap)) {
        SectionHeading(if (current == null) "From your library" else "Continue listening")
        Box(Modifier.fillMaxWidth().resonanceBackground(field).padding(horizontal = Rhythm.edge)) {
            ResonanceHeroCard(record.title, record.artist ?: "Unknown artist",
                Modifier.widthIn(max = Rhythm.readingWidth).align(Alignment.Center),
                style = CardStyle(CardTreatment.GLASS, decision = style.decision.copy(
                    forceOpaque = style.decision.forceOpaque || field.reliability != BackgroundReliability.KNOWN_UNIFORM),
                    backing = if (field.reliability == BackgroundReliability.KNOWN_UNIFORM) field.base else Color.Unspecified,
                    ambient = field.materialTint),
                onClick = ::resumeOrStart,
                artwork = { Artwork(record, Modifier.fillMaxSize().clip(geometry)) },
                action = { face ->
                    ResonanceButton(actionLabel, ::resumeOrStart,
                        style = ControlStyle(IconEmphasis.PRIMARY, backing = face.predictedSurface, accent = style.accent),
                        leadingIcon = if (playingOrBuffering) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow)
                })
        }
    }
}

private val HomeSection.collection get() = when (this) {
    HomeSection.Recent -> Smart.Recent
    HomeSection.Added -> Smart.Added
    HomeSection.Favorites -> Smart.Favorites
    HomeSection.Frequent -> Smart.Frequent
    HomeSection.Lead, HomeSection.Playlists -> null
}

@Composable
private fun HomeEditor(options: LibraryOptions, vm: LibraryViewModel) {
    var editing by rememberSaveable { mutableStateOf(false) }
    TextButton({ editing = !editing }) { Text(if (editing) "Done" else "Edit Home") }
    if (!editing) return
    options.homeOrder.forEachIndexed { index, section ->
        key(section) {
            val label = when (section) {
                HomeSection.Lead -> "Featured song"
                HomeSection.Playlists -> "Your playlists"
                else -> requireNotNull(section.collection).label
            }
            val shown = section !in options.hiddenHome
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).toggleable(shown, role = Role.Checkbox) {
                    vm.options { it.toggleHome(section) }
                }.padding(vertical = Rhythm.space), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(shown, null)
                    Text(label, Modifier.padding(start = Rhythm.space))
                }
                IconButton({ vm.options { it.moveHome(section, -1) } }, enabled = index > 0) {
                    Icon(Icons.Rounded.ArrowUpward, "Move $label up")
                }
                IconButton({ vm.options { it.moveHome(section, 1) } }, enabled = index < options.homeOrder.lastIndex) {
                    Icon(Icons.Rounded.ArrowDownward, "Move $label down")
                }
            }
        }
    }
    TextButton({ vm.options { it.resetHome() } }) { Text("Restore default sections") }
}

internal fun LazyListScope.home(
    state: LibraryUiState, player: PlaybackRepository, openPlayer: () -> Unit,
    openLibrary: () -> Unit, openSettings: () -> Unit, select: (BrowseQuery) -> Unit, vm: LibraryViewModel,
    requestPermission: () -> Unit, hasPermission: Boolean, addFolder: () -> Unit, busy: Boolean,
    atmosphere: Atmosphere?, style: DockStyle?, addToPlaylist: (Track) -> Unit
) {
    item("home-header") {
        val colors = MaterialTheme.colorScheme
        val backing = atmosphere?.base ?: colors.background
        val controls = ControlStyle(IconEmphasis.GHOST, RenderDecision(RenderTier.LITE, false), backing)
        Row(Modifier.fillMaxWidth().padding(start = Rhythm.edge, end = Rhythm.gap, top = Rhythm.gap),
            verticalAlignment = Alignment.CenterVertically) {
            Text("MoosicH", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold, color = adjust(colors.onBackground, backing.ink()) { contrast(it, backing) >= 4.5f })
            ResonanceIconButton(Icons.Rounded.LibraryMusic, "Open library", openLibrary, style = controls)
            ResonanceIconButton(Icons.Rounded.Settings, "Open settings", openSettings, style = controls)
        }
    }
    if (!hasPermission || (!busy && state.tracks.isEmpty())) item("home-add-music") {
        Column(Modifier.padding(Rhythm.edge), verticalArrangement = Arrangement.spacedBy(Rhythm.gap)) {
            Text(if (state.tracks.isEmpty()) "Find your music" else "Add more music",
                style = MaterialTheme.typography.headlineSmall)
            Text(if (!hasPermission) "Choose a folder or allow access to audio on this device."
                else "Choose a folder with music to start listening.")
            ResonanceButton("Choose folder", addFolder, leadingIcon = Icons.Rounded.FolderOpen)
            if (!hasPermission) ResonanceButton("Audio access", requestPermission,
                style = ControlStyle(IconEmphasis.TONAL))
        }
    }
    fun plain(field: Atmosphere, dock: DockStyle) = CardStyle(CardTreatment.UNCONTAINED,
        variant = MaterialVariant.MATTE, decision = dock.decision, backing = field.base)
    for (section in state.options.homeOrder) {
        if (section in state.options.hiddenHome) continue
        when (section) {
            HomeSection.Lead -> if (state.tracks.isNotEmpty()) item("home-lead") {
                val colors = MaterialTheme.colorScheme
                val field = atmosphere ?: Atmosphere(colors.background, null, null, null)
                val dock = style ?: DockStyle()
                val latest = state.collections[Smart.Added].orEmpty()
                LeadRecord(player, latest.ifEmpty { state.tracks }, openPlayer, field, dock)
            }
            HomeSection.Playlists -> {
                if (state.playlists.isNotEmpty()) item("home-playlists") { SectionHeading("Your playlists") }
                items(state.playlists.take(4), key = { "home-playlist-${it.id}" }) { list ->
                    val field = atmosphere ?: Atmosphere(MaterialTheme.colorScheme.background, null, null, null)
                    val cover = list.trackUris.firstNotNullOfOrNull(state.byUri::get)
                    ResonanceTrackRow(list.name, count(list.trackUris.size), Modifier.padding(horizontal = Rhythm.edge),
                        style = plain(field, style ?: DockStyle()), onClick = { select(BrowseQuery(playlist = list.id)) },
                        artwork = cover?.let { { Artwork(it, Modifier.fillMaxSize()) } })
                }
            }
            else -> {
                val key = requireNotNull(section.collection)
                val tracks = state.collections[key].orEmpty()
                if (tracks.isNotEmpty()) item("home-section-${key.name}") {
                    Row(Modifier.fillMaxWidth().padding(start = Rhythm.edge, end = Rhythm.gap, top = Rhythm.space),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(key.label, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold)
                        TextButton({ select(BrowseQuery(smart = key)) }) { Text("See all") }
                    }
                }
                items(tracks.take(3), key = { "home-${key.name}-${it.mediaUri}" }) { track ->
                    val field = atmosphere ?: Atmosphere(MaterialTheme.colorScheme.background, null, null, null)
                    val favorite = track.mediaUri in state.favorites
                    ResonanceTrackRow(track.title, track.artist ?: "Unknown artist",
                        Modifier.padding(horizontal = Rhythm.edge), style = plain(field, style ?: DockStyle()),
                        duration = duration(track), onClick = {
                            player.playQueue(tracks, tracks.indexOf(track))
                            openPlayer()
                        }, artwork = { Artwork(track, Modifier.fillMaxSize()) }, action = {
                            Menu("Options for ${track.title}") {
                                entry(if (favorite) "Remove from favourites" else "Add to favourites") {
                                    vm.perform {
                                        if (favorite) vm.collection.removeFavorite(track.mediaUri)
                                        else vm.collection.addFavorite(track)
                                    }
                                }
                                entry("Play next") { player.enqueue(listOf(track), true) }
                                entry("Add to queue") { player.addToQueue(track) }
                                entry("Add to playlist") { addToPlaylist(track) }
                            }
                        })
                }
            }
        }
        if (section == HomeSection.Lead && HomeSection.Added !in state.options.hiddenHome && state.tracks.any { !it.album.isNullOrBlank() }) {
            item("home-albums") {
                val albums = remember(state.tracks) {
                    state.tracks.filterNot { it.album.isNullOrBlank() }.distinctBy { it.groupKey(Category.Albums) }.take(12)
                }
                val field = atmosphere ?: Atmosphere(MaterialTheme.colorScheme.background, null, null, null)
                SectionHeading("Albums")
                LazyRow(Modifier.testTag("home-album-shelf"), contentPadding = PaddingValues(horizontal = Rhythm.edge),
                    horizontalArrangement = Arrangement.spacedBy(Rhythm.space)) {
                    items(albums, key = { it.groupKey(Category.Albums) }) { track ->
                        ResonanceAlbumCard(track.group(Category.Albums), track.albumArtist ?: track.artist,
                            Modifier.width(Rhythm.tile), style = plain(field, style ?: DockStyle()),
                            onClick = { select(BrowseQuery(category = Category.Albums, group = track.groupKey(Category.Albums))) },
                            artwork = { Artwork(track, Modifier.fillMaxSize().clip(LocalSkin.current.artShape)) })
                    }
                }
            }
        }
    }
    item("home-footer") {
        Column(Modifier.fillMaxWidth().padding(horizontal = Rhythm.edge)) {
            TextButton(openLibrary, Modifier.fillMaxWidth()) { Text("Browse library") }
            HomeEditor(state.options, vm)
        }
    }
}
