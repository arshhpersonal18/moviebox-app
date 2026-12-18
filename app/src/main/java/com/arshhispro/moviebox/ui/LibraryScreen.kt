package com.arshhispro.moviebox.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.arshhispro.moviebox.data.HistoryEntry
import com.arshhispro.moviebox.data.MediaItem
import com.arshhispro.moviebox.data.Store
import com.arshhispro.moviebox.data.Tmdb
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

private enum class LibraryTab(val label: String) {
    WATCHLIST("Watchlist"),
    HISTORY("History")
}

private enum class LibraryTypeFilter(val label: String) {
    ALL("All"),
    MOVIE("Movies"),
    TV("Series")
}

@Composable
fun LibraryScreen(
    contentPadding: PaddingValues,
    onOpen: (MediaItem) -> Unit,
    onExploreDiscover: () -> Unit
) {
    val context = LocalContext.current
    val c = MovieboxTheme.colors

    var tab by remember { mutableStateOf(LibraryTab.WATCHLIST) }
    var typeFilter by remember { mutableStateOf(LibraryTypeFilter.ALL) }
    var isGrid by remember { mutableStateOf(true) }
    var sortAlpha by remember { mutableStateOf(false) }

    var favorites by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var loadingFavs by remember { mutableStateOf(true) }
    var history by remember { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var confirmClearHistory by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        history = Store.history(context)
        loadingFavs = true
        val keys = Store.favoriteKeys(context).toList()
        favorites = coroutineScope {
            keys.mapNotNull { key ->
                val parts = key.split(":")
                val type = parts.getOrNull(0) ?: return@mapNotNull null
                val id = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
                async {
                    runCatching { Tmdb.details(type, id).item.copy(type = type) }.getOrNull()
                }
            }.awaitAll().filterNotNull()
        }
        loadingFavs = false
    }

    val filteredFavorites = remember(favorites, typeFilter, sortAlpha) {
        val list = when (typeFilter) {
            LibraryTypeFilter.ALL -> favorites
            LibraryTypeFilter.MOVIE -> favorites.filter { it.type == "movie" }
            LibraryTypeFilter.TV -> favorites.filter { it.type == "tv" }
        }
        if (sortAlpha) list.sortedBy { it.title.lowercase() } else list
    }

    val filteredHistory = remember(history, typeFilter) {
        when (typeFilter) {
            LibraryTypeFilter.ALL -> history
            LibraryTypeFilter.MOVIE -> history.filter { it.type == "movie" }
            LibraryTypeFilter.TV -> history.filter { it.type == "tv" }
        }
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            containerColor = c.surfaceHigh,
            title = { Text("Clear watch history?", color = c.paper) },
            text = {
                Text(
                    "This removes all recently watched titles from this device.",
                    color = c.dim
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Store.clearHistory(context)
                    history = emptyList()
                    confirmClearHistory = false
                }) {
                    Text("Clear", color = c.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) {
                    Text("Cancel", color = c.cyan)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.displayLarge,
                    color = c.paper
                )
                Text(
                    text = "Saved locally on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted
                )
            }
        }

        // Segmented Control: Watchlist | History
        item(key = "segmented") {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                level = GlassLevel.SUBTLE,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LibraryTab.entries.forEach { t ->
                        val selected = t == tab
                        val bg by animateColorAsState(
                            targetValue = if (selected) c.cyan else c.surface.copy(alpha = 0f),
                            animationSpec = tween(180),
                            label = "seg_bg"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) c.cyanInk else c.dim,
                            animationSpec = tween(180),
                            label = "seg_fg"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .clickable { tab = t }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (t) {
                                    LibraryTab.WATCHLIST -> "Watchlist (${favorites.size})"
                                    LibraryTab.HISTORY -> "History (${history.size})"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = fg
                            )
                        }
                    }
                }
            }
        }

        // Filter & Layout Bar
        item(key = "controls") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LibraryTypeFilter.entries.forEach { f ->
                        val selected = f == typeFilter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) c.cyan.copy(alpha = 0.14f) else c.surface)
                                .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(999.dp))
                                .clickable { typeFilter = f }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) c.cyan else c.muted
                            )
                        }
                    }
                }

                if (tab == LibraryTab.WATCHLIST) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sortAlpha) c.cyan.copy(alpha = 0.14f) else c.surface)
                                .border(1.dp, if (sortAlpha) c.cyan else c.lineSoft, RoundedCornerShape(10.dp))
                                .clickable { sortAlpha = !sortAlpha }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "A–Z",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sortAlpha) c.cyan else c.muted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.surface)
                                .border(1.dp, c.lineSoft, RoundedCornerShape(10.dp))
                                .clickable { isGrid = !isGrid }
                                .padding(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isGrid) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                                contentDescription = "Toggle layout",
                                tint = c.paper,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else if (history.isNotEmpty()) {
                    Text(
                        text = "Clear all",
                        style = MaterialTheme.typography.labelLarge,
                        color = c.danger,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { confirmClearHistory = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (tab == LibraryTab.WATCHLIST) {
            when {
                loadingFavs -> {
                    item(key = "fav_skel") { SkeletonPosterRow(120.dp) }
                }

                filteredFavorites.isEmpty() -> {
                    item(key = "fav_empty") {
                        EmptyStateCard(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = "Your watchlist is empty",
                            subtitle = "Save films and series from Home or Discover to find them quickly later.",
                            actionLabel = "Explore Discover",
                            onAction = onExploreDiscover,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }

                isGrid -> {
                    item(key = "fav_grid") {
                        PosterGrid(
                            items = filteredFavorites,
                            onClick = onOpen,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            sharedKeyPrefix = "lib_fav"
                        )
                    }
                }

                else -> {
                    items(filteredFavorites, key = { "fav_list_${it.type}_${it.id}" }) { item ->
                        WatchlistListRow(
                            item = item,
                            onClick = { onOpen(item) },
                            onRemove = {
                                Store.removeFavorite(context, item.type, item.id)
                                favorites = favorites.filterNot { it.type == item.type && it.id == item.id }
                            }
                        )
                    }
                }
            }
        } else {
            if (filteredHistory.isEmpty()) {
                item(key = "hist_empty") {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = "No watch history",
                        subtitle = "Titles you open in the player will appear here.",
                        actionLabel = "Explore Discover",
                        onAction = onExploreDiscover,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            } else {
                items(filteredHistory, key = { "hist_${it.type}_${it.id}" }) { entry ->
                    HistoryRow(
                        entry = entry,
                        onClick = {
                            onOpen(
                                MediaItem(
                                    id = entry.id,
                                    type = entry.type,
                                    title = entry.title,
                                    overview = "",
                                    posterPath = entry.posterPath,
                                    backdropPath = entry.backdropPath,
                                    voteAverage = 0.0,
                                    date = null,
                                    genreIds = emptyList()
                                )
                            )
                        },
                        onRemove = {
                            Store.removeHistory(context, entry.type, entry.id)
                            history = Store.history(context)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchlistListRow(
    item: MediaItem,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    val c = MovieboxTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.lineSoft, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(c.surfaceHigh)
        ) {
            AsyncImage(
                model = item.posterPath?.let { Tmdb.IMG + it },
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = c.paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    item.year,
                    if (item.type == "tv") "SERIES" else "FILM",
                    if (item.voteAverage > 0) "★ %.1f".format(item.voteAverage) else null
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = c.muted
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Remove from watchlist",
                tint = c.muted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
