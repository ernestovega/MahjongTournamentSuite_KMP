package com.etologic.mahjongtournamentsuite.presentation.theme

import kotlinx.browser.window

internal actual object ThemePreferenceStorage {
    actual fun load(): String? = runCatching {
        window.localStorage.getItem(KEY)
    }.getOrNull()

    actual fun save(value: String) {
        runCatching { window.localStorage.setItem(KEY, value) }
    }

    actual fun loadTextSize(): String? = runCatching {
        window.localStorage.getItem(TEXT_SIZE_KEY)
    }.getOrNull()

    actual fun saveTextSize(value: String) {
        runCatching { window.localStorage.setItem(TEXT_SIZE_KEY, value) }
    }

    private const val KEY = "themePreference"
    private const val TEXT_SIZE_KEY = "textSizePreference"
}
