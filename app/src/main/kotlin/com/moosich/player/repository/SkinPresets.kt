package com.moosich.player.repository

import com.moosich.player.model.*

object SkinPresets {
    val obsidian = SkinConfig(
        "obsidian", "Obsidian", 0xFF000000, 0xFF171619, 0xFFC6ACFF, 0xFFFFFFFF, 0xFFB6B2BE,
        12f, ArtworkShape.ROUNDED, VisualizerStyle.WAVE, isBuiltIn = true,
        primaryColor = 0xFFD9C9FF, secondaryColor = 0xFFB8DCC8, spacingDp = 24
    )
    val all = listOf(
        obsidian,
        SkinConfig(
            "neon", "Neon Wave", 0xFF080B13, 0xFF151D2A, 0xFF68FFC2, 0xFFE1FFF3, 0xFFA8BDCC,
            2f, ArtworkShape.SQUARE, VisualizerStyle.BAR, true, PlayerLayout.COMPACT,
            0xFF68FFC2, 0xFFFF82D0, SkinType.MONO, ButtonStyle.KEY, ProgressStyle.SEGMENTS,
            spacingDp = 8, border = true
        ),
        SkinConfig(
            "aurora", "Aurora", 0xFF091626, 0xFF16324B, 0xFFB6E2FF, 0xFFF8FCFF, 0xFFBAD3E6,
            20f, ArtworkShape.ROUNDED, VisualizerStyle.WAVE, true, PlayerLayout.IMMERSIVE,
            0xFFA5E8FF, 0xFFCBBEFF, gradient = true, shadow = true
        ),
        SkinConfig(
            "retro", "Retro Deck", 0xFF211D19, 0xFF352E26, 0xFFFFAB59, 0xFFFFF1D1, 0xFFCFBDA9,
            4f, ArtworkShape.CIRCLE, VisualizerStyle.BAR, true, PlayerLayout.HARDWARE,
            0xFFFFC383, 0xFFE7D5A6, SkinType.CONDENSED, ButtonStyle.KEY, ProgressStyle.NEEDLE,
            border = true, shadow = true
        ),
        SkinConfig(
            "paper", "Paper", 0xFFFFF8E8, 0xFFF2EAD6, 0xFFA0321F, 0xFF211C17, 0xFF61554C,
            0f, ArtworkShape.SQUARE, VisualizerStyle.NONE, true, PlayerLayout.ASYMMETRIC,
            0xFF982B1D, 0xFF364C62, SkinType.SERIF, ButtonStyle.OUTLINE, motion = false, spacingDp = 24
        ),
        SkinConfig(
            "cyber", "Cyber", 0xFF090B0A, 0xFF1B201E, 0xFFE1FF57, 0xFFF7FFF4, 0xFFA9BCB0,
            0f, ArtworkShape.SQUARE, VisualizerStyle.CIRCLE, true, PlayerLayout.SPECTRUM,
            0xFFDCFE56, 0xFF6DE6FC, SkinType.MONO, ButtonStyle.OUTLINE, ProgressStyle.SEGMENTS, border = true
        )
    )
}
