package com.windows11.app.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Win11Wallpaper(
    val id: String,
    val title: String,
    val isDark: Boolean,
    val previewColors: List<Color>
) {
    BLOOM_DARK(
        "bloom_dark", "Windows 11 Bloom (Dark)", true,
        listOf(Color(0xFF040B1C), Color(0xFF0B357A), Color(0xFF2889F5))
    ),
    BLOOM_LIGHT(
        "bloom_light", "Windows 11 Bloom (Light)", false,
        listOf(Color(0xFFD9ECFF), Color(0xFF53A8FF), Color(0xFF0B5AD7))
    ),
    SUNRISE(
        "sunrise", "Sunrise", false,
        listOf(Color(0xFF1F2A56), Color(0xFFD67C86), Color(0xFFF6C28B))
    ),
    GLOW_PURPLE(
        "glow_purple", "Glow", true,
        listOf(Color(0xFF0B0A1A), Color(0xFF4A2574), Color(0xFFC153C4))
    ),
    FLOW_EMERALD(
        "flow_emerald", "Flow", true,
        listOf(Color(0xFF071B1E), Color(0xFF0D6A6E), Color(0xFF42D1B8))
    ),
    CAPTURED_MOTION(
        "captured_motion", "Captured Motion", true,
        listOf(Color(0xFF13131A), Color(0xFF59388F), Color(0xFFF0674C))
    );

    companion object {
        fun fromId(id: String): Win11Wallpaper = entries.firstOrNull { it.id == id } ?: BLOOM_DARK
    }
}

@Composable
fun Win11WallpaperView(
    wallpaper: Win11Wallpaper,
    customWallpaperUri: String?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var customBitmap by remember(customWallpaperUri) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(customWallpaperUri) {
        if (!customWallpaperUri.isNullOrBlank()) {
            customBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(customWallpaperUri)
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 1 }
                        BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        } else {
            customBitmap = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val bmp = customBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "Desktop Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Ultra-fast GPU Canvas procedural Windows 11 Bloom / Fluent wallpapers (0 MB texture bloat)
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (wallpaper) {
                    Win11Wallpaper.BLOOM_DARK -> drawBloomWallpaper(isDark = true)
                    Win11Wallpaper.BLOOM_LIGHT -> drawBloomWallpaper(isDark = false)
                    Win11Wallpaper.SUNRISE -> drawSunriseWallpaper()
                    Win11Wallpaper.GLOW_PURPLE -> drawGlowWallpaper()
                    Win11Wallpaper.FLOW_EMERALD -> drawFlowWallpaper()
                    Win11Wallpaper.CAPTURED_MOTION -> drawCapturedMotionWallpaper()
                }
            }
        }
    }
}

private fun DrawScope.drawBloomWallpaper(isDark: Boolean) {
    val w = size.width
    val h = size.height

    // Base ambient gradient
    if (isDark) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF030712), Color(0xFF07132B), Color(0xFF091B3A)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
    } else {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFE7F2FE), Color(0xFFD6E9FD), Color(0xFFC2DDFC)),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
    }

    val cx = w * 0.52f
    val cy = h * 0.53f
    val r = minOf(w, h) * 0.58f

    // Soft ambient radial glow behind Bloom petals
    drawCircle(
        brush = Brush.radialGradient(
            colors = if (isDark) {
                listOf(Color(0x881463DF), Color(0x330A3B8C), Color.Transparent)
            } else {
                listOf(Color(0x993593FF), Color(0x331667E8), Color.Transparent)
            },
            center = Offset(cx, cy),
            radius = r * 1.45f
        ),
        radius = r * 1.45f,
        center = Offset(cx, cy)
    )

    // Back-left deep petal ribbon
    val p1 = Path().apply {
        moveTo(cx - r * 0.92f, cy + r * 0.10f)
        cubicTo(cx - r * 0.85f, cy - r * 0.72f, cx - r * 0.10f, cy - r * 0.92f, cx + r * 0.28f, cy - r * 0.42f)
        cubicTo(cx + r * 0.48f, cy - r * 0.08f, cx - r * 0.12f, cy + r * 0.56f, cx - r * 0.92f, cy + r * 0.10f)
        close()
    }
    drawPath(
        path = p1,
        brush = Brush.linearGradient(
            colors = if (isDark) listOf(Color(0xFF0A2E75), Color(0xFF1766D8), Color(0xFF42A5FF))
            else listOf(Color(0xFF0B4DC7), Color(0xFF2882F5), Color(0xFF73C4FF)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r * 0.4f, cy + r * 0.5f)
        )
    )

    // Center-top luminous folded Bloom petal
    val p2 = Path().apply {
        moveTo(cx - r * 0.45f, cy - r * 0.35f)
        cubicTo(cx - r * 0.15f, cy - r * 1.05f, cx + r * 0.65f, cy - r * 0.82f, cx + r * 0.82f, cy - r * 0.12f)
        cubicTo(cx + r * 0.55f, cy + r * 0.38f, cx - r * 0.25f, cy + r * 0.22f, cx - r * 0.45f, cy - r * 0.35f)
        close()
    }
    drawPath(
        path = p2,
        brush = Brush.linearGradient(
            colors = if (isDark) listOf(Color(0xFF39A2FF), Color(0xFF1368E0), Color(0xFF072969))
            else listOf(Color(0xFF8FD6FF), Color(0xFF3495FF), Color(0xFF0C52CE)),
            start = Offset(cx - r * 0.3f, cy - r * 0.9f),
            end = Offset(cx + r * 0.8f, cy + r * 0.3f)
        )
    )

    // Right foreground silk fold
    val p3 = Path().apply {
        moveTo(cx - r * 0.18f, cy + r * 0.08f)
        cubicTo(cx + r * 0.18f, cy - r * 0.55f, cx + r * 0.98f, cy - r * 0.36f, cx + r * 0.94f, cy + r * 0.32f)
        cubicTo(cx + r * 0.62f, cy + r * 0.85f, cx - r * 0.12f, cy + r * 0.68f, cx - r * 0.18f, cy + r * 0.08f)
        close()
    }
    drawPath(
        path = p3,
        brush = Brush.linearGradient(
            colors = if (isDark) listOf(Color(0xFF66C8FF), Color(0xFF1F7AE8), Color(0xFF0B3587))
            else listOf(Color(0xFFAEE2FF), Color(0xFF3A98FF), Color(0xFF0E4EC2)),
            start = Offset(cx + r * 0.1f, cy - r * 0.3f),
            end = Offset(cx + r * 0.9f, cy + r * 0.8f)
        )
    )

    // Bottom sweeping bloom petal
    val p4 = Path().apply {
        moveTo(cx - r * 0.72f, cy + r * 0.28f)
        cubicTo(cx - r * 0.25f, cy - r * 0.12f, cx + r * 0.45f, cy + r * 0.08f, cx + r * 0.52f, cy + r * 0.62f)
        cubicTo(cx + r * 0.12f, cy + r * 0.95f, cx - r * 0.62f, cy + r * 0.78f, cx - r * 0.72f, cy + r * 0.28f)
        close()
    }
    drawPath(
        path = p4,
        brush = Brush.linearGradient(
            colors = if (isDark) listOf(Color(0xFF0A327C), Color(0xFF1A72E4), Color(0xFF5DC4FF))
            else listOf(Color(0xFF125BD4), Color(0xFF3C9BFF), Color(0xFF9EDBFF)),
            start = Offset(cx - r * 0.7f, cy + r * 0.3f),
            end = Offset(cx + r * 0.5f, cy + r * 0.7f)
        )
    )

    // Inner bright glass highlight
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x55A7E5FF), Color.Transparent),
            center = Offset(cx + r * 0.06f, cy - r * 0.06f),
            radius = r * 0.55f
        ),
        radius = r * 0.55f,
        center = Offset(cx + r * 0.06f, cy - r * 0.06f)
    )
}

