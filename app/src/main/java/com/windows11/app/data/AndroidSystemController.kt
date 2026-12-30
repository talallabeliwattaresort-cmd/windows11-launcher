package com.windows11.app.data

import android.app.ActivityManager
import android.app.ActivityOptions
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import com.windows11.app.model.InstalledAndroidApp
import com.windows11.app.model.SystemStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet4Address
import java.net.NetworkInterface

class AndroidSystemController(private val context: Context) {

    private val iconCache = HashMap<String, ImageBitmap>(160)

    suspend fun loadInstalledApps(): List<InstalledAndroidApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val myPkg = context.packageName
        val seen = HashSet<String>()
        val result = ArrayList<InstalledAndroidApp>(resolved.size)

        for (ri in resolved) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == myPkg || !seen.add(pkg)) continue
            val label = ri.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: pkg
            val isSystem = ((ri.activityInfo.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM) != 0
            result.add(InstalledAndroidApp(packageName = pkg, label = label, isSystemApp = isSystem))
        }

        result.sortBy { it.label.lowercase() }
        result
    }

    /**
     * Loads the crisp, ORIGINAL uncropped Android app icon at high resolution (144x144px)
     * directly from PackageManager so YouTube, Chrome, Play Store, etc. look 100% authentic.
     */
    suspend fun getAppIcon(packageName: String): ImageBitmap? {
        synchronized(iconCache) {
            iconCache[packageName]?.let { return it }
        }
        return withContext(Dispatchers.IO) {
            val bitmap = runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                drawableToCrispBitmap(drawable, 144)
            }.getOrNull()?.asImageBitmap()
            if (bitmap != null) {
                synchronized(iconCache) {
                    iconCache[packageName] = bitmap
                }
            }
            bitmap
        }
    }

    private fun drawableToCrispBitmap(drawable: Drawable, targetPx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            return if (src.width > targetPx || src.height > targetPx) {
                Bitmap.createScaledBitmap(src, targetPx, targetPx, true)
            } else {
                src
            }
        }
        val bmp = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, targetPx, targetPx)
        drawable.draw(canvas)
        return bmp
    }

    fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(context)

    fun openOverlayPermissionSettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun isAndroidFreeformEnabled(): Boolean {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, "enable_freeform_support", 0) == 1
        }.getOrDefault(false)
    }

    fun openAccessibilitySettings() {
        openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }

    fun openNotificationListenerSettings() {
        openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    fun isNotificationListenerEnabled(): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners").orEmpty()
        return enabled.contains(context.packageName) || SystemBridge.isNotificationListenerRunning.value
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        return enabled.contains(context.packageName) || SystemBridge.isAccessibilityRunning.value
    }

    fun copyToClipboard(label: String, text: String) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
        }
    }

    /**
     * Launches an installed Android app in Freeform desktop window bounds when enabled,
     * WITHOUT FLAG_ACTIVITY_LAUNCH_ADJACENT (which breaks freeform on Android 14/15).
     */
    fun launchAndroidApp(packageName: String, freeformMode: Boolean): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false

        if (freeformMode) {
            val startedFreeform = runCatching {
                val dm = context.resources.displayMetrics
                val w = dm.widthPixels
                val h = dm.heightPixels
                // Centered desktop window size leaving space for Windows 11 Title Bar & Taskbar
                val left = (w * 0.11f).toInt()
                val top = (h * 0.08f).toInt()
                val right = (w * 0.89f).toInt()
                val bottom = (h * 0.86f).toInt()

                launchIntent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                )

                val opts = ActivityOptions.makeBasic()
                opts.setLaunchBounds(Rect(left, top, right, bottom))
                context.startActivity(launchIntent, opts.toBundle())
                true
            }.getOrDefault(false)
            if (startedFreeform) return true
        }

        return runCatching {
            val fallbackIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            fallbackIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallbackIntent)
            true
        }.getOrDefault(false)
    }

    fun openAndroidAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestUninstallApp(packageName: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openSystemSettings(action: String = Settings.ACTION_SETTINGS) {
        runCatching {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
        }
    }

    fun openDefaultLauncherChooser() {
        runCatching {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            openSystemSettings(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
        }
    }

    fun openDeveloperOptions() {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            openSystemSettings(Settings.ACTION_DEVICE_INFO_SETTINGS)
        }
    }

    fun openAllFilesAccessSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.onFailure {
                openSystemSettings(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            }
        }
    }

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    fun openFileWithExternalApp(file: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val ext = file.extension.lowercase()
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun setVolumePercent(percent: Int) {
        runCatching {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun setBrightnessPercent(percent: Int): Boolean {
        return runCatching {
            if (Settings.System.canWrite(context)) {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                )
                val value = ((percent.coerceIn(5, 100) / 100f) * 255).toInt()
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun requestWriteSettingsPermission() {
        runCatching {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun readSystemStatus(): SystemStatus {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 85) ?: 85
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        val batteryPct = (level * 100) / scale
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) ?: 300

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNet = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(activeNet)
        val wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val wifiSsid = if (wifiConnected) {
            runCatching {
                @Suppress("DEPRECATION")
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                @Suppress("DEPRECATION")
                wm.connectionInfo?.ssid?.replace("\"", "")?.takeUnless { it == "<unknown ssid>" } ?: "Wi-Fi"
            }.getOrDefault("Wi-Fi")
        } else {
            "Not connected"
        }

        val btEnabled = runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bm?.adapter?.isEnabled == true
        }.getOrDefault(false)

        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val volPct = ((curVol * 100f) / maxVol).toInt().coerceIn(0, 100)

        val brightRaw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 180)
        }.getOrDefault(180)
        val brightPct = ((brightRaw * 100f) / 255f).toInt().coerceIn(5, 100)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val usedRamMb = (memInfo.totalMem - memInfo.availMem) / (1024L * 1024L)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.blockCountLong * stat.blockSizeLong
        val availBytes = stat.availableBlocksLong * stat.blockSizeLong
        val totalGb = totalBytes / (1024f * 1024f * 1024f)
        val usedGb = (totalBytes - availBytes) / (1024f * 1024f * 1024f)

        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val homeResolve = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val isDefault = homeResolve?.activityInfo?.packageName == context.packageName

        val modelLabel = buildString {
            val brand = Build.BRAND.replaceFirstChar { it.uppercase() }
            if (!Build.MODEL.startsWith(brand, ignoreCase = true)) {
                append(brand).append(" ")
            }
            append(Build.MODEL)
        }

        return SystemStatus(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempTenths / 10f,
            wifiConnected = wifiConnected,
            wifiSsid = wifiSsid,
            bluetoothEnabled = btEnabled,
            volumePercent = volPct,
            brightnessPercent = brightPct,
            ramUsedMb = usedRamMb,
            ramTotalMb = totalRamMb,
            storageUsedGb = usedGb,
            storageTotalGb = totalGb,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            deviceModel = modelLabel,
            androidVersion = Build.VERSION.RELEASE,
            ipAddress = readLocalIpv4(),
            isDefaultLauncher = isDefault
        )
    }

    private fun readLocalIpv4(): String {
        return runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList()?.flatMap { it.inetAddresses.toList() }
                ?.firstOrNull { !it.isLoopbackAddress && it is Inet4Address }
                ?.hostAddress ?: "127.0.0.1"
        }.getOrDefault("127.0.0.1")
    }
}
