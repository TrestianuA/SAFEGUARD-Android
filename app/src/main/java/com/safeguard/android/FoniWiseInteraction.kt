package com.safeguard.android

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

// Permanent FoniWise interaction standard: keep the original layout, palette,
// semantics and native ripple. Show the outline as soon as pressed (no click
// delay), retain it on selection / focus, then fade back over 150 ms.
internal val FoniWiseNeonColor = Color(0xFFB5F52C)
internal val FoniWiseNeonWidth = 4.dp

@Composable
private fun interactionBorder(
    source: MutableInteractionSource,
    base: BorderStroke?,
    active: Boolean = false,
    enabled: Boolean = true
): BorderStroke? {
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val highlighted = enabled && (active || pressed || focused)
    val progress by animateFloatAsState(
        targetValue = if (highlighted) 1f else 0f,
        animationSpec = if (highlighted || !enabled) snap() else tween(durationMillis = 150),
        label = "FoniWise neon outline"
    )
    if (!enabled || progress <= 0f) return base
    if (progress >= 1f) return BorderStroke(FoniWiseNeonWidth, FoniWiseNeonColor)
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
    val source = remember { MutableInteractionSource() }
    Card(onClick = onClick, modifier = modifier, shape = shape, colors = colors,
        border = interactionBorder(source, border, active), interactionSource = source, content = content)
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
    val source = remember { MutableInteractionSource() }
    Surface(onClick = onClick, modifier = modifier, shape = shape, color = color,
        contentColor = contentColor, border = interactionBorder(source, border, active),
        interactionSource = source, content = content)
}

@Composable
internal fun FoniWiseNeonButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    Button(onClick = onClick, modifier = modifier, enabled = enabled, colors = colors,
        border = interactionBorder(source, null, enabled = enabled),
        interactionSource = source, content = content)
}

@Composable
internal fun FoniWiseNeonOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    OutlinedButton(onClick = onClick, modifier = modifier, enabled = enabled,
        border = interactionBorder(source, ButtonDefaults.outlinedButtonBorder(enabled), active, enabled),
        interactionSource = source, content = content)
}

@Composable
internal fun FoniWiseNeonTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    TextButton(onClick = onClick, modifier = modifier, contentPadding = contentPadding,
        border = interactionBorder(source, null), interactionSource = source, content = content)
}

@Composable
internal fun FoniWiseNeonFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors()
) {
    val source = remember { MutableInteractionSource() }
    FilterChip(selected = selected, onClick = onClick, label = label, modifier = modifier,
        colors = colors, border = interactionBorder(source,
            FilterChipDefaults.filterChipBorder(enabled = true, selected = selected), selected),
        interactionSource = source)
}

@Composable
internal fun FoniWiseNeonIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val outline = interactionBorder(source, null)
    IconButton(onClick = onClick,
        modifier = if (outline == null) modifier else modifier.border(outline, CircleShape),
        interactionSource = source, content = content)
}
