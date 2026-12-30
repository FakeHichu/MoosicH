package com.moosich.player.core.theme.material

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moosich.player.core.Dimensions

internal object DockGeometry {
    val margin = Dimensions.inset
    val shape = RoundedCornerShape(28.dp)
    val section = RoundedCornerShape(16.dp)
}

@Immutable
internal data class DockStyle(
    val variant: MaterialVariant = MaterialVariant.FROST,
    val decision: RenderDecision = RenderDecision(RenderTier.LITE, forceOpaque = true),
    val backing: Color = Color.Unspecified,
    val ambient: Color? = null,
    val accent: Color = Color.Unspecified
) {
    fun resolve(scheme: ColorScheme) = DockAppearance(
        variant.resolve(scheme, decision, backing, ambient), accent
    )
}

@Immutable
internal data class DockAppearance(val surface: ResolvedFrost, val accent: Color) {
    // The parent surface has already accounted for scroll, power and opacity policy.
    // A nested flat control can safely use its actual painted interior.
    fun control(emphasis: IconEmphasis) = ControlStyle(
        emphasis, RenderDecision(RenderTier.LITE, forceOpaque = false),
        backing = surface.predictedSurface, accent = accent
    )
}

@Immutable
internal data class DockDestination(
    val id: String, val label: String, val icon: ImageVector, val enabled: Boolean = true
)

@Composable
internal fun ResonanceDock(
    modifier: Modifier = Modifier,
    style: DockStyle = DockStyle(),
    shape: Shape = DockGeometry.shape,
    content: @Composable (DockAppearance) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val appearance = remember(style, scheme) { style.resolve(scheme) }
    ResonanceSurface(appearance.surface, modifier, shape) { content(appearance) }
}

/**
 * The bottom slot is measured first. Feed its padding into the scrolling content
 * or apply it to the content viewport. Insets belong to the caller and are consumed once.
 */
@Composable
internal fun ResonanceDockLayout(
    dock: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    insets: WindowInsets = WindowInsets(0),
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            Box(Modifier.fillMaxWidth().windowInsetsPadding(insets)
                .padding(start = DockGeometry.margin, end = DockGeometry.margin, bottom = Dimensions.gap),
                contentAlignment = Alignment.BottomCenter) { dock() }
        },
        content = content
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ResonanceNavigationDock(
    destinations: List<DockDestination>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    appearance: DockAppearance,
    modifier: Modifier = Modifier
) {
    if (destinations.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = Dimensions.small).selectableGroup()) {
        val fontScale = LocalDensity.current.fontScale
        val preferredWidth = 54.dp * fontScale.coerceAtLeast(1f)
        val capacity = if (maxWidth.value.isFinite()) {
            (maxWidth / preferredWidth).toInt().coerceIn(1, destinations.size)
        } else destinations.size
        val rows = (destinations.size - 1) / capacity + 1
        val columns = (destinations.size - 1) / rows + 1
        FlowRow(Modifier.fillMaxWidth(), maxItemsInEachRow = columns) {
            for (destination in destinations) key(destination.id) {
                DockTab(destination, destination.id == selectedId, appearance, Modifier.weight(1f)) {
                    onSelect(destination.id)
                }
            }
        }
    }
}

@Composable
private fun DockTab(
    destination: DockDestination, selected: Boolean, appearance: DockAppearance,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val scheme = MaterialTheme.colorScheme
    val selectedFace = remember(appearance, scheme) { appearance.control(IconEmphasis.TONAL).resolve(scheme) }
    val foreground = if (destination.enabled) appearance.surface.primaryText else appearance.surface.secondaryText
    val focus = if (focused || pressed) {
        Modifier.border(Dimensions.fine, foreground.copy(alpha = if (focused) 1f else .55f), DockGeometry.section)
    } else Modifier
    Column(modifier.sizeIn(minWidth = Dimensions.target, minHeight = Dimensions.target)
        .selectable(selected, source, indication = null, enabled = destination.enabled, role = Role.Tab) {
            if (destination.enabled) onClick()
        }.then(focus).padding(horizontal = Dimensions.fine, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(42.dp, 27.dp)
            .then(if (selected) Modifier.background(selectedFace.fill, DockGeometry.section) else Modifier),
            contentAlignment = Alignment.Center) {
            Icon(destination.icon, null, Modifier.size(22.dp),
                tint = if (selected && destination.enabled) selectedFace.icon else foreground)
        }
        Text(destination.label, style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = foreground, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
