package com.moosich.player.repository

import kotlinx.serialization.Serializable

@Serializable
data class CollectionSnapshot(
    val playlists: List<SavedList>,
    val favorites: Map<String, Long>,
    val history: List<PlayEvent>
)

@Serializable
data class SavedList(val name: String, val created: Long, val uris: List<String>)

@Serializable
data class PlayEvent(val uri: String, val track: Long, val played: Long)
