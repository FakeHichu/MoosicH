package com.moosich.player.core.theme.material

import android.graphics.Paint
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateOf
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
class CardGalleryTest : NativeGalleryHost() {
    @Test @Config(qualifiers = "w920dp-h890dp-xhdpi")
    fun family() {
        val scene = playerScenes().first()
        val records = browsingRecords(browsingCovers())
        ui.setContent { CardFamily(scene, records) }
        ui.onNodeWithText("Favorites").assertIsDisplayed()
        ui.onNodeWithText(records[1].artist).assertIsDisplayed()
        saveGallery("card-family")
    }

    @Test @Config(qualifiers = "w740dp-h780dp-xhdpi")
    fun environments() {
        val scenes = playerScenes()
        val covers = browsingCovers()
        ui.setContent {
            CardEnvironments(scenes[0], scenes[1], scenes[2], covers[1], covers[5], covers.last())
        }
        ui.onNodeWithText("Off the Air").assertIsDisplayed()
        ui.onNodeWithText("Paper Signals").assertIsDisplayed()
        saveGallery("card-environments")
    }

    @Test @Config(qualifiers = "w670dp-h960dp-xhdpi")
    fun accessibility() {
        val scene = playerScenes().first()
        val records = browsingRecords(browsingCovers())
        val paint = Paint()
        val letters = "நிலவொளி இனிய இரவு என் பாடல்கள் தமிழில்".filter { it.isLetter() }.toSet()
        assertTrue(letters.all { paint.hasGlyph(it.toString()) })
        ui.setContent { CardTypography(scene, records) }
        ui.onAllNodesWithText("நிலவொளி").assertCountEquals(2)
        ui.onAllNodesWithText("என் பாடல்கள்", useUnmergedTree = true).assertCountEquals(2)[1].assertIsDisplayed()
        saveGallery("card-accessibility")
    }

    @Test fun home() {
        val scenes = playerScenes()
        val records = browsingRecords(browsingCovers())
        val sample = mutableStateOf(scenes[0])
        val editorial = mutableStateOf(false)
        lateinit var state: androidx.compose.foundation.lazy.LazyListState
        ui.setContent {
            state = rememberLazyListState()
            HomeSpecimen(sample.value, records, state, editorial.value)
        }
        for ((index, mode) in listOf("dark", "light").withIndex()) {
            ui.runOnIdle { sample.value = scenes[index] }
            ui.onNodeWithTag("home-scroll").performScrollToIndex(0)
            ui.onNodeWithText("Recently played").assertIsDisplayed()
            ui.onNodeWithText("Resume").assertIsDisplayed()
            saveGallery("home-v1-$mode")
            ui.onNodeWithTag("home-scroll").performScrollToIndex(1)
            ui.onNodeWithText("Recently added").assertIsDisplayed()
            ui.onNodeWithText("Playlists").assertIsDisplayed()
            saveGallery("home-v1-$mode-scrolled")
        }
        ui.runOnIdle { sample.value = scenes[0]; editorial.value = true }
        ui.onNodeWithTag("home-scroll").performScrollToIndex(0)
        ui.onNodeWithText("Soft Meridian").assertIsDisplayed()
        saveGallery("home-v1-editorial")
    }

    @Test fun library() {
        val scene = playerScenes()[1]
        val records = browsingRecords(browsingCovers())
        ui.setContent { LibrarySpecimen(scene, records) }
        ui.onNodeWithText("Playing").assertIsDisplayed()
        ui.onAllNodesWithText(records[5].title)[0].assertIsDisplayed()
        ui.onNodeWithContentDescription("Favorite").assertIsOn()
        saveGallery("library-v1")
    }
}
