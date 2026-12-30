package com.moosich.player.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.core.view.WindowCompat
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moosich.player.MainActivity
import com.moosich.player.app.AppDestination.*
import com.moosich.player.core.Artwork
import com.moosich.player.core.Dimensions as D
import com.moosich.player.core.Spectrum
import com.moosich.player.core.theme.*
import com.moosich.player.core.theme.material.*
import com.moosich.player.feature.audio.AudioScreen
import com.moosich.player.feature.library.*
import com.moosich.player.feature.lyrics.LyricsScreen
import com.moosich.player.feature.player.*
import com.moosich.player.feature.queue.QueueScreen
import com.moosich.player.feature.settings.SettingsScreen
import com.moosich.player.feature.skins.SkinsScreen
import com.moosich.player.model.*
import kotlinx.coroutines.flow.*

@Composable
fun AppNavHost(vm: AppViewModel) {
    val selection by vm.skinSelection.collectAsStateWithLifecycle()
    val chosen = resonanceSkin(selection, isSystemInDarkTheme())
    val userReduced by vm.skins.reduceMotion.collectAsStateWithLifecycle(false)
    val resolver = LocalContext.current.contentResolver
    val disabled by produceState(false, resolver) {
        val key = AndroidSettings.Global.ANIMATOR_DURATION_SCALE
        fun refresh() { value = AndroidSettings.Global.getFloat(resolver, key, 1f) == 0f }
        val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }
        resolver.registerContentObserver(AndroidSettings.Global.getUriFor(key), false, observer)
        refresh()
        awaitDispose { resolver.unregisterContentObserver(observer) }
    }
    val reduced = userReduced || disabled
    val skin = if (reduced) chosen.copy(motion = false) else chosen
    MoosicHTheme(skin) {
        val activity = LocalContext.current as MainActivity
        val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
            else Manifest.permission.READ_EXTERNAL_STORAGE
        fun granted() = activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
        var allowed by remember { mutableStateOf(granted()) }
        var denied by rememberSaveable { mutableStateOf(false) }
        val request = rememberLauncherForActivityResult(RequestPermission()) {
            allowed = it
            denied = !it
            vm.refresh()
        }
        val ask = {
            if (denied && !activity.shouldShowRequestPermissionRationale(permission)) {
                activity.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${activity.packageName}")))
            } else request.launch(permission)
        }
        val folder = rememberLauncherForActivityResult(OpenDocumentTree()) { uri ->
            if (uri != null) vm.perform { vm.library.addFolder(uri.toString()) }
        }
        val addFolder = { folder.launch(null) }
        val owner = LocalLifecycleOwner.current
        LaunchedEffect(owner, vm) {
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                allowed = granted()
                vm.refresh()
                vm.library.changes.collect { vm.refresh() }
            }
        }
        val snackbar = remember { SnackbarHostState() }
        LaunchedEffect(vm) {
            merge(vm.errors, vm.player.error.filterNotNull()).collectLatest { snackbar.showSnackbar(it); vm.player.clearError() }
        }

        var stack by rememberSaveable { mutableStateOf(listOf(Home.name)) }
        val active = AppDestination.valueOf(stack.last())
        fun back() {
            if (stack.size > 1) stack = stack.dropLast(1)
        }
        fun open(name: String) {
            if (name == "Back") back()
            else if (stack.last() != name) {
                val existing = stack.indexOf(name)
                stack = if (existing >= 0) stack.take(existing + 1) else stack + name
            }
        }
        fun tab(destination: AppDestination) {
            if (stack.last() == destination.name) return
            stack = if (destination == Home) listOf(Home.name) else listOf(Home.name, destination.name)
        }
        val openPlayer = { open(Player.name) }
        LaunchedEffect(vm) { vm.playerRequests.collect { open(Player.name) } }
        BackHandler(stack.size > 1) { back() }
        val holder = rememberSaveableStateHolder()
        var more by rememberSaveable { mutableStateOf(false) }
        var add by remember { mutableStateOf<List<Track>?>(null) }
        val now by remember(vm) { vm.player.state.map { it.currentTrack }.distinctUntilChanged() }
            .collectAsStateWithLifecycle(vm.player.state.value.currentTrack)
        val favorites by vm.favorites.collectAsStateWithLifecycle()
        val current = now
        if (more && current != null) TrackActions(vm, current, { more = false }) { add = listOf(current) }
        add?.let { AddToPlaylistDialog(it, vm.collection) { add = null } }
        val transition = remember { com.moosich.player.core.CoverTransition() }
        val firstTrack by remember(vm) {
            vm.library.observeTracks.map { it.firstOrNull() }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(vm.library.observeTracks.value.firstOrNull())
        val render = rememberRenderEnvironment()
        val palette = rememberResonancePalette(current ?: firstTrack, skin)
        val tier = render.decide(RenderQuality.AUTO)
        val field = palette.shellField(skin, tier)
        val backing = field.uniform
        val dockStyle = DockStyle(decision = render.copy(background = backing.reliability).decide(RenderQuality.AUTO),
            backing = backing.base, ambient = backing.materialTint, accent = palette.accentCandidate)
        val barIconsDark = backing.base.luminance() > .4f
        SideEffect {
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
                isAppearanceLightStatusBars = barIconsDark
                isAppearanceLightNavigationBars = barIconsDark
            }
        }
        Scaffold(
            modifier = Modifier.resonanceBackground(backing).windowInsetsPadding(WindowInsets.safeDrawing),
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentColor = adjust(MaterialTheme.colorScheme.onBackground, backing.base.ink()) {
                contrast(it, backing.base) >= 4.5f
            },
            contentWindowInsets = WindowInsets(0),
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (active.icon != null) {
                    ProductionDock(active, ::tab, vm.player, dockStyle, onExpand = { track ->
                        if (skin.motion) transition.start(track)
                        openPlayer()
                    }, artwork = { track ->
                        Artwork(track,
                            Modifier.fillMaxSize().then(transition.miniBounds).clip(skin.artShape))
                    })
                }
            }
        ) { padding ->
            AnimatedContent(active, Modifier.padding(padding).fillMaxSize(), transitionSpec = {
                val ms = if (skin.motion) 220 else 0
                val enter = if (targetState == Player && initialState.icon == null) slideInVertically(tween(ms)) { it / 3 } else EnterTransition.None
                (enter + fadeIn(tween(ms))) togetherWith fadeOut(tween(ms / 2))
            }, label = "Destination") { page ->
                holder.SaveableStateProvider(page.name) {
                    Column(Modifier.fillMaxSize()) {
                        if (page.icon == null && page != Player) Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = ::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                            Text(page.name, style = MaterialTheme.typography.titleLarge)
                        }
                        when (page) {
                            Home -> ResonanceHomeScreen(vm.library, vm.collection, vm.player,
                                openPlayer, { tab(Library) }, { tab(Settings) }, ask, allowed, addFolder, field, dockStyle)
                            Library, Playlists -> BrowseScreen(page.name, vm.library, vm.collection, vm.player,
                                openPlayer, { tab(Library) }, ask, allowed, addFolder)
                            Skins -> SkinsScreen(vm.skins) { draft, target ->
                                PreviewSurface(vm, if (reduced) draft.copy(motion = false) else draft,
                                    target, current != null, current?.mediaUri in favorites)
                            }
                            Settings -> SettingsScreen(vm, ::open, allowed, ask, addFolder)
                            Player -> PlayerScreen(vm.player, current?.mediaUri in favorites,
                                { current?.let(vm::toggleFavorite) }, ::open, { more = true }, transition.expandedBounds, vm.lyrics)
                            Audio -> AudioScreen(vm.player)
                            AppDestination.Queue -> QueueScreen(vm.player, { tab(Library) }, { add = it })
                            Lyrics -> LyricsScreen(vm.player, vm.lyrics)
                            Visualizer -> VisualizerPanel(vm, openPlayer)
                        }
                    }
                }
            }
        }
        transition.Overlay(active == Player)
    }
}

