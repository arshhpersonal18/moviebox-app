package com.arshhispro.moviebox.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.arshhispro.moviebox.data.HistoryEntry
import com.arshhispro.moviebox.data.MediaItem
import com.arshhispro.moviebox.data.Store
import com.arshhispro.moviebox.data.Tmdb

@Composable
fun FavoritesScreen(
    contentPadding: PaddingValues,
    onOpen: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    var favorites by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var history by remember { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var version by remember { mutableStateOf(0) }

    LaunchedEffect(version) {
        favorites = Store.favoriteKeys(context).mapNotNull { key ->
            val parts = key.split(":")
            val type = parts.getOrNull(0) ?: return@mapNotNull null
            val id = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            runCatching {
                val d = Tmdb.details(type, id)
                d.item.copy(type = type)
            }.getOrNull()
        }
        history = Store.history(context)
    }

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
                    "Saved",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "Your favourites, kept on this device.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Palette.Muted
                )
            }
        }

        if (favorites.isEmpty() && history.isEmpty()) {
            item {
                MessageBox(
                    "Nothing saved yet.\nTap the heart on any title.",
                    Modifier.padding(top = 120.dp)
                )
            }
        }

        if (favorites.isNotEmpty()) {
            item { SectionHeader("Favourites") }
            item {
                PosterGrid(
                    favorites,
                    onClick = { item -> onOpen(item) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        if (history.isNotEmpty()) {
            item { SectionHeader("Recently played") }
            items(history.size) { i ->
                val e = history[i]
                HistoryRow(e) {
                    onOpen(
                        MediaItem(
                            id = e.id,
                            type = e.type,
                            title = e.title,
                            overview = "",
                            posterPath = e.posterPath,
                            backdropPath = null,
                            voteAverage = 0.0,
                            date = null,
                            genreIds = emptyList()
                        )
                    )
                }
            }
        }
    }
}
