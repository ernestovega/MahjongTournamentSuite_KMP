package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class NameTextUiTest {
    @Test
    fun aFirstNameWiderThanTheRoomShowsItsInitialAndTheWholeSurname() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                MtsTheme(useDarkTheme = false) { NameText("KONSTANTINOS LINDQVIST", Modifier.width(220.dp)) }
            }
        }
        waitForIdle()
        onNodeWithText("K. LINDQVIST", useUnmergedTree = true).assertExists()
        // Screen readers and tests still read the whole name.
        onNodeWithText("KONSTANTINOS LINDQVIST").assertExists()
    }

    @Test
    fun aNameThatFitsStaysWhole() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) { NameText("KONSTANTINOS LINDQVIST", Modifier.width(220.dp)) }
        }
        waitForIdle()
        onNodeWithText("KONSTANTINOS LINDQVIST").assertExists()
        onNodeWithText("K. LINDQVIST", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun aCompoundFirstNameBreaksAfterItsHyphenInsteadOfShrinkingToItsInitial() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                MtsTheme(useDarkTheme = false) { NameText("ANNE-CHARLOTTE SILVA", Modifier.width(220.dp)) }
            }
        }
        waitForIdle()
        onNodeWithText("ANNE-CHARLOTTE SILVA").assertExists()
        onNodeWithText("A. SILVA", useUnmergedTree = true).assertDoesNotExist()
    }
}
