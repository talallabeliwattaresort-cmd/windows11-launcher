package com.windows11.app.ui.apps

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.BuildConfig
import com.windows11.app.model.DesktopIconSize
import com.windows11.app.model.OrientationMode
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.theme.Win11AccentPreset
import com.windows11.app.ui.components.Win11FluentButton
import com.windows11.app.ui.components.Win11ToggleSwitch
import com.windows11.app.ui.components.Win11Wallpaper
import com.windows11.app.ui.shell.AndroidAppListRow
import com.windows11.app.viewmodel.DesktopViewModel
import java.util.Locale

private enum class SettingsSection(val id: String, val label: String, val icon: ImageVector) {
    SYSTEM("system", "System", Icons.Rounded.Computer),
    PERSONALIZATION("personalization", "Personalization", Icons.Rounded.Palette),
    APPS("apps", "Apps", Icons.Rounded.Apps),
    DEVICES("devices", "Bluetooth & devices", Icons.Rounded.Bluetooth),
    TIME("time", "Time & language", Icons.Rounded.Schedule),
    ABOUT("about", "Windows Update & About", Icons.Rounded.Info)
}

@Composable
fun SettingsApp(
    viewModel: DesktopViewModel,
    initialSection: String? = null
) {
    val colors = LocalWin11Colors.current
    val context = LocalContext.current
    var activeSection by remember {
        mutableStateOf(
            SettingsSection.entries.firstOrNull { it.id == initialSection } ?: SettingsSection.SYSTEM
        )
    }
    var appFilter by remember { mutableStateOf("") }

    val pickWallpaperLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.setWallpaper(viewModel.config.wallpaperId, uri.toString())
            viewModel.showToast("Custom wallpaper applied")
        }
    }

    val cfg = viewModel.config
    val status = viewModel.systemStatus
    val overlayGranted = viewModel.systemController.canDrawOverlays()
    val freeformEnabled = viewModel.systemController.isAndroidFreeformEnabled()

    Row(modifier = Modifier.fillMaxSize().background(colors.windowBg)) {
        // Left Navigation Sidebar (Win11 Settings Mica Sidebar)
        Column(
            modifier = Modifier
                .width(214.dp)
                .fillMaxHeight()
                .background(colors.windowSidebarBg)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp, start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.25f))
                        .border(1.dp, colors.accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.accent)
                }
                Column {
                    Text(cfg.userName, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Local Account", color = colors.textSecondary, fontSize = 11.sp)
                }
            }

            SettingsSection.entries.forEach { sec ->
                val selected = sec == activeSection
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (selected) colors.surfaceHover else Color.Transparent)
                        .clickable { activeSection = sec }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Authentic Win11 left accent indicator bar
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(14.dp)
                            .clip(CircleShape)
                            .background(if (selected) colors.accent else Color.Transparent)
                    )
                    Icon(sec.icon, contentDescription = null, tint = if (selected) colors.accent else colors.textSecondary, modifier = Modifier.size(16.dp))
                    Text(sec.label, color = colors.textPrimary, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }

        Box(Modifier.width(1.dp).fillMaxHeight().background(colors.divider))

        // Right Detail Pane
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = activeSection.label,
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            when (activeSection) {
                SettingsSection.SYSTEM -> {
                    item {
                        SettingsCard(
                            title = status.deviceModel,
                            subtitle = "Android ${status.androidVersion} • ${status.cpuCores} Cores • ${status.ramTotalMb} MB RAM • ${String.format(Locale.US, "%.0f", status.storageTotalGb)} GB Storage"
                        ) {
                            Win11FluentButton(
                                text = if (status.isDefaultLauncher) "Default Home Active" else "Set Windows 11 as Default Home",
                                accent = !status.isDefaultLauncher,
                                onClick = { viewModel.systemController.openDefaultLauncherChooser() }
                            )
                        }
                    }

                    val accEnabled = viewModel.systemController.isAccessibilityServiceEnabled()
                    val notifEnabled = viewModel.systemController.isNotificationListenerEnabled()

                    // System-Wide Windows 11 Taskbar Setup Hub (Replaces Android Taskbar across ALL apps!)
                    item {
                        SettingsToggleCard(
                            title = "System-Wide Windows 11 Taskbar (Over ALL Apps)",
                            subtitle = "Keeps the Windows 11 Taskbar, Start Menu, Quick Settings, and Live Notification Center active over YouTube, Chrome, and every Android app",
                            checked = cfg.systemWideTaskbarEnabled,
                            onCheckedChange = { checked ->
                                viewModel.updateConfig { it.copy(systemWideTaskbarEnabled = checked) }
                            }
                        )
                    }

                    item {
                        SettingsCard(
                            title = "System-Wide Windows 11 Permissions (3 Quick Taps)",
                            subtitle = buildString {
                                append("1. Overlay Bar (Taskbar & Title Bar over apps): ")
                                append(if (overlayGranted) "ACTIVE ✓\n" else "Tap below to allow\n")
                                append("2. Accessibility Service (Auto-detect apps, Split-Screen, Lock, Recents, Back): ")
                                append(if (accEnabled) "ACTIVE ✓\n" else "Enable 'Windows 11 Taskbar & Window Manager'\n")
                                append("3. Real Notifications (Show tablet notifications in Windows 11): ")
                                append(if (notifEnabled) "ACTIVE ✓" else "Allow 'Windows 11 Notification Center'")
                            }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Win11FluentButton(
                                        text = if (overlayGranted) "1. Overlay ✓" else "1. Enable Overlay",
                                        accent = !overlayGranted,
                                        onClick = { viewModel.systemController.openOverlayPermissionSettings() }
                                    )
                                    Win11FluentButton(
                                        text = if (accEnabled) "2. Accessibility ✓" else "2. Enable Accessibility",
                                        accent = !accEnabled,
                                        onClick = { viewModel.systemController.openAccessibilitySettings() }
                                    )
                                    Win11FluentButton(
                                        text = if (notifEnabled) "3. Notifications ✓" else "3. Enable Notifications",
                                        accent = !notifEnabled,
                                        onClick = { viewModel.systemController.openNotificationListenerSettings() }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Win11FluentButton(
                                        text = "Copy ADB Command (Hide Stock Android Taskbar)",
                                        accent = false,
                                        onClick = {
                                            viewModel.systemController.copyToClipboard(
                                                "Hide Android Taskbar",
                                                "adb shell settings put secure taskbar_enabled 0"
                                            )
                                            viewModel.showToast("Copied: adb shell settings put secure taskbar_enabled 0")
                                        }
                                    )
                                    Win11FluentButton(
                                        text = "Open Developer Options",
                                        accent = !freeformEnabled,
                                        onClick = { viewModel.systemController.openDeveloperOptions() }
                                    )
                                }
                            }
                        }
                    }

                    val isDeviceOwner = com.windows11.app.admin.Win11DeviceAdminReceiver.isDeviceOwner(context)

                    // Complete Android Taskbar, Nav & Top Notification Drawer Blocker
                    item {
                        SettingsToggleCard(
                            title = "Block Android Notification Drawer & Top Edge on Load",
                            subtitle = "Automatically slams shut Android's top notification drawer via Accessibility and shields the top mouse edge as soon as Windows 11 loads",
                            checked = cfg.blockAndroidSystemUiOnLoad,
                            onCheckedChange = { checked ->
                                viewModel.updateConfig { it.copy(blockAndroidSystemUiOnLoad = checked) }
                            }
                        )
                    }

                    item {
                        SettingsToggleCard(
                            title = "Auto-Lock Pure Windows Mode on Startup (Screen Pinning)",
                            subtitle = "Automatically disables Android's bottom navigation bar, tablet taskbar, and top notification drawer the moment Windows 11 starts",
                            checked = cfg.autoPinOnStartup,
                            onCheckedChange = { checked ->
                                viewModel.updateConfig { it.copy(autoPinOnStartup = checked) }
                                viewModel.pureWindowsPinActive = checked
                            }
                        )
                    }

                    item {
                        SettingsCard(
                            title = "100% OS-Level Android Bar Deletion (Device Owner Mode — No Root)",
                            subtitle = if (isDeviceOwner) {
                                "ACTIVE ✓ — Android's Status Bar, Notification Drawer, Navigation Bar, and Stock Tablet Taskbar are completely disabled at the OS level across Windows 11 AND all installed apps (YouTube, Chrome, etc.)."
                            } else {
                                "Status: Not activated yet.\nTo PERMANENTLY delete Android's top notification drawer, bottom navigation bar, and stock tablet taskbar even inside YouTube/Chrome (zero root), run this 1-time ADB command from a PC:\n${com.windows11.app.admin.Win11DeviceAdminReceiver.ADB_DEVICE_OWNER_CMD}"
                            }
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Win11FluentButton(
                                    text = if (isDeviceOwner) "Full OS Blocker ACTIVE ✓" else "Copy 1-Time ADB Command",
                                    accent = !isDeviceOwner,
                                    onClick = {
                                        viewModel.systemController.copyToClipboard(
                                            "Win11 Full OS Blocker",
                                            com.windows11.app.admin.Win11DeviceAdminReceiver.ADB_DEVICE_OWNER_CMD
                                        )
                                        viewModel.showToast("Copied Device Owner ADB command")
                                    }
                                )
                                Win11FluentButton(
                                    text = if (viewModel.pureWindowsPinActive) "Exit Pure Windows Lock" else "Lock Android Bars Now",
                                    accent = false,
                                    onClick = {
                                        viewModel.pureWindowsPinActive = !viewModel.pureWindowsPinActive
                                    }
                                )
                            }
                        }
                    }

                    item {
                        SettingsToggleCard(
                            title = "Snap Windows (Edge, Corner & 6 Preset Layouts)",
                            subtitle = "Drag windows to edges/corners, hover Maximize, or press Win+Z to snap into preset grids",
                            checked = cfg.snapWindowsEnabled,
                            onCheckedChange = { checked -> viewModel.updateConfig { it.copy(snapWindowsEnabled = checked) } }
                        )
                    }

                    item {
                        SettingsToggleCard(
                            title = "Show Snap Bar when dragging window to top of screen",
                            subtitle = "Slides down the 6-preset Windows 11 Snap Bar at the top center while dragging",
                            checked = cfg.snapBarOnTopDrag,
                            onCheckedChange = { checked -> viewModel.updateConfig { it.copy(snapBarOnTopDrag = checked) } }
                        )
                    }

                    item {
                        SettingsToggleCard(
                            title = "Snap Assist (Suggest windows to fill companion space)",
                            subtitle = "After snapping one window, pick another open window to automatically fill the remaining zone & form a Snap Group",
                            checked = cfg.snapAssistEnabled,
                            onCheckedChange = { checked -> viewModel.updateConfig { it.copy(snapAssistEnabled = checked) } }
                        )
                    }

                    item {
                        SettingsToggleCard(
                            title = "Title Bar Window Shake (Aero Shake)",
                            subtitle = "Grab a window's title bar and shake it left-right to minimize all other windows",
                            checked = cfg.titleBarShakeEnabled,
                            onCheckedChange = { checked -> viewModel.updateConfig { it.copy(titleBarShakeEnabled = checked) } }
                        )
                    }

                    item {
                        SettingsToggleCard(
                            title = "Launch Android Apps in Freeform Window Bounds",
                            subtitle = "Requests desktop window size when opening YouTube, Chrome, and all installed Android apps",
                            checked = cfg.launchAndroidInFreeform,
                            onCheckedChange = { checked ->
                                viewModel.updateConfig { it.copy(launchAndroidInFreeform = checked) }
                            }
                        )
                    }

                    item {
                        SettingsCard(
                            title = "Display Orientation",
                            subtitle = "Choose desktop landscape lock or auto-rotate for your 10.1-inch screen"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OrientationMode.entries.forEach { mode ->
                                    WinChoiceChip(
                                        label = mode.label,
                                        selected = cfg.orientationMode == mode
                                    ) { viewModel.setOrientationMode(mode) }
                                }
                            }
                        }
                    }

                    item {
                        SettingsToggleCard(
                            title = "Transparency Effects (Fluent Glass)",
                            subtitle = "Disable for Maximum FPS Fast Mode on Unisoc T606 tablets",
                            checked = cfg.transparencyEnabled,
                            onCheckedChange = { v -> viewModel.updateConfig { it.copy(transparencyEnabled = v) } }
                        )
                    }
                }

                SettingsSection.PERSONALIZATION -> {
                    item {
                        SettingsToggleCard(
                            title = "Dark Mode",
                            subtitle = "Switch between Windows 11 Dark and Light themes",
                            checked = cfg.darkTheme,
                            onCheckedChange = { viewModel.toggleDarkTheme(it) }
                        )
                    }

                    item {
                        SettingsCard(
                            title = "Accent Color",
                            subtitle = "Applied to taskbar indicators, sliders, toggles, and focus outlines"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Win11AccentPreset.entries.forEach { preset ->
                                    val swatch = if (cfg.darkTheme) preset.darkAccent else preset.lightAccent
                                    val selected = cfg.accentPreset == preset
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(swatch)
                                            .border(if (selected) 2.dp else 1.dp, if (selected) colors.textPrimary else colors.divider, RoundedCornerShape(4.dp))
                                            .clickable { viewModel.setAccentPreset(preset) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SettingsCard(
                            title = "Background",
                            subtitle = "Official Windows 11 Bloom & Theme wallpapers, or browse your gallery"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Win11Wallpaper.entries.take(3).forEach { wp ->
                                        WallpaperSwatch(
                                            wp = wp,
                                            selected = cfg.customWallpaperUri == null && cfg.wallpaperId == wp.id,
                                            modifier = Modifier.weight(1f)
                                        ) { viewModel.setWallpaper(wp.id, null) }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Win11Wallpaper.entries.drop(3).forEach { wp ->
                                        WallpaperSwatch(
                                            wp = wp,
                                            selected = cfg.customWallpaperUri == null && cfg.wallpaperId == wp.id,
                                            modifier = Modifier.weight(1f)
                                        ) { viewModel.setWallpaper(wp.id, null) }
                                    }
                                }
                                Win11FluentButton(
                                    text = "Browse photos",
                                    accent = false,
                                    onClick = { pickWallpaperLauncher.launch(arrayOf("image/*")) }
                                )
                            }
                        }
                    }

                    item {
                        SettingsCard(
                            title = "Taskbar alignment",
                            subtitle = "Windows 11 Centered or Classic Left"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WinChoiceChip("Center", cfg.taskbarCentered) {
                                    viewModel.updateConfig { it.copy(taskbarCentered = true) }
                                }
                                WinChoiceChip("Left", !cfg.taskbarCentered) {
                                    viewModel.updateConfig { it.copy(taskbarCentered = false) }
                                }
                            }
                        }
                    }

                    item {
                        SettingsCard(
                            title = "Desktop icon size",
                            subtitle = "Adjust spacing for your 1280×800 display"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DesktopIconSize.entries.forEach { sz ->
                                    WinChoiceChip(sz.label, cfg.iconSize == sz) { viewModel.setIconSize(sz) }
                                }
                            }
                        }
                    }
                }

                SettingsSection.APPS -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(colors.inputBg)
                                .border(1.dp, colors.divider, RoundedCornerShape(5.dp))
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.weight(1f)) {
                                if (appFilter.isEmpty()) Text("Search ${viewModel.installedApps.size} installed apps", color = colors.textSecondary, fontSize = 12.sp)
                                BasicTextField(
                                    value = appFilter,
                                    onValueChange = { appFilter = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 12.sp),
                                    cursorBrush = SolidColor(colors.accent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    val filtered = viewModel.installedApps.filter {
                        appFilter.isBlank() || it.label.contains(appFilter, ignoreCase = true) || it.packageName.contains(appFilter, ignoreCase = true)
                    }
                    items(filtered, key = { it.packageName }) { app ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.divider, RoundedCornerShape(6.dp))
                        ) {
                            AndroidAppListRow(app = app, viewModel = viewModel)
                        }
                    }
                }

                SettingsSection.DEVICES -> {
                    item {
                        SettingsCard("Wi-Fi", if (status.wifiConnected) "Connected to ${status.wifiSsid} (${status.ipAddress})" else "Disconnected") {
                            Win11FluentButton("Manage Wi-Fi", accent = false, onClick = {
                                viewModel.systemController.openSystemSettings(Settings.ACTION_WIFI_SETTINGS)
                            })
                        }
                    }
                    item {
                        SettingsCard("Bluetooth", "Pair Bluetooth keyboard, mouse, and stylus") {
                            Win11FluentButton("Bluetooth settings", accent = false, onClick = {
                                viewModel.systemController.openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
                            })
                        }
                    }
                    item {
                        SettingsCard("Keyboard shortcuts", "Hardware keyboard shortcuts supported natively") {
                            Text(
                                "• Win: Toggle Start Menu\n• Alt + Tab: Switch open windows\n• Win + D: Show Desktop\n• Win + E: File Explorer\n• Win + I: Settings\n• Win + L: Lock Screen\n• Alt + F4: Close active window\n• Win + Left / Right: Snap window 50/50",
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                SettingsSection.TIME -> {
                    item {
                        SettingsToggleCard(
                            title = "Use 24-hour clock",
                            subtitle = "Display taskbar time in 24-hour format",
                            checked = cfg.use24HourClock,
                            onCheckedChange = { v -> viewModel.updateConfig { it.copy(use24HourClock = v) } }
                        )
                    }
                    item {
                        SettingsToggleCard(
                            title = "Show seconds in system tray clock",
                            subtitle = "Live seconds readout on taskbar",
                            checked = cfg.showSeconds,
                            onCheckedChange = { v -> viewModel.updateConfig { it.copy(showSeconds = v) } }
                        )
                    }
                    item {
                        SettingsCard("Account Name", "Displayed in Start Menu, Settings, and Lock Screen") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(colors.inputBg)
                                    .border(1.dp, colors.divider, RoundedCornerShape(5.dp))
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                BasicTextField(
                                    value = cfg.userName,
                                    onValueChange = { name -> viewModel.updateConfig { it.copy(userName = name) } },
                                    singleLine = true,
                                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 12.sp),
                                    cursorBrush = SolidColor(colors.accent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                SettingsSection.ABOUT -> {
                    item {
                        SettingsCard(
                            title = "Windows 11 for Blackview Tab 60 Pro",
                            subtitle = "Package: ${BuildConfig.APPLICATION_ID}\nVersion: ${BuildConfig.VERSION_NAME} (24H2 Authentic Fluent Edition)\nOptimized for 10.1\" 1280×800 IPS • Unisoc T606 • Android 14/15"
                        ) {
                            Win11FluentButton("Android System Settings", accent = false, onClick = {
                                viewModel.systemController.openSystemSettings()
                            })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperSwatch(
    wp: Win11Wallpaper,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalWin11Colors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.divider, RoundedCornerShape(6.dp))
            .clickable { onClick() }
    ) {
        Image(
            painter = painterResource(id = wp.drawableRes),
            contentDescription = wp.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(62.dp)
        )
        Text(
            text = wp.title,
            color = colors.textPrimary,
            fontSize = 10.sp,
            modifier = Modifier.padding(6.dp)
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val colors = LocalWin11Colors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(colors.surfaceCard)
            .border(1.dp, colors.divider, RoundedCornerShape(6.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(subtitle, color = colors.textSecondary, fontSize = 11.sp, lineHeight = 16.sp)
        content()
    }
}

@Composable
private fun SettingsToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalWin11Colors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(colors.surfaceCard)
            .border(1.dp, colors.divider, RoundedCornerShape(6.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = colors.textSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (checked) "On" else "Off", color = colors.textSecondary, fontSize = 11.sp)
            Win11ToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun WinChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (selected) colors.accent else colors.windowSidebarBg)
            .border(1.dp, if (selected) colors.accent else colors.divider, RoundedCornerShape(5.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (selected) colors.accentText else colors.textPrimary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
