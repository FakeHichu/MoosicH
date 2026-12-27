package com.moosich.player.playback.audio

internal class SleepTimer(
    private val now: () -> Long,
    private val volume: (Float) -> Unit,
    private val expire: () -> Unit,
) {
    private var deadline: Long? = null
    private var fade = false

    fun start(minutes: Int, fadeOut: Boolean) {
        cancel()
        if (minutes > 0) {
            deadline = now() + minutes * 60_000L
            fade = fadeOut
        }
    }

    fun cancel() {
        deadline = null
        volume(1f)
    }

    fun tick(): Int {
        val remaining = (deadline ?: return 0) - now()
        if (fade) volume((remaining / 30_000f).coerceIn(0f, 1f))
        if (remaining <= 0) {
            expire()
            cancel()
            return 0
        }
        return ((remaining + 999) / 1000).toInt()
    }
}
