package com.moosich.player.core.theme.material

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w420dp-h960dp-xhdpi")
class ResonanceIconButtonTest : NativeGalleryHost() {
    private val normal = RenderEnvironment(34, true, background = BackgroundReliability.KNOWN_UNIFORM)
        .decide(RenderQuality.AUTO)
    private val primary = IconButtonStyle(IconEmphasis.PRIMARY, normal, Color.White, Color.Blue)

    @Test fun oneLabeledOwnerRespectsTagsAndDisabling() {
        val enabled = mutableStateOf(true)
        var calls = 0
        ui.setContent {
            ResonanceIconButton(Icons.Rounded.PlayArrow, "Listen", { calls++ },
                Modifier.testTag("action"), enabled = enabled.value)
        }
        ui.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(1)
        ui.onAllNodes(hasContentDescription("Listen"), useUnmergedTree = true).assertCountEquals(1)
        val button = ui.onNodeWithTag("action")
        button.assertContentDescriptionEquals("Listen").assertIsEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).performClick()
        ui.runOnIdle { assertEquals(1, calls); enabled.value = false }
        button.assertIsNotEnabled().performTouchInput { click() }
        button.performSemanticsAction(SemanticsActions.OnClick)
        ui.runOnIdle { assertEquals(1, calls) }
    }

    @Test fun checkStateRemainsCallerOwned() {
        val checked = mutableStateOf(false)
        val enabled = mutableStateOf(true)
        val changes = mutableListOf<Boolean>()
        ui.setContent {
            ResonanceIconToggleButton(Icons.Rounded.FavoriteBorder, Icons.Rounded.Favorite, "Favorite",
                checked.value, { changes.add(it) }, enabled = enabled.value)
        }
        val toggle = ui.onNodeWithContentDescription("Favorite")
        toggle.assertIsOff().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .performClick().assertIsOff()
        ui.runOnIdle { assertEquals(listOf(true), changes); checked.value = true }
        toggle.assertIsOn().performClick()
        ui.runOnIdle { enabled.value = false }
        toggle.assertIsOn().assertIsNotEnabled().performSemanticsAction(SemanticsActions.OnClick)
        ui.runOnIdle { assertEquals(listOf(true, false), changes) }
    }

    @Test fun measuredTargetsDoNotOverlapInEitherDirection() {
        val direction = mutableStateOf(LayoutDirection.Ltr)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction.value) {
                Row {
                    for (size in IconButtonSize.entries) {
                        ResonanceIconButton(Icons.Rounded.Pause, size.name, {}, size = size)
                    }
                }
            }
        }
        for (layout in LayoutDirection.entries) {
            ui.runOnIdle { direction.value = layout }
            val bounds = IconButtonSize.entries.zip(listOf(48, 48, 56, 72)).map { (size, target) ->
                ui.onNodeWithContentDescription(size.name).assertWidthIsEqualTo(target.dp)
                    .assertHeightIsEqualTo(target.dp).getUnclippedBoundsInRoot()
            }
            for ((a, b) in bounds.zipWithNext()) {
                assertTrue(if (layout == LayoutDirection.Ltr) a.right <= b.left else b.right <= a.left)
            }
        }
    }

    @Test fun compactFaceIsClippedAndIconUsesCorrectedInk() {
        val square = mutableStateOf(false)
        val enabled = mutableStateOf(true)
        ui.setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    ResonanceIconButton(Icons.Rounded.Add, "Add", {}, style = primary,
                        size = IconButtonSize.COMPACT, enabled = enabled.value,
                        shape = RoundedCornerShape(if (square.value) 2.dp else 50.dp))
                }
            }
        }
        fun pixel(x: Int, y: Int, bitmap: android.graphics.Bitmap) = with(ui.density) {
            bitmap.getPixel(x.dp.roundToPx(), y.dp.roundToPx())
        }
        val circle = capture()
        assertEquals(Color.White.toArgb(), pixel(5, 24, circle))
        assertEquals(Color.Blue.toArgb(), pixel(10, 24, circle))
        assertEquals(Color.White.toArgb(), pixel(24, 24, circle))
        assertEquals(Color.White.toArgb(), pixel(9, 9, circle))
        ui.runOnIdle { square.value = true }
        assertEquals(Color.Blue.toArgb(), pixel(9, 9, capture()))
        ui.runOnIdle { enabled.value = false }
        assertNotEquals(Color.Blue.toArgb(), pixel(10, 24, capture()))
    }

    @Test fun glassDrawsSingleCompositedFillThenGhostFallsBackOnUnknownBacking() {
        val theme = lightColorScheme()
        val current = mutableStateOf(IconButtonStyle(IconEmphasis.GLASS, normal, Color.Blue,
            variant = MaterialVariant.CRYSTAL, ambient = Color.Red))
        ui.setContent {
            MaterialTheme(colorScheme = theme) {
                Box(Modifier.fillMaxSize().background(Color.Blue)) {
                    ResonanceIconButton(Icons.Rounded.Add, "Add", {}, style = current.value, size = IconButtonSize.HERO)
                }
            }
        }
        val x = with(ui.density) { 10.dp.roundToPx() }
        val y = with(ui.density) { 36.dp.roundToPx() }
        val expected = current.value.resolve(theme).interior
        val pixel = Color(capture().getPixel(x, y))
        assertEquals(expected.red, pixel.red, .008f)
        assertEquals(expected.green, pixel.green, .008f)
        assertEquals(expected.blue, pixel.blue, .008f)
        ui.runOnIdle { current.value = IconButtonStyle(IconEmphasis.GHOST, normal, Color.Blue) }
        assertEquals(Color.Blue.toArgb(), capture().getPixel(x, y))
        ui.runOnIdle { current.value = IconButtonStyle(IconEmphasis.GHOST) }
        assertEquals(theme.surface.toArgb(), capture().getPixel(x, y))
    }

    @Test fun interruptedPressRestoresFaceWithoutClick() {
        var calls = 0
        ui.setContent { ResonanceIconButton(Icons.Rounded.Add, "Add", { calls++ }, style = primary) }
        val button = ui.onNodeWithContentDescription("Add")
        val before = capture()
        button.performTouchInput { down(center) }
        val pressed = capture()
        assertFalse(before.sameAs(pressed))
        button.performTouchInput { cancel() }
        assertTrue(before.sameAs(capture()))
        assertEquals(0, calls)
    }

    @OptIn(ExperimentalTestApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
    @Test fun keyboardActivationUsesOneFocusedButton() {
        var calls = 0
        lateinit var input: InputModeManager
        ui.setContent {
            input = LocalInputModeManager.current
            ResonanceIconButton(Icons.Rounded.PlayArrow, "Play", { calls++ })
        }
        ui.runOnIdle { input.requestInputMode(InputMode.Keyboard) }
        val button = ui.onNodeWithContentDescription("Play")
        button.performSemanticsAction(SemanticsActions.RequestFocus)
        button.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        ui.runOnIdle { assertEquals(1, calls) }
    }
}
