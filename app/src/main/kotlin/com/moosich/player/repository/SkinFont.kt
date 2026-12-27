package com.moosich.player.repository

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import java.io.File

/** Only a separate, explicit font picker may grant a font. Archives never contain fonts or URIs. */
object SkinFont {
    fun load(context: Context, uri: String): Typeface? = runCatching {
        val file = File.createTempFile("studio", ".font", context.cacheDir)
        try {
            requireNotNull(context.contentResolver.openInputStream(Uri.parse(uri))).use { input ->
                file.outputStream().use { out ->
                    val header = java.io.DataInputStream(input).readInt()
                    require(header == 0x00010000 || header == 0x4F54544F)
                    java.io.DataOutputStream(out).writeInt(header)
                    val chunk = ByteArray(8192)
                    var size = 4
                    while (true) {
                        val n = input.read(chunk)
                        if (n < 0) break
                        size += n
                        require(n > 0 && size <= 4 * 1024 * 1024)
                        out.write(chunk, 0, n)
                    }
                    require(size >= 128)
                }
            }
            Typeface.createFromFile(file)
        } finally {
            file.delete()
        }
    }.getOrNull()
}
