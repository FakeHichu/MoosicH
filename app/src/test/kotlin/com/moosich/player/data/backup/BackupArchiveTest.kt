package com.moosich.player.data.backup

import com.moosich.player.repository.*
import org.junit.Assert.*
import org.junit.Test
import java.io.*
import java.util.zip.*

class BackupArchiveTest {
    private val uri = "content://media/external/audio/media/23"
    private val data = Backup(
        CollectionSnapshot(listOf(SavedList("Travel", 9, listOf(uri))), mapOf(uri to 7L), listOf(PlayEvent(uri, 23, 11))),
        mapOf(uri to 4), listOf(SkinPackage.encode(SkinPresets.obsidian.copy(id = "personal"))),
        SavedSettings("personal", Sort.Artist, true, false)
    )
    private fun archive() = ByteArrayOutputStream().also { BackupArchive.write(it, data, "test") }.toByteArray()

    @Test fun roundTrip() = assertEquals(data, BackupArchive.read(archive().inputStream()))

    @Test fun brokenRatingsDoNotLoseLists() {
        val result = BackupArchive.read(rewrite("ratings.json", "{}"))
        assertEquals(listOf("ratings"), result.skipped)
        assertTrue(result.ratings.isEmpty())
        assertEquals(data.collection, result.collection)
    }

    @Test fun futureSchemaFails() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupArchive.read(rewrite("manifest.json", """{"schemaVersion":2,"appVersion":"x","timestamp":0}"""))
        }
    }

    private fun rewrite(key: String, newValue: String): InputStream {
        val output = ByteArrayOutputStream()
        ZipInputStream(archive().inputStream()).use { src ->
            ZipOutputStream(output).use { dst ->
                while (true) {
                    val item = src.nextEntry ?: break
                    dst.putNextEntry(ZipEntry(item.name))
                    if (item.name == key) dst.write(newValue.toByteArray()) else src.copyTo(dst)
                    dst.closeEntry()
                }
            }
        }
        return output.toByteArray().inputStream()
    }
}
