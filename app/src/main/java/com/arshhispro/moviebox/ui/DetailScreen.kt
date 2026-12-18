package com.arshhispro.moviebox.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.arshhispro.moviebox.data.CastMember
import com.arshhispro.moviebox.data.Episode
import com.arshhispro.moviebox.data.MediaDetails
import com.arshhispro.moviebox.data.MediaItem
import com.arshhispro.moviebox.data.Store
import com.arshhispro.moviebox.data.Tmdb

@Composable
fun DetailScreen(
    type: String,
    id: Int,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenSimilar: (MediaItem) -> Unit,
    onPlay: (
        title: String,
        posterPath: String?,
        backdropPath: String?,
        season: Int,
        episode: Int,
        episodeName: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val c = MovieboxTheme.colors
    var details by remember { mutableStateOf<MediaDetails?>(null) }
    var failed by remember { mutableStateOf(false) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var favorite by remember { mutableStateOf(Store.isFavorite(context, type, id)) }

    var selectedSeason by remember { mutableIntStateOf(1) }
    var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
    var episodesLoading by remember { mutableStateOf(false) }

    LaunchedEffect(type, id, retryNonce) {
        failed = false
        details = runCatching { Tmdb.details(type, id) }.getOrNull()
        failed = details == null
        details?.seasons?.firstOrNull()?.let { first ->
            if (selectedSeason < first.number) selectedSeason = first.number
        }
    }

    LaunchedEffect(type, id, selectedSeason, details) {
        if (type != "tv" || details == null) return@LaunchedEffect
        episodesLoading = true
        episodes = runCatching { Tmdb.seasonEpisodes(id, selectedSeason) }.getOrDefault(emptyList())
        episodesLoading = false
    }

    val d = details
    if (d == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GlassSurface(
                level = GlassLevel.SUBTLE,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = contentPadding.calculateTopPadding() + 12.dp, start = 16.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = c.paper)
                }
            }
            if (failed) {
                ErrorStateCard(
                    message = "Couldn't load details for this title.",
                    onRetry = { retryNonce++ }
                )
            } else {
                CircularProgressIndicator(color = c.cyan)
            }
        }
        return
    }

    val item = d.item
    val title = item.title
    val firstEp = episodes.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Cinematic Backdrop Header
        item(key = "backdrop") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 11f)
            ) {
                AsyncImage(
                    model = item.backdropPath?.let { Tmdb.IMG_ORIGINAL + it }
                        ?: item.posterPath?.let { Tmdb.IMG + it },
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .sharedMediaElement("poster_${type}_${id}")
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to c.ink.copy(alpha = 0.55f),
                                0.35f to Color.Transparent,
                                1.0f to c.ink
                            )
                        )
                )
                GlassSurface(
                    level = GlassLevel.PROMINENT,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = contentPadding.calculateTopPadding() + 10.dp, start = 16.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = c.paper
                        )
                    }
                }
            }
        }

        // Floating Glass Title & Actions Panel
        item(key = "info_panel") {
            GlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                level = GlassLevel.PROMINENT,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val meta = buildList {
                        item.year?.let { add(it) }
                        if (d.runtime != null) add("${d.runtime} min")
                        if (item.voteAverage > 0) add("★ %.1f".format(item.voteAverage))
                        add(if (type == "tv") "SERIES" else "FILM")
                    }.joinToString("  ·  ")

                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = c.cyan
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = c.paper
                    )
                    if (!d.tagline.isNullOrBlank()) {
                        Text(
                            text = "“${d.tagline}”",
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = c.dim
                        )
                    }

                    if (d.genres.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            d.genres.take(4).forEach { g ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(c.surfaceHigh)
                                        .border(1.dp, c.lineSoft, RoundedCornerShape(999.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = g,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.dim
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onPlay(
                                    title,
                                    item.posterPath,
                                    item.backdropPath,
                                    selectedSeason,
                                    firstEp?.number ?: 1,
                                    firstEp?.name
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.cyan,
                                contentColor = c.cyanInk
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (type == "tv") "Play S$selectedSeason E${firstEp?.number ?: 1}" else "Play Film",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        val watchBorder by animateColorAsState(
                            targetValue = if (favorite) c.cyan else c.line,
                            animationSpec = tween(180),
                            label = "wl_border"
                        )
                        Button(
                            onClick = { favorite = Store.toggleFavorite(context, type, id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.surfaceHigh,
                                contentColor = if (favorite) c.cyan else c.paper
                            ),
                            border = BorderStroke(1.dp, watchBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = if (favorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Watchlist"
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (favorite) "Saved" else "Watchlist",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (item.overview.isNotBlank()) {
                        Text(
                            text = item.overview,
                            style = MaterialTheme.typography.bodyLarge,
                            color = c.dim,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        // TV Seasons & Episodes
        if (type == "tv" && d.seasons.isNotEmpty()) {
            item(key = "seasons_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader("Episodes")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(d.seasons, key = { it.number }) { season ->
                            val selected = season.number == selectedSeason
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) c.cyan else c.surfaceHigh)
                                    .border(1.dp, if (selected) c.cyan else c.lineSoft, RoundedCornerShape(999.dp))
                                    .clickable { selectedSeason = season.number }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = season.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) c.cyanInk else c.dim
                                )
                            }
                        }
                    }
                }
            }

            if (episodesLoading) {
                item(key = "ep_loading") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.cyan, modifier = Modifier.size(26.dp))
                    }
                }
            } else {
                items(episodes, key = { "ep_${selectedSeason}_${it.number}" }) { ep ->
                    EpisodeRow(
                        episode = ep,
                        onClick = {
                            onPlay(
                                title,
                                item.posterPath,
                                item.backdropPath,
                                selectedSeason,
                                ep.number,
                                ep.name
                            )
                        }
                    )
                }
            }
        }

        // Cast
        if (d.cast.isNotEmpty()) {
            item(key = "cast") {
                Column {
                    SectionHeader("Cast")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(d.cast, key = { "${it.name}_${it.character}" }) { member ->
                            CastCard(member)
                        }
                    }
                }
            }
        }

        // Similar & Recommended
        if (d.similar.isNotEmpty()) {
            item(key = "similar") {
                MediaRow(
                    title = "More like this",
                    items = d.similar,
                    onClick = onOpenSimilar,
                    sharedKeyPrefix = "sim_${id}"
                )
            }
        }
    }
}

@Composable
private fun EpisodeRow(
    episode: Episode,
    onClick: () -> Unit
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
            .pressScale(onClick = onClick)
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(118.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(9.dp))
                .background(c.surfaceHigh),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = episode.stillPath?.let { Tmdb.IMG + it },
                contentDescription = episode.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(0xA607080A)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play episode",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "${episode.number}. ${episode.name}",
                style = MaterialTheme.typography.titleMedium,
                color = c.paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!episode.airDate.isNullOrBlank()) {
                Text(
                    text = episode.airDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.cyan
                )
            }
            if (episode.overview.isNotBlank()) {
                Text(
                    text = episode.overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CastCard(member: CastMember) {
    val c = MovieboxTheme.colors
    Column(
        modifier = Modifier.width(86.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(c.surfaceHigh)
                .border(1.dp, c.lineSoft, CircleShape)
        ) {
            AsyncImage(
                model = member.profilePath?.let { Tmdb.IMG_W185 + it },
                contentDescription = member.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = member.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = c.paper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (member.character.isNotBlank()) {
            Text(
                text = member.character,
                style = MaterialTheme.typography.labelSmall,
                color = c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
