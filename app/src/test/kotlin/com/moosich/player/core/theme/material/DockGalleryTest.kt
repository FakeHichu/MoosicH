package com.moosich.player.core.theme.material

import android.graphics.Paint
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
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
class DockGalleryTest : NativeGalleryHost() {
    @Test @Config(qualifiers = "w1140dp-h520dp-xhdpi")
    fun comparison() {
        val scene = playerScenes().first()
        ui.setContent { DockComparison(scene) }
        ui.onAllNodesWithText("Soft Meridian").assertCountEquals(3)
        ui.onAllNodesWithContentDescription("Pause").assertCountEquals(3)
        saveGallery("dock-comparison")
    }

    @Test fun homeCompositions() {
        val scene = playerScenes().first()
        val records = browsingRecords(browsingCovers())
        val study = mutableStateOf(DockStudy.UNIFIED)
        ui.setContent {
            DockedBrowse(scene, records, rememberLazyListState(), study.value,
                insets = WindowInsets(bottom = 20.dp))
        }
        for ((index, name) in listOf("unified", "twin", "island").withIndex()) {
            ui.runOnIdle { study.value = DockStudy.entries[index] }
            ui.onNodeWithText("Continue listening").assertIsDisplayed()
            ui.onAllNodesWithText("Home").assertCountEquals(1)[0].assertIsSelected()
            saveGallery("home-$name-dock")
            ui.onNodeWithTag("home-scroll").performScrollToIndex(9)
            val last = ui.onNodeWithText(records.last().title).assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(last.bottom < ui.onNodeWithTag("dock-frame").getUnclippedBoundsInRoot().top)
            ui.onNodeWithTag("home-scroll").performScrollToIndex(0)
        }
    }

    @Test fun lightAndOled() {
        val scenes = playerScenes()
        val records = browsingRecords(browsingCovers())
        val oled = mutableStateOf(false)
        ui.setContent {
            DockedBrowse(scenes[if (oled.value) 2 else 1], records, rememberLazyListState(), DockStudy.UNIFIED,
                variant = if (oled.value) MaterialVariant.OBSIDIAN else MaterialVariant.PEARL,
                insets = WindowInsets(bottom = 20.dp))
        }
        for ((mode, black) in listOf("light" to false, "oled" to true)) {
            ui.runOnIdle { oled.value = black }
            ui.onNodeWithContentDescription("Pause").assertIsDisplayed()
            saveGallery("dock-home-$mode")
        }
    }

    @Test @Config(qualifiers = "w720dp-h1190dp-xhdpi")
    fun playbackStates() {
        val scene = playerScenes().first()
        ui.setContent { DockStates(scene) }
        ui.onAllNodesWithText("Home").assertCountEquals(7)
        ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assertCountEquals(5)
        ui.onNodeWithContentDescription("Loading").assertIsNotEnabled()
        saveGallery("dock-playback-states")
    }

    @Test @Config(qualifiers = "w900dp-h650dp-xhdpi")
    fun accessibility() {
        val scene = playerScenes().first()
        val paint = Paint()
        assertTrue("இனிய இரவு மென்மையான பாடல்கள்".filter { it.isLetter() }.toSet().all { paint.hasGlyph(it.toString()) })
        ui.setContent { DockTypography(scene) }
        for (tab in sampleDestinations) {
            val nodes = ui.onAllNodesWithText(tab.label).assertCountEquals(3)
            for (index in 0..2) nodes[index].assertIsDisplayed()
        }
        saveGallery("dock-accessibility")
    }

    @Test fun library() {
        val scene = playerScenes()[1]
        val records = browsingRecords(browsingCovers())
        ui.setContent {
            DockedBrowse(scene, records, rememberLazyListState(), DockStudy.UNIFIED, library = true,
                variant = MaterialVariant.PEARL, insets = WindowInsets(bottom = 20.dp))
        }
        val scroll = ui.onNodeWithTag("library-scroll")
        scroll.performScrollToIndex(2)
        val row = ui.onNodeWithText(records[5].title).assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(row.bottom < ui.onNodeWithTag("dock-frame").getUnclippedBoundsInRoot().top)
        scroll.performScrollToIndex(0)
        ui.onAllNodesWithText("Library", useUnmergedTree = true).assertCountEquals(2)
        saveGallery("library-dock-v1")
    }
}
