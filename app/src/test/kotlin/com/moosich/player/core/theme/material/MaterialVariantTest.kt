package com.moosich.player.core.theme.material

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.material.MaterialVariant.*
import com.moosich.player.core.theme.scheme
import com.moosich.player.repository.SkinPresets
import org.junit.Assert.*
import org.junit.Test

class MaterialVariantTest {
    private val uniform = RenderEnvironment(34, true, background = BackgroundReliability.KNOWN_UNIFORM)
    private val auto = uniform.decide(RenderQuality.AUTO)
    private val solid = uniform.copy(requireOpaque = true).decide(RenderQuality.ULTRA)
    private val backing = Color(0xFF524578)

    private fun assertReadable(result: ResolvedFrost) {
        assertEquals(1f, result.predictedSurface.alpha, 0f)
        for (text in listOf(result.primaryText, result.secondaryText)) {
            assertEquals(1f, text.alpha, 0f)
            assertTrue(result.toString(), contrast(text, result.predictedSurface) >= 4.5f)
        }
    }

    @Test fun sixValidatedDefaults() {
        assertEquals(
            mapOf(
                CRYSTAL to Frost(.42f, .14f, .24f), FROST to Frost(.84f, .08f, .16f),
                OBSIDIAN to Frost(.92f, .05f, .12f), PEARL to Frost(.78f, .10f, .18f),
                PRISM to Frost(.62f, .18f, .22f), MATTE to Frost(1f, .03f, 0f)
            ),
            MaterialVariant.entries.associateWith { it.defaults }
        )
    }

    @Test fun frostRetainsDirectCallerBehavior() {
        for (scheme in listOf(darkColorScheme(), lightColorScheme())) {
            for (color in listOf(Color.Black, Color.White, Color.Unspecified, Color.Transparent)) {
                for (decision in listOf(auto, solid)) {
                    assertEquals(
                        Frost().resolve(scheme, color, Color.Magenta, decision.forceOpaque),
                        FROST.resolve(scheme, decision, color, Color.Magenta)
                    )
                }
            }
        }
    }

    @Test fun presetMatrixChecksPredictedInteriorAndBothTextRoles() {
        val ambient = listOf(null, Color.Green, Color.Magenta, Color(0xFF010101), Color(0xFFFEFEFE))
        for (preset in SkinPresets.all) {
            val scheme = scheme(preset)
            for (variant in MaterialVariant.entries) {
                assertReadable(variant.resolve(scheme, solid))
                for (bg in listOf(Color.Black, Color.White, scheme.background)) {
                    for (accent in ambient) {
                        val result = variant.resolve(scheme, auto, bg, accent)
                        assertEquals(variant.defaults.opacity, result.fill.alpha, .002f)
                        assertEquals(result.fill.compositeOver(bg), result.predictedSurface)
                        assertReadable(result)
                    }
                }
            }
        }
    }

    @Test fun everyFallbackIgnoresAmbientAndUntrustedBacking() {
        val decisions = listOf(
            solid,
            uniform.copy(background = BackgroundReliability.UNKNOWN).decide(RenderQuality.AUTO),
            uniform.copy(background = BackgroundReliability.UNRELIABLE).decide(RenderQuality.ULTRA),
            uniform.copy(powerSave = true).decide(RenderQuality.ULTRA),
            uniform.decide(RenderQuality.BATTERY_SAVER)
        )
        val scheme = lightColorScheme()
        for (variant in MaterialVariant.entries) {
            val fallback = variant.resolve(scheme, auto, Color.Unspecified)
            assertEquals(1f, fallback.fill.alpha, 0f)
            assertEquals(fallback, variant.resolve(scheme, auto, Color.Red.copy(alpha = .5f)))
            for (decision in decisions) {
                assertEquals(fallback, variant.resolve(scheme, decision, backing, Color.Cyan))
                assertReadable(fallback)
            }
        }
        assertTrue(OBSIDIAN.resolve(scheme, solid).fill.luminance() < .05f)
        assertNotEquals(MATTE.resolve(scheme, solid).fill, CRYSTAL.resolve(scheme, solid).fill)
    }

    @Test fun oledPreservationWinsOverPigmentOnlyOnFallback() {
        val scheme = darkColorScheme(background = Color.Black)
        for (variant in MaterialVariant.entries) {
            val result = variant.resolve(scheme, solid, Color.Black, Color.Yellow)
            assertEquals(Color.Black, result.fill)
            assertReadable(result)
        }
        assertTrue(PEARL.resolve(scheme, auto, Color.Black).predictedSurface.luminance() > .35f)
    }

    @Test fun matteHasNeitherTranslucencyNorRimAtAnyTier() {
        for (quality in RenderQuality.entries) {
            val result = MATTE.resolve(darkColorScheme(), uniform.decide(quality), backing, Color.Red)
            assertEquals(1f, result.fill.alpha, 0f)
            assertEquals(result.fill, result.predictedSurface)
            assertEquals(0f, result.edgeHighlight.alpha, 0f)
            assertNull(result.edgeEnd)
        }
    }

    @Test fun borderlessMatteSeparatesFromOrdinaryThemeBackings() {
        for (scheme in listOf(darkColorScheme(), lightColorScheme())) {
            for (decision in listOf(auto, solid)) {
                val fill = MATTE.resolve(scheme, decision, scheme.background).fill
                assertTrue(contrast(fill, scheme.background) > 1.1f)
            }
        }
    }

    @Test fun personalitiesAndHierarchySurviveIdenticalInputs() {
        val scheme = darkColorScheme()
        val samples = MaterialVariant.entries.associateWith { it.resolve(scheme, auto, backing, Color.Cyan) }
        for ((variant, result) in samples) {
            assertEquals(result, variant.resolve(scheme, auto, backing, Color.Cyan))
            assertNotEquals(variant.name, result.primaryText, result.secondaryText)
        }
        assertEquals(6, samples.values.map { it.predictedSurface }.distinct().size)
        assertTrue(samples.getValue(PEARL).primaryText.luminance() < .1f)
        val smoked = samples.getValue(OBSIDIAN)
        assertTrue(smoked.primaryText.luminance() > smoked.secondaryText.luminance())
        assertTrue(smoked.secondaryText.luminance() > smoked.predictedSurface.luminance())
        val prism = samples.getValue(PRISM)
        assertNotEquals(prism.edgeHighlight, requireNotNull(prism.edgeEnd))
    }
}
