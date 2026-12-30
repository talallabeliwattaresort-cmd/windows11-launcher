package com.windows11.app.service

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.windows11.app.MainActivity
import com.windows11.app.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Draws an authentic Windows 11 Window Title Bar (App Icon, Title, Minimize —, Maximize/Restore □, Close ✕)
 * and sleek Windows 11 Taskbar Strip over running Android apps (like YouTube, Chrome, WhatsApp, etc.)
 * so every Android app on the tablet feels natively windowed inside Windows 11.
 */
class Win11OverlayService : Service() {

    companion object {
        const val ACTION_SHOW_FOR_APP = "com.windows11.app.OVERLAY_SHOW"
        const val ACTION_HIDE = "com.windows11.app.OVERLAY_HIDE"
        const val EXTRA_PACKAGE = "extra_package"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_IS_DARK = "extra_is_dark"
        const val EXTRA_IS_WINDOWED = "extra_is_windowed"
        const val EXTRA_RUNNING_PACKAGES = "extra_running_packages"

        const val BROADCAST_APP_CLOSED = "com.windows11.app.BROADCAST_APP_CLOSED"
        const val BROADCAST_OPEN_START = "com.windows11.app.BROADCAST_OPEN_START"

        private const val CHANNEL_ID = "win11_window_manager"
        private const val NOTIF_ID = 1101

        fun showForApp(
            context: Context,
            packageName: String,
            label: String,
            isDark: Boolean,
            isWindowed: Boolean,
            runningPackages: ArrayList<String>
        ) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, Win11OverlayService::class.java).apply {
                action = ACTION_SHOW_FOR_APP
                putExtra(EXTRA_PACKAGE, packageName)
                putExtra(EXTRA_LABEL, label)
                putExtra(EXTRA_IS_DARK, isDark)
                putExtra(EXTRA_IS_WINDOWED, isWindowed)
                putStringArrayListExtra(EXTRA_RUNNING_PACKAGES, runningPackages)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun hideOverlay(context: Context) {
            runCatching {
                val intent = Intent(context, Win11OverlayService::class.java).apply {
                    action = ACTION_HIDE
                }
                context.startService(intent)
            }
        }
    }

    private lateinit var windowManager: WindowManager
    private var titleBarView: View? = null
    private var taskbarView: View? = null
    private var clockTextView: TextView? = null

    private var activePackage: String = ""
    private var activeLabel: String = ""
    private var isDarkTheme: Boolean = true
    private var isCurrentlyWindowed: Boolean = true
    private var isTaskbarCollapsed: Boolean = false
    private var showSnapStrip: Boolean = false
    private var runningPackages: List<String> = emptyList()
    private var snapStripView: View? = null

