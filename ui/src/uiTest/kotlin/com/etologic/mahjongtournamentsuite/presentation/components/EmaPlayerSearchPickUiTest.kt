package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Picking a suggestion of the shared EMA search with the mouse, a finger and the keyboard (Ernesto, 2026-12-12: in
 * Admin > Add account no suggestion could be picked with the mouse, the arrows or Tab). The field is shared by every
 * EMA number field: the account editor, the registrations of Player and Admin and the places of a tournament.
 */
@OptIn(ExperimentalTestApi::class)
class EmaPlayerSearchPickUiTest {
    private val victor = Player(emaId = "10990053", firstName = "Víctor", lastName = "González Fuente", country = "ES")
    private val vicky = Player(emaId = "09990202", firstName = "Vicky", lastName = "Ma", country = "SE")
    private val viktor = Player(emaId = "11000034", firstName = "Viktor", lastName = "Tiberg", country = "SE")
    private val picked = mutableListOf<String>()

    private fun ComposeUiTest.show(query: String = "vi", taken: Set<String> = emptySet()) = setContent {
        var text by mutableStateOf(query)
        MtsTheme(useDarkTheme = false) {
            EmaPlayerSearchField(
                query = text,
                onQueryChange = { text = it },
                players = listOf(victor, vicky, viktor),
                onPick = { picked += it.emaId },
                noMatchesText = "Nobody",
                unavailableReason = { if (it.emaId in taken) "Used by someone@example.test" else null },
            )
        }
    }

    private fun ComposeUiTest.key(tag: String, key: Key) = onNodeWithTag(tag).performKeyInput { pressKey(key) }

    @Test
    fun aMouseClickOnASuggestionPicksIt() = runComposeUiTest {
        show()
        onNodeWithTag("ema-suggestion-09990202").performMouseInput { click() }

        assertEquals(listOf("09990202"), picked)
    }

    @Test
    fun aTapOnASuggestionPicksIt() = runComposeUiTest {
        show()
        onNodeWithTag("ema-suggestion-11000034").assertHasClickAction().performClick()

        assertEquals(listOf("11000034"), picked)
    }

    @Test
    fun downGoesToTheSuggestionsAndEnterPicksTheFocusedOne() = runComposeUiTest {
        show()
        onNodeWithTag("ema-search").requestFocus()
        key("ema-search", Key.DirectionDown)
        onNodeWithTag("ema-suggestion-10990053").assertIsFocused()
        key("ema-suggestion-10990053", Key.DirectionDown)
        onNodeWithTag("ema-suggestion-09990202").assertIsFocused()
        key("ema-suggestion-09990202", Key.Enter)

        assertEquals(listOf("09990202"), picked)
    }

    @Test
    fun upFromTheFirstSuggestionGoesBackToTheField() = runComposeUiTest {
        show()
        onNodeWithTag("ema-search").requestFocus()
        key("ema-search", Key.DirectionDown)
        key("ema-suggestion-10990053", Key.DirectionDown)
        key("ema-suggestion-09990202", Key.DirectionUp)
        onNodeWithTag("ema-suggestion-10990053").assertIsFocused()
        key("ema-suggestion-10990053", Key.DirectionUp)
        onNodeWithTag("ema-search").assertIsFocused()
    }

    @Test
    fun downOnTheLastSuggestionStaysThere() = runComposeUiTest {
        show()
        onNodeWithTag("ema-search").requestFocus()
        key("ema-search", Key.DirectionDown)
        key("ema-suggestion-10990053", Key.DirectionDown)
        key("ema-suggestion-09990202", Key.DirectionDown)
        key("ema-suggestion-11000034", Key.DirectionDown)
        onNodeWithTag("ema-suggestion-11000034").assertIsFocused()
    }

    @Test
    fun tabGoesToTheFirstSuggestionAndSpacePicksIt() = runComposeUiTest {
        show()
        onNodeWithTag("ema-search").requestFocus()
        key("ema-search", Key.Tab)
        onNodeWithTag("ema-suggestion-10990053").assertIsFocused()
        key("ema-suggestion-10990053", Key.Spacebar)

        assertEquals(listOf("10990053"), picked)
    }

    @Test
    fun shiftTabLeavesTheFieldBackwardsInsteadOfGoingToTheSuggestions() = runComposeUiTest {
        show()
        onNodeWithTag("ema-search").requestFocus()
        onNodeWithTag("ema-search").performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }

