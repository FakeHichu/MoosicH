package com.moosich.player.data.library

import android.app.Application
import com.moosich.player.repository.LibraryRepository
import com.moosich.player.repository.LibraryRepositoryImpl
import com.moosich.player.repository.PlaylistRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class CollectionPersistenceTest {
    @Test fun orderedTracksHistoryAndFavoritesSurviveRepositoryRecreation() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val first = TrackMapper(1, "content://audio/1", "one.mp3", null,
            null, null, 1000, "Records", null).track()!!
        val second = first.copy(trackId = 2, mediaUri = "content://audio/2")
        val available = MutableStateFlow(listOf(first, second))
        val library = object : LibraryRepository by LibraryRepositoryImpl(context) {
            override val observeTracks = available
        }
        val writer = PlaylistRepositoryImpl(context, library)
        val list = writer.createPlaylist("Mix")
        writer.addTracks(list.id, listOf(first, first, second))
        writer.reorderTrack(list.id, 1, 0)
        writer.renamePlaylist(list.id, "New mix")
        writer.addFavorite(first)
        writer.addFavorite(first)
        writer.recordPlay(second)
        writer.recordPlay(first)
        writer.recordPlay(second)

        val reader = PlaylistRepositoryImpl(context, library)
        val backup = writer.snapshot()
        reader.restore(backup, replace = true)
        reader.restore(backup, replace = false)
        assertEquals(backup.playlists, reader.snapshot().playlists)
        assertEquals(backup.history, reader.snapshot().history)
        assertEquals(backup.favorites, reader.snapshot().favorites)
        val saved = reader.observePlaylists().first().single()
        assertEquals("New mix", saved.name)
        assertEquals(listOf(second.mediaUri, first.mediaUri), saved.trackUris)
        assertEquals(listOf(first), reader.observeFavorites().first())
        assertTrue(reader.isFavorite(first.mediaUri))
        assertEquals(listOf(second, first), reader.observeMostPlayed().first())
        assertEquals(2, reader.observeRecentlyPlayed().first().size)
        available.value = listOf(second)
        assertTrue(reader.observeFavorites().first().isEmpty())
        assertEquals(saved, reader.observePlaylists().first().single())
        reader.removeTrackFromPlaylist(saved.id, first.mediaUri)
        assertEquals(listOf(second.mediaUri), reader.observePlaylists().first().single().trackUris)
        reader.deletePlaylist(saved.id)
        reader.removeFavorite(first.mediaUri)
        assertTrue(reader.observePlaylists().first().isEmpty())
        assertFalse(reader.isFavorite(first.mediaUri))
    }
}
