package com.moosich.player

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.moosich.player.core.theme.material.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class IconButtonDeviceTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    @Test fun actionAndToggleExposeDistinctAccessibleTargets() {
        var calls = 0
        screen.runOnUiThread {
            screen.activity.setContent {
                var checked by remember { mutableStateOf(false) }
                Row {
                    ResonanceIconButton(Icons.Rounded.PlayArrow, "Listen", { calls++ },
                        size = IconButtonSize.COMPACT, enabled = !checked)
                    ResonanceIconToggleButton(Icons.Rounded.FavoriteBorder, Icons.Rounded.Favorite,
                        "Favorite", checked, { checked = it })
                }
            }
        }
        val action = screen.onNodeWithContentDescription("Listen")
        action.assertWidthIsEqualTo(48.dp).assertHeightIsEqualTo(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performTouchInput { click() }
        screen.onNodeWithContentDescription("Favorite").assertIsOff().performClick().assertIsOn()
        action.assertIsNotEnabled().performTouchInput { click() }
        screen.runOnIdle { assertEquals(1, calls) }
    }
}
