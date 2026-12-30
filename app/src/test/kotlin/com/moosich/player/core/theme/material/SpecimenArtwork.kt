package com.moosich.player.core.theme.material

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import kotlin.math.sin
import kotlin.random.Random

/** Two screen-print colorways of a fictional sleeve. Only these source pixels are art-directed. */
internal fun meridianSleeve(warm: Boolean): Bitmap {
    val image = Bitmap.createBitmap(800, 800, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(image)
    val random = Random(72)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    fun pigment(dusk: Int, dawn: Int) = (if (warm) dawn else dusk) or 0xff000000.toInt()
    val sky = pigment(0x372774, 0xAB3724)
    val haze = pigment(0x9062CC, 0xF58B2D)
    val light = pigment(0xFFAF99, 0xFFD272)
    val sun = pigment(0xFFF3CE, 0xFFF5BC)
    val far = pigment(0xC76CA3, 0xE76524)
    val hills = pigment(0x76449C, 0xB03B24)
    val shore = pigment(0x3C2772, 0x722332)
    val ink = pigment(0x160F3E, 0x32112A)
    fun wash(top: Float, bottom: Float, vararg stops: Int) {
        paint.shader = LinearGradient(0f, top, 0f, bottom, stops, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, top, 800f, bottom, paint)
        paint.shader = null
    }
    wash(0f, 510f, sky, haze, haze, haze, light)
    paint.color = sun
    repeat(200) {
        paint.alpha = random.nextInt(50, 200)
        canvas.drawCircle(random.nextFloat() * 800, random.nextFloat() * 340, random.nextFloat() * 1.4f, paint)
    }
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1.4f
    paint.alpha = 125
    for (radius in listOf(194f, 279f)) canvas.drawCircle(481f, 340f, radius, paint)
    paint.style = Paint.Style.FILL
    paint.alpha = 255
    canvas.drawCircle(481f, 340f, 139f, paint)
    fun silhouette(color: Int, path: Path.() -> Unit) {
        paint.color = color
        canvas.drawPath(Path().apply { path(); close() }, paint)
    }
    silhouette(far) {
        moveTo(0f, 349f)
        cubicTo(268f, 469f, 360f, 245f, 620f, 397f)
        lineTo(800f, 410f)
        lineTo(800f, 520f)
        lineTo(0f, 520f)
    }
    silhouette(hills) {
        moveTo(0f, 461f)
        cubicTo(390f, 323f, 390f, 515f, 800f, 231f)
        lineTo(800f, 520f)
        lineTo(0f, 520f)
    }
    silhouette(shore) {
        moveTo(0f, 263f)
        cubicTo(233f, 304f, 253f, 491f, 590f, 485f)
        lineTo(800f, 455f)
        lineTo(800f, 520f)
        lineTo(0f, 520f)
    }
    wash(498f, 800f, light, far, shore)
    repeat(230) {
        val y = random.nextFloat()
        val x = if (it % 3 == 0) random.nextFloat() * 800 else 481 + (random.nextFloat() - .5f) * (210 - 150 * y)
        paint.color = if (it % 3 == 0) hills else sun
        paint.alpha = random.nextInt(45, 175)
        canvas.drawRoundRect(x, 498 + 302 * y, x + 4 + random.nextFloat() * 48, 500 + 303 * y, 2f, 2f, paint)
    }
    silhouette(ink) {
        moveTo(800f, 355f)
        cubicTo(689f, 389f, 711f, 476f, 498f, 499f)
        lineTo(800f, 499f)
    }
    silhouette(ink) {
        moveTo(0f, 420f)
        cubicTo(82f, 406f, 164f, 528f, 370f, 545f)
        lineTo(0f, 545f)
    }
    // A single sail and its hull, small against the horizon.
    silhouette(sun) { moveTo(407f, 522f); lineTo(407f, 599f); lineTo(364f, 599f) }
    silhouette(ink) { moveTo(412f, 535f); lineTo(412f, 599f); lineTo(439f, 599f) }
    silhouette(ink) { moveTo(355f, 604f); lineTo(447f, 604f); lineTo(433f, 617f); lineTo(371f, 617f) }
    silhouette(ink) {
        moveTo(0f, 666f)
        cubicTo(325f, 644f, 439f, 836f, 800f, 575f)
        lineTo(800f, 800f)
        lineTo(0f, 800f)
    }
    for (i in 0..5) {
        val x = 176f + i * 23
        val y = 217f - 26 * sin(i * .85f)
        silhouette(ink) {
            moveTo(x - 12, y - 6)
            quadTo(x - 6, y - 7, x, y)
            quadTo(x + 4, y - 9, x + 13, y - 9)
            quadTo(x + 4, y - 5, x, y + 5)
        }
    }
    return image
}
