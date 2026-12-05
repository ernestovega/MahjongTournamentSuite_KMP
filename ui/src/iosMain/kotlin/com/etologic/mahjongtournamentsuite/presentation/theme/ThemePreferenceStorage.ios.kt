package com.etologic.mahjongtournamentsuite.presentation.theme

import platform.Foundation.NSUserDefaults

internal actual object ThemePreferenceStorage {
    actual fun load(): String? = NSUserDefaults.standardUserDefaults.stringForKey(KEY)

    actual fun save(value: String) {
        NSUserDefaults.standardUserDefaults.setObject(value, KEY)
    }

    actual fun loadTextSize(): String? = NSUserDefaults.standardUserDefaults.stringForKey(TEXT_SIZE_KEY)

    actual fun saveTextSize(value: String) {
        NSUserDefaults.standardUserDefaults.setObject(value, TEXT_SIZE_KEY)
    }

    private const val KEY = "themePreference"
    private const val TEXT_SIZE_KEY = "textSizePreference"
}
