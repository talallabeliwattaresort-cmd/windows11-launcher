package com.windows11.app.service

import android.accessibilityservice.AccessibilityService
import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.windows11.app.MainActivity
import com.windows11.app.R
import com.windows11.app.data.SystemBridge
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * True System-Wide Windows 11 Shell Overlay:
 * Keeps a genuine Windows 11 Taskbar, App Title Bar (Split, Snap, Minimize, Maximize, Close),
 * AND Over-App Start Menu, Quick Settings, and Live Real Android Notification Center running
 * seamlessly over ANY Android app (YouTube, Chrome, WhatsApp, Settings, Games, etc.).
 */
class Win11OverlayService : Service() {

    companion object {
        const val ACTION_SHOW_FOR_APP = "com.windows11.app.OVERLAY_SHOW"
        const val ACTION_SHOW_DESKTOP_SHIELD = "com.windows11.app.OVERLAY_DESKTOP_SHIELD"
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

        fun showDesktopShieldOnly(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, Win11OverlayService::class.java).apply {
                action = ACTION_SHOW_DESKTOP_SHIELD
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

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

    private enum class OverlayPopup { NONE, SNAP_STRIP, START_MENU, QUICK_SETTINGS, NOTIFICATIONS }

    private lateinit var windowManager: WindowManager
    private var titleBarView: View? = null
    private var taskbarView: View? = null
    private var popupView: View? = null
    private var clockTextView: TextView? = null
    private var notifBadgeView: TextView? = null

    private var activePackage: String = ""
    private var activeLabel: String = ""
    private var isDarkTheme: Boolean = true
    private var isCurrentlyWindowed: Boolean = true
    private var isTaskbarCollapsed: Boolean = false
    private var activePopup: OverlayPopup = OverlayPopup.NONE
    private var runningPackages: List<String> = emptyList()

    private val handler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            clockTextView?.text = SimpleDateFormat("h:mm a\nM/d/yyyy", Locale.getDefault()).format(Date())
            val count = SystemBridge.liveNotifications.value.size
            notifBadgeView?.let { badge ->
                badge.visibility = if (count > 0) View.VISIBLE else View.GONE
                badge.text = if (count > 9) "9+" else count.toString()
            }
            handler.postDelayed(this, 5_000L)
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
            ACTION_SHOW_DESKTOP_SHIELD -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                activeLabel = "Desktop Shield"
                startForeground(NOTIF_ID, buildNotification())
                showTopEdgeBlockerShieldOnly()
                return START_STICKY
            }
            ACTION_SHOW_FOR_APP -> {
                if (!Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForeground(NOTIF_ID, buildNotification())
                val nextPkg = intent.getStringExtra(EXTRA_PACKAGE).orEmpty()
                if (nextPkg != activePackage) activePopup = OverlayPopup.NONE
                activePackage = nextPkg
                activeLabel = intent.getStringExtra(EXTRA_LABEL).orEmpty()
                isDarkTheme = intent.getBooleanExtra(EXTRA_IS_DARK, true)
                isCurrentlyWindowed = intent.getBooleanExtra(EXTRA_IS_WINDOWED, true)
                val extrasList = intent.getStringArrayListExtra(EXTRA_RUNNING_PACKAGES).orEmpty()
                val bridgeList = SystemBridge.recentRunningPackages.value
                runningPackages = (listOf(activePackage) + extrasList + bridgeList)
                    .filter { it.isNotBlank() && it != packageName }
                    .distinct()
                showOverlayBars()
            }
        }
        return START_STICKY
    }

    /**
     * Installs an ultra-thin (6dp) invisible touch/mouse shield along the top edge while on Desktop
     * so hitting the top edge with a Bluetooth mouse absorbs drag gestures before Android pulls down
     * its notification drawer.
     */
    private fun showTopEdgeBlockerShieldOnly() {
        removeViews()
        val shield = View(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setOnTouchListener { _, _ -> true }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            dp(6),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }
        runCatching {
            windowManager.addView(shield, params)
            titleBarView = shield
        }
    }

