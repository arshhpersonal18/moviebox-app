package com.arshhispro.moviebox.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arshhispro.moviebox.BuildConfig
import com.arshhispro.moviebox.data.Store
import com.arshhispro.moviebox.player.Servers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun ProfileScreen(
    contentPadding: PaddingValues,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val context = LocalContext.current
    val c = MovieboxTheme.colors
    var serverId by remember { mutableStateOf(Store.defaultServerId(context)) }
    var message by remember { mutableStateOf<String?>(null) }
    var latestRelease by remember { mutableStateOf<Pair<String, String>?>(null) }
    var confirmAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    LaunchedEffect(Unit) {
        latestRelease = withContext(Dispatchers.IO) {
            runCatching {
                val conn = URL("https://api.github.com/repos/arshhpersonal18/moviebox-app/releases/latest")
                    .openConnection() as HttpURLConnection
                conn.connectTimeout = 6000
                conn.readTimeout = 6000
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                if (conn.responseCode in 200..299) {
                    val obj = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    val tag = obj.optString("tag_name").removePrefix("v")
                    val url = obj.optString("html_url")
                    if (tag.isNotEmpty() && url.isNotEmpty()) tag to url else null
                } else null
            }.getOrNull()
        }
    }

    confirmAction?.let { (title, action) ->
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            containerColor = c.surfaceHigh,
            title = { Text(title, color = c.paper) },
            text = { Text("This action only affects data stored locally on this device.", color = c.dim) },
            confirmButton = {
                TextButton(onClick = {
                    action()
                    confirmAction = null
                }) {
                    Text("Confirm", color = c.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) {
                    Text("Cancel", color = c.cyan)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 12.dp
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "Profile",
                style = MaterialTheme.typography.displayLarge,
                color = c.paper
            )
            Text(
                text = "Local preferences, playback defaults and app info.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted
            )
        }

        message?.let {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.cyan.copy(alpha = 0.12f))
                    .border(1.dp, c.cyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = c.cyan)
            }
        }

        // Appearance Section
        SectionHeader("Appearance")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ThemeMode.entries.forEach { mode ->
                ThemePreviewCard(
                    mode = mode,
                    selected = mode == themeMode,
                    onClick = {
                        onThemeModeChange(mode)
                        message = "Theme set to ${mode.label}"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Playback / Default Server
        SectionHeader("Default streaming server")
        Text(
            text = "Sets your preferred embed server when starting playback. Availability depends on the third-party provider.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.muted,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            level = GlassLevel.SUBTLE,
            shape = RoundedCornerShape(16.dp)
        ) {
            Column {
                Servers.ALL.forEachIndexed { idx, server ->
                    val selected = server.id == serverId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                serverId = server.id
                                Store.setDefaultServerId(context, server.id)
                                message = "Default server set to ${server.name}"
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = null,
                            tint = if (selected) c.cyan else c.muted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = server.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selected) c.cyan else c.paper,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        if (selected) {
                            Text(
                                text = "PREFERRED",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.cyan
                            )
                        }
                    }
                    if (idx < Servers.ALL.lastIndex) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(c.lineSoft)
                        )
                    }
                }
            }
        }

        // App Preferences & Local Data
        SectionHeader("Local data & cache")
        ProfileActionRow("Clear watch history", Icons.Outlined.History) {
            confirmAction = "Clear watch history?" to {
                Store.clearHistory(context)
                message = "Watch history cleared"
            }
        }
        ProfileActionRow("Clear recent searches", Icons.Outlined.DeleteOutline) {
            Store.clearQueries(context)
            message = "Search history cleared"
        }
        ProfileActionRow("Clear watchlist", Icons.Outlined.BookmarkRemove) {
            confirmAction = "Clear watchlist?" to {
                Store.clearFavorites(context)
                message = "Watchlist cleared"
            }
        }
        ProfileActionRow("Clear image cache", Icons.Outlined.CleaningServices) {
            Store.clearImageCache(context)
            message = "Image cache cleared"
        }

        // About Moviebox
        SectionHeader("About Moviebox")
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            level = GlassLevel.PROMINENT,
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MovieboxLogo(size = 38)
                    Column {
                        Text(
                            text = "Moviebox ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleLarge,
                            color = c.paper
                        )
                        Text(
                            text = "Built with Kotlin & Jetpack Compose",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.cyan
                        )
                    }
                }
                Text(
                    text = "Designed and developed by Arshit Gautam (@arshhispro). Moviebox is an open-source, ad-free personal cinema client with no accounts, no analytics, and local-only storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.dim
                )
            }
        }

        LinkRow("Official website", "moviebox-v2.vercel.app", Icons.Outlined.Language)
        LinkRow("Source code & releases", "github.com/arshhpersonal18/moviebox-app", Icons.Outlined.Code)
        latestRelease?.let { (tag, url) ->
            val isNewer = tag != BuildConfig.VERSION_NAME
            LinkRow(
                label = if (isNewer) "Update available: v$tag" else "Release status — Up to date (v$tag)",
                url = url,
                icon = Icons.Outlined.SystemUpdate
            )
        }
        LinkRow("Developer — Instagram", "instagram.com/arshhispro", Icons.Outlined.Person)
        LinkRow("Developer — Portfolio", "arshit-gautam.de5.net", Icons.Outlined.Language)

        Text(
            text = "This product uses the TMDB API but is not endorsed or certified by TMDB. Playback is provided via third-party embed providers.",
            style = MaterialTheme.typography.bodyMedium,
            color = c.muted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        Text(
            text = "Build ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.labelSmall,
            color = c.muted,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ThemePreviewCard(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MovieboxTheme.colors
    val shape = RoundedCornerShape(14.dp)
    val previewBg = when (mode) {
        ThemeMode.DARK -> Color(0xFF07080A)
        ThemeMode.LIGHT -> Color(0xFFF6F3EC)
        ThemeMode.SYSTEM -> Color(0xFF17191F)
    }
    val previewCard = when (mode) {
        ThemeMode.DARK -> Color(0xFF17191F)
        ThemeMode.LIGHT -> Color(0xFFE5DFD3)
        ThemeMode.SYSTEM -> Color(0xFFF6F3EC)
    }
    val previewAccent = when (mode) {
        ThemeMode.LIGHT -> Color(0xFF0084AA)
        else -> Color(0xFF00D2FF)
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) c.cyan.copy(alpha = 0.12f) else c.surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) c.cyan else c.lineSoft,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Miniature UI Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(previewBg)
                .border(1.dp, c.lineSoft, RoundedCornerShape(9.dp))
                .padding(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(previewCard)
                )
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(previewAccent)
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selected",
                    tint = previewAccent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(15.dp)
                        .background(previewBg, CircleShape)
                )
            }
        }
        Column {
            Text(
                text = mode.label,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) c.cyan else c.paper
            )
            Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = c.muted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProfileActionRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    val c = MovieboxTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.lineSoft, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = c.muted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = c.paper
        )
    }
}

@Composable
private fun LinkRow(label: String, url: String, icon: ImageVector) {
    val context = LocalContext.current
    val c = MovieboxTheme.colors
    val target = if (url.startsWith("http")) url else "https://$url"
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.lineSoft, shape)
            .clickable {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                }
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = c.cyan,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted
            )
            Text(
                text = url.removePrefix("https://"),
                style = MaterialTheme.typography.bodyLarge,
                color = c.cyan
            )
        }
    }
}
