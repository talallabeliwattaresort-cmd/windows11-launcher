package com.windows11.app.ui.apps

import android.content.ContentUris
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.windows11.app.model.BuiltInAppId
import com.windows11.app.theme.LocalWin11Colors
import com.windows11.app.ui.components.AndroidAppIcon
import com.windows11.app.ui.components.BuiltInAppIcon
import com.windows11.app.viewmodel.DesktopViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// ======================== PHOTOS APP ========================

private data class PhotoEntry(val uri: Uri, val name: String)

@Composable
fun PhotosApp(viewModel: DesktopViewModel, initialFilePath: String? = null) {
    val colors = LocalWin11Colors.current
    val context = LocalContext.current
    var photos by remember { mutableStateOf<List<PhotoEntry>>(emptyList()) }
    var selectedUri by remember {
        mutableStateOf(initialFilePath?.let { Uri.fromFile(File(it)) })
    }

    LaunchedEffect(Unit) {
        photos = withContext(Dispatchers.IO) {
            val result = mutableListOf<PhotoEntry>()
            runCatching {
                val proj = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME)
                context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    proj,
                    null,
                    null,
                    "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                    var count = 0
                    while (cursor.moveToNext() && count < 60) {
                        val id = cursor.getLong(idCol)
                        val name = cursor.getString(nameCol) ?: "Photo"
                        val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                        result.add(PhotoEntry(uri, name))
                        count++
                    }
                }
            }
            result
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.windowBg)) {
        if (selectedUri != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(colors.windowSidebarBg)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.clickable { selectedUri = null },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    Text("Back to Gallery", color = colors.textPrimary, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.accent)
                        .clickable {
                            viewModel.setWallpaper(viewModel.config.wallpaperId, selectedUri.toString())
                            viewModel.showToast("Set photo as Desktop Wallpaper")
                        }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text("Set as Wallpaper", color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            UriThumbnailImage(
                uri = selectedUri!!,
                sampleSize = 1,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().background(Color.Black).padding(8.dp)
            )
        } else {
            Text(
                text = "Gallery (${photos.size} photos)",
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(14.dp)
            )
            if (photos.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No photos found (grant Photos permission or save a Paint drawing!)", color = colors.textSecondary, fontSize = 12.sp)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 120.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)
                ) {
                    items(photos, key = { it.uri.toString() }) { entry ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1.2f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surfaceCard)
                                .clickable { selectedUri = entry.uri }
                        ) {
                            UriThumbnailImage(
                                uri = entry.uri,
                                sampleSize = 4,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UriThumbnailImage(
    uri: Uri,
    sampleSize: Int,
    contentScale: ContentScale,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bmp by remember(uri, sampleSize) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uri, sampleSize) {
        bmp = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    bmp?.let {
        Image(bitmap = it, contentDescription = null, contentScale = contentScale, modifier = modifier)
    }
}

// ======================== PAINT APP ========================

private data class PaintStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float
)

@Composable
fun PaintApp(viewModel: DesktopViewModel) {
    val colors = LocalWin11Colors.current
    val strokes = remember { mutableStateListOf<PaintStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var brushColor by remember { mutableStateOf(Color(0xFF0078D4)) }
    var brushSize by remember { mutableFloatStateOf(8f) }

    val palette = listOf(
        Color.Black, Color.White, Color(0xFFE53935), Color(0xFFFF9800),
        Color(0xFFFFEB3B), Color(0xFF43A047), Color(0xFF0078D4), Color(0xFF8E24AA)
    )

    Column(modifier = Modifier.fillMaxSize().background(colors.windowBg)) {
        // Fluent Paint Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(colors.windowSidebarBg)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            palette.forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(if (brushColor == swatch) 2.5.dp else 1.dp, colors.textPrimary, CircleShape)
                        .clickable { brushColor = swatch }
                )
            }
            Spacer(Modifier.width(8.dp))
            Text("Size", color = colors.textSecondary, fontSize = 11.sp)
            Slider(
                value = brushSize,
                onValueChange = { brushSize = it },
                valueRange = 2f..28f,
                modifier = Modifier.width(100.dp)
            )
            Spacer(Modifier.weight(1f))
            Icon(
                Icons.Rounded.Undo,
                contentDescription = "Undo",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .clickable { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }
                    .padding(3.dp)
            )
            Icon(
                Icons.Rounded.Delete,
                contentDescription = "Clear",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .clickable { strokes.clear() }
                    .padding(3.dp)
            )
            Icon(
                Icons.Rounded.Save,
                contentDescription = "Save PNG",
                tint = colors.accent,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .clickable {
                        val bmp = Bitmap.createBitmap(960, 600, Bitmap.Config.ARGB_8888)
                        val c = android.graphics.Canvas(bmp)
                        c.drawColor(android.graphics.Color.WHITE)
                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            style = android.graphics.Paint.Style.STROKE
                            strokeCap = android.graphics.Paint.Cap.ROUND
                            strokeJoin = android.graphics.Paint.Join.ROUND
                        }
                        strokes.forEach { st ->
                            paint.color = st.color.toArgb()
                            paint.strokeWidth = st.width
                            val p = android.graphics.Path()
                            st.points.forEachIndexed { idx, pt ->
                                if (idx == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
                            }
                            c.drawPath(p, paint)
                        }
                        val outDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                        val outFile = File(outDir, "Win11_Paint_${System.currentTimeMillis() % 100000}.png")
                        runCatching {
                            outDir.mkdirs()
                            FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                            viewModel.showToast("Saved drawing to Pictures/${outFile.name}")
                        }.onFailure {
                            val fallback = File(viewModel.getWin11DocumentsDir(), outFile.name)
                            FileOutputStream(fallback).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                            viewModel.showToast("Saved drawing to Documents/${fallback.name}")
                        }
                    }
                    .padding(3.dp)
            )
        }

        // White Drawing Canvas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White)
                .pointerInput(brushColor, brushSize) {
                    detectDragGestures(
                        onDragStart = { start -> activePoints = listOf(start) },
                        onDragEnd = {
                            if (activePoints.isNotEmpty()) {
                                strokes.add(PaintStroke(activePoints, brushColor, brushSize))
                                activePoints = emptyList()
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            activePoints = activePoints + change.position
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val allStrokes = if (activePoints.isNotEmpty()) {
                    strokes + PaintStroke(activePoints, brushColor, brushSize)
                } else strokes
                allStrokes.forEach { st ->
                    if (st.points.size == 1) {
                        drawCircle(st.color, radius = st.width / 2f, center = st.points.first())
                    } else if (st.points.size > 1) {
                        val path = Path().apply {
                            moveTo(st.points.first().x, st.points.first().y)
                            for (i in 1 until st.points.size) lineTo(st.points[i].x, st.points[i].y)
                        }
                        drawPath(path, color = st.color, style = Stroke(width = st.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        }
    }
}

// ======================== CLOCK APP ========================

@Composable
fun ClockApp() {
    val colors = LocalWin11Colors.current
    var tab by remember { mutableIntStateOf(0) } // 0=Focus Timer, 1=Stopwatch, 2=World Clock
    var focusSeconds by remember { mutableIntStateOf(25 * 60) }
    var focusRunning by remember { mutableStateOf(false) }

    var swMillis by remember { mutableLongStateOf(0L) }
    var swRunning by remember { mutableStateOf(false) }

    LaunchedEffect(focusRunning) {
        while (focusRunning && focusSeconds > 0) {
            delay(1000L)
            focusSeconds--
        }
        if (focusSeconds == 0) focusRunning = false
    }

    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(50L)
            swMillis += 50L
        }
    }

    Row(modifier = Modifier.fillMaxSize().background(colors.windowBg)) {
        Column(
            modifier = Modifier.width(150.dp).fillMaxHeight().background(colors.windowSidebarBg).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Focus Sessions", "Stopwatch", "World Clock").forEachIndexed { idx, label ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (tab == idx) colors.accentLight else Color.Transparent)
                        .clickable { tab = idx }
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                ) {
                    Text(label, color = colors.textPrimary, fontSize = 12.sp, fontWeight = if (tab == idx) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxHeight().padding(20.dp), contentAlignment = Alignment.Center) {
            when (tab) {
                0 -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("Focus Session", color = colors.textSecondary, fontSize = 13.sp)
                        val m = focusSeconds / 60
                        val s = focusSeconds % 60
                        Text(String.format(Locale.US, "%02d:%02d", m, s), color = colors.textPrimary, fontSize = 52.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ClockBtn(if (focusRunning) "Pause" else "Start", true) { focusRunning = !focusRunning }
                            ClockBtn("Reset (25m)", false) { focusRunning = false; focusSeconds = 25 * 60 }
                        }
                    }
                }
                1 -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        val sec = (swMillis / 1000) % 60
                        val min = (swMillis / 60000) % 60
                        val cs = (swMillis % 1000) / 10
                        Text(String.format(Locale.US, "%02d:%02d.%02d", min, sec, cs), color = colors.textPrimary, fontSize = 48.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ClockBtn(if (swRunning) "Pause" else "Start", true) { swRunning = !swRunning }
                            ClockBtn("Reset", false) { swRunning = false; swMillis = 0L }
                        }
                    }
                }
                else -> {
                    val cities = listOf(
                        "Colombo" to "Asia/Colombo",
                        "London" to "Europe/London",
                        "New York" to "America/New_York",
                        "Tokyo" to "Asia/Tokyo"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        cities.forEach { (city, tz) ->
                            val sdf = SimpleDateFormat("h:mm a • EEE, MMM d", Locale.getDefault()).apply {
                                timeZone = TimeZone.getTimeZone(tz)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceCard)
                                    .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(city, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(sdf.format(Date()), color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockBtn(label: String, primary: Boolean, onClick: () -> Unit) {
    val colors = LocalWin11Colors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (primary) colors.accent else colors.surfaceCard)
            .border(1.dp, colors.divider, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 9.dp)
    ) {
        Text(label, color = if (primary) colors.accentText else colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ======================== RECYCLE BIN APP ========================

@Composable
fun RecycleBinApp(viewModel: DesktopViewModel) {
    val colors = LocalWin11Colors.current
    Column(modifier = Modifier.fillMaxSize().background(colors.windowBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(colors.windowSidebarBg)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Recycle Bin (${viewModel.recycleBin.size} items)", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (viewModel.recycleBin.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFC42B1C))
                        .clickable { viewModel.emptyRecycleBin() }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text("Empty Recycle Bin", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (viewModel.recycleBin.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Recycle Bin is empty.", color = colors.textSecondary, fontSize = 13.sp)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(viewModel.recycleBin, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surfaceCard)
                            .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(entry.label, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(entry.originalPath ?: "Desktop shortcut", color = colors.textSecondary, fontSize = 11.sp)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.accent)
                                .clickable { viewModel.restoreFromRecycleBin(entry) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.RestoreFromTrash, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(15.dp))
                            Text("Restore", color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

// ======================== TASK MANAGER APP ========================

@Composable
fun TaskManagerApp(viewModel: DesktopViewModel) {
    val colors = LocalWin11Colors.current
    val s = viewModel.systemStatus
    val ramFrac = (s.ramUsedMb.toFloat() / s.ramTotalMb.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val storageFrac = (s.storageUsedGb / s.storageTotalGb.coerceAtLeast(1f)).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxSize().background(colors.windowBg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Performance — ${s.deviceModel}", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PerfMetricCard("Memory (RAM)", "${s.ramUsedMb} / ${s.ramTotalMb} MB", ramFrac, colors.accent, Modifier.weight(1f))
            PerfMetricCard("Storage (Disk C:)", String.format(Locale.US, "%.1f / %.1f GB", s.storageUsedGb, s.storageTotalGb), storageFrac, Color(0xFF6CCB5F), Modifier.weight(1f))
            PerfMetricCard("Battery", "${s.batteryPercent}% • ${String.format(Locale.US, "%.1f°C", s.batteryTempC)}", s.batteryPercent / 100f, Color(0xFFFFC83D), Modifier.weight(1f))
        }

        Text("Running Windows (${viewModel.windows.size})", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(viewModel.windows, key = { it.id }) { win ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BuiltInAppIcon(win.appId, size = 22.dp)
                        Column {
                            Text(win.title, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text("Desktop ${win.desktopIndex + 1} • ${if (win.isMinimized) "Minimized" else "Running"}", color = colors.textSecondary, fontSize = 10.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFC42B1C))
                            .clickable { viewModel.closeWindow(win.id) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text("End task", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PerfMetricCard(title: String, detail: String, progress: Float, barColor: Color, modifier: Modifier) {
    val colors = LocalWin11Colors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceCard)
            .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = colors.textSecondary, fontSize = 11.sp)
        Text(detail, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = barColor,
            trackColor = colors.divider,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
        )
    }
}

// ======================== MICROSOFT STORE / APP HUB ========================

@Composable
fun MicrosoftStoreApp(viewModel: DesktopViewModel) {
    val colors = LocalWin11Colors.current
    Column(modifier = Modifier.fillMaxSize().background(colors.windowBg).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Microsoft Store • App Hub", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text("Launch Windows 11 apps or your installed Android apps in Freeform Window mode", color = colors.textSecondary, fontSize = 11.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.accent)
                    .clickable { viewModel.launchAndroidApp("com.android.vending", forceFreeform = false) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text("Open Google Play", color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 150.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(BuiltInAppId.entries) { appId ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
                        .clickable { viewModel.openBuiltInApp(appId) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BuiltInAppIcon(appId, size = 30.dp)
                    Column {
                        Text(appId.title, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Built-in • ${appId.category}", color = colors.textSecondary, fontSize = 10.sp)
                    }
                }
            }

            items(viewModel.installedApps, key = { it.packageName }) { app ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.divider, RoundedCornerShape(8.dp))
                        .clickable { viewModel.launchAndroidApp(app.packageName) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AndroidAppIcon(app.packageName, viewModel, size = 30.dp)
                    Column {
                        Text(app.label, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Android App", color = colors.accent, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
