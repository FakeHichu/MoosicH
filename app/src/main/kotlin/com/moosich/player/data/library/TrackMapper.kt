package com.moosich.player.data.library

import com.moosich.player.model.SourceType
import com.moosich.player.model.Track

/** A row can come from a MediaStore cursor or from an individual SAF document. */
internal data class TrackMapper(
    val id: Long, val uri: String, val name: String?, val title: String?,
    val artist: String?, val album: String?, val duration: Long?,
    val folder: String?, val added: Long?, val albumId: Long? = null,
    val albumArtist: String? = null, val genre: String? = null,
    val year: Int? = null, val number: Int? = null, val disc: Int? = null,
    val composer: String? = null, val source: SourceType = SourceType.LOCAL
) {
    private fun String?.clean() = this?.trim()?.takeUnless { it.isEmpty() || it == "<unknown>" }

    fun track(): Track? {
        val label = title.clean() ?: name.clean()?.substringBeforeLast('.') ?: return null
        if (uri.isBlank() || label.isBlank()) return null
        val record = albumId?.takeIf { it > 0 }
        return Track(
            id, uri, source, label, artist.clean(), albumArtist.clean(), album.clean(),
            genre.clean(), year?.takeIf { it > 0 }, number?.rem(1000)?.takeIf { it > 0 },
            disc?.takeIf { it > 0 } ?: number?.div(1000)?.takeIf { it > 0 },
            (duration ?: 0L).coerceAtLeast(0), added, record,
            record?.let { "content://media/external/audio/albumart/$it" },
            buildMap {
                name.clean()?.let { put("filename", it) }
                folder.clean()?.trimEnd('/')?.let { put("folder", it.ifBlank { "/" }) }
                composer.clean()?.let { put("composer", it) }
            }
        )
    }
}
