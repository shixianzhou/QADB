package com.ludoven.adbtool.util

/**
 * Returns the localized string based on the active language.
 *
 * Reads [LanguageManager.localeState] (a Compose snapshot state) instead of
 * [java.util.Locale.getDefault]. When called from a Composable, reading the
 * state automatically registers a snapshot observation, so all call sites
 * recompose immediately when the language changes - no restart/refresh needed.
 * When called from non-Composable code (e.g. ViewModel), it simply reads the
 * current value without subscribing, which is still correct.
 */
fun l10n(zh: String, en: String): String {
    return if (LanguageManager.localeState.value.language.startsWith("en")) en else zh
}
