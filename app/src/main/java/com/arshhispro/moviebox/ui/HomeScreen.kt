package com.arshhispro.moviebox.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arshhispro.moviebox.data.MediaItem
import com.arshhispro.moviebox.data.Tmdb
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onOpen: (MediaItem) -> Unit,
    onOpenGenre: (type: String, id: Int, name: String) -> Unit
) {
    var trending by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var popularMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var topTv by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var popularTv by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var movieGenres by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    var tvGenres by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        coroutineScope {
            val t = async { runCatching { Tmdb.trending("all", "day") }.getOrDefault(emptyList()) }
            val pm = async { runCatching { Tmdb.popularMovies() }.getOrDefault(emptyList()) }
            val tt = async { runCatching { Tmdb.topRatedTv() }.getOrDefault(emptyList()) }
            val pt = async { runCatching { Tmdb.popularTv() }.getOrDefault(emptyList()) }
            val mg = async { runCatching { Tmdb.genres("movie") }.getOrDefault(emptyList()) }
            val tg = async { runCatching { Tmdb.genres("tv") }.getOrDefault(emptyList()) }
            trending = t.await()
            popularMovies = pm.await()
            topTv = tt.await()
            popularTv = pt.await()
            movieGenres = mg.await()
            tvGenres = tg.await()
            loaded = true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MovieboxLogo(size = 40)
                    Text(
                        text = "Moviebox",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "An entire cinema in your pocket.",
                    style = MaterialTheme.typography.headlineMedium,
                    fontStyle = FontStyle.Italic,
                    color = Palette.Muted
                )
            }
        }

        if (!loaded && trending.isEmpty()) {
            item { LoadingBox(Modifier.height(400.dp)) }
        }

        item {
            MediaRow("Trending today", trending, onOpen)
        }
        item {
            MediaRow("Popular movies", popularMovies, onOpen)
        }

        item {
            Column {
                SectionHeader("Browse by genre")
                GenreChips("movie", movieGenres, onOpenGenre)
                Spacer(Modifier.height(4.dp))
                GenreChips("tv", tvGenres, onOpenGenre)
                Spacer(Modifier.height(8.dp))
            }
        }

        item {
            MediaRow("Top rated series", topTv, onOpen)
        }
        item {
            MediaRow("Popular series", popularTv, onOpen)
        }
    }
}

@Composable
private fun GenreChips(
    type: String,
    genres: List<Pair<Int, String>>,
    onOpenGenre: (String, Int, String) -> Unit
) {
    if (genres.isEmpty()) return
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(genres, key = { "${type}_${it.first}" }) { (id, name) ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Palette.SurfaceHigh)
                    .clickable { onOpenGenre(type, id, name) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (type == "movie") Palette.Paper else Palette.Muted,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun GenreScreen(
    type: String,
    genreId: Int,
    name: String,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpen: (MediaItem) -> Unit
) {
    var results by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var page by remember { mutableStateOf(1) }
    var loading by remember { mutableStateOf(true) }
    var exhausted by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun load(p: Int) {
        scope.launch {
            loading = true
            val batch = runCatching { Tmdb.discover(type, genreId, p) }.getOrDefault(emptyList())
            results = if (p == 1) batch else results + batch
            exhausted = batch.isEmpty()
            page = p
            loading = false
        }
    }

    LaunchedEffect(type, genreId) { load(1) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = "← Back",
                    style = MaterialTheme.typography.labelLarge,
                    color = Palette.Cyan,
                    modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp)
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (type == "movie") "MOVIES" else "SERIES",
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.Muted
                )
            }
        }
        item {
            PosterGrid(results, onOpen, Modifier.padding(horizontal = 16.dp))
        }
        if (loading && results.isNotEmpty()) {
            item { LoadingBox(Modifier.height(120.dp)) }
        }
        if (!loading && !exhausted && results.isNotEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Load more",
                        style = MaterialTheme.typography.labelLarge,
                        color = Palette.Cyan,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Palette.SurfaceHigh)
                            .clickable { load(page + 1) }
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