@Composable
private fun VisualizerPanel(vm: AppViewModel, openPlayer: () -> Unit) {
    val initial = LocalSkin.current.visualizerStyle.takeUnless { it == VisualizerStyle.NONE } ?: VisualizerStyle.BAR
    var style by rememberSaveable { mutableStateOf(initial) }
    Column(Modifier.fillMaxSize().padding(D.inset)) {
        Spectrum(vm.player, Modifier.fillMaxWidth().weight(1f), style)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            VisualizerStyle.entries.filter { it != VisualizerStyle.NONE }.forEach {
                FilterChip(style == it, { style = it }, { Text(it.name.lowercase().replaceFirstChar(Char::uppercase)) },
                    Modifier.padding(end = D.gap))
            }
        }
        MiniPlayer(vm.player, openPlayer)
    }
}

@Composable
private fun TrackActions(vm: AppViewModel, track: Track, dismiss: () -> Unit, add: () -> Unit) {
    val rating by remember(track.mediaUri) { vm.library.observeRating(track.mediaUri) }.collectAsStateWithLifecycle(0)
    AlertDialog(onDismissRequest = dismiss, title = { Text(track.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(track.album ?: "Unknown album")
                Text("Rating", Modifier.padding(top = D.inset))
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    for (n in 1..5) IconButton(onClick = {
                        vm.perform { vm.library.setRating(track.mediaUri, if (rating == n) 0 else n) }
                    }) {
                        Icon(Icons.Rounded.Star, if (rating == n) "Clear rating" else "Rate $n",
                            tint = if (n <= rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                TextButton(onClick = { dismiss(); add() }) { Text("Add to playlist") }
                TextButton(onClick = { vm.player.addToQueue(track); dismiss() }) { Text("Add to end of queue") }
            }
        }, confirmButton = { TextButton(onClick = dismiss) { Text("Done") } })
}

@Composable
private fun PreviewSurface(vm: AppViewModel, draft: SkinConfig, target: String, hasTrack: Boolean, favorite: Boolean) {
    MoosicHTheme(draft) {
        val hint = if (hasTrack) "$target preview of ${draft.name}" else "Queue a song to preview $target"
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .clearAndSetSemantics { contentDescription = hint }
            .onPreviewKeyEvent { it.nativeKeyEvent.keyCode in listOf(
                android.view.KeyEvent.KEYCODE_ENTER, android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                android.view.KeyEvent.KEYCODE_SPACE) }, contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
                when {
                    !hasTrack -> Column(Modifier.padding(D.margin)) {
                        Text(draft.name, style = MaterialTheme.typography.headlineLarge)
                        Text(hint)
                    }
                    target == "Mini" -> MiniPlayer(vm.player, {})
                    target == "Queue" -> QueueScreen(vm.player, {}, {})
                    else -> PlayerScreen(vm.player, favorite, {}, {}, {}, lyrics = vm.lyrics)
                }
            }
            // Hit-test this sibling first so the real controls cannot edit the session.
            Box(Modifier.matchParentSize().pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
            })
        }
    }
}
