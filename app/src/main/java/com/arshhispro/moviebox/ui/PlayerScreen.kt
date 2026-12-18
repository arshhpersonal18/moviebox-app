@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.arshhispro.moviebox.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.arshhispro.moviebox.data.Episode
import com.arshhispro.moviebox.data.MediaDetails
import com.arshhispro.moviebox.data.Store
import com.arshhispro.moviebox.data.Tmdb
import com.arshhispro.moviebox.player.Servers

@Composable
fun PlayerScreen(
    type: String,
    id: Int,
    title: String,
    posterPath: String?,
    backdropPath: String?,
    initialSeason: Int,
    initialEpisode: Int,
    initialEpisodeName: String?,
    onBack: () -> Unit,
    onRemember: (
        type: String,
        id: Int,
        title: String,
        poster: String?,
        backdrop: String?,
        season: Int?,
        episode: Int?,
        epName: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val c = MovieboxTheme.colors

    var server by remember { mutableStateOf(Servers.byId(Store.defaultServerId(context))) }
    var season by remember { mutableIntStateOf(initialSeason) }
    var episode by remember { mutableIntStateOf(initialEpisode) }
    var episodeName by remember { mutableStateOf(initialEpisodeName) }
    var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
    var details by remember { mutableStateOf<MediaDetails?>(null) }

    var progress by remember { mutableIntStateOf(0) }
    var pageLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    var showSourceSheet by remember { mutableStateOf(false) }
    var showInfoPanel by remember { mutableStateOf(false) }

    val playerUrl = server.url(type, id, season, episode)

    LaunchedEffect(type, id, season, episode, episodeName) {
        onRemember(
            type,
            id,
            title,
            posterPath,
            backdropPath,
            if (type == "tv") season else null,
            if (type == "tv") episode else null,
            if (type == "tv") episodeName else null
        )
    }

    LaunchedEffect(type, id) {
        details = runCatching { Tmdb.details(type, id) }.getOrNull()
    }

    LaunchedEffect(type, id, season) {
        if (type != "tv") return@LaunchedEffect
        episodes = runCatching { Tmdb.seasonEpisodes(id, season) }.getOrDefault(emptyList())
        if (episodeName == null) {
            episodeName = episodes.firstOrNull { it.number == episode }?.name
        }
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
        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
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
        act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    }

    BackHandler {
        when {
            customView != null -> hideCustomView()
            webView?.canGoBack() == true -> webView?.goBack()
            else -> onBack()
        }
    }

    if (showSourceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSourceSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surfaceHigh,
            contentColor = c.paper
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Streaming sources",
                    style = MaterialTheme.typography.titleLarge,
                    color = c.paper
                )
                Text(
                    text = "Switch servers if playback buffers or fails to load.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted
                )
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(Servers.ALL, key = { it.id }) { s ->
                        val selected = s.id == server.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) c.cyan.copy(alpha = 0.14f) else c.surface)
                                .border(
                                    1.dp,
                                    if (selected) c.cyan else c.lineSoft,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    if (!selected) {
                                        loadError = null
                                        pageLoading = true
                                        server = s
                                    }
                                    showSourceSheet = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = s.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) c.cyan else c.paper
                                )
                                val statusText = when {
                                    selected && loadError != null -> "Connection error"
                                    selected && pageLoading -> "Connecting…"
                                    selected -> "Active source"
                                    else -> "Available"
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected && loadError != null) c.danger else c.muted
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = c.cyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        Store.setDefaultServerId(context, server.id)
                        showSourceSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.surface,
                        contentColor = c.cyan
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Set “${server.name}” as default", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = {
                        showSourceSheet = false
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(playerUrl)))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.surface,
                        contentColor = c.paper
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Open in external browser", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Minimal Native Glass Top Bar (never overlaps WebView controls)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.ink)
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlassSurface(level = GlassLevel.SUBTLE, shape = CircleShape) {
                IconButton(
                    onClick = {
                        if (customView != null) hideCustomView()
                        else if (webView?.canGoBack() == true) webView?.goBack()
                        else onBack()
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = c.paper,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.paper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = buildList {
                    add(server.name)
                    if (type == "tv") add("S$season · E$episode")
                }.joinToString("  ·  ")
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.cyan,
                    maxLines = 1
                )
            }

            GlassSurface(level = GlassLevel.SUBTLE, shape = CircleShape) {
                IconButton(
                    onClick = {
                        loadError = null
                        pageLoading = true
                        webView?.reload()
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reload",
                        tint = c.paper,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            GlassSurface(level = GlassLevel.SUBTLE, shape = RoundedCornerShape(999.dp)) {
                Row(
                    modifier = Modifier
                        .clickable { showSourceSheet = true }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Sources",
                        tint = c.cyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Sources",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.paper
                    )
                }
            }

            GlassSurface(level = GlassLevel.SUBTLE, shape = CircleShape) {
                IconButton(
                    onClick = { showInfoPanel = !showInfoPanel },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Toggle details",
                        tint = if (showInfoPanel) c.cyan else c.paper,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (pageLoading) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.5.dp),
                color = c.cyan,
                trackColor = c.surfaceHigh
            )
        } else {
            Spacer(Modifier.height(2.5.dp))
        }

        // Video Embed Viewport: fits full screen by default so video renders & scales cleanly
        Box(
            modifier = if (showInfoPanel) {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            } else {
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding()
                    .background(Color.Black)
            }
        ) {
            key(playerUrl) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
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
                        .background(c.ink.copy(alpha = 0.94f))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${server.name} failed to load",
                        style = MaterialTheme.typography.titleLarge,
                        color = c.paper
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = loadError ?: "Try switching to another source.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.muted
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.paper,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(c.surfaceHigh)
                                .clickable {
                                    loadError = null
                                    pageLoading = true
                                    webView?.loadUrl(playerUrl)
                                }
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                        Text(
                            text = "Switch source",
                            style = MaterialTheme.typography.labelLarge,
                            color = c.cyanInk,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(c.cyan)
                                .clickable { showSourceSheet = true }
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            } else if (pageLoading && progress == 0) {
                Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(color = c.cyan, modifier = Modifier.size(28.dp))
                    Text(
                        text = "Connecting to ${server.name}…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.dim
                    )
                }
            }
        }

        // Collapsible Info & Episode Panel
        AnimatedVisibility(
            visible = showInfoPanel,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.ink)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "meta") {
                    GlassSurface(
                        level = GlassLevel.SUBTLE,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                color = c.paper
                            )
                            val meta = buildList {
                                details?.item?.year?.let { add(it) }
                                details?.runtime?.let { add("$it min") }
                                details?.item?.voteAverage?.takeIf { it > 0 }?.let { add("★ %.1f".format(it)) }
                                add(if (type == "tv") "SERIES" else "FILM")
                            }.joinToString(" · ")
                            if (meta.isNotEmpty()) {
                                Text(meta, style = MaterialTheme.typography.labelSmall, color = c.cyan)
                            }
                            details?.item?.overview?.takeIf { it.isNotBlank() }?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.dim,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (type == "tv" && details?.seasons?.isNotEmpty() == true) {
                    item(key = "season_tabs") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Episodes",
                                style = MaterialTheme.typography.titleMedium,
                                color = c.paper
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(details?.seasons.orEmpty(), key = { it.number }) { s ->
                                    val selected = s.number == season
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(if (selected) c.cyan else c.surfaceHigh)
                                            .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(999.dp))
                                            .clickable {
                                                season = s.number
                                                episode = 1
                                                episodeName = null
                                            }
                                            .padding(horizontal = 13.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = s.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) c.cyanInk else c.dim
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(episodes, key = { "p_ep_${season}_${it.number}" }) { ep ->
                        val active = ep.number == episode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) c.cyan.copy(alpha = 0.14f) else c.surface)
                                .border(
                                    1.dp,
                                    if (active) c.cyan else c.lineSoft,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    episode = ep.number
                                    episodeName = ep.name
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                tint = if (active) c.cyan else c.muted,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "${ep.number}. ${ep.name}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (active) c.cyan else c.paper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ep.overview.isNotBlank()) {
                                    Text(
                                        text = ep.overview,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = c.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
