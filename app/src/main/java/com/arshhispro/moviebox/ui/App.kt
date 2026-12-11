package com.arshhispro.moviebox.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import com.arshhispro.moviebox.data.Store

sealed class Screen(val key: String) {
    data object Home : Screen("home")
    data object Search : Screen("search")
    data object Favorites : Screen("favorites")
    data object Settings : Screen("settings")
    data class Genre(val type: String, val genreId: Int, val name: String) :
        Screen("genre:$type:$genreId")

    data class Detail(val type: String, val id: Int) : Screen("detail:$type:$id")
    data class Player(
        val type: String,
        val id: Int,
        val title: String,
        val posterPath: String? = null,
        val season: Int = 1,
        val episode: Int = 1
    ) : Screen("player:$type:$id:$season:$episode")
}

private data class Tab(
    val screen: Screen,
    val label: String,
    val icon: ImageVector,
    val iconOff: ImageVector
)

private val tabs = listOf(
    Tab(Screen.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    Tab(Screen.Search, "Search", Icons.Filled.Search, Icons.Outlined.Search),
    Tab(Screen.Favorites, "Saved", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    Tab(Screen.Settings, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun MovieboxApp(
    deepLink: Pair<String, Int>? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val backstack = remember { mutableStateListOf<Screen>(Screen.Home) }
    val current = backstack.last()

    fun push(screen: Screen) {
        if (backstack.lastOrNull() != screen) backstack.add(screen)
    }

    LaunchedEffect(deepLink) {
        if (deepLink != null) {
            push(Screen.Detail(deepLink.first, deepLink.second))
            onDeepLinkConsumed()
        }
    }

    fun pop() {
        if (backstack.size > 1) backstack.removeAt(backstack.lastIndex)
    }

    fun switchTab(screen: Screen) {
        backstack.clear()
        backstack.add(screen)
    }

    val showBottomBar = current !is Screen.Player

    BackHandler(enabled = backstack.size > 1) { pop() }

    Scaffold(
        containerColor = Palette.Ink,
        bottomBar = {
            if (showBottomBar && backstack.size == 1) {
                NavigationBar(containerColor = Palette.Surface) {
                    tabs.forEach { tab ->
                        val selected = current.key == tab.screen.key
                        NavigationBarItem(
                            selected = selected,
                            onClick = { switchTab(tab.screen) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.icon else tab.iconOff,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Palette.Cyan,
                                selectedTextColor = Palette.Cyan,
                                unselectedIconColor = Palette.Muted,
                                unselectedTextColor = Palette.Muted,
                                indicatorColor = Palette.SurfaceHigh
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        val contentPadding = if (showBottomBar) padding else PaddingValues(0.dp)
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
            },
            label = "screen_transition"
        ) { screen ->
            when (screen) {
                is Screen.Home -> HomeScreen(
                contentPadding = contentPadding,
                onOpen = { item -> push(Screen.Detail(item.type, item.id)) },
                onOpenGenre = { type, id, name -> push(Screen.Genre(type, id, name)) }
            )

            is Screen.Search -> SearchScreen(
                contentPadding = contentPadding,
                onOpen = { item -> push(Screen.Detail(item.type, item.id)) }
            )

            is Screen.Favorites -> FavoritesScreen(
                contentPadding = contentPadding,
                onOpen = { item -> push(Screen.Detail(item.type, item.id)) }
            )

            is Screen.Settings -> SettingsScreen(contentPadding = contentPadding)

            is Screen.Genre -> GenreScreen(
                type = screen.type,
                genreId = screen.genreId,
                name = screen.name,
                contentPadding = contentPadding,
                onBack = { pop() },
                onOpen = { item -> push(Screen.Detail(item.type, item.id)) }
            )

            is Screen.Detail -> DetailScreen(
                type = screen.type,
                id = screen.id,
                contentPadding = contentPadding,
                onBack = { pop() },
                onOpenSimilar = { item -> push(Screen.Detail(item.type, item.id)) },
                onPlay = { title, posterPath, season, episode ->
                    push(Screen.Player(screen.type, screen.id, title, posterPath, season, episode))
                }
            )

            is Screen.Player -> PlayerScreen(
                type = screen.type,
                id = screen.id,
                title = screen.title,
                posterPath = screen.posterPath,
                initialSeason = screen.season,
                initialEpisode = screen.episode,
                onBack = { pop() },
                onRemember = { t, id, title, poster ->
                    Store.addHistory(context, t, id, title, poster)
                }
            )
            }
        }
    }
}
