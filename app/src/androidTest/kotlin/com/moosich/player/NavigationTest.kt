package com.moosich.player

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class NavigationTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    @Test fun browseAndInspectSkinWithoutChangingUserData() {
        screen.onNodeWithText("Library").performClick()
        screen.onNodeWithText("Search library").performScrollTo().performClick()
        screen.onNode(hasSetTextAction()).performTextInput("absent-search-50392")
        screen.onNodeWithContentDescription("Clear search").performClick()
        screen.onNodeWithText("Playlists").performClick()
        screen.onNodeWithText("New playlist").performClick()
        screen.onNodeWithText("Cancel").performClick()
        screen.onNodeWithText("Skins").performClick()
        screen.onAllNodesWithText("Edit").onFirst().performScrollTo().performClick()
        screen.onNodeWithText("Skin name").assertExists()
        screen.onNodeWithContentDescription("Discard changes").performClick()
        screen.onNodeWithText("Settings").performClick()
        screen.onNodeWithText("Audio and playback").performScrollTo().performClick()
        screen.onNodeWithText("Equalizer").assertExists()
    }
}
