package com.moosich.player.data.library

import com.moosich.player.feature.library.BrowseQuery
import com.moosich.player.feature.library.LibraryUiState
import com.moosich.player.feature.library.results
import com.moosich.player.model.Playlist
import com.moosich.player.model.Track
import com.moosich.player.repository.*
import org.junit.Assert.*
import org.junit.Test

class LibraryBehaviorTest {
    private val mapper = TrackMapper(1, "content://audio/1", "song.mp3", "Alpha", "Z", "Night",
        12_300, "Music/Records/", 100L, 11L, "Band", "Jazz", 1983, 2003, composer = "Writer")
    private val first = mapper.track()!!
    private val second = mapper.copy(id = 2, uri = "content://audio/2", name = "disc.flac",
        title = "Beta", album = "Amber", artist = "A", duration = 15000, added = 99L, genre = "Rock").track()!!
    private val tracks = listOf(first, second)

    @Test fun homeOrderSurvivesHidingAndCanBeReset() {
        val original = LibraryOptions(grid = false)
        val moved = original.moveHome(HomeSection.Recent, -1)
        assertEquals(HomeSection.Recent, moved.homeOrder.first())
        assertEquals(moved, moved.moveHome(HomeSection.Recent, -1))
        val hidden = moved.toggleHome(HomeSection.Recent)
        assertEquals(setOf(HomeSection.Recent), hidden.hiddenHome)
        assertEquals(moved, hidden.toggleHome(HomeSection.Recent))
        assertEquals(original, hidden.resetHome())
        val restored = HomeSection.restoreOrder(listOf("Recent", "Removed", "Recent"))
        assertEquals(moved.homeOrder, restored)
    }

    @Test fun categoryViewsPreserveLegacyAlbumChoiceAndStayIndependent() {
        val original = LibraryOptions(grid = false)
        val artists = original.toggleGrid(Category.Artists)
        assertTrue(artists.gridFor(Category.Artists))
        assertFalse(artists.gridFor(Category.Albums))
        assertFalse(artists.gridFor(Category.Genres))
        assertEquals(artists, artists.toggleGrid(Category.Songs))
        assertTrue(artists.toggleGrid(Category.Albums).gridFor(Category.Artists))
        assertEquals(original, artists.toggleGrid(Category.Artists))
    }

    @Test fun metadataAndPackedTrackNumberArePreserved() {
        assertEquals(1983, first.year)
        assertEquals("Jazz", first.genre)
        assertEquals("Writer", first.metadata["composer"])
        assertEquals("Music/Records", first.folder)
        assertEquals("Band", first.albumArtist)
        assertEquals(2, first.discNumber)
        assertEquals(3, first.trackNumber)
        assertEquals("content://media/external/audio/albumart/11", first.artworkUri)
    }

    @Test fun missingColumnsUseSafeFallbacks() {
        val fallback = TrackMapper(3, "content://audio/3", "quiet.aac", null, "<unknown>", null,
            null, null, null).track()!!
        assertEquals("quiet", fallback.title)
        assertEquals("Unknown artist", fallback.group(Category.Artists))
        assertEquals("Unknown genre", fallback.group(Category.Genres))
        assertNull(fallback.artworkUri)
        assertEquals(0L, fallback.durationMs)
        assertNull(mapper.copy(name = null, title = "").track())
    }

    @Test fun exclusionsRespectPathBoundaries() {
        assertTrue(first.excluded(listOf("Music")))
        assertTrue(first.excluded(listOf("Music/Records")))
        assertFalse(first.excluded(listOf("Mus")))
        assertFalse(first.excluded(emptyList()))
    }

    @Test fun allSortingDirections() {
        val ascending = mapOf(Sort.Title to first, Sort.Album to second, Sort.Artist to second,
            Sort.Duration to first, Sort.Genre to first, Sort.Added to second)
        for (key in Sort.entries) {
            val options = LibraryOptions(sort = key)
            assertEquals(ascending[key], options.sorted(tracks).first())
            assertEquals(options.sorted(tracks).reversed(), options.copy(descending = true).sorted(tracks))
        }
    }

