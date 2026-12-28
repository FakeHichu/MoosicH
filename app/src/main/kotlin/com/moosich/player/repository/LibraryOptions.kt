package com.moosich.player.repository

import com.moosich.player.model.Track

data class LibraryOptions(
    val sort: Sort = Sort.Title,
    val descending: Boolean = false,
    val grid: Boolean = true,
    val recent: List<String> = emptyList(),
    val suggestedDismissed: Boolean = false,
    val homeOrder: List<HomeSection> = HomeSection.entries,
    val hiddenHome: Set<HomeSection> = emptySet(),
    val otherGrids: Set<Category> = emptySet()
) {
    fun moveHome(section: HomeSection, delta: Int): LibraryOptions {
        val from = homeOrder.indexOf(section)
        val to = from + delta
        if (from < 0 || to !in homeOrder.indices) return this
        return copy(homeOrder = homeOrder.toMutableList().apply {
            removeAt(from)
            add(to, section)
        })
    }

    fun toggleHome(section: HomeSection) = copy(
        hiddenHome = if (section in hiddenHome) hiddenHome - section else hiddenHome + section
    )

    fun resetHome() = copy(homeOrder = HomeSection.entries, hiddenHome = emptySet())

    fun gridFor(category: Category) = when (category) {
        Category.Albums -> grid
        Category.Songs -> false
        else -> category in otherGrids
    }

    fun toggleGrid(category: Category) = when (category) {
        Category.Albums -> copy(grid = !grid)
        Category.Songs -> this
        else -> copy(otherGrids = if (gridFor(category)) otherGrids - category else otherGrids + category)
    }

    fun remember(query: String): LibraryOptions {
        val term = query.trim().take(128)
        return if (term.isEmpty()) this else copy(
            recent = (listOf(term) + recent.filterNot { it.equals(term, true) }).take(8)
        )
    }

    fun sorted(tracks: List<Track>): List<Track> {
        val byTitle = compareBy<Track> { it.title.lowercase() }
        val order = when (sort) {
            Sort.Title -> byTitle
            Sort.Artist -> compareBy { it.artist?.lowercase() }
            Sort.Album -> albumOrder
            Sort.Duration -> compareBy { it.durationMs }
            Sort.Added -> compareBy { it.dateAddedSeconds }
            Sort.Genre -> compareBy { it.genre?.lowercase() }
        }
        return tracks.sortedWith((if (descending) Comparator<Track> { a, b -> order.compare(b, a) } else order).then(byTitle))
    }

    companion object {
        val albumOrder = compareBy<Track>({ it.album?.lowercase() }, { it.discNumber }, { it.trackNumber })
        fun rating(value: Int) = value.coerceIn(0, 5)
    }
}

enum class HomeSection {
    Lead, Recent, Added, Favorites, Frequent, Playlists;

    companion object {
        fun restoreOrder(names: List<String>): List<HomeSection> =
            (names.mapNotNull { name -> entries.find { it.name == name } } + entries).distinct()
    }
}

enum class Sort { Title, Artist, Album, Duration, Added, Genre }

enum class Category { Songs, Albums, Artists, Genres, Folders }

internal val Track.folder get() = metadata["folder"] ?: "Unknown folder"
internal fun Track.group(category: Category) = when (category) {
    Category.Albums -> album ?: "Unknown album"
    Category.Artists -> artist ?: "Unknown artist"
    Category.Genres -> genre ?: "Unknown genre"
    Category.Folders -> folder
    Category.Songs -> title
}

internal fun Track.groupKey(category: Category) = when (category) {
    Category.Albums -> group(category) + "\u0000" + (albumId ?: albumArtist ?: artist.orEmpty())
    else -> group(category)
}

internal fun Track.matches(term: String) = term.isBlank() ||
    title.contains(term, true) || artist?.contains(term, true) == true ||
    album?.contains(term, true) == true || genre?.contains(term, true) == true ||
    albumArtist?.contains(term, true) == true || folder.contains(term, true)

internal fun Track.excluded(paths: Collection<String>): Boolean = paths.any { path ->
    folder == path || folder.startsWith(path.trimEnd('/') + "/")
}
