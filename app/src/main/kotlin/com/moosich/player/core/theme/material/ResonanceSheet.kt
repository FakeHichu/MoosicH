package com.moosich.player.core.theme.material

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.SecureFlagPolicy
import com.moosich.player.core.Dimensions
import com.moosich.player.core.theme.adjust
import com.moosich.player.core.theme.contrast
import com.moosich.player.core.theme.ink
import kotlinx.coroutines.launch

internal enum class SheetPresentation { COMPACT, EXPANDABLE, EXPANDED }

internal object SheetGeometry {
    val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    val side = 20.dp
    val maxWidth = 640.dp
    val scrim = Color.Black.copy(alpha = .48f)
}

@Immutable
internal data class SheetLabels(val pane: String, val close: String)

@Immutable
internal data class SheetStyle(
    val variant: MaterialVariant = MaterialVariant.FROST,
    val decision: RenderDecision = RenderDecision(RenderTier.LITE, forceOpaque = true),
    val backing: Color = Color.Unspecified,
    val ambient: Color? = null
) {
    fun resolve(scheme: ColorScheme) = variant.resolve(scheme, decision, backing, ambient)

    // The native scrim and moving sheet can change the visible backing during transitions.
    fun forModal() = copy(decision = decision.copy(forceOpaque = true), backing = Color.Unspecified, ambient = null)
}

/**
 * Visibility and dismissal eligibility belong to the caller. A delivered request
 * ends this window instance. Set visible to false before presenting it again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ResonanceSheet(
    visible: Boolean,
    labels: SheetLabels,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    presentation: SheetPresentation = SheetPresentation.COMPACT,
    style: SheetStyle = SheetStyle(),
    canDismiss: Boolean = true,
    showHandle: Boolean = true,
    windowInsets: WindowInsets = WindowInsets.safeDrawing,
    header: (@Composable (ResolvedFrost) -> Unit)? = null,
    footer: (@Composable (ResolvedFrost) -> Unit)? = null,
    body: @Composable (ResolvedFrost) -> Unit
) {
    if (!visible) return
    var delivered by remember { mutableStateOf(false) }
    if (delivered) return

    val eligible by rememberUpdatedState(canDismiss)
    val dismiss by rememberUpdatedState(onDismissRequest)
    val confirm = remember { { value: SheetValue -> value != SheetValue.Hidden || eligible } }
    val scope = rememberCoroutineScope()
    val state = key(presentation == SheetPresentation.EXPANDABLE) {
        rememberModalBottomSheetState(
            skipPartiallyExpanded = presentation != SheetPresentation.EXPANDABLE,
            confirmValueChange = confirm
        )
    }
    val close = {
        if (eligible && !delivered) {
            delivered = true
            dismiss()
        }
    }

    val expansion = if (state.hasPartiallyExpandedState) {
        Modifier.semantics {
            if (state.currentValue == SheetValue.PartiallyExpanded) expand {
                scope.launch { state.expand() }
                true
            } else if (state.currentValue == SheetValue.Expanded) collapse {
                scope.launch { state.partialExpand() }
                true
            }
        }
    } else Modifier

    key(state) {
        ModalBottomSheet(
            onDismissRequest = {
                if (!delivered) {
                    // 1.2.1 Back may notify after a vetoed hide attempt. Re-anchor if editing
                    // is still protected, and report only a completed hide otherwise.
                    if (!eligible) scope.launch {
                        if (state.currentValue == SheetValue.Expanded) state.expand() else state.show()
                    } else if (state.currentValue == SheetValue.Hidden && state.targetValue == SheetValue.Hidden) {
                        close()
                    }
                }
            },
            modifier = modifier,
            sheetState = state,
            sheetMaxWidth = SheetGeometry.maxWidth,
            shape = SheetGeometry.shape,
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            scrimColor = SheetGeometry.scrim,
            windowInsets = windowInsets,
            properties = ModalBottomSheetProperties(SecureFlagPolicy.Inherit, isFocusable = true,
                shouldDismissOnBackPress = true),
            dragHandle = null
        ) {
            ResonanceSheetContent(labels, close, expansion, presentation, style.forModal(), canDismiss,
                showHandle, header, footer, body)
        }
    }
}

/** The body slot receives a finite height and owns its one scrolling container, if needed. */
@Composable
internal fun ResonanceSheetContent(
    labels: SheetLabels,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    presentation: SheetPresentation = SheetPresentation.COMPACT,
    style: SheetStyle = SheetStyle(),
    canClose: Boolean = true,
    showHandle: Boolean = true,
    header: (@Composable (ResolvedFrost) -> Unit)? = null,
    footer: (@Composable (ResolvedFrost) -> Unit)? = null,
    body: @Composable (ResolvedFrost) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val surface = remember(style, scheme) { style.resolve(scheme) }
    val height = when (presentation) {
        SheetPresentation.COMPACT -> Modifier
        SheetPresentation.EXPANDABLE -> Modifier.fillMaxHeight(.79f)
        SheetPresentation.EXPANDED -> Modifier.fillMaxHeight(.94f)
    }
    ResonanceSurface(surface, modifier.widthIn(max = SheetGeometry.maxWidth).fillMaxWidth().then(height)
        .semantics { paneTitle = labels.pane }, SheetGeometry.shape) {
        Column(Modifier.fillMaxWidth().padding(horizontal = SheetGeometry.side).padding(bottom = 12.dp)) {
            if (showHandle) {
                Spacer(Modifier.align(Alignment.CenterHorizontally).padding(top = 11.dp, bottom = 4.dp)
                    .size(36.dp, 4.dp).background(surface.secondaryText.copy(alpha = .40f), RoundedCornerShape(50)))
            }
            Row(Modifier.fillMaxWidth().padding(vertical = Dimensions.small),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { header?.invoke(surface) }
                ResonanceIconButton(Icons.Rounded.Close, labels.close, onClose,
                    enabled = canClose, style = surface.sheetControl(IconEmphasis.GHOST), size = IconButtonSize.COMPACT)
            }
            Box(Modifier.weight(1f, fill = false).fillMaxWidth()) { body(surface) }
            if (footer != null) {
                Column(Modifier.fillMaxWidth().padding(top = Dimensions.gap)) { footer(surface) }
            }
        }
    }
}

internal fun ResolvedFrost.sheetControl(emphasis: IconEmphasis, accent: Color = Color.Unspecified) =
    ControlStyle(emphasis, RenderDecision(RenderTier.LITE, forceOpaque = false),
        backing = predictedSurface, accent = accent)

@Composable
internal fun ResonanceSheetTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun ResonanceSheetAction(
    label: String, icon: ImageVector, surface: ResolvedFrost, onClick: () -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true, destructive: Boolean = false
) {
    val background = surface.predictedSurface
    val pigment = if (destructive) MaterialTheme.colorScheme.error else surface.primaryText
    val color = remember(pigment, surface, enabled) {
        val candidate = if (enabled) pigment else surface.secondaryText
        adjust(candidate, background.ink()) { contrast(it, background) >= 4.5f }
    }
    Row(modifier.fillMaxWidth().heightIn(min = 52.dp)
        .clickable(enabled = enabled, role = Role.Button) { if (enabled) onClick() }
        .padding(horizontal = Dimensions.gap, vertical = Dimensions.gap),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Dimensions.inset)) {
        Icon(icon, null, Modifier.size(22.dp), tint = color)
        Text(label, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}
