package com.etologic.mahjongtournamentsuite.presentation

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo

/**
 * Brings the node into sight and clicks it. The buttons of a dialog that scrolls are at the end of its content,
 * inside the scroll (Ernesto, 29-nov-2026), so they can be out of sight. A node without a scroll around it is only
 * clicked.
 */
fun SemanticsNodeInteraction.scrollToAndClick(): SemanticsNodeInteraction {
    try {
        performScrollTo()
    } catch (_: AssertionError) {
        // No scroll around the node.
    }
    return performClick()
}
