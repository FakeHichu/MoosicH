package com.moosich.player.data.library

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Build
import android.provider.MediaStore.Audio.Genres
import android.provider.MediaStore.Audio.Media
import com.moosich.player.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn

internal class MediaStoreSource(private val context: Context) {
    private val resolver get() = context.contentResolver
    private val audio = Media.EXTERNAL_CONTENT_URI

    @OptIn(FlowPreview::class)
    val changes = callbackFlow {
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) { trySend(Unit) }
        }
        try {
            resolver.registerContentObserver(audio, true, observer)
        } catch (_: SecurityException) {
            close()
            return@callbackFlow
        }
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.debounce(500L).flowOn(Dispatchers.IO)

    suspend fun scan(revisions: MutableMap<String, ArtworkRevision>): List<Track> {
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
            else Manifest.permission.READ_EXTERNAL_STORAGE
        if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) return emptyList()
        return try {
            read(true, revisions)
        } catch (_: IllegalArgumentException) {
            // Vendor MediaProviders sometimes lack optional columns even on newer Android.
            read(false, revisions)
        }
    }

    private suspend fun read(extended: Boolean, revisions: MutableMap<String, ArtworkRevision>): List<Track> {
        val genres = if (Build.VERSION.SDK_INT < 30) legacyGenres() else emptyMap()
        val path = if (Build.VERSION.SDK_INT >= 29) Media.RELATIVE_PATH else Media.DATA
        val fields = buildList {
            addAll(listOf(Media._ID, Media.DISPLAY_NAME, Media.TITLE, Media.ARTIST, Media.ALBUM,
                Media.DURATION, Media.DATE_ADDED, Media.ALBUM_ID, Media.YEAR, Media.TRACK, path))
            if (extended) {
                add(Media.COMPOSER)
                add(Media.DATE_MODIFIED)
                if (Build.VERSION.SDK_INT >= 30) add(Media.GENERATION_MODIFIED)
                if (Build.VERSION.SDK_INT >= 30) addAll(listOf(Media.ALBUM_ARTIST, Media.GENRE, Media.DISC_NUMBER))
            }
        }
        return resolver.query(audio, fields.toTypedArray(), null, null, Media.TITLE + " ASC")
            ?.use { cursor ->
                val indices = fields.associateWith { cursor.getColumnIndex(it) }
                fun field(key: String) = indices[key]?.takeIf { it >= 0 }?.let(cursor::getString)
                val result = ArrayList<Track>(cursor.count)
                while (cursor.moveToNext()) {
                    currentCoroutineContext().ensureActive()
                    val id = field(Media._ID)?.toLongOrNull() ?: continue
                    val folder = field(path)?.let { if (Build.VERSION.SDK_INT < 29) it.substringBeforeLast('/') else it }
                    TrackMapper(
                        id, ContentUris.withAppendedId(audio, id).toString(),
                        field(Media.DISPLAY_NAME), field(Media.TITLE), field(Media.ARTIST),
                        field(Media.ALBUM), field(Media.DURATION)?.toLongOrNull(), folder,
                        field(Media.DATE_ADDED)?.toLongOrNull(), field(Media.ALBUM_ID)?.toLongOrNull(),
                        if (Build.VERSION.SDK_INT >= 30) field(Media.ALBUM_ARTIST) else null,
                        if (Build.VERSION.SDK_INT >= 30) field(Media.GENRE) else genres[id],
                        field(Media.YEAR)?.toIntOrNull(), field(Media.TRACK)?.toIntOrNull(),
                        if (Build.VERSION.SDK_INT >= 30) field(Media.DISC_NUMBER)?.substringBefore('/')?.toIntOrNull() else null,
                        field(Media.COMPOSER)
                    ).track()?.let { track ->
                        revisions[track.mediaUri] = ArtworkRevision(
                            track.artworkUri, field(Media.DATE_MODIFIED)?.toLongOrNull(),
                            if (Build.VERSION.SDK_INT >= 30) field(Media.GENERATION_MODIFIED)?.toLongOrNull() else null
                        )
                        result.add(track)
                    }
                }
                result
            } ?: error("Media storage unavailable")
    }

    private suspend fun legacyGenres() = buildMap<Long, String> {
        try {
            resolver.query(Genres.EXTERNAL_CONTENT_URI, arrayOf(Genres._ID, Genres.NAME),
                null, null, null)?.use { genres ->
                while (genres.moveToNext()) {
                    currentCoroutineContext().ensureActive()
                    val name = genres.getString(1) ?: continue
                    val uri = Genres.Members.getContentUri("external", genres.getLong(0))
                    resolver.query(uri, arrayOf(Genres.Members.AUDIO_ID), null, null, null)
                        ?.use { members -> while (members.moveToNext()) put(members.getLong(0), name) }
                }
            }
        } catch (exception: RuntimeException) {
            currentCoroutineContext().ensureActive()
            // Genre indexing is optional. Keep all other metadata if this provider omits it.
        }
    }
}
