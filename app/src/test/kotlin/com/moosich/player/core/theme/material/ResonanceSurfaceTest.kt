package com.moosich.player.core.theme.material

import android.content.ComponentName
import android.graphics.Bitmap
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import com.moosich.player.core.theme.atmosphere
import com.moosich.player.core.theme.resonanceBackground
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import androidx.core.view.drawToBitmap
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

abstract class NativeGalleryHost {
    // Register a blank host only in Robolectric. No MainActivity or playback session.
    @get:Rule(order = 0)
    val host: ExternalResource = object : ExternalResource() {
        override fun before() {
            val app = RuntimeEnvironment.getApplication()
            shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app, ComponentActivity::class.java))
        }
    }

    @get:Rule(order = 1) val ui = createAndroidComposeRule<ComponentActivity>()

    protected fun capture(): Bitmap = ui.runOnIdle {
        ui.activity.findViewById<View>(android.R.id.content).drawToBitmap()
    }

    protected fun saveGallery(name: String) {
        val image = capture()
        val file = File("build/reports/resonance/$name.png")
        requireNotNull(file.parentFile).mkdirs()
        file.outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w420dp-h960dp-xhdpi")
class ResonanceSurfaceTest : NativeGalleryHost() {
    @Test fun childSemanticsAndForegroundFollowMaterialChanges() {
        val dark = Frost().resolve(darkColorScheme())
        val light = Frost().resolve(lightColorScheme())
        val current = mutableStateOf(dark)
        var inherited = Color.Unspecified
        ui.setContent {
            ResonanceSurface(current.value, Modifier.testTag("panel").width(180.dp)) {
                val foreground = LocalContentColor.current
                SideEffect { inherited = foreground }
                Column(Modifier.padding(16.dp)) {
                    Text("Afterglow")
                    Text("Iris Vale", color = current.value.secondaryText)
                }
            }
        }
        ui.onNodeWithTag("panel").assertWidthIsEqualTo(180.dp).assertHasNoClickAction()
        ui.onNodeWithText("Afterglow").assertIsDisplayed()
        ui.onNodeWithText("Iris Vale").assertIsDisplayed()
        ui.runOnIdle {
            assertEquals(dark.primaryText, inherited)
            current.value = light
        }
        ui.runOnIdle { assertEquals(light.primaryText, inherited) }
    }

    @Test fun largeTypeWrapsAndGrowsWithinCallerConstraints() {
        val scale = mutableFloatStateOf(1f)
        val title = "An afternoon by the water"
        ui.setContent {
            val density = Density(LocalDensity.current.density, scale.floatValue)
            CompositionLocalProvider(LocalDensity provides density) {
                Box(Modifier.width(200.dp)) {
                    ResonanceSurface(Frost().resolve(lightColorScheme()), Modifier.testTag("panel")) {
                        Text(title, Modifier.padding(16.dp))
                    }
                }
            }
        }
        val panel = ui.onNodeWithTag("panel")
        val initial = panel.getUnclippedBoundsInRoot().height
        ui.runOnIdle { scale.floatValue = 2f }
        ui.onNodeWithText(title).assertIsDisplayed()
        val bounds = panel.getUnclippedBoundsInRoot()
        assertTrue(bounds.height > initial)
        assertTrue(bounds.width <= 200.dp)
        assertTrue(ui.onNodeWithText(title).getUnclippedBoundsInRoot().bottom < bounds.bottom)
    }

    @Test fun renderedInteriorUsesSingleFillAndRespectsOpaqueFallback() {
        val backing = Color(0xFF304083)
        val scheme = lightColorScheme(surface = Color.White)
        val frost = Frost(opacity = .60f)
        val translucent = frost.resolve(scheme, backing)
        val solid = frost.resolve(scheme)
        val current = mutableStateOf(translucent)
        ui.setContent {
            Box(Modifier.fillMaxSize().background(backing)) {
                ResonanceSurface(current.value, Modifier.size(100.dp), CircleShape) {}
            }
        }
        val center = with(ui.density) { 50.dp.roundToPx() }
        val image = capture()
        assertEquals(backing.toArgb(), image.getPixel(2, 2))
        val pixel = Color(image.getPixel(center, center))
        val expected = translucent.predictedSurface
        // Allow one 8-bit step for software rasterization rounding.
        assertEquals(expected.red, pixel.red, .004f)
        assertEquals(expected.green, pixel.green, .004f)
        assertEquals(expected.blue, pixel.blue, .004f)
        ui.runOnIdle { current.value = solid }
        assertEquals(solid.fill.toArgb(), capture().getPixel(center, center))
    }

    @Test fun rimFadesAndCircularClipContainsChildDrawing() {
        val backing = Color.Red
        val material = Frost().resolve(darkColorScheme(background = Color.Black))
        ui.setContent {
            Box(Modifier.fillMaxSize().background(backing)) {
                ResonanceSurface(material, Modifier.size(100.dp), CircleShape) {
                    Box(Modifier.fillMaxSize().background(Color.Black))
                }
            }
        }
        val center = with(ui.density) { 50.dp.roundToPx() }
        val image = capture()
        assertEquals(backing.toArgb(), image.getPixel(2, 2))
        val top = Color(image.getPixel(center, 1))
        val bottom = Color(image.getPixel(center, center * 2 - 2))
        assertTrue(top.green > bottom.green)
        assertTrue(top.green <= material.edgeHighlight.alpha + .004f)
        assertEquals(Color.Black.toArgb(), image.getPixel(center, center))
    }

    @Test fun renderFrostGallery() {
        ui.setContent { FrostGallery() }
        for (label in listOf("Slow Orbit", "Daybreak", "Night Current", "Clear Signal",
            "In Bloom", "84%", "72%", "60%")) {
            ui.onNodeWithText(label).assertIsDisplayed()
        }
        saveGallery("frost")
    }

    @Test fun variantsDrawOneInteriorWithOpaqueForegroundAndShapeAwareRims() {
        val uniform = RenderEnvironment(34, false, background = BackgroundReliability.KNOWN_UNIFORM)
        val scheme = darkColorScheme()
        val backing = Color(0xFF464087)
        val current = mutableStateOf(MaterialVariant.FROST.resolve(scheme, uniform.decide(RenderQuality.AUTO), backing))
        ui.setContent {
            Box(Modifier.fillMaxSize().background(backing)) {
                ResonanceSurface(current.value, Modifier.size(100.dp), CircleShape) {
                    Box(Modifier.fillMaxSize().padding(16.dp)) {
                        Spacer(Modifier.size(8.dp).background(LocalContentColor.current))
                    }
                }
            }
        }
        fun near(expected: Color, pixel: Int) {
            val actual = Color(pixel)
            val tolerance = 2f / 255
            assertEquals(expected.red, actual.red, tolerance)
            assertEquals(expected.green, actual.green, tolerance)
            assertEquals(expected.blue, actual.blue, tolerance)
        }
        val mid = with(ui.density) { 50.dp.roundToPx() }
        for (variant in MaterialVariant.entries) {
            val decision = uniform.decide(RenderQuality.AUTO)
            val sample = variant.resolve(scheme, decision, backing, Color.Cyan)
            ui.runOnIdle { current.value = sample }
            val image = capture()
            near(backing, image.getPixel(2, 2))
            near(sample.predictedSurface, image.getPixel(mid, mid))
            val textPixel = with(ui.density) { 20.dp.roundToPx() }
            near(sample.primaryText, image.getPixel(textPixel, textPixel))
            if (variant == MaterialVariant.MATTE) {
                near(sample.fill, image.getPixel(mid, 1))
            }
            if (variant == MaterialVariant.PRISM) {
                val left = Color(image.getPixel(1, mid))
                val right = Color(image.getPixel(2 * mid - 2, mid))
                assertTrue(left.green > right.green && right.red > left.red)
            }
        }
        val fallback = MaterialVariant.CRYSTAL.resolve(scheme, uniform.decide(RenderQuality.BATTERY_SAVER), backing)
        ui.runOnIdle { current.value = fallback }
        near(fallback.fill, capture().getPixel(mid, mid))
    }

    @Test fun renderMaterialGalleries() {
        val page = mutableStateOf(MaterialGallery.MATERIALS)
        ui.setContent { MaterialGallery(page.value) }
        for (sample in MaterialGallery.entries) {
            ui.runOnIdle { page.value = sample }
            ui.onNodeWithText(sample.title).assertIsDisplayed()
            saveGallery(sample.file)
        }
    }

    @Config(qualifiers = "w840dp-h928dp-xhdpi")
    @Test fun renderChromaticPalettes() {
        val samples = paletteSamples()
        ui.setContent { ChromaticGallery(samples) }
        for (sample in samples) {
            ui.onNodeWithContentDescription(sample.name).assertIsDisplayed()
            ui.onNodeWithText(sample.name).assertIsDisplayed()
        }
        saveGallery("chromatic-palettes")
    }

    @Config(qualifiers = "w900dp-h834dp-xhdpi")
    @Test fun renderAtmosphereIdentities() {
        val samples = identityScenes()
        ui.setContent { IdentityGallery(samples) }
        for (sample in samples) ui.onNodeWithText(sample.name).assertIsDisplayed()
        saveGallery("atmospheres")
    }

    @Config(qualifiers = "w780dp-h780dp-xhdpi")
    @Test fun renderAtmosphereMaterials() {
        val amber = identityScenes()[1]
        ui.setContent { InteractionGallery(amber) }
        ui.onAllNodesWithText("Matte").assertCountEquals(3)
        saveGallery("atmosphere-materials")
    }

    @Test fun atmosphereResizesAndSolidRegionCoversFullFootprint() {
        val sample = identityScenes()[2]
        val field = mutableStateOf(sample.palette.atmosphere(RenderTier.LITE))
        val wide = mutableStateOf(false)
        val showSurface = mutableStateOf(false)
        val solid = sample.field.uniform
        val crystal = sample.surface(MaterialVariant.CRYSTAL, solid)
        ui.setContent {
            val size = if (wide.value) Modifier.size(300.dp, 180.dp) else Modifier.size(180.dp, 300.dp)
            Column {
                Spacer(size.resonanceBackground(field.value))
                Box(Modifier.size(180.dp, 90.dp).resonanceBackground(solid)) {
                    if (showSurface.value) ResonanceSurface(crystal, Modifier.fillMaxSize(), CircleShape) {}
                }
            }
        }
        for (landscape in listOf(false, true)) {
            ui.runOnIdle { wide.value = landscape }
            val image = capture()
            val (w, h) = with(ui.density) {
                if (landscape) 300.dp.roundToPx() to 180.dp.roundToPx() else 180.dp.roundToPx() to 300.dp.roundToPx()
            }
            val x = (w * if (landscape) .27f else .17f).toInt()
            val y = (h * if (landscape) .17f else .27f).toInt()
            val expected = field.value.primary!!.compositeOver(solid.base)
            assertNear(expected, image.getPixel(x, y))
            assertEquals(solid.base.toArgb(), image.getPixel(w - 1, h - 1))
            val width = with(ui.density) { 180.dp.roundToPx() }
            val height = with(ui.density) { 90.dp.roundToPx() }
            val pixels = IntArray(width * height)
            image.getPixels(pixels, 0, width, 0, h, width, height)
            assertTrue(pixels.all { it == solid.base.toArgb() })
            ui.runOnIdle { showSurface.value = true }
            assertNear(crystal.predictedSurface, capture().getPixel(width / 2, h + height / 2))
            ui.runOnIdle { showSurface.value = false }
        }
        ui.runOnIdle { field.value = sample.palette.atmosphere(RenderTier.BATTERY_SAVER) }
        assertEquals(solid.base.toArgb(), capture().getPixel(160, 60))
    }

    private fun assertNear(expected: Color, pixel: Int) {
        val actual = Color(pixel)
        assertEquals(expected.red, actual.red, 2f / 255)
        assertEquals(expected.green, actual.green, 2f / 255)
        assertEquals(expected.blue, actual.blue, 2f / 255)
    }

    @Test fun renderAtmospherePlayers() {
        val samples = playerScenes()
        val current = mutableStateOf(samples.first())
        ui.setContent { AtmospherePlayer(current.value) }
        for (sample in samples) {
            ui.runOnIdle { current.value = sample }
            ui.onNodeWithText("Soft Meridian").assertIsDisplayed().assertHasNoClickAction()
            ui.onNodeWithText("Queue").assertIsDisplayed()
            if (sample.name == "oled") {
                val image = capture()
                assertEquals(Color.Black.toArgb(), image.getPixel(4, image.height - 5))
            }
            saveGallery("atmosphere-player-${sample.name}")
        }
    }

    @Config(qualifiers = "w900dp-h420dp-land-xhdpi")
    @Test fun renderAtmosphereLandscape() {
        val sample = playerScenes().first()
        ui.setContent { AtmospherePlayer(sample, landscape = true) }
        ui.onNodeWithText("Queue").assertIsDisplayed()
        saveGallery("atmosphere-player-landscape")
    }

    @Config(qualifiers = "w340dp-h840dp-xhdpi")
    @Test fun renderAtmosphereLargeType() {
        val sample = playerScenes().first()
        ui.setContent {
            val density = Density(LocalDensity.current.density, 1.4f)
            CompositionLocalProvider(LocalDensity provides density) { AtmospherePlayer(sample) }
        }
        ui.onNodeWithText("Mira Solen").assertIsDisplayed()
        ui.onNodeWithText("Queue").assertIsDisplayed()
        saveGallery("atmosphere-player-large-type")
    }
}
