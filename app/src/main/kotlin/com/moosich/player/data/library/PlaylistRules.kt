package com.moosich.player.data.library

import com.moosich.player.model.Track

internal object PlaylistRules {
    fun append(previous: List<String>, incoming: List<String>) = (previous + incoming).distinct()

    fun reorder(previous: List<String>, from: Int, to: Int): List<String> {
        if (from !in previous.indices || to !in previous.indices || from == to) return previous
        return previous.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun recent(tracks: List<Track>, days: Int, limit: Int, nowSeconds: Long): List<Track> =
        tracks.filter { (it.dateAddedSeconds ?: return@filter false) in (nowSeconds - days * 86400L)..nowSeconds }
            .sortedByDescending { it.dateAddedSeconds }.take(limit)

    fun resolve(uris: List<String>, tracks: List<Track>, limit: Int = Int.MAX_VALUE): List<Track> {
        if (uris.isEmpty()) return emptyList()
        val available = tracks.associateBy(Track::mediaUri)
        return uris.asSequence().mapNotNull(available::get).take(limit).toList()
    }
}
