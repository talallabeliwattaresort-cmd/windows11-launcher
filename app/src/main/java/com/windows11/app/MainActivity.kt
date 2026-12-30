package com.windows11.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.windows11.app.model.ActiveFlyout
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.model.OrientationMode
import com.windows11.app.model.SnapRegion
import com.windows11.app.theme.Windows11Theme
import com.windows11.app.ui.Win11DesktopScreen
import com.windows11.app.viewmodel.DesktopViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: DesktopViewModel by viewModels()

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.refreshInstalledApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableImmersiveDesktopMode()

        // Keep Android launcher responsive to Back press without exiting home desktop
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    viewModel.isLocked -> viewModel.isLocked = false
                    viewModel.activeFlyout != ActiveFlyout.NONE -> viewModel.dismissFlyouts()
                    viewModel.activeWindowId != null -> viewModel.minimizeWindow(viewModel.activeWindowId!!)
                }
            }
        })

        // Watch Android app install / uninstall events to keep Start Menu synced
        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(packageChangeReceiver, pkgFilter)

        setContent {
            val cfg = viewModel.config

            // Sync tablet screen orientation preference
            LaunchedEffect(cfg.orientationMode) {
                requestedOrientation = when (cfg.orientationMode) {
                    OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                }
            }

            Windows11Theme(
                darkTheme = cfg.darkTheme,
                accentPreset = cfg.accentPreset,
                transparencyEnabled = cfg.transparencyEnabled
            ) {
                Win11DesktopScreen(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveDesktopMode()
        viewModel.refreshSystemStatus()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveDesktopMode()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageChangeReceiver) }
        super.onDestroy()
    }

    private fun enableImmersiveDesktopMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    // Authentic Windows 11 Hardware Keyboard Shortcuts (Bluetooth/USB Keyboard on Tab 60 Pro)
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val ev = event ?: return super.onKeyDown(keyCode, event)
        val meta = ev.isMetaPressed
        val alt = ev.isAltPressed

        // Unlock on any key when locked
        if (viewModel.isLocked && keyCode == KeyEvent.KEYCODE_ENTER) {
            viewModel.isLocked = false
            return true
        }

        // Escape dismisses Start / Flyouts / Alt+Tab
        if (keyCode == KeyEvent.KEYCODE_ESCAPE && viewModel.activeFlyout != ActiveFlyout.NONE) {
            viewModel.dismissFlyouts()
            return true
        }

        // Alt + Tab -> Window Switcher
        if (alt && keyCode == KeyEvent.KEYCODE_TAB) {
            viewModel.cycleAltTab()
            return true
        }

        // Alt + F4 -> Close active window
        if (alt && keyCode == KeyEvent.KEYCODE_F4) {
            viewModel.closeActiveWindow()
            return true
        }

        // Windows / Meta Key shortcuts
        if (meta) {
            when (keyCode) {
                KeyEvent.KEYCODE_D -> {
                    viewModel.toggleShowDesktop()
                    return true
                }
                KeyEvent.KEYCODE_E -> {
                    viewModel.openBuiltInApp(BuiltInAppId.FILE_EXPLORER)
                    return true
                }
                KeyEvent.KEYCODE_I -> {
                    viewModel.openBuiltInApp(BuiltInAppId.SETTINGS)
                    return true
                }
                KeyEvent.KEYCODE_L -> {
                    viewModel.dismissFlyouts()
                    viewModel.isLocked = true
                    return true
                }
                KeyEvent.KEYCODE_TAB -> {
                    viewModel.toggleFlyout(ActiveFlyout.TASK_VIEW)
                    return true
                }
                KeyEvent.KEYCODE_A -> {
                    viewModel.toggleFlyout(ActiveFlyout.QUICK_SETTINGS)
                    return true
                }
                KeyEvent.KEYCODE_W -> {
                    viewModel.toggleFlyout(ActiveFlyout.WIDGETS)
                    return true
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    viewModel.activeWindowId?.let { viewModel.snapWindow(it, SnapRegion.LEFT_HALF) }
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    viewModel.activeWindowId?.let { viewModel.snapWindow(it, SnapRegion.RIGHT_HALF) }
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    viewModel.activeWindowId?.let { viewModel.snapWindow(it, SnapRegion.MAXIMIZED) }
                    return true
                }
            }
        }

        // Single Meta / Windows key toggles Start Menu
        if (keyCode == KeyEvent.KEYCODE_META_LEFT || keyCode == KeyEvent.KEYCODE_META_RIGHT) {
            viewModel.toggleFlyout(ActiveFlyout.START_MENU)
            return true
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if ((keyCode == KeyEvent.KEYCODE_ALT_LEFT || keyCode == KeyEvent.KEYCODE_ALT_RIGHT) &&
            viewModel.activeFlyout == ActiveFlyout.ALT_TAB
        ) {
            viewModel.commitAltTab()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }
}
