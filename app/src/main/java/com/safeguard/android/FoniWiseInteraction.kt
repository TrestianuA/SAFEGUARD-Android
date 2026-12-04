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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader.TileMode
import kotlin.math.ceil
import kotlin.math.sqrt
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
internal val FoniWiseFocusColor = Color(0xFF064D2B)
internal val FoniWiseFocusWidth = 2.dp

/** Only input focus on low-contrast surfaces receives the additional inner line.
 * Touch, press and confirmed-click feedback retain the original neon-only border.
 */
internal fun foniWiseNeedsSecondaryFocus(
    enabled: Boolean, focused: Boolean, pressed: Boolean, touching: Boolean,
    pending: Boolean, background: Color
): Boolean {
    if (!enabled || !focused || pressed || touching || pending) return false
    val opaque = if (background == Color.Unspecified) Color.White else background.compositeOver(Color.White)
    val a = FoniWiseNeonColor.luminance()
    val b = opaque.luminance()
    return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f) < 3f
}

/**
 * Use the native border's actual drawing bounds, including the native component's
 * shape. This avoids changing layout or drawing a ring around the larger touch target.
 * The shader is cached by ShaderBrush for its size and used only during input focus.
 * Large surfaces use a bounded raster; no image is stored or transmitted.
 */
private class FocusRingBrush(
    private val shape: Shape,
    private val density: Density,
    private val direction: LayoutDirection
) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val width = size.width.coerceAtLeast(1f)
        val height = size.height.coerceAtLeast(1f)
        val scale = minOf(1f, 2048f / maxOf(width, height), sqrt(1_000_000f / (width * height)))
        val w = ceil(width * scale).toInt().coerceAtLeast(1)
        val h = ceil(height * scale).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val nativeCanvas = android.graphics.Canvas(bitmap)
        nativeCanvas.scale(w / width, h / height)
        val actualSize = Size(width, height)
        val outline = shape.createOutline(actualSize, direction, density)
        CanvasDrawScope().draw(density, direction, Canvas(nativeCanvas), actualSize) {
            drawRect(FoniWiseFocusColor)
            // A centered 8 dp stroke leaves exactly the outer 4 dp neon inside
            // the outline; the native 6 dp border masks the inner dark 2 dp.
            drawOutline(outline, color = FoniWiseNeonColor,
                style = Stroke(width = 2f * FoniWiseNeonWidth.toPx()))
        }
        return BitmapShader(bitmap, TileMode.CLAMP, TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setScale(width / w, height / h) })
        }
    }
}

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
    shape: Shape,
    background: Color,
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
    if (foniWiseNeedsSecondaryFocus(enabled, focused, pressed, control.feedback.touching,
            control.feedback.pending, background)) {
        val density = LocalDensity.current
        val direction = LocalLayoutDirection.current
        val brush = remember(shape, density, direction) { FocusRingBrush(shape, density, direction) }
        return BorderStroke(FoniWiseNeonWidth + FoniWiseFocusWidth, brush)
    }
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
        border = interactionBorder(control, border, shape, colors.containerColor, active), interactionSource = control.source, content = content)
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
        contentColor = contentColor, border = interactionBorder(control, border, shape, color, active),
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
    val shape = ButtonDefaults.shape
    Button(onClick = control.onClick, modifier = control.modifier, enabled = enabled, colors = colors, shape = shape,
        border = interactionBorder(control, null, shape, colors.containerColor, enabled = enabled),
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
    val shape = ButtonDefaults.shape
    OutlinedButton(onClick = control.onClick, modifier = control.modifier, enabled = enabled, shape = shape,
        border = interactionBorder(control, ButtonDefaults.outlinedButtonBorder(enabled), shape, Color.White, active, enabled),
        interactionSource = control.source, content = content)
}

@Composable
internal fun FoniWiseNeonTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    focusBackground: Color = Color.White,
    content: @Composable RowScope.() -> Unit
) {
    val control = rememberNeonControl(modifier, onClick = onClick)
    val shape = ButtonDefaults.shape
    TextButton(onClick = control.onClick, modifier = control.modifier, contentPadding = contentPadding, shape = shape,
        border = interactionBorder(control, null, shape, focusBackground), interactionSource = control.source, content = content)
}

@Composable
internal fun FoniWiseNeonFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
    focusBackground: Color = Color.White,
    selectedFocusBackground: Color = MaterialTheme.colorScheme.secondaryContainer
) {
    val control = rememberNeonControl(modifier, onClick = onClick)
    val shape = FilterChipDefaults.shape
    // Material3 1.3.x exposes the colors through its factory, not getters.
    val background = if (selected) selectedFocusBackground else focusBackground
    FilterChip(selected = selected, onClick = control.onClick, label = label, modifier = control.modifier,
        colors = colors, shape = shape, border = interactionBorder(control,
            FilterChipDefaults.filterChipBorder(enabled = true, selected = selected), shape, background, selected),
        interactionSource = control.source)
}

@Composable
internal fun FoniWiseNeonIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    focusBackground: Color = Color.White,
    content: @Composable () -> Unit
) {
    val control = rememberNeonControl(modifier, onClick = onClick)
    val outline = interactionBorder(control, null, CircleShape, focusBackground)
    IconButton(onClick = control.onClick,
        modifier = if (outline == null) control.modifier else control.modifier.border(outline, CircleShape),
        interactionSource = control.source, content = content)
}
