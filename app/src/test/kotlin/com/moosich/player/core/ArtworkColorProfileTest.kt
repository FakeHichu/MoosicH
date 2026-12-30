package com.moosich.player.core

import androidx.compose.ui.graphics.Color
import com.moosich.player.core.ArtworkFixtures as Art
import org.junit.Assert.*
import org.junit.Test

class ArtworkColorProfileTest {
    @Test fun gridIsBoundedAndPreservesAspectWithoutUpscaling() {
        for ((width, height, count) in listOf(
            Triple(640, 320, 2048), Triple(16, 64, 1024), Triple(1, 1, 1),
            Triple(1, Int.MAX_VALUE, 64), Triple(Int.MAX_VALUE, Int.MAX_VALUE, 4096)
        )) {
            val visited = mutableSetOf<Pair<Int, Int>>()
            val result = analyzeArtwork(width, height) { x, y ->
                assertTrue(x in 0 until width && y in 0 until height)
                assertTrue(visited.add(x to y))
                -1
            }
            assertEquals(count, visited.size)
            assertEquals(Color.White, result?.dominant)
        }
        assertEquals(Color(0xFF478BC7), Art.tiny.analyze()?.dominant)
    }

    @Test fun absentInvalidAndTransparentInputsProduceNoProfile() {
        assertNull(Art.missing?.analyze())
        assertNull(Art.invalid.analyze())
        assertNull(analyzeArtwork(4, -1) { _, _ -> error("empty") })
        assertNull(Art.transparent.analyze())
        assertNull(analyzeArtwork(64, 64) { x, y -> if (x == 32 && y == 32) -1 else 0 })
    }

    @Test fun opacityWeightsCoverageAndIgnoresHiddenRgb() {
        val partial = requireNotNull(Art.partial.analyze())
        assertTrue(partial.dominant.blue > partial.dominant.red)
        assertEquals(Color.Red, partial.secondary)
        val hidden = analyzeArtwork(2, 1) { x, _ -> if (x == 0) 0x00FF0000 else 0x8000FF00.toInt() }
        assertEquals(Color.Green, hidden?.dominant)
        assertNull(hidden?.secondary)
    }

    @Test fun isolatedLogoAndThinFrameCannotReplaceInterior() {
        val logo = requireNotNull(Art.logo.analyze())
        assertEquals(Color(0xFF78818A), logo.dominant)
        assertEquals(logo.dominant, logo.accent)
        assertNull(logo.secondary)
        val framed = analyzeArtwork(64, 64) { x, y ->
            if (x in 1..62 && y in 1..62) 0xFF333333.toInt() else 0xFFFF0000.toInt()
        }
        assertEquals(Color(0xFF333333), framed?.accent)
    }

    @Test fun tiesAreStableAndComplementaryColorsStaySeparate() {
        fun stripes(reverse: Boolean) = analyzeArtwork(64, 8) { x, _ ->
            if ((x < 32) xor reverse) 0xFFFF0000.toInt() else 0xFF00FFFF.toInt()
        }
        assertEquals(stripes(true), stripes(false))
        val pair = requireNotNull(Art.complementary.analyze())
        assertTrue(pair.dominant.blue > .9f)
        assertTrue(requireNotNull(pair.secondary).red > .9f)
    }

    @Test fun brightnessAndChromaRemainFiniteForDarkAndLightArt() {
        for (art in Art.gallery + listOf(Art.black, Art.white)) {
            val profile = requireNotNull(art.analyze())
            assertEquals(profile, art.analyze())
            assertTrue(profile.brightness in 0f..1f)
            assertTrue(profile.chroma in 0f..1f)
        }
        assertTrue(requireNotNull(Art.black.analyze()).brightness < .01f)
        assertTrue(requireNotNull(Art.white.analyze()).brightness > .98f)
        assertTrue(requireNotNull(Art.mono.analyze()).monochrome)
        assertFalse(requireNotNull(Art.pastel.analyze()).monochrome)
    }
}
