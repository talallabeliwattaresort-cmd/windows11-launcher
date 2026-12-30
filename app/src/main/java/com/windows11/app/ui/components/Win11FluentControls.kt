package com.windows11.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.theme.LocalWin11Colors

/**
 * Genuine WinUI 3 Fluent ToggleSwitch (40dp x 20dp compact pill with crisp 12dp inner knob).
 */
@Composable
fun Win11ToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    val knobOffset by animateDpAsState(targetValue = if (checked) 20.dp else 4.dp, label = "win11_toggle")

    Box(
        modifier = modifier
            .width(40.dp)
            .height(20.dp)
            .clip(CircleShape)
            .background(if (checked) colors.accent else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (checked) colors.accent else colors.textSecondary.copy(alpha = 0.7f),
                shape = CircleShape
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = knobOffset)
                .size(12.dp)
                .clip(CircleShape)
                .background(if (checked) colors.accentText else colors.textSecondary)
        )
    }
}

/**
 * Genuine WinUI 3 Fluent Slider: sleek 4dp track + circular thumb with concentric accent dot.
 */
@Composable
fun Win11Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    fun updateFromPx(xPx: Float) {
        val f = (xPx / trackWidthPx).coerceIn(0f, 1f)
        onValueChange(valueRange.start + f * span)
    }

    Box(
        modifier = modifier
            .height(24.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                detectTapGestures { offset -> updateFromPx(offset.x) }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromPx(change.position.x)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val cy = size.height / 2f
            val trackH = 4.dp.toPx()
            val pad = 9.dp.toPx()
            val usableW = (size.width - pad * 2f).coerceAtLeast(1f)
            val activeX = pad + usableW * fraction

            // Inactive Track
            drawRoundRect(
                color = colors.textSecondary.copy(alpha = 0.35f),
                topLeft = Offset(pad, cy - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = CornerRadius(trackH / 2f)
            )
            // Active Accent Fill
            drawRoundRect(
                color = colors.accent,
                topLeft = Offset(pad, cy - trackH / 2f),
                size = Size((activeX - pad).coerceAtLeast(0f), trackH),
                cornerRadius = CornerRadius(trackH / 2f)
            )
            // Outer Thumb Ring (WinUI 3 style)
            drawCircle(
                color = if (colors.isDark) Color(0xFF454852) else Color.White,
                radius = 9.dp.toPx(),
                center = Offset(activeX, cy)
            )
            drawCircle(
                color = if (colors.isDark) Color(0x38FFFFFF) else Color(0x28000000),
                radius = 9.dp.toPx(),
                center = Offset(activeX, cy),
                style = Stroke(width = 1.dp.toPx())
            )
            // Concentric Accent Inner Dot
            drawCircle(
                color = colors.accent,
                radius = 5.dp.toPx(),
                center = Offset(activeX, cy)
            )
        }
    }
}

/**
 * Genuine WinUI 3 Fluent Button (crisp 5dp radius, subtle bottom highlight).
 */
@Composable
fun Win11FluentButton(
    text: String,
    accent: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (accent) colors.accent else colors.surfaceCard)
            .border(
                width = 1.dp,
                color = if (accent) colors.accent else colors.divider,
                shape = RoundedCornerShape(5.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (accent) colors.accentText else colors.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ============== RAZOR-SHARP SEGOE FLUENT GLYPHS (1.25dp strokes) ==============

@Composable
fun Win11MinimizeGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(11.dp)) {
        val y = size.height * 0.52f
        drawLine(tint, Offset(0.5f, y), Offset(size.width - 0.5f, y), strokeWidth = 1.15.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun Win11MaximizeGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(10.dp)) {
        val s = 1.15.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(s / 2f, s / 2f),
            size = Size(size.width - s, size.height - s),
            cornerRadius = CornerRadius(1.2.dp.toPx()),
            style = Stroke(width = s)
        )
    }
}

