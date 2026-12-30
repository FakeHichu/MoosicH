package com.moosich.player.core.theme.material

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.*
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.scheme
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
class ResonanceDockTest : NativeGalleryHost() {
    @Test fun callerControlsSelectionAndKeyboardActivation() {
        val selected = mutableStateOf("home")
        val events = mutableListOf<String>()
        lateinit var input: InputModeManager
        ui.setContent {
            input = LocalInputModeManager.current
            ResonanceDock {
                ResonanceNavigationDock(sampleDestinations.map { it.copy(enabled = it.id != "studio") },
                    selected.value, { events.add(it) }, it)
            }
        }
        val home = ui.onNodeWithText("Home")
        val library = ui.onNodeWithText("Library")
        home.assertIsSelected().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        library.assertIsNotSelected().performTouchInput { click() }
        library.assertIsNotSelected()
        ui.runOnIdle { selected.value = "library" }
        library.assertIsSelected()
        home.assertIsNotSelected()
        ui.onNodeWithText("Studio").assertIsNotEnabled().performSemanticsAction(SemanticsActions.OnClick)
        focusSearch(input)
        ui.runOnIdle { assertEquals(listOf("library", "search"), events) }
    }

    @OptIn(ExperimentalComposeUiApi::class, ExperimentalTestApi::class)
    private fun focusSearch(input: InputModeManager) {
        ui.runOnIdle { input.requestInputMode(InputMode.Keyboard) }
        val target = ui.onNodeWithText("Search")
        target.performSemanticsAction(SemanticsActions.RequestFocus)
        target.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
    }

    @Test fun playPauseNextAndExpansionHaveIndependentActions() {
        val track = mutableStateOf(sampleTrack.copy(playing = false))
        val events = mutableListOf<String>()
        ui.setContent {
            DockComposition(DockStudy.UNIFIED, DockStyle(), track.value, null,
                onSelect = { events.add(it) }, onExpand = { events.add("expand") },
                onToggle = { events.add("toggle") }, onNext = { events.add("next") })
        }
        ui.onAllNodes(hasClickAction()).assertCountEquals(7)
        val summary = ui.onNodeWithText(sampleTrack.title)
        summary.assertTextEquals(sampleTrack.title, requireNotNull(sampleTrack.artist)).performTouchInput { click() }
        ui.onNodeWithContentDescription("Play").performTouchInput { click() }
        ui.onNodeWithContentDescription("Next").performTouchInput { click() }
        ui.onNodeWithText("Library").performTouchInput { click() }
        ui.runOnIdle { track.value = track.value.copy(playing = true) }
        ui.onNodeWithContentDescription("Pause").performTouchInput { click() }
        ui.runOnIdle { assertEquals(listOf("expand", "toggle", "next", "library", "toggle"), events) }
    }

    @Test fun loadingAndUnavailableActionsSuppressCallbacksAndEmptyKeepsTabs() {
        val track = mutableStateOf<DockTrack?>(sampleTrack.copy(loading = true))
        var calls = 0
        ui.setContent {
            DockComposition(DockStudy.TWIN, DockStyle(), track.value, null,
                onToggle = { calls++ }, onNext = { calls++ }, nextEnabled = false)
        }
        for (label in listOf("Loading", "Next")) {
            ui.onNodeWithContentDescription(label).assertIsNotEnabled().performTouchInput { click() }
            ui.onNodeWithContentDescription(label).performSemanticsAction(SemanticsActions.OnClick)
        }
        val full = ui.onNodeWithTag("dock-frame").getUnclippedBoundsInRoot()
        ui.runOnIdle { assertEquals(0, calls); track.value = null }
        ui.onNodeWithTag("playback").assertDoesNotExist()
        ui.onNodeWithText("Home").assertIsSelected()
        val empty = ui.onNodeWithTag("dock-frame").getUnclippedBoundsInRoot()
        assertTrue(empty.height < full.height)
        ui.onAllNodes(hasClickAction()).assertCountEquals(4)
    }

    @Test fun progressIsReadOnlyAndCanDisappearWhileNavSelectionPersists() {
        val progress = mutableStateOf(DockProgress(0L, 250L))
        var selections = 0
        ui.setContent {
            DockComposition(DockStudy.UNIFIED, DockStyle(), sampleTrack, null,
                progress = { progress.value }, selected = "library", onSelect = { selections++ })
        }
        val readOnly = ui.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        readOnly.assertRangeInfoEquals(ProgressBarRangeInfo(0f, 0f..1f))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
        val tab = ui.onNodeWithText("Library")
        tab.assertIsSelected()
        val before = tab.getUnclippedBoundsInRoot()
        ui.runOnIdle { progress.value = DockProgress(125, 250) }
        readOnly.assertRangeInfoEquals(ProgressBarRangeInfo(.5f, 0f..1f))
        assertEquals(before, tab.getUnclippedBoundsInRoot())
        ui.runOnIdle { progress.value = DockProgress(Long.MAX_VALUE, 250) }
        readOnly.assertRangeInfoEquals(ProgressBarRangeInfo(1f, 0f..1f))
        ui.runOnIdle { progress.value = DockProgress(125, 0) }
        readOnly.assertDoesNotExist()
        tab.assertIsSelected()
        ui.runOnIdle { assertEquals(0, selections) }
        for (bad in listOf(DockProgress(null, 20), DockProgress(20, null), DockProgress(-1, 20), DockProgress(2, -1))) {
            assertNull(bad.fraction())
        }
    }