        onNodeWithTag("ema-suggestion-10990053").assertIsNotFocused()
        assertEquals(emptyList(), picked)
    }

    @Test
    fun theKeyboardSkipsPlayersThatCantBePicked() = runComposeUiTest {
        show(taken = setOf("10990053"))
        onNodeWithTag("ema-search").requestFocus()
        key("ema-search", Key.DirectionDown)
        onNodeWithTag("ema-suggestion-09990202").assertIsFocused()
        key("ema-suggestion-09990202", Key.DirectionUp)
        onNodeWithTag("ema-search").assertIsFocused()
        key("ema-search", Key.Enter)

        assertEquals(listOf("09990202"), picked)
    }

    @Test
    fun aPlayerThatCantBePickedShowsWhyAndIgnoresClicks() = runComposeUiTest {
        show(taken = setOf("10990053"))
        onNodeWithText("Used by someone@example.test").assertExists()
        onNodeWithTag("ema-suggestion-10990053").assertIsNotEnabled()
        onNodeWithTag("ema-suggestion-10990053").performMouseInput { click() }

        assertEquals(emptyList(), picked)
    }

    @Test
    fun whenNobodyCanBePickedTheKeysLeaveTheFieldAlone() = runComposeUiTest {
        show(taken = setOf("10990053", "09990202", "11000034"))
        onNodeWithTag("ema-search").requestFocus()
        key("ema-search", Key.DirectionDown)
        key("ema-search", Key.Enter)

        onNodeWithTag("ema-search").assertIsFocused()
        assertEquals(emptyList(), picked)
    }

    @Test
    fun everySuggestionIsShownWhole() = runComposeUiTest {
        val many = (1..EMA_SEARCH_MAX_SUGGESTIONS).map { Player(emaId = "1099000$it", firstName = "Victor $it", lastName = "Long Surname", country = "ES") }
        setContent {
            MtsTheme(useDarkTheme = false) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    EmaPlayerSearchField(query = "victor", onQueryChange = {}, players = many, onPick = { picked += it.emaId }, noMatchesText = "Nobody")
                }
            }
        }
        // The last one was cut off by a height limit without a scroll of its own.
        onNodeWithTag("ema-suggestion-1099000$EMA_SEARCH_MAX_SUGGESTIONS").performScrollTo().assertIsDisplayed()
        onNodeWithTag("ema-suggestion-1099000$EMA_SEARCH_MAX_SUGGESTIONS").performClick()
        assertEquals(listOf("1099000$EMA_SEARCH_MAX_SUGGESTIONS"), picked)
    }

    private fun emaOf(n: Int) = "2000" + n.toString().padStart(4, '0')

    private fun ComposeUiTest.showMany(count: Int, taken: Set<String>) = setContent {
        val many = (1..count).map { Player(emaId = emaOf(it), firstName = "Ana $it", lastName = "García", country = "ES") }
        MtsTheme(useDarkTheme = false) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                EmaPlayerSearchField(
                    query = "garcia",
                    onQueryChange = {},
                    players = many,
                    onPick = { picked += it.emaId },
                    noMatchesText = "Nobody",
                    unavailableReason = { if (it.emaId in taken) "Used by someone@example.test" else null },
                )
            }
        }
    }

    @Test
    fun freePlayersComeFirstWhenMostMatchesAreTaken() = runComposeUiTest {
        // Staging, 12-dic-2026: the test accounts held almost every EMA number, so the 8 rows were all taken and the
        // free players behind them could not be reached.
        showMany(count = 20, taken = (1..15).map { emaOf(it) }.toSet())

        (16..20).forEach { onNodeWithTag("ema-suggestion-" + emaOf(it)).assertExists() }
        onNodeWithTag("ema-search").requestFocus()
        key("ema-search", Key.Enter)
        assertEquals(listOf("20000016"), picked)
    }

    @Test
    fun aLineSaysThatMorePlayersMatchThanTheRowsShown() = runComposeUiTest {
        showMany(count = EMA_SEARCH_MAX_SUGGESTIONS + 1, taken = emptySet())

        onNodeWithTag("ema-search-more").performScrollTo().assertIsDisplayed()
        onNodeWithText("More players match. Type more of the name or the EMA number.").assertExists()
    }

    @Test
    fun noLineWhenEveryMatchIsShown() = runComposeUiTest {
        showMany(count = EMA_SEARCH_MAX_SUGGESTIONS, taken = emptySet())

        onNodeWithTag("ema-search-more").assertDoesNotExist()
    }
}
