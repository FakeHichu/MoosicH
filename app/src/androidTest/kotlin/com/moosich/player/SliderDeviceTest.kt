package com.moosich.player

import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.moosich.player.core.theme.material.ResonanceSlider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SliderDeviceTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    @Test fun tapCancellationAndAccessibilityUseTheSameSteppedRange() {
        val value = mutableFloatStateOf(0f)
        var finishes = 0
        screen.runOnUiThread {
            screen.activity.setContent {
                ResonanceSlider(value.floatValue, { value.floatValue = it }, Modifier.testTag("gain"),
                    steps = 23, valueRange = -12f..12f, onValueChangeFinished = { finishes++ },
                    onValueChangeCancelled = { value.floatValue = 0f })
            }
        }
        val slider = screen.onNodeWithTag("gain").assertHeightIsAtLeast(48.dp)
        slider.performTouchInput { click(Offset(width - 1f, centerY)) }
        slider.assertRangeInfoEquals(ProgressBarRangeInfo(12f, -12f..12f, 23))
        slider.performTouchInput { down(center); moveTo(Offset(width * .25f, centerY)); cancel() }
        slider.assertRangeInfoEquals(ProgressBarRangeInfo(0f, -12f..12f, 23))
        slider.performSemanticsAction(SemanticsActions.SetProgress) { it(2.8f) }
        slider.assertRangeInfoEquals(ProgressBarRangeInfo(3f, -12f..12f, 23))
        screen.runOnIdle { assertEquals(2, finishes) }
    }
}
