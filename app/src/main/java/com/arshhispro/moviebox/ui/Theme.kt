package com.arshhispro.moviebox.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class ThemeMode(val key: String, val label: String, val subtitle: String) {
    DARK("dark", "Dark", "Cinematic #07080A"),
    LIGHT("light", "Light", "Warm editorial paper"),
    SYSTEM("system", "System", "Follow device setting");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

@Immutable
data class MovieboxColors(
    val isDark: Boolean,
    val ink: Color,
    val inkDeep: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val paper: Color,
    val dim: Color,
    val muted: Color,
    val cyan: Color,
    val cyanInk: Color,
    val glassSubtle: Color,
    val glassProminent: Color,
    val glassAmbient: Color,
    val line: Color,
    val lineSoft: Color,
    val danger: Color,
    val scrimStrong: Color,
    val scrimSoft: Color
)

val DarkMovieboxColors = MovieboxColors(
    isDark = true,
    ink = Color(0xFF07080A),
    inkDeep = Color(0xFF0B0D10),
    surface = Color(0xFF101216),
    surfaceHigh = Color(0xFF17191F),
    paper = Color(0xFFE8E9ED),
    dim = Color(0xFFB8BEC9),
    muted = Color(0xFF7A7E88),
    cyan = Color(0xFF00D2FF),
    cyanInk = Color(0xFF041018),
    glassSubtle = Color(0xCC101216),
    glassProminent = Color(0xEB14171D),
    glassAmbient = Color(0x9907080A),
    line = Color(0x24FFFFFF),
    lineSoft = Color(0x14FFFFFF),
    danger = Color(0xFFFF5C5C),
    scrimStrong = Color(0xF007080A),
    scrimSoft = Color(0x8807080A)
)

val LightMovieboxColors = MovieboxColors(
    isDark = false,
    ink = Color(0xFFF6F3EC),
    inkDeep = Color(0xFFECE7DC),
    surface = Color(0xFFE5DFD3),
    surfaceHigh = Color(0xFFDAD3C4),
    paper = Color(0xFF111318),
    dim = Color(0xFF3E4451),
    muted = Color(0xFF636A78),
    cyan = Color(0xFF0084AA),
    cyanInk = Color(0xFFFFFFFF),
    glassSubtle = Color(0xDCF6F3EC),
    glassProminent = Color(0xF0EDE7DC),
    glassAmbient = Color(0x99F6F3EC),
    line = Color(0x29111318),
    lineSoft = Color(0x17111318),
    danger = Color(0xFFC93B3B),
    scrimStrong = Color(0xF2F6F3EC),
    scrimSoft = Color(0x88F6F3EC)
)

val LocalMovieboxColors = staticCompositionLocalOf { DarkMovieboxColors }

/**
 * Legacy-compatible accessor; prefer [MovieboxTheme.colors] inside Composables
 * so Light / Dark / System theme switches apply immediately.
 */
object Palette {
    val Ink = Color(0xFF07080A)
    val Surface = Color(0xFF101216)
    val SurfaceHigh = Color(0xFF17191F)
    val Paper = Color(0xFFE8E9ED)
    val Muted = Color(0xFF7A7E88)
    val Cyan = Color(0xFF00D2FF)
    val Line = Color(0xFF22252C)
    val Danger = Color(0xFFFF5C5C)
}

object MovieboxTheme {
    val colors: MovieboxColors
        @Composable get() = LocalMovieboxColors.current
}

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 40.sp,
        letterSpacing = (-1.2).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 23.sp,
        lineHeight = 29.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun MovieboxTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val mbColors = if (useDark) DarkMovieboxColors else LightMovieboxColors
    val scheme = if (useDark) {
        darkColorScheme(
            primary = mbColors.cyan,
            onPrimary = mbColors.cyanInk,
            secondary = mbColors.cyan,
            onSecondary = mbColors.cyanInk,
            background = mbColors.ink,
            onBackground = mbColors.paper,
            surface = mbColors.surface,
            onSurface = mbColors.paper,
            surfaceVariant = mbColors.surfaceHigh,
            onSurfaceVariant = mbColors.muted,
            outline = mbColors.line,
            error = mbColors.danger
        )
    } else {
        lightColorScheme(
            primary = mbColors.cyan,
            onPrimary = mbColors.cyanInk,
            secondary = mbColors.cyan,
            onSecondary = mbColors.cyanInk,
            background = mbColors.ink,
            onBackground = mbColors.paper,
            surface = mbColors.surface,
            onSurface = mbColors.paper,
            surfaceVariant = mbColors.surfaceHigh,
            onSurfaceVariant = mbColors.muted,
            outline = mbColors.line,
            error = mbColors.danger
        )
    }

    CompositionLocalProvider(LocalMovieboxColors provides mbColors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            content = content
        )
    }
}
