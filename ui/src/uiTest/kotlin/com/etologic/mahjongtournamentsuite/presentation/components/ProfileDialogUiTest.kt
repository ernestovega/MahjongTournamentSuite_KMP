package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.FoodRegistration
import com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ProfileDialogUiTest {
    private val player = UserProfile(uid = "u1", email = "ada@example.test", alias = "Ada Lovelace", emaId = "10001")

    @Test
    fun showsTheAliasTheEmailAndTheEmaNumberOfAPlayer() = runComposeUiTest {
        setContent {
            TestTheme {
                ProfileDialog(profile = player, onSavePhoto = { _, _ -> error("unused") }, onRemovePhoto = { error("unused") }, onSaveAlias = { error("unused") }, onSaved = {}, onDismiss = {})
            }
        }

        onNodeWithText("Profile").assertExists()
        onNodeWithText("Ada Lovelace").assertExists()
        onNodeWithText("ada@example.test").assertExists()
        onNodeWithText("10001").assertExists()
        onNodeWithText("EMA number").assertExists()
    }

    @Test
    fun withoutAnEmaNumberThePlayerAppSaysSoAndTheAdminAppHidesTheField() = runComposeUiTest {
        val noEma = player.copy(emaId = null)
        var always by mutableStateOf(true)
        setContent {
            TestTheme {
                ProfileDialog(profile = noEma, onSavePhoto = { _, _ -> error("unused") }, onRemovePhoto = { error("unused") }, onSaveAlias = { error("unused") }, onSaved = {}, onDismiss = {}, alwaysShowEmaNumber = always)
            }
        }

        onNodeWithText("EMA number").assertExists()
        onNodeWithText("No EMA number").assertExists()
        always = false
        waitForIdle()
        onNodeWithText("EMA number").assertDoesNotExist()
        onNodeWithText("No EMA number").assertDoesNotExist()
    }

    @Test
    fun withoutTheSaveOfTheFoodThereIsNoFoodField() = runComposeUiTest {
        setContent {
            TestTheme {
                ProfileDialog(profile = player, onSavePhoto = { _, _ -> error("unused") }, onRemovePhoto = { error("unused") }, onSaveAlias = { error("unused") }, onSaved = {}, onDismiss = {})
            }
        }

        onNodeWithTag(PROFILE_FOOD_TAG).assertDoesNotExist()
    }

    @Test
    fun aNewFoodTextNeedsTheConsentAndSavesWithoutTheAlias() = runComposeUiTest {
        val calls = mutableListOf<Pair<String, Boolean>>()
        var saved: UserProfile? = null
        var closed = false
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player,
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { error("the alias did not change") },
                    onSaveFood = { food, consent, _ ->
                        calls += food to consent
                        AppResult.Success(player.copy(foodRestrictions = food))
                    },
                    onSaved = { saved = it },
                    onDismiss = { closed = true },
                )
            }
        }

        onNodeWithText("Food restrictions").assertExists()
        onNodeWithTag(PROFILE_FOOD_CONSENT_TAG).assertDoesNotExist()
        onNodeWithTag(PROFILE_FOOD_TAG).performTextReplacement("  Celiac ")
        onNodeWithText("Save").performScrollTo().assertIsNotEnabled()
        onNodeWithTag(PROFILE_FOOD_CONSENT_TAG).performScrollTo().performClick()
        onNodeWithText("Save").performScrollTo().assertIsEnabled().performClick()
        waitForIdle()

        assertEquals(listOf("Celiac" to true), calls)
        assertEquals("Celiac", saved?.foodRestrictions)
        assertEquals(true, closed)
    }

    @Test
    fun savedFoodStartsWithItsConsentAndAnEmptyTextRemovesIt() = runComposeUiTest {
        val calls = mutableListOf<Pair<String, Boolean>>()
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player.copy(foodRestrictions = "Vegan"),
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { error("unused") },
                    onSaveFood = { food, consent, _ ->
                        calls += food to consent
                        AppResult.Success(player.copy(foodRestrictions = food))
                    },
                    onSaved = {},
                    onDismiss = {},
                )
            }
        }

        onNodeWithText("Vegan").assertExists()
        // The saved text had the consent already: nothing to accept again.
        onNodeWithTag(PROFILE_FOOD_CONSENT_TAG).assertDoesNotExist()
        onNodeWithText("Save").performScrollTo().assertIsNotEnabled()
        onNodeWithTag(PROFILE_FOOD_TAG).performTextReplacement("")
        onNodeWithText("Save").performScrollTo().assertIsEnabled().performClick()
        waitForIdle()

        assertEquals(listOf("" to true), calls)
    }

    @Test
    fun theAliasAndTheFoodSaveTogetherAndAFailureKeepsTheDialogOpen() = runComposeUiTest {
        val order = mutableListOf<String>()
        var closed = false
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player,
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = {
                        order += "alias:$it"
                        AppResult.Success(player.copy(alias = it))
                    },
                    onSaveFood = { food, _, _ ->
                        order += "food:$food"
                        AppResult.Failure(AppError.Network)
                    },
                    onSaved = {},
                    onDismiss = { closed = true },
                )
            }
        }

        onNodeWithText("Ada Lovelace").performTextReplacement("Ada")
        onNodeWithTag(PROFILE_FOOD_TAG).performTextReplacement("Nuts")
        onNodeWithTag(PROFILE_FOOD_CONSENT_TAG).performScrollTo().performClick()
        onNodeWithText("Save").performScrollTo().performClick()
        waitForIdle()

        assertEquals(listOf("alias:Ada", "food:Nuts"), order)
        assertEquals(false, closed)
    }

    @Test
    fun aChangeAsksWhichOtherRegistrationsChangeToo() = runComposeUiTest {
        val calls = mutableListOf<Pair<String, List<String>>>()
        var closed = false
        val places = FoodRestrictionsPlaces(
            "Vegan",
            listOf(
                FoodRegistration("t1", "Madrid Open", "Vegan"),
                FoodRegistration("t2", "Paris Cup", ""),
                FoodRegistration("t3", "Nuts already", "Nuts"),
            ),
        )
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player.copy(foodRestrictions = "Vegan"),
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { error("unused") },
                    onSaveFood = { food, _, tournaments ->
                        calls += food to tournaments
                        AppResult.Success(player.copy(foodRestrictions = food))
                    },
                    loadFoodPlaces = { places },
                    onSaved = {},
                    onDismiss = { closed = true },
                )
            }
        }

        // The saved text had the consent already.
        onNodeWithTag(PROFILE_FOOD_TAG).performTextReplacement("Nuts")
        onNodeWithText("Save").performScrollTo().performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(FOOD_SCOPE_TAG).fetchSemanticsNodes().isNotEmpty() }
        // Only the registrations that say something else; the profile changes always, so it is not asked.
        onNodeWithTag(FOOD_SCOPE_PROFILE_TAG).assertDoesNotExist()
        onNodeWithText("No restrictions").assertExists()
        onNodeWithTag("$FOOD_SCOPE_TOURNAMENT_TAG-t3").assertDoesNotExist()
        // Going back keeps the profile open, with nothing saved.
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        waitForIdle()
        assertEquals(emptyList(), calls)
        onNodeWithText("Save").performScrollTo().performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(FOOD_SCOPE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag("$FOOD_SCOPE_TOURNAMENT_TAG-t2").performScrollTo().performClick()
        onNodeWithTag("$FOOD_SCOPE_TOURNAMENT_TAG-t1").performScrollTo().performClick()
        onNodeWithTag("$FOOD_SCOPE_TOURNAMENT_TAG-t2").performScrollTo().performClick()
        onAllNodesWithText("Save").onLast().performScrollTo().performClick()
        waitForIdle()

        assertEquals(listOf("Nuts" to listOf("t1")), calls)
        assertEquals(true, closed)
    }

    @Test
    fun withoutOtherRegistrationsTheProfileSavesWithoutAsking() = runComposeUiTest {
        val calls = mutableListOf<List<String>>()
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player,
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { error("unused") },
                    onSaveFood = { food, _, tournaments ->
                        calls += tournaments
                        AppResult.Success(player.copy(foodRestrictions = food))
                    },
                    loadFoodPlaces = { null },
                    onSaved = {},
                    onDismiss = {},
                )
            }
        }

        onNodeWithTag(PROFILE_FOOD_TAG).performTextReplacement("Nuts")
        onNodeWithTag(PROFILE_FOOD_CONSENT_TAG).performScrollTo().performClick()
        onNodeWithText("Save").performScrollTo().performClick()
        waitForIdle()

        onNodeWithTag(FOOD_SCOPE_TAG).assertDoesNotExist()
        assertEquals(listOf(emptyList()), calls)
    }

    @Test
    fun theEmaNumberCannotBeEdited() = runComposeUiTest {
        setContent {
            TestTheme {
                ProfileDialog(profile = player, onSavePhoto = { _, _ -> error("unused") }, onRemovePhoto = { error("unused") }, onSaveAlias = { error("unused") }, onSaved = {}, onDismiss = {}, alwaysShowEmaNumber = true)
            }
        }

        onNodeWithText("10001").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.SetText))
    }

    @Test
    fun aClickOnTheEmaNumberCopiesItAndSaysSo() = runComposeUiTest {
        val copied = mutableListOf<String>()
        setContent {
            CompositionLocalProvider(LocalClipboardWriter provides ClipboardWriter { copied += it }) {
                TestTheme {
                    ProfileDialog(profile = player, onSavePhoto = { _, _ -> error("unused") }, onRemovePhoto = { error("unused") }, onSaveAlias = { error("unused") }, onSaved = {}, onDismiss = {}, alwaysShowEmaNumber = true)
                }
            }
        }

        onNodeWithTag("profile-ema-number").performMouseInput { click(Offset(width * 0.3f, height / 2f)) }

        assertEquals(listOf("10001"), copied)
        onNodeWithText("Copied: 10001").assertExists()
    }

    @Test
    fun withoutAnEmaNumberAClickCopiesNothing() = runComposeUiTest {
        val copied = mutableListOf<String>()
        setContent {
            CompositionLocalProvider(LocalClipboardWriter provides ClipboardWriter { copied += it }) {
                TestTheme {
                    ProfileDialog(profile = player.copy(emaId = null), onSavePhoto = { _, _ -> error("unused") }, onRemovePhoto = { error("unused") }, onSaveAlias = { error("unused") }, onSaved = {}, onDismiss = {}, alwaysShowEmaNumber = true)
                }
            }
        }

        onNodeWithTag("profile-ema-number").performMouseInput { click(Offset(width * 0.3f, height / 2f)) }

        assertEquals(emptyList(), copied)
        onNodeWithTag(CopiedNoticeTag).assertDoesNotExist()
    }

    @Test
    fun theCrossOfTheTitleClosesTheDialogAndThereIsNoCloseButton() = runComposeUiTest {
        var closed = false
        setContent {
            TestTheme {
                ProfileDialog(profile = player, onSavePhoto = { _, _ -> error("unused") }, onRemovePhoto = { error("unused") }, onSaveAlias = { error("unused") }, onSaved = {}, onDismiss = { closed = true })
            }
        }

        onNodeWithText("Close").assertDoesNotExist()
        onNodeWithContentDescription("Close").performClick()
        assertEquals(true, closed)
    }

    @Test
    fun deleteMyAccountAsksFirstThenDeletesAndCloses() = runComposeUiTest {
        var deletes = 0
        var closed = false
        var deleted = false
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player,
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { error("unused") },
                    onSaved = {},
                    onDismiss = { closed = true },
                    onDeleteAccount = {
                        deletes++
                        AppResult.Success(Unit)
                    },
                    onAccountDeleted = { deleted = true },
                )
            }
        }

        onNodeWithText("Delete my account").performScrollTo().performClick()
        onNodeWithText("Delete your account?").assertExists()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        onNodeWithText("Profile").assertExists()
        assertEquals(0, deletes)

        onNodeWithText("Delete my account").performScrollTo().performClick()
        onNodeWithText("Delete").performClick()
        waitUntil(timeoutMillis = 5_000) { deleted }

        assertEquals(1, deletes)
        assertEquals(true, closed)
    }

    @Test
    fun aDeleteThatFailsKeepsTheAccountAndTheQuestionOpen() = runComposeUiTest {
        var deletes = 0
        var deleted = false
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player,
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { error("unused") },
                    onSaved = {},
                    onDismiss = {},
                    onDeleteAccount = {
                        deletes++
                        AppResult.Failure(AppError.Network)
                    },
                    onAccountDeleted = { deleted = true },
                )
            }
        }

        onNodeWithText("Delete my account").performScrollTo().performClick()
        onNodeWithText("Delete").performClick()
        waitUntil(timeoutMillis = 5_000) { deletes == 1 }
        waitForIdle()
        onNodeWithText("Delete your account?").assertExists()
        assertEquals(false, deleted)
    }

    @Test
    fun withoutTheDeleteCallbackTheDialogHasNoDeleteButton() = runComposeUiTest {
        setContent {
            TestTheme {
                ProfileDialog(profile = player, onSavePhoto = { _, _ -> error("unused") }, onRemovePhoto = { error("unused") }, onSaveAlias = { error("unused") }, onSaved = {}, onDismiss = {})
            }
        }

        onNodeWithText("Delete my account").assertDoesNotExist()
    }

    @Test
    fun anAccountWithoutAnEmaNumberShowsNoEmaField() = runComposeUiTest {
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player.copy(emaId = null),
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { error("unused") },
                    onSaved = {},
                    onDismiss = {},
                )
            }
        }

        onNodeWithText("EMA number").assertDoesNotExist()
    }

    @Test
    fun saveNeedsAChangedAliasAndSendsTheTrimmedText() = runComposeUiTest {
        val sent = mutableListOf<String>()
        var saved: UserProfile? = null
        var closed = false
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player,
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { alias ->
                        sent += alias
                        AppResult.Success(player.copy(alias = alias))
                    },
                    onSaved = { saved = it },
                    onDismiss = { closed = true },
                )
            }
        }

        onNodeWithText("Save").assertIsNotEnabled()
        onNodeWithText("Alias").performTextReplacement("   ")
        onNodeWithText("Save").assertIsNotEnabled()
        onNodeWithText("Alias").performTextReplacement("  Ada  ")
        onNodeWithText("Save").assertIsEnabled()
        onNodeWithText("Save").performClick()
        waitUntil(timeoutMillis = 5_000) { closed }

        assertEquals(listOf("Ada"), sent)
        assertEquals("Ada", saved?.alias)
        assertEquals("10001", saved?.emaId)
    }

    @Test
    fun aFailedSaveShowsTheErrorAndKeepsTheDialogOpen() = runComposeUiTest {
        var closed = false
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player,
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { AppResult.Failure(AppError.Network) },
                    onSaved = {},
                    onDismiss = { closed = true },
                )
            }
        }

        onNodeWithText("Alias").performTextReplacement("Ada")
        onNodeWithText("Save").performClick()
        waitForIdle()

        onNodeWithText("Profile").assertExists()
        assertEquals(false, closed)
        onNodeWithText("Save").assertIsEnabled()
    }

    @Test
    fun theUserCanAddAPhotoAndRemovesOnlyAnOwnPhoto() = runComposeUiTest {
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player,
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { error("unused") },
                    onSaved = {},
                    onDismiss = {},
                )
            }
        }

        // The pencil on the photo opens the image picker directly: there is nothing to remove.
        onNodeWithContentDescription("Edit photo").assertExists()
        onNodeWithText("Remove photo").assertDoesNotExist()
    }

    @Test
    fun aProfileWithAnOwnPhotoOffersChangeAndRemove() = runComposeUiTest {
        setContent {
            TestTheme {
                ProfileDialog(
                    profile = player.copy(photoUrl = "https://example.test/me.png", hasOwnPhoto = true),
                    onSavePhoto = { _, _ -> error("unused") },
                    onRemovePhoto = { error("unused") },
                    onSaveAlias = { error("unused") },
                    onSaved = {},
                    onDismiss = {},
                )
            }
        }

        // The pencil on the photo opens a menu with both options.
        onNodeWithContentDescription("Edit photo").performClick()
        onNodeWithText("Edit photo").assertExists()
        onNodeWithText("Remove photo").assertExists()
    }
}

/** The profile dialog has the theme selector, so the tests give it a theme controller. */
@androidx.compose.runtime.Composable
private fun TestTheme(content: @androidx.compose.runtime.Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(
        com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController provides
            com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController(
                com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference.Light,
                false,
                {},
            ),
    ) { MtsTheme(useDarkTheme = false) { content() } }
}