    override fun onDestroy() {
        removeViews()
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun togglePopup(target: OverlayPopup) {
        activePopup = if (activePopup == target) OverlayPopup.NONE else target
        showOverlayBars()
    }

    private fun showOverlayBars() {
        removeViews()

        val bgBar = if (isDarkTheme) Color.parseColor("#FF1D2027") else Color.parseColor("#FFF0F4FA")
        val bgCard = if (isDarkTheme) Color.parseColor("#FF2A2E38") else Color.parseColor("#FFFFFFFF")
        val textCol = if (isDarkTheme) Color.parseColor("#F5F7FA") else Color.parseColor("#181A1F")
        val subTextCol = if (isDarkTheme) Color.parseColor("#AEB6C4") else Color.parseColor("#575E6B")
        val borderCol = if (isDarkTheme) Color.parseColor("#38FFFFFF") else Color.parseColor("#24000000")
        val accentCol = if (isDarkTheme) Color.parseColor("#60CDFF") else Color.parseColor("#0067C0")

        // 1. Top Windows 11 Title Bar (32dp, solid opaque Mica)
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
            layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply { marginEnd = dp(8) }
            scaleType = ImageView.ScaleType.FIT_CENTER
            runCatching { setImageDrawable(packageManager.getApplicationIcon(activePackage)) }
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

        // OS Split-Screen Button (◧)
        titleRoot.addView(createCaptionButton("◧", textCol, Color.TRANSPARENT) {
            if (!SystemBridge.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)) {
                togglePopup(OverlayPopup.SNAP_STRIP)
            }
        })

        // Snap Layout Presets Button (⊞)
        titleRoot.addView(createCaptionButton("⊞", textCol, Color.TRANSPARENT) {
            togglePopup(OverlayPopup.SNAP_STRIP)
        })

        // Minimize Button (─)
        titleRoot.addView(createCaptionButton("─", textCol, Color.TRANSPARENT) {
            returnToDesktop(openStart = false)
        })

        // Maximize / Restore Windowed Button (☐ / ❐)
        titleRoot.addView(createCaptionButton(if (isCurrentlyWindowed) "☐" else "❐", textCol, Color.TRANSPARENT) {
            isCurrentlyWindowed = !isCurrentlyWindowed
            activePopup = OverlayPopup.NONE
            relaunchActiveApp(freeform = isCurrentlyWindowed, bounds = null)
            showOverlayBars()
        })

        // Close Button (✕)
        titleRoot.addView(createCaptionButton("✕", Color.WHITE, Color.parseColor("#C42B1C")) {
            SystemBridge.removeRunningPackage(activePackage)
            sendBroadcast(Intent(BROADCAST_APP_CLOSED).apply {
                setPackage(packageName)
                putExtra(EXTRA_PACKAGE, activePackage)
            })
            returnToDesktop(openStart = false)
        })

        val titleParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            dp(32),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        // 2. System-Wide Persistent Windows 11 Bottom Taskbar
        val tbRoot = if (isTaskbarCollapsed) {
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(dp(14), dp(3), dp(14), dp(3))
                background = GradientDrawable().apply {
                    setColor(bgBar)
                    cornerRadii = floatArrayOf(dp(10).toFloat(), dp(10).toFloat(), dp(10).toFloat(), dp(10).toFloat(), 0f, 0f, 0f, 0f)
                    setStroke(1, borderCol)
                }
                addView(ImageView(context).apply {
                    setImageResource(R.drawable.win11_ic_start)
                    layoutParams = LinearLayout.LayoutParams(dp(15), dp(15))
                })
                addView(TextView(context).apply {
                    text = "  ▲ Windows 11"
                    setTextColor(textCol)
                    textSize = 10f
                })
                setOnClickListener {
                    isTaskbarCollapsed = false
                    showOverlayBars()
                }
            }
        } else {
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), 0, dp(6), 0)
                background = GradientDrawable().apply {
                    setColor(bgBar)
                    setStroke(1, borderCol)
                }

                // Left: Collapse arrow (for fullscreen YouTube video) + OS Back button
                addView(TextView(context).apply {
                    text = "▼"
                    setTextColor(subTextCol)
                    textSize = 11f
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(dp(28), dp(34))
                    setOnClickListener {
                        isTaskbarCollapsed = true
                        activePopup = OverlayPopup.NONE
                        showOverlayBars()
                    }
                })
                addView(TextView(context).apply {
                    text = "←"
                    setTextColor(textCol)
                    textSize = 14f
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(dp(30), dp(34))
                    setOnClickListener {
                        SystemBridge.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                    }
                })

                // Left flex spacer (centers Start + Apps like Windows 11!)
                addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })

                // Start Button -> opens Over-App Windows 11 Start Menu right on top of YouTube/Chrome!
                addView(ImageView(context).apply {
                    setImageResource(R.drawable.win11_ic_start)
                    setPadding(dp(7), dp(7), dp(7), dp(7))
                    layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { marginEnd = dp(4) }
                    if (activePopup == OverlayPopup.START_MENU) {
                        background = roundedBox(Color.parseColor("#24FFFFFF"), 6)
                    }
                    setOnClickListener { togglePopup(OverlayPopup.START_MENU) }
                })

                // Task View / OS Recents button
                addView(TextView(context).apply {
                    text = "❐"
                    setTextColor(textCol)
                    textSize = 16f
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(dp(36), dp(38)).apply { marginEnd = dp(4) }
                    setOnClickListener {
                        activePopup = OverlayPopup.NONE
                        if (!SystemBridge.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)) {
                            returnToDesktop(openStart = false)
                        }
                    }
                })

                // Explorer / Return to Windows 11 Desktop icon
                addView(ImageView(context).apply {
                    setImageResource(R.drawable.win11_ic_explorer)
                    setPadding(dp(7), dp(7), dp(7), dp(7))
                    layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { marginEnd = dp(4) }
                    setOnClickListener { returnToDesktop(openStart = false) }
                })

                // Live Running Android Apps on Taskbar (with active blue pill!)
                runningPackages.take(7).forEach { pkg ->
                    val isCurrent = pkg == activePackage
                    val itemBox = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = LinearLayout.LayoutParams(dp(40), dp(38)).apply { marginEnd = dp(3) }
                        if (isCurrent) {
                            background = roundedBox(if (isDarkTheme) Color.parseColor("#24FFFFFF") else Color.parseColor("#18000000"), 6)
                        }
                    }
                    itemBox.addView(ImageView(context).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(23), dp(23))
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        runCatching { setImageDrawable(packageManager.getApplicationIcon(pkg)) }
                    })
                    itemBox.addView(View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(if (isCurrent) dp(16) else dp(6), dp(3)).apply { topMargin = dp(2) }
                        background = roundedBox(if (isCurrent) accentCol else subTextCol, 2)
                    })
                    itemBox.setOnClickListener {
                        activePopup = OverlayPopup.NONE
                        if (isCurrent) {
                            returnToDesktop(openStart = false)
                        } else {
                            switchToPackage(pkg)
                        }
                    }
                    addView(itemBox)
                }

                // Right flex spacer
                addView(View(context).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })

                // Right Tray: Quick Settings Cluster (opens Over-App Quick Settings!)
                val qsCluster = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(8), dp(4), dp(8), dp(4))
                    if (activePopup == OverlayPopup.QUICK_SETTINGS) {
                        background = roundedBox(Color.parseColor("#24FFFFFF"), 6)
                    }
                    val battPct = readBatteryPercent()
                    addView(TextView(context).apply {
                        text = "📶  🔊  🔋$battPct%"
                        setTextColor(textCol)
                        textSize = 11f
                    })
                    setOnClickListener { togglePopup(OverlayPopup.QUICK_SETTINGS) }
                }
                addView(qsCluster)

                // Right Tray: Live Clock + Real Notification Count Badge (opens Over-App Notification Center!)
                val clockBox = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                    if (activePopup == OverlayPopup.NOTIFICATIONS) {
                        background = roundedBox(Color.parseColor("#24FFFFFF"), 6)
                    }
                    val clock = TextView(context).apply {
                        text = SimpleDateFormat("h:mm a\nM/d/yyyy", Locale.getDefault()).format(Date())
                        setTextColor(textCol)
                        textSize = 10f
                        gravity = Gravity.END
                        setLineSpacing(0f, 0.95f)
                    }
                    clockTextView = clock
                    addView(clock)

                    val notifCount = SystemBridge.liveNotifications.value.size
                    val badge = TextView(context).apply {
                        text = if (notifCount > 9) "9+" else notifCount.toString()
                        setTextColor(Color.BLACK)
                        textSize = 9f
                        typeface = Typeface.DEFAULT_BOLD
                        gravity = Gravity.CENTER
                        background = roundedBox(accentCol, 10)
                        visibility = if (notifCount > 0) View.VISIBLE else View.GONE
                        layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply { marginStart = dp(6) }
                    }
                    notifBadgeView = badge
                    addView(badge)

                    setOnClickListener { togglePopup(OverlayPopup.NOTIFICATIONS) }
                }
                addView(clockBox)

                // Far-right Show Desktop sliver
                addView(View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(8), dp(36))
                    setBackgroundColor(Color.TRANSPARENT)
                    setOnClickListener { returnToDesktop(openStart = false) }
                })
            }
        }

        val taskbarParams = WindowManager.LayoutParams(
            if (isTaskbarCollapsed) WindowManager.LayoutParams.WRAP_CONTENT else WindowManager.LayoutParams.MATCH_PARENT,
            if (isTaskbarCollapsed) dp(24) else dp(46),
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
            renderActivePopup(bgBar, bgCard, textCol, subTextCol, borderCol, accentCol)
            handler.removeCallbacks(clockRunnable)
            handler.post(clockRunnable)
        }
    }

    private fun renderActivePopup(
        bgBar: Int,
        bgCard: Int,
        textCol: Int,
        subTextCol: Int,
        borderCol: Int,
        accentCol: Int
    ) {
        when (activePopup) {
            OverlayPopup.NONE -> return
            OverlayPopup.SNAP_STRIP -> showSnapStripPopup(bgBar, bgCard, textCol, borderCol)
            OverlayPopup.START_MENU -> showOverAppStartMenu(bgBar, bgCard, textCol, subTextCol, borderCol, accentCol)
            OverlayPopup.QUICK_SETTINGS -> showOverAppQuickSettings(bgBar, bgCard, textCol, subTextCol, borderCol, accentCol)
            OverlayPopup.NOTIFICATIONS -> showOverAppNotifications(bgBar, bgCard, textCol, subTextCol, borderCol, accentCol)
        }
    }

    private fun showSnapStripPopup(bgBar: Int, bgCard: Int, textCol: Int, borderCol: Int) {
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
            background = borderedBox(bgBar, borderCol, 8)
            val presets = listOf(
                "Left 50%" to Rect(0, topY, w / 2, botY),
                "Right 50%" to Rect(w / 2, topY, w, botY),
                "Top-Left" to Rect(0, topY, w / 2, midY),
                "Top-Right" to Rect(w / 2, topY, w, midY),
                "Center" to Rect((w * 0.12f).toInt(), topY + dp(10), (w * 0.88f).toInt(), botY - dp(10)),
                "Full" to null
            )
            presets.forEach { (name, rect) ->
                addView(TextView(context).apply {
                    text = name
                    setTextColor(textCol)
                    textSize = 11f
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                    background = borderedBox(bgCard, borderCol, 5)
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        marginEnd = dp(6)
                    }
                    setOnClickListener {
                        activePopup = OverlayPopup.NONE
                        isCurrentlyWindowed = rect != null
                        relaunchActiveApp(freeform = rect != null, bounds = rect)
                        showOverlayBars()
                    }
                })
            }
        }
        val params = WindowManager.LayoutParams(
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
        attachPopup(strip, params)
    }

    /**
     * Authentic Over-App Windows 11 Start Menu right on top of YouTube/Chrome/Games!
     */
    private fun showOverAppStartMenu(
        bgBar: Int,
        bgCard: Int,
        textCol: Int,
        subTextCol: Int,
        borderCol: Int,
        accentCol: Int
    ) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(12))
            background = borderedBox(bgBar, borderCol, 12)
        }

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
            addView(TextView(context).apply {
                text = "Pinned Apps"
                setTextColor(textCol)
                textSize = 13f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(context).apply {
                text = "Show Desktop"
                setTextColor(accentCol)
                textSize = 11f
                setPadding(dp(8), dp(4), dp(8), dp(4))
                background = borderedBox(bgCard, borderCol, 5)
                setOnClickListener { returnToDesktop(openStart = false) }
            })
            addView(TextView(context).apply {
                text = "  ✕"
                setTextColor(subTextCol)
                textSize = 14f
                setPadding(dp(8), dp(2), dp(2), dp(2))
                setOnClickListener { togglePopup(OverlayPopup.START_MENU) }
            })
        }
        root.addView(header)

        // Installed Android Apps Grid (5 columns, scrollable!)
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
        }.getOrDefault(emptyList())
            .filter { it.activityInfo?.packageName != packageName }
            .distinctBy { it.activityInfo?.packageName }
            .sortedBy { it.loadLabel(pm).toString().lowercase() }

        val grid = GridLayout(this).apply {
            columnCount = 5
            alignmentMode = GridLayout.ALIGN_BOUNDS
        }

        apps.take(35).forEach { ri ->
            val pkg = ri.activityInfo.packageName
            val lbl = ri.loadLabel(pm).toString()
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(6), dp(8), dp(6), dp(8))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = dp(92)
                    height = dp(76)
                }
                addView(ImageView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    runCatching { setImageDrawable(pm.getApplicationIcon(pkg)) }
                })
                addView(TextView(context).apply {
                    text = lbl
                    setTextColor(textCol)
                    textSize = 10f
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = dp(4)
                    }
                })
                setOnClickListener {
                    activePopup = OverlayPopup.NONE
                    switchToPackage(pkg)
                }
            }
            grid.addView(tile)
        }

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(290))
            addView(grid)
        }
        root.addView(scroll)

        // Footer Bar (Desktop Start, Split-Screen, Screenshot, Lock Screen)
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, 0)
            val actions = listOf(
                "Desktop Start" to { returnToDesktop(openStart = true) },
                "Split Screen" to {
                    activePopup = OverlayPopup.NONE
                    SystemBridge.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
                    showOverlayBars()
                },
                "Screenshot" to {
                    activePopup = OverlayPopup.NONE
                    showOverlayBars()
                    handler.postDelayed({
                        SystemBridge.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                    }, 220L)
                },
                "Lock" to {
                    activePopup = OverlayPopup.NONE
                    showOverlayBars()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        SystemBridge.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                    }
                }
            )
            actions.forEach { (title, act) ->
                addView(TextView(context).apply {
                    text = title
                    setTextColor(textCol)
                    textSize = 11f
                    gravity = Gravity.CENTER
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                    background = borderedBox(bgCard, borderCol, 5)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = dp(6)
                    }
                    setOnClickListener { act() }
                })
            }
        }
        root.addView(footer)

        val params = WindowManager.LayoutParams(
            dp(500),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(52)
        }
        attachPopup(root, params)
    }

    /**
     * Over-App Windows 11 Quick Settings Flyout (Volume, Brightness, Wi-Fi, Bluetooth, Split, Screenshot, Lock).
     */
    private fun showOverAppQuickSettings(
        bgBar: Int,
        bgCard: Int,
        textCol: Int,
        subTextCol: Int,
        borderCol: Int,
        accentCol: Int
    ) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = borderedBox(bgBar, borderCol, 10)
        }

        // Quick Action Tiles Row
        val tiles = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
            listOf(
                "Wi-Fi" to { openSettingsIntent(Settings.ACTION_WIFI_SETTINGS) },
                "Bluetooth" to { openSettingsIntent(Settings.ACTION_BLUETOOTH_SETTINGS) },
                "Split" to {
                    activePopup = OverlayPopup.NONE
                    showOverlayBars()
                    SystemBridge.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
                },
                "Lock" to {
                    activePopup = OverlayPopup.NONE
                    showOverlayBars()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        SystemBridge.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                    }
                }
            ).forEach { (label, act) ->
                addView(TextView(context).apply {
                    text = label
                    setTextColor(textCol)
                    textSize = 11f
                    gravity = Gravity.CENTER
                    setPadding(dp(6), dp(10), dp(6), dp(10))
                    background = borderedBox(bgCard, borderCol, 6)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                    setOnClickListener { act() }
                })
            }
        }
        root.addView(tiles)

        // Volume Slider
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        root.addView(TextView(this).apply {
            text = "Volume"
            setTextColor(subTextCol)
            textSize = 11f
        })
        root.addView(SeekBar(this).apply {
            max = maxVol
            progress = curVol
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0) }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        // Brightness Slider
        val curBright = runCatching { Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 180) }.getOrDefault(180)
        root.addView(TextView(this).apply {
            text = "Brightness"
            setTextColor(subTextCol)
            textSize = 11f
            setPadding(0, dp(6), 0, 0)
        })
        root.addView(SeekBar(this).apply {
            max = 255
            progress = curBright
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser && Settings.System.canWrite(this@Win11OverlayService)) {
                        runCatching {
                            Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                            Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, p.coerceAtLeast(12))
                        }
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        })

        // Close row
        root.addView(TextView(this).apply {
            text = "Battery ${readBatteryPercent()}%  •  Tap here to close"
            setTextColor(accentCol)
            textSize = 11f
            gravity = Gravity.END
            setPadding(0, dp(8), 0, 0)
            setOnClickListener { togglePopup(OverlayPopup.QUICK_SETTINGS) }
        })

        val params = WindowManager.LayoutParams(
            dp(330),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            y = dp(52)
            x = dp(10)
        }
        attachPopup(root, params)
    }

    /**
     * Over-App Windows 11 Notification Center displaying REAL LIVE ANDROID NOTIFICATIONS!
     */
    private fun showOverAppNotifications(
        bgBar: Int,
        bgCard: Int,
        textCol: Int,
        subTextCol: Int,
        borderCol: Int,
        accentCol: Int
    ) {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = borderedBox(bgBar, borderCol, 10)
        }

        val liveNotifs = SystemBridge.liveNotifications.value

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
            addView(TextView(context).apply {
                text = "Notifications (${liveNotifs.size})"
                setTextColor(textCol)
                textSize = 13f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            if (liveNotifs.isNotEmpty()) {
                addView(TextView(context).apply {
                    text = "Clear all"
                    setTextColor(accentCol)
                    textSize = 11f
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                    setOnClickListener {
                        SystemBridge.cancelAllNotifications()
                        activePopup = OverlayPopup.NONE
                        showOverlayBars()
                    }
                })
            }
            addView(TextView(context).apply {
                text = "✕"
                setTextColor(subTextCol)
                textSize = 14f
                setPadding(dp(6), dp(2), dp(2), dp(2))
                setOnClickListener { togglePopup(OverlayPopup.NOTIFICATIONS) }
            })
        }
        root.addView(header)

        val listContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (liveNotifs.isEmpty()) {
            listContainer.addView(TextView(this).apply {
                text = if (SystemBridge.isNotificationListenerRunning.value) {
                    "No new notifications"
                } else {
                    "Enable Notification Access in Windows 11 Settings → System to view real Android notifications here."
                }
                setTextColor(subTextCol)
                textSize = 12f
                setPadding(dp(4), dp(14), dp(4), dp(14))
            })
        } else {
            liveNotifs.take(12).forEach { notif ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    background = borderedBox(bgCard, borderCol, 7)
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(6)
                    }
                    addView(TextView(context).apply {
                        text = notif.appName
                        setTextColor(accentCol)
                        textSize = 10f
                        typeface = Typeface.DEFAULT_BOLD
                    })
                    addView(TextView(context).apply {
                        text = notif.title
                        setTextColor(textCol)
                        textSize = 12f
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    })
                    if (notif.text.isNotBlank()) {
                        addView(TextView(context).apply {
                            text = notif.text
                            setTextColor(subTextCol)
                            textSize = 11f
                            maxLines = 2
                            ellipsize = TextUtils.TruncateAt.END
                        })
                    }
                    setOnClickListener {
                        activePopup = OverlayPopup.NONE
                        val sent = runCatching { notif.contentIntent?.send(); true }.getOrDefault(false)
                        if (!sent) switchToPackage(notif.packageName)
                        showOverlayBars()
                    }
                }
                listContainer.addView(card)
            }
        }

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(250))
            addView(listContainer)
        }
        root.addView(scroll)

        val params = WindowManager.LayoutParams(
            dp(340),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            y = dp(52)
            x = dp(10)
        }
        attachPopup(root, params)
    }

    private fun attachPopup(view: View, params: WindowManager.LayoutParams) {
        popupView?.let { runCatching { windowManager.removeView(it) } }
        runCatching {
            windowManager.addView(view, params)
            popupView = view
        }
    }

    private fun openSettingsIntent(action: String) {
        activePopup = OverlayPopup.NONE
        showOverlayBars()
        runCatching {
            startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun switchToPackage(pkg: String) {
        val lbl = runCatching {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(pkg)
        activePackage = pkg
        activeLabel = lbl
        relaunchActiveApp(freeform = isCurrentlyWindowed, bounds = null)
        showOverlayBars()
    }

    private fun readBatteryPercent(): Int {
        val i = runCatching { registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
        val lvl = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, 85) ?: 85
        val scl = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
        return (lvl * 100) / scl
    }

    private fun roundedBox(color: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radiusDp).toFloat()
    }

    private fun borderedBox(fill: Int, stroke: Int, radiusDp: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radiusDp).toFloat()
        setStroke(1, stroke)
    }

    private fun createCaptionButton(symbol: String, fgColor: Int, bgColor: Int, onClick: () -> Unit): TextView {
        return TextView(this).apply {
            text = symbol
            setTextColor(fgColor)
            setBackgroundColor(bgColor)
            textSize = 13f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(42), LinearLayout.LayoutParams.MATCH_PARENT)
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
        popupView?.let { runCatching { windowManager.removeView(it) } }
        titleBarView = null
        taskbarView = null
        popupView = null
        clockTextView = null
        notifBadgeView = null
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Windows 11 System-Wide Taskbar",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the Windows 11 Taskbar, Start Menu, Quick Settings, and Title Bar available over Android apps."
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Windows 11 System-Wide Taskbar")
            .setContentText("Active over $activeLabel")
            .setSmallIcon(R.drawable.win11_ic_start)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }
}
