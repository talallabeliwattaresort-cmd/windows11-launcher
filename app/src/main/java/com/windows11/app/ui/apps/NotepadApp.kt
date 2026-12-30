package com.windows11.app.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.viewmodel.DesktopViewModel
import java.io.File

@Composable
fun NotepadApp(
    viewModel: DesktopViewModel,
    initialFilePath: String? = null
) {
    val colors = LocalWin11Colors.current
    var currentFile by remember { mutableStateOf(initialFilePath?.let { File(it) }) }
    var text by remember { mutableStateOf("") }
    var fontSizeSp by remember { mutableIntStateOf(14) }
    var dirty by remember { mutableStateOf(false) }

    LaunchedEffect(initialFilePath) {
        if (initialFilePath != null) {
            val f = File(initialFilePath)
            if (f.exists() && f.canRead()) {
                text = runCatching { f.readText() }.getOrDefault("")
                currentFile = f
                dirty = false
            }
        }
    }

    fun saveFile() {
        val target = currentFile ?: File(
            viewModel.getWin11DocumentsDir(),
            "Note_${System.currentTimeMillis() % 100000}.txt"
        )
        runCatching {
            target.parentFile?.mkdirs()
            target.writeText(text)
            currentFile = target
            dirty = false
            viewModel.showToast("Saved ${target.name}")
        }.onFailure {
            viewModel.showToast("Failed to save file: ${it.message}")
        }
    }

    val lineCount = remember(text) { text.count { it == '\n' } + 1 }

    Column(modifier = Modifier.fillMaxSize().background(colors.windowBg)) {
        // Menu Bar (File, Edit, View)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(colors.windowSidebarBg)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NotepadMenuBtn("New") {
                currentFile = null
                text = ""
                dirty = false
            }
            NotepadMenuBtn("Save") { saveFile() }
            NotepadMenuBtn("Clear") {
                text = ""
                dirty = true
            }
            Spacer(Modifier.weight(1f))
            NotepadMenuBtn("A-") { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(10) }
            Text("${fontSizeSp}pt", color = colors.textSecondary, fontSize = 11.sp)
            NotepadMenuBtn("A+") { fontSizeSp = (fontSizeSp + 2).coerceAtMost(28) }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))

        // Editor Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            if (text.isEmpty()) {
                Text("Start typing...", color = colors.textDisabled, fontSize = fontSizeSp.sp, fontFamily = FontFamily.Monospace)
            }
            BasicTextField(
                value = text,
                onValueChange = {
                    text = it
                    dirty = true
                },
                textStyle = TextStyle(
                    color = colors.textPrimary,
                    fontSize = fontSizeSp.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = (fontSizeSp + 6).sp
                ),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxSize()
            )
        }

        // Authentic Windows 11 Notepad Status Bar
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.divider))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(colors.windowSidebarBg)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = (currentFile?.name ?: "Untitled.txt") + if (dirty) " • Unsaved" else "",
                color = colors.textSecondary,
                fontSize = 10.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Lines: $lineCount", color = colors.textSecondary, fontSize = 10.sp)
                Text("${text.length} characters", color = colors.textSecondary, fontSize = 10.sp)
                Text("UTF-8", color = colors.textSecondary, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun NotepadMenuBtn(label: String, onClick: () -> Unit) {
    val colors = LocalWin11Colors.current
    Text(
        text = label,
        color = colors.textPrimary,
        fontSize = 12.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}
