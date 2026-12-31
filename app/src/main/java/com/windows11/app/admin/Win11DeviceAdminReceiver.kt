package com.windows11.app.admin

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Optional Device Owner receiver for 100% OS-level lockout of Android Status Bar,
 * Top Notification Drawer, Bottom Navigation Bar, and Android Tablet Taskbar
 * while still allowing YouTube, Chrome, and ALL installed Android apps to run!
 *
 * Activate once via ADB (no root):
 *   adb shell dpm set-device-owner com.windows11.app/.admin.Win11DeviceAdminReceiver
 */
class Win11DeviceAdminReceiver : DeviceAdminReceiver() {

    companion object {
        const val ADB_DEVICE_OWNER_CMD =
            "adb shell dpm set-device-owner com.windows11.app/.admin.Win11DeviceAdminReceiver"

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, Win11DeviceAdminReceiver::class.java)

        fun isDeviceOwner(context: Context): Boolean {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                ?: return false
            return dpm.isDeviceOwnerApp(context.packageName)
        }

        /**
         * When activated as Device Owner, completely disables Android's top status bar,
         * notification drawer, bottom navigation bar, and stock tablet taskbar — while
         * whitelisting Windows 11 + ALL installed Android apps so everything opens smoothly!
         */
        fun applyFullAndroidUiBlock(
            context: Context,
            block: Boolean,
            allowedPackages: List<String>
        ): Boolean {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                ?: return false
            if (!dpm.isDeviceOwnerApp(context.packageName)) return false

            val admin = componentName(context)
            return runCatching {
                dpm.setStatusBarDisabled(admin, block)
                if (block) {
                    val allPkgs = (listOf(context.packageName) + allowedPackages).distinct().toTypedArray()
                    dpm.setLockTaskPackages(admin, allPkgs)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        // LOCK_TASK_FEATURE_NONE hides Home, Overview/Recents, Android Taskbar, Notifications, and System Info
                        dpm.setLockTaskFeatures(admin, DevicePolicyManager.LOCK_TASK_FEATURE_NONE)
                    }
                } else {
                    dpm.setLockTaskPackages(admin, emptyArray())
                }
                true
            }.getOrDefault(false)
        }
    }

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
    }
}
