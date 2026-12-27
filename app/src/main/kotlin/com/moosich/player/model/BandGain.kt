package com.moosich.player.model

@kotlinx.serialization.Serializable
data class BandGain(
    val bandIndex: Int,
    val gainMillibels: Int
)
