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
        ),
        SkinConfig(
            "studio_velvet-hour", "Velvet Hour", 0xFFFFE4E7, 0xFFF6D2DB, 0xFF921643, 0xFF320C22, 0xFF73334E,
            0f, ArtworkShape.SQUARE, VisualizerStyle.WAVE, true, PlayerLayout.IMMERSIVE,
            0xFF7A1339, 0xFF56305D, SkinType.SERIF, ButtonStyle.ROUND, ProgressStyle.LINE,
            motion = true, gradient = false, spacingDp = 16, border = false, shadow = false
        ),
        SkinConfig(
            "studio_blueprint", "Blueprint", 0xFF1534A1, 0xFF213FA8, 0xFFFDEC76, 0xFFFFFFF5, 0xFFCADAFF,
            0f, ArtworkShape.SQUARE, VisualizerStyle.NONE, true, PlayerLayout.ASYMMETRIC,
            0xFFFFF4C2, 0xFFBBE9FF, SkinType.CONDENSED, ButtonStyle.KEY, ProgressStyle.SEGMENTS,
            motion = false, gradient = false, spacingDp = 16, border = true, shadow = false
        ),
        SkinConfig(
            "studio_pistachio", "Pistachio", 0xFFE6EBD4, 0xFFD1DAC1, 0xFF96330A, 0xFF142E25, 0xFF405849,
            8f, ArtworkShape.ROUNDED, VisualizerStyle.BAR, true, PlayerLayout.HARDWARE,
            0xFF15503C, 0xFF673920, SkinType.MONO, ButtonStyle.OUTLINE, ProgressStyle.NEEDLE,
            motion = true, gradient = false, spacingDp = 8, border = true, shadow = false
        ),
        SkinConfig(
            "studio_am-gold", "AM Gold", 0xFF080704, 0xFF201906, 0xFFFFBC43, 0xFFFFF2CA, 0xFFE0B971,
            6f, ArtworkShape.ROUNDED, VisualizerStyle.WAVE, true, PlayerLayout.COMPACT,
            0xFFFFD372, 0xFFFF8553, SkinType.CONDENSED, ButtonStyle.KEY, ProgressStyle.SEGMENTS,
            motion = false, gradient = false, spacingDp = 8, border = true, shadow = false
        ),
        SkinConfig(
            "studio_ultraviolet", "Ultraviolet", 0xFF090415, 0xFF211539, 0xFFDBA8FF, 0xFFFBF5FF, 0xFFC2B3EA,
            22f, ArtworkShape.CIRCLE, VisualizerStyle.BAR, true, PlayerLayout.SPECTRUM,
            0xFFAD9AFF, 0xFFFF74AB, SkinType.SANS, ButtonStyle.ROUND, ProgressStyle.LINE,
            motion = true, gradient = true, spacingDp = 16, border = false, shadow = true
        ),
        SkinConfig(
            "studio_porcelain", "Porcelain", 0xFFF9F8F6, 0xFFE4E5EC, 0xFF252E7F, 0xFF1A1D36, 0xFF525671,
            32f, ArtworkShape.CIRCLE, VisualizerStyle.NONE, true, PlayerLayout.MINIMAL,
            0xFF313C92, 0xFF7B2643, SkinType.SERIF, ButtonStyle.OUTLINE, ProgressStyle.LINE,
            motion = false, gradient = false, spacingDp = 24, border = false, shadow = false
        ),
        SkinConfig(
            "spindle", "Spindle", 0xFF180D0B, 0xFF321E19, 0xFFFF9560, 0xFFFFF4E1, 0xFFE5BDA6,
            12f, ArtworkShape.CIRCLE, VisualizerStyle.NONE, true, PlayerLayout.SPINDLE,
            titleType = SkinType.SERIF, timeType = SkinType.MONO, gradient = true, miniStyle = MiniStyle.FLOATING
        ),
        SkinConfig(
            "verse", "Verse", 0xFF180C25, 0xFF302040, 0xFFFFCF9C, 0xFFFFF8EA, 0xFFDEBFED,
            16f, ArtworkShape.ROUNDED, VisualizerStyle.NONE, true, PlayerLayout.VERSE,
            lyricType = SkinType.SERIF, backdrop = Backdrop.SOFT, miniStyle = MiniStyle.EXPANDED
        ),
        SkinConfig(
            "setlist", "Setlist", 0xFFE4ECF6, 0xFFD2DFED, 0xFF1946BD, 0xFF172336, 0xFF394D68,
            4f, ArtworkShape.SQUARE, VisualizerStyle.NONE, true, PlayerLayout.SETLIST,
            buttons = ButtonStyle.KEY, spacingDp = 8, timeType = SkinType.MONO, miniStyle = MiniStyle.COMPACT
        )
    )
}
