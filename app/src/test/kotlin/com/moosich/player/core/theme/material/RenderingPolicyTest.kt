package com.moosich.player.core.theme.material

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.material.BackgroundReliability.*
import com.moosich.player.core.theme.material.RenderFeature.*
import com.moosich.player.core.theme.material.RenderTier.*
import org.junit.Assert.*
import org.junit.Test

class RenderingPolicyTest {
    private val accelerated = RenderEnvironment(34, hardwareAccelerated = true, background = KNOWN_UNIFORM)

    @Test fun autoAndManualCeilingsAcrossPlatformBoundaries() {
        fun checkTiers(sdk: Int, auto: RenderTier, ultra: RenderTier) {
            val env = accelerated.copy(sdkInt = sdk)
            assertEquals("Auto on API $sdk", auto, env.decide(RenderQuality.AUTO).tier)
            assertEquals("Balanced on API $sdk", auto, env.decide(RenderQuality.BALANCED).tier)
            assertEquals("Ultra on API $sdk", ultra, env.decide(RenderQuality.ULTRA).tier)
            assertEquals(LITE, env.decide(RenderQuality.LITE).tier)
            assertEquals(BATTERY_SAVER, env.decide(RenderQuality.BATTERY_SAVER).tier)
        }

        for (sdk in listOf(23, 29, 30)) checkTiers(sdk, LITE, LITE)
        for (sdk in listOf(31, 32)) checkTiers(sdk, BALANCED, BALANCED)
        for (sdk in listOf(33, 34, 100)) checkTiers(sdk, BALANCED, ULTRA)
    }

    @Test fun softwareStillPermitsNativeTranslucencyButCapsHardwareEffects() {
        for (sdk in listOf(31, 34)) {
            val software = accelerated.copy(sdkInt = sdk, hardwareAccelerated = false)
            for (request in listOf(RenderQuality.AUTO, RenderQuality.BALANCED, RenderQuality.ULTRA)) {
                val result = software.decide(request)
                assertEquals(LITE, result.tier)
                assertTrue(result.canUse(TRANSLUCENCY))
                assertFalse(result.isEligible(RENDER_EFFECT))
                assertFalse(result.isEligible(RUNTIME_SHADER))
            }
        }
    }

    @Test fun systemPowerSavingOverridesEveryRequestIncludingLite() {
        val saver = accelerated.decide(RenderQuality.BATTERY_SAVER)
        assertEquals(BATTERY_SAVER, saver.tier)
        assertTrue(saver.forceOpaque)
        for (env in listOf(accelerated, accelerated.copy(sdkInt = 23, hardwareAccelerated = false))) {
            for (request in RenderQuality.entries) {
                assertEquals(saver, env.copy(powerSave = true).decide(request))
            }
        }
    }

    @Test fun eligibilityDoesNotEnableUnimplementedEffects() {
        for (sdk in listOf(30, 31, 32, 33, 100)) {
            val env = accelerated.copy(sdkInt = sdk)
            for (request in RenderQuality.entries) {
                val result = env.decide(request)
                assertEquals(result, env.decide(request))
                val layer = sdk >= 31 && request !in listOf(RenderQuality.LITE, RenderQuality.BATTERY_SAVER)
                assertEquals(layer, result.isEligible(RENDER_EFFECT))
                assertEquals(sdk >= 33 && request == RenderQuality.ULTRA, result.isEligible(RUNTIME_SHADER))
                assertFalse(result.canUse(RENDER_EFFECT))
                assertFalse(result.canUse(RUNTIME_SHADER))
            }
        }
    }

    @Test fun accessibilityForcesOpaqueWithoutReducingQuality() {
        for (request in RenderQuality.entries) {
            val normal = accelerated.decide(request)
            val opaque = accelerated.copy(requireOpaque = true).decide(request)
            assertTrue(opaque.forceOpaque)
            assertFalse(opaque.canUse(TRANSLUCENCY))
            assertEquals(normal.tier, opaque.tier)
            assertEquals(normal.isEligible(RENDER_EFFECT), opaque.isEligible(RENDER_EFFECT))
            assertEquals(normal.isEligible(RUNTIME_SHADER), opaque.isEligible(RUNTIME_SHADER))
        }
    }

    @Test fun unknownAndChangingBackgroundsRejectEvenAnOpaqueArtworkAverage() {
        val theme = lightColorScheme()
        val frost = Frost()
        assertTrue(RenderEnvironment(34, true).decide(RenderQuality.AUTO).forceOpaque)
        for (sdk in listOf(23, 34)) {
            for (background in listOf(UNKNOWN, UNRELIABLE)) {
                val decision = accelerated.copy(sdkInt = sdk, background = background).decide(RenderQuality.ULTRA)
                assertEquals(if (sdk == 23) LITE else ULTRA, decision.tier)
                assertTrue(decision.forceOpaque)
                val surface = frost.resolve(theme, Color.Magenta, Color.Blue, forceOpaque = decision.forceOpaque)
                assertEquals(frost.resolve(theme), surface)
                assertEquals(1f, surface.fill.alpha, 0f)
            }
        }
    }

    @Test fun uniformBackingPreservesDirectFrostResolutionAndContrast() {
        val theme = darkColorScheme()
        val frost = Frost()
        val decision = accelerated.decide(RenderQuality.AUTO)
        assertTrue(decision.canUse(TRANSLUCENCY))
        for (backing in listOf(Color.White, Color.Black, Color.Unspecified, Color.Red.copy(alpha = .5f))) {
            val surface = frost.resolve(theme, backing, Color.Cyan, forceOpaque = decision.forceOpaque)
            assertEquals(frost.resolve(theme, backing, Color.Cyan), surface)
            assertTrue(contrast(surface.primaryText, surface.predictedSurface) >= 4.5f)
            assertTrue(contrast(surface.secondaryText, surface.predictedSurface) >= 4.5f)
            if (backing == Color.Unspecified || backing.alpha < 1f) assertEquals(1f, surface.fill.alpha, 0f)
            else assertTrue(surface.fill.alpha < 1f)
        }
    }

    @Test fun explicitOpacityPreservesOledBlackAtUltra() {
        val decision = accelerated.copy(requireOpaque = true).decide(RenderQuality.ULTRA)
        val theme = darkColorScheme(background = Color.Black)
        val surface = Frost().resolve(theme, Color.White, Color.Yellow, forceOpaque = decision.forceOpaque)
        assertEquals(Color.Black, surface.fill)
        assertTrue(contrast(surface.primaryText, surface.fill) >= 4.5f)
        assertTrue(contrast(surface.secondaryText, surface.fill) >= 4.5f)
    }
}
