package com.moosich.player.core.theme.material

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.moosich.player.core.theme.scheme
import com.moosich.player.repository.SkinPresets
import org.junit.Assert.*
import org.junit.Test

class FrostTest {
    private val frost = Frost()
    private val light = lightColorScheme(background = Color.White, surface = Color.White)

    private fun assertReadable(result: ResolvedFrost) {
        val surface = result.predictedSurface
        assertEquals(1f, surface.alpha, 0f)
        for (text in listOf(result.primaryText, result.secondaryText)) {
            assertEquals(1f, text.alpha, 0f)
            val a = surface.luminance() + .05f
            val b = text.luminance() + .05f
            assertTrue(result.toString(), maxOf(a, b) / minOf(a, b) >= 4.5f)
        }
    }

    @Test fun provisionalDefaults() {
        assertEquals(Frost(.84f, .08f, .16f), frost)
        val result = frost.resolve(light, Color.White)
        assertEquals(Color.White.copy(alpha = .84f), result.fill)
        assertEquals(Color.White.copy(alpha = .16f), result.edgeHighlight)
    }

    @Test fun inclusiveBoundaries() {
        val clear = Frost(0f, 0f, 0f).resolve(light, Color.Black, Color.Red)
        assertEquals(Color.Black, clear.predictedSurface)
        assertEquals(0f, clear.edgeHighlight.alpha, 0f)
        val solid = Frost(1f, 1f, 1f).resolve(light, Color.Black, Color.Red)
        assertEquals(Color.Red, solid.predictedSurface)
        assertEquals(Color.White, solid.edgeHighlight)
    }

    @Test fun invalidFractionsAreRejectedEvenOnCopy() {
        for (v in listOf(-.01f, 1.01f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) { frost.copy(opacity = v) }
            assertThrows(IllegalArgumentException::class.java) { frost.copy(ambientInfluence = v) }
            assertThrows(IllegalArgumentException::class.java) { frost.copy(edgeIntensity = v) }
        }
    }

    @Test fun tintThenCompositeIsDeterministic() {
        val ambient = Color.Red.copy(alpha = .5f)
        val result = frost.resolve(light, Color.Blue, ambient)
        val tint = Color.Red.copy(alpha = ambient.alpha * .08f).compositeOver(Color.White)
        assertEquals(tint.copy(alpha = .84f), result.fill)
        assertEquals(result.fill.compositeOver(Color.Blue), result.predictedSurface)
        assertEquals(result, frost.resolve(light, Color.Blue, ambient))
    }

    @Test fun contrastUsesCompositeEvenWhenFillWouldPass() {
        val theme = light.copy(onSurface = Color.Black, onSurfaceVariant = Color.Black)
        val result = Frost(opacity = .1f).resolve(theme, Color.Black)
        assertReadable(result)
        assertNotEquals(Color.Black, result.primaryText)
    }

    @Test fun missingAmbientRetainsThemeSurface() {
        val expected = frost.resolve(light, Color.Blue)
        assertEquals(Color.White.copy(alpha = frost.opacity), expected.fill)
        for (ambient in listOf(Color.Unspecified, Color.Transparent, null)) {
            assertEquals(expected, frost.resolve(light, Color.Blue, ambient))
        }
    }

    @Test fun uncertainBackgroundAndExplicitFallbackAgree() {
        val theme = light.copy(surface = Color(0xFF777777), onSurface = Color.Gray)
        val forced = frost.resolve(theme, Color.Blue, Color.Red, forceOpaque = true)
        assertEquals(theme.surface, forced.fill)
        assertEquals(forced.fill, forced.predictedSurface)
        assertEquals(forced, frost.resolve(theme))
        assertEquals(forced, frost.resolve(theme, Color.Red.copy(alpha = .9f), Color.Green))
        assertReadable(forced)
    }

    @Test fun blackThemeFallbackSuppressesEvenWhiteAmbient() {
        val theme = scheme(SkinPresets.obsidian).copy(background = Color.Black)
        val result = frost.resolve(theme, Color.Black, Color.White, forceOpaque = true)
        assertEquals(Color.Black, result.fill)
        assertReadable(result)
    }

    @Test fun presetAndArtworkMatrixProtectsBothTextRoles() {
        val accents = listOf(null, Color.Magenta, Color.Green, Color(0xFFFEFEFE), Color(0xFF010101))
        for (preset in SkinPresets.all) {
            val theme = scheme(preset)
            assertReadable(frost.resolve(theme))
            for (backing in listOf(Color.White, Color.Black, theme.background)) {
                for (ambient in accents) assertReadable(frost.resolve(theme, backing, ambient))
            }
        }
    }
}
