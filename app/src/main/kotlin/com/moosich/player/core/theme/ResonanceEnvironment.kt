package com.moosich.player.core.theme

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import com.moosich.player.MoosicHApplication
import com.moosich.player.core.theme.material.*
import com.moosich.player.model.*
import com.moosich.player.repository.SkinPresets
import com.moosich.player.repository.SkinSelection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Runtime defaults are separate from saved skins, including an explicit Obsidian selection. */
internal fun resonanceSkin(selection: SkinSelection?, dark: Boolean): SkinConfig {
    if (selection != null && !selection.usesDefault) return selection.skin
    val original = SkinPresets.obsidian
    return if (dark) original.copy(backgroundColor = 0xFF190F23, surfaceColor = 0xFF2D203A,
        backdrop = Backdrop.TINTED)
    else original.copy(backgroundColor = 0xFFFFF4E5, surfaceColor = 0xFFF5E5CF, accentColor = 0xFF885021,
        primaryTextColor = 0xFF241A15, secondaryTextColor = 0xFF5E4A3B, primaryColor = 0xFF99592C,
        secondaryColor = 0xFF98665B, backdrop = Backdrop.TINTED)
}

@Composable
internal fun rememberResonancePalette(track: Track?, skin: SkinConfig): ChromaticPalette {
    val cache = (LocalContext.current.applicationContext as MoosicHApplication).artwork
    val (fallback, wantsProfile) = remember(skin) {
        var needed = false
        val base = chromaticPalette(skin) { needed = true; null }
        base to needed
    }
    if (track == null || !wantsProfile) return fallback
    val watch = remember(track.mediaUri, track.artworkUri) { cache.watch(track) }
    val revision by watch.revision.collectAsState()
    return key(watch, revision, skin) {
        val palette by produceState(fallback) {
            val expected = revision
            val cover = cache.load(track, 240, watch, expected)
            val resolved = withContext(Dispatchers.Default) {
                chromaticPalette(skin) { cover.colorProfile() }
            }
            if (watch.revision.value == expected) value = resolved
        }
        palette
    }
}

@Composable
internal fun rememberRenderEnvironment(): RenderEnvironment {
    val app = LocalContext.current.applicationContext
    val view = LocalView.current
    val manager = remember(app) { app.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var saving by remember(manager) { mutableStateOf(manager.isPowerSaveMode) }
    DisposableEffect(app, manager) {
        val observer = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { saving = manager.isPowerSaveMode }
        }
        ContextCompat.registerReceiver(app, observer, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED)
        saving = manager.isPowerSaveMode
        onDispose { app.unregisterReceiver(observer) }
    }
    return RenderEnvironment(Build.VERSION.SDK_INT, view.isHardwareAccelerated, saving)
}

internal fun ChromaticPalette.shellField(skin: SkinConfig, decision: RenderDecision): Atmosphere {
    val field = atmosphere(decision.tier)
    return if (skin.backdrop == Backdrop.BLACK || skin.backdrop == Backdrop.SOLID ||
        skin.colorMode == ColorMode.FIXED || PaletteRole.BACKGROUND in skin.lockedColors) field.uniform
    else field
}
