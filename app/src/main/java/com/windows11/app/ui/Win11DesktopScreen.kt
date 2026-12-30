package com.windows11.app.ui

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.windows11.app.ui.components.Win11FluentButton
import com.windows11.app.ui.components.Win11Wallpaper
import com.windows11.app.ui.components.Win11WallpaperView
import com.windows11.app.ui.components.Windows11LogoIcon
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
        Win11WallpaperView(
            wallpaper = Win11Wallpaper.fromId(cfg.wallpaperId),
            customWallpaperUri = cfg.customWallpaperUri,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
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

                Win11DesktopIconGrid(
                    viewModel = viewModel,
                    onRequestDesktopMenu = { desktopMenuOpen = true }
                )

                Box(modifier = Modifier.align(Alignment.Center)) {
                    DesktopContextMenu(
                        expanded = desktopMenuOpen,
                        onDismiss = { desktopMenuOpen = false },
                        viewModel = viewModel
                    )
                }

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
                            snapEnabled = cfg.snapWindowsEnabled,
                            snapBarEnabled = cfg.snapBarOnTopDrag,
                            externalSnapPopupOpen = viewModel.snapLayoutsOpenForWindowId == win.id,
                            onDismissExternalSnapPopup = { viewModel.snapLayoutsOpenForWindowId = null },
                            onFocus = { viewModel.focusWindow(win.id) },
                            onMinimize = { viewModel.minimizeWindow(win.id) },
                            onToggleMaximize = { viewModel.toggleMaximizeWindow(win.id) },
                            onClose = { viewModel.closeWindow(win.id) },
                            onSnap = { region -> viewModel.snapWindow(win.id, region) },
                            onMove = { dx, dy -> viewModel.moveWindow(win.id, dx, dy) },
                            onResize = { dw, dh -> viewModel.resizeWindow(win.id, dw, dh) },
                            onSnapPreviewChange = { snapPreview = it },
                            onTopSnapBarChange = { show, id ->
                                viewModel.showTopSnapBar = show
                                viewModel.draggingWindowId = id
                            },
                            onTitleBarShake = { viewModel.onTitleBarShake(win.id) }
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

                // Authentic Windows 11 Top-Edge Snap Bar (slides down when dragging a window toward top!)
                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.showTopSnapBar && viewModel.draggingWindowId != null,
                    enter = fadeIn() + slideInVertically { -it },
                    exit = fadeOut() + slideOutVertically { -it },
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    com.windows11.app.ui.window.Win11TopSnapBar(
                        onSelectRegion = { region ->
                            val targetId = viewModel.draggingWindowId ?: viewModel.activeWindowId
                            if (targetId != null) viewModel.snapWindow(targetId, region)
                            viewModel.showTopSnapBar = false
                            viewModel.draggingWindowId = null
                        },
                        onDismiss = {
                            viewModel.showTopSnapBar = false
                            viewModel.draggingWindowId = null
                        }
                    )
                }

                // Authentic Windows 11 Snap Assist (fills companion zone with remaining open windows!)
                val assistRegion = viewModel.snapAssistTargetRegion
                val assistSourceId = viewModel.snapAssistSourceWindowId
                if (assistRegion != null && assistSourceId != null) {
                    val candidates = viewModel.windows.filter {
                        it.id != assistSourceId && it.desktopIndex == viewModel.currentDesktopIndex
                    }
                    if (candidates.isNotEmpty()) {
                        com.windows11.app.ui.window.Win11SnapAssistOverlay(
                            targetRegion = assistRegion,
                            candidateWindows = candidates,
                            workspaceWidthDp = wDp,
                            workspaceHeightDp = hDp,
                            onPickWindow = { pickedId -> viewModel.applySnapAssistChoice(pickedId) },
                            onDismiss = { viewModel.dismissSnapAssist() }
                        )
                    }
                }

                AeroSnapGhostOverlay(
                    region = snapPreview,
                    workspaceWidthDp = wDp,
                    workspaceHeightDp = hDp
                )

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

                androidx.compose.animation.AnimatedVisibility(
                    visible = viewModel.activeFlyout == ActiveFlyout.TASK_VIEW,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Win11TaskViewOverlay(viewModel = viewModel)
                }

                if (viewModel.activeFlyout == ActiveFlyout.ALT_TAB) {
                    Win11AltTabOverlay(viewModel = viewModel)
                }

                // Authentic Windows 11 Setup Dialog for Floating Title Bar (— □ ✕) over Android apps
                val pendingPkg = viewModel.overlaySetupPromptPackage
                if (pendingPkg != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x70000000))
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {},
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.width(440.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = colors.flyoutBg,
                            border = BorderStroke(1.dp, colors.flyoutBorder),
                            shadowElevation = 24.dp
                        ) {
                            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Windows11LogoIcon(size = 22.dp)
                                    Text(
                                        "Enable Windows 11 Window Controls",
                                        color = colors.textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    "Allow \"Display over other apps\" so Android apps like YouTube, Chrome, and WhatsApp open with a genuine Windows 11 Title Bar (Minimize —, Maximize □, Close ✕) and persistent Taskbar.",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Win11FluentButton(
                                        text = "Open Anyway",
                                        accent = false,
                                        onClick = { viewModel.dismissOverlayPromptAndLaunch() }
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Win11FluentButton(
                                        text = "Enable Window Controls",
                                        accent = true,
                                        onClick = {
                                            viewModel.overlaySetupPromptPackage = null
                                            viewModel.systemController.openOverlayPermissionSettings()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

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
                        shape = RoundedCornerShape(6.dp),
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

            Win11Taskbar(viewModel = viewModel)
        }

        if (cfg.nightLightEnabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x2EFF8A24))
            )
        }

        androidx.compose.animation.AnimatedVisibility(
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
