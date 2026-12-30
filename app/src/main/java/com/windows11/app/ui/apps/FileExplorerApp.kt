package com.windows11.app.ui.apps

import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.viewmodel.DesktopViewModel
import java.io.File
import java.util.Locale

@Composable
fun FileExplorerApp(
    viewModel: DesktopViewModel,
    initialPath: String? = null,
    startOnThisPc: Boolean = false
) {
    val colors = LocalWin11Colors.current
    val extRoot = remember { Environment.getExternalStorageDirectory() }
    val desktopDir = remember { viewModel.getWin11DesktopDir() }
    val docsDir = remember { viewModel.getWin11DocumentsDir() }
    val downloadsDir = remember { Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS) }
    val picturesDir = remember { Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES) }
    val musicDir = remember { Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC) }

    var showThisPc by remember { mutableStateOf(startOnThisPc && initialPath == null) }
    var currentDir by remember {
        mutableStateOf(
            initialPath?.let { File(it) }?.takeIf { it.exists() && it.isDirectory } ?: extRoot
        )
    }
    val history = remember { mutableStateListOf<File>() }
    var searchQuery by remember { mutableStateOf("") }
    var gridView by remember { mutableStateOf(true) }
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val hasAllFiles = remember(refreshTick) { viewModel.systemController.hasAllFilesAccess() }

    val filesList = remember(currentDir, searchQuery, refreshTick, showThisPc) {
        if (showThisPc) emptyList()
        else {
            val listed = currentDir.listFiles()?.toList().orEmpty()
                .filter { !it.name.startsWith(".") }
                .filter { searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true) }
                .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            listed
        }
    }

    fun navigateTo(target: File) {
        if (!showThisPc) history.add(currentDir)
        showThisPc = false
        currentDir = target
        selectedFile = null
    }

    fun openFile(file: File) {
        if (file.isDirectory) {
            navigateTo(file)
            return
        }
        val ext = file.extension.lowercase()
        when (ext) {
            "txt", "md", "json", "log", "xml", "kt", "java", "csv", "ini" -> {
                viewModel.openBuiltInApp(BuiltInAppId.NOTEPAD, launchArg = file.absolutePath, forceNewInstance = true)
            }
            "jpg", "jpeg", "png", "webp", "gif" -> {
                viewModel.openBuiltInApp(BuiltInAppId.PHOTOS, launchArg = file.absolutePath)
            }
            else -> {
                val ok = viewModel.systemController.openFileWithExternalApp(file)
                if (!ok) viewModel.showToast("No app available to open ${file.name}")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.windowBg)) {
        // Command Ribbon (Win11 File Explorer top bar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(colors.windowSidebarBg)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ExplorerActionChip(Icons.Rounded.CreateNewFolder, "New folder") {
                if (!showThisPc) {
                    var i = 1
                    var f = File(currentDir, "New folder")
                    while (f.exists()) {
                        i++
                        f = File(currentDir, "New folder ($i)")
                    }
                    if (f.mkdirs()) {
                        refreshTick++
                        viewModel.showToast("Created ${f.name}")
                    } else {
                        viewModel.showToast("Grant All Files Access to create folders here")
                    }
                }
            }

            if (selectedFile != null) {
                ExplorerActionChip(Icons.Rounded.Delete, "Delete") {
                    val target = selectedFile
                    if (target != null && target.deleteRecursively()) {
                        selectedFile = null
                        refreshTick++
                        viewModel.showToast("Deleted ${target.name}")
                    } else {
                        viewModel.showToast("Could not delete item")
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            ExplorerActionChip(
                icon = if (gridView) Icons.Rounded.List else Icons.Rounded.GridView,
                label = if (gridView) "List" else "Grid"
            ) { gridView = !gridView }

            if (!hasAllFiles) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.accent)
                        .clickable { viewModel.systemController.openAllFilesAccessSettings() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("Grant Full Storage Access", color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Address & Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = if (history.isNotEmpty()) colors.textPrimary else colors.textDisabled,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .clickable(enabled = history.isNotEmpty()) {
                        currentDir = history.removeAt(history.lastIndex)
                        showThisPc = false
                    }
                    .padding(4.dp)
            )
            Icon(
                Icons.Rounded.ArrowUpward,
                contentDescription = "Up",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .clickable {
                        val parent = currentDir.parentFile
                        if (parent != null && parent.canRead()) navigateTo(parent)
                        else showThisPc = true
                    }
                    .padding(4.dp)
            )
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = "Refresh",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .clickable { refreshTick++ }
                    .padding(4.dp)
            )

            // Path Breadcrumb Box
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.inputBg)
                    .border(1.dp, colors.divider, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showThisPc) "This PC" else currentDir.absolutePath,
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Search box
            Row(
                modifier = Modifier
                    .width(170.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.inputBg)
                    .border(1.dp, colors.divider, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Box(Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) Text("Search", color = colors.textSecondary, fontSize = 11.sp)
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 11.sp),
                        cursorBrush = SolidColor(colors.accent)
                    )
                }
            }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))

        // Main Split: Left Navigation Pane + Right Content Area
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Sidebar
            Column(
                modifier = Modifier
                    .width(176.dp)
                    .fillMaxHeight()
                    .background(colors.windowSidebarBg)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ExplorerNavItem(Icons.Rounded.Computer, "This PC", showThisPc) { showThisPc = true }
                ExplorerNavItem(Icons.Rounded.Folder, "Desktop", !showThisPc && currentDir == desktopDir) { navigateTo(desktopDir) }
                ExplorerNavItem(Icons.Rounded.Description, "Documents", !showThisPc && currentDir == docsDir) { navigateTo(docsDir) }
                ExplorerNavItem(Icons.Rounded.Download, "Downloads", !showThisPc && currentDir == downloadsDir) { navigateTo(downloadsDir) }
                ExplorerNavItem(Icons.Rounded.Image, "Pictures", !showThisPc && currentDir == picturesDir) { navigateTo(picturesDir) }
                ExplorerNavItem(Icons.Rounded.MusicNote, "Music", !showThisPc && currentDir == musicDir) { navigateTo(musicDir) }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
                Spacer(Modifier.height(6.dp))
                ExplorerNavItem(Icons.Rounded.Storage, "Local Disk (C:)", !showThisPc && currentDir == extRoot) { navigateTo(extRoot) }
            }

            Box(Modifier.width(1.dp).fillMaxHeight().background(colors.divider))

            // Content Area
            Box(modifier = Modifier.weight(1f).fillMaxHeight().padding(12.dp)) {
                if (showThisPc) {
                    val status = viewModel.systemStatus
                    val usedFraction = (status.storageUsedGb / status.storageTotalGb.coerceAtLeast(1f)).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Devices and drives (1)", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier
                                .width(290.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surfaceCard)
                                .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
                                .clickable { navigateTo(extRoot) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Storage, contentDescription = null, tint = colors.accent, modifier = Modifier.size(36.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Local Disk (C:) • Internal", color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { usedFraction },
                                    color = if (usedFraction > 0.88f) Color(0xFFE74C3C) else colors.accent,
                                    trackColor = colors.divider,
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                                )
                                Spacer(Modifier.height(4.dp))
                                val freeGb = (status.storageTotalGb - status.storageUsedGb).coerceAtLeast(0f)
                                Text(
                                    String.format(Locale.US, "%.1f GB free of %.1f GB", freeGb, status.storageTotalGb),
                                    color = colors.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Text("Quick Folders", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickFolderCard("Desktop", desktopDir) { navigateTo(it) }
                            QuickFolderCard("Documents", docsDir) { navigateTo(it) }
                            QuickFolderCard("Downloads", downloadsDir) { navigateTo(it) }
                            QuickFolderCard("Pictures", picturesDir) { navigateTo(it) }
                        }
                    }
                } else if (filesList.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("This folder is empty.", color = colors.textSecondary, fontSize = 13.sp)
                            if (!hasAllFiles && currentDir == extRoot) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Tap 'Grant Full Storage Access' above to browse all Android folders.",
                                    color = colors.accent,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                } else if (gridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 104.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filesList, key = { it.absolutePath }) { file ->
                            val isSelected = selectedFile?.absolutePath == file.absolutePath
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) colors.accentLight else Color.Transparent)
                                    .clickable {
                                        if (isSelected) openFile(file) else selectedFile = file
                                    }
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = fileIconFor(file),
                                    contentDescription = file.name,
                                    tint = fileColorFor(file, colors.accent),
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = file.name,
                                    color = colors.textPrimary,
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items(filesList, key = { it.absolutePath }) { file ->
                            val isSelected = selectedFile?.absolutePath == file.absolutePath
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) colors.accentLight else Color.Transparent)
                                    .clickable {
                                        if (isSelected) openFile(file) else selectedFile = file
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = fileIconFor(file),
                                    contentDescription = null,
                                    tint = fileColorFor(file, colors.accent),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(file.name, color = colors.textPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (file.isDirectory) "Folder" else formatFileSize(file.length()),
                                    color = colors.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickFolderCard(label: String, file: File, onClick: (File) -> Unit) {
    val colors = LocalWin11Colors.current
    Column(
        modifier = Modifier
            .width(100.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceCard)
            .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
            .clickable { onClick(file) }
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Rounded.Folder, contentDescription = null, tint = Color(0xFFFFD452), modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = colors.textPrimary, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun ExplorerActionChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = LocalWin11Colors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
        Text(label, color = colors.textPrimary, fontSize = 11.sp)
    }
}

@Composable
private fun ExplorerNavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalWin11Colors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) colors.accentLight else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) colors.accent else colors.textSecondary, modifier = Modifier.size(17.dp))
        Text(label, color = colors.textPrimary, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

private fun fileIconFor(file: File): ImageVector = when {
    file.isDirectory -> Icons.Rounded.Folder
    file.extension.lowercase() in setOf("png", "jpg", "jpeg", "webp", "gif") -> Icons.Rounded.Image
    file.extension.lowercase() in setOf("mp3", "wav", "ogg", "m4a") -> Icons.Rounded.MusicNote
    file.extension.lowercase() in setOf("txt", "md", "json", "log", "pdf") -> Icons.Rounded.Description
    else -> Icons.Rounded.InsertDriveFile
}

private fun fileColorFor(file: File, accent: Color): Color = when {
    file.isDirectory -> Color(0xFFFFD452)
    file.extension.lowercase() in setOf("png", "jpg", "jpeg", "webp", "gif") -> Color(0xFF4CC2FF)
    file.extension.lowercase() in setOf("mp3", "wav", "ogg", "m4a") -> Color(0xFFC29BFF)
    else -> accent
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f GB", bytes / (1024f * 1024f * 1024f))
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024f)
    else -> "$bytes B"
}
