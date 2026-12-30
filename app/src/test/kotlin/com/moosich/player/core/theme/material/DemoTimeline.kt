package com.moosich.player.core.theme.material

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.moosich.player.feature.player.clock
import kotlin.math.roundToLong

/** Model a local scrub over incoming playback positions without a player or a listener. */
internal class DemoScrub {
    var committed by mutableLongStateOf(102_000)
    var preview by mutableStateOf<Long?>(null)
        private set
    var commits = 0
        private set

    val position get() = preview ?: committed
    val remaining get() = Duration - position

    fun preview(fraction: Float) { preview = (fraction.toDouble() * Duration).roundToLong() }
    fun commit() {
        val target = preview ?: return
        committed = target
        commits++
        preview = null
    }
    fun cancel() { preview = null }

    companion object { const val Duration = 258_000L }
}

@Composable
internal fun DemoTimeline(
    scrub: DemoScrub, style: SliderStyle, appearance: ControlStyle = ControlStyle(),
    muted: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    // Media position stays chronological in this English specimen. The generic rail follows layout direction.
    val position = scrub.position
    val seconds = position / 1000
    Column {
        ResonanceSlider((position.toDouble() / DemoScrub.Duration).toFloat(), scrub::preview,
            Modifier.semantics { contentDescription = "Playback position" },
            onValueChangeFinished = scrub::commit, onValueChangeCancelled = scrub::cancel,
            style = style, appearance = appearance,
            valueDescription = "${seconds / 60} minutes ${seconds % 60} seconds of 4 minutes 18 seconds")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(clock(position), color = muted, style = MaterialTheme.typography.labelMedium)
            Text("−${clock(scrub.remaining)}", color = muted, style = MaterialTheme.typography.labelMedium)
        }
    }
}
