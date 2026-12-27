package com.moosich.player.model

@kotlinx.serialization.Serializable
data class EqProfile(
    val id: String,
    val name: String,
    val bands: List<BandGain>,
    val isBuiltIn: Boolean = false,
    val deviceBinding: String? = null
)
