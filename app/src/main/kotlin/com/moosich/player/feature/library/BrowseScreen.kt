package com.moosich.player.feature.library

import com.moosich.player.core.Dimensions as Rhythm
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moosich.player.core.Artwork
import com.moosich.player.model.Playlist
import com.moosich.player.model.Track
import com.moosich.player.repository.*
import com.moosich.player.repository.Category

@Composable
fun BrowseScreen(
    section: String, library: LibraryRepository, collection: PlaylistRepository,
    player: PlaybackRepository, openPlayer: () -> Unit, openLibrary: () -> Unit,
    requestPermission: () -> Unit, hasPermission: Boolean, addFolder: () -> Unit
) = BrowseContent(section, library, collection, player, openPlayer, openLibrary, requestPermission, hasPermission, addFolder)

@Composable
internal fun ResonanceHomeScreen(
    library: LibraryRepository, collection: PlaylistRepository, player: PlaybackRepository,
    openPlayer: () -> Unit, openLibrary: () -> Unit, openSettings: () -> Unit,
    requestPermission: () -> Unit, hasPermission: Boolean, addFolder: () -> Unit,
    atmosphere: com.moosich.player.core.theme.Atmosphere, style: com.moosich.player.core.theme.material.DockStyle
) = BrowseContent("Home", library, collection, player, openPlayer, openLibrary,
    requestPermission, hasPermission, addFolder, openSettings, atmosphere, style)