    @Test fun allSearchFieldsAndBlankSearch() {
        listOf("alpha", "z", "niGHt", "band", "jazz", "records", "").forEach {
            assertTrue(first.matches(it))
        }
        val library = LibraryUiState(tracks, playlists = listOf(Playlist(1L, "Solo", 0L, emptyList())))
        assertEquals(tracks, library.results(BrowseQuery()).tracks)
        assertEquals("Solo", library.results(BrowseQuery(search = "solo")).playlists.single().name)
        assertTrue(library.results(BrowseQuery(search = "does not exist")).tracks.isEmpty())
        assertTrue(LibraryUiState().results(BrowseQuery()).tracks.isEmpty())
    }

    @Test fun sameNameAlbumsKeepSeparateIdentityAndTrackOrder() {
        val third = first.copy(albumId = 12L)
        val earlier = first.copy(trackNumber = 1)
        val ui = LibraryUiState(listOf(first, third, earlier))
        val query = BrowseQuery(category = Category.Albums)
        assertEquals(2, ui.results(query).groups.size)
        assertEquals(listOf(earlier, first), ui.results(query.copy(group = first.groupKey(Category.Albums))).tracks)
    }

    @Test fun ratingIsClampedAndHistoryIsBounded() {
        assertEquals(0, LibraryOptions.rating(-1))
        assertEquals(5, LibraryOptions.rating(6))
        assertEquals(3, LibraryOptions.rating(3))
        val options = (0..20).fold(LibraryOptions()) { options, i -> options.remember("Query $i") }
            .remember("QUERY 19").remember("  ")
        assertEquals(8, options.recent.size)
        assertEquals("QUERY 19", options.recent.first())
        assertFalse(options.recent.contains("Query 19"))
    }

    @Test fun playlistOrderingDedupAndRemoval() {
        val initial = listOf("a", "b")
        val extended = PlaylistRules.append(initial, listOf("a", "c", "c"))
        assertEquals(listOf("a", "b", "c"), extended)
        assertEquals(listOf("c", "a", "b"), PlaylistRules.reorder(extended, 2, 0))
        assertEquals(extended, PlaylistRules.reorder(extended, -1, 0))
        assertEquals(initial, extended - "c")
        assertEquals(listOf(second, first), PlaylistRules.resolve(listOf(second.mediaUri, "gone", first.mediaUri), tracks))
    }

    @Test fun recentlyAddedExcludesOlderUnknownAndFutureDates() {
        val input = tracks + first.copy(dateAddedSeconds = null) + first.copy(dateAddedSeconds = 999999L)
        assertEquals(listOf(first), PlaylistRules.recent(input, 1, 100, 86500L))
        assertEquals(listOf(first), PlaylistRules.recent(input, 1, 1, 200L))
    }

    @Test fun m3uExportRoundTrip() {
        val text = M3uParser.export(tracks.map(Track::mediaUri), tracks)
        val entries = M3uParser.parse(text)
        assertEquals("Alpha", entries.first().title)
        assertEquals(tracks, M3uParser.match(entries, tracks).matched)
        assertTrue(M3uParser.parse("").isEmpty())
    }

    @Test fun m3uSkipsMissingAndAmbiguousFilenames() {
        val content = "\uFEFF#EXTM3U\n#EXTINF:10,Song\nD:\\Songs\\SONG.MP3\n#EXTINF:invalid\nmissing\n/dir/disc.flac"
        val entries = M3uParser.parse(content)
        assertNull(entries[1].title)
        val result = M3uParser.match(entries, tracks + second.copy(mediaUri = "another"))
        assertEquals(listOf(first), result.matched)
        assertEquals(listOf("missing", "/dir/disc.flac"), result.skipped)
    }

    @Test fun largeLibrarySearch() {
        val library = LibraryUiState(List(25_000) { first.copy(title = "Recording $it") })
        assertEquals("Recording 23456", library.results(BrowseQuery("23456")).tracks.single().title)
    }
}
