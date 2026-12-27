package com.moosich.player.model

data class Playlist(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val trackUris: List<String>,
    val isSmart: Boolean = false,
    val criteria: Map<String, Any?> = emptyMap()
)
