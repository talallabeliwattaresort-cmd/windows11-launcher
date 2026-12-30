package com.windows11.app.service

import android.accessibilityservice.AccessibilityService
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.windows11.app.data.LauncherPreferences
import com.windows11.app.data.SystemBridge

/**
 * Provides genuine OS-level desktop shell capabilities without root:
 * 1. Automatically detects foreground Android apps (even when opened from notifications or links)
 *    and seamlessly activates the System-Wide Windows 11 Taskbar & Title Bar over them.
 * 2. Auto-hides the overlay whenever returning to the Windows 11 Desktop so there is zero overlap.
 * 3. Executes real Android OS actions: Lock Screen, Split Screen, Recents, Back, Screenshot, Home.
 */
class Win11AccessibilityService : AccessibilityService() {

    private var lastDetectedPkg: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        SystemBridge.setAccessibilityRunning(true)
        SystemBridge.onPerformGlobalAction = { action ->
            runCatching { performGlobalAction(action) }.getOrDefault(false)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == lastDetectedPkg) return

        // Ignore transient IME keyboards, volume dialogs, and SystemUI sheets
        if (pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("gboard", ignoreCase = true) ||
            pkg == "com.android.systemui" ||
            pkg == "android"
        ) {
            return
        }

        lastDetectedPkg = pkg
        SystemBridge.onForegroundAppChanged(pkg, packageName)

        val prefs = LauncherPreferences(this)
        val cfg = prefs.loadConfig()

        if (pkg == packageName) {
            // Back on Windows 11 Desktop -> hide over-app overlay cleanly!
            Win11OverlayService.hideOverlay(this)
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
