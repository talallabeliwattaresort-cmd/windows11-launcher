package com.windows11.app.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.windows11.app.data.LauncherPreferences
import com.windows11.app.data.SystemBridge

/**
 * Provides genuine OS-level desktop shell capabilities without root:
 * 1. INSTANTLY blocks & collapses Android's top Notification Drawer / Quick Settings Shade
 *    (GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE) the millisecond it tries to open while using Windows 11!
 * 2. Automatically detects foreground Android apps and activates the System-Wide Windows 11 Taskbar & Title Bar.
 * 3. Executes real Android OS actions: Lock Screen, Split Screen, Recents, Back, Screenshot, Home.
 */
class Win11AccessibilityService : AccessibilityService() {

    private var lastDetectedPkg: String? = null
    private var lastShadeDismissMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        SystemBridge.setAccessibilityRunning(true)
        SystemBridge.onPerformGlobalAction = { action ->
            runCatching { performGlobalAction(action) }.getOrDefault(false)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString().orEmpty()
        val cls = event.className?.toString().orEmpty()

        val prefs = LauncherPreferences(this)
        val cfg = prefs.loadConfig()

        // 1. INSTANT NOTIFICATION DRAWER & QUICK SETTINGS SHADE BLOCKER!
        // Whenever Android's SystemUI Notification Shade / Quick Settings drawer tries to open,
        // immediately collapse it so it NEVER disturbs or overlaps Windows 11!
        if (cfg.blockAndroidSystemUiOnLoad && pkg == "com.android.systemui") {
            val isShadeOrPanel = cls.contains("Shade", ignoreCase = true) ||
                cls.contains("Notification", ignoreCase = true) ||
                cls.contains("StatusBar", ignoreCase = true) ||
                cls.contains("QuickSettings", ignoreCase = true) ||
                cls.contains("Panel", ignoreCase = true) ||
                cls.contains("FrameLayout", ignoreCase = true)
            val isVolumeOrPermission = cls.contains("Volume", ignoreCase = true) ||
                cls.contains("Permission", ignoreCase = true) ||
                cls.contains("Dialog", ignoreCase = true) ||
                cls.contains("ScreenPinning", ignoreCase = true) ||
                cls.contains("MediaProjection", ignoreCase = true)

            if (isShadeOrPanel && !isVolumeOrPermission) {
                val now = System.currentTimeMillis()
                if (now - lastShadeDismissMs > 250L) {
                    lastShadeDismissMs = now
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                    } else {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                    }
                }
                return
            }
        }

        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (pkg.isBlank() || pkg == lastDetectedPkg) return

        // Ignore transient IME keyboards, volume dialogs, and SystemUI
        if (pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("gboard", ignoreCase = true) ||
            pkg == "com.android.systemui" ||
            pkg == "android"
        ) {
            return
        }

        lastDetectedPkg = pkg
        SystemBridge.onForegroundAppChanged(pkg, packageName)

        if (pkg == packageName) {
            // Back on Windows 11 Desktop -> switch overlay to thin top-edge blocker shield (or hide)
            if (cfg.blockAndroidSystemUiOnLoad && Settings.canDrawOverlays(this)) {
                Win11OverlayService.showDesktopShieldOnly(this)
            } else {
                Win11OverlayService.hideOverlay(this)
            }
        } else if (cfg.systemWideTaskbarEnabled && Settings.canDrawOverlays(this)) {
            val label = runCatching {
                val ai = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(ai).toString()
            }.getOrDefault(pkg)

            val running = ArrayList(SystemBridge.recentRunningPackages.value)
            if (pkg !in running) running.add(0, pkg)

            Win11OverlayService.showForApp(
                context = this,
                packageName = pkg,
                label = label,
                isDark = cfg.darkTheme,
                isWindowed = cfg.launchAndroidInFreeform,
                runningPackages = running
            )
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        SystemBridge.setAccessibilityRunning(false)
        SystemBridge.onPerformGlobalAction = null
        super.onDestroy()
    }
}
