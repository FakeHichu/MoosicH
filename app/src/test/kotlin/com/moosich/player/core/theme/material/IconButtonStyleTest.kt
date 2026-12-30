package com.moosich.player.core.theme.material

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.scheme
import com.moosich.player.repository.SkinPresets
import org.junit.Assert.*
import org.junit.Test

class IconButtonStyleTest {
    private val env = RenderEnvironment(34, true, background = BackgroundReliability.KNOWN_UNIFORM)
    private val normal = env.decide(RenderQuality.AUTO)

    @Test fun iconContrastUsesEachActualInteriorAcrossPresets() {
        for (preset in SkinPresets.all) {
            val theme = scheme(preset)
            for (accent in listOf(theme.background, theme.tertiary, Color(0xFF777777), Color(0x44FFEECC))) {
                for (emphasis in IconEmphasis.entries) {
                    val face = IconButtonStyle(emphasis, normal, theme.background, accent).resolve(theme)
                    assertEquals(face.fill.compositeOver(theme.background), face.interior)
                    assertTrue(contrast(face.icon, face.interior) >= 4.5f)
                    if (emphasis == IconEmphasis.PRIMARY) assertTrue(contrast(face.fill, theme.background) >= 3f)
                    if (emphasis == IconEmphasis.GHOST) assertEquals(Color.Transparent, face.fill)
                }
            }
        }
    }

    @Test fun glassPreservesSingleResolverPass() {
        for (preset in SkinPresets.all) {
            val theme = scheme(preset)
            for (variant in MaterialVariant.entries) {
                val tint = theme.secondary.copy(alpha = .57f)
                val style = IconButtonStyle(IconEmphasis.GLASS, normal, theme.background, variant = variant, ambient = tint)
                val face = style.resolve(theme)
                assertEquals(variant.resolve(theme, normal, theme.background, tint), face.glass)
                assertEquals(face.glass!!.primaryText, face.icon)
                assertTrue(contrast(face.icon, face.interior) >= 4.5f)
            }
        }
    }

    @Test fun ghostAndGlassHonorPolicyAndBlackFallback() {
        val theme = scheme(SkinPresets.obsidian)
        for (policy in listOf(env.copy(requireOpaque = true), env.copy(powerSave = true),
            env.copy(background = BackgroundReliability.UNRELIABLE), env.copy(background = BackgroundReliability.UNKNOWN))) {
            for (kind in listOf(IconEmphasis.GLASS, IconEmphasis.GHOST)) {
                val face = IconButtonStyle(kind, policy.decide(RenderQuality.ULTRA), Color.Cyan).resolve(theme)
                assertEquals(Color.Black, face.fill)
                assertEquals(face.fill, face.interior)
            }
        }
        for (backing in listOf(Color.Unspecified, Color.Transparent, Color.Red.copy(alpha = .99f))) {
            assertEquals(Color.Black, IconButtonStyle(IconEmphasis.GHOST, normal, backing).resolve(theme).fill)
        }
    }
}
