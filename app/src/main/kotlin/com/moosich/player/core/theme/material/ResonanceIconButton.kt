package com.moosich.player.core.theme.material

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun ResonanceIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IconButtonStyle = IconButtonStyle(),
    size: IconButtonSize = IconButtonSize.REGULAR,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val target = modifier.clickable(interactionSource, indication = null, enabled = enabled, role = Role.Button) {
        if (enabled) onClick()
    }
    IconControl(icon, description, target, style, size, enabled, shape, interactionSource)
}

/** Use distinct glyphs for off and on. Checked state always belongs to the caller. */
@Composable
internal fun ResonanceIconToggleButton(
    uncheckedIcon: ImageVector,
    checkedIcon: ImageVector,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    style: IconButtonStyle = IconButtonStyle(),
    size: IconButtonSize = IconButtonSize.REGULAR,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val target = modifier.toggleable(checked, interactionSource, indication = null, enabled = enabled,
        role = Role.Checkbox) { if (enabled) onCheckedChange(it) }
    IconControl(if (checked) checkedIcon else uncheckedIcon, description, target, style, size, enabled, shape, interactionSource)
}

@Composable
private fun IconControl(
    icon: ImageVector, description: String, modifier: Modifier, style: IconButtonStyle,
    size: IconButtonSize, enabled: Boolean, shape: Shape, source: InteractionSource
) {
    require(description.isNotBlank())
    // Measure the full interactive square. Only the visible child clips to the outline.
    Box(modifier.semantics { contentDescription = description }.size(size.target), contentAlignment = Alignment.Center) {
        ControlFrame(Modifier.size(size.face), style, enabled, shape, source) { face ->
            // The rounded play path carries more weight on its left edge in both directions.
            val shift = if (icon === Icons.Rounded.PlayArrow) size.icon * .02f else 0.dp
            Icon(icon, null, Modifier.size(size.icon).absoluteOffset(x = shift), tint = face.icon)
        }
    }
}
