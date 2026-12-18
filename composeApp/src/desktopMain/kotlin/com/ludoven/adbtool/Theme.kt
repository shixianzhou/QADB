package com.ludoven.adbtool

import com.ludoven.adbtool.ui.mac.*

import androidx.compose.foundation.LocalScrollbarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import com.ludoven.adbtool.ui.mac.MaterialTheme
import com.ludoven.adbtool.ui.mac.Shapes
import com.ludoven.adbtool.util.ThemeManager
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp

private val AppShapes = Shapes(
    small = RoundedCornerShape(UiTokens.RadiusSmall),
    medium = RoundedCornerShape(UiTokens.RadiusMedium),
    large = RoundedCornerShape(UiTokens.RadiusLarge)
)

private val AppTypography = Typography(
    defaultFontFamily = FontFamily.Default,
    h4 = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    h5 = TextStyle(fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold),
    h6 = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    subtitle1 = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    subtitle2 = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    body1 = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    body2 = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.Normal),
    button = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    caption = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    overline = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun AdbToolTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    accent: ThemeManager.AccentColor = ThemeManager.AccentColor.DEEP_BLUE,
    content: @Composable () -> Unit
) {
    val base = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val primary = Color(accent.argb(useDarkTheme))
    val colorScheme = base.copy(
        primary = primary,
        onPrimary = if (useDarkTheme) Color(0xFF0B1220) else Color.White,
        primaryContainer = if (useDarkTheme) primary.copy(alpha = 0.22f) else primary.copy(alpha = 0.13f),
        onPrimaryContainer = if (useDarkTheme) primary else primary
    )

    // 滚动条宽度全局减半：默认厚度 12dp -> 6dp，其余样式沿用平台默认。
    val scrollbarStyle = LocalScrollbarStyle.current.copy(thickness = 6.dp)

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = AppShapes,
        typography = AppTypography
    ) {
        CompositionLocalProvider(LocalScrollbarStyle provides scrollbarStyle) {
            content()
        }
    }
}
