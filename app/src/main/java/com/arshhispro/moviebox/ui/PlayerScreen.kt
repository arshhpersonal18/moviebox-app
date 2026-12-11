package com.arshhispro.moviebox.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.arshhispro.moviebox.data.Episode
import com.arshhispro.moviebox.data.MediaDetails
import com.arshhispro.moviebox.data.Store
import com.arshhispro.moviebox.data.Tmdb
import com.arshhispro.moviebox.player.EmbedServer
import com.arshhispro.moviebox.player.Servers

@Composable
fun PlayerScreen(
    type: String,
    id: Int,
    title: String,
    posterPath: String?,
    initialSeason: Int,
    initialEpisode: Int,
    onBack: () -> Unit,
    onRemember: (type: String, id: Int, title: String, poster: String?) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var server by remember {
        mutableStateOf(Servers.byId(Store.defaultServerId(context)))
    }
    var season by remember { mutableIntStateOf(initialSeason) }
    var episode by remember { mutableIntStateOf(initialEpisode) }
    var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
    var details by remember { mutableStateOf<MediaDetails?>(null) }

    var progress by remember { mutableIntStateOf(0) }
    var pageLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    var serverMenu by remember { mutableStateOf(false) }
    var episodeMenu by remember { mutableStateOf(false) }

    val playerUrl = server.url(type, id, season, episode)

    LaunchedEffect(Unit) { onRemember(type, id, title, posterPath) }

    LaunchedEffect(type, id) {
        if (type == "tv") {
            details = runCatching { Tmdb.details(type, id) }.getOrNull()
        }
    }

    LaunchedEffect(type, id, season) {
        if (type != "tv") return@LaunchedEffect
        episodes = runCatching { Tmdb.seasonEpisodes(id, season) }.getOrDefault(emptyList())
    }

    fun hideCustomView() {
        val view = customView ?: return
        val act = activity ?: return
        (act.window.decorView as? ViewGroup)?.removeView(view)
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        WindowInsetsControllerCompat(act.window, act.window.decorView).apply {
            show(WindowInsetsCompat.Type.navigationBars())
            hide(WindowInsetsCompat.Type.statusBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        act.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }

    fun showCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
        val act = activity ?: run {
            callback.onCustomViewHidden()
            return
        }
        if (customView != null) {
            callback.onCustomViewHidden()
            return
        }
        customView = view
        customViewCallback = callback
        (act.window.decorView as? FrameLayout)?.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        WindowInsetsControllerCompat(act.window, act.window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        act.requestedOrientation =
            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    BackHandler {
        when {
            customView != null -> hideCustomView()
            webView?.canGoBack() == true -> webView?.goBack()
            else -> onBack()
        }
    }

    fun openExternally(uri: Uri) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }

    Column(Modifier.fillMaxSize().background(Palette.Ink)) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Palette.Paper,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        if (customView != null) hideCustomView()
                        else if (webView?.canGoBack() == true) webView?.goBack()
                        else onBack()
                    }
                    .padding(10.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Palette.Paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (type == "tv" && details?.seasons?.isNotEmpty() == true) {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Palette.SurfaceHigh)
                            .clickable { episodeMenu = true }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "S$season · E$episode",
                            style = MaterialTheme.typography.labelLarge,
                            color = Palette.Cyan
                        )
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Palette.Cyan
                        )
                    }
                    DropdownMenu(
                        expanded = episodeMenu,
                        onDismissRequest = { episodeMenu = false },
                        containerColor = Palette.SurfaceHigh
                    ) {
                        details?.seasons?.forEach { s ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Season ${s.number}",
                                        color = if (s.number == season) Palette.Cyan else Palette.Paper
                                    )
                                },
                                onClick = {
                                    season = s.number
                                    episode = 1
                                    episodeMenu = false
                                }
                            )
                        }
                        if (episodes.isNotEmpty()) {
                            episodes.forEach { e ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "E${e.number} · ${e.name}",
                                            color = if (e.number == episode) Palette.Cyan else Palette.Paper,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    onClick = {
                                        episode = e.number
                                        episodeMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
            }

            Box {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Reload",
                    tint = Palette.Paper,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Palette.SurfaceHigh)
                        .clickable {
                            loadError = null
                            pageLoading = true
                            webView?.reload()
                        }
                        .padding(9.dp)
                )
            }
            Spacer(Modifier.width(6.dp))

            Box {
                Icon(
                    Icons.Default.Layers,
                    contentDescription = "Servers",
                    tint = Palette.Paper,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Palette.SurfaceHigh)
                        .clickable { serverMenu = true }
                        .padding(9.dp)
                )
                DropdownMenu(
                    expanded = serverMenu,
                    onDismissRequest = { serverMenu = false },
                    containerColor = Palette.SurfaceHigh
                ) {
                    Servers.ALL.forEach { s ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        s.name,
                                        color = if (s.id == server.id) Palette.Cyan else Palette.Paper
                                    )
                                    if (s.id == server.id) {
                                        Spacer(Modifier.width(8.dp))
                                        Text("●", color = Palette.Cyan, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            },
                            onClick = {
                                if (s.id != server.id) server = s
                                serverMenu = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                "Set “${server.name}” as default",
                                color = Palette.Muted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        onClick = {
                            Store.setDefaultServerId(context, server.id)
                            serverMenu = false
                        }
                    )
                }
            }
        }

        if (pageLoading) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = Palette.Cyan,
                trackColor = Palette.SurfaceHigh
            )
        } else {
            Spacer(Modifier.height(3.dp))
        }

        // The WebView — recreated whenever the embed URL changes.
        Box(Modifier.weight(1f).fillMaxWidth()) {
            key(playerUrl) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            setBackgroundColor(android.graphics.Color.BLACK)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.setSupportMultipleWindows(false)
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.userAgentString = settings.userAgentString
                                .replace("; wv", "")
                                .replace("wv)", ")")

                            val wv = this
                            CookieManager.getInstance().apply {
                                setAcceptCookie(true)
                                setAcceptThirdPartyCookies(wv, true)
                            }

                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    loadError = null
                                    pageLoading = true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    pageLoading = false
                                    progress = 100
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        pageLoading = false
                                        loadError = error?.description?.toString()
                                            ?: "Could not reach ${server.name}"
                                    }
                                }

                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url ?: return false
                                    val scheme = url.scheme?.lowercase()
                                    // Block non-web schemes (intent://, market://) and popups
                                    if (scheme != "http" && scheme != "https") return true
                                    return false
                                }
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                    pageLoading = newProgress < 100
                                }

                                override fun onShowCustomView(
                                    view: View?,
                                    callback: CustomViewCallback?
                                ) {
                                    if (view != null && callback != null) showCustomView(view, callback)
                                    else callback?.onCustomViewHidden()
                                }

                                override fun onHideCustomView() {
                                    hideCustomView()
                                }

                                override fun onCreateWindow(
                                    view: WebView?,
                                    isDialog: Boolean,
                                    isUserGesture: Boolean,
                                    resultMsg: android.os.Message?
                                ): Boolean = false
                            }

                            webView = this
                            loadUrl(playerUrl)
                        }
                    },
                    onRelease = { view ->
                        hideCustomView()
                        view.stopLoading()
                        view.webChromeClient = null
                        view.destroy()
                        if (webView === view) webView = null
                    }
                )
            }

            if (loadError != null) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Palette.Ink.copy(alpha = 0.92f))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${server.name} failed to load",
                        style = MaterialTheme.typography.titleLarge,
                        color = Palette.Paper
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = loadError ?: "Try switching to another source below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.Muted
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelLarge,
                            color = Palette.Paper,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Palette.SurfaceHigh)
                                .clickable {
                                    loadError = null
                                    pageLoading = true
                                    webView?.loadUrl(playerUrl)
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                        Text(
                            text = "Next server",
                            style = MaterialTheme.typography.labelLarge,
                            color = Palette.Ink,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Palette.Cyan)
                                .clickable {
                                    val idx = Servers.ALL.indexOfFirst { it.id == server.id }
                                    server = Servers.ALL[(idx + 1) % Servers.ALL.size]
                                    loadError = null
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                    }
                }
            } else if (pageLoading && progress == 0) {
                Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Connecting to ${server.name}…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Palette.Muted
                    )
                }
            }
        }

        // Server strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Palette.Surface)
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "SOURCES",
                style = MaterialTheme.typography.labelSmall,
                color = Palette.Muted
            )
            Servers.ALL.forEach { s: EmbedServer ->
                val selected = s.id == server.id
                Text(
                    text = s.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) Palette.Ink else Palette.Muted,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) Palette.Cyan else Palette.SurfaceHigh)
                        .clickable {
                            if (!selected) server = s
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}
