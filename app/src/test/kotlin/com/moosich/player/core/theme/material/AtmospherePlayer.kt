package com.moosich.player.core.theme.material

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moosich.player.core.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

internal fun playerScenes() = runBlocking(Dispatchers.Default) {
    val dusk = meridianSleeve(false)
    val dawn = meridianSleeve(true)
    listOf(scene("dark", dusk, "verse"), scene("light", dawn, "paper"),
        scene("oled", dusk, "obsidian"), scene("amber", dawn, "verse"))
}

// Static artwork study only. No click targets, transport state or audio session.
@Composable
internal fun AtmospherePlayer(sample: Scene, landscape: Boolean = false) {
    val base = sample.field.base
    val ink = base.ink()
    val muted = adjust(sample.theme.onSurfaceVariant, ink) { contrast(it, base) >= 4.5f }
    val accent = adjust(sample.palette.accentCandidate, ink) { contrast(it, base) >= 4.5f }
    MaterialTheme(colorScheme = sample.theme) {
        CompositionLocalProvider(LocalContentColor provides ink) {
            val canvas = Modifier.fillMaxSize().resonanceBackground(sample.field.uniform)
            if (landscape) {
                Row(canvas) {
                    Sleeve(sample, Modifier.weight(1.2f).fillMaxHeight())
                    Column(Modifier.weight(1f).fillMaxHeight().padding(end = 28.dp)) {
                        Masthead(muted)
                        Details(sample, muted, accent, Modifier.weight(1f), compact = true)
                    }
                }
            } else {
                Column(canvas) {
                    Masthead(muted)
                    Sleeve(sample, Modifier.fillMaxWidth().weight(1.28f))
                    Details(sample, muted, accent, Modifier.fillMaxWidth().weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Masthead(muted: Color) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 26.dp).height(76.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.size(28.dp))
        Text("NOW PLAYING", color = muted, fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.6.sp, fontSize = 11.sp)
        Icon(Icons.Rounded.MoreHoriz, null, Modifier.size(28.dp))
    }
}

@Composable
internal fun Sleeve(sample: Scene, modifier: Modifier) {
    Box(modifier.resonanceBackground(sample.field).padding(32.dp), contentAlignment = Alignment.Center) {
        Image(requireNotNull(sample.art), "Meridian sleeve",
            Modifier.aspectRatio(1f).clip(RoundedCornerShape(24.dp)))
    }
}

@Composable
private fun Details(sample: Scene, muted: Color, accent: Color, modifier: Modifier, compact: Boolean = false) {
    Column(modifier.padding(horizontal = 28.dp).padding(bottom = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Soft Meridian", fontSize = if (compact) 26.sp else 30.sp,
                    lineHeight = 35.sp, letterSpacing = (-.8).sp, fontWeight = FontWeight.Bold)
                Text("Mira Solen", Modifier.padding(top = 3.dp), color = muted, fontSize = 18.sp)
            }
            Icon(Icons.Rounded.FavoriteBorder, null, Modifier.size(27.dp))
        }
        Timeline(accent, muted)
        Transport(sample, accent)
        Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.Notes, null, Modifier.size(22.dp), tint = muted)
                Text("Lyrics", Modifier.padding(start = 6.dp), color = muted, fontSize = 14.sp)
            }
            Icon(Icons.Rounded.Tune, null, tint = muted)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, Modifier.size(22.dp), tint = muted)
                Text("Queue", Modifier.padding(start = 6.dp), color = muted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
internal fun Timeline(accent: Color, muted: Color) {
    Column {
        Canvas(Modifier.fillMaxWidth().height(20.dp)) {
            val y = center.y
            val end = Offset(size.width * (102f / 258f), y)
            drawLine(muted.copy(alpha = .32f), Offset(0f, y), Offset(size.width, y), 4.dp.toPx(), StrokeCap.Round)
            drawLine(accent, Offset(0f, y), end, 4.dp.toPx(), StrokeCap.Round)
            drawCircle(accent, 6.dp.toPx(), end)
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("1:42", color = muted, style = MaterialTheme.typography.labelMedium)
            Text("−2:36", color = muted, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Transport(sample: Scene, accent: Color) {
    val surface = sample.surface(MaterialVariant.FROST, sample.field.uniform)
    val fill = adjust(accent, surface.primaryText) { contrast(it, surface.predictedSurface) >= 3f }
    val shape = RoundedCornerShape(40.dp)
    val frame = if (contrast(surface.predictedSurface, sample.field.base) < 1.12f) {
        Modifier.border(1.dp, surface.secondaryText.copy(alpha = .26f), shape)
    } else Modifier
    ResonanceSurface(surface, frame.fillMaxWidth(), shape) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Shuffle, null, Modifier.size(21.dp), tint = surface.secondaryText)
            Icon(Icons.Rounded.SkipPrevious, null, Modifier.size(36.dp))
            Box(Modifier.size(66.dp).background(fill, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Pause, null, Modifier.size(36.dp), tint = fill.ink())
            }
            Icon(Icons.Rounded.SkipNext, null, Modifier.size(36.dp))
            Icon(Icons.Rounded.Repeat, null, Modifier.size(21.dp), tint = surface.secondaryText)
        }
    }
}
