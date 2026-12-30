package com.windows11.app.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.DrawableRes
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.windows11.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class Win11Wallpaper(
    val id: String,
    val title: String,
    val isDark: Boolean,
    @DrawableRes val drawableRes: Int
) {
    BLOOM_DARK("bloom_dark", "Windows 11 Bloom (Dark)", true, R.drawable.win11_wp_bloom_dark),
    BLOOM_LIGHT("bloom_light", "Windows 11 Bloom (Light)", false, R.drawable.win11_wp_bloom_light),
    GLOW_PURPLE("glow_purple", "Glow", true, R.drawable.win11_wp_glow),
    CAPTURED_MOTION("captured_motion", "Captured Motion", true, R.drawable.win11_wp_captured),
    SUNRISE("sunrise", "Sunrise", false, R.drawable.win11_wp_sunrise),
    FLOW_EMERALD("flow_emerald", "Flow", true, R.drawable.win11_wp_flow);

    companion object {
        fun fromId(id: String): Win11Wallpaper = entries.firstOrNull { it.id == id } ?: BLOOM_DARK
    }
}

@Composable
fun Win11WallpaperView(
    wallpaper: Win11Wallpaper,
    customWallpaperUri: String?,
    useLockWallpaper: Boolean = false,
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
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        } else {
            customBitmap = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        val bmp = customBitmap
        if (bmp != null && !useLockWallpaper) {
            Image(
                bitmap = bmp,
                contentDescription = "Desktop Wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(
                    id = if (useLockWallpaper) R.drawable.win11_wp_lock else wallpaper.drawableRes
                ),
                contentDescription = wallpaper.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
