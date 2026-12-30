package com.windows11.app.viewmodel

import android.app.Application
import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.windows11.app.data.AndroidSystemController
import com.windows11.app.data.LauncherPreferences
import com.windows11.app.model.ActiveFlyout
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.model.DesktopIconSize
import com.windows11.app.model.DesktopItem
import com.windows11.app.model.DesktopItemType
import com.windows11.app.model.InstalledAndroidApp
import com.windows11.app.model.LauncherConfig
import com.windows11.app.model.OrientationMode
import com.windows11.app.model.RecycleBinEntry
import com.windows11.app.model.SnapRegion
import com.windows11.app.model.SystemStatus
import com.windows11.app.model.WinNotification
import com.windows11.app.model.WinWindow
import com.windows11.app.theme.Win11AccentPreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class DesktopViewModel(application: Application) : AndroidViewModel(application) {

    val systemController = AndroidSystemController(application)
    private val preferences = LauncherPreferences(application)

    var config by mutableStateOf(preferences.loadConfig())
        private set

    var systemStatus by mutableStateOf(systemController.readSystemStatus())
        private set

    var installedApps by mutableStateOf<List<InstalledAndroidApp>>(emptyList())
        private set

    val windows = mutableStateListOf<WinWindow>()
    val desktopItems = mutableStateListOf<DesktopItem>()
    val recycleBin = mutableStateListOf<RecycleBinEntry>()
    val notifications = mutableStateListOf<WinNotification>()
    val recentAppKeys = mutableStateListOf<String>()

    var activeFlyout by mutableStateOf(ActiveFlyout.NONE)
    var isLocked by mutableStateOf(false)
    var desktopCount by mutableIntStateOf(2)
    var currentDesktopIndex by mutableIntStateOf(0)
    var selectedDesktopItemId by mutableStateOf<String?>(null)
    var toastMessage by mutableStateOf<String?>(null)
    var activeWindowId by mutableStateOf<String?>(null)
    var altTabIndex by mutableIntStateOf(0)

    // Viewport dimensions (updated from Desktop Root BoxWithConstraints)
    var workspaceWidthDp by mutableStateOf(1024f)
    var workspaceHeightDp by mutableStateOf(600f)

    private var nextZIndex = 10
    private var showDesktopRestoreIds: Set<String> = emptySet()

    init {
        desktopItems.addAll(preferences.loadDesktopItems())
        recentAppKeys.addAll(preferences.loadRecentApps())
        notifications.add(
            WinNotification(
                id = "welcome_win11",
                appName = "Windows 11",
                title = "Optimized for Blackview Tab 60 Pro",
                message = "Tap Start or right-click the desktop to explore Snap Layouts, Virtual Desktops, and Freeform Android apps."
            )
        )
        refreshInstalledApps()
        startTelemetryLoop()
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                systemStatus = systemController.readSystemStatus()
                delay(4_000L)
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            installedApps = systemController.loadInstalledApps()
        }
    }

    fun refreshSystemStatus() {
        systemStatus = systemController.readSystemStatus()
    }

    suspend fun loadAndroidIcon(packageName: String): ImageBitmap? {
        return systemController.getAppIcon(packageName)
    }

    fun showToast(message: String) {
        toastMessage = message
        viewModelScope.launch {
            delay(2800L)
            if (toastMessage == message) toastMessage = null
        }
    }

    fun updateConfig(transform: (LauncherConfig) -> LauncherConfig) {
        config = transform(config)
        preferences.saveConfig(config)
    }

    fun toggleDarkTheme(dark: Boolean) {
        val nextWallpaper = when {
            dark && config.wallpaperId == "bloom_light" -> "bloom_dark"
            !dark && config.wallpaperId == "bloom_dark" -> "bloom_light"
            else -> config.wallpaperId
        }
        updateConfig { it.copy(darkTheme = dark, wallpaperId = nextWallpaper) }
    }

    fun setAccentPreset(preset: Win11AccentPreset) {
        updateConfig { it.copy(accentPreset = preset) }
    }

    fun setWallpaper(wallpaperId: String, customUri: String? = null) {
        updateConfig { it.copy(wallpaperId = wallpaperId, customWallpaperUri = customUri) }
    }

    fun setIconSize(size: DesktopIconSize) {
        updateConfig { it.copy(iconSize = size) }
    }

    fun setOrientationMode(mode: OrientationMode) {
        updateConfig { it.copy(orientationMode = mode) }
    }

    fun toggleFlyout(target: ActiveFlyout) {
        activeFlyout = if (activeFlyout == target) ActiveFlyout.NONE else target
    }

    fun dismissFlyouts() {
        if (activeFlyout != ActiveFlyout.NONE) {
            activeFlyout = ActiveFlyout.NONE
        }
    }

    // ---- Window Manager & Multitasking ----

    fun openBuiltInApp(
        appId: BuiltInAppId,
        launchArg: String? = null,
        forceNewInstance: Boolean = false
    ) {
        dismissFlyouts()
        recordRecent("builtin:${appId.name}")

        // If already open on current desktop (and not forcing new instance / new launchArg), focus or restore
        if (!forceNewInstance && launchArg == null) {
            val existing = windows.lastOrNull { it.appId == appId && it.desktopIndex == currentDesktopIndex }
            if (existing != null) {
                if (existing.isMinimized) {
                    restoreWindow(existing.id)
                } else {
                    focusWindow(existing.id)
                }
                return
            }
        }

        val maxW = (workspaceWidthDp - 24f).coerceAtLeast(320f)
        val maxH = (workspaceHeightDp - 20f).coerceAtLeast(280f)
        val w = appId.defaultWidthDp.coerceAtMost(maxW)
        val h = appId.defaultHeightDp.coerceAtMost(maxH)

        val cascadeOffset = (windows.count { it.desktopIndex == currentDesktopIndex } % 6) * 28f
        val startX = (((workspaceWidthDp - w) / 2f) + cascadeOffset - 40f).coerceIn(12f, (workspaceWidthDp - w - 12f).coerceAtLeast(12f))
        val startY = (((workspaceHeightDp - h) / 2f) + cascadeOffset - 24f).coerceIn(8f, (workspaceHeightDp - h - 8f).coerceAtLeast(8f))

        val id = UUID.randomUUID().toString()
        val window = WinWindow(
            id = id,
            appId = appId,
            title = if (appId == BuiltInAppId.THIS_PC) "File Explorer - This PC" else appId.title,
            desktopIndex = currentDesktopIndex,
            xDp = startX,
            yDp = startY,
            widthDp = w,
            heightDp = h,
            zIndex = ++nextZIndex,
            launchArg = launchArg
        )
        windows.add(window)
        activeWindowId = id
    }

    fun launchAndroidApp(packageName: String, forceFreeform: Boolean? = null) {
        dismissFlyouts()
        recordRecent("android:$packageName")
        val useFreeform = forceFreeform ?: config.launchAndroidInFreeform
        val ok = systemController.launchAndroidApp(packageName, useFreeform)
        if (!ok) {
            showToast("Unable to launch app: $packageName")
        }
    }

    fun launchByAppKey(key: String) {
        when {
            key.startsWith("builtin:") -> {
                val appId = BuiltInAppId.fromName(key.removePrefix("builtin:")) ?: return
                openBuiltInApp(appId)
            }
            key.startsWith("android:") -> {
                launchAndroidApp(key.removePrefix("android:"))
            }
        }
    }

    fun focusWindow(windowId: String) {
        val idx = windows.indexOfFirst { it.id == windowId }
        if (idx == -1) return
        val w = windows[idx]
        if (w.desktopIndex != currentDesktopIndex) {
            currentDesktopIndex = w.desktopIndex
        }
        windows[idx] = w.copy(isMinimized = false, zIndex = ++nextZIndex)
        activeWindowId = windowId
    }

    fun minimizeWindow(windowId: String) {
        val idx = windows.indexOfFirst { it.id == windowId }
        if (idx == -1) return
        windows[idx] = windows[idx].copy(isMinimized = true)
        if (activeWindowId == windowId) {
            activeWindowId = windows
                .filter { it.desktopIndex == currentDesktopIndex && !it.isMinimized }
                .maxByOrNull { it.zIndex }?.id
        }
    }

    fun restoreWindow(windowId: String) {
        focusWindow(windowId)
    }

    fun onTaskbarBuiltInClick(appId: BuiltInAppId) {
        dismissFlyouts()
        val matching = windows.filter { it.appId == appId && it.desktopIndex == currentDesktopIndex }
        if (matching.isEmpty()) {
            openBuiltInApp(appId)
            return
        }
        val top = matching.maxByOrNull { it.zIndex } ?: return
        if (!top.isMinimized && activeWindowId == top.id) {
            minimizeWindow(top.id)
        } else {
            focusWindow(top.id)
        }
    }

    fun closeWindow(windowId: String) {
        windows.removeAll { it.id == windowId }
        if (activeWindowId == windowId) {
            activeWindowId = windows
                .filter { it.desktopIndex == currentDesktopIndex && !it.isMinimized }
                .maxByOrNull { it.zIndex }?.id
        }
    }

    fun closeActiveWindow() {
        activeWindowId?.let { closeWindow(it) }
    }

    fun toggleMaximizeWindow(windowId: String) {
        val idx = windows.indexOfFirst { it.id == windowId }
        if (idx == -1) return
        val w = windows[idx]
        if (w.isMaximized || w.snapRegion != SnapRegion.NONE) {
            windows[idx] = w.copy(
                xDp = w.savedX,
                yDp = w.savedY,
                widthDp = w.savedWidth,
                heightDp = w.savedHeight,
                isMaximized = false,
                snapRegion = SnapRegion.NONE,
                zIndex = ++nextZIndex
            )
        } else {
            windows[idx] = w.copy(
                savedX = w.xDp,
                savedY = w.yDp,
                savedWidth = w.widthDp,
                savedHeight = w.heightDp,
                xDp = 0f,
                yDp = 0f,
                widthDp = workspaceWidthDp,
                heightDp = workspaceHeightDp,
                isMaximized = true,
                snapRegion = SnapRegion.MAXIMIZED,
                zIndex = ++nextZIndex
            )
        }
        activeWindowId = windowId
    }

    fun snapWindow(windowId: String, region: SnapRegion) {
        val idx = windows.indexOfFirst { it.id == windowId }
        if (idx == -1) return
        val w = windows[idx]
        val savedX = if (w.snapRegion == SnapRegion.NONE && !w.isMaximized) w.xDp else w.savedX
        val savedY = if (w.snapRegion == SnapRegion.NONE && !w.isMaximized) w.yDp else w.savedY
        val savedW = if (w.snapRegion == SnapRegion.NONE && !w.isMaximized) w.widthDp else w.savedWidth
        val savedH = if (w.snapRegion == SnapRegion.NONE && !w.isMaximized) w.heightDp else w.savedHeight

        val fullW = workspaceWidthDp.coerceAtLeast(360f)
        val fullH = workspaceHeightDp.coerceAtLeast(260f)
        val halfW = fullW / 2f
        val halfH = fullH / 2f

        val updated = when (region) {
            SnapRegion.NONE -> w.copy(
                xDp = savedX, yDp = savedY, widthDp = savedW, heightDp = savedH,
                isMaximized = false, snapRegion = SnapRegion.NONE
            )
            SnapRegion.MAXIMIZED -> w.copy(
                xDp = 0f, yDp = 0f, widthDp = fullW, heightDp = fullH,
                isMaximized = true, snapRegion = SnapRegion.MAXIMIZED
            )
            SnapRegion.LEFT_HALF -> w.copy(
                xDp = 0f, yDp = 0f, widthDp = halfW, heightDp = fullH,
                isMaximized = false, snapRegion = region
            )
            SnapRegion.RIGHT_HALF -> w.copy(
                xDp = halfW, yDp = 0f, widthDp = halfW, heightDp = fullH,
                isMaximized = false, snapRegion = region
            )
            SnapRegion.TOP_LEFT -> w.copy(
                xDp = 0f, yDp = 0f, widthDp = halfW, heightDp = halfH,
                isMaximized = false, snapRegion = region
            )
            SnapRegion.TOP_RIGHT -> w.copy(
                xDp = halfW, yDp = 0f, widthDp = halfW, heightDp = halfH,
                isMaximized = false, snapRegion = region
            )
            SnapRegion.BOTTOM_LEFT -> w.copy(
                xDp = 0f, yDp = halfH, widthDp = halfW, heightDp = halfH,
                isMaximized = false, snapRegion = region
            )
            SnapRegion.BOTTOM_RIGHT -> w.copy(
                xDp = halfW, yDp = halfH, widthDp = halfW, heightDp = halfH,
                isMaximized = false, snapRegion = region
            )
            SnapRegion.LEFT_TWO_THIRDS -> w.copy(
                xDp = 0f, yDp = 0f, widthDp = fullW * 0.65f, heightDp = fullH,
                isMaximized = false, snapRegion = region
            )
            SnapRegion.RIGHT_ONE_THIRD -> w.copy(
                xDp = fullW * 0.65f, yDp = 0f, widthDp = fullW * 0.35f, heightDp = fullH,
                isMaximized = false, snapRegion = region
            )
        }

        windows[idx] = updated.copy(
            savedX = savedX,
            savedY = savedY,
            savedWidth = savedW,
            savedHeight = savedH,
            isMinimized = false,
            zIndex = ++nextZIndex
        )
        activeWindowId = windowId
    }

    fun moveWindow(windowId: String, deltaXDp: Float, deltaYDp: Float) {
        val idx = windows.indexOfFirst { it.id == windowId }
        if (idx == -1) return
        val w = windows[idx]
        if (w.isMaximized || w.snapRegion != SnapRegion.NONE) {
            // Un-snap when dragged (exact Windows 11 Aero Snap detach!)
            val restoredW = w.savedWidth.coerceAtMost(workspaceWidthDp - 24f)
            val restoredH = w.savedHeight.coerceAtMost(workspaceHeightDp - 20f)
            val newX = (w.xDp + deltaXDp).coerceIn(-restoredW + 120f, workspaceWidthDp - 120f)
            val newY = (w.yDp + deltaYDp).coerceIn(0f, workspaceHeightDp - 44f)
            windows[idx] = w.copy(
                xDp = newX,
                yDp = newY,
                widthDp = restoredW,
                heightDp = restoredH,
                isMaximized = false,
                snapRegion = SnapRegion.NONE
            )
            return
        }
        val newX = (w.xDp + deltaXDp).coerceIn(-w.widthDp + 120f, workspaceWidthDp - 120f)
        val newY = (w.yDp + deltaYDp).coerceIn(0f, workspaceHeightDp - 44f)
        windows[idx] = w.copy(xDp = newX, yDp = newY)
    }

    fun resizeWindow(windowId: String, deltaWDp: Float, deltaHDp: Float) {
        val idx = windows.indexOfFirst { it.id == windowId }
        if (idx == -1) return
        val w = windows[idx]
        val newW = (w.widthDp + deltaWDp).coerceIn(300f, workspaceWidthDp)
        val newH = (w.heightDp + deltaHDp).coerceIn(220f, workspaceHeightDp)
        windows[idx] = w.copy(
            widthDp = newW,
            heightDp = newH,
            isMaximized = false,
            snapRegion = SnapRegion.NONE
        )
    }

    fun updateWindowTitle(windowId: String, newTitle: String) {
        val idx = windows.indexOfFirst { it.id == windowId }
        if (idx != -1 && windows[idx].title != newTitle) {
            windows[idx] = windows[idx].copy(title = newTitle)
        }
    }

    fun toggleShowDesktop() {
        dismissFlyouts()
        val visible = windows.filter { it.desktopIndex == currentDesktopIndex && !it.isMinimized }
        if (visible.isNotEmpty()) {
            showDesktopRestoreIds = visible.map { it.id }.toSet()
            visible.forEach { minimizeWindow(it.id) }
        } else if (showDesktopRestoreIds.isNotEmpty()) {
            showDesktopRestoreIds.forEach { id ->
                val idx = windows.indexOfFirst { it.id == id }
                if (idx != -1) {
                    windows[idx] = windows[idx].copy(isMinimized = false, zIndex = ++nextZIndex)
                }
            }
            activeWindowId = windows
                .filter { it.desktopIndex == currentDesktopIndex && !it.isMinimized }
                .maxByOrNull { it.zIndex }?.id
            showDesktopRestoreIds = emptySet()
        }
    }

    fun addVirtualDesktop() {
        if (desktopCount < 6) {
            desktopCount++
            currentDesktopIndex = desktopCount - 1
        }
    }

    fun removeVirtualDesktop(index: Int) {
        if (desktopCount <= 1) return
        // Move windows on that desktop to desktop 0
        for (i in windows.indices) {
            val w = windows[i]
            if (w.desktopIndex == index) {
                windows[i] = w.copy(desktopIndex = 0)
            } else if (w.desktopIndex > index) {
                windows[i] = w.copy(desktopIndex = w.desktopIndex - 1)
            }
        }
        desktopCount--
        currentDesktopIndex = currentDesktopIndex.coerceIn(0, desktopCount - 1)
    }

    // ---- Pinning, Desktop Items, Recycle Bin ----

    fun pinToTaskbar(appKey: String) {
        if (appKey in config.pinnedTaskbarIds) {
            updateConfig { it.copy(pinnedTaskbarIds = it.pinnedTaskbarIds - appKey) }
            showToast("Unpinned from Taskbar")
        } else {
            updateConfig { it.copy(pinnedTaskbarIds = it.pinnedTaskbarIds + appKey) }
            showToast("Pinned to Taskbar")
        }
    }

    fun pinToStart(appKey: String) {
        if (appKey in config.pinnedStartIds) {
            updateConfig { it.copy(pinnedStartIds = it.pinnedStartIds - appKey) }
            showToast("Unpinned from Start")
        } else {
            updateConfig { it.copy(pinnedStartIds = it.pinnedStartIds + appKey) }
            showToast("Pinned to Start")
        }
    }

    fun addAndroidAppToDesktop(app: InstalledAndroidApp) {
        if (desktopItems.any { it.androidPackage == app.packageName }) {
            showToast("${app.label} is already on Desktop")
            return
        }
        desktopItems.add(
            DesktopItem(
                id = "desk_android_${app.packageName}",
                label = app.label,
                type = DesktopItemType.ANDROID_APP,
                androidPackage = app.packageName
            )
        )
        preferences.saveDesktopItems(desktopItems)
        showToast("Added ${app.label} shortcut to Desktop")
    }

    fun createDesktopFolder() {
        val baseDir = getWin11DesktopDir()
        var idx = 1
        var folder = File(baseDir, "New folder")
        while (folder.exists()) {
            idx++
            folder = File(baseDir, "New folder ($idx)")
        }
        folder.mkdirs()
        desktopItems.add(
            DesktopItem(
                id = "desk_folder_${UUID.randomUUID()}",
                label = folder.name,
                type = DesktopItemType.FOLDER,
                filePath = folder.absolutePath
            )
        )
        preferences.saveDesktopItems(desktopItems)
        showToast("Created ${folder.name}")
    }

    fun createDesktopTextFile() {
        val baseDir = getWin11DesktopDir()
        var idx = 1
        var file = File(baseDir, "New Text Document.txt")
        while (file.exists()) {
            idx++
            file = File(baseDir, "New Text Document ($idx).txt")
        }
        runCatching { file.writeText("") }
        desktopItems.add(
            DesktopItem(
                id = "desk_txt_${UUID.randomUUID()}",
                label = file.name,
                type = DesktopItemType.TEXT_FILE,
                filePath = file.absolutePath
            )
        )
        preferences.saveDesktopItems(desktopItems)
        showToast("Created ${file.name}")
    }

    fun deleteDesktopItemToRecycleBin(item: DesktopItem) {
        if (item.builtInAppId == BuiltInAppId.RECYCLE_BIN) {
            showToast("Recycle Bin cannot be deleted")
            return
        }
        desktopItems.removeAll { it.id == item.id }
        preferences.saveDesktopItems(desktopItems)
        recycleBin.add(
            0,
            RecycleBinEntry(
                id = UUID.randomUUID().toString(),
                label = item.label,
                originalPath = item.filePath,
                deletedAtMillis = System.currentTimeMillis(),
                desktopItem = item
            )
        )
        showToast("Moved \"${item.label}\" to Recycle Bin")
    }

    fun restoreFromRecycleBin(entry: RecycleBinEntry) {
        recycleBin.removeAll { it.id == entry.id }
        entry.desktopItem?.let { item ->
            desktopItems.add(item)
            preferences.saveDesktopItems(desktopItems)
        }
        showToast("Restored \"${entry.label}\"")
    }

    fun emptyRecycleBin() {
        recycleBin.forEach { entry ->
            entry.originalPath?.let { path ->
                runCatching { File(path).deleteRecursively() }
            }
        }
        recycleBin.clear()
        showToast("Recycle Bin emptied")
    }

    fun sortDesktopItems(byType: Boolean) {
        val sorted = if (byType) {
            desktopItems.sortedWith(compareBy<DesktopItem> { it.type.ordinal }.thenBy { it.label.lowercase() })
        } else {
            desktopItems.sortedBy { it.label.lowercase() }
        }
        desktopItems.clear()
        desktopItems.addAll(sorted)
        preferences.saveDesktopItems(desktopItems)
    }

    fun getWin11DesktopDir(): File {
        val ext = getApplication<Application>().getExternalFilesDir("Desktop")
            ?: File(getApplication<Application>().filesDir, "Desktop")
        if (!ext.exists()) ext.mkdirs()
        return ext
    }

    fun getWin11DocumentsDir(): File {
        val ext = getApplication<Application>().getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
            ?: File(getApplication<Application>().filesDir, "Documents")
        if (!ext.exists()) ext.mkdirs()
        return ext
    }

    fun openDesktopItem(item: DesktopItem) {
        when (item.type) {
            DesktopItemType.BUILT_IN -> item.builtInAppId?.let { openBuiltInApp(it) }
            DesktopItemType.ANDROID_APP -> item.androidPackage?.let { launchAndroidApp(it) }
            DesktopItemType.FOLDER -> openBuiltInApp(BuiltInAppId.FILE_EXPLORER, launchArg = item.filePath, forceNewInstance = true)
            DesktopItemType.TEXT_FILE -> openBuiltInApp(BuiltInAppId.NOTEPAD, launchArg = item.filePath, forceNewInstance = true)
        }
    }

    fun pushNotification(appName: String, title: String, message: String) {
        notifications.add(0, WinNotification(UUID.randomUUID().toString(), appName, title, message))
        if (notifications.size > 20) notifications.removeAt(notifications.lastIndex)
    }

    fun clearNotifications() {
        notifications.clear()
    }

    private fun recordRecent(appKey: String) {
        recentAppKeys.removeAll { it == appKey }
        recentAppKeys.add(0, appKey)
        if (recentAppKeys.size > 12) recentAppKeys.removeAt(recentAppKeys.lastIndex)
        preferences.saveRecentApps(recentAppKeys)
    }

    fun cycleAltTab() {
        val openList = windows.filter { it.desktopIndex == currentDesktopIndex }
        if (openList.isEmpty()) return
        if (activeFlyout != ActiveFlyout.ALT_TAB) {
            activeFlyout = ActiveFlyout.ALT_TAB
            altTabIndex = 0
        } else {
            altTabIndex = (altTabIndex + 1) % openList.size
        }
    }

    fun commitAltTab() {
        val openList = windows.filter { it.desktopIndex == currentDesktopIndex }
        if (openList.isNotEmpty()) {
            val target = openList[altTabIndex.coerceIn(0, openList.lastIndex)]
            focusWindow(target.id)
        }
        activeFlyout = ActiveFlyout.NONE
    }
}
