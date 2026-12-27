package com.moosich.player.repository

import com.moosich.player.model.PlayerLayout
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.*
import org.junit.Test

class SkinPackageTest {
    private val original = SkinPresets.obsidian
    private val skin = original.copy(id = "custom", name = "Café", isBuiltIn = false)
    private val json = SkinPackage.encode(skin)

    @Test fun everyFamilyHasADistinctReadablePreset() {
        assertEquals(PlayerLayout.entries.toSet(), SkinPresets.all.map { it.layout }.toSet())
        assertEquals(6, SkinPresets.all.map { it.id }.distinct().size)
        SkinPresets.all.forEach {
            assertTrue(it.name, SkinPackage.legible(it))
            assertTrue(it.isBuiltIn)
        }
    }

    @Test fun serializedSkinRoundTrips() {
        assertEquals(skin, SkinPackage.decode(json))
    }

    @Test fun packagePreservesAllPortableFieldsAndDropsPrivileges() {
        for (preset in SkinPresets.all) {
            val out = ByteArrayOutputStream()
            SkinPackage.write(preset.copy(localFont = "content://local/font"), out)
            val result = SkinPackage.read(ByteArrayInputStream(out.toByteArray()))
            assertEquals(preset.copy(isBuiltIn = false), result)
            assertNull(result.localFont)
        }
    }

    @Test fun missingOptionalFieldsUseDefaults() {
        assertEquals(skin, SkinPackage.decode("""{"id":"custom","version":1,"name":"Café"}"""))
    }

    @Test fun invalidThemeFieldsAreRejected() {
        listOf(
            "\"radius\":-1", "\"radius\":1e999", "\"spacing\":33",
            "\"layout\":\"UNKNOWN\"", "\"motion\":\"true\"", "\"art\":{}",
            "\"accent\":\"#22GGFF\"", "\"text\":\"#000000\"", "\"localFont\":\"content://unsafe\"",
            "\"id\":\"replacement\"", "\"isBuiltIn\":true", "\"steps\":[1,2]"
        ).forEach { field ->
            val source = """{"id":"custom","version":1,"name":"One",$field}"""
            assertThrows(field, Exception::class.java) { SkinPackage.decode(source) }
        }
    }

    private fun archive(
        name: String = "skin.json", payload: String = json,
        version: Int = 1, extra: String? = null
    ): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun add(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path))
                zip.write(content.toByteArray())
                zip.closeEntry()
            }
            add("manifest.json", """{"format":"mooskin","version":$version}""")
            add(name, payload)
            if (extra != null) add(extra, "file")
        }
        return out.toByteArray()
    }

    @Test fun malformedPackagesAndTraversalRejected() {
        val complete = archive()
        listOf(
            archive(name = "../skin.json"), archive(name = "/skin.json"), archive(version = 2),
            archive(extra = "assets/script.js"), archive(extra = "assets/wallpaper.png"),
            archive(payload = "abc"), complete.copyOf(complete.size - 1), complete.copyOf(24),
            byteArrayOf(), complete + 0.toByte()
        ).forEach { bytes ->
            assertThrows(Exception::class.java) { SkinPackage.read(bytes.inputStream()) }
        }
    }

    @Test fun rejectsBothCompressedAndInflatedSizeViolations() {
        val large = archive(payload = json + " ".repeat(1_000_000))
        assertTrue(large.size < 65536)
        assertThrows(Exception::class.java) { SkinPackage.read(large.inputStream()) }
        assertThrows(Exception::class.java) { SkinPackage.read(ByteArray(65537).inputStream()) }
    }

    @Test fun validatesIdAndName() {
        listOf("", "test:file", "../bad", "a".repeat(65)).forEach {
            assertThrows(Exception::class.java) { SkinPackage.decode(SkinPackage.encode(skin.copy(id = it))) }
        }
        listOf("", " ", "a\nb", "t".repeat(49)).forEach {
            assertThrows(Exception::class.java) { SkinPackage.decode(SkinPackage.encode(skin.copy(name = it))) }
        }
    }
}
