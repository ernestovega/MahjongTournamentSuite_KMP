package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The strip of tables of each player of the Players list, with the user's text at 200 %: the cells grow with the text,
 * so the round and the table are never cut (Ernesto, 2026-12-12), and the width that decides whether the strip fits
 * beside the name grows with them.
 */
@OptIn(ExperimentalTestApi::class)
class PlayerRoundsStripTextScaleUiTest {
    private fun cellsAt(fontScale: Float): List<Pair<Dp, Dp>> {
        var sizes = emptyList<Pair<Dp, Dp>>()
        runDesktopComposeUiTest(width = 1200, height = 400) {
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                    MtsTheme(useDarkTheme = false) {
                        PlayerRoundsStrip(
                            rounds = (1..4).toList(),
                            roundTables = (1..3).map { PlayerRoundTable(roundId = it, tableId = 10 + it, state = RoundTableState.DONE) },
                            currentRound = 3,
                        )
                    }
                }
            }
            val cells = onNodeWithTag(PlayerRoundTablesTag).onChildren().fetchSemanticsNodes()
            sizes = cells.map { node -> with(density) { node.boundsInRoot.width.toDp() to node.boundsInRoot.height.toDp() } }
        }
        return sizes
    }

    @Test
    fun theCellsGrowWithTheText() {
        val normal = cellsAt(1f)
        val big = cellsAt(2f)
        assertTrue(normal.size == 4 && big.size == 4, "One cell per round: $normal / $big")
        normal.zip(big).forEach { (n, b) ->
            assertTrue(b.first >= n.first * 2 - 0.5.dp && b.second >= n.second * 2 - 0.5.dp, "At 200 % the cell is twice as big: $n → $b")
        }
    }

    @Test
    fun theWidthThatDecidesTheLineGrowsWithTheText() {
        assertTrue(playerRoundsStripWidth(7, fontScale = 2f) > playerRoundsStripWidth(7))
        // A text smaller than normal keeps the cells at their size.
        assertTrue(playerRoundsStripWidth(7, fontScale = 0.85f) == playerRoundsStripWidth(7))
    }

    /**
     * A long tournament in a narrow row: the round in play is the last cell in view, the rounds played show on its
     * left and the rounds to play wait on the right (Ernesto, 15-dic-2026).
     */
    @Test
    fun theRoundInPlayIsTheLastCellInView() = runDesktopComposeUiTest(width = 320, height = 120) {
        setContent {
            MtsTheme(useDarkTheme = true) {
                Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.padding(16.dp).width(288.dp)) {
                        PlayerRoundsStrip(
                            rounds = (1..14).toList(),
                            roundTables = (1..14).map { PlayerRoundTable(roundId = it, tableId = 10 + it, state = if (it < 8) RoundTableState.DONE else RoundTableState.PENDING) },
                            currentRound = 8,
                        )
                    }
                }
            }
        }
        waitForIdle()
        System.getenv("MTS_SCREENSHOT_DIR")?.let { dir ->
            ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(dir, "players-strip-round-in-play-at-end.png"))
        }
        val cells = onNodeWithTag(PlayerRoundTablesTag).onChildren()
        cells[7].assertIsDisplayed()
        cells[0].assertIsNotDisplayed()
        cells[9].assertIsNotDisplayed()
    }
}
