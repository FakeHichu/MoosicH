package com.moosich.player.playback

import com.moosich.player.model.Track
import com.moosich.player.model.RepeatMode
import com.moosich.player.playback.app.repeatMode
import com.moosich.player.playback.audio.*
import com.moosich.player.playback.service.PlayHistoryRecorder
import com.moosich.player.repository.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import kotlin.math.*
import kotlin.random.Random

class AudioTest {
    @Test fun timerExpiresOnceAndFades() {
        var time = 0L
        val changes = mutableListOf<Float>()
        var count = 0
        val timer = SleepTimer({ time }, { changes.add(it) }, { count++ })
        timer.start(1, true)
        assertEquals(60, timer.tick())
        time = 30_000
        assertEquals(30, timer.tick())
        assertEquals(1f, changes.last(), 0f)
        time = 45_000
        assertEquals(15, timer.tick())
        assertEquals(.5f, changes.last(), 0f)
        time = 60_000
        assertEquals(0, timer.tick())
        assertEquals(listOf(0f, 1f), changes.takeLast(2))
        timer.tick()
        assertEquals(1, count)
    }

    @Test fun cancellingTimerRestoresVolume() {
        var time = 0L
        var level = 1f
        val timer = SleepTimer({ time }, { level = it }, { fail() })
        timer.start(1, true)
        time = 55_000
        timer.tick()
        assertTrue(level < 1f)
        timer.cancel()
        time = 70_000
        assertEquals(0, timer.tick())
        assertEquals(1f, level, 0f)
    }

    @Test fun smartShuffleBiasExpiresAndResets() {
        var time = 0L
        val bias = SmartShuffleManager { time }
        val tracks = listOf("now", "a", "b", "c")
        fun order() = bias.order(tracks, 0, Random(1)).toList()
        val normal = order()
        bias.remember(tracks[normal[1]])
        assertEquals(normal[1], order().last())
        assertEquals(0, order().first())
        assertEquals(tracks.indices.toList(), order().sorted())
        time += 1_800_001
        assertEquals(normal, order())
        bias.remember(tracks[normal[1]])
        bias.clear()
        assertEquals(normal, order())
        bias.remember(tracks[normal[1]])
        repeat(100) { bias.remember("uri$it") }
        assertEquals(normal, order())
    }

    @Test fun historyCountsOneQualifiedListenEvenAfterSeek() {
        var time = 0L
        val history = PlayHistoryRecorder { time }
        history.begin(true)
        time = 4000
        assertFalse(history.shouldRecord(9900, 10000))
        history.playing(false)
        time = 40000
        assertFalse(history.shouldRecord(9900, 10000))
        history.playing(true)
        time += 1000
        assertFalse(history.shouldRecord(7999, 10000))
        assertTrue(history.shouldRecord(8000, 10000))
        assertFalse(history.shouldRecord(9000, 10000))
        history.begin(true)
        assertFalse(history.shouldRecord(9000, 10000))
    }

    @Test fun replayGainScalesAndSaturates() {
        assertEquals(1f, ReplayGain.factor("0 dB"), 0f)
        assertEquals(1000, ReplayGain.scale(1000, ReplayGain.factor(null)).toInt())
        assertEquals(1413, ReplayGain.scale(1000, ReplayGain.factor("+3.00 db")).toInt())
        assertEquals(-501, ReplayGain.scale(-1000, ReplayGain.factor("-6 dB")).toInt())
        assertEquals(32767, ReplayGain.scale(32000, ReplayGain.factor("+3")).toInt())
        listOf("2 Hz", "inf", "99 dB", "", "NaN").forEach { assertEquals(1f, ReplayGain.factor(it), 0f) }
    }

    @Test fun spectrumRespondsToPcmWithoutConsumingBuffer() {
        fun peak(hz: Int): Int {
            val pcm = ByteBuffer.allocate(2048)
            repeat(1024) { pcm.putShort((sin(2 * PI * hz * it / 48000) * 30000).toInt().toShort()) }
            pcm.flip()
            val analyzer = SpectrumAnalyzer()
            val bands = analyzer.consume(pcm, 1, 48000)!!
            val signal = analyzer.waveform()
            assertEquals(256, signal.size)
            assertTrue(signal.min() < 0f && signal.max() > 0f)
            assertEquals(0, pcm.position())
            assertTrue(bands.all { it in 0f..1f })
            return bands.indices.maxBy { bands[it] }
        }
        assertTrue(peak(160) < peak(860))
        assertTrue(SpectrumAnalyzer().consume(ByteBuffer.allocate(2048), 1, 48000)!!.all { it == 0f })
    }

    @Test fun profileMapsToHardwareAndPersists() {
        val settings = AudioPreferences(enabled = true, preset = "My curve", profiles = mapOf("My curve" to listOf(-500, 500)))
        assertEquals(settings, Json.decodeFromString<AudioPreferences>(Json.encodeToString(settings)))
        val hw = AudioEffectsState(listOf(100, 1000, 10000), -300..300)
        assertEquals(listOf(-300, 0, 300), Curves.gains(settings, hw))
        assertEquals(listOf(0, 0, 0), Curves.gains(settings.copy(preset = "Flat"), hw))
        assertEquals(emptyList<Int>(), Curves.gains(settings, AudioEffectsState()))
    }

    @Test fun restoredQueueRetainsTrackAfterFilteringMissingItems() {
        val tracks = (0L..3L).map {
            Track(it, "content://media/$it", title = "Test", artist = null, albumArtist = null, album = null,
                genre = null, year = null, trackNumber = null, discNumber = null, durationMs = 6000,
                dateAddedSeconds = null, albumId = null, artworkUri = null)
        }
        val state = SavedPlayback(2, 5000, true, 1, 1.25f, tracks[2].mediaUri)
        val queue = SessionSnapshot(
            Json.decodeFromString(Json.encodeToString(tracks)), Json.decodeFromString(Json.encodeToString(state))
        )
        assertEquals(state, queue.state)
        assertEquals(tracks, queue.tracks)
        val retained = queue.restored { it.trackId > 0 }
        assertEquals(1, retained.state.index)
        assertEquals(5000L, retained.state.position)
        assertEquals(0L, queue.restored { it.trackId != 2L }.state.position)
        assertTrue(queue.restored { false }.tracks.isEmpty())
    }

    @Test fun repeatModesMapToDomain() {
        assertEquals(RepeatMode.ONE, 1.repeatMode())
        assertEquals(RepeatMode.ALL, 2.repeatMode())
        assertEquals(RepeatMode.OFF, 0.repeatMode())
        assertEquals(RepeatMode.OFF, 99.repeatMode())
    }
}
