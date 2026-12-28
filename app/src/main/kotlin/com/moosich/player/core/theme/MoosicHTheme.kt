package com.moosich.player.core.theme

import android.graphics.Typeface
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import com.moosich.player.model.*
import com.moosich.player.repository.SkinFont
import com.moosich.player.repository.SkinPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val LocalSkin = staticCompositionLocalOf { SkinPresets.obsidian }

val SkinConfig.artShape: Shape
    get() = when (artworkShape) {
        ArtworkShape.SQUARE -> RectangleShape
        ArtworkShape.CIRCLE -> CircleShape
        ArtworkShape.ROUNDED -> RoundedCornerShape(cornerRadiusDp.dp)
    }

val SkinConfig.controlShape: Shape
    get() = if (buttons == ButtonStyle.ROUND) CircleShape else RoundedCornerShape(cornerRadiusDp.dp)

fun Color.ink(): Color = if (luminance() > .179f) Color.Black else Color.White

internal fun scheme(s: SkinConfig): ColorScheme {
    val bg = Color(s.backgroundColor)
    val surface = Color(s.surfaceColor)
    val primary = Color(s.primaryColor)
    val secondary = Color(s.secondaryColor)
    val accent = Color(s.accentColor)
    val fg = Color(s.primaryTextColor)
    val muted = Color(s.secondaryTextColor)
    fun wash(color: Color) = color.copy(alpha = .14f).compositeOver(surface)
    val base = if (bg.luminance() > .4f) lightColorScheme() else darkColorScheme()
    return base.copy(
        background = bg, onBackground = fg, surface = surface, onSurface = fg,
        surfaceVariant = wash(muted), onSurfaceVariant = muted, surfaceTint = primary,
        primary = primary, onPrimary = primary.ink(), primaryContainer = wash(primary), onPrimaryContainer = fg,
        secondary = secondary, onSecondary = secondary.ink(), secondaryContainer = wash(secondary),
        onSecondaryContainer = fg, tertiary = accent, onTertiary = accent.ink(),
        tertiaryContainer = wash(accent), onTertiaryContainer = fg,
        outline = muted, outlineVariant = muted.copy(alpha = .28f), inverseSurface = fg,
        inverseOnSurface = bg, inversePrimary = bg
    )
}

private fun typography(family: FontFamily): Typography {
    val t = Typography()
    fun TextStyle.face() = copy(fontFamily = family)
    return Typography(
        t.displayLarge.face(), t.displayMedium.face(), t.displaySmall.face(),
        t.headlineLarge.face(), t.headlineMedium.face(), t.headlineSmall.face(),
        t.titleLarge.face(), t.titleMedium.face(), t.titleSmall.face(),
        t.bodyLarge.face(), t.bodyMedium.face(), t.bodySmall.face(),
        t.labelLarge.face(), t.labelMedium.face(), t.labelSmall.face()
    )
}

@Composable
fun MoosicHTheme(skin: SkinConfig, content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val custom by key(skin.localFont) {
        produceState<FontFamily?>(null) {
            val uri = skin.localFont ?: return@produceState
            value = withContext(Dispatchers.IO) { SkinFont.load(context, uri)?.let { FontFamily(it) } }
        }
    }
    val fonts = remember(skin.type, custom) {
        typography(custom ?: if (skin.localFont != null) FontFamily.Default else requireNotNull(skinFont(skin.type)))
    }
    val shapes = remember(skin.cornerRadiusDp) {
        val corner = RoundedCornerShape(skin.cornerRadiusDp.dp)
        Shapes(corner, corner, corner, corner, corner)
    }
    CompositionLocalProvider(LocalSkin provides skin) {
        MaterialTheme(remember(skin) { scheme(skin) }, shapes, fonts, content)
    }
}

private val condensed by lazy { FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL)) }

fun skinFont(type: SkinType?): FontFamily? = when (type) {
    null -> null
    SkinType.MONO -> FontFamily.Monospace
    SkinType.SERIF -> FontFamily.Serif
    SkinType.SANS -> FontFamily.SansSerif
    SkinType.CONDENSED -> condensed
}
