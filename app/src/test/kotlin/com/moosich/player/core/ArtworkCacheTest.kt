package com.moosich.player.core

import android.graphics.Bitmap
import com.moosich.player.core.theme.chromaticPalette
import com.moosich.player.data.library.ArtworkRevision
import com.moosich.player.data.library.TrackMapper
import com.moosich.player.model.*
import com.moosich.player.repository.SkinPresets
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class ArtworkCacheTest {
    private val a = TrackMapper(1, "content://audio/1", "one.mp3", null,
        null, null, 1000, null, null, albumId = 5).track()!!
    private val b = a.copy(trackId = 2, mediaUri = "content://audio/2")
    private val context get() = RuntimeEnvironment.getApplication()
    private fun ArtworkFixture.bitmap() = Bitmap.createBitmap(pixels(), size, size, Bitmap.Config.ARGB_8888)
    private val blue get() = ArtworkFixtures.ocean.bitmap()
    private val amber get() = ArtworkFixtures.amber.bitmap()

    @Test fun scanReusesUnchangedThenReplacesAllSizesAtSameUri() = runBlocking(Dispatchers.Default) {
        var image = blue
        var calls = 0
        val cache = ArtworkCache(context) { _, _ -> calls++; image }
        val stamp = ArtworkRevision(a.artworkUri, 100, 1)
        val before = mapOf(a.mediaUri to stamp)
        val old = cache.load(a, 240)
        val profile = old.colorProfile()
        val other = cache.load(b, 560)
        assertNotSame(old, cache.load(a, 560))
        cache.invalidate(ArtworkRevision.changed(before, before.toMap()))
        assertSame(old, cache.load(a, 240))
        assertSame(profile, cache.load(a, 240).colorProfile())
        assertEquals(3, calls)
        image = amber
        cache.invalidate(ArtworkRevision.changed(before, mapOf(a.mediaUri to stamp.copy(generation = 2))))
        assertNull(cache.cached(a, 560))
        assertSame(other, cache.load(b, 560))
        val updated = cache.load(a, 240).colorProfile()
        assertEquals(ArtworkFixtures.amber.analyze(), updated)
        assertFalse(old.image!!.isRecycled)
        val skin = SkinPresets.all.first { it.id == "aurora" }.copy(colorMode = ColorMode.ARTWORK)
        val locked = skin.copy(lockedColors = setOf(PaletteRole.ACCENT))
        val fixed = skin.copy(colorMode = ColorMode.FIXED)
        assertNotEquals(chromaticPalette(skin) { profile }, chromaticPalette(skin) { updated })
        assertEquals(chromaticPalette(locked) { profile }.accentCandidate, chromaticPalette(locked) { updated }.accentCandidate)
        assertEquals(chromaticPalette(fixed) { profile }, chromaticPalette(fixed) { updated })
    }

    @Test fun missingMetadataSharedUriAndManualRefresh() = runBlocking {
        var image = blue
        val cache = ArtworkCache(context) { _, _ -> image }
        val watch = cache.watch(a)
        val unknown = mapOf(a.mediaUri to ArtworkRevision(a.artworkUri, null))
        cache.load(a, 240)
        cache.load(b, 144)
        cache.invalidate(ArtworkRevision.changed(unknown, unknown))
        assertEquals(0L, watch.revision.value)
        cache.invalidate(setOf(a.artworkUri!!))
        assertNull(cache.cached(b, 144))
        assertNull(cache.cached(a, 240))
        cache.load(a, 240)
        image = amber
        cache.invalidate()
        assertEquals(2L, watch.revision.value)
        assertSame(image, cache.load(a, 240).image)
        assertNull(cache.load(a, 240, watch, 0).image)
    }

    @Test fun removalFailureAndRestorationAreRetryable() = runBlocking {
        var calls = 0
        val cache = ArtworkCache(context) { _, _ ->
            when (++calls) {
                1 -> blue
                2 -> null
                3 -> throw SecurityException()
                else -> amber
            }
        }
        cache.load(a, 240)
        val stamp = ArtworkRevision(null, 123)
        val before = mapOf(a.mediaUri to stamp)
        assertEquals(setOf(a.mediaUri), ArtworkRevision.changed(before, mapOf(a.mediaUri to stamp.copy(modified = 124))))
        cache.invalidate(ArtworkRevision.changed(before, emptyMap()))
        assertNull(cache.load(a, 240).image)
        assertNull(cache.load(a, 240).image)
        assertNull(cache.cached(a, 240))
        assertNotNull(cache.load(a, 240).image)
        assertEquals(4, calls)
    }

    @Test fun evictionKeepsOutstandingBitmapsAlive() = runBlocking {
        val cache = ArtworkCache(context, 64 * 64 * 4) { _, _ -> blue }
        val first = cache.load(a, 240)
        val last = cache.load(b, 240)
        assertNull(cache.cached(a, 240))
        assertSame(last, cache.cached(b, 240))
        assertFalse(first.image!!.isRecycled)
    }

    // A non-cooperative decoder. Timeouts only bound broken tests, never order events.
    private class Gate {
        val entered = CompletableDeferred<Unit>()
        val release = CountDownLatch(1)
        fun block() {
            entered.complete(Unit)
            assertTrue(release.await(10, TimeUnit.SECONDS))
        }
        suspend fun awaitStart() = withTimeout(10000) { entered.await() }
    }

    @Test fun unrelatedLateCompletionAndConcurrentSharedLookup() = runBlocking {
        val gate = Gate()
        val calls = AtomicInteger()
        val cache = ArtworkCache(context) { track, _ ->
            if (track == a) { calls.incrementAndGet(); gate.block(); blue } else amber
        }
        val late = async { cache.load(a, 240) }
        gate.awaitStart()
        val shared = async(start = CoroutineStart.UNDISPATCHED) { cache.load(a, 240) }
        val current = try { cache.load(b, 240) } finally { gate.release.countDown() }
        assertSame(late.await(), shared.await())
        assertSame(current, cache.cached(b, 240))
        assertNotSame(current, late.await())
        assertEquals(1, calls.get())
    }

    @Test fun obsoleteDecodeCannotRepopulateAfterRapidRevisions() = runBlocking {
        val gate = Gate()
        val calls = AtomicInteger()
        val cache = ArtworkCache(context) { _, _ ->
            if (calls.incrementAndGet() == 1) { gate.block(); blue } else amber
        }
        val old = async { cache.load(a, 240) }
        gate.awaitStart()
        val watch = cache.watch(a)
        val other = cache.watch(b)
        repeat(3) { cache.invalidate(setOf(a.mediaUri)) }
        val latest = try { cache.load(a, 240) } finally { gate.release.countDown() }
        assertNotNull(latest.image)
        assertNull(old.await().image)
        assertSame(latest, cache.cached(a, 240))
        assertEquals(3L, watch.revision.value)
        assertEquals(0L, other.revision.value)
        assertEquals(2, calls.get())
    }

    @Test fun cancelledDecodeCannotPopulateCache() = runBlocking {
        val gate = Gate()
        val cache = ArtworkCache(context) { _, _ -> gate.block(); blue }
        val job = async { cache.load(a, 240) }
        gate.awaitStart()
        job.cancel()
        gate.release.countDown()
        job.join()
        assertTrue(job.isCancelled)
        assertNull(cache.cached(a, 240))
    }

    @Test(expected = CancellationException::class)
    fun providerCancellationPropagates() {
        runBlocking { ArtworkCache(context) { _, _ -> throw CancellationException() }.load(a, 240) }
    }
}
