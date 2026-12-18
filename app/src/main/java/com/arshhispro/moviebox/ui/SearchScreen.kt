package com.arshhispro.moviebox.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.arshhispro.moviebox.data.MediaItem
import com.arshhispro.moviebox.data.Store
import com.arshhispro.moviebox.data.Tmdb
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SearchFilter(val label: String, val apiType: String) {
    ALL("All", "multi"),
    MOVIES("Movies", "movie"),
    TV("TV Shows", "tv")
}

@Composable
fun SearchScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpen: (MediaItem) -> Unit,
    onOpenGenre: (type: String, id: Int, name: String) -> Unit
) {
    val context = LocalContext.current
    val c = MovieboxTheme.colors
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SearchFilter.ALL) }
    var results by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var hasMore by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var recent by remember { mutableStateOf(Store.lastQueries(context)) }
    var trending by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var movieGenres by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }

    LaunchedEffect(Unit) {
        trending = runCatching { Tmdb.trending("all", "day") }.getOrDefault(emptyList())
        movieGenres = runCatching { Tmdb.genres("movie") }.getOrDefault(emptyList())
    }

    LaunchedEffect(query, filter) {
        val q = query.trim()
        if (q.length < 2) {
            results = emptyList()
            hasMore = false
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(320)
        val res = runCatching { Tmdb.searchPaged(q, filter.apiType, page = 1) }.getOrNull()
        results = res?.items?.filter { it.posterPath != null }.orEmpty()
        page = res?.page ?: 1
        hasMore = res?.hasMore ?: false
        searching = false
        if (results.isNotEmpty()) {
            Store.addQuery(context, q)
            recent = Store.lastQueries(context)
        }
    }

    fun loadNextPage() {
        val q = query.trim()
        if (q.length < 2 || searching || !hasMore) return
        scope.launch {
            searching = true
            val res = runCatching { Tmdb.searchPaged(q, filter.apiType, page + 1) }.getOrNull()
            if (res != null) {
                val next = res.items.filter { it.posterPath != null }
                results = (results + next).distinctBy { "${it.type}:${it.id}" }
                page = res.page
                hasMore = res.hasMore
            }
            searching = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        // Search Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassSurface(level = GlassLevel.SUBTLE, shape = CircleShape) {
                IconButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = c.paper
                    )
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Search films, series…", color = c.muted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = c.cyan) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = c.muted)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.cyan,
                    unfocusedBorderColor = c.line,
                    focusedContainerColor = c.glassProminent,
                    unfocusedContainerColor = c.glassSubtle,
                    cursorColor = c.cyan,
                    focusedTextColor = c.paper,
                    unfocusedTextColor = c.paper
                ),
                shape = RoundedCornerShape(16.dp)
            )
        }

        // Filter Chips when searching
        if (query.trim().length >= 2) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SearchFilter.entries.forEach { f ->
                    val selected = f == filter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) c.cyan else c.surfaceHigh)
                            .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(999.dp))
                            .clickable { filter = f }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = f.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) c.cyanInk else c.dim
                        )
                    }
                }
            }
        }

        when {
            query.trim().length < 2 -> LazyColumn(
                contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (recent.isNotEmpty()) {
                    item(key = "recent_hdr") {
                        SectionHeader(
                            title = "Recent searches",
                            actionLabel = "Clear",
                            onAction = {
                                Store.clearQueries(context)
                                recent = emptyList()
                            }
                        )
                    }
                    item(key = "recent_chips") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(recent) { q ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(c.surfaceHigh)
                                        .border(1.dp, c.lineSoft, RoundedCornerShape(999.dp))
                                        .clickable { query = q }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(q, style = MaterialTheme.typography.bodyMedium, color = c.paper)
                                }
                            }
                        }
                    }
                }

                if (movieGenres.isNotEmpty()) {
                    item(key = "genres") {
                        Column {
                            SectionHeader("Browse by genre")
                            GenreChips("movie", movieGenres, onOpenGenre)
                        }
                    }
                }

                if (trending.isNotEmpty()) {
                    item(key = "trending_land") {
                        Column {
                            SectionHeader("Popular searches")
                            PosterGrid(
                                items = trending.take(12),
                                onClick = onOpen,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                sharedKeyPrefix = "search_trend"
                            )
                        }
                    }
                }
            }

            searching && results.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SkeletonPosterRow(110.dp)
                SkeletonPosterRow(140.dp)
            }

            results.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 48.dp)
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.SearchOff,
                    title = "No matches found",
                    subtitle = "Nothing matched “${query.trim()}”. Try another title or switch filters."
                )
            }

            else -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "count") {
                    Text(
                        text = "${results.size} results",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.muted
                    )
                }
                item(key = "grid") {
                    PosterGrid(
                        items = results,
                        onClick = onOpen,
                        sharedKeyPrefix = "search_res",
                        minColumnWidth = 140.dp
                    )
                }
                if (hasMore) {
                    item(key = "more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.surfaceHigh)
                                .border(1.dp, c.lineSoft, RoundedCornerShape(12.dp))
                                .clickable(enabled = !searching) { loadNextPage() }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searching) "Loading…" else "Load more results",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.cyan
                            )
                        }
                    }
                }
            }
        }
    }
}
