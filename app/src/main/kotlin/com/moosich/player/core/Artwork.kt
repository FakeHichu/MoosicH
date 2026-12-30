package com.moosich.player.core

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.moosich.player.MoosicHApplication
import com.moosich.player.core.theme.LocalSkin
import com.moosich.player.model.Track

@Composable
fun Artwork(track: Track?, modifier: Modifier, onColor: ((Color?) -> Unit)? = null) {
    val cache = (LocalContext.current.applicationContext as MoosicHApplication).artwork
    BoxWithConstraints(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        val size = when (constraints.maxWidth) {
            in 1..240 -> 240
            in 241..560 -> 560
            else -> 1200
        }
        val watch = remember(track?.mediaUri, track?.artworkUri) { track?.let(cache::watch) }
        val revision = watch?.revision?.collectAsState()?.value
        val cover by key(watch, revision, size) {
            produceState(track?.let { cache.cached(it, size) }) {
                if (track != null && watch != null && revision != null) {
                    val loaded = cache.load(track, size, watch, revision)
                    if (watch.revision.value == revision) value = loaded
                }
            }
        }
        val callback by rememberUpdatedState(onColor)
        LaunchedEffect(watch, revision, size, cover) {
            if (watch?.revision?.value == revision) callback?.invoke(cover?.accent?.let { Color(it) })
        }
        val render: @Composable (ArtworkCache.Cover?) -> Unit = { art ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (art?.image == null) {
                    Icon(Icons.Rounded.Album, null, Modifier.fillMaxSize(.52f), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                } else Image(art.image.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        if (size > 240 && LocalSkin.current.motion) Crossfade(cover, label = "Cover", content = render)
        else render(cover)
    }
}
