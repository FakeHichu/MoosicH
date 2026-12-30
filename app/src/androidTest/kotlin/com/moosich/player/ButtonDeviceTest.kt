package com.moosich.player

import androidx.activity.compose.setContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.*
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.moosich.player.core.theme.material.ResonanceButton
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ButtonDeviceTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    @Test fun loadingGuardsTheSingleActionUntilCompletion() {
        val busy = mutableStateOf(false)
        var calls = 0
        screen.runOnUiThread {
            screen.activity.setContent {
                ResonanceButton("இசையை இயக்கு", { calls++; busy.value = true },
                    loading = busy.value, leadingIcon = Icons.Rounded.PlayArrow)
            }
        }
        screen.onAllNodes(hasClickAction()).assertCountEquals(1)
        val button = screen.onNodeWithText("இசையை இயக்கு")
        val rest = button.assertHeightIsAtLeast(52.dp).getUnclippedBoundsInRoot()
        button.performTouchInput { click() }
        button.assertIsNotEnabled().assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
        assertEquals(rest, button.getUnclippedBoundsInRoot())
        button.performTouchInput { click() }
        button.performSemanticsAction(SemanticsActions.OnClick)
        screen.runOnIdle { assertEquals(1, calls); busy.value = false }
        button.assertIsEnabled().performClick()
        screen.runOnIdle { assertEquals(2, calls) }
    }
}
