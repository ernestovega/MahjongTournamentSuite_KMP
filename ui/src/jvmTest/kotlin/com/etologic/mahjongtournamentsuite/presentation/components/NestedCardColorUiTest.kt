package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * A tile inside another card keeps the white (or dark) of the cards and its edge, with a thin grey border around its
 * face: with no border it merged with the card around it and only the bottom of its tile showed (Ernesto, 2026-12-14,
 * Clock and What the players can do in Round control). On the page and on a plain row it has no border. Both themes.
 */
@OptIn(ExperimentalTestApi::class)
class NestedCardColorUiTest {
    private class Seen(
        var border: BorderStroke? = null,
        var color: Color = Color.Unspecified,
        var card: Color = Color.Unspecified,
        var line: Color = Color.Unspecified,
    )

    private fun seen(dark: Boolean, around: (@Composable (@Composable () -> Unit) -> Unit)?): Seen {
        val seen = Seen()
        runComposeUiTest {
            setContent {
                MtsTheme(useDarkTheme = dark) {
                    seen.card = MaterialTheme.colorScheme.surfaceContainerHigh
                    seen.line = MaterialTheme.colorScheme.outlineVariant
                    val tile: @Composable () -> Unit = {
                        seen.border = MtsCardDefaults.tileBorder()
                        seen.color = MtsCardDefaults.containerColor(MtsCardStyle.Raised)
                        MtsCard { Box(Modifier.height(20.dp)) }
                    }
                    if (around == null) tile() else around(tile)
                }
            }
            waitForIdle()
        }
        return seen
    }

    private fun assertBordered(seen: Seen, what: String) {
        assertEquals(seen.line, assertNotNull(seen.border, what).let { (it.brush as SolidColor).value }, what)
        assertEquals(seen.card, seen.color, what)
    }

    @Test
    fun aTileInsideACardHasAThinBorderAndTheCardColor() {
        listOf(false, true).forEach { dark ->
            listOf(MtsCardStyle.Raised, MtsCardStyle.Flat, MtsCardStyle.Inset, MtsCardStyle.Outlined, MtsCardStyle.Tile).forEach { style ->
                assertBordered(seen(dark) { tile -> MtsCard(style = style) { tile() } }, "dark=$dark inside $style")
            }
            assertBordered(seen(dark) { tile -> StatCard(title = "Stats") { tile() } }, "dark=$dark inside a statistics card")
        }
    }

    @Test
    fun aTileOnThePageOrOnAPlainRowHasNoBorder() {
        listOf(false, true).forEach { dark ->
            assertNull(seen(dark, null).border, "dark=$dark on the page")
            assertNull(seen(dark) { tile -> MtsCard(style = MtsCardStyle.Plain) { tile() } }.border, "dark=$dark on a plain row")
        }
    }
}
