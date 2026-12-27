package com.moosich.player.repository

import android.content.Context
import android.net.Uri
import com.moosich.player.lyrics.*
import com.moosich.player.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import android.util.AtomicFile

class LyricsRepository(private val context: Context) {
    private fun location(track: Track): AtomicFile {
        val id = UUID.nameUUIDFromBytes(track.mediaUri.toByteArray())
        return AtomicFile(File(context.filesDir, "lyrics/$id.txt"))
    }

    suspend fun load(track: Track): LrcDocument = withContext(Dispatchers.IO) {
        val file = location(track)
        val text = if (file.baseFile.exists()) String(file.readFully())
        else context.contentResolver.openInputStream(Uri.parse(track.mediaUri))?.use { EmbeddedLyrics.read(it) }
        LrcParser.parse(text.orEmpty())
    }

    suspend fun attach(track: Track, source: Uri): LrcDocument = withContext(Dispatchers.IO) {
        require(source.scheme == "content")
        val bytes = ByteArrayOutputStream()
        context.contentResolver.openInputStream(source)!!.use { stream ->
            val buffer = ByteArray(4096)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                require(bytes.size() + count <= 524288)
                bytes.write(buffer, 0, count)
            }
        }
        val raw = bytes.toByteArray()
        val charset = if (raw.size >= 2 && ((raw[0] == (-1).toByte() && raw[1] == (-2).toByte()) ||
            (raw[0] == (-2).toByte() && raw[1] == (-1).toByte()))) Charsets.UTF_16 else Charsets.UTF_8
        val text = raw.toString(charset)
        require('\u0000' !in text)
        val document = LrcParser.parse(text)
        require(document.lines.isNotEmpty())
        val file = location(track)
        val output = file.startWrite()
        try {
            output.write(text.toByteArray())
            file.finishWrite(output)
        } catch (failure: Exception) {
            file.failWrite(output)
            throw failure
        }
        document
    }

    suspend fun detach(track: Track) = withContext(Dispatchers.IO) { location(track).delete() }
}
