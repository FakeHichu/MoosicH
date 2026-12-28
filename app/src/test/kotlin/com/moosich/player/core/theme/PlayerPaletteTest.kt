package com.moosich.player.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.moosich.player.model.*
import com.moosich.player.repository.SkinPresets
import org.junit.Assert.*
import org.junit.Test

class PlayerPaletteTest {
    @Test fun coverExtremesPreserveContrast() {
        for (preset in SkinPresets.all) {
            for (cover in listOf(null, Color.Black, Color.White, Color.Transparent, Color.Magenta)) {
                val (c, top) = playerColors(preset.copy(colorMode = ColorMode.ARTWORK, backdrop = Backdrop.SOFT), cover)
                for (bg in listOf(top, c.background, c.surface, c.primaryContainer, c.secondaryContainer)) {
                    for (fg in listOf(c.onBackground, c.onSurfaceVariant, c.primary, c.secondary, c.tertiary)) {
                        val a = bg.luminance() + .05f
                        val b = fg.luminance() + .05f
                        assertTrue(preset.id, maxOf(a, b) / minOf(a, b) >= 4.5f)
                    }
                }
            }
        }
    }

    @Test fun fixedAndLockedColorsIgnoreCover() {
        val fixed = SkinPresets.obsidian.copy(colorMode = ColorMode.FIXED)
        val locked = fixed.copy(colorMode = ColorMode.ARTWORK, lockedColors = PaletteRole.values().toSet())
        val expected = playerColors(fixed, null)
        for (skin in listOf(fixed, locked, fixed.copy(colorMode = ColorMode.BLEND, blendPercent = 0))) {
            val colors = playerColors(skin, Color.Red)
            assertEquals(expected.top, colors.top)
            assertEquals(expected.scheme.tertiary, colors.scheme.tertiary)
            assertEquals(expected.scheme.primary, colors.scheme.primary)
        }
        assertEquals(Color.Black, playerColors(locked.copy(backdrop = Backdrop.BLACK), Color.White).top)
        assertNull(skinFont(null))
    }
}
