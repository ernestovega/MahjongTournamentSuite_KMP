package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The corner ribbon of an own tournament and the edge of the tile under a raised card (2026-12-09). */
@OptIn(ExperimentalTestApi::class)
class MtsCornerRibbonUiTest {
    @Test
    fun theRibbonSaysItsWordAndNeverChangesTheSizeOfTheCard() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                Box(Modifier.width(320.dp).testTag("holder")) {
                    Box(Modifier.fillMaxWidth().height(80.dp).testTag("card"))
                    Box(Modifier.matchParentSize()) { MtsCornerRibbon("Playing", Color.Magenta, Modifier.align(Alignment.TopEnd)) }
                }
            }
        }
        onNode(hasContentDescription("Playing")).assertExists()
        assertEquals(80.dp, onNodeWithTag("holder").getUnclippedBoundsInRoot().let { it.bottom - it.top })
    }

    @Test
    fun aRaisedCardKeepsRoomUnderItForTheEdgeOfTheTile() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                Box(Modifier.width(320.dp).testTag("raised")) {
                    MtsCard(Modifier.fillMaxWidth()) { Box(Modifier.height(60.dp)) }
                }
            }
        }
        val height = onNodeWithTag("raised").getUnclippedBoundsInRoot().let { it.bottom - it.top }
        assertTrue(height >= 60.dp + MtsCardDefaults.TileEdgeHeight, "height $height")
    }

    @Test
    fun theReachOfTheBandShrinksDownTheCardAndEndsUnderIt() = runComposeUiTest {
        var top = 0.dp
        var lower = 0.dp
        var below = 1.dp
        setContent {
            MtsTheme(useDarkTheme = false) {
                top = mtsCornerRibbonReach("Registered", 0.dp)
                lower = mtsCornerRibbonReach("Registered", 40.dp)
                below = mtsCornerRibbonReach("Registered", 400.dp)
            }
        }
        waitForIdle()
        assertTrue(top > lower, "$top > $lower")
        assertEquals(0.dp, below)
    }
}
