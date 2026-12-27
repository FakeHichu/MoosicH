/** Unit tests for shuffle behavior.
 * Tests deterministic shuffle rules: standard random shuffle,
 * single-track queue, and empty queue handling.
 * No Android or platform-specific dependencies.
 */
import com.moosich.player.model.Track
import java.util.Random
import org.junit.Test
import org.junit.Assert.*

class ShuffleTest {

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

    @Test
    fun `shuffle must preserve all tracks`() {
        val tracks = listOf(track1, track2, track3)
        val shuffled = shuffleTracks(tracks)

        assertEquals("shuffled queue must have same number of tracks", 3, shuffled.size)
        assertTrue("shuffled queue must contain all original tracks",
            shuffled.containsAll(listOf(track1, track2, track3)))
    }

    @Test
    fun `shuffle of empty list must return empty list`() {
        val shuffled = shuffleTracks(emptyList())

        assertTrue("shuffle of empty list must return empty list", shuffled.isEmpty())
    }

    @Test
    fun `shuffle of single track must return same track`() {
        val shuffled = shuffleTracks(listOf(track1))

        assertEquals("shuffle of single track must return same track", track1, shuffled.first())
    }

    @Test
    fun `shuffle should produce variable orderings`() {
        val runs = mutableListOf<List<Track>>()
        val random = Random(42) // fixed seed for reproducibility in test
        repeat(30) {
            runs += shuffleTracks(listOf(track1, track2, track3), random)
        }
        val uniqueOrders = runs.distinct()
        assertTrue("shuffle should produce variable orderings", uniqueOrders.size > 1)
    }

    @Test
    fun `shuffle of two tracks must swap or keep order`() {
        val shuffled = shuffleTracks(listOf(track1, track2))

        assertTrue("shuffle of two tracks: either order is valid",
            (shuffled.first() == track1 && shuffled.get(1) == track2) ||
                (shuffled.first() == track2 && shuffled.get(1) == track1))
    }

    private fun shuffleTracks(tracks: List<Track>): List<Track> {
        var result = tracks.toMutableList()
        val rand = Random()
        for (i in result.indices.last downTo 1) {
            val j = rand.nextInt(i + 1)
            val temp = result[i]
            result[i] = result[j]
            result[j] = temp
        }
        return result
    }

    private fun shuffleTracks(tracks: List<Track>, seed: Random): List<Track> {
        var result = tracks.toMutableList()
        val rand = seed
        for (i in result.indices.last downTo 1) {
            val j = rand.nextInt(i + 1)
            val temp = result[i]
            result[i] = result[j]
            result[j] = temp
        }
        return result
    }
}
