package com.moosich.player.core

import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.annotation.WorkerThread
import com.moosich.player.model.Track
import kotlinx.coroutines.*
import java.util.WeakHashMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class ArtworkCache internal constructor(
    context: Context,
    maxBytes: Int = (Runtime.getRuntime().maxMemory() / 10).coerceAtMost(32L shl 20).toInt(),
    private val decoder: ((Track, Int) -> Bitmap?)? = null
) {
    private val context = context.applicationContext
    data class Cover(val image: Bitmap?, val accent: Int?) {
        private var analyzedGeneration: Int? = null
        private var profile: ArtworkColorProfile? = null

        /** Opt in off the UI thread. Retain only the result, including an unusable sample. */
        @WorkerThread
        @Synchronized
        internal fun colorProfile(): ArtworkColorProfile? {
            val bitmap = image ?: return null
            if (bitmap.isRecycled || bitmap.config == Bitmap.Config.ALPHA_8) return null
            if (Build.VERSION.SDK_INT >= 26 && bitmap.config == Bitmap.Config.HARDWARE) return null
            val generation = bitmap.generationId
            if (generation == analyzedGeneration) return profile
            val result = analyzeArtwork(bitmap.width, bitmap.height, bitmap::getPixel)
            if (bitmap.isRecycled || generation != bitmap.generationId) return null
            profile = result
            analyzedGeneration = generation
            return result
        }
    }
    private data class Key(val media: String, val art: String?, val size: Int)
    private val cache = object : LruCache<Key, Cover>(maxBytes) {
        override fun sizeOf(key: Key, value: Cover) = value.image?.allocationByteCount ?: 8192
    }

    // The consumer holds its own watch. The cache cannot keep a disposed consumer alive.
    internal class Watch(val media: String, val art: String?) {
        val revision = MutableStateFlow(0L)
    }
    private val watches = WeakHashMap<Watch, Unit>()
    private class Flight {
        val mutex = Mutex()
        var users = 0
    }
    private val flights = mutableMapOf<Key, Flight>()
    private val slots = Semaphore(2)
    val bytes get() = cache.snapshot().values.sumOf { it.image?.allocationByteCount ?: 0 }

    @Synchronized
    internal fun watch(track: Track) = Watch(track.mediaUri, track.artworkUri).also { watches[it] = Unit }

    /** Null means an explicit full refresh. A URI can identify media or shared external art. */
    @Synchronized
    internal fun invalidate(uris: Set<String>? = null) {
        if (uris != null && uris.isEmpty()) return
        fun affected(media: String, art: String?) = uris == null || media in uris || art in uris
        cache.snapshot().keys.filter { affected(it.media, it.art) }.forEach { cache.remove(it) }
        flights.keys.removeAll { affected(it.media, it.art) }
        watches.keys.toList().filter { affected(it.media, it.art) }.forEach { it.revision.value++ }
    }

    // A memory trim must not trigger eager reloads.
    @Synchronized
    fun clear() {
        cache.evictAll()
        flights.clear()
    }

    @Synchronized
    fun cached(track: Track, size: Int): Cover? {
        val key = Key(track.mediaUri, track.artworkUri, size)
        return cache.get(key) ?: cache.get(key.copy(size = 240))
    }

    suspend fun load(track: Track, size: Int): Cover {
        val watch = watch(track)
        val revision = watch.revision.value
        val cover = load(track, size, watch, revision)
        return if (revision == watch.revision.value) cover else Cover(null, null)
    }

    internal suspend fun load(track: Track, size: Int, watch: Watch, revision: Long): Cover {
        currentCoroutineContext().ensureActive()
        val key = Key(track.mediaUri, track.artworkUri, size)
        val flight = synchronized(this) {
            if (watch.revision.value != revision) return Cover(null, null)
            cache.get(key)?.let { return it }
            flights.getOrPut(key) { Flight() }.also { it.users++ }
        }
        try {
            return flight.mutex.withLock {
                withContext(Dispatchers.IO) {
                    slots.withPermit {
                        ensureActive()
                        synchronized(this@ArtworkCache) {
                            if (flights[key] !== flight) return@withPermit Cover(null, null)
                            cache.get(key)?.let { return@withPermit it }
                        }
                        val cover = try {
                            val image = available { if (decoder == null) decode(track, size) else decoder.invoke(track, size) }
                            ensureActive()
                            Cover(image, image?.let { sample(it) })
                        } catch (_: OutOfMemoryError) {
                            clear()
                            return@withPermit Cover(null, null)
                        }
                        synchronized(this@ArtworkCache) {
                            ensureActive()
                            if (flights[key] !== flight) return@withPermit Cover(null, null)
                            // A provider miss can be temporary. Retry only on a later request.
                            if (cover.image != null) cache.put(key, cover)
                        }
                        cover
                    }
                }
            }
        } finally {
            synchronized(this) {
                flight.users--
                if (flight.users == 0 && flights[key] === flight) flights.remove(key)
            }
        }
    }

    private inline fun <T> available(block: () -> T): T? = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private fun decode(track: Track, size: Int): Bitmap? {
        val uri = Uri.parse(track.mediaUri)
        if (uri.scheme != "content") return null
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= 29) {
            available { resolver.loadThumbnail(uri, Size(size, size), null) }?.let { return it }
        }
        track.artworkUri?.let(Uri::parse)?.takeIf { it.scheme == "content" && it != uri }?.let { art ->
            available {
                sampled(size) { opts -> resolver.openInputStream(art)?.use { BitmapFactory.decodeStream(it, null, opts) } }
            }?.let { return it }
        }
        return available {
            val reader = MediaMetadataRetriever()
            val bytes = try {
                reader.setDataSource(context, uri)
                reader.embeddedPicture
            } finally { reader.release() }
            bytes?.let { data -> sampled(size) { BitmapFactory.decodeByteArray(data, 0, data.size, it) } }
        }
    }

    private fun sampled(size: Int, decode: (BitmapFactory.Options) -> Bitmap?): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        decode(options)
        val largest = maxOf(options.outWidth, options.outHeight)
        if (largest !in 1..32768) return null
        while (largest / options.inSampleSize > size * 1.5) options.inSampleSize *= 2
        options.inJustDecodeBounds = false
        return decode(options)
    }

    private fun sample(image: Bitmap): Int? = available {
        val tiny = Bitmap.createScaledBitmap(image, 12, 12, true)
        val pixels = IntArray(144)
        tiny.getPixels(pixels, 0, 12, 0, 0, 12, 12)
        pixels.filter { Color.alpha(it) > 128 }.groupingBy { it and 0x00e0e0e0 }
            .eachCount().maxByOrNull { it.value }?.key?.or(0xff101010.toInt())
    }
}
