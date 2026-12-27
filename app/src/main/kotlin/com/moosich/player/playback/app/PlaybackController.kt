package com.moosich.player.playback.controller

import com.moosich.player.repository.PlaybackRepository

/** MediaController-backed implementation of the application playback contract. */
interface PlaybackController : PlaybackRepository {
    val audioSessionId: Int get() = state.value.audioSessionId
}
