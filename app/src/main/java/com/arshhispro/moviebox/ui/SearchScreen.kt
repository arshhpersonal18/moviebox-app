package com.arshhispro.moviebox.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.arshhispro.moviebox.data.MediaItem
import com.arshhispro.moviebox.data.Store
import com.arshhispro.moviebox.data.Tmdb
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    contentPadding: PaddingValues,
    onOpen: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var recent by remember { mutableStateOf(Store.lastQueries(context)) }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(350)
        val found = runCatching { Tmdb.search(q) }.getOrDefault(emptyList())
        results = found.filter { it.posterPath != null }
        searching = false
        if (results.isNotEmpty()) {
            Store.addQuery(context, q)
            recent = Store.lastQueries(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Search films, series, people…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Palette.Muted) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = Palette.Muted)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Palette.Cyan,
                    unfocusedBorderColor = Palette.Line,
                    focusedContainerColor = Palette.Surface,
                    unfocusedContainerColor = Palette.Surface,
                    cursorColor = Palette.Cyan,
                    focusedTextColor = Palette.Paper,
                    unfocusedTextColor = Palette.Paper
                ),
                shape = RoundedCornerShape(14.dp)
            )
        }

        when {
            query.trim().length < 2 -> LazyColumn(
                contentPadding = PaddingValues(
                    bottom = contentPadding.calculateBottomPadding() + 24.dp
                )
            ) {
                if (recent.isNotEmpty()) {
                    item {
                        SectionHeader("Recent searches")
                    }
                    item {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recent.take(6).forEach { q ->
                                Text(
                                    text = q,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Palette.Muted,
                                    modifier = Modifier
                                        .background(Palette.SurfaceHigh, RoundedCornerShape(999.dp))
                                        .clickable { query = q }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
                item {
                    MessageBox(
                        "Type at least two characters.",
                        Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                    )
                }
            }

            searching && results.isEmpty() -> LoadingBox(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = contentPadding.calculateBottomPadding())
            )

            results.isEmpty() -> MessageBox(
                "Nothing found for “${query.trim()}”.",
                Modifier
                    .fillMaxSize()
                    .padding(bottom = contentPadding.calculateBottomPadding())
            )

            else -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        text = "${results.size} results",
                        style = MaterialTheme.typography.labelSmall,
                        color = Palette.Muted
                    )
                }
                item {
                    PosterGrid(results, onOpen)
                }
            }
        }
    }
}
