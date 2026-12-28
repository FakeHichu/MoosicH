package com.moosich.player.feature.skins

import com.moosich.player.model.*
import com.moosich.player.repository.SkinPresets
import org.junit.Assert.*
import org.junit.Test

class StudioStateTest {
    private val skin = SkinPresets.obsidian
    private val start = SkinsUiState(original = skin, draft = skin)

    @Test fun undoGroupsDragAndDiscardsBranchedRedo() {
        val end = start.change(skin.copy(density = 10), "density").change(skin.copy(density = 12), "density")
        assertEquals(skin, end.previous().draft)
        assertEquals(end.draft, end.previous().next().draft)
        assertTrue(end.previous().change(skin.copy(name = "Test")).redo.isEmpty())
    }

    @Test fun mixingHonorsLocksAndNeverBorrowsFileGrants() {
        val source = SkinPresets.all[1].copy(localFont = "content://private")
        val locked = skin.copy(lockedColors = setOf(PaletteRole.ACCENT))
        val mixed = StudioSection.PALETTE.transfer(locked, source)
        assertEquals(skin.accentColor, mixed.accentColor)
        assertEquals(source.backgroundColor, mixed.backgroundColor)
        assertNull(StudioSection.TYPE.transfer(locked, source).localFont)
        assertEquals(skin.copy(name = "Test"),
            start.change(mixed.copy(name = "Test")).reset(StudioSection.PALETTE).draft)
    }

    @Test fun shortcutsAreBoundedAndReorderable() {
        val pinned = Shortcut.entries.fold(skin) { draft, item -> draft.pin(item) }
        assertEquals(3, pinned.shortcuts.size)
        assertEquals(Shortcut.QUEUE, pinned.moveShortcut(0, 2).shortcuts.last())
        assertEquals(pinned, pinned.moveShortcut(-1, 1))
    }
}
