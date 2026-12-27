package com.moosich.player.repository

import com.moosich.player.model.Track

data class LibraryOptions(
    val sort: Sort = Sort.Title,
    val descending: Boolean = false,
    val grid: Boolean = true,
    val recent: List<String> = emptyList(),
    val suggestedDismissed: Boolean = false
) {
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
