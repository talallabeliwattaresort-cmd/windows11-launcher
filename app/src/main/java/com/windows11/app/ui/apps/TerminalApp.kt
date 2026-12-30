package com.windows11.app.ui.apps

import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.BuildConfig
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.viewmodel.DesktopViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TerminalApp(viewModel: DesktopViewModel) {
    var cwd by remember { mutableStateOf(viewModel.getWin11DesktopDir()) }
    var command by remember { mutableStateOf("") }
    val lines = remember {
        mutableStateListOf(
            "Windows PowerShell 11 [Version ${BuildConfig.VERSION_NAME}]",
            "(c) Windows 11 Launcher for ${viewModel.systemStatus.deviceModel}. Type 'help' for commands.",
            ""
        )
    }
    val listState = rememberLazyListState()

    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) listState.animateScrollToItem(lines.lastIndex)
    }

    fun runCommand(raw: String) {
        val trimmed = raw.trim()
        lines.add("PS ${cwd.name}> $trimmed")
        if (trimmed.isEmpty()) return

        val parts = trimmed.split(Regex("\\s+"))
        val cmd = parts[0].lowercase()
        val arg = trimmed.removePrefix(parts[0]).trim()

        when (cmd) {
            "help" -> {
                lines.add("Available commands:")
                lines.add("  help           Show this help list")
                lines.add("  ver            Show Windows 11 version")
                lines.add("  sysinfo        Show real tablet hardware specs")
                lines.add("  ipconfig       Show tablet IP & Wi-Fi status")
                lines.add("  dir / ls       List files in current directory")
                lines.add("  cd <dir>       Change directory (.., /, home, desktop)")
                lines.add("  pwd            Print working directory")
                lines.add("  cat <file>     Display text file contents")
                lines.add("  mkdir <name>   Create new folder")
                lines.add("  echo <text>    Print text")
                lines.add("  date           Show current date and time")
                lines.add("  apps           List built-in & Android apps count")
                lines.add("  start <app>    Launch built-in app (edge, notepad, calc, settings, explorer)")
                lines.add("  cls / clear    Clear terminal output")
            }
            "ver" -> lines.add("Windows 11 Tablet Launcher [${BuildConfig.APPLICATION_ID} v${BuildConfig.VERSION_NAME}]")
            "whoami" -> lines.add("${viewModel.systemStatus.deviceModel}\\${viewModel.config.userName}")
            "date" -> lines.add(SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.getDefault()).format(Date()))
            "sysinfo" -> {
                val s = viewModel.systemStatus
                lines.add("Device Model   : ${s.deviceModel}")
                lines.add("OS Base        : Android ${s.androidVersion}")
                lines.add("CPU Cores      : ${s.cpuCores}")
                lines.add("Memory (RAM)   : ${s.ramUsedMb} MB / ${s.ramTotalMb} MB")
                lines.add(String.format(Locale.US, "Storage        : %.1f GB / %.1f GB", s.storageUsedGb, s.storageTotalGb))
                lines.add(String.format(Locale.US, "Battery        : %d%% (%.1f°C)", s.batteryPercent, s.batteryTempC))
            }
            "ipconfig" -> {
                val s = viewModel.systemStatus
                lines.add("Wireless LAN adapter Wi-Fi:")
                lines.add("   Status . . . . . : ${if (s.wifiConnected) "Connected (${s.wifiSsid})" else "Disconnected"}")
                lines.add("   IPv4 Address . . : ${s.ipAddress}")
            }
            "pwd" -> lines.add(cwd.absolutePath)
            "dir", "ls" -> {
                val children = cwd.listFiles()?.sortedBy { it.name.lowercase() }
                if (children.isNullOrEmpty()) {
                    lines.add("(empty directory)")
                } else {
                    children.take(40).forEach { f ->
                        val tag = if (f.isDirectory) "<DIR>" else "${f.length()} B"
                        lines.add("  ${tag.padEnd(12)} ${f.name}")
                    }
                }
            }
            "cd" -> {
                val next = when (arg.lowercase()) {
                    "", "home", "~" -> Environment.getExternalStorageDirectory()
                    "desktop" -> viewModel.getWin11DesktopDir()
                    "documents" -> viewModel.getWin11DocumentsDir()
                    ".." -> cwd.parentFile ?: cwd
                    else -> File(if (arg.startsWith("/")) arg else "${cwd.absolutePath}/$arg")
                }
                if (next.exists() && next.isDirectory && next.canRead()) {
                    cwd = next
                } else {
                    lines.add("cd: cannot access '$arg': No such readable directory")
                }
            }
            "mkdir" -> {
                if (arg.isBlank()) lines.add("Usage: mkdir <folder_name>")
                else {
                    val f = File(cwd, arg)
                    if (f.mkdirs()) lines.add("Created folder: ${f.name}")
                    else lines.add("Failed to create folder '$arg'")
                }
            }
            "cat" -> {
                val f = File(cwd, arg)
                if (f.exists() && f.isFile && f.canRead()) {
                    runCatching { f.readText().take(2000) }.getOrDefault("(unreadable)").lines().forEach { lines.add(it) }
                } else {
                    lines.add("cat: '$arg' not found")
                }
            }
            "echo" -> lines.add(arg)
            "apps" -> {
                lines.add("Built-in Windows 11 apps: ${BuiltInAppId.entries.size}")
                lines.add("Installed Android apps  : ${viewModel.installedApps.size}")
            }
            "start" -> {
                val target = when (arg.lowercase()) {
                    "edge", "browser" -> BuiltInAppId.EDGE
                    "notepad" -> BuiltInAppId.NOTEPAD
                    "calc", "calculator" -> BuiltInAppId.CALCULATOR
                    "settings" -> BuiltInAppId.SETTINGS
                    "explorer", "files" -> BuiltInAppId.FILE_EXPLORER
                    "paint" -> BuiltInAppId.PAINT
                    "clock" -> BuiltInAppId.CLOCK
                    "photos" -> BuiltInAppId.PHOTOS
                    "taskmgr", "taskmanager" -> BuiltInAppId.TASK_MANAGER
                    "store" -> BuiltInAppId.STORE
                    else -> null
                }
                if (target != null) {
                    viewModel.openBuiltInApp(target)
                    lines.add("Launched ${target.title}")
                } else {
                    lines.add("Unknown app '$arg'. Try: edge, notepad, calc, settings, explorer, paint, clock, photos, taskmgr, store")
                }
            }
            "cls", "clear" -> lines.clear()
            else -> lines.add("'$cmd' is not recognized as a command. Type 'help' for available commands.")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0C0F14))
            .padding(12.dp)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            items(lines) { line ->
                Text(
                    text = line,
                    color = if (line.startsWith("PS ")) Color(0xFF60CDFF) else Color(0xFFE6EDF3),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PS ${cwd.name}>",
                color = Color(0xFF60CDFF),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                BasicTextField(
                    value = command,
                    onValueChange = { command = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                    cursorBrush = SolidColor(Color(0xFF60CDFF)),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        runCommand(command)
                        command = ""
                    }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
