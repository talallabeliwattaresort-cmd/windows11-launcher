package com.windows11.app.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.windows11.app.data.LiveAndroidNotification
import com.windows11.app.data.SystemBridge

/**
 * Feeds real Android tablet notifications (WhatsApp, Gmail, YouTube, System alerts, etc.)
 * directly into the Windows 11 Notification Center and System-Wide Taskbar badge!
 */
class Win11NotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        SystemBridge.setNotificationListenerRunning(true)
        SystemBridge.onCancelNotification = { key -> runCatching { cancelNotification(key) } }
        SystemBridge.onCancelAllNotifications = { runCatching { cancelAllNotifications() } }
        syncAll()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        SystemBridge.setNotificationListenerRunning(false)
        SystemBridge.onCancelNotification = null
        SystemBridge.onCancelAllNotifications = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        syncAll()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        syncAll()
    }

    private fun syncAll() {
        val active = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
        val pm = packageManager
        val list = active
            .filter { sbn ->
                // Exclude our own persistent window manager foreground service notification
                sbn.packageName != packageName &&
                    (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0
            }
            .mapNotNull { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                    ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
                if (title.isBlank() && text.isBlank()) return@mapNotNull null

                val appLabel = runCatching {
                    val ai = pm.getApplicationInfo(sbn.packageName, 0)
                    pm.getApplicationLabel(ai).toString()
                }.getOrDefault(sbn.packageName)

                LiveAndroidNotification(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appName = appLabel,
                    title = title.ifBlank { appLabel },
                    text = text,
                    postTime = sbn.postTime,
                    contentIntent = sbn.notification.contentIntent,
                    isClearable = sbn.isClearable
                )
            }
            .sortedByDescending { it.postTime }

        SystemBridge.updateNotifications(list)
    }
}
