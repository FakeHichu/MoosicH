package com.moosich.player.repository

import kotlinx.coroutines.flow.StateFlow

enum class GainMode { Track, Album, Off }

@kotlinx.serialization.Serializable
data class AudioPreferences(
    val enabled: Boolean = false,
    val preset: String = "Flat",
    val gains: List<Int> = emptyList(),
    val profiles: Map<String, List<Int>> = emptyMap(),
    val bass: Int = 0,
    val spatial: Int = 0,
    val loudness: Int = 0,
    val gainMode: GainMode = GainMode.Track,
    val smart: Boolean = true,
    val restore: Boolean = true,
    val pauseOnDisconnect: Boolean = true,
    val fade: Boolean = true,
    val minutes: Int = 30,
)

data class AudioEffectsState(
    val frequencies: List<Int> = emptyList(),
    val limits: IntRange = -1500..1500,
    val bassAvailable: Boolean = false,
    val spatialAvailable: Boolean = false,
    val loudnessAvailable: Boolean = false,
    val equalizerAvailable: Boolean = false,
)

interface EqRepository {
    val preferences: StateFlow<AudioPreferences>
    val effects: StateFlow<AudioEffectsState>
    fun configure(change: AudioPreferences.() -> AudioPreferences)
    fun selectProfile(name: String)
    fun saveProfile(name: String)
    fun deleteProfile(name: String)
    fun gains(): List<Int>
    fun getBuiltInProfiles(): List<String>
    fun adjustBand(index: Int, value: Int)
}
