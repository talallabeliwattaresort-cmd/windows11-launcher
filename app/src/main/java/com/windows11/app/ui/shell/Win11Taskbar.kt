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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.model.ActiveFlyout
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.ui.components.AndroidAppIcon
import com.windows11.app.ui.components.BuiltInAppIcon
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

    // Live clock ticking every second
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

    // Merge pinned taskbar apps + currently running built-in apps not pinned
    val runningBuiltIns = viewModel.windows
        .filter { it.desktopIndex == viewModel.currentDesktopIndex }
        .map { "builtin:${it.appId.name}" }
        .distinct()
    val taskbarKeys = remember(cfg.pinnedTaskbarIds, runningBuiltIns) {
        (cfg.pinnedTaskbarIds + runningBuiltIns).distinct()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(colors.taskbarBg)
    ) {
        // Subtle 1dp top Fluent highlight border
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
            // Left: Widgets Chip (when taskbar centered)
            if (cfg.taskbarCentered) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (activeFlyout == ActiveFlyout.WIDGETS) colors.surfaceHover else Color.Transparent
                        )
                        .clickable { viewModel.toggleFlyout(ActiveFlyout.WIDGETS) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = "Widgets",
                        tint = Color(0xFFFFC83D),
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "29°C",
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 12.sp
                        )
                        Text(
                            text = "Widgets",
                            color = colors.textSecondary,
                            fontSize = 10.sp,
                            lineHeight = 11.sp
                        )
                    }
                }
            }

            // Center (or Left): Start, Search, Task View, Pinned & Running Apps
            Row(
                modifier = Modifier
                    .align(if (cfg.taskbarCentered) Alignment.Center else Alignment.CenterStart)
                    .padding(end = if (cfg.taskbarCentered) 0.dp else 180.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Start Button
                TaskbarActionTile(
                    selected = activeFlyout == ActiveFlyout.START_MENU,
                    onClick = { viewModel.toggleFlyout(ActiveFlyout.START_MENU) }
                ) {
                    Windows11LogoIcon(size = 22.dp)
                }

                // Search Pill (authentic Windows 11 rounded search pill on tablets/desktops)
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(
                            if (activeFlyout == ActiveFlyout.SEARCH) colors.surfacePressed
                            else colors.searchBarBg.copy(alpha = 0.72f)
                        )
                        .border(1.dp, colors.taskbarBorder, RoundedCornerShape(17.dp))
                        .clickable { viewModel.toggleFlyout(ActiveFlyout.SEARCH) }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Search",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }

                // Task View (Virtual Desktops + Open Windows)
                TaskbarActionTile(
                    selected = activeFlyout == ActiveFlyout.TASK_VIEW,
                    onClick = { viewModel.toggleFlyout(ActiveFlyout.TASK_VIEW) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewCarousel,
                        contentDescription = "Task View",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (!cfg.taskbarCentered) {
                    TaskbarActionTile(
                        selected = activeFlyout == ActiveFlyout.WIDGETS,
                        onClick = { viewModel.toggleFlyout(ActiveFlyout.WIDGETS) }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbSunny,
                            contentDescription = "Widgets",
                            tint = Color(0xFFFFC83D),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Pinned & Running App Icons
                taskbarKeys.forEach { key ->
                    val builtIn = if (key.startsWith("builtin:")) {
                        BuiltInAppId.fromName(key.removePrefix("builtin:"))
                    } else null
                    val androidPkg = if (key.startsWith("android:")) key.removePrefix("android:") else null

                    val matchingWindows = if (builtIn != null) {
                        viewModel.windows.filter { it.appId == builtIn && it.desktopIndex == viewModel.currentDesktopIndex }
                    } else emptyList()
                    val isOpen = matchingWindows.isNotEmpty()
                    val isActive = matchingWindows.any { it.id == viewModel.activeWindowId && !it.isMinimized }

                    var menuExpanded by remember { mutableStateOf(false) }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 38.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isActive -> colors.surfaceHover
                                        else -> Color.Transparent
                                    }
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (builtIn != null) viewModel.onTaskbarBuiltInClick(builtIn)
                                        else if (androidPkg != null) viewModel.launchAndroidApp(androidPkg)
                                    },
                                    onLongClick = { menuExpanded = true }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (builtIn != null) {
                                BuiltInAppIcon(appId = builtIn, size = 24.dp)
                            } else if (androidPkg != null) {
                                AndroidAppIcon(packageName = androidPkg, viewModel = viewModel, size = 24.dp)
                            }

                            // Authentic Windows 11 bottom pill indicator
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

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(colors.flyoutBg)
                        ) {
                            if (builtIn != null) {
                                DropdownMenuItem(
                                    text = { Text("Open new window", color = colors.textPrimary, fontSize = 12.sp) },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.openBuiltInApp(builtIn, forceNewInstance = true)
                                    }
                                )
                            }
                            val isPinned = key in cfg.pinnedTaskbarIds
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isPinned) "Unpin from taskbar" else "Pin to taskbar",
                                        color = colors.textPrimary,
                                        fontSize = 12.sp
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.pinToTaskbar(key)
                                }
                            )
                            if (isOpen) {
                                DropdownMenuItem(
                                    text = { Text("Close window", color = Color(0xFFFF6B6B), fontSize = 12.sp) },
                                    onClick = {
                                        menuExpanded = false
                                        matchingWindows.forEach { viewModel.closeWindow(it.id) }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Right: System Tray (Hidden chevron, Quick Settings cluster, Clock/Date, Show Desktop sliver)
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Hidden icons chevron (opens Task Manager quick access)
                Box(
                    modifier = Modifier
                        .size(width = 24.dp, height = 36.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable { viewModel.openBuiltInApp(BuiltInAppId.TASK_MANAGER) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "System tray",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Quick Settings Cluster (Wi-Fi + Volume + Battery)
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (activeFlyout == ActiveFlyout.QUICK_SETTINGS) colors.surfaceHover else Color.Transparent
                        )
                        .clickable { viewModel.toggleFlyout(ActiveFlyout.QUICK_SETTINGS) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (status.wifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = "Wi-Fi",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Icon(
                        imageVector = if (status.volumePercent == 0) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = "Sound",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when {
                                status.isCharging -> Icons.Rounded.BatteryChargingFull
                                status.batteryPercent > 80 -> Icons.Rounded.BatteryFull
                                else -> Icons.Rounded.BatteryStd
                            },
                            contentDescription = "Battery",
                            tint = if (status.batteryPercent <= 15 && !status.isCharging) Color(0xFFFF6B6B) else colors.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${status.batteryPercent}%",
                            color = colors.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Clock & Date -> Notification Center & Calendar
                Column(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (activeFlyout == ActiveFlyout.NOTIFICATIONS) colors.surfaceHover else Color.Transparent
                        )
                        .clickable { viewModel.toggleFlyout(ActiveFlyout.NOTIFICATIONS) }
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = timeText,
                        color = colors.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 13.sp
                    )
                    Text(
                        text = dateText,
                        color = colors.textSecondary,
                        fontSize = 10.sp,
                        lineHeight = 12.sp
                    )
                }

                // Far-right Show Desktop sliver (Win+D)
                Box(
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .width(6.dp)
                        .fillMaxHeight()
                        .clickable { viewModel.toggleShowDesktop() }
                        .padding(vertical = 8.dp),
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
private fun TaskbarActionTile(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 38.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) colors.surfaceHover else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
