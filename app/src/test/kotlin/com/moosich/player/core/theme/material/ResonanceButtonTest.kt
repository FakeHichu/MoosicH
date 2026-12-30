package com.moosich.player.core.theme.material

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.*
import com.moosich.player.core.theme.LocalSkin
import com.moosich.player.core.theme.contrast
import com.moosich.player.repository.SkinPresets
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w420dp-h960dp-xhdpi")
class ResonanceButtonTest : NativeGalleryHost() {
    @Test fun oneActionKeepsCallerTextAndDecorativeIconsSilent() {
        var calls = 0
        val enabled = mutableStateOf(true)
        ui.setContent {
            ResonanceButton("My பாடல்கள்", { calls++ }, Modifier.testTag("save"), enabled = enabled.value,
                leadingIcon = Icons.Rounded.Add, trailingIcon = Icons.Rounded.ExpandMore)
        }
        ui.onAllNodes(hasClickAction(), true).assertCountEquals(1)
        ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription), true).assertCountEquals(0)
        val action = ui.onNodeWithTag("save")
        action.assertTextEquals("My பாடல்கள்").assertIsEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).performClick()
        ui.runOnIdle { assertEquals(1, calls); enabled.value = false }
        action.assertIsNotEnabled().performTouchInput { click() }
        action.performSemanticsAction(SemanticsActions.OnClick)
        ui.runOnIdle { assertEquals(1, calls) }
    }

    @Test fun busySuppressesRepeatAndReturnsToLatestEnabledState() {
        val busy = mutableStateOf(false)
        val enabled = mutableStateOf(true)
        var calls = 0
        ui.setContent {
            ResonanceButton("Play album", { calls++; busy.value = true }, enabled = enabled.value,
                loading = busy.value, leadingIcon = Icons.Rounded.PlayArrow)
        }
        val action = ui.onNodeWithText("Play album")
        val initial = action.getUnclippedBoundsInRoot()
        action.performTouchInput { click() }
        action.assertIsNotEnabled().assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
        ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo), true)
            .assertCountEquals(1)
        assertEquals(initial, action.getUnclippedBoundsInRoot())
        action.performTouchInput { click() }
        action.performSemanticsAction(SemanticsActions.OnClick)
        ui.runOnIdle { assertEquals(1, calls); enabled.value = false; busy.value = false }
        action.assertIsNotEnabled().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ProgressBarRangeInfo))
        ui.runOnIdle { enabled.value = true }
        action.assertIsEnabled().performClick()
        ui.runOnIdle { assertEquals(2, calls) }
    }

    @Test fun loadingKeepsBoundsAndReducedMotionIsStatic() {
        val busy = mutableStateOf(false)
        val motion = mutableStateOf(true)
        ui.setContent {
            CompositionLocalProvider(LocalSkin provides SkinPresets.obsidian.copy(motion = motion.value)) {
                Column {
                    ResonanceButton("Save", {}, loading = busy.value)
                    ResonanceButton("More", {}, loading = busy.value, trailingIcon = Icons.Rounded.ExpandMore)
                }
            }
        }
        fun bounds() = listOf("Save", "More").map { ui.onNodeWithText(it).getUnclippedBoundsInRoot() }
        val initial = bounds()
        // Freeze before starting progress so the test policy allows infinite transitions.
        ui.mainClock.autoAdvance = false
        try {
            ui.runOnIdle { busy.value = true }
            ui.mainClock.advanceTimeBy(64)
            assertEquals(initial, bounds())
            val start = capture()
            ui.mainClock.advanceTimeBy(320)
            assertFalse(start.sameAs(capture()))
            ui.runOnIdle { motion.value = false }
            ui.mainClock.advanceTimeByFrame()
            val still = capture()
            ui.mainClock.advanceTimeBy(320)
            assertTrue(still.sameAs(capture()))
            assertEquals(initial, bounds())
        } finally {
            ui.mainClock.autoAdvance = true
        }
    }

    @Test fun sizesRespectMinimumTargetsAndCallerWidth() {
        ui.setContent {
            Column {
                for (size in ButtonSize.entries) ResonanceButton("I", {}, Modifier.testTag(size.name), size = size)
                ResonanceButton("Wide", {}, Modifier.fillMaxWidth())
                ResonanceButton("Custom", {}, Modifier.width(180.dp))
            }
        }
        ButtonSize.entries.zip(listOf(48, 52, 60)).forEach { (size, minimum) ->
            val button = ui.onNodeWithTag(size.name)
            button.assertHeightIsAtLeast(minimum.dp).assertWidthIsAtLeast(48.dp)
            assertTrue(button.getUnclippedBoundsInRoot().width < 100.dp)
        }
        ui.onNodeWithText("Wide").assertWidthIsEqualTo(420.dp)
        ui.onNodeWithText("Custom").assertWidthIsEqualTo(180.dp)
    }

    @Test fun logicalSlotsMirrorAroundLabel() {
        val direction = mutableStateOf(LayoutDirection.Ltr)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction.value) {
                Column {
                    ResonanceButton("Start", {}, Modifier.width(200.dp), leadingIcon = Icons.Rounded.PlayArrow)
                    ResonanceButton("End", {}, Modifier.width(200.dp), trailingIcon = Icons.Rounded.ExpandMore)
                }
            }
        }
        for (layout in LayoutDirection.entries) {
            ui.runOnIdle { direction.value = layout }
            for (text in listOf("Start", "End")) {
                val outer = ui.onNodeWithText(text).getUnclippedBoundsInRoot()
                val inner = ui.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()
                val shiftedRight = inner.left - outer.left > outer.right - inner.right
                assertEquals((layout == LayoutDirection.Ltr) == (text == "Start"), shiftedRight)
            }
        }
    }

    @Test fun largeTypeWrapsWithoutTruncationOrLosingTheAction() {
        val scale = mutableFloatStateOf(1f)
        val label = "Restore original appearance"
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale.floatValue)) {
                ResonanceButton(label, {}, Modifier.width(226.dp), leadingIcon = Icons.Rounded.Restore,
                    trailingIcon = Icons.Rounded.ExpandMore)
            }
        }
        var previous = 0.dp
        for (factor in listOf(1f, 1.4f, 2f)) {
            ui.runOnIdle { scale.floatValue = factor }
            val height = ui.onNodeWithText(label).getUnclippedBoundsInRoot().height
            assertTrue(height > previous)
            previous = height
            val results = mutableListOf<TextLayoutResult>()
            ui.onNodeWithText(label, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            val result = results.single()
            assertTrue(result.lineCount > 1)
            assertFalse(result.hasVisualOverflow)
            assertEquals(label.length, result.getLineEnd(result.lineCount - 1))
        }
    }

    @OptIn(ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
    @Test fun cancelRestoresRestingFaceThenKeyboardActivatesOnce() {
        var calls = 0
        lateinit var input: InputModeManager
        ui.setContent {
            input = LocalInputModeManager.current
            ResonanceButton("Shuffle", { calls++ }, style = ControlStyle(IconEmphasis.GLASS))
        }
        val button = ui.onNodeWithText("Shuffle")
        val rest = capture()
        button.performTouchInput { down(center) }
        assertFalse(rest.sameAs(capture()))
        button.performTouchInput { cancel() }
        assertTrue(rest.sameAs(capture()))
        ui.runOnIdle { assertEquals(0, calls); input.requestInputMode(InputMode.Keyboard) }
        button.performSemanticsAction(SemanticsActions.RequestFocus)
        assertFalse(rest.sameAs(capture()))
        button.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        ui.runOnIdle { assertEquals(1, calls) }
    }

    @Test fun labelsAndIconsUseReadableMaterialInteriors() {
        for (scene in playerScenes()) {
            for (variant in MaterialVariant.entries) {
                for (opaque in listOf(false, true)) {
                    val style = scene.control(IconEmphasis.GLASS, variant, opaque = opaque)
                    val face = style.resolve(scene.theme)
                    assertEquals(variant.resolve(scene.theme, style.decision, style.backing, style.ambient), face.glass)
                    assertTrue(contrast(face.icon, face.interior) >= 4.5f)
                    if (opaque) assertEquals(1f, face.fill.alpha)
                }
            }
            for (kind in IconEmphasis.entries) {
                val style = scene.control(kind).copy(accent = scene.theme.error)
                val face = style.resolve(scene.theme)
                assertTrue(contrast(face.icon, face.interior) >= 4.5f)
            }
        }
    }
}
