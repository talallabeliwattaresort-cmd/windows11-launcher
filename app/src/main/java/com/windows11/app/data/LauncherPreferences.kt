package com.windows11.app.data

import android.content.Context
import android.content.SharedPreferences
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.model.DesktopIconSize
import com.windows11.app.model.DesktopItem
import com.windows11.app.model.DesktopItemType
import com.windows11.app.model.LauncherConfig
import com.windows11.app.model.OrientationMode
import com.windows11.app.theme.Win11AccentPreset

class LauncherPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("win11_launcher_prefs", Context.MODE_PRIVATE)

    fun loadConfig(): LauncherConfig {
        val defaultCfg = LauncherConfig()
        val accentName = prefs.getString("accent_preset", defaultCfg.accentPreset.name)
        val iconSizeName = prefs.getString("icon_size", defaultCfg.iconSize.name)
        val orientationName = prefs.getString("orientation_mode", defaultCfg.orientationMode.name)
        val pinnedTaskbarRaw = prefs.getString("pinned_taskbar", null)
        val pinnedStartRaw = prefs.getString("pinned_start", null)

        return LauncherConfig(
            darkTheme = prefs.getBoolean("dark_theme", defaultCfg.darkTheme),
            accentPreset = Win11AccentPreset.entries.firstOrNull { it.name == accentName }
                ?: defaultCfg.accentPreset,
            wallpaperId = prefs.getString("wallpaper_id", defaultCfg.wallpaperId)
                ?: defaultCfg.wallpaperId,
            customWallpaperUri = prefs.getString("custom_wallpaper_uri", null),
            taskbarCentered = prefs.getBoolean("taskbar_centered", defaultCfg.taskbarCentered),
            transparencyEnabled = prefs.getBoolean("transparency_enabled", defaultCfg.transparencyEnabled),
            iconSize = DesktopIconSize.entries.firstOrNull { it.name == iconSizeName }
                ?: defaultCfg.iconSize,
            use24HourClock = prefs.getBoolean("use_24h_clock", defaultCfg.use24HourClock),
            showSeconds = prefs.getBoolean("show_seconds", defaultCfg.showSeconds),
            launchAndroidInFreeform = prefs.getBoolean("freeform_launch", defaultCfg.launchAndroidInFreeform),
            systemWideTaskbarEnabled = prefs.getBoolean("system_wide_taskbar", defaultCfg.systemWideTaskbarEnabled),
            blockAndroidSystemUiOnLoad = prefs.getBoolean("block_android_ui", defaultCfg.blockAndroidSystemUiOnLoad),
            autoPinOnStartup = prefs.getBoolean("auto_pin_startup", defaultCfg.autoPinOnStartup),
            snapWindowsEnabled = prefs.getBoolean("snap_windows", defaultCfg.snapWindowsEnabled),
            snapBarOnTopDrag = prefs.getBoolean("snap_bar_top", defaultCfg.snapBarOnTopDrag),
            snapAssistEnabled = prefs.getBoolean("snap_assist", defaultCfg.snapAssistEnabled),
            titleBarShakeEnabled = prefs.getBoolean("title_bar_shake", defaultCfg.titleBarShakeEnabled),
            orientationMode = OrientationMode.entries.firstOrNull { it.name == orientationName }
                ?: defaultCfg.orientationMode,
            userName = prefs.getString("user_name", defaultCfg.userName) ?: defaultCfg.userName,
            nightLightEnabled = prefs.getBoolean("night_light", false),
            doNotDisturb = prefs.getBoolean("dnd", false),
            pinnedTaskbarIds = pinnedTaskbarRaw?.split("|")?.filter { it.isNotBlank() }
                ?: defaultCfg.pinnedTaskbarIds,
            pinnedStartIds = pinnedStartRaw?.split("|")?.filter { it.isNotBlank() }
                ?: defaultCfg.pinnedStartIds,
            quickNoteText = prefs.getString("quick_note", defaultCfg.quickNoteText)
                ?: defaultCfg.quickNoteText
        )
    }

    fun saveConfig(config: LauncherConfig) {
        prefs.edit()
            .putBoolean("dark_theme", config.darkTheme)
            .putString("accent_preset", config.accentPreset.name)
            .putString("wallpaper_id", config.wallpaperId)
            .putString("custom_wallpaper_uri", config.customWallpaperUri)
            .putBoolean("taskbar_centered", config.taskbarCentered)
            .putBoolean("transparency_enabled", config.transparencyEnabled)
            .putString("icon_size", config.iconSize.name)
            .putBoolean("use_24h_clock", config.use24HourClock)
            .putBoolean("show_seconds", config.showSeconds)
            .putBoolean("freeform_launch", config.launchAndroidInFreeform)
            .putBoolean("system_wide_taskbar", config.systemWideTaskbarEnabled)
            .putBoolean("block_android_ui", config.blockAndroidSystemUiOnLoad)
            .putBoolean("auto_pin_startup", config.autoPinOnStartup)
            .putBoolean("snap_windows", config.snapWindowsEnabled)
            .putBoolean("snap_bar_top", config.snapBarOnTopDrag)
            .putBoolean("snap_assist", config.snapAssistEnabled)
            .putBoolean("title_bar_shake", config.titleBarShakeEnabled)
            .putString("orientation_mode", config.orientationMode.name)
            .putString("user_name", config.userName)
            .putBoolean("night_light", config.nightLightEnabled)
            .putBoolean("dnd", config.doNotDisturb)
            .putString("pinned_taskbar", config.pinnedTaskbarIds.joinToString("|"))
            .putString("pinned_start", config.pinnedStartIds.joinToString("|"))
            .putString("quick_note", config.quickNoteText)
            .apply()
    }

    fun loadDesktopItems(): List<DesktopItem> {
        val raw = prefs.getString("desktop_items_v1", null) ?: return defaultDesktopItems()
        val parsed = raw.split("\n").mapNotNull { line ->
            val parts = line.split("\t")
            if (parts.size < 4) return@mapNotNull null
            val type = runCatching { DesktopItemType.valueOf(parts[2]) }.getOrNull() ?: return@mapNotNull null
            DesktopItem(
                id = parts[0],
                label = parts[1],
                type = type,
                builtInAppId = parts.getOrNull(3)?.takeIf { it.isNotBlank() }?.let { BuiltInAppId.fromName(it) },
                androidPackage = parts.getOrNull(4)?.takeIf { it.isNotBlank() },
                filePath = parts.getOrNull(5)?.takeIf { it.isNotBlank() }
            )
        }
        return parsed.ifEmpty { defaultDesktopItems() }
    }

    fun saveDesktopItems(items: List<DesktopItem>) {
        val serialized = items.joinToString("\n") { item ->
            listOf(
                item.id,
                item.label.replace("\t", " ").replace("\n", " "),
                item.type.name,
                item.builtInAppId?.name.orEmpty(),
                item.androidPackage.orEmpty(),
                item.filePath.orEmpty()
            ).joinToString("\t")
        }
        prefs.edit().putString("desktop_items_v1", serialized).apply()
    }

    fun loadRecentApps(): List<String> {
        return prefs.getString("recent_apps", "")?.split("|")?.filter { it.isNotBlank() } ?: emptyList()
    }

    fun saveRecentApps(recents: List<String>) {
        prefs.edit().putString("recent_apps", recents.take(12).joinToString("|")).apply()
    }

    fun defaultDesktopItems(): List<DesktopItem> = listOf(
        DesktopItem("desk_this_pc", "This PC", DesktopItemType.BUILT_IN, builtInAppId = BuiltInAppId.THIS_PC),
        DesktopItem("desk_recycle", "Recycle Bin", DesktopItemType.BUILT_IN, builtInAppId = BuiltInAppId.RECYCLE_BIN),
        DesktopItem("desk_explorer", "File Explorer", DesktopItemType.BUILT_IN, builtInAppId = BuiltInAppId.FILE_EXPLORER),
        DesktopItem("desk_edge", "Microsoft Edge", DesktopItemType.BUILT_IN, builtInAppId = BuiltInAppId.EDGE),
        DesktopItem("desk_notepad", "Notepad", DesktopItemType.BUILT_IN, builtInAppId = BuiltInAppId.NOTEPAD),
        DesktopItem("desk_calc", "Calculator", DesktopItemType.BUILT_IN, builtInAppId = BuiltInAppId.CALCULATOR),
        DesktopItem("desk_settings", "Settings", DesktopItemType.BUILT_IN, builtInAppId = BuiltInAppId.SETTINGS),
        DesktopItem("desk_terminal", "Terminal", DesktopItemType.BUILT_IN, builtInAppId = BuiltInAppId.TERMINAL),
        DesktopItem("desk_paint", "Paint", DesktopItemType.BUILT_IN, builtInAppId = BuiltInAppId.PAINT),
        DesktopItem("desk_store", "Microsoft Store", DesktopItemType.BUILT_IN, builtInAppId = BuiltInAppId.STORE)
    )
}
