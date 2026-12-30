package com.windows11.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.os.Build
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
import com.windows11.app.service.Win11OverlayService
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

    private val overlayActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Win11OverlayService.BROADCAST_APP_CLOSED -> {
                    val pkg = intent.getStringExtra(Win11OverlayService.EXTRA_PACKAGE)
                    if (!pkg.isNullOrBlank()) viewModel.closeRunningAndroidApp(pkg)
                }
                Win11OverlayService.BROADCAST_OPEN_START -> {
                    viewModel.activeFlyout = ActiveFlyout.START_MENU
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableImmersiveDesktopMode()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    viewModel.isLocked -> viewModel.isLocked = false
                    viewModel.activeFlyout != ActiveFlyout.NONE -> viewModel.dismissFlyouts()
                    viewModel.activeWindowId != null -> viewModel.minimizeWindow(viewModel.activeWindowId!!)
                }
            }
        })

        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(packageChangeReceiver, pkgFilter)

        val overlayFilter = IntentFilter().apply {
            addAction(Win11OverlayService.BROADCAST_APP_CLOSED)
            addAction(Win11OverlayService.BROADCAST_OPEN_START)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(overlayActionReceiver, overlayFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(overlayActionReceiver, overlayFilter)
        }

        handleStartExtra(intent)

        setContent {
            val cfg = viewModel.config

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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleStartExtra(intent)
    }

    private fun handleStartExtra(intent: Intent?) {
        if (intent?.getBooleanExtra("open_start", false) == true) {
            viewModel.activeFlyout = ActiveFlyout.START_MENU
            intent.removeExtra("open_start")
        }
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveDesktopMode()
        Win11OverlayService.hideOverlay(this)
        viewModel.refreshSystemStatus()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveDesktopMode()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageChangeReceiver) }
        runCatching { unregisterReceiver(overlayActionReceiver) }
        super.onDestroy()
    }

    private fun enableImmersiveDesktopMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val ev = event ?: return super.onKeyDown(keyCode, event)
        val meta = ev.isMetaPressed
        val alt = ev.isAltPressed

        if (viewModel.isLocked && keyCode == KeyEvent.KEYCODE_ENTER) {
            viewModel.isLocked = false
            return true
        }

        if (keyCode == KeyEvent.KEYCODE_ESCAPE && viewModel.activeFlyout != ActiveFlyout.NONE) {
            viewModel.dismissFlyouts()
            return true
        }

        if (alt && keyCode == KeyEvent.KEYCODE_TAB) {
            viewModel.cycleAltTab()
            return true
        }

        if (alt && keyCode == KeyEvent.KEYCODE_F4) {
            viewModel.closeActiveWindow()
            return true
        }

        if (meta) {
            val ctrl = ev.isCtrlPressed
            when (keyCode) {
                KeyEvent.KEYCODE_D -> {
                    if (ctrl) viewModel.addVirtualDesktop() else viewModel.toggleShowDesktop()
                    return true
                }
                KeyEvent.KEYCODE_E -> { viewModel.openBuiltInApp(BuiltInAppId.FILE_EXPLORER); return true }
                KeyEvent.KEYCODE_I -> { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS); return true }
                KeyEvent.KEYCODE_L -> { viewModel.dismissFlyouts(); viewModel.isLocked = true; return true }
                KeyEvent.KEYCODE_Z -> {
                    viewModel.activeWindowId?.let {
                        viewModel.snapLayoutsOpenForWindowId =
                            if (viewModel.snapLayoutsOpenForWindowId == it) null else it
                    }
                    return true
                }
                KeyEvent.KEYCODE_TAB -> { viewModel.toggleFlyout(ActiveFlyout.TASK_VIEW); return true }
                KeyEvent.KEYCODE_A -> { viewModel.toggleFlyout(ActiveFlyout.QUICK_SETTINGS); return true }
                KeyEvent.KEYCODE_W -> { viewModel.toggleFlyout(ActiveFlyout.WIDGETS); return true }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (ctrl) {
                        viewModel.currentDesktopIndex = (viewModel.currentDesktopIndex - 1).coerceAtLeast(0)
                    } else {
                        viewModel.snapActiveWithArrow("LEFT")
                    }
                    return true
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (ctrl) {
                        viewModel.currentDesktopIndex = (viewModel.currentDesktopIndex + 1).coerceAtMost(viewModel.desktopCount - 1)
                    } else {
                        viewModel.snapActiveWithArrow("RIGHT")
                    }
                    return true
                }
                KeyEvent.KEYCODE_DPAD_UP -> {
                    viewModel.snapActiveWithArrow("UP")
                    return true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    viewModel.snapActiveWithArrow("DOWN")
                    return true
                }
            }
        }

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
