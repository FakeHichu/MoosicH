package com.moosich.player

import android.app.Application
import com.moosich.player.core.ArtworkCache
import com.moosich.player.playback.audio.AudioRuntime
import com.moosich.player.repository.*

class MoosicHApplication : Application() {
    val library by lazy { LibraryRepositoryImpl(this) { artwork.invalidate(it) } }
    val collection by lazy { PlaylistRepositoryImpl(this, library) }
    val skins by lazy { SkinRepositoryImpl(this) }
    val audio by lazy { AudioRuntime(this) }
    val artwork by lazy { ArtworkCache(this) }
    val lyrics by lazy { LyricsRepository(this) }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) artwork.clear()
    }
}
