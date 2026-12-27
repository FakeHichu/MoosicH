package com.moosich.player.playback.audio

import android.media.audiofx.*
import com.moosich.player.repository.AudioEffectsState
import com.moosich.player.repository.AudioPreferences
import kotlin.math.roundToInt

internal object Curves {
    val presets = mapOf(
        "Flat" to listOf(0, 0, 0, 0, 0),
        "Rock" to listOf(4, 2, -2, 2, 4),
        "Pop" to listOf(-1, 1, 3, 2, -1),
        "Jazz" to listOf(2, 1, -1, 2, 3),
        "Classical" to listOf(3, 1, -1, 1, 2),
        "Electronic" to listOf(5, 1, -2, 1, 4),
        "Hip-hop" to listOf(5, 3, 0, 1, 2),
        "Acoustic" to listOf(1, 1, 2, 2, 1),
        "Vocal" to listOf(-3, -1, 3, 3, 0),
        "Bass boost" to listOf(5, 3, 1, 0, 0)
    ).mapValues { (_, db) -> db.map { it * 100 } }

    fun gains(settings: AudioPreferences, hardware: AudioEffectsState): List<Int> {
        val points = presets[settings.preset] ?: settings.profiles[settings.preset] ?: settings.gains
        val count = hardware.frequencies.size
        return List(count) { i ->
            if (points.isEmpty()) return@List 0
            val x = i * points.lastIndex.toFloat() / (count - 1).coerceAtLeast(1)
            val a = x.toInt()
            val b = (a + 1).coerceAtMost(points.lastIndex)
            (points[a] + (points[b] - points[a]) * (x - a)).roundToInt().coerceIn(hardware.limits)
        }
    }
}

/** Only used on the service's serialized audio-effects worker. */
internal class EqualizerController {
    private var sessionId = 0
    private var eq: Equalizer? = null
    private var bass: BassBoost? = null
    private var spatial: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null

    fun apply(session: Int, preferences: AudioPreferences): AudioEffectsState {
        if (sessionId != session) {
            release()
            if (session <= 0) return AudioEffectsState()
            sessionId = session
            eq = runCatching { Equalizer(0, session) }.getOrNull()
            bass = runCatching { BassBoost(0, session) }.getOrNull()
            spatial = runCatching { Virtualizer(0, session) }.getOrNull()
            loudness = runCatching { LoudnessEnhancer(session) }.getOrNull()
        }
        val state = runCatching {
            val effect = checkNotNull(eq)
            val range = effect.bandLevelRange
            val bands = effect.numberOfBands.toInt()
            check(range.first() < range.last() && bands in 1..128)
            val hardware = AudioEffectsState(
                frequencies = List(bands) { effect.getCenterFreq(it.toShort()) / 1000 },
                limits = range.first().toInt()..range.last().toInt(),
                equalizerAvailable = true
            )
            effect.configure(preferences.enabled) {
                Curves.gains(preferences, hardware).forEachIndexed { index, value ->
                    setBandLevel(index.toShort(), value.toShort())
                }
            }
            hardware
        }.getOrDefault(AudioEffectsState())
        return state.copy(
            bassAvailable = runCatching {
                val effect = checkNotNull(bass)
                check(effect.strengthSupported)
                effect.configure(preferences.bass > 0) { setStrength(preferences.bass.toShort()) }
            }.isSuccess,
            spatialAvailable = runCatching {
                val effect = checkNotNull(spatial)
                check(effect.strengthSupported)
                effect.configure(preferences.spatial > 0) { setStrength(preferences.spatial.toShort()) }
            }.isSuccess,
            loudnessAvailable = runCatching {
                checkNotNull(loudness).configure(preferences.loudness > 0) { setTargetGain(preferences.loudness) }
            }.isSuccess
        )
    }

    private fun <T : AudioEffect> T.configure(active: Boolean, adjust: T.() -> Unit) {
        check(hasControl())
        if (active) adjust()
        check(setEnabled(active) == AudioEffect.SUCCESS)
    }

    fun release() {
        listOfNotNull(eq, bass, spatial, loudness).forEach { runCatching { it.release() } }
        eq = null
        bass = null
        spatial = null
        loudness = null
        sessionId = 0
    }
}
