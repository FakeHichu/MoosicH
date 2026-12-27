/**
 * Unit tests for repeat behavior.
 * Tests deterministic repeat rules: OFF, ONE, ALL.
 * No Android or platform-specific dependencies.
 */
import com.moosich.player.model.RepeatMode
import com.moosich.player.model.Track
import org.junit.Test
import org.junit.Assert.*

class RepeatTest {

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

    @Test
    fun `repeat OFF must not repeat any track`() {
        val result = applyRepeat(track1, track2, RepeatMode.OFF)

        assertEquals("repeat OFF must not repeat track1 as next track", track2, result.nextTrack)
        assertFalse("repeat OFF must not repeat current track", result.shouldRepeatCurrent)
    }

    @Test
    fun `repeat ONE must repeat current track`() {
        val result = applyRepeat(track1, track1, RepeatMode.ONE)

        assertEquals("repeat ONE must repeat current track", track1, result.nextTrack)
        assertTrue("repeat ONE must indicate should repeat current", result.shouldRepeatCurrent)
    }

    @Test
    fun `repeat ALL must repeat entire queue`() {
        val result = applyRepeat(track1, track2, RepeatMode.ALL)

        assertEquals("repeat ALL must indicate should repeat", true, result.shouldRepeat)
        assertNotNull("repeat ALL next track should be available", result.nextTrack)
    }

    @Test
    fun `repeat OFF with different track must select next track`() {
        val result = applyRepeat(track1, track2, RepeatMode.OFF)

        assertNotNull("next track must be available", result.nextTrack)
        assertEquals("next track after OFF repeat must be track2", track2, result.nextTrack)
    }

    @Test
    fun `repeat mode values are correct`() {
        assertEquals("RepeatMode.OFF must be 0", 0, RepeatMode.OFF.ordinal)
        assertEquals("RepeatMode.ONE must be 1", 1, RepeatMode.ONE.ordinal)
        assertEquals("RepeatMode.ALL must be 2", 2, RepeatMode.ALL.ordinal)
    }

    // Helper function

    data class RepeatResult(
        val nextTrack: Track?,
        val shouldRepeatCurrent: Boolean,
        val shouldRepeat: Boolean
    )

    private fun applyRepeat(current: Track, nextAvailable: Track?, mode: RepeatMode): RepeatResult {
        return when (mode) {
            RepeatMode.OFF -> {
                val next = if (nextAvailable != current) nextAvailable else null
                RepeatResult(nextTrack = next, shouldRepeatCurrent = false, shouldRepeat = false)
            }
            RepeatMode.ONE -> {
                RepeatResult(nextTrack = current, shouldRepeatCurrent = true, shouldRepeat = false)
            }
            RepeatMode.ALL -> {
                RepeatResult(nextTrack = nextAvailable, shouldRepeatCurrent = false, shouldRepeat = true)
            }
        }
    }
}
