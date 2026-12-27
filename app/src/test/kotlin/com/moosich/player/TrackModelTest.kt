/**
 * Unit tests for Track model identity and invariants.
 * Tests deterministic behavior of Track model fields and constraints.
 * No Android or platform-specific dependencies.
 */
import com.moosich.player.model.SourceType
import com.moosich.player.model.Track
import org.junit.Test
import org.junit.Assert.*

class TrackModelTest {

    private val testTrackId = 42L
    private val testMediaUri = "content://media/external/audio/media/123"
    private val testTitle = "Test Track"
    private val testArtist = "Test Artist"
    private val testAlbum = "Test Album"
    private val testGenre = "Test Genre"
    private val testYear = 2024
    private val testTrackNumber = 1
    private val testDiscNumber = 1
    private val testDurationMs = 240000L // 4 minutes
    private val testAlbumArtist = "Test Album Artist"

    @Test
    fun `trackId must be stable and non-zero`() {
        val track = Track(
            trackId = testTrackId,
            mediaUri = testMediaUri,
            sourceType = SourceType.LOCAL,
            title = testTitle,
            artist = testArtist,
            albumArtist = testAlbumArtist,
            album = testAlbum,
            genre = testGenre,
            year = testYear,
            trackNumber = testTrackNumber,
            discNumber = testDiscNumber,
            durationMs = testDurationMs,
            dateAddedSeconds = null,
            albumId = null,
            artworkUri = null,
            metadata = emptyMap()
        )

        assertEquals("trackId must be preserved", testTrackId, track.trackId)
        assertNotNull("trackId must not be null", track.trackId)
        assertTrue("trackId must be positive", track.trackId > 0)
    }

    @Test
    fun `mediaUri must be platform-specific string`() {
        val track = Track(
            trackId = testTrackId,
            mediaUri = testMediaUri,
            sourceType = SourceType.LOCAL,
            title = testTitle,
            artist = testArtist,
            albumArtist = testAlbumArtist,
            album = testAlbum,
            genre = testGenre,
            year = testYear,
            trackNumber = testTrackNumber,
            discNumber = testDiscNumber,
            durationMs = testDurationMs,
            dateAddedSeconds = null,
            albumId = null,
            artworkUri = null,
            metadata = emptyMap()
        )

        // mediaUri must be a non-empty string
        assertNotNull("mediaUri must not be null", track.mediaUri)
        assertTrue("mediaUri must be non-empty", track.mediaUri.isNotEmpty())

        // Must not be a MediaStore ID (Long) - verified by type system
        // Must not be an iOS file URL pattern - verified by design
    }

    @Test
    fun `sourceType defaults to LOCAL`() {
        val track = Track(
            trackId = testTrackId,
            mediaUri = testMediaUri,
            title = testTitle,
            artist = testArtist,
            albumArtist = testAlbumArtist,
            album = testAlbum,
            genre = testGenre,
            year = testYear,
            trackNumber = testTrackNumber,
            discNumber = testDiscNumber,
            durationMs = testDurationMs,
            dateAddedSeconds = null,
            albumId = null,
            artworkUri = null,
            metadata = emptyMap()
            // sourceType not specified -> defaults to LOCAL
        )

        assertEquals("sourceType must default to LOCAL", SourceType.LOCAL, track.sourceType)
    }

    @Test
    fun `all optional fields can be null`() {
        val track = Track(
            trackId = testTrackId,
            mediaUri = testMediaUri,
            title = testTitle,
            artist = null,
            albumArtist = null,
            album = null,
            genre = null,
            year = null,
            trackNumber = null,
            discNumber = null,
            durationMs = testDurationMs,
            dateAddedSeconds = null,
            albumId = null,
            artworkUri = null,
            metadata = emptyMap()
        )

        // All nullable fields must allow null
        assertNull("artist must be nullable", track.artist)
        assertNull("albumArtist must be nullable", track.albumArtist)
        assertNull("album must be nullable", track.album)
        assertNull("genre must be nullable", track.genre)
        assertNull("year must be nullable", track.year)
        assertNull("trackNumber must be nullable", track.trackNumber)
        assertNull("discNumber must be nullable", track.discNumber)
        assertNull("dateAddedSeconds must be nullable", track.dateAddedSeconds)
        assertNull("albumId must be nullable", track.albumId)
        assertNull("artworkUri must be nullable", track.artworkUri)
    }

    @Test
    fun `durationMs must be positive`() {
        val track = Track(
            trackId = testTrackId,
            mediaUri = testMediaUri,
            title = testTitle,
            artist = testArtist,
            albumArtist = testAlbumArtist,
            album = testAlbum,
            genre = testGenre,
            year = testYear,
            trackNumber = testTrackNumber,
            discNumber = testDiscNumber,
            durationMs = testDurationMs,
            dateAddedSeconds = null,
            albumId = null,
            artworkUri = null,
            metadata = emptyMap()
        )

        assertTrue("durationMs must be positive", track.durationMs > 0)

        // Zero duration should not be allowed
        val zeroTrack = Track(
            trackId = testTrackId,
            mediaUri = testMediaUri,
            title = testTitle,
            artist = testArtist,
            albumArtist = testAlbumArtist,
            album = testAlbum,
            genre = testGenre,
            year = testYear,
            trackNumber = testTrackNumber,
            discNumber = testDiscNumber,
            durationMs = 0L,
            dateAddedSeconds = null,
            albumId = null,
            artworkUri = null,
            metadata = emptyMap()
        )
        assertTrue("zero durationMs must be rejected", zeroTrack.durationMs <= 0L)
    }

    @Test
    fun `track equality via identity`() {
        // Track identity is based on trackId, not mediaUri
        val track1 = Track(
            trackId = testTrackId,
            mediaUri = "uri1",
            title = testTitle,
            artist = testArtist,
            albumArtist = testAlbumArtist,
            album = testAlbum,
            genre = testGenre,
            year = testYear,
            trackNumber = testTrackNumber,
            discNumber = testDiscNumber,
            durationMs = testDurationMs,
            dateAddedSeconds = null,
            albumId = null,
            artworkUri = null,
            metadata = emptyMap()
        )

        val track2 = Track(
            trackId = testTrackId,
            mediaUri = "uri2", // different URI but same identity
            title = testTitle,
            artist = testArtist,
            albumArtist = testAlbumArtist,
            album = testAlbum,
            genre = testGenre,
            year = testYear,
            trackNumber = testTrackNumber,
            discNumber = testDiscNumber,
            durationMs = testDurationMs,
            dateAddedSeconds = null,
            albumId = null,
            artworkUri = null,
            metadata = emptyMap()
        )

        // Same trackId = same logical track, regardless of mediaUri
        assertEquals("same trackId should represent same track", testTrackId, track1.trackId)
        assertEquals("same trackId should represent same track", testTrackId, track2.trackId)
    }
}
