package com.arshhispro.moviebox.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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
    onPlay: (title: String, posterPath: String?, season: Int, episode: Int) -> Unit
) {
    val context = LocalContext.current
    var details by remember { mutableStateOf<MediaDetails?>(null) }
    var failed by remember { mutableStateOf(false) }
    var favorite by remember { mutableStateOf(Store.isFavorite(context, type, id)) }

    var selectedSeason by remember { mutableIntStateOf(1) }
    var episodes by remember { mutableStateOf<List<Episode>>(emptyList()) }
    var episodesLoading by remember { mutableStateOf(false) }

    LaunchedEffect(type, id) {
        details = runCatching { Tmdb.details(type, id) }.getOrNull()
        failed = details == null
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
            if (failed) {
                Text(
                    "Couldn't load this title.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Palette.Muted
                )
            } else {
                androidx.compose.material3.CircularProgressIndicator(color = Palette.Cyan)
            }
        }
        return
    }
    val item = d.item
    val title = item.title

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            bottom = contentPadding.calculateBottomPadding() + 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Backdrop header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
            ) {
                AsyncImage(
                    model = item.backdropPath?.let { Tmdb.IMG_ORIGINAL + it }
                        ?: item.posterPath?.let { Tmdb.IMG + it },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                ScrimBottom()
                Text(
                    text = "← Back",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .background(Color(0x99000000), RoundedCornerShape(999.dp))
                        .clickable(onClick = onBack)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
                if (failed) {
                    Text(
                        "Couldn't load this title.",
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }

        // Title block
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val meta = buildList {
                    item.year?.let { add(it) }
                    if (d.runtime != null) add("${d.runtime} min")
                    if (item.voteAverage > 0) add("★ %.1f".format(item.voteAverage))
                    add(if (type == "tv") "SERIES" else "FILM")
                }.joinToString("  ·  ")
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.Muted
                )
                if (d.genres.isNotEmpty()) {
                    Text(
                        text = d.genres.joinToString("  ·  "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                d.tagline?.let {
                    Text(
                        text = "“$it”",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Palette.Cyan,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        // Actions
        item {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Palette.Cyan)
                        .clickable { onPlay(title, item.posterPath, selectedSeason, 1) }
                        .padding(horizontal = 26.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Palette.Ink
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (type == "tv" && episodes.isNotEmpty())
                            "S$selectedSeason · E1"
                        else "Play",
                        style = MaterialTheme.typography.labelLarge,
                        color = Palette.Ink
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Palette.SurfaceHigh)
                        .clickable {
                            favorite = Store.toggleFavorite(context, type, id)
                        }
                        .padding(horizontal = 20.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favourite",
                        tint = if (favorite) Palette.Cyan else Palette.Paper
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (favorite) "Saved" else "Save",
                        style = MaterialTheme.typography.labelLarge,
                        color = Palette.Paper
                    )
                }
            }
        }

        // Overview
        if (d.item.overview.isNotBlank()) {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        "Story",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        d.item.overview,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Palette.Muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        // Cast
        if (d.cast.isNotEmpty()) {
            item {
                Column {
                    SectionHeader("Cast")
                    androidx.compose.foundation.lazy.LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(d.cast.size) { i ->
                            val c = d.cast[i]
                            Column(
                                modifier = Modifier.width(96.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(84.dp)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Palette.SurfaceHigh)
                                ) {
                                    AsyncImage(
                                        model = c.profilePath?.let { Tmdb.IMG_W185 + it },
                                        contentDescription = c.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    c.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                                if (c.character.isNotBlank()) {
                                    Text(
                                        c.character,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Palette.Muted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Seasons + episodes (TV)
        if (type == "tv" && d.seasons.isNotEmpty()) {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        "Episodes",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    ) {
                        d.seasons.forEach { season ->
                            val selected = season.number == selectedSeason
                            Text(
                                text = "S${season.number}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Palette.Ink else Palette.Muted,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) Palette.Cyan else Palette.SurfaceHigh)
                                    .clickable { selectedSeason = season.number }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            if (episodesLoading) {
                item { LoadingBox(Modifier.height(160.dp)) }
            } else {
                items(episodes.size, key = { "${selectedSeason}_${episodes[it].number}" }) { i ->
                    val e = episodes[i]
                    EpisodeRow(
                        episode = e,
                        onClick = { onPlay(title, item.posterPath, selectedSeason, e.number) }
                    )
                }
            }
        }

        // Similar
        if (d.similar.isNotEmpty()) {
            item {
                MediaRow("More like this", d.similar, onOpenSimilar)
            }
        }
    }
}

@Composable
private fun EpisodeRow(episode: Episode, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Palette.Surface)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(110.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(Palette.SurfaceHigh)
        ) {
            AsyncImage(
                model = episode.stillPath?.let { Tmdb.IMG + it },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x33000000)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "${episode.number}. ${episode.name}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
            Text(
                text = episode.overview.ifBlank { "No synopsis." },
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.Muted,
                maxLines = 2
            )
        }
        Text(
            text = "▶",
            color = Palette.Cyan,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
