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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.model.DesktopIconSize
import com.windows11.app.model.DesktopItem
import com.windows11.app.model.DesktopItemType
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.ui.components.AndroidAppIcon
import com.windows11.app.ui.components.BuiltInAppIcon
import com.windows11.app.viewmodel.DesktopViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Win11DesktopIconGrid(
    viewModel: DesktopViewModel,
    onRequestDesktopMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    val iconSize = viewModel.config.iconSize

    Box(
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(
                indication = null,
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                onClick = {
                    viewModel.selectedDesktopItemId = null
                    viewModel.dismissFlyouts()
                },
                onLongClick = {
                    viewModel.dismissFlyouts()
                    onRequestDesktopMenu()
                }
            )
            .padding(12.dp)
    ) {
        // Authentic Windows vertical-first desktop icon columns (top-to-bottom, then left-to-right!)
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
    val colors = LocalWin11Colors.current
    var itemMenuOpen by remember { mutableStateOf(false) }

    Box {
        Column(
            modifier = Modifier
                .width((iconSize.tileDp + 6).dp)
                .height((iconSize.tileDp + 6).dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isSelected) Color(0x4D60CDFF) else Color.Transparent)
                .border(
                    width = if (isSelected) 1.dp else 0.dp,
                    color = if (isSelected) Color(0x9960CDFF) else Color.Transparent,
                    shape = RoundedCornerShape(6.dp)
                )
                .combinedClickable(
                    onClick = {
                        viewModel.dismissFlyouts()
                        // Single-tap opens immediately on tablet touch for effortless responsiveness,
                        // while also highlighting selection!
                        viewModel.selectedDesktopItemId = item.id
                        viewModel.openDesktopItem(item)
                    },
                    onLongClick = {
                        viewModel.selectedDesktopItemId = item.id
                        itemMenuOpen = true
                    }
                )
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (item.type) {
                DesktopItemType.BUILT_IN -> {
                    item.builtInAppId?.let { BuiltInAppIcon(appId = it, size = iconSize.iconDp.dp) }
                }
                DesktopItemType.ANDROID_APP -> {
                    item.androidPackage?.let { AndroidAppIcon(packageName = it, viewModel = viewModel, size = iconSize.iconDp.dp) }
                }
                DesktopItemType.FOLDER -> {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = item.label,
                        tint = Color(0xFFFFD452),
                        modifier = Modifier.size(iconSize.iconDp.dp)
                    )
                }
                DesktopItemType.TEXT_FILE -> {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = item.label,
                        tint = Color(0xFFE3F2FD),
                        modifier = Modifier.size(iconSize.iconDp.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.label,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 11.sp,
                    shadow = Shadow(color = Color(0xCC000000), offset = Offset(0f, 1.5f), blurRadius = 3f)
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                lineHeight = 13.sp
            )
        }

        DropdownMenu(
            expanded = itemMenuOpen,
            onDismissRequest = { itemMenuOpen = false },
            modifier = Modifier.background(colors.flyoutBg)
        ) {
            DropdownMenuItem(
                text = { Text("Open", color = colors.textPrimary, fontSize = 12.sp) },
                onClick = {
                    itemMenuOpen = false
                    viewModel.openDesktopItem(item)
                }
            )
            if (item.builtInAppId != null) {
                DropdownMenuItem(
                    text = { Text("Pin / Unpin Taskbar", color = colors.textPrimary, fontSize = 12.sp) },
                    onClick = {
                        itemMenuOpen = false
                        viewModel.pinToTaskbar("builtin:${item.builtInAppId.name}")
                    }
                )
            } else if (item.androidPackage != null) {
                DropdownMenuItem(
                    text = { Text("Open in Freeform Window", color = colors.textPrimary, fontSize = 12.sp) },
                    onClick = {
                        itemMenuOpen = false
                        viewModel.launchAndroidApp(item.androidPackage, forceFreeform = true)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Pin / Unpin Taskbar", color = colors.textPrimary, fontSize = 12.sp) },
                    onClick = {
                        itemMenuOpen = false
                        viewModel.pinToTaskbar("android:${item.androidPackage}")
                    }
                )
            }
            if (item.builtInAppId != BuiltInAppId.RECYCLE_BIN) {
                DropdownMenuItem(
                    text = { Text("Delete", color = Color(0xFFFF6B6B), fontSize = 12.sp) },
                    onClick = {
                        itemMenuOpen = false
                        viewModel.deleteDesktopItemToRecycleBin(item)
                    }
                )
            }
        }
    }
}

@Composable
fun DesktopContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    viewModel: DesktopViewModel
) {
    val colors = LocalWin11Colors.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .width(230.dp)
            .background(colors.flyoutBg)
    ) {
        DropdownMenuItem(
            text = { Text("View: Small icons", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = { viewModel.setIconSize(DesktopIconSize.SMALL); onDismiss() }
        )
        DropdownMenuItem(
            text = { Text("View: Medium icons", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = { viewModel.setIconSize(DesktopIconSize.MEDIUM); onDismiss() }
        )
        DropdownMenuItem(
            text = { Text("View: Large icons", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = { viewModel.setIconSize(DesktopIconSize.LARGE); onDismiss() }
        )
        HorizontalDivider(color = colors.divider)
        DropdownMenuItem(
            text = { Text("Sort by Name", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = { viewModel.sortDesktopItems(byType = false); onDismiss() }
        )
        DropdownMenuItem(
            text = { Text("Sort by Item Type", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = { viewModel.sortDesktopItems(byType = true); onDismiss() }
        )
        DropdownMenuItem(
            text = { Text("Refresh", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = {
                viewModel.refreshInstalledApps()
                viewModel.refreshSystemStatus()
                viewModel.showToast("Desktop refreshed")
                onDismiss()
            }
        )
        HorizontalDivider(color = colors.divider)
        DropdownMenuItem(
            text = { Text("New Folder", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = { viewModel.createDesktopFolder(); onDismiss() }
        )
        DropdownMenuItem(
            text = { Text("New Text Document", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = { viewModel.createDesktopTextFile(); onDismiss() }
        )
        HorizontalDivider(color = colors.divider)
        DropdownMenuItem(
            text = { Text("Open in Terminal", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = { viewModel.openBuiltInApp(BuiltInAppId.TERMINAL); onDismiss() }
        )
        DropdownMenuItem(
            text = { Text("Display settings", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS, launchArg = "system"); onDismiss() }
        )
        DropdownMenuItem(
            text = { Text("Personalize", color = colors.textPrimary, fontSize = 12.sp) },
            onClick = { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS, launchArg = "personalization"); onDismiss() }
        )
    }
}
