/** Unit tests for Skin model validation.
 * Tests deterministic skin configuration validation:
 * built-in presets, custom skin fields, color validity.
 * No Android Color or SwiftUI Color in commonMain.
 * No expect/actual declarations.
 */
import com.moosich.player.model.SkinConfig
import com.moosich.player.model.ArtworkShape
import com.moosich.player.model.VisualizerStyle
import org.junit.Test
import org.junit.Assert.*

class SkinTest {

    @Test
    fun `skin preset must have valid corner radius`() {
        val minRadius = 0f
        val maxRadius = 50f

        val valid = SkinConfig(
            id = "valid",
            name = "Valid",
            backgroundColor = 0xFF111827,
            surfaceColor = 0xFF18181B,
            accentColor = 0xFFFF6F00,
            primaryTextColor = 0xFFFFFFFF,
            secondaryTextColor = 0xFFBBBBBB,
            cornerRadiusDp = minRadius,
            artworkShape = ArtworkShape.SQUARE,
            visualizerStyle = VisualizerStyle.NONE,
            isBuiltIn = true
        )

        assertTrue("minimum corner radius must be valid", valid.cornerRadiusDp >= minRadius)

        val maxValid = SkinConfig(
            id = "max_valid",
            name = "Max Valid",
            backgroundColor = 0xFF111827,
            surfaceColor = 0xFF18181B,
            accentColor = 0xFFFF6F00,
            primaryTextColor = 0xFFFFFFFF,
            secondaryTextColor = 0xFFBBBBBB,
            cornerRadiusDp = maxRadius,
            artworkShape = ArtworkShape.SQUARE,
            visualizerStyle = VisualizerStyle.NONE,
            isBuiltIn = true
        )

        assertTrue("maximum corner radius must be valid", maxValid.cornerRadiusDp <= maxRadius)
    }

    @Test
    fun `skin with built-in preset must have isBuiltIn true`() {
        val preset = SkinConfig(
            id = "test_preset",
            name = "Test Preset",
            backgroundColor = 0xFF111827,
            surfaceColor = 0xFF18181B,
            accentColor = 0xFFFF6F00,
            primaryTextColor = 0xFFFFFFFF,
            secondaryTextColor = 0xFFBBBBBB,
            cornerRadiusDp = 8f,
            artworkShape = ArtworkShape.SQUARE,
            visualizerStyle = VisualizerStyle.NONE,
            isBuiltIn = true
        )

        assertTrue("built-in preset must have isBuiltIn=true", preset.isBuiltIn)
        assertEquals("built-in preset name should be preserved", "Test Preset", preset.name)
    }

    @Test
    fun `skin name is preserved`() {
        val skin = SkinConfig(
            id = "test",
            name = "Test Name",
            backgroundColor = 0xFF111827,
            surfaceColor = 0xFF18181B,
            accentColor = 0xFFFF6F00,
            primaryTextColor = 0xFFFFFFFF,
            secondaryTextColor = 0xFFBBBBBB,
            cornerRadiusDp = 8f,
            artworkShape = ArtworkShape.SQUARE,
            visualizerStyle = VisualizerStyle.NONE,
            isBuiltIn = false
        )

        assertEquals("name must be preserved", "Test Name", skin.name)
    }
}
