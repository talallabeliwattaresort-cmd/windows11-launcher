package com.windows11.app.ui.apps

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.BuildConfig
import com.windows11.app.model.DesktopIconSize
import com.windows11.app.model.OrientationMode
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.theme.Win11AccentPreset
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

    Row(modifier = Modifier.fillMaxSize().background(colors.windowBg)) {
        // Left Navigation Sidebar
        Column(
            modifier = Modifier
                .width(210.dp)
                .fillMaxHeight()
                .background(colors.windowSidebarBg)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // User Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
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
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) colors.accentLight else Color.Transparent)
                        .clickable { activeSection = sec }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(sec.icon, contentDescription = null, tint = if (selected) colors.accent else colors.textSecondary, modifier = Modifier.size(18.dp))
                    Text(sec.label, color = colors.textPrimary, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }

        Box(Modifier.width(1.dp).fillMaxHeight().background(colors.divider))

        // Right Settings Detail Pane
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            WinButton(
                                text = if (status.isDefaultLauncher) "Default Launcher Active" else "Set Windows 11 as Default Home",
                                accent = !status.isDefaultLauncher
                            ) {
                                viewModel.systemController.openDefaultLauncherChooser()
                            }
                        }
                    }

                    item {
                        SettingsToggleCard(
                            title = "Multitasking — Launch Android Apps in Freeform Windows",
                            subtitle = "Uses Android 14/15 Freeform launch bounds on Blackview Tab 60 Pro (enable 'Enable freeform windows' in Android Developer Options for full multi-window support)",
                            checked = cfg.launchAndroidInFreeform,
                            onCheckedChange = { checked ->
                                viewModel.updateConfig { it.copy(launchAndroidInFreeform = checked) }
                            }
                        )
                    }

                    item {
                        SettingsCard(
                            title = "Android Freeform & PC Mode Setup",
                            subtitle = "Open Android Developer Options to enable 'Enable freeform windows' & 'Force activities to be resizable' for windowed Android apps."
                        ) {
                            WinButton("Open Developer Options", accent = false) {
                                viewModel.systemController.openDeveloperOptions()
                            }
                        }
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
                            title = "Fluent Glass Transparency (Performance Toggle)",
                            subtitle = "Turn off for Maximum FPS Fast Mode on Unisoc T606 tablets",
                            checked = cfg.transparencyEnabled,
                            onCheckedChange = { v -> viewModel.updateConfig { it.copy(transparencyEnabled = v) } }
                        )
                    }
                }

                SettingsSection.PERSONALIZATION -> {
                    item {
                        SettingsToggleCard(
                            title = "Dark Mode",
                            subtitle = "Switch between Windows 11 Dark and Light Fluent themes",
                            checked = cfg.darkTheme,
                            onCheckedChange = { viewModel.toggleDarkTheme(it) }
                        )
                    }

                    item {
                        SettingsCard(
                            title = "Accent Color",
                            subtitle = "Applied to active taskbar pills, highlights, toggles, and focus outlines"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Win11AccentPreset.entries.forEach { preset ->
                                    val swatch = if (cfg.darkTheme) preset.darkAccent else preset.lightAccent
                                    val selected = cfg.accentPreset == preset
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(if (selected) 2.5.dp else 1.dp, if (selected) colors.textPrimary else colors.divider, CircleShape)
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
                            title = "Windows 11 Wallpapers",
                            subtitle = "Choose a built-in Fluent wallpaper or pick a photo from your tablet"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                WinButton("Browse Tablet Gallery for Custom Wallpaper", accent = true) {
                                    pickWallpaperLauncher.launch(arrayOf("image/*"))
                                }
                            }
                        }
                    }

                    item {
                        SettingsCard(
                            title = "Taskbar Alignment",
                            subtitle = "Windows 11 default Centered or Classic Left-aligned"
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
                            title = "Desktop Icon Size",
                            subtitle = "Adjust spacing and readability for your 1280×800 display"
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
                                .height(36.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.inputBg)
                                .border(1.dp, colors.divider, RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.weight(1f)) {
                                if (appFilter.isEmpty()) Text("Filter ${viewModel.installedApps.size} installed Android apps...", color = colors.textSecondary, fontSize = 12.sp)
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
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
                        ) {
                            AndroidAppListRow(app = app, viewModel = viewModel)
                        }
                    }
                }

                SettingsSection.DEVICES -> {
                    item {
                        SettingsCard("Wi-Fi", if (status.wifiConnected) "Connected to ${status.wifiSsid} (${status.ipAddress})" else "Disconnected") {
                            WinButton("Manage Wi-Fi", accent = false) {
                                viewModel.systemController.openSystemSettings(Settings.ACTION_WIFI_SETTINGS)
                            }
                        }
                    }
                    item {
                        SettingsCard("Bluetooth", "Pair Bluetooth keyboard, mouse, and stylus for desktop mode") {
                            WinButton("Bluetooth Settings", accent = false) {
                                viewModel.systemController.openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
                            }
                        }
                    }
                    item {
                        SettingsCard("Keyboard Shortcuts", "Hardware keyboard shortcuts supported directly in Windows 11 Launcher") {
                            Text(
                                "• Win / Meta: Toggle Start Menu\n• Alt + Tab: Switch open windows\n• Win + D: Show / Restore Desktop\n• Win + E: Open File Explorer\n• Win + I: Open Settings\n• Win + L: Lock Screen\n• Alt + F4: Close active window\n• Win + Left / Right: Snap window 50/50",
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
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.inputBg)
                                    .border(1.dp, colors.divider, RoundedCornerShape(6.dp))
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
                            title = "Windows 11 Launcher for Android Tablet",
                            subtitle = "Package: ${BuildConfig.APPLICATION_ID}\nVersion: ${BuildConfig.VERSION_NAME} (24H2 Fluent Edition)\nOptimized for: Blackview Tab 60 Pro (10.1\" 1280×800 IPS • Unisoc T606 • Android 14/15)"
                        ) {
                            WinButton("Open Android System Settings", accent = false) {
                                viewModel.systemController.openSystemSettings()
                            }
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
            .clip(RoundedCornerShape(8.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.divider, RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(Brush.linearGradient(wp.previewColors))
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
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceCard)
            .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceCard)
            .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = colors.textSecondary, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.accentText,
                checkedTrackColor = colors.accent
            )
        )
    }
}

@Composable
private fun WinButton(text: String, accent: Boolean, onClick: () -> Unit) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (accent) colors.accent else colors.windowSidebarBg)
            .border(1.dp, colors.divider, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            color = if (accent) colors.accentText else colors.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun WinChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) colors.accent else colors.windowSidebarBg)
            .border(1.dp, if (selected) colors.accent else colors.divider, RoundedCornerShape(6.dp))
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
