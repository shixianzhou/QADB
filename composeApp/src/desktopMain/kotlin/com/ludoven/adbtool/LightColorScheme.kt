package com.ludoven.adbtool

import com.ludoven.adbtool.ui.mac.*

import com.ludoven.adbtool.ui.mac.ColorScheme
import com.ludoven.adbtool.ui.mac.lightColorScheme

/**
 * Tool-panel light theme.
 * Off-white page fill, white card fill, fine strokes, blue selection.
 * Reference: compact utility dashboard (#F7F8FA page + #2F6BFF accent).
 */
val LightColorScheme: ColorScheme = lightColorScheme(
    primary = androidx.compose.ui.graphics.Color(0xFF2F6BFF),
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = androidx.compose.ui.graphics.Color(0xFFE5EDFF),
    onPrimaryContainer = androidx.compose.ui.graphics.Color(0xFF1A4BC7),

    secondary = androidx.compose.ui.graphics.Color(0xFF2E9E5B),
    onSecondary = androidx.compose.ui.graphics.Color.White,
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFFE3F5E9),
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF14522E),

    tertiary = androidx.compose.ui.graphics.Color(0xFF0E9096),
    onTertiary = androidx.compose.ui.graphics.Color.White,
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFFDEF3F4),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFF0B4E51),

    background = androidx.compose.ui.graphics.Color(0xFFF7F8FA),
    onBackground = androidx.compose.ui.graphics.Color(0xFF1F2430),

    surface = androidx.compose.ui.graphics.Color(0xFFFAFAFA),
    onSurface = androidx.compose.ui.graphics.Color(0xFF1F2430),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFF0F2F6),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF5F6675),

    error = androidx.compose.ui.graphics.Color(0xFFD93B4A),
    onError = androidx.compose.ui.graphics.Color.White,

    outline = androidx.compose.ui.graphics.Color(0xFFB9BFCC),
    outlineVariant = androidx.compose.ui.graphics.Color(0xFFE2E5EC)
)
