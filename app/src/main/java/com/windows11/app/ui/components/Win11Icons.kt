package com.windows11.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.windows11.app.model.BuiltInAppId

/**
 * Crisp, GPU-drawn authentic Windows 11 Fluent icons for Start button & all default Win11 apps.
 */
@Composable
fun Windows11LogoIcon(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val gap = this.size.width * 0.085f
        val pane = (this.size.width - gap) / 2f
        val cr = CornerRadius(this.size.width * 0.05f, this.size.width * 0.05f)

        // Top-Left
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF64D2FF), Color(0xFF33A6F8))),
            topLeft = Offset(0f, 0f),
            size = Size(pane, pane),
            cornerRadius = cr
        )
        // Top-Right
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF42B8FD), Color(0xFF1D8EEB))),
            topLeft = Offset(pane + gap, 0f),
            size = Size(pane, pane),
            cornerRadius = cr
        )
        // Bottom-Left
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF37AEFA), Color(0xFF147FE0))),
            topLeft = Offset(0f, pane + gap),
            size = Size(pane, pane),
            cornerRadius = cr
        )
        // Bottom-Right
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF1C8CE9), Color(0xFF0067C0))),
            topLeft = Offset(pane + gap, pane + gap),
            size = Size(pane, pane),
            cornerRadius = cr
        )
    }
}

