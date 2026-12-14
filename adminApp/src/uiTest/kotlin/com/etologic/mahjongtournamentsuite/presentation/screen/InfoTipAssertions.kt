package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * Checks that [text] is the explanation of one of the info icons on the screen, and not a text in plain view
 * (Ernesto, 14-dic-2026: explanatory texts live in tooltips). It touches each icon until its tooltip shows [text].
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.assertInfoTip(text: String, substring: Boolean = false, iconDescription: String = "More information") {
    assertEquals(0, onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().size, "\"$text\" shows on the screen, not in a tooltip")
    val icons = onAllNodesWithContentDescription(iconDescription)
    // The last icons first: a dialog comes after the screen behind it, and a touch on the screen behind would close it.
    // The number of icons can change while touching them (a scroll brings lines in and out of a lazy list).
    var index = icons.fetchSemanticsNodes().size - 1
    while (index >= 0) {
        index = minOf(index, icons.fetchSemanticsNodes().size - 1)
        if (index < 0) break
        // An icon out of sight comes into view first; an icon outside a scroll is already there.
        runCatching { icons[index].performScrollTo() }
        icons[index].performTouchInput { down(center) }
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        val shown = onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        runCatching { icons[index].performTouchInput { up() } }
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        if (shown) return
        index--
    }
    fail("No info icon shows \"$text\"")
}
