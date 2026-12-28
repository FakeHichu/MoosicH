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

    @Test fun rulesRespectLocalBoundariesAndConnectionPriority() {
        val all = SkinRule.entries.associateWith { it.name }
        for (hour in listOf(19, 23, 0, 6)) {
            assertEquals(SkinRule.Night, selectSkinRule(hour, false, all, false))
        }
        for (hour in listOf(7, 18)) {
            assertEquals(SkinRule.Day, selectSkinRule(hour, false, all, false))
        }
        assertEquals(SkinRule.Headphones, selectSkinRule(0, true, all, false))
        assertEquals(SkinRule.Day, selectSkinRule(7, true, all - SkinRule.Headphones, false))
        assertNull(selectSkinRule(7, true, all, true))
        assertNull(selectSkinRule(7, false, all - SkinRule.Day, false))
    }

    @Test fun manualChoicePausesUntilResumedAndDeletionRestoresIt() = runBlocking {
        val repo = SkinRepositoryImpl(RuntimeEnvironment.getApplication())
        val skin = SkinPresets.obsidian.copy(id = "auto", name = "Auto", isBuiltIn = false)
        repo.saveCustomSkin(skin)
        repo.setSkinTarget(SkinRule.Day, skin.id)
        repo.setSkinTarget(SkinRule.Night, skin.id)
        assertEquals(skin, repo.observeActiveSkin().first())
        val manual = SkinPresets.all[1]
        repo.setActiveSkin(manual.id)
        assertTrue(repo.skinSelection.first().paused)
        assertEquals(manual, repo.observeActiveSkin().first())
        repo.pauseSkinRules(false)
        assertEquals(skin, repo.observeActiveSkin().first())
        repo.deleteCustomSkin(skin.id)
        assertTrue(repo.skinSelection.first().targets.isEmpty())
        assertEquals(manual, repo.observeActiveSkin().first())
    }
}
