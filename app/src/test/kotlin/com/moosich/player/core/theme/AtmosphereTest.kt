package com.moosich.player.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.moosich.player.core.ArtworkFixtures as Art
import com.moosich.player.core.chroma
import com.moosich.player.core.theme.material.*
import com.moosich.player.model.*
import com.moosich.player.repository.SkinPresets
import org.junit.Assert.*
import org.junit.Test

class AtmosphereTest {
    private val dark = SkinPresets.all.first { it.id == "aurora" }.copy(colorMode = ColorMode.ARTWORK)
    private val skin = scheme(dark)
    private val env = RenderEnvironment(34, true)
    private val balanced = RenderTier.BALANCED
    private fun field(config: SkinConfig = dark) = chromaticPalette(config) { Art.ocean.analyze() }.atmosphere(balanced)

    @Test fun preservesModeEndpointsAndLocks() {
        val fixed = chromaticPalette(dark.copy(colorMode = ColorMode.FIXED)) { error("fixed") }.atmosphere(balanced)
        assertEquals(skin.background, fixed.base)
        assertEquals(fixed, chromaticPalette(dark) { null }.atmosphere(balanced))
        val adaptive = field()
        assertNotEquals(fixed, adaptive)
        assertEquals(adaptive, field())
        val mixed = field(dark.copy(colorMode = ColorMode.BLEND, blendPercent = 50))
        assertEquals(lerp(fixed.base, adaptive.base, .5f), mixed.base)
        val locked = field(dark.copy(lockedColors = setOf(PaletteRole.BACKGROUND, PaletteRole.PRIMARY, PaletteRole.SURFACE)))
        assertEquals(fixed.base, locked.base)
        assertEquals(fixed.primary, locked.primary)
        assertNull(locked.materialTint)
    }

    @Test fun retainsSourceVariationAndNeutrality() {
        val cold = requireNotNull(field().primary)
        val warm = requireNotNull(chromaticPalette(dark) { Art.amber.analyze() }.atmosphere(balanced).primary)
        assertTrue(cold.blue > cold.red && warm.red > warm.blue)
        val mono = chromaticPalette(dark) { Art.mono.analyze() }.atmosphere(balanced)
        for (color in listOfNotNull(mono.base, mono.primary, mono.secondary)) assertEquals(0f, color.chroma, 0f)
        val neon = chromaticPalette(dark) { Art.neon.analyze() }.atmosphere(balanced)
        assertTrue(neon.primary!!.chroma <= .55f && neon.primary.alpha < .67f)
        assertTrue(neon.secondary!!.chroma <= .39f)
    }

    @Test fun lightAndBlackReduceIllumination() {
        val paper = field(SkinPresets.all.first { it.id == "paper" }.copy(colorMode = ColorMode.ARTWORK))
        val black = field(dark.copy(backdrop = Backdrop.BLACK))
        assertTrue(paper.primary!!.alpha < field().primary!!.alpha)
        assertTrue(black.primary!!.alpha < paper.primary.alpha)
        assertNull(black.secondary)
        assertEquals(Color.Black, black.base)
    }

    @Test fun tiersRespectPowerAndSoftwareCaps() {
        val palette = chromaticPalette(dark) { Art.sunset.analyze() }
        val normal = palette.atmosphere(balanced)
        assertEquals(normal, palette.atmosphere(RenderTier.ULTRA))
        assertNotNull(normal.secondary)
        val lite = env.copy(hardwareAccelerated = false).decide(RenderQuality.ULTRA)
        assertEquals(normal.copy(secondary = null), palette.atmosphere(lite.tier))
        val saving = env.copy(powerSave = true, background = BackgroundReliability.KNOWN_UNIFORM)
            .decide(RenderQuality.ULTRA)
        assertEquals(normal.uniform, palette.atmosphere(saving.tier))
        assertEquals(1f, normal.uniform.material(MaterialVariant.FROST, skin, saving).fill.alpha, 0f)
    }

    @Test fun illuminationCannotAuthorizeTranslucency() {
        val lit = field()
        val solid = lit.uniform
        assertEquals(BackgroundReliability.UNRELIABLE, lit.reliability)
        val allowed = env.copy(background = solid.reliability).decide(RenderQuality.AUTO)
        for (variant in MaterialVariant.entries) {
            assertEquals(1f, lit.material(variant, skin, allowed).fill.alpha, 0f)
            assertEquals(variant.resolve(skin, allowed, solid.base, solid.materialTint),
                solid.material(variant, skin, allowed))
            for (policy in listOf(env, env.copy(background = solid.reliability, requireOpaque = true))) {
                assertEquals(1f, solid.material(variant, skin, policy.decide(RenderQuality.AUTO)).fill.alpha, 0f)
            }
        }
    }

    @Test fun bothTextRolesRemainReadableAcrossAllSkinsAndMaterials() {
        for (preset in SkinPresets.all) {
            val lit = field(preset.copy(colorMode = ColorMode.ARTWORK))
            for (area in listOf(lit, lit.uniform)) {
                val decision = env.copy(background = area.reliability).decide(RenderQuality.AUTO)
                for (variant in MaterialVariant.entries) {
                    val result = area.material(variant, scheme(preset), decision)
                    assertTrue(contrast(result.primaryText, result.predictedSurface) >= 4.5f)
                    assertTrue(contrast(result.secondaryText, result.predictedSurface) >= 4.5f)
                }
            }
        }
    }
}
