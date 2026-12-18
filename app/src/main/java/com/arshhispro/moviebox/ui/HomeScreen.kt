package com.arshhispro.moviebox.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.arshhispro.moviebox.data.HistoryEntry
import com.arshhispro.moviebox.data.MediaItem
import com.arshhispro.moviebox.data.Store
import com.arshhispro.moviebox.data.Tmdb
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class HomeCategory(val label: String) {
    FOR_YOU("For You"),
    MOVIES("Movies"),
    TV("TV Shows"),
    ANIME("Anime")
}

@Composable
fun HomeScreen(
    contentPadding: PaddingValues,
    onOpen: (MediaItem) -> Unit,
    onOpenGenre: (type: String, id: Int, name: String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onPlayDirect: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    val c = MovieboxTheme.colors
    val listState = rememberLazyListState()

    var selectedCategory by remember { mutableStateOf(HomeCategory.FOR_YOU) }
    var trending by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var popularMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var topMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var nowPlaying by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var upcoming by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var topTv by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var popularTv by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var animeSeries by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var animeMovies by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var movieGenres by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    var tvGenres by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    var history by remember { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        history = Store.history(context)
    }

    LaunchedEffect(reloadNonce) {
        loadFailed = false
        coroutineScope {
            val t = async { runCatching { Tmdb.trending("all", "day") } }
            val pm = async { runCatching { Tmdb.popularMovies() } }
            val tm = async { runCatching { Tmdb.topRatedMovies() } }
            val np = async { runCatching { Tmdb.nowPlaying() } }
            val up = async { runCatching { Tmdb.upcomingMovies() } }
            val tt = async { runCatching { Tmdb.topRatedTv() } }
            val pt = async { runCatching { Tmdb.popularTv() } }
            val aser = async { runCatching { Tmdb.animeSeries().items } }
            val amov = async { runCatching { Tmdb.animeMovies().items } }
            val mg = async { runCatching { Tmdb.genres("movie") } }
            val tg = async { runCatching { Tmdb.genres("tv") } }

            trending = t.await().getOrDefault(emptyList())
            popularMovies = pm.await().getOrDefault(emptyList())
            topMovies = tm.await().getOrDefault(emptyList())
            nowPlaying = np.await().getOrDefault(emptyList())
            upcoming = up.await().getOrDefault(emptyList())
            topTv = tt.await().getOrDefault(emptyList())
            popularTv = pt.await().getOrDefault(emptyList())
            animeSeries = aser.await().getOrDefault(emptyList())
            animeMovies = amov.await().getOrDefault(emptyList())
            movieGenres = mg.await().getOrDefault(emptyList())
            tvGenres = tg.await().getOrDefault(emptyList())
            loaded = true
            loadFailed = trending.isEmpty() && popularMovies.isEmpty() && popularTv.isEmpty()
        }
    }

    val heroCandidates = remember(selectedCategory, trending, popularMovies, popularTv, animeSeries) {
        val pool = when (selectedCategory) {
            HomeCategory.FOR_YOU -> trending
            HomeCategory.MOVIES -> popularMovies
            HomeCategory.TV -> popularTv
            HomeCategory.ANIME -> animeSeries
        }
        pool.filter { !it.backdropPath.isNullOrBlank() }.take(5).ifEmpty { pool.take(3) }
    }

    var heroIndex by remember(selectedCategory) { mutableIntStateOf(0) }
    LaunchedEffect(heroCandidates) {
        if (heroCandidates.size <= 1) return@LaunchedEffect
        while (true) {
            delay(6500)
            heroIndex = (heroIndex + 1) % heroCandidates.size
        }
    }

    val scrollOffset by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset else 600
        }
    }
    val topBarElevated by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Hero Banner
            item(key = "hero") {
                if (!loaded && heroCandidates.isEmpty()) {
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(470.dp),
                        shape = RoundedCornerShape(0.dp)
                    )
                } else if (heroCandidates.isNotEmpty()) {
                    val featured = heroCandidates[heroIndex.coerceIn(0, heroCandidates.lastIndex)]
                    HeroSection(
                        item = featured,
                        totalDots = heroCandidates.size,
                        activeDot = heroIndex.coerceIn(0, heroCandidates.lastIndex),
                        scrollOffset = scrollOffset,
                        topPadding = contentPadding.calculateTopPadding() + 98.dp,
                        onSelectDot = { heroIndex = it },
                        onPlay = { onPlayDirect(featured) },
                        onMoreInfo = { onOpen(featured) }
                    )
                }
            }

            if (loadFailed) {
                item(key = "error") {
                    ErrorStateCard(
                        message = "Check your internet connection and try again.",
                        onRetry = { reloadNonce++ },
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            } else if (!loaded) {
                item(key = "skel1") { SkeletonPosterRow(150.dp) }
                item(key = "skel2") { SkeletonPosterRow(130.dp) }
                item(key = "skel3") { SkeletonPosterRow(160.dp) }
            } else {
                // Continue Watching (real Store history only)
                if (history.isNotEmpty() && selectedCategory == HomeCategory.FOR_YOU) {
                    item(key = "continue_watching") {
                        Column {
                            SectionHeader("Continue watching")
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = history.take(12),
                                    key = { "cw_${it.type}_${it.id}" }
                                ) { entry ->
                                    ContinueWatchingCard(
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

                when (selectedCategory) {
                    HomeCategory.FOR_YOU -> {
                        item(key = "trending") { MediaRow("Trending now", trending, onOpen, sharedKeyPrefix = "trend") }
                        item(key = "top10") { TopTenRow("Top 10 today", trending, onOpen) }
                        item(key = "pop_movies") { MediaRow("Popular movies", popularMovies, onOpen, sharedKeyPrefix = "pm") }
                        item(key = "pop_tv") { MediaRow("Popular TV shows", popularTv, onOpen, sharedKeyPrefix = "ptv") }
                        item(key = "genres") {
                            GenreStrip(
                                movieGenres = movieGenres,
                                tvGenres = tvGenres,
                                onOpenGenre = onOpenGenre
                            )
                        }
                        item(key = "now_playing") { MediaRow("Now playing", nowPlaying, onOpen, sharedKeyPrefix = "np") }
                        item(key = "upcoming") { MediaRow("Upcoming releases", upcoming, onOpen, sharedKeyPrefix = "up") }
                        item(key = "anime_row") { MediaRow("Anime series", animeSeries, onOpen, sharedKeyPrefix = "an") }
                    }

                    HomeCategory.MOVIES -> {
                        item(key = "m_top10") { TopTenRow("Top 10 movies", popularMovies, onOpen) }
                        item(key = "m_now") { MediaRow("Now playing in theaters", nowPlaying, onOpen, sharedKeyPrefix = "mnp") }
                        item(key = "m_top") { MediaRow("Top rated films", topMovies, onOpen, sharedKeyPrefix = "mtm") }
                        item(key = "m_up") { MediaRow("Upcoming releases", upcoming, onOpen, sharedKeyPrefix = "mup") }
                        item(key = "m_genres") {
                            Column {
                                SectionHeader("Film genres")
                                GenreChips("movie", movieGenres, onOpenGenre)
                            }
                        }
                    }

                    HomeCategory.TV -> {
                        item(key = "t_top10") { TopTenRow("Top 10 series", popularTv, onOpen) }
                        item(key = "t_top") { MediaRow("Critically acclaimed", topTv, onOpen, sharedKeyPrefix = "ttv") }
                        item(key = "t_pop") { MediaRow("Popular TV shows", popularTv, onOpen, sharedKeyPrefix = "tptv") }
                        item(key = "t_genres") {
                            Column {
                                SectionHeader("Series genres")
                                GenreChips("tv", tvGenres, onOpenGenre)
                            }
                        }
                    }

                    HomeCategory.ANIME -> {
                        item(key = "a_top10") { TopTenRow("Top 10 anime", animeSeries, onOpen) }
                        item(key = "a_series") { MediaRow("Popular anime series", animeSeries, onOpen, sharedKeyPrefix = "aser") }
                        item(key = "a_movies") { MediaRow("Anime films", animeMovies, onOpen, sharedKeyPrefix = "amov") }
                    }
                }
            }
        }

        // Floating Top Chrome (Logo + Search + Profile + Category Pills)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (topBarElevated) c.glassProminent
                    else Color.Transparent
                )
                .background(
                    if (!topBarElevated) {
                        Brush.verticalGradient(listOf(c.ink.copy(alpha = 0.82f), Color.Transparent))
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                )
                .padding(top = contentPadding.calculateTopPadding() + 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MovieboxLogo(size = 30)
                    Text(
                        text = "Moviebox",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = c.paper
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassSurface(
                        level = GlassLevel.SUBTLE,
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search",
                                tint = c.paper,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    GlassSurface(
                        level = GlassLevel.SUBTLE,
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = onOpenProfile,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Profile",
                                tint = c.cyan,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HomeCategory.entries) { category ->
                    val selected = category == selectedCategory
                    val bg by animateColorAsState(
                        targetValue = if (selected) c.cyan else c.glassSubtle,
                        animationSpec = tween(200),
                        label = "cat_bg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) c.cyanInk else c.dim,
                        animationSpec = tween(200),
                        label = "cat_fg"
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(bg)
                            .border(
                                width = 1.dp,
                                color = if (selected) c.cyan else c.lineSoft,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = fg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSection(
    item: MediaItem,
    totalDots: Int,
    activeDot: Int,
    scrollOffset: Int,
    topPadding: androidx.compose.ui.unit.Dp,
    onSelectDot: (Int) -> Unit,
    onPlay: () -> Unit,
    onMoreInfo: () -> Unit
) {
    val context = LocalContext.current
    val c = MovieboxTheme.colors
    var inWatchlist by remember(item.type, item.id) {
        mutableStateOf(Store.isFavorite(context, item.type, item.id))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(500.dp)
    ) {
        AnimatedContent(
            targetState = item,
            transitionSpec = {
                fadeIn(tween(420, easing = EaseOutExpo)) togetherWith fadeOut(tween(280))
            },
            label = "hero_crossfade"
        ) { target ->
            AsyncImage(
                model = target.backdropPath?.let { Tmdb.IMG_ORIGINAL + it }
                    ?: target.posterPath?.let { Tmdb.IMG + it },
                contentDescription = target.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = scrollOffset * 0.28f
                    }
            )
        }

        ScrimBottom()

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(top = topPadding, start = 16.dp, end = 16.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val meta = buildList {
                add(if (item.type == "tv") "SERIES" else "FILM")
                item.year?.let { add(it) }
                if (item.voteAverage > 0) add("★ %.1f".format(item.voteAverage))
            }.joinToString("  ·  ")

            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = c.cyan
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold,
                color = c.paper,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.overview.isNotBlank()) {
                Text(
                    text = item.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.dim,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.cyan,
                        contentColor = c.cyanInk
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = {
                        inWatchlist = Store.toggleFavorite(context, item.type, item.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.glassProminent,
                        contentColor = if (inWatchlist) c.cyan else c.paper
                    ),
                    border = BorderStroke(1.dp, if (inWatchlist) c.cyan else c.line),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(46.dp)
                ) {
                    Icon(
                        imageVector = if (inWatchlist) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = "Watchlist",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (inWatchlist) "Saved" else "Watchlist",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                GlassSurface(
                    level = GlassLevel.PROMINENT,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    IconButton(
                        onClick = onMoreInfo,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "More info",
                            tint = c.paper
                        )
                    }
                }
            }

            if (totalDots > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalDots) { idx ->
                        val active = idx == activeDot
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(4.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) c.cyan else c.line)
                                .clickable { onSelectDot(idx) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreStrip(
    movieGenres: List<Pair<Int, String>>,
    tvGenres: List<Pair<Int, String>>,
    onOpenGenre: (type: String, id: Int, name: String) -> Unit
) {
    if (movieGenres.isEmpty() && tvGenres.isEmpty()) return
    Column {
        SectionHeader("Browse by genre")
        GenreChips("movie", movieGenres, onOpenGenre)
        Spacer(Modifier.height(6.dp))
        GenreChips("tv", tvGenres, onOpenGenre)
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
fun GenreChips(
    type: String,
    genres: List<Pair<Int, String>>,
    onOpenGenre: (String, Int, String) -> Unit
) {
    if (genres.isEmpty()) return
    val c = MovieboxTheme.colors
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(genres, key = { "${type}_${it.first}" }) { (id, name) ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(c.surfaceHigh)
                    .border(1.dp, c.lineSoft, RoundedCornerShape(999.dp))
                    .clickable { onOpenGenre(type, id, name) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (type == "movie") c.paper else c.dim,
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
    val c = MovieboxTheme.colors
    var results by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(true) }
    var exhausted by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun load(p: Int) {
        scope.launch {
            loading = true
            val batch = runCatching { Tmdb.discover(type, genreId, p) }.getOrDefault(emptyList())
            if (batch.isEmpty()) {
                exhausted = true
            } else {
                results = if (p == 1) batch else (results + batch).distinctBy { "${it.type}:${it.id}" }
                page = p
            }
            loading = false
        }
    }

    LaunchedEffect(type, genreId) { load(1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassSurface(level = GlassLevel.SUBTLE, shape = CircleShape) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = c.paper
                    )
                }
            }
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.paper
                )
                Text(
                    text = if (type == "tv") "SERIES" else "FILMS",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.cyan
                )
            }
        }

        if (loading && results.isEmpty()) {
            LoadingBox(Modifier.fillMaxSize())
        } else if (results.isEmpty()) {
            MessageBox("Nothing found in this genre.", Modifier.fillMaxSize())
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    PosterGrid(results, onClick = onOpen)
                }
                if (!exhausted) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.surfaceHigh)
                                .border(1.dp, c.lineSoft, RoundedCornerShape(12.dp))
                                .clickable(enabled = !loading) { load(page + 1) }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (loading) "Loading…" else "Load more",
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
