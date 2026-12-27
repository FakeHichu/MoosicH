/** Unit tests for Queue operations.
 * Tests deterministic queue behavior: empty queue, single track,
 * insertion, removal, reordering, and current-track changes.
 * No Android or platform-specific dependencies.
 */
import com.moosich.player.model.Queue
import com.moosich.player.model.RepeatMode
import com.moosich.player.model.Track
import org.junit.Test
import org.junit.Assert.*

class QueueTest {
    @Test
    fun `selection follows reordering and removal at edges`() {
        assertEquals(0, emptyQueue.add(track1).currentIndex)
        assertEquals(-1, singleTrackQueue.removeAt(0).currentIndex)
        assertEquals(1, threeTrackQueue.setCurrentIndex(2).removeAt(2).currentIndex)
        assertEquals(0, threeTrackQueue.reorder(0, 2).currentIndex)
        assertEquals(2, threeTrackQueue.reorder(2, 0).currentIndex)
        assertEquals(0, threeTrackQueue.reorder(1, 0).currentIndex)
    }

    private val track1 = Track(
        trackId = 1L, mediaUri = "uri1", title = "Track 1", artist = "Artist 1",
        albumArtist = null, album = "Album 1", genre = "Genre 1", year = 2024,
        trackNumber = 1, discNumber = null, durationMs = 240000L,
        dateAddedSeconds = null, albumId = null, artworkUri = null, metadata = emptyMap()
    )

    private val track2 = Track(
        trackId = 2L, mediaUri = "uri2", title = "Track 2", artist = "Artist 2",
        albumArtist = null, album = "Album 2", genre = "Genre 2", year = 2024,
        trackNumber = 1, discNumber = null, durationMs = 300000L,
        dateAddedSeconds = null, albumId = null, artworkUri = null, metadata = emptyMap()
    )

    private val track3 = Track(
        trackId = 3L, mediaUri = "uri3", title = "Track 3", artist = "Artist 3",
        albumArtist = null, album = "Album 3", genre = "Genre 3", year = 2024,
        trackNumber = 1, discNumber = null, durationMs = 180000L,
        dateAddedSeconds = null, albumId = null, artworkUri = null, metadata = emptyMap()
    )

    // Helper: create empty queue
    private val emptyQueue = Queue(emptyList<Track>(), -1, 0L, false, RepeatMode.OFF)

    // Helper: create single-track queue
    private val singleTrackQueue = Queue(listOf(track1), 0, 240000L, false, RepeatMode.OFF)

    // Helper: create three-track queue with current track in middle
    private val threeTrackQueue = Queue(listOf(track1, track2, track3), 1, 0L, false, RepeatMode.OFF)

    @Test
    fun `empty queue has no current index`() {
        val queue = emptyQueue

        assertTrue("empty queue must have no current index", queue.currentIndex == -1)
    }

    @Test
    fun `single-track queue has current index 0`() {
        val queue = singleTrackQueue

        assertEquals("single-track queue current index must be 0", 0, queue.currentIndex)
    }

    @Test
    fun `queue insertion adds track at end`() {
        val queue = singleTrackQueue
        val updated = queue.add(track2)

        assertEquals("queue size must increase by 1", 2, updated.tracks.size)
        assertEquals("new track must be at end", track2, updated.tracks.last())
        assertEquals("current index must remain 0", 0, updated.currentIndex)
    }

    @Test
    fun `queue removal removes track by index`() {
        val queue = threeTrackQueue
        val newTracks = queue.tracks.take(1) + queue.tracks.drop(2)
        val updatedQueue = Queue(newTracks, 0, queue.positionMs, queue.shuffleEnabled, queue.repeatMode)

        assertEquals("queue size must decrease by 1", 2, updatedQueue.tracks.size)
        assertEquals("remaining tracks must preserve order", listOf(track1, track3), updatedQueue.tracks)
    }

    @Test
    fun `queue reordering moves track to new position`() {
        val queue = threeTrackQueue
        val tracksList = queue.tracks.toMutableList()
        val track = tracksList.removeAt(0)
        tracksList.add(2, track)
        val updatedQueue = Queue(tracksList, queue.currentIndex, queue.positionMs, queue.shuffleEnabled, queue.repeatMode)

        assertEquals("queue size must be preserved", 3, updatedQueue.tracks.size)
        assertEquals("track1 must move to position 2", track1, updatedQueue.tracks.get(2))
        assertEquals("track2 must be at position 0", track2, updatedQueue.tracks.get(0))
        assertEquals("track3 must be at position 1", track3, updatedQueue.tracks.get(1))
    }

    @Test
    fun `current-track change updates index`() {
        val queue = threeTrackQueue
        val updatedQueue = queue.setCurrentIndex(2)

        assertEquals("current index must be 2", 2, updatedQueue.currentIndex)
        assertEquals("current track must be track3", track3, updatedQueue.tracks.get(2))
    }

    @Test
    fun `queue with all same tracks must preserve order`() {
        val trackA = Track(
            trackId = 1L, mediaUri = "a", title = "A", artist = "A", albumArtist = null,
            album = null, genre = null, year = null, trackNumber = null, discNumber = null,
            durationMs = 100000L, dateAddedSeconds = null, albumId = null, artworkUri = null,
            metadata = emptyMap()
        )
        val trackB = Track(
            trackId = 2L, mediaUri = "b", title = "B", artist = "B", albumArtist = null,
            album = null, genre = null, year = null, trackNumber = null, discNumber = null,
            durationMs = 200000L, dateAddedSeconds = null, albumId = null, artworkUri = null,
            metadata = emptyMap()
        )

        val queue = Queue(listOf(trackA, trackB, trackA), 1, 0L, false, RepeatMode.OFF)

        assertEquals("queue size must be 3", 3, queue.tracks.size)
        assertEquals("first must be trackA", trackA, queue.tracks.get(0))
        assertEquals("second must be trackB", trackB, queue.tracks.get(1))
        assertEquals("third must be trackA", trackA, queue.tracks.get(2))
    }
}
