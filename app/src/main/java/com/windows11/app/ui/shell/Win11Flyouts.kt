package com.windows11.app.ui.shell

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturb
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.R
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.ui.components.BuiltInAppIcon
import com.windows11.app.ui.components.Win11BatteryHorizontalGlyph
import com.windows11.app.ui.components.Win11ResourceIcon
import com.windows11.app.ui.components.Win11Slider
import com.windows11.app.ui.components.Win11VolumeGlyph
import com.windows11.app.ui.components.Win11Wallpaper
import com.windows11.app.ui.components.Win11WallpaperView
import com.windows11.app.viewmodel.DesktopViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun Win11QuickSettingsFlyout(
    viewModel: DesktopViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    val cfg = viewModel.config
    val status = viewModel.systemStatus

    var brightnessSlider by remember(status.brightnessPercent) { mutableFloatStateOf(status.brightnessPercent.toFloat()) }
    var volumeSlider by remember(status.volumePercent) { mutableFloatStateOf(status.volumePercent.toFloat()) }

    Surface(
        modifier = modifier.width(356.dp),
        shape = RoundedCornerShape(10.dp),
        color = colors.flyoutBg,
        border = BorderStroke(1.dp, colors.flyoutBorder),
        shadowElevation = 22.dp
    ) {
        Column {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // 2x3 Authentic Windows 11 Quick Toggle Grid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        icon = Icons.Rounded.Wifi,
                        label = if (status.wifiConnected) status.wifiSsid.take(12) else "Wi-Fi",
                        active = status.wifiConnected,
                        hasArrow = true,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.systemController.openSystemSettings(Settings.ACTION_WIFI_SETTINGS) }
                    )
                    QuickTile(
                        icon = Icons.Rounded.Bluetooth,
                        label = "Bluetooth",
                        active = status.bluetoothEnabled,
                        hasArrow = true,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.systemController.openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS) }
                    )
                    QuickTile(
                        icon = if (cfg.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        label = if (cfg.darkTheme) "Dark theme" else "Light theme",
                        active = cfg.darkTheme,
                        hasArrow = false,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.toggleDarkTheme(!cfg.darkTheme) }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        icon = Icons.Rounded.Nightlight,
                        label = "Night light",
                        active = cfg.nightLightEnabled,
                        hasArrow = false,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.updateConfig { it.copy(nightLightEnabled = !it.nightLightEnabled) } }
                    )
                    QuickTile(
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        label = "Windowed apps",
                        active = cfg.launchAndroidInFreeform,
                        hasArrow = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.updateConfig { it.copy(launchAndroidInFreeform = !it.launchAndroidInFreeform) }
                            viewModel.showToast(
                                if (!cfg.launchAndroidInFreeform) "Android apps open in Windows 11 mode"
                                else "Android apps open fullscreen"
                            )
                        }
                    )
                    QuickTile(
                        icon = Icons.Rounded.Speed,
                        label = if (cfg.transparencyEnabled) "Fluent glass" else "Fast mode",
                        active = cfg.transparencyEnabled,
                        hasArrow = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.updateConfig { it.copy(transparencyEnabled = !it.transparencyEnabled) }
                        }
                    )
                }

                Spacer(Modifier.height(2.dp))

                // Genuine WinUI 3 Brightness Slider
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Brightness6, contentDescription = "Brightness", tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                    Win11Slider(
                        value = brightnessSlider,
                        onValueChange = {
                            brightnessSlider = it
                            val ok = viewModel.systemController.setBrightnessPercent(it.toInt())
                            if (!ok) {
                                viewModel.showToast("Allow 'Modify system settings' for hardware brightness")
                                viewModel.systemController.requestWriteSettingsPermission()
                            }
                        },
                        valueRange = 5f..100f,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Genuine WinUI 3 Volume Slider
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Win11VolumeGlyph(volumePercent = volumeSlider.toInt(), tint = colors.textPrimary, size = 16.dp)
                    Win11Slider(
                        value = volumeSlider,
                        onValueChange = {
                            volumeSlider = it
                            viewModel.systemController.setVolumePercent(it.toInt())
                        },
                        valueRange = 0f..100f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Darker Windows 11 Quick Settings Footer Bar
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(if (colors.isDark) Color(0xFF17191F) else Color(0xFFE6ECF4))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Win11BatteryHorizontalGlyph(
                        percent = status.batteryPercent,
                        isCharging = status.isCharging,
                        tint = colors.textPrimary
                    )
                    Text(
                        text = "${status.batteryPercent}%",
                        color = colors.textPrimary,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .clickable { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS) },
                    contentAlignment = Alignment.Center
                ) {
                    Win11ResourceIcon(resId = R.drawable.win11_ic_settings, contentDescription = "Settings", size = 16.dp)
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    hasArrow: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalWin11Colors.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(if (active) colors.accent else colors.surfaceCard)
                .border(1.dp, colors.divider, RoundedCornerShape(5.dp))
                .clickable { onClick() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) colors.accentText else colors.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (hasArrow) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(22.dp)
                        .background(if (active) colors.accentText.copy(alpha = 0.25f) else colors.divider)
                )
                Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (active) colors.accentText else colors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = colors.textPrimary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun Win11NotificationsAndCalendarFlyout(
    viewModel: DesktopViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    var monthOffset by remember { mutableIntStateOf(0) }
    val cal = remember(monthOffset) {
        Calendar.getInstance().apply { add(Calendar.MONTH, monthOffset) }
    }
    val todayCal = remember { Calendar.getInstance() }
    val headerDate = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date()) }
    val monthTitle = remember(monthOffset) { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time) }

    val liveAndroidNotifs by com.windows11.app.data.SystemBridge.liveNotifications.collectAsState()
    val notifListenerEnabled = viewModel.systemController.isNotificationListenerEnabled()

    Column(
        modifier = modifier.width(344.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.flyoutBg,
            border = BorderStroke(1.dp, colors.flyoutBorder),
            shadowElevation = 20.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Notifications (${liveAndroidNotifs.size + viewModel.notifications.size})",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.DoNotDisturb,
                            contentDescription = "Do not disturb",
                            tint = if (viewModel.config.doNotDisturb) colors.accent else colors.textSecondary,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable {
                                    viewModel.updateConfig { it.copy(doNotDisturb = !it.doNotDisturb) }
                                }
                        )
                        if (liveAndroidNotifs.isNotEmpty() || viewModel.notifications.isNotEmpty()) {
                            Text(
                                text = "Clear all",
                                color = colors.accent,
                                fontSize = 11.sp,
                                modifier = Modifier.clickable {
                                    com.windows11.app.data.SystemBridge.cancelAllNotifications()
                                    viewModel.clearNotifications()
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (!notifListenerEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.accentLight)
                            .clickable { viewModel.systemController.openNotificationListenerSettings() }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Show real Android notifications here", color = colors.textPrimary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text("Enable", color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(6.dp))
                }
                if (liveAndroidNotifs.isEmpty() && viewModel.notifications.isEmpty()) {
                    Text(
                        text = "No new notifications",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        liveAndroidNotifs.take(4).forEach { notif ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.surfaceCard)
                                    .clickable {
                                        viewModel.dismissFlyouts()
                                        val opened = runCatching { notif.contentIntent?.send(); true }.getOrDefault(false)
                                        if (!opened) viewModel.launchAndroidApp(notif.packageName)
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                com.windows11.app.ui.components.AndroidAppIcon(
                                    packageName = notif.packageName,
                                    viewModel = viewModel,
                                    size = 24.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(notif.appName, color = colors.accent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    Text(notif.title, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (notif.text.isNotBlank()) {
                                        Text(notif.text, color = colors.textSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (notif.isClearable) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Dismiss",
                                        tint = colors.textSecondary,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { com.windows11.app.data.SystemBridge.cancelNotification(notif.key) }
                                    )
                                }
                            }
                        }
                        viewModel.notifications.take(2).forEach { notif ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.surfaceCard)
                                    .padding(10.dp)
                            ) {
                                Text(notif.appName, color = colors.accent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Text(notif.title, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text(notif.message, color = colors.textSecondary, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.flyoutBg,
            border = BorderStroke(1.dp, colors.flyoutBorder),
            shadowElevation = 20.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(headerDate, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(monthTitle, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Row {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = "Prev month",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp).clickable { monthOffset-- }
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Next month",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp).clickable { monthOffset++ }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                val daysOfWeek = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
                Row(modifier = Modifier.fillMaxWidth()) {
                    daysOfWeek.forEach { d ->
                        Text(
                            text = d,
                            color = colors.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                val firstDayCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                val startOffset = firstDayCal.get(Calendar.DAY_OF_WEEK) - 1
                val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val cells = buildList<Int?> {
                    repeat(startOffset) { add(null) }
                    for (d in 1..daysInMonth) add(d)
                    while (size % 7 != 0) add(null)
                }
                cells.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        week.forEach { day ->
                            val isToday = day != null &&
                                cal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR) &&
                                cal.get(Calendar.MONTH) == todayCal.get(Calendar.MONTH) &&
                                day == todayCal.get(Calendar.DAY_OF_MONTH)
                            Box(
                                modifier = Modifier.weight(1f).height(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (isToday) colors.accent else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = day.toString(),
                                            color = if (isToday) colors.accentText else colors.textPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Win11WidgetsBoard(
    viewModel: DesktopViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    val status = viewModel.systemStatus
    val nowTime = remember { SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()) }
    val ramProgress = (status.ramUsedMb.toFloat() / status.ramTotalMb.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val storageProgress = (status.storageUsedGb / status.storageTotalGb.coerceAtLeast(1f)).coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .width(380.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(10.dp),
        color = colors.flyoutBg,
        border = BorderStroke(1.dp, colors.flyoutBorder),
        shadowElevation = 22.dp
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(nowTime, color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Text("Widgets", color = colors.textSecondary, fontSize = 12.sp)
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.flyoutCardBg,
                    border = BorderStroke(1.dp, colors.divider)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Weather", color = colors.textSecondary, fontSize = 11.sp)
                            Text("29°C", color = colors.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                            Text("Mostly Sunny • Sri Lanka", color = colors.textSecondary, fontSize = 11.sp)
                        }
                        Win11ResourceIcon(resId = R.drawable.win11_ic_weather, contentDescription = null, size = 48.dp)
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.flyoutCardBg,
                    border = BorderStroke(1.dp, colors.divider)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(status.deviceModel, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Task Manager",
                                color = colors.accent,
                                fontSize = 11.sp,
                                modifier = Modifier.clickable { viewModel.openBuiltInApp(BuiltInAppId.TASK_MANAGER) }
                            )
                        }
                        Text("RAM: ${status.ramUsedMb} MB / ${status.ramTotalMb} MB", color = colors.textSecondary, fontSize = 11.sp)
                        LinearProgressIndicator(
                            progress = { ramProgress },
                            color = colors.accent,
                            trackColor = colors.divider,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                        )
                        Text(
                            String.format(Locale.US, "Storage: %.1f GB / %.1f GB", status.storageUsedGb, status.storageTotalGb),
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                        LinearProgressIndicator(
                            progress = { storageProgress },
                            color = Color(0xFF6CCB5F),
                            trackColor = colors.divider,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                        )
                        Text(
                            "Battery: ${status.batteryPercent}% • ${String.format(Locale.US, "%.1f°C", status.batteryTempC)} • ${status.cpuCores} Cores",
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (colors.isDark) Color(0xFF3A3520) else Color(0xFFFFF6C2),
                    border = BorderStroke(1.dp, colors.divider)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Sticky Notes",
                            color = if (colors.isDark) Color(0xFFFFE07D) else Color(0xFF6B5600),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        BasicTextField(
                            value = viewModel.config.quickNoteText,
                            onValueChange = { txt -> viewModel.updateConfig { it.copy(quickNoteText = txt) } },
                            textStyle = TextStyle(
                                color = if (colors.isDark) Color(0xFFFFF6D6) else Color(0xFF2B2400),
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            ),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth().height(110.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Win11TaskViewOverlay(
    viewModel: DesktopViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    val currentDesktopWindows = viewModel.windows.filter { it.desktopIndex == viewModel.currentDesktopIndex }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xCC0A0D14))
            .clickable { viewModel.dismissFlyouts() }
            .padding(24.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Desktop ${viewModel.currentDesktopIndex + 1}",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val desktopGroups = viewModel.snapGroups.filter { grp ->
                    grp.desktopIndex == viewModel.currentDesktopIndex &&
                        grp.windowIds.count { id -> viewModel.windows.any { it.id == id } } >= 2
                }
                if (desktopGroups.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Snap Groups (Tap to restore side-by-side)", color = Color(0xFFB5BECB), fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(desktopGroups, key = { it.id }) { grp ->
                            val grpWins = grp.windowIds.mapNotNull { id -> viewModel.windows.firstOrNull { it.id == id } }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.flyoutBg,
                                border = BorderStroke(1.5.dp, colors.accent),
                                modifier = Modifier
                                    .width(230.dp)
                                    .height(72.dp)
                                    .clickable { viewModel.restoreSnapGroup(grp) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    grpWins.take(3).forEach { w ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(colors.windowBg)
                                                .padding(4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            BuiltInAppIcon(w.appId, size = 20.dp)
                                            Text(w.title, color = colors.textPrimary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (currentDesktopWindows.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No open windows on Desktop ${viewModel.currentDesktopIndex + 1}", color = Color(0xFFB5BECB), fontSize = 14.sp)
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(currentDesktopWindows, key = { it.id }) { win ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.flyoutBg,
                                border = BorderStroke(
                                    1.5.dp,
                                    if (win.id == viewModel.activeWindowId) colors.accent else colors.flyoutBorder
                                ),
                                modifier = Modifier
                                    .width(230.dp)
                                    .height(155.dp)
                                    .clickable {
                                        viewModel.focusWindow(win.id)
                                        viewModel.dismissFlyouts()
                                    }
                            ) {
                                Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            BuiltInAppIcon(win.appId, size = 18.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                win.title,
                                                color = colors.textPrimary,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.width(140.dp)
                                            )
                                        }
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Close",
                                            tint = colors.textSecondary,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { viewModel.closeWindow(win.id) }
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(top = 10.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.windowBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BuiltInAppIcon(win.appId, size = 44.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until viewModel.desktopCount) {
                    val selected = i == viewModel.currentDesktopIndex
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) colors.accent.copy(alpha = 0.25f) else colors.flyoutBg,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.flyoutBorder),
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .width(136.dp)
                            .height(74.dp)
                            .clickable {
                                viewModel.currentDesktopIndex = i
                                viewModel.dismissFlyouts()
                            }
                    ) {
                        Box(Modifier.fillMaxSize().padding(8.dp)) {
                            Text("Desktop ${i + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.align(Alignment.TopStart))
                            Text("${viewModel.windows.count { it.desktopIndex == i }} windows", color = Color(0xFFB5BECB), fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomStart))
                            if (viewModel.desktopCount > 1) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Remove desktop",
                                    tint = Color(0xFFB5BECB),
                                    modifier = Modifier.size(15.dp).align(Alignment.TopEnd).clickable { viewModel.removeVirtualDesktop(i) }
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.flyoutBg,
                    border = BorderStroke(1.dp, colors.flyoutBorder),
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .width(110.dp)
                        .height(74.dp)
                        .clickable { viewModel.addVirtualDesktop() }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "New desktop", tint = Color.White)
                        Text("New desktop", color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun Win11AltTabOverlay(viewModel: DesktopViewModel) {
    val colors = LocalWin11Colors.current
    val open = viewModel.windows.filter { it.desktopIndex == viewModel.currentDesktopIndex }
    if (open.isEmpty()) return

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.flyoutBg,
            border = BorderStroke(1.dp, colors.flyoutBorder),
            shadowElevation = 24.dp
        ) {
            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                open.forEachIndexed { idx, win ->
                    val focused = idx == viewModel.altTabIndex
                    Column(
                        modifier = Modifier
                            .width(120.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (focused) colors.accentLight else colors.surfaceCard)
                            .border(if (focused) 2.dp else 1.dp, if (focused) colors.accent else colors.divider, RoundedCornerShape(6.dp))
                            .clickable {
                                viewModel.focusWindow(win.id)
                                viewModel.dismissFlyouts()
                            }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BuiltInAppIcon(win.appId, size = 34.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(win.title, color = colors.textPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun Win11LockScreen(
    viewModel: DesktopViewModel,
    onUnlock: () -> Unit
) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val timeStr = remember(now / 1000L) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)) }
    val dateStr = remember(now / 60000L) { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date(now)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onUnlock() }
    ) {
        Win11WallpaperView(
            wallpaper = Win11Wallpaper.fromId(viewModel.config.wallpaperId),
            customWallpaperUri = viewModel.config.customWallpaperUri,
            useLockWallpaper = true
        )
        Box(modifier = Modifier.fillMaxSize().background(Color(0x38000000)))

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = timeStr,
                color = Color.White,
                fontSize = 86.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-2).sp
            )
            Text(
                text = dateStr,
                color = Color.White.copy(alpha = 0.94f),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 52.dp)
                .clickable { onUnlock() },
            shape = RoundedCornerShape(6.dp),
            color = Color(0x70000000),
            border = BorderStroke(1.dp, Color(0x44FFFFFF))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text("Sign in", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
