package com.arshhispro.moviebox.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.arshhispro.moviebox.BuildConfig
import com.arshhispro.moviebox.data.Store
import com.arshhispro.moviebox.player.Servers

@Composable
fun SettingsScreen(contentPadding: PaddingValues) {
    val context = LocalContext.current
    var serverId by remember { mutableStateOf(Store.defaultServerId(context)) }
    var message by remember { mutableStateOf<String?>(null) }
    var latestRelease by remember { mutableStateOf<Pair<String, String>?>(null) }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text(
                "Settings",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        SectionHeader("Default streaming server")
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Palette.Surface)
        ) {
            Servers.ALL.forEach { server ->
                val selected = server.id == serverId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            serverId = server.id
                            Store.setDefaultServerId(context, server.id)
                            message = "Default server set to ${server.name}"
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayCircle,
                        contentDescription = null,
                        tint = if (selected) Palette.Cyan else Palette.Muted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        server.name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selected) Palette.Cyan
                        else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) {
                        Text(
                            text = "ACTIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Palette.Cyan
                        )
                    }
                }
            }
        }
        message?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.Cyan,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        SectionHeader("Local data & privacy")
        SettingsAction("Clear watch history", Icons.Outlined.History) {
            Store.clearHistory(context)
            message = "Watch history cleared"
        }
        SettingsAction("Clear recent searches", Icons.Outlined.DeleteOutline) {
            Store.clearQueries(context)
            message = "Search history cleared"
        }
        SettingsAction("Clear favourites", Icons.Outlined.BookmarkRemove) {
            Store.clearFavorites(context)
            message = "Favourites cleared"
        }

        SectionHeader("Developer & About")
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Palette.Surface)
                .padding(16.dp),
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
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Built with Kotlin & Jetpack Compose",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.Cyan
                    )
                }
            }
            Text(
                text = "Designed and developed by Arshit Gautam (@arshhispro). Moviebox is an open-source, ad-free personal cinema client with no accounts, no analytics, and local-only watch history.",
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.Muted
            )
        }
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
            color = Palette.Muted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )
        Text(
            text = "Build ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.labelSmall,
            color = Palette.Muted,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Palette.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Palette.Muted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun LinkRow(label: String, url: String, icon: ImageVector) {
    val context = LocalContext.current
    val target = if (url.startsWith("http")) url else "https://$url"
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Palette.Surface)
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
            tint = Palette.Cyan,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.Muted
            )
            Text(
                url.removePrefix("https://"),
                style = MaterialTheme.typography.bodyLarge,
                color = Palette.Cyan
            )
        }
    }
}
