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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arshhispro.moviebox.data.MediaItem
import com.arshhispro.moviebox.data.Tmdb
import kotlinx.coroutines.launch

enum class DiscoverFeed(val label: String) {
    MOVIES("Movies"),
    TV("TV Shows"),
    ANIME_SERIES("Anime Series"),
    ANIME_MOVIES("Anime Films")
}

enum class DiscoverSort(val label: String, val apiValue: String) {
    POPULAR("Popular", "popularity.desc"),
    TOP_RATED("Top Rated", "vote_average.desc"),
    NEWEST("Newest", "primary_release_date.desc")
}

@Composable
fun DiscoverScreen(
    contentPadding: PaddingValues,
    onOpen: (MediaItem) -> Unit
) {
    val c = MovieboxTheme.colors
    val scope = rememberCoroutineScope()

    var feed by remember { mutableStateOf(DiscoverFeed.MOVIES) }
    var sort by remember { mutableStateOf(DiscoverSort.POPULAR) }
    var selectedGenreId by remember { mutableStateOf<Int?>(null) }

    var movieGenres by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    var tvGenres by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }

    var items by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        movieGenres = runCatching { Tmdb.genres("movie") }.getOrDefault(emptyList())
        tvGenres = runCatching { Tmdb.genres("tv") }.getOrDefault(emptyList())
    }

    fun loadPage(targetPage: Int, reset: Boolean) {
        scope.launch {
            loading = true
            error = false
            val sortParam = if (feed == DiscoverFeed.TV || feed == DiscoverFeed.ANIME_SERIES) {
                if (sort == DiscoverSort.NEWEST) "first_air_date.desc" else sort.apiValue
            } else {
                sort.apiValue
            }

            val result = runCatching {
                when (feed) {
                    DiscoverFeed.MOVIES -> Tmdb.discoverPaged("movie", selectedGenreId, sortParam, targetPage)
                    DiscoverFeed.TV -> Tmdb.discoverPaged("tv", selectedGenreId, sortParam, targetPage)
                    DiscoverFeed.ANIME_SERIES -> Tmdb.animeSeries(targetPage, sortParam)
                    DiscoverFeed.ANIME_MOVIES -> Tmdb.animeMovies(targetPage, sortParam)
                }
            }.getOrNull()

            if (result == null) {
                if (reset) error = true
            } else {
                items = if (reset) result.items else (items + result.items).distinctBy { "${it.type}:${it.id}" }
                page = result.page
                hasMore = result.hasMore
            }
            loading = false
        }
    }

    LaunchedEffect(feed, sort, selectedGenreId) {
        loadPage(targetPage = 1, reset = true)
    }

    val activeGenres = when (feed) {
        DiscoverFeed.MOVIES -> movieGenres
        DiscoverFeed.TV -> tvGenres
        else -> emptyList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "Discover",
                    style = MaterialTheme.typography.displayLarge,
                    color = c.paper
                )
                Text(
                    text = "Browse films, series, genres and Japanese animation.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted
                )
            }
        }

        item(key = "feeds") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DiscoverFeed.entries) { f ->
                    val selected = f == feed
                    val bg by animateColorAsState(if (selected) c.cyan else c.surfaceHigh, tween(180), label = "f_bg")
                    val fg by animateColorAsState(if (selected) c.cyanInk else c.dim, tween(180), label = "f_fg")
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(bg)
                            .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(999.dp))
                            .clickable {
                                feed = f
                                selectedGenreId = null
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(f.label, style = MaterialTheme.typography.labelLarge, color = fg)
                    }
                }
            }
        }

        item(key = "sort") {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiscoverSort.entries.forEach { s ->
                    val selected = s == sort
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) c.cyan.copy(alpha = 0.14f) else c.surface)
                            .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(10.dp))
                            .clickable { sort = s }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = s.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) c.cyan else c.muted
                        )
                    }
                }
            }
        }

        if (activeGenres.isNotEmpty()) {
            item(key = "genres") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val allSelected = selectedGenreId == null
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (allSelected) c.paper else c.surface)
                                .border(1.dp, c.lineSoft, RoundedCornerShape(999.dp))
                                .clickable { selectedGenreId = null }
                                .padding(horizontal = 13.dp, vertical = 6.dp)
                        ) {
                            Text(
                                "All Genres",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (allSelected) c.ink else c.dim
                            )
                        }
                    }
                    items(activeGenres, key = { it.first }) { (id, name) ->
                        val selected = selectedGenreId == id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) c.paper else c.surface)
                                .border(1.dp, c.lineSoft, RoundedCornerShape(999.dp))
                                .clickable { selectedGenreId = if (selected) null else id }
                                .padding(horizontal = 13.dp, vertical = 6.dp)
                        ) {
                            Text(
                                name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selected) c.ink else c.dim
                            )
                        }
                    }
                }
            }
        }

        when {
            error && items.isEmpty() -> {
                item(key = "err") {
                    ErrorStateCard(
                        message = "Could not reach TMDB. Check your connection and retry.",
                        onRetry = { loadPage(1, reset = true) },
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }

            loading && items.isEmpty() -> {
                item(key = "skel") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SkeletonPosterRow(120.dp)
                        SkeletonPosterRow(120.dp)
                    }
                }
            }

            items.isEmpty() -> {
                item(key = "empty") {
                    EmptyStateCard(
                        icon = Icons.Outlined.Explore,
                        title = "No titles match",
                        subtitle = "Try clearing the genre filter or switching categories.",
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
            }

            else -> {
                item(key = "grid") {
                    PosterGrid(
                        items = items,
                        onClick = onOpen,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        sharedKeyPrefix = "disc_${feed.name}"
                    )
                }
                if (hasMore) {
                    item(key = "load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.surfaceHigh)
                                .border(1.dp, c.lineSoft, RoundedCornerShape(14.dp))
                                .clickable(enabled = !loading) { loadPage(page + 1, reset = false) }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (loading) "Loading more…" else "Load more",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.cyan
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}
