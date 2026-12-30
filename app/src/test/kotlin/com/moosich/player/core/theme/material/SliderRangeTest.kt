package com.moosich.player.core.theme.material

import androidx.compose.ui.graphics.Color
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.scheme
import com.moosich.player.repository.SkinPresets
import org.junit.Assert.*
import org.junit.Test

class SliderRangeTest {
    @Test fun continuousRangesClampAndPreserveEndpoints() {
        val range = SliderRange(-12f..12f, 0)
        assertEquals(-12f, range.display(-22f))
        assertEquals(12f, range.display(22f))
        assertEquals(-6f, range.valueAt(.25))
        assertEquals(.25, range.fraction(-6f), 0.0)
        for ((lo, hi) in listOf(-Float.MAX_VALUE to 3f, -Float.MAX_VALUE to Float.MAX_VALUE, .5f to 2f)) {
            val extreme = SliderRange(lo..hi, 0)
            assertEquals(lo, extreme.valueAt(0.0))
            assertEquals(hi, extreme.valueAt(1.0))
            assertTrue(extreme.valueAt(.5).isFinite())
        }
    }

    @Test fun stepsUseEvenStopsIncludingBothEndpoints() {
        val eq = SliderRange(-12f..12f, 23)
        assertEquals(3f, eq.display(3.2f))
        assertEquals(-3f, eq.display(-2.8f))
        assertEquals(4f, eq.move(3f, 1, false))
        assertEquals(12f, eq.move(12f, 1, true))
        assertEquals(1.25f, SliderRange(.5f..2f, 5).display(1.21f))
        assertEquals(.5f, SliderRange(0f..1f, Int.MAX_VALUE).valueAt(.5))
    }

    @Test fun rejectsReversedEqualNonfiniteRangesAndNegativeSteps() {
        for (range in listOf(1f..0f, 0f..0f, Float.NaN..1f, 0f..Float.POSITIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) { SliderRange(range, 0) }
        }
        assertThrows(IllegalArgumentException::class.java) { SliderRange(0f..1f, -1) }
        for (value in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertThrows(IllegalArgumentException::class.java) { SliderRange(0f..1f, 0).display(value) }
        }
    }

    @Test fun railUsesIdenticalGeometryForPointerAndDrawingInBothDirections() {
        for (width in listOf(1f, 10f, 48f, 400f)) {
            val rail = SliderRail(width, 12f)
            for (fraction in listOf(0f, .25f, .5f, 1f)) {
                assertEquals(fraction.toDouble(), rail.fraction(rail.x(fraction), false), .00001)
                assertEquals(fraction.toDouble(), rail.fraction(width - rail.x(fraction), true), .00001)
            }
        }
    }

    @Test fun activeAndMarkerContrastAcrossSkinsAndFallbackPolicies() {
        for (skin in SkinPresets.all) {
            val theme = scheme(skin)
            for (variant in MaterialVariant.entries) for (enabled in listOf(false, true)) {
                for (opaque in listOf(false, true)) {
                    val style = ControlStyle(backing = theme.background, variant = variant, accent = theme.tertiary,
                        decision = RenderDecision(RenderTier.LITE, opaque))
                    val colors = style.sliderColors(theme, enabled)
                    assertEquals(1f, colors.inactive.alpha)
                    assertTrue(contrast(colors.active, colors.inactive) >= 3f)
                    assertTrue(contrast(colors.active, theme.background) >= 3f)
                    assertTrue(contrast(colors.focus, theme.background) >= 3f)
                    assertTrue(contrast(colors.thumb, colors.active) >= 3f)
                }
            }
        }
        val unknown = ControlStyle(backing = Color.Unspecified, variant = MaterialVariant.CRYSTAL)
        assertEquals(1f, unknown.sliderColors(scheme(SkinPresets.obsidian), true).inactive.alpha)
    }
}
