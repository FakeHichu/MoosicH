package com.moosich.player.repository

import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class SkinRepositoryTest {
    @Test fun dataStoreRetainsActiveIdAndCustomizationsAcrossRepositoryInstances() = runBlocking {
        val app = RuntimeEnvironment.getApplication()
        val first = SkinRepositoryImpl(app)
        val skin = SkinPresets.obsidian.copy(id = "mine", name = "My mix", isBuiltIn = false, motion = false)
        first.saveCustomSkin(skin)
        first.setActiveSkin(skin.id)
        val second = SkinRepositoryImpl(app)
        first.setReduceMotion(true)
        assertTrue(second.reduceMotion.first())
        assertEquals(skin, second.observeActiveSkin().first())
        assertEquals(listOf(skin), second.observeCustomSkins().first())
        val renamed = skin.copy(name = "Night")
        second.saveCustomSkin(renamed)
        assertEquals(renamed, first.observeActiveSkin().first())
        second.deleteCustomSkin(skin.id)
        assertTrue(first.observeCustomSkins().first().isEmpty())
        assertEquals(SkinPresets.obsidian, first.observeActiveSkin().first())
        assertTrue(runCatching { first.deleteCustomSkin(SkinPresets.obsidian.id) }.isFailure)
        assertTrue(runCatching { first.saveCustomSkin(skin.copy(id = SkinPresets.obsidian.id)) }.isFailure)
    }
}
