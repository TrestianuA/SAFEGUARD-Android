package com.safeguard.android

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Permanent FoniWise interaction standard: keep the original layout, palette,
// semantics and native ripple. Observe touch without consuming gestures.
// Confirmed clicks keep the full outline for 150 ms before dispatching once.
// Scroll cancellation does not dispatch a click; focus/selection remain persistent.
internal val FoniWiseNeonColor = Color(0xFFB5F52C)
internal val FoniWiseNeonWidth = 4.dp
internal const val FONIWISE_NEON_HOLD_MS = 150L

internal fun foniWiseNeonHighlighted(
    enabled: Boolean, active: Boolean, pressed: Boolean, focused: Boolean,
    touching: Boolean, pending: Boolean
): Boolean = enabled && (active || pressed || focused || touching || pending)

private class NeonFeedback {
    var touching by mutableStateOf(false)
    var pending by mutableStateOf(false)
}

private data class NeonControl(
    val source: MutableInteractionSource,
    val feedback: NeonFeedback,
    val modifier: Modifier,
    val onClick: () -> Unit
)

@Composable
private fun rememberNeonControl(
    modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit
): NeonControl {
    val source = remember { MutableInteractionSource() }
    val feedback = remember { NeonFeedback() }
    val scope = rememberCoroutineScope()
    val currentClick by rememberUpdatedState(onClick)
    val currentEnabled by rememberUpdatedState(enabled)
    val observed = modifier.pointerInput(enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            feedback.touching = true
            try {
                // Passive observation only. The native clickable decides whether
                // a tap was accepted, including scroll and gesture cancellation.
                waitForUpOrCancellation(pass = PointerEventPass.Main)
            } finally {
                feedback.touching = false
            }
        }
    }
    val confirmedClick: () -> Unit = {
        if (currentEnabled && !feedback.pending) {
            feedback.pending = true
            scope.launch {
                try {
                    // Give Compose a frame before starting the visible hold.
                    withFrameNanos { }
                    delay(FONIWISE_NEON_HOLD_MS)
                    if (currentEnabled) currentClick()
                } finally {
                    feedback.pending = false
                }
            }
        }
    }
    return NeonControl(source, feedback, observed, confirmedClick)
}

@Composable
private fun interactionBorder(
    control: NeonControl,
    base: BorderStroke?,
    active: Boolean = false,
    enabled: Boolean = true
): BorderStroke? {
    val pressed by control.source.collectIsPressedAsState()
    val focused by control.source.collectIsFocusedAsState()
    val highlighted = foniWiseNeonHighlighted(enabled, active, pressed, focused,
        control.feedback.touching, control.feedback.pending)
    val progress by animateFloatAsState(
        targetValue = if (highlighted) 1f else 0f,
        animationSpec = if (highlighted || !enabled) snap() else tween(durationMillis = 150),
        label = "FoniWise neon outline"
    )
    if (!enabled) return base
    if (highlighted || progress >= 1f) return BorderStroke(FoniWiseNeonWidth, FoniWiseNeonColor)
    if (progress <= 0f) return base
    val baseColor = (base?.brush as? SolidColor)?.value ?: Color.Transparent
    val baseWidth = base?.width?.value ?: 0f
    return BorderStroke(
        (baseWidth + (FoniWiseNeonWidth.value - baseWidth) * progress).dp,
        lerp(baseColor, FoniWiseNeonColor, progress)
    )
}

@Composable
internal fun FoniWiseNeonCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    border: BorderStroke? = null,
    active: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val control = rememberNeonControl(modifier, onClick = onClick)
    Card(onClick = control.onClick, modifier = control.modifier, shape = shape, colors = colors,
        border = interactionBorder(control, border, active), interactionSource = control.source, content = content)
}

@Composable
internal fun FoniWiseNeonSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    border: BorderStroke? = null,
    active: Boolean = false,
    content: @Composable () -> Unit
) {
    val control = rememberNeonControl(modifier, onClick = onClick)
    Surface(onClick = control.onClick, modifier = control.modifier, shape = shape, color = color,
        contentColor = contentColor, border = interactionBorder(control, border, active),
        interactionSource = control.source, content = content)
}

@Composable
internal fun FoniWiseNeonButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit
) {
    val control = rememberNeonControl(modifier, enabled, onClick)
    Button(onClick = control.onClick, modifier = control.modifier, enabled = enabled, colors = colors,
        border = interactionBorder(control, null, enabled = enabled),
        interactionSource = control.source, content = content)
}

@Composable
internal fun FoniWiseNeonOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val control = rememberNeonControl(modifier, enabled, onClick)
    OutlinedButton(onClick = control.onClick, modifier = control.modifier, enabled = enabled,
        border = interactionBorder(control, ButtonDefaults.outlinedButtonBorder(enabled), active, enabled),
        interactionSource = control.source, content = content)
}

@Composable
internal fun FoniWiseNeonTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val control = rememberNeonControl(modifier, onClick = onClick)
    TextButton(onClick = control.onClick, modifier = control.modifier, contentPadding = contentPadding,
        border = interactionBorder(control, null), interactionSource = control.source, content = content)
}

@Composable
internal fun FoniWiseNeonFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors()
) {
    val control = rememberNeonControl(modifier, onClick = onClick)
    FilterChip(selected = selected, onClick = control.onClick, label = label, modifier = control.modifier,
        colors = colors, border = interactionBorder(control,
            FilterChipDefaults.filterChipBorder(enabled = true, selected = selected), selected),
        interactionSource = control.source)
}

@Composable
internal fun FoniWiseNeonIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val control = rememberNeonControl(modifier, onClick = onClick)
    val outline = interactionBorder(control, null)
    IconButton(onClick = control.onClick,
        modifier = if (outline == null) control.modifier else control.modifier.border(outline, CircleShape),
        interactionSource = control.source, content = content)
}
