package com.windows11.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.windows11.app.model.ActiveFlyout
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.model.OrientationMode
import com.windows11.app.service.Win11OverlayService
import com.windows11.app.theme.Windows11Theme
import com.windows11.app.ui.Win11DesktopScreen
import com.windows11.app.viewmodel.DesktopViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: DesktopViewModel by viewModels()
    private val uiHandler = Handler(Looper.getMainLooper())
    private var isActivityFocused = false

    private val enforceImmersiveRunnable = Runnable {
        if (isActivityFocused) {
            enableImmersiveDesktopMode()
        }
    }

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

        // Prevent on-screen soft keyboard from popping up and revealing Android nav bar when Bluetooth keyboard is connected
        configureHardwareKeyboardMode(resources.configuration)

        // Full edge-to-edge cutout + immersive setup
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        enableImmersiveDesktopMode()
        installSystemBarGuard()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    viewModel.isLocked -> viewModel.isLocked = false
                    viewModel.activeContextMenu != null -> viewModel.activeContextMenu = null
                    viewModel.snapLayoutsOpenForWindowId != null -> viewModel.snapLayoutsOpenForWindowId = null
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

            // Sync Android OS-Level SystemUI Lockout (Device Owner full block OR Screen Pinning)
            LaunchedEffect(viewModel.pureWindowsPinActive, cfg.blockAndroidSystemUiOnLoad, viewModel.installedApps.size) {
                val isDeviceOwner = com.windows11.app.admin.Win11DeviceAdminReceiver.isDeviceOwner(this@MainActivity)
                if (isDeviceOwner && cfg.blockAndroidSystemUiOnLoad) {
                    val allPkgs = viewModel.installedApps.map { it.packageName }
                    com.windows11.app.admin.Win11DeviceAdminReceiver.applyFullAndroidUiBlock(
                        this@MainActivity,
                        block = true,
                        allowedPackages = allPkgs
                    )
                    runCatching { startLockTask() }
                } else if (isDeviceOwner && !cfg.blockAndroidSystemUiOnLoad) {
                    com.windows11.app.admin.Win11DeviceAdminReceiver.applyFullAndroidUiBlock(
                        this@MainActivity,
                        block = false,
                        allowedPackages = emptyList()
                    )
                    runCatching { stopLockTask() }
                } else if (viewModel.pureWindowsPinActive) {
                    runCatching { startLockTask() }
                } else {
                    runCatching { stopLockTask() }
                }
            }

            // Optional Auto-Pin on Startup (disables Android notification shade & nav bar immediately on load)
            LaunchedEffect(Unit) {
                if (cfg.autoPinOnStartup) {
                    viewModel.pureWindowsPinActive = true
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

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        configureHardwareKeyboardMode(newConfig)
        enableImmersiveDesktopMode()
        applyEdgeGestureExclusions()
    }

    private fun configureHardwareKeyboardMode(config: Configuration) {
        val hasHardwareKb = config.keyboard != Configuration.KEYBOARD_NOKEYS &&
            config.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
        if (hasHardwareKb) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        } else {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
        }
    }

    /**
     * Watches for ANY attempt by Android / DokeOS to reveal the status bar, navigation bar,
     * or Android tablet taskbar, and immediately re-hides them so they never overlap Windows 11.
     */
    private fun installSystemBarGuard() {
        val decor = window.decorView

        ViewCompat.setOnApplyWindowInsetsListener(decor) { view, insets ->
            val statusVisible = insets.isVisible(WindowInsetsCompat.Type.statusBars())
            val navVisible = insets.isVisible(WindowInsetsCompat.Type.navigationBars())
            if (isActivityFocused && (statusVisible || navVisible)) {
                uiHandler.removeCallbacks(enforceImmersiveRunnable)
                uiHandler.postDelayed(enforceImmersiveRunnable, 60L)
            }
            WindowInsetsCompat.CONSUMED
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            decor.setOnApplyWindowInsetsListener { v, insets ->
                if (isActivityFocused && (
                        insets.isVisible(WindowInsets.Type.statusBars()) ||
                        insets.isVisible(WindowInsets.Type.navigationBars()) ||
                        insets.isVisible(WindowInsets.Type.captionBar())
                    )
                ) {
                    uiHandler.removeCallbacks(enforceImmersiveRunnable)
                    uiHandler.postDelayed(enforceImmersiveRunnable, 60L)
                }
                WindowInsets.CONSUMED
            }
        }

        @Suppress("DEPRECATION")
        decor.setOnSystemUiVisibilityChangeListener { visibility ->
            val navVisible = (visibility and View.SYSTEM_UI_FLAG_HIDE_NAVIGATION) == 0
            val fullVisible = (visibility and View.SYSTEM_UI_FLAG_FULLSCREEN) == 0
            if (isActivityFocused && (navVisible || fullVisible)) {
                uiHandler.removeCallbacks(enforceImmersiveRunnable)
                uiHandler.postDelayed(enforceImmersiveRunnable, 60L)
            }
        }

        decor.post { applyEdgeGestureExclusions() }
    }

    /**
     * Excludes left/right edge bands from Android Back swipe gestures so mouse/touch
     * window dragging to edges snaps Windows 11 windows instead of triggering Android Back!
     */
    private fun applyEdgeGestureExclusions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val decor = window.decorView
            val w = decor.width
            val h = decor.height
            if (w > 0 && h > 0) {
                val band = (28 * resources.displayMetrics.density).toInt()
                val maxBandH = (200 * resources.displayMetrics.density).toInt().coerceAtMost(h)
                val midTop = ((h - maxBandH) / 2).coerceAtLeast(0)
                decor.systemGestureExclusionRects = listOf(
                    Rect(0, midTop, band, midTop + maxBandH),
                    Rect(w - band, midTop, w, midTop + maxBandH)
                )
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
        isActivityFocused = true
        enableImmersiveDesktopMode()
        if (viewModel.config.blockAndroidSystemUiOnLoad && viewModel.systemController.canDrawOverlays()) {
            Win11OverlayService.showDesktopShieldOnly(this)
        } else {
            Win11OverlayService.hideOverlay(this)
        }
        viewModel.refreshSystemStatus()
    }

    override fun onPause() {
        super.onPause()
        isActivityFocused = false
        uiHandler.removeCallbacks(enforceImmersiveRunnable)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        isActivityFocused = hasFocus
        if (hasFocus) {
            enableImmersiveDesktopMode()
            applyEdgeGestureExclusions()
        }
    }

    override fun onDestroy() {
        uiHandler.removeCallbacks(enforceImmersiveRunnable)
        runCatching { unregisterReceiver(packageChangeReceiver) }
        runCatching { unregisterReceiver(overlayActionReceiver) }
        super.onDestroy()
    }

    private fun enableImmersiveDesktopMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(
            WindowInsetsCompat.Type.statusBars() or
                WindowInsetsCompat.Type.navigationBars() or
                WindowInsetsCompat.Type.captionBar()
        )
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        // Also apply legacy IMMERSIVE_STICKY flags — critical on Blackview DokeOS_P 4.0 to keep Android tablet taskbar hidden!
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
            )
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val ev = event ?: return super.onKeyDown(keyCode, event)
        val meta = ev.isMetaPressed
        val alt = ev.isAltPressed

        if (viewModel.isLocked && keyCode == KeyEvent.KEYCODE_ENTER) {
            viewModel.isLocked = false
            return true
        }

        if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (meta && ev.isShiftPressed) {
                val next = !viewModel.config.blockAndroidSystemUiOnLoad
                viewModel.updateConfig { it.copy(blockAndroidSystemUiOnLoad = next) }
                if (!next) viewModel.pureWindowsPinActive = false
                viewModel.showToast(
                    if (next) "Android bars & notification drawer BLOCKED"
                    else "Android bars & notification drawer RESTORED"
                )
                return true
            }
            if (viewModel.activeContextMenu != null) {
                viewModel.activeContextMenu = null
                return true
            }
            if (viewModel.snapLayoutsOpenForWindowId != null) {
                viewModel.snapLayoutsOpenForWindowId = null
                return true
            }
            if (viewModel.activeFlyout != ActiveFlyout.NONE) {
                viewModel.dismissFlyouts()
                return true
            }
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
