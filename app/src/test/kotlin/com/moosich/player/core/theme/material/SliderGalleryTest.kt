package com.moosich.player.core.theme.material

import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w420dp-h960dp-xhdpi")
class SliderGalleryTest : NativeGalleryHost() {
    private val adjustable = SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)

    @Test @Config(qualifiers = "w1040dp-h560dp-xhdpi")
    fun family() {
        val scene = playerScenes().first()
        ui.setContent { SliderFamily(scene) }
        ui.onAllNodes(adjustable).assertCountEquals(25)
        saveGallery("slider-family")
    }

    @Test @Config(qualifiers = "w850dp-h650dp-xhdpi")
    fun environments() {
        val scenes = playerScenes()
        val monochrome = identityScenes().first { it.name == "Monochrome" }
        ui.setContent { SliderEnvironments(scenes, monochrome) }
        ui.onAllNodes(adjustable).assertCountEquals(18)
        saveGallery("slider-environments")
    }

    @OptIn(ExperimentalComposeUiApi::class)
    @Test @Config(qualifiers = "w650dp-h640dp-xhdpi")
    fun states() {
        val scene = playerScenes().first()
        lateinit var input: InputModeManager
        ui.setContent {
            input = LocalInputModeManager.current
            SliderStates(scene)
        }
        val drag = ui.onNodeWithTag("state-1")
        drag.performTouchInput { down(center); moveTo(Offset(width * .68f, centerY)) }
        try {
            ui.runOnIdle { input.requestInputMode(InputMode.Keyboard) }
            ui.onNodeWithTag("state-2").performSemanticsAction(SemanticsActions.RequestFocus)
            ui.onNodeWithTag("state-2").assertIsFocused()
            saveGallery("slider-states")
        } finally {
            drag.performTouchInput { cancel() }
        }
    }

    @Test @Config(qualifiers = "w930dp-h600dp-xhdpi")
    fun comparison() {
        val scene = playerScenes().first()
        ui.setContent { SliderComparison(scene) }
        ui.onAllNodesWithContentDescription("Playback position").assertCountEquals(3)
        saveGallery("player-slider-comparison")
    }

    @Test fun players() {
        val scenes = playerScenes()
        val selected = mutableStateOf(scenes[0])
        ui.setContent {
            ControlsPlayer(selected.value) { _, muted ->
                DemoTimeline(remember { DemoScrub() }, SliderStyle.CAPSULE,
                    selected.value.control(IconEmphasis.GLASS), muted)
            }
        }
        for ((i, file) in listOf("player-slider-v1", "player-slider-v1-light").withIndex()) {
            ui.runOnIdle { selected.value = scenes[i] }
            ui.onNodeWithContentDescription("Playback position").assertIsDisplayed()
            ui.onNodeWithText("−2:36").assertIsDisplayed()
            saveGallery(file)
        }
    }

    @Test @Config(qualifiers = "w480dp-h680dp-xhdpi")
    fun settings() {
        val scene = playerScenes().first()
        ui.setContent { SliderSettings(scene) }
        ui.onAllNodes(adjustable).assertCountEquals(5)
        saveGallery("slider-settings")
    }
}
