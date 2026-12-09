package com.decktimer.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Green,
    onPrimary = Color(0xFF00391A),
    primaryContainer = Color(0xFF14532D),
    onPrimaryContainer = Color(0xFFBBF7D0),
    secondary = Color(0xFFB6CCBB),
    onSecondary = Color(0xFF213528),
    secondaryContainer = Color(0xFF14532D),
    onSecondaryContainer = Color(0xFFBBF7D0),
    background = Charcoal,
    onBackground = Color(0xFFE6EBE7),
    surface = Charcoal,
    onSurface = Color(0xFFE6EBE7),
    surfaceVariant = Color(0xFF2A322D),
    onSurfaceVariant = Color(0xFFB9C4BC),
    surfaceContainerHigh = Color(0xFF1F2622),
    outline = Color(0xFF7F8B83),
    outlineVariant = Color(0xFF3B453F),
)

private val TrueBlackColors = DarkColors.copy(background = Color.Black, surface = Color.Black)

/** Always dark: a light screen on a podium glares at the speaker and the front row. */
@Composable
fun DeckTimerTheme(trueBlack: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (trueBlack) TrueBlackColors else DarkColors,
        typography = DeckTimerTypography,
        content = content,
    )
}