@Composable
fun Win11RestoreGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(11.dp)) {
        val s = 1.1.dp.toPx()
        val frontW = size.width * 0.74f
        val frontH = size.height * 0.74f
        // Front box
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.5f, size.height - frontH),
            size = Size(frontW, frontH),
            cornerRadius = CornerRadius(1.dp.toPx()),
            style = Stroke(width = s)
        )
        // Back L-frame
        val backPath = Path().apply {
            moveTo(size.width * 0.28f, size.height - frontH)
            lineTo(size.width * 0.28f, 0.5f)
            lineTo(size.width - 0.5f, 0.5f)
            lineTo(size.width - 0.5f, frontH)
            lineTo(frontW, frontH)
        }
        drawPath(backPath, color = tint, style = Stroke(width = s, join = StrokeJoin.Round))
    }
}

@Composable
fun Win11CloseGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(10.dp)) {
        val s = 1.2.dp.toPx()
        drawLine(tint, Offset(0.5f, 0.5f), Offset(size.width - 0.5f, size.height - 0.5f), strokeWidth = s, cap = StrokeCap.Round)
        drawLine(tint, Offset(size.width - 0.5f, 0.5f), Offset(0.5f, size.height - 0.5f), strokeWidth = s, cap = StrokeCap.Round)
    }
}

/**
 * Iconic Windows 11 Task View icon: two overlapping rounded Fluent panes.
 */
@Composable
fun Win11TaskViewGlyph(isDark: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val backColor = if (isDark) Color(0xFF9EA6B5) else Color(0xFF5A6373)
        val frontColor = if (isDark) Color(0xFFF3F6FA) else Color(0xFF1F242D)
        // Back rounded rectangle
        drawRoundRect(
            color = backColor,
            topLeft = Offset(size.width * 0.10f, size.height * 0.12f),
            size = Size(size.width * 0.58f, size.height * 0.56f),
            cornerRadius = CornerRadius(2.5.dp.toPx())
        )
        // Front overlapping rounded rectangle
        drawRoundRect(
            color = frontColor,
            topLeft = Offset(size.width * 0.34f, size.height * 0.32f),
            size = Size(size.width * 0.58f, size.height * 0.56f),
            cornerRadius = CornerRadius(2.5.dp.toPx())
        )
    }
}

/**
 * Authentic Windows 11 Horizontal Battery System Tray Icon (no Android vertical icon or % clutter).
 */
@Composable
fun Win11BatteryHorizontalGlyph(
    percent: Int,
    isCharging: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(width = 20.dp, height = 11.dp)) {
        val stroke = 1.15.dp.toPx()
        val bodyW = size.width - 2.5.dp.toPx()
        val bodyH = size.height
        val fillColor = when {
            isCharging -> Color(0xFF6CCB5F)
            percent <= 15 -> Color(0xFFFF6B6B)
            else -> tint
        }

        // Battery outline
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(bodyW - stroke, bodyH - stroke),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(width = stroke)
        )
        // Right positive nub
        drawRoundRect(
            color = tint.copy(alpha = 0.85f),
            topLeft = Offset(bodyW + 0.5.dp.toPx(), bodyH * 0.28f),
            size = Size(1.6.dp.toPx(), bodyH * 0.44f),
            cornerRadius = CornerRadius(0.8.dp.toPx())
        )
        // Charge level bar
        val pad = 2.2.dp.toPx()
        val innerMaxW = (bodyW - pad * 2f).coerceAtLeast(1f)
        val levelW = innerMaxW * (percent.coerceIn(0, 100) / 100f)
        if (levelW > 0.5f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(pad, pad),
                size = Size(levelW, bodyH - pad * 2f),
                cornerRadius = CornerRadius(1.dp.toPx())
            )
        }
    }
}

