package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.PlayerStatistics
import com.etologic.mahjongtournamentsuite.domain.model.TableResult
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** The places legend goes beside the ring when it fits (Ernesto, 23-dic-2026), and below it with big letters. */
@OptIn(ExperimentalTestApi::class)
class PlaceSectorsLayoutUiTest {
    private val statistics = PlayerStatistics(
        1,
        listOf(1, 3, 2, 4, 2, 1, 1, 3, 3, 3).mapIndexed { i, place ->
            TableResult(tournamentId = "a", roundId = i + 1, tableId = 1, seat = 0, position = place, score = 0, points = 0.0, hasHands = false)
        },
    )

    @Composable
    private fun Places(fontScale: Float) {
        CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
            MtsTheme(useDarkTheme = false) { PlaceSectors(statistics, 200.dp, Modifier.width(296.dp)) }
        }
    }

    @Test
    fun onAPhoneTheLegendIsBesideTheRing() = runComposeUiTest {
        setContent { Places(1f) }
        val center = onNodeWithText("Avg. place").getBoundsInRoot()
        val first = onNodeWithText("1st").getBoundsInRoot()
        assertTrue(first.left > center.right, "the legend starts to the right of the ring")
        assertTrue(first.top < center.bottom, "the legend is not below the ring")
    }

    @Test
    fun withBigLettersTheLegendGoesBelowTheRing() = runComposeUiTest {
        setContent { Places(2f) }
        val center = onNodeWithText("Avg. place").getBoundsInRoot()
        val first = onNodeWithText("1st").getBoundsInRoot()
        assertTrue(first.top > center.bottom, "the legend is below the ring")
    }
}