@Composable
private fun BrowseContent(
    section: String, library: LibraryRepository, collection: PlaylistRepository,
    player: PlaybackRepository, openPlayer: () -> Unit, openLibrary: () -> Unit,
    requestPermission: () -> Unit, hasPermission: Boolean, addFolder: () -> Unit,
    openSettings: () -> Unit = {},
    atmosphere: com.moosich.player.core.theme.Atmosphere? = null,
    style: com.moosich.player.core.theme.material.DockStyle? = null
) {
    val vm = viewModel<LibraryViewModel>(key = "browse-$section") { LibraryViewModel(library, collection) }
    // Capture one list snapshot per composition. Reading live flows inside the lazy
    // content builder can change the item count between measuring and looking up keys.
    val state = vm.state.collectAsStateWithLifecycle().value
    val filter = vm.query.collectAsStateWithLifecycle().value
    val results = vm.results.collectAsStateWithLifecycle().value
    val scanning = library.loading.collectAsStateWithLifecycle().value
    val busy = scanning || state.collections.isEmpty()
    val error = library.error.collectAsStateWithLifecycle().value
    val notice by vm.notice.collectAsStateWithLifecycle()
    var adding by remember(section) { mutableStateOf<List<Track>?>(null) }
    var rename by remember(section) { mutableStateOf<Playlist?>(null) }
    var delete by remember(section) { mutableStateOf<Playlist?>(null) }
    var exportId by rememberSaveable { mutableLongStateOf(-1L) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        val id = exportId
        if (uri != null) vm.perform("Playlist exported") { collection.exportPlaylist(id, uri.toString()) }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.perform {
            val playlist = collection.importM3u(uri.toString())
            val skipped = playlist.criteria["skipped"] as? List<*> ?: emptyList<String>()
            vm.notice.value = if (skipped.isEmpty()) "Imported ${count(playlist.trackUris.size)}"
                else "Skipped ${skipped.size} unavailable or ambiguous entries\n" +
                    skipped.take(6).joinToString("\n") { it.toString().substringAfterLast('/').take(60) }
        }
    }

    fun select(query: BrowseQuery) {
        vm.rememberSearch()
        vm.query.value = query
    }
    fun back() {
        vm.query.value = if (filter.detail) filter.back() else BrowseQuery()
    }
    BackHandler(filter.detail || filter.search.isNotBlank(), ::back)
    fun play(tracks: List<Track>, index: Int, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        vm.rememberSearch()
        player.playQueue(tracks, if (shuffle) tracks.indices.random() else index)
        if (shuffle) player.setShuffleEnabled(true)
        openPlayer()
    }

    adding?.let {
        AddToPlaylistDialog(it, collection) { adding = null }
        if (it.isEmpty()) return
    }
    rename?.let { playlist ->
        var label by remember(playlist.id) { mutableStateOf(playlist.name) }
        AlertDialog({ rename = null }, title = { Text("Rename playlist") }, text = {
            OutlinedTextField(label, { label = it.take(128) }, label = { Text("Name") }, singleLine = true)
        }, confirmButton = {
            TextButton({
                vm.perform { collection.renamePlaylist(playlist.id, label) }
                rename = null
            }, enabled = label.isNotBlank()) { Text("Save") }
        }, dismissButton = { TextButton({ rename = null }) { Text("Cancel") } })
    }
    delete?.let { playlist ->
        AlertDialog({ delete = null }, title = { Text("Delete ${playlist.name}?") },
            text = { Text("Your audio files will stay on this device.") },
            confirmButton = {
                TextButton({
                    vm.perform {
                        collection.deletePlaylist(playlist.id)
                        if (vm.query.value.playlist == playlist.id) back()
                    }
                    delete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton({ delete = null }) { Text("Cancel") } })
    }
    notice?.let {
        AlertDialog({ vm.notice.value = null }, text = { Text(it, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton({ vm.notice.value = null }) { Text("OK") } })
    }

    val mainScroll = rememberLazyListState()
    val detailScroll = rememberLazyListState()
    val scroll = if (filter.detail) detailScroll else mainScroll
    var previous by remember { mutableStateOf(filter) }
    LaunchedEffect(filter) {
        val reset = previous != filter && (filter.detail || !previous.detail)
        previous = filter
        if (reset && scroll.canScrollBackward) {
            // Scaffold may first compose this destination as part of its measure pass.
            withFrameNanos { }
            scroll.scrollToItem(0)
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = (maxWidth / Rhythm.tile).toInt().coerceIn(2, 6)
        LazyColumn(Modifier.fillMaxSize().testTag(if (section == "Home" && !filter.detail) "home-list" else "browse-list"), state = scroll, contentPadding = PaddingValues(bottom = Rhythm.edge)) {
            if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (error != null) item { Message(error.orEmpty()) }
            if (!filter.detail && section != "Playlists") {
                if (!hasPermission && section == "Library") item {
                    PermissionPrompt(requestPermission, addFolder)
                }
                state.hiddenSuggestion?.let { path ->
                    item {
                        Column(Modifier.padding(horizontal = Rhythm.space)) {
                            Text("Hide system sounds in $path?")
                            Row {
                                TextButton({ vm.perform { library.addExcludedFolder(path) } }) { Text("Hide folder") }
                                TextButton({ vm.options { it.copy(suggestedDismissed = true) } }) { Text("Dismiss") }
                            }
                        }
                    }
                }
            }

            when {
                filter.detail -> item {
                    val title = filter.smart?.label ?: results.playlist?.name
                        ?: filter.group?.substringBefore('\u0000') ?: "Playlist"
                    Row(Modifier.fillMaxWidth().padding(end = Rhythm.space), verticalAlignment = Alignment.CenterVertically) {
                        Action(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Back", action = ::back)
                        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                        results.playlist?.let { list ->
                            Menu("Playlist options") {
                                entry("Rename") { rename = list }
                                entry("Export M3U8") { exportId = list.id; export.launch(list.name + ".m3u8") }
                                entry("Delete") { delete = list }
                            }
                        }
                    }
                    if (results.tracks.isNotEmpty() && filter.playlist == null) {
                        val first = results.tracks.first()
                        Row(Modifier.fillMaxWidth().padding(Rhythm.space), verticalAlignment = Alignment.CenterVertically) {
                            Artwork(first, Modifier.size(Rhythm.tile).clip(MaterialTheme.shapes.small))
                            Label(count(results.tracks.size),
                                if (filter.category == Category.Albums) first.albumArtist ?: first.artist else null,
                                Modifier.weight(1f).padding(start = Rhythm.space))
                        }
                    }
                    if (results.albums.isNotEmpty()) CoverStrip(results.albums.map { it.first() }, group = true) {
                        val album = results.albums[it].first()
                        select(filter.copy(category = Category.Albums, group = album.groupKey(Category.Albums)))
                    }
                    if (filter.category == Category.Folders && filter.group != null) {
                        TextButton({
                            vm.perform {
                                library.addExcludedFolder(title)
                                back()
                            }
                        }) { Text("Hide this folder") }
                    }
                }
                section == "Home" -> home(state, player, openPlayer, openLibrary, openSettings, ::select, vm,
                    requestPermission, hasPermission, addFolder, busy, atmosphere, style) { adding = listOf(it) }
                section == "Playlists" -> {
                    item {
                        SectionHeading("Playlists")
                        Row(Modifier.padding(horizontal = Rhythm.space).horizontalScroll(rememberScrollState())) {
                            FilledTonalButton({ adding = emptyList() }) { Text("New playlist") }
                            TextButton({ importer.launch(arrayOf("*/*")) }, enabled = state.tracks.isNotEmpty()) {
                                Text("Import M3U")
                            }
                        }
                    }
                    items(Smart.entries) { key ->
                        val icon = when (key) {
                            Smart.Favorites -> Icons.Rounded.Favorite
                            Smart.Recent -> Icons.Rounded.History
                            Smart.Frequent -> Icons.AutoMirrored.Rounded.TrendingUp
                            Smart.Added -> Icons.Rounded.NewReleases
                            Smart.Rated -> Icons.Rounded.Star
                        }
                        LibraryRow(key.label, count(state.collections[key].orEmpty().size), null,
                            { select(BrowseQuery(smart = key)) }, icon)
                    }
                    item { SectionHeading("Your playlists", state.playlists.size) }
                    if (state.playlists.isEmpty()) item { Message("Create a playlist to collect songs here.") }
                    items(state.playlists) { list ->
                        LibraryRow(list.name, count(list.trackUris.size), list.trackUris.firstNotNullOfOrNull(state.byUri::get),
                            { select(BrowseQuery(playlist = list.id)) }) {
                            Menu("Options for ${list.name}") {
                                entry("Rename") { rename = list }
                                entry("Export M3U8") { exportId = list.id; export.launch(list.name + ".m3u8") }
                                entry("Delete") { delete = list }
                            }
                        }
                    }
                }
                else -> {
                    item(key = "library-tools", contentType = "library-tools") {
                        SearchTools(vm, filter, state)
                        SortTools(vm, state.options, results, filter, scroll, addFolder)
                    }
                    if (results.playlists.isNotEmpty()) item { SectionHeading("Playlists", results.playlists.size) }
                    items(results.playlists) { list ->
                        LibraryRow(list.name, count(list.trackUris.size), list.trackUris.firstNotNullOfOrNull(state.byUri::get),
                            { select(filter.copy(playlist = list.id)) })
                    }
                    if (filter.category != Category.Songs) {
                        groupRows(results, filter.category, columns, state.options.gridFor(filter.category)) { track ->
                            select(filter.copy(group = track.groupKey(filter.category)))
                        }
                    }
                }
            }
            if (!busy && !filter.detail && state.tracks.isEmpty() && hasPermission && section == "Library") {
                item {
                    Message("No songs found. Add a folder or refresh after copying music to this device.")
                    TextButton(addFolder, Modifier.padding(horizontal = Rhythm.space)) { Text("Add folder") }
                }
            }
            if (!busy && !filter.detail && section == "Library" && filter.search.isNotBlank() &&
                results.tracks.isEmpty() && results.groups.isEmpty() && results.playlists.isEmpty()) {
                item { Message("No matches in ${filter.category.name.lowercase()}") }
            }
            if (filter.detail || (section == "Library" && filter.category == Category.Songs)) {
                if (results.tracks.isNotEmpty()) item {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Rhythm.space),
                        verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton({ play(results.tracks, 0) }) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Text("Play all")
                        }
                        TextButton({ play(results.tracks, 0, true) }) {
                            Icon(Icons.Rounded.Shuffle, null)
                            Text("Shuffle")
                        }
                        Menu("More actions for all songs") {
                            entry("Play next") { player.enqueue(results.tracks, true) }
                            entry("Add to queue") { player.enqueue(results.tracks) }
                            entry("Add to playlist") { adding = results.tracks }
                        }
                    }
                }
                if (filter.detail && !busy && results.tracks.isEmpty() && results.playlist?.trackUris.isNullOrEmpty()) {
                    item {
                        Message("No songs here yet")
                        TextButton(openLibrary, Modifier.padding(horizontal = Rhythm.space)) { Text("Browse library") }
                    }
                }
                listSongs(results, state, vm, player, { play(results.tracks, it) }, { adding = listOf(it) })
            }
        }
    }
}

@Composable
private fun Message(label: String) {
    Text(label, Modifier.padding(horizontal = Rhythm.edge, vertical = Rhythm.space),
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PermissionPrompt(requestPermission: () -> Unit, addFolder: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(Rhythm.edge)) {
        Icon(Icons.Rounded.GraphicEq, null, Modifier.size(Rhythm.thumb), tint = MaterialTheme.colorScheme.primary)
        Text("Find your music", style = MaterialTheme.typography.headlineMedium)
        Text("Allow audio access to browse music on this device, or choose a folder.",
            Modifier.padding(vertical = Rhythm.space), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Button(requestPermission) { Text("Audio access") }
            TextButton(addFolder) { Text("Choose folder") }
        }
    }
}
