package com.moosich.player.core

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.moosich.player.core.theme.chromaticPalette
import com.moosich.player.model.ColorMode
import com.moosich.player.repository.SkinPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ArtworkCoverTest {
    @Test fun cachedProfileSurvivesSkinChangesAndTracksBitmapGeneration() = runBlocking(Dispatchers.Default) {
        val image = Bitmap.createBitmap(16, 24, Bitmap.Config.ARGB_8888)
        image.eraseColor(Color.Blue.toArgb())
        val cover = ArtworkCache.Cover(image, null)
        val first = requireNotNull(cover.colorProfile())
        assertEquals(Color.Blue, first.dominant)
        for (preset in SkinPresets.all) {
            chromaticPalette(preset.copy(colorMode = ColorMode.ARTWORK)) { cover.colorProfile() }
            assertSame(first, cover.colorProfile())
        }
        image.eraseColor(Color.Red.toArgb())
        assertEquals(Color.Red, cover.colorProfile()?.dominant)
        image.eraseColor(0)
        assertNull(cover.colorProfile())
        assertFalse(image.isRecycled)
    }

    @Test fun anAlphaMaskCannotProvideArtworkColors() = runBlocking(Dispatchers.Default) {
        val mask = Bitmap.createBitmap(8, 8, Bitmap.Config.ALPHA_8)
        mask.eraseColor(Color.White.toArgb())
        assertNull(ArtworkCache.Cover(mask, null).colorProfile())
        assertFalse(mask.isRecycled)
    }

    @Test fun absentOrDisposedBitmapsHaveNoProfile() = runBlocking(Dispatchers.Default) {
        assertNull(ArtworkCache.Cover(null, null).colorProfile())
        val image = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        image.recycle()
        assertNull(ArtworkCache.Cover(image, null).colorProfile())
    }
}
