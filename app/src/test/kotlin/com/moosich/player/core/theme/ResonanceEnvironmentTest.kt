package com.moosich.player.core.theme

import androidx.compose.ui.graphics.Color
import com.moosich.player.core.theme.material.*
import com.moosich.player.model.Backdrop
import com.moosich.player.model.ColorMode
import com.moosich.player.model.PaletteRole
import com.moosich.player.repository.SkinPresets
import com.moosich.player.repository.SkinRule
import com.moosich.player.repository.SkinSelection
import org.junit.Assert.*
import org.junit.Test

class ResonanceEnvironmentTest {
    @Test fun onlyUnselectedDefaultFollowsSystemAppearance() {
        val preset = SkinPresets.obsidian
        val explicit = SkinSelection(preset, emptyMap(), false, null)
        val adaptive = explicit.copy(usesDefault = true)
        assertEquals(preset, resonanceSkin(explicit, false))
        assertNotEquals(resonanceSkin(adaptive, true).backgroundColor, resonanceSkin(adaptive, false).backgroundColor)
        assertEquals(preset, resonanceSkin(SkinSelection(preset, emptyMap(), false, SkinRule.Night), false))
    }

    @Test fun fixedLockedAndBlackBackgroundsKeepTheirPaintedIdentity() {
        val decision = RenderDecision(RenderTier.BALANCED, false)
        val palette = ChromaticPalette(Color.Black, Color.Red, Color.White, Color.White, null)
        for (skin in listOf(SkinPresets.obsidian.copy(backdrop = Backdrop.BLACK),
            SkinPresets.obsidian.copy(colorMode = ColorMode.FIXED),
            SkinPresets.obsidian.copy(lockedColors = setOf(PaletteRole.BACKGROUND)))) {
            val field = palette.shellField(skin, decision)
            assertEquals(Color.Black, field.base)
            assertEquals(BackgroundReliability.KNOWN_UNIFORM, field.reliability)
        }
    }
}
