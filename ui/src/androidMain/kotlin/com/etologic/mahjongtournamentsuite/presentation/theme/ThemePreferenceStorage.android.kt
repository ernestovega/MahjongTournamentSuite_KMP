package com.etologic.mahjongtournamentsuite.presentation.theme

import android.content.Context
import com.etologic.mahjongtournamentsuite.data.platform.AndroidPlatformContext

internal actual object ThemePreferenceStorage {
    actual fun load(): String? = runCatching {
        preferences().getString(KEY, null)
    }.getOrNull()

    actual fun save(value: String) {
        runCatching { preferences().edit().putString(KEY, value).apply() }
    }

    private fun preferences() = AndroidPlatformContext.requireContext().getSharedPreferences(
        FILE_NAME,
        Context.MODE_PRIVATE,
    )

    private const val FILE_NAME = "mahjong_tournament_suite_preferences"
    actual fun loadTextSize(): String? = runCatching {
        preferences().getString(TEXT_SIZE_KEY, null)
    }.getOrNull()

    actual fun saveTextSize(value: String) {
        runCatching { preferences().edit().putString(TEXT_SIZE_KEY, value).apply() }
    }

    private const val KEY = "themePreference"
    private const val TEXT_SIZE_KEY = "textSizePreference"
}
