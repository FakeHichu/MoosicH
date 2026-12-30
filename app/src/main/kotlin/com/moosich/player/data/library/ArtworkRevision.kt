package com.moosich.player.data.library

/** Scan-local hints only. Modified is in the provider's native units and can be absent. */
internal data class ArtworkRevision(val art: String?, val modified: Long?, val generation: Long? = null) {
    companion object {
        fun changed(before: Map<String, ArtworkRevision>, after: Map<String, ArtworkRevision>) =
            buildSet {
                for ((uri, old) in before) if (after[uri] != old) add(uri)
                for (uri in after.keys) if (uri !in before) add(uri)
            }
    }
}
