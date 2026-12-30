package com.moosich.player.core.theme.material

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w420dp-h960dp-xhdpi")
class ResonanceSliderTest : NativeGalleryHost() {
    @Test fun fiveStylesShareOneAccessibleNodeAndProgrammaticUpdates() {
        val value = mutableFloatStateOf(-20f)
        var changes = 0
        ui.setContent {
            Column {
                for (style in SliderStyle.entries) {
                    ResonanceSlider(value.floatValue, { changes++ }, Modifier.width(188.dp).testTag(style.name),
                        steps = 23, style = style, valueRange = -12f..12f, valueDescription = "Equalizer level")
                }
            }
        }
        ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo),
            useUnmergedTree = true).assertCountEquals(5)
        for (style in SliderStyle.entries) {
            ui.onNodeWithTag(style.name).assertHeightIsAtLeast(48.dp).assertWidthIsEqualTo(188.dp)
                .assertRangeInfoEquals(ProgressBarRangeInfo(-12f, -12f..12f, 23))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Equalizer level"))
        }
        ui.runOnIdle { value.floatValue = 20f }
        ui.onNodeWithTag("MINIMAL").assertRangeInfoEquals(ProgressBarRangeInfo(12f, -12f..12f, 23))
        ui.runOnIdle { assertEquals(0, changes) }
    }

    @Test fun rtlMirrorsTapsButAccessibilityUsesTheLogicalRange() {
        val value = mutableFloatStateOf(0f)
        var finished = 0
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                ResonanceSlider(value.floatValue, { value.floatValue = it }, Modifier.testTag("slider"),
                    valueRange = -12f..12f, steps = 23, onValueChangeFinished = { finished++ })
            }
        }
        val slider = ui.onNodeWithTag("slider")
        slider.performTouchInput { click(Offset(1f, centerY)) }
        slider.assertRangeInfoEquals(ProgressBarRangeInfo(12f, -12f..12f, 23))
        slider.performTouchInput { click(Offset(width - 1f, centerY)) }
        slider.assertRangeInfoEquals(ProgressBarRangeInfo(-12f, -12f..12f, 23))
        slider.performSemanticsAction(SemanticsActions.SetProgress) {
            assertTrue(it(3.2f))
            assertFalse(it(Float.NaN))
        }
        slider.assertRangeInfoEquals(ProgressBarRangeInfo(3f, -12f..12f, 23))
        ui.runOnIdle { assertEquals(3, finished) }
    }

    @OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
    @Test fun nativeFocusAndKeyboardAdjustWithOneCommitPerKey() {
        val value = mutableFloatStateOf(1f)
        var finished = 0
        lateinit var input: InputModeManager
        ui.setContent {
            input = LocalInputModeManager.current
            ResonanceSlider(value.floatValue, { value.floatValue = it }, Modifier.testTag("slider"),
                valueRange = .5f..2f, steps = 5, onValueChangeFinished = { finished++ })
        }
        ui.runOnIdle { input.requestInputMode(InputMode.Keyboard) }
        val slider = ui.onNodeWithTag("slider")
        slider.performSemanticsAction(SemanticsActions.RequestFocus)
        slider.assertIsFocused().performKeyInput { pressKey(Key.DirectionRight) }
        slider.assertRangeInfoEquals(ProgressBarRangeInfo(1.25f, .5f..2f, 5))
        slider.performKeyInput { pressKey(Key.MoveHome) }
        slider.assertRangeInfoEquals(ProgressBarRangeInfo(.5f, .5f..2f, 5))
        ui.runOnIdle { assertEquals(2, finished) }
    }

    @Test fun disabledSuppressesInputAndDisablingDuringDragCancels() {
        val value = mutableFloatStateOf(.5f)
        val enabled = mutableStateOf(true)
        var finished = 0
        var cancelled = 0
        ui.setContent {
            ResonanceSlider(value.floatValue, { value.floatValue = it }, Modifier.testTag("slider"),
                enabled = enabled.value, onValueChangeFinished = { finished++ },
                onValueChangeCancelled = { cancelled++ })
        }
        val slider = ui.onNodeWithTag("slider")
        slider.performTouchInput { down(center); moveTo(Offset(width * .8f, centerY)) }
        ui.runOnIdle { assertTrue(value.floatValue > .7f); enabled.value = false }
        slider.assertIsNotEnabled().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
        slider.performTouchInput { cancel(); click(Offset(0f, centerY)) }
        ui.runOnIdle {
            assertEquals(0, finished)
            assertEquals(1, cancelled)
            assertTrue(value.floatValue > .7f)
        }
    }

    @Test fun scrubPreviewShieldsExternalUpdatesAndCommitsOnlySuccessfulRelease() {
        val scrub = DemoScrub()
        ui.setContent {
            DemoTimeline(scrub, SliderStyle.SEGMENTED)
        }
        val slider = ui.onNodeWithContentDescription("Playback position")
        fun drag() = slider.performTouchInput {
            down(center)
            moveTo(Offset(width * .73f, centerY))
        }
        drag()
        var preview = 0L
        ui.runOnIdle {
            preview = requireNotNull(scrub.preview)
            assertTrue(preview in 180_000..200_000)
            scrub.committed = 118_000
            assertEquals(preview, scrub.position)
        }
        slider.performTouchInput { cancel() }
        ui.runOnIdle {
            assertNull(scrub.preview)
            assertEquals(118_000L, scrub.position)
            assertEquals(0, scrub.commits)
        }
        drag()
        slider.performTouchInput { moveTo(Offset(width * .81f, centerY)); up() }
        ui.runOnIdle {
            assertNull(scrub.preview)
            assertEquals(1, scrub.commits)
            assertTrue(scrub.committed > preview)
            assertEquals(DemoScrub.Duration, scrub.position + scrub.remaining)
        }
    }

    @Test fun verticalScrollWinsBeforeDragAndCancelledPressMakesNoChanges() {
        val scroll = ScrollStateProbe()
        var changes = 0
        var finished = 0
        ui.setContent {
            val state = rememberScrollState()
            SideEffect { scroll.value = { state.value } }
            Column(Modifier.height(200.dp).verticalScroll(state)) {
                Spacer(Modifier.height(80.dp))
                ResonanceSlider(.4f, { changes++ }, Modifier.testTag("slider"),
                    onValueChangeFinished = { finished++ })
                Spacer(Modifier.height(500.dp))
            }
        }
        val slider = ui.onNodeWithTag("slider")
        slider.performTouchInput { down(center); cancel() }
        slider.performTouchInput { swipe(center, center - Offset(0f, 110f), 320) }
        ui.runOnIdle {
            assertTrue(scroll.value() > 0)
            assertEquals(0, changes)
            assertEquals(0, finished)
        }
    }

    @Test fun narrowSegmentedRailHasGapsAndContinuousPartialFill() {
        val value = mutableFloatStateOf(0f)
        val style = ControlStyle(backing = Color.White)
        val theme = androidx.compose.material3.lightColorScheme()
        val colors = style.sliderColors(theme, true)
        ui.setContent {
            androidx.compose.material3.MaterialTheme(theme) {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    ResonanceSlider(value.floatValue, {}, Modifier.width(96.dp).testTag("slider"),
                        style = SliderStyle.SEGMENTED, appearance = style)
                }
            }
        }
        val slider = ui.onNodeWithTag("slider")
        slider.assertWidthIsEqualTo(96.dp).assertHeightIsAtLeast(48.dp)
        fun row(): List<Int> {
            val bitmap = capture()
            return (0 until with(ui.density) { 96.dp.roundToPx() }).map {
                bitmap.getPixel(it, with(ui.density) { 24.dp.roundToPx() })
            }
        }
        fun Int.matches(color: Color): Boolean {
            val expected = color.toArgb()
            return listOf(0, 8, 16).all { shift ->
                kotlin.math.abs((this shr shift and 255) - (expected shr shift and 255)) <= 2
            }
        }
        val empty = row()
        assertTrue("Inactive segments must be visible at zero", empty.any { it.matches(colors.inactive) })
        assertFalse(empty.any { it.matches(colors.active) })
        ui.runOnIdle { value.floatValue = .04f }
        val partial = row()
        val amount = partial.count { it.matches(colors.active) }
        assertTrue("Partial first segment has $amount active pixels", amount in 1..10)
        assertTrue(partial.any { it.matches(colors.inactive) })
        ui.runOnIdle { value.floatValue = 1f }
        val full = row()
        assertFalse(full.any { it.matches(colors.inactive) })
        val first = full.indexOfFirst { it.matches(colors.active) }
        val last = full.indexOfLast { it.matches(colors.active) }
        assertTrue(first >= 0 && last > first)
        assertTrue(full.subList(first, last).any { it.matches(Color.White) })
    }

    private class ScrollStateProbe { lateinit var value: () -> Int }
}
