package com.moosich.player.repository

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.OpenableColumns
import com.moosich.player.data.library.CollectionDatabase
import com.moosich.player.data.library.M3uParser
import com.moosich.player.data.library.PlaylistRules
import com.moosich.player.model.Playlist
import com.moosich.player.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import java.io.IOException

class PlaylistRepositoryImpl(context: Context, private val library: LibraryRepository) : PlaylistRepository {
    private val db = CollectionDatabase(context.applicationContext)
    private val resolver = context.applicationContext.contentResolver
    private val revision = MutableStateFlow(0L)

    private suspend fun <T> write(action: SQLiteDatabase.() -> T): T = withContext(Dispatchers.IO) {
        val database = db.writableDatabase
        database.beginTransaction()
        val result = try {
            database.action().also { database.setTransactionSuccessful() }
        } finally {
            database.endTransaction()
        }
        revision.update { it + 1 }
        result
    }

    private fun SQLiteDatabase.strings(sql: String, vararg args: String) =
        rawQuery(sql, args).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }

    override fun observePlaylists(): Flow<List<Playlist>> = revision.map {
        val database = db.readableDatabase
        database.rawQuery("""SELECT p.id, p.name, p.created, e.uri FROM playlist p
            LEFT JOIN entry e ON p.id=e.playlist ORDER BY p.id DESC, e.position""", null).use { cursor ->
            buildList {
                var id = -1L
                var entries = mutableListOf<String>()
                while (cursor.moveToNext()) {
                    val next = cursor.getLong(0)
                    if (id != next) {
                        id = next
                        entries = mutableListOf()
                        add(Playlist(id, cursor.getString(1), cursor.getLong(2), entries))
                    }
                    cursor.getString(3)?.let(entries::add)
                }
            }
        }
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    private fun validName(name: String) = name.trim().also { require(it.length in 1..128) }

    private fun SQLiteDatabase.replace(id: Long, uris: List<String>) {
        delete("entry", "playlist=?", arrayOf(id.toString()))
        compileStatement("INSERT INTO entry(playlist,uri,position) VALUES(?,?,?)").use { insert ->
            insert.bindLong(1, id)
            uris.forEachIndexed { index, uri ->
                insert.bindString(2, uri)
                insert.bindLong(3, index.toLong())
                insert.executeInsert()
            }
        }
    }

    override suspend fun saveQueueAsPlaylist(name: String, tracks: List<Track>) = write {
        val now = System.currentTimeMillis()
        val label = validName(name)
        val id = insertOrThrow("playlist", null, ContentValues().apply {
            put("name", label)
            put("created", now)
        })
        val uris = PlaylistRules.append(emptyList(), tracks.map(Track::mediaUri))
        replace(id, uris)
        Playlist(id, label, now, uris)
    }

    override suspend fun createPlaylist(name: String) = saveQueueAsPlaylist(name, emptyList())

    override suspend fun renamePlaylist(id: Long, name: String) {
        write { update("playlist", ContentValues().apply { put("name", validName(name)) }, "id=?", arrayOf(id.toString())) }
    }

    override suspend fun deletePlaylist(id: Long) {
        write { delete("playlist", "id=?", arrayOf(id.toString())) }
    }

    private suspend fun edit(id: Long, transform: (List<String>) -> List<String>) = write {
        val previous = strings("SELECT uri FROM entry WHERE playlist=? ORDER BY position", id.toString())
        val updated = transform(previous)
        if (updated != previous) replace(id, updated)
    }

    override suspend fun addTracks(id: Long, tracks: List<Track>) =
        edit(id) { PlaylistRules.append(it, tracks.map(Track::mediaUri)) }

    override suspend fun addTrackToPlaylist(playlistId: Long, track: Track) = addTracks(playlistId, listOf(track))
    override suspend fun removeTrackFromPlaylist(playlistId: Long, trackUri: String) = edit(playlistId) { it - trackUri }
    override suspend fun reorderTrack(playlistId: Long, from: Int, to: Int) =
        edit(playlistId) { PlaylistRules.reorder(it, from, to) }

    override suspend fun addFavorite(track: Track) = write {
        execSQL("INSERT OR IGNORE INTO favorite VALUES (?,?)", arrayOf(track.mediaUri, System.currentTimeMillis()))
    }

    override suspend fun removeFavorite(trackUri: String) {
        write { delete("favorite", "uri=?", arrayOf(trackUri)) }
    }

    override suspend fun isFavorite(trackUri: String) = withContext(Dispatchers.IO) {
        db.readableDatabase.strings("SELECT uri FROM favorite WHERE uri=?", trackUri).isNotEmpty()
    }

    suspend fun recordPlay(track: Track) = write {
        execSQL("INSERT INTO history VALUES (?,?,?)", arrayOf(track.mediaUri, track.trackId, System.currentTimeMillis()))
    }

    private fun ordered(sql: String, limit: Int = Int.MAX_VALUE) =
        revision.map { db.readableDatabase.strings(sql) }.distinctUntilChanged()
            .combine(library.observeTracks) { uris, tracks -> PlaylistRules.resolve(uris, tracks, limit) }
            .flowOn(Dispatchers.IO)

    override fun observeFavorites() = ordered("SELECT uri FROM favorite ORDER BY added DESC")
    override fun observeMostPlayed(limit: Int) =
        ordered("SELECT uri FROM history GROUP BY uri ORDER BY COUNT(*) DESC, MAX(played) DESC", limit)
    override fun observeRecentlyPlayed(limit: Int) =
        ordered("SELECT uri FROM history GROUP BY uri ORDER BY MAX(played) DESC", limit)
    override fun observeRecentlyAdded(days: Int, limit: Int) = library.observeTracks.map {
        PlaylistRules.recent(it, days, limit, System.currentTimeMillis() / 1000L)
    }.flowOn(Dispatchers.Default)

    override fun observeTopRated(minRating: Int, limit: Int) =
        combine(library.observeTracks, library.ratings) { tracks, ratings ->
            tracks.filter { (ratings[it.mediaUri] ?: 0) >= minRating }
                .sortedByDescending { ratings[it.mediaUri] }.take(limit)
        }.flowOn(Dispatchers.Default)

    override suspend fun importM3u(uri: String): Playlist = withContext(Dispatchers.IO) {
        val source = Uri.parse(uri)
        val name = resolver.query(source, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }?.substringBeforeLast('.')?.trim()?.take(128)?.takeIf { it.isNotEmpty() } ?: "Imported"
        val text = resolver.openInputStream(source)?.use { stream ->
            val input = stream.bufferedReader()
            val buffer = CharArray(8192)
            buildString {
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (length + count > 4 * 1024 * 1024) throw IOException("Playlist too large")
                    append(buffer, 0, count)
                }
            }
        } ?: throw IOException("Unreadable playlist")
        val result = M3uParser.match(M3uParser.parse(text), library.observeTracks.value)
        saveQueueAsPlaylist(name, result.matched).copy(criteria = mapOf("skipped" to result.skipped))
    }

    override suspend fun exportPlaylist(playlistId: Long, destinationUri: String) = withContext(Dispatchers.IO) {
        val list = observePlaylists().first().first { it.id == playlistId }
        val text = M3uParser.export(list.trackUris, library.observeTracks.value)
        val stream = resolver.openOutputStream(Uri.parse(destinationUri), "wt") ?: throw IOException("Write failed")
        stream.use { it.write(text.toByteArray()) }
    }

    suspend fun snapshot(): CollectionSnapshot = withContext(Dispatchers.IO) {
        val database = db.readableDatabase
        database.beginTransactionNonExclusive()
        try {
            val lists = database.rawQuery("SELECT id, name, created FROM playlist ORDER BY id", null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val uris = database.strings("SELECT uri FROM entry WHERE playlist=? ORDER BY position",
                            cursor.getString(0))
                        add(SavedList(cursor.getString(1), cursor.getLong(2), uris))
                    }
                }
            }
            val favorites = database.rawQuery("SELECT uri, added FROM favorite", null).use { cursor ->
                buildMap { while (cursor.moveToNext()) put(cursor.getString(0), cursor.getLong(1)) }
            }
            val history = database.rawQuery("SELECT uri, track, played FROM history ORDER BY played DESC LIMIT 1000",
                null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(PlayEvent(cursor.getString(0), cursor.getLong(1), cursor.getLong(2)))
                }
            }
            database.setTransactionSuccessful()
            CollectionSnapshot(lists, favorites, history)
        } finally {
            database.endTransaction()
        }
    }

    suspend fun restore(data: CollectionSnapshot, replace: Boolean) = write {
        if (replace) {
            delete("playlist", null, null)
            delete("favorite", null, null)
            delete("history", null, null)
        }
        for (list in data.playlists) {
            val label = validName(list.name)
            val match = strings("SELECT id FROM playlist WHERE name=? AND created=? LIMIT 1",
                label, list.created.toString())
            if (match.isNotEmpty()) continue
            val id = insertOrThrow("playlist", null, ContentValues().apply {
                put("name", label)
                put("created", list.created)
            })
            replace(id, list.uris.distinct())
        }
        data.favorites.forEach { (uri, added) ->
            execSQL("INSERT OR IGNORE INTO favorite VALUES (?,?)", arrayOf(uri, added))
        }
        // Preserve repeated listens even when a clock reports the same millisecond.
        val occurrences = mutableMapOf<PlayEvent, Int>()
        for (event in data.history.take(1000)) {
            val ordinal = (occurrences[event] ?: 0) + 1
            occurrences[event] = ordinal
            execSQL("""INSERT INTO history(uri,track,played) SELECT ?,?,?
                WHERE (SELECT COUNT(*) FROM history WHERE uri=? AND track=? AND played=?) < ?""",
                arrayOf(event.uri, event.track, event.played, event.uri, event.track, event.played, ordinal))
        }
    }
}
