package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import kotlin.test.Test
import kotlin.test.assertEquals

/** A super admin changes the own EMA number from the profile, with the common EMA search (Ernesto, 2026-12-14). */
@OptIn(ExperimentalTestApi::class)
class ProfileEmaUiTest {
    private val admin = UserProfile(uid = "me", email = "admin@example.test", alias = "Ernesto", emaId = null)
    private val ernesto = Player(emaId = "10990001", firstName = "Ernesto", lastName = "Vega", country = "ES")
    private val ernestina = Player(emaId = "10990002", firstName = "Ernestina", lastName = "Ruiz", country = "ES")
    private val players = listOf(ernesto, ernestina)

    @Test
    fun withoutAnEditorTheNumberIsReadOnly() = runComposeUiTest {
        setContent { ProfileTheme { Profile(admin.copy(emaId = "10990001"), editor = null) } }

        onNodeWithTag("profile-ema-number").assertExists()
        onNodeWithTag(PROFILE_EMA_CHANGE_TAG).assertDoesNotExist()
        onNodeWithContentDescription("Only an admin can change the EMA number", substring = true).assertExists()
    }

    @Test
    fun aSuperAdminWithoutNumberPicksOneAndTheProfileShowsIt() = runComposeUiTest {
        val asked = mutableListOf<String>()
        setContent {
            var profile by remember { mutableStateOf(admin) }
            ProfileTheme {
                Profile(
                    profile,
                    editor = ProfileEmaEditor(
                        loadPlayers = { players },
                        loadOwners = { mapOf(ernestina.emaId to "Ernestina") },
                        save = { emaId ->
                            asked += emaId
                            AppResult.Success(admin.copy(emaId = emaId))
                        },
                    ),
                    onSaved = { profile = it },
                )
            }
        }

        // The admin app hides the field of an account without number, but not for a super admin, who can set it.
        onNodeWithText("No EMA number").assertExists()
        onNodeWithTag(PROFILE_EMA_CHANGE_TAG).performClick()
        onNodeWithText("Change EMA number").assertExists()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTagCount(PROFILE_EMA_SEARCH_TAG) > 0 }
        onNodeWithTag(PROFILE_EMA_SEARCH_TAG).performTextInput("ernest")
        // A number of another account is greyed out with its owner.
        onNodeWithText("Used by Ernestina").assertExists()
        onNodeWithTag("ema-suggestion-${ernestina.emaId}").assertIsNotEnabled()
        onNodeWithTag("ema-suggestion-${ernesto.emaId}").performClick()
        waitForIdle()

        assertEquals(listOf(ernesto.emaId), asked)
        onNodeWithText("Change EMA number").assertDoesNotExist()
        onNodeWithText(ernesto.emaId).assertExists()
    }

    @Test
    fun aRefusalKeepsTheDialogOpenWithTheError() = runComposeUiTest {
        setContent {
            ProfileTheme {
                Profile(
                    admin.copy(emaId = ernestina.emaId),
                    editor = ProfileEmaEditor(loadPlayers = { players }, save = { AppResult.Failure(AppError.Network) }),
                )
            }
        }

        onNodeWithTag(PROFILE_EMA_CHANGE_TAG).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTagCount(PROFILE_EMA_SEARCH_TAG) > 0 }
        onNodeWithTag(PROFILE_EMA_SEARCH_TAG).performTextInput("ernest")
        // The number the account has now cannot be picked again.
        onNodeWithText("Your current EMA number").assertExists()
        onNodeWithTag("ema-suggestion-${ernesto.emaId}").performClick()
        waitForIdle()

        onNodeWithText("Change EMA number").assertExists()
        onNodeWithText("Network", substring = true, ignoreCase = true).assertExists()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        onNodeWithText("Change EMA number").assertDoesNotExist()
    }

    private fun ComposeUiTest.onAllNodesWithTagCount(tag: String): Int = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size
}

@Composable
private fun Profile(profile: UserProfile, editor: ProfileEmaEditor?, onSaved: (UserProfile) -> Unit = {}) {
    ProfileDialog(
        profile = profile,
        onSaveAlias = { error("unused") },
        onSavePhoto = { _, _ -> error("unused") },
        onRemovePhoto = { error("unused") },
        onSaved = onSaved,
        onDismiss = {},
        emaEditor = editor,
    )
}

@Composable
private fun ProfileTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalThemeController provides ThemeController(ThemePreference.Light, false, {})) {
        MtsTheme(useDarkTheme = false) { content() }
    }
}
