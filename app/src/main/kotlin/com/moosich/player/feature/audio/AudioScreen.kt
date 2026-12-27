package com.moosich.player.feature.audio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.repository.*
import com.moosich.player.core.Dimensions as D
import kotlin.math.roundToInt

private val gap = D.gap
private val edge = D.inset
private val graphHeight = gap * 12

@Composable
fun AudioScreen(player: PlaybackRepository) {
    val preferences by player.preferences.collectAsStateWithLifecycle()
    val effects by player.effects.collectAsStateWithLifecycle()
    val state by player.state.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = edge),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        Section("Equalizer")
        if (effects.equalizerAvailable) {
            Toggle("Band controls", preferences.enabled) { player.configure { copy(enabled = it) } }
            Presets(player, preferences)
            val gains = player.gains()
            Curve(gains, effects.limits)
            effects.frequencies.forEachIndexed { index, frequency ->
                val label = if (frequency >= 1000) "${frequency / 1000f} kHz" else "$frequency Hz"
                val gain = gains.getOrNull(index) ?: 0
                Level(label, gain, effects.limits, "${gain / 100f} dB") { player.adjustBand(index, it) }
            }
        } else if (state.audioSessionId == 0) Hint("Start playback to check audio effects.")
        else Hint("Equalizer unavailable on this audio output.")
        Section("Output")
        if (effects.bassAvailable) Level("Bass boost", preferences.bass) { player.configure { copy(bass = it) } }
        else Hint("Bass boost unavailable")
        if (effects.spatialAvailable) Level("Stereo widening", preferences.spatial) { player.configure { copy(spatial = it) } }
        else Hint("Stereo widening unavailable")
        if (effects.loudnessAvailable) {
            Level("Loudness", preferences.loudness, 0..600, "${preferences.loudness / 100f} dB") {
                player.configure { copy(loudness = it) }
            }
        } else Hint("Loudness enhancement unavailable")
        TextButton(onClick = {
            player.configure { copy(enabled = false, preset = "Flat", gains = emptyList(), bass = 0, spatial = 0, loudness = 0) }
        }) { Text("Reset effects") }
        Section("Playback")
        Hint("ReplayGain for tagged tracks")
        Chips(GainMode.entries.map { it.name }, preferences.gainMode.name) { name ->
            player.configure { copy(gainMode = GainMode.valueOf(name)) }
        }
        Hint("Speed")
        Chips((1..8).map { "${it / 4f}×" }, "${state.playbackSpeed}×") {
            player.setPlaybackSpeed(it.removeSuffix("×").toFloat())
        }
        Toggle("Shuffle", state.shuffleEnabled, player::setShuffleEnabled)
        Toggle("Prefer less recent tracks", preferences.smart, player::setSmartShuffleEnabled)
        Hint("Repeat")
        val modes = com.moosich.player.model.RepeatMode.entries
        Chips(modes.map { it.name.lowercase().replaceFirstChar(Char::titlecase) },
            state.repeatMode.name.lowercase().replaceFirstChar(Char::titlecase)) { name ->
            player.setRepeatMode(modes.first { it.name.equals(name, true) })
        }
        Toggle("Restore queue and position", preferences.restore) { player.configure { copy(restore = it) } }
        Toggle("Pause on headphone disconnect", preferences.pauseOnDisconnect) {
            player.configure { copy(pauseOnDisconnect = it) }
        }
        if (state.currentTrack != null) Toggle("Stop after this song", state.stopAfterCurrent, player::setStopAfterCurrent)
        Section("Sleep timer")
        Timer(player, preferences)
        Spacer(Modifier.height(edge))
    }
}

@Composable
private fun Timer(player: PlaybackRepository, preferences: AudioPreferences) {
    val seconds by player.remainingSeconds.collectAsStateWithLifecycle()
    if (seconds > 0) {
        Text("%d:%02d remaining".format(seconds / 60, seconds % 60), style = MaterialTheme.typography.headlineMedium)
        OutlinedButton(onClick = { player.setTimer(0) }) { Text("Cancel timer") }
    } else {
        var input by rememberSaveable(preferences.minutes) { mutableStateOf(preferences.minutes.toString()) }
        Chips(listOf("5", "10", "15", "30", "45", "60"), input) { input = it }
        OutlinedTextField(
            input, { if (it.length <= 4 && it.all(Char::isDigit)) input = it },
            singleLine = true, label = { Text("Minutes, 1 to 1440") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Toggle("Fade over the last 30 seconds", preferences.fade) { player.configure { copy(fade = it) } }
        val minutes = input.toIntOrNull() ?: 0
        Button(onClick = { player.setTimer(minutes) }, enabled = minutes in 1..1440) { Text("Start timer") }
    }
}

@Composable
private fun Presets(player: PlaybackRepository, prefs: AudioPreferences) {
    var dialog by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    val names = player.getBuiltInProfiles() + prefs.profiles.keys
    Chips(names, prefs.preset, player::selectProfile)
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        TextButton(onClick = { dialog = true }) {
            Text(if (prefs.preset == "Custom") "Save custom curve" else "Save a copy")
        }
        if (prefs.preset in prefs.profiles) TextButton(onClick = { player.deleteProfile(prefs.preset) }) {
            Text("Delete ${prefs.preset}")
        }
    }
    if (dialog) {
        val valid = name.trim().isNotBlank() && (names + "Custom").none { it.equals(name.trim(), true) }
        AlertDialog(
            onDismissRequest = { dialog = false }, title = { Text("Save preset") },
            text = {
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("New preset name") },
                    singleLine = true, isError = name.isNotEmpty() && !valid)
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = {
                    player.saveProfile(name.trim())
                    name = ""
                    dialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { dialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Curve(gains: List<Int>, range: IntRange) {
    val color = MaterialTheme.colorScheme.primary
    val rule = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(graphHeight).padding(gap)) {
        fun y(gain: Int) = size.height * (range.last - gain) / (range.last - range.first)
        drawLine(rule, Offset(0f, y(0)), Offset(size.width, y(0)), strokeWidth = D.fine.toPx() / 2)
        var last: Offset? = null
        gains.forEachIndexed { index, gain ->
            val point = Offset(size.width * index / gains.lastIndex.coerceAtLeast(1), y(gain))
            drawLine(rule, Offset(point.x, 0f), Offset(point.x, size.height))
            last?.let { drawLine(color, it, point, D.fine.toPx(), StrokeCap.Round) }
            drawCircle(color, gap.toPx() / 2, point)
            last = point
        }
    }
}

@Composable
private fun Level(
    name: String, value: Int, range: IntRange = 0..1000, caption: String = "${value / 10}%",
    set: (Int) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(name, Modifier.weight(1f))
        Hint(caption)
    }
    Slider(
        value.toFloat(), { set(it.roundToInt()) },
        modifier = Modifier.semantics { contentDescription = name; stateDescription = caption },
        valueRange = range.first.toFloat()..range.last.toFloat()
    )
}

@Composable
private fun Chips(options: List<String>, selected: String, choose: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(gap)) {
        options.forEach { name -> FilterChip(name == selected, { choose(name) }, { Text(name) }) }
    }
}

@Composable
private fun Toggle(name: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f))
        Switch(checked, change, Modifier.semantics { contentDescription = name })
    }
}

@Composable
private fun Hint(label: String) = Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Section(label: String) = Text(label, Modifier.padding(top = edge), style = MaterialTheme.typography.headlineSmall)
