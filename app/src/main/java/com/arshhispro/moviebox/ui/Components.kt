@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.arshhispro.moviebox.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.arshhispro.moviebox.data.HistoryEntry
import com.arshhispro.moviebox.data.MediaItem
import com.arshhispro.moviebox.data.Tmdb

val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

val EaseOutExpo = CubicBezierEasing(0.2f, 0f, 0f, 1f)

enum class GlassLevel {
    SUBTLE,
    PROMINENT,
    AMBIENT
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    level: GlassLevel = GlassLevel.SUBTLE,
    shape: Shape = RoundedCornerShape(16.dp),
    borderColor: Color? = null,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val c = MovieboxTheme.colors
    val fill = when (level) {
        GlassLevel.SUBTLE -> c.glassSubtle
        GlassLevel.PROMINENT -> c.glassProminent
        GlassLevel.AMBIENT -> c.glassAmbient
    }
    val stroke = borderColor ?: when (level) {
        GlassLevel.SUBTLE -> c.lineSoft
        GlassLevel.PROMINENT -> c.line
        GlassLevel.AMBIENT -> c.lineSoft
    }
    val highlight = if (c.isDark) Color(0x14FFFFFF) else Color(0x40FFFFFF)

    Box(
        modifier = modifier
            .then(if (elevation > 0.dp) Modifier.shadow(elevation, shape, clip = false) else Modifier)
            .clip(shape)
            .background(fill)
            .background(
                Brush.verticalGradient(
                    colors = listOf(highlight, Color.Transparent),
                    endY = 80f
                )
            )
            .border(BorderStroke(1.dp, stroke), shape),
        content = content
    )
}

fun Modifier.pressScale(
    enabled: Boolean = true,
    targetScale: Float = 0.96f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) targetScale else 1f,
        animationSpec = tween(durationMillis = 150, easing = EaseOutExpo),
        label = "press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

fun Modifier.sharedMediaElement(key: String): Modifier = composed {
    val sharedScope = LocalSharedTransitionScope.current
    val visScope = LocalAnimatedVisibilityScope.current
    if (sharedScope != null && visScope != null) {
        with(sharedScope) {
            this@composed.sharedElement(
                state = rememberSharedContentState(key = key),
                animatedVisibilityScope = visScope
            )
        }
    } else {
        this
    }
}

@Composable
fun MovieboxLogo(modifier: Modifier = Modifier, size: Int = 36) {
    val c = MovieboxTheme.colors
    Canvas(modifier = modifier.size(size.dp)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = this.size.minDimension * 0.068f

        val hex = Path().apply {
            moveTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.86f, h * 0.29f)
            lineTo(w * 0.86f, h * 0.71f)
            lineTo(w * 0.50f, h * 0.90f)
            lineTo(w * 0.14f, h * 0.71f)
            lineTo(w * 0.14f, h * 0.29f)
            close()
        }
        drawPath(
            path = hex,
            color = c.cyan,
            style = Stroke(width = stroke, join = StrokeJoin.Round)
        )

        val mPath = Path().apply {
            moveTo(w * 0.29f, h * 0.66f)
            lineTo(w * 0.29f, h * 0.37f)
            lineTo(w * 0.50f, h * 0.56f)
            lineTo(w * 0.71f, h * 0.37f)
            lineTo(w * 0.71f, h * 0.66f)
        }
        drawPath(
            path = mPath,
            color = c.paper,
            style = Stroke(
                width = stroke * 1.2f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        val diamond = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.57f, h * 0.32f)
            lineTo(w * 0.50f, h * 0.40f)
            lineTo(w * 0.43f, h * 0.32f)
            close()
        }
        drawPath(path = diamond, color = c.cyan)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = MovieboxTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = c.paper
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = c.cyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun PosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Int = 124,
    sharedKeyPrefix: String = "poster"
) {
    val c = MovieboxTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .width(width.dp)
            .pressScale(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .sharedMediaElement("${sharedKeyPrefix}_${item.type}_${item.id}")
                .clip(shape)
                .background(c.surfaceHigh)
                .border(1.dp, c.lineSoft, shape)
        ) {
            AsyncImage(
                model = item.posterPath?.let { Tmdb.IMG + it },
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (item.voteAverage >= 7.0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(c.glassProminent)
                        .border(1.dp, c.lineSoft, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "%.1f".format(item.voteAverage),
                        color = c.cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = c.paper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = listOfNotNull(
                item.year,
                if (item.type == "tv") "Series" else "Film"
            ).joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = c.muted,
            maxLines = 1
        )
    }
}

@Composable
fun TopTenPosterCard(
    rank: Int,
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MovieboxTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .width(156.dp)
            .pressScale(onClick = onClick),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = rank.toString(),
            fontSize = 54.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-3).sp,
            color = if (rank <= 3) c.cyan else c.dim.copy(alpha = 0.55f),
            modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(2f / 3f)
                .sharedMediaElement("top10_${item.type}_${item.id}")
                .clip(shape)
                .background(c.surfaceHigh)
                .border(1.dp, c.lineSoft, shape)
        ) {
            AsyncImage(
                model = item.posterPath?.let { Tmdb.IMG + it },
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun ContinueWatchingCard(
    entry: HistoryEntry,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MovieboxTheme.colors
    val shape = RoundedCornerShape(14.dp)
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .width(236.dp)
            .pressScale(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .background(c.surfaceHigh)
                .border(1.dp, c.lineSoft, shape)
        ) {
            val imageUrl = entry.backdropPath?.let { Tmdb.IMG_W780 + it }
                ?: entry.posterPath?.let { Tmdb.IMG + it }
            AsyncImage(
                model = imageUrl,
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xB807080A))
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xB807080A))
                    .border(1.dp, Color(0x40FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Open",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0x9907080A))
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Options",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = c.surfaceHigh
                ) {
                    DropdownMenuItem(
                        text = { Text("Remove from history", color = c.paper) },
                        onClick = {
                            menuExpanded = false
                            onRemove()
                        }
                    )
                }
            }

            val badgeText = when {
                entry.type == "tv" && entry.seasonNumber != null && entry.episodeNumber != null ->
                    "S${entry.seasonNumber} · E${entry.episodeNumber}"
                entry.type == "tv" -> "SERIES"
                else -> "FILM"
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xB807080A))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.cyan
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = entry.title,
            style = MaterialTheme.typography.titleMedium,
            color = c.paper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!entry.episodeName.isNullOrBlank()) {
            Text(
                text = entry.episodeName,
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MediaRow(
    title: String,
    items: List<MediaItem>,
    onClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    sharedKeyPrefix: String = "row",
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    if (items.isEmpty()) return
    Column(modifier = modifier) {
        SectionHeader(title = title, actionLabel = actionLabel, onAction = onAction)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(items, key = { index, it -> "${sharedKeyPrefix}_${index}_${it.type}_${it.id}" }) { _, item ->
                PosterCard(
                    item = item,
                    onClick = { onClick(item) },
                    sharedKeyPrefix = sharedKeyPrefix
                )
            }
        }
    }
}

@Composable
fun TopTenRow(
    title: String,
    items: List<MediaItem>,
    onClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val top = items.take(10)
    if (top.isEmpty()) return
    Column(modifier = modifier) {
        SectionHeader(title)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(top, key = { idx, it -> "top10_${idx}_${it.type}_${it.id}" }) { idx, item ->
                TopTenPosterCard(
                    rank = idx + 1,
                    item = item,
                    onClick = { onClick(item) }
                )
            }
        }
    }
}

