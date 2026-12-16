package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A name never breaks a word: it gets a little smaller instead (Ernesto, 14-dic-2026). */
@OptIn(ExperimentalTestApi::class)
class NameTextUiTest {
    /** Lays out [names] at [fontScale], each in 220 dp, and gives their layouts. */
    private fun ComposeUiTest.layoutsOf(vararg names: String, fontScale: Float = 2f): List<TextLayoutResult> {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale)) {
                MtsTheme(useDarkTheme = false) { Column { names.forEach { NameText(it, Modifier.width(220.dp)) } } }
            }
        }
        waitForIdle()
        return names.map { name ->
            val results = mutableListOf<TextLayoutResult>()
            onNodeWithText(name).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            results.single()
        }
    }

    /** The words of each line of [layout]. */
    // A last line that ends in "…" is cut on purpose (two lines at most), so it does not count.
    private fun lines(layout: TextLayoutResult): List<String> = (0 until layout.lineCount).filterNot { layout.isLineEllipsized(it) }.map { line ->
        layout.layoutInput.text.text.substring(layout.getLineStart(line), layout.getLineEnd(line)).trim()
    }

    /** True when no line of [layout] starts or ends inside a word of [name]. */
    private fun wholeWords(layout: TextLayoutResult, name: String): Boolean {
        val words = name.split(' ', '-').filter { it.isNotEmpty() }.toSet()
        return lines(layout).all { line -> line.split(' ', '-').filter { it.isNotEmpty() }.all { it in words } }
    }

    @Test
    fun aWordWiderThanTheRoomMakesTheNameALittleSmallerInsteadOfBreakingIt() = runComposeUiTest {
        val (long, short, compound) = layoutsOf("KONSTANTINOS LINDQVIST", "ANA LINDQVIST", "ANNE-CHARLOTTE SILVA")
        assertTrue(wholeWords(long, "KONSTANTINOS LINDQVIST"), "lines: ${lines(long)}")
        assertTrue(wholeWords(short, "ANA LINDQVIST"), "lines: ${lines(short)}")
        // A compound name breaks after its hyphen and keeps its size.
        assertTrue(wholeWords(compound, "ANNE-CHARLOTTE SILVA"), "lines: ${lines(compound)}")
        val size = short.layoutInput.style.fontSize.value
        assertEquals(size, compound.layoutInput.style.fontSize.value)
        assertTrue(long.layoutInput.style.fontSize.value in size * 0.75f..<size, "sizes: ${long.layoutInput.style.fontSize} and $size")
    }
}
