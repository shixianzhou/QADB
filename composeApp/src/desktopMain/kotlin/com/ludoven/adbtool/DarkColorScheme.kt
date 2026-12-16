package com.ludoven.adbtool

import com.ludoven.adbtool.ui.mac.*

import com.ludoven.adbtool.ui.mac.ColorScheme
import com.ludoven.adbtool.ui.mac.darkColorScheme

/**
 * Fluent (WinUI 3) dark theme.
 * Base fill: #202020, card fill: #272727, accent tint: #60CDFF.
 */
val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF60CDFF),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF003A5C),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF123C58),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFFCDEBFF),

    secondary = androidx.compose.ui.graphics.Color(0xFF6CCB5F),
    onSecondary = androidx.compose.ui.graphics.Color(0xFF0B2A0A),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF1E3D1B),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFFDDF6D9),

    tertiary = androidx.compose.ui.graphics.Color(0xFF4CC2C4),
    onTertiary = androidx.compose.ui.graphics.Color(0xFF00393A),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF123C3D),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFFCFF4F4),

    background = androidx.compose.ui.graphics.Color(0xFF202020),
    onBackground = androidx.compose.ui.graphics.Color(0xFFFFFFFF),

    surface = androidx.compose.ui.graphics.Color(0xFF272727),
    onSurface = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF323232),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFFC9C9C9),

    error = androidx.compose.ui.graphics.Color(0xFFFF99A4),
    onError = androidx.compose.ui.graphics.Color(0xFF442726),

    outline = androidx.compose.ui.graphics.Color(0xFF8C8C8C),
    outlineVariant = androidx.compose.ui.graphics.Color(0xFF3D3D3D)
)
