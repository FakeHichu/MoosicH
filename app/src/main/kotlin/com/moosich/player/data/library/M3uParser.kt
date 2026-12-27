package com.moosich.player.data.library

import com.moosich.player.model.Track

internal object M3uParser {
    data class Entry(val title: String?, val path: String)
    data class Result(val matched: List<Track>, val skipped: List<String>)

    fun parse(content: String): List<Entry> = buildList {
        var title: String? = null
        content.removePrefix("\uFEFF").lineSequence().map { it.trim() }.forEach { line ->
            when {
                line.startsWith("#EXTINF:") -> title = line.substringAfter(',', "").trim().ifBlank { null }
                line.isNotEmpty() && !line.startsWith("#") -> {
                    add(Entry(title, line))
                    title = null
                }
            }
        }
    }

    fun match(entries: List<Entry>, library: List<Track>): Result {
        val byUri = library.associateBy(Track::mediaUri)
        val byName = library.groupBy { it.metadata["filename"]?.lowercase() }
        val skipped = mutableListOf<String>()
        val matched = entries.mapNotNull { entry ->
            val filename = entry.path.substringAfterLast('/').substringAfterLast('\\').lowercase()
            val track = byUri[entry.path] ?: byName[filename]?.singleOrNull()
            if (track == null) skipped.add(entry.path)
            track
        }
        return Result(matched, skipped)
    }

    fun export(playlist: List<String>, tracks: List<Track>): String {
        val byUri = tracks.associateBy(Track::mediaUri)
        return buildString {
            appendLine("#EXTM3U")
            for (uri in playlist) {
                byUri[uri]?.let {
                    val title = it.title.replace('\r', ' ').replace('\n', ' ')
                    appendLine("#EXTINF:${it.durationMs / 1000L},$title")
                }
                appendLine(uri)
            }
        }
    }
}
