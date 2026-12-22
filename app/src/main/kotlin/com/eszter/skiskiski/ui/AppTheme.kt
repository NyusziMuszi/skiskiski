package com.eszter.skiskiski.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Greys and gradients Material has no slot for. Every gradient runs top to bottom, lit from above. */
data class ExtraColors(
    val series: Color,
    val grid: Color,
    val axis: Color,
    val menuTop: Color,
    val menuBottom: Color,
    val menuPick: Color,
    /** Stands in for solid black (white in dark mode): done things and main buttons. */
    val ink: Brush,
    /** Cards and the search box. */
    val card: Brush,
    /** The outline round a card. */
    val cardEdge: Brush,
    /** The number boxes with − and +. */
    val raised: Brush,
    /** A ticked set. Its middle is primaryContainer, which the set number's circle is filled with. */
    val ticked: Brush,
    /** A visit still to do. */
    val waiting: Brush,
    /** The countdown, ending in [heroEnd] so the photo below can fade in from the same grey. */
    val hero: Brush,
    val heroEnd: Color,
)

private fun fade(top: Long, bottom: Long) = Brush.verticalGradient(listOf(Color(top), Color(bottom)))

private val lightExtras = ExtraColors(
    series = Color(0xFF191919),
    grid = Color(0xFFD0D0D0),
    axis = Color(0xFF8C8C8C),
    menuTop = Color(0xFFD2D2D2),
    menuBottom = Color(0xFFDCDCDC),
    menuPick = Color.White,
    ink = fade(0xFF484848, 0xFF101010),
    card = fade(0xFFFFFFFF, 0xFFF3F3F3),
    cardEdge = fade(0xFFBEBEBE, 0xFF868686),
    raised = fade(0xFFFFFFFF, 0xFFE6E6E6),
    ticked = fade(0xFFEEEEEE, 0xFFD2D2D2),
    waiting = fade(0xFFDADADA, 0xFFB4B4B4),
    hero = fade(0xFFFFFFFF, 0xFFD2D2D2),
    heroEnd = Color(0xFFD2D2D2),
)

private val darkExtras = ExtraColors(
    series = Color(0xFFEFEFEF),
    grid = Color(0xFF3C3C3C),
    axis = Color(0xFF6E6E6E),
    menuTop = Color(0xFF424242),
    menuBottom = Color(0xFF262626),
    menuPick = Color(0xFF585858),
    ink = fade(0xFFFFFFFF, 0xFFC6C6C6),
    card = fade(0xFF303030, 0xFF212121),
    cardEdge = fade(0xFF7C7C7C, 0xFF525252),
    raised = fade(0xFF3E3E3E, 0xFF2A2A2A),
    ticked = fade(0xFF464646, 0xFF2E2E2E),
    waiting = fade(0xFF5C5C5C, 0xFF444444),
    hero = fade(0xFF4A4A4A, 0xFF2A2A2A),
    heroEnd = Color(0xFF2A2A2A),
)

val LocalExtraColors = staticCompositionLocalOf { lightExtras }

// Every slot Material might draw with is set, or its default reds and purples show through.
private val light = lightColorScheme(
    primary = Color(0xFF191919),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E0E0),
    onPrimaryContainer = Color(0xFF191919),
    inversePrimary = Color(0xFFEFEFEF),
    secondary = Color(0xFF191919),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E0E0),
    onSecondaryContainer = Color(0xFF191919),
    tertiary = Color(0xFF191919),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0E0E0),
    onTertiaryContainer = Color(0xFF191919),
    // A touch darker than the cards, so they lift off it.
    background = Color(0xFFF5F5F5),
    onBackground = Color(0xFF191919),
    surface = Color.White,
    onSurface = Color(0xFF191919),
    surfaceVariant = Color(0xFFF0F0F0),
    onSurfaceVariant = Color(0xFF555555),
    surfaceTint = Color(0xFF191919),
    inverseSurface = Color(0xFF2E2E2E),
    inverseOnSurface = Color(0xFFF2F2F2),
    error = Color(0xFF191919),
    onError = Color.White,
    errorContainer = Color(0xFFE0E0E0),
    onErrorContainer = Color(0xFF191919),
    outline = Color(0xFF767676),
    outlineVariant = Color(0xFFC4C4C4),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFDEDEDE),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F7F7),
    surfaceContainer = Color(0xFFF4F4F4),
    surfaceContainerHigh = Color(0xFFF2F2F2),
    surfaceContainerHighest = Color(0xFFF0F0F0),
)

private val dark = darkColorScheme(
    primary = Color(0xFFEFEFEF),
    onPrimary = Color(0xFF191919),
    primaryContainer = Color(0xFF3A3A3A),
    onPrimaryContainer = Color(0xFFEFEFEF),
    inversePrimary = Color(0xFF191919),
    secondary = Color(0xFFEFEFEF),
    onSecondary = Color(0xFF191919),
    secondaryContainer = Color(0xFF3A3A3A),
    onSecondaryContainer = Color(0xFFEFEFEF),
    tertiary = Color(0xFFEFEFEF),
    onTertiary = Color(0xFF191919),
    tertiaryContainer = Color(0xFF3A3A3A),
    onTertiaryContainer = Color(0xFFEFEFEF),
    background = Color(0xFF151515),
    onBackground = Color(0xFFEFEFEF),
    surface = Color(0xFF191919),
    onSurface = Color(0xFFEFEFEF),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB4B4B4),
    surfaceTint = Color(0xFFEFEFEF),
    inverseSurface = Color(0xFFEFEFEF),
    inverseOnSurface = Color(0xFF191919),
    error = Color(0xFFEFEFEF),
    onError = Color(0xFF191919),
    errorContainer = Color(0xFF3A3A3A),
    onErrorContainer = Color(0xFFEFEFEF),
    outline = Color(0xFF8C8C8C),
    outlineVariant = Color(0xFF505050),
    surfaceBright = Color(0xFF393939),
    surfaceDim = Color(0xFF191919),
    surfaceContainerLowest = Color(0xFF121212),
    surfaceContainerLow = Color(0xFF1F1F1F),
    surfaceContainer = Color(0xFF232323),
    surfaceContainerHigh = Color(0xFF262626),
    surfaceContainerHighest = Color(0xFF2A2A2A),
)

/**
 * Follows the phone's light/dark setting. Greys only: the phone is usually in greyscale, so states
 * are told apart by shape and pattern (see Patterns.kt), never by colour.
 */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val isDark = isSystemInDarkTheme()
    CompositionLocalProvider(LocalExtraColors provides if (isDark) darkExtras else lightExtras) {
        MaterialTheme(colorScheme = if (isDark) dark else light, content = content)
    }
}
