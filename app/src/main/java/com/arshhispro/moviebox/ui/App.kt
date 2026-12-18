@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.arshhispro.moviebox.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arshhispro.moviebox.data.Store

sealed class Screen(val key: String) {
    data object Home : Screen("home")
    data object Discover : Screen("discover")
    data object Library : Screen("library")
    data object Profile : Screen("profile")
    data object Search : Screen("search")
    data class Genre(val type: String, val genreId: Int, val name: String) :
        Screen("genre:$type:$genreId")

    data class Detail(val type: String, val id: Int) : Screen("detail:$type:$id")
    data class Player(
        val type: String,
        val id: Int,
        val title: String,
        val posterPath: String? = null,
        val backdropPath: String? = null,
        val season: Int = 1,
        val episode: Int = 1,
        val episodeName: String? = null
    ) : Screen("player:$type:$id:$season:$episode")
}

private data class NavTab(
    val screen: Screen,
    val label: String,
    val iconOn: ImageVector,
    val iconOff: ImageVector
)

private val primaryTabs = listOf(
    NavTab(Screen.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavTab(Screen.Discover, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    NavTab(Screen.Library, "Library", Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks),
    NavTab(Screen.Profile, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
)

@Composable
fun MovieboxApp(
    deepLink: Pair<String, Int>? = null,
    onDeepLinkConsumed: () -> Unit = {},
    themeMode: ThemeMode = ThemeMode.DARK,
    onThemeModeChange: (ThemeMode) -> Unit = {}
) {
    val context = LocalContext.current
    val c = MovieboxTheme.colors
    val stateHolder = rememberSaveableStateHolder()
    val backstack = remember { mutableStateListOf<Screen>(Screen.Home) }
    var activeTab by remember { mutableStateOf<Screen>(Screen.Home) }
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
        activeTab = screen
        backstack.clear()
        backstack.add(screen)
    }

    val isRootTab = backstack.size == 1 && primaryTabs.any { it.screen.key == current.key }
    val showBottomBar = isRootTab && current !is Screen.Player

    BackHandler(enabled = backstack.size > 1) { pop() }

    val statusPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentPadding = PaddingValues(
        top = statusPad,
        bottom = navPad + if (showBottomBar) 88.dp else 16.dp
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.ink)
    ) {
        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                AnimatedContent(
                    targetState = current,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(220, easing = EaseOutExpo)) +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(220, easing = EaseOutExpo)))
                            .togetherWith(fadeOut(animationSpec = tween(160)))
                    },
                    label = "screen_transition"
                ) { screen ->
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                        stateHolder.SaveableStateProvider(screen.key) {
                            when (screen) {
                                is Screen.Home -> HomeScreen(
                                    contentPadding = contentPadding,
                                    onOpen = { item -> push(Screen.Detail(item.type, item.id)) },
                                    onOpenGenre = { type, id, name -> push(Screen.Genre(type, id, name)) },
                                    onOpenSearch = { push(Screen.Search) },
                                    onOpenProfile = { switchTab(Screen.Profile) },
                                    onPlayDirect = { item ->
                                        push(
                                            Screen.Player(
                                                type = item.type,
                                                id = item.id,
                                                title = item.title,
                                                posterPath = item.posterPath,
                                                backdropPath = item.backdropPath
                                            )
                                        )
                                    }
                                )

                                is Screen.Discover -> DiscoverScreen(
                                    contentPadding = contentPadding,
                                    onOpen = { item -> push(Screen.Detail(item.type, item.id)) }
                                )

                                is Screen.Library -> LibraryScreen(
                                    contentPadding = contentPadding,
                                    onOpen = { item -> push(Screen.Detail(item.type, item.id)) },
                                    onExploreDiscover = { switchTab(Screen.Discover) }
                                )

                                is Screen.Profile -> ProfileScreen(
                                    contentPadding = contentPadding,
                                    themeMode = themeMode,
                                    onThemeModeChange = onThemeModeChange
                                )

                                is Screen.Search -> SearchScreen(
                                    contentPadding = PaddingValues(top = statusPad, bottom = navPad + 24.dp),
                                    onBack = { pop() },
                                    onOpen = { item -> push(Screen.Detail(item.type, item.id)) },
                                    onOpenGenre = { type, id, name -> push(Screen.Genre(type, id, name)) }
                                )

                                is Screen.Genre -> GenreScreen(
                                    type = screen.type,
                                    genreId = screen.genreId,
                                    name = screen.name,
                                    contentPadding = PaddingValues(top = statusPad, bottom = navPad + 24.dp),
                                    onBack = { pop() },
                                    onOpen = { item -> push(Screen.Detail(item.type, item.id)) }
                                )

                                is Screen.Detail -> DetailScreen(
                                    type = screen.type,
                                    id = screen.id,
                                    contentPadding = PaddingValues(top = statusPad, bottom = navPad + 24.dp),
                                    onBack = { pop() },
                                    onOpenSimilar = { item -> push(Screen.Detail(item.type, item.id)) },
                                    onPlay = { title, posterPath, backdropPath, season, episode, epName ->
                                        push(
                                            Screen.Player(
                                                type = screen.type,
                                                id = screen.id,
                                                title = title,
                                                posterPath = posterPath,
                                                backdropPath = backdropPath,
                                                season = season,
                                                episode = episode,
                                                episodeName = epName
                                            )
                                        )
                                    }
                                )

                                is Screen.Player -> PlayerScreen(
                                    type = screen.type,
                                    id = screen.id,
                                    title = screen.title,
                                    posterPath = screen.posterPath,
                                    backdropPath = screen.backdropPath,
                                    initialSeason = screen.season,
                                    initialEpisode = screen.episode,
                                    initialEpisodeName = screen.episodeName,
                                    onBack = { pop() },
                                    onRemember = { t, id, title, poster, backdrop, s, e, epName ->
                                        Store.addHistory(
                                            ctx = context,
                                            type = t,
                                            id = id,
                                            title = title,
                                            posterPath = poster,
                                            backdropPath = backdrop,
                                            seasonNumber = s,
                                            episodeNumber = e,
                                            episodeName = epName
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showBottomBar) {
            FloatingGlassNavBar(
                tabs = primaryTabs,
                selectedKey = activeTab.key,
                onSelect = { tab -> switchTab(tab.screen) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp)
                    .padding(bottom = navPad + 12.dp)
            )
        }
    }
}

@Composable
private fun FloatingGlassNavBar(
    tabs: List<NavTab>,
    selectedKey: String,
    onSelect: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MovieboxTheme.colors
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        level = GlassLevel.PROMINENT,
        shape = RoundedCornerShape(28.dp),
        elevation = 16.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = tab.screen.key == selectedKey
                val bgColor by animateColorAsState(
                    targetValue = if (selected) c.cyan.copy(alpha = 0.14f) else Color.Transparent,
                    animationSpec = tween(220, easing = EaseOutExpo),
                    label = "tab_bg"
                )
                val tint by animateColorAsState(
                    targetValue = if (selected) c.cyan else c.muted,
                    animationSpec = tween(180),
                    label = "tab_tint"
                )
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1f else 0.94f,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                    label = "tab_scale"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(bgColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(tab) }
                        )
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (selected) tab.iconOn else tab.iconOff,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                    )
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
