package com.moosich.player.core.theme.material

import android.graphics.Paint
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.*
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w420dp-h960dp-xhdpi")
class SheetGalleryTest : NativeGalleryHost() {
    @Test fun track() {
        val sample = playerScenes().first()
        ui.setContent {
            SheetStill(sample, inset = WindowInsets(bottom = 20.dp)) {
                ResonanceSheetContent(trackSheetLabels, {}, style = sample.sheetStyle().forModal(),
                    header = { TrackSheetHeader(sample, it) }, body = { TrackSheetBody(it) })
            }
        }
        ui.onNodeWithText("Track information").assertIsDisplayed()
        saveGallery("sheet-track-actions")
    }

    @Test fun playlists() {
        val sample = playerScenes()[1]
        val records = browsingRecords(browsingCovers())
        var chosen: String? = null
        ui.setContent {
            var query by remember { mutableStateOf("") }
            SheetStill(sample, WindowInsets(bottom = 20.dp),
                backdrop = { DockedBrowse(sample, records, rememberLazyListState(), DockStudy.UNIFIED, library = true) }) {
                ResonanceSheetContent(playlistSheetLabels, {}, presentation = SheetPresentation.EXPANDED,
                    style = sample.sheetStyle(MaterialVariant.PEARL).forModal(),
                    header = { ResonanceSheetTitle("Add to playlist") },
                    body = { PlaylistSheetBody(it, records, query, { query = it }, { chosen = it }, {}, sample.palette.accentCandidate) })
            }
        }
        ui.onNodeWithText("Create new playlist").assertIsDisplayed()
        saveGallery("sheet-playlist")
        ui.onNodeWithTag("playlist-results").performScrollToIndex(19)
        ui.onNodeWithText("Field Notes").assertIsDisplayed().performClick()
        ui.runOnIdle { org.junit.Assert.assertEquals("Field Notes", chosen) }
        ui.onNodeWithTag("playlist-results").performScrollToIndex(0)
        ui.onNode(hasSetTextAction()).performTextInput("Quiet")
        ui.onNodeWithText("Quiet Weather").assertIsDisplayed()
        ui.onNodeWithText("After Hours").assertDoesNotExist()
    }

    @Test fun studio() {
        val sample = playerScenes().first()
        val draft = ArtworkDraft()
        ui.setContent {
            SheetStill(sample, WindowInsets(bottom = 20.dp), backdrop = { DraftPlayer(sample, draft) }) {
                ResonanceSheetContent(studioSheetLabels, {}, presentation = SheetPresentation.COMPACT,
                    style = sample.sheetStyle().forModal(),
                    header = { StudioSheetHeader(it, draft) }, footer = {
                        ResonanceButton("Done", {}, Modifier.fillMaxWidth(), it.sheetControl(IconEmphasis.PRIMARY))
                    }, body = { StudioSheetBody(it, draft) })
            }
        }
        ui.onNodeWithText("Done").assertIsDisplayed()
        ui.onNodeWithText("Ambient").performClick()
        ui.onNodeWithContentDescription("Artwork size").performSemanticsAction(
            androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(.64f) }
        ui.runOnIdle { assertTrue(draft.dirty) }
        saveGallery("sheet-studio")
    }

    @Test @Config(qualifiers = "w1080dp-h820dp-xhdpi")
    fun environments() {
        val samples = playerScenes()
        ui.setContent {
            Study(samples[0], "Sheet materials") {
                val cases = listOf(
                    Triple("Dark Frost", samples[0], MaterialVariant.FROST),
                    Triple("Warm Pearl", samples[1], MaterialVariant.PEARL),
                    Triple("OLED Obsidian", samples[2], MaterialVariant.OBSIDIAN),
                    Triple("Matte", samples[0], MaterialVariant.MATTE),
                    Triple("Forced opaque", samples[0], MaterialVariant.FROST)
                )
                for (group in cases.chunked(3)) {
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for ((name, scene, variant) in group) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(name)
                                Box(Modifier.weight(1f)) {
                                    SheetStill(scene, backdrop = { Box(Modifier.fillMaxSize()) }) {
                                        val style = scene.sheetStyle(variant, opaque = name == "Forced opaque" || variant == MaterialVariant.OBSIDIAN)
                                            .copy(backing = SheetGeometry.scrim.compositeOver(scene.field.base))
                                        // The flat fixture paints a controlled swatch behind the single material pass.
                                        ResonanceSheetContent(trackSheetLabels, {}, style = style,
                                            header = { TrackSheetHeader(scene, it) }) { surface ->
                                            Column {
                                                ResonanceSheetAction("Add to favorites", Icons.Rounded.Info, surface, {})
                                                ResonanceSheetAction("Track information", Icons.Rounded.Info, surface, {})
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        ui.onAllNodesWithText("Track information").assertCountEquals(5)[4].assertIsDisplayed()
        saveGallery("sheet-environments")
    }

    @Test @Config(qualifiers = "w684dp-h820dp-xhdpi")
    fun accessibility() {
        val sample = playerScenes().first()
        val label = "இந்தப் பாடலை அடுத்ததாக இயக்கு · Add this song to the front of the listening queue"
        val paint = Paint()
        assertTrue(label.filter { it in '\u0B80'..'\u0BFF' && it.isLetter() }.toSet().all { paint.hasGlyph(it.toString()) })
        ui.setContent {
            Study(sample, "Sheet accessibility") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    for ((i, scale) in listOf(1.4f, 2f).withIndex()) {
                        Column(Modifier.weight(1f)) {
                            Text(if (i == 0) "140% · 304 dp" else "200% · 304 dp · RTL")
                            Box(Modifier.fillMaxWidth().height(620.dp)) {
                                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, scale),
                                    LocalLayoutDirection provides if (i == 0) LayoutDirection.Ltr else LayoutDirection.Rtl) {
                                    SheetStill(sample, WindowInsets(bottom = 32.dp),
                                        backdrop = { Box(Modifier.fillMaxSize()) }) {
                                        ResonanceSheetContent(SheetLabels("Track options", "Close sheet"), {},
                                            style = sample.sheetStyle().forModal(),
                                            header = { ResonanceSheetTitle("இனிய இரவு") },
                                            footer = { ResonanceButton("Done", {}, Modifier.fillMaxWidth(),
                                                style = it.sheetControl(IconEmphasis.PRIMARY)) }) { surface ->
                                            Column(Modifier.verticalScroll(rememberScrollState())) {
                                                ResonanceSheetAction(label, Icons.Rounded.Info, surface, {})
                                                ResonanceSheetAction("Remove from this playlist", Icons.Rounded.Info,
                                                    surface, {}, destructive = true)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        for (labelToCheck in listOf(label, "Remove from this playlist", "Done")) {
            val matches = ui.onAllNodesWithText(labelToCheck).assertCountEquals(2)
            matches[0].assertIsDisplayed()
            matches[1].assertIsDisplayed()
        }
        saveGallery("sheet-accessibility")
    }
}
