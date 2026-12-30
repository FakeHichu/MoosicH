package com.moosich.player

import android.os.SystemClock
import android.view.MotionEvent
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.moosich.player.core.theme.material.*
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SheetDeviceTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()

    @Test fun nativeScrimBlocksUnderlyingTouchAndBackHonorsUnsavedDraft() {
        val open = mutableStateOf(true)
        val draft = mutableStateOf(false)
        var dismissals = 0
        var behind = 0
        screen.runOnUiThread {
            screen.activity.setContent {
                Box(Modifier.fillMaxSize()) {
                    ResonanceButton("Underlying", { behind++ }, Modifier.align(Alignment.TopCenter).padding(top = 56.dp))
                    ResonanceSheet(open.value, SheetLabels("Artwork", "Close artwork"),
                        onDismissRequest = { dismissals++; open.value = false },
                        canDismiss = !draft.value, header = { ResonanceSheetTitle("Artwork draft") }) { surface ->
                        Column {
                            ResonanceSheetAction("Edit draft", Icons.Rounded.Info, surface, { draft.value = true })
                            if (draft.value) {
                                Text("Temporary edit kept")
                                ResonanceSheetAction("Discard changes", Icons.Rounded.Info, surface, { draft.value = false })
                            }
                        }
                    }
                }
            }
        }
        screen.onNodeWithText("Edit draft").performClick()
        screen.onNodeWithContentDescription("Close artwork").assertIsNotEnabled()
        tapUnderlying()
        pressBack()
        screen.onNodeWithText("Temporary edit kept").assertIsDisplayed()
        screen.runOnIdle { assertEquals(0, behind); assertEquals(0, dismissals) }
        screen.onNodeWithText("Discard changes").performClick()
        pressBack()
        screen.onNodeWithContentDescription("Close artwork").assertDoesNotExist()
        screen.runOnIdle { assertEquals(1, dismissals) }
        tapUnderlying()
        screen.runOnIdle { assertEquals(1, behind) }
        screen.runOnIdle { open.value = true }
        screen.onNodeWithContentDescription("Close artwork").assertIsDisplayed()
        tapUnderlying()
        screen.onNodeWithContentDescription("Close artwork").assertDoesNotExist()
        screen.runOnIdle { assertEquals(2, dismissals); assertEquals(1, behind) }
        screen.runOnIdle { open.value = true }
        screen.onNodeWithContentDescription("Close artwork").performTouchInput { click() }
        screen.onNodeWithContentDescription("Close artwork").assertDoesNotExist()
        screen.runOnIdle { assertEquals(3, dismissals); open.value = true }
        screen.onNodeWithContentDescription("Close artwork").assertIsDisplayed()
        screen.runOnIdle { open.value = false }
        screen.onNodeWithContentDescription("Close artwork").assertDoesNotExist()
        screen.runOnIdle { assertEquals(3, dismissals) }
    }

    @Test fun nativeExpandNestedScrollAndSliderPreserveIndependentActions() {
        val open = mutableStateOf(true)
        var dismissals = 0
        var actions = 0
        val value = mutableFloatStateOf(.5f)
        screen.runOnUiThread {
            screen.activity.setContent {
                ResonanceSheet(open.value, SheetLabels("Adjustments", "Close adjustments"),
                    { dismissals++; open.value = false }, Modifier.testTag("modal-shell"),
                    presentation = SheetPresentation.EXPANDABLE, header = { ResonanceSheetTitle("Adjustments") }) { surface ->
                    LazyColumn(Modifier.fillMaxWidth().testTag("long-sheet")) {
                        item {
                            ResonanceSlider(value.floatValue, { value.floatValue = it },
                                Modifier.semantics { contentDescription = "Artwork scale" })
                        }
                        items(24) { index ->
                            ResonanceSheetAction("Option ${index + 1}", Icons.Rounded.Info, surface, { actions++ })
                        }
                    }
                }
            }
        }
        val expand = screen.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
        val partial = screen.onNodeWithText("Adjustments").getUnclippedBoundsInRoot().top
        expand.performSemanticsAction(SemanticsActions.Expand)
        assertTrue(screen.onNodeWithText("Adjustments").getUnclippedBoundsInRoot().top < partial)
        val slider = screen.onNodeWithContentDescription("Artwork scale")
        slider.performTouchInput { swipe(center, Offset(width * .74f, centerY), 320) }
        screen.runOnIdle { assertTrue(value.floatValue > .64f); assertEquals(0, actions) }
        val list = screen.onNodeWithTag("long-sheet")
        list.performTouchInput { swipeUp() }
        list.performScrollToIndex(24)
        screen.onNodeWithText("Option 24").assertIsDisplayed().performClick()
        screen.runOnIdle { assertEquals(1, actions); assertEquals(0, dismissals) }
        // Native material Back returns to the partial anchor first.
        pressBack()
        screen.onNodeWithContentDescription("Close adjustments").assertIsDisplayed()
        screen.onNodeWithText("Adjustments").performTouchInput { swipe(center, center + Offset(0f, 380f), 220) }
        screen.onNodeWithContentDescription("Close adjustments").assertDoesNotExist()
        screen.runOnIdle { assertEquals(1, dismissals) }
    }

    @Test fun nativeImeKeepsFocusedSearchAndFooterReachable() {
        val ime = AtomicBoolean(false)
        val query = mutableStateOf("")
        var selections = 0
        screen.runOnUiThread {
            screen.activity.setContent {
                ResonanceSheet(true, SheetLabels("Playlist picker", "Close playlists"), {},
                    presentation = SheetPresentation.EXPANDED, header = { ResonanceSheetTitle("Add to playlist") },
                    footer = { ResonanceButton("Choose playlist", { selections++ }, Modifier.fillMaxWidth()) }) {
                    val inset = WindowInsets.ime.getBottom(LocalDensity.current)
                    SideEffect { ime.set(inset > 0) }
                    LazyColumn(Modifier.fillMaxWidth()) {
                        item {
                            OutlinedTextField(query.value, { query.value = it },
                                Modifier.fillMaxWidth().testTag("search"), label = { Text("Search playlists") })
                        }
                        items(16) { index -> Text("Fictional playlist ${index + 1}", Modifier.height(64.dp)) }
                    }
                }
            }
        }
        val footer = screen.onNodeWithText("Choose playlist")
        val normal = footer.assertIsDisplayed().getUnclippedBoundsInRoot().bottom
        val field = screen.onNodeWithTag("search")
        field.performTouchInput { click() }.assertIsFocused()
        screen.waitUntil(12_000) { ime.get() }
        field.performTextInput("Night")
        field.assertTextContains("Night").assertIsDisplayed()
        assertTrue(footer.assertIsDisplayed().getUnclippedBoundsInRoot().bottom < normal)
        footer.performTouchInput { click() }
        screen.runOnIdle { assertEquals(1, selections); assertEquals("Night", query.value) }
    }

    private fun pressBack() {
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand("input keyevent KEYCODE_BACK")
            .use { fd -> android.os.ParcelFileDescriptor.AutoCloseInputStream(fd).use { it.readBytes() } }
        screen.waitForIdle()
    }

    private fun tapUnderlying() {
        val target = screen.onNodeWithText("Underlying").fetchSemanticsNode().boundsInWindow.center
        val location = IntArray(2)
        screen.runOnIdle { screen.activity.window.decorView.getLocationOnScreen(location) }
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val now = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(now, now, action, target.x + location[0], target.y + location[1], 0)
            try { assertTrue(automation.injectInputEvent(event, true)) } finally { event.recycle() }
        }
        screen.waitForIdle()
    }
}
