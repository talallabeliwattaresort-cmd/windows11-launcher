package com.windows11.app.ui.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.R
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.model.InstalledAndroidApp
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.ui.components.AndroidAppIcon
import com.windows11.app.ui.components.BuiltInAppIcon
import com.windows11.app.ui.components.Win11ResourceIcon
import com.windows11.app.viewmodel.DesktopViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Win11StartMenu(
    viewModel: DesktopViewModel,
    initialFocusSearch: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    val cfg = viewModel.config
    var searchQuery by remember { mutableStateOf("") }
    var showAllApps by remember { mutableStateOf(false) }
    var showPowerMenu by remember { mutableStateOf(false) }

    val query = searchQuery.trim().lowercase()
    val isSearching = query.isNotEmpty() || initialFocusSearch

    // Auto-include popular tablet Android apps (YouTube, Chrome, Play Store, Gmail, Camera, Gallery) into Pinned view
    val pinnedKeys = remember(cfg.pinnedStartIds, viewModel.installedApps) {
        val popularPkgs = listOf(
            "com.google.android.youtube",
            "com.android.chrome",
            "com.android.vending",
            "com.google.android.gm",
            "com.whatsapp",
            "com.spotify.music"
        )
        val installedSet = viewModel.installedApps.map { it.packageName }.toSet()
        val autoAndroid = popularPkgs.filter { it in installedSet }.map { "android:$it" }
        (cfg.pinnedStartIds + autoAndroid).distinct().take(18)
    }

    val filteredBuiltIn = remember(query) {
        if (query.isEmpty()) BuiltInAppId.entries
        else BuiltInAppId.entries.filter {
            it.title.lowercase().contains(query) || it.category.lowercase().contains(query)
        }
    }
    val filteredAndroid = remember(query, viewModel.installedApps) {
        if (query.isEmpty()) viewModel.installedApps
        else viewModel.installedApps.filter {
            it.label.lowercase().contains(query) || it.packageName.lowercase().contains(query)
        }
    }

    Surface(
        modifier = modifier
            .width(580.dp)
            .height(540.dp),
        shape = RoundedCornerShape(10.dp),
        color = colors.flyoutBg,
        border = BorderStroke(1.dp, colors.flyoutBorder),
        shadowElevation = 24.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Authentic Windows 11 Search Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 26.dp, end = 26.dp, top = 22.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(colors.searchBarBg)
                        .border(1.dp, colors.divider, RoundedCornerShape(17.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Win11ResourceIcon(resId = R.drawable.win11_ic_search, contentDescription = "Search", size = 15.dp)
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search for apps, settings, and documents",
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 12.sp),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }

            // Content Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 26.dp)
            ) {
                when {
                    query.isNotEmpty() -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (filteredBuiltIn.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Apps",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                items(filteredBuiltIn) { appId ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(5.dp))
                                            .clickable { viewModel.openBuiltInApp(appId) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BuiltInAppIcon(appId = appId, size = 26.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(appId.title, color = colors.textPrimary, fontSize = 13.sp)
                                            Text("App", color = colors.textSecondary, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }

                            if (filteredAndroid.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Installed Apps (${filteredAndroid.size})",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                    )
                                }
                                items(filteredAndroid, key = { it.packageName }) { app ->
                                    AndroidAppListRow(app = app, viewModel = viewModel)
                                }
                            }
                        }
                    }

                    showAllApps || isSearching -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("All", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.surfaceCard)
                                        .border(1.dp, colors.divider, RoundedCornerShape(4.dp))
                                        .clickable { showAllApps = false }
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(14.dp))
                                    Text("Back", color = colors.textPrimary, fontSize = 11.sp)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                items(BuiltInAppId.entries) { appId ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(5.dp))
                                            .clickable { viewModel.openBuiltInApp(appId) }
                                            .padding(horizontal = 8.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BuiltInAppIcon(appId = appId, size = 24.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Text(appId.title, color = colors.textPrimary, fontSize = 12.sp)
                                    }
                                }
                                items(viewModel.installedApps, key = { it.packageName }) { app ->
                                    AndroidAppListRow(app = app, viewModel = viewModel)
                                }
                            }
                        }
                    }

                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Pinned Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Pinned", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.surfaceCard)
                                        .border(1.dp, colors.divider, RoundedCornerShape(4.dp))
                                        .clickable { showAllApps = true }
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("All", color = colors.textPrimary, fontSize = 11.sp)
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(14.dp))
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Authentic 6-column Pinned Grid with original icons
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(6),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1.45f),
                                contentPadding = PaddingValues(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(pinnedKeys) { key ->
                                    StartPinnedTile(appKey = key, viewModel = viewModel)
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            // Recommended Section
                            Text("Recommended", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))

                            val recentItems = if (viewModel.recentAppKeys.isNotEmpty()) {
                                viewModel.recentAppKeys.take(4)
                            } else {
                                listOf("builtin:FILE_EXPLORER", "builtin:EDGE", "builtin:NOTEPAD", "builtin:SETTINGS")
                            }

                            Column(
                                modifier = Modifier.weight(0.70f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                recentItems.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { key ->
                                            RecommendedChip(
                                                appKey = key,
                                                viewModel = viewModel,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Darker Windows 11 Footer Bar
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(if (colors.isDark) Color(0xFF17191F) else Color(0xFFE6ECF4))
                    .padding(horizontal = 26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .clickable { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.25f))
                            .border(1.dp, colors.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    }
                    Text(cfg.userName, color = colors.textPrimary, fontSize = 12.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .clickable { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS) },
                        contentAlignment = Alignment.Center
                    ) {
                        Win11ResourceIcon(resId = R.drawable.win11_ic_settings, contentDescription = "Settings", size = 18.dp)
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .clickable {
                                viewModel.showContextMenu(
                                    xDp = viewModel.workspaceWidthDp / 2f + 100f,
                                    yDp = viewModel.workspaceHeightDp - 200f,
                                    entries = listOf(
                                        com.windows11.app.model.Win11MenuEntry("Lock", shortcut = "Win+L") {
                                            viewModel.dismissFlyouts()
                                            viewModel.isLocked = true
                                        },
                                        com.windows11.app.model.Win11MenuEntry(
                                            if (viewModel.pureWindowsPinActive) "Exit Pure Windows Lock" else "Pure Windows Lock (Block Android Bars)"
                                        ) {
                                            viewModel.dismissFlyouts()
                                            viewModel.pureWindowsPinActive = !viewModel.pureWindowsPinActive
                                        },
                                        com.windows11.app.model.Win11MenuEntry("", isDivider = true),
                                        com.windows11.app.model.Win11MenuEntry("Set as Default Launcher") {
                                            viewModel.dismissFlyouts()
                                            viewModel.systemController.openDefaultLauncherChooser()
                                        },
                                        com.windows11.app.model.Win11MenuEntry("Close all windows") {
                                            viewModel.windows.clear()
                                            viewModel.runningAndroidPackages.clear()
                                            viewModel.activeWindowId = null
                                            viewModel.dismissFlyouts()
                                        },
                                        com.windows11.app.model.Win11MenuEntry("Android Settings") {
                                            viewModel.dismissFlyouts()
                                            viewModel.systemController.openSystemSettings()
                                        }
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Power", tint = colors.textPrimary, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StartPinnedTile(
    appKey: String,
    viewModel: DesktopViewModel
) {
    val colors = LocalWin11Colors.current
    val builtIn = if (appKey.startsWith("builtin:")) BuiltInAppId.fromName(appKey.removePrefix("builtin:")) else null
    val androidApp = if (appKey.startsWith("android:")) {
        val pkg = appKey.removePrefix("android:")
        viewModel.installedApps.firstOrNull { it.packageName == pkg }
    } else null

    val title = builtIn?.title ?: androidApp?.label ?: return

    fun openMenu() {
        val entries = buildList {
            add(com.windows11.app.model.Win11MenuEntry("Open") { viewModel.launchByAppKey(appKey) })
            add(com.windows11.app.model.Win11MenuEntry("Pin / Unpin Taskbar") { viewModel.pinToTaskbar(appKey) })
            if (androidApp != null) {
                add(com.windows11.app.model.Win11MenuEntry("Send to Desktop") { viewModel.addAndroidAppToDesktop(androidApp) })
            }
            add(com.windows11.app.model.Win11MenuEntry("Unpin from Start") { viewModel.pinToStart(appKey) })
        }
        viewModel.showContextMenu(viewModel.workspaceWidthDp / 2f, viewModel.workspaceHeightDp / 2f, entries)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .combinedClickable(
                onClick = { viewModel.launchByAppKey(appKey) },
                onLongClick = { openMenu() }
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (builtIn != null) {
            BuiltInAppIcon(appId = builtIn, size = 32.dp)
        } else if (androidApp != null) {
            AndroidAppIcon(packageName = androidApp.packageName, viewModel = viewModel, size = 32.dp)
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun RecommendedChip(
    appKey: String,
    viewModel: DesktopViewModel,
    modifier: Modifier = Modifier
) {
    val colors = LocalWin11Colors.current
    val builtIn = if (appKey.startsWith("builtin:")) BuiltInAppId.fromName(appKey.removePrefix("builtin:")) else null
    val androidApp = if (appKey.startsWith("android:")) {
        val pkg = appKey.removePrefix("android:")
        viewModel.installedApps.firstOrNull { it.packageName == pkg }
    } else null
    val label = builtIn?.title ?: androidApp?.label ?: return

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .clickable { viewModel.launchByAppKey(appKey) }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (builtIn != null) BuiltInAppIcon(appId = builtIn, size = 26.dp)
        else if (androidApp != null) AndroidAppIcon(androidApp.packageName, viewModel, size = 26.dp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, color = colors.textPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Recently opened", color = colors.textSecondary, fontSize = 10.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AndroidAppListRow(
    app: InstalledAndroidApp,
    viewModel: DesktopViewModel
) {
    val colors = LocalWin11Colors.current

    fun openMenu() {
        viewModel.showContextMenu(
            viewModel.workspaceWidthDp / 2f,
            viewModel.workspaceHeightDp / 2f - 40f,
            listOf(
                com.windows11.app.model.Win11MenuEntry("Open in Windows 11 Window") {
                    viewModel.launchAndroidApp(app.packageName, forceFreeform = true)
                },
                com.windows11.app.model.Win11MenuEntry("Open Fullscreen") {
                    viewModel.launchAndroidApp(app.packageName, forceFreeform = false)
                },
                com.windows11.app.model.Win11MenuEntry("", isDivider = true),
                com.windows11.app.model.Win11MenuEntry("Pin / Unpin Start") { viewModel.pinToStart("android:${app.packageName}") },
                com.windows11.app.model.Win11MenuEntry("Pin / Unpin Taskbar") { viewModel.pinToTaskbar("android:${app.packageName}") },
                com.windows11.app.model.Win11MenuEntry("Send to Desktop") { viewModel.addAndroidAppToDesktop(app) },
                com.windows11.app.model.Win11MenuEntry("", isDivider = true),
                com.windows11.app.model.Win11MenuEntry("App Info") { viewModel.systemController.openAndroidAppInfo(app.packageName) },
                com.windows11.app.model.Win11MenuEntry("Uninstall", destructive = true) { viewModel.systemController.requestUninstallApp(app.packageName) }
            )
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .combinedClickable(
                onClick = { viewModel.launchAndroidApp(app.packageName) },
                onLongClick = { openMenu() }
            )
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AndroidAppIcon(packageName = app.packageName, viewModel = viewModel, size = 26.dp)
        Spacer(Modifier.width(12.dp))
        Text(
            text = app.label,
            color = colors.textPrimary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
