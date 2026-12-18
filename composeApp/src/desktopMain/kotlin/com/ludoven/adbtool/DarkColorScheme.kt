package com.ludoven.adbtool

import com.ludoven.adbtool.ui.mac.*

import com.ludoven.adbtool.ui.mac.ColorScheme
import com.ludoven.adbtool.ui.mac.darkColorScheme

/**
 * Tool-panel dark theme.
 * Near-black page fill, elevated card fill, hairline strokes, blue selection.
 * Reference: compact utility dashboard (deep charcoal + #5B8CFF accent).
 */
val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF5B8CFF),
    onPrimary = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF1E3157),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFBFD3FF),

    secondary = androidx.compose.ui.graphics.Color(0xFF57BE7A),
    onSecondary = androidx.compose.ui.graphics.Color(0xFF0C2A16),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF1B3B26),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFC9F2D6),

    tertiary = androidx.compose.ui.graphics.Color(0xFF4FC3C7),
    onTertiary = androidx.compose.ui.graphics.Color(0xFF083334),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF123A3C),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFFC6F2F4),

    background = androidx.compose.ui.graphics.Color(0xFF14151A),
    onBackground = androidx.compose.ui.graphics.Color(0xFFE7E9F0),

    surface = androidx.compose.ui.graphics.Color(0xFF1B1D24),
    onSurface = androidx.compose.ui.graphics.Color(0xFFE7E9F0),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF24262F),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF9A9EAD),

    error = androidx.compose.ui.graphics.Color(0xFFFF7A85),
    onError = androidx.compose.ui.graphics.Color(0xFF4A1216),

    outline = androidx.compose.ui.graphics.Color(0xFF454956),
    outlineVariant = androidx.compose.ui.graphics.Color(0xFF2E313B)
)
