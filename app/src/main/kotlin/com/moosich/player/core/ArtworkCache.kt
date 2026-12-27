package com.moosich.player.core

import android.content.Context
import android.graphics.*
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import com.moosich.player.model.Track
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class ArtworkCache(private val context: Context) {
    data class Cover(val image: Bitmap?, val accent: Int?)
    private val cache = object : LruCache<String, Cover>(
        (Runtime.getRuntime().maxMemory() / 10).coerceAtMost(32L shl 20).toInt()
    ) {
        override fun sizeOf(key: String, value: Cover) = value.image?.allocationByteCount ?: 8192
    }
    private val slots = Semaphore(2)
    val bytes get() = cache.snapshot().values.sumOf { it.image?.allocationByteCount ?: 0 }
    fun clear() = cache.evictAll()

    fun cached(track: Track, size: Int): Cover? =
        cache.get("${track.mediaUri}|${track.artworkUri}|$size") ?: cache.get("${track.mediaUri}|${track.artworkUri}|240")

    suspend fun load(track: Track, size: Int): Cover = withContext(Dispatchers.IO) {
        val key = "${track.mediaUri}|${track.artworkUri}|$size"
        cache.get(key) ?: slots.withPermit {
            ensureActive()
            cache.get(key) ?: run {
                val image = try {
                    decode(track, size)
                } catch (_: OutOfMemoryError) {
                    clear()
                    null
                }
                Cover(image, image?.let { sample(it) }).also { cache.put(key, it) }
            }
        }
    }

    private fun decode(track: Track, size: Int): Bitmap? {
        val uri = Uri.parse(track.mediaUri)
        if (uri.scheme != "content") return null
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= 29) {
            runCatching { resolver.loadThumbnail(uri, Size(size, size), null) }.getOrNull()?.let { return it }
        }
        track.artworkUri?.let(Uri::parse)?.takeIf { it.scheme == "content" && it != uri }?.let { art ->
            runCatching {
                sampled(size) { opts -> resolver.openInputStream(art)?.use { BitmapFactory.decodeStream(it, null, opts) } }
            }.getOrNull()?.let { return it }
        }
        return runCatching {
            val reader = MediaMetadataRetriever()
            val bytes = try {
                reader.setDataSource(context, uri)
                reader.embeddedPicture
            } finally { reader.release() }
            bytes?.let { data -> sampled(size) { BitmapFactory.decodeByteArray(data, 0, data.size, it) } }
        }.getOrNull()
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

    private fun sample(image: Bitmap): Int? = runCatching {
        val tiny = Bitmap.createScaledBitmap(image, 12, 12, true)
        val pixels = IntArray(144)
        tiny.getPixels(pixels, 0, 12, 0, 0, 12, 12)
        pixels.filter { Color.alpha(it) > 128 }.groupingBy { it and 0x00e0e0e0 }
            .eachCount().maxByOrNull { it.value }?.key?.or(0xff101010.toInt())
    }.getOrNull()
}
