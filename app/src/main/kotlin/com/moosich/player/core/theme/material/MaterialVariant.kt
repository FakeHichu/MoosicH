package com.moosich.player.core.theme.material

import androidx.compose.ui.graphics.Color

/**
 * Material identities are independent of skin IDs. Reuse Frost's validated
 * (opacity, ambient influence, edge intensity) fractions. Tint alpha is the
 * weight of an intrinsic pigment over the theme surface, before ambient color.
 */
internal enum class MaterialVariant(
    val defaults: Frost,
    val tint: Color = Color.Transparent,
    val edgeStart: Color = Color.White,
    val edgeEnd: Color? = null
) {
    CRYSTAL(Frost(.42f, .14f, .24f), Color(0x43A4DDED)),
    FROST(Frost()),
    OBSIDIAN(Frost(.92f, .05f, .12f), Color(0xF7090A10)),
    PEARL(Frost(.78f, .10f, .18f), Color(0xF5FFF3DC)),
    PRISM(Frost(.62f, .18f, .22f), Color(0x387559C1), Color(0xFF73FFF0), Color(0xFFFF9DDD)),
    MATTE(Frost(1f, .03f, 0f), Color(0x29838386))
}
