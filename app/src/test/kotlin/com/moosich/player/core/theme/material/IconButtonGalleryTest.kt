package com.moosich.player.core.theme.material

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w420dp-h960dp-xhdpi")
class IconButtonGalleryTest : NativeGalleryHost() {
    @Config(qualifiers = "w780dp-h680dp-xhdpi")
    @Test fun styles() {
        val scene = playerScenes().first()
        ui.setContent { StyleGallery(scene) }
        ui.onAllNodes(hasClickAction()).assertCountEquals(44)
        saveGallery("icon-button-styles")
    }

    @Config(qualifiers = "w700dp-h790dp-xhdpi")
    @Test fun materials() {
        val scenes = playerScenes()
        ui.setContent { ButtonMaterials(scenes) }
        ui.onAllNodes(hasClickAction()).assertCountEquals(24)
        saveGallery("icon-button-materials")
    }

    @Config(qualifiers = "w650dp-h710dp-xhdpi")
    @Test fun states() {
        val scene = playerScenes().first()
        val sources = List(16) { MutableInteractionSource() }
        ui.setContent { StateGallery(scene, sources) }
        ui.runOnIdle {
            for (row in sources.chunked(4)) {
                assertTrue(row[1].tryEmit(PressInteraction.Press(Offset.Zero)))
                assertTrue(row[2].tryEmit(FocusInteraction.Focus()))
            }
        }
        ui.onAllNodes(isNotEnabled()).assertCountEquals(6)
        saveGallery("icon-button-states")
    }

    @Config(qualifiers = "w480dp-h860dp-xhdpi")
    @Test fun transport() {
        val scene = playerScenes().first()
        ui.setContent { TransportGallery(scene) }
        ui.onAllNodesWithContentDescription("Play").assertCountEquals(3)
        saveGallery("icon-button-transport")
    }

    @Test fun players() {
        val scenes = playerScenes()
        val current = mutableStateOf(scenes.first())
        ui.setContent { ControlsPlayer(current.value) }
        for ((index, file) in listOf("player-controls-v1", "player-controls-v1-light").withIndex()) {
            ui.runOnIdle { current.value = scenes[index] }
            ui.onNodeWithContentDescription("Play").assertIsDisplayed()
            ui.onNodeWithContentDescription("Queue").assertIsDisplayed()
            saveGallery(file)
        }
    }
}
