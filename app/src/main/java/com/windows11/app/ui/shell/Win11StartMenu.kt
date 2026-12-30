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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.model.InstalledAndroidApp
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.ui.components.AndroidAppIcon
import com.windows11.app.ui.components.BuiltInAppIcon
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
            .width(560.dp)
            .height(540.dp),
        shape = RoundedCornerShape(12.dp),
        color = colors.flyoutBg,
        border = BorderStroke(1.dp, colors.flyoutBorder),
        shadowElevation = 24.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Windows 11 Search Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(colors.searchBarBg)
                        .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(19.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search for apps, settings, and documents",
                                color = colors.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.sp),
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
                                .size(16.dp)
                                .clickable { searchQuery = "" }
                        )
                    }
                }
            }

            // Main Body: Search Results OR All Apps OR Pinned + Recommended
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp)
            ) {
                when {
                    query.isNotEmpty() -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (filteredBuiltIn.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Windows 11 Apps",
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
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { viewModel.openBuiltInApp(appId) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BuiltInAppIcon(appId = appId, size = 26.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(appId.title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                            Text("Windows 11 • ${appId.category}", color = colors.textSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }

                            if (filteredAndroid.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Installed Android Apps (${filteredAndroid.size})",
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                                    )
                                }
                                items(filteredAndroid, key = { it.packageName }) { app ->
                                    AndroidAppListRow(app = app, viewModel = viewModel)
                                }
                            }

                            if (filteredBuiltIn.isEmpty() && filteredAndroid.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("No results for \"$searchQuery\"", color = colors.textSecondary, fontSize = 13.sp)
                                    }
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
                                Text(
                                    text = "All apps (${BuiltInAppId.entries.size + viewModel.installedApps.size})",
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(colors.surfaceCard)
                                        .border(1.dp, colors.divider, RoundedCornerShape(5.dp))
                                        .clickable { showAllApps = false }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(15.dp))
                                    Text("Back", color = colors.textPrimary, fontSize = 11.sp)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                item {
                                    Text(
                                        "Windows 11 Built-in",
                                        color = colors.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                                items(BuiltInAppId.entries) { appId ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { viewModel.openBuiltInApp(appId) }
                                            .padding(horizontal = 8.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BuiltInAppIcon(appId = appId, size = 24.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Text(appId.title, color = colors.textPrimary, fontSize = 13.sp)
                                    }
                                }
                                item {
                                    Text(
                                        "Android Apps (Long-press for options)",
                                        color = colors.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                                    )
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
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(colors.surfaceCard)
                                        .border(1.dp, colors.divider, RoundedCornerShape(5.dp))
                                        .clickable { showAllApps = true }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("All apps", color = colors.textPrimary, fontSize = 11.sp)
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(15.dp))
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Pinned 6-Column Grid
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(6),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1.35f),
                                contentPadding = PaddingValues(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(cfg.pinnedStartIds) { key ->
                                    StartPinnedTile(appKey = key, viewModel = viewModel)
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            // Recommended Section (Recently used apps)
                            Text("Recommended", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))

                            val recentItems = if (viewModel.recentAppKeys.isNotEmpty()) {
                                viewModel.recentAppKeys.take(4)
                            } else {
                                listOf("builtin:FILE_EXPLORER", "builtin:EDGE", "builtin:NOTEPAD", "builtin:SETTINGS")
                            }

                            Column(
                                modifier = Modifier.weight(0.75f),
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

            // Bottom Bar (User Profile + Power Menu)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.divider)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(colors.windowSidebarBg.copy(alpha = 0.55f))
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.25f))
                            .border(1.dp, colors.accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    }
                    Text(cfg.userName, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { viewModel.openBuiltInApp(BuiltInAppId.SETTINGS) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { showPowerMenu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Power", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }

                        DropdownMenu(
                            expanded = showPowerMenu,
                            onDismissRequest = { showPowerMenu = false },
                            modifier = Modifier.background(colors.flyoutBg)
                        ) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(16.dp)) },
                                text = { Text("Lock", color = colors.textPrimary, fontSize = 12.sp) },
                                onClick = {
                                    showPowerMenu = false
                                    viewModel.dismissFlyouts()
                                    viewModel.isLocked = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Set as Default Launcher", color = colors.textPrimary, fontSize = 12.sp) },
                                onClick = {
                                    showPowerMenu = false
                                    viewModel.dismissFlyouts()
                                    viewModel.systemController.openDefaultLauncherChooser()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Close all windows", color = colors.textPrimary, fontSize = 12.sp) },
                                onClick = {
                                    showPowerMenu = false
                                    viewModel.windows.clear()
                                    viewModel.activeWindowId = null
                                    viewModel.dismissFlyouts()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Android System Settings", color = colors.textPrimary, fontSize = 12.sp) },
                                onClick = {
                                    showPowerMenu = false
                                    viewModel.dismissFlyouts()
                                    viewModel.systemController.openSystemSettings()
                                }
                            )
                        }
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
    var showMenu by remember { mutableStateOf(false) }

    val builtIn = if (appKey.startsWith("builtin:")) BuiltInAppId.fromName(appKey.removePrefix("builtin:")) else null
    val androidApp = if (appKey.startsWith("android:")) {
        val pkg = appKey.removePrefix("android:")
        viewModel.installedApps.firstOrNull { it.packageName == pkg }
    } else null

    val title = builtIn?.title ?: androidApp?.label ?: return

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .combinedClickable(
                    onClick = { viewModel.launchByAppKey(appKey) },
                    onLongClick = { showMenu = true }
                )
                .padding(vertical = 6.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (builtIn != null) {
                BuiltInAppIcon(appId = builtIn, size = 30.dp)
            } else if (androidApp != null) {
                AndroidAppIcon(packageName = androidApp.packageName, viewModel = viewModel, size = 30.dp)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            modifier = Modifier.background(colors.flyoutBg)
        ) {
            DropdownMenuItem(
                text = { Text("Pin / Unpin Taskbar", color = colors.textPrimary, fontSize = 12.sp) },
                onClick = {
                    showMenu = false
                    viewModel.pinToTaskbar(appKey)
                }
            )
            DropdownMenuItem(
                text = { Text("Unpin from Start", color = colors.textPrimary, fontSize = 12.sp) },
                onClick = {
                    showMenu = false
                    viewModel.pinToStart(appKey)
                }
            )
        }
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
            .clip(RoundedCornerShape(6.dp))
            .clickable { viewModel.launchByAppKey(appKey) }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (builtIn != null) BuiltInAppIcon(appId = builtIn, size = 24.dp)
        else if (androidApp != null) AndroidAppIcon(androidApp.packageName, viewModel, size = 24.dp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, color = colors.textPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("Recently used", color = colors.textSecondary, fontSize = 10.sp)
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
    var menuExpanded by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .combinedClickable(
                    onClick = { viewModel.launchAndroidApp(app.packageName) },
                    onLongClick = { menuExpanded = true }
                )
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AndroidAppIcon(packageName = app.packageName, viewModel = viewModel, size = 26.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(app.label, color = colors.textPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.packageName, color = colors.textSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = "⋮",
                color = colors.textSecondary,
                fontSize = 16.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { menuExpanded = true }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            modifier = Modifier.background(colors.flyoutBg)
        ) {
            DropdownMenuItem(
                text = { Text("Open in Freeform Window", color = colors.textPrimary, fontSize = 12.sp) },
                onClick = {
                    menuExpanded = false
                    viewModel.launchAndroidApp(app.packageName, forceFreeform = true)
                }
            )
            DropdownMenuItem(
                text = { Text("Open Fullscreen", color = colors.textPrimary, fontSize = 12.sp) },
                onClick = {
                    menuExpanded = false
                    viewModel.launchAndroidApp(app.packageName, forceFreeform = false)
                }
            )
            DropdownMenuItem(
                text = { Text("Pin / Unpin Start", color = colors.textPrimary, fontSize = 12.sp) },
                onClick = {
                    menuExpanded = false
                    viewModel.pinToStart("android:${app.packageName}")
                }
            )
            DropdownMenuItem(
                text = { Text("Pin / Unpin Taskbar", color = colors.textPrimary, fontSize = 12.sp) },
                onClick = {
                    menuExpanded = false
                    viewModel.pinToTaskbar("android:${app.packageName}")
                }
            )
            DropdownMenuItem(
                text = { Text("Send to Desktop", color = colors.textPrimary, fontSize = 12.sp) },
                onClick = {
                    menuExpanded = false
                    viewModel.addAndroidAppToDesktop(app)
                }
            )
            DropdownMenuItem(
                text = { Text("App Info", color = colors.textPrimary, fontSize = 12.sp) },
                onClick = {
                    menuExpanded = false
                    viewModel.systemController.openAndroidAppInfo(app.packageName)
                }
            )
            DropdownMenuItem(
                text = { Text("Uninstall", color = Color(0xFFFF6B6B), fontSize = 12.sp) },
                onClick = {
                    menuExpanded = false
                    viewModel.systemController.requestUninstallApp(app.packageName)
                }
            )
        }
    }
}
