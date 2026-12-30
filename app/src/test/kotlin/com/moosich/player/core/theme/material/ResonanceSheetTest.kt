package com.moosich.player.core.theme.material

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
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
class ResonanceSheetTest : NativeGalleryHost() {
    @Test fun contentOwnsIndependentActionsAndNamedPane() {
        val events = mutableListOf<String>()
        ui.setContent {
            ResonanceSheetContent(trackSheetLabels, { events.add("close") }, Modifier.testTag("sheet"),
                header = { ResonanceSheetTitle("Soft Meridian") },
                footer = { ResonanceButton("Done", { events.add("done") }) }) { surface ->
                Column {
                    ResonanceSheetAction("Favorite", Icons.Rounded.FavoriteBorder, surface, { events.add("favorite") })
                    ResonanceSheetAction("Unavailable", Icons.Rounded.Info, surface, { events.add("disabled") },
                        enabled = false)
                }
            }
        }
        ui.onNodeWithTag("sheet").assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Track actions"))
        ui.onNodeWithText("Soft Meridian").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        ui.onNodeWithText("Favorite").assertHeightIsAtLeast(52.dp).performTouchInput { click() }
        ui.onNodeWithText("Unavailable").assertIsNotEnabled().performSemanticsAction(SemanticsActions.OnClick)
        ui.onNodeWithText("Done").performClick()
        ui.onNodeWithContentDescription("Close track actions").assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp).performClick()
        ui.runOnIdle { assertEquals(listOf("favorite", "done", "close"), events) }
    }

    @Test @Config(qualifiers = "w320dp-h530dp-xhdpi")
    fun doubleScaleRtlKeepsFooterAndFinalItemReachableAboveInset() {
        val label = "இந்தப் பாடலை அடுத்ததாக இயக்கு · Add to the front of the listening queue"
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f),
                LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize().testTag("window").windowInsetsPadding(WindowInsets(bottom = 32.dp)),
                    contentAlignment = Alignment.BottomCenter) {
                    ResonanceSheetContent(SheetLabels("Options", "Close options"), {}, Modifier.testTag("sheet"),
                        presentation = SheetPresentation.EXPANDED,
                        header = { ResonanceSheetTitle("இசை") },
                        footer = { ResonanceButton("Done", {}, Modifier.fillMaxWidth()) }) { surface ->
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            repeat(9) {
                                ResonanceSheetAction("$label ${it + 1}", Icons.Rounded.Info, surface, {})
                            }
                        }
                    }
                }
            }
        }
        val sheet = ui.onNodeWithTag("sheet").getUnclippedBoundsInRoot()
        val window = ui.onNodeWithTag("window").getUnclippedBoundsInRoot()
        assertEquals(32f, (window.bottom - sheet.bottom).value, 1f)
        val footer = ui.onNodeWithText("Done").assertIsDisplayed().getUnclippedBoundsInRoot()
        val close = ui.onNodeWithContentDescription("Close options").getUnclippedBoundsInRoot()
        assertTrue(close.left < sheet.left + sheet.width / 2)
        val last = ui.onNodeWithText("$label 9").performScrollTo().assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(last.bottom <= footer.top)
        assertTrue(last.height > 52.dp)
    }

    @Test fun studioDraftSurvivesRecompositionAndSliderChangesOnlyItsValue() {
        val draft = ArtworkDraft()
        val variant = mutableStateOf(MaterialVariant.FROST)
        var closes = 0
        ui.setContent {
            ResonanceSheetContent(studioSheetLabels, { closes++ }, style = SheetStyle(variant.value),
                header = { StudioSheetHeader(it, draft) }, body = { StudioSheetBody(it, draft) })
        }
        ui.onNodeWithText("Ambient").performClick()
        val size = ui.onNodeWithContentDescription("Artwork size")
        size.performTouchInput { swipe(center, Offset(width * .30f, centerY), 300) }
        ui.runOnIdle {
            assertTrue(draft.size < .5f)
            assertEquals(.5f, draft.corner)
            variant.value = MaterialVariant.PEARL
        }
        size.assertIsDisplayed()
        ui.runOnIdle { assertEquals(0, closes); assertTrue(draft.tinted); assertTrue(draft.size < .5f) }
        ui.onNodeWithText("Reset").performClick()
        ui.runOnIdle { assertFalse(draft.dirty) }
    }

    @Test fun modalStyleForcesOneOpaqueResolutionAcrossMaterials() {
        val normal = RenderEnvironment(34, true, background = BackgroundReliability.KNOWN_UNIFORM).decide(RenderQuality.AUTO)
        for (skin in SkinPresets.all) {
            val theme = scheme(skin)
            for (variant in MaterialVariant.entries) {
                val style = SheetStyle(variant, normal, theme.background, Color.Cyan)
                val controlled = style.resolve(theme)
                val modal = style.forModal().resolve(theme)
                assertEquals(controlled.predictedSurface, controlled.fill.compositeOver(theme.background))
                assertEquals(1f, modal.fill.alpha)
                assertEquals(variant.resolve(theme, normal.copy(forceOpaque = true)), modal)
                assertTrue(contrast(modal.primaryText, modal.predictedSurface) >= 4.5f)
                assertTrue(contrast(modal.secondaryText, modal.predictedSurface) >= 4.5f)
                val battery = style.copy(decision = normal.copy(tier = RenderTier.BATTERY_SAVER, forceOpaque = true))
                assertEquals(1f, battery.resolve(theme).fill.alpha)
            }
        }
    }
}
