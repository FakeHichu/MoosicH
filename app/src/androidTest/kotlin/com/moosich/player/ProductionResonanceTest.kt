package com.moosich.player

import android.os.ParcelFileDescriptor
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.moosich.player.app.AppViewModel
import com.moosich.player.model.RepeatMode
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class ProductionResonanceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun localLibraryDrivesProductionHomeDockAndSinglePlaybackSession() {
        assumeTrue("Requires the disposable 01G.1 MediaStore fixtures",
            InstrumentationRegistry.getArguments().getString("g1Fixture") == "1")
        val vm = ui.runOnIdle { ViewModelProvider(ui.activity)[AppViewModel::class.java] }
        fun waitFor(predicate: () -> Boolean) = ui.waitUntil(15000, predicate)
        fun clickTab(name: String) {
            ui.onNode(hasText(name) and SemanticsMatcher.expectValue(SemanticsProperties.Role,
                androidx.compose.ui.semantics.Role.Tab)).performClick()
        }
        waitFor { vm.library.observeTracks.value.any { it.title == "Soft Meridian" } &&
            vm.library.observeTracks.value.any { it.title == "நிலவொளி" } }
        ui.onNodeWithTag("home-list").performScrollToNode(hasText("Albums"))
        ui.onNodeWithTag("home-album-shelf").performScrollToNode(hasText("Meridian Studies"))
        ui.onNodeWithText("Meridian Studies").assertIsDisplayed().performClick()
        waitFor { ui.onAllNodesWithText("Play all").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithTag("home-list").performScrollToNode(hasText("Recently added"))
        clickTab("Library")
        ui.onNode(hasSetTextAction()).performTextReplacement("Soft Meridian")
        val trackRow = hasText("Soft Meridian") and hasClickAction() and !hasSetTextAction()
        ui.onNodeWithTag("browse-list").performScrollToNode(trackRow)
        ui.onNode(trackRow).performClick()
        waitFor { vm.player.state.value.currentTrack?.title == "Soft Meridian" && vm.player.state.value.isPlaying }
        ui.onNodeWithContentDescription("Close player").performClick()
        ui.onNodeWithContentDescription("Pause").performClick()
        waitFor { !vm.player.state.value.isPlaying }
        ui.onNodeWithContentDescription("Play").performClick()
        waitFor { vm.player.state.value.isPlaying && vm.player.state.value.positionMs > 0 }
        clickTab("Home")
        ui.onNodeWithTag("home-list").performScrollToNode(hasText("Continue listening"))
        ui.onNodeWithText("Continue listening").assertIsDisplayed()
        ui.onNodeWithTag("home-list").performScrollToNode(hasText("Now playing"))
        ui.onNodeWithText("Now playing").assertIsDisplayed()
        assertTrue(vm.player.state.value.isPlaying)
        // Use the existing repository to prepare a two-track queue of MediaStore items.
        val tracks = listOf("Soft Meridian", "நிலவொளி").map { title ->
            vm.library.observeTracks.value.first { it.title == title }
        }
        ui.runOnIdle {
            vm.player.setRepeatMode(RepeatMode.OFF)
            vm.player.setShuffleEnabled(false)
            vm.player.playQueue(tracks, 0)
        }
        waitFor { vm.player.state.value.hasNext && vm.player.state.value.isPlaying }
        ui.onNodeWithContentDescription("Next").performClick()
        waitFor { vm.player.state.value.currentTrack?.title == "நிலவொளி" && vm.player.state.value.isPlaying }
        ui.onNodeWithContentDescription("Next").assertDoesNotExist()
        ui.onNode(SemanticsMatcher("Open player action") {
            it.config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick)?.label == "Open player"
        }).assertTextContains("நிலவொளி").performClick()
        ui.onNodeWithContentDescription("Next").assertIsNotEnabled()
        val midpoint = vm.player.state.value.durationMs / 2
        assertTrue(midpoint > 0)
        ui.onNodeWithContentDescription("Seek").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(.5f) }
        waitFor { vm.player.state.value.positionMs in (midpoint - 1000)..(midpoint + 5000) }
        ui.onNodeWithContentDescription("Queue").performScrollTo()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Track 2 of 2"))
            .performClick()
        ui.onNodeWithText("Track 2 of 2").assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").performClick()
        assertTrue(vm.player.state.value.isPlaying)
        ui.onNodeWithContentDescription("Close player").performClick()
        ui.onNodeWithTag("home-list").performScrollToNode(hasText("Browse library"))
        ui.onNodeWithText("Browse library").assertIsDisplayed()
        shell("input keyevent KEYCODE_HOME")
        waitFor { ui.activityRule.scenario.state == Lifecycle.State.CREATED }
        shell("am start -W -n com.moosich.player/.MainActivity")
        waitFor { ui.activityRule.scenario.state == Lifecycle.State.RESUMED }
        waitFor { vm.player.state.value.currentTrack?.title == "நிலவொளி" && vm.player.state.value.isPlaying }
        ui.onNodeWithContentDescription("Pause").assertIsDisplayed()
        ui.runOnIdle { vm.player.clearQueue() }
        waitFor { vm.player.state.value.queue.isEmpty() }
    }

    private fun shell(command: String) {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command)).use { it.readBytes() }
    }
}
