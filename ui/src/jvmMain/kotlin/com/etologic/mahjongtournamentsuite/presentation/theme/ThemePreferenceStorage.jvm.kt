package com.etologic.mahjongtournamentsuite.presentation.theme

import java.util.prefs.Preferences

internal actual object ThemePreferenceStorage {
    private val preferences: Preferences
        get() = Preferences.userNodeForPackage(ThemePreferenceStorage::class.java)

    actual fun load(): String? = runCatching {
        preferences.get(KEY, null)
    }.getOrNull()

    actual fun save(value: String) {
        runCatching { preferences.put(KEY, value) }
    }

    actual fun loadTextSize(): String? = runCatching {
        preferences.get(TEXT_SIZE_KEY, null)
    }.getOrNull()

    actual fun saveTextSize(value: String) {
        runCatching { preferences.put(TEXT_SIZE_KEY, value) }
    }

    private const val KEY = "themePreference"
    private const val TEXT_SIZE_KEY = "textSizePreference"
}
