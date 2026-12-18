package com.ludoven.adbtool.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.prefs.Preferences

object ThemeManager {
    enum class ThemeMode(val code: String, val displayNameZh: String, val displayNameEn: String) {
        SYSTEM("system", "跟随系统", "Follow System"),
        LIGHT("light", "浅色", "Light"),
        DARK("dark", "深色", "Dark")
    }

    /** Accent colors for the theme. Values match the swatches shown in Settings. */
    enum class AccentColor(
        val code: String,
        val displayNameZh: String,
        val displayNameEn: String,
        val lightArgb: Long,
        val darkArgb: Long
    ) {
        DEEP_BLUE("deep_blue", "蓝色", "Blue", 0xFF2F6BFF, 0xFF5B8CFF),
        CYAN("cyan", "青色", "Cyan", 0xFF0E9096, 0xFF4FC3C7),
        ORANGE("orange", "橙色", "Orange", 0xFFE8830B, 0xFFFFA940),
        GREEN("green", "绿色", "Green", 0xFF2E9E5B, 0xFF57BE7A),
        PINK("pink", "粉色", "Pink", 0xFFD946A8, 0xFFF07EC4),
        PURPLE("purple", "紫色", "Purple", 0xFF7C3AED, 0xFFA78BFA);

        fun argb(dark: Boolean): Long = if (dark) darkArgb else lightArgb
    }

    private const val THEME_KEY = "selected_theme_mode"
    private const val ACCENT_KEY = "selected_accent_color"
    private val preferences = Preferences.userNodeForPackage(ThemeManager::class.java)

    private val _currentThemeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val currentThemeMode: StateFlow<ThemeMode> = _currentThemeMode.asStateFlow()

    private val _accentColor = MutableStateFlow(AccentColor.DEEP_BLUE)
    val accentColor: StateFlow<AccentColor> = _accentColor.asStateFlow()

    fun initialize() {
        _currentThemeMode.value = getCurrentThemeMode()
        _accentColor.value = getCurrentAccentColor()
    }

    fun getCurrentAccentColor(): AccentColor {
        val saved = preferences.get(ACCENT_KEY, AccentColor.DEEP_BLUE.code)
        return AccentColor.entries.find { it.code == saved } ?: AccentColor.DEEP_BLUE
    }

    fun setAccentColor(accent: AccentColor) {
        preferences.put(ACCENT_KEY, accent.code)
        _accentColor.value = accent
    }

    fun getCurrentThemeMode(): ThemeMode {
        val savedCode = preferences.get(THEME_KEY, ThemeMode.SYSTEM.code)
        return ThemeMode.entries.find { it.code == savedCode } ?: ThemeMode.SYSTEM
    }

    fun setThemeMode(themeMode: ThemeMode) {
        preferences.put(THEME_KEY, themeMode.code)
        _currentThemeMode.value = themeMode
    }

    fun resolveUseDarkTheme(systemDark: Boolean): Boolean {
        return when (_currentThemeMode.value) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    }
}