@Composable
fun Win11WifiGlyph(connected: Boolean, tint: Color, size: Dp = 15.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = 1.25.dp.toPx()
        val alpha = if (connected) 1f else 0.4f
        val c = tint.copy(alpha = alpha)
        val cx = size.toPx() / 2f
        val cy = size.toPx() * 0.82f

        // Dot
        drawCircle(c, radius = 1.15.dp.toPx(), center = Offset(cx, cy))
        // 3 concentric Wi-Fi arcs
        listOf(0.30f, 0.52f, 0.74f).forEach { rFrac ->
            val r = size.toPx() * rFrac
            drawArc(
                color = c,
                startAngle = -132f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(cx - r, cy - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun Win11VolumeGlyph(volumePercent: Int, tint: Color, size: Dp = 15.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = 1.2.dp.toPx()
        // Speaker cone
        val cone = Path().apply {
            moveTo(w * 0.08f, h * 0.36f)
            lineTo(w * 0.30f, h * 0.36f)
            lineTo(w * 0.52f, h * 0.16f)
            lineTo(w * 0.52f, h * 0.84f)
            lineTo(w * 0.30f, h * 0.64f)
            lineTo(w * 0.08f, h * 0.64f)
            close()
        }
        drawPath(cone, color = tint, style = Stroke(width = s, join = StrokeJoin.Round))

        if (volumePercent == 0) {
            drawLine(tint, Offset(w * 0.66f, h * 0.35f), Offset(w * 0.92f, h * 0.65f), strokeWidth = s, cap = StrokeCap.Round)
            drawLine(tint, Offset(w * 0.92f, h * 0.35f), Offset(w * 0.66f, h * 0.65f), strokeWidth = s, cap = StrokeCap.Round)
        } else {
            val waves = if (volumePercent > 50) listOf(0.24f, 0.40f) else listOf(0.24f)
            waves.forEach { rf ->
                val r = w * rf
                drawArc(
                    color = tint,
                    startAngle = -42f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(w * 0.50f - r * 0.6f, h * 0.50f - r),
                    size = Size(r * 1.8f, r * 2f),
                    style = Stroke(width = s, cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * Pure in-window Windows 11 Fluent Context Menu rendered inside Compose root (NO Android PopupWindow).
 * Never triggers Android status bar or navigation bar flashes when right-clicking with a Bluetooth mouse!
 */
@Composable
fun Win11ContextMenuOverlay(
    request: com.windows11.app.model.Win11MenuRequest,
    workspaceWidthDp: Float,
    workspaceHeightDp: Float,
    onDismiss: () -> Unit
) {
    val colors = LocalWin11Colors.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val menuWidthDp = 236f
    val estHeightDp = request.entries.sumOf { if (it.isDivider) 9L else 32L }.toFloat() + 14f

    val clampedX = request.xDp.coerceIn(8f, (workspaceWidthDp - menuWidthDp - 8f).coerceAtLeast(8f))
    val clampedY = request.yDp.coerceIn(8f, (workspaceHeightDp - estHeightDp - 8f).coerceAtLeast(8f))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(workspaceHeightDp.dp)
            .clickable(
                indication = null,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            ) { onDismiss() }
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier
                .offset {
                    androidx.compose.ui.unit.IntOffset(
                        with(density) { clampedX.dp.roundToPx() },
                        with(density) { clampedY.dp.roundToPx() }
                    )
                }
                .width(menuWidthDp.dp),
            shape = RoundedCornerShape(8.dp),
            color = colors.flyoutBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.flyoutBorder),
            shadowElevation = 20.dp
        ) {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp)
            ) {
                request.entries.forEach { entry ->
                    if (entry.isDivider) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp, horizontal = 6.dp)
                                .height(1.dp)
                                .background(colors.divider)
                        )
                    } else {
                        var hovered by remember { androidx.compose.runtime.mutableStateOf(false) }
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (hovered) colors.surfaceHover else Color.Transparent)
                                .pointerInput(entry.label) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            if (ev.type == androidx.compose.ui.input.pointer.PointerEventType.Enter) hovered = true
                                            else if (ev.type == androidx.compose.ui.input.pointer.PointerEventType.Exit) hovered = false
                                        }
                                    }
                                }
                                .clickable {
                                    onDismiss()
                                    entry.onClick()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = entry.label,
                                color = if (entry.destructive) Color(0xFFFF6B6B) else colors.textPrimary,
                                fontSize = 12.sp
                            )
                            if (entry.shortcut != null) {
                                Text(
                                    text = entry.shortcut,
                                    color = colors.textSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