    private val handler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            clockTextView?.text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            handler.postDelayed(this, 15_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        ensureNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_HIDE -> {
                removeViews()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SHOW_FOR_APP -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForeground(NOTIF_ID, buildNotification())
                activePackage = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
                activeLabel = intent.getStringExtra(EXTRA_LABEL).orEmpty()
                isDarkTheme = intent.getBooleanExtra(EXTRA_IS_DARK, true)
                isCurrentlyWindowed = intent.getBooleanExtra(EXTRA_IS_WINDOWED, true)
                runningPackages = intent.getStringArrayListExtra(EXTRA_RUNNING_PACKAGES) ?: listOf(activePackage)
                showOverlayBars()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        removeViews()
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun showOverlayBars() {
        removeViews()

        val bgBar = if (isDarkTheme) Color.parseColor("#EB202228") else Color.parseColor("#EEF3F6FB")
        val textCol = if (isDarkTheme) Color.parseColor("#F5F7FA") else Color.parseColor("#181A1F")
        val subTextCol = if (isDarkTheme) Color.parseColor("#B0B7C3") else Color.parseColor("#575E6B")
        val borderCol = if (isDarkTheme) Color.parseColor("#33FFFFFF") else Color.parseColor("#22000000")

        // 1. Authentic Windows 11 Top App Title Bar (32dp) with App Icon, Name, Snap Presets ⊞, Minimize —, Maximize □, Close ✕
        val titleRoot = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, 0, 0)
            background = GradientDrawable().apply {
                setColor(bgBar)
                setStroke(1, borderCol)
            }
        }

        val appIconView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply {
                marginEnd = dp(8)
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            runCatching {
                setImageDrawable(packageManager.getApplicationIcon(activePackage))
            }
        }
        titleRoot.addView(appIconView)

        val titleLabel = TextView(this).apply {
            text = activeLabel.ifBlank { "Windows 11 App" }
            setTextColor(textCol)
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleRoot.addView(titleLabel)

        // Snap Layout Presets Button (⊞) -> Lets you snap Android Freeform window to Left/Right/Corners/Center/Full!
        val btnSnap = createCaptionButton("⊞", textCol, Color.TRANSPARENT) {
            showSnapStrip = !showSnapStrip
            showOverlayBars()
        }
        titleRoot.addView(btnSnap)

        // Minimize Button (—) -> Returns smoothly to Windows 11 Desktop, keeps app in taskbar
        val btnMin = createCaptionButton("─", textCol, Color.TRANSPARENT) {
            returnToDesktop(openStart = false)
        }
        titleRoot.addView(btnMin)

        // Maximize / Restore Windowed Button (□ / ❐) -> Toggles Freeform Windowed Bounds vs Fullscreen
        val btnMax = createCaptionButton(if (isCurrentlyWindowed) "☐" else "❐", textCol, Color.TRANSPARENT) {
            isCurrentlyWindowed = !isCurrentlyWindowed
            showSnapStrip = false
            relaunchActiveApp(freeform = isCurrentlyWindowed, bounds = null)
            showOverlayBars()
        }
        titleRoot.addView(btnMax)

        // Close Button (✕) -> Returns to Desktop and removes app from running taskbar
        val btnClose = createCaptionButton("✕", Color.WHITE, Color.parseColor("#C42B1C")) {
            sendBroadcast(Intent(BROADCAST_APP_CLOSED).apply {
                setPackage(packageName)
                putExtra(EXTRA_PACKAGE, activePackage)
            })
            returnToDesktop(openStart = false)
        }
        titleRoot.addView(btnClose)

        val titleParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            dp(32),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        // Optional Snap Presets Strip below Title Bar
        if (showSnapStrip) {
            val dm = resources.displayMetrics
            val w = dm.widthPixels
            val h = dm.heightPixels
            val topY = dp(34)
            val botY = h - dp(48)
            val midY = topY + (botY - topY) / 2

            val strip = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(6), dp(8), dp(6))
                background = GradientDrawable().apply {
                    setColor(bgBar)
                    cornerRadius = dp(8).toFloat()
                    setStroke(1, borderCol)
                }

                val presets = listOf(
                    "Left 50%" to Rect(0, topY, w / 2, botY),
                    "Right 50%" to Rect(w / 2, topY, w, botY),
                    "Top-Left" to Rect(0, topY, w / 2, midY),
                    "Top-Right" to Rect(w / 2, topY, w, midY),
                    "Center" to Rect((w * 0.12f).toInt(), topY + dp(10), (w * 0.88f).toInt(), botY - dp(10)),
                    "Full" to null
                )
                presets.forEach { (name, rect) ->
                    val chip = TextView(context).apply {
                        text = name
                        setTextColor(textCol)
                        textSize = 11f
                        setPadding(dp(10), dp(5), dp(10), dp(5))
                        background = GradientDrawable().apply {
                            setColor(if (isDarkTheme) Color.parseColor("#2B2F3A") else Color.parseColor("#FFFFFFFF"))
                            cornerRadius = dp(5).toFloat()
                            setStroke(1, borderCol)
                        }
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply { marginEnd = dp(6) }
                        setOnClickListener {
                            showSnapStrip = false
                            isCurrentlyWindowed = rect != null
                            relaunchActiveApp(freeform = rect != null, bounds = rect)
                            showOverlayBars()
                        }
                    }
                    addView(chip)
                }
            }
            val stripParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                y = dp(34)
                x = dp(8)
            }
            runCatching {
                windowManager.addView(strip, stripParams)
                snapStripView = strip
            }
        }

        // 2. Persistent Windows 11 Bottom Taskbar (collapsible to thin pill so it never blocks video controls!)
        val tbRoot = if (isTaskbarCollapsed) {
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(2), dp(12), dp(2))
                background = GradientDrawable().apply {
                    setColor(bgBar)
                    cornerRadii = floatArrayOf(dp(10).toFloat(), dp(10).toFloat(), dp(10).toFloat(), dp(10).toFloat(), 0f, 0f, 0f, 0f)
                    setStroke(1, borderCol)
                }
                val startIc = ImageView(context).apply {
                    setImageResource(R.drawable.win11_ic_start)
                    layoutParams = LinearLayout.LayoutParams(dp(16), dp(16))
                }
                val expandTxt = TextView(context).apply {
                    text = "  ▲ Taskbar"
                    setTextColor(textCol)
                    textSize = 10f
                }
                addView(startIc)
                addView(expandTxt)
                setOnClickListener {
                    isTaskbarCollapsed = false
                    showOverlayBars()
                }
            }
        } else {
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(10), 0, dp(10), 0)
                background = GradientDrawable().apply {
                    setColor(bgBar)
                    setStroke(1, borderCol)
                }

                // Collapse arrow on left (so user can hide bar during fullscreen YouTube videos)
                val hideBtn = TextView(context).apply {
                    text = "▼"
                    setTextColor(subTextCol)
                    textSize = 11f
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(dp(30), dp(34))
                    setOnClickListener {
                        isTaskbarCollapsed = true
                        showOverlayBars()
                    }
                }
                addView(hideBtn)

                // Left spacer to center taskbar icons like Windows 11
                addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })

                // Start Button (authentic Windows 11 logo)
                val startBtn = ImageView(context).apply {
                    setImageResource(R.drawable.win11_ic_start)
                    setPadding(dp(7), dp(7), dp(7), dp(7))
                    layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply {
                        marginEnd = dp(4)
                    }
                    setOnClickListener { returnToDesktop(openStart = true) }
                }
                addView(startBtn)

                // Desktop / Explorer quick icon
                val explorerBtn = ImageView(context).apply {
                    setImageResource(R.drawable.win11_ic_explorer)
                    setPadding(dp(7), dp(7), dp(7), dp(7))
                    layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply {
                        marginEnd = dp(4)
                    }
                    setOnClickListener { returnToDesktop(openStart = false) }
                }
                addView(explorerBtn)

                // Running Android App Icons on Taskbar (with authentic blue active indicator underline!)
                runningPackages.distinct().take(6).forEach { pkg ->
                    val isCurrent = pkg == activePackage
                    val itemBox = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply {
                            marginEnd = dp(3)
                        }
                        if (isCurrent) {
                            background = GradientDrawable().apply {
                                setColor(if (isDarkTheme) Color.parseColor("#24FFFFFF") else Color.parseColor("#18000000"))
                                cornerRadius = dp(6).toFloat()
                            }
                        }
                    }
                    val ic = ImageView(context).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(22), dp(22))
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        runCatching { setImageDrawable(packageManager.getApplicationIcon(pkg)) }
                    }
                    val pill = View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(if (isCurrent) dp(14) else dp(6), dp(3)).apply {
                            topMargin = dp(2)
                        }
                        background = GradientDrawable().apply {
                            setColor(if (isCurrent) Color.parseColor("#60CDFF") else subTextCol)
                            cornerRadius = dp(2).toFloat()
                        }
                    }
                    itemBox.addView(ic)
                    itemBox.addView(pill)
                    itemBox.setOnClickListener {
                        if (isCurrent) {
                            returnToDesktop(openStart = false)
                        } else {
                            val lbl = runCatching {
                                val ai = packageManager.getApplicationInfo(pkg, 0)
                                packageManager.getApplicationLabel(ai).toString()
                            }.getOrDefault(pkg)
                            activePackage = pkg
                            activeLabel = lbl
                            relaunchActiveApp(freeform = isCurrentlyWindowed)
                            showOverlayBars()
                        }
                    }
                    addView(itemBox)
                }

                // Right spacer
                addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })

                // Live Clock + Show Desktop
                val clock = TextView(context).apply {
                    text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                    setTextColor(textCol)
                    textSize = 11f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setPadding(dp(8), 0, dp(6), 0)
                    setOnClickListener { returnToDesktop(openStart = false) }
                }
                clockTextView = clock
                addView(clock)
            }
        }

        val taskbarParams = WindowManager.LayoutParams(
            if (isTaskbarCollapsed) WindowManager.LayoutParams.WRAP_CONTENT else WindowManager.LayoutParams.MATCH_PARENT,
            if (isTaskbarCollapsed) dp(24) else dp(44),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        }

        runCatching {
            windowManager.addView(titleRoot, titleParams)
            titleBarView = titleRoot
            windowManager.addView(tbRoot, taskbarParams)
            taskbarView = tbRoot
            handler.removeCallbacks(clockRunnable)
            handler.post(clockRunnable)
        }
    }

    private fun createCaptionButton(symbol: String, fgColor: Int, bgColor: Int, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = symbol
            setTextColor(fgColor)
            setBackgroundColor(bgColor)
            textSize = 13f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(44), LinearLayout.LayoutParams.MATCH_PARENT)
            setOnClickListener { onClick() }
        }
    }

    private fun relaunchActiveApp(freeform: Boolean, bounds: Rect? = null) {
        if (activePackage.isBlank()) return
        val launchIntent = packageManager.getLaunchIntentForPackage(activePackage) ?: return
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        if (freeform) {
            runCatching {
                val targetRect = bounds ?: run {
                    val dm = resources.displayMetrics
                    Rect(
                        (dm.widthPixels * 0.12f).toInt(),
                        (dm.heightPixels * 0.08f).toInt(),
                        (dm.widthPixels * 0.88f).toInt(),
                        (dm.heightPixels * 0.84f).toInt()
                    )
                }
                val opts = ActivityOptions.makeBasic()
                opts.setLaunchBounds(targetRect)
                startActivity(launchIntent, opts.toBundle())
                return
            }
        }
        runCatching { startActivity(launchIntent) }
    }

    private fun returnToDesktop(openStart: Boolean) {
        removeViews()
        val home = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("open_start", openStart)
        }
        startActivity(home)
        if (openStart) {
            sendBroadcast(Intent(BROADCAST_OPEN_START).apply { setPackage(packageName) })
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun removeViews() {
        handler.removeCallbacks(clockRunnable)
        titleBarView?.let { runCatching { windowManager.removeView(it) } }
        taskbarView?.let { runCatching { windowManager.removeView(it) } }
        snapStripView?.let { runCatching { windowManager.removeView(it) } }
        titleBarView = null
        taskbarView = null
        snapStripView = null
        clockTextView = null
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Windows 11 Window Manager",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Windows 11 Minimize/Maximize/Close bar and Taskbar visible over Android apps."
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Windows 11 Window Manager")
            .setContentText("Running $activeLabel in Windows 11 mode")
            .setSmallIcon(R.drawable.win11_ic_start)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }
}
