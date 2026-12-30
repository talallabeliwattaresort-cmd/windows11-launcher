package com.windows11.app.ui.apps

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.windows11.app.theme.LocalWin11Colors
import java.net.URLEncoder

private data class EdgeTab(
    val id: Int,
    val title: String,
    val url: String
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun EdgeBrowserApp(initialUrl: String? = null) {
    val colors = LocalWin11Colors.current
    val homeUrl = "https://www.bing.com"
    val tabs = remember {
        mutableStateListOf(EdgeTab(1, "New Tab", initialUrl ?: homeUrl))
    }
    var activeTabId by remember { mutableIntStateOf(1) }
    var nextTabId by remember { mutableIntStateOf(2) }
    var desktopMode by remember { mutableStateOf(true) }
    var progress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
    var addressInput by remember(activeTab.id, activeTab.url) { mutableStateOf(activeTab.url) }

    fun normalizeUrl(input: String): String {
        val trimmed = input.trim()
        return when {
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
            else -> "https://www.bing.com/search?q=${URLEncoder.encode(trimmed, "UTF-8")}"
        }
    }

    fun navigate(raw: String) {
        val target = normalizeUrl(raw)
        addressInput = target
        val idx = tabs.indexOfFirst { it.id == activeTabId }
        if (idx != -1) tabs[idx] = tabs[idx].copy(url = target)
        webViewRef?.loadUrl(target)
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.windowBg)) {
        // Edge Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(colors.windowSidebarBg)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabs.forEach { tab ->
                val selected = tab.id == activeTabId
                Row(
                    modifier = Modifier
                        .width(156.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) colors.windowBg else Color.Transparent)
                        .clickable {
                            activeTabId = tab.id
                            webViewRef?.loadUrl(tab.url)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tab.title,
                        color = colors.textPrimary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (tabs.size > 1) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Close tab",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable {
                                    tabs.removeAll { it.id == tab.id }
                                    if (activeTabId == tab.id) {
                                        activeTabId = tabs.first().id
                                        webViewRef?.loadUrl(tabs.first().url)
                                    }
                                }
                        )
                    }
                }
            }
            Icon(
                Icons.Rounded.Add,
                contentDescription = "New tab",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .clickable {
                        val id = nextTabId++
                        tabs.add(EdgeTab(id, "New Tab", homeUrl))
                        activeTabId = id
                        webViewRef?.loadUrl(homeUrl)
                    }
                    .padding(3.dp)
            )
        }

        // Toolbar + Omnibox
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .background(colors.windowBg)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                Icons.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = colors.textPrimary,
                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).clickable { webViewRef?.goBack() }.padding(3.dp)
            )
            Icon(
                Icons.Rounded.ArrowForward,
                contentDescription = "Forward",
                tint = colors.textPrimary,
                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).clickable { webViewRef?.goForward() }.padding(3.dp)
            )
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = "Reload",
                tint = colors.textPrimary,
                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).clickable { webViewRef?.reload() }.padding(3.dp)
            )
            Icon(
                Icons.Rounded.Home,
                contentDescription = "Home",
                tint = colors.textPrimary,
                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(4.dp)).clickable { navigate(homeUrl) }.padding(3.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(colors.inputBg)
                    .border(1.dp, colors.divider, RoundedCornerShape(15.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                BasicTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textPrimary, fontSize = 12.sp),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { navigate(addressInput) }),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Desktop Site Toggle
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (desktopMode) colors.accentLight else Color.Transparent)
                    .clickable {
                        desktopMode = !desktopMode
                        webViewRef?.let { wv ->
                            wv.settings.userAgentString = if (desktopMode) {
                                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0"
                            } else {
                                null
                            }
                            wv.reload()
                        }
                    }
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.DesktopWindows, contentDescription = "Desktop site", tint = if (desktopMode) colors.accent else colors.textSecondary, modifier = Modifier.size(15.dp))
                Text("PC", color = if (desktopMode) colors.accent else colors.textSecondary, fontSize = 10.sp)
            }
        }

        // Bookmarks Quick Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.windowBg)
                .padding(horizontal = 10.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            listOf(
                "Bing" to "https://www.bing.com",
                "Google" to "https://www.google.com",
                "YouTube" to "https://www.youtube.com",
                "Wikipedia" to "https://en.wikipedia.org",
                "GitHub" to "https://github.com"
            ).forEach { (name, url) ->
                Text(
                    text = name,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { navigate(url) }
                )
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                color = colors.accent,
                trackColor = Color.Transparent,
                modifier = Modifier.fillMaxWidth().height(2.dp)
            )
        }

        // Real WebView
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.userAgentString =
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0"

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (url != null) {
                                addressInput = url
                                val idx = tabs.indexOfFirst { it.id == activeTabId }
                                if (idx != -1) {
                                    tabs[idx] = tabs[idx].copy(
                                        url = url,
                                        title = view?.title?.takeIf { it.isNotBlank() } ?: url
                                    )
                                }
                            }
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }
                    loadUrl(activeTab.url)
                    webViewRef = this
                }
            },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
    }
}
