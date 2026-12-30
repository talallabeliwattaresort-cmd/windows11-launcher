package com.windows11.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.windows11.app.R
import com.windows11.app.model.BuiltInAppId

/**
 * Genuine, crisp official-style Windows 11 Fluent icons bundled as PNG resources.
 */
@Composable
fun Windows11LogoIcon(
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.win11_ic_start),
        contentDescription = "Start",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun BuiltInAppIcon(
    appId: BuiltInAppId,
    size: Dp = 32.dp,
    recycleBinHasItems: Boolean = false,
    modifier: Modifier = Modifier
) {
    @DrawableRes
    val resId = when (appId) {
        BuiltInAppId.THIS_PC -> R.drawable.win11_ic_thispc
        BuiltInAppId.FILE_EXPLORER -> R.drawable.win11_ic_explorer
        BuiltInAppId.EDGE -> R.drawable.win11_ic_edge
        BuiltInAppId.NOTEPAD -> R.drawable.win11_ic_notepad
        BuiltInAppId.CALCULATOR -> R.drawable.win11_ic_calculator
        BuiltInAppId.SETTINGS -> R.drawable.win11_ic_settings
        BuiltInAppId.TERMINAL -> R.drawable.win11_ic_terminal
        BuiltInAppId.PHOTOS -> R.drawable.win11_ic_photos
        BuiltInAppId.CLOCK -> R.drawable.win11_ic_clock
        BuiltInAppId.PAINT -> R.drawable.win11_ic_paint
        BuiltInAppId.RECYCLE_BIN -> if (recycleBinHasItems) R.drawable.win11_ic_bin_full else R.drawable.win11_ic_bin_empty
        BuiltInAppId.TASK_MANAGER -> R.drawable.win11_ic_taskmanager
        BuiltInAppId.STORE -> R.drawable.win11_ic_store
    }

    Image(
        painter = painterResource(id = resId),
        contentDescription = appId.title,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}

@Composable
fun Win11ResourceIcon(
    @DrawableRes resId: Int,
    contentDescription: String? = null,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
