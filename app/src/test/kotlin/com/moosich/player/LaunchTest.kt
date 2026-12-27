package com.moosich.player

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import android.content.ComponentName
import android.content.Intent
import androidx.media3.session.MediaSessionService
import com.moosich.player.playback.service.AudioService
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h760dp")
class LaunchTest {
    // Robolectric's default bind callback has a null component and binder.
    // Bind the real service before the activity requests its session.
    @get:Rule(order = 0)
    val session: ExternalResource = object : ExternalResource() {
        private val controller by lazy { Robolectric.buildService(AudioService::class.java) }
        override fun before() {
            val service = controller.create().get()
            org.robolectric.shadows.ShadowBinder.setCallingUid(service.applicationInfo.uid)
            org.robolectric.shadows.ShadowBinder.setCallingPid(android.os.Process.myPid())
            val binder = service.onBind(Intent(MediaSessionService.SERVICE_INTERFACE))
            shadowOf(service.application).setComponentNameAndServiceForBindService(
                ComponentName(service, AudioService::class.java), binder
            )
        }
        override fun after() { controller.destroy() }
    }

    @get:Rule(order = 1) val ui = createAndroidComposeRule<MainActivity>()

    @Test fun homeToLibraryPlaylistsAndSettings() {
        ui.onNodeWithText("MoosicH").assertExists()
        ui.onNodeWithText("Library").performClick()
        ui.onNodeWithText("Search library").assertExists()
        ui.onNodeWithText("Playlists").performClick()
        ui.onNodeWithText("New playlist").performClick()
        ui.onNodeWithText("New playlist name").performTextInput("Road mix")
        ui.onNodeWithText("Create").performClick()
        ui.waitUntil(10000) { ui.onAllNodesWithText("Road mix").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Skins").performClick()
        ui.onNodeWithText("Skin Studio").assertExists()
        ui.onAllNodesWithText("Edit").onFirst().performClick()
        ui.onNodeWithText("Save & apply").assertExists()
        ui.onNodeWithContentDescription("Discard changes").performClick()
        ui.onNodeWithText("Settings").performClick()
        ui.onNodeWithText("Audio and playback").performClick()
        ui.onNodeWithText("Equalizer").assertExists()
    }
}
