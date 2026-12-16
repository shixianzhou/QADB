package com.ludoven.adbtool

import com.ludoven.adbtool.ui.mac.*

import com.ludoven.adbtool.ui.mac.ColorScheme
import com.ludoven.adbtool.ui.mac.lightColorScheme

/**
 * Fluent (WinUI 3) light theme.
 * Accent: #0078D4, layer fill: #F3F3F3, card fill: #FFFFFF, stroke: #E5E5E5.
 */
val LightColorScheme: ColorScheme = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF0078D4),
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFDEECF9),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF0B3B60),

    secondary = androidx.compose.ui.graphics.Color(0xFF0F7B0F),
    onSecondary = androidx.compose.ui.graphics.Color.White,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFDFF6DD),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF0B3D0B),

    tertiary = androidx.compose.ui.graphics.Color(0xFF038387),
    onTertiary = androidx.compose.ui.graphics.Color.White,
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFFD9F2F3),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFF00393A),

    background = androidx.compose.ui.graphics.Color(0xFFF3F3F3),
    onBackground = androidx.compose.ui.graphics.Color(0xFF1B1B1B),

    surface = androidx.compose.ui.graphics.Color(0xFFFFFFFF),
    onSurface = androidx.compose.ui.graphics.Color(0xFF1B1B1B),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFF0F0F0),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF5C5C5C),

    error = androidx.compose.ui.graphics.Color(0xFFC42B1C),
    onError = androidx.compose.ui.graphics.Color.White,

    outline = androidx.compose.ui.graphics.Color(0xFF8A8886),
    outlineVariant = androidx.compose.ui.graphics.Color(0xFFE3E3E3)
)
