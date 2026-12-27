package com.moosich.player.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(val icon: ImageVector? = null) {
    Home(Icons.Rounded.Home),
    Library(Icons.Rounded.LibraryMusic),
    Playlists(Icons.AutoMirrored.Rounded.PlaylistPlay),
    Skins(Icons.Rounded.Palette),
    Settings(Icons.Rounded.Settings),
    Player, Queue, Lyrics, Visualizer, Audio
}
