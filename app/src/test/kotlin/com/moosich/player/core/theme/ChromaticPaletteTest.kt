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

class ChromaticPaletteTest {
    private val skin = SkinPresets.all.first { it.id == "aurora" }.copy(colorMode = ColorMode.ARTWORK)
    private val profile = requireNotNull(Art.sunset.analyze())
    private val uniform = RenderEnvironment(34, true, background = BackgroundReliability.KNOWN_UNIFORM)

    @Test fun fixedZeroBlendAndLocksSkipAnalysis() {
        fun noArt(config: SkinConfig) = chromaticPalette(config) { error("unexpected sampling") }
        val fixed = noArt(skin.copy(colorMode = ColorMode.FIXED))
        assertEquals(Color(skin.backgroundColor), fixed.backgroundBase)
        assertEquals(Color(skin.primaryColor), fixed.ambientPrimary)
        assertEquals(Color(skin.secondaryColor), fixed.ambientSecondary)
        assertEquals(Color(skin.accentColor), fixed.accentCandidate)
        assertNull(fixed.materialTint)
        assertEquals(fixed, noArt(skin.copy(lockedColors = PaletteRole.entries.toSet())))
        for (percent in listOf(-1, 0)) {
            assertEquals(fixed, noArt(skin.copy(colorMode = ColorMode.BLEND, blendPercent = percent)))
        }
    }

    @Test fun noPriorArtworkLeaksIntoFallback() {
        val expected = chromaticPalette(skin.copy(colorMode = ColorMode.FIXED)) { null }
        assertNotEquals(expected, chromaticPalette(skin) { profile })
        for (fixture in listOf(Art.transparent, Art.missing, Art.invalid)) {
            assertEquals(expected, chromaticPalette(skin) { fixture?.analyze() })
        }
        assertNotEquals(expected, chromaticPalette(SkinPresets.obsidian) { null })
    }

    @Test fun blendUsesSkinEndpointsAndScalesMaterialWeightOnce() {
        val adapted = chromaticPalette(skin) { profile }
        fun blend(percent: Int) = chromaticPalette(skin.copy(colorMode = ColorMode.BLEND, blendPercent = percent)) { profile }
        assertEquals(adapted, blend(100))
        assertEquals(adapted, blend(101))
        val half = blend(50)
        assertEquals(lerp(Color(skin.primaryColor), adapted.ambientPrimary, .5f), half.ambientPrimary)
        assertEquals(lerp(Color(skin.backgroundColor), adapted.backgroundBase, .5f), half.backgroundBase)
        assertEquals(adapted.ambientPrimary.copy(alpha = .5f), half.materialTint)
    }

    @Test fun eachEnvironmentalLockKeepsItsOwnRole() {
        val original = chromaticPalette(skin) { profile }
        fun locked(role: PaletteRole) = chromaticPalette(skin.copy(lockedColors = setOf(role))) { profile }
        assertEquals(original.copy(backgroundBase = Color(skin.backgroundColor)), locked(PaletteRole.BACKGROUND))
        assertEquals(original.copy(ambientPrimary = Color(skin.primaryColor)), locked(PaletteRole.PRIMARY))
        assertEquals(original.copy(ambientSecondary = Color(skin.secondaryColor)), locked(PaletteRole.SECONDARY))
        assertEquals(original.copy(accentCandidate = Color(skin.accentColor)), locked(PaletteRole.ACCENT))
        assertEquals(original.copy(materialTint = null), locked(PaletteRole.SURFACE))
        assertEquals(original, locked(PaletteRole.TEXT))
        assertEquals(original, locked(PaletteRole.MUTED))
    }

    @Test fun autoPreservesSkinRolesAndRespectsLayoutAccentEligibility() {
        val auto = skin.copy(colorMode = ColorMode.AUTO, layout = PlayerLayout.COMPACT, backdrop = Backdrop.DEFAULT)
        val fixed = chromaticPalette(auto) { null }
        val adapted = chromaticPalette(auto) { profile }
        assertEquals(fixed, adapted.copy(materialTint = null))
        assertNotNull(adapted.materialTint)
        val immersive = chromaticPalette(auto.copy(layout = PlayerLayout.IMMERSIVE)) { profile }
        assertNotEquals(fixed.accentCandidate, immersive.accentCandidate)
    }

    @Test fun fullAdaptationKeepsNeutralArtNeutralAndCapsChroma() {
        for (art in Art.gallery + listOf(Art.black, Art.white, Art.logo, Art.partial, Art.tiny)) {
            val source = requireNotNull(art.analyze())
            val palette = chromaticPalette(skin) { source }
            assertEquals(palette, chromaticPalette(skin) { source })
            for (color in listOf(palette.ambientPrimary, palette.ambientSecondary,
                palette.accentCandidate, requireNotNull(palette.materialTint))) {
                assertTrue(color.chroma <= .625f)
                assertTrue(color.red in 0f..1f && color.green in 0f..1f && color.blue in 0f..1f)
                if (source.monochrome) assertEquals(0f, color.chroma, 0f)
            }
            if (source.monochrome) assertEquals(0f, palette.backgroundBase.chroma, 0f)
        }
        val ocean = chromaticPalette(skin) { Art.ocean.analyze() }.ambientPrimary
        val amber = chromaticPalette(skin) { Art.amber.analyze() }.ambientPrimary
        assertTrue(ocean.blue > ocean.red)
        assertTrue(amber.red > amber.blue)
    }

    @Test fun everyPresetAndMaterialRetainsTextContrastOnRealUniformBase() {
        val decision = uniform.decide(RenderQuality.AUTO)
        val sources = listOf(Art.neon, Art.black, Art.white, Art.complementary, Art.mono).map { it.analyze() }
        for (preset in SkinPresets.all) {
            val active = preset.copy(colorMode = ColorMode.ARTWORK)
            val theme = scheme(active)
            for (source in sources) {
                val palette = chromaticPalette(active) { source }
                for (variant in MaterialVariant.entries) {
                    val result = variant.resolve(theme, decision, palette.backgroundBase, palette.materialTint)
                    assertTrue(contrast(result.primaryText, result.predictedSurface) >= 4.5f)
                    assertTrue(contrast(result.secondaryText, result.predictedSurface) >= 4.5f)
                }
            }
        }
    }

    @Test fun derivedColorDoesNotOverrideOpaqueDecisionsOrOled() {
        val oled = SkinPresets.obsidian.copy(colorMode = ColorMode.ARTWORK)
        val palette = chromaticPalette(oled) { profile }
        assertEquals(Color.Black, palette.backgroundBase)
        assertEquals(Color.Black, chromaticPalette(skin.copy(backdrop = Backdrop.BLACK)) { profile }.backgroundBase)
        for (env in listOf(uniform.copy(background = BackgroundReliability.UNKNOWN),
            uniform.copy(background = BackgroundReliability.UNRELIABLE), uniform.copy(powerSave = true),
            uniform.copy(requireOpaque = true))) {
            val decision = env.decide(RenderQuality.ULTRA)
            for (variant in MaterialVariant.entries) {
                val result = variant.resolve(scheme(oled), decision, Color.Magenta, palette.materialTint)
                assertEquals(Color.Black, result.fill)
                assertEquals(result.fill, result.predictedSurface)
                assertTrue(contrast(result.primaryText, result.fill) >= 4.5f)
                assertTrue(contrast(result.secondaryText, result.fill) >= 4.5f)
            }
        }
    }
}
