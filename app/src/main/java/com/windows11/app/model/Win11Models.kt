package com.windows11.app.model

import androidx.compose.runtime.Immutable
import com.windows11.app.theme.Win11AccentPreset

enum class BuiltInAppId(
    val title: String,
    val defaultWidthDp: Float,
    val defaultHeightDp: Float,
    val category: String
) {
    THIS_PC("This PC", 760f, 500f, "System"),
    FILE_EXPLORER("File Explorer", 780f, 510f, "System"),
    EDGE("Microsoft Edge", 860f, 550f, "Internet"),
    NOTEPAD("Notepad", 620f, 440f, "Productivity"),
    CALCULATOR("Calculator", 340f, 500f, "Utilities"),
    SETTINGS("Settings", 820f, 530f, "System"),
    TERMINAL("Terminal", 680f, 440f, "Developer"),
    PHOTOS("Photos", 760f, 510f, "Media"),
    CLOCK("Clock", 620f, 440f, "Utilities"),
    PAINT("Paint", 780f, 520f, "Creativity"),
    RECYCLE_BIN("Recycle Bin", 660f, 440f, "System"),
    TASK_MANAGER("Task Manager", 740f, 490f, "System"),
    STORE("Microsoft Store", 820f, 530f, "Apps");

    companion object {
        fun fromName(name: String): BuiltInAppId? = entries.firstOrNull { it.name == name }
    }
}

@Immutable
data class InstalledAndroidApp(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean = false
)

enum class DesktopItemType { BUILT_IN, ANDROID_APP, FOLDER, TEXT_FILE }

@Immutable
data class DesktopItem(
    val id: String,
    val label: String,
    val type: DesktopItemType,
    val builtInAppId: BuiltInAppId? = null,
    val androidPackage: String? = null,
    val filePath: String? = null
)

@Immutable
data class RecycleBinEntry(
    val id: String,
    val label: String,
    val originalPath: String?,
    val deletedAtMillis: Long,
    val desktopItem: DesktopItem? = null
)

enum class SnapRegion {
    NONE,
    LEFT_HALF,
    RIGHT_HALF,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    LEFT_TWO_THIRDS,
    RIGHT_ONE_THIRD,
    COL_LEFT,
    COL_CENTER,
    COL_RIGHT,
    RIGHT_TOP_THIRD,
    RIGHT_BOTTOM_THIRD,
    MAXIMIZED
}

@Immutable
data class SnapGroup(
    val id: String,
    val windowIds: List<String>,
    val desktopIndex: Int
)

data class Win11MenuEntry(
    val label: String,
    val shortcut: String? = null,
    val destructive: Boolean = false,
    val isDivider: Boolean = false,
    val onClick: () -> Unit = {}
)

data class Win11MenuRequest(
    val xDp: Float,
    val yDp: Float,
    val entries: List<Win11MenuEntry>
)

@Immutable
data class WinWindow(
    val id: String,
    val appId: BuiltInAppId,
    val title: String,
    val desktopIndex: Int = 0,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val savedX: Float = xDp,
    val savedY: Float = yDp,
    val savedWidth: Float = widthDp,
    val savedHeight: Float = heightDp,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val snapRegion: SnapRegion = SnapRegion.NONE,
    val zIndex: Int = 0,
    val launchArg: String? = null
)

enum class ActiveFlyout {
    NONE,
    START_MENU,
    SEARCH,
    WIDGETS,
    QUICK_SETTINGS,
    NOTIFICATIONS,
    TASK_VIEW,
    ALT_TAB
}

enum class DesktopIconSize(val label: String, val tileDp: Int, val iconDp: Int) {
    SMALL("Small icons", 66, 30),
    MEDIUM("Medium icons", 80, 38),
    LARGE("Large icons", 96, 46)
}

enum class OrientationMode(val label: String) {
    LANDSCAPE("Landscape (Desktop)"),
    AUTO("Auto-rotate"),
    PORTRAIT("Portrait")
}

@Immutable
data class WinNotification(
    val id: String,
    val appName: String,
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Immutable
data class SystemStatus(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 30f,
    val wifiConnected: Boolean = false,
    val wifiSsid: String = "Wi-Fi",
    val bluetoothEnabled: Boolean = false,
    val volumePercent: Int = 65,
    val brightnessPercent: Int = 70,
    val ramUsedMb: Long = 1800,
    val ramTotalMb: Long = 4096,
    val storageUsedGb: Float = 32f,
    val storageTotalGb: Float = 128f,
    val cpuCores: Int = 8,
    val deviceModel: String = "Blackview Tab 60 Pro",
    val androidVersion: String = "14",
    val ipAddress: String = "127.0.0.1",
    val isDefaultLauncher: Boolean = false
)

@Immutable
data class LauncherConfig(
    val darkTheme: Boolean = true,
    val accentPreset: Win11AccentPreset = Win11AccentPreset.WindowsBlue,
    val wallpaperId: String = "bloom_dark",
    val customWallpaperUri: String? = null,
    val taskbarCentered: Boolean = true,
    val transparencyEnabled: Boolean = true,
    val iconSize: DesktopIconSize = DesktopIconSize.MEDIUM,
    val use24HourClock: Boolean = false,
    val showSeconds: Boolean = false,
    val launchAndroidInFreeform: Boolean = true,
    val systemWideTaskbarEnabled: Boolean = true,
    val blockAndroidSystemUiOnLoad: Boolean = true,
    val autoPinOnStartup: Boolean = false,
    val snapWindowsEnabled: Boolean = true,
    val snapBarOnTopDrag: Boolean = true,
    val snapAssistEnabled: Boolean = true,
    val titleBarShakeEnabled: Boolean = true,
    val orientationMode: OrientationMode = OrientationMode.LANDSCAPE,
    val userName: String = "Tab 60 Pro",
    val nightLightEnabled: Boolean = false,
    val doNotDisturb: Boolean = false,
    val pinnedTaskbarIds: List<String> = listOf(
        "builtin:FILE_EXPLORER",
        "builtin:EDGE",
        "builtin:NOTEPAD",
        "builtin:STORE",
        "builtin:SETTINGS",
        "builtin:TERMINAL"
    ),
    val pinnedStartIds: List<String> = listOf(
        "builtin:EDGE",
        "builtin:FILE_EXPLORER",
        "builtin:SETTINGS",
        "builtin:STORE",
        "builtin:NOTEPAD",
        "builtin:CALCULATOR",
        "builtin:PHOTOS",
        "builtin:TERMINAL",
        "builtin:PAINT",
        "builtin:CLOCK",
        "builtin:TASK_MANAGER",
        "builtin:THIS_PC"
    ),
    val quickNoteText: String = "Welcome to Windows 11 on Blackview Tab 60 Pro!\n• Drag any window to the top edge for the Snap Bar\n• Drag to corners/sides to trigger Snap Assist\n• Shake a title bar to minimize other windows\n• Press Win+Z for Snap Layouts"
)
