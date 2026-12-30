package com.windows11.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.model.ActiveFlyout
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.model.SnapRegion
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.ui.apps.CalculatorApp
import com.windows11.app.ui.apps.ClockApp
import com.windows11.app.ui.apps.EdgeBrowserApp
import com.windows11.app.ui.apps.FileExplorerApp
import com.windows11.app.ui.apps.MicrosoftStoreApp
import com.windows11.app.ui.apps.NotepadApp
import com.windows11.app.ui.apps.PaintApp
import com.windows11.app.ui.apps.PhotosApp
import com.windows11.app.ui.apps.RecycleBinApp
import com.windows11.app.ui.apps.SettingsApp
import com.windows11.app.ui.apps.TaskManagerApp
import com.windows11.app.ui.apps.TerminalApp
import com.windows11.app.ui.components.Win11Wallpaper
import com.windows11.app.ui.components.Win11WallpaperView
import com.windows11.app.ui.shell.DesktopContextMenu
import com.windows11.app.ui.shell.Win11AltTabOverlay
import com.windows11.app.ui.shell.Win11DesktopIconGrid
import com.windows11.app.ui.shell.Win11LockScreen
import com.windows11.app.ui.shell.Win11NotificationsAndCalendarFlyout
import com.windows11.app.ui.shell.Win11QuickSettingsFlyout
import com.windows11.app.ui.shell.Win11StartMenu
import com.windows11.app.ui.shell.Win11TaskViewOverlay
import com.windows11.app.ui.shell.Win11Taskbar
import com.windows11.app.ui.shell.Win11WidgetsBoard
import com.windows11.app.ui.window.AeroSnapGhostOverlay
import com.windows11.app.ui.window.Win11WindowFrame
import com.windows11.app.viewmodel.DesktopViewModel

