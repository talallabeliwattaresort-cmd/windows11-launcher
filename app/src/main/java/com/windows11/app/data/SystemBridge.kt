package com.windows11.app.data

import android.app.PendingIntent
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class LiveAndroidNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val contentIntent: PendingIntent? = null,
    val isClearable: Boolean = true
)

/**
 * Shared process-wide reactive bridge connecting:
 * - Win11NotificationListener (real Android notifications)
 * - Win11AccessibilityService (live foreground app tracking + real OS global actions)
 * - Win11OverlayService (system-wide taskbar, over-app Start/Quick Settings/Notifications)
 * - DesktopViewModel (desktop UI)
 */
object SystemBridge {

    private val _liveNotifications = MutableStateFlow<List<LiveAndroidNotification>>(emptyList())
    val liveNotifications: StateFlow<List<LiveAndroidNotification>> = _liveNotifications.asStateFlow()

    private val _foregroundPackage = MutableStateFlow<String?>(null)
    val foregroundPackage: StateFlow<String?> = _foregroundPackage.asStateFlow()

    private val _recentRunningPackages = MutableStateFlow<List<String>>(emptyList())
    val recentRunningPackages: StateFlow<List<String>> = _recentRunningPackages.asStateFlow()

    private val _isAccessibilityRunning = MutableStateFlow(false)
    val isAccessibilityRunning: StateFlow<Boolean> = _isAccessibilityRunning.asStateFlow()

    private val _isNotificationListenerRunning = MutableStateFlow(false)
    val isNotificationListenerRunning: StateFlow<Boolean> = _isNotificationListenerRunning.asStateFlow()

    @Volatile
    var onCancelNotification: ((String) -> Unit)? = null

    @Volatile
    var onCancelAllNotifications: (() -> Unit)? = null

    @Volatile
    var onPerformGlobalAction: ((Int) -> Boolean)? = null

    fun updateNotifications(items: List<LiveAndroidNotification>) {
        _liveNotifications.value = items
    }

    fun setNotificationListenerRunning(running: Boolean) {
        _isNotificationListenerRunning.value = running
    }

    fun setAccessibilityRunning(running: Boolean) {
        _isAccessibilityRunning.value = running
    }

    fun onForegroundAppChanged(packageName: String, launcherPackage: String) {
        _foregroundPackage.value = packageName
        if (packageName != launcherPackage &&
            !packageName.startsWith("com.android.systemui") &&
            packageName != "android"
        ) {
            val current = _recentRunningPackages.value.toMutableList()
            current.remove(packageName)
            current.add(0, packageName)
            _recentRunningPackages.value = current.take(8)
        }
    }

    fun removeRunningPackage(packageName: String) {
        _recentRunningPackages.value = _recentRunningPackages.value.filterNot { it == packageName }
    }

    fun cancelNotification(key: String) {
        onCancelNotification?.invoke(key)
    }

    fun cancelAllNotifications() {
        onCancelAllNotifications?.invoke()
    }

    fun performGlobalAction(action: Int): Boolean {
        return onPerformGlobalAction?.invoke(action) ?: false
    }
}
