package com.moosich.player.core.theme.material

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.moosich.player.core.Dimensions
import com.moosich.player.core.theme.*

internal enum class ButtonSize(val minimum: Dp, val inset: Dp, val icon: Dp, val gap: Dp) {
    COMPACT(Dimensions.target, Dimensions.inset, 18.dp, Dimensions.gap),
    REGULAR(52.dp, 20.dp, 20.dp, Dimensions.gap),
    LARGE(60.dp, Dimensions.margin, 24.dp, 10.dp);

    val shape = RoundedCornerShape(minimum * .35f)
}

/** Supply a localized action. Loading belongs to the caller and never replaces the label. */
@Composable
internal fun ResonanceButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ControlStyle = ControlStyle(IconEmphasis.PRIMARY),
    size: ButtonSize = ButtonSize.REGULAR,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    require(label.isNotBlank())
    val active = enabled && !loading
    val target = modifier.sizeIn(minWidth = Dimensions.target, minHeight = size.minimum)
        .clickable(interactionSource, indication = null, enabled = active, role = Role.Button) {
            if (active) onClick()
        }.semantics {
            if (loading) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        }
    ControlFrame(target, style, enabled || loading, size.shape, interactionSource) { face ->
        val color = remember(face) {
            adjust(face.icon, face.interior.ink()) { contrast(it, face.interior) >= 4.5f }
        }
        val type = MaterialTheme.typography
        Row(Modifier.padding(horizontal = size.inset, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(size.gap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) ButtonIcon(leadingIcon, size, color, loading)
            Text(label, Modifier.weight(1f, fill = false), color = color, textAlign = TextAlign.Center,
                style = if (size == ButtonSize.LARGE) type.titleMedium else type.labelLarge,
                fontWeight = FontWeight.SemiBold)
            if (trailingIcon != null) ButtonIcon(trailingIcon, size, color, loading && leadingIcon == null)
        }
        // Text-only actions keep their natural width. Progress occupies the lower inset.
        if (loading && leadingIcon == null && trailingIcon == null) {
            val line = Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp)
                .width(28.dp).height(3.dp).clearAndSetSemantics {}
            if (LocalSkin.current.motion) {
                LinearProgressIndicator(line, color, color.copy(alpha = .2f))
            } else {
                Canvas(line) {
                    for (i in 1..3) drawCircle(color, this.size.height / 2, Offset(this.size.width * i / 4, center.y))
                }
            }
        }
    }
}

@Composable
private fun ButtonIcon(icon: ImageVector, size: ButtonSize, color: Color, loading: Boolean) {
    val slot = Modifier.size(size.icon)
    when {
        !loading -> Icon(icon, null, slot, tint = color)
        LocalSkin.current.motion -> CircularProgressIndicator(slot.clearAndSetSemantics {}, color, Dimensions.fine)
        else -> Icon(Icons.Rounded.HourglassEmpty, null, slot, tint = color)
    }
}
