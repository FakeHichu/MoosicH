package com.moosich.player.feature.skins

import com.moosich.player.model.*

internal enum class StudioSection(val label: String) {
    LAYOUT("Layout"), PALETTE("Palette"), TYPE("Type"), CONTROLS("Controls"),
    ARTWORK("Artwork"), VISUALIZER("Visualizer");

    /** Copy values only. A reset also restores the draft's own locks and local grant. */
    fun transfer(to: SkinConfig, from: SkinConfig, reset: Boolean = false): SkinConfig = when (this) {
        LAYOUT -> to.copy(layout = from.layout, arrangement = from.arrangement,
            spacingDp = from.spacingDp, miniStyle = from.miniStyle)
        PALETTE -> PaletteRole.entries.fold(to.copy(
            colorMode = from.colorMode, blendPercent = from.blendPercent,
            lockedColors = if (reset) from.lockedColors else to.lockedColors
        )) { skin, role ->
            if (!reset && role in to.lockedColors) skin else skin.withColor(role, from.color(role))
        }
        TYPE -> to.copy(type = from.type, titleType = from.titleType, artistType = from.artistType,
            timeType = from.timeType, lyricType = from.lyricType, localFont = if (reset) from.localFont else null)
        CONTROLS -> to.copy(buttons = from.buttons, progress = from.progress,
            largeControls = from.largeControls, shortcuts = from.shortcuts.toList())
        ARTWORK -> to.copy(artworkShape = from.artworkShape, artScale = from.artScale,
            backdrop = from.backdrop, cornerRadiusDp = from.cornerRadiusDp, gradient = from.gradient,
            shadow = from.shadow, border = from.border)
        VISUALIZER -> to.copy(visualizerStyle = from.visualizerStyle, stroke = from.stroke,
            sensitivity = from.sensitivity, density = from.density, motion = from.motion)
    }
}

internal fun SkinConfig.color(role: PaletteRole): Long = when (role) {
    PaletteRole.BACKGROUND -> backgroundColor
    PaletteRole.SURFACE -> surfaceColor
    PaletteRole.PRIMARY -> primaryColor
    PaletteRole.SECONDARY -> secondaryColor
    PaletteRole.ACCENT -> accentColor
    PaletteRole.TEXT -> primaryTextColor
    PaletteRole.MUTED -> secondaryTextColor
}

internal fun SkinConfig.withColor(role: PaletteRole, value: Long) = when (role) {
    PaletteRole.BACKGROUND -> copy(backgroundColor = value)
    PaletteRole.SURFACE -> copy(surfaceColor = value)
    PaletteRole.PRIMARY -> copy(primaryColor = value)
    PaletteRole.SECONDARY -> copy(secondaryColor = value)
    PaletteRole.ACCENT -> copy(accentColor = value)
    PaletteRole.TEXT -> copy(primaryTextColor = value)
    PaletteRole.MUTED -> copy(secondaryTextColor = value)
}

internal fun SkinConfig.pin(item: Shortcut): SkinConfig = when {
    item in shortcuts -> copy(shortcuts = shortcuts - item)
    shortcuts.size < 3 -> copy(shortcuts = shortcuts + item)
    else -> this
}

internal fun SkinConfig.moveShortcut(index: Int, destination: Int): SkinConfig {
    if (index !in shortcuts.indices || destination !in shortcuts.indices) return this
    return copy(shortcuts = shortcuts.toMutableList().apply { add(destination, removeAt(index)) }.toList())
}

internal fun Enum<*>.displayName() = name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
