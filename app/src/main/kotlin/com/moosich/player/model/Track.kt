package com.moosich.player.model

/**
 * Shared domain model representing a track of music.
 *
 * Track identity uses separate concepts for application-level identity,
 * platform-specific playable location, and media source type.
 *
 * Android content URIs and iOS file URLs are NOT treated as interchangeable
 * identifiers. Each platform maintains its own URI format, and conversion
 * between platforms requires explicit relinking logic.
 */
@kotlinx.serialization.Serializable
data class Track(
    /** Stable application-level track identity. Used as the durable key
      * for persistence, playlists, and recognition across app restarts. */
    val trackId: Long,

    /** Platform-specific playable media location.
     * Android: content URI string (e.g., "content://media/external/audio/media/123")
     * iOS: file URL string or PHAsset localIdentifier
     * This is NOT interchangeable across platforms. */
    val mediaUri: String,

    /** Origin of the media source.
     * LOCAL: local audio file on the device
     * SAF_FOLDER: file selected via Storage Access Framework
     * NETWORK: remote/streaming source
     * UNKNOWN: source could not be determined */
    val sourceType: SourceType = SourceType.LOCAL,

    /** Track title */
    val title: String,

    /** Track artist name */
    val artist: String?,

    /** Album artist name */
    val albumArtist: String?,

    /** Album name */
    val album: String?,

    /** Music genre */
    val genre: String?,

    /** Release year */
    val year: Int?,

    /** Track number within album */
    val trackNumber: Int?,

    /** Disc number within album set */
    val discNumber: Int?,

    /** Duration in milliseconds */
    val durationMs: Long,

    /** Seconds since epoch when track was added to library */
    val dateAddedSeconds: Long?,

    /** Album ID (soft reference from MediaStore) */
    val albumId: Long?,

    /** Artwork URI as string (platform-specific) */
    val artworkUri: String?,

    /** Additional metadata key-value pairs */
    val metadata: Map<String, String> = emptyMap()
)

/** Media source type classification. */
@kotlinx.serialization.Serializable
enum class SourceType {
    LOCAL,
    SAF_FOLDER,
    NETWORK,
    UNKNOWN
}
