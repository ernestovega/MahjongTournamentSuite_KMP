package com.etologic.mahjongtournamentsuite.presentation.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import java.util.Locale
import java.util.prefs.Preferences
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The text size of the app: it is kept, it multiplies the size of the system, and the profile offers it only where an
 * app provides it.
 */
@OptIn(ExperimentalTestApi::class)
class TextSizeUiTest {
    private val preferences = Preferences.userNodeForPackage(ThemePreferenceStorage::class.java)
    private var saved: String? = null
    private val originalLocale = Locale.getDefault()

    @BeforeTest
    fun keepTheStoredSize() {
        saved = preferences.get(KEY, null)
        preferences.remove(KEY)
        Locale.setDefault(Locale.ENGLISH)
    }

    @AfterTest
    fun restoreTheStoredSize() {
        saved?.let { preferences.put(KEY, it) } ?: preferences.remove(KEY)
        Locale.setDefault(originalLocale)
    }

    @Test
    fun aStoredValueThatIsNotASizeIsIgnored() {
        preferences.put(KEY, "Huge")
        assertEquals(null, storedTextSizePreference())
        preferences.put(KEY, "Large")
        assertEquals(TextSizePreference.Large, storedTextSizePreference())
    }

    @Test
    fun theChosenSizeIsKeptAndMultipliesTheSystemSize() = runComposeUiTest {
        var fontScale = 0f
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 1.5f)) {
                ProvideTextSize(rememberTextSizeController()) {
                    fontScale = LocalDensity.current.fontScale
                    TextSizeSelector()
                }
            }
        }
        waitForIdle()
        assertEquals(1.5f, fontScale)
        onNodeWithTag(TEXT_SIZE_OPTION_TAG + "Normal").assertIsSelected()

        onNodeWithContentDescription("Extra large").performClick()
        waitForIdle()
        assertEquals(1.5f * 1.3f, fontScale, 0.001f)
        assertEquals("ExtraLarge", preferences.get(KEY, null))
        onNodeWithTag(TEXT_SIZE_OPTION_TAG + "ExtraLarge").assertIsSelected()
    }

    @Test
    fun withoutAControllerThereIsNoChoice() = runComposeUiTest {
        setContent { TextSizeSelector() }
        onNodeWithTag(TEXT_SIZE_OPTION_TAG + "Normal").assertDoesNotExist()
    }

    private companion object {
        const val KEY = "textSizePreference"
    }
}