private fun DrawScope.drawSunriseWallpaper() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1B2752), Color(0xFF584E82), Color(0xFFD1818D), Color(0xFFF6C48D))
        )
    )
    // Layered misty mountain silhouettes
    val m1 = Path().apply {
        moveTo(0f, h * 0.72f)
        cubicTo(w * 0.22f, h * 0.56f, w * 0.44f, h * 0.66f, w * 0.68f, h * 0.58f)
        cubicTo(w * 0.84f, h * 0.53f, w * 0.94f, h * 0.62f, w, h * 0.60f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(m1, color = Color(0xFF433862).copy(alpha = 0.75f))

    val m2 = Path().apply {
        moveTo(0f, h * 0.82f)
        cubicTo(w * 0.26f, h * 0.70f, w * 0.54f, h * 0.78f, w * 0.78f, h * 0.70f)
        lineTo(w, h * 0.75f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(m2, color = Color(0xFF211C38).copy(alpha = 0.9f))
}

private fun DrawScope.drawGlowWallpaper() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF0A0817), Color(0xFF181034), Color(0xFF0E091E))
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xCC9D4EDD), Color(0x555A189A), Color.Transparent),
            center = Offset(w * 0.38f, h * 0.46f),
            radius = minOf(w, h) * 0.65f
        ),
        radius = minOf(w, h) * 0.65f,
        center = Offset(w * 0.38f, h * 0.46f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xBBFF6EA8), Color(0x448E24AA), Color.Transparent),
            center = Offset(w * 0.65f, h * 0.56f),
            radius = minOf(w, h) * 0.55f
        ),
        radius = minOf(w, h) * 0.55f,
        center = Offset(w * 0.65f, h * 0.56f)
    )
}

private fun DrawScope.drawFlowWallpaper() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF041418), Color(0xFF0A2E36), Color(0xFF071D26))
        )
    )
    val wave1 = Path().apply {
        moveTo(-w * 0.1f, h * 0.65f)
        cubicTo(w * 0.25f, h * 0.18f, w * 0.65f, h * 0.88f, w * 1.1f, h * 0.35f)
        lineTo(w * 1.1f, h * 0.72f)
        cubicTo(w * 0.68f, h * 1.05f, w * 0.25f, h * 0.48f, -w * 0.1f, h * 0.88f)
        close()
    }
    drawPath(
        wave1,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF0D7377), Color(0xFF32E0C4), Color(0xFF1498A8))
        )
    )
}

private fun DrawScope.drawCapturedMotionWallpaper() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF12101B), Color(0xFF1E1730), Color(0xFF101322))
        )
    )
    val ribbon = Path().apply {
        moveTo(w * 0.12f, h * 0.85f)
        cubicTo(w * 0.22f, h * 0.12f, w * 0.72f, h * 0.12f, w * 0.88f, h * 0.58f)
        cubicTo(w * 0.70f, h * 0.92f, w * 0.32f, h * 0.48f, w * 0.12f, h * 0.85f)
        close()
    }
    drawPath(
        ribbon,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFF6B4A), Color(0xFFCF4B9B), Color(0xFF5D5FEF))
        )
    )
}
