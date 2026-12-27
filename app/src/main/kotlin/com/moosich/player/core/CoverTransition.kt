package com.moosich.player.core

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import com.moosich.player.core.theme.LocalSkin
import com.moosich.player.core.theme.artShape
import com.moosich.player.model.Track
import kotlinx.coroutines.delay

/** Bounds are in the same Compose root, including safe-area offsets. */
@Stable
class CoverTransition {
    private var mini: Rect? = null
    private var from by mutableStateOf<Rect?>(null)
    private var to by mutableStateOf<Rect?>(null)
    private var record by mutableStateOf<Track?>(null)
    private val progress = Animatable(0f)

    val miniBounds = Modifier.onGloballyPositioned { mini = it.boundsInRoot() }
    val expandedBounds = Modifier.onGloballyPositioned {
        if (from != null && to == null) to = it.boundsInRoot().takeUnless(Rect::isEmpty)
    }.graphicsLayer { alpha = if (from == null) 1f else 0f }

    fun start(track: Track?) {
        if (track == null || from != null) return
        from = mini?.takeUnless(Rect::isEmpty) ?: return
        record = track
    }

    @Composable
    fun Overlay(expanded: Boolean) {
        val first = from ?: return
        val last = to
        val track = record
        LaunchedEffect(last, expanded) {
            progress.snapTo(0f)
            if (expanded) {
                if (last == null) delay(400) else progress.animateTo(1f, tween(280))
            }
            from = null
            to = null
            record = null
        }
        val density = LocalDensity.current
        val end = last ?: first
        Artwork(track, Modifier
            .graphicsLayer {
                val bounds = lerp(first, end, progress.value)
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                translationX = bounds.left
                translationY = bounds.top
                scaleX = bounds.width / end.width
                scaleY = bounds.height / end.height
            }
            .requiredSize(with(density) { end.width.toDp() }, with(density) { end.height.toDp() })
            .clip(LocalSkin.current.artShape))
    }
}
