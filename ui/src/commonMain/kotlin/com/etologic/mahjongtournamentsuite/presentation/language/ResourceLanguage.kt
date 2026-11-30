@file:Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")

package com.etologic.mahjongtournamentsuite.presentation.language

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.ComposeEnvironment
import org.jetbrains.compose.resources.DensityQualifier
import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.LanguageQualifier
import org.jetbrains.compose.resources.LocalComposeEnvironment
import org.jetbrains.compose.resources.RegionQualifier
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.ScriptQualifier
import org.jetbrains.compose.resources.ThemeQualifier

/**
 * Draws [content] with the texts in [language], whatever the language of the rest of the app. A projection uses it:
 * the organizer runs the app in their own language, and the room may read the timer, the ranking or the QR in another
 * one (Ernesto, 2026-11-29). Only the texts of the resources change; the platform keeps the language of the app.
 *
 * Compose resources keep the way to give a subtree its own language internal (LocalComposeEnvironment), so this file
 * reaches it on purpose; ResourceLanguageTest fails if an update of the library breaks it.
 */
@OptIn(InternalResourceApi::class)
@Composable
fun ProvideResourceLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    val environment = remember(language) {
        object : ComposeEnvironment {
            @Composable
            override fun rememberEnvironment(): ResourceEnvironment {
                val dark = isSystemInDarkTheme()
                val density = LocalDensity.current.density
                return remember(language, dark, density) {
                    ResourceEnvironment(
                        language = LanguageQualifier(language.tag),
                        script = ScriptQualifier(""),
                        region = RegionQualifier(""),
                        theme = ThemeQualifier.selectByValue(dark),
                        density = DensityQualifier.selectByDensity(density),
                    )
                }
            }
        }
    }
    CompositionLocalProvider(LocalComposeEnvironment provides environment) {
        // Texts already loaded in another language load again.
        key(language) { content() }
    }
}

/** The language that each projection of a device shows, by its kind (such as "timer"), English when none was chosen. */
object ProjectionLanguageStorage {
    fun load(kind: String): AppLanguage = AppLanguage.fromTag(LanguagePreferenceStorage.loadValue(key(kind)))

    fun save(kind: String, language: AppLanguage) = LanguagePreferenceStorage.saveValue(key(kind), language.tag)

    private fun key(kind: String) = "projectionLanguage.$kind"
}

/** A setting of the projections of this device that stays after the app closes, such as the alerts of the Timer. */
object ProjectionSettingStorage {
    fun loadFlag(key: String): Boolean? = LanguagePreferenceStorage.loadValue(key(key))?.toBooleanStrictOrNull()

    fun saveFlag(key: String, value: Boolean) = LanguagePreferenceStorage.saveValue(key(key), value.toString())

    private fun key(key: String) = "projectionSetting.$key"
}