@Composable
fun Win11DesktopScreen(viewModel: DesktopViewModel) {
    val colors = LocalWin11Colors.current
    val cfg = viewModel.config
    var desktopMenuOpen by remember { mutableStateOf(false) }
    var snapPreview by remember { mutableStateOf(SnapRegion.NONE) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Wallpaper Layer
        Win11WallpaperView(
            wallpaper = Win11Wallpaper.fromId(cfg.wallpaperId),
            customWallpaperUri = cfg.customWallpaperUri,
            modifier = Modifier.fillMaxSize()
        )

        // Main Desktop Workspace + Bottom Taskbar
        Column(modifier = Modifier.fillMaxSize()) {
            // Desktop Workspace Area (above Taskbar)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
                        // Support real Bluetooth Mouse right-click on desktop!
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                    desktopMenuOpen = true
                                }
                            }
                        }
                    }
            ) {
                val wDp = maxWidth.value
                val hDp = maxHeight.value
                LaunchedEffect(wDp, hDp) {
                    viewModel.workspaceWidthDp = wDp
                    viewModel.workspaceHeightDp = hDp
                }

                // Desktop Icons Grid
                Win11DesktopIconGrid(
                    viewModel = viewModel,
                    onRequestDesktopMenu = { desktopMenuOpen = true }
                )

                // Desktop Right-Click / Long-Press Context Menu
                Box(modifier = Modifier.align(Alignment.Center)) {
                    DesktopContextMenu(
                        expanded = desktopMenuOpen,
                        onDismiss = { desktopMenuOpen = false },
                        viewModel = viewModel
                    )
                }

                // Open Windows on Current Virtual Desktop
                val desktopWindows = viewModel.windows
                    .filter { it.desktopIndex == viewModel.currentDesktopIndex && !it.isMinimized }
                    .sortedBy { it.zIndex }

                desktopWindows.forEach { win ->
                    key(win.id) {
                        Win11WindowFrame(
                            window = win,
                            isActive = win.id == viewModel.activeWindowId,
                            workspaceWidthDp = wDp,
                            workspaceHeightDp = hDp,
                            onFocus = { viewModel.focusWindow(win.id) },
                            onMinimize = { viewModel.minimizeWindow(win.id) },
                            onToggleMaximize = { viewModel.toggleMaximizeWindow(win.id) },
                            onClose = { viewModel.closeWindow(win.id) },
                            onSnap = { region -> viewModel.snapWindow(win.id, region) },
                            onMove = { dx, dy -> viewModel.moveWindow(win.id, dx, dy) },
                            onResize = { dw, dh -> viewModel.resizeWindow(win.id, dw, dh) },
                            onSnapPreviewChange = { snapPreview = it }
                        ) {
                            when (win.appId) {
                                BuiltInAppId.THIS_PC -> FileExplorerApp(viewModel, initialPath = win.launchArg, startOnThisPc = true)
                                BuiltInAppId.FILE_EXPLORER -> FileExplorerApp(viewModel, initialPath = win.launchArg, startOnThisPc = false)
                                BuiltInAppId.EDGE -> EdgeBrowserApp(initialUrl = win.launchArg)
                                BuiltInAppId.NOTEPAD -> NotepadApp(viewModel, initialFilePath = win.launchArg)
                                BuiltInAppId.CALCULATOR -> CalculatorApp()
                                BuiltInAppId.SETTINGS -> SettingsApp(viewModel, initialSection = win.launchArg)
                                BuiltInAppId.TERMINAL -> TerminalApp(viewModel)
                                BuiltInAppId.PHOTOS -> PhotosApp(viewModel, initialFilePath = win.launchArg)
                                BuiltInAppId.CLOCK -> ClockApp()
                                BuiltInAppId.PAINT -> PaintApp(viewModel)
                                BuiltInAppId.RECYCLE_BIN -> RecycleBinApp(viewModel)
                                BuiltInAppId.TASK_MANAGER -> TaskManagerApp(viewModel)
                                BuiltInAppId.STORE -> MicrosoftStoreApp(viewModel)
                            }
                        }
                    }
                }

                // Aero Snap Ghost Preview Overlay
                AeroSnapGhostOverlay(
                    region = snapPreview,
                    workspaceWidthDp = wDp,
                    workspaceHeightDp = hDp
                )

                // Click-outside scrim when a flyout is active
                if (viewModel.activeFlyout != ActiveFlyout.NONE) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) { viewModel.dismissFlyouts() }
                    )
                }

                // Start Menu / Search Flyout
                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.activeFlyout == ActiveFlyout.START_MENU ||
                        viewModel.activeFlyout == ActiveFlyout.SEARCH,
                    enter = fadeIn() + slideInVertically { it / 6 },
                    exit = fadeOut() + slideOutVertically { it / 6 },
                    modifier = Modifier
                        .align(if (cfg.taskbarCentered) Alignment.BottomCenter else Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Win11StartMenu(
                        viewModel = viewModel,
                        initialFocusSearch = viewModel.activeFlyout == ActiveFlyout.SEARCH
                    )
                }

                // Widgets Board (Left slide-in)
                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.activeFlyout == ActiveFlyout.WIDGETS,
                    enter = fadeIn() + slideInHorizontally { -it / 2 },
                    exit = fadeOut() + slideOutHorizontally { -it / 2 },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(10.dp)
                ) {
                    Win11WidgetsBoard(viewModel = viewModel)
                }

                // Quick Settings Flyout (Bottom-Right)
                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.activeFlyout == ActiveFlyout.QUICK_SETTINGS,
                    enter = fadeIn() + slideInVertically { it / 5 },
                    exit = fadeOut() + slideOutVertically { it / 5 },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Win11QuickSettingsFlyout(viewModel = viewModel)
                }

                // Notifications & Calendar Flyout (Bottom-Right)
                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.activeFlyout == ActiveFlyout.NOTIFICATIONS,
                    enter = fadeIn() + slideInHorizontally { it / 3 },
                    exit = fadeOut() + slideOutHorizontally { it / 3 },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Win11NotificationsAndCalendarFlyout(viewModel = viewModel)
                }

                // Task View (Virtual Desktops)
                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.activeFlyout == ActiveFlyout.TASK_VIEW,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Win11TaskViewOverlay(viewModel = viewModel)
                }

                // Alt+Tab Window Switcher
                if (viewModel.activeFlyout == ActiveFlyout.ALT_TAB) {
                    Win11AltTabOverlay(viewModel = viewModel)
                }

                // Fluent Toast Banner
                val toast = viewModel.toastMessage
                androidx.compose.animation.AnimatedVisibility(
                    visible = toast != null,
                    enter = fadeIn() + slideInVertically { -it },
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.flyoutBg,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                        shadowElevation = 10.dp
                    ) {
                        Text(
                            text = toast.orEmpty(),
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Bottom Windows 11 Taskbar
            Win11Taskbar(viewModel = viewModel)
        }

        // Night Light Warm Blue-Light Filter Overlay (non-interactive)
        if (cfg.nightLightEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x2EFF8A24))
            )
        }

        // Windows 11 Lock Screen Overlay
        AnimatedVisibility(
            visible = viewModel.isLocked,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Win11LockScreen(
                viewModel = viewModel,
                onUnlock = { viewModel.isLocked = false }
            )
        }
    }
}
