package com.moosich.player.core.theme.material

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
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
import com.moosich.player.core.theme.resonanceBackground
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
class ResonanceCardTest : NativeGalleryHost() {
    @Test fun passiveHeroHasReadableProgressWithoutAction() {
        ui.setContent { ResonanceHeroCard("Soft Meridian", "Mira Solen", progress = .4f) }
        ui.onNodeWithText("Soft Meridian").assertIsDisplayed()
        ui.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(0)
        ui.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .assertRangeInfoEquals(ProgressBarRangeInfo(.4f, 0f..1f))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetProgress))
    }

    @OptIn(ExperimentalComposeUiApi::class, ExperimentalTestApi::class)
    @Test fun keyboardAndTouchUseTheSameMainActionAndRespectDisabledState() {
        var clicks = 0
        val enabled = mutableStateOf(true)
        lateinit var input: InputModeManager
        ui.setContent {
            input = LocalInputModeManager.current
            ResonanceCard(Modifier.testTag("card"), onClick = { clicks++ }, enabled = enabled.value) {
                Text("Collection")
            }
        }
        val card = ui.onNodeWithTag("card")
        card.assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .performTouchInput { click() }
        val before = capture()
        ui.runOnIdle { input.requestInputMode(InputMode.Keyboard) }
        card.performSemanticsAction(SemanticsActions.RequestFocus)
        assertFalse(before.sameAs(capture()))
        card.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        ui.runOnIdle { assertEquals(2, clicks); enabled.value = false }
        card.assertIsNotEnabled().performTouchInput { click() }
        card.performSemanticsAction(SemanticsActions.OnClick)
        ui.runOnIdle { assertEquals(2, clicks) }
    }

    @Test fun albumFavoriteTrackOverflowAndHeroPlayHaveIndependentTargets() {
        val events = mutableListOf<String>()
        val selected = mutableStateOf(false)
        ui.setContent {
            Column {
                ResonanceAlbumCard("First album", "Mira Solen", Modifier.width(190.dp).testTag("album"),
                    onClick = { events.add("album") }, action = {
                        ResonanceIconToggleButton(Icons.Rounded.FavoriteBorder, Icons.Rounded.Favorite, "Favorite",
                            selected.value, { on -> selected.value = on; events.add("favorite") })
                    })
                ResonanceTrackRow("Track one", "Sera Vale", Modifier.testTag("track"),
                    onClick = { events.add("track") }, action = {
                        ResonanceIconButton(Icons.Rounded.MoreHoriz, "More", { events.add("more") })
                    })
                ResonanceHeroCard("Featured record", "Noor Iven", Modifier.width(300.dp).testTag("hero"),
                    onClick = { events.add("hero") }, action = {
                        ResonanceButton("Play", { events.add("play") }, leadingIcon = Icons.Rounded.PlayArrow)
                    })
            }
        }
        ui.onAllNodes(hasClickAction()).assertCountEquals(6)
        val favorite = ui.onNodeWithContentDescription("Favorite")
        favorite.assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
            .performTouchInput { click() }
        favorite.assertIsOn()
        ui.onNodeWithContentDescription("More").performTouchInput { click() }
        ui.onNodeWithText("Play").performTouchInput { click() }
        ui.onNodeWithTag("album").assertTextEquals("First album", "Mira Solen").performClick()
        ui.onNodeWithTag("track").performClick()
        ui.onNodeWithTag("hero").performClick()
        ui.runOnIdle { assertEquals(listOf("favorite", "more", "play", "album", "track", "hero"), events) }
    }

    @Test fun imageSlotAndMetadataUpdateAndFallbackKeepsArtworkDecorative() {
        val ready = mutableStateOf(true)
        val title = mutableStateOf("First title")
        val artist = mutableStateOf<String?>("First artist")
        ui.setContent {
            ResonanceAlbumCard(title.value, artist.value, Modifier.width(168.dp), artwork = if (ready.value) {
                { Box(Modifier.fillMaxSize().background(Color.Red).semantics { contentDescription = "Cover illustration" }) }
            } else null)
        }
        ui.onNodeWithContentDescription("Cover illustration").assertIsDisplayed()
        val before = capture()
        ui.runOnIdle { ready.value = false; title.value = "புதிய பாடல்"; artist.value = null }
        ui.onNodeWithContentDescription("Cover illustration").assertDoesNotExist()
        ui.onNodeWithText("First artist").assertDoesNotExist()
        ui.onNodeWithText("புதிய பாடல்").assertIsDisplayed()
        assertFalse(before.sameAs(capture()))
    }

    @Test fun narrowDoubleScaleRowKeepsFullSemanticTextAndMirrorsAction() {
        val rtl = mutableStateOf(false)
        val scale = mutableFloatStateOf(1f)
        val longTitle = "ஆழமான நீலக் கடலுக்கு அப்பால் · Beyond the Long Blue Horizon"
        val artist = "Mira Solen and the Quiet Satellites Ensemble"
        ui.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale.floatValue),
                LocalLayoutDirection provides if (rtl.value) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                ResonanceTrackRow(longTitle, artist, Modifier.width(264.dp).testTag("row"), duration = "4:18",
                    playingLabel = "Playing", onClick = {}, action = {
                        ResonanceIconButton(Icons.Rounded.MoreHoriz, "More options", {})
                    })
            }
        }
        val row = ui.onNodeWithTag("row")
        val action = ui.onNodeWithContentDescription("More options")
        val base = row.getUnclippedBoundsInRoot()
        assertTrue(action.getUnclippedBoundsInRoot().left > base.left + base.width / 2)
        ui.runOnIdle { rtl.value = true; scale.floatValue = 2f }
        row.assertTextEquals("Playing", longTitle, artist, "4:18")
        val bounds = row.getUnclippedBoundsInRoot()
        assertTrue(bounds.height > base.height)
        val actionBounds = action.assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue(actionBounds.right < bounds.left + bounds.width / 2)
        val titleBounds = ui.onNodeWithText(longTitle, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(titleBounds.left >= actionBounds.right)
    }

    @Test fun controlledBackingDrawsMaterialOnceAndOpaqueFallbackUsesResolvedInterior() {
        val scene = playerScenes().first()
        val varied = mutableStateOf(false)
        val style = scene.card(CardTreatment.GLASS)
        val opaque = scene.card(CardTreatment.GLASS, scene.field)
        ui.setContent {
            MaterialTheme(scene.theme) {
                Box(Modifier.fillMaxSize().resonanceBackground(if (varied.value) scene.field else scene.field.uniform)) {
                    ResonanceCard(Modifier.size(160.dp), if (varied.value) opaque else style) {
                        Spacer(Modifier.size(160.dp))
                    }
                }
            }
        }
        fun pixel(): Color {
            val center = with(ui.density) { 80.dp.roundToPx() }
            return Color(capture().getPixel(center, center))
        }
        val translucent = style.resolve(scene.theme)
        assertTrue(translucent.fill.alpha < 1f)
        val expected = translucent.predictedSurface
        val actual = pixel()
        assertEquals(expected.red, actual.red, .009f)
        assertEquals(expected.green, actual.green, .009f)
        assertEquals(expected.blue, actual.blue, .009f)
        ui.runOnIdle { varied.value = true }
        assertEquals(opaque.resolve(scene.theme).fill.toArgb(), pixel().toArgb())
    }

    @Test @Config(qualifiers = "w720dp-h480dp-xhdpi")
    fun wideHeroPlacesSquareArtworkBesideMetadata() {
        ui.setContent {
            ResonanceHeroCard("Quiet Satellites", "Mira Solen", artwork = {
                Box(Modifier.fillMaxSize().testTag("cover"))
            })
        }
        val cover = ui.onNodeWithTag("cover").getUnclippedBoundsInRoot()
        val label = ui.onNodeWithText("Quiet Satellites").getUnclippedBoundsInRoot()
        assertEquals(cover.width, cover.height)
        assertTrue(label.left > cover.right)
        assertTrue(label.bottom < cover.bottom)
    }

    @Test fun sharedMaterialControlsForegroundAndUncontainedRequiresReliableBacking() {
        val policy = RenderEnvironment(34, true, background = BackgroundReliability.KNOWN_UNIFORM)
            .decide(RenderQuality.AUTO)
        for (skin in SkinPresets.all) {
            val theme = scheme(skin)
            for (variant in MaterialVariant.entries) for (treatment in CardTreatment.entries) {
                val style = CardStyle(treatment, variant, policy, theme.background, theme.tertiary)
                val surface = style.resolve(theme)
                assertTrue(contrast(surface.primaryText, surface.predictedSurface) >= 4.5f)
                assertTrue(contrast(surface.secondaryText, surface.predictedSurface) >= 4.5f)
                assertEquals(surface.predictedSurface, surface.fill.compositeOver(theme.background))
                if (treatment == CardTreatment.GLASS) {
                    assertEquals(variant.resolve(theme, policy, theme.background, theme.tertiary), surface)
                }
                if (treatment == CardTreatment.UNCONTAINED) assertEquals(Color.Transparent, surface.fill)
                if (treatment == CardTreatment.OPAQUE || treatment == CardTreatment.TONAL) {
                    assertEquals(1f, surface.fill.alpha)
                }
                val unknown = style.copy(backing = Color.Unspecified, decision = policy.copy(forceOpaque = true))
                assertEquals(1f, unknown.resolve(theme).fill.alpha)
            }
        }
    }
}