    @Test fun narrowRtlAndDoubleScaleReflowWithoutOverlapAndKeepFullMetadata() {
        val width = mutableStateOf(300.dp)
        val scale = mutableFloatStateOf(1f)
        val rtl = mutableStateOf(false)
        val track = DockTrack("நிலவொளி · The Long Way Home", "Mira Solen and the Quiet Satellites Ensemble", true)
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale.floatValue),
                LocalLayoutDirection provides if (rtl.value) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                DockComposition(DockStudy.UNIFIED, DockStyle(), track, null, Modifier.width(width.value))
            }
        }
        val initial = ui.onNodeWithTag("dock-frame").getUnclippedBoundsInRoot().height
        ui.runOnIdle { width.value = 224.dp; scale.floatValue = 2f; rtl.value = true }
        val home = ui.onNodeWithText("Home").assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            .getUnclippedBoundsInRoot()
        val library = ui.onNodeWithText("Library").getUnclippedBoundsInRoot()
        val search = ui.onNodeWithText("Search").getUnclippedBoundsInRoot()
        assertTrue(home.left >= library.right)
        assertTrue(search.top >= home.bottom)
        assertTrue(ui.onNodeWithTag("dock-frame").getUnclippedBoundsInRoot().height > initial)
        val summary = ui.onNodeWithText(track.title).assertTextEquals(track.title, requireNotNull(track.artist))
            .assertIsDisplayed().assertHeightIsAtLeast(48.dp).getUnclippedBoundsInRoot()
        val playback = ui.onNodeWithContentDescription("Pause").assertWidthIsAtLeast(48.dp)
            .getUnclippedBoundsInRoot()
        val next = ui.onNodeWithContentDescription("Next").getUnclippedBoundsInRoot()
        assertTrue(playback.top >= summary.bottom && playback.left >= next.right)
        ui.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
            .assertCountEquals(2)
    }

    @Test fun dynamicBottomPaddingKeepsLastItemAccessibleAndAppliesInsetOnce() {
        val track = mutableStateOf<DockTrack?>(sampleTrack)
        val inset = 28.dp
        ui.setContent {
            ResonanceDockLayout(
                modifier = Modifier.fillMaxSize().testTag("viewport"),
                dock = { DockComposition(DockStudy.UNIFIED, DockStyle(), track.value, null) },
                insets = WindowInsets(bottom = inset)
            ) { padding ->
                LazyColumn(Modifier.fillMaxSize().testTag("items"), contentPadding = padding) {
                    items(24) { index -> Text("Track ${index + 1}", Modifier.height(80.dp)) }
                }
            }
        }
        val viewport = ui.onNodeWithTag("viewport").getUnclippedBoundsInRoot()
        val dock = ui.onNodeWithTag("dock-frame")
        val before = dock.getUnclippedBoundsInRoot()
        assertEquals(36f, (viewport.bottom - before.bottom).value, 1f)
        fun lastClears() {
            ui.onNodeWithTag("items").performScrollToIndex(23)
            val last = ui.onNodeWithText("Track 24").assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(last.bottom <= dock.getUnclippedBoundsInRoot().top)
        }
        lastClears()
        ui.runOnIdle { track.value = null }
        assertTrue(dock.getUnclippedBoundsInRoot().height < before.height)
        lastClears()
    }

    @Test @Config(qualifiers = "w760dp-h390dp-xhdpi")
    fun landscapeKeepsOneNavigationRowAtLargeType() {
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                ResonanceDockLayout(dock = {
                    DockComposition(DockStudy.UNIFIED, DockStyle(), sampleTrack, null)
                }) { padding ->
                    Text("Browsing", Modifier.padding(padding))
                }
            }
        }
        val positions = sampleDestinations.map {
            ui.onNodeWithText(it.label).assertIsDisplayed().assertHeightIsAtLeast(48.dp)
                .getUnclippedBoundsInRoot()
        }
        assertTrue(positions.all { it.top == positions.first().top })
        ui.onNodeWithText("Browsing").assertIsDisplayed()
    }

    @Test fun opaquePolicyAndContrastArePreservedForAllMaterials() {
        val policy = RenderEnvironment(34, true, background = BackgroundReliability.KNOWN_UNIFORM).decide(RenderQuality.AUTO)
        for (skin in SkinPresets.all) {
            val theme = scheme(skin)
            for (variant in MaterialVariant.entries) {
                val style = DockStyle(variant, policy, theme.background, theme.secondary, theme.tertiary)
                val appearance = style.resolve(theme)
                assertEquals(appearance.surface.predictedSurface, appearance.surface.fill.compositeOver(theme.background))
                assertTrue(contrast(appearance.surface.primaryText, appearance.surface.predictedSurface) >= 4.5f)
                assertTrue(contrast(appearance.surface.secondaryText, appearance.surface.predictedSurface) >= 4.5f)
                val opaque = style.copy(decision = policy.copy(forceOpaque = true))
                assertEquals(1f, opaque.resolve(theme).surface.fill.alpha)
                val unknown = style.copy(backing = Color.Unspecified)
                assertEquals(1f, unknown.resolve(theme).surface.fill.alpha)
            }
        }
    }

    @Test fun nativeSurfacePaintsComputedOpaqueFill() {
        val theme = scheme(SkinPresets.obsidian)
        val style = DockStyle(MaterialVariant.OBSIDIAN)
        ui.setContent {
            MaterialTheme(theme) {
                Box(Modifier.fillMaxSize().background(Color.Red)) {
                    ResonanceDock(Modifier.size(180.dp), style) { Spacer(Modifier.size(180.dp)) }
                }
            }
        }
        val midpoint = with(ui.density) { 90.dp.roundToPx() }
        assertEquals(Color.Black.toArgb(), capture().getPixel(midpoint, midpoint))
    }
}
