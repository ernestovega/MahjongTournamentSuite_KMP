package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The "QR" button of the tournament opens a menu with the theme of the window: light or dark (docs/table-qr.md). */
@OptIn(ExperimentalTestApi::class)
class TableQrTopBarButtonUiTest {
    private fun opens(itemTag: String): List<Boolean> {
        val opened = mutableListOf<Boolean>()
        runComposeUiTest {
            setContent { MtsTheme(useDarkTheme = false) { TableQrTopBarButton(enabled = true) { opened += it } } }
            assertEquals(0, onAllNodesWithTag("table_qr_show_light").fetchSemanticsNodes().size)
            onNodeWithTag("table_qr_show").performClick()
            waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(itemTag).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithTag(itemTag).performClick()
            waitForIdle()
            assertEquals(0, onAllNodesWithTag(itemTag).fetchSemanticsNodes().size)
        }
        return opened
    }

    @Test
    fun lightOpensTheWindowOnWhite() = assertEquals(listOf(false), opens("table_qr_show_light"))

    @Test
    fun darkOpensTheWindowWhiteOnDark() = assertEquals(listOf(true), opens("table_qr_show_dark"))
}
