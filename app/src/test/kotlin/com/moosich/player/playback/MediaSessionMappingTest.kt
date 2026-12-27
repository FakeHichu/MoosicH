package com.moosich.player.playback

import android.app.Application
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.media3.common.MediaItem
import com.moosich.player.R
import com.moosich.player.model.SourceType
import com.moosich.player.model.Track
import com.moosich.player.playback.app.mediaItem
import com.moosich.player.playback.app.track
import com.moosich.player.playback.widget.PlaybackWidget
import com.moosich.player.playback.widget.WidgetState
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class MediaSessionMappingTest {
    private val song = Track(
        42, "content://media/external/audio/media/42", SourceType.LOCAL, "Title", "Artist",
        "Album artist", "Record", "Genre", 2025, 2, 1, 122_000, 60, 300,
        "content://media/external/audio/albumart/300"
    )

    @Test fun controllerBundleRetainsTrackAndPlayNextIntent() {
        val sent = song.mediaItem(playNext = true)
        val received = MediaItem.CREATOR.fromBundle(sent.toBundle())
        assertNull(received.localConfiguration)
        assertEquals(song, received.track())
        assertTrue(received.mediaMetadata.extras!!.getBoolean("playNext"))
        assertEquals(song.mediaUri, received.buildUpon().setUri(received.mediaId).build().localConfiguration!!.uri.toString())
    }

    @Test fun widgetRendersSessionAndEmptyStates() {
        val app = RuntimeEnvironment.getApplication()
        fun render(state: WidgetState) = PlaybackWidget.views(app, state, null).apply(app, FrameLayout(app))
        val playing = render(WidgetState(song, true, true))
        assertEquals(song.title, playing.findViewById<TextView>(R.id.widget_title).text.toString())
        assertEquals(song.artist, playing.findViewById<TextView>(R.id.widget_artist).text.toString())
        assertEquals("Pause", playing.findViewById<View>(R.id.widget_toggle).contentDescription)
        assertEquals(View.VISIBLE, playing.findViewById<View>(R.id.widget_next).visibility)
        val empty = render(WidgetState(null, false, false))
        assertEquals(View.GONE, empty.findViewById<View>(R.id.widget_toggle).visibility)
        assertEquals(View.GONE, empty.findViewById<View>(R.id.widget_next).visibility)
    }
}
