package com.moosich.player

import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.moosich.player.core.theme.material.ResonanceTrackRow
import com.moosich.player.core.theme.material.ResonanceIconButton
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CardDeviceTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    @Test fun rowAndOverflowKeepDistinctTouchAndAccessibilityActions() {
        var opens = 0
        var menus = 0
        screen.runOnUiThread {
            screen.activity.setContent {
                ResonanceTrackRow("Quiet Satellites", "Mira Solen", Modifier.testTag("track"),
                    playingLabel = "Playing", onClick = { opens++ }, action = {
                        ResonanceIconButton(Icons.Rounded.MoreHoriz, "More", { menus++ })
                    })
            }
        }
        val row = screen.onNodeWithTag("track")
        row.assertTextEquals("Playing", "Quiet Satellites", "Mira Solen").assertHeightIsAtLeast(48.dp)
        screen.onNodeWithContentDescription("More").performTouchInput { click() }
        screen.runOnIdle { assertEquals(0, opens); assertEquals(1, menus) }
        row.performClick()
        screen.runOnIdle { assertEquals(1, opens); assertEquals(1, menus) }
    }
}
