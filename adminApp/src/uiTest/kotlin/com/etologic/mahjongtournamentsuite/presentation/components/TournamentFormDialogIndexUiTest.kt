package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Text
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runSkikoComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test

/** The index at the left of a wide form only shows when there is more than one section to choose (Ernesto, 22-dic-2026). */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class TournamentFormDialogIndexUiTest {
    private fun section(key: String) = TournamentFormSection(key = key, title = key, icon = Icons.Default.Group) { Text(key) }

    @Test
    fun aSingleSectionHasNoIndex() = runSkikoComposeUiTest(size = Size(1400f, 900f)) {
        setContent {
            MtsTheme(useDarkTheme = false, adminApp = true) {
                TournamentFormDialog(
                    trackingName = "test",
                    title = "New organization",
                    subtitle = null,
                    onBack = {},
                    isLoading = false,
                    state = rememberTournamentFormState(),
                    sections = listOf(section("organization")),
                    hasChanges = false,
                    saveLabel = "Create",
                    onSave = {},
                )
            }
        }
        onNodeWithTag("formSection_organization").assertIsDisplayed()
        onNodeWithTag("tournamentFormIndex").assertDoesNotExist()
    }

    @Test
    fun severalSectionsKeepTheIndex() = runSkikoComposeUiTest(size = Size(1400f, 900f)) {
        setContent {
            MtsTheme(useDarkTheme = false, adminApp = true) {
                TournamentFormDialog(
                    trackingName = "test",
                    title = "New organization",
                    subtitle = null,
                    onBack = {},
                    isLoading = false,
                    state = rememberTournamentFormState(),
                    sections = listOf(section("organization"), TournamentFormSection("venue", "venue", Icons.Default.Place) { Text("venue") }),
                    hasChanges = false,
                    saveLabel = "Create",
                    onSave = {},
                )
            }
        }
        onNodeWithTag("tournamentFormIndex").assertIsDisplayed()
        onNodeWithTag("formIndex_venue").assertIsDisplayed()
    }
}
