package com.moosich.player.feature.skins

import com.moosich.player.model.SkinConfig

private const val HISTORY_SIZE = 32

internal data class SkinsUiState(
    val original: SkinConfig? = null,
    val draft: SkinConfig? = null,
    val undo: List<SkinConfig> = emptyList(),
    val redo: List<SkinConfig> = emptyList(),
    val gesture: String? = null,
    val message: String? = null,
    val busy: Boolean = false
) {
    fun change(next: SkinConfig, group: String? = null): SkinsUiState {
        val current = draft ?: return this
        if (current == next) return this
        val continuing = group != null && group == gesture
        return copy(
            draft = next, gesture = group, redo = emptyList(),
            undo = if (continuing) undo else undo.takeLast(HISTORY_SIZE - 1) + current
        )
    }

    fun previous(): SkinsUiState {
        val current = draft ?: return this
        return copy(draft = undo.lastOrNull() ?: return this, undo = undo.dropLast(1),
            redo = redo + current, gesture = null)
    }

    fun next(): SkinsUiState {
        val current = draft ?: return this
        return copy(draft = redo.lastOrNull() ?: return this, redo = redo.dropLast(1),
            undo = undo + current, gesture = null)
    }

    fun reset(section: StudioSection?): SkinsUiState {
        val source = original ?: return this
        val current = draft ?: return this
        return change(section?.transfer(current, source, reset = true) ?: source)
    }
}
