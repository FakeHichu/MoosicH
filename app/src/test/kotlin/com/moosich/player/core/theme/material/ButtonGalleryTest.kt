package com.moosich.player.core.theme.material

import android.graphics.Paint
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w420dp-h960dp-xhdpi")
class ButtonGalleryTest : NativeGalleryHost() {
    @Config(qualifiers = "w760dp-h640dp-xhdpi")
    @Test fun family() {
        val scene = playerScenes().first()
        ui.setContent { ButtonFamily(scene) }
        ui.onAllNodes(hasClickAction()).assertCountEquals(15)
        ui.onNodeWithText("Save changes").assertIsDisplayed()
        saveGallery("button-family")
    }

    @Config(qualifiers = "w820dp-h530dp-xhdpi")
    @Test fun states() {
        val scene = playerScenes().first()
        val sources = List(20) { MutableInteractionSource() }
        ui.mainClock.autoAdvance = false
        try {
            ui.setContent { ButtonStates(scene, sources) }
            ui.mainClock.advanceTimeByFrame()
            ui.runOnIdle {
                for (row in sources.chunked(5)) {
                    assertTrue(row[1].tryEmit(PressInteraction.Press(Offset.Zero)))
                    assertTrue(row[2].tryEmit(FocusInteraction.Focus()))
                }
            }
            ui.mainClock.advanceTimeBy(480)
            ui.onAllNodes(isNotEnabled()).assertCountEquals(8)
            ui.onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertCountEquals(4)
            saveGallery("button-states")
        } finally {
            ui.mainClock.autoAdvance = true
        }
    }

    @Config(qualifiers = "w920dp-h710dp-xhdpi")
    @Test fun materials() {
        val scenes = playerScenes()
        ui.setContent {
            ButtonMaterials(scenes) { style ->
                ResonanceButton("Customize", {}, Modifier.width(156.dp), style, leadingIcon = Icons.Rounded.Tune)
            }
        }
        ui.onAllNodesWithText("Customize").assertCountEquals(24)
        saveGallery("button-materials")
    }

    @Config(qualifiers = "w884dp-h780dp-xhdpi")
    @Test fun typography() {
        val scene = playerScenes().first()
        val paint = Paint()
        val letters = "இசையை இயக்கு புதிய பட்டியல் பாடல்கள்".filter { it.isLetter() }.toSet()
        println("Tamil base letters missing from native Paint: " + letters.filterNot { paint.hasGlyph(it.toString()) })
        ui.setContent { ButtonTypography(scene) }
        ui.onAllNodesWithText("Details").assertCountEquals(3)[2].assertIsDisplayed()
        saveGallery("button-typography")
    }

    @Test fun albums() {
        val scenes = playerScenes()
        val current = mutableStateOf(scenes.first())
        ui.setContent { AlbumActions(current.value) }
        for ((index, file) in listOf("album-actions-v1", "album-actions-v1-light").withIndex()) {
            ui.runOnIdle { current.value = scenes[index] }
            val play = ui.onNodeWithText("Play album").assertIsDisplayed().getUnclippedBoundsInRoot()
            val shuffle = ui.onNodeWithText("Shuffle").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(play.right < shuffle.left && play.top == shuffle.top)
            ui.onNodeWithText("The Long Way Home").assertIsDisplayed()
            saveGallery(file)
        }
    }

    @Config(qualifiers = "w320dp-h740dp-xhdpi")
    @Test fun narrowAlbumStacksBothActionsAtDoubleScale() {
        val scene = playerScenes().first()
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                AlbumActions(scene)
            }
        }
        val play = ui.onNodeWithText("Play album").performScrollTo().assertIsDisplayed().getUnclippedBoundsInRoot()
        val shuffle = ui.onNodeWithText("Shuffle").getUnclippedBoundsInRoot()
        assertTrue(play.bottom < shuffle.top && play.width == shuffle.width)
        ui.onNodeWithText("Shuffle").performScrollTo().assertIsDisplayed().assertIsEnabled()
    }
}
