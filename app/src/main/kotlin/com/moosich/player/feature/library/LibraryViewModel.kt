package com.moosich.player.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moosich.player.model.Playlist
import com.moosich.player.model.Track
import com.moosich.player.repository.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal enum class Smart(val label: String) {
    Favorites("Favourites"), Recent("Recently played"), Frequent("Most played"),
    Added("Recently added"), Rated("Top rated")
}

internal data class BrowseQuery(
    val search: String = "",
    val category: Category = Category.Songs,
    val group: String? = null,
    val playlist: Long? = null,
    val smart: Smart? = null
) {
    val detail get() = group != null || playlist != null || smart != null
    fun back() = copy(group = null, playlist = null, smart = null)
}

internal data class LibraryUiState(
    val tracks: List<Track> = emptyList(),
    val byUri: Map<String, Track> = emptyMap(),
    val playlists: List<Playlist> = emptyList(),
    val collections: Map<Smart, List<Track>> = emptyMap(),
    val options: LibraryOptions = LibraryOptions(),
    val suggestions: List<String> = emptyList(),
    val hiddenSuggestion: String? = null,
    val favorites: Set<String> = emptySet()
)

internal data class Results(
    val tracks: List<Track> = emptyList(),
    val groups: List<List<Track>> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val playlist: Playlist? = null,
    val albums: List<List<Track>> = emptyList()
)

internal fun LibraryUiState.results(query: BrowseQuery): Results {
    val selected = playlists.find { it.id == query.playlist }
    if (query.playlist != null) return Results(
        tracks = selected?.trackUris.orEmpty().mapNotNull(byUri::get), playlist = selected
    )
    if (query.smart != null) return Results(collections[query.smart].orEmpty())
    if (query.group != null) {
        val detail = tracks.filter { it.groupKey(query.category) == query.group }
        val albums = if (query.category == Category.Artists)
            detail.groupBy { it.groupKey(Category.Albums) }.values.toList() else emptyList()
        return Results(
            if (query.category in listOf(Category.Artists, Category.Albums))
                detail.sortedWith(LibraryOptions.albumOrder) else options.sorted(detail),
            albums = albums
        )
    }
    val term = query.search.trim()
    val matching = if (term.isBlank()) tracks else tracks.filter { it.matches(term) }
    return if (query.category == Category.Songs) Results(
        options.sorted(matching),
        playlists = if (term.isBlank()) emptyList() else playlists.filter { it.name.contains(term, true) }
    ) else Results(groups = matching.groupBy { it.groupKey(query.category) }.values
        .sortedBy { it.first().group(query.category).lowercase() })
}

internal class LibraryViewModel(
    val library: LibraryRepository,
    val collection: PlaylistRepository
) : ViewModel() {
    private val smart = combine(
        collection.observeFavorites(), collection.observeRecentlyPlayed(), collection.observeMostPlayed(),
        collection.observeRecentlyAdded(), collection.observeTopRated()
    ) { favorites, recent, frequent, added, rated ->
        mapOf(Smart.Favorites to favorites, Smart.Recent to recent, Smart.Frequent to frequent,
            Smart.Added to added, Smart.Rated to rated)
    }

    private val system = Regex("(^|/)(Notifications|Ringtones|Alarms|WhatsApp)(/|$)", RegexOption.IGNORE_CASE)
    val notice = MutableStateFlow<String?>(null)
    val state = combine(library.observeTracks, collection.observePlaylists(), smart, library.options) {
            tracks, playlists, collections, options ->
        LibraryUiState(
            tracks, tracks.associateBy(Track::mediaUri), playlists, collections, options,
            tracks.asSequence().flatMap { sequenceOf(it.artist, it.album, it.genre) }
                .filterNotNull().distinct().take(8).toList(),
            if (options.suggestedDismissed) null else tracks.firstOrNull { system.containsMatchIn(it.folder) }?.folder,
            collections[Smart.Favorites].orEmpty().mapTo(hashSetOf(), Track::mediaUri)
        )
    }.flowOn(Dispatchers.Default).catch { notice.value = "Could not read the collection" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LibraryUiState())

    val query = MutableStateFlow(BrowseQuery())
    val results = combine(state, query) { current, filter -> current.results(filter) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Results())

    fun perform(success: String? = null, action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                if (success != null) notice.value = success
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                notice.value = "Could not complete that action. Check storage access."
            }
        }
    }

    fun options(update: (LibraryOptions) -> LibraryOptions) = perform { library.updateOptions(update) }

    fun rememberSearch() {
        val term = query.value.search
        if (term.isNotBlank()) options { it.remember(term) }
    }
}
