package com.moosich.player

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.moosich.player.app.AppViewModel
import com.moosich.player.data.library.TrackMapper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class StudioPreviewTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun previewAndLayoutSwitchesLeaveSessionIntact() {
        val vm = ui.runOnIdle { ViewModelProvider(ui.activity)[AppViewModel::class.java] }
        // After actual playback Media3 can prepare a paused queue. Use readable
        // sources on the fixture AVD so error recovery cannot remove a fake URI.
        val tracks = if (InstrumentationRegistry.getArguments().getString("g1Fixture") == "1") {
            val titles = listOf("Soft Meridian", "Wild Fern", "Apricot Signal")
            ui.waitUntil(15000) {
                val available = vm.library.observeTracks.value
                titles.all { title -> available.any { it.title == title } }
            }
            titles.map { title -> vm.library.observeTracks.value.first { it.title == title } }
        } else (1..3).map {
            TrackMapper(it.toLong(), "content://media/external/audio/media/$it", null,
                "Track $it", "Artist", "Album", 90000, null, null).track()!!
        }
        ui.waitUntil(10000) { vm.skinSelection.value != null }
        val original = requireNotNull(vm.skinSelection.value).skin
        try {
            // The controller initially predicts index zero while a shuffled timeline is being installed.
            ui.runOnIdle { vm.player.setShuffleEnabled(false) }
            ui.runOnIdle { vm.player.enqueue(tracks) }
            ui.waitUntil(10000) { vm.player.state.value.queue.size == tracks.size }
            val initialTrack = requireNotNull(vm.player.state.value.currentTrack)
            ui.onNodeWithText("Skins").performClick()
            ui.onAllNodesWithText("Edit").onFirst().performClick()
            ui.onNodeWithText("Preview & compare").performScrollTo().performClick()
            ui.onNodeWithText("Compare").performClick()
            for (page in listOf("Mini", "Queue", "Player")) {
                ui.onNodeWithText(page).performClick()
                ui.onNodeWithContentDescription("$page preview of", substring = true).performTouchInput { click() }
                ui.waitForIdle()
                assertEquals(page, initialTrack, vm.player.state.value.currentTrack)
            }
            ui.onNodeWithContentDescription("Back from preview").performClick()
            ui.onNodeWithContentDescription("Discard changes").performClick()
            assertEquals(original.id, vm.skinSelection.value?.skin?.id)
            assertEquals(initialTrack, vm.player.state.value.currentTrack)
            ui.onNodeWithText(initialTrack.title).performClick()
            for (id in listOf("spindle", "verse", "setlist")) {
                runBlocking { vm.skins.setActiveSkin(id) }
                ui.waitUntil(10000) { vm.skinSelection.value?.skin?.id == id }
                ui.onNodeWithText(requireNotNull(vm.skinSelection.value).skin.name).assertExists()
                ui.onNodeWithContentDescription("Next").assertExists()
                assertEquals(tracks.map { it.mediaUri }, vm.player.state.value.queue.map { it.mediaUri })
                assertFalse(vm.player.state.value.isPlaying)
            }
        } finally {
            runBlocking { vm.skins.setActiveSkin(original.id) }
            ui.runOnIdle { vm.player.clearQueue() }
        }
    }
}
