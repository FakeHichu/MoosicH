package com.moosich.player.lyrics

import org.junit.Assert.*
import org.junit.Test

class LrcParserTest {
    @Test fun empty() = assertTrue(LrcParser.parse(" \n[ar:Unknown]").lines.isEmpty())

    @Test fun plain() {
        val doc = LrcParser.parse("[Verse]\nOne\nTwo")
        assertEquals(3, doc.lines.size)
        assertFalse(doc.timed)
        assertEquals(-1, doc.active(2000))
    }

    @Test fun repeatedAndUnsorted() {
        val doc = LrcParser.parse("[01:02.3][00:02.04]Two\n[00:01.234]One\n[offset:-10]")
        assertEquals(listOf(1224L, 2030L, 62290L), doc.lines.map { it.timeMs })
        assertEquals(-1, doc.active(1223))
        assertEquals(1, doc.active(2030))
        assertEquals(2, doc.active(1000000))
    }

    @Test fun malformed() {
        assertEquals(listOf(LyricLine("Good", 0)), LrcParser.parse("[00:63]Bad\n[0:2x]Lost\n[00:00]Good").lines)
    }

    @Test fun embedded() {
        val data = "ID3\u0003\u0000\u0000\u0000\u0000\u0000\u0012USLT\u0000\u0000\u0000\u0008\u0000\u0000\u0003eng\u0000abc".toByteArray()
        assertEquals("abc", EmbeddedLyrics.read(data.inputStream()))
        assertNull(EmbeddedLyrics.read(data.copyOf(25).inputStream()))
        assertNull(EmbeddedLyrics.read(byteArrayOf().inputStream()))
    }
}
