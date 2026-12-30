package com.moosich.player.core.theme.material

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.*
import com.moosich.player.core.Dimensions
import com.moosich.player.core.theme.ink
import com.moosich.player.core.theme.resonanceBackground

internal enum class DockStudy(val title: String) {
    UNIFIED("Unified Dock"), TWIN("Twin Float"), ISLAND("Compact Island")
}

internal val sampleDestinations = listOf(
    DockDestination("home", "Home", Icons.Rounded.Home),
    DockDestination("library", "Library", Icons.Rounded.LibraryMusic),
    DockDestination("search", "Search", Icons.Rounded.Search),
    DockDestination("studio", "Studio", Icons.Rounded.Palette)
)
internal val sampleLabels = DockPlaybackLabels("Open player", "Play", "Pause", "Next", "Loading")
internal val sampleTrack = DockTrack("Soft Meridian", "Mira Solen", playing = true)
internal val sampleProgress = DockProgress(102_000L, 258_000L)

internal fun Scene.dockStyle(
    variant: MaterialVariant = MaterialVariant.FROST, area: com.moosich.player.core.theme.Atmosphere = field
): DockStyle {
    val style = control(IconEmphasis.GLASS, variant, area)
    return DockStyle(variant, style.decision, style.backing, style.ambient, style.accent)
}

@Composable
internal fun DockComposition(
    study: DockStudy,
    style: DockStyle,
    track: DockTrack?,
    artwork: @Composable (() -> Unit)?,
    modifier: Modifier = Modifier,
    progress: (() -> DockProgress?)? = { sampleProgress },
    selected: String = "home",
    onSelect: (String) -> Unit = {},
    onExpand: () -> Unit = {},
    onToggle: () -> Unit = {},
    onNext: () -> Unit = {},
    nextEnabled: Boolean = true
) {
    val compact = study == DockStudy.ISLAND
    val playback: @Composable (DockAppearance) -> Unit = { appearance ->
        if (track != null) ResonanceMiniPlayer(track, sampleLabels, appearance, onExpand, onToggle,
            modifier = Modifier.testTag("playback"), compact = compact, artwork = artwork, progress = progress,
            onNext = if (compact) null else onNext, nextEnabled = nextEnabled)
    }
    val navigation: @Composable (DockAppearance) -> Unit = { appearance ->
        ResonanceNavigationDock(sampleDestinations, selected, onSelect, appearance,
            Modifier.testTag("destinations").padding(top = Dimensions.fine, bottom = Dimensions.small))
    }
    val width = if (compact) 288.dp else 504.dp
    Column(modifier.widthIn(max = width).fillMaxWidth().testTag("dock-frame"),
        verticalArrangement = Arrangement.spacedBy(if (study == DockStudy.TWIN) 9.dp else 0.dp)) {
        if (study == DockStudy.TWIN) {
            if (track != null) ResonanceDock(Modifier.fillMaxWidth(), style, RoundedCornerShape(23.dp), content = playback)
            ResonanceDock(Modifier.fillMaxWidth(), style, content = navigation)
        } else {
            ResonanceDock(Modifier.fillMaxWidth(), style) { appearance ->
                Column {
                    if (track != null) {
                        playback(appearance)
                        if (!compact) {
                            HorizontalDivider(Modifier.padding(horizontal = Dimensions.inset),
                                color = appearance.surface.primaryText.copy(alpha = .12f))
                        }
                    }
                    navigation(appearance)
                }
            }
        }
    }
}

@Composable
internal fun DockedBrowse(
    scene: Scene, records: List<Record>, state: LazyListState, study: DockStudy, library: Boolean = false,
    variant: MaterialVariant = MaterialVariant.FROST, insets: WindowInsets = WindowInsets(0)
) {
    val material = scene.dockStyle(variant, scene.field)
    val style = material.copy(backing = Color.Unspecified, decision = material.decision.copy(forceOpaque = true))
    Box(Modifier.fillMaxSize().resonanceBackground(scene.field.uniform)) {
        MaterialTheme(scene.theme) {
            ResonanceDockLayout(
                modifier = Modifier.fillMaxSize(),
                dock = {
                    DockComposition(study, style, sampleTrack, scene.coverSlot(),
                        selected = if (library) "library" else "home")
                },
                insets = insets
            ) { padding ->
                if (library) {
                    LibrarySpecimen(scene, records, state,
                        bottomContentPadding = padding.calculateBottomPadding() + Dimensions.inset)
                } else {
                    Box(Modifier.fillMaxSize().padding(padding).clipToBounds()) {
                        HomeSpecimen(scene, records, state, bottomContentPadding = Dimensions.inset)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DockComparison(scene: Scene) = Study(scene, "Floating dock studies") {
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(Dimensions.inset)) {
        for (study in DockStudy.entries) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Dimensions.gap)) {
                Text(study.title, style = MaterialTheme.typography.titleMedium)
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(26.dp))
                    .resonanceBackground(scene.field.uniform).padding(14.dp), contentAlignment = Alignment.BottomCenter) {
                    Box(Modifier.fillMaxWidth().align(Alignment.TopCenter).aspectRatio(1.55f)
                        .resonanceBackground(scene.field).padding(Dimensions.inset)) {
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))) { scene.coverSlot()?.invoke() }
                    }
                    DockComposition(study, scene.dockStyle(area = scene.field.uniform), sampleTrack, scene.coverSlot())
                }
            }
        }
    }
}

@Composable
internal fun DockStates(scene: Scene) = Study(scene, "Playback states") {
    val captions = listOf("Playing", "Paused", "No current track", "Missing artwork",
        "Long metadata", "Unknown duration", "Loading")
    val style = scene.dockStyle(area = scene.field.uniform)
    for ((index, title) in captions.withIndex()) {
        val track = when (index) {
            0, 3, 5 -> sampleTrack
            2 -> null
            4 -> DockTrack("The Last Signal Before the Long Quiet", "Mira Solen and the Quiet Satellites Ensemble", false)
            6 -> sampleTrack.copy(playing = false, loading = true)
            else -> sampleTrack.copy(playing = false)
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Dimensions.inset),
            verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.width(140.dp), style = MaterialTheme.typography.titleSmall)
            DockComposition(DockStudy.UNIFIED, style, track, if (index == 3) null else scene.coverSlot(),
                nextEnabled = index != 3, progress = {
                    if (index == 5) DockProgress(102_000L, null) else sampleProgress
                })
        }
    }
}

@Composable
internal fun DockTypography(scene: Scene) = Study(scene, "Dock accessibility") {
    val style = scene.dockStyle(area = scene.field.uniform)
    val track = DockTrack("இனிய இரவு · Music for the Long Way Home", "Mira Solen · மென்மையான பாடல்கள்", true)
    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        for ((index, font) in listOf(1f, 1.4f, 2f).withIndex()) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Dimensions.gap)) {
                Text(listOf("100% · 268 dp", "140% · 268 dp", "200% · 268 dp · RTL")[index],
                    style = MaterialTheme.typography.titleMedium)
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))
                    .resonanceBackground(scene.field.uniform)) {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, font),
                        LocalLayoutDirection provides if (index == 2) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        ResonanceDockLayout(
                            dock = { DockComposition(DockStudy.UNIFIED, style, track, scene.coverSlot()) },
                            insets = WindowInsets(bottom = 32.dp)
                        ) { pad ->
                            Column(Modifier.fillMaxSize().padding(pad).padding(16.dp),
                                verticalArrangement = Arrangement.Bottom) {
                                Text("Recently played", color = scene.field.base.ink(),
                                    style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
