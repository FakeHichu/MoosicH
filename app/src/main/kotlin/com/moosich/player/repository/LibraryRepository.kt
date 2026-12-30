package com.moosich.player.repository

import com.moosich.player.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * LibraryRepository - Repository for accessing the local music library.
 *
 * Provides observable flows for library browsing and operations:
 * - Track listing with full metadata
 * - Album, artist, genre grouping
 * - Folder management
 * - Search functionality
 * - Rating support
 * - Library scanning and refresh
 */
interface LibraryRepository {
    val changes: Flow<Unit>
    val loading: StateFlow<Boolean>
    val error: StateFlow<String?>
    val ratings: Flow<Map<String, Int>>
    val options: Flow<LibraryOptions>
    suspend fun updateOptions(update: (LibraryOptions) -> LibraryOptions)

    /** Observe all tracks in the library as a StateFlow. */
    val observeTracks: StateFlow<List<Track>>

    /** Scan the device's audio collection. Must be called from a suspend context. */
    suspend fun scan(refreshArtwork: Boolean = false)

    /** Observe albums grouped by album artist. */
    val observeAlbums: Flow<List<Track>>

    /** Scan albums from the library. */
    suspend fun scanAlbums()

    /** Observe artists grouped by artist name. */
    val observeArtists: Flow<List<Track>>

    /** Scan artists from the library. */
    suspend fun scanArtists()

    /** Observe genres where metadata is available. */
    val observeGenres: Flow<List<Track>>

    /** Scan genres from the library. */
    suspend fun scanGenres()

    /** Observe folder paths for user-selected locations. */
    val observeFolders: Flow<List<String>>

    /** Add a folder to the monitored locations. */
    suspend fun addFolder(uri: String)

    /** Remove a folder from monitored locations. */
    suspend fun removeFolder(uri: String)

    /** Observe excluded folder paths. */
    val observeExcludedFolders: Flow<List<String>>

    /** Add a path to the exclusion list. */
    suspend fun addExcludedFolder(path: String)

    /** Remove a path from the exclusion list. */
    suspend fun removeExcludedFolder(path: String)

    /** Observe track ratings. */
    val observeRating: (String) -> Flow<Int>

    /** Set a track rating. */
    suspend fun setRating(uri: String, rating: Int)

    /** Search the local library for tracks matching the query. */
    suspend fun search(query: String): List<Track>
}