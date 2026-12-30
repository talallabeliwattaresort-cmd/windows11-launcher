package com.windows11.app.ui.shell

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.R
import com.windows11.app.model.ActiveFlyout
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.ui.components.AndroidAppIcon
import com.windows11.app.ui.components.BuiltInAppIcon
import com.windows11.app.ui.components.Win11BatteryHorizontalGlyph
import com.windows11.app.ui.components.Win11ResourceIcon
import com.windows11.app.ui.components.Win11TaskViewGlyph
import com.windows11.app.ui.components.Win11VolumeGlyph
import com.windows11.app.ui.components.Win11WifiGlyph
import com.windows11.app.ui.components.Windows11LogoIcon
import com.windows11.app.viewmodel.DesktopViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Win11Taskbar(
    viewModel: DesktopViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    val cfg = viewModel.config
    val status = viewModel.systemStatus
    val activeFlyout = viewModel.activeFlyout

    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val timePattern = when {
        cfg.use24HourClock && cfg.showSeconds -> "HH:mm:ss"
        cfg.use24HourClock -> "HH:mm"
        cfg.showSeconds -> "h:mm:ss a"
        else -> "h:mm a"
    }
    val timeText = remember(nowMillis / 1000L, timePattern) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis / 60000L) {
        SimpleDateFormat("M/d/yyyy", Locale.getDefault()).format(Date(nowMillis))
    }

    val liveNotifs by com.windows11.app.data.SystemBridge.liveNotifications.collectAsState()
    val bridgeRunning by com.windows11.app.data.SystemBridge.recentRunningPackages.collectAsState()

    // Combine Pinned apps + Running Built-in Windows + Running Android Apps (including Accessibility-tracked apps!)
    val runningBuiltIns = viewModel.windows
        .filter { it.desktopIndex == viewModel.currentDesktopIndex }
        .map { "builtin:${it.appId.name}" }
        .distinct()
    val runningAndroid = (viewModel.runningAndroidPackages + bridgeRunning).distinct().map { "android:$it" }
    val taskbarKeys = remember(cfg.pinnedTaskbarIds, runningBuiltIns, runningAndroid) {
        (cfg.pinnedTaskbarIds + runningBuiltIns + runningAndroid).distinct()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(colors.taskbarBg)
    ) {
        // Hairline Fluent top divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.taskbarBorder)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 6.dp)
        ) {
            // Left: Genuine Windows 11 Weather / Widgets Entry
            if (cfg.taskbarCentered) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (activeFlyout == ActiveFlyout.WIDGETS) colors.surfaceHover else Color.Transparent
                        )
                        .clickable { viewModel.toggleFlyout(ActiveFlyout.WIDGETS) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Win11ResourceIcon(resId = R.drawable.win11_ic_weather, contentDescription = "Widgets", size = 22.dp)
                    Column {
                        Text(
                            text = "29°C",
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 13.sp
                        )
                        Text(
                            text = "Mostly sunny",
                            color = colors.textSecondary,
                            fontSize = 10.sp,
                            lineHeight = 11.sp
                        )
                    }
                }
            }

            // Center (or Left): Start, Search Pill, Task View, Pinned + Running Apps
            Row(
                modifier = Modifier
                    .align(if (cfg.taskbarCentered) Alignment.Center else Alignment.CenterStart)
                    .padding(end = if (cfg.taskbarCentered) 0.dp else 170.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Start Button (Genuine Windows 11 icon)
                TaskbarTile(
                    selected = activeFlyout == ActiveFlyout.START_MENU,
                    onClick = { viewModel.toggleFlyout(ActiveFlyout.START_MENU) }
                ) {
                    Windows11LogoIcon(size = 23.dp)
                }

                // Authentic Windows 11 24H2 Search Pill
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .width(124.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (activeFlyout == ActiveFlyout.SEARCH) colors.surfacePressed
                            else if (colors.isDark) Color(0x28FFFFFF) else Color(0xD8FFFFFF)
                        )
                        .border(1.dp, colors.taskbarBorder, RoundedCornerShape(16.dp))
                        .clickable { viewModel.toggleFlyout(ActiveFlyout.SEARCH) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Win11ResourceIcon(resId = R.drawable.win11_ic_search, contentDescription = "Search", size = 15.dp)
                    Text(
                        text = "Search",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }

                // Authentic Windows 11 Task View (two overlapping panes)
                TaskbarTile(
                    selected = activeFlyout == ActiveFlyout.TASK_VIEW,
                    onClick = { viewModel.toggleFlyout(ActiveFlyout.TASK_VIEW) }
                ) {
                    Win11TaskViewGlyph(isDark = colors.isDark)
                }

                if (!cfg.taskbarCentered) {
                    TaskbarTile(
                        selected = activeFlyout == ActiveFlyout.WIDGETS,
                        onClick = { viewModel.toggleFlyout(ActiveFlyout.WIDGETS) }
                    ) {
                        Win11ResourceIcon(resId = R.drawable.win11_ic_widget, contentDescription = "Widgets", size = 21.dp)
                    }
                }

                // Pinned & Running Icons (Built-in Win11 + Running Android Apps!)
                taskbarKeys.forEach { key ->
                    val builtIn = if (key.startsWith("builtin:")) {
                        BuiltInAppId.fromName(key.removePrefix("builtin:"))
                    } else null
                    val androidPkg = if (key.startsWith("android:")) key.removePrefix("android:") else null

                    val matchingWindows = if (builtIn != null) {
                        viewModel.windows.filter { it.appId == builtIn && it.desktopIndex == viewModel.currentDesktopIndex }
                    } else emptyList()
                    val isAndroidRunning = androidPkg != null && androidPkg in viewModel.runningAndroidPackages
                    val isOpen = matchingWindows.isNotEmpty() || isAndroidRunning
                    val isActive = matchingWindows.any { it.id == viewModel.activeWindowId && !it.isMinimized }

                    var hovered by remember { mutableStateOf(false) }
                    var itemXdp by remember { mutableStateOf(200f) }
                    val density = LocalDensity.current

                    fun openTaskbarMenu() {
                        val entries = buildList {
                            if (builtIn != null) {
                                add(com.windows11.app.model.Win11MenuEntry("Open new window") {
                                    viewModel.openBuiltInApp(builtIn, forceNewInstance = true)
                                })
                            }
                            val isPinned = key in cfg.pinnedTaskbarIds
                            add(com.windows11.app.model.Win11MenuEntry(
                                if (isPinned) "Unpin from taskbar" else "Pin to taskbar"
                            ) { viewModel.pinToTaskbar(key) })
                            if (isOpen) {
                                add(com.windows11.app.model.Win11MenuEntry("", isDivider = true))
                                add(com.windows11.app.model.Win11MenuEntry("Close window", destructive = true) {
                                    matchingWindows.forEach { viewModel.closeWindow(it.id) }
                                    if (androidPkg != null) viewModel.closeRunningAndroidApp(androidPkg)
                                })
                            }
                        }
                        viewModel.showContextMenu(itemXdp - 60f, viewModel.workspaceHeightDp - 140f, entries)
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 38.dp)
                            .onGloballyPositioned { coords ->
                                itemXdp = with(density) { coords.positionInRoot().x.toDp().value }
                            }
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isActive || hovered) colors.surfaceHover else Color.Transparent)
                            .pointerInput(key) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        when {
                                            ev.type == PointerEventType.Enter -> hovered = true
                                            ev.type == PointerEventType.Exit -> hovered = false
                                            ev.type == PointerEventType.Press && ev.buttons.isSecondaryPressed -> {
                                                ev.changes.forEach { it.consume() }
                                                openTaskbarMenu()
                                            }
                                        }
                                    }
                                }
                            }
                            .combinedClickable(
                                onClick = {
                                    if (builtIn != null) viewModel.onTaskbarBuiltInClick(builtIn)
                                    else if (androidPkg != null) viewModel.launchAndroidApp(androidPkg)
                                },
                                onLongClick = { openTaskbarMenu() }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (builtIn != null) {
                            BuiltInAppIcon(
                                appId = builtIn,
                                size = 24.dp,
                                recycleBinHasItems = viewModel.recycleBin.isNotEmpty()
                            )
                        } else if (androidPkg != null) {
                            AndroidAppIcon(packageName = androidPkg, viewModel = viewModel, size = 24.dp)
                        }

                        if (isOpen) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 2.dp)
                                    .width(if (isActive) 16.dp else 6.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) colors.accent else colors.textSecondary)
                            )
                        }
                    }
                }
            }

            // Right: Authentic Windows 11 System Tray (Chevron, Wi-Fi + Volume + Horizontal Battery, Clock/Date, Show Desktop)
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 24.dp, height = 36.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable { viewModel.openBuiltInApp(BuiltInAppId.TASK_MANAGER) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Show hidden icons",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Quick Settings Cluster (Sleek thin Fluent Wi-Fi, Volume, Horizontal Battery — no % clutter!)
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (activeFlyout == ActiveFlyout.QUICK_SETTINGS) colors.surfaceHover else Color.Transparent
                        )
                        .clickable { viewModel.toggleFlyout(ActiveFlyout.QUICK_SETTINGS) }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Win11WifiGlyph(connected = status.wifiConnected, tint = colors.textPrimary)
                    Win11VolumeGlyph(volumePercent = status.volumePercent, tint = colors.textPrimary)
                    Win11BatteryHorizontalGlyph(
                        percent = status.batteryPercent,
                        isCharging = status.isCharging,
                        tint = colors.textPrimary
                    )
                }

                // Right-aligned Windows 11 Time & Date + Live Notification Count Badge
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (activeFlyout == ActiveFlyout.NOTIFICATIONS) colors.surfaceHover else Color.Transparent
                        )
                        .clickable { viewModel.toggleFlyout(ActiveFlyout.NOTIFICATIONS) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.Center) {
                        Text(
                            text = timeText,
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 13.sp
                        )
                        Text(
                            text = dateText,
                            color = colors.textPrimary.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            lineHeight = 13.sp
                        )
                    }
                    if (liveNotifs.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(colors.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (liveNotifs.size > 9) "9+" else liveNotifs.size.toString(),
                                color = colors.accentText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Far-right Show Desktop sliver (Win+D)
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .width(6.dp)
                        .fillMaxHeight()
                        .clickable { viewModel.toggleShowDesktop() }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(colors.divider)
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskbarTile(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 38.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) colors.surfaceHover else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
