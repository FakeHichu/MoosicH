package com.moosich.player.repository

import com.moosich.player.model.Playlist
import com.moosich.player.model.Track
import kotlinx.coroutines.flow.Flow

interface PlaylistRepository {
    suspend fun addTracks(id: Long, tracks: List<Track>)
    fun observePlaylists(): Flow<List<Playlist>>
    suspend fun createPlaylist(name: String): Playlist
    suspend fun renamePlaylist(id: Long, name: String)
    suspend fun deletePlaylist(id: Long)
    suspend fun addTrackToPlaylist(playlistId: Long, track: Track)
    suspend fun removeTrackFromPlaylist(playlistId: Long, trackUri: String)
    suspend fun reorderTrack(playlistId: Long, from: Int, to: Int)
    suspend fun saveQueueAsPlaylist(name: String, tracks: List<Track>): Playlist
    fun observeFavorites(): Flow<List<Track>>
    suspend fun addFavorite(track: Track)
    suspend fun removeFavorite(trackUri: String)
    suspend fun isFavorite(trackUri: String): Boolean
    fun observeMostPlayed(limit: Int = 50): Flow<List<Track>>
    fun observeRecentlyPlayed(limit: Int = 50): Flow<List<Track>>
    fun observeRecentlyAdded(days: Int = 30, limit: Int = 100): Flow<List<Track>>
    fun observeTopRated(minRating: Int = 4, limit: Int = 100): Flow<List<Track>>
    suspend fun importM3u(uri: String): Playlist
    suspend fun exportPlaylist(playlistId: Long, destinationUri: String): Unit
}
