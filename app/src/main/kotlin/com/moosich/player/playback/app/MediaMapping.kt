package com.moosich.player.playback.app

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.moosich.player.model.RepeatMode
import com.moosich.player.model.SourceType
import com.moosich.player.model.Track

internal fun Track.mediaItem(playNext: Boolean = false): MediaItem = MediaItem.Builder()
    .setMediaId(mediaUri)
    .setUri(mediaUri)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title).setArtist(artist).setAlbumTitle(album).setAlbumArtist(albumArtist)
            .setGenre(genre).setTrackNumber(trackNumber).setDiscNumber(discNumber)
            .setArtworkUri(artworkUri?.let(Uri::parse))
            .setExtras(Bundle().apply {
                putLong("id", trackId)
                putLong("duration", durationMs)
                year?.let { putInt("year", it) }
                albumId?.let { putLong("album", it) }
                dateAddedSeconds?.let { putLong("added", it) }
                putString("source", sourceType.name)
                if (playNext) putBoolean("playNext", true)
            })
            .build()
    ).build()

internal fun MediaItem.track(): Track = with(mediaMetadata) {
    Track(
        trackId = extras?.getLong("id") ?: 0,
        mediaUri = mediaId,
        sourceType = SourceType.entries.find { it.name == extras?.getString("source") } ?: SourceType.LOCAL,
        title = title?.toString() ?: "Unknown title",
        artist = artist?.toString(),
        albumArtist = albumArtist?.toString(),
        album = albumTitle?.toString(),
        genre = genre?.toString(),
        year = extras?.takeIf { it.containsKey("year") }?.getInt("year"),
        trackNumber = trackNumber,
        discNumber = discNumber,
        durationMs = extras?.getLong("duration") ?: 0,
        dateAddedSeconds = extras?.takeIf { it.containsKey("added") }?.getLong("added"),
        albumId = extras?.takeIf { it.containsKey("album") }?.getLong("album"),
        artworkUri = artworkUri?.toString()
    )
}

internal fun Player.tracks() = List(mediaItemCount) { getMediaItemAt(it).track() }
internal fun Int.repeatMode() = when (this) {
    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
    else -> RepeatMode.OFF
}