@Composable
fun BuiltInAppIcon(
    appId: BuiltInAppId,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        when (appId) {
            BuiltInAppId.THIS_PC -> {
                // Fluent Monitor
                drawRoundRect(
                    brush = Brush.linearGradient(listOf(Color(0xFF4CC2FF), Color(0xFF0067C0))),
                    topLeft = Offset(w * 0.08f, h * 0.14f),
                    size = Size(w * 0.84f, h * 0.56f),
                    cornerRadius = CornerRadius(w * 0.08f)
                )
                drawRoundRect(
                    color = Color(0xFF0D2D5E),
                    topLeft = Offset(w * 0.14f, h * 0.20f),
                    size = Size(w * 0.72f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.04f)
                )
                // Bloom glint inside screen
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF60CDFF), Color.Transparent)),
                    radius = w * 0.22f,
                    center = Offset(w * 0.50f, h * 0.42f)
                )
                // Stand
                drawRoundRect(
                    color = Color(0xFFB5C4D6),
                    topLeft = Offset(w * 0.43f, h * 0.70f),
                    size = Size(w * 0.14f, h * 0.12f),
                    cornerRadius = CornerRadius(w * 0.02f)
                )
                drawRoundRect(
                    color = Color(0xFF8FA2B8),
                    topLeft = Offset(w * 0.28f, h * 0.81f),
                    size = Size(w * 0.44f, h * 0.07f),
                    cornerRadius = CornerRadius(w * 0.03f)
                )
            }

            BuiltInAppId.FILE_EXPLORER -> {
                // Back folder tab
                val back = Path().apply {
                    moveTo(w * 0.08f, h * 0.24f)
                    lineTo(w * 0.40f, h * 0.24f)
                    lineTo(w * 0.48f, h * 0.34f)
                    lineTo(w * 0.92f, h * 0.34f)
                    lineTo(w * 0.92f, h * 0.84f)
                    lineTo(w * 0.08f, h * 0.84f)
                    close()
                }
                drawPath(back, color = Color(0xFFD99A1E))
                // Front Fluent yellow folder body
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFDE69), Color(0xFFF3B82C))),
                    topLeft = Offset(w * 0.08f, h * 0.36f),
                    size = Size(w * 0.84f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.08f)
                )
                // Blue taskbar-holder strip (iconic Win11 Explorer clip)
                drawRoundRect(
                    color = Color(0xFF0078D4),
                    topLeft = Offset(w * 0.32f, h * 0.74f),
                    size = Size(w * 0.36f, h * 0.12f),
                    cornerRadius = CornerRadius(w * 0.04f)
                )
            }

            BuiltInAppId.EDGE -> {
                // Fluent Edge wave sphere
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF39D99B), Color(0xFF0D9BE5), Color(0xFF0A4EB3))
                    ),
                    radius = w * 0.42f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
                drawCircle(
                    color = Color(0xFF0B2447),
                    radius = w * 0.16f,
                    center = Offset(w * 0.50f, h * 0.52f)
                )
                drawArc(
                    brush = Brush.linearGradient(listOf(Color(0xFF6EF5B5), Color(0xFF2CC5F7))),
                    startAngle = -140f,
                    sweepAngle = 210f,
                    useCenter = false,
                    topLeft = Offset(w * 0.12f, h * 0.12f),
                    size = Size(w * 0.76f, h * 0.76f),
                    style = Stroke(width = w * 0.16f, cap = StrokeCap.Round)
                )
            }

            BuiltInAppId.NOTEPAD -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF4F9FF), Color(0xFFD5E9FF))),
                    topLeft = Offset(w * 0.16f, h * 0.14f),
                    size = Size(w * 0.68f, h * 0.76f),
                    cornerRadius = CornerRadius(w * 0.09f)
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF1E8AE8), Color(0xFF0F62C4))),
                    topLeft = Offset(w * 0.16f, h * 0.14f),
                    size = Size(w * 0.68f, h * 0.18f),
                    cornerRadius = CornerRadius(w * 0.09f)
                )
                // Lines
                for (i in 0..2) {
                    val y = h * (0.45f + i * 0.14f)
                    drawLine(
                        color = Color(0xFF3E8BD4),
                        start = Offset(w * 0.28f, y),
                        end = Offset(w * (if (i == 2) 0.58f else 0.72f), y),
                        strokeWidth = w * 0.06f,
                        cap = StrokeCap.Round
                    )
                }
            }

            BuiltInAppId.CALCULATOR -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF42546A), Color(0xFF283444))),
                    topLeft = Offset(w * 0.14f, h * 0.08f),
                    size = Size(w * 0.72f, h * 0.84f),
                    cornerRadius = CornerRadius(w * 0.10f)
                )
                // Display
                drawRoundRect(
                    color = Color(0xFF8CD6FF),
                    topLeft = Offset(w * 0.22f, h * 0.17f),
                    size = Size(w * 0.56f, h * 0.18f),
                    cornerRadius = CornerRadius(w * 0.05f)
                )
                // Key grid
                val cols = 3
                val rows = 3
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val isEq = r == 2 && c == 2
                        drawRoundRect(
                            color = if (isEq) Color(0xFF39A8FF) else Color(0xFFCFD8E3),
                            topLeft = Offset(w * (0.23f + c * 0.19f), h * (0.43f + r * 0.15f)),
                            size = Size(w * 0.14f, h * 0.11f),
                            cornerRadius = CornerRadius(w * 0.03f)
                        )
                    }
                }
            }

            BuiltInAppId.SETTINGS -> {
                // Fluent Gear
                val center = Offset(w * 0.5f, h * 0.5f)
                drawCircle(
                    brush = Brush.linearGradient(listOf(Color(0xFFB5C7D9), Color(0xFF6B8198))),
                    radius = w * 0.36f,
                    center = center,
                    style = Stroke(width = w * 0.18f)
                )
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val dx = kotlin.math.cos(angle).toFloat()
                    val dy = kotlin.math.sin(angle).toFloat()
                    drawLine(
                        color = Color(0xFF8FA4BA),
                        start = Offset(center.x + dx * w * 0.30f, center.y + dy * h * 0.30f),
                        end = Offset(center.x + dx * w * 0.43f, center.y + dy * h * 0.43f),
                        strokeWidth = w * 0.13f,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    brush = Brush.linearGradient(listOf(Color(0xFF60CDFF), Color(0xFF0078D4))),
                    radius = w * 0.17f,
                    center = center
                )
            }

            BuiltInAppId.TERMINAL -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF32363F), Color(0xFF191C22))),
                    topLeft = Offset(w * 0.08f, h * 0.14f),
                    size = Size(w * 0.84f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.10f)
                )
                // Top bar
                drawRoundRect(
                    color = Color(0xFF474C57),
                    topLeft = Offset(w * 0.08f, h * 0.14f),
                    size = Size(w * 0.84f, h * 0.16f),
                    cornerRadius = CornerRadius(w * 0.08f)
                )
                // Prompt >_
                val prompt = Path().apply {
                    moveTo(w * 0.24f, h * 0.46f)
                    lineTo(w * 0.40f, h * 0.56f)
                    lineTo(w * 0.24f, h * 0.66f)
                }
                drawPath(prompt, color = Color(0xFF60CDFF), style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.48f, h * 0.66f),
                    end = Offset(w * 0.70f, h * 0.66f),
                    strokeWidth = w * 0.07f,
                    cap = StrokeCap.Round
                )
            }

            BuiltInAppId.PHOTOS -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF4CC2FF), Color(0xFF1672E0))),
                    topLeft = Offset(w * 0.10f, h * 0.14f),
                    size = Size(w * 0.80f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.10f)
                )
                // Sun
                drawCircle(color = Color(0xFFFFDE69), radius = w * 0.09f, center = Offset(w * 0.68f, h * 0.34f))
                // Mountains
                val mt1 = Path().apply {
                    moveTo(w * 0.14f, h * 0.82f)
                    lineTo(w * 0.42f, h * 0.44f)
                    lineTo(w * 0.72f, h * 0.82f)
                    close()
                }
                drawPath(mt1, color = Color(0xFF144B96))
                val mt2 = Path().apply {
                    moveTo(w * 0.46f, h * 0.82f)
                    lineTo(w * 0.68f, h * 0.54f)
                    lineTo(w * 0.88f, h * 0.82f)
                    close()
                }
                drawPath(mt2, color = Color(0xFF28A4FF))
            }

            BuiltInAppId.CLOCK -> {
                val c = Offset(w * 0.5f, h * 0.5f)
                drawCircle(
                    brush = Brush.linearGradient(listOf(Color(0xFF5DC4FF), Color(0xFF0A66C2))),
                    radius = w * 0.42f,
                    center = c
                )
                drawCircle(color = Color(0xFF13253F), radius = w * 0.33f, center = c)
                drawLine(Color.White, c, Offset(w * 0.5f, h * 0.28f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                drawLine(Color(0xFF60CDFF), c, Offset(w * 0.68f, h * 0.54f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                drawCircle(Color.White, radius = w * 0.05f, center = c)
            }

            BuiltInAppId.PAINT -> {
                drawCircle(
                    brush = Brush.linearGradient(listOf(Color(0xFFFFD180), Color(0xFFFF9E40))),
                    radius = w * 0.40f,
                    center = Offset(w * 0.5f, h * 0.52f)
                )
                drawCircle(Color(0xFFE53935), radius = w * 0.08f, center = Offset(w * 0.36f, h * 0.38f))
                drawCircle(Color(0xFF1E88E5), radius = w * 0.08f, center = Offset(w * 0.56f, h * 0.34f))
                drawCircle(Color(0xFF43A047), radius = w * 0.08f, center = Offset(w * 0.68f, h * 0.50f))
                drawCircle(Color(0xFF8E24AA), radius = w * 0.08f, center = Offset(w * 0.34f, h * 0.58f))
                drawCircle(Color(0xFF202530), radius = w * 0.09f, center = Offset(w * 0.56f, h * 0.68f))
            }

            BuiltInAppId.RECYCLE_BIN -> {
                val bin = Path().apply {
                    moveTo(w * 0.22f, h * 0.24f)
                    lineTo(w * 0.78f, h * 0.24f)
                    lineTo(w * 0.70f, h * 0.86f)
                    lineTo(w * 0.30f, h * 0.86f)
                    close()
                }
                drawPath(
                    bin,
                    brush = Brush.verticalGradient(listOf(Color(0xFFDDE8F3), Color(0xFF93ADC7)))
                )
                drawRoundRect(
                    color = Color(0xFF7B96B2),
                    topLeft = Offset(w * 0.18f, h * 0.16f),
                    size = Size(w * 0.64f, h * 0.10f),
                    cornerRadius = CornerRadius(w * 0.04f)
                )
                drawCircle(Color(0xFF2E9E5B), radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.56f))
            }

            BuiltInAppId.TASK_MANAGER -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF23395B), Color(0xFF121D30))),
                    topLeft = Offset(w * 0.08f, h * 0.14f),
                    size = Size(w * 0.84f, h * 0.72f),
                    cornerRadius = CornerRadius(w * 0.10f)
                )
                val pulse = Path().apply {
                    moveTo(w * 0.16f, h * 0.56f)
                    lineTo(w * 0.34f, h * 0.56f)
                    lineTo(w * 0.44f, h * 0.32f)
                    lineTo(w * 0.56f, h * 0.70f)
                    lineTo(w * 0.66f, h * 0.46f)
                    lineTo(w * 0.84f, h * 0.46f)
                }
                drawPath(pulse, color = Color(0xFF4CC2FF), style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))
            }

            BuiltInAppId.STORE -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF5DC4FF), Color(0xFF0078D4))),
                    topLeft = Offset(w * 0.14f, h * 0.26f),
                    size = Size(w * 0.72f, h * 0.62f),
                    cornerRadius = CornerRadius(w * 0.09f)
                )
                drawArc(
                    color = Color(0xFFB5E3FF),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.32f, h * 0.10f),
                    size = Size(w * 0.36f, h * 0.30f),
                    style = Stroke(width = w * 0.07f, cap = StrokeCap.Round)
                )
                // Mini 4-pane window on bag
                val s = w * 0.11f
                val g = w * 0.03f
                val sx = w * 0.37f
                val sy = h * 0.45f
                drawRect(Color.White, Offset(sx, sy), Size(s, s))
                drawRect(Color.White, Offset(sx + s + g, sy), Size(s, s))
                drawRect(Color.White, Offset(sx, sy + s + g), Size(s, s))
                drawRect(Color.White, Offset(sx + s + g, sy + s + g), Size(s, s))
            }
        }
    }
}
