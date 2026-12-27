package com.moosich.player.playback.audio

import kotlin.random.Random

internal class SmartShuffleManager(private val now: () -> Long) {
    private val recent = linkedMapOf<String, Long>()

    fun clear() = recent.clear()

    fun remember(uri: String) {
        recent.remove(uri)
        recent[uri] = now()
        if (recent.size > 100) recent.remove(recent.keys.first())
    }

    fun order(uris: List<String>, current: Int, random: Random = Random.Default): IntArray {
        val threshold = now() - 30 * 60_000
        val rest = uris.indices.filterNot { it == current }.shuffled(random)
            .sortedBy { (recent[uris[it]] ?: Long.MIN_VALUE) >= threshold }
        return (listOf(current) + rest).toIntArray()
    }
}
