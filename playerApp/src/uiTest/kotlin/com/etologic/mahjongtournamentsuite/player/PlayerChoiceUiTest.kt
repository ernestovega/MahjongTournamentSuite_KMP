package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.SeatWind
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The choice of a player in the dialogs of the table (5-dic-2026): one big card with the whole name, the number and the
 * flag on its top edge, and the whole card as one target.
 */
@OptIn(ExperimentalTestApi::class)
class PlayerChoiceUiTest {
    @Test
    fun theWholeCardChoosesThePlayer() = runComposeUiTest {
        var clicks = 0
        setContent {
            MtsTheme(useDarkTheme = false) {
                Box(Modifier.width(320.dp)) {
                    PlayerChoiceButton(
                        slot = 11,
                        name = "Lucía Martínez",
                        country = "ES",
                        selected = false,
                        wind = SeatWind.EAST,
                        modifier = Modifier.testTag("choice"),
                        onClick = { clicks++ },
                    )
                }
            }
        }
        onNodeWithText("Lucía Martínez", useUnmergedTree = true).assertExists()
        onNodeWithText("11", substring = true, useUnmergedTree = true).assertExists()
        onNodeWithText("Lucía Martínez", useUnmergedTree = true).performClick()
        waitForIdle()
        assertEquals(1, clicks)
    }

    @Test
    fun theCardIsABigTarget() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                Box(Modifier.width(320.dp)) {
                    ChoiceButton(
                        label = "Self-draw",
                        color = androidx.compose.ui.graphics.Color.Unspecified,
                        modifier = Modifier.testTag("choice"),
                        icon = { Text("★") },
                        onClick = {},
                    )
                }
            }
        }
        val bounds = onNodeWithTag("choice").getBoundsInRoot()
        assertTrue(bounds.bottom - bounds.top >= ChoiceMinHeight, "The choice is ${bounds.bottom - bounds.top} high")
    }

    @Test
    fun twoPlayersWithTheSameFirstNameShowTheirWholeNames() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                Box(Modifier.width(240.dp)) {
                    androidx.compose.foundation.layout.Column {
                        PlayerChoiceButton(slot = 1, name = "Lucía Martínez", country = null, selected = true, onClick = {})
                        PlayerChoiceButton(slot = 2, name = "Lucía Fernández", country = null, selected = false, onClick = {})
                    }
                }
            }
        }
        assertEquals(1, onAllNodesWithText("Lucía Martínez", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(1, onAllNodesWithText("Lucía Fernández", useUnmergedTree = true).fetchSemanticsNodes().size)
    }
}
