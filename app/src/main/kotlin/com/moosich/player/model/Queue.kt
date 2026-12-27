package com.moosich.player.model

/** Shared queue state model representing the current playback queue. */
data class Queue(
    val tracks: List<Track>,
    val currentIndex: Int,
    val positionMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: RepeatMode
) {
    /** Add a track to the end of the queue. */
    fun add(track: Track): Queue = copy(tracks = tracks + track, currentIndex = if (tracks.isEmpty()) 0 else currentIndex)

    /** Remove a track at the given index and return the updated queue and removed track. */
    fun removeAt(index: Int): QueueResult<Track> {
        val removedTrack = tracks[index]
        val newTracks = tracks.take(index) + tracks.drop(index + 1)
        val newCurrentIndex = (if (currentIndex > index) currentIndex - 1 else currentIndex)
            .coerceAtMost(newTracks.lastIndex)
        return QueueResult(newTracks, newCurrentIndex, removedTrack)
    }

    /** Reorder a track from one position to another. */
    fun reorder(from: Int, to: Int): Queue {
        val tracksList = tracks.toMutableList()
        val track = tracksList.removeAt(from)
        tracksList.add(to, track)
        val selected = when {
            currentIndex == from -> to
            from < currentIndex && currentIndex <= to -> currentIndex - 1
            to <= currentIndex && currentIndex < from -> currentIndex + 1
            else -> currentIndex
        }
        return copy(tracks = tracksList, currentIndex = selected)
    }

    /** Set the current track index. */
    fun setCurrentIndex(index: Int): Queue = copy(currentIndex = index)
}

/** Queue result container with current index and optional removed track. */
data class QueueResult<Track>(
    val tracks: List<Track>,
    val currentIndex: Int,
    val removedTrack: Track?
)
