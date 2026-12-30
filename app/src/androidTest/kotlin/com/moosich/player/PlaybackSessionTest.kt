package com.moosich.player

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

// Exercise Android's real service binding and controller events on a clean test install.
class PlaybackSessionTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun realSessionKeepsControllerMiniPlayerAndQueueInSync() {
        val player = ui.runOnIdle {
            androidx.lifecycle.ViewModelProvider(ui.activity)[com.moosich.player.app.AppViewModel::class.java].player
        }
        val songs = (1..3).map { id ->
            com.moosich.player.data.library.TrackMapper(
                id.toLong(), "content://media/external/audio/media/$id", null,
                "Item $id", "Test artist", "Test album", 90000, null, null
            ).track()!!
        }
        // Manipulate the real session timeline without opening a decoder for test URIs.
        fun awaitController(check: () -> Boolean) {
            ui.waitUntil(10000, check)
        }
        ui.runOnIdle { player.enqueue(songs) }
        awaitController { player.state.value.queue.size == 3 }
        val openMiniPlayer = SemanticsMatcher("Open player action") {
            it.config.getOrNull(SemanticsActions.OnClick)?.label == "Open player"
        }
        ui.onNode(hasText("Item 1") and openMiniPlayer).performClick()
        ui.onNodeWithContentDescription("Queue").performScrollTo().performClick()
        ui.onNodeWithText("Item 3").assertExists()
        ui.runOnIdle {
            player.moveQueueItem(2, 1)
            player.setRepeatMode(com.moosich.player.model.RepeatMode.ALL)
            player.setShuffleEnabled(true)
        }
        awaitController {
            val state = player.state.value
            state.queue[1].title == "Item 3" && state.shuffleEnabled &&
                state.repeatMode == com.moosich.player.model.RepeatMode.ALL
        }
        ui.onNodeWithContentDescription("Remove Item 2").performClick()
        awaitController { player.state.value.queue.size == 2 }
        ui.runOnIdle { player.clearQueue() }
        awaitController { player.state.value.queue.isEmpty() }
        ui.onNodeWithText("The queue is empty").assertExists()
    }
}