@Composable
fun PosterGrid(
    items: List<MediaItem>,
    onClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    sharedKeyPrefix: String = "grid",
    minColumnWidth: Dp = 108.dp
) {
    if (items.isEmpty()) return
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val spacing = 12.dp
        val columns = maxOf(2, ((maxWidth + spacing) / (minColumnWidth + spacing)).toInt())
        val rows = items.chunked(columns)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing)
                ) {
                    rowItems.forEach { item ->
                        PosterCard(
                            item = item,
                            onClick = { onClick(item) },
                            modifier = Modifier.weight(1f),
                            sharedKeyPrefix = sharedKeyPrefix
                        )
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    val c = MovieboxTheme.colors
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skeleton_alpha"
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(c.surfaceHigh.copy(alpha = alpha))
    )
}

@Composable
fun SkeletonPosterRow(titleWidth: Dp = 140.dp) {
    Column(Modifier.padding(vertical = 8.dp)) {
        SkeletonBox(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .width(titleWidth)
                .height(20.dp),
            shape = RoundedCornerShape(6.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false
        ) {
            items(5) {
                Column(Modifier.width(124.dp)) {
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f)
                    )
                    Spacer(Modifier.height(7.dp))
                    SkeletonBox(
                        modifier = Modifier
                            .width(96.dp)
                            .height(14.dp),
                        shape = RoundedCornerShape(4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    val c = MovieboxTheme.colors
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = c.cyan, strokeWidth = 3.dp)
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val c = MovieboxTheme.colors
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        level = GlassLevel.SUBTLE,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(c.surfaceHigh)
                    .border(1.dp, c.lineSoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = c.cyan,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = c.paper,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = c.muted,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = c.cyan,
                        contentColor = c.cyanInk
                    ),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ErrorStateCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    EmptyStateCard(
        icon = Icons.Outlined.ErrorOutline,
        title = "Unable to load",
        subtitle = message,
        modifier = modifier,
        actionLabel = "Retry",
        onAction = onRetry
    )
}

@Composable
fun MessageBox(text: String, modifier: Modifier = Modifier) {
    val c = MovieboxTheme.colors
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = c.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(32.dp)
        )
    }
}

@Composable
fun HistoryRow(
    entry: HistoryEntry,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null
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
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(c.surfaceHigh)
        ) {
            AsyncImage(
                model = entry.posterPath?.let { Tmdb.IMG + it },
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                color = c.paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = buildList {
                add(if (entry.type == "tv") "SERIES" else "FILM")
                if (entry.seasonNumber != null && entry.episodeNumber != null) {
                    add("S${entry.seasonNumber} E${entry.episodeNumber}")
                }
            }.joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.labelSmall,
                color = c.cyan
            )
            if (!entry.episodeName.isNullOrBlank()) {
                Text(
                    text = entry.episodeName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Remove from history",
                    tint = c.muted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun ScrimBottom(modifier: Modifier = Modifier) {
    val c = MovieboxTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Transparent,
                    0.55f to c.ink.copy(alpha = 0.45f),
                    1.0f to c.ink
                )
            )
    )
}
