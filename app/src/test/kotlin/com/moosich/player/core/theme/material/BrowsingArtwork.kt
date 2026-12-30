package com.moosich.player.core.theme.material

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import com.moosich.player.core.ArtworkFixtures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.random.Random

/** Larger interpretations of the existing ocean, botanical and amber fixture motifs. */
internal fun browsingCovers(): List<Scene> {
    val covers = identityScenes().toMutableList()
    runBlocking(Dispatchers.Default) {
        covers[1] = scene("Amber", browsingSleeve("amber"), "verse")
        covers[2] = scene("Ocean", browsingSleeve("ocean"), "aurora")
        covers[3] = scene("Botanical", browsingSleeve("botanical"), "aurora")
    }
    return covers
}

private fun browsingSleeve(motif: String): Bitmap {
    val image = Bitmap.createBitmap(640, 640, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(image)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val random = Random(48)
    fun plane(first: Int, last: Int) {
        paint.shader = LinearGradient(0f, 0f, 640f, 640f, first, last, Shader.TileMode.CLAMP)
        canvas.drawPaint(paint)
        paint.shader = null
    }
    fun mark(color: Int, silhouette: Path.() -> Unit) {
        paint.color = color
        canvas.drawPath(Path().apply { silhouette(); close() }, paint)
    }
    fun disk(x: Float, y: Float, radius: Float, color: Int) {
        paint.color = color
        canvas.drawCircle(x, y, radius, paint)
    }
    when (motif) {
        "ocean" -> {
            val sample = ArtworkFixtures.ocean.pixel
            plane(sample(3, 5), 0xFF5979B0.toInt())
            disk(458f, 159f, 63f, 0xFFE2F3EC.toInt())
            mark(sample(19, 21)) {
                moveTo(0f, 252f); cubicTo(212f, 283f, 261f, 145f, 640f, 218f)
                lineTo(640f, 640f); lineTo(0f, 640f)
            }
            mark(sample(7, 57)) {
                moveTo(0f, 410f); cubicTo(202f, 339f, 402f, 421f, 640f, 319f)
                lineTo(640f, 640f); lineTo(0f, 640f)
            }
            paint.color = 0xFFB9DAEE.toInt()
            repeat(120) {
                val y = 347f + random.nextFloat() * 270f
                val x = random.nextFloat() * 640f
                paint.alpha = random.nextInt(20, 133)
                canvas.drawRect(x, y, x + random.nextFloat() * 34, y + 1.4f, paint)
            }
        }
        "botanical" -> {
            val sample = ArtworkFixtures.botanical.pixel
            plane(sample(63, 0), 0xFF0C2D30.toInt())
            disk(452f, 192f, 149f, 0xFF204D40.toInt())
            for ((i, blade) in listOf(44f, 113f, 193f, 265f).withIndex()) {
                val x = blade + i * 58
                mark(if (i % 2 == 0) sample(18, 21) else sample(45, 42)) {
                    moveTo(326f, 599f)
                    cubicTo(x - 136, 467f, x - 100, 225f - i * 25, x, 118f + i * 28)
                    cubicTo(x + 125, 227f, x + 82, 426f, 326f, 599f)
                }
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.5f
            paint.color = 0xFFC8DAA0.toInt()
            for (i in 0..3) {
                val x = 44f + i * 127
                canvas.drawPath(Path().apply {
                    moveTo(326f, 599f); quadTo(x + 6f, 398f, x, 179f + i * 29)
                }, paint)
            }
            paint.style = Paint.Style.FILL
        }
        else -> {
            val sample = ArtworkFixtures.amber.pixel
            plane(sample(60, 1), 0xFF4B2028.toInt())
            disk(248f, 391f, 216f, sample(24, 26))
            disk(248f, 391f, 147f, sample(24, 48))
            mark(0xFF712933.toInt()) {
                moveTo(0f, 537f); cubicTo(232f, 442f, 456f, 562f, 640f, 406f)
                lineTo(640f, 640f); lineTo(0f, 640f)
            }
        }
    }
    paint.color = 0xFFFCE4C8.toInt()
    repeat(2200) {
        paint.alpha = random.nextInt(6, 41)
        canvas.drawCircle(random.nextFloat() * 640, random.nextFloat() * 640, .6f, paint)
    }
    return image
}
