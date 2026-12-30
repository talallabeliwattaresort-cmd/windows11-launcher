package com.windows11.app.ui.shell

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.R
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.model.DesktopIconSize
import com.windows11.app.model.DesktopItem
import com.windows11.app.model.DesktopItemType
import com.windows11.app.model.Win11MenuEntry
import com.windows11.app.ui.components.AndroidAppIcon
import com.windows11.app.ui.components.BuiltInAppIcon
import com.windows11.app.ui.components.Win11ResourceIcon
import com.windows11.app.viewmodel.DesktopViewModel

fun buildDesktopMenuEntries(viewModel: DesktopViewModel): List<Win11MenuEntry> = listOf(
    Win11MenuEntry("View • Small icons") { viewModel.setIconSize(DesktopIconSize.SMALL) },
    Win11MenuEntry("View • Medium icons") { viewModel.setIconSize(DesktopIconSize.MEDIUM) },
    Win11MenuEntry("View • Large icons") { viewModel.setIconSize(DesktopIconSize.LARGE) },
    Win11MenuEntry("", isDivider = true),
    Win11MenuEntry("Sort by Name") { viewModel.sortDesktopItems(byType = false) },
    Win11MenuEntry("Sort by Item Type") { viewModel.sortDesktopItems(byType = true) },
    Win11MenuEntry("Refresh", shortcut = "F5") {
        viewModel.refreshInstalledApps()
        viewModel.refreshSystemStatus()
        viewModel.showToast("Desktop refreshed")
    },
    Win11MenuEntry("", isDivider = true),
    Win11MenuEntry("New Folder") { viewModel.createDesktopFolder() },
    Win11MenuEntry("New Text Document") { viewModel.createDesktopTextFile() },
    Win11MenuEntry("", isDivider = true),
    Win11MenuEntry("Open in Terminal") { viewModel.openBuiltInApp(BuiltInAppId.TERMINAL) },
    Win11MenuEntry("Display settings") { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS, launchArg = "system") },
    Win11MenuEntry("Personalize") { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS, launchArg = "personalization") }
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Win11DesktopIconGrid(
    viewModel: DesktopViewModel,
    onRequestDesktopMenu: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val iconSize = viewModel.config.iconSize
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        if (ev.type == PointerEventType.Press && ev.buttons.isSecondaryPressed) {
                            val pos = ev.changes.firstOrNull()?.position ?: Offset(200f, 160f)
                            val xDp = with(density) { pos.x.toDp().value }
                            val yDp = with(density) { pos.y.toDp().value }
                            viewModel.dismissFlyouts()
                            onRequestDesktopMenu(xDp, yDp)
                        }
                    }
                }
            }
            .combinedClickable(
                indication = null,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                onClick = {
                    viewModel.selectedDesktopItemId = null
                    viewModel.dismissFlyouts()
                },
                onLongClick = {
                    viewModel.dismissFlyouts()
                    onRequestDesktopMenu(220f, 140f)
                }
            )
            .padding(12.dp)
    ) {
        LazyHorizontalGrid(
            rows = GridCells.Adaptive(minSize = (iconSize.tileDp + 10).dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(viewModel.desktopItems, key = { it.id }) { item ->
                DesktopIconTile(
                    item = item,
                    iconSize = iconSize,
                    isSelected = viewModel.selectedDesktopItemId == item.id,
                    viewModel = viewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DesktopIconTile(
    item: DesktopItem,
    iconSize: DesktopIconSize,
    isSelected: Boolean,
    viewModel: DesktopViewModel
) {
    val density = LocalDensity.current
    var hovered by remember { mutableStateOf(false) }
    var tilePosDp by remember { mutableStateOf(Offset(80f, 80f)) }

    fun openItemContextMenu() {
        viewModel.selectedDesktopItemId = item.id
        val entries = buildList {
            add(Win11MenuEntry("Open", shortcut = "Enter") { viewModel.openDesktopItem(item) })
            if (item.builtInAppId != null) {
                add(Win11MenuEntry("Pin / Unpin Taskbar") { viewModel.pinToTaskbar("builtin:${item.builtInAppId.name}") })
            } else if (item.androidPackage != null) {
                add(Win11MenuEntry("Open in Windows 11 Window") { viewModel.launchAndroidApp(item.androidPackage, forceFreeform = true) })
                add(Win11MenuEntry("Pin / Unpin Taskbar") { viewModel.pinToTaskbar("android:${item.androidPackage}") })
            }
            if (item.builtInAppId != BuiltInAppId.RECYCLE_BIN) {
                add(Win11MenuEntry("", isDivider = true))
                add(Win11MenuEntry("Delete", shortcut = "Del", destructive = true) { viewModel.deleteDesktopItemToRecycleBin(item) })
            }
        }
        viewModel.showContextMenu(tilePosDp.x + 24f, tilePosDp.y + 24f, entries)
    }

    Column(
        modifier = Modifier
            .width((iconSize.tileDp + 6).dp)
            .height((iconSize.tileDp + 8).dp)
            .onGloballyPositioned { coords ->
                val p = coords.positionInRoot()
                tilePosDp = Offset(
                    with(density) { p.x.toDp().value },
                    with(density) { p.y.toDp().value }
                )
            }
            .clip(RoundedCornerShape(4.dp))
            .background(
                when {
                    isSelected -> Color(0x40FFFFFF)
                    hovered -> Color(0x22FFFFFF)
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (isSelected || hovered) 1.dp else 0.dp,
                color = if (isSelected) Color(0x70FFFFFF) else if (hovered) Color(0x38FFFFFF) else Color.Transparent,
                shape = RoundedCornerShape(4.dp)
            )
            .pointerInput(item.id) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        when {
                            ev.type == PointerEventType.Enter -> hovered = true
                            ev.type == PointerEventType.Exit -> hovered = false
                            ev.type == PointerEventType.Press && ev.buttons.isSecondaryPressed -> {
                                ev.changes.forEach { it.consume() }
                                openItemContextMenu()
                            }
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = {
                    viewModel.dismissFlyouts()
                    viewModel.selectedDesktopItemId = item.id
                    viewModel.openDesktopItem(item)
                },
                onLongClick = { openItemContextMenu() }
            )
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (item.type) {
            DesktopItemType.BUILT_IN -> {
                item.builtInAppId?.let {
                    BuiltInAppIcon(
                        appId = it,
                        size = iconSize.iconDp.dp,
                        recycleBinHasItems = viewModel.recycleBin.isNotEmpty()
                    )
                }
            }
            DesktopItemType.ANDROID_APP -> {
                item.androidPackage?.let {
                    AndroidAppIcon(packageName = it, viewModel = viewModel, size = iconSize.iconDp.dp)
                }
            }
            DesktopItemType.FOLDER -> {
                Win11ResourceIcon(resId = R.drawable.win11_ic_folder, contentDescription = item.label, size = iconSize.iconDp.dp)
            }
            DesktopItemType.TEXT_FILE -> {
                Win11ResourceIcon(resId = R.drawable.win11_ic_notepad, contentDescription = item.label, size = iconSize.iconDp.dp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = item.label,
            style = TextStyle(
                color = Color.White,
                fontSize = 11.sp,
                shadow = Shadow(color = Color(0xD9000000), offset = Offset(0f, 1.5f), blurRadius = 3f)
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            lineHeight = 13.sp
        )
    }
}
