package com.moosich.player

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.moosich.player.core.theme.material.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class DockDeviceTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    @Test fun playbackAndDestinationTouchesStayIndependent() {
        val events = mutableListOf<String>()
        screen.runOnUiThread {
            screen.activity.setContent {
                ResonanceDock { appearance ->
                    Column {
                        ResonanceMiniPlayer(DockTrack("நிலவொளி", "Mira Solen", true),
                            DockPlaybackLabels("Open player", "Play", "Pause", "Next", "Loading"), appearance,
                            onExpand = { events.add("expand") }, onTogglePlayback = { events.add("pause") },
                            onNext = { events.add("next") }, nextEnabled = false)
                        ResonanceNavigationDock(listOf(
                            DockDestination("home", "Home", Icons.Rounded.Home),
                            DockDestination("library", "Library", Icons.Rounded.LibraryMusic)),
                            "home", { events.add(it) }, appearance)
                    }
                }
            }
        }
        screen.onNodeWithContentDescription("Pause").assertHeightIsAtLeast(48.dp).performTouchInput { click() }
        screen.onNodeWithContentDescription("Next").assertIsNotEnabled().performTouchInput { click() }
        screen.onNodeWithText("நிலவொளி").performClick()
        screen.onNodeWithText("Library").performTouchInput { click() }
        screen.onNodeWithText("Home").assertIsSelected()
        screen.runOnIdle { assertEquals(listOf("pause", "expand", "library"), events) }
    }
}
