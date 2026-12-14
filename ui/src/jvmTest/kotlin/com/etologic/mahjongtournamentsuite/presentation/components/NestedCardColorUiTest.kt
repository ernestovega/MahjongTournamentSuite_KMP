package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * In dark mode a raised card inside another card never has the color of the card around it: its face merged with it
 * and only the bottom of its tile showed (Ernesto, 2026-12-14, Clock and What the players can do in Round control). It
 * takes the color of the page inside an [MtsCard] of any style but [MtsCardStyle.Plain] and inside a [StatCard]. In
 * light mode it stays white, like a card on the page (Ernesto, 2026-12-14: the white tiles were perfect).
 */
@OptIn(ExperimentalTestApi::class)
class NestedCardColorUiTest {
    private class Colors(
        var outer: Color = Color.Unspecified,
        var inner: Color = Color.Unspecified,
        var page: Color = Color.Unspecified,
        var card: Color = Color.Unspecified,
    )

    private fun check(dark: Boolean, outerStyle: MtsCardStyle?, expectPageColor: Boolean) = runComposeUiTest {
        val colors = Colors()
        setContent {
            MtsTheme(useDarkTheme = dark) {
                colors.page = MaterialTheme.colorScheme.background
                colors.card = MaterialTheme.colorScheme.surfaceContainerHigh
                val inner: @Composable () -> Unit = {
                    colors.inner = MtsCardDefaults.containerColor(MtsCardStyle.Raised)
                    MtsCard { Box(Modifier.height(20.dp)) }
                }
                if (outerStyle == null) {
                    StatCard(title = "Stats") { inner() }
                } else {
                    colors.outer = MtsCardDefaults.containerColor(outerStyle)
                    MtsCard(style = outerStyle) { inner() }
                }
            }
        }
        waitForIdle()
        if (expectPageColor && dark) {
            assertEquals(colors.page, colors.inner, "dark=$dark outer=$outerStyle")
            if (outerStyle != null) assertNotEquals(colors.outer, colors.inner, "dark=$dark outer=$outerStyle")
        } else {
            assertEquals(colors.card, colors.inner, "dark=$dark outer=$outerStyle")
        }
    }

    @Test
    fun aRaisedCardInsideARaisedCardTakesThePageColorInDarkModeOnly() {
        check(dark = false, outerStyle = MtsCardStyle.Raised, expectPageColor = true)
        check(dark = true, outerStyle = MtsCardStyle.Raised, expectPageColor = true)
    }

    @Test
    fun aRaisedCardInsideTheOtherBoxesTakesThePageColorInDarkModeOnly() {
        listOf(MtsCardStyle.Flat, MtsCardStyle.Inset, MtsCardStyle.Outlined, MtsCardStyle.Tile).forEach { style ->
            check(dark = false, outerStyle = style, expectPageColor = true)
            check(dark = true, outerStyle = style, expectPageColor = true)
        }
    }

    @Test
    fun aRaisedCardInsideAStatisticsCardTakesThePageColorInDarkModeOnly() {
        check(dark = false, outerStyle = null, expectPageColor = true)
        check(dark = true, outerStyle = null, expectPageColor = true)
    }

    @Test
    fun aRaisedCardOnAPlainRowKeepsTheCardColor() {
        check(dark = false, outerStyle = MtsCardStyle.Plain, expectPageColor = false)
        check(dark = true, outerStyle = MtsCardStyle.Plain, expectPageColor = false)
    }
}
